package io.github.meepwned4.rpgcore.core;

import java.util.*;
import static io.github.meepwned4.rpgcore.core.FarmCatalog.*;

/** Generated from scripts/farm_catalog.json; custom crops, actual seed and produce IDs. */
public final class FarmCustomCatalog {
    private FarmCustomCatalog(){}
    public static final List<Crop> CROPS=List.of(
        new Crop("rpg_core:barley", "rpg_core:barley_crop", "rpg_core:barley_seeds", "rpg_core:barley", Family.GRAIN, Mode.AGE, 7, 700, 0, Set.of("grain", "cooking"), "none", true),
        new Crop("rpg_core:rye", "rpg_core:rye_crop", "rpg_core:rye_seeds", "rpg_core:rye", Family.GRAIN, Mode.AGE, 7, 650, 0, Set.of("grain", "cooking"), "none", true),
        new Crop("rpg_core:oats", "rpg_core:oats_crop", "rpg_core:oats_seeds", "rpg_core:oats", Family.GRAIN, Mode.AGE, 7, 600, 0, Set.of("grain", "cooking"), "none", true),
        new Crop("rpg_core:rice", "rpg_core:rice_crop", "rpg_core:rice_seeds", "rpg_core:rice", Family.GRAIN, Mode.AGE, 7, 800, 0, Set.of("grain", "cooking"), "none", true),
        new Crop("rpg_core:maize", "rpg_core:maize_crop", "rpg_core:maize_seeds", "rpg_core:maize", Family.GRAIN, Mode.AGE, 7, 850, 0, Set.of("grain", "cooking"), "none", true),
        new Crop("rpg_core:onion", "rpg_core:onion_crop", "rpg_core:onion_seeds", "rpg_core:onion", Family.ROOT, Mode.AGE, 7, 550, 1, Set.of("vegetable", "cooking"), "none", true),
        new Crop("rpg_core:garlic", "rpg_core:garlic_crop", "rpg_core:garlic_seeds", "rpg_core:garlic", Family.ROOT, Mode.AGE, 7, 550, 0, Set.of("vegetable", "spice", "cooking", "herbal"), "purification", true),
        new Crop("rpg_core:cabbage", "rpg_core:cabbage_crop", "rpg_core:cabbage_seeds", "rpg_core:cabbage", Family.LEAF, Mode.AGE, 7, 750, 2, Set.of("vegetable", "cooking"), "none", true),
        new Crop("rpg_core:tomato", "rpg_core:tomato_crop", "rpg_core:tomato_seeds", "rpg_core:tomato", Family.FRUIT, Mode.AGE, 7, 850, 2, Set.of("vegetable", "fruit", "cooking"), "none", true),
        new Crop("rpg_core:turnip", "rpg_core:turnip_crop", "rpg_core:turnip_seeds", "rpg_core:turnip", Family.ROOT, Mode.AGE, 7, 500, 2, Set.of("vegetable", "cooking"), "none", true),
        new Crop("rpg_core:bean", "rpg_core:bean_crop", "rpg_core:bean_seeds", "rpg_core:bean", Family.LEGUME, Mode.AGE, 7, -450, 0, Set.of("legume", "cooking"), "none", true),
        new Crop("rpg_core:pea", "rpg_core:pea_crop", "rpg_core:pea_seeds", "rpg_core:pea", Family.LEGUME, Mode.AGE, 7, -400, 1, Set.of("legume", "cooking"), "none", true),
        new Crop("rpg_core:strawberry", "rpg_core:strawberry_crop", "rpg_core:strawberry_seeds", "rpg_core:strawberry", Family.FRUIT, Mode.AGE, 7, 650, 2, Set.of("fruit", "cooking"), "none", true),
        new Crop("rpg_core:bell_pepper", "rpg_core:bell_pepper_crop", "rpg_core:bell_pepper_seeds", "rpg_core:bell_pepper", Family.FRUIT, Mode.AGE, 7, 800, 2, Set.of("vegetable", "spice", "cooking"), "none", true),
        new Crop("rpg_core:basil", "rpg_core:basil_crop", "rpg_core:basil_seeds", "rpg_core:basil", Family.HERB, Mode.AGE, 7, 450, 0, Set.of("culinary_herb", "cooking", "herbal"), "restoration", true),
        new Crop("rpg_core:mint", "rpg_core:mint_crop", "rpg_core:mint_seeds", "rpg_core:mint", Family.HERB, Mode.AGE, 7, 400, 0, Set.of("culinary_herb", "cooking", "herbal", "potion"), "clarity", true),
        new Crop("rpg_core:thyme", "rpg_core:thyme_crop", "rpg_core:thyme_seeds", "rpg_core:thyme", Family.HERB, Mode.AGE, 7, 400, 0, Set.of("culinary_herb", "cooking", "herbal"), "vigor", true),
        new Crop("rpg_core:chamomile", "rpg_core:chamomile_crop", "rpg_core:chamomile_seeds", "rpg_core:chamomile", Family.HERB, Mode.AGE, 7, 400, 0, Set.of("culinary_herb", "cooking", "herbal", "potion"), "calm", true),
        new Crop("rpg_core:lavender", "rpg_core:lavender_crop", "rpg_core:lavender_seeds", "rpg_core:lavender", Family.HERB, Mode.AGE, 7, 400, 0, Set.of("culinary_herb", "cooking", "herbal", "potion"), "calm", true),
        new Crop("rpg_core:ginger", "rpg_core:ginger_crop", "rpg_core:ginger_seeds", "rpg_core:ginger", Family.ROOT, Mode.AGE, 7, 600, 0, Set.of("spice", "cooking", "herbal", "potion"), "vigor", true),
        new Crop("rpg_core:moonleaf", "rpg_core:moonleaf_crop", "rpg_core:moonleaf_seeds", "rpg_core:moonleaf", Family.ARCANE, Mode.AGE, 7, 650, 0, Set.of("herbal", "potion", "arcane"), "clarity", true),
        new Crop("rpg_core:emberroot", "rpg_core:emberroot_crop", "rpg_core:emberroot_seeds", "rpg_core:emberroot", Family.ARCANE, Mode.AGE, 7, 700, 0, Set.of("herbal", "potion", "arcane"), "heat", true),
        new Crop("rpg_core:frostpetal", "rpg_core:frostpetal_crop", "rpg_core:frostpetal_seeds", "rpg_core:frostpetal", Family.ARCANE, Mode.AGE, 7, 700, 0, Set.of("herbal", "potion", "arcane"), "frost", true),
        new Crop("rpg_core:duskblossom", "rpg_core:duskblossom_crop", "rpg_core:duskblossom_seeds", "rpg_core:duskblossom", Family.ARCANE, Mode.AGE, 7, 650, 0, Set.of("herbal", "potion", "arcane"), "venom", true),
        new Crop("rpg_core:leywort", "rpg_core:leywort_crop", "rpg_core:leywort_seeds", "rpg_core:leywort", Family.ARCANE, Mode.AGE, 7, 700, 0, Set.of("herbal", "potion", "arcane"), "ward", true),
        new Crop("rpg_core:sunbloom", "rpg_core:sunbloom_crop", "rpg_core:sunbloom_seeds", "rpg_core:sunbloom", Family.ARCANE, Mode.AGE, 7, 700, 0, Set.of("herbal", "potion", "arcane"), "restoration", true)
    );
}
