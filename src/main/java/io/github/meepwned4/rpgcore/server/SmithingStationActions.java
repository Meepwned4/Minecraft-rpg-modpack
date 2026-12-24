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
                &&level.hasChunkAt(pos)&&level.getBlockState(pos).is(SmithingContent.block(station))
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
        if(plan.metallurgy().remainder()!=null&&inventory.getItem(1).getCount()!=plan.costs().second())return false;
        if(plan.inPlace())return inventory.getItem(0).getCount()==plan.costs().first()&&produced.getCount()<=produced.getMaxStackSize();
        var old=inventory.getItem(OUTPUT);
        return (old.isEmpty()||ItemStack.isSameItemSameComponents(old,produced))&&old.getCount()+produced.getCount()<=produced.getMaxStackSize();
    }
    /** Commit one validated action. A workpiece is never duplicated or awarded until FINISH succeeds. */
    public static Optional<Smithing.Plan> execute(LivingEntity actor,ServerLevel level,BlockPos pos,Smithing.Station station,Container inventory,Smithing.Operation operation){
        var maybe=preview(actor,level,pos,station,inventory,operation);if(maybe.isEmpty())return Optional.empty();
        var p=maybe.get();var result=SmithingItems.output(p,inventory.getItem(0));if(!fits(inventory,p,result))return Optional.empty();
        for(int i=0;i<4;i++)if(p.costs().slot(i)>0)inventory.removeItem(i,p.costs().slot(i));
        wear(inventory,4,p.costs().wear());
        wear(inventory,1,p.metallurgy().moldWear());
        if(p.metallurgy().remainder()!=null)inventory.setItem(1,new ItemStack(SmithingContent.resolve(p.metallurgy().remainder())));
        if(p.inPlace())inventory.setItem(0,result);
        else {
            var old=inventory.getItem(OUTPUT);
            if(old.isEmpty())inventory.setItem(OUTPUT,result);else old.grow(result.getCount());
        }
        inventory.setChanged();var server=level.getServer();
        if(RpgCoreApi.smithingAwardEnabled(server,p.awardAction()))
            for(int i=0;i<p.awardCount();i++)RpgCoreApi.awardCompletedAction(server,actor.getUUID(),p.awardAction());
        if(p.costs().wear()>0){
            actor.swing(InteractionHand.MAIN_HAND);
            level.playSound(null,pos,SoundEvents.ANVIL_USE,SoundSource.BLOCKS,.35f,1.35f);
        }
        return Optional.of(p);
    }
    private static void wear(Container inventory,int slot,int amount){
        if(amount==0)return;var tool=inventory.getItem(slot);int damage=tool.getDamageValue()+amount;
        if(damage>=tool.getMaxDamage())inventory.setItem(slot,ItemStack.EMPTY);else tool.setDamageValue(damage);
    }
    /** Plan a commission before walking to a station. This is advice only; execute() revalidates real inventories. */
    public static SmithingOrder.Decision adviseOrder(LivingEntity actor,ServerLevel level,SmithingOrder.Order order,
                                                     ItemStack stock,ItemStack fuel,ItemStack hammer,ItemStack haft){
        if(!level.getServer().isSameThread()||actor.level()!=level||!actor.isAlive()||actor.isRemoved()||actor instanceof FakePlayer||
                !RpgCoreApi.isReady(level.getServer()))return SmithingOrder.Decision.blocked(SmithingOrder.Status.INCOMPATIBLE_STOCK);
        return SmithingOrder.next(RpgCoreApi.smithing(level.getServer()),order,SmithingItems.input(stock),SmithingItems.input(fuel),
                SmithingItems.input(hammer),SmithingItems.input(haft),level(actor,level),level.getServer().overworld().getGameTime());
    }
    /** Advanced orders share the same actor's level and real server-owned stock; advice has no side effects. */
    public static SmithingMetallurgy.Decision adviseCasting(LivingEntity actor,ServerLevel level,Smithing.Operation shape,ItemStack stock,ItemStack mold,ItemStack fuel,ItemStack medium){
        if(!canAdvise(actor,level))return new SmithingMetallurgy.Decision(SmithingMetallurgy.Status.INCOMPATIBLE,null);
        return SmithingMetallurgy.castingOrder(RpgCoreApi.smithing(level.getServer()),shape,SmithingItems.input(stock),SmithingItems.input(mold),SmithingItems.input(fuel),SmithingItems.input(medium),level(actor,level),level.getServer().overworld().getGameTime());
    }
    public static SmithingMetallurgy.Decision adviseTreatment(LivingEntity actor,ServerLevel level,SmithingMetallurgy.Treatment target,ItemStack stock,ItemStack fuel,ItemStack medium){
        if(!canAdvise(actor,level))return new SmithingMetallurgy.Decision(SmithingMetallurgy.Status.INCOMPATIBLE,null);
        return SmithingMetallurgy.treatmentOrder(RpgCoreApi.smithing(level.getServer()),target,SmithingItems.input(stock),SmithingItems.input(fuel),SmithingItems.input(medium),level(actor,level),level.getServer().overworld().getGameTime());
    }
    public static SmithingMetallurgy.Decision adviseArmor(LivingEntity actor,ServerLevel level,Smithing.Operation product,ItemStack plate,ItemStack fitting,ItemStack lining,ItemStack hammer){
        if(!canAdvise(actor,level))return new SmithingMetallurgy.Decision(SmithingMetallurgy.Status.INCOMPATIBLE,null);
        return SmithingMetallurgy.protectionOrder(RpgCoreApi.smithing(level.getServer()),product,SmithingItems.input(plate),SmithingItems.input(fitting),SmithingItems.input(lining),SmithingItems.input(hammer),level(actor,level),level.getServer().overworld().getGameTime());
    }
    private static boolean canAdvise(LivingEntity actor,ServerLevel level){
        return level.getServer().isSameThread()&&actor.level()==level&&actor.isAlive()&&!actor.isRemoved()&&!(actor instanceof FakePlayer)&&RpgCoreApi.isReady(level.getServer());
    }
    /** NPC decision aid. The job must still move stock/fuel between real stations and call execute for every action. */
    public static Optional<Smithing.Operation> recommendWork(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory){
        if(!permitted(actor,level,pos,Smithing.Station.ANVIL,inventory)||!inventory.getItem(1).isEmpty()||!inventory.getItem(2).isEmpty()||!inventory.getItem(3).isEmpty())return Optional.empty();
        var list=inputs(inventory);if(list==null)return Optional.empty();
        return SmithingWork.recommend(RpgCoreApi.smithing(level.getServer()),list.get(0),list.get(4),
                level(actor,level),level.getServer().overworld().getGameTime());
    }
}
