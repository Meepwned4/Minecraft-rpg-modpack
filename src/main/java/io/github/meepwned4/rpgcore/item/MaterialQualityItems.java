package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.MaterialQuality;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.Optional;

/** Versioned item metadata, coexisting with unrelated vanilla and mod custom data. */
public final class MaterialQualityItems {
    private static final String KEY = "rpg_core:material_quality";
    private MaterialQualityItems() {}

    public static boolean hasRecord(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains(KEY);
    }

    public static boolean writeIfAbsent(ItemStack stack, MaterialQuality.Value value) {
        if (stack.isEmpty() || hasRecord(stack)) return false;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> {
            var record = new CompoundTag();
            record.putInt("version", MaterialQuality.DATA_VERSION);
            record.putString("material", value.material());
            record.putInt("quality", value.quality());
            root.put(KEY, record);
        });
        return true;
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
