package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Portable workpiece geometry. A player or NPC makes exactly the same finite, validated transitions. */
public final class SmithingWork {
    private SmithingWork(){}
    public static final int VERSION=1;
    public record Target(int length,int width,int socket){
        public Target {
            if(length<0||length>16||width<0||width>16||socket<0||socket>16||length+width+socket<1)
                throw new IllegalArgumentException("Invalid workpiece target");
        }
    }
    public static final Map<Smithing.Operation,Target> DEFAULT_TARGETS=Map.of(
            Smithing.Operation.BLADE,new Target(8,3,0),
            Smithing.Operation.AXE_HEAD,new Target(3,6,3),
            Smithing.Operation.PICKAXE_HEAD,new Target(7,2,3),
            Smithing.Operation.SHOVEL_HEAD,new Target(3,4,2),
            Smithing.Operation.HOE_HEAD,new Target(5,3,2),
            Smithing.Operation.PLATE,new Target(4,6,0),
            Smithing.Operation.FITTING,new Target(2,2,3));
    public record Settings(int cadence,int impactHeat,int defectPenalty,Map<Smithing.Operation,Target> targets){
        public Settings {
            targets=Map.copyOf(targets);
            if(cadence<1||cadence>100||impactHeat<1||impactHeat>100||defectPenalty<25||defectPenalty>1000
                    ||!targets.keySet().equals(DEFAULT_TARGETS.keySet()))throw new IllegalArgumentException("Invalid work settings");
        }
    }
    public static Settings defaults(){return new Settings(8,12,180,DEFAULT_TARGETS);}
    /** Targets are stored with the stock, so config changes do not invalidate ongoing commissions. */
    public record State(Smithing.Operation recipe,Target target,int length,int width,int socket,int face,int lastFace,
                        boolean heavy,int defects,int strain,int hits,int ceiling,long readyAt){
        public State {
            Objects.requireNonNull(recipe);Objects.requireNonNull(target);
            if(!DEFAULT_TARGETS.containsKey(recipe)||length<0||length>target.length()||width<0||width>target.width()
                    ||socket<0||socket>target.socket()||face<0||face>1||lastFace< -1||lastFace>1
                    ||defects<0||defects>100||strain<0||strain>100||hits<0||hits>1024
                    ||ceiling<0||ceiling>Smithing.UNIT||readyAt<0||
                    (hits==0&&(length+width+socket!=0||lastFace!=-1||defects!=0||strain!=0))||
                    (hits>0&&(lastFace<0||length+width+socket<1||length+width+socket>hits*3)))
                throw new IllegalArgumentException("Invalid workpiece state");
        }
        public boolean complete(){return length==target.length()&&width==target.width()&&socket==target.socket();}
        public int remaining(Smithing.Operation op){return switch(op){
            case DRAW->target.length()-length;case SPREAD->target.width()-width;case PUNCH->target.socket()-socket;default->0;
        };}
        public int finish(Settings s){return Math.max(0,ceiling-(defects+strain)*s.defectPenalty());}
    }
    public static State start(Smithing.Operation recipe,Settings settings,int ceiling,long now){
        return new State(recipe,settings.targets().get(recipe),0,0,0,0,-1,true,0,0,0,ceiling,now);
    }
    public static boolean workOperation(Smithing.Operation op){
        return switch(op){case DRAW,SPREAD,PUNCH,TURN,FORCE,DRESS,FINISH->true;default->false;};
    }
    public static boolean impact(Smithing.Operation op){
        return op==Smithing.Operation.DRAW||op==Smithing.Operation.SPREAD||op==Smithing.Operation.PUNCH||op==Smithing.Operation.DRESS;
    }
    public static int impactSize(State state,SmithingCatalog.Metal metal,int heat,int level){
        if(!state.heavy())return 1;
        // Warm, familiar stock accepts a longer draw; hard or nearly cold metals resist.
        return level>=55&&heat>=Smithing.workHeat(metal)+180&&metal.properties().hardness()<=8?3:2;
    }
    public record Change(State state,Smithing.Heat heat,int wear){}
    /** No random roll, loot, time-only progress, or actor-type flag. */
    public static Optional<Change> change(Smithing.Settings rules,Smithing.Operation op,State state,
                                          SmithingCatalog.Metal metal,Smithing.Heat heat,int level,Smithing.Input tool,long now){
        if(state==null||!workOperation(op)||op==Smithing.Operation.FINISH||now<state.readyAt()||now<0)return Optional.empty();
        if(op==Smithing.Operation.TURN||op==Smithing.Operation.FORCE){
            var next=new State(state.recipe(),state.target(),state.length(),state.width(),state.socket(),
                    op==Smithing.Operation.TURN?1-state.face():state.face(),state.lastFace(),op==Smithing.Operation.FORCE?!state.heavy():state.heavy(),
                    state.defects(),state.strain(),state.hits(),state.ceiling(),state.readyAt());
            return Optional.of(new Change(next,heat,0));
        }
        if(heat==null||tool==null||tool.count()!=1||tool.maxDamage()<=0||state.hits()>=1024)return Optional.empty();
        var hammer=rules.hammers().get(tool.item());int current=heat.current(now,rules);
        if(hammer==null||current<Smithing.workHeat(metal))return Optional.empty();
        int wear=rules.operations().get(op).wear()+(state.heavy()&&level<hammer.familiar()?hammer.extraWear():0);
        if(tool.maxDamage()-tool.damage()<wear)return Optional.empty();
        int length=state.length(),width=state.width(),socket=state.socket(),defects=state.defects(),strain=state.strain();
        int size=impactSize(state,metal,current,level);
        if(op==Smithing.Operation.DRESS){
            if(defects==0)return Optional.empty();
            defects=Math.max(0,defects-(level>=55?3:2));
        }else{
            int need=state.remaining(op);if(need==0)return Optional.empty(); // no endless swings on completed geometry
            int progress=Math.min(need,size);
            switch(op){case DRAW->length+=progress;case SPREAD->width+=progress;case PUNCH->socket+=progress;default->throw new IllegalArgumentException();}
            if(size>need){defects=Math.min(100,defects+size-need);strain=Math.min(100,strain+1);}
            if(state.lastFace()==state.face())defects=Math.min(100,defects+2);
            // Heavy blows near the minimum temperature add irreversible stress.
            if(state.heavy()&&current<Smithing.workHeat(metal)+60)strain=Math.min(100,strain+1);
        }
        int ceiling=Smithing.work(rules,state.recipe(),level,hammer,state.ceiling());
        int lost=rules.workRules().impactHeat()*(op==Smithing.Operation.DRESS||!state.heavy()?1:2);
        long ready=now>Long.MAX_VALUE-rules.workRules().cadence()?Long.MAX_VALUE:now+rules.workRules().cadence();
        var next=new State(state.recipe(),state.target(),length,width,socket,state.face(),state.face(),state.heavy(),
                defects,strain,state.hits()+1,ceiling,ready);
        return Optional.of(new Change(next,new Smithing.Heat(Math.max(0,current-lost),now),wear));
    }
    /** Deterministic task-planner decision; no mutation or privileged completion. Every suggested step must be executed via plan(). */
    public static Optional<Smithing.Operation> recommend(Smithing.Settings rules,Smithing.Input stock,Smithing.Input hammer,int level,long now){
        if(stock==null||stock.workpiece()==null)return Optional.empty();
        var state=stock.workpiece();var metal=Smithing.stock(stock.item()).filter(s->s.form()==Smithing.Form.WORKPIECE).map(Smithing.Stock::metal).orElse(null);
        if(metal==null||now<state.readyAt())return Optional.empty();
        var slots=Arrays.asList(stock,null,null,null,hammer);
        if(state.complete()&&state.defects()==0)return Smithing.plan(rules,Smithing.Operation.FINISH,slots,level,now).map(p->Smithing.Operation.FINISH);
        // Cold work requires a forge task. This is a recommendation, not a free heating transition.
        int current=stock.heat()==null?0:stock.heat().current(now,rules);
        if(current<Smithing.workHeat(metal))return Optional.of(Smithing.Operation.HEAT_ONE);
        if(state.complete()){
            if(Smithing.plan(rules,Smithing.Operation.DRESS,slots,level,now).isPresent())return Optional.of(Smithing.Operation.DRESS);
            return Smithing.plan(rules,Smithing.Operation.FINISH,slots,level,now).map(p->Smithing.Operation.FINISH);
        }
        var action=List.of(Smithing.Operation.DRAW,Smithing.Operation.SPREAD,Smithing.Operation.PUNCH).stream()
                .filter(o->state.remaining(o)>0).findFirst().orElseThrow();
        if(state.lastFace()==state.face())return Optional.of(Smithing.Operation.TURN);
        boolean wantHeavy=state.remaining(action)>=impactSize(new State(state.recipe(),state.target(),state.length(),state.width(),state.socket(),
                state.face(),state.lastFace(),true,state.defects(),state.strain(),state.hits(),state.ceiling(),state.readyAt()),metal,current,level)
                &&current>=Smithing.workHeat(metal)+60;
        if(state.heavy()!=wantHeavy)return Optional.of(Smithing.Operation.FORCE);
        return Smithing.plan(rules,action,slots,level,now).map(p->action);
    }
}
