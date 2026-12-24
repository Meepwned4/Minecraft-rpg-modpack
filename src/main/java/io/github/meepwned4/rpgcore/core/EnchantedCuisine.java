package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Deterministic, food-specific spell profiles. Engine-independent; no timed crafting or XP side channel. */
public final class EnchantedCuisine {
    private EnchantedCuisine(){}
    public enum Kind {
        NIGHT_VISION("Night Vision","rpg_core:moonleaf"),
        FIRE_RESISTANCE("Fire Resistance","rpg_core:emberroot"),
        FROST_WARD("Frost Ward","rpg_core:frostpetal"),
        INVISIBILITY("Invisibility","rpg_core:duskblossom"),
        LEY_WARD("Ley Ward","rpg_core:leywort"),
        REGENERATION("Regeneration","rpg_core:sunbloom");
        private final String label,reagent;
        Kind(String label,String reagent){this.label=label;this.reagent=reagent;}
        public String label(){return label;} public String reagent(){return reagent;}
    }
    /** Seconds at quality 0 and 100%; fixed amplifier I for culinary effects. */
    public record Infusion(Kind kind,int minimumSeconds,int maximumSeconds){
        public Infusion{
            Objects.requireNonNull(kind);
            if(minimumSeconds<1||maximumSeconds<minimumSeconds||maximumSeconds>300)
                throw new IllegalArgumentException("Invalid enchanted food duration");
        }
        public int durationSeconds(int quality){
            if(quality<0||quality>Cooking.UNIT)throw new IllegalArgumentException("Invalid food quality");
            return minimumSeconds+(maximumSeconds-minimumSeconds)*quality/Cooking.UNIT;
        }
    }
    public record Effect(Kind kind,int durationTicks,int amplifier){
        public Effect{
            Objects.requireNonNull(kind);
            if(durationTicks<20||durationTicks>6000||amplifier!=0)throw new IllegalArgumentException("Invalid culinary effect");
        }
        public int seconds(){return durationTicks/20;}
        public String description(){return kind.label()+" I ("+seconds()+"s)"+(kind==Kind.FROST_WARD?" - 20% less fire damage":kind==Kind.LEY_WARD?" - 20% less arcane damage":"");}
    }
    public static List<Effect> effects(Cooking.Recipe recipe,int quality){
        Objects.requireNonNull(recipe);
        if(quality<0||quality>Cooking.UNIT)throw new IllegalArgumentException("Invalid food quality");
        return recipe.magic().stream().map(i->new Effect(i.kind(),i.durationSeconds(quality)*20,0)).toList();
    }
    /** The snapshot is reconstructed only from an identity-validated batch, or baseline ungraded food. */
    public static List<Effect> effects(Cooking.Recipe recipe,Cooking.Batch batch){
        if(batch!=null&&!batch.recipe().equals(recipe.id()))throw new IllegalArgumentException("Misidentified meal");
        return effects(recipe,batch==null?0:batch.quality());
    }
    /** Magical/heat shields apply only to matching damage; rank I 20%, future higher ranks capped at 40%. */
    public static int wardReduction(int amplifier){return amplifier<0?0:2000+Math.min(amplifier,2)*1000;}
    public static int reduction(boolean fire,boolean arcane,boolean bypass,int frostAmplifier,int leyAmplifier){
        if(bypass)return 0;
        // Never stack reductions when a custom source carries both tags.
        return Math.max(fire?wardReduction(frostAmplifier):0,arcane?wardReduction(leyAmplifier):0);
    }
    public static float defend(float damage,boolean fire,boolean arcane,boolean bypass,int frostAmplifier,int leyAmplifier){
        if(!Float.isFinite(damage)||damage<=0)return damage;
        return damage*((Cooking.UNIT-reduction(fire,arcane,bypass,frostAmplifier,leyAmplifier))/(float)Cooking.UNIT);
    }
}
