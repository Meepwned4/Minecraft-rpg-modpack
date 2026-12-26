package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.*;

/** Wild herb gathering only. Cultivated harvest remains Farming; wild crops have no survival-placeable block item. */
public final class HerbalismActions {
    public static final String NPC_MARKER="rpg_core_herbalism_actor";
    private static final TagKey<EntityType<?>> ACTORS=TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.fromNamespaceAndPath("rpg_core","herbalism_actors"));
    private final Map<ServerLevel,CompletedBlockActions> pending=new IdentityHashMap<>();
    private record HerbDiscovery(String id, String title, String biome) {}
    private final Map<ServerLevel,Map<Long,HerbDiscovery>> discoveries=new IdentityHashMap<>();
    void register(){
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::drops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::inspect);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::remedyInteract);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::unload);
        NeoForge.EVENT_BUS.addListener(this::commands);
    }
    static boolean actor(LivingEntity actor){
        return actor.isAlive()&&!actor.isRemoved()&&!(actor instanceof FakePlayer)
                &&(actor instanceof Player p?!p.isCreative()&&!p.isSpectator():actor.getType().is(ACTORS)||actor.getTags().contains(NPC_MARKER));
    }
    private static boolean ready(ServerLevel level){return level.getServer().isSameThread()&&RpgCoreApi.isReady(level.getServer());}
    static boolean nearby(LivingEntity actor,ServerLevel level,BlockPos pos){
        return ready(level)&&actor(actor)&&actor.level()==level&&level.hasChunkAt(pos)
                &&actor.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64
                &&(!(actor instanceof Player p)||level.mayInteract(p,pos));
    }
    private static String id(BlockState state){return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();}
    private static int quality(ServerLevel level,BlockPos pos,LivingEntity actor,Herbalism.Source source){
        return Herbalism.wildQuality(RpgCoreApi.herbalism(level.getServer()),level.getSeed()^level.dimension().location().hashCode(),
                pos.asLong(),source.raw(),Herbalism.mastery(RpgCoreApi.herbalProgress(level.getServer(),actor.getUUID())));
    }
    private void drops(BlockDropsEvent event){
        if(event.isCanceled()||!(event.getBreaker() instanceof LivingEntity actor))return;
        var level=event.getLevel();var pos=event.getPos();if(!nearby(actor,level,pos))return;
        var source=HerbalCatalog.wild(id(event.getState())).orElse(null);if(source==null)return;
        boolean produced=event.getDrops().stream().anyMatch(e->!e.getItem().isEmpty()&&HerbalItems.id(e.getItem()).equals(source.raw()));
        boolean removed=!level.getBlockState(pos).is(event.getState().getBlock());
        if(!Herbalism.harvestEligible(RpgCoreApi.herbalEnabled(level.getServer(),Herbalism.GATHER),true,removed,produced))return;
        var receipts=pending.computeIfAbsent(level,l->new CompletedBlockActions());
        if(!receipts.offer(new CompletedBlockActions.Receipt(pos.asLong(),actor.getUUID(),Herbalism.GATHER),true,true,true,false))return;
        String sourcePath=source.raw().replace(':','_').replace('/','_');
        String journalId="rpg_core:herb_discovery_"+sourcePath;
        String biome=level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME)
                .getKey(level.getBiome(pos).value()).toString();
        discoveries.computeIfAbsent(level,l->new HashMap<>()).putIfAbsent(pos.asLong(),
                new HerbDiscovery(journalId,source.name(),biome));
        var c=FarmCatalog.ingredient(source.raw()).orElseThrow();
        var batch=new Farming.Batch(c.id(),quality(level,pos,actor,source),Farming.INITIAL_VIGOR,0);
        for(var drop:event.getDrops())if(HerbalItems.id(drop.getItem()).equals(source.raw())){
            var stack=drop.getItem().copy();if(FarmItems.writeIfAbsent(stack,batch))drop.setItem(stack);
        }
    }
    private void tick(LevelTickEvent.Post event){
        if(!(event.getLevel() instanceof ServerLevel level))return;var receipts=pending.remove(level);
        if(receipts!=null&&ready(level)&&RpgCoreApi.herbalEnabled(level.getServer(),Herbalism.GATHER)) {
            for(var r:receipts.finish(p->level.hasChunkAt(BlockPos.of(p))&&HerbalCatalog.wild(id(level.getBlockState(BlockPos.of(p)))).isEmpty())) {
                RpgCoreApi.awardCompletedAction(level.getServer(),r.actor(),r.action());
                var journalByPosition=discoveries.get(level);
                var discovered=journalByPosition==null?null:journalByPosition.remove(r.position());
                if(discovered!=null)RpgCoreApi.recordArcaneObservation(level.getServer(),r.actor(),discovered.id(),
                        "herbalism",discovered.title(),"First successfully harvested in biome: "+discovered.biome()+".");
            }
        }
        if(receipts!=null)discoveries.getOrDefault(level,Map.of()).keySet().removeIf(pos->!level.hasChunkAt(BlockPos.of(pos)));
    }
    private void unload(LevelEvent.Unload event){if(event.getLevel() instanceof ServerLevel level){pending.remove(level);discoveries.remove(level);}}
    private void inspect(PlayerInteractEvent.RightClickBlock event){
        if(event.isCanceled()||event.getUseItem()==TriState.FALSE||event.getUseBlock()==TriState.FALSE
                ||!(event.getLevel() instanceof ServerLevel level)||!(event.getEntity() instanceof ServerPlayer player)
                ||!event.getItemStack().is(HerbalContent.GUIDE.get())||!nearby(player,level,event.getPos()))return;
        var pos=event.getPos();var source=HerbalCatalog.wild(id(level.getBlockState(pos))).orElse(null);
        if(source==null)return;
        int q=quality(level,pos,player,source);
        String msg=source.label()+" | "+source.affinity()+" affinity | "+(RpgCoreApi.herbalEnabled(level.getServer(),Herbalism.GATHER)
                ?"Harvest quality "+new MaterialQuality.Value(source.raw(),q).grade().label()+" ("+q/100.0+"%)":"Herbal gathering disabled");
        player.displayClientMessage(Component.literal(msg),true);
        event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
    }
    private void remedyInteract(PlayerInteractEvent.EntityInteract event){
        if(event.isCanceled()||!(event.getLevel() instanceof ServerLevel)||!(event.getTarget() instanceof LivingEntity target))return;
        if(applyRemedy(event.getEntity(),target,event.getHand())){
            event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
    /** NPC discovers a loaded actual herb, then harvests native loot; the same drops hook grades and awards. */
    public static Optional<Herbalism.Source> adviseHarvest(LivingEntity actor,ServerLevel level,BlockPos pos){
        if(!nearby(actor,level,pos)||!RpgCoreApi.herbalEnabled(level.getServer(),Herbalism.GATHER)
                ||!(actor instanceof Player)&&!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING))return Optional.empty();
        return HerbalCatalog.wild(id(level.getBlockState(pos)));
    }
    public static boolean harvestNpc(LivingEntity actor,ServerLevel level,BlockPos pos){
        if(actor instanceof Player||adviseHarvest(actor,level,pos).isEmpty())return false;
        var state=level.getBlockState(pos);var blockEntity=level.getBlockEntity(pos);
        if(!level.removeBlock(pos,false)||level.getBlockState(pos).is(state.getBlock()))return false;
        Block.dropResources(state,level,pos,blockEntity,actor,ItemStack.EMPTY);actor.swing(InteractionHand.MAIN_HAND);return true;
    }
    /** Practical non-potion remedies use actual held items and change real health/status. No XP on use.
     * Return false without consuming if the intended condition is absent or another mod prevents the change. */
    public static boolean applyRemedy(LivingEntity user,LivingEntity target,InteractionHand hand){
        if(!(user.level() instanceof ServerLevel level)||!level.getServer().isSameThread()||!actor(user)
                ||target.level()!=level||!target.isAlive()||target.isRemoved()||user.distanceToSqr(target)>16
                ||target instanceof Player p&&p.isSpectator()||user!=target&&!user.hasLineOfSight(target))return false;
        var stack=user.getItemInHand(hand);if(stack.isEmpty())return false;
        var recipe=HerbalCatalog.product(HerbalItems.id(stack)).orElse(null);if(recipe==null)return false;
        var remedy=recipe.remedy();float before=target.getHealth();boolean poison=target.hasEffect(MobEffects.POISON),burning=target.isOnFire();
        if(!Herbalism.remedyApplicable(remedy,before<target.getMaxHealth(),poison,burning))return false;
        if(remedy==Herbalism.Remedy.CLEANSE){if(!target.removeEffect(MobEffects.POISON))return false;}
        else if(remedy==Herbalism.Remedy.EXTINGUISH){target.clearFire();if(target.isOnFire())return false;}
        target.heal(Herbalism.healing(remedy,HerbalItems.remedyQuality(stack)));
        if(remedy==Herbalism.Remedy.HEAL&&target.getHealth()<=before)return false;
        stack.shrink(1);user.swing(hand);return true;
    }
    private void commands(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("rpgherbalism").executes(ctx->{
            var player=ctx.getSource().getPlayerOrException();var server=player.getServer();
            if(server==null||!RpgCoreApi.isReady(server))return 0;
            var p=RpgCoreApi.herbalProgress(server,player.getUUID());
            player.sendSystemMessage(Component.literal(p==null?"Herbalism disabled":"Herbalism Lv. "+p.level()+" | "+p.totalXp()+" XP | Mastery "+Herbalism.mastery(p)/100.0+"% | "+HerbalCatalog.RECIPES.size()+" preparations"));return 1;
        }));
    }
}
