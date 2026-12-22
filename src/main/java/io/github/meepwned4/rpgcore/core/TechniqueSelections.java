package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;

/** Sparse world-scoped actor preferences. Selection never grants XP. */
public final class TechniqueSelections {
    private final Map<UUID, MiningTechniques.Mode> selections = new HashMap<>();
    private boolean dirty;
    public MiningTechniques.Mode get(UUID actor) {
        return selections.getOrDefault(Objects.requireNonNull(actor), MiningTechniques.Mode.NORMAL);
    }
    public void select(UUID actor, MiningTechniques.Mode mode) {
        Objects.requireNonNull(actor); Objects.requireNonNull(mode);
        if (get(actor) == mode) return;
        if (mode == MiningTechniques.Mode.NORMAL) selections.remove(actor);
        else {
            if (!selections.containsKey(actor) && selections.size() >= 1_000_000) throw new IllegalStateException("Selection limit reached");
            selections.put(actor, mode);
        }
        dirty = true;
    }
    public static TechniqueSelections load(Path file) throws IOException {
        var store = new TechniqueSelections();
        try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            if (!"version 1".equals(reader.readLine())) throw new IOException("Unsupported technique selections");
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split(" ", -1);
                try {
                    if (fields.length != 2 || store.selections.size() >= 1_000_000) throw new IllegalArgumentException("Invalid selection");
                    UUID actor = UUID.fromString(fields[0]);
                    var mode = MiningTechniques.Mode.fromSaved(fields[1]);
                    if (mode == MiningTechniques.Mode.NORMAL || store.selections.putIfAbsent(actor, mode) != null)
                        throw new IllegalArgumentException("Duplicate or default selection");
                    if (!mode.name().equals(fields[1])) store.dirty = true;
                } catch (IllegalArgumentException e) { throw new IOException("Malformed technique selections", e); }
            }
        } catch (NoSuchFileException e) { return store; }
        return store;
    }
    public void save(Path file) throws IOException {
        if (!dirty) return;
        Path target = file.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path tmp = Files.createTempFile(target.getParent(), "rpg-techniques-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                writer.write("version 1\n");
                for (var entry : new TreeMap<>(selections).entrySet()) {
                    writer.write(entry.getKey() + " " + entry.getValue().name() + "\n");
                }
            }
            try (var channel = FileChannel.open(tmp, StandardOpenOption.WRITE)) { channel.force(true); }
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            dirty = false;
        } finally { Files.deleteIfExists(tmp); }
    }
}
