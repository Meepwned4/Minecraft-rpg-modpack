package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.MaterialQuality;
import io.github.meepwned4.rpgcore.core.MaterialTraits;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Optional;

/** Versioned item metadata, coexisting with unrelated vanilla and mod custom data. */
public final class MaterialQualityItems {
    private static final String KEY = "rpg_core:material_quality";
    private static final String TRAITS = "rpg_core:material_traits";
    private MaterialQualityItems() {}

    public static boolean hasRecord(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(KEY);
    }

    public static boolean writeIfAbsent(ItemStack stack, MaterialQuality.Value value) {
        return writeIfAbsent(stack, value, null);
    }

    public static boolean writeIfAbsent(ItemStack stack, MaterialQuality.Value value, MaterialTraits traits) {
        if (stack.isEmpty() || hasRecord(stack)) return false;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            var record = new CompoundTag();
            record.putInt("version", MaterialQuality.DATA_VERSION);
            record.putString("material", value.material());
            record.putInt("quality", value.quality());
            root.put(KEY, record);
            if (traits != null && !root.contains(TRAITS)) {
                var properties = new CompoundTag();
                properties.putInt("version", MaterialTraits.DATA_VERSION);
                properties.putInt("affinity", traits.affinity());
                properties.putInt("flags", traits.flags());
                root.put(TRAITS, properties);
            }
        });
        return true;
    }

    public static Optional<MaterialTraits> readTraits(ItemStack stack) {
        var root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!root.contains(TRAITS, Tag.TAG_COMPOUND)) return Optional.empty();
        var properties = root.getCompound(TRAITS);
        if (!properties.contains("version", Tag.TAG_INT) || properties.getInt("version") != MaterialTraits.DATA_VERSION
                || !properties.contains("affinity", Tag.TAG_INT) || !properties.contains("flags", Tag.TAG_INT)) return Optional.empty();
        try { return Optional.of(new MaterialTraits(properties.getInt("affinity"), properties.getInt("flags"))); }
        catch (IllegalArgumentException malformed) { return Optional.empty(); }
    }

    public static Optional<MaterialQuality.Value> read(ItemStack stack) {
        var root = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!root.contains(KEY, Tag.TAG_COMPOUND)) return Optional.empty();
        var record = root.getCompound(KEY);
        if (!record.contains("version", Tag.TAG_INT) || record.getInt("version") != MaterialQuality.DATA_VERSION
                || !record.contains("material", Tag.TAG_STRING) || !record.contains("quality", Tag.TAG_INT))
            return Optional.empty();
        try {
            return Optional.of(new MaterialQuality.Value(record.getString("material"), record.getInt("quality")));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
