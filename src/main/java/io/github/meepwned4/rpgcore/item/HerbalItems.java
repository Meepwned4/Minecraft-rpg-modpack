package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import java.util.Optional;

/** Persisted, identity-checked powders, extracts and remedies; no actor-specific item metadata. */
public final class HerbalItems {
    private static final String KEY="rpg_core:herbal_batch";
    private HerbalItems(){}
    public static String id(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    public static Optional<Herbalism.Batch> read(ItemStack stack){
        if(stack.isEmpty())return Optional.empty();
        var root=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(!root.contains(KEY,Tag.TAG_COMPOUND))return Optional.empty();var n=root.getCompound(KEY);
        if(!n.contains("version",Tag.TAG_INT)||n.getInt("version")!=Herbalism.DATA_VERSION
                ||!n.contains("recipe",Tag.TAG_STRING)||!n.contains("quality",Tag.TAG_INT))return Optional.empty();
        try{
            var b=new Herbalism.Batch(n.getString("recipe"),n.getInt("quality"));
            return HerbalCatalog.recipe(b.recipe()).filter(r->r.output().equals(id(stack))).map(r->b);
        }catch(IllegalArgumentException ex){return Optional.empty();}
    }
    public static Herbalism.Input input(ItemStack stack){
        if(stack.isEmpty()||stack.getCount()>99)return null;
        String id=id(stack);
        int q=read(stack).map(Herbalism.Batch::quality).orElseGet(()->FarmItems.read(stack).map(Farming.Batch::quality)
                .orElseGet(()->MaterialQualityItems.read(stack).filter(v->v.material().equals(id)).map(MaterialQuality.Value::quality).orElse(-1)));
        return new Herbalism.Input(id,stack.getCount(),q);
    }
    public static ItemStack output(Herbalism.Plan plan){
        var r=plan.recipe();var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse(r.output()));if(item==Items.AIR)return ItemStack.EMPTY;
        var result=new ItemStack(item);
        CustomData.update(DataComponents.CUSTOM_DATA,result,root->{
            var n=new CompoundTag();n.putInt("version",Herbalism.DATA_VERSION);n.putString("recipe",plan.batch().recipe());
            n.putInt("quality",plan.batch().quality());root.put(KEY,n);
        });
        return result;
    }
    public static ItemStack returned(Herbalism.Recipe recipe){
        if(recipe.returned()==null)return ItemStack.EMPTY;
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse(recipe.returned()));
        return item==Items.AIR?ItemStack.EMPTY:new ItemStack(item);
    }
    public static int remedyQuality(ItemStack stack){return read(stack).map(Herbalism.Batch::quality).orElse(0);}
}
