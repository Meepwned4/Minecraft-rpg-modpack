package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.util.*;

/**
 * World-scoped progression ledger. Player and NPC identifiers are ordinary persistent UUIDs;
 * no dependency on a Player, Entity, FakePlayer, or loaded chunk.
 * Confine this object to the authoritative server thread.
 */
public final class ProgressionStore {
    private static final int MAGIC = 0x52504743; // RPGC
    private static final int VERSION = 1;
    private static final int MAX_ACTORS = 1_000_000;
    private static final int MAX_TRACKS_PER_ACTOR = 4096;
    private final Map<UUID, Map<String, Long>> actors = new HashMap<>();
    private boolean dirty;

    public boolean isDirty() { return dirty; }
    public void markSaved() { dirty = false; }

    public long totalXp(UUID actor, String track) {
        Objects.requireNonNull(actor, "actor");
        Ids.require(track);
        return actors.getOrDefault(actor, Map.of()).getOrDefault(track, 0L);
    }

    public Map<String, Long> snapshot(UUID actor) {
        return Map.copyOf(actors.getOrDefault(Objects.requireNonNull(actor), Map.of()));
    }

    public Track.Progress progress(UUID actor, Rules rules, String track) {
        return rules.track(track).progress(totalXp(actor, track));
    }

    /**
     * Apply linked XP in one transaction. The caller must validate the completed
     * gameplay action and deliver it once; this engine does not authenticate events.
     * Returns the exact experience applied (zero for tracks already mastered).
     */
    public Map<String, Long> award(UUID actor, Rules rules, String action) {
        return awardTogether(actor, rules, List.of(action));
    }

    /** Atomically resolve all configured actions before touching the actor ledger. */
    public Map<String, Long> awardTogether(UUID actor, Rules rules, List<String> actions) {
        return awardTogetherScaled(actor,rules,actions,10000);
    }

    /** A bounded fraction of a configured completed action; no arbitrary XP or identities from clients. */
    public Map<String, Long> awardScaled(UUID actor, Rules rules, String action, int scale) {
        return awardTogetherScaled(actor,rules,List.of(action),scale);
    }

    public Map<String, Long> awardTogetherScaled(UUID actor, Rules rules, List<String> actions, int scale) {
        Objects.requireNonNull(actor, "actor");
        if(scale<0||scale>10000)throw new IllegalArgumentException("Invalid reward scale");
        if (actions.isEmpty() || actions.size() > 2 || new HashSet<>(actions).size() != actions.size())
            throw new IllegalArgumentException("Invalid linked actions");
        Map<String, Long> awards = new LinkedHashMap<>();
        for (String action : actions) {
            rules.awardsFor(action).forEach((track, xp) -> awards.merge(track, xp, Math::addExact));
        }
        if (awards.size() > AwardNotice.MAX_GAINS) throw new IllegalArgumentException("Too many linked awards");
        Map<String, Long> existing = actors.getOrDefault(actor, Map.of());
        Map<String, Long> updates = new HashMap<>();
        Map<String, Long> applied = new LinkedHashMap<>();
        for (var entry : awards.entrySet()) {
            String track = entry.getKey();
            long old = existing.getOrDefault(track, 0L);
            long remaining = Math.max(0, rules.track(track).capXp() - old);
            long delta = Math.min(remaining, (entry.getValue()*scale+5000)/10000);
            applied.put(track, delta);
            if (delta > 0) updates.put(track, old + delta);
        }
        if (!updates.isEmpty()) {
            if (!actors.containsKey(actor) && actors.size() == MAX_ACTORS) throw new IllegalStateException("Actor limit reached");
            int added = (int) updates.keySet().stream().filter(k -> !existing.containsKey(k)).count();
            if (existing.size() + added > MAX_TRACKS_PER_ACTOR) throw new IllegalStateException("Track limit reached");
            actors.computeIfAbsent(actor, ignored -> new HashMap<>()).putAll(updates);
            dirty = true;
        }
        return Map.copyOf(applied);
    }

    public void write(OutputStream output) throws IOException {
        DataOutputStream data = new DataOutputStream(output);
        data.writeInt(MAGIC);
        data.writeInt(VERSION);
        data.writeInt(actors.size());
        for (var actor : new TreeMap<>(actors).entrySet()) {
            data.writeLong(actor.getKey().getMostSignificantBits());
            data.writeLong(actor.getKey().getLeastSignificantBits());
            data.writeInt(actor.getValue().size());
            for (var track : new TreeMap<>(actor.getValue()).entrySet()) {
                data.writeUTF(track.getKey());
                data.writeLong(track.getValue());
            }
        }
        data.flush();
    }

    public static ProgressionStore read(InputStream input) throws IOException {
        DataInputStream data = new DataInputStream(input);
        if (data.readInt() != MAGIC || data.readInt() != VERSION) throw new IOException("Unsupported RPG progression format");
        var store = new ProgressionStore();
        int count = boundedCount(data.readInt(), MAX_ACTORS);
        for (int i = 0; i < count; i++) {
            UUID actor = new UUID(data.readLong(), data.readLong());
            int size = boundedCount(data.readInt(), MAX_TRACKS_PER_ACTOR);
            Map<String, Long> tracks = new HashMap<>();
            for (int j = 0; j < size; j++) {
                String track = data.readUTF();
                try { Ids.require(track); }
                catch (IllegalArgumentException e) { throw new IOException("Invalid saved track ID", e); }
                long xp = data.readLong();
                if (xp <= 0 || tracks.putIfAbsent(track, xp) != null) throw new IOException("Invalid or duplicate XP record");
            }
            if (tracks.isEmpty() || store.actors.putIfAbsent(actor, tracks) != null) throw new IOException("Empty or duplicate actor");
        }
        if (data.read() != -1) throw new IOException("Unexpected trailing progression data");
        return store;
    }

    private static int boundedCount(int n, int max) throws IOException {
        if (n < 0 || n > max) throw new IOException("Invalid progression record count");
        return n;
    }
}
