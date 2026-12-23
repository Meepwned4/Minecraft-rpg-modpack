package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.Woodworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Stackable, bounded workmanship data. It is not a replacement for raw material quality. */
public final class WoodworkingItems {
    private static final String KEY="rpg_core:woodworking";
    private WoodworkingItems(){}
    public static int workmanship(ItemStack stack) {
        CompoundTag root=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(!root.contains(KEY,Tag.TAG_COMPOUND)) return -1;
        var value=root.getCompound(KEY);
        if(!value.contains("version",Tag.TAG_INT)||value.getInt("version")!=Woodworking.DATA_VERSION
                ||!value.contains("workmanship",Tag.TAG_INT)) return -1;
        int amount=value.getInt("workmanship");
        return amount<0||amount>Woodworking.UNIT?-1:amount;
    }
    public static ItemStack output(Woodworking.Result plan) {
        ItemStack stack=new ItemStack(WoodworkingContent.product(plan.item()),plan.count());
        CustomData.update(DataComponents.CUSTOM_DATA,stack,root->{
            var record=new CompoundTag();
            record.putInt("version",Woodworking.DATA_VERSION);
            record.putInt("workmanship",plan.workmanship());
            root.put(KEY,record);
        });
        if(plan.grade()!=null) MaterialQualityItems.writeIfAbsent(stack,plan.grade(),plan.traits());
        if(plan.durability()>0) stack.set(DataComponents.MAX_DAMAGE,plan.durability());
        return stack;
    }
}
