package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.*;

/** Trusted server API for menu and NPC jobs. NPC callers must own the actual supplied work inventory. */
public final class CookingStationActions {
    public static final String NPC_MARKER="rpg_core_cooking_actor";
    private static final TagKey<EntityType<?>> ACTORS=TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.fromNamespaceAndPath("rpg_core","cooking_actors"));
    private CookingStationActions(){}
    public static boolean permitted(LivingEntity actor,ServerLevel level,BlockPos pos,Container work){
        return level.getServer().isSameThread()&&actor.level()==level&&actor.isAlive()&&!actor.isRemoved()&&!(actor instanceof FakePlayer)
                &&(actor instanceof Player p?!p.isCreative()&&!p.isSpectator()&&level.mayInteract(p,pos):actor.getType().is(ACTORS)||actor.getTags().contains(NPC_MARKER))
                &&actor.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64&&level.hasChunkAt(pos)
                &&level.getBlockState(pos).is(CookingContent.STATION.get())&&work.getContainerSize()==Cooking.SLOTS&&RpgCoreApi.isReady(level.getServer());
    }
    private static boolean fits(Container work,ItemStack existing,ItemStack output){
        return !output.isEmpty()&&Cooking.fits(existing.getCount(),output.getCount(),Math.min(work.getMaxStackSize(),output.getMaxStackSize()),
                existing.isEmpty()||ItemStack.isSameItemSameComponents(existing,output));
    }
    public static Cooking.Decision advise(LivingEntity actor,ServerLevel level,BlockPos pos,Container work,String recipeId){
        if(!permitted(actor,level,pos,work))return Cooking.Decision.blocked(Cooking.Status.UNAVAILABLE);
        var recipe=CookingCatalog.recipe(recipeId).orElse(null);if(recipe==null)return Cooking.Decision.blocked(Cooking.Status.UNAVAILABLE);
        var server=level.getServer();
        if(!RpgCoreApi.cookingEnabled(server,recipe.method()))return Cooking.Decision.blocked(Cooking.Status.DISABLED);
        var inputs=new ArrayList<Cooking.Input>();
        for(int i=0;i<Cooking.INPUTS;i++){
            var s=work.getItem(i);var input=CookingItems.input(s);
            if(!s.isEmpty()&&input==null)return Cooking.Decision.blocked(Cooking.Status.UNAVAILABLE);inputs.add(input);
        }
        var d=Cooking.advise(RpgCoreApi.cooking(server),RpgCoreApi.cookingProgress(server,actor.getUUID()),recipe,inputs,CookingItems.input(work.getItem(Cooking.FUEL)));
        if(d.status()!=Cooking.Status.READY)return d;
        if(!fits(work,work.getItem(Cooking.OUTPUT),CookingItems.output(d.plan())))return Cooking.Decision.blocked(Cooking.Status.OUTPUT_BLOCKED);
        if(recipe.remainder()!=null&&!fits(work,work.getItem(Cooking.REMAINDER),CookingItems.remainder(recipe)))return Cooking.Decision.blocked(Cooking.Status.RETURN_BLOCKED);
        return d;
    }
    /** One complete action. No input, fuel, or XP changes before output and all container returns fit. */
    public static Optional<Cooking.Plan> execute(LivingEntity actor,ServerLevel level,BlockPos pos,Container work,String recipeId){
        var decision=advise(actor,level,pos,work,recipeId);if(decision.status()!=Cooking.Status.READY)return Optional.empty();
        var plan=decision.plan();var produced=CookingItems.output(plan);var remainder=CookingItems.remainder(plan.recipe());
        for(int i=0;i<Cooking.INPUTS;i++)if(plan.consumed().get(i)>0)work.removeItem(i,plan.consumed().get(i));
        if(plan.fuel()>0)work.removeItem(Cooking.FUEL,plan.fuel());
        merge(work,Cooking.OUTPUT,produced);if(!remainder.isEmpty())merge(work,Cooking.REMAINDER,remainder);
        work.setChanged();RpgCoreApi.awardCompletedAction(level.getServer(),actor.getUUID(),plan.recipe().method().action());
        actor.swing(InteractionHand.MAIN_HAND);
        return Optional.of(plan);
    }
    private static void merge(Container work,int slot,ItemStack output){
        var old=work.getItem(slot);if(old.isEmpty())work.setItem(slot,output);else old.grow(output.getCount());
    }
    /** Public NPC entry point, using exactly the same validated transaction. */
    public static Optional<Cooking.Plan> cookNpc(LivingEntity actor,ServerLevel level,BlockPos pos,Container work,String recipeId){
        return actor instanceof Player?Optional.empty():execute(actor,level,pos,work,recipeId);
    }
}
