package io.github.meepwned4.rpgcore.core;

import java.util.*;
import java.util.function.Supplier;

/** Bounded, per-session cache of canonical generator samples. Access only on the owning server thread. */
public final class GeologySampleCache {
    private record Key(long seed, String dimension, Geology.Anchor anchor) {}
    private final int capacity;
    private final Map<Key, GeologicalEnvironment.Sample> entries = new LinkedHashMap<>(16, 0.75f, true);
    public GeologySampleCache(int capacity) {
        if (capacity < 1 || capacity > 8192) throw new IllegalArgumentException("Invalid sample cache capacity");
        this.capacity = capacity;
    }
    public GeologicalEnvironment.Sample get(long seed, String dimension, Geology.Anchor anchor,
                                             Supplier<GeologicalEnvironment.Sample> load) {
        var key = new Key(seed, Ids.require(dimension), Objects.requireNonNull(anchor));
        var sample = entries.get(key);
        if (sample != null) return sample;
        sample = Objects.requireNonNull(load.get());
        entries.put(key, sample);
        if (entries.size() > capacity) entries.remove(entries.keySet().iterator().next());
        return sample;
    }
    public int size() { return entries.size(); }
}
