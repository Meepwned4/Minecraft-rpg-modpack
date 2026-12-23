package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/** A live rock sample reports only bounded clues about physically present mineral-bearing blocks. */
public final class ProspectingSearch {
    public static final int MAX_RADIUS = 20, MAX_SIGNALS = 16, MAX_PPM = 50000;
    private static final int MAX_ACTORS = 4096;
    private ProspectingSearch() {}

    /** Accept familiar material names or full namespaced geological IDs. */
    public static String focusId(String text) {
        String id = Objects.requireNonNull(text).strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", "_");
        return Ids.require(id.contains(":") ? id : "rpg_core:" + id);
    }

    public record Tier(int radius, int distanceBand, int traceBand, int maxSignals) {
        public Tier {
            if (radius < 4 || radius > MAX_RADIUS || distanceBand < 1 || distanceBand > radius
                    || traceBand < 10 || traceBand > 1000 || maxSignals < 1 || maxSignals > MAX_SIGNALS)
                throw new IllegalArgumentException("Invalid prospecting tier");
        }
    }
    public record Settings(List<Tier> tiers, int cellSize, int cooldownTicks) {
        public Settings {
            tiers = List.copyOf(tiers);
            if (tiers.size() != Prospecting.MAX_TIER || cellSize < 8 || cellSize > 64
                    || cooldownTicks < 1 || cooldownTicks > 200)
                throw new IllegalArgumentException("Invalid prospecting settings");
            for (int i = 1; i < tiers.size(); i++) {
                Tier a = tiers.get(i - 1), b = tiers.get(i);
                if (b.radius() < a.radius() || b.distanceBand() > a.distanceBand()
                        || b.traceBand() > a.traceBand() || b.maxSignals() < a.maxSignals())
                    throw new IllegalArgumentException("Higher tiers must not reduce survey capability");
            }
        }
        public Tier tier(int n) {
            if (n < 1 || n > tiers.size()) throw new IllegalArgumentException("Invalid prospecting tier");
            return tiers.get(n - 1);
        }
        public static Settings parse(Reader source) throws IOException {
            var reader = new BufferedReader(source);
            Tier[] tiers = new Tier[Prospecting.MAX_TIER];
            Integer cell = null, cooldown = null;
            boolean version = false;
            int lineNo = 0;
            for (String line; (line = reader.readLine()) != null;) {
                lineNo++;
                line = line.split("#", 2)[0].strip();
                if (line.isEmpty()) continue;
                String[] f = line.split("\\s+");
                try {
                    if (!version) {
                        if (!line.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                        version = true; continue;
                    }
                    switch (f[0]) {
                        case "tier" -> {
                            if (f.length != 6) throw new IllegalArgumentException("Expected five tier fields");
                            int index = Integer.parseInt(f[1]) - 1;
                            if (index < 0 || index >= tiers.length || tiers[index] != null)
                                throw new IllegalArgumentException("Invalid/duplicate tier");
                            tiers[index] = new Tier(Integer.parseInt(f[2]), Integer.parseInt(f[3]),
                                    Integer.parseInt(f[4]), Integer.parseInt(f[5]));
                        }
                        case "sample_cell" -> {
                            if (f.length != 2 || cell != null) throw new IllegalArgumentException("Invalid sample cell");
                            cell = Integer.parseInt(f[1]);
                        }
                        case "cooldown_ticks" -> {
                            if (f.length != 2 || cooldown != null) throw new IllegalArgumentException("Invalid cooldown");
                            cooldown = Integer.parseInt(f[1]);
                        }
                        default -> throw new IllegalArgumentException("Unknown directive");
                    }
                } catch (IllegalArgumentException e) {
                    throw new IOException("Invalid prospecting rules at line " + lineNo, e);
                }
            }
            if (!version || cell == null || cooldown == null || Arrays.stream(tiers).anyMatch(Objects::isNull))
                throw new IOException("Missing prospecting settings");
            try { return new Settings(List.of(tiers), cell, cooldown); }
            catch (IllegalArgumentException e) { throw new IOException("Invalid prospecting settings", e); }
        }
    }
    /** Relative coordinates; no hidden exact world position is included in the report. */
    public record Cell(String material, int weight, boolean available) {
        public static final Cell EMPTY = new Cell(null, 0, true), MISSING = new Cell(null, 0, false);
        public Cell {
            if (material == null ? weight != 0 : !available || weight < 1 || weight > 2)
                throw new IllegalArgumentException("Invalid scan cell");
            if (material != null) Ids.require(material);
        }
        public static Cell deposit(String material, boolean rich) { return new Cell(material, rich ? 2 : 1, true); }
    }
    @FunctionalInterface public interface ReaderAt { Cell read(int dx, int dy, int dz); }

    public record Band(int lower, int upper) {
        public Band {
            if (lower < 0 || upper < lower) throw new IllegalArgumentException("Invalid band");
        }
        public String label() { return lower + "–" + upper; }
    }
    public record Signal(String material, Band tracePpm, Band distance, String horizontal, String vertical) {
        public Signal { Ids.require(material); Objects.requireNonNull(tracePpm); Objects.requireNonNull(distance);
            Objects.requireNonNull(horizontal); Objects.requireNonNull(vertical); }
        public boolean hasDirection() { return !horizontal.isEmpty() || !vertical.isEmpty(); }
        public String direction() { return horizontal.isEmpty() ? vertical : horizontal + ", " + vertical; }
    }
    public record Report(int radius, int readCells, int missingCells, int totalSignals,
                         List<Signal> signals, List<String> otherMaterials) {
        public Report { signals = List.copyOf(signals); otherMaterials = List.copyOf(otherMaterials); }
        public boolean complete() { return missingCells == 0; }
        public int coveragePercent() { return 100 * readCells / (readCells + missingCells); }
        public int omittedSignals() { return totalSignals - signals.size(); }
    }
    private static final class Accum {
        int ppm, nearest = Integer.MAX_VALUE, x, y, z;
        void add(int dx, int dy, int dz, int d2, int weight) {
            // Simulated trace concentration; closer/richer sources contribute more.
            // One real block contributes once. Never interpret this as extra loot.
            ppm = Math.min(MAX_PPM, ppm + weight * 2400 / (d2 + 4));
            if (d2 < nearest) { nearest = d2; x = dx; y = dy; z = dz; }
        }
    }

    /** Bounded spherical scan, deterministic order and nearest-location tie-breaking.
     * The adapter supplies only actual loaded, eligible natural deposits. */
    public static Report scan(Settings settings, int tier, ReaderAt reader) {
        return scan(settings, tier, reader, null);
    }
    /** An optional focus filters the report, not the physical radius or XP journal. */
    public static Report scan(Settings settings, int tier, ReaderAt reader, String focus) {
        if (focus != null) Ids.require(focus);
        Tier policy = settings.tier(tier);
        int r = policy.radius(), rr = r * r, read = 0, missing = 0;
        var deposits = new TreeMap<String, Accum>();
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
            int horizontal = x*x + z*z;
            if (horizontal > rr) continue;
            int limit = (int) Math.sqrt(rr - horizontal);
            for (int y = -limit; y <= limit; y++) {
                int d2 = horizontal + y*y;
                if (d2 == 0) continue; // the sampled rock itself is not a hidden deposit
                Cell cell = Objects.requireNonNull(reader.read(x, y, z));
                if (!cell.available()) { missing++; continue; }
                read++;
                if (cell.material() != null && (focus == null || focus.equals(cell.material()))) deposits.computeIfAbsent(cell.material(), ignored -> new Accum())
                        .add(x, y, z, d2, cell.weight());
            }
        }
        var ordered = deposits.entrySet().stream().sorted(Comparator
                .comparingInt((Map.Entry<String, Accum> e) -> e.getValue().nearest)
                .thenComparing(Comparator.comparingInt((Map.Entry<String, Accum> e) -> e.getValue().ppm).reversed())
                .thenComparing(Map.Entry::getKey)).toList();
        var signals = new ArrayList<Signal>();
        for (var e : ordered.subList(0, Math.min(ordered.size(), policy.maxSignals()))) {
            Accum a = e.getValue();
            // We never reveal coordinates. Report intervals that contain the real
            // Euclidean distance, and (only for experienced surveyors) compass
            // sectors for the nearest real source.
            int ceiling = (int) Math.ceil(Math.sqrt(a.nearest));
            int start = (ceiling - 1) / policy.distanceBand() * policy.distanceBand();
            Band distance = new Band(Math.max(1, start), Math.min(r, start + policy.distanceBand()));
            int quantum = a.ppm < 100 ? Math.max(1, policy.traceBand() / 10) : policy.traceBand();
            int offset = a.ppm < 100 ? 0 : 100, max = a.ppm < 100 ? 100 : MAX_PPM;
            int lower = offset + (a.ppm - offset) / quantum * quantum;
            Band trace = new Band(Math.max(1, lower), Math.min(max, lower + quantum));
            signals.add(new Signal(e.getKey(), trace, distance, horizontal(a.x, a.z, tier), vertical(a.x,a.y,a.z,tier)));
        }
        var otherMaterials = ordered.stream().skip(policy.maxSignals()).limit(MAX_SIGNALS).map(Map.Entry::getKey).toList();
        return new Report(r, read, missing, deposits.size(), signals, otherMaterials);
    }
    private static String horizontal(int x, int z, int tier) {
        if (tier == 1 || (x == 0 && z == 0)) return "";
        String[] rose = switch (tier) {
            case 2 -> new String[]{"N","E","S","W"};
            case 3 -> new String[]{"N","NE","E","SE","S","SW","W","NW"};
            default -> new String[]{"N","NNE","NE","ENE","E","ESE","SE","SSE","S","SSW","SW","WSW","W","WNW","NW","NNW"};
        };
        double angle = Math.atan2(x, -z);
        int sector = (int) Math.round(angle / (2 * Math.PI) * rose.length);
        return rose[Math.floorMod(sector, rose.length)];
    }
    private static String vertical(int x, int y, int z, int tier) {
        // Do not leak even above/below/level or direct vertical direction at
        // novice rank. The full report must be independent of source bearing.
        if (tier == 1) return "";
        if (x == 0 && z == 0) return y > 0 ? "directly above" : "directly below";
        if (y == 0) return "level";
        String direction = y > 0 ? "above" : "below";
        if (tier >= 3) {
            double horizontal = Math.hypot(x,z);
            if (Math.abs(y) >= horizontal * 1.5) return "steeply " + direction;
            if (Math.abs(y) <= horizontal / 3) return "slightly " + direction;
        }
        return direction;
    }

    public record FieldKey(String dimension, int spacing, int x, int y, int z) {
        public FieldKey {
            Ids.require(dimension);
            if (spacing < 8 || spacing > 64) throw new IllegalArgumentException("Invalid sample spacing");
        }
        public static FieldKey at(String dimension, int spacing, int x, int y, int z) {
            if (spacing < 8 || spacing > 64) throw new IllegalArgumentException("Invalid sample spacing");
            return new FieldKey(dimension, spacing, Math.floorDiv(x,spacing), Math.floorDiv(y,spacing), Math.floorDiv(z,spacing));
        }
    }

    /** Session-local work budget, not a gameplay timer. Shared UUIDs, one bounded scan per server tick. */
    public static final class ScanGate {
        private final Map<UUID, Long> recent = new HashMap<>();
        private long lastTick = Long.MIN_VALUE;
        public boolean tryAcquire(UUID actor, long tick, int cooldown) {
            Objects.requireNonNull(actor);
            if (tick < 0 || cooldown < 1 || cooldown > 200) throw new IllegalArgumentException("Invalid scan gate");
            if (tick < lastTick) { recent.clear(); lastTick = Long.MIN_VALUE; }
            if (tick == lastTick) return false;
            recent.entrySet().removeIf(e -> tick - e.getValue() >= cooldown);
            if (recent.containsKey(actor) || recent.size() >= MAX_ACTORS) return false;
            lastTick = tick;
            recent.put(actor, tick);
            return true;
        }
    }
}
