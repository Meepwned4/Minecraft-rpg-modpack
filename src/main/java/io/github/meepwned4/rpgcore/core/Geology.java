package io.github.meepwned4.rpgcore.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.*;

/**
 * Seeded, location-based deposit profiles, independent of Minecraft, actors, and harvest order.
 * Version 1 uses jittered spatial pockets, not a scan of vanilla ore-vein connectivity.
 * All material IDs are geological descriptors, not item registry entries.
 */
public final class Geology {
    public static final int SCALE = 10000;
    private static final int MAX_MATERIALS = 256, MAX_BLOCKS = 4096, MAX_SECONDARIES = 16, MAX_DEPTHS = 128;

    public record Range(int min, int max) {
        public Range {
            if (min < 0 || max < min || max > SCALE)
                throw new IllegalArgumentException("Invalid geological range");
        }
        int sample(int fraction) { return min + (int) ((long) (max - min) * fraction / SCALE); }
    }

    private record Secondary(String material, int presence, Range content) {
        Secondary {
            Ids.require(material);
            if (presence < 0 || presence > SCALE || content.min() == 0)
                throw new IllegalArgumentException("Invalid secondary mineral");
        }
    }
    private record Family(Range purity, Range stability, Range affinity, List<Secondary> secondary) {
        Family {
            secondary = List.copyOf(secondary);
            if (purity.min() == 0 || secondary.size() > MAX_SECONDARIES
                    || purity.max() + secondary.stream().mapToInt(s -> s.content().max()).sum() > SCALE)
                throw new IllegalArgumentException("Composition can exceed 100% or has no primary material");
        }
    }
    private record Depth(int referenceY, int span) {
        Depth {
            if (referenceY < -4096 || referenceY > 4096 || span < 1 || span > 8192)
                throw new IllegalArgumentException("Invalid depth rule");
        }
        int score(long y) {
            return (int) Math.max(0, Math.min(SCALE, ((long) referenceY - y) * SCALE / span));
        }
    }

    /** Stable pocket identity within one world and rules version. Dimensions never share a deposit. */
    public record DepositKey(String dimension, String material, int cellX, int cellY, int cellZ) {
        public DepositKey { Ids.require(dimension); Ids.require(material); }
    }

    public record Profile(DepositKey key, int regionX, int regionY, int regionZ,
                          int purity, int stability, int magicalAffinity, Map<String, Integer> secondary) {
        public Profile {
            Objects.requireNonNull(key);
            checkFraction(purity); checkFraction(stability); checkFraction(magicalAffinity);
            if (purity == 0 || secondary.size() > MAX_SECONDARIES) throw new IllegalArgumentException("Invalid deposit");
            var ordered = new TreeMap<String, Integer>();
            secondary.forEach((id, amount) -> {
                Ids.require(id);
                if (id.equals(key.material()) || amount == null || amount <= 0 || amount > SCALE)
                    throw new IllegalArgumentException("Invalid secondary composition");
                ordered.put(id, amount);
            });
            if (purity + ordered.values().stream().mapToInt(Integer::intValue).sum() > SCALE)
                throw new IllegalArgumentException("Composition exceeds 100%");
            secondary = Collections.unmodifiableMap(ordered);
        }
        public int gangue() { return SCALE - purity - secondary.values().stream().mapToInt(Integer::intValue).sum(); }
        private static void checkFraction(int value) {
            if (value < 0 || value > SCALE) throw new IllegalArgumentException("Invalid deposit property");
        }
    }

    /** Canonical generator sample position: the same for every family/ore variant in a pocket. */
    public record Anchor(long x, long y, long z) {}
    private record Site(int x, int y, int z, long centerX, long centerY, long centerZ) {}
    private final int pocketSize, regionSize;
    private final Map<String, Family> families;
    private final Map<String, String> blocks;
    private final Map<String, Depth> depths;

    private Geology(int pocketSize, int regionSize, Map<String, Family> families,
                    Map<String, String> blocks, Map<String, Depth> depths) {
        this.pocketSize = pocketSize;
        this.regionSize = regionSize;
        this.families = Map.copyOf(families);
        this.blocks = Map.copyOf(blocks);
        this.depths = Map.copyOf(depths);
    }

    /** World-local tuning file. Unknown material mappings fail closed, not silently as defaults. */
    public static Geology parse(Reader input) throws IOException {
        var reader = new BufferedReader(input);
        var ranges = new LinkedHashMap<String, List<Range>>();
        var secondaries = new HashMap<String, Map<String, Secondary>>();
        var blocks = new HashMap<String, String>();
        var depths = new HashMap<String, Depth>();
        int pocket = 16, region = 128, lineNumber = 0;
        boolean version = false, scales = false;
        String line;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            line = line.split("#", 2)[0].strip();
            if (line.isEmpty()) continue;
            try {
                if (line.length() > 16384) throw new IllegalArgumentException("Geology directive too long");
                if (!version) {
                    if (!line.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                    version = true;
                    continue;
                }
                String[] f = line.split("\\s+");
                switch (f[0]) {
                    case "scale" -> {
                        if (f.length != 3 || scales) throw new IllegalArgumentException("Expected one scale directive");
                        pocket = Integer.parseInt(f[1]); region = Integer.parseInt(f[2]);
                        if (pocket < 8 || pocket > 64 || region < pocket * 2 || region > 4096 || region % pocket != 0)
                            throw new IllegalArgumentException("Invalid pocket/region scale");
                        scales = true;
                    }
                    case "depth" -> {
                        if (f.length != 4 || depths.size() >= MAX_DEPTHS ||
                                depths.putIfAbsent(Ids.require(f[1]), new Depth(Integer.parseInt(f[2]), Integer.parseInt(f[3]))) != null)
                            throw new IllegalArgumentException("Invalid or duplicate depth");
                    }
                    case "material" -> {
                        if (f.length != 8 || ranges.size() >= MAX_MATERIALS) throw new IllegalArgumentException("Invalid material");
                        var key = Ids.require(f[1]);
                        if (ranges.putIfAbsent(key, List.of(range(f, 2), range(f, 4), range(f, 6))) != null)
                            throw new IllegalArgumentException("Duplicate material");
                    }
                    case "blocks" -> {
                        if (f.length < 3) throw new IllegalArgumentException("Expected material and block IDs");
                        String family = Ids.require(f[1]);
                        for (int i = 2; i < f.length; i++) {
                            if (blocks.size() >= MAX_BLOCKS || blocks.putIfAbsent(Ids.require(f[i]), family) != null)
                                throw new IllegalArgumentException("Invalid or duplicate block mapping");
                        }
                    }
                    case "secondary" -> {
                        if (f.length != 6) throw new IllegalArgumentException("Invalid secondary mineral");
                        String family = Ids.require(f[1]), id = Ids.require(f[2]);
                        if (family.equals(id) || (!secondaries.containsKey(family) && secondaries.size() >= MAX_MATERIALS))
                            throw new IllegalArgumentException("Invalid secondary family");
                        var components = secondaries.computeIfAbsent(family, ignored -> new TreeMap<>());
                        if (components.size() >= MAX_SECONDARIES || components.putIfAbsent(id,
                                new Secondary(id, Integer.parseInt(f[3]), range(f, 4))) != null)
                            throw new IllegalArgumentException("Duplicate or oversized secondary list");
                    }
                    default -> throw new IllegalArgumentException("Unknown geology directive");
                }
            } catch (IllegalArgumentException ex) {
                throw new IOException("Invalid geology rules at line " + lineNumber + ": " + ex.getMessage(), ex);
            }
        }
        if (!version) throw new IOException("Missing geology version");
        try {
            if (!ranges.keySet().containsAll(blocks.values()) || !ranges.keySet().containsAll(secondaries.keySet()))
                throw new IllegalArgumentException("Unknown primary material");
            var families = new HashMap<String, Family>();
            ranges.forEach((id, values) -> families.put(id, new Family(values.get(0), values.get(1), values.get(2),
                    new ArrayList<>(secondaries.getOrDefault(id, Map.of()).values()))));
            return new Geology(pocket, region, families, blocks, depths);
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid geology rules: " + ex.getMessage(), ex);
        }
    }

    private static Range range(String[] f, int i) {
        return new Range(Integer.parseInt(f[i]), Integer.parseInt(f[i + 1]));
    }
    public Set<String> mappedBlocks() { return blocks.keySet(); }

    /** Fast family lookup for a trusted, live-block survey; no procedural profile or column sampling. */
    public boolean hasMappedMaterial(String material) { return blocks.containsValue(material); }

    public Optional<String> mappedMaterial(String blockId, MiningCategory category) {
        if (category == null || category.isSalvage()) return Optional.empty();
        return Optional.ofNullable(blocks.get(blockId));
    }

    public Anchor anchor(long worldSeed, DepositKey key) {
        long world = worldKey(worldSeed, key.dimension());
        long site = hash(world ^ 0x736974657331L, key.cellX(), key.cellY(), key.cellZ());
        return new Anchor(center(key.cellX(), site, 1), center(key.cellY(), site, 2), center(key.cellZ(), site, 3));
    }

    public int depthScore(String dimension, long y) {
        Ids.require(dimension);
        return depths.containsKey(dimension) ? depths.get(dimension).score(y) : SCALE / 2;
    }
    private static long worldKey(long seed, String dimension) {
        return mix(seed ^ textHash(dimension) ^ 0x67656f6c6f677931L);
    }

    /**
     * Resolve only a known, eligible natural-category block at a non-excluded location.
     * The adapter supplies source classification and provenance from the trusted server.
     * A configured Creative placement is eligible under the same existing mining policy.
     */
    public Optional<Profile> resolve(long worldSeed, String dimension, int x, int y, int z,
                                     String blockId, MiningCategory category, boolean excluded) {
        Ids.require(dimension); Ids.require(blockId);
        String material = blocks.get(blockId);
        if (excluded || category == null || category.isSalvage() || material == null) return Optional.empty();
        Family family = families.get(material);
        long world = worldKey(worldSeed, dimension);
        Site site = nearest(world, x, y, z);
        int rx = (int) Math.floorDiv(site.centerX(), regionSize);
        int ry = (int) Math.floorDiv(site.centerY(), regionSize);
        int rz = (int) Math.floorDiv(site.centerZ(), regionSize);
        long regional = hash(world, rx, ry, rz);
        long local = hash(world ^ textHash(material) ^ 0x706f636b65747331L, site.x(), site.y(), site.z());
        int depth = depthScore(dimension, site.centerY());
        int purity = family.purity().sample((5 * score(local, 1) + 3 * score(regional, 1) + 2 * depth) / 10);
        int stability = family.stability().sample((7 * score(local, 2) + 3 * score(regional, 2)) / 10);
        int affinity = family.affinity().sample((6 * score(local, 3) + 4 * score(regional, 3)) / 10);
        var components = new TreeMap<String, Integer>();
        for (var secondary : family.secondary()) {
            long seed = mix(local ^ textHash(secondary.material()) ^ 0x7365636f6e646172L);
            if (unsignedBound(mix(seed), SCALE) < secondary.presence()) {
                int content = secondary.content().sample(score(seed, 4));
                components.put(secondary.material(), content);
            }
        }
        return Optional.of(new Profile(new DepositKey(dimension, material, site.x(), site.y(), site.z()),
                rx, ry, rz, purity, stability, affinity, components));
    }

    /** Nearest seeded center; jitter is restricted to 1/8 cell so a 3x3x3 neighborhood suffices. */
    private Site nearest(long seed, int x, int y, int z) {
        int cx = Math.floorDiv(x, pocketSize), cy = Math.floorDiv(y, pocketSize), cz = Math.floorDiv(z, pocketSize);
        long bestDistance = Long.MAX_VALUE;
        Site best = null;
        for (int ix = cx - 1; ix <= cx + 1; ix++) {
            for (int iy = cy - 1; iy <= cy + 1; iy++) {
                for (int iz = cz - 1; iz <= cz + 1; iz++) {
                    long site = hash(seed ^ 0x736974657331L, ix, iy, iz);
                    long ax = center(ix, site, 1), ay = center(iy, site, 2), az = center(iz, site, 3);
                    long dx = ax - x, dy = ay - y, dz = az - z;
                    long distance = dx * dx + dy * dy + dz * dz;
                    // Iteration order is lexicographic, giving stable ties.
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = new Site(ix, iy, iz, ax, ay, az);
                    }
                }
            }
        }
        return Objects.requireNonNull(best);
    }
    private long center(int cell, long seed, long salt) {
        int jitter = pocketSize / 8;
        return (long) cell * pocketSize + pocketSize / 2
                + unsignedBound(mix(seed ^ salt), jitter * 2 + 1) - jitter;
    }
    private static int score(long seed, long salt) { return unsignedBound(mix(seed ^ salt), SCALE + 1); }
    private static int unsignedBound(long bits, int bound) { return (int) Long.remainderUnsigned(bits, bound); }
    private static long hash(long seed, int x, int y, int z) {
        return mix(mix(mix(seed ^ (long) x * 0x9e3779b97f4a7c15L) ^ (long) y * 0xbf58476d1ce4e5b9L)
                ^ (long) z * 0x94d049bb133111ebL);
    }
    static long textHash(String value) {
        long h = 0xcbf29ce484222325L;
        for (int i = 0; i < value.length(); i++) h = (h ^ value.charAt(i)) * 0x100000001b3L;
        return h;
    }
    static long mix(long n) {
        n = (n ^ (n >>> 30)) * 0xbf58476d1ce4e5b9L;
        n = (n ^ (n >>> 27)) * 0x94d049bb133111ebL;
        return n ^ (n >>> 31);
    }
}
