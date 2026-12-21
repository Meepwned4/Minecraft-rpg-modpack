package io.github.meepwned4.rpgcore.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Immutable, actor-independent soft pickaxe proficiency policy, using fixed-point speed multipliers. */
public final class MiningProficiency {
    public static final String TRACK = "rpg_core:mining";
    public static final int FULL_SPEED = 10_000;
    public static final int MAX_TOOLS = 256;
    private final int maxPenaltyPercent;
    private final int fullPenaltyGap;
    private final Map<String, Integer> toolLevels;

    public MiningProficiency(int maxPenaltyPercent, int fullPenaltyGap, Map<String, Integer> toolLevels) {
        if (maxPenaltyPercent < 0 || maxPenaltyPercent > 40 || fullPenaltyGap < 1 || fullPenaltyGap > 1000
                || toolLevels.size() > MAX_TOOLS) {
            throw new IllegalArgumentException("Invalid mining proficiency settings");
        }
        toolLevels.forEach((id, level) -> {
            Ids.require(id);
            if (level == null || level < 1 || level > 1000) throw new IllegalArgumentException("Invalid tool level");
        });
        this.maxPenaltyPercent = maxPenaltyPercent;
        this.fullPenaltyGap = fullPenaltyGap;
        this.toolLevels = Map.copyOf(toolLevels);
    }

    public static MiningProficiency parse(Reader reader) throws IOException {
        var lines = new BufferedReader(reader);
        var tools = new LinkedHashMap<String, Integer>();
        Integer penalty = null, gap = null;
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
            return new MiningProficiency(penalty, gap, tools);
        } catch (IllegalArgumentException e) {
            throw new IOException("Invalid mining proficiency settings", e);
        }
    }

    /** No rules for unknown equipment; never denies a harvest or modifies vanilla tool tiers. */
    public ToolStatus status(Track.Progress progress, String toolId) {
        Integer required = toolLevels.get(toolId);
        if (required == null || progress == null || !TRACK.equals(progress.id()) || progress.kind() != Track.Kind.SKILL) {
            return null;
        }
        int familiarLevel = Math.min(required, progress.maxLevel());
        int deficit = Math.max(0, familiarLevel - progress.level());
        // Round half up in basis points, bounded at 40% speed loss.
        int penalty = (maxPenaltyPercent * 100 * Math.min(deficit, fullPenaltyGap) + fullPenaltyGap / 2) / fullPenaltyGap;
        return new ToolStatus(familiarLevel, FULL_SPEED - penalty);
    }

    public int speedBasisPoints(Track.Progress progress, String toolId) {
        ToolStatus status = status(progress, toolId);
        return status == null ? FULL_SPEED : status.speedBasisPoints();
    }

    /** Small read-only prediction/tooltip payload; server recomputes from authoritative actor progression. */
    public Profile profile(Track.Progress progress) {
        if (progress == null || !TRACK.equals(progress.id()) || progress.kind() != Track.Kind.SKILL) return Profile.EMPTY;
        var statuses = new LinkedHashMap<String, ToolStatus>();
        for (String id : toolLevels.keySet()) statuses.put(id, status(progress, id));
        return new Profile(progress.level(), statuses);
    }

    public record ToolStatus(int familiarLevel, int speedBasisPoints) {
        public ToolStatus {
            if (familiarLevel < 1 || familiarLevel > 1000 || speedBasisPoints < 6000 || speedBasisPoints > FULL_SPEED) {
                throw new IllegalArgumentException("Invalid tool status");
            }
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
                if (level >= status.familiarLevel() && status.speedBasisPoints() != FULL_SPEED) {
                    throw new IllegalArgumentException("Familiar tool cannot have a speed penalty");
                }
            });
            tools = Map.copyOf(tools);
        }
        public int speedBasisPoints(String toolId) {
            ToolStatus status = tools.get(toolId);
            return status == null ? FULL_SPEED : status.speedBasisPoints();
        }
    }
}
