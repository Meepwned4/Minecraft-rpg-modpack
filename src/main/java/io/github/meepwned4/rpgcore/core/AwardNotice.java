package io.github.meepwned4.rpgcore.core;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Exact positive deltas and resulting progress from an already committed action. */
public record AwardNotice(List<Gain> gains) {
    public static final int MAX_GAINS = 64;

    public AwardNotice {
        gains = List.copyOf(gains);
        if (gains.isEmpty() || gains.size() > MAX_GAINS
                || gains.stream().map(g -> g.progress().id()).distinct().count() != gains.size())
            throw new IllegalArgumentException("Invalid award notice");
    }

    public static AwardNotice capture(ProgressionStore store, Rules rules, UUID actor, Map<String, Long> applied) {
        return new AwardNotice(applied.entrySet().stream()
                .filter(e -> e.getValue() > 0 && rules.track(e.getKey()).kind().visible())
                .map(e -> {
                    var track = rules.track(e.getKey());
                    long total = store.totalXp(actor, track.id());
                    return new Gain(SkillSnapshot.entry(track, total), e.getValue(), track.level(total - e.getValue()));
                })
                .sorted(Comparator.comparing((Gain gain) -> gain.progress().kind())
                        .thenComparing(Comparator.comparingLong(Gain::xp).reversed())
                        .thenComparing(gain -> gain.progress().id()))
                .toList());
    }

    public record Gain(SkillSnapshot.Entry progress, long xp, int previousLevel) {
        public Gain {
            Objects.requireNonNull(progress);
            if (xp <= 0 || xp > progress.totalXp() || previousLevel < 1 || previousLevel > progress.level())
                throw new IllegalArgumentException("Invalid applied award");
        }
        public boolean leveledUp() { return progress.level() > previousLevel; }
    }
}
