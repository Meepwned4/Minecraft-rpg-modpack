package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Generated from scripts/magic_tree_catalog.json. Stable ordering is the forestry mask ABI. */
public final class MagicTreeCatalog {
    private MagicTreeCatalog() {}
    public record Tree(String id, String role, MaterialProperties.Properties properties, MaterialTraits traits, String rule, int light) {
        public String timber() { return "rpg_core:" + id + "_timber"; }
        public String resin() { return "rpg_core:" + id + "_resin"; }
        public List<String> timberForms() { return List.of(id + "_log", id + "_wood", "stripped_" + id + "_log", "stripped_" + id + "_wood"); }
    }
    public static final List<Tree> TREES = List.of(
        new Tree("leywood", "Arcane conduction", new MaterialProperties.Properties(6, 7, 5, 4, 10, 5, 0), new MaterialTraits(9000, 17), "species leywood 8900 6 7 5 3200 2200", 4),
        new Tree("aetherbloom", "Mana capacity", new MaterialProperties.Properties(4, 5, 3, 3, 7, 10, 1), new MaterialTraits(10000, 32), "species aetherbloom 9000 4 8 3 2800 2600", 5),
        new Tree("hushwood", "Arcane suppression", new MaterialProperties.Properties(8, 8, 8, 6, 0, 1, 10), new MaterialTraits(0, 0), "species hushwood 9200 8 3 8 3800 1600", 0),
        new Tree("emberbark", "Heat-resistant timber", new MaterialProperties.Properties(7, 7, 6, 10, 4, 6, 1), new MaterialTraits(7000, 4), "species emberbark 9000 7 4 6 3700 2000", 4),
        new Tree("moonwillow", "Resonance and flexibility", new MaterialProperties.Properties(3, 6, 2, 3, 9, 6, 1), new MaterialTraits(8000, 16), "species moonwillow 8700 3 10 2 3000 1800", 3),
        new Tree("blightwood", "Corrupted arcane stock", new MaterialProperties.Properties(6, 7, 5, 5, 8, 8, 2), new MaterialTraits(9000, 2), "species blightwood 8500 6 5 5 3400 2400", 2)
    );
    public static Optional<Tree> forTimber(String id) { return TREES.stream().filter(t -> t.timber().equals(id)).findFirst(); }
    public static Optional<Tree> forItem(String id) {
        return TREES.stream().filter(t -> t.resin().equals(id) || id.equals("rpg_core:" + t.id() + "_planks")
                || t.timberForms().stream().anyMatch(form -> id.equals("rpg_core:" + form))).findFirst();
    }
}
