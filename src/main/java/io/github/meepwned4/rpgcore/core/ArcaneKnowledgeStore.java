package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/**
 * World-scoped persistent arcane journal records, keyed by actor UUID.
 * Player and NPC knowledge use the same state transitions and file format.
 * Confine mutations to the authoritative server thread in game adapters.
 */
public final class ArcaneKnowledgeStore {
    private static final int MAGIC = 0x41524A4C; // ARJL
    private static final int VERSION = 1;
    private static final int MAX_ACTORS = 100_000;
    private static final int MAX_ENTRIES_PER_ACTOR = 4_096;

    private final Map<UUID, MagicKnowledge> actors = new HashMap<>();
    private boolean dirty;

    public boolean isDirty() { return dirty; }
    public void markSaved() { dirty = false; }

    public MagicKnowledge knowledge(UUID actor) {
        MagicKnowledge state = actors.get(Objects.requireNonNull(actor));\n        return state == null ? new MagicKnowledge() : state;
    }

    /** Observe only after an adapter validates a successful gameplay discovery. */
    public boolean observe(UUID actor, String id, String category, String title, String detail) {
        Objects.requireNonNull(actor);
        // Validate before allocating actor state so rejected input is atomic.
        new MagicKnowledge.Discovery(id, category, title, detail, MagicKnowledge.Stage.OBSERVED);
        MagicKnowledge existing = actors.get(actor);
        if (existing != null && existing.get(id) != null) return false;
        if (existing == null && actors.size() >= MAX_ACTORS)
            throw new IllegalStateException("Arcane journal actor limit reached");
        MagicKnowledge state = actors.computeIfAbsent(actor, ignored -> new MagicKnowledge());
        if (state.size() >= MAX_ENTRIES_PER_ACTOR)
            throw new IllegalStateException("Arcane journal entry limit reached");
        boolean added = state.observe(id, category, title, detail);
        if (added) dirty = true;
        return added;
    }

    public boolean advance(UUID actor, String id, MagicKnowledge.Stage target, String detail) {
        MagicKnowledge state = actors.get(Objects.requireNonNull(actor));
        if (state == null) throw new IllegalArgumentException("Actor has no arcane journal");
        boolean changed = state.advance(id, target, detail);
        if (changed) dirty = true;
        return changed;
    }

    public Map<UUID, MagicKnowledge> snapshot() {
        Map<UUID, MagicKnowledge> copy = new HashMap<>();
        actors.forEach((actor, state) -> copy.put(actor, state));
        return Collections.unmodifiableMap(copy);
    }

    public void write(OutputStream output) throws IOException {
        DataOutputStream data = new DataOutputStream(output);
        data.writeInt(MAGIC);
        data.writeInt(VERSION);
        data.writeInt(actors.size());
        for (var actor : new TreeMap<>(actors).entrySet()) {
            data.writeLong(actor.getKey().getMostSignificantBits());
            data.writeLong(actor.getKey().getLeastSignificantBits());
            var discoveries = new TreeMap<>(actor.getValue().snapshot());
            data.writeInt(discoveries.size());
            for (var entry : discoveries.values()) {
                data.writeUTF(entry.id());
                data.writeUTF(entry.category());
                data.writeUTF(entry.title());
                data.writeUTF(entry.detail());
                data.writeByte(entry.stage().ordinal());
            }
        }
        data.flush();
    }

    public static ArcaneKnowledgeStore read(InputStream input) throws IOException {
        DataInputStream data = new DataInputStream(input);
        if (data.readInt() != MAGIC || data.readInt() != VERSION)
            throw new IOException("Unsupported arcane journal format");
        ArcaneKnowledgeStore store = new ArcaneKnowledgeStore();
        int actors = bounded(data.readInt(), MAX_ACTORS);
        for (int i = 0; i < actors; i++) {
            UUID actor = new UUID(data.readLong(), data.readLong());
            int count = bounded(data.readInt(), MAX_ENTRIES_PER_ACTOR);
            if (count == 0) throw new IOException("Empty arcane journal actor");
            MagicKnowledge knowledge = new MagicKnowledge();
            for (int j = 0; j < count; j++) {
                String id = data.readUTF(), category = data.readUTF();
                String title = data.readUTF(), detail = data.readUTF();
                int stage = data.readUnsignedByte();
                if (stage >= MagicKnowledge.Stage.values().length)
                    throw new IOException("Invalid arcane discovery stage");
                try {
                    knowledge.restore(new MagicKnowledge.Discovery(id, category, title, detail,
                            MagicKnowledge.Stage.values()[stage]));
                } catch (IllegalArgumentException | NullPointerException e) {
                    throw new IOException("Invalid saved arcane discovery", e);
                }
            }
            if (store.actors.putIfAbsent(actor, knowledge) != null)
                throw new IOException("Duplicate arcane journal actor");
        }
        if (data.read() != -1) throw new IOException("Unexpected trailing arcane journal data");
        return store;
    }

    private static int bounded(int value, int max) throws IOException {
        if (value < 0 || value > max) throw new IOException("Invalid arcane journal record count");
        return value;
    }

    private static final MagicKnowledge EMPTY = new MagicKnowledge();
}
