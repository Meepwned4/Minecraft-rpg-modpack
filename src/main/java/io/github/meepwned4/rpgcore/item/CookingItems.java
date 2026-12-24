package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import java.util.Optional;
import java.util.List;

/** Versioned, identity-checked recipe batches. Vanilla consumption uses the actual FOOD component. */
public final class CookingItems {
    private static final String KEY="rpg_core:cooking_batch";
    private CookingItems(){}
    public static String id(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    public static Optional<Cooking.Batch> read(ItemStack stack){
        if(stack.isEmpty())return Optional.empty();
        var root=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(!root.contains(KEY,Tag.TAG_COMPOUND))return Optional.empty();var n=root.getCompound(KEY);
        if(!n.contains("version",Tag.TAG_INT)||n.getInt("version")!=Cooking.DATA_VERSION||!n.contains("recipe",Tag.TAG_STRING)
                ||!n.contains("quality",Tag.TAG_INT)||!n.contains("nutrition",Tag.TAG_INT)||!n.contains("saturation",Tag.TAG_INT))return Optional.empty();
        try{
            var batch=new Cooking.Batch(n.getString("recipe"),n.getInt("quality"),n.getInt("nutrition"),n.getInt("saturation"));
            var r=CookingCatalog.recipe(batch.recipe()).orElse(null);
            if(r==null||!r.output().equals(id(stack))||batch.nutrition()<r.nutrition()||batch.nutrition()>r.nutrition()+2
                    ||batch.saturation()<r.saturation()||batch.saturation()>r.saturation()+5000
                    ||(!r.edible()&&(batch.nutrition()!=0||batch.saturation()!=0)))return Optional.empty();
            return Optional.of(batch);
        }catch(IllegalArgumentException bad){return Optional.empty();}
    }
    /** Item identity + stored grade is the canonical infusion; ungraded creative food gets minimum duration. */
    public static List<EnchantedCuisine.Effect> enchantments(ItemStack stack){
        if(stack.isEmpty()||!stack.has(DataComponents.FOOD))return List.of();
        var recipe=CookingCatalog.product(id(stack)).orElse(null);
        if(recipe==null||!recipe.enchanted())return List.of();
        return EnchantedCuisine.effects(recipe,read(stack).orElse(null));
    }
    public static Cooking.Input input(ItemStack stack){
        if(stack.isEmpty()||stack.getCount()>99)return null;
        int q=read(stack).map(Cooking.Batch::quality).orElseGet(()->FarmItems.read(stack).map(Farming.Batch::quality).orElse(-1));
        return new Cooking.Input(id(stack),stack.getCount(),q);
    }
    public static ItemStack output(Cooking.Plan plan){
        var recipe=plan.recipe();var b=plan.batch();var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse(recipe.output()));
        if(item==Items.AIR)return ItemStack.EMPTY;
        var result=new ItemStack(item,recipe.count());
        CustomData.update(DataComponents.CUSTOM_DATA,result,root->{
            var tag=new CompoundTag();tag.putInt("version",Cooking.DATA_VERSION);tag.putString("recipe",b.recipe());
            tag.putInt("quality",b.quality());tag.putInt("nutrition",b.nutrition());tag.putInt("saturation",b.saturation());root.put(KEY,tag);
        });
        if(recipe.edible())result.set(DataComponents.FOOD,CookingContent.food(recipe,b.nutrition(),b.saturation()));
        return result;
    }
    public static ItemStack remainder(Cooking.Recipe recipe){
        if(recipe.remainder()==null)return ItemStack.EMPTY;
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse(recipe.remainder()));
        return item==Items.AIR?ItemStack.EMPTY:new ItemStack(item,recipe.remainderCount());
    }
}
