package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.Optional;

/** One authoritative transaction used by the player bench and by workers. */
public final class WoodworkingStationActions {
    private WoodworkingStationActions(){}
    public static Optional<Woodworking.Result> plan(LivingEntity actor,ServerLevel level,Container work,Woodworking.Operation op){
        if(work.getContainerSize()!=4||!RpgCoreApi.isReady(level.getServer())||!level.getServer().isSameThread())return Optional.empty();
        var stock=work.getItem(0);var kit=work.getItem(1);var binder=work.getItem(2);
        if(stock.isEmpty()||stock.getCount()>99||kit.isEmpty()||kit.getCount()!=1||!kit.isDamageableItem())return Optional.empty();
        String id=NpcHarvest.id(stock);
        int prior=Woodworking.stock(id).filter(s->Woodworking.PRODUCTS.contains(s.form())).map(s->WoodworkingItems.workmanship(stock)).orElse(-1);
        var input=new Woodworking.Input(id,stock.getCount(),MaterialQualityItems.read(stock).orElse(null),MaterialQualityItems.readTraits(stock).orElse(null),prior);
        var server=level.getServer();
        return Woodworking.plan(RpgCoreApi.woodworking(server),RpgCoreApi.woodworkingProgress(server,actor.getUUID()),input,
                NpcHarvest.id(kit),kit.getMaxDamage()-kit.getDamageValue(),binder.is(Items.STRING)?binder.getCount():0,op);
    }
    public static boolean fits(Container work,ItemStack result){
        var old=work.getItem(3);return !result.isEmpty()&&Woodworking.canFit(old.getCount(),result.getCount(),result.getMaxStackSize(),
                old.isEmpty()||ItemStack.isSameItemSameComponents(old,result));
    }
    public static boolean execute(LivingEntity actor,ServerLevel level,BlockPos pos,Container work,Woodworking.Operation op){
        if(actor instanceof FakePlayer||!actor.isAlive()||actor.level()!=level||!level.hasChunkAt(pos)
                ||actor.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>64
                ||!level.getBlockState(pos).is(WoodworkingContent.BENCH.get())
                ||actor instanceof Player p&&(p.isCreative()||p.isSpectator()||!level.mayInteract(p,pos)))return false;
        var maybe=plan(actor,level,work,op);if(maybe.isEmpty())return false;
        var result=maybe.get();var output=WoodworkingItems.output(result);if(!fits(work,output))return false;
        work.removeItem(0,1);if(op.string()>0)work.removeItem(2,op.string());
        var tool=work.getItem(1);tool.hurtAndBreak(result.wear(),level,actor,ignored->{});
        if(tool.isEmpty())work.setItem(1,ItemStack.EMPTY);
        var old=work.getItem(3);if(old.isEmpty())work.setItem(3,output);else old.grow(output.getCount());
        work.setChanged();var server=level.getServer();
        if(RpgCoreApi.woodworkingAwardEnabled(server,op.action()))RpgCoreApi.awardCompletedAction(server,actor.getUUID(),op.action());
        return true;
    }
}
