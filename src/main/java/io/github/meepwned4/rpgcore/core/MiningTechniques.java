package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Actor-independent technique policy. Speed is relative to proficiency-adjusted speed;
 * wear is an additive adjustment to extra durability attempts, bounded by the existing cap. */
public final class MiningTechniques {
    public enum Mode {
        STANDARD("Standard"), RAPID("Rapid"), PRECISION("Precision"), SELECTIVE("Selective");
        private final String label;
        Mode(String label) { this.label = label; }
        public String label() { return label; }
        public String key() { return name().toLowerCase(Locale.ROOT); }
        public String track() { return "rpg_core:mining_" + key(); }
        public String action() { return "rpg_core:train_" + key() + "_extraction"; }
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
        Effect at(int level, int cap) {
            int n = level - 1, d = cap - 1;
            return new Effect(interpolate(novice.speedBasisPoints(), mastered.speedBasisPoints(), n, d),
                    interpolate(novice.wearAdjustment(), mastered.wearAdjustment(), n, d));
        }
        private static int interpolate(int a, int b, int n, int d) {
            return (int) Math.round(a + (b - a) * (double) n / d);
        }
    }
    private final Map<Mode, Curve> curves;
    private MiningTechniques(Map<Mode, Curve> curves) { this.curves = Map.copyOf(curves); }

    public static MiningTechniques parse(Reader reader) throws IOException {
        var curves = new EnumMap<Mode, Curve>(Mode.class);
        var lines = new BufferedReader(reader);
        boolean version = false;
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
                Mode mode = Mode.valueOf(fields[1].toUpperCase(Locale.ROOT));
                if (mode == Mode.STANDARD || curves.putIfAbsent(mode, new Curve(
                        new Effect(Integer.parseInt(fields[2]), Integer.parseInt(fields[4])),
                        new Effect(Integer.parseInt(fields[3]), Integer.parseInt(fields[5])))) != null)
                    throw new IllegalArgumentException("Invalid or duplicate technique");
            } catch (IllegalArgumentException ex) {
                throw new IOException("Invalid mining techniques at line " + number, ex);
            }
        }
        if (!version) throw new IOException("Missing mining techniques version");
        return new MiningTechniques(curves);
    }

    public boolean available(Rules rules, Mode mode) {
        if (mode == Mode.STANDARD) return true;
        var mining = rules.tracks().get(MiningProficiency.TRACK);
        var track = rules.tracks().get(mode.track());
        return mining != null && mining.kind() == Track.Kind.SKILL && curves.containsKey(mode)
                && track != null && track.kind() == Track.Kind.TECHNIQUE && rules.hasAction(mode.action())
                && rules.awardsFor(mode.action()).keySet().equals(Set.of(mode.track()));
    }

    public Mode active(Rules rules, Mode selected) { return available(rules, selected) ? selected : Mode.STANDARD; }

    public Effect effect(ProgressionStore store, Rules rules, UUID actor, Mode selected) {
        Mode mode = active(rules, selected);
        if (mode == Mode.STANDARD) return Effect.NEUTRAL;
        var p = store.progress(actor, rules, mode.track());
        return curves.get(mode).at(p.level(), p.maxLevel());
    }

    /** Only a trusted completed natural harvest can supplement the existing award. */
    public List<String> actions(Rules rules, String base, Mode used) {
        var awards = rules.awardsFor(base);
        if (used == Mode.STANDARD || !available(rules, used)
                || !awards.containsKey(MiningProficiency.TRACK)
                || awards.containsKey(used.track()) || awards.size() >= AwardNotice.MAX_GAINS)
            return List.of(base);
        // A salvage or unrelated action cannot train extraction even if a custom action awards Mining XP.
        boolean natural = Arrays.stream(MiningCategory.values())
                .anyMatch(c -> !c.isSalvage() && c.action().equals(base));
        return natural ? List.of(base, used.action()) : List.of(base);
    }

    public Profile profile(ProgressionStore store, Rules rules, UUID actor, Mode selected) {
        var statuses = new EnumMap<Mode, Status>(Mode.class);
        for (Mode mode : Mode.values()) {
            if (mode == Mode.STANDARD || !available(rules, mode)) continue;
            statuses.put(mode, new Status(SkillSnapshot.entry(rules.track(mode.track()), store.totalXp(actor, mode.track())),
                    effect(store, rules, actor, mode)));
        }
        return new Profile(active(rules, selected), statuses);
    }
    public record Status(SkillSnapshot.Entry progress, Effect effect) {
        public Status { Objects.requireNonNull(progress); Objects.requireNonNull(effect); }
    }
    public record Profile(Mode selected, Map<Mode, Status> statuses) {
        public static final Profile EMPTY = new Profile(Mode.STANDARD, Map.of());
        public Profile {
            Objects.requireNonNull(selected);
            statuses = Map.copyOf(statuses);
            if (statuses.containsKey(Mode.STANDARD) || (selected != Mode.STANDARD && !statuses.containsKey(selected)))
                throw new IllegalArgumentException("Invalid technique selection");
            statuses.forEach((mode, status) -> {
                if (!mode.track().equals(status.progress().id()) || status.progress().kind() != Track.Kind.TECHNIQUE)
                    throw new IllegalArgumentException("Invalid technique progress");
            });
        }
        public Effect selectedEffect() { return selected == Mode.STANDARD ? Effect.NEUTRAL : statuses.get(selected).effect(); }
    }
}
