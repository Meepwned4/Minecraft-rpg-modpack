package io.github.meepwned4.rpgcore.item;

import io.github.meepwned4.rpgcore.core.Combat.Discipline;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;

/** Shared item classification for actual combat and client read-only tooltips.
 * Tags allow the modpack/data packs to classify additional weapon families. */
public final class CombatEquipment {
    private CombatEquipment(){}
    private static TagKey<Item> tag(String path){
        return TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("rpg_core",path));
    }
    public static final TagKey<Item> BLADES=tag("combat_blades"), HEAVY=tag("combat_heavy_weapons"),
            POLEARMS=tag("combat_polearms"), ARCHERY=tag("combat_archery"), SHIELDS=tag("combat_shields");
    public static Discipline melee(ItemStack stack){
        if(stack.isEmpty())return Discipline.UNARMED;
        if(stack.is(POLEARMS)||stack.getItem() instanceof TridentItem)return Discipline.POLEARMS;
        if(stack.is(HEAVY)||stack.getItem() instanceof AxeItem||stack.getItem() instanceof MaceItem)return Discipline.HEAVY_WEAPONS;
        if(stack.is(BLADES)||stack.getItem() instanceof SwordItem)return Discipline.BLADES;
        return null;
    }
    public static boolean shield(ItemStack stack){return !stack.isEmpty()&&(stack.is(SHIELDS)||stack.getItem() instanceof ShieldItem);}
    public static Discipline equipment(ItemStack stack){
        if(stack.isEmpty())return null;
        if(shield(stack)||stack.getItem() instanceof ArmorItem)return Discipline.DEFENSE;
        if(stack.is(ARCHERY)||stack.getItem() instanceof BowItem||stack.getItem() instanceof CrossbowItem)return Discipline.ARCHERY;
        return melee(stack);
    }
}
