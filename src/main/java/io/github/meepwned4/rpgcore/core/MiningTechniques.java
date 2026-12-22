package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Actor-independent technique policy. Speed is relative to proficiency-adjusted speed;
 * wear is an additive adjustment to extra durability attempts, bounded by the existing cap. */
public final class MiningTechniques {
    public enum Mode {
        NORMAL("Normal"), RAPID("Rapid"), PRECISE("Precise");
        private final String label;
        Mode(String label) { this.label = label; }
        public String label() { return label; }
        public String key() { return name().toLowerCase(Locale.ROOT); }
        public String track() { return "rpg_core:mining_" + (this == PRECISE ? "precision" : key()); }
        public String action() { return "rpg_core:train_" + (this == PRECISE ? "precision" : key()) + "_extraction"; }
        /** Preserve mode selection from the previous release. */
        public static Mode fromSaved(String name) {
            return switch (name) {
                case "STANDARD" -> NORMAL;
                case "PRECISION", "SELECTIVE" -> PRECISE;
                default -> valueOf(name);
            };
        }
        public static Mode fromWire(int index) {
            if (index < 0 || index >= values().length) throw new IllegalArgumentException("Invalid extraction mode");
            return values()[index];
        }
    }

    public record Effect(int speedBasisPoints, int wearAdjustment) {
        public static final Effect NEUTRAL = new Effect(10000, 0);
        public Effect {
            if (speedBasisPoints < 5000 || speedBasisPoints > 15000 || Math.abs((long) wearAdjustment) > 3000)
                throw new IllegalArgumentException("Invalid technique effect");
        }
        public int speed(int familiarSpeed) { return (familiarSpeed * speedBasisPoints + 5000) / 10000; }
        public int wear(int familiarWear) { return Math.max(0, Math.min(3000, familiarWear + wearAdjustment)); }
        public String wearLabel() {
            return (wearAdjustment >= 0 ? "+" : "-") + MiningProficiency.speedLabel(Math.abs(wearAdjustment)) + " points";
        }
    }
    private record Curve(Effect novice, Effect mastered) {
        // Smooth, diminishing-return familiarity, not derived from skill levels.
        Effect at(long practice, long cap) {
            double fraction = Math.sqrt((double) Math.min(practice, cap) / cap);
            return new Effect(interpolate(novice.speedBasisPoints(), mastered.speedBasisPoints(), fraction),
                    interpolate(novice.wearAdjustment(), mastered.wearAdjustment(), fraction));
        }
        private static int interpolate(int a, int b, double fraction) {
            return (int) Math.round(a + (b - a) * fraction);
        }
    }
    private final Map<Mode, Curve> curves;
    private MiningTechniques(Map<Mode, Curve> curves) { this.curves = Map.copyOf(curves); }

    public static MiningTechniques parse(Reader reader) throws IOException {
        var curves = new EnumMap<Mode, Curve>(Mode.class);
        var lines = new BufferedReader(reader);
        boolean version = false;
        boolean seenLegacySelective = false;
        String line;
        int number = 0;
        while ((line = lines.readLine()) != null) {
            number++;
            line = line.split("#", 2)[0].strip();
            if (line.isEmpty()) continue;
            try {
                if (!version) {
                    if (!line.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                    version = true;
                    continue;
                }
                String[] fields = line.split("\\s+");
                if (fields.length != 6 || !fields[0].equals("technique")) throw new IllegalArgumentException("Expected technique and four endpoints");
                String name = fields[1].toUpperCase(Locale.ROOT);
                var curve = new Curve(new Effect(Integer.parseInt(fields[2]), Integer.parseInt(fields[4])),
                        new Effect(Integer.parseInt(fields[3]), Integer.parseInt(fields[5])));
                // The obsolete Selective endpoints are accepted for old worlds,
                // but Precise now serves both material-preserving purposes.
                if (name.equals("SELECTIVE")) {
                    if (seenLegacySelective) throw new IllegalArgumentException("Duplicate legacy technique");
                    seenLegacySelective = true;
                    continue;
                }
                Mode mode = Mode.fromSaved(name);
                if (mode == Mode.NORMAL || curves.putIfAbsent(mode, curve) != null)
                    throw new IllegalArgumentException("Invalid or duplicate technique");
            } catch (IllegalArgumentException ex) {
                throw new IOException("Invalid mining techniques at line " + number, ex);
            }
        }
        if (!version) throw new IOException("Missing mining techniques version");
        return new MiningTechniques(curves);
    }

    public boolean available(Rules rules, Mode mode) {
        if (mode == Mode.NORMAL) return true;
        var mining = rules.tracks().get(MiningProficiency.TRACK);
        var track = rules.tracks().get(mode.track());
        return mining != null && mining.kind() == Track.Kind.SKILL && curves.containsKey(mode)
                && track != null && track.kind() == Track.Kind.TECHNIQUE && rules.hasAction(mode.action())
                && rules.awardsFor(mode.action()).keySet().equals(Set.of(mode.track()));
    }

    public Mode active(Rules rules, Mode selected) { return available(rules, selected) ? selected : Mode.NORMAL; }

    public Effect effect(ProgressionStore store, Rules rules, UUID actor, Mode selected) {
        Mode mode = active(rules, selected);
        if (mode == Mode.NORMAL) return Effect.NEUTRAL;
        long cap = rules.track(mode.track()).capXp();
        return curves.get(mode).at(practice(store, rules, actor, mode, cap), cap);
    }

    /** Server-side hidden continuous familiarity for other extraction policies. */
    public int familiarityBasisPoints(ProgressionStore store, Rules rules, UUID actor, Mode selected) {
        Mode mode = active(rules, selected);
        if (mode == Mode.NORMAL) return 0;
        long cap = rules.track(mode.track()).capXp();
        return (int) Math.round(Math.sqrt((double) practice(store, rules, actor, mode, cap) / cap) * 10000);
    }

    private static long practice(ProgressionStore store, Rules rules, UUID actor, Mode mode, long cap) {
        long practice = Math.min(cap, store.totalXp(actor, mode.track()));
        // Retain previously earned Selective practice without modifying the old ledger.
        var retired = rules.tracks().get("rpg_core:mining_selective");
        if (mode == Mode.PRECISE && (retired == null || retired.kind() == Track.Kind.TECHNIQUE))
            practice += Math.min(cap - practice, store.totalXp(actor, "rpg_core:mining_selective"));
        return practice;
    }

    /** Only a trusted completed natural harvest can supplement the existing award. */
    public List<String> actions(Rules rules, String base, Mode used) {
        var awards = rules.awardsFor(base);
        if (used == Mode.NORMAL || !available(rules, used)
                || !awards.containsKey(MiningProficiency.TRACK)
                || awards.containsKey(used.track()) || awards.size() >= AwardNotice.MAX_GAINS)
            return List.of(base);
        // A salvage or unrelated action cannot train extraction even if a custom action awards Mining XP.
        boolean natural = Arrays.stream(MiningCategory.values())
                .anyMatch(c -> !c.isSalvage() && c.action().equals(base));
        return natural ? List.of(base, used.action()) : List.of(base);
    }

    /** Client sees available choices and the current effective modifier only. */
    public Profile profile(ProgressionStore store, Rules rules, UUID actor, Mode selected) {
        var available = EnumSet.noneOf(Mode.class);
        for (Mode mode : Mode.values()) if (available(rules, mode)) available.add(mode);
        Mode active = active(rules, selected);
        return new Profile(active, available, effect(store, rules, actor, active));
    }

    public record Profile(Mode selected, Set<Mode> available, Effect selectedEffect) {
        public static final Profile EMPTY = new Profile(Mode.NORMAL, Set.of(Mode.NORMAL), Effect.NEUTRAL);
        public Profile {
            Objects.requireNonNull(selected);
            Objects.requireNonNull(selectedEffect);
            available = Set.copyOf(available);
            if (!available.contains(Mode.NORMAL) || !available.contains(selected)
                    || (selected == Mode.NORMAL && !selectedEffect.equals(Effect.NEUTRAL)))
                throw new IllegalArgumentException("Invalid technique selection");
        }
    }
}
