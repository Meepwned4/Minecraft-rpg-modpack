package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.EnchantedCuisine;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.List;

/** Native status effects used by enchanted cuisine; both wards are actual registered effects. */
public final class CuisineEffects {
    private CuisineEffects(){}
    private static final DeferredRegister<MobEffect> EFFECTS=DeferredRegister.create(Registries.MOB_EFFECT,"rpg_core");
    public static final DeferredHolder<MobEffect,MobEffect> FROST_WARD=EFFECTS.register("frost_ward",()->new Ward(0x8fcbe8));
    public static final DeferredHolder<MobEffect,MobEffect> LEY_WARD=EFFECTS.register("ley_ward",()->new Ward(0x61ab97));
    public static void register(IEventBus bus){EFFECTS.register(bus);}
    private static final class Ward extends MobEffect{
        private Ward(int color){super(MobEffectCategory.BENEFICIAL,color);}
    }
    public static Holder<MobEffect> holder(EnchantedCuisine.Kind kind){
        return switch(kind){
            case NIGHT_VISION->MobEffects.NIGHT_VISION;
            case FIRE_RESISTANCE->MobEffects.FIRE_RESISTANCE;
            case FROST_WARD->FROST_WARD;
            case INVISIBILITY->MobEffects.INVISIBILITY;
            case LEY_WARD->LEY_WARD;
            case REGENERATION->MobEffects.REGENERATION;
        };
    }
    public static void apply(LivingEntity consumer,List<EnchantedCuisine.Effect> effects){
        if(consumer.level().isClientSide||!consumer.isAlive())return;
        for(var effect:effects)
            consumer.addEffect(new MobEffectInstance(holder(effect.kind()),effect.durationTicks(),effect.amplifier()));
    }
}
