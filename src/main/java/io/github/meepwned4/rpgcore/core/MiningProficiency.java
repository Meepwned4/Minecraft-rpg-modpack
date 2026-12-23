package io.github.meepwned4.rpgcore.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Immutable, actor-independent soft pickaxe proficiency policy, using fixed-point speed multipliers. */
public final class MiningProficiency {
    public static final String TRACK = "rpg_core:mining";
    public static final int FULL_SPEED = 10_000;
    public static final int MAX_TOOLS = 256;
    public static final int MAX_WEAR_PERCENT = 30;
    private final String trackId;
    private final int maxPenaltyPercent;
    private final int maxExtraWearPercent;
    private final int fullPenaltyGap;
    private final Map<String, Integer> toolLevels;

    public MiningProficiency(int maxPenaltyPercent, int fullPenaltyGap, Map<String, Integer> toolLevels) {
        this(maxPenaltyPercent, MAX_WEAR_PERCENT, fullPenaltyGap, toolLevels);
    }

    public MiningProficiency(int maxPenaltyPercent, int maxExtraWearPercent, int fullPenaltyGap,
                             Map<String, Integer> toolLevels) {
        this(TRACK, maxPenaltyPercent, maxExtraWearPercent, fullPenaltyGap, toolLevels);
    }

    private MiningProficiency(String trackId, int maxPenaltyPercent, int maxExtraWearPercent, int fullPenaltyGap,
                              Map<String, Integer> toolLevels) {
        this.trackId = Ids.require(trackId);
        if (maxPenaltyPercent < 0 || maxPenaltyPercent > 40
                || maxExtraWearPercent < 0 || maxExtraWearPercent > MAX_WEAR_PERCENT
                || fullPenaltyGap < 1 || fullPenaltyGap > 1000
                || toolLevels.size() > MAX_TOOLS) {
            throw new IllegalArgumentException("Invalid mining proficiency settings");
        }
        toolLevels.forEach((id, level) -> {
            Ids.require(id);
            if (level == null || level < 1 || level > 1000) throw new IllegalArgumentException("Invalid tool level");
        });
        this.maxPenaltyPercent = maxPenaltyPercent;
        this.maxExtraWearPercent = maxExtraWearPercent;
        this.fullPenaltyGap = fullPenaltyGap;
        this.toolLevels = Map.copyOf(toolLevels);
    }

    public static MiningProficiency parse(Reader reader) throws IOException {
        return parse(reader, TRACK);
    }

    /** Same bounded soft-proficiency calculation, scoped to a different skill. */
    public static MiningProficiency parse(Reader reader, String trackId) throws IOException {
        var lines = new BufferedReader(reader);
        var tools = new LinkedHashMap<String, Integer>();
        Integer penalty = null, gap = null, wear = null;
        boolean version = false;
        int number = 0;
        String line;
        while ((line = lines.readLine()) != null) {
            number++;
            line = line.split("#", 2)[0].strip();
            if (line.isEmpty()) continue;
            String[] words = line.split("\\s+");
            try {
                if (!version) {
                    if (!line.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                    version = true;
                    continue;
                }
                switch (words[0]) {
                    case "max_speed_penalty_percent" -> {
                        if (words.length != 2 || penalty != null) throw new IllegalArgumentException("Invalid or duplicate penalty");
                        penalty = Integer.parseInt(words[1]);
                    }
                    case "max_extra_wear_percent" -> {
                        if (words.length != 2 || wear != null) throw new IllegalArgumentException("Invalid or duplicate wear penalty");
                        wear = Integer.parseInt(words[1]);
                    }
                    case "full_penalty_level_gap" -> {
                        if (words.length != 2 || gap != null) throw new IllegalArgumentException("Invalid or duplicate level gap");
                        gap = Integer.parseInt(words[1]);
                    }
                    case "tool" -> {
                        if (words.length != 3 || tools.size() >= MAX_TOOLS
                                || tools.putIfAbsent(Ids.require(words[1]), Integer.parseInt(words[2])) != null) {
                            throw new IllegalArgumentException("Invalid or duplicate tool");
                        }
                    }
                    default -> throw new IllegalArgumentException("Unknown directive");
                }
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid mining proficiency at line " + number + ": " + e.getMessage(), e);
            }
        }
        if (!version || penalty == null || gap == null) throw new IOException("Missing mining proficiency settings");
        try {
            // Existing world files have no wear directive. Preserve their
            // original speed settings and use the approved default for wear.
            return new MiningProficiency(trackId, penalty, wear == null ? MAX_WEAR_PERCENT : wear, gap, tools);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid mining proficiency settings", e);
        }
    }

    public boolean configures(String item) { return toolLevels.containsKey(item) || toolLevels.containsKey(Smithing.proficiencyItem(item)); }

    private Integer familiarLevel(Track.Progress progress, String toolId) {
        Integer required = toolLevels.getOrDefault(toolId, toolLevels.get(Smithing.proficiencyItem(toolId)));
        if (required == null || progress == null || !trackId.equals(progress.id()) || progress.kind() != Track.Kind.SKILL) {
            return null;
        }
        return Math.min(required, progress.maxLevel());
    }

    private int speedAt(int level, int familiarLevel) {
        return FULL_SPEED - penaltyAt(maxPenaltyPercent, level, familiarLevel);
    }

    private int penaltyAt(int maxPercent, int level, int familiarLevel) {
        int deficit = Math.max(0, familiarLevel - level);
        // Round half up in basis points, using the same proficiency deficit for both effects.
        return (maxPercent * 100 * Math.min(deficit, fullPenaltyGap) + fullPenaltyGap / 2) / fullPenaltyGap;
    }

    public int extraWearBasisPoints(Track.Progress progress, String toolId) {
        Integer required = familiarLevel(progress, toolId);
        return required == null ? 0 : penaltyAt(maxExtraWearPercent, progress.level(), required);
    }

    /** No rules for unknown equipment; never denies a harvest or modifies vanilla tool tiers. */
    public ToolStatus status(Track.Progress progress, String toolId) {
        Integer required = familiarLevel(progress, toolId);
        if (required == null) return null;
        int current = speedAt(progress.level(), required);
        int wear = penaltyAt(maxExtraWearPercent, progress.level(), required);
        if (current == FULL_SPEED) return new ToolStatus(required, current, 0, current, wear);
        // Find the first future level that actually changes the fixed-point
        // multiplier, including capped plateaus and rounding in custom rules.
        int low = progress.level() + 1, high = required;
        while (low < high) {
            int mid = low + (high - low) / 2;
            if (speedAt(mid, required) > current) high = mid;
            else low = mid + 1;
        }
        return new ToolStatus(required, current, low, speedAt(low, required), wear);
    }

    public int speedBasisPoints(Track.Progress progress, String toolId) {
        Integer required = familiarLevel(progress, toolId);
        return required == null ? FULL_SPEED : speedAt(progress.level(), required);
    }

    public static String speedLabel(int basisPoints) {
        return String.format(Locale.ROOT, "%.2f%%", basisPoints / 100.0);
    }

    /** Small read-only prediction/tooltip payload; server recomputes from authoritative actor progression. */
    public Profile profile(Track.Progress progress) {
        if (progress == null || !trackId.equals(progress.id()) || progress.kind() != Track.Kind.SKILL) return Profile.EMPTY;
        var statuses = new LinkedHashMap<String, ToolStatus>();
        for (String id : toolLevels.keySet()) statuses.put(id, status(progress, id));
        return new Profile(progress.level(), statuses);
    }

    public record ToolStatus(int familiarLevel, int speedBasisPoints, int nextImprovementLevel,
                             int nextSpeedBasisPoints, int extraWearBasisPoints) {
        public ToolStatus {
            if (familiarLevel < 1 || familiarLevel > 1000 || speedBasisPoints < 6000 || speedBasisPoints > FULL_SPEED
                    || nextSpeedBasisPoints < speedBasisPoints || nextSpeedBasisPoints > FULL_SPEED
                    || extraWearBasisPoints < 0 || extraWearBasisPoints > MAX_WEAR_PERCENT * 100
                    || (speedBasisPoints == FULL_SPEED
                        ? nextImprovementLevel != 0 || nextSpeedBasisPoints != FULL_SPEED
                        : nextImprovementLevel < 2 || nextImprovementLevel > familiarLevel
                            || nextSpeedBasisPoints <= speedBasisPoints)) {
                throw new IllegalArgumentException("Invalid tool status");
            }
        }
        public boolean fullSpeed() { return speedBasisPoints == FULL_SPEED; }
        public String wearLabel() {
            return "Extra wear: +" + speedLabel(extraWearBasisPoints);
        }
        public String nextLabel() {
            return fullSpeed() ? "No speed penalty" : "Next Lv. " + nextImprovementLevel + ": " + speedLabel(nextSpeedBasisPoints);
        }
    }

    public record Profile(int level, Map<String, ToolStatus> tools) {
        public static final Profile EMPTY = new Profile(0, Map.of());
        public Profile {
            Objects.requireNonNull(tools);
            if (level < 0 || level > 1000 || tools.size() > MAX_TOOLS || (level == 0 && !tools.isEmpty())) {
                throw new IllegalArgumentException("Invalid proficiency profile");
            }
            tools.forEach((id, status) -> {
                Ids.require(id);
                Objects.requireNonNull(status);
                if ((!status.fullSpeed() && level >= status.nextImprovementLevel())
                        || (level >= status.familiarLevel() && (!status.fullSpeed() || status.extraWearBasisPoints() != 0))) {
                    throw new IllegalArgumentException("Invalid improvement relative to Mining level");
                }
            });
            tools = Map.copyOf(tools);
        }
        /** Stable ordering by familiarity level and item ID for menus and diagnostics. */
        public List<Map.Entry<String, ToolStatus>> orderedTools() {
            return tools.entrySet().stream().sorted(Comparator
                    .comparingInt((Map.Entry<String, ToolStatus> e) -> e.getValue().familiarLevel())
                    .thenComparing(Map.Entry::getKey)).toList();
        }

        public ToolStatus statusFor(String toolId) { return tools.getOrDefault(toolId, tools.get(Smithing.proficiencyItem(toolId))); }

        public int speedBasisPoints(String toolId) {
            ToolStatus status = statusFor(toolId);
            return status == null ? FULL_SPEED : status.speedBasisPoints();
        }
    }
}
