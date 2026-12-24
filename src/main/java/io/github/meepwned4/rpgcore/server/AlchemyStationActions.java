package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayer;
import java.util.*;

/** Trusted actor work and actual native consumption/throw entry points. No client-supplied XP or grades. */
public final class AlchemyStationActions {
    public static final String NPC_MARKER="rpg_core_alchemy_actor";
    private static final TagKey<EntityType<?>> ACTORS=TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.fromNamespaceAndPath("rpg_core","alchemy_actors"));
    private AlchemyStationActions(){}
    private static boolean actor(LivingEntity actor){
        return actor.isAlive()&&!actor.isRemoved()&&!(actor instanceof FakePlayer)
                &&(actor instanceof Player p?!p.isCreative()&&!p.isSpectator():actor.getType().is(ACTORS)||actor.getTags().contains(NPC_MARKER));
    }
    public static boolean permitted(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory){
        return level.getServer().isSameThread()&&RpgCoreApi.isReady(level.getServer())&&actor(actor)&&actor.level()==level
                &&level.hasChunkAt(pos)&&actor.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64
                &&(!(actor instanceof Player p)||level.mayInteract(p,pos))&&level.getBlockState(pos).is(AlchemyContent.TABLE.get())
                &&inventory.getContainerSize()==Alchemy.SLOTS;
    }
    private static boolean fits(Container inventory,ItemStack existing,ItemStack output){
        return !output.isEmpty()&&Cooking.fits(existing.getCount(),output.getCount(),
                Math.min(inventory.getMaxStackSize(),output.getMaxStackSize()),existing.isEmpty()||ItemStack.isSameItemSameComponents(existing,output));
    }
    public static Alchemy.Decision advise(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory,String id){
        if(!permitted(actor,level,pos,inventory))return Alchemy.Decision.blocked(Alchemy.Status.UNAVAILABLE);
        var recipe=AlchemyCatalog.recipe(id).orElse(null);if(recipe==null)return Alchemy.Decision.blocked(Alchemy.Status.UNAVAILABLE);
        var server=level.getServer();if(!RpgCoreApi.alchemyEnabled(server,recipe.method().action()))return Alchemy.Decision.blocked(Alchemy.Status.DISABLED);
        var inputs=new ArrayList<Alchemy.Input>();
        for(int i=0;i<Alchemy.INPUTS;i++){
            var stack=inventory.getItem(i);var in=AlchemyItems.input(stack);
            if(!stack.isEmpty()&&in==null)return Alchemy.Decision.blocked(Alchemy.Status.UNAVAILABLE);inputs.add(in);
        }
        var d=Alchemy.advise(RpgCoreApi.alchemy(server),RpgCoreApi.alchemyProgress(server,actor.getUUID()),recipe,inputs);
        if(d.status()!=Alchemy.Status.READY)return d;
        if(!fits(inventory,inventory.getItem(Alchemy.OUTPUT),AlchemyItems.output(d.plan())))return Alchemy.Decision.blocked(Alchemy.Status.OUTPUT_BLOCKED);
        if(recipe.returnedBottles()>0&&!fits(inventory,inventory.getItem(Alchemy.RETURN),AlchemyItems.returned(recipe)))return Alchemy.Decision.blocked(Alchemy.Status.RETURN_BLOCKED);
        return d;
    }
    public static Optional<Alchemy.Plan> execute(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory,String id){
        var decision=advise(actor,level,pos,inventory,id);if(decision.status()!=Alchemy.Status.READY)return Optional.empty();
        var plan=decision.plan();var output=AlchemyItems.output(plan);var returned=AlchemyItems.returned(plan.recipe());
        for(int i=0;i<Alchemy.INPUTS;i++)if(plan.consumed().get(i)>0)inventory.removeItem(i,plan.consumed().get(i));
        merge(inventory,Alchemy.OUTPUT,output);if(!returned.isEmpty())merge(inventory,Alchemy.RETURN,returned);
        inventory.setChanged();RpgCoreApi.awardCompletedAction(level.getServer(),actor.getUUID(),plan.recipe().method().action());
        actor.swing(InteractionHand.MAIN_HAND);return Optional.of(plan);
    }
    private static void merge(Container inventory,int slot,ItemStack output){
        var old=inventory.getItem(slot);if(old.isEmpty())inventory.setItem(slot,output);else old.grow(output.getCount());
    }
    public static Optional<Alchemy.Plan> brewNpc(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory,String recipeId){
        return actor instanceof Player?Optional.empty():execute(actor,level,pos,inventory,recipeId);
    }
    private static boolean usePermitted(LivingEntity actor,ServerLevel level){
        return !(actor instanceof Player)&&actor(actor)&&actor.level()==level&&level.getServer().isSameThread()&&!actor.isUsingItem();
    }
    /** Starts actual native item use, so interruption does not grant effects or consume a bottle. */
    public static boolean drinkNpc(LivingEntity actor,ServerLevel level,InteractionHand hand){
        if(!usePermitted(actor,level))return false;var stack=actor.getItemInHand(hand);
        var recipe=AlchemyCatalog.product(AlchemyItems.id(stack)).orElse(null);
        if(stack.isEmpty()||recipe==null||recipe.splash()||stack.getCount()!=1)return false;
        actor.startUsingItem(hand);return actor.isUsingItem();
    }
    /** Launch the real native splash projectile from the NPC's current aim. AI chooses that aim. */
    public static boolean throwNpc(LivingEntity actor,ServerLevel level,InteractionHand hand){
        if(!usePermitted(actor,level))return false;var stack=actor.getItemInHand(hand);
        var recipe=AlchemyCatalog.product(AlchemyItems.id(stack)).orElse(null);
        if(stack.isEmpty()||recipe==null||!recipe.splash()||stack.getCount()!=1)return false;
        var projectile=new ThrownPotion(level,actor);projectile.setItem(stack.copy());
        projectile.shootFromRotation(actor,actor.getXRot(),actor.getYRot(),-20.0f,.5f,1.0f);
        if(!level.addFreshEntity(projectile))return false;
        stack.shrink(1);actor.swing(hand);return true;
    }
}
