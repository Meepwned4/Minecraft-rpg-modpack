package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Renewable harvests need carry, not lifetime position claims. Persist by shared actor UUID. */
public final class ForestryRecords {
    private static final int LIMIT = 2000000;
    private final Map<UUID, Carry> carries = new HashMap<>();
    private record ResinKey(UUID actor, String resin) {}
    private final Map<ResinKey, Integer> magicResins = new HashMap<>();
    private boolean dirty;
    public record Carry(int bark, int resin) {
        public Carry {
            if (bark < 0 || resin < 0 || bark >= Forestry.UNIT || resin >= Forestry.UNIT)
                throw new IllegalArgumentException("Invalid forestry carry");
        }
    }
    private static final Carry EMPTY = new Carry(0, 0);
    public record Yield(int bark, int resin) {}
    public Carry carry(UUID actor) { return carries.getOrDefault(Objects.requireNonNull(actor), EMPTY); }

    private static boolean knownResin(String id) {
        return MagicTreeCatalog.TREES.stream().anyMatch(t -> t.resin().equals(id));
    }
    public int magicCarry(UUID actor, String resin) {
        Objects.requireNonNull(actor);
        if (!knownResin(resin)) throw new IllegalArgumentException("Unknown magical resin");
        return magicResins.getOrDefault(new ResinKey(actor, resin), 0);
    }
    /** Only call after the adapter has claimed one completed block receipt in this tick. */
    public Yield recover(UUID actor, Forestry.Mass mass) { return recover(actor, mass, null); }

    /** Bark stays common; each species' resin fraction is conserved separately. */
    public Yield recover(UUID actor, Forestry.Mass mass, String magicResin) {
        Objects.requireNonNull(mass);
        Carry previous = carry(actor);
        ResinKey key = magicResin == null ? null : new ResinKey(actor, magicResin);
        int resinPrevious = key == null ? previous.resin() : magicCarry(actor, magicResin);
        if (mass.equals(Forestry.Mass.NONE) || !carries.containsKey(actor) && carries.size() >= LIMIT
                || key != null && !magicResins.containsKey(key) && magicResins.size() >= LIMIT)
            return new Yield(0, 0);
        int b = previous.bark() + mass.bark(), r = resinPrevious + mass.resin();
        var next = new Carry(b % Forestry.UNIT, key == null ? r % Forestry.UNIT : previous.resin());
        if (next.equals(EMPTY)) carries.remove(actor); else carries.put(actor, next);
        if (key != null) {
            if (r % Forestry.UNIT == 0) magicResins.remove(key); else magicResins.put(key, r % Forestry.UNIT);
        }
        dirty = true;
        return new Yield(b / Forestry.UNIT, r / Forestry.UNIT);
    }

    public static ForestryRecords load(Path path) throws IOException {
        var records = new ForestryRecords();
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String header = reader.readLine();
            boolean modern = "version 2".equals(header);
            if (!modern && !"version 1".equals(header)) throw new IOException("Unsupported forestry records");
            for (String line; (line = reader.readLine()) != null;) {
                try {
                    String[] f = line.split(" ", -1);
                    if (modern && f.length == 4 && f[0].equals("resin")) {
                        var key = new ResinKey(UUID.fromString(f[1]), f[2]);
                        int amount = Integer.parseInt(f[3]);
                        if (!knownResin(key.resin()) || amount <= 0 || amount >= Forestry.UNIT
                                || records.magicResins.size() >= LIMIT || records.magicResins.putIfAbsent(key, amount) != null)
                            throw new IllegalArgumentException("Invalid magical resin carry");
                        continue;
                    }
                    if (f.length != 3 || records.carries.size() >= LIMIT) throw new IllegalArgumentException("Invalid carry");
                    var carry = new Carry(Integer.parseInt(f[1]), Integer.parseInt(f[2]));
                    if (carry.equals(EMPTY) || records.carries.putIfAbsent(UUID.fromString(f[0]), carry) != null)
                        throw new IllegalArgumentException("Empty/duplicate carry");
                } catch (IllegalArgumentException e) { throw new IOException("Malformed forestry records", e); }
            }
        } catch (NoSuchFileException e) { return records; }
        return records;
    }

    public void save(Path path) throws IOException {
        if (!dirty) return;
        Path target = path.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temp = Files.createTempFile(target.getParent(), "rpg-forestry-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                writer.write("version 2\n");
                for (var id : carries.keySet().stream().sorted().toList()) {
                    var c = carries.get(id);
                    writer.write(id + " " + c.bark() + " " + c.resin() + "\n");
                }
                for (var key : magicResins.keySet().stream().sorted(Comparator.comparing(ResinKey::actor).thenComparing(ResinKey::resin)).toList())
                    writer.write("resin " + key.actor() + " " + key.resin() + " " + magicResins.get(key) + "\n");
            }
            try (var channel = FileChannel.open(temp, StandardOpenOption.WRITE)) { channel.force(true); }
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } finally { Files.deleteIfExists(temp); }
    }
}
