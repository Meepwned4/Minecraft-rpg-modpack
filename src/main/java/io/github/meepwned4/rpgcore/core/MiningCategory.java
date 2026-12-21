package io.github.meepwned4.rpgcore.core;

import java.util.function.Predicate;

/** Ordered, data-driven harvest categories shared with future NPC adapters. */
public enum MiningCategory {
    RICH_ORE("training_rich_ores", "mine_rich_ore", false),
    ORE("training_ores", "mine_ore", true),
    SELF_DROP_ORE("training_self_drop_ores", "mine_ore", false),
    CRYSTAL("training_crystals", "mine_crystal", true),
    HARD_ROCK("training_hard_rocks", "mine_hard_rock", false),
    SOFT_ROCK("training_soft_rocks", "mine_soft_rock", false),
    ROCK("training_rocks", "mine_stone", false);

    private static final MiningCategory[] PRIORITY = values();
    private final String tagPath;
    private final String action;
    private final boolean requiresConversion;

    MiningCategory(String tagPath, String actionPath, boolean requiresConversion) {
        this.tagPath = tagPath;
        this.action = "rpg_core:" + actionPath;
        this.requiresConversion = requiresConversion;
    }

    public String tagPath() { return tagPath; }
    public String action() { return action; }

    /** Specific resource categories take precedence over common rock tags. */
    public static MiningCategory classify(Predicate<MiningCategory> inTag) {
        for (var category : PRIORITY) if (inTag.test(category)) return category;
        return null;
    }

    /** Traditional ores and crystal clusters must yield resources rather than themselves. */
    public boolean acceptsDrops(boolean hasResource, boolean hasSelfDrop) {
        return hasResource && (!requiresConversion || !hasSelfDrop);
    }
}
