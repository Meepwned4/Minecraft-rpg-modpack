package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.CompletedBlockActions;
import io.github.meepwned4.rpgcore.core.ProspectingSearch;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.meepwned4.rpgcore.core.MiningCategory;
import io.github.meepwned4.rpgcore.core.MiningProficiency;
import io.github.meepwned4.rpgcore.core.MiningWear;
import io.github.meepwned4.rpgcore.core.MiningTechniques;
import io.github.meepwned4.rpgcore.core.MaterialQuality;
import io.github.meepwned4.rpgcore.core.MaterialCatalog;
import io.github.meepwned4.rpgcore.item.MaterialQualityItems;
import io.github.meepwned4.rpgcore.item.FieldItems;
import io.github.meepwned4.rpgcore.core.SecondaryRecovery;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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
    private static final TagKey<Block> PROSPECTING_HOSTS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("rpg_core", "prospecting_host_rocks"));
    private static final Map<MiningCategory, TagKey<Block>> TRAINING_TAGS = new EnumMap<>(MiningCategory.class);
    static {
        for (var category : MiningCategory.values()) {
            TRAINING_TAGS.put(category, TagKey.create(Registries.BLOCK,
                    ResourceLocation.fromNamespaceAndPath("rpg_core", category.tagPath())));
        }
    }
    private final Map<ServerLevel, CompletedBlockActions> pending = new IdentityHashMap<>();
    // Bounded to synchronous break attempts within a level tick. Never persist references to entities/stacks.
    private final Map<ServerLevel, MiningWear.Pending<ItemStack, Block>> wearAttempts = new IdentityHashMap<>();
    private static final String WEAR_REMAINDER_KEY = "rpg_core:mining_wear_remainder";

    void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener(this::onLogin);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onSurvey);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onBreakAttempt);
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
            SkillsNetwork.sendWoodcuttingProfile(player, RpgCoreApi.woodcuttingProfile(player.getServer(), player.getUUID()),
                    RpgCoreApi.forestry(player.getServer()).speciesMask());
            SkillsNetwork.sendCombatProfile(player,RpgCoreApi.combatProfile(player.getServer(),player.getUUID()));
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
            var profile = SkillsNetwork.clientMiningProfile();
            speed = profile.speedBasisPoints(id);
            if (profile.statusFor(id) != null) speed = SkillsNetwork.clientTechniqueProfile().selectedEffect().speed(speed);
        }
        if (speed != MiningProficiency.FULL_SPEED) {
            event.setNewSpeed(event.getNewSpeed() * speed / MiningProficiency.FULL_SPEED);
        }
    }

    /**
     * Capture the exact held stack before vanilla damages it. No mutation here:
     * a break attempt can still be cancelled or fail to remove the block.
     */
    private void onBreakAttempt(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var existing = wearAttempts.get(level);
        if (existing != null) existing.forget(event.getPos().asLong());
        if (event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer actor) || actor instanceof FakePlayer
                || actor.isCreative() || actor.isSpectator() || !RpgCoreApi.isReady(level.getServer())) return;
        var category = categoryOf(event.getState());
        if (category == null || category.isSalvage() || event.getState().getDestroySpeed(level, event.getPos()) <= 0) return;
        ItemStack tool = actor.getMainHandItem();
        if (!tool.is(ItemTags.PICKAXES) || !tool.isCorrectToolForDrops(event.getState()) || !tool.isDamageableItem()) return;
        String id = BuiltInRegistries.ITEM.getKey(tool.getItem()).toString();
        int rate = RpgCoreApi.miningExtraWearBasisPoints(level.getServer(), actor.getUUID(), id);
        if (rate == 0) return;
        wearAttempts.computeIfAbsent(level, ignored -> new MiningWear.Pending<>()).capture(
                event.getPos().asLong(), actor.getUUID(), event.getState().getBlock(), tool, tool.getDamageValue(), rate);
    }

    /**
     * Vanilla's successful playerDestroy path passes a PRE-damage copy to
     * BlockDropsEvent. Require the captured live stack, the same actor/block
     * and a completed removal. Never damage the copy or a swapped-in tool.
     */
    private void applyCompletedWear(BlockDropsEvent event, ServerPlayer actor, MiningCategory category) {
        var attempts = wearAttempts.get(event.getLevel());
        if (attempts == null) return;
        ItemStack held = actor.getMainHandItem();
        Block block = event.getState().getBlock();
        boolean eligible = !category.isSalvage() && !held.isEmpty() && held.isDamageableItem()
                && event.getTool().is(held.getItem()) && event.getTool().isCorrectToolForDrops(event.getState());
        boolean removed = event.getLevel().getBlockState(event.getPos()).getBlock() != block;
        int rate = attempts.claim(event.getPos().asLong(), actor.getUUID(), block, held,
                event.getTool().getDamageValue(), removed, eligible);
        if (rate == 0) return;

        // Per-tool fixed-point carry survives saves/swaps. Leave every other
        // custom-data field alone, and never alter the captured loot tool copy.
        MiningWear.Charge charge = MiningWear.accrue(wearRemainder(held), rate);
        CustomData.update(DataComponents.CUSTOM_DATA, held, tag -> {
            if (charge.remainder() == 0) tag.remove(WEAR_REMAINDER_KEY);
            else tag.putInt(WEAR_REMAINDER_KEY, charge.remainder());
        });
        if (charge.damageAttempts() > 0) {
            // Normal server damage path respects Unbreaking, break callbacks
            // and inventory synchronization; no direct durability subtraction.
            held.hurtAndBreak(charge.damageAttempts(), actor, EquipmentSlot.MAINHAND);
        }
    }

    private static int wearRemainder(ItemStack tool) {
        int remainder = tool.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getInt(WEAR_REMAINDER_KEY);
        return remainder < 0 || remainder >= MiningProficiency.FULL_SPEED ? 0 : remainder;
    }

    private void onDrops(BlockDropsEvent event) {
        if (event.isCanceled() || !(event.getBreaker() instanceof net.minecraft.world.entity.LivingEntity actor)) return;
        if (actor instanceof ServerPlayer p) { if(p instanceof FakePlayer || p.isCreative() || p.isSpectator()) return; }
        else if(!NpcHarvest.accepts(event)) return;
        ServerLevel level = event.getLevel();
        if(!RpgCoreApi.isReady(level.getServer()))return;
        var category = categoryOf(event.getState());
        if (category == null) return;
        // Wear applies even to placed natural material, independently of XP
        // provenance. The validated drop receipt below retains the old rules.
        if(actor instanceof ServerPlayer p)applyCompletedWear(event, p, category);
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
        // All catalog ore blocks, including rich variants, require actual conversion.
        if (MaterialCatalog.BLOCKS.contains(BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()).toString())
                && event.getDrops().stream().anyMatch(drop -> drop.getItem().is(blockItem))) producedResource = false;
        boolean excluded = OreProvenance.get(level).contains(event.getPos());

        var technique = category.isSalvage() || !validTool ? MiningTechniques.Mode.NORMAL
                : RpgCoreApi.miningTechniqueForTool(level.getServer(), actor.getUUID(),
                        BuiltInRegistries.ITEM.getKey(event.getTool().getItem()).toString());
        boolean accepted = pending.computeIfAbsent(level, ignored -> new CompletedBlockActions()).offer(
                new CompletedBlockActions.Receipt(event.getPos().asLong(), actor.getUUID(), action, technique),
                true, validTool, producedResource, excluded);
        // Only tag existing primary drops after immediate confirmed removal; other
        // modded event paths may emit drops earlier, so leave those untouched.
        if (!MaterialQuality.eligibleReceipt(accepted, level.hasChunkAt(event.getPos())
                && !isTrainingBlock(level.getBlockState(event.getPos())), category)) return;
        String toolId = BuiltInRegistries.ITEM.getKey(event.getTool().getItem()).toString();
        var originalDropIds = event.getDrops().stream().filter(drop -> !drop.getItem().isEmpty())
                .map(drop -> BuiltInRegistries.ITEM.getKey(drop.getItem().getItem()).toString())
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
        if (originalDropIds.stream().anyMatch(id -> RpgCoreApi.canGradeMaterial(level.getServer(), id))) {
            RpgCoreApi.recoveredMaterialQuality(level, event.getPos(), event.getState(), actor.getUUID(), toolId, technique)
                    .ifPresent(recovered -> {
                        var quality = recovered.quality();
                        for (var drop : event.getDrops()) {
                            var stack = drop.getItem();
                            if (stack.isEmpty() || !RpgCoreApi.matchesMaterialDrop(level.getServer(), quality,
                                    BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) continue;
                            var copy = stack.copy();
                            if (MaterialQualityItems.writeIfAbsent(copy, quality, recovered.traits())) drop.setItem(copy);
                        }
                    });
        }
        // Trace drops are appended only after grading original loot; counts never affect XP or grade.
        if (SecondaryRecovery.eligible(accepted, true, category)) {
            var recovered = RpgCoreApi.recoverSecondaries(level, event.getPos(), event.getState(),
                    actor.getUUID(), toolId, technique, originalDropIds);
            recovered.forEach((material, count) -> {
                BlockPos pos = event.getPos();
                var item = new ItemEntity(level, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5,
                        new ItemStack(FieldItems.trace(material), count));
                item.setDefaultPickUpDelay();
                event.getDrops().add(item);
            });
            RpgCoreApi.miningExposure(level, event.getPos(), event.getState(), actor.getUUID(), toolId,
                    technique, originalDropIds).ifPresent(exposure -> {
                var effect = switch (exposure.type()) {
                    case DUST -> MobEffects.DIG_SLOWDOWN;
                    case HEAT -> MobEffects.MOVEMENT_SLOWDOWN;
                    case CORRUPTION -> MobEffects.WEAKNESS;
                };
                actor.addEffect(new MobEffectInstance(effect, exposure.ticks(), 0));
                if(actor instanceof ServerPlayer player)player.displayClientMessage(Component.literal(switch (exposure.type()) {
                    case DUST -> "Unstable ore: mineral dust";
                    case HEAT -> "Geothermal exposure";
                    case CORRUPTION -> "Corrupted mineral exposure";
                }), true);
            });
        }
    }

    private void onSurvey(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getEntity() instanceof ServerPlayer actor) || actor instanceof FakePlayer
                || !actor.getMainHandItem().is(FieldItems.SURVEY_LENS.get())) return;
        // Recompute the real first visible block; never trust arbitrary client coordinates.
        var hit = surveyTarget(actor);
        if (hit == null || !hit.equals(event.getPos())) return;
        survey(actor, hit, actor.isShiftKeyDown(), null);
    }

    private static BlockPos surveyTarget(ServerPlayer actor) {
        var eye = actor.getEyePosition();
        var hit = actor.serverLevel().clip(new ClipContext(eye, eye.add(actor.getLookAngle().scale(5.0)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, actor));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getBlockPos() : null;
    }

    private static int survey(ServerPlayer actor, BlockPos pos, boolean inspectOnly, String focus) {
        if (actor instanceof FakePlayer || actor.isCreative() || actor.isSpectator()
                || !actor.getMainHandItem().is(FieldItems.SURVEY_LENS.get())
                || !RpgCoreApi.isReady(actor.serverLevel().getServer())) return 0;
        if (pos == null) {
            actor.sendSystemMessage(Component.literal("Aim the Survey Lens at natural rock or an exposed ore within five blocks."));
            return 0;
        }
        ServerLevel level = actor.serverLevel();
        if (!inspectOnly && level.hasChunkAt(pos) && isProspectingHost(level.getBlockState(pos))) {
            return rockSurvey(actor, pos, focus);
        }
        if (focus != null) {
            actor.sendSystemMessage(Component.literal("Aim at natural rock to focus a field survey."));
            return 0;
        }
        var result = RpgCoreApi.surveyVisibleDeposit(level, pos, actor.getUUID());
        if (result.isEmpty()) {
            actor.sendSystemMessage(Component.literal(inspectOnly ? "No exposed deposit to inspect. Release sneak to sample ordinary rock."
                    : "No eligible exposed deposit or natural host rock to survey."));
            return 0;
        }
        var observation = result.get();
        var report = observation.report();
        actor.sendSystemMessage(Component.literal("Survey: " + report.material().replace("rpg_core:", "")
                + " | Purity " + report.purity().label() + " | Stability " + report.stability().label()
                + " | Affinity " + report.affinity().label()));
        if (!report.secondaries().isEmpty()) {
            String minerals = String.join(", ", report.secondaries().entrySet().stream()
                    .map(e -> e.getKey().replace("rpg_core:", "") + e.getValue().map(v -> " " + v.label()).orElse(""))
                    .toList());
            actor.sendSystemMessage(Component.literal("Detected traces: " + minerals));
        }
        actor.sendSystemMessage(Component.literal(String.join(" | ", report.environment().entrySet().stream()
                .map(e -> e.getKey() + " " + e.getValue().label()).toList())));
        if (!observation.warnings().isEmpty())
            actor.sendSystemMessage(Component.literal("Potential extraction hazards: " + String.join(", ",
                    observation.warnings().stream().sorted().map(Enum::name).map(name -> name.toLowerCase(java.util.Locale.ROOT)).toList())));
        actor.sendSystemMessage(Component.literal(observation.newObservation()
                ? "New observation recorded." : "Already surveyed at this detail."));
        return 1;
    }

    /** Natural host rock must also belong to the existing provenance-tracked mining categories. */
    static boolean isProspectingHost(BlockState state) {
        if (!state.is(PROSPECTING_HOSTS)) return false;
        var category = categoryOf(state);
        return category == MiningCategory.ROCK || category == MiningCategory.SOFT_ROCK || category == MiningCategory.HARD_ROCK;
    }
    private static int rockSurvey(ServerPlayer actor, BlockPos pos, String focus) {
        var observation = RpgCoreApi.surveyRock(actor.serverLevel(), pos, actor.getUUID(), focus);
        if (observation.status() != RpgCoreApi.FieldStatus.OK) {
            actor.displayClientMessage(Component.literal(switch (observation.status()) {
                case INVALID_HOST -> "Sample untouched natural rock, not a placed block.";
                case INVALID_FOCUS -> "Unknown geological material. Try /prospect focus iron.";
                case DISABLED -> "Field prospecting is not configured in this world.";
                case BUSY -> "Survey Lens is ready shortly; sample again.";
                case OK -> throw new IllegalStateException("Missing report");
            }), true);
            return 0;
        }
        var report = observation.report();
        actor.sendSystemMessage(Component.literal((focus == null ? "Rock survey: " : "Rock survey (" + materialName(focus) + "): ") + report.totalSignals() + " mineral signal"
                + (report.totalSignals() == 1 ? "" : "s") + " within " + report.radius() + " blocks of the sampled face"));
        if (!report.complete()) actor.sendSystemMessage(Component.literal("Partial survey (" + report.coveragePercent()
                + "% coverage); unloaded terrain was not checked. No observation XP."));
        if (report.signals().isEmpty()) {
            actor.sendSystemMessage(Component.literal(report.complete() ? "No detectable mineral traces in range."
                    : "No traces in the checked terrain; the rest is unknown."));
        } else {
            for (var signal : report.signals()) {
                actor.sendSystemMessage(Component.literal(materialName(signal.material()) + " | Trace " + signal.tracePpm().label()
                        + " ppm | " + signal.distance().label() + " blocks"
                        + (signal.hasDirection() ? " | " + signal.direction() : "")));
            }
            if (report.omittedSignals() > 0) {
                String others = String.join(", ", report.otherMaterials().stream().map(MiningActions::materialName).toList());
                int unlisted = report.omittedSignals() - report.otherMaterials().size();
                actor.sendSystemMessage(Component.literal("Further traces: " + others
                        + (unlisted > 0 ? " and " + unlisted + " more" : "") + ". Use /prospect focus <material> for a specific signal."));
            }
            boolean directional = report.signals().stream().anyMatch(ProspectingSearch.Signal::hasDirection);
            actor.sendSystemMessage(Component.literal(directional
                    ? "Follow the direction from this rock face; compare trace strength at the next sample."
                    : "Sample several different rock faces. Compare trace strength and distance to locate the deposit."));
        }
        if (report.complete()) actor.sendSystemMessage(Component.literal(observation.newObservation()
                ? "New field observation recorded." : "Field observation already recorded at this detail."));
        return 1;
    }
    private static String materialName(String id) {
        String path = id.substring(id.indexOf(':') + 1).replace('_', ' ');
        return path.isEmpty() ? id : Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    static MiningCategory categoryOf(BlockState state) {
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
        wearAttempts.remove(level);
        var batch = pending.remove(level);
        if (batch == null) return;
        for (var receipt : batch.finish(position -> {
            BlockPos pos = BlockPos.of(position);
            return level.hasChunkAt(pos) && !isTrainingBlock(level.getBlockState(pos))
                    && !OreProvenance.get(level).contains(pos);
        })) {
            RpgCoreApi.awardCompletedMining(level.getServer(), receipt.actor(), receipt.action(), receipt.technique());
        }
    }

    private void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            pending.remove(level);
            wearAttempts.remove(level);
        }
    }

    /** Development-only inspection; normal players must later discover geology through Prospecting. */
    private static int inspectDeposit(CommandSourceStack source, BlockPos pos) {
        ServerLevel level = source.getLevel();
        if (!RpgCoreApi.isReady(level.getServer()) || !level.hasChunkAt(pos)) {
            source.sendFailure(Component.literal("No loaded RPG deposit at that position."));
            return 0;
        }
        var result = RpgCoreApi.depositAssessment(level, pos);
        if (result.isEmpty()) {
            source.sendFailure(Component.literal("No eligible geological deposit here."));
            return 0;
        }
        var assessment = result.get();
        var profile = assessment.deposit();
        var conditions = assessment.conditions();
        var key = profile.key();
        String header = key.material() + " | Pocket " + key.cellX() + ", " + key.cellY() + ", " + key.cellZ()
                + " | Region " + profile.regionX() + ", " + profile.regionY() + ", " + profile.regionZ();
        String properties = "Purity " + MiningProficiency.speedLabel(profile.purity())
                + " | Stability " + MiningProficiency.speedLabel(profile.stability())
                + " | Magical affinity " + MiningProficiency.speedLabel(profile.magicalAffinity());
        String secondaries = profile.secondary().isEmpty() ? "None"
                : String.join(", ", profile.secondary().entrySet().stream()
                .map(e -> e.getKey() + " " + MiningProficiency.speedLabel(e.getValue())).toList());
        String composition = "Secondary minerals: " + secondaries + " | Other material: "
                + MiningProficiency.speedLabel(profile.gangue());
        String host = "Generated host: " + conditions.hostRock() + " (" + conditions.hostFamily()
                + ") | Biome: " + conditions.biome();
        String environmental = "Volcanic " + MiningProficiency.speedLabel(conditions.volcanic())
                + " | Pressure " + MiningProficiency.speedLabel(conditions.pressure())
                + " | Ley line " + MiningProficiency.speedLabel(conditions.ley())
                + " | Corruption " + MiningProficiency.speedLabel(conditions.corruption())
                + (conditions.altered() ? " | Corrupted deposit" : "");
        for (String line : java.util.List.of(header, host, environmental, properties, composition)) {
            source.sendSuccess(() -> Component.literal(line), false);
            System.out.println("RPG_CORE_DEPOSIT " + line);
        }
        return 1;
    }

    private static int prospectCommand(ServerPlayer player, boolean inspectOnly, String focus) {
        if (!player.getMainHandItem().is(FieldItems.SURVEY_LENS.get())) {
            player.sendSystemMessage(Component.literal("Hold a Survey Lens to prospect."));
            return 0;
        }
        if (focus != null) {
            try { focus = ProspectingSearch.focusId(focus); }
            catch (IllegalArgumentException invalid) {
                player.sendSystemMessage(Component.literal("Enter a mineral ID, for example /prospect focus iron."));
                return 0;
            }
        }
        return survey(player, surveyTarget(player), inspectOnly, focus);
    }

    private void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("prospect")
                .executes(context -> prospectCommand(context.getSource().getPlayerOrException(), false, null))
                .then(Commands.literal("inspect").executes(context -> prospectCommand(context.getSource().getPlayerOrException(), true, null)))
                .then(Commands.literal("focus").then(Commands.argument("material", StringArgumentType.greedyString())
                        .executes(context -> prospectCommand(context.getSource().getPlayerOrException(), false,
                                StringArgumentType.getString(context, "material"))))));
        // Raw geology is an operator diagnostic, not a Prospecting ability or XP endpoint.
        event.getDispatcher().register(Commands.literal("rpgdeposit")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    var source = context.getSource();
                    var player = source.getPlayerOrException();
                    var eye = player.getEyePosition();
                    BlockHitResult hit = source.getLevel().clip(new ClipContext(eye,
                            eye.add(player.getLookAngle().scale(6.0)), ClipContext.Block.OUTLINE,
                            ClipContext.Fluid.NONE, player));
                    if (hit.getType() != HitResult.Type.BLOCK) {
                        source.sendFailure(Component.literal("Look at an exposed ore or crystal within 6 blocks."));
                        return 0;
                    }
                    return inspectDeposit(source, hit.getBlockPos());
                })
                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(context -> inspectDeposit(context.getSource(),
                                BlockPosArgument.getBlockPos(context, "pos")))));
        // Read-only; no arbitrary XP command, no permission bypass.
        event.getDispatcher().register(Commands.literal("rpgmining").executes(context -> {
            var player = context.getSource().getPlayerOrException();
            var server = context.getSource().getServer();
            var profile = RpgCoreApi.miningProfile(server, player.getUUID());
            var technique = RpgCoreApi.techniqueProfile(server, player.getUUID());
            String heading = profile.level() == 0 ? "Mining proficiency: not configured"
                    : "Mining Lv. " + profile.level() + " | Natural mining speed (Survival/Adventure)";
            heading += " | " + technique.selected().label();
            player.sendSystemMessage(Component.literal(heading));
            System.out.println("RPG_CORE_MINING " + heading);
            if (profile.tools().isEmpty()) {
                player.sendSystemMessage(Component.literal("No configured pickaxe proficiency penalties."));
            }
            for (var entry : profile.orderedTools()) {
                var status = entry.getValue();
                String line = entry.getKey() + ": " + MiningProficiency.speedLabel(technique.selectedEffect().speed(status.speedBasisPoints()))
                        + " | Extra wear: +" + MiningProficiency.speedLabel(technique.selectedEffect().wear(status.extraWearBasisPoints())) + " | Full at Lv. " + status.familiarLevel() + " | " + status.nextLabel();
                player.sendSystemMessage(Component.literal(line));
                System.out.println("RPG_CORE_MINING " + line);
            }
            ItemStack held = player.getMainHandItem();
            if (held.is(ItemTags.PICKAXES) && held.isDamageableItem()) {
                String heldId = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
                String line = "Held " + heldId + ": durability "
                        + (held.getMaxDamage() - held.getDamageValue()) + "/" + held.getMaxDamage()
                        + " | Extra wear carry: " + MiningProficiency.speedLabel(wearRemainder(held))
                        + " of next point";
                player.sendSystemMessage(Component.literal(line));
                System.out.println("RPG_CORE_MINING " + line);
            }
            // Also restore the client cache if the user is diagnosing a stale tooltip.
            SkillsNetwork.sendMiningProfile(player, profile);
            return 1;
        }));
        var modes = Commands.literal("rpgtechnique").executes(context -> {
            var player = context.getSource().getPlayerOrException();
            var profile = RpgCoreApi.techniqueProfile(context.getSource().getServer(), player.getUUID());
            player.sendSystemMessage(Component.literal("Active extraction: " + profile.selected().label()));
            return 1;
        });
        for (var mode : MiningTechniques.Mode.values()) {
            modes.then(Commands.literal(mode.key()).executes(context -> {
                var player = context.getSource().getPlayerOrException();
                var server = context.getSource().getServer();
                boolean changed = RpgCoreApi.selectMiningTechnique(server, player.getUUID(), mode);
                player.sendSystemMessage(Component.literal(changed ? "Active extraction: " + mode.label() : "Technique unavailable"));
                SkillsNetwork.sendMiningProfile(player, RpgCoreApi.miningProfile(server, player.getUUID()));
                return changed ? 1 : 0;
            }));
        }
        event.getDispatcher().register(modes);
        event.getDispatcher().register(Commands.literal("rpgskills").executes(context -> {
            var player = context.getSource().getPlayerOrException();
            var server = context.getSource().getServer();
            for (var entry : new TreeMap<>(RpgCoreApi.tracks(server)).entrySet()) {
                if (!entry.getValue().kind().visible()) continue;
                var id = entry.getKey();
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
