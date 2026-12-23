package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** World-local receipts and journals. No item count can exceed cumulative earned mass. */
public final class MiningFieldRecords {
    private static final int LIMIT = 2_000_000;
    private record Position(String dimension, long pos) { Position { Ids.require(dimension); } }
    private record Carry(UUID actor, String material) {
        Carry { Objects.requireNonNull(actor); Ids.require(material); }
    }
    private record Survey(UUID actor, Geology.DepositKey pocket) {
        Survey { Objects.requireNonNull(actor); Objects.requireNonNull(pocket); }
    }
    private record FieldSurvey(UUID actor, ProspectingSearch.FieldKey cell) {
        FieldSurvey { Objects.requireNonNull(actor); Objects.requireNonNull(cell); }
    }
    private final Set<Position> claims = new HashSet<>();
    private final Map<Carry, Integer> carries = new HashMap<>();
    private final Map<Survey, Integer> surveys = new HashMap<>();
    private final Map<FieldSurvey, Integer> fieldSurveys = new HashMap<>();
    private boolean dirty;

    /** At most one recovery receipt per dimension/position, even after reload or player change.
     * Fractional retained mass carries across legitimate harvests by actor and material. */
    public Map<String, Integer> claim(String dimension, long pos, UUID actor, Map<String, Integer> mass) {
        Objects.requireNonNull(actor); Objects.requireNonNull(mass);
        if (mass.isEmpty()) return Map.of();
        long sum = 0;
        for (var e : mass.entrySet()) {
            if (!SecondaryRecovery.MATERIALS.contains(e.getKey()) || e.getValue() == null
                    || e.getValue() <= 0 || e.getValue() > SecondaryRecovery.SCALE)
                throw new IllegalArgumentException("Invalid recovered mass");
            sum += e.getValue();
        }
        if (sum > SecondaryRecovery.SCALE) throw new IllegalArgumentException("Excess recovered mass");
        Position position = new Position(dimension, pos);
        if (claims.contains(position) || claims.size() >= LIMIT || carries.size() > LIMIT - mass.size()) return Map.of();
        var result = new TreeMap<String, Integer>();
        claims.add(position);
        mass.forEach((material, amount) -> {
            Carry key = new Carry(actor, material);
            int total = carries.getOrDefault(key, 0) + amount;
            int count = total / SecondaryRecovery.TRACE_MASS;
            int remainder = total % SecondaryRecovery.TRACE_MASS;
            if (count > 0) result.put(material, count);
            if (remainder == 0) carries.remove(key); else carries.put(key, remainder);
        });
        dirty = true;
        return Collections.unmodifiableMap(result);
    }
    /** True only for the first survey or a genuinely improved report tier. */
    public boolean recordSurvey(UUID actor, Geology.DepositKey pocket, int tier) {
        if (tier < 1 || tier > Prospecting.MAX_TIER) throw new IllegalArgumentException("Invalid survey tier");
        Survey key = new Survey(actor, pocket);
        int previous = surveys.getOrDefault(key, 0);
        if (tier <= previous || previous == 0 && surveys.size() >= LIMIT) return false;
        surveys.put(key, tier); dirty = true; return true;
    }
    public int surveyedTier(UUID actor, Geology.DepositKey key) {
        return surveys.getOrDefault(new Survey(actor, key), 0);
    }
    /** Field samples are an independent journal, never a synthetic ore claim. */
    public boolean recordFieldSurvey(UUID actor, ProspectingSearch.FieldKey cell, int tier) {
        if (tier < 1 || tier > Prospecting.MAX_TIER) throw new IllegalArgumentException("Invalid field survey tier");
        FieldSurvey key = new FieldSurvey(actor, cell);
        int previous = fieldSurveys.getOrDefault(key, 0);
        if (tier <= previous || previous == 0 && fieldSurveys.size() >= LIMIT) return false;
        fieldSurveys.put(key, tier); dirty = true; return true;
    }
    public int fieldSurveyedTier(UUID actor, ProspectingSearch.FieldKey cell) {
        return fieldSurveys.getOrDefault(new FieldSurvey(actor, cell), 0);
    }
    public static MiningFieldRecords load(Path file) throws IOException {
        MiningFieldRecords records = new MiningFieldRecords();
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String version = reader.readLine();
            if (!"version 1".equals(version) && !"version 2".equals(version))
                throw new IOException("Unsupported mining field records");
            for (String line; (line = reader.readLine()) != null;) {
                try {
                    String[] f = line.split(" ", -1);
                    switch (f[0]) {
                        case "claim" -> {
                            if (f.length != 3 || records.claims.size() >= LIMIT
                                    || !records.claims.add(new Position(f[1], Long.parseLong(f[2]))))
                                throw new IllegalArgumentException("Invalid/duplicate recovery receipt");
                        }
                        case "carry" -> {
                            if (f.length != 4 || records.carries.size() >= LIMIT) throw new IllegalArgumentException("Invalid carry");
                            int n = Integer.parseInt(f[3]);
                            if (n <= 0 || n >= SecondaryRecovery.TRACE_MASS || !SecondaryRecovery.MATERIALS.contains(f[2])
                                    || records.carries.putIfAbsent(new Carry(UUID.fromString(f[1]), f[2]), n) != null)
                                throw new IllegalArgumentException("Invalid/duplicate recovery carry");
                        }
                        case "survey" -> {
                            if (f.length != 8 || records.surveys.size() >= LIMIT) throw new IllegalArgumentException("Invalid survey");
                            int tier = Integer.parseInt(f[7]);
                            var key = new Survey(UUID.fromString(f[1]), new Geology.DepositKey(f[2], f[3],
                                    Integer.parseInt(f[4]), Integer.parseInt(f[5]), Integer.parseInt(f[6])));
                            if (tier < 1 || tier > Prospecting.MAX_TIER || records.surveys.putIfAbsent(key, tier) != null)
                                throw new IllegalArgumentException("Invalid/duplicate survey");
                        }
                        case "field" -> {
                            if (!"version 2".equals(version) || f.length != 8 || records.fieldSurveys.size() >= LIMIT)
                                throw new IllegalArgumentException("Invalid field sample");
                            int tier = Integer.parseInt(f[7]);
                            var key = new FieldSurvey(UUID.fromString(f[1]), new ProspectingSearch.FieldKey(f[2],
                                    Integer.parseInt(f[3]), Integer.parseInt(f[4]), Integer.parseInt(f[5]), Integer.parseInt(f[6])));
                            if (tier < 1 || tier > Prospecting.MAX_TIER || records.fieldSurveys.putIfAbsent(key, tier) != null)
                                throw new IllegalArgumentException("Invalid/duplicate field sample");
                        }
                        default -> throw new IllegalArgumentException("Unknown field record");
                    }
                } catch (IllegalArgumentException e) { throw new IOException("Malformed mining field records", e); }
            }
        } catch (NoSuchFileException e) { return records; }
        return records;
    }
    public void save(Path file) throws IOException {
        if (!dirty) return;
        Path target = file.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path tmp = Files.createTempFile(target.getParent(), "rpg-field-", ".tmp");
        try {
            // Stable ordering makes world backups and regression comparisons reproducible.
            try (var writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                writer.write(fieldSurveys.isEmpty() ? "version 1\n" : "version 2\n");
                for (var p : claims.stream().sorted(Comparator.comparing(Position::dimension).thenComparingLong(Position::pos)).toList())
                    writer.write("claim " + p.dimension() + " " + p.pos() + "\n");
                for (var e : carries.entrySet().stream().sorted(Map.Entry.comparingByKey(
                        Comparator.comparing(Carry::actor).thenComparing(Carry::material))).toList())
                    writer.write("carry " + e.getKey().actor() + " " + e.getKey().material() + " " + e.getValue() + "\n");
                for (var e : surveys.entrySet().stream().sorted(Map.Entry.comparingByKey(Comparator.comparing(Survey::actor)
                        .thenComparing(s -> s.pocket().dimension()).thenComparing(s -> s.pocket().material())
                        .thenComparingInt(s -> s.pocket().cellX()).thenComparingInt(s -> s.pocket().cellY())
                        .thenComparingInt(s -> s.pocket().cellZ()))).toList()) {
                    var k = e.getKey().pocket();
                    writer.write("survey " + e.getKey().actor() + " " + k.dimension() + " " + k.material() + " "
                            + k.cellX() + " " + k.cellY() + " " + k.cellZ() + " " + e.getValue() + "\n");
                }
                for (var e : fieldSurveys.entrySet().stream().sorted(Map.Entry.comparingByKey(Comparator
                        .comparing(FieldSurvey::actor).thenComparing(f -> f.cell().dimension())
                        .thenComparingInt(f -> f.cell().spacing()).thenComparingInt(f -> f.cell().x())
                        .thenComparingInt(f -> f.cell().y()).thenComparingInt(f -> f.cell().z()))).toList()) {
                    var k = e.getKey().cell();
                    writer.write("field " + e.getKey().actor() + " " + k.dimension() + " " + k.spacing()
                            + " " + k.x() + " " + k.y() + " " + k.z() + " " + e.getValue() + "\n");
                }
            }
            try (var channel = FileChannel.open(tmp, StandardOpenOption.WRITE)) { channel.force(true); }
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } finally { Files.deleteIfExists(tmp); }
    }
}
