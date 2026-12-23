package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Pure extraction-quality policy; only existing, mapped primary vanilla drops receive metadata. */
public final class MaterialQuality {
    public static final int SCALE = 10000;
    public static final int DATA_VERSION = 1;

    /** Item metadata deliberately contains no actor, position, deposit ID or exact unrounded value. */
    public record Value(String material, int quality) {
        public Value {
            Ids.require(material);
            fraction(quality);
        }
        public Grade grade() {
            if (quality >= 9000) return Grade.PRISTINE;
            if (quality >= 7500) return Grade.EXCEPTIONAL;
            if (quality >= 6000) return Grade.SUPERIOR;
            if (quality >= 4500) return Grade.FINE;
            if (quality >= 2500) return Grade.COMMON;
            return Grade.CRUDE;
        }
    }

    public enum Grade {
        CRUDE("Crude"), COMMON("Common"), FINE("Fine"), SUPERIOR("Superior"),
        EXCEPTIONAL("Exceptional"), PRISTINE("Pristine");
        private final String label;
        Grade(String label) { this.label = label; }
        public String label() { return label; }
    }

    /** Server-only math result; do not persist the exact value or hidden familiarity on items. */
    public record Result(Value value, int retention, int rawQuality) {
        public Result {
            Objects.requireNonNull(value);
            fraction(retention); fraction(rawQuality);
            if (value.quality() > rawQuality) throw new IllegalArgumentException("Quality band exceeds recovered quality");
        }
    }

    private record Curve(int novice, int skilled, int practiceBonus) {
        Curve {
            fraction(novice); fraction(skilled); fraction(practiceBonus);
            if (novice > skilled || skilled + practiceBonus > SCALE)
                throw new IllegalArgumentException("Invalid extraction retention curve");
        }
    }

    private final boolean enabled;
    private final int bandSize, familiarityPenalty;
    private final Map<MiningTechniques.Mode, Curve> curves;
    private final Map<String, Set<String>> drops;
    private final Set<String> allDrops;

    private MaterialQuality(boolean enabled, int bandSize, int familiarityPenalty,
                            Map<MiningTechniques.Mode, Curve> curves, Map<String, Set<String>> drops) {
        this.enabled = enabled; this.bandSize = bandSize; this.familiarityPenalty = familiarityPenalty;
        this.curves = Map.copyOf(curves);
        var copied = new HashMap<String, Set<String>>();
        var all = new HashSet<String>();
        drops.forEach((material, items) -> { copied.put(material, Set.copyOf(items)); all.addAll(items); });
        this.drops = Map.copyOf(copied); this.allDrops = Set.copyOf(all);
    }

    public boolean enabled() { return enabled; }
    public int bandSize() { return bandSize; }
    public Set<String> mappedItems() { return allDrops; }
    public boolean canGradeItem(String item) { return enabled && allDrops.contains(item); }
    public boolean matches(String material, String item) {
        return enabled && recognizes(material, item);
    }
    /** Mapping is also used independently of the grading enable flag. */
    public boolean recognizes(String material, String item) {
        return drops.getOrDefault(material, Set.of()).contains(item);
    }

    public static MaterialQuality parse(Reader input) throws IOException {
        var reader = new BufferedReader(input);
        boolean version = false, enabled = false;
        int bandSize = 500, penalty = 2500, lineNumber = 0, mappings = 0;
        var seen = new HashSet<String>();
        var curves = new EnumMap<MiningTechniques.Mode, Curve>(MiningTechniques.Mode.class);
        var drops = new HashMap<String, Set<String>>();
        String line;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            line = line.split("#", 2)[0].strip();
            if (line.isEmpty()) continue;
            try {
                if (line.length() > 16384) throw new IllegalArgumentException("Directive too long");
                if (!version) {
                    if (!line.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                    version = true; continue;
                }
                String[] f = line.split("\\s+");
                switch (f[0]) {
                    case "enabled" -> {
                        unique(seen, f, 2);
                        if (!f[1].equals("true") && !f[1].equals("false")) throw new IllegalArgumentException("Expected true or false");
                        enabled = Boolean.parseBoolean(f[1]);
                    }
                    case "band" -> {
                        unique(seen, f, 2); bandSize = Integer.parseInt(f[1]);
                        if (bandSize < 100 || bandSize > 2000 || SCALE % bandSize != 0)
                            throw new IllegalArgumentException("Quality band must divide 10000 and lie in 100..2000");
                    }
                    case "unfamiliarity_penalty" -> {
                        unique(seen, f, 2); penalty = Integer.parseInt(f[1]); fraction(penalty);
                    }
                    case "style" -> {
                        length(f, 5);
                        var mode = MiningTechniques.Mode.valueOf(f[1].toUpperCase(Locale.ROOT));
                        var curve = new Curve(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]));
                        if ((mode == MiningTechniques.Mode.NORMAL && curve.practiceBonus() != 0)
                                || curves.putIfAbsent(mode, curve) != null)
                            throw new IllegalArgumentException("Duplicate style or Normal familiarity bonus");
                    }
                    case "drops" -> {
                        if (f.length < 3) throw new IllegalArgumentException("Expected material and drop IDs");
                        String material = Ids.require(f[1]);
                        var ids = drops.computeIfAbsent(material, ignored -> new HashSet<>());
                        for (int i = 2; i < f.length; i++) {
                            if (++mappings > 4096 || !ids.add(Ids.require(f[i])))
                                throw new IllegalArgumentException("Duplicate or excessive item mapping");
                        }
                    }
                    default -> throw new IllegalArgumentException("Unknown material quality directive");
                }
            } catch (IllegalArgumentException ex) {
                throw new IOException("Invalid material quality rules at line " + lineNumber + ": " + ex.getMessage(), ex);
            }
        }
        if (!version) throw new IOException("Missing material quality version");
        if (enabled && curves.size() != MiningTechniques.Mode.values().length)
            throw new IOException("Enabled material quality requires all three extraction curves");
        return new MaterialQuality(enabled, bandSize, penalty, curves, drops);
    }

    private static void length(String[] f, int n) {
        if (f.length != n) throw new IllegalArgumentException("Wrong number of fields");
    }
    private static void unique(Set<String> seen, String[] f, int n) {
        length(f, n);
        if (!seen.add(f[0])) throw new IllegalArgumentException("Duplicate " + f[0]);
    }
    private static void fraction(int value) {
        if (value < 0 || value > SCALE) throw new IllegalArgumentException("Invalid quality fraction");
    }

    /** Accepted receipt and immediate removal are required; salvage never receives geological quality. */
    public static boolean eligibleReceipt(boolean accepted, boolean removed, MiningCategory category) {
        return accepted && removed && category != null && !category.isSalvage();
    }

    /**
     * Actor-independent rule; the caller supplies pre-award Mining progress,
     * base (not technique-adjusted) tool speed and hidden continuous practice.
     */
    public Optional<Result> evaluate(Geology.Profile deposit, Track.Progress mining, MiningTechniques.Mode style,
                                     int toolFamiliarity, int techniqueFamiliarity) {
        Objects.requireNonNull(deposit); Objects.requireNonNull(style);
        fraction(toolFamiliarity); fraction(techniqueFamiliarity);
        if (!enabled || !drops.containsKey(deposit.key().material()) || mining == null
                || mining.kind() != Track.Kind.SKILL || !MiningProficiency.TRACK.equals(mining.id())) return Optional.empty();
        if (mining.maxLevel() < 2 || mining.level() < 1 || mining.level() > mining.maxLevel())
            throw new IllegalArgumentException("Invalid Mining progress");
        var curve = curves.get(style);
        int general = (int) ((long) (mining.level() - 1) * (curve.skilled() - curve.novice()) / (mining.maxLevel() - 1));
        int retention = curve.novice() + general + scale(techniqueFamiliarity, curve.practiceBonus());
        int unfamiliarLoss = scale(SCALE - toolFamiliarity, familiarityPenalty);
        retention = scale(retention, SCALE - unfamiliarLoss);
        int raw = scale(deposit.purity(), retention);
        int band = raw / bandSize * bandSize; // round down, never create quality above the deposit
        return Optional.of(new Result(new Value(deposit.key().material(), band), retention, raw));
    }

    private static int scale(int a, int b) { return (int) ((long) a * b / SCALE); }
}
