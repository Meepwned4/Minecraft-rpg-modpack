package io.github.meepwned4.rpgcore.core;

import java.util.Objects;
import java.util.regex.Pattern;

/** Stable, namespaced keys shared by mods and persisted data. */
final class Ids {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    static String require(String id) {
        Objects.requireNonNull(id, "id");
        if (id.length() > 128 || !ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid namespaced ID: " + id);
        }
        return id;
    }
    private Ids() {}
}
