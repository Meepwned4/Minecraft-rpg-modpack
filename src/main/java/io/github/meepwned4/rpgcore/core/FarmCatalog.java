package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Stable farming and ingredient identities; independent of Minecraft classes.
 * Essence names are fictional game reagent affinities, not medical claims or potion recipes. */
public final class FarmCatalog {
    private FarmCatalog(){}
    public enum Family { NONE,GRAIN,ROOT,LEAF,FRUIT,LEGUME,HERB,ARCANE,OTHER }
    public enum Mode { AGE, BERRY, GLOW, PLACED }
    public record Crop(String id,String block,String seed,String produce,Family family,Mode mode,int matureAge,
                       int soilCost,int nutrition,Set<String> roles,String essence,boolean custom){
        public Crop {
            Ids.require(id);Ids.require(block);Ids.require(seed);Ids.require(produce);
            Objects.requireNonNull(family);Objects.requireNonNull(mode);roles=Set.copyOf(roles);
            if(family==Family.NONE||matureAge<0||matureAge>15||soilCost< -3000||soilCost>5000
                    ||nutrition<0||nutrition>8||essence.isBlank())throw new IllegalArgumentException("Invalid crop");
        }
        public boolean matches(String item){return seed.equals(item)||produce.equals(item);}
        public boolean ripe(int age,boolean berries){return switch(mode){case AGE,BERRY->age>=matureAge;case GLOW->berries;case PLACED->true;};}
        public boolean plantingTracked(){return mode!=Mode.PLACED;}
    }
    private static Crop vanilla(String name,String block,String seed,String produce,Family family,Mode mode,int age,int cost,String essence,String...roles){
        return new Crop("minecraft:"+name,"minecraft:"+block,"minecraft:"+seed,"minecraft:"+produce,family,mode,age,cost,0,Set.of(roles),essence,false);
    }
    public static final List<Crop> VANILLA=List.of(
            vanilla("wheat","wheat","wheat_seeds","wheat",Family.GRAIN,Mode.AGE,7,650,"none","grain","cooking"),
            vanilla("carrot","carrots","carrot","carrot",Family.ROOT,Mode.AGE,7,550,"none","vegetable","cooking"),
            vanilla("potato","potatoes","potato","potato",Family.ROOT,Mode.AGE,7,750,"none","vegetable","cooking"),
            vanilla("beetroot","beetroots","beetroot_seeds","beetroot",Family.ROOT,Mode.AGE,3,500,"none","vegetable","cooking"),
            vanilla("nether_wart","nether_wart","nether_wart","nether_wart",Family.ARCANE,Mode.AGE,3,0,"base","potion","herbal"),
            vanilla("cocoa_beans","cocoa","cocoa_beans","cocoa_beans",Family.FRUIT,Mode.AGE,2,0,"none","cooking","herbal"),
            vanilla("sweet_berries","sweet_berry_bush","sweet_berries","sweet_berries",Family.FRUIT,Mode.BERRY,2,0,"restoration","fruit","cooking","herbal"),
            vanilla("glow_berries","cave_vines","glow_berries","glow_berries",Family.FRUIT,Mode.GLOW,0,0,"clarity","fruit","cooking","herbal","potion"),
            vanilla("melon","melon","melon_seeds","melon_slice",Family.FRUIT,Mode.PLACED,0,0,"none","fruit","cooking"),
            vanilla("pumpkin","pumpkin","pumpkin_seeds","pumpkin",Family.FRUIT,Mode.PLACED,0,0,"none","vegetable","cooking"),
            vanilla("sugar_cane","sugar_cane","sugar_cane","sugar_cane",Family.GRAIN,Mode.PLACED,0,0,"none","cooking"),
            vanilla("cactus","cactus","cactus","cactus",Family.OTHER,Mode.PLACED,0,0,"none"),
            vanilla("kelp","kelp","kelp","kelp",Family.LEAF,Mode.PLACED,0,0,"none","cooking"),
            vanilla("bamboo","bamboo","bamboo","bamboo",Family.OTHER,Mode.PLACED,0,0,"none")
    );
    public static final List<Crop> ALL;
    private static final Map<String,Crop> BY_ID,BY_BLOCK,BY_SEED,BY_PRODUCE;
    static {
        var all=new ArrayList<>(VANILLA);all.addAll(FarmCustomCatalog.CROPS);ALL=List.copyOf(all);
        var ids=new LinkedHashMap<String,Crop>();var blocks=new LinkedHashMap<String,Crop>();
        var seeds=new LinkedHashMap<String,Crop>();var produce=new LinkedHashMap<String,Crop>();
        for(var c:ALL){
            if(ids.putIfAbsent(c.id(),c)!=null||blocks.putIfAbsent(c.block(),c)!=null||seeds.putIfAbsent(c.seed(),c)!=null||produce.putIfAbsent(c.produce(),c)!=null)
                throw new IllegalStateException("Duplicate crop identity "+c.id());
        }
        blocks.put("minecraft:cave_vines_plant",ids.get("minecraft:glow_berries"));
        blocks.put("minecraft:kelp_plant",ids.get("minecraft:kelp"));
        BY_ID=Map.copyOf(ids);BY_BLOCK=Map.copyOf(blocks);BY_SEED=Map.copyOf(seeds);BY_PRODUCE=Map.copyOf(produce);
    }
    public static Optional<Crop> crop(String id){return Optional.ofNullable(BY_ID.get(id));}
    public static Optional<Crop> block(String id){return Optional.ofNullable(BY_BLOCK.get(id));}
    public static Optional<Crop> seed(String id){return Optional.ofNullable(BY_SEED.get(id));}
    public static Optional<Crop> ingredient(String id){return Optional.ofNullable(BY_PRODUCE.get(id));}
    public static List<Crop> role(String role){return ALL.stream().filter(c->c.roles().contains(role)).toList();}
}
