package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.*;

/**
 * Shared trusted-server work adapter. Both player menus and future NPC jobs use
 * the same six actual inventory slots, station/range checks, plan, and commit.
 * Never expose this API as a client packet accepting an actor or inventory.
 * NPC callers must own/control their supplied server-side inventory.
 */
public final class SmithingStationActions {
    private SmithingStationActions(){}
    public static final int OUTPUT=5;
    public static boolean permitted(LivingEntity actor,ServerLevel level,BlockPos pos,Smithing.Station station,Container inventory){
        return level.getServer().isSameThread()&&actor.level()==level&&actor.isAlive()&&!actor.isRemoved()
                &&!(actor instanceof FakePlayer)&&(!(actor instanceof Player p)||(!p.isCreative()&&!p.isSpectator()))
                &&actor.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64
                &&level.hasChunkAt(pos)&&level.getBlockState(pos).is(station==Smithing.Station.FORGE?SmithingContent.FORGE.get():SmithingContent.ANVIL.get())
                &&inventory.getContainerSize()==6&&RpgCoreApi.isReady(level.getServer());
    }
    public static int level(LivingEntity actor,ServerLevel level){
        var p=RpgCoreApi.smithingProgress(level.getServer(),actor.getUUID());return p==null?0:p.level();
    }
    private static List<Smithing.Input> inputs(Container inventory){
        List<Smithing.Input> list=new ArrayList<>(5);
        for(int i=0;i<5;i++){
            var stack=inventory.getItem(i);
            if(!stack.isEmpty()&&stack.getCount()>99)return null;
            var input=SmithingItems.input(stack);if(!stack.isEmpty()&&input==null)return null;list.add(input);
        }
        return list;
    }
    public static Optional<Smithing.Plan> preview(LivingEntity actor,ServerLevel level,BlockPos pos,Smithing.Station station,Container inventory,Smithing.Operation operation){
        if(operation.station()!=station||!permitted(actor,level,pos,station,inventory))return Optional.empty();
        var inputs=inputs(inventory);if(inputs==null)return Optional.empty();
        return Smithing.plan(RpgCoreApi.smithing(level.getServer()),operation,inputs,level(actor,level),level.getServer().overworld().getGameTime());
    }
    public static boolean fits(Container inventory,Smithing.Plan plan,ItemStack produced){
        if(produced.isEmpty())return false;
        if(plan.inPlace())return inventory.getItem(0).getCount()==plan.costs().first()&&produced.getCount()<=produced.getMaxStackSize();
        var old=inventory.getItem(OUTPUT);
        return (old.isEmpty()||ItemStack.isSameItemSameComponents(old,produced))&&old.getCount()+produced.getCount()<=produced.getMaxStackSize();
    }
    /** Commit one validated action. A workpiece is never duplicated or awarded until FINISH succeeds. */
    public static Optional<Smithing.Plan> execute(LivingEntity actor,ServerLevel level,BlockPos pos,Smithing.Station station,Container inventory,Smithing.Operation operation){
        var maybe=preview(actor,level,pos,station,inventory,operation);if(maybe.isEmpty())return Optional.empty();
        var p=maybe.get();var result=SmithingItems.output(p,inventory.getItem(0));if(!fits(inventory,p,result))return Optional.empty();
        for(int i=0;i<4;i++)if(p.costs().slot(i)>0)inventory.removeItem(i,p.costs().slot(i));
        if(p.costs().wear()>0){
            // Deterministic tool wear, identical for NPC and player; no enchantment RNG in the forging policy.
            var hammer=inventory.getItem(4);int damage=hammer.getDamageValue()+p.costs().wear();
            if(damage>=hammer.getMaxDamage())inventory.setItem(4,ItemStack.EMPTY);
            else hammer.setDamageValue(damage);
        }
        if(p.inPlace())inventory.setItem(0,result);
        else {
            var old=inventory.getItem(OUTPUT);
            if(old.isEmpty())inventory.setItem(OUTPUT,result);else old.grow(result.getCount());
        }
        inventory.setChanged();var server=level.getServer();
        if(RpgCoreApi.smithingAwardEnabled(server,p.awardAction()))RpgCoreApi.awardCompletedAction(server,actor.getUUID(),p.awardAction());
        if(p.costs().wear()>0){
            actor.swing(InteractionHand.MAIN_HAND);
            level.playSound(null,pos,SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.35f,1.35f);
        }
        return Optional.of(p);
    }
    /** Plan a commission before walking to a station. This is advice only; execute() revalidates real inventories. */
    public static SmithingOrder.Decision adviseOrder(LivingEntity actor,ServerLevel level,SmithingOrder.Order order,
                                                     ItemStack stock,ItemStack fuel,ItemStack hammer,ItemStack haft){
        if(!level.getServer().isSameThread()||actor.level()!=level||!actor.isAlive()||actor.isRemoved()||actor instanceof FakePlayer||
                !RpgCoreApi.isReady(level.getServer()))return SmithingOrder.Decision.blocked(SmithingOrder.Status.INCOMPATIBLE_STOCK);
        return SmithingOrder.next(RpgCoreApi.smithing(level.getServer()),order,SmithingItems.input(stock),SmithingItems.input(fuel),
                SmithingItems.input(hammer),SmithingItems.input(haft),level(actor,level),level.getServer().overworld().getGameTime());
    }
    /** NPC decision aid. The job must still move stock/fuel between real stations and call execute for every action. */
    public static Optional<Smithing.Operation> recommendWork(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory){
        if(!permitted(actor,level,pos,Smithing.Station.ANVIL,inventory)||!inventory.getItem(1).isEmpty()||!inventory.getItem(2).isEmpty()||!inventory.getItem(3).isEmpty())return Optional.empty();
        var list=inputs(inventory);if(list==null)return Optional.empty();
        return SmithingWork.recommend(RpgCoreApi.smithing(level.getServer()),list.get(0),list.get(4),
                level(actor,level),level.getServer().overworld().getGameTime());
    }
}
