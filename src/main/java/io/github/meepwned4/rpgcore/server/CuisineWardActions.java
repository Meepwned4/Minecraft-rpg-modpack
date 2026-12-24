package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.EnchantedCuisine;
import io.github.meepwned4.rpgcore.item.CuisineEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Damage types are deliberately narrow; implicit ordinary melee/arrow damage never counts as magic. */
public final class CuisineWardActions {
    public static final TagKey<DamageType> ARCANE=TagKey.create(Registries.DAMAGE_TYPE,ResourceLocation.fromNamespaceAndPath("rpg_core","arcane_damage"));
    public void register(){NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::beforeDamage);}
    private void beforeDamage(LivingDamageEvent.Pre event){
        var target=event.getEntity();
        if(!(target.level() instanceof ServerLevel level)||!level.getServer().isSameThread()||!target.isAlive())return;
        var frost=target.getEffect(CuisineEffects.FROST_WARD);var ley=target.getEffect(CuisineEffects.LEY_WARD);
        if(frost==null&&ley==null)return;
        var source=event.getSource();
        var damage=event.getNewDamage();
        if(!Float.isFinite(damage)||damage<=0)return;
        float adjusted=EnchantedCuisine.defend(damage,source.is(DamageTypeTags.IS_FIRE),source.is(ARCANE),
                source.is(DamageTypeTags.BYPASSES_EFFECTS)||source.is(DamageTypeTags.BYPASSES_RESISTANCE),
                frost==null?-1:frost.getAmplifier(),ley==null?-1:ley.getAmplifier());
        if(adjusted!=damage)event.setNewDamage(adjusted);
    }
}
