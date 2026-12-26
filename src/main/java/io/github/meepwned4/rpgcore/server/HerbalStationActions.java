package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Single authoritative station transaction: no inputs or returns move unless the complete batch fits. */
public final class HerbalStationActions {
    private HerbalStationActions(){}
    public static boolean permitted(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory){
        return HerbalismActions.nearby(actor,level,pos)&&level.getBlockState(pos).is(HerbalContent.TABLE.get())
                &&inventory.getContainerSize()==Herbalism.SLOTS;
    }
    private static boolean fits(Container inventory,ItemStack existing,ItemStack output){
        return !output.isEmpty()&&Cooking.fits(existing.getCount(),output.getCount(),
                Math.min(inventory.getMaxStackSize(),output.getMaxStackSize()),existing.isEmpty()||ItemStack.isSameItemSameComponents(existing,output));
    }
    public static Herbalism.Decision advise(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory,String recipeId){
        if(!permitted(actor,level,pos,inventory))return Herbalism.Decision.blocked(Herbalism.Status.UNAVAILABLE);
        var recipe=HerbalCatalog.recipe(recipeId).orElse(null);if(recipe==null)return Herbalism.Decision.blocked(Herbalism.Status.UNAVAILABLE);
        var server=level.getServer();
        if(!RpgCoreApi.herbalEnabled(server,recipe.method().action()))return Herbalism.Decision.blocked(Herbalism.Status.DISABLED);
        var inputs=new ArrayList<Herbalism.Input>();
        for(int i=0;i<Herbalism.INPUTS;i++){
            var stack=inventory.getItem(i);var in=HerbalItems.input(stack);
            if(!stack.isEmpty()&&in==null)return Herbalism.Decision.blocked(Herbalism.Status.UNAVAILABLE);inputs.add(in);
        }
        var d=Herbalism.advise(RpgCoreApi.herbalism(server),RpgCoreApi.herbalProgress(server,actor.getUUID()),recipe,inputs);
        if(d.status()!=Herbalism.Status.READY)return d;
        if(!fits(inventory,inventory.getItem(Herbalism.OUTPUT),HerbalItems.output(d.plan())))return Herbalism.Decision.blocked(Herbalism.Status.OUTPUT_BLOCKED);
        if(recipe.returned()!=null&&!fits(inventory,inventory.getItem(Herbalism.RETURN),HerbalItems.returned(recipe)))return Herbalism.Decision.blocked(Herbalism.Status.RETURN_BLOCKED);
        return d;
    }
    public static Optional<Herbalism.Plan> execute(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory,String recipeId){
        var decision=advise(actor,level,pos,inventory,recipeId);if(decision.status()!=Herbalism.Status.READY)return Optional.empty();
        var plan=decision.plan();var product=HerbalItems.output(plan);var returned=HerbalItems.returned(plan.recipe());
        for(int i=0;i<Herbalism.INPUTS;i++)if(plan.consumed().get(i)>0)inventory.removeItem(i,plan.consumed().get(i));
        merge(inventory,Herbalism.OUTPUT,product);if(!returned.isEmpty())merge(inventory,Herbalism.RETURN,returned);
        inventory.setChanged();RpgCoreApi.awardCompletedAction(level.getServer(),actor.getUUID(),plan.recipe().method().action());\n        String recipePath=plan.recipe().id().substring(plan.recipe().id().indexOf(':')+1);\n        String discoveryId=\"rpg_core:recipe_\"+recipePath;\n        String ingredients=plan.recipe().ingredients().stream()\n                .map(input->input.count()+\"x \"+input.item()).collect(java.util.stream.Collectors.joining(\", \"));\n        RpgCoreApi.recordArcaneObservation(level.getServer(),actor.getUUID(),discoveryId,\"herbalism_recipe\",\n                plan.recipe().label(),\"Successfully prepared using: \"+ingredients+\". Output: \"+plan.recipe().output()+\".\");
        actor.swing(InteractionHand.MAIN_HAND);return Optional.of(plan);
    }
    private static void merge(Container inventory,int slot,ItemStack output){
        var old=inventory.getItem(slot);if(old.isEmpty())inventory.setItem(slot,output);else old.grow(output.getCount());
    }
    public static Optional<Herbalism.Plan> prepareNpc(LivingEntity actor,ServerLevel level,BlockPos pos,Container inventory,String recipeId){
        return actor instanceof Player?Optional.empty():execute(actor,level,pos,inventory,recipeId);
    }
}
