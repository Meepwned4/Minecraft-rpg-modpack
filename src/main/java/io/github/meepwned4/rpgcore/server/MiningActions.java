package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.CompletedBlockActions;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.TreeMap;

/** First player action adapter. All XP is granted through the shared UUID API. */
final class MiningActions {
    private static final String ACTION = "rpg_core:mine_ore";
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("rpg_core", "training_ores"));
    private final Map<ServerLevel, CompletedBlockActions> pending = new IdentityHashMap<>();

    void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onPlace);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onPiston);
        NeoForge.EVENT_BUS.addListener(this::onTick);
        NeoForge.EVENT_BUS.addListener(this::onUnload);
        NeoForge.EVENT_BUS.addListener(this::onCommands);
    }

    private void onDrops(BlockDropsEvent event) {
        if (event.isCanceled() || !event.getState().is(ORES)
                || !(event.getBreaker() instanceof ServerPlayer actor)
                || actor instanceof FakePlayer || actor.isCreative() || actor.isSpectator()) return;
        ServerLevel level = event.getLevel();
        if (!RpgCoreApi.hasAction(level.getServer(), ACTION)) return;

        boolean validTool = event.getTool().is(ItemTags.PICKAXES)
                && event.getTool().isCorrectToolForDrops(event.getState());
        // Silk Touch returns the ore block rather than consuming it. No XP for
        // that operation, or for empty drops. Fortune still counts only once.
        var oreItem = event.getState().getBlock().asItem();
        boolean producedResource = !event.getDrops().isEmpty()
                && event.getDrops().stream().noneMatch(drop -> drop.getItem().is(oreItem));
        boolean excluded = OreProvenance.get(level).contains(event.getPos());

        pending.computeIfAbsent(level, ignored -> new CompletedBlockActions()).offer(
                new CompletedBlockActions.Receipt(event.getPos().asLong(), actor.getUUID(), ACTION),
                true, validTool, producedResource, excluded);
    }

    private void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel level
                && event.getPlacedBlock().is(ORES)) {
            OreProvenance.get(level).exclude(event.getPos());
        }
    }

    private void onPiston(PistonEvent.Pre event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        var helper = event.getStructureHelper();
        if (helper == null || !helper.resolve()) return;
        for (BlockPos pos : helper.getToPush()) {
            if (level.getBlockState(pos).is(ORES)) {
                // Conservatively exclude any moved ore, including natural ore.
                // No change to normal piston behavior or the block itself.
                OreProvenance data = OreProvenance.get(level);
                data.exclude(pos);
                data.exclude(pos.relative(helper.getPushDirection()));
            }
        }
    }

    private void onTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var batch = pending.remove(level);
        if (batch == null) return;
        for (var receipt : batch.finish(position -> {
            BlockPos pos = BlockPos.of(position);
            return level.hasChunkAt(pos) && !level.getBlockState(pos).is(ORES)
                    && !OreProvenance.get(level).contains(pos);
        })) {
            var awards = RpgCoreApi.awardCompletedAction(level.getServer(), receipt.actor(), receipt.action());
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(receipt.actor());
            if (player != null && awards.getOrDefault("rpg_core:mining", 0L) > 0) {
                var progress = RpgCoreApi.progress(level.getServer(), receipt.actor(), "rpg_core:mining");
                player.displayClientMessage(Component.literal("Mining +" + awards.get("rpg_core:mining")
                        + " XP | Level " + progress.level() + " | " + progress.totalXp() + " total XP"), true);
            }
        }
    }

    private void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) pending.remove(level);
    }

    private void onCommands(RegisterCommandsEvent event) {
        // Read-only; no arbitrary XP command, no permission bypass.
        event.getDispatcher().register(Commands.literal("rpgskills").executes(context -> {
            var player = context.getSource().getPlayerOrException();
            var server = context.getSource().getServer();
            for (var id : new TreeMap<>(RpgCoreApi.tracks(server)).keySet()) {
                var p = RpgCoreApi.progress(server, player.getUUID(), id);
                String line = id + ": Level " + p.level() + " | " + p.totalXp() + " total XP";
                player.sendSystemMessage(Component.literal(line));
                // Manual query only: makes smoke logs useful without per-block log spam.
                System.out.println("RPG_CORE_SKILL " + line);
            }
            return 1;
        }));
    }
}
