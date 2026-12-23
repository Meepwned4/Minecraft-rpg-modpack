package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** Pure timber identity, site quality and conservative renewable byproduct policy. */
public final class Forestry {
    public static final String TRACK = "rpg_core:woodcutting", ACTION = "rpg_core:harvest_log";
    public static final int UNIT = 10000;
    public static final List<String> VANILLA_SPECIES = List.of("oak", "spruce", "birch", "jungle", "acacia",
            "dark_oak", "mangrove", "cherry", "crimson", "warped");
    public static final List<String> ALL_SPECIES = java.util.stream.Stream.concat(VANILLA_SPECIES.stream(),
            MagicTreeCatalog.TREES.stream().map(MagicTreeCatalog.Tree::id)).toList();
    private static final Map<String, Integer> BLOCK_SPECIES = blockSpecies();
    private static Map<String, Integer> blockSpecies() {
        var result = new TreeMap<String, Integer>();
        for (int i = 0; i < VANILLA_SPECIES.size(); i++) {
            String name = VANILLA_SPECIES.get(i);
            boolean fungus = name.equals("crimson") || name.equals("warped");
            for (String suffix : fungus ? List.of("_stem", "_hyphae") : List.of("_log", "_wood"))
                for (boolean stripped : List.of(false, true))
                    result.put("minecraft:" + (stripped ? "stripped_" : "") + name + suffix, i);
        }
        for (var tree : MagicTreeCatalog.TREES) for (String form : tree.timberForms())
            result.put("rpg_core:" + form, ALL_SPECIES.indexOf(tree.id()));
        return Map.copyOf(result);
    }
    public static boolean isVanillaTimber(String block) { return block != null && block.startsWith("minecraft:") && isTimber(block); }
    public static boolean isTimber(String block) { return block != null && BLOCK_SPECIES.containsKey(block); }
    public static boolean supports(int mask, String block) {
        Integer index = BLOCK_SPECIES.get(block);
        return index != null && (mask & (1 << index)) != 0;
    }
    public int speciesMask() {
        int mask = 0;
        for (String block : blocks.keySet()) mask |= 1 << BLOCK_SPECIES.get(block);
        return mask;
    }
    public record Species(String id, int quality, int hardness, int flexibility, int density, int bark, int resin) {
        public Species {
            Ids.require(id);
            if (quality < 0 || quality > UNIT || hardness < 0 || hardness > 10 || flexibility < 0 || flexibility > 10
                    || density < 0 || density > 10 || bark < 0 || resin < 0 || bark > UNIT || resin > UNIT
                    || bark + resin > UNIT) throw new IllegalArgumentException("Invalid timber species");
        }
    }
    public record Timber(Species species, boolean stripped) {
        public Timber { Objects.requireNonNull(species); }
    }
    public record Mass(int bark, int resin) {
        public static final Mass NONE = new Mass(0, 0);
        public Mass {
            if (bark < 0 || bark > UNIT || resin < 0 || resin > UNIT || bark + resin > UNIT)
                throw new IllegalArgumentException("Invalid forestry mass");
        }
    }
    private final boolean quality, recovery;
    private final Map<String, Species> species;
    private final Map<String, Timber> blocks;

    private Forestry(boolean quality, boolean recovery, Map<String, Species> species) {
        this.quality = quality; this.recovery = recovery; this.species = Map.copyOf(species);
        var mapped = new TreeMap<String, Timber>();
        BLOCK_SPECIES.forEach((block, index) -> {
            Species definition = species.get("rpg_core:" + ALL_SPECIES.get(index) + "_timber");
            if (definition != null) mapped.put(block, new Timber(definition, block.substring(block.indexOf(':') + 1).startsWith("stripped_")));
        });
        this.blocks = Map.copyOf(mapped);
    }
    public boolean qualityEnabled() { return quality; }
    public boolean recoveryEnabled() { return recovery; }
    public Map<String, Species> species() { return species; }
    public Map<String, Timber> blocks() { return blocks; }
    public Timber timber(String block) { return blocks.get(block); }

    public static Forestry parse(Reader source) throws IOException {
        var reader = new BufferedReader(source);
        boolean version = false;
        Boolean quality = null, recovery = null;
        var species = new LinkedHashMap<String, Species>();
        int number = 0;
        for (String line; (line = reader.readLine()) != null;) {
            number++;
            line = line.split("#", 2)[0].strip();
            if (line.isEmpty()) continue;
            String[] f = line.split("\\s+");
            try {
                if (!version) {
                    if (!line.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                    version = true; continue;
                }
                switch (f[0]) {
                    case "quality" -> {
                        if (quality != null || f.length != 2) throw new IllegalArgumentException("Duplicate/invalid quality");
                        quality = flag(f[1]);
                    }
                    case "recovery" -> {
                        if (recovery != null || f.length != 2) throw new IllegalArgumentException("Duplicate/invalid recovery");
                        recovery = flag(f[1]);
                    }
                    case "species" -> {
                        if (f.length != 8 || !ALL_SPECIES.contains(f[1])) throw new IllegalArgumentException("Invalid species");
                        String id = "rpg_core:" + f[1] + "_timber";
                        var value = new Species(id, Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                                Integer.parseInt(f[5]), Integer.parseInt(f[6]), Integer.parseInt(f[7]));
                        if (species.putIfAbsent(id, value) != null) throw new IllegalArgumentException("Duplicate species");
                    }
                    default -> throw new IllegalArgumentException("Unknown directive");
                }
            } catch (IllegalArgumentException e) { throw new IOException("Invalid forestry rules at line " + number, e); }
        }
        if (!version || quality == null || recovery == null) throw new IOException("Missing forestry settings");
        return new Forestry(quality, recovery, species);
    }
    private static boolean flag(String text) {
        if (text.equals("true")) return true;
        if (text.equals("false")) return false;
        throw new IllegalArgumentException("Expected true or false");
    }

    /** Unchanging 16x16 site quality; no dependence on actor, drop count, or harvest order. */
    public static int siteQuality(long seed, String dimension, int x, int z, Species species) {
        Ids.require(dimension);
        long h = seed ^ (long) dimension.hashCode() * 0x9e3779b97f4a7c15L
                ^ (long) species.id().hashCode() * 0x94d049bb133111ebL
                ^ (long) Math.floorDiv(x, 16) * 0xbf58476d1ce4e5b9L
                ^ (long) Math.floorDiv(z, 16) * 0xd6e8feb86659fd93L;
        h = (h ^ (h >>> 30)) * 0xbf58476d1ce4e5b9L;
        h = (h ^ (h >>> 27)) * 0x94d049bb133111ebL;
        h ^= h >>> 31;
        return Math.clamp(species.quality() + (int) Math.floorMod(h, 1601L) - 800, 0, UNIT);
    }
    private static int mastery(Track.Progress progress) {
        if (progress == null || !TRACK.equals(progress.id()) || progress.kind() != Track.Kind.SKILL) return -1;
        return (progress.level() - 1) * UNIT / (progress.maxLevel() - 1);
    }
    private static int retention(Track.Progress progress, int speed) {
        if (speed < 6000 || speed > UNIT) throw new IllegalArgumentException("Invalid axe proficiency");
        int mastery = mastery(progress);
        if (mastery < 0) return 0;
        // 60% novice -> 100% mastered; unfamiliar tool reduces retention by at most 20%.
        return (6000 + mastery * 4000 / UNIT) * (UNIT - (UNIT - speed) / 2) / UNIT;
    }
    public Optional<MaterialQuality.Value> grade(Timber timber, Track.Progress progress, int speed,
                                                  long seed, String dimension, int x, int z) {
        if (!quality || mastery(progress) < 0 || timber == null) return Optional.empty();
        int raw = siteQuality(seed, dimension, x, z, timber.species()) * retention(progress, speed) / UNIT;
        return Optional.of(new MaterialQuality.Value(timber.species().id(), raw / 500 * 500));
    }
    /** One eligible block, never multiplied by Fortune or stack count. Stripped logs have no bark/resin. */
    public Mass mass(Timber timber, Track.Progress progress, int speed) {
        if (!recovery || timber == null || timber.stripped() || mastery(progress) < 0) return Mass.NONE;
        int retained = retention(progress, speed);
        return new Mass(timber.species().bark() * retained / UNIT, timber.species().resin() * retained / UNIT);
    }
    /** A real multi-block tree growth can be reported as a placement batch
     * (e.g. bonemeal). A single log replacing a plant is not tree growth. */
    public static boolean growthBatch(boolean replacedStarter, int newTimberBlocks) {
        return replacedStarter && newTimberBlocks >= 2;
    }
    /** Successful normal harvest requires a real matching log drop; other loot is irrelevant. */
    public static boolean eligible(boolean actor, boolean axe, boolean matchingDrop, boolean placed, boolean removed) {
        return actor && axe && matchingDrop && !placed && removed;
    }
}
