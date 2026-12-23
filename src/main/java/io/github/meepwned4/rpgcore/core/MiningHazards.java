package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Reversible, deterministic environmental exposure. No block collapse or random damage. */
public final class MiningHazards {
    public enum Type { DUST, HEAT, CORRUPTION }
    public record Exposure(Type type, int ticks) {
        public Exposure {
            Objects.requireNonNull(type);
            if (ticks < 1 || ticks > 200) throw new IllegalArgumentException("Invalid hazard duration");
        }
    }
    private final boolean enabled;
    private final int stability, heat, corruption, maxTicks, masteryMitigation, preciseMitigation, practiceMitigation;
    private MiningHazards(boolean enabled, int stability, int heat, int corruption, int maxTicks,
                          int masteryMitigation, int preciseMitigation, int practiceMitigation) {
        this.enabled = enabled; this.stability = stability; this.heat = heat; this.corruption = corruption;
        this.maxTicks = maxTicks; this.masteryMitigation = masteryMitigation;
        this.preciseMitigation = preciseMitigation; this.practiceMitigation = practiceMitigation;
    }
    public boolean enabled() { return enabled; }
    public static MiningHazards parse(Reader input) throws IOException {
        var reader = new BufferedReader(input);
        boolean version = false, enabled = false;
        int stability = 2500, heat = 8000, corruption = 8000, ticks = 100, mastery = 2000, precise = 1000, familiarity = 500;
        Set<String> seen = new HashSet<>();
        for (String line; (line = reader.readLine()) != null;) {
            line = line.split("#", 2)[0].strip();
            if (line.isEmpty()) continue;
            try {
                if (!version) {
                    if (!line.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                    version = true; continue;
                }
                String[] f = line.split("\\s+");
                if (!seen.add(f[0])) throw new IllegalArgumentException("Duplicate directive");
                switch (f[0]) {
                    case "enabled" -> {
                        if (f.length != 2 || !f[1].equals("true") && !f[1].equals("false"))
                            throw new IllegalArgumentException("Invalid boolean");
                        enabled = Boolean.parseBoolean(f[1]);
                    }
                    case "thresholds" -> {
                        if (f.length != 4) throw new IllegalArgumentException("Expected three thresholds");
                        stability = Integer.parseInt(f[1]); heat = Integer.parseInt(f[2]); corruption = Integer.parseInt(f[3]);
                        fraction(stability); fraction(heat); fraction(corruption);
                    }
                    case "max_ticks" -> {
                        if (f.length != 2) throw new IllegalArgumentException("Expected duration");
                        ticks = Integer.parseInt(f[1]);
                        if (ticks < 1 || ticks > 200) throw new IllegalArgumentException("Duration must be 1..200 ticks");
                    }
                    case "mitigation" -> {
                        if (f.length != 4) throw new IllegalArgumentException("Expected mastery, precise, practice");
                        mastery = Integer.parseInt(f[1]); precise = Integer.parseInt(f[2]); familiarity = Integer.parseInt(f[3]);
                        fraction(mastery); fraction(precise); fraction(familiarity);
                    }
                    default -> throw new IllegalArgumentException("Unknown hazard directive");
                }
            } catch (IllegalArgumentException e) { throw new IOException("Invalid mining hazard rules", e); }
        }
        if (!version) throw new IOException("Missing hazard version");
        return new MiningHazards(enabled, stability, heat, corruption, ticks, mastery, precise, familiarity);
    }
    /** Raw danger flags can be communicated before extraction, even at low survey skill. */
    public Set<Type> warnings(GeologicalEnvironment.Assessment assessment) {
        var risks = risks(assessment);
        var result = EnumSet.noneOf(Type.class);
        risks.forEach((type, risk) -> { if (risk > 0) result.add(type); });
        return Collections.unmodifiableSet(result);
    }
    private Map<Type, Integer> risks(GeologicalEnvironment.Assessment a) {
        if (!enabled) return Map.of();
        return Map.of(Type.DUST, Math.max(0, stability - a.deposit().stability()),
                Type.HEAT, Math.max(0, a.conditions().volcanic() - heat),
                Type.CORRUPTION, Math.max(0, a.conditions().corruption() - corruption));
    }
    /** Highest remaining hazard only. Mastery and precise technique reduce exposure, never create risk. */
    public Optional<Exposure> exposure(GeologicalEnvironment.Assessment a, Track.Progress mining,
                                        MiningTechniques.Mode style, int practice) {
        Objects.requireNonNull(style); fraction(practice);
        if (mining == null || !MiningProficiency.TRACK.equals(mining.id()) || mining.kind() != Track.Kind.SKILL)
            return Optional.empty();
        if (mining.maxLevel() < 2 || mining.level() < 1 || mining.level() > mining.maxLevel())
            throw new IllegalArgumentException("Invalid Mining progress");
        int mitigation = (int) ((long) masteryMitigation * (mining.level() - 1) / (mining.maxLevel() - 1));
        if (style == MiningTechniques.Mode.PRECISE)
            mitigation += preciseMitigation + (int) ((long) practice * practiceMitigation / 10000);
        var risks = risks(a);
        Type worst = null; int duration = 0;
        for (Type type : Type.values()) {
            int remaining = Math.max(0, risks.getOrDefault(type, 0) - mitigation);
            int range = switch (type) { case DUST -> stability; case HEAT -> 10000 - heat; case CORRUPTION -> 10000 - corruption; };
            int ticks = remaining == 0 || range == 0 ? 0
                    : Math.min(maxTicks, Math.max(1, (int) (((long) remaining * maxTicks + range - 1) / range)));
            if (ticks > duration) { worst = type; duration = ticks; }
        }
        return worst == null ? Optional.empty() : Optional.of(new Exposure(worst, duration));
    }
    private static void fraction(int n) {
        if (n < 0 || n > 10000) throw new IllegalArgumentException("Invalid hazard fraction");
    }
}
