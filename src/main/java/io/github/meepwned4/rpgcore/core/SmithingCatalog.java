package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Generated from scripts/material_catalog.json by generate-smithing-content.py. */
public final class SmithingCatalog {
    private SmithingCatalog() {}
    public record Metal(String id, String raw, String ingot, int color) {
        public String material() { return "rpg_core:" + id; }
        public MaterialProperties.Properties properties() { return MaterialProperties.BY_MATERIAL.get(material()); }
        public String product(Smithing.Form form) { return "rpg_core:forged_" + id + "_" + form.suffix(); }
    }
    public record Alloy(String metal, Map<String,Integer> ingredients, int count) {
        public Alloy { ingredients = Map.copyOf(ingredients); }
    }
    public static final List<Metal> METALS = List.of(
        new Metal("copper", "minecraft:raw_copper", "minecraft:copper_ingot", 0xda9061),
        new Metal("iron", "minecraft:raw_iron", "minecraft:iron_ingot", 0xc5c4c7),
        new Metal("gold", "minecraft:raw_gold", "minecraft:gold_ingot", 0xf6cf56),
        new Metal("tin", "rpg_core:raw_tin", "rpg_core:tin_ingot", 0xbcc8c2),
        new Metal("zinc", "rpg_core:raw_zinc", "rpg_core:zinc_ingot", 0x8ab3ab),
        new Metal("lead", "rpg_core:raw_lead", "rpg_core:lead_ingot", 0x646b92),
        new Metal("nickel", "rpg_core:raw_nickel", "rpg_core:nickel_ingot", 0x94ac70),
        new Metal("silver", "rpg_core:raw_silver", "rpg_core:silver_ingot", 0xd5e5ed),
        new Metal("cobalt", "rpg_core:raw_cobalt", "rpg_core:cobalt_ingot", 0x537cda),
        new Metal("manganese", "rpg_core:raw_manganese", "rpg_core:manganese_ingot", 0x986982),
        new Metal("chromium", "rpg_core:raw_chromium", "rpg_core:chromium_ingot", 0x779cae),
        new Metal("tungsten", "rpg_core:raw_tungsten", "rpg_core:tungsten_ingot", 0x6c7480),
        new Metal("platinum", "rpg_core:raw_platinum", "rpg_core:platinum_ingot", 0xc5b7da),
        new Metal("titanium", "rpg_core:raw_titanium", "rpg_core:titanium_ingot", 0x9db5c9),
        new Metal("bismuth", "rpg_core:raw_bismuth", "rpg_core:bismuth_ingot", 0xa789c9),
        new Metal("veyral", "rpg_core:raw_veyral", "rpg_core:veyral_ingot", 0x56c7e9),
        new Metal("hushmetal", "rpg_core:raw_hushmetal", "rpg_core:hushmetal_ingot", 0x45586d),
        new Metal("aethral", "rpg_core:raw_aethral", "rpg_core:aethral_ingot", 0xc78cf5),
        new Metal("emberite", "rpg_core:raw_emberite", "rpg_core:emberite_ingot", 0xed673f),
        new Metal("bronze", null, "rpg_core:bronze_ingot", 0xc89150),
        new Metal("brass", null, "rpg_core:brass_ingot", 0xd9bc5e),
        new Metal("steel", null, "rpg_core:steel_ingot", 0x9aa4b0),
        new Metal("high_carbon_steel", null, "rpg_core:high_carbon_steel_ingot", 0x758291),
        new Metal("nickel_steel", null, "rpg_core:nickel_steel_ingot", 0x9facaa),
        new Metal("chromium_steel", null, "rpg_core:chromium_steel_ingot", 0xb3c6d7),
        new Metal("manganese_steel", null, "rpg_core:manganese_steel_ingot", 0xa990aa),
        new Metal("tungsten_steel", null, "rpg_core:tungsten_steel_ingot", 0x5d7289),
        new Metal("titanium_alloy", null, "rpg_core:titanium_alloy_ingot", 0xc9d6de),
        new Metal("electrum", null, "rpg_core:electrum_ingot", 0xe0d18a),
        new Metal("nickel_silver", null, "rpg_core:nickel_silver_ingot", 0xc1c8ba),
        new Metal("spellsteel", null, "rpg_core:spellsteel_ingot", 0x62adc8),
        new Metal("wardsteel", null, "rpg_core:wardsteel_ingot", 0x626d83),
        new Metal("aethral_bronze", null, "rpg_core:aethral_bronze_ingot", 0xcb97d7),
        new Metal("embersteel", null, "rpg_core:embersteel_ingot", 0xc65e48),
        new Metal("netherite", null, "minecraft:netherite_ingot", 0x78717f)
    );
    public static final List<Alloy> ALLOYS = List.of(
        new Alloy("bronze", Map.ofEntries(Map.entry("minecraft:copper_ingot", 2), Map.entry("rpg_core:tin_ingot", 1)), 3),
        new Alloy("brass", Map.ofEntries(Map.entry("minecraft:copper_ingot", 1), Map.entry("rpg_core:zinc_ingot", 1)), 2),
        new Alloy("steel", Map.ofEntries(Map.entry("minecraft:iron_ingot", 1), Map.entry("rpg_core:graphite", 1)), 1),
        new Alloy("high_carbon_steel", Map.ofEntries(Map.entry("rpg_core:graphite", 1), Map.entry("rpg_core:steel_ingot", 1)), 1),
        new Alloy("nickel_steel", Map.ofEntries(Map.entry("rpg_core:nickel_ingot", 1), Map.entry("rpg_core:steel_ingot", 1)), 2),
        new Alloy("chromium_steel", Map.ofEntries(Map.entry("rpg_core:chromium_ingot", 1), Map.entry("rpg_core:steel_ingot", 1)), 2),
        new Alloy("manganese_steel", Map.ofEntries(Map.entry("rpg_core:manganese_ingot", 1), Map.entry("rpg_core:steel_ingot", 1)), 2),
        new Alloy("tungsten_steel", Map.ofEntries(Map.entry("rpg_core:steel_ingot", 1), Map.entry("rpg_core:tungsten_ingot", 1)), 2),
        new Alloy("titanium_alloy", Map.ofEntries(Map.entry("rpg_core:nickel_ingot", 1), Map.entry("rpg_core:titanium_ingot", 1)), 2),
        new Alloy("electrum", Map.ofEntries(Map.entry("minecraft:gold_ingot", 1), Map.entry("rpg_core:silver_ingot", 1)), 2),
        new Alloy("nickel_silver", Map.ofEntries(Map.entry("minecraft:copper_ingot", 1), Map.entry("rpg_core:nickel_ingot", 1), Map.entry("rpg_core:zinc_ingot", 1)), 3),
        new Alloy("spellsteel", Map.ofEntries(Map.entry("rpg_core:steel_ingot", 1), Map.entry("rpg_core:veyral_ingot", 1)), 2),
        new Alloy("wardsteel", Map.ofEntries(Map.entry("rpg_core:hushmetal_ingot", 1), Map.entry("rpg_core:steel_ingot", 1)), 2),
        new Alloy("aethral_bronze", Map.ofEntries(Map.entry("rpg_core:aethral_ingot", 1), Map.entry("rpg_core:bronze_ingot", 1)), 2),
        new Alloy("embersteel", Map.ofEntries(Map.entry("rpg_core:emberite_ingot", 1), Map.entry("rpg_core:steel_ingot", 1)), 2),
        new Alloy("netherite", Map.ofEntries(Map.entry("minecraft:gold_ingot", 4), Map.entry("minecraft:netherite_scrap", 4)), 1)
    );
}
