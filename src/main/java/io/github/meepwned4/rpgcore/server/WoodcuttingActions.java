package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.item.ForestryItems;
import io.github.meepwned4.rpgcore.item.MagicTreeContent;
import io.github.meepwned4.rpgcore.item.MaterialQualityItems;
import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.*;

/** Renewable forestry. No entity polling, automatic felling, or client award authority. */
final class WoodcuttingActions {
    private static final String WEAR = "rpg_core:woodcutting_wear_remainder";
    private final Map<ServerLevel, CompletedBlockActions> pending = new IdentityHashMap<>();
    private final Map<ServerLevel, MiningWear.Pending<ItemStack, Block>> wearAttempts = new IdentityHashMap<>();
    private final Map<ServerLevel, Set<Long>> cleanup = new IdentityHashMap<>();

    void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onSpeed);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onAttempt);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onPlace);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onPiston);
        NeoForge.EVENT_BUS.addListener(this::onTick);
        NeoForge.EVENT_BUS.addListener(this::onUnload);
        NeoForge.EVENT_BUS.addListener(this::onCommands);
    }
    private static String blockId(BlockState state) { return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(); }
    private static String itemId(ItemStack stack) { return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(); }
    private static boolean timber(BlockState state) { return Forestry.isTimber(blockId(state)); }
    private static boolean axe(ItemStack stack, BlockState state) {
        return stack.is(ItemTags.AXES) && stack.isCorrectToolForDrops(state);
    }
    private static boolean actor(ServerPlayer player) {
        return !(player instanceof FakePlayer) && !player.isCreative() && !player.isSpectator();
    }

    private void onSpeed(PlayerEvent.BreakSpeed event) {
        if (event.isCanceled() || !timber(event.getState())) return;
        var player = event.getEntity();
        var stack = player.getMainHandItem();
        if (player instanceof FakePlayer || player.isCreative() || player.isSpectator() || !axe(stack, event.getState())) return;
        String block = blockId(event.getState()), tool = itemId(stack);
        int speed = Forestry.UNIT;
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.getServer() != null
                && RpgCoreApi.isReady(serverPlayer.getServer())
                && RpgCoreApi.forestry(serverPlayer.getServer()).timber(block) != null) {
            speed = RpgCoreApi.woodcuttingSpeedBasisPoints(serverPlayer.getServer(), player.getUUID(), tool);
        } else if (player.level().isClientSide && SkillsNetwork.clientWoodcuttingSupports(block)) {
            speed = SkillsNetwork.clientWoodcuttingProfile().speedBasisPoints(tool);
        }
        if (speed != Forestry.UNIT) event.setNewSpeed(event.getNewSpeed() * speed / Forestry.UNIT);
    }

    private void onAttempt(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !timber(event.getState())) return;
        var attempts = wearAttempts.get(level);
        if (attempts != null) attempts.forget(event.getPos().asLong());
        if (event.isCanceled()) return;
        // The exclusion follows the position while wood is present. Once the
        // inserted block is actually removed, a future grown tree may train.
        if (OreProvenance.wood(level).contains(event.getPos()))
            cleanup.computeIfAbsent(level, ignored -> new HashSet<>()).add(event.getPos().asLong());
        if (!(event.getPlayer() instanceof ServerPlayer player) || !actor(player)
                || !RpgCoreApi.isReady(level.getServer())
                || RpgCoreApi.forestry(level.getServer()).timber(blockId(event.getState())) == null
                || event.getState().getDestroySpeed(level, event.getPos()) <= 0) return;
        ItemStack live = player.getMainHandItem();
        if (!axe(live, event.getState()) || !live.isDamageableItem()) return;
        int rate = RpgCoreApi.woodcuttingExtraWearBasisPoints(level.getServer(), player.getUUID(), itemId(live));
        if (rate > 0) wearAttempts.computeIfAbsent(level, ignored -> new MiningWear.Pending<>())
                .capture(event.getPos().asLong(), player.getUUID(), event.getState().getBlock(), live, live.getDamageValue(), rate);
    }

    private void wear(BlockDropsEvent event, ServerPlayer player, boolean removed) {
        var attempts = wearAttempts.get(event.getLevel());
        if (attempts == null) return;
        ItemStack held = player.getMainHandItem();
        boolean valid = !held.isEmpty() && held.isDamageableItem() && event.getTool().is(held.getItem())
                && axe(event.getTool(), event.getState());
        int rate = attempts.claim(event.getPos().asLong(), player.getUUID(), event.getState().getBlock(),
                held, event.getTool().getDamageValue(), removed, valid);
        if (rate == 0) return;
        int old = held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(WEAR);
        if (old < 0 || old >= Forestry.UNIT) old = 0;
        var charge = MiningWear.accrue(old, rate);
        CustomData.update(DataComponents.CUSTOM_DATA, held, tag -> {
            if (charge.remainder() == 0) tag.remove(WEAR); else tag.putInt(WEAR, charge.remainder());
        });
        if (charge.damageAttempts() > 0) held.hurtAndBreak(charge.damageAttempts(), player, EquipmentSlot.MAINHAND);
    }

    private void onDrops(BlockDropsEvent event) {
        if(event.isCanceled()||!(event.getBreaker() instanceof net.minecraft.world.entity.LivingEntity player))return;
        if(player instanceof ServerPlayer p){if(!actor(p))return;}
        else if(!NpcHarvest.accepts(event))return;
        ServerLevel level = event.getLevel();
        if (!RpgCoreApi.isReady(level.getServer())) return;
        var species = RpgCoreApi.forestry(level.getServer()).timber(blockId(event.getState()));
        if (species == null) return;
        BlockPos pos = event.getPos();
        boolean removed = level.hasChunkAt(pos) && !timber(level.getBlockState(pos));
        if(player instanceof ServerPlayer p)wear(event, p, removed);
        if (!RpgCoreApi.woodcuttingEnabled(level.getServer(), player.getUUID())) return;
        var log = event.getState().getBlock().asItem();
        boolean matches = event.getDrops().stream().anyMatch(d -> !d.getItem().isEmpty() && d.getItem().is(log));
        boolean excluded = OreProvenance.wood(level).contains(pos);
        if (!Forestry.eligible(true, axe(event.getTool(), event.getState()), matches, excluded, removed)) return;
        var receipt = new CompletedBlockActions.Receipt(pos.asLong(), player.getUUID(), Forestry.ACTION);
        // Claim once before adding any bonus. No Fortune multiplier, arbitrary
        // client position, lifetime claim, or alternate XP pathway.
        if (!pending.computeIfAbsent(level, ignored -> new CompletedBlockActions()).offer(receipt, true, true, true, false)) return;

        String tool = itemId(event.getTool());
        var recoveredQuality=RpgCoreApi.timberQuality(level, pos, player.getUUID(), tool, species);
        recoveredQuality.ifPresent(quality -> {
            for (var drop : event.getDrops()) {
                if (drop.getItem().isEmpty() || !drop.getItem().is(log)) continue;
                ItemStack copy = drop.getItem().copy();
                if (MaterialQualityItems.writeIfAbsent(copy, quality, MagicTreeCatalog.forTimber(species.species().id())
                        .map(MagicTreeCatalog.Tree::traits).orElse(null))) drop.setItem(copy);
            }
        });
        var yield = RpgCoreApi.timberRecovery(level.getServer(), player.getUUID(), tool, species);
        if (yield.bark() > 0) append(event, new ItemStack(ForestryItems.BARK.get(), yield.bark()));
        if (yield.resin() > 0) {
            var resin=new ItemStack(MagicTreeContent.resin(species.species().id()),yield.resin());
            MagicTreeCatalog.forTimber(species.species().id()).ifPresent(tree->recoveredQuality.ifPresent(q->
                    MaterialQualityItems.writeIfAbsent(resin,new MaterialQuality.Value(tree.resin(),q.quality()),tree.traits())));
            append(event,resin);
        }
    }
    private static void append(BlockDropsEvent event, ItemStack stack) {
        var pos = event.getPos();
        var item = new ItemEntity(event.getLevel(), pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, stack);
        item.setDefaultPickUpDelay();
        event.getDrops().add(item);
    }

    private static boolean growthStarter(BlockState state) {
        String id = blockId(state);
        return state.is(BlockTags.SAPLINGS) || id.equals("minecraft:crimson_fungus")
                || id.equals("minecraft:warped_fungus") || id.equals("minecraft:azalea")
                || id.equals("minecraft:flowering_azalea") || id.equals("minecraft:mangrove_propagule");
    }

    private static void recordPlacement(ServerLevel level, BlockPos pos, BlockState state, boolean creativeOrGrown) {
        if (timber(state)) {
            if (creativeOrGrown) OreProvenance.wood(level).allow(pos); else OreProvenance.wood(level).exclude(pos);
        } else if (growthStarter(state)) {
            // Sapling/fungus is real non-timber replacement. Its generated
            // trunk can train, unlike moving or recycling a placed log.
            OreProvenance.wood(level).allow(pos);
        }
    }
    private void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        boolean creative = event.getEntity() instanceof ServerPlayer p && !(p instanceof FakePlayer) && p.isCreative();
        boolean grown = false;
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            // A generated tree may be captured in a single bonemeal placement
            // batch. Require actual replacement of a growth starter plus at
            // least two distinct new timber positions, never a held-item guess.
            var logs = new HashSet<BlockPos>();
            boolean replacedStarter = false;
            for (var snapshot : multi.getReplacedBlockSnapshots()) {
                var old = snapshot.getState();
                var current = snapshot.getCurrentState();
                if (old.getBlock() == current.getBlock()) continue;
                if (growthStarter(old)) replacedStarter = true;
                if (timber(current)) logs.add(snapshot.getPos());
            }
            grown = Forestry.growthBatch(replacedStarter, logs.size());
        }
        recordPlacement(level, event.getPos(), event.getPlacedBlock(), creative || grown);
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (var snapshot : multi.getReplacedBlockSnapshots()) {
                BlockState current = snapshot.getCurrentState();
                if (!snapshot.getPos().equals(event.getPos()) && current.getBlock() != snapshot.getState().getBlock())
                    recordPlacement(level, snapshot.getPos(), current, creative || grown);
            }
        }
    }
    private void onPiston(PistonEvent.Pre event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        var helper = event.getStructureHelper();
        if (helper == null || !helper.resolve()) return;
        for (BlockPos pos : helper.getToPush()) {
            if (timber(level.getBlockState(pos))) {
                OreProvenance.wood(level).exclude(pos);
                OreProvenance.wood(level).exclude(pos.relative(helper.getPushDirection()));
            }
        }
    }
    private void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        wearAttempts.remove(level);
        var batch = pending.remove(level);
        if (batch != null && RpgCoreApi.isReady(level.getServer())) {
            // Offer requires immediate server-confirmed removal; do not
            // invalidate a legitimate harvest merely because a sapling grew.
            for (var receipt : batch.finish(ignored -> true))
                RpgCoreApi.awardCompletedAction(level.getServer(), receipt.actor(), receipt.action());
        }
        var positions = cleanup.remove(level);
        if (positions != null) for (long packed : positions) {
            var pos = BlockPos.of(packed);
            if (level.hasChunkAt(pos) && !timber(level.getBlockState(pos))
                    && !level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.MOVING_PISTON))
                OreProvenance.wood(level).allow(pos);
        }
    }
    private void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            pending.remove(level); wearAttempts.remove(level); cleanup.remove(level);
        }
    }
    private void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rpgwoodcutting").executes(context -> {
            var player = context.getSource().getPlayerOrException();
            var server = player.serverLevel().getServer();
            var profile = RpgCoreApi.woodcuttingProfile(server, player.getUUID());
            player.sendSystemMessage(Component.literal(profile.level() == 0 ? "Woodcutting disabled"
                    : "Woodcutting Lv. " + profile.level() + " | axe proficiency"));
            for (var row : profile.orderedTools()) {
                var status = row.getValue();
                player.sendSystemMessage(Component.literal(row.getKey() + ": "
                        + MiningProficiency.speedLabel(status.speedBasisPoints()) + " | " + status.wearLabel()
                        + " | " + status.nextLabel() + " | Familiar Lv. " + status.familiarLevel()));
            }
            var timber = RpgCoreApi.forestry(server).timber(itemId(player.getMainHandItem()));
            if (timber != null) {
                var species = timber.species();
                player.sendSystemMessage(Component.literal(species.id() + " | Hardness " + species.hardness()
                        + " | Flexibility " + species.flexibility() + " | Density " + species.density()));
                player.sendSystemMessage(Component.literal("Maximum byproduct fractions: bark "
                        + MiningProficiency.speedLabel(timber.stripped() ? 0 : species.bark()) + " | resin "
                        + MiningProficiency.speedLabel(timber.stripped() ? 0 : species.resin())));
            }
            SkillsNetwork.sendWoodcuttingProfile(player, profile, RpgCoreApi.forestry(server).speciesMask());
            return 1;
        }));
    }
}
