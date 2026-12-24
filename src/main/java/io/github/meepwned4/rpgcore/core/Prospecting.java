package io.github.meepwned4.rpgcore.core;

import java.util.*;

/** Bounded estimates for exposed-deposit assessment; ProspectingSearch handles live host-rock discovery. */
public final class Prospecting {
    public static final String TRACK = "rpg_core:prospecting";
    public static final String ACTION = "rpg_core:survey_deposit";
    public static final int MAX_TIER = 4;
    private Prospecting() {}
    public static int tier(Track.Progress progress) {
        if (progress == null || !TRACK.equals(progress.id()) || progress.kind() != Track.Kind.SKILL) return 0;
        if (progress.maxLevel() < 2 || progress.level() < 1 || progress.level() > progress.maxLevel())
            throw new IllegalArgumentException("Invalid Prospecting progress");
        return 1 + Math.min(MAX_TIER - 1, 4 * (progress.level() - 1) / progress.maxLevel());
    }
    public record Estimate(int lower, int upper) {
        public Estimate {
            if (lower < 0 || upper < lower || upper > Geology.SCALE)
                throw new IllegalArgumentException("Invalid estimate");
        }
        public String label() {
            return MiningProficiency.speedLabel(lower) + "–" + MiningProficiency.speedLabel(upper);
        }
    }
    public record Report(int tier, String material, Estimate purity, Estimate stability, Estimate affinity,
                         Map<String, Optional<Estimate>> secondaries, Map<String, Estimate> environment) {
        public Report {
            if (tier < 1 || tier > MAX_TIER) throw new IllegalArgumentException("Invalid survey tier");
            Ids.require(material);
            Objects.requireNonNull(purity); Objects.requireNonNull(stability); Objects.requireNonNull(affinity);
            secondaries = Collections.unmodifiableMap(new TreeMap<>(secondaries));
            environment = Collections.unmodifiableMap(new TreeMap<>(environment));
        }
    }
    public static Report survey(GeologicalEnvironment.Assessment assessment, int tier) {
        if (tier < 1 || tier > MAX_TIER) throw new IllegalArgumentException("Invalid survey tier");
        var d = assessment.deposit();
        int band = switch (tier) { case 1 -> 2500; case 2 -> 1500; case 3 -> 1000; default -> 500; };
        var secondary = new TreeMap<String, Optional<Estimate>>();
        // Every surveyor gets a rough percentage; experience refines the estimate.
        int traceBand = switch (tier) { case 1 -> 250; case 2 -> 100; case 3 -> 50; default -> 25; };
        d.secondary().forEach((id, amount) ->
                secondary.put(id, Optional.of(estimate(amount, traceBand))));
        var environment = new TreeMap<String, Estimate>();
        // Risk indications available to all surveyors, not hidden until mastery.
        var conditions = assessment.conditions();
        environment.put("Geothermal potential", estimate(conditions.volcanic(), band));
        environment.put("Corruption", estimate(conditions.corruption(), band));
        if (tier >= 3) {
            environment.put("Pressure", estimate(conditions.pressure(), band));
            environment.put("Ley strength", estimate(conditions.ley(), band));
        }
        return new Report(tier, d.key().material(), estimate(d.purity(), band), estimate(d.stability(), band),
                estimate(d.magicalAffinity(), band), secondary, environment);
    }
    private static Estimate estimate(int value, int band) {
        int lower = value / band * band;
        return new Estimate(lower, Math.min(Geology.SCALE, lower + band));
    }
}
