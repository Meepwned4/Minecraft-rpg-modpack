package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/**
 * Versioned environmental overlay for immutable base geology. The adapter provides
 * only canonical, generator-derived host samples, never mutable nearby blocks.
 * Integer basis points and seeded spatial fields make this actor/order independent.
 */
public final class GeologicalEnvironment {
    private static final int S = Geology.SCALE;
    public static final String UNKNOWN = "rpg_core:unknown";
    private static final int MAX_RULES = 4096;
    private static final long HEAT_SALT = 0x686561742d7631L, PRESSURE_SALT = 0x70726573732d7631L,
            CORRUPTION_SALT = 0x636f727275707431L, LEY_SALT = 0x6c65792d7631L;
    private static final Set<String> EFFECT_NAMES = Set.of("pressure_purity", "pressure_stability",
            "volcanic_instability", "ley_affinity", "corruption_affinity", "corruption_instability", "corruption_purity_loss");

    public record Sample(List<String> hostBlocks, String biome) {
        public static final Sample UNKNOWN_SAMPLE = new Sample(List.of(), UNKNOWN);
        public Sample {
            hostBlocks = List.copyOf(hostBlocks);
            if (hostBlocks.size() > 9) throw new IllegalArgumentException("Too many host samples");
            hostBlocks.forEach(Ids::require); Ids.require(biome);
        }
    }
    private record Bias(int heat, int pressure, int corruption) {
        private static final Bias ZERO = new Bias(0, 0, 0);
        Bias { signed(heat); signed(pressure); signed(corruption); }
    }
    private record Host(int purity, int stability, int affinity, Bias bias) {
        private static final Host NEUTRAL = new Host(0, 0, 0, Bias.ZERO);
        Host { signed(purity); signed(stability); signed(affinity); Objects.requireNonNull(bias); }
    }
    private record HostChoice(String family, String rock) {}
    public record Conditions(String hostFamily, String hostRock, String biome,
                             int volcanic, int pressure, int ley, int corruption, boolean altered) {
        public Conditions {
            Ids.require(hostFamily); Ids.require(hostRock); Ids.require(biome);
            fraction(volcanic); fraction(pressure); fraction(ley); fraction(corruption);
        }
    }
    public record Assessment(Geology.Profile deposit, Conditions conditions) {
        public Assessment { Objects.requireNonNull(deposit); Objects.requireNonNull(conditions); }
    }

    private final boolean enabled;
    private final int thermalScale, corruptionScale, leySpacing, leyWidth, corruptionThreshold, alterationThreshold;
    private final Map<String, Host> hosts;
    private final Map<String, String> hostBlocks;
    private final Map<String, Bias> dimensions, biomes;
    private final Map<String, Integer> effects, materialPressure, secondaryHeat;
    private final String residue;
    private final int residueMax;

    private GeologicalEnvironment(boolean enabled, int thermalScale, int corruptionScale, int leySpacing, int leyWidth,
                                  int corruptionThreshold, int alterationThreshold, Map<String, Host> hosts,
                                  Map<String, String> hostBlocks, Map<String, Bias> dimensions, Map<String, Bias> biomes,
                                  Map<String, Integer> effects, Map<String, Integer> materialPressure,
                                  Map<String, Integer> secondaryHeat, String residue, int residueMax) {
        this.enabled = enabled; this.thermalScale = thermalScale; this.corruptionScale = corruptionScale;
        this.leySpacing = leySpacing; this.leyWidth = leyWidth; this.corruptionThreshold = corruptionThreshold;
        this.alterationThreshold = alterationThreshold; this.hosts = Map.copyOf(hosts); this.hostBlocks = Map.copyOf(hostBlocks);
        this.dimensions = Map.copyOf(dimensions); this.biomes = Map.copyOf(biomes); this.effects = Map.copyOf(effects);
        this.materialPressure = Map.copyOf(materialPressure); this.secondaryHeat = Map.copyOf(secondaryHeat);
        this.residue = residue; this.residueMax = residueMax;
    }

    public boolean enabled() { return enabled; }

    public static GeologicalEnvironment parse(Reader input) throws IOException {
        var reader = new BufferedReader(input);
        boolean version = false, enabled = false;
        int thermalScale = 128, corruptionScale = 96, leySpacing = 192, leyWidth = 24,
                corruptionThreshold = 6200, alterationThreshold = 6000, residueMax = 0;
        String residue = UNKNOWN, line;
        int number = 0;
        var singleton = new HashSet<String>();
        var hosts = new HashMap<String, Host>();
        var hostBlocks = new HashMap<String, String>();
        var dimensions = new HashMap<String, Bias>();
        var biomes = new HashMap<String, Bias>();
        var effects = new HashMap<String, Integer>();
        var materialPressure = new HashMap<String, Integer>();
        var secondaryHeat = new HashMap<String, Integer>();
        while ((line = reader.readLine()) != null) {
            number++;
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
                        unique(singleton, f, 2);
                        if (!f[1].equals("true") && !f[1].equals("false")) throw new IllegalArgumentException("Expected true or false");
                        enabled = Boolean.parseBoolean(f[1]);
                    }
                    case "scales" -> {
                        unique(singleton, f, 5);
                        thermalScale = integer(f[1], 16, 4096); corruptionScale = integer(f[2], 16, 4096);
                        leySpacing = integer(f[3], 32, 4096); leyWidth = integer(f[4], 1, leySpacing / 2 - 1);
                    }
                    case "thresholds" -> {
                        unique(singleton, f, 3);
                        corruptionThreshold = integer(f[1], 0, S - 1); alterationThreshold = integer(f[2], 1, S);
                    }
                    case "host" -> {
                        length(f, 8);
                        put(hosts, Ids.require(f[1]), new Host(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                                new Bias(Integer.parseInt(f[5]), Integer.parseInt(f[6]), Integer.parseInt(f[7]))));
                    }
                    case "host_blocks" -> {
                        if (f.length < 3) throw new IllegalArgumentException("Expected host family and block IDs");
                        String host = Ids.require(f[1]);
                        for (int i = 2; i < f.length; i++) put(hostBlocks, Ids.require(f[i]), host);
                    }
                    case "dimension", "biome" -> {
                        length(f, 5);
                        put(f[0].equals("dimension") ? dimensions : biomes, Ids.require(f[1]),
                                new Bias(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4])));
                    }
                    case "effect" -> {
                        length(f, 3);
                        if (!EFFECT_NAMES.contains(f[1])) throw new IllegalArgumentException("Unknown effect");
                        put(effects, f[1], integer(f[2], 0, S));
                    }
                    case "material_pressure" -> {
                        length(f, 3); put(materialPressure, Ids.require(f[1]), integer(f[2], 0, S));
                    }
                    case "secondary_heat" -> {
                        length(f, 3); put(secondaryHeat, Ids.require(f[1]), integer(f[2], 0, S));
                    }
                    case "corruption_residue" -> {
                        unique(singleton, f, 3);
                        residue = Ids.require(f[1]); residueMax = integer(f[2], 0, S);
                    }
                    default -> throw new IllegalArgumentException("Unknown environmental directive");
                }
            } catch (IllegalArgumentException ex) {
                throw new IOException("Invalid geological environment at line " + number + ": " + ex.getMessage(), ex);
            }
        }
        if (!version) throw new IOException("Missing geological environment version");
        if (!hosts.keySet().containsAll(hostBlocks.values())) throw new IOException("Unknown host family in mapping");
        return new GeologicalEnvironment(enabled, thermalScale, corruptionScale, leySpacing, leyWidth, corruptionThreshold,
                alterationThreshold, hosts, hostBlocks, dimensions, biomes, effects, materialPressure, secondaryHeat, residue, residueMax);
    }

    private static void length(String[] f, int n) {
        if (f.length != n) throw new IllegalArgumentException("Wrong number of fields");
    }
    private static void unique(Set<String> seen, String[] f, int n) {
        length(f, n);
        if (!seen.add(f[0])) throw new IllegalArgumentException("Duplicate " + f[0]);
    }
    private static <T> void put(Map<String, T> map, String key, T value) {
        if (map.size() >= MAX_RULES || map.putIfAbsent(key, value) != null) throw new IllegalArgumentException("Duplicate or excessive rule: " + key);
    }
    private static int integer(String value, int min, int max) {
        int n = Integer.parseInt(value);
        if (n < min || n > max) throw new IllegalArgumentException("Value out of range");
        return n;
    }
    private static void fraction(int n) {
        if (n < 0 || n > S) throw new IllegalArgumentException("Invalid environmental fraction");
    }
    private static void signed(int n) {
        if (n < -S || n > S) throw new IllegalArgumentException("Invalid environmental offset");
    }

    /** Choose the most frequent mapped host family. Ties prefer the center/earlier canonical sample. */
    private HostChoice host(Sample sample) {
        var counts = new LinkedHashMap<String, Integer>();
        for (String rock : sample.hostBlocks()) {
            String family = hostBlocks.get(rock);
            if (family != null) counts.merge(family, 1, Integer::sum);
        }
        String selected = UNKNOWN;
        int best = 0;
        for (var entry : counts.entrySet()) if (entry.getValue() > best) {
            selected = entry.getKey(); best = entry.getValue();
        }
        for (String rock : sample.hostBlocks()) if (selected.equals(hostBlocks.get(rock))) return new HostChoice(selected, rock);
        return new HostChoice(UNKNOWN, UNKNOWN);
    }

    public Assessment assess(Geology geology, long worldSeed, Geology.Profile base, Sample sample) {
        Objects.requireNonNull(geology); Objects.requireNonNull(base); Objects.requireNonNull(sample);
        if (!enabled) return new Assessment(base, new Conditions(UNKNOWN, UNKNOWN, UNKNOWN, 0, 0, 0, 0, false));
        var at = geology.anchor(worldSeed, base.key());
        String dimension = base.key().dimension();
        long seed = Geology.mix(worldSeed ^ Geology.textHash(dimension) ^ 0x656e7669726f6e31L);
        HostChoice choice = host(sample);
        Host host = hosts.getOrDefault(choice.family(), Host.NEUTRAL);
        Bias dim = dimensions.getOrDefault(dimension, Bias.ZERO), biome = biomes.getOrDefault(sample.biome(), Bias.ZERO);
        int volcanic = clamp(scaled(field(seed ^ HEAT_SALT, at, thermalScale), 6000) + host.bias().heat() + dim.heat() + biome.heat());
        int depth = geology.depthScore(dimension, at.y());
        int pressure = clamp((8 * depth + 2 * field(seed ^ PRESSURE_SALT, at, thermalScale)) / 10
                + host.bias().pressure() + dim.pressure() + biome.pressure());
        int ley = leyAt(seed ^ LEY_SALT, at.x(), at.z());
        int corruptionField = field(seed ^ CORRUPTION_SALT, at, corruptionScale);
        int hotspot = Math.max(0, (corruptionField - corruptionThreshold) * S / (S - corruptionThreshold));
        int corruption = clamp(hotspot + host.bias().corruption() + dim.corruption() + biome.corruption());
        boolean altered = corruption >= alterationThreshold;
        int baseSecondary = base.secondary().values().stream().mapToInt(Integer::intValue).sum();
        int purity = Math.max(1, Math.min(S - baseSecondary, base.purity() + host.purity()
                + scaled(pressure, materialPressure.getOrDefault(base.key().material(), effect("pressure_purity")))
                - scaled(corruption, effect("corruption_purity_loss"))));
        int stability = clamp(base.stability() + host.stability() + scaled(pressure, effect("pressure_stability"))
                - scaled(volcanic, effect("volcanic_instability")) - scaled(corruption, effect("corruption_instability")));
        int affinity = clamp(base.magicalAffinity() + host.affinity() + scaled(ley, effect("ley_affinity"))
                + scaled(corruption, effect("corruption_affinity")));

        // Thermal enrichment uses only remaining host material, never displaces existing secondary
        // minerals. Allocate proportionally if the requested enrichment exceeds free composition.
        var secondary = new TreeMap<>(base.secondary());
        var bonuses = new TreeMap<String, Integer>();
        secondary.forEach((id, content) -> {
            int bonus = scaled(content, scaled(volcanic, secondaryHeat.getOrDefault(id, 0)));
            if (bonus > 0) bonuses.put(id, bonus);
        });
        int free = S - purity - baseSecondary;
        int desired = bonuses.values().stream().mapToInt(Integer::intValue).sum();
        if (desired > 0) for (var entry : bonuses.entrySet()) {
            int availableBonus = desired <= free ? entry.getValue() : scaledRatio(entry.getValue(), free, desired);
            secondary.merge(entry.getKey(), availableBonus, Integer::sum);
        }
        int remaining = S - purity - secondary.values().stream().mapToInt(Integer::intValue).sum();
        if (altered && residueMax > 0 && !residue.equals(base.key().material())
                && (secondary.size() < 16 || secondary.containsKey(residue))) {
            int transformed = Math.min(remaining, scaled(corruption, residueMax));
            if (transformed > 0) secondary.merge(residue, transformed, Integer::sum);
        }
        var result = new Geology.Profile(base.key(), base.regionX(), base.regionY(), base.regionZ(),
                purity, stability, affinity, secondary);
        return new Assessment(result, new Conditions(choice.family(), choice.rock(), sample.biome(),
                volcanic, pressure, ley, corruption, altered));
    }

    private int effect(String id) { return effects.getOrDefault(id, 0); }
    private static int clamp(int n) { return Math.max(0, Math.min(S, n)); }
    private static int scaled(int a, int b) { return scaledRatio(a, b, S); }
    private static int scaledRatio(int a, int b, int divisor) { return (int) ((long) a * b / divisor); }

    // Smooth 3D value field. Interpolation uses integer smoothstep to avoid floating-point or per-break randomness.
    private static int field(long seed, Geology.Anchor at, int size) {
        long x = Math.floorDiv(at.x(), size), y = Math.floorDiv(at.y(), size), z = Math.floorDiv(at.z(), size);
        int fx = smooth((int) (Math.floorMod(at.x(), size) * S / size));
        int fy = smooth((int) (Math.floorMod(at.y(), size) * S / size));
        int fz = smooth((int) (Math.floorMod(at.z(), size) * S / size));
        int low = lerp(lerp(node(seed, x, y, z), node(seed, x + 1, y, z), fx),
                lerp(node(seed, x, y + 1, z), node(seed, x + 1, y + 1, z), fx), fy);
        int high = lerp(lerp(node(seed, x, y, z + 1), node(seed, x + 1, y, z + 1), fx),
                lerp(node(seed, x, y + 1, z + 1), node(seed, x + 1, y + 1, z + 1), fx), fy);
        return lerp(low, high, fz);
    }
    private static int smooth(int n) { return (int) ((long) n * n * (3 * S - 2 * n) / ((long) S * S)); }
    private static int lerp(int a, int b, int n) { return (int) (((long) a * (S - n) + (long) b * n) / S); }
    private static int node(long seed, long x, long y, long z) {
        long h = Geology.mix(Geology.mix(Geology.mix(seed ^ x * 0x9e3779b97f4a7c15L) ^ y * 0xbf58476d1ce4e5b9L)
                ^ z * 0x94d049bb133111ebL);
        return (int) Long.remainderUnsigned(h, S + 1);
    }

    // Two crossing families of continuous ley corridors, rotated per seed/dimension.
    // Spacing and width are in projected block units; diagonal projection is scaled by two.
    private int leyAt(long seed, long x, long z) {
        boolean diagonal = (seed & 1) == 0;
        int scale = diagonal ? 2 : 1;
        long a = diagonal ? x + z : x, b = diagonal ? x - z : z;
        int first = corridor(seed, a, scale), second = corridor(Geology.mix(seed), b, scale);
        return clamp(Math.max(first, second) + Math.min(first, second) / 4);
    }
    private int corridor(long seed, long coordinate, int scale) {
        int period = leySpacing * scale, width = leyWidth * scale;
        int offset = (int) Long.remainderUnsigned(seed, period);
        long wrapped = Math.floorMod(coordinate + offset, period);
        long distance = Math.min(wrapped, period - wrapped);
        return distance >= width ? 0 : (int) ((width - distance) * S / width);
    }
}
