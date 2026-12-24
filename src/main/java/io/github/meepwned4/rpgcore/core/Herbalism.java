package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Gathering and simple herbal preparations, independent of Minecraft. Quality and actual
 * ingredient accounting are shared by every actor; no waiting, discovery locks or random failures. */
public final class Herbalism {
    public static final String TRACK="rpg_core:herbalism", GATHER="rpg_core:gather_herb";
    public static final int UNIT=10000, DATA_VERSION=1, INPUTS=4, OUTPUT=4, RETURN=5, SLOTS=6;
    private Herbalism(){}
    public enum Method {
        PREPARE("Prepare","prepare_herb"), EXTRACT("Extract","extract_herb"), COMPOUND("Compound","compound_remedy");
        private final String label,action;
        Method(String label,String action){this.label=label;this.action="rpg_core:"+action;}
        public String label(){return label;} public String action(){return action;}
    }
    public static final Set<String> ACTIONS=Set.of(GATHER,Method.PREPARE.action(),Method.EXTRACT.action(),Method.COMPOUND.action());
    public enum Remedy {
        NONE("Reagent"), HEAL("Restore health"), CLEANSE("Remove Poison"), EXTINGUISH("Extinguish fire");
        private final String label;Remedy(String label){this.label=label;}public String label(){return label;}
    }
    public record Settings(boolean enabled,int ungradedQuality,int baseQuality,int ingredientWeight,int skillWeight,
                           int wildBase,int wildVariation,int wildSkillWeight){
        public Settings{
            if(ungradedQuality<0||ungradedQuality>UNIT||baseQuality<0||ingredientWeight<0||skillWeight<0
                    ||(long)baseQuality+ingredientWeight+skillWeight>UNIT||wildBase<0||wildVariation<0
                    ||wildVariation>wildBase||wildSkillWeight<0||(long)wildBase+wildVariation+wildSkillWeight>UNIT)
                throw new IllegalArgumentException("Invalid herbal settings");
        }
        public static Settings defaults(){return new Settings(true,5000,1000,6000,3000,3500,1000,5500);}
        public static Settings parse(Reader source)throws IOException{
            Map<String,String> v=new HashMap<>();boolean version=false;var lines=new BufferedReader(source);
            for(String line;(line=lines.readLine())!=null;){
                line=line.split("#",2)[0].strip();if(line.isEmpty())continue;
                if(!version){if(!line.equals("version 1"))throw new IOException("Expected herbalism version 1");version=true;continue;}
                var f=line.split("\\s+");if(f.length!=2||v.putIfAbsent(f[0],f[1])!=null)throw new IOException("Invalid herbal rule");
            }
            if(!version||!v.keySet().equals(Set.of("enabled","ungraded_quality","base_quality","ingredient_weight","skill_weight","wild_base","wild_variation","wild_skill_weight")))
                throw new IOException("Missing/unknown herbal rules");
            try{
                if(!Set.of("true","false").contains(v.get("enabled")))throw new IllegalArgumentException();
                return new Settings(Boolean.parseBoolean(v.get("enabled")),Integer.parseInt(v.get("ungraded_quality")),Integer.parseInt(v.get("base_quality")),
                        Integer.parseInt(v.get("ingredient_weight")),Integer.parseInt(v.get("skill_weight")),Integer.parseInt(v.get("wild_base")),
                        Integer.parseInt(v.get("wild_variation")),Integer.parseInt(v.get("wild_skill_weight")));
            }catch(IllegalArgumentException e){throw new IOException("Invalid herbal settings",e);}
        }
    }
    public record Source(String raw,String label,String affinity,String wildBlock,String powder,String extract){
        public Source{
            Ids.require(raw);Ids.require(powder);Ids.require(extract);
            if(wildBlock!=null)Ids.require(wildBlock);
            if(label.isBlank()||affinity.isBlank()||raw.equals(powder)||raw.equals(extract)||powder.equals(extract))throw new IllegalArgumentException("Invalid reagent");
        }
    }
    public record Ingredient(String item,String label,int count,boolean graded){
        public Ingredient{Ids.require(item);if(label.isBlank()||count<1||count>8)throw new IllegalArgumentException("Invalid herb ingredient");}
    }
    public record Recipe(String id,String label,Method method,String output,List<Ingredient> ingredients,String returned,String affinity,Remedy remedy){
        public Recipe{
            Ids.require(id);Ids.require(output);Objects.requireNonNull(method);Objects.requireNonNull(remedy);ingredients=List.copyOf(ingredients);
            if(label.isBlank()||affinity.isBlank()||ingredients.isEmpty()||ingredients.size()>INPUTS
                    ||ingredients.stream().map(Ingredient::item).distinct().count()!=ingredients.size()
                    ||ingredients.stream().anyMatch(i->i.item().equals(output))||ingredients.stream().noneMatch(Ingredient::graded)
                    ||!output.startsWith("rpg_core:")||(method==Method.COMPOUND)!=(remedy!=Remedy.NONE))throw new IllegalArgumentException("Invalid herbal recipe");
            var containers=ingredients.stream().filter(i->container(i.item())!=null).toList();
            if(containers.size()>1||!containers.isEmpty()&&(containers.getFirst().count()!=1||!container(containers.getFirst().item()).equals(returned))
                    ||containers.isEmpty()&&returned!=null)throw new IllegalArgumentException("Invalid herbal container return");
            if(method==Method.EXTRACT&&(ingredients.stream().noneMatch(i->i.item().equals("minecraft:glass_bottle")&&i.count()==1&&!i.graded())
                    ||ingredients.stream().noneMatch(i->i.item().equals("minecraft:water_bucket")&&i.count()==1&&!i.graded())||!"minecraft:bucket".equals(returned)))throw new IllegalArgumentException("Extract requires a bottle and water");
        }
    }
    /** An extract is a filled glass bottle. Compound operations recover the empty bottle. */
    public static String container(String id){
        return id.startsWith("rpg_core:herb_")&&id.endsWith("_extract")?"minecraft:glass_bottle":Cooking.container(id);
    }
    public record Input(String item,int count,int quality){
        public Input{Ids.require(item);if(count<1||count>99||quality< -1||quality>UNIT)throw new IllegalArgumentException("Invalid input");}
    }
    public record Batch(String recipe,int quality){
        public Batch{Ids.require(recipe);if(quality<0||quality>UNIT||quality%500!=0)throw new IllegalArgumentException("Invalid herbal batch");}
        public MaterialQuality.Grade grade(){return new MaterialQuality.Value(recipe,quality).grade();}
    }
    public record Plan(Recipe recipe,List<Integer> consumed,Batch batch){
        public Plan{Objects.requireNonNull(recipe);Objects.requireNonNull(batch);consumed=List.copyOf(consumed);
            if(consumed.size()!=INPUTS||consumed.stream().anyMatch(n->n<0||n>99)||!recipe.id().equals(batch.recipe()))throw new IllegalArgumentException("Invalid herbal plan");}
    }
    public enum Status { READY, DISABLED, MISSING_INGREDIENTS, OUTPUT_BLOCKED, RETURN_BLOCKED, UNAVAILABLE }
    public record Decision(Status status,Plan plan){
        public Decision{Objects.requireNonNull(status);if((status==Status.READY)!=(plan!=null))throw new IllegalArgumentException();}
        public static Decision blocked(Status status){return new Decision(status,null);}
    }
    public static boolean enabled(Rules rules,Settings settings,String action){
        var t=rules.tracks().get(TRACK);return settings.enabled()&&t!=null&&t.kind()==Track.Kind.SKILL&&ACTIONS.contains(action)
                &&rules.hasAction(action)&&rules.awardsFor(action).containsKey(TRACK);
    }
    public static int mastery(Track.Progress p){
        return p==null||!p.id().equals(TRACK)||p.kind()!=Track.Kind.SKILL||p.maxLevel()<2?0:(p.level()-1)*UNIT/(p.maxLevel()-1);
    }
    public static boolean harvestEligible(boolean enabled,boolean actor,boolean removed,boolean actualProduce){
        return enabled&&actor&&removed&&actualProduce;
    }
    /** Stable location-specific quality, not weather/time or repeated inspection RNG. */
    public static int wildQuality(Settings s,long seed,long position,String raw,int mastery){
        if(mastery<0||mastery>UNIT)throw new IllegalArgumentException("Invalid mastery");
        long z=seed^position^((long)raw.hashCode()<<32);z=(z^(z>>>30))*0xbf58476d1ce4e5b9L;z=(z^(z>>>27))*0x94d049bb133111ebL;z^=z>>>31;
        int variation=(int)Math.floorMod(z,2L*s.wildVariation()+1)-s.wildVariation();
        return Farming.quantize(s.wildBase()+variation+s.wildSkillWeight()*mastery/UNIT);
    }
    public static Decision advise(Settings s,Track.Progress progress,Recipe recipe,List<Input> inputs){
        if(!s.enabled()||progress==null||!progress.id().equals(TRACK)||progress.kind()!=Track.Kind.SKILL)return Decision.blocked(Status.DISABLED);
        if(inputs.size()!=INPUTS)return Decision.blocked(Status.UNAVAILABLE);
        int[] used=new int[INPUTS];int quality=0,weight=0;
        for(var requirement:recipe.ingredients()){
            int needed=requirement.count();
            for(int i=0;i<INPUTS&&needed>0;i++){
                var in=inputs.get(i);if(in==null||!in.item().equals(requirement.item()))continue;
                int take=Math.min(needed,in.count()-used[i]);needed-=take;used[i]+=take;
                if(requirement.graded()){quality+=take*(in.quality()<0?s.ungradedQuality():in.quality());weight+=take;}
            }
            if(needed!=0)return Decision.blocked(Status.MISSING_INGREDIENTS);
        }
        int q=Farming.quantize(s.baseQuality()+s.ingredientWeight()*(quality/weight)/UNIT+s.skillWeight()*mastery(progress)/UNIT);
        return new Decision(Status.READY,new Plan(recipe,Arrays.stream(used).boxed().toList(),new Batch(recipe.id(),q)));
    }
    public static boolean remedyApplicable(Remedy remedy,boolean wounded,boolean poisoned,boolean burning){
        return switch(remedy){case NONE->false;case HEAL->wounded;case CLEANSE->poisoned;case EXTINGUISH->burning;};
    }
    public static int healing(Remedy remedy,int quality){
        if(quality<0||quality>UNIT)throw new IllegalArgumentException("Invalid quality");
        return switch(remedy){case NONE->0;case HEAL->2+4*quality/UNIT;case CLEANSE,EXTINGUISH->1+quality/UNIT;};
    }
}
