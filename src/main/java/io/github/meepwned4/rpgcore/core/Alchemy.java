package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Deterministic brewing discipline. Actual potion contents are derived from one graded,
 * validated recipe batch and stored natively; no arbitrary gates, timers or random failures. */
public final class Alchemy {
    public static final String TRACK="rpg_core:alchemy";
    public static final int UNIT=10000, DATA_VERSION=1, INPUTS=4, OUTPUT=4, RETURN=5, SLOTS=6;
    private Alchemy(){}
    public enum Method {
        BREW("Brew","brew_potion"), INFUSE("Infuse","infuse_elixir"), SPLASH("Make splash","make_splash_potion");
        private final String label,action;
        Method(String label,String action){this.label=label;this.action="rpg_core:"+action;}
        public String label(){return label;}public String action(){return action;}
    }
    public static final Set<String> ACTIONS=Set.of(Method.BREW.action(),Method.INFUSE.action(),Method.SPLASH.action());
    public enum Kind {
        HEALING("Instant Health",true,true), HARMING("Instant Damage",true,true),
        REGENERATION("Regeneration",false,true), STRENGTH("Strength",false,true), SPEED("Speed",false,true),
        HASTE("Haste",false,true), RESISTANCE("Resistance",false,true), ABSORPTION("Absorption",false,true),
        HEALTH_BOOST("Health Boost",false,true), JUMP_BOOST("Jump Boost",false,true),
        NIGHT_VISION("Night Vision",false,false), WATER_BREATHING("Water Breathing",false,false),
        SLOW_FALLING("Slow Falling",false,false), FIRE_RESISTANCE("Fire Resistance",false,false),
        INVISIBILITY("Invisibility",false,false), FROST_WARD("Frost Ward",false,true), LEY_WARD("Ley Ward",false,true),
        POISON("Poison",false,true), WEAKNESS("Weakness",false,true), SLOWNESS("Slowness",false,true);
        private final String label;private final boolean instant,scalable;
        Kind(String label,boolean instant,boolean scalable){this.label=label;this.instant=instant;this.scalable=scalable;}
        public String label(){return label;}public boolean instant(){return instant;}public boolean scalable(){return scalable;}
    }
    /** Quality scales duration; only explicitly eligible effects can reach rank II. */
    public record Profile(Kind kind,int minimumSeconds,int maximumSeconds,int rankTwoQuality){
        public Profile{
            Objects.requireNonNull(kind);
            if(kind.instant()?(minimumSeconds!=0||maximumSeconds!=0):(minimumSeconds<1||maximumSeconds<minimumSeconds||maximumSeconds>600))
                throw new IllegalArgumentException("Invalid potion duration");
            if(rankTwoQuality!= -1&&(!kind.scalable()||rankTwoQuality<5000||rankTwoQuality>UNIT||rankTwoQuality%500!=0))
                throw new IllegalArgumentException("Invalid potion amplifier threshold");
        }
        public Effect at(int quality){
            if(quality<0||quality>UNIT)throw new IllegalArgumentException("Invalid potion quality");
            int ticks=kind.instant()?1:(minimumSeconds+(maximumSeconds-minimumSeconds)*quality/UNIT)*20;
            return new Effect(kind,ticks,rankTwoQuality>=0&&quality>=rankTwoQuality?1:0);
        }
    }
    public record Effect(Kind kind,int durationTicks,int amplifier){
        public Effect{
            Objects.requireNonNull(kind);
            if((kind.instant()?durationTicks!=1:durationTicks<20||durationTicks>12000||durationTicks%20!=0)
                    ||amplifier<0||amplifier>1||!kind.scalable()&&amplifier!=0)throw new IllegalArgumentException("Invalid potion effect");
        }
        public String description(){return kind.label()+(amplifier==0?" I":" II")+(kind.instant()?"":" ("+durationTicks/20+"s)");}
    }
    public record Settings(boolean enabled,int ungradedQuality,int baseQuality,int ingredientWeight,int skillWeight){
        public Settings{
            if(ungradedQuality<0||ungradedQuality>UNIT||baseQuality<0||ingredientWeight<0||skillWeight<0
                    ||(long)baseQuality+ingredientWeight+skillWeight>UNIT)throw new IllegalArgumentException("Invalid alchemy settings");
        }
        public static Settings defaults(){return new Settings(true,5000,1000,5500,3500);}
        public static Settings parse(Reader source)throws IOException{
            Map<String,String> v=new HashMap<>();boolean version=false;var lines=new BufferedReader(source);
            for(String line;(line=lines.readLine())!=null;){
                line=line.split("#",2)[0].strip();if(line.isEmpty())continue;
                if(!version){if(!line.equals("version 1"))throw new IOException("Expected alchemy version 1");version=true;continue;}
                var f=line.split("\\s+");if(f.length!=2||v.putIfAbsent(f[0],f[1])!=null)throw new IOException("Invalid alchemy rule");
            }
            if(!version||!v.keySet().equals(Set.of("enabled","ungraded_quality","base_quality","ingredient_weight","skill_weight")))throw new IOException("Missing/unknown alchemy rules");
            try{
                if(!Set.of("true","false").contains(v.get("enabled")))throw new IllegalArgumentException();
                return new Settings(Boolean.parseBoolean(v.get("enabled")),Integer.parseInt(v.get("ungraded_quality")),Integer.parseInt(v.get("base_quality")),
                        Integer.parseInt(v.get("ingredient_weight")),Integer.parseInt(v.get("skill_weight")));
            }catch(IllegalArgumentException e){throw new IOException("Invalid alchemy settings",e);}
        }
    }
    public record Ingredient(String item,String label,int count,boolean graded){
        public Ingredient{
            Ids.require(item);if(label.isBlank()||count<1||count>8)throw new IllegalArgumentException("Invalid potion ingredient");
        }
    }
    public record Recipe(String id,String label,Method method,List<Ingredient> ingredients,int color,List<Profile> profiles,String sourcePotion){
        public Recipe{
            Ids.require(id);Objects.requireNonNull(method);ingredients=List.copyOf(ingredients);profiles=List.copyOf(profiles);
            if(label.isBlank()||!id.startsWith("rpg_core:")||color<0||color>0xffffff||profiles.isEmpty()||profiles.size()>2
                    ||profiles.stream().map(Profile::kind).distinct().count()!=profiles.size()
                    ||ingredients.isEmpty()||ingredients.size()>INPUTS||ingredients.stream().map(Ingredient::item).distinct().count()!=ingredients.size()
                    ||ingredients.stream().anyMatch(i->i.item().equals(id))||ingredients.stream().noneMatch(Ingredient::graded))
                throw new IllegalArgumentException("Invalid alchemy recipe");
            if(method==Method.SPLASH){
                if(sourcePotion==null)throw new IllegalArgumentException("Missing source potion");
                Ids.require(sourcePotion);
                if(ingredients.size()!=2||ingredients.stream().noneMatch(i->i.item().equals(sourcePotion)&&i.graded()&&i.count()==1)
                        ||ingredients.stream().noneMatch(i->i.item().equals("minecraft:gunpowder")&&!i.graded()&&i.count()==1))
                    throw new IllegalArgumentException("Splash needs exactly one potion and gunpowder");
            }else{
                if(sourcePotion!=null)throw new IllegalArgumentException("Unexpected source potion");
                int extracts=0,extractTypes=0,powders=0;
                for(var i:ingredients){
                    var h=HerbalCatalog.product(i.item()).orElse(null);
                    if(h!=null){
                        if(!i.graded())throw new IllegalArgumentException("Herbal reagent must be graded");
                        if(h.method()==Herbalism.Method.EXTRACT){extracts+=i.count();extractTypes++;}
                        else if(h.method()==Herbalism.Method.PREPARE)powders+=i.count();
                        else throw new IllegalArgumentException("Remedy cannot be a potion ingredient");
                    }else if(Herbalism.container(i.item())!=null||i.item().equals("minecraft:glass_bottle"))throw new IllegalArgumentException("Extract supplies the bottle");
                }
                if(method==Method.BREW&&(extracts!=1||powders<1||profiles.size()!=1)
                        ||method==Method.INFUSE&&(extracts!=2||extractTypes!=2||profiles.size()!=2||ingredients.size()!=3||powders!=0))
                    throw new IllegalArgumentException("Invalid extract/powder composition");
            }
        }
        public boolean splash(){return method==Method.SPLASH;}
        /** One extract bottle remains the drinkable potion; infusion returns its second bottle. */
        public int returnedBottles(){return method==Method.INFUSE?1:0;}
        public List<Effect> effects(int quality){return profiles.stream().map(p->p.at(quality)).toList();}
    }
    public record Input(String item,int count,int quality){
        public Input{Ids.require(item);if(count<1||count>99||quality< -1||quality>UNIT)throw new IllegalArgumentException("Invalid alchemy input");}
    }
    public record Batch(String recipe,int quality){
        public Batch{Ids.require(recipe);if(quality<0||quality>UNIT||quality%500!=0)throw new IllegalArgumentException("Invalid potion batch");}
        public MaterialQuality.Grade grade(){return new MaterialQuality.Value(recipe,quality).grade();}
    }
    public record Plan(Recipe recipe,List<Integer> consumed,Batch batch){
        public Plan{
            Objects.requireNonNull(recipe);Objects.requireNonNull(batch);consumed=List.copyOf(consumed);
            if(consumed.size()!=INPUTS||consumed.stream().anyMatch(n->n<0||n>99)||!recipe.id().equals(batch.recipe()))throw new IllegalArgumentException("Invalid potion plan");
        }
    }
    public enum Status {READY, DISABLED, MISSING_INGREDIENTS, OUTPUT_BLOCKED, RETURN_BLOCKED, UNAVAILABLE}
    public record Decision(Status status,Plan plan){
        public Decision{Objects.requireNonNull(status);if((status==Status.READY)!=(plan!=null))throw new IllegalArgumentException();}
        public static Decision blocked(Status status){return new Decision(status,null);}
    }
    public static boolean enabled(Rules rules,Settings settings,String action){
        var t=rules.tracks().get(TRACK);
        return settings.enabled()&&t!=null&&t.kind()==Track.Kind.SKILL&&ACTIONS.contains(action)&&rules.hasAction(action)&&rules.awardsFor(action).containsKey(TRACK);
    }
    public static int mastery(Track.Progress p){
        return p==null||!p.id().equals(TRACK)||p.kind()!=Track.Kind.SKILL||p.maxLevel()<2||p.level()<1||p.level()>p.maxLevel()?0:(p.level()-1)*UNIT/(p.maxLevel()-1);
    }
    public static Decision advise(Settings s,Track.Progress progress,Recipe recipe,List<Input> inputs){
        if(!s.enabled()||progress==null||!progress.id().equals(TRACK)||progress.kind()!=Track.Kind.SKILL||progress.maxLevel()<2
                ||progress.level()<1||progress.level()>progress.maxLevel())return Decision.blocked(Status.DISABLED);
        if(inputs.size()!=INPUTS)return Decision.blocked(Status.UNAVAILABLE);
        int[] used=new int[INPUTS];int quality=0,weight=0;
        for(var requirement:recipe.ingredients()){
            int needed=requirement.count();
            for(int i=0;i<INPUTS&&needed>0;i++){
                var in=inputs.get(i);if(in==null||!in.item().equals(requirement.item()))continue;
                int take=Math.min(needed,in.count()-used[i]);needed-=take;used[i]+=take;
                if(requirement.graded()){quality+=take*(in.quality()<0?(recipe.splash()?0:s.ungradedQuality()):in.quality());weight+=take;}
            }
            if(needed!=0)return Decision.blocked(Status.MISSING_INGREDIENTS);
        }
        int q=recipe.splash()?Farming.quantize(quality/weight)
                :Farming.quantize(s.baseQuality()+s.ingredientWeight()*(quality/weight)/UNIT+s.skillWeight()*mastery(progress)/UNIT);
        return new Decision(Status.READY,new Plan(recipe,Arrays.stream(used).boxed().toList(),new Batch(recipe.id(),q)));
    }
}
