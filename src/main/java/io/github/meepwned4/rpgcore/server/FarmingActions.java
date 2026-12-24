package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.*;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.*;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import java.util.*;

/** Server-native cultivation and shared NPC operations. No client-supplied XP or soil records. */
public final class FarmingActions {
    public static final String NPC_MARKER="rpg_core_farming_actor";
    private static final TagKey<EntityType<?>> ACTORS=TagKey.create(Registries.ENTITY_TYPE,ResourceLocation.fromNamespaceAndPath("rpg_core","farming_actors"));
    private static final int PENDING_LIMIT=4096;
    private record PlantAttempt(UUID actor,Farming.Seed seed){}
    private record PlantCommit(String block,Farming.Seed seed){}
    private static final Map<ServerLevel,CompletedBlockActions> awards=new IdentityHashMap<>();
    private final Map<ServerLevel,Map<Long,PlantAttempt>> attempts=new IdentityHashMap<>();
    private final Map<ServerLevel,Map<Long,PlantCommit>> planted=new IdentityHashMap<>();
    private final Map<ServerLevel,Map<Long,String>> cleanup=new IdentityHashMap<>();
    // Vanilla mob harvesting may emit native loot before it removes/replants the block.
    private final Map<ServerLevel,Map<Long,BlockDropsEvent>> nativeMobDrops=new IdentityHashMap<>();

    void register(){
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::interact);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::place);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::breakAttempt);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::drops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::grow);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST,this::piston);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::unload);
        NeoForge.EVENT_BUS.addListener(this::commands);
    }
    private static String id(BlockState state){return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();}
    private static FarmCatalog.Crop crop(BlockState state){return FarmCatalog.block(id(state)).orElse(null);}
    private static FarmRecords.Key key(ServerLevel l,BlockPos pos){return new FarmRecords.Key(l.dimension().location().toString(),pos.asLong());}
    private static boolean ready(ServerLevel level){return level.getServer().isSameThread()&&RpgCoreApi.isReady(level.getServer());}
    private static boolean actor(LivingEntity e){
        if(e instanceof FakePlayer||!e.isAlive()||e.isRemoved())return false;
        return e instanceof Player p?!p.isCreative()&&!p.isSpectator():e.getType().is(ACTORS)||e.getTags().contains(NPC_MARKER);
    }
    private static boolean nearby(LivingEntity e,ServerLevel level,BlockPos pos){
        return ready(level)&&actor(e)&&e.level()==level&&level.hasChunkAt(pos)
                &&e.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;
    }
    private static boolean npc(LivingEntity e,ServerLevel level,BlockPos pos){
        return !(e instanceof Player)&&nearby(e,level,pos)&&level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }
    private static IntegerProperty ageProperty(BlockState state){
        for(var p:state.getProperties())if(p instanceof IntegerProperty i&&i.getName().equals("age"))return i;return null;
    }
    private static int age(BlockState state){var p=ageProperty(state);return p==null?-1:state.getValue(p);}
    private static boolean berries(BlockState state){return state.hasProperty(BlockStateProperties.BERRIES)&&state.getValue(BlockStateProperties.BERRIES);}
    static boolean ripe(BlockState state,FarmCatalog.Crop crop){return crop.ripe(age(state),berries(state));}
    private static boolean farmland(ServerLevel level,BlockPos root){return level.getBlockState(root.below()).is(Blocks.FARMLAND);}
    private static int moisture(ServerLevel level,BlockPos root){
        var soil=level.getBlockState(root.below());
        return soil.hasProperty(FarmBlock.MOISTURE)?soil.getValue(FarmBlock.MOISTURE)*Farming.UNIT/7:7000;
    }
    private static boolean tillable(BlockState s){return s.is(Blocks.DIRT)||s.is(Blocks.GRASS_BLOCK)||s.is(Blocks.DIRT_PATH);}
    private static void handled(PlayerInteractEvent.RightClickBlock event){
        event.setCanceled(true);event.setCancellationResult(InteractionResult.SUCCESS);
    }
    private void interact(PlayerInteractEvent.RightClickBlock event){
        if(event.isCanceled()||event.getUseBlock()==TriState.FALSE||event.getUseItem()==TriState.FALSE
                ||!(event.getLevel() instanceof ServerLevel level)||!(event.getEntity() instanceof ServerPlayer player)
                ||!nearby(player,level,event.getPos())||!level.mayInteract(player,event.getPos()))return;
        BlockPos pos=event.getPos();BlockState state=level.getBlockState(pos);var actual=crop(state);var held=event.getItemStack();
        var server=level.getServer();var settings=RpgCoreApi.farming(server);
        if(held.is(FarmingContent.SOIL_TESTER.get())){
            BlockPos root=state.is(Blocks.FARMLAND)?pos.above():pos;
            if(farmland(level,root)||actual!=null){
                player.displayClientMessage(Component.literal(describe(level,root)),true);handled(event);
            }
            return;
        }
        if(held.is(FarmingContent.COMPOST.get())){
            BlockPos root=state.is(Blocks.FARMLAND)?pos.above():pos;
            if(farmland(level,root)&&player.getAbilities().mayBuild){
                boolean used=compost(player,level,root,event.getHand());
                player.displayClientMessage(Component.literal(used?"Composted | "+describe(level,root):"Soil already fertile or farming disabled"),true);
                handled(event);
            }
            return;
        }
        // Native seed placement remains native. Capture the actual hand now; the entity-place
        // event and a confirmed live block are required before recording inherited seed vigor.
        var seedCrop=FarmCatalog.seed(FarmItems.id(held)).orElse(null);
        if(seedCrop!=null&&seedCrop.plantingTracked()&&event.getFace()!=null&&RpgCoreApi.farmingEnabled(server)){
            var target=pos.relative(event.getFace());var batch=attempts.computeIfAbsent(level,l->new LinkedHashMap<>());
            if(batch.size()<PENDING_LIMIT)batch.put(target.asLong(),new PlantAttempt(player.getUUID(),FarmItems.seed(held,seedCrop)));
        }
        // Vanilla berry picking is a non-break action. The shared picker changes the actual plant
        // and drops its real fruit. Bone meal on a partially ripe bush retains vanilla behavior.
        if(RpgCoreApi.farmingEnabled(server)&&actual!=null&&(actual.mode()==FarmCatalog.Mode.BERRY||actual.mode()==FarmCatalog.Mode.GLOW)
                &&ripe(state,actual)&&!player.isShiftKeyDown()&&!(held.is(Items.BONE_MEAL)&&actual.mode()==FarmCatalog.Mode.BERRY&&age(state)<3)
                &&pick(player,level,pos)){handled(event);}
    }
    private void place(BlockEvent.EntityPlaceEvent event){
        if(event.isCanceled()||!(event.getLevel() instanceof ServerLevel level)||!ready(level))return;
        var c=crop(event.getPlacedBlock());if(c==null)return;var records=RpgCoreApi.farmRecords(level.getServer());
        var pos=event.getPos();var k=key(level,pos);
        if(c.mode()==FarmCatalog.Mode.PLACED){
            // Mark immediately: placing and breaking in the same tick must not be farm practice.
            records.exclude(k);return;
        }
        if(!(event.getEntity() instanceof Player p)||!actor(p)||!RpgCoreApi.farmingEnabled(level.getServer()))return;
        var a=attempts.get(level);var attempt=a==null?null:a.remove(pos.asLong());
        var seed=attempt!=null&&attempt.actor().equals(p.getUUID())&&attempt.seed().crop().equals(c.id())
                ?attempt.seed():Farming.Seed.stock(c);
        var batch=planted.computeIfAbsent(level,l->new LinkedHashMap<>());
        if(batch.size()<PENDING_LIMIT)batch.put(pos.asLong(),new PlantCommit(id(event.getPlacedBlock()),seed));
    }
    private void breakAttempt(BlockEvent.BreakEvent event){
        if(event.isCanceled()||!(event.getLevel() instanceof ServerLevel level)||!ready(level)||crop(event.getState())==null)return;
        var batch=cleanup.computeIfAbsent(level,l->new LinkedHashMap<>());
        if(batch.size()<PENDING_LIMIT)batch.put(event.getPos().asLong(),id(event.getState()));
    }
    private void grow(CropGrowEvent.Pre event){
        if(!(event.getLevel() instanceof ServerLevel level)||!ready(level)||event.getResult()!=CropGrowEvent.Pre.Result.DEFAULT
                ||!RpgCoreApi.farmingEnabled(level.getServer()))return;
        var c=crop(event.getState());var pos=event.getPos();
        if(c==null||c.mode()!=FarmCatalog.Mode.AGE||!farmland(level,pos))return;
        var settings=RpgCoreApi.farming(level.getServer());var plot=RpgCoreApi.farmRecords(level.getServer()).plot(settings,key(level,pos));
        if(!Farming.growthPass(settings,plot,c,pos.asLong(),level.getGameTime()))event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
    }
    private void piston(PistonEvent.Pre event){
        if(event.isCanceled()||!(event.getLevel() instanceof ServerLevel level)||!ready(level))return;
        var helper=event.getStructureHelper();if(helper==null||!helper.resolve())return;
        var records=RpgCoreApi.farmRecords(level.getServer());
        for(var pos:helper.getToPush()){
            var c=crop(level.getBlockState(pos));
            if(c!=null&&c.mode()==FarmCatalog.Mode.PLACED)records.exclude(key(level,pos.relative(helper.getPushDirection())));
        }
    }
    private void drops(BlockDropsEvent event){
        if(event.isCanceled())return;var level=event.getLevel();if(!ready(level))return;
        var c=crop(event.getState());if(c==null)return;
        var pos=event.getPos();if(!level.hasChunkAt(pos))return;
        if(level.getBlockState(pos).is(event.getState().getBlock())){
            if(event.getBreaker() instanceof LivingEntity mob&&!(mob instanceof Player)&&actor(mob)&&ripe(event.getState(),c)){
                var pending=nativeMobDrops.computeIfAbsent(level,l->new LinkedHashMap<>());
                if(pending.size()<PENDING_LIMIT)pending.putIfAbsent(pos.asLong(),event);
            }
            return;
        }
        applyDrops(event,false);
    }
    private void applyDrops(BlockDropsEvent event,boolean alreadySpawned){
        if(event.isCanceled())return;var level=event.getLevel();if(!ready(level))return;
        var c=crop(event.getState());if(c==null)return;
        var pos=event.getPos();if(!level.hasChunkAt(pos))return;
        var live=level.getBlockState(pos);
        // A same-species immature replant at the same plot is also evidence of completed native harvest.
        if(live.is(event.getState().getBlock())&&!(alreadySpawned&&c.mode()==FarmCatalog.Mode.AGE
                &&ripe(event.getState(),c)&&!ripe(live,c)))return;
        var server=level.getServer();var settings=RpgCoreApi.farming(server);var records=RpgCoreApi.farmRecords(server);var k=key(level,pos);
        var pending=planted.get(level);
        var commit=pending==null?null:pending.remove(pos.asLong());
        if(commit!=null&&commit.block().equals(id(event.getState())))records.plant(settings,k,commit.seed());
        boolean excluded=c.mode()==FarmCatalog.Mode.PLACED&&records.placed(k);
        boolean produced=event.getDrops().stream().anyMatch(e->!e.getItem().isEmpty()&&FarmItems.id(e.getItem()).equals(c.produce()));
        var source=event.getBreaker();
        if(source instanceof LivingEntity e&&actor(e)&&RpgCoreApi.farmingEnabled(server)
                &&Farming.eligible(true,ripe(event.getState(),c),produced,true,excluded)){
            var yield=complete(level,pos,e,c,false);
            if(yield!=null){
                for(var drop:event.getDrops()){
                    if(drop.isRemoved()||drop.getItem().isEmpty()||!c.matches(FarmItems.id(drop.getItem())))continue;
                    var stack=drop.getItem().copy();if(FarmItems.writeIfAbsent(stack,yield.batch()))drop.setItem(stack);
                }
                if(yield.extra()>0){
                    ItemStack extra=new ItemStack(FarmingContent.item(c.produce()),yield.extra());FarmItems.writeIfAbsent(extra,yield.batch());
                    var entity=new ItemEntity(level,pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5,extra);entity.setDefaultPickUpDelay();if(alreadySpawned)level.addFreshEntity(entity);else event.getDrops().add(entity);
                }
            }
        }else if(!ripe(event.getState(),c)&&source instanceof LivingEntity e&&actor(e)&&RpgCoreApi.farmingEnabled(server)){
            // An uprooted immature crop returns its original seed lineage, never a new selected generation or XP.
            var seed=records.plot(settings,k).seed(c);
            if(seed.generation()>0||seed.vigor()!=Farming.INITIAL_VIGOR){
                var batch=new Farming.Batch(c.id(),seed.vigor(),seed.vigor(),seed.generation());
                for(var drop:event.getDrops())if(FarmItems.id(drop.getItem()).equals(c.seed())){
                    var stack=drop.getItem().copy();if(FarmItems.writeIfAbsent(stack,batch))drop.setItem(stack);
                }
            }
        }
        records.clearPlant(settings,k);records.allow(k);
    }
    private static FarmRecords.Yield complete(ServerLevel level,BlockPos pos,LivingEntity farmer,FarmCatalog.Crop c,boolean retained){
        var server=level.getServer();
        var receipt=new CompletedBlockActions.Receipt(pos.asLong(),farmer.getUUID(),Farming.ACTION);
        if(!awards.computeIfAbsent(level,l->new CompletedBlockActions()).offer(receipt,true,true,true,false))return null;
        var settings=RpgCoreApi.farming(server);
        return RpgCoreApi.farmRecords(server).harvest(settings,key(level,pos),c,moisture(level,pos),
                Farming.skill(RpgCoreApi.farmingProgress(server,farmer.getUUID())),farmer.getUUID(),farmland(level,pos),retained);
    }
    private static boolean pick(LivingEntity farmer,ServerLevel level,BlockPos pos){
        if(!nearby(farmer,level,pos)||!RpgCoreApi.farmingEnabled(level.getServer()))return false;
        var state=level.getBlockState(pos);var c=crop(state);
        if(c==null||!ripe(state,c))return false;
        BlockState next;int count;
        if(c.mode()==FarmCatalog.Mode.BERRY){
            var p=ageProperty(state);if(p==null)return false;next=state.setValue(p,1);count=age(state)>=3?2:1;
        }else if(c.mode()==FarmCatalog.Mode.GLOW){
            next=state.setValue(BlockStateProperties.BERRIES,false);count=1;
        }else return false;
        if(!level.setBlock(pos,next,Block.UPDATE_ALL)||!level.getBlockState(pos).equals(next))return false;
        var yield=complete(level,pos,farmer,c,true);
        var stack=new ItemStack(FarmingContent.item(c.produce()),count+(yield==null?0:yield.extra()));
        if(yield!=null)FarmItems.writeIfAbsent(stack,yield.batch());Block.popResource(level,pos,stack);return true;
    }
    private static boolean compost(LivingEntity farmer,ServerLevel level,BlockPos root,InteractionHand hand){
        if(!nearby(farmer,level,root)||!farmland(level,root)||!RpgCoreApi.farmingEnabled(level.getServer()))return false;
        var stack=farmer.getItemInHand(hand);if(!stack.is(FarmingContent.COMPOST.get()))return false;
        // Consume actual compost only when the stored soil can be improved.
        if(!RpgCoreApi.farmRecords(level.getServer()).compost(RpgCoreApi.farming(level.getServer()),key(level,root)))return false;
        stack.shrink(1);return true;
    }
    /** NPC helpers operate on their actual held seed/hoe/compost. Respect mobGriefing and the placement event.
     * The AI must choose a loaded accessible plot and transport items itself. */
    public static boolean compostNpc(LivingEntity farmer,ServerLevel level,BlockPos root,InteractionHand hand){
        return npc(farmer,level,root)&&compost(farmer,level,root,hand);
    }
    private static boolean placeNpcBlock(LivingEntity farmer,ServerLevel level,BlockPos pos,BlockState state){
        var snapshot=BlockSnapshot.create(level.dimension(),level,pos);
        if(!level.setBlock(pos,state,Block.UPDATE_ALL))return false;
        var event=new BlockEvent.EntityPlaceEvent(snapshot,level.getBlockState(pos.below()),farmer);
        NeoForge.EVENT_BUS.post(event);
        if(event.isCanceled()){snapshot.restore(Block.UPDATE_ALL);return false;}
        return level.getBlockState(pos).equals(state);
    }
    public static boolean tillNpc(LivingEntity farmer,ServerLevel level,BlockPos soil,InteractionHand hand){
        if(!npc(farmer,level,soil)||!tillable(level.getBlockState(soil))||!level.getBlockState(soil.above()).isAir())return false;
        var stack=farmer.getItemInHand(hand);if(!stack.is(ItemTags.HOES)||!stack.isDamageableItem())return false;
        if(!placeNpcBlock(farmer,level,soil,Blocks.FARMLAND.defaultBlockState()))return false;
        stack.hurtAndBreak(1,farmer,hand==InteractionHand.MAIN_HAND?EquipmentSlot.MAINHAND:EquipmentSlot.OFFHAND);return true;
    }
    public static boolean plantNpc(LivingEntity farmer,ServerLevel level,BlockPos root,InteractionHand hand){
        if(!npc(farmer,level,root))return false;
        var stack=farmer.getItemInHand(hand);var c=FarmCatalog.seed(FarmItems.id(stack)).orElse(null);
        if(c==null||stack.isEmpty())return false;
        String block=c.block();
        if(c.id().equals("minecraft:melon"))block="minecraft:melon_stem";
        if(c.id().equals("minecraft:pumpkin"))block="minecraft:pumpkin_stem";
        var state=FarmingContent.block(block).defaultBlockState();
        if(!level.getBlockState(root).isAir()&&!(block.equals("minecraft:kelp")&&level.getBlockState(root).is(Blocks.WATER)))return false;
        if(!state.canSurvive(level,root))return false;
        var seed=FarmItems.seed(stack,c);
        if(!placeNpcBlock(farmer,level,root,state))return false;
        stack.shrink(1);
        if(c.plantingTracked())RpgCoreApi.farmRecords(level.getServer()).plant(RpgCoreApi.farming(level.getServer()),key(level,root),seed);
        return true;
    }
    public static boolean harvestNpc(LivingEntity farmer,ServerLevel level,BlockPos root){
        if(!npc(farmer,level,root))return false;
        var state=level.getBlockState(root);var c=crop(state);
        if(c==null||!ripe(state,c))return false;
        if((c.mode()==FarmCatalog.Mode.BERRY||c.mode()==FarmCatalog.Mode.GLOW)&&RpgCoreApi.farmingEnabled(level.getServer()))
            return pick(farmer,level,root);
        // NPC removal is confirmed before native loot emission, so the same BlockDropsEvent
        // path used for players receives an actual removed block and actual loot.
        var entity=level.getBlockEntity(root);
        if(!level.removeBlock(root,false)||level.getBlockState(root).is(state.getBlock()))return false;
        Block.dropResources(state,level,root,entity,farmer,ItemStack.EMPTY);
        return true;
    }
    public static Farming.Task advisePlot(LivingEntity farmer,ServerLevel level,BlockPos root,FarmCatalog.Crop desired){
        if(!npc(farmer,level,root))return Farming.Task.OCCUPIED;
        var s=RpgCoreApi.farming(level.getServer());var state=level.getBlockState(root);var soil=level.getBlockState(root.below());var present=crop(state);
        var a=farmer.getMainHandItem();var b=farmer.getOffhandItem();
        return Farming.next(s,RpgCoreApi.farmRecords(level.getServer()).plot(s,key(level,root)),desired,present,present!=null&&ripe(state,present),
                state.isAir(),soil.is(Blocks.FARMLAND),tillable(soil),a.is(ItemTags.HOES)||b.is(ItemTags.HOES),
                FarmItems.id(a).equals(desired.seed())||FarmItems.id(b).equals(desired.seed()),a.is(FarmingContent.COMPOST.get())||b.is(FarmingContent.COMPOST.get()));
    }
    private static String describe(ServerLevel level,BlockPos root){
        var s=RpgCoreApi.farming(level.getServer());var plot=RpgCoreApi.farmRecords(level.getServer()).plot(s,key(level,root));var c=crop(level.getBlockState(root));
        String soil=farmland(level,root)?"Fertility "+plot.fertility()/100.0+"% | Water "+moisture(level,root)/100.0+"% | Last "+plot.lastFamily().name().toLowerCase(Locale.ROOT):"Non-farmland crop";
        return c==null?soil:soil+" | "+c.id().substring(c.id().indexOf(':')+1).replace('_',' ')+" "+(ripe(level.getBlockState(root),c)?"ripe":"growing")+" | Seed vigor "+plot.seed(c).vigor()/100.0+"%";
    }
    private void tick(LevelTickEvent.Post event){
        if(!(event.getLevel() instanceof ServerLevel level))return;
        attempts.remove(level);var delayed=nativeMobDrops.remove(level);
        if(ready(level)&&delayed!=null)delayed.values().forEach(e->applyDrops(e,true));
        var plants=planted.remove(level);var removals=cleanup.remove(level);var batch=awards.remove(level);
        if(!ready(level))return;
        var server=level.getServer();var settings=RpgCoreApi.farming(server);var records=RpgCoreApi.farmRecords(server);
        if(removals!=null)removals.forEach((packed,old)->{
            var pos=BlockPos.of(packed);if(level.hasChunkAt(pos)&&!id(level.getBlockState(pos)).equals(old)){
                if(plants==null||!plants.containsKey(packed))records.clearPlant(settings,key(level,pos));
                var current=crop(level.getBlockState(pos));
                if(current==null||current.mode()!=FarmCatalog.Mode.PLACED)records.allow(key(level,pos));
            }
        });
        if(plants!=null)plants.forEach((packed,commit)->{
            var pos=BlockPos.of(packed);if(level.hasChunkAt(pos)&&id(level.getBlockState(pos)).equals(commit.block()))
                records.plant(settings,key(level,pos),commit.seed());
        });
        if(batch!=null&&RpgCoreApi.farmingEnabled(server))for(var receipt:batch.finish(ignored->true))
            RpgCoreApi.awardCompletedAction(server,receipt.actor(),receipt.action());
    }
    private void unload(LevelEvent.Unload event){
        if(event.getLevel() instanceof ServerLevel level){attempts.remove(level);planted.remove(level);cleanup.remove(level);nativeMobDrops.remove(level);awards.remove(level);}
    }
    private void commands(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("rpgfarming").executes(ctx->{
            var player=ctx.getSource().getPlayerOrException();var server=player.getServer();
            if(server==null||!RpgCoreApi.isReady(server))return 0;
            var p=RpgCoreApi.farmingProgress(server,player.getUUID());var s=RpgCoreApi.farming(server);
            player.sendSystemMessage(Component.literal(p==null?"Farming disabled":"Farming Lv. "+p.level()+" | "+p.totalXp()+" XP | Cultivation mastery "+Farming.skill(p)/100.0+"% | Maximum bonus "+(long)s.maximumBonus()*Farming.skill(p)/Farming.UNIT/10000.0+" produce per harvest"));
            return 1;
        }));
    }
}
