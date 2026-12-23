package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Bounded, actor-independent extraction of real secondary composition, not a loot roll. */
public final class SecondaryRecovery {
    public static final int SCALE = 10000;
    // A trace represents 5% of one conservative deposit unit. Never change this
    // without migrating persistent carries. Rich deposits still contribute one unit.
    public static final int TRACE_MASS = 500;
    public static final Set<String> MATERIALS = Set.of(
            "rpg_core:sulfur", "rpg_core:pyrite", "rpg_core:nickel",
            "rpg_core:zinc", "rpg_core:silver", "rpg_core:tainted_residue");
    private record Curve(int novice, int mastered, int practice) {
        Curve {
            fraction(novice); fraction(mastered); fraction(practice);
            if (novice > mastered || mastered + practice > SCALE)
                throw new IllegalArgumentException("Invalid recovery curve");
        }
    }
    private final boolean enabled;
    private final int unfamiliarPenalty, unstablePenalty;
    private final Map<MiningTechniques.Mode, Curve> curves;
    private SecondaryRecovery(boolean enabled, int unfamiliarPenalty, int unstablePenalty,
                              Map<MiningTechniques.Mode, Curve> curves) {
        this.enabled = enabled; this.unfamiliarPenalty = unfamiliarPenalty;
        this.unstablePenalty = unstablePenalty; this.curves = Map.copyOf(curves);
    }
    public boolean enabled() { return enabled; }
    public static boolean eligible(boolean accepted, boolean removed, MiningCategory category) {
        // Clusters regrow without a placement event; never recover secondaries from them.
        return accepted && removed && (category == MiningCategory.ORE || category == MiningCategory.RICH_ORE
                || category == MiningCategory.SELF_DROP_ORE);
    }
    public static SecondaryRecovery parse(Reader input) throws IOException {
        var reader = new BufferedReader(input);
        boolean version = false, enabled = false;
        int tool = 5000, stability = 4000, n = 0;
        var curves = new EnumMap<MiningTechniques.Mode, Curve>(MiningTechniques.Mode.class);
        Set<String> seen = new HashSet<>();
        for (String line; (line = reader.readLine()) != null;) {
            n++;
            line = line.split("#", 2)[0].strip();
            if (line.isEmpty()) continue;
            try {
                if (!version) {
                    if (!line.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                    version = true; continue;
                }
                String[] f = line.split("\\s+");
                if (f[0].equals("style")) {
                    if (f.length != 5) throw new IllegalArgumentException("Expected style and three values");
                    var mode = MiningTechniques.Mode.valueOf(f[1].toUpperCase(Locale.ROOT));
                    var c = new Curve(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]));
                    if (mode == MiningTechniques.Mode.NORMAL && c.practice() != 0 || curves.putIfAbsent(mode, c) != null)
                        throw new IllegalArgumentException("Duplicate style or Normal practice bonus");
                    continue;
                }
                if (f.length != 2 || !seen.add(f[0])) throw new IllegalArgumentException("Invalid/duplicate directive");
                switch (f[0]) {
                    case "enabled" -> {
                        if (!f[1].equals("true") && !f[1].equals("false")) throw new IllegalArgumentException("Invalid boolean");
                        enabled = Boolean.parseBoolean(f[1]);
                    }
                    case "unfamiliarity_penalty" -> { tool = Integer.parseInt(f[1]); fraction(tool); }
                    case "instability_penalty" -> { stability = Integer.parseInt(f[1]); fraction(stability); }
                    default -> throw new IllegalArgumentException("Unknown recovery directive");
                }
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid secondary recovery rules at line " + n, e);
            }
        }
        if (!version || enabled && curves.size() != MiningTechniques.Mode.values().length)
            throw new IOException("Missing recovery version or style curves");
        return new SecondaryRecovery(enabled, tool, stability, curves);
    }

    /** Material mass points earned by one valid harvest; Fortune is intentionally not an input. */
    public Map<String, Integer> recover(Geology.Profile deposit, Track.Progress mining,
            MiningTechniques.Mode mode, int toolFamiliarity, int practice) {
        Objects.requireNonNull(deposit); Objects.requireNonNull(mode);
        fraction(toolFamiliarity); fraction(practice);
        if (!enabled || mining == null || mining.kind() != Track.Kind.SKILL
                || !MiningProficiency.TRACK.equals(mining.id())) return Map.of();
        if (mining.maxLevel() < 2 || mining.level() < 1 || mining.level() > mining.maxLevel())
            throw new IllegalArgumentException("Invalid Mining progress");
        Curve c = curves.get(mode);
        int retention = c.novice() + (int) ((long) (mining.level() - 1) * (c.mastered() - c.novice())
                / (mining.maxLevel() - 1)) + scale(practice, c.practice());
        retention = scale(retention, SCALE - scale(SCALE - toolFamiliarity, unfamiliarPenalty));
        retention = scale(retention, SCALE - scale(SCALE - deposit.stability(), unstablePenalty));
        var result = new TreeMap<String, Integer>();
        for (var secondary : deposit.secondary().entrySet()) {
            if (!MATERIALS.contains(secondary.getKey())) continue;
            int recovered = scale(secondary.getValue(), retention);
            if (recovered > 0) result.put(secondary.getKey(), recovered);
        }
        return Collections.unmodifiableMap(result);
    }
    private static int scale(int a, int b) { return (int) ((long) a * b / SCALE); }
    private static void fraction(int n) {
        if (n < 0 || n > SCALE) throw new IllegalArgumentException("Invalid recovery fraction");
    }
}
