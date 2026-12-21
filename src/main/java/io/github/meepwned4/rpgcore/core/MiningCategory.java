package io.github.meepwned4.rpgcore.core;

import java.util.function.Predicate;

/** Ordered, data-driven harvest categories shared with future NPC adapters. */
public enum MiningCategory {
    RICH_ORE("training_rich_ores", "mine_rich_ore", false),
    ORE("training_ores", "mine_ore", true),
    SELF_DROP_ORE("training_self_drop_ores", "mine_ore", false),
    CRYSTAL("training_crystals", "mine_crystal", true),
    HARD_ROCK("training_hard_rocks", "mine_hard_rock", false),
    SALVAGE_FIXTURE("training_salvage_fixtures", "salvage_fixture", false, "mine_stone"),
    SALVAGE_MASONRY("training_salvage_masonry", "salvage_masonry", false, "mine_stone"),
    SALVAGE_SOFT_MASONRY("training_salvage_soft_masonry", "salvage_soft_masonry", false, "mine_soft_rock"),
    SOFT_ROCK("training_soft_rocks", "mine_soft_rock", false),
    ROCK("training_rocks", "mine_stone", false);

    private static final MiningCategory[] PRIORITY = values();
    private final String tagPath;
    private final String action;
    private final boolean requiresConversion;
    private final String previousMiningAction;

    MiningCategory(String tagPath, String actionPath, boolean requiresConversion) {
        this(tagPath, actionPath, requiresConversion, null);
    }

    MiningCategory(String tagPath, String actionPath, boolean requiresConversion, String previousMiningAction) {
        this.tagPath = tagPath;
        this.action = "rpg_core:" + actionPath;
        this.requiresConversion = requiresConversion;
        this.previousMiningAction = previousMiningAction == null ? null : "rpg_core:" + previousMiningAction;
    }

    public String tagPath() { return tagPath; }
    public String action() { return action; }
    public boolean isSalvage() { return previousMiningAction != null; }
    /** The previous category, used only to respect a world's disabled training actions on upgrade. */
    public String previousMiningAction() { return previousMiningAction; }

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
