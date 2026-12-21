package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.CompletedBlockActions;
import io.github.meepwned4.rpgcore.core.MiningCategory;
import io.github.meepwned4.rpgcore.core.MiningProficiency;
import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConcretePowderBlock;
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
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener(this::onLogin);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onPlace);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onPiston);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onFluidPlace);
        NeoForge.EVENT_BUS.addListener(this::onTick);
        NeoForge.EVENT_BUS.addListener(this::onUnload);
        NeoForge.EVENT_BUS.addListener(this::onCommands);
    }

    private void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && player.getServer() != null && RpgCoreApi.isReady(player.getServer())) {
            SkillsNetwork.sendMiningProfile(player, RpgCoreApi.miningProfile(player.getServer(), player.getUUID()));
        }
    }

    private void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.isCanceled()) return;
        var actor = event.getEntity();
        if (actor instanceof FakePlayer || actor.isCreative() || actor.isSpectator()) return;
        var tool = actor.getMainHandItem();
        if (!tool.is(ItemTags.PICKAXES) || !tool.isCorrectToolForDrops(event.getState())) return;
        var category = categoryOf(event.getState());
        // Processing/dismantling manufactured blocks belongs to Salvaging.
        if (category == null || category.isSalvage()) return;
        String id = BuiltInRegistries.ITEM.getKey(tool.getItem()).toString();
        int speed = MiningProficiency.FULL_SPEED;
        if (actor instanceof ServerPlayer player && player.getServer() != null
                && RpgCoreApi.isReady(player.getServer())) {
            speed = RpgCoreApi.miningSpeedBasisPoints(player.getServer(), player.getUUID(), id);
        } else if (actor.level().isClientSide) {
            // Client prediction only. The server never reads this client cache.
            speed = SkillsNetwork.clientMiningProfile().speedBasisPoints(id);
        }
        if (speed < MiningProficiency.FULL_SPEED) {
            event.setNewSpeed(event.getNewSpeed() * speed / MiningProficiency.FULL_SPEED);
        }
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
        // Geological rock, salvaged structural material and rich deposits may drop themselves.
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

    private static boolean tracksPlacement(BlockState state) {
        // Concrete powder itself cannot grant mining XP, but may harden
        // into a training block at its placement position.
        return isTrainingBlock(state) || state.getBlock() instanceof ConcretePowderBlock;
    }

    private void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        boolean creative = event.getEntity() instanceof ServerPlayer player
                && !(player instanceof FakePlayer) && player.isCreative();

        recordPlacement(level, event.getPos(), event.getPlacedBlock(), creative);
        // A door item creates two block positions in a single placement.
        // Track additional newly placed blocks, but not neighboring walls or
        // stairs whose shape merely updates in response to the placement.
        if (event instanceof BlockEvent.EntityMultiPlaceEvent multi) {
            for (var snapshot : multi.getReplacedBlockSnapshots()) {
                BlockState current = snapshot.getCurrentState();
                if (!snapshot.getPos().equals(event.getPos())
                        && current.getBlock() != snapshot.getState().getBlock()) {
                    recordPlacement(level, snapshot.getPos(), current, creative);
                }
            }
        }
    }

    private static void recordPlacement(ServerLevel level, BlockPos pos, BlockState state, boolean creative) {
        if (!tracksPlacement(state)) return;
        OreProvenance data = OreProvenance.get(level);
        if (creative) {
            // Explicit creative setup allows later legitimate harvesting.
            data.allow(pos);
        } else {
            data.exclude(pos);
        }
    }

    private void onPiston(PistonEvent.Pre event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        var helper = event.getStructureHelper();
        if (helper == null || !helper.resolve()) return;
        for (BlockPos pos : helper.getToPush()) {
            if (tracksPlacement(level.getBlockState(pos))) {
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
        event.getDispatcher().register(Commands.literal("rpgmining").executes(context -> {
            var player = context.getSource().getPlayerOrException();
            var server = context.getSource().getServer();
            var profile = RpgCoreApi.miningProfile(server, player.getUUID());
            String heading = profile.level() == 0 ? "Mining proficiency: not configured"
                    : "Mining Lv. " + profile.level() + " | Natural mining speed (Survival/Adventure)";
            player.sendSystemMessage(Component.literal(heading));
            System.out.println("RPG_CORE_MINING " + heading);
            if (profile.tools().isEmpty()) {
                player.sendSystemMessage(Component.literal("No configured pickaxe proficiency penalties."));
            }
            for (var entry : profile.orderedTools()) {
                var status = entry.getValue();
                String line = entry.getKey() + ": " + MiningProficiency.speedLabel(status.speedBasisPoints())
                        + " | Full at Lv. " + status.familiarLevel() + " | " + status.nextLabel();
                player.sendSystemMessage(Component.literal(line));
                System.out.println("RPG_CORE_MINING " + line);
            }
            // Also restore the client cache if the user is diagnosing a stale tooltip.
            SkillsNetwork.sendMiningProfile(player, profile);
            return 1;
        }));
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
