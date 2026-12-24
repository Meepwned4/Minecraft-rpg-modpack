package io.github.meepwned4.rpgcore.core;

import java.util.*;
import static io.github.meepwned4.rpgcore.core.Herbalism.*;

/** Generated from the canonical crop/tree catalogs and herbal preparation rules. */
public final class HerbalCatalog {
    private HerbalCatalog(){}
    public static final List<Source> SOURCES=List.of(
        new Source("rpg_core:garlic", "Garlic", "purification", "rpg_core:garlic_wild", "rpg_core:herb_garlic_powder", "rpg_core:herb_garlic_extract"),
        new Source("rpg_core:basil", "Basil", "restoration", "rpg_core:basil_wild", "rpg_core:herb_basil_powder", "rpg_core:herb_basil_extract"),
        new Source("rpg_core:mint", "Mint", "clarity", "rpg_core:mint_wild", "rpg_core:herb_mint_powder", "rpg_core:herb_mint_extract"),
        new Source("rpg_core:thyme", "Thyme", "vigor", "rpg_core:thyme_wild", "rpg_core:herb_thyme_powder", "rpg_core:herb_thyme_extract"),
        new Source("rpg_core:chamomile", "Chamomile", "calm", "rpg_core:chamomile_wild", "rpg_core:herb_chamomile_powder", "rpg_core:herb_chamomile_extract"),
        new Source("rpg_core:lavender", "Lavender", "calm", "rpg_core:lavender_wild", "rpg_core:herb_lavender_powder", "rpg_core:herb_lavender_extract"),
        new Source("rpg_core:ginger", "Ginger", "vigor", "rpg_core:ginger_wild", "rpg_core:herb_ginger_powder", "rpg_core:herb_ginger_extract"),
        new Source("rpg_core:moonleaf", "Moonleaf", "clarity", "rpg_core:moonleaf_wild", "rpg_core:herb_moonleaf_powder", "rpg_core:herb_moonleaf_extract"),
        new Source("rpg_core:emberroot", "Emberroot", "heat", "rpg_core:emberroot_wild", "rpg_core:herb_emberroot_powder", "rpg_core:herb_emberroot_extract"),
        new Source("rpg_core:frostpetal", "Frostpetal", "frost", "rpg_core:frostpetal_wild", "rpg_core:herb_frostpetal_powder", "rpg_core:herb_frostpetal_extract"),
        new Source("rpg_core:duskblossom", "Duskblossom", "venom", "rpg_core:duskblossom_wild", "rpg_core:herb_duskblossom_powder", "rpg_core:herb_duskblossom_extract"),
        new Source("rpg_core:leywort", "Leywort", "ward", "rpg_core:leywort_wild", "rpg_core:herb_leywort_powder", "rpg_core:herb_leywort_extract"),
        new Source("rpg_core:sunbloom", "Sunbloom", "restoration", "rpg_core:sunbloom_wild", "rpg_core:herb_sunbloom_powder", "rpg_core:herb_sunbloom_extract"),
        new Source("minecraft:nether_wart", "Nether Wart", "base", null, "rpg_core:herb_nether_wart_powder", "rpg_core:herb_nether_wart_extract"),
        new Source("minecraft:cocoa_beans", "Cocoa", "neutral", null, "rpg_core:herb_cocoa_beans_powder", "rpg_core:herb_cocoa_beans_extract"),
        new Source("minecraft:sweet_berries", "Sweet Berry", "restoration", null, "rpg_core:herb_sweet_berries_powder", "rpg_core:herb_sweet_berries_extract"),
        new Source("minecraft:glow_berries", "Glow Berry", "clarity", null, "rpg_core:herb_glow_berries_powder", "rpg_core:herb_glow_berries_extract"),
        new Source("rpg_core:leywood_resin", "Leywood Resin", "conduction", null, "rpg_core:herb_leywood_resin_powder", "rpg_core:herb_leywood_resin_extract"),
        new Source("rpg_core:aetherbloom_resin", "Aetherbloom Resin", "capacity", null, "rpg_core:herb_aetherbloom_resin_powder", "rpg_core:herb_aetherbloom_resin_extract"),
        new Source("rpg_core:hushwood_resin", "Hushwood Resin", "suppression", null, "rpg_core:herb_hushwood_resin_powder", "rpg_core:herb_hushwood_resin_extract"),
        new Source("rpg_core:emberbark_resin", "Emberbark Resin", "heat", null, "rpg_core:herb_emberbark_resin_powder", "rpg_core:herb_emberbark_resin_extract"),
        new Source("rpg_core:moonwillow_resin", "Moonwillow Resin", "resonance", null, "rpg_core:herb_moonwillow_resin_powder", "rpg_core:herb_moonwillow_resin_extract"),
        new Source("rpg_core:blightwood_resin", "Blightwood Resin", "corruption", null, "rpg_core:herb_blightwood_resin_powder", "rpg_core:herb_blightwood_resin_extract")
    );
    public static final List<Recipe> RECIPES;
    private static final Map<String,Recipe> IDS,PRODUCTS;
    private static final Map<String,Source> WILD,RAW;
    private static final Set<String> INPUT_ITEMS;
    private static Ingredient ingredient(String item,String label,int count,boolean graded){return new Ingredient(item,label,count,graded);}
    static {
        var recipes=new ArrayList<Recipe>();var wild=new LinkedHashMap<String,Source>();var raw=new LinkedHashMap<String,Source>();
        for(var s:SOURCES){
            if(raw.putIfAbsent(s.raw(),s)!=null||s.wildBlock()!=null&&wild.putIfAbsent(s.wildBlock(),s)!=null)throw new IllegalStateException("Duplicate source "+s.raw());
            recipes.add(new Recipe(s.powder(),s.label()+" Powder",Method.PREPARE,s.powder(),
                    List.of(ingredient(s.raw(),s.label(),1,true)),null,s.affinity(),Remedy.NONE));
            recipes.add(new Recipe(s.extract(),s.label()+" Extract",Method.EXTRACT,s.extract(),
                    List.of(ingredient(s.powder(),s.label()+" Powder",2,true),ingredient("minecraft:water_bucket","Water bucket",1,false),
                            ingredient("minecraft:glass_bottle","Glass bottle",1,false)),"minecraft:bucket",s.affinity(),Remedy.NONE));
        }
        recipes.add(new Recipe("rpg_core:field_poultice","Field Poultice",Method.COMPOUND,"rpg_core:field_poultice",List.of(ingredient("rpg_core:herb_basil_powder", "Basil Powder",1,true),ingredient("rpg_core:herb_chamomile_extract", "Chamomile Extract",1,true),ingredient("minecraft:string","String",1,false)),"minecraft:glass_bottle","heal",Remedy.HEAL));
        recipes.add(new Recipe("rpg_core:herbal_antidote","Herbal Antidote",Method.COMPOUND,"rpg_core:herbal_antidote",List.of(ingredient("rpg_core:herb_garlic_powder", "Garlic Powder",1,true),ingredient("rpg_core:herb_ginger_extract", "Ginger Extract",1,true),ingredient("minecraft:honeycomb","Honeycomb",1,false)),"minecraft:glass_bottle","cleanse",Remedy.CLEANSE));
        recipes.add(new Recipe("rpg_core:cooling_salve","Cooling Salve",Method.COMPOUND,"rpg_core:cooling_salve",List.of(ingredient("rpg_core:herb_mint_powder", "Mint Powder",1,true),ingredient("rpg_core:herb_lavender_extract", "Lavender Extract",1,true),ingredient("minecraft:honeycomb","Honeycomb",1,false)),"minecraft:glass_bottle","extinguish",Remedy.EXTINGUISH));
        Set<String> inputs=new HashSet<>();var ids=new LinkedHashMap<String,Recipe>();var products=new LinkedHashMap<String,Recipe>();
        for(var r:recipes){
            if(ids.putIfAbsent(r.id(),r)!=null||products.putIfAbsent(r.output(),r)!=null)throw new IllegalStateException("Duplicate herbal recipe "+r.id());
            r.ingredients().forEach(i->inputs.add(i.item()));
        }
        RECIPES=List.copyOf(recipes);IDS=Map.copyOf(ids);PRODUCTS=Map.copyOf(products);INPUT_ITEMS=Set.copyOf(inputs);WILD=Map.copyOf(wild);RAW=Map.copyOf(raw);
    }
    public static Optional<Recipe> recipe(String id){return Optional.ofNullable(IDS.get(id));}
    public static Optional<Recipe> product(String id){return Optional.ofNullable(PRODUCTS.get(id));}
    public static Optional<Source> wild(String block){return Optional.ofNullable(WILD.get(block));}
    public static Optional<Source> raw(String item){return Optional.ofNullable(RAW.get(item));}
    public static boolean accepts(String item){return INPUT_ITEMS.contains(item);}
}
