package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.CompletedBlockActions;
import io.github.meepwned4.rpgcore.core.MiningCategory;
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

import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.TreeMap;

/** First player action adapter. All XP is granted through the shared UUID API. */
final class MiningActions {
    private static final Map<MiningCategory, TagKey<Block>> TRAINING_TAGS = new EnumMap<>(MiningCategory.class);
    static {
        for (var category : MiningCategory.values()) {
            TRAINING_TAGS.put(category, TagKey.create(Registries.BLOCK,
                    ResourceLocation.fromNamespaceAndPath("rpg_core", category.tagPath())));
        }
    }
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
        if (event.isCanceled() || !(event.getBreaker() instanceof ServerPlayer actor)
                || actor instanceof FakePlayer || actor.isCreative() || actor.isSpectator()) return;
        ServerLevel level = event.getLevel();
        var category = categoryOf(event.getState());
        if (category == null) return;
        String action = category.action();
        if (!RpgCoreApi.hasAction(level.getServer(), action)) return;

        boolean validTool = event.getTool().is(ItemTags.PICKAXES)
                && event.getTool().isCorrectToolForDrops(event.getState());
        // Geological rock and rich deposits can legitimately drop themselves.
        // Ordinary ores and crystal clusters must yield their actual resource.
        // Fortune never multiplies XP.
        var blockItem = event.getState().getBlock().asItem();
        boolean producedResource = category.acceptsDrops(
                event.getDrops().stream().anyMatch(drop -> !drop.getItem().isEmpty()),
                event.getDrops().stream().anyMatch(drop -> drop.getItem().is(blockItem)));
        boolean excluded = OreProvenance.get(level).contains(event.getPos());

        pending.computeIfAbsent(level, ignored -> new CompletedBlockActions()).offer(
                new CompletedBlockActions.Receipt(event.getPos().asLong(), actor.getUUID(), action),
                true, validTool, producedResource, excluded);
    }

    private static MiningCategory categoryOf(BlockState state) {
        return MiningCategory.classify(category -> state.is(TRAINING_TAGS.get(category)));
    }

    private static boolean isTrainingBlock(BlockState state) {
        return categoryOf(state) != null;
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
            OreProvenance data = OreProvenance.get(level);
            if (event.getEntity() instanceof ServerPlayer player
                    && !(player instanceof FakePlayer) && player.isCreative()) {
                // Creative placement is an explicit setup action by a real player.
                // Clear even a previously excluded position; the later harvest
                // must still satisfy every normal mining validation.
                data.allow(event.getPos());
            } else {
                data.exclude(event.getPos());
            }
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
            RpgCoreApi.awardCompletedAction(level.getServer(), receipt.actor(), receipt.action());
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
