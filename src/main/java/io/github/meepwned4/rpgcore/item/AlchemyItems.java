package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.*;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.CustomData;
import java.util.*;

/** Native potion components hold actual effect snapshots; validated batch metadata retains grade.
 * Splash conversion only accepts the correct source potion and matching canonical payload. */
public final class AlchemyItems {
    private static final String KEY="rpg_core:alchemy_batch";
    private AlchemyItems(){}
    public static String id(ItemStack stack){return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();}
    public static Holder<MobEffect> holder(Alchemy.Kind kind){
        return switch(kind){
            case HEALING->MobEffects.HEAL;case HARMING->MobEffects.HARM;
            case REGENERATION->MobEffects.REGENERATION;case STRENGTH->MobEffects.DAMAGE_BOOST;
            case SPEED->MobEffects.MOVEMENT_SPEED;case HASTE->MobEffects.DIG_SPEED;case RESISTANCE->MobEffects.DAMAGE_RESISTANCE;
            case ABSORPTION->MobEffects.ABSORPTION;case HEALTH_BOOST->MobEffects.HEALTH_BOOST;case JUMP_BOOST->MobEffects.JUMP;
            case NIGHT_VISION->MobEffects.NIGHT_VISION;case WATER_BREATHING->MobEffects.WATER_BREATHING;
            case SLOW_FALLING->MobEffects.SLOW_FALLING;case FIRE_RESISTANCE->MobEffects.FIRE_RESISTANCE;
            case INVISIBILITY->MobEffects.INVISIBILITY;case FROST_WARD->CuisineEffects.FROST_WARD;case LEY_WARD->CuisineEffects.LEY_WARD;
            case POISON->MobEffects.POISON;case WEAKNESS->MobEffects.WEAKNESS;case SLOWNESS->MobEffects.MOVEMENT_SLOWDOWN;
        };
    }
    public static PotionContents contents(Alchemy.Recipe recipe,int quality){
        return new PotionContents(Optional.empty(),Optional.of(recipe.color()),recipe.effects(quality).stream()
                .map(e->new MobEffectInstance(holder(e.kind()),e.durationTicks(),e.amplifier())).toList());
    }
    public static Optional<Alchemy.Batch> read(ItemStack stack){
        if(stack.isEmpty())return Optional.empty();
        var root=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        if(!root.contains(KEY,Tag.TAG_COMPOUND))return Optional.empty();var n=root.getCompound(KEY);
        if(!n.contains("version",Tag.TAG_INT)||n.getInt("version")!=Alchemy.DATA_VERSION
                ||!n.contains("recipe",Tag.TAG_STRING)||!n.contains("quality",Tag.TAG_INT))return Optional.empty();
        try{
            var b=new Alchemy.Batch(n.getString("recipe"),n.getInt("quality"));
            return AlchemyCatalog.product(id(stack)).filter(r->r.id().equals(b.recipe())).map(r->b);
        }catch(IllegalArgumentException ex){return Optional.empty();}
    }
    public static boolean validPayload(ItemStack stack,Alchemy.Recipe r,int grade){
        return r.id().equals(id(stack))&&contents(r,grade).equals(stack.get(DataComponents.POTION_CONTENTS));
    }
    public static Alchemy.Input input(ItemStack stack){
        if(stack.isEmpty()||stack.getCount()>99)return null;
        String id=id(stack);var recipe=AlchemyCatalog.product(id).orElse(null);
        if(recipe!=null){
            if(stack.getCount()!=1)return null;var batch=read(stack);
            boolean metadata=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().contains(KEY);
            if(metadata&&batch.isEmpty())return null;
            int quality=batch.map(Alchemy.Batch::quality).orElse(0);
            // A native payload changed by an external editor/rebalance cannot be upgraded or rerolled.
            if(!validPayload(stack,recipe,quality))return null;
            return new Alchemy.Input(id,stack.getCount(),quality);
        }
        var herbal=HerbalItems.input(stack);if(herbal==null)return null;
        int grade=herbal.quality();
        // Native redstone has a namespaced RPG material identity in recovered ore metadata.
        if(grade<0&&id.equals("minecraft:redstone"))
            grade=MaterialQualityItems.read(stack).filter(v->v.material().equals("rpg_core:redstone"))
                    .map(MaterialQuality.Value::quality).orElse(-1);
        return new Alchemy.Input(herbal.item(),herbal.count(),grade);
    }
    public static ItemStack output(Alchemy.Plan plan){
        var r=plan.recipe();var item=BuiltInRegistries.ITEM.get(ResourceLocation.parse(r.id()));if(item==Items.AIR)return ItemStack.EMPTY;
        var result=new ItemStack(item);
        result.set(DataComponents.POTION_CONTENTS,contents(r,plan.batch().quality()));
        CustomData.update(DataComponents.CUSTOM_DATA,result,root->{
            var n=new CompoundTag();n.putInt("version",Alchemy.DATA_VERSION);n.putString("recipe",r.id());n.putInt("quality",plan.batch().quality());root.put(KEY,n);
        });
        return result;
    }
    public static ItemStack returned(Alchemy.Recipe r){return r.returnedBottles()==0?ItemStack.EMPTY:new ItemStack(Items.GLASS_BOTTLE,r.returnedBottles());}
}
