package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Advanced metallurgy and armoring, using the same immutable plans for every actor. All heat values are game units. */
public final class SmithingMetallurgy {
    private SmithingMetallurgy(){}
    public static final String OIL="rpg_core:quenching_oil";
    public static final Set<String> ACTIONS=Set.of("rpg_core:cast_metal","rpg_core:treat_metal","rpg_core:assemble_armor");
    public enum Treatment {
        FORGED("As forged",100,100,100), CAST("Cast",85,92,92),
        WATER_QUENCHED("Water quenched",80,115,112), OIL_QUENCHED("Oil quenched",90,110,108),
        TEMPERED("Tempered",125,106,106), ANNEALED("Annealed",110,88,90);
        private final String label;private final int life,speed,attack;
        Treatment(String label,int life,int speed,int attack){this.label=label;this.life=life;this.speed=speed;this.attack=attack;}
        public String label(){return label;}
        public boolean quenched(){return this==WATER_QUENCHED||this==OIL_QUENCHED;}
        public boolean untreated(){return this==FORGED||this==CAST;}
        public int life(){return life;} public int speed(){return speed;} public int attack(){return attack;}
    }
    public record CastState(Smithing.Operation shape,boolean accelerated){
        public CastState {if(!SmithingWork.DEFAULT_TARGETS.containsKey(shape))throw new IllegalArgumentException("Invalid casting shape");}
    }
    /** Actual stack components plus display-only abstract weight. Speed penalty is basis points per piece. */
    public record Protection(int durability,int armor,int toughness,int knockback,int weight,int speedPenalty){
        public Protection {
            if(durability<1||durability>4000||armor<0||armor>900||toughness<0||toughness>400||knockback<0||knockback>1000||weight<1||weight>200||speedPenalty<0||speedPenalty>1000)
                throw new IllegalArgumentException("Invalid protection");
        }
    }
    public record Finish(Treatment treatment,CastState cast,Protection protection,String remainder,int moldWear){
        public static final Finish NONE=new Finish(Treatment.FORGED,null,null,null,0);
        public Finish {Objects.requireNonNull(treatment);if(moldWear<0||moldWear>6)throw new IllegalArgumentException();if(remainder!=null)Ids.require(remainder);}
    }
    public record Settings(int castingCeiling,int castRelease,int forcedCoolPenalty,int weightScale){
        public Settings {
            if(castingCeiling<1000||castingCeiling>10000||castRelease<100||castRelease>800||forcedCoolPenalty<0||forcedCoolPenalty>5000||weightScale<0||weightScale>20000)
                throw new IllegalArgumentException("Invalid metallurgy settings");
        }
    }
    public static Settings defaults(){return new Settings(8000,500,500,10000);}
    public static final Map<String,Smithing.Operation> MOLDS=molds();
    private static Map<String,Smithing.Operation> molds(){
        var result=new LinkedHashMap<String,Smithing.Operation>();
        for(var op:Smithing.Operation.values())if(op.form()!=null)result.put("rpg_core:"+op.form().suffix()+"_mold",op);
        return Map.copyOf(result);
    }
    public static final Map<Smithing.Operation,Smithing.Balance> OPERATIONS=Map.ofEntries(
            Map.entry(Smithing.Operation.WARM,new Smithing.Balance(0,0)),
            Map.entry(Smithing.Operation.POUR,new Smithing.Balance(900,1)),
            Map.entry(Smithing.Operation.COOL_CAST,new Smithing.Balance(0,0)),
            Map.entry(Smithing.Operation.DEMOLD,new Smithing.Balance(0,0)),
            Map.entry(Smithing.Operation.QUENCH_WATER,new Smithing.Balance(300,0)),
            Map.entry(Smithing.Operation.QUENCH_OIL,new Smithing.Balance(200,0)),
            Map.entry(Smithing.Operation.TEMPER,new Smithing.Balance(250,0)),
            Map.entry(Smithing.Operation.ANNEAL,new Smithing.Balance(150,0)),
            Map.entry(Smithing.Operation.HELMET,new Smithing.Balance(350,2)),
            Map.entry(Smithing.Operation.CHESTPLATE,new Smithing.Balance(600,4)),
            Map.entry(Smithing.Operation.LEGGINGS,new Smithing.Balance(500,3)),
            Map.entry(Smithing.Operation.BOOTS,new Smithing.Balance(350,2)),
            Map.entry(Smithing.Operation.SHIELD,new Smithing.Balance(400,2)));
    public record ArmorRecipe(Smithing.Form product,int plates,int fittings,int padding,boolean wooden){}
    public static final Map<Smithing.Operation,ArmorRecipe> ARMOR=Map.of(
            Smithing.Operation.HELMET,new ArmorRecipe(Smithing.Form.HELMET,2,1,1,false),
            Smithing.Operation.CHESTPLATE,new ArmorRecipe(Smithing.Form.CHESTPLATE,4,2,2,false),
            Smithing.Operation.LEGGINGS,new ArmorRecipe(Smithing.Form.LEGGINGS,3,2,2,false),
            Smithing.Operation.BOOTS,new ArmorRecipe(Smithing.Form.BOOTS,2,1,1,false),
            Smithing.Operation.SHIELD,new ArmorRecipe(Smithing.Form.SHIELD,2,1,2,true));
    // A gameplay response catalog, not a statement of real-world metallurgical chemistry.
    private static final Set<String> HARDENABLE=Set.of("iron","steel","high_carbon_steel","nickel_steel","chromium_steel","manganese_steel",
            "tungsten_steel","titanium_alloy","spellsteel","wardsteel","embersteel","veyral","hushmetal","aethral","emberite","netherite");
    public static boolean hardenable(SmithingCatalog.Metal metal){return HARDENABLE.contains(metal.id());}
    public static boolean component(Smithing.Form f){return f.assembled()!=null||f==Smithing.Form.PLATE||f==Smithing.Form.FITTING;}
    public static int castingHeat(SmithingCatalog.Metal metal){return Smithing.refineHeat(metal)+150;}
    public static int temperHeat(SmithingCatalog.Metal metal){return 220+35*metal.properties().heatResistance();}
    public static int quenchHeat(SmithingCatalog.Metal metal){return Smithing.workHeat(metal)+100;}
    public static Protection protection(SmithingCatalog.Metal m,Smithing.Form f,int grade,int work,Treatment treatment,Smithing.Handle board,int weightScale){
        if(!f.protection())throw new IllegalArgumentException("Not protective equipment");
        var p=m.properties();
        int finish=5500+Math.max(0,grade)*25/100+Math.max(0,work)*20/100;
        int area=switch(f){case HELMET,BOOTS->2;case CHESTPLATE->4;case LEGGINGS->3;case SHIELD->2;default->throw new IllegalArgumentException();};
        int cap=switch(f){case HELMET,BOOTS->300;case CHESTPLATE->800;case LEGGINGS->600;case SHIELD->0;default->0;};
        int armor=(int)((long)cap*(3500+p.hardness()*430+p.toughness()*220)*finish/10000/10000);
        armor=Math.min(cap,armor*treatment.attack()/100);
        int life=(int)((long)(90+p.hardness()*35+p.toughness()*75)*area*finish*treatment.life()/1_000_000L);
        if(board!=null)life=life*(8000+Math.max(0,board.quality())/10+Math.max(0,board.work())/10)/10000;
        int toughness=f==Smithing.Form.SHIELD?0:Math.min(400,p.toughness()*area*finish*treatment.life()*4/10000/100);
        int weight=area*(p.density()+2)+(board==null?0:4);
        int kb=f==Smithing.Form.SHIELD?0:Math.min(1000,p.density()*area*12);
        int mobility=Math.min(1000,weight*16*weightScale/10000);
        return new Protection(Math.max(30,Math.min(4000,life)),armor,toughness,kb,weight,mobility);
    }
    public static Smithing.ToolStats apply(Smithing.ToolStats base,Treatment t){
        return new Smithing.ToolStats(Math.max(30,Math.min(4000,base.durability()*t.life()/100)),
                Math.max(100,Math.min(2000,base.speed()*t.speed()/100)),Math.max(100,Math.min(2000,base.attack()*t.attack()/100)),base.rate());
    }
    private static boolean has(Smithing.Input in,String id,int n){return in!=null&&in.item().equals(id)&&in.count()>=n;}
    private static int grade(Smithing.Input in,String material){return Smithing.quality(in,material);}
    private static Finish finish(Treatment t,CastState cast,Protection p,String remainder,int moldWear){return new Finish(t,cast,p,remainder,moldWear);}
    public static Optional<Smithing.Plan> plan(Smithing.Settings s,Smithing.Operation op,List<Smithing.Input> slots,int level,long now){
        var a=slots.get(0);var b=slots.get(1);var c=slots.get(2);var fuel=slots.get(3);var tool=slots.get(4);
        if(a==null)return Optional.empty();
        var stock=Smithing.stock(a.item()).orElse(null);
        var m=Smithing.inputMetal(a.item()).orElse(null);if(m==null)return Optional.empty();
        int q=grade(a,m.material()),current=a.heat()==null?0:a.heat().current(now,s),w=a.work();
        var g=Smithing.grade(m.material(),q);var traits=Smithing.traits(a,m.material());var treatment=a.treatment();
        int fuelHeat=fuel==null?0:s.fuels().getOrDefault(fuel.item(),0);
        if(op==Smithing.Operation.WARM||op==Smithing.Operation.HEAT_ONE){
            if(stock==null||!component(stock.form())||b!=null||c!=null||tool!=null||fuel==null||fuel.count()<1)return Optional.empty();
            int target;
            if(op==Smithing.Operation.WARM){if(!treatment.quenched())return Optional.empty();target=temperHeat(m)+40;}
            else {if(!treatment.untreated())return Optional.empty();target=quenchHeat(m)+220;}
            if(fuelHeat<target)return Optional.empty();
            return Optional.of(new Smithing.Plan(op,a.item(),1,new Smithing.Costs(1,0,0,1,0),g,traits,w,
                    new Smithing.Heat(target,now),null,null,-1,null,false,finish(treatment,null,null,null,0)));
        }
        if(op.station()==Smithing.Station.CASTING){
            if(c!=null||tool!=null)return Optional.empty();
            if(op==Smithing.Operation.POUR){
                var recipe=b==null?null:MOLDS.get(b.item());int wear=s.operations().get(op).wear();
                if(recipe==null||b.count()!=1||b.maxDamage()<=0||b.maxDamage()-b.damage()<wear||!a.item().equals(m.ingot())
                        ||a.count()<recipe.input()||fuel==null||fuel.count()<(recipe.input()+1)/2||fuelHeat<castingHeat(m))return Optional.empty();
                int work=Math.min(s.metallurgy().castingCeiling(),Smithing.work(s,op,level,null,w));
                return Optional.of(new Smithing.Plan(op,m.product(Smithing.Form.CAST_BLANK),1,
                        new Smithing.Costs(recipe.input(),0,0,(recipe.input()+1)/2,0),g,traits,work,new Smithing.Heat(castingHeat(m),now),
                        null,null,-1,null,false,finish(Treatment.CAST,new CastState(recipe,false),null,null,wear)));
            }
            if(stock==null||stock.form()!=Smithing.Form.CAST_BLANK||a.count()!=1||a.casting()==null||a.heat()==null||fuel!=null)return Optional.empty();
            if(op==Smithing.Operation.COOL_CAST){
                if(current<=s.metallurgy().castRelease()||a.casting().accelerated()||!has(b,"minecraft:water_bucket",1)||b.count()!=1)return Optional.empty();
                return Optional.of(new Smithing.Plan(op,a.item(),1,new Smithing.Costs(1,1,0,0,0),g,traits,Math.max(0,w-s.metallurgy().forcedCoolPenalty()),
                        new Smithing.Heat(s.metallurgy().castRelease(),now),null,null,-1,null,true,finish(Treatment.CAST,new CastState(a.casting().shape(),true),null,"minecraft:bucket",0)));
            }
            if(op!=Smithing.Operation.DEMOLD||b!=null||current>s.metallurgy().castRelease())return Optional.empty();
            var recipe=a.casting().shape();
            return Optional.of(new Smithing.Plan(op,m.product(recipe.form()),recipe.count(),new Smithing.Costs(1,0,0,0,0),g,traits,w,null,
                    null,null,-1,null,false,finish(Treatment.CAST,null,null,null,0)));
        }
        if(op.station()==Smithing.Station.TREATMENT){
            if(stock==null||!component(stock.form())||c!=null||fuel!=null||tool!=null||a.heat()==null)return Optional.empty();
            Treatment next;String rem=null;int consumed=0;
            if(op==Smithing.Operation.QUENCH_WATER||op==Smithing.Operation.QUENCH_OIL){
                if(!treatment.untreated()||!hardenable(m)||current<quenchHeat(m)||b==null||b.count()!=1)return Optional.empty();
                if(op==Smithing.Operation.QUENCH_WATER&&has(b,"minecraft:water_bucket",1)){next=Treatment.WATER_QUENCHED;rem="minecraft:bucket";}
                else if(op==Smithing.Operation.QUENCH_OIL&&has(b,OIL,1)){next=Treatment.OIL_QUENCHED;rem="minecraft:glass_bottle";}
                else return Optional.empty();
                consumed=1;
            }else if(op==Smithing.Operation.TEMPER){
                if(b!=null||!treatment.quenched()||current<temperHeat(m)||current>temperHeat(m)+80)return Optional.empty();
                next=Treatment.TEMPERED;
            }else if(op==Smithing.Operation.ANNEAL){
                if(b!=null||!treatment.untreated()||current<Smithing.workHeat(m))return Optional.empty();
                next=Treatment.ANNEALED;
            }else return Optional.empty();
            int work=Smithing.work(s,op,level,null,w);
            return Optional.of(new Smithing.Plan(op,a.item(),1,new Smithing.Costs(1,consumed,0,0,0),g,traits,work,null,null,null,-1,
                    null,false,finish(next,null,null,rem,0)));
        }
        var recipe=ARMOR.get(op);
        if(recipe==null||stock==null||stock.form()!=Smithing.Form.PLATE||a.count()<recipe.plates()||!has(b,m.product(Smithing.Form.FITTING),recipe.fittings())
                ||fuel!=null||tool==null||tool.count()!=1||tool.maxDamage()<=0||c==null||c.count()<recipe.padding())return Optional.empty();
        // Hot plates or fittings are unsafe to assemble. Finished stock without a heat record is cool.
        if(current>200||b.heat()!=null&&b.heat().current(now,s)>200)return Optional.empty();
        var hammer=s.hammers().get(tool.item());if(hammer==null)return Optional.empty();
        int wear=s.operations().get(op).wear()+(level<hammer.familiar()?hammer.extraWear():0);
        if(tool.maxDamage()-tool.damage()<wear)return Optional.empty();
        Smithing.Handle board=null;
        if(recipe.wooden()){
            var wood=Woodworking.stock(c.item()).orElse(null);if(wood==null||wood.form()!=Woodworking.Form.BOARD)return Optional.empty();
            String timber=wood.species().material();board=new Smithing.Handle(wood.species().id(),grade(c,timber),c.work(),Smithing.traits(c,timber));
        }else if(!c.item().equals("minecraft:leather"))return Optional.empty();
        int fit=grade(b,m.material());int quality=q<0||fit<0?-1:(q*recipe.plates()*2+fit*recipe.fittings())/(recipe.plates()*2+recipe.fittings());
        int prior=w<0?b.work():b.work()<0?w:Math.min(w,b.work());
        int work=Smithing.work(s,op,level,hammer,prior);
        if(board!=null&&board.work()>=0)work=Math.min(work,board.work());
        // Metal properties reflect the plates, with conservatively combined provenance from the fittings.
        var ft=Smithing.traits(b,m.material());var combined=quality<0?null:combine(traits,ft,recipe.plates()*2,recipe.fittings());
        var stats=protection(m,recipe.product(),quality,work,treatment,board,s.metallurgy().weightScale());
        return Optional.of(new Smithing.Plan(op,m.product(recipe.product()),1,new Smithing.Costs(recipe.plates(),recipe.fittings(),recipe.padding(),0,wear),
                Smithing.grade(m.material(),quality),combined,work,null,board,null,-1,null,false,finish(treatment,null,stats,null,0)));
    }
    public enum Status { READY, COMPLETE, NEED_STOCK, NEED_FUEL, NEED_MOLD, NEED_MEDIUM, NEED_LINING, NEED_HAMMER, WAIT_FOR_COOLING, INCOMPATIBLE }
    public record Decision(Status status,Smithing.Operation operation){
        public Smithing.Station station(){return operation==null?null:operation.station();}
    }
    /** Read-only casting job decision; the caller must load actual supplies at the casting table. */
    public static Decision castingOrder(Smithing.Settings s,Smithing.Operation shape,Smithing.Input a,Smithing.Input mold,Smithing.Input fuel,Smithing.Input medium,int level,long now){
        if(!SmithingWork.DEFAULT_TARGETS.containsKey(shape)||a==null)return new Decision(Status.NEED_STOCK,null);
        var st=Smithing.stock(a.item()).orElse(null);
        if(st!=null&&st.form()==shape.form())return new Decision(Status.COMPLETE,null);
        if(st!=null&&st.form()==Smithing.Form.CAST_BLANK){
            if(a.casting()==null||a.casting().shape()!=shape||a.heat()==null)return new Decision(Status.INCOMPATIBLE,null);
            if(a.heat().current(now,s)<=s.metallurgy().castRelease())return decision(s,Smithing.Operation.DEMOLD,Arrays.asList(a,null,null,null,null),level,now,Status.INCOMPATIBLE);
            if(!has(medium,"minecraft:water_bucket",1))return new Decision(Status.WAIT_FOR_COOLING,null);
            return decision(s,Smithing.Operation.COOL_CAST,Arrays.asList(a,medium,null,null,null),level,now,Status.NEED_MEDIUM);
        }
        var metal=Smithing.inputMetal(a.item()).orElse(null);
        if(metal==null||!a.item().equals(metal.ingot())||a.count()<shape.input())return new Decision(Status.NEED_STOCK,null);
        if(mold==null||MOLDS.get(mold.item())!=shape||mold.maxDamage()-mold.damage()<s.operations().get(Smithing.Operation.POUR).wear())
            return new Decision(Status.NEED_MOLD,null);
        return decision(s,Smithing.Operation.POUR,Arrays.asList(a,mold,null,fuel,null),level,now,Status.NEED_FUEL);
    }
    /** Choose heats and treatments using stock, actual fuel and medium. No privileged action skips. */
    public static Decision treatmentOrder(Smithing.Settings s,Treatment desired,Smithing.Input a,Smithing.Input fuel,Smithing.Input medium,int level,long now){
        var stock=a==null?null:Smithing.stock(a.item()).orElse(null);
        if(stock==null||!component(stock.form()))return new Decision(Status.NEED_STOCK,null);
        var t=a.treatment();if(t==desired)return new Decision(Status.COMPLETE,null);
        var m=stock.metal();int current=a.heat()==null?0:a.heat().current(now,s);
        if(t.quenched()&&desired==Treatment.TEMPERED){
            if(current<temperHeat(m)||current>temperHeat(m)+80)
                return decision(s,Smithing.Operation.WARM,Arrays.asList(a,null,null,fuel,null),level,now,Status.NEED_FUEL);
            return decision(s,Smithing.Operation.TEMPER,Arrays.asList(a,null,null,null,null),level,now,Status.INCOMPATIBLE);
        }
        if(!t.untreated()||desired.untreated()||desired!=Treatment.ANNEALED&&!hardenable(m))return new Decision(Status.INCOMPATIBLE,null);
        if(current<(desired==Treatment.ANNEALED?Smithing.workHeat(m):quenchHeat(m)))
            return decision(s,Smithing.Operation.HEAT_ONE,Arrays.asList(a,null,null,fuel,null),level,now,Status.NEED_FUEL);
        if(desired==Treatment.ANNEALED)return decision(s,Smithing.Operation.ANNEAL,Arrays.asList(a,null,null,null,null),level,now,Status.INCOMPATIBLE);
        var op=desired==Treatment.OIL_QUENCHED||desired==Treatment.TEMPERED&&has(medium,OIL,1)?Smithing.Operation.QUENCH_OIL:Smithing.Operation.QUENCH_WATER;
        return decision(s,op,Arrays.asList(a,medium,null,null,null),level,now,Status.NEED_MEDIUM);
    }
    public static Decision protectionOrder(Smithing.Settings s,Smithing.Operation op,Smithing.Input plates,Smithing.Input fittings,Smithing.Input lining,Smithing.Input hammer,int level,long now){
        var recipe=ARMOR.get(op);if(recipe==null)return new Decision(Status.INCOMPATIBLE,null);
        var stock=plates==null?null:Smithing.stock(plates.item()).orElse(null);
        if(stock!=null&&stock.form()==recipe.product())return new Decision(Status.COMPLETE,null);
        if(stock==null||stock.form()!=Smithing.Form.PLATE||plates.count()<recipe.plates()||!has(fittings,stock.metal().product(Smithing.Form.FITTING),recipe.fittings()))
            return new Decision(Status.NEED_STOCK,null);
        if(lining==null||lining.count()<recipe.padding()||!(recipe.wooden()?Woodworking.stock(lining.item()).filter(w->w.form()==Woodworking.Form.BOARD).isPresent():lining.item().equals("minecraft:leather")))
            return new Decision(Status.NEED_LINING,null);
        if(plates.heat()!=null&&plates.heat().current(now,s)>200||fittings.heat()!=null&&fittings.heat().current(now,s)>200)return new Decision(Status.WAIT_FOR_COOLING,null);
        return decision(s,op,Arrays.asList(plates,fittings,lining,null,hammer),level,now,Status.NEED_HAMMER);
    }
    private static Decision decision(Smithing.Settings s,Smithing.Operation op,List<Smithing.Input> slots,int level,long now,Status blocked){
        return Smithing.plan(s,op,slots,level,now).isPresent()?new Decision(Status.READY,op):new Decision(blocked,null);
    }
    private static MaterialTraits combine(MaterialTraits a,MaterialTraits b,int am,int bm){
        if(a==null&&b==null)return null;
        int af=a==null?0:a.affinity(),bf=b==null?0:b.affinity(),flags=0,total=am+bm;
        int ax=a==null?0:a.flags(),bx=b==null?0:b.flags();
        for(int bit=0;bit<6;bit++){
            int mass=((ax&(1<<bit))!=0?am:0)+((bx&(1<<bit))!=0?bm:0);
            if(bit==1?mass>0:mass*2>=total)flags|=1<<bit;
        }
        return new MaterialTraits((af*am+bf*bm)/total/1000*1000,flags);
    }
}
