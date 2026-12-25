package io.github.meepwned4.rpgcore.core;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Actor-scoped, monotonic arcane discovery progress.
 * This is pure core state: server adapters decide what game actions qualify
 * for each transition and how entries are presented in the journal.
 */
public final class MagicKnowledge {
    public enum Stage {
        OBSERVED, INVESTIGATED, EXPERIMENTED, UNDERSTOOD;
        public Stage next() {
            return this == UNDERSTOOD ? UNDERSTOOD : values()[ordinal() + 1];
        }
    }

    public record Discovery(String id, String category, String title, String detail, Stage stage) {
        public Discovery {
            Ids.require(id);
            Objects.requireNonNull(category);
            Objects.requireNonNull(title);
            Objects.requireNonNull(detail);
            Objects.requireNonNull(stage);
            if (!id.startsWith("rpg_core:") || category.isBlank() || category.length() > 48
                    || title.isBlank() || title.length() > 96 || detail.length() > 2_048) {
                throw new IllegalArgumentException("Invalid arcane discovery");
            }
        }
    }

    private final Map<String, Discovery> entries = new LinkedHashMap<>();

    /** Adds first observation; repeat observations are idempotent. */
    public boolean observe(String id, String category, String title, String detail) {
        Discovery incoming = new Discovery(id, category, title, detail, Stage.OBSERVED);
        if (entries.containsKey(id)) return false;
        entries.put(id, incoming);
        return true;
    }

    /**
     * Advances one stage only. Advancement requires an existing discovery and
     * never skips a stage; already reached stages are idempotent.
     */
    public boolean advance(String id, Stage target, String detail) {
        Objects.requireNonNull(target);
        Objects.requireNonNull(detail);
        Discovery current = entries.get(id);
        if (current == null) throw new IllegalArgumentException("Unknown discovery: " + id);
        if (detail.length() > 2_048) throw new IllegalArgumentException("Discovery detail too long");
        if (target.ordinal() <= current.stage().ordinal()) return false;
        if (target.ordinal() != current.stage().ordinal() + 1) {
            throw new IllegalArgumentException("Discovery stages must advance sequentially");
        }
        String merged = current.detail().isBlank() ? detail
                : detail.isBlank() ? current.detail() : current.detail() + "\n" + detail;
        if (merged.length() > 2_048) throw new IllegalArgumentException("Combined discovery detail too long");
        entries.put(id, new Discovery(id, current.category(), current.title(), merged, target));
        return true;
    }

    /** Restores validated persisted state; duplicate IDs are rejected. */
    public void restore(Discovery discovery) {
        Objects.requireNonNull(discovery);
        if (entries.putIfAbsent(discovery.id(), discovery) != null)
            throw new IllegalArgumentException("Duplicate discovery: " + discovery.id());
    }

    public Discovery get(String id) { return entries.get(id); }

    public Map<String, Discovery> snapshot() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(entries));
    }

    public int size() { return entries.size(); }
}
