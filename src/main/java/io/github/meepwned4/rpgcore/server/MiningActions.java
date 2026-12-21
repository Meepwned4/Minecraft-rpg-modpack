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
import net.minecraft.world.level.block.state.BlockState;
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
    private static final String ORE_ACTION = "rpg_core:mine_ore";
    private static final String ROCK_ACTION = "rpg_core:mine_stone";
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("rpg_core", "training_ores"));
    private static final TagKey<Block> ROCKS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("rpg_core", "training_rocks"));
    private final Map<ServerLevel, CompletedBlockActions> pending = new IdentityHashMap<>();

    void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onPlace);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onPiston);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onFluidPlace);
        NeoForge.EVENT_BUS.addListener(this::onTick);
        NeoForge.EVENT_BUS.addListener(this::onUnload);
        NeoForge.EVENT_BUS.addListener(this::onCommands);
    }

    private void onDrops(BlockDropsEvent event) {
        if (event.isCanceled() || !isTrainingBlock(event.getState())
                || !(event.getBreaker() instanceof ServerPlayer actor)
                || actor instanceof FakePlayer || actor.isCreative() || actor.isSpectator()) return;
        ServerLevel level = event.getLevel();
        boolean ore = event.getState().is(ORES);
        String action = ore ? ORE_ACTION : ROCK_ACTION;
        if (!RpgCoreApi.hasAction(level.getServer(), action)) return;

        boolean validTool = event.getTool().is(ItemTags.PICKAXES)
                && event.getTool().isCorrectToolForDrops(event.getState());
        // Ore must be converted to resources. Rock can legitimately drop itself
        // (granite, andesite, Silk Touch stone, etc.). Fortune counts only once.
        var blockItem = event.getState().getBlock().asItem();
        boolean producedResource = producedResource(event, ore, blockItem);
        boolean excluded = OreProvenance.get(level).contains(event.getPos());

        pending.computeIfAbsent(level, ignored -> new CompletedBlockActions()).offer(
                new CompletedBlockActions.Receipt(event.getPos().asLong(), actor.getUUID(), action),
                true, validTool, producedResource, excluded);
    }

    private static boolean isTrainingBlock(BlockState state) {
        return state.is(ORES) || state.is(ROCKS);
    }

    private static boolean producedResource(BlockDropsEvent event, boolean ore,
                                            net.minecraft.world.item.Item blockItem) {
        return event.getDrops().stream().anyMatch(drop -> !drop.getItem().isEmpty())
                && (!ore || event.getDrops().stream().noneMatch(drop -> drop.getItem().is(blockItem)));
    }

    private void onFluidPlace(BlockEvent.FluidPlaceBlockEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel level
                && isTrainingBlock(event.getNewState())) {
            // Do not train indefinitely on lava/water-generated stone.
            OreProvenance.get(level).exclude(event.getPos());
        }
    }

    private void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!event.isCanceled() && event.getLevel() instanceof ServerLevel level
                && isTrainingBlock(event.getPlacedBlock())) {
            OreProvenance.get(level).exclude(event.getPos());
        }
    }

    private void onPiston(PistonEvent.Pre event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        var helper = event.getStructureHelper();
        if (helper == null || !helper.resolve()) return;
        for (BlockPos pos : helper.getToPush()) {
            if (isTrainingBlock(level.getBlockState(pos))) {
                // Conservatively exclude any moved training block, including natural rock.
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
            return level.hasChunkAt(pos) && !isTrainingBlock(level.getBlockState(pos))
                    && !OreProvenance.get(level).contains(pos);
        })) {
            var awards = RpgCoreApi.awardCompletedAction(level.getServer(), receipt.actor(), receipt.action());
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(receipt.actor());
            if (player != null && awards.getOrDefault("rpg_core:mining", 0L) > 0) {
                var progress = RpgCoreApi.progress(level.getServer(), receipt.actor(), "rpg_core:mining");
                long endurance = awards.getOrDefault("rpg_core:endurance", 0L);
                player.displayClientMessage(Component.literal("Mining +" + awards.get("rpg_core:mining")
                        + " XP | Lv. " + progress.level()
                        + (endurance > 0 ? " | Endurance +" + endurance + " XP" : "")
                        + (progress.xpToNext() > 0 ? " | " + progress.xpToNext() + " XP to next" : " | Mastered")), true);
            }
            if (player != null && awards.getOrDefault("rpg_core:mining", 0L) == 0
                    && awards.getOrDefault("rpg_core:endurance", 0L) > 0) {
                player.displayClientMessage(Component.literal("Endurance +"
                        + awards.get("rpg_core:endurance") + " XP"), true);
            }
            if (player != null) {
                for (var award : new TreeMap<>(awards).entrySet()) {
                    if (award.getValue() == 0) continue;
                    var track = RpgCoreApi.tracks(level.getServer()).get(award.getKey());
                    var progress = RpgCoreApi.progress(level.getServer(), receipt.actor(), award.getKey());
                    int before = track.level(progress.totalXp() - award.getValue());
                    if (progress.level() > before) {
                        player.sendSystemMessage(Component.literal("Level up: "
                                + award.getKey() + " " + before + " → " + progress.level()));
                    }
                }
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
                String line = id + ": Level " + p.level() + " | " + p.totalXp() + " total XP | " + (p.xpToNext() == 0 ? "Mastered" : p.xpToNext() + " XP to next");
                player.sendSystemMessage(Component.literal(line));
                // Manual query only: makes smoke logs useful without per-block log spam.
                System.out.println("RPG_CORE_SKILL " + line);
            }
            return 1;
        }));
    }
}
