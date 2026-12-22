package io.github.meepwned4.rpgcore.core;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Immutable, actor-agnostic read model for interfaces and network synchronization. */
public record SkillSnapshot(List<Entry> entries) {
    public static final int MAX_ENTRIES = 1024;

    public SkillSnapshot {
        entries = List.copyOf(entries);
        if (entries.size() > MAX_ENTRIES) throw new IllegalArgumentException("Too many tracks");
        if (entries.stream().map(Entry::id).distinct().count() != entries.size())
            throw new IllegalArgumentException("Duplicate track");
    }

    public static SkillSnapshot capture(ProgressionStore store, Rules rules, UUID actor) {
        Objects.requireNonNull(actor);
        return new SkillSnapshot(rules.tracks().values().stream()
                .filter(track -> track.kind().visible())
                .sorted(Comparator.comparing(Track::kind).thenComparing(Track::id))
                .map(track -> entry(track, store.totalXp(actor, track.id()))).toList());
    }

    public static Entry entry(Track track, long totalXp) {
        var p = track.progress(totalXp);
        long into = p.level() == p.maxLevel() ? 0 : p.totalXp() - track.xpForLevel(p.level());
        return new Entry(p.id(), p.kind(), p.level(), p.maxLevel(), p.totalXp(), into, p.xpToNext());
    }

    public record Entry(String id, Track.Kind kind, int level, int maxLevel, long totalXp,
                        long xpIntoLevel, long xpToNext) {
        public Entry {
            Ids.require(id);
            Objects.requireNonNull(kind);
            if (!kind.visible() || maxLevel < 2 || maxLevel > 1000 || level < 1 || level > maxLevel
                    || totalXp < 0 || xpIntoLevel < 0 || xpIntoLevel > totalXp || xpToNext < 0
                    || xpIntoLevel > Long.MAX_VALUE - xpToNext
                    || (level == maxLevel ? xpIntoLevel != 0 || xpToNext != 0 : xpToNext == 0))
                throw new IllegalArgumentException("Invalid track progress: " + id);
        }
        public boolean mastered() { return level == maxLevel; }
        public long xpForLevel() { return xpIntoLevel + xpToNext; }
        public double fraction() { return mastered() ? 1.0 : (double) xpIntoLevel / xpForLevel(); }
    }
}
