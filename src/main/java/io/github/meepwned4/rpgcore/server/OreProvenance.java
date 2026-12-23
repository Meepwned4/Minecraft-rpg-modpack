package io.github.meepwned4.rpgcore.server;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Sparse, dimension-local exclusions for non-creative placements, moved and fluid-generated mining blocks. */
final class OreProvenance extends SavedData {
    // Keep the original SavedData key so existing ore exclusions remain intact.
    private static final String NAME = "rpg_core_ore_provenance";
    private final LongOpenHashSet excluded = new LongOpenHashSet();

    static OreProvenance wood(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(OreProvenance::new, OreProvenance::load),
                "rpg_core_wood_provenance");
    }

    static OreProvenance get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(OreProvenance::new, OreProvenance::load), NAME);
    }

    private static OreProvenance load(CompoundTag tag, HolderLookup.Provider registries) {
        OreProvenance data = new OreProvenance();
        for (long position : tag.getLongArray("excluded")) data.excluded.add(position);
        return data;
    }

    boolean contains(BlockPos pos) { return excluded.contains(pos.asLong()); }

    void exclude(BlockPos pos) {
        if (excluded.add(pos.asLong())) setDirty();
    }

    /** A real creative placement explicitly permits a later legitimate harvest. */
    void allow(BlockPos pos) {
        if (excluded.remove(pos.asLong())) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        long[] positions = excluded.toLongArray();
        java.util.Arrays.sort(positions);
        tag.putLongArray("excluded", positions);
        return tag;
    }
}
