package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import java.util.Optional;

/** Crop batch metadata kept on actual ingredient/seed stacks, separate from ore/material quality. */
public final class FarmItems {
    private static final String KEY="rpg_core:farm_batch";
    private FarmItems(){}
    public static String id(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    public static Optional<Farming.Batch> read(ItemStack stack){
        if(stack.isEmpty())return Optional.empty();
        var root=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(!root.contains(KEY,Tag.TAG_COMPOUND))return Optional.empty();var n=root.getCompound(KEY);
        if(!n.contains("version",Tag.TAG_INT)||n.getInt("version")!=Farming.DATA_VERSION||!n.contains("crop",Tag.TAG_STRING)
                ||!n.contains("quality",Tag.TAG_INT)||!n.contains("vigor",Tag.TAG_INT)||!n.contains("generation",Tag.TAG_INT))return Optional.empty();
        try{
            var batch=new Farming.Batch(n.getString("crop"),n.getInt("quality"),n.getInt("vigor"),n.getInt("generation"));
            return FarmCatalog.crop(batch.crop()).filter(c->c.matches(id(stack))).map(c->batch);
        }catch(IllegalArgumentException ex){return Optional.empty();}
    }
    public static boolean writeIfAbsent(ItemStack stack,Farming.Batch batch){
        if(stack.isEmpty()||FarmCatalog.crop(batch.crop()).filter(c->c.matches(id(stack))).isEmpty()
                ||stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().contains(KEY))return false;
        CustomData.update(DataComponents.CUSTOM_DATA,stack,root->{
            var n=new CompoundTag();n.putInt("version",Farming.DATA_VERSION);n.putString("crop",batch.crop());
            n.putInt("quality",batch.quality());n.putInt("vigor",batch.vigor());n.putInt("generation",batch.generation());root.put(KEY,n);
        });return true;
    }
    public static Farming.Seed seed(ItemStack stack,FarmCatalog.Crop crop){
        return read(stack).filter(b->b.crop().equals(crop.id())&&id(stack).equals(crop.seed()))
                .map(Farming.Batch::seed).orElseGet(()->Farming.Seed.stock(crop));
    }
}
