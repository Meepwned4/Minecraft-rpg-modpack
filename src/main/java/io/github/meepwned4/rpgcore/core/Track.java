package io.github.meepwned4.rpgcore.core;

import java.util.Arrays;

/** Immutable skill/attribute definition with cached cumulative XP thresholds. */
public final class Track {
    public enum Kind {
        SKILL, ATTRIBUTE, TECHNIQUE;
        public boolean visible() { return this != TECHNIQUE; }
    }

    private final String id;
    private final Kind kind;
    private final long[] thresholds;

    public Track(String id, Kind kind, int maxLevel, long base, long slope, long quadratic) {
        this.id = Ids.require(id);
        this.kind = java.util.Objects.requireNonNull(kind);
        if (maxLevel < 2 || maxLevel > 1000 || base < 100 || slope < 0 || quadratic < 0 ||
                base > 1_000_000_000L || slope > 1_000_000_000L || quadratic > 1_000_000_000L) {
            throw new IllegalArgumentException("Invalid curve for " + id);
        }
        thresholds = new long[maxLevel];
        for (int i = 0; i < maxLevel - 1; i++) {
            // Integer hundredths avoid platform-specific floating-point rounding.
            long cost = (base + slope * i + quadratic * i * i + 50) / 100;
            thresholds[i + 1] = Math.addExact(thresholds[i], cost);
        }
    }

    public String id() { return id; }
    public Kind kind() { return kind; }
    public int maxLevel() { return thresholds.length; }
    public long capXp() { return thresholds[thresholds.length - 1]; }

    public long xpForLevel(int level) {
        if (level < 1 || level > maxLevel()) throw new IllegalArgumentException("Invalid level");
        return thresholds[level - 1];
    }

    public int level(long totalXp) {
        if (totalXp < 0) throw new IllegalArgumentException("Negative experience");
        int index = Arrays.binarySearch(thresholds, totalXp);
        return index >= 0 ? index + 1 : -index - 1;
    }

    public Progress progress(long totalXp) {
        int level = level(totalXp);
        long remaining = level == maxLevel() ? 0 : xpForLevel(level + 1) - totalXp;
        return new Progress(id, kind, level, maxLevel(), totalXp, remaining);
    }

    public record Progress(String id, Kind kind, int level, int maxLevel, long totalXp, long xpToNext) {}
}
