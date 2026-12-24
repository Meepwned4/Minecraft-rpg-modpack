package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.entity.RpgWorker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** A trusted synchronous native removal + loot adapter, not a fake player.
 * Existing Mining/Forestry drop receipts, material grading, hazards and trace recovery remain authoritative. */
final class NpcHarvest {
    private record Receipt(RpgWorker actor,ServerLevel level,BlockPos pos,BlockState state){}
    private static final ThreadLocal<Receipt> ACTIVE=new ThreadLocal<>();
    static boolean accepts(BlockDropsEvent e){
        var r=ACTIVE.get();return r!=null&&r.actor==e.getBreaker()&&r.level==e.getLevel()&&r.pos.equals(e.getPos())&&r.state.equals(e.getState());
    }
    static String id(BlockState s){return BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();}
    static String id(ItemStack s){return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();}
    static boolean reachable(RpgWorker actor,ServerLevel level,BlockPos pos){
        if(!level.hasChunkAt(pos)||actor.distanceToSqr(Vec3.atCenterOf(pos))>16)return false;
        var hit=level.clip(new ClipContext(actor.getEyePosition(),Vec3.atCenterOf(pos),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,actor));
        return hit.getType()==HitResult.Type.MISS||hit.getBlockPos().equals(pos);
    }
    static boolean allowed(RpgWorker actor,ServerLevel level,BlockPos pos){
        if(!reachable(actor,level,pos)||!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                ||!level.getServer().isSameThread()||!actor.isAlive())return false;
        var state=level.getBlockState(pos);
        return state.canEntityDestroy(level,pos,actor)&&!NeoForge.EVENT_BUS.post(new LivingDestroyBlockEvent(actor,pos,state)).isCanceled();
    }
    static boolean valid(RpgWorker actor,ServerLevel level,BlockPos pos,NpcWork.Job job){
        if(!level.hasChunkAt(pos)||!actor.spec().equals(id(level.getBlockState(pos))))return false;
        var state=level.getBlockState(pos);if(state.hasBlockEntity()||state.getDestroySpeed(level,pos)<0)return false;
        if(job==NpcWork.Job.WOODCUTTING)return RpgCoreApi.woodcuttingEnabled(level.getServer(),actor.getUUID())
                &&RpgCoreApi.forestry(level.getServer()).timber(id(state))!=null&&!OreProvenance.wood(level).contains(pos);
        var category=MiningActions.categoryOf(state);
        return category!=null&&category.isSalvage()==(job==NpcWork.Job.SALVAGING)
                &&RpgCoreApi.hasAction(level.getServer(),category.action())&&!OreProvenance.get(level).contains(pos);
    }
    static double progress(RpgWorker actor,ServerLevel level,BlockPos pos,NpcWork.Job job){
        if(!valid(actor,level,pos,job)||!reachable(actor,level,pos))return 0;
        var state=level.getBlockState(pos);var tool=actor.getMainHandItem();
        if(!tool.is(job==NpcWork.Job.WOODCUTTING?ItemTags.AXES:ItemTags.PICKAXES)||!tool.isCorrectToolForDrops(state))return 0;
        int rate=job==NpcWork.Job.WOODCUTTING?RpgCoreApi.woodcuttingSpeedBasisPoints(level.getServer(),actor.getUUID(),id(tool)):
                job==NpcWork.Job.SALVAGING?10000:RpgCoreApi.miningSpeedBasisPoints(level.getServer(),actor.getUUID(),id(tool));
        return NpcWork.miningProgress(state.getDestroySpeed(level,pos),tool.getDestroySpeed(state),rate);
    }
    static boolean complete(RpgWorker actor,ServerLevel level,BlockPos pos,NpcWork.Job job){
        if(ACTIVE.get()!=null||!valid(actor,level,pos,job)||progress(actor,level,pos,job)<=0||!allowed(actor,level,pos))return false;
        var original=level.getBlockState(pos);var tool=actor.getMainHandItem();var used=tool.copy();
        int extra=job==NpcWork.Job.WOODCUTTING?RpgCoreApi.woodcuttingExtraWearBasisPoints(level.getServer(),actor.getUUID(),id(tool)):
                job==NpcWork.Job.SALVAGING?0:RpgCoreApi.miningExtraWearBasisPoints(level.getServer(),actor.getUUID(),id(tool));
        if(!level.removeBlock(pos,false)||level.getBlockState(pos).is(original.getBlock()))return false;
        ACTIVE.set(new Receipt(actor,level,pos.immutable(),original));
        try{Block.dropResources(original,level,pos,null,actor,used);}finally{ACTIVE.remove();}
        // ItemStack.mineBlock requires a Player in 1.21.1. Use the same native tool
        // component damage-per-block and LivingEntity durability path, not a fake player.
        var toolComponent=tool.get(DataComponents.TOOL);
        int normal=toolComponent==null?1:toolComponent.damagePerBlock();
        if(original.getDestroySpeed(level,pos)>0&&normal>0&&tool.isDamageableItem())
            tool.hurtAndBreak(normal,actor,EquipmentSlot.MAINHAND);
        if(!tool.isEmpty()&&tool.isDamageableItem()&&extra>0){
            String key=job==NpcWork.Job.WOODCUTTING?"rpg_core:woodcutting_wear_remainder":"rpg_core:mining_wear_remainder";
            int old=tool.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt(key);
            var charge=MiningWear.accrue(old<0||old>=10000?0:old,extra);
            CustomData.update(DataComponents.CUSTOM_DATA,tool,t->{if(charge.remainder()==0)t.remove(key);else t.putInt(key,charge.remainder());});
            if(charge.damageAttempts()>0)tool.hurtAndBreak(charge.damageAttempts(),actor,EquipmentSlot.MAINHAND);
        }
        return true;
    }
}
