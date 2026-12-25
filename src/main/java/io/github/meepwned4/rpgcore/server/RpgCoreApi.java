package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Server-only entry point for future player/NPC action adapters and other mods. */
public final class RpgCoreApi {
    private static final Map<MinecraftServer, Session> SESSIONS = new IdentityHashMap<>();
    private RpgCoreApi() {}

    public static boolean hasAction(MinecraftServer server, String actionId) {
        return session(server).rules().hasAction(actionId);
    }

    public static Map<String, Track> tracks(MinecraftServer server) {
        return session(server).rules().tracks();
    }

    public static Track.Progress progress(MinecraftServer server, UUID actor, String track) {
        Session session = session(server);
        return session.store().progress(actor, session.rules(), track);
    }

    /** Read actor discoveries for the self-populating journal. Player and NPC UUIDs share this API. */
    public static Map<String, MagicKnowledge.Discovery> arcaneJournal(MinecraftServer server, UUID actor) {
        return session(server).arcaneJournal().knowledge(actor).snapshot();
    }

    /** Record observation after a server-side adapter validates a real discovery. */
    public static boolean recordArcaneObservation(MinecraftServer server, UUID actor,
            String discoveryId, String category, String title, String detail) {
        return session(server).arcaneJournal().observe(actor, discoveryId, category, title, detail);
    }

    /** Advance discovery after the corresponding investigation/experiment has succeeded. */
    public static boolean advanceArcaneJournal(MinecraftServer server, UUID actor, String discoveryId,
            MagicKnowledge.Stage stage, String detail) {
        return session(server).arcaneJournal().advance(actor, discoveryId, stage, detail);
    }

    public static boolean isReady(MinecraftServer server) {
        return find(server) != null;
    }

    private static Track.Progress miningProgress(Session session, UUID actor) {
        Track track = session.rules().tracks().get(MiningProficiency.TRACK);
        return track == null || track.kind() != Track.Kind.SKILL ? null
                : session.store().progress(actor, session.rules(), MiningProficiency.TRACK);
    }

    /** Same calculation for a player or NPC UUID, without allocating a client profile per block-speed query. */
    public static int miningSpeedBasisPoints(MinecraftServer server, UUID actor, String toolId) {
        Session session = session(server);
        int base = session.miningProficiency().speedBasisPoints(miningProgress(session, actor), toolId);
        return session.techniques().effect(session.store(), session.rules(), actor,
                miningTechniqueForTool(server, actor, toolId)).speed(base);
    }

    /** Actor-independent rate of additional normal durability-damage attempts per completed block. */
    public static int miningExtraWearBasisPoints(MinecraftServer server, UUID actor, String toolId) {
        Session session = session(server);
        int base = session.miningProficiency().extraWearBasisPoints(miningProgress(session, actor), toolId);
        return session.techniques().effect(session.store(), session.rules(), actor,
                miningTechniqueForTool(server, actor, toolId)).wear(base);
    }

    public static MiningTechniques.Mode miningTechniqueForTool(MinecraftServer server, UUID actor, String toolId) {
        Session s = session(server);
        return miningProgress(s, actor) != null && s.miningProficiency().configures(toolId)
                ? s.techniques().active(s.rules(), s.selections().get(actor)) : MiningTechniques.Mode.NORMAL;
    }

    public static MiningTechniques.Profile techniqueProfile(MinecraftServer server, UUID actor) {
        Session s = session(server);
        return s.techniques().profile(s.store(), s.rules(), actor, s.selections().get(actor));
    }

    public static boolean selectMiningTechnique(MinecraftServer server, UUID actor, MiningTechniques.Mode mode) {
        Session s = session(server);
        if (!s.techniques().available(s.rules(), mode)) return false;
        s.selections().select(actor, mode);
        return true;
    }

    public static MiningProficiency.Profile miningProfile(MinecraftServer server, UUID actor) {
        Session session = session(server);
        return session.miningProficiency().profile(miningProgress(session, actor));
    }

    private static Track.Progress woodcuttingProgress(Session s, UUID actor) {
        Track track = s.rules().tracks().get(Forestry.TRACK);
        return track == null || track.kind() != Track.Kind.SKILL || !s.rules().hasAction(Forestry.ACTION)
                || !s.rules().awardsFor(Forestry.ACTION).containsKey(Forestry.TRACK) ? null
                : s.store().progress(actor, s.rules(), Forestry.TRACK);
    }

    public static MiningProficiency.Profile woodcuttingProfile(MinecraftServer server, UUID actor) {
        Session s = session(server);
        return s.axeProficiency().profile(woodcuttingProgress(s, actor));
    }
    public static int woodcuttingSpeedBasisPoints(MinecraftServer server, UUID actor, String axe) {
        Session s = session(server);
        return s.axeProficiency().speedBasisPoints(woodcuttingProgress(s, actor), axe);
    }
    public static int woodcuttingExtraWearBasisPoints(MinecraftServer server, UUID actor, String axe) {
        Session s = session(server);
        return s.axeProficiency().extraWearBasisPoints(woodcuttingProgress(s, actor), axe);
    }
    public static Forestry forestry(MinecraftServer server) { return session(server).forestry(); }
    static boolean woodcuttingEnabled(MinecraftServer server, UUID actor) {
        return woodcuttingProgress(session(server), actor) != null;
    }
    static Optional<MaterialQuality.Value> timberQuality(ServerLevel level, BlockPos pos,
            UUID actor, String axe, Forestry.Timber timber) {
        Session s = session(level.getServer());
        var progress = woodcuttingProgress(s, actor);
        return s.forestry().grade(timber, progress, s.axeProficiency().speedBasisPoints(progress, axe),
                level.getSeed(), level.dimension().location().toString(), pos.getX(), pos.getZ());
    }
    static ForestryRecords.Yield timberRecovery(MinecraftServer server, UUID actor, String axe, Forestry.Timber timber) {
        Session s = session(server);
        var progress = woodcuttingProgress(s, actor);
        return s.forestryRecords().recover(actor, s.forestry().mass(timber, progress,
                s.axeProficiency().speedBasisPoints(progress, axe)),
                MagicTreeCatalog.forTimber(timber.species().id()).map(MagicTreeCatalog.Tree::resin).orElse(null));
    }

    /** Same pure woodworking assessment and progression for all actor UUIDs. */
    public static Track.Progress woodworkingProgress(MinecraftServer server, UUID actor) {
        Session s = session(server);
        Track track = s.rules().tracks().get(Woodworking.TRACK);
        return track == null || track.kind() != Track.Kind.SKILL ? null
                : s.store().progress(actor, s.rules(), Woodworking.TRACK);
    }
    public static Woodworking.Settings woodworking(MinecraftServer server) { return session(server).woodworking(); }
    public static boolean woodworkingAwardEnabled(MinecraftServer server, String action) {
        Session s = session(server);
        return s.rules().hasAction(action) && s.rules().awardsFor(action).containsKey(Woodworking.TRACK)
                && s.rules().tracks().get(Woodworking.TRACK) != null
                && s.rules().tracks().get(Woodworking.TRACK).kind() == Track.Kind.SKILL;
    }

    public static Smithing.Settings smithing(MinecraftServer server) { return session(server).smithing(); }
    public static Track.Progress smithingProgress(MinecraftServer server, UUID actor) {
        Session s=session(server);
        Track track=s.rules().tracks().get(Smithing.TRACK);
        return track==null||track.kind()!=Track.Kind.SKILL?null:s.store().progress(actor,s.rules(),Smithing.TRACK);
    }
    public static boolean smithingAwardEnabled(MinecraftServer server,String action) {
        Session s=session(server);
        return action!=null&&s.rules().hasAction(action)&&s.rules().awardsFor(action).containsKey(Smithing.TRACK)
                &&s.rules().tracks().get(Smithing.TRACK)!=null&&s.rules().tracks().get(Smithing.TRACK).kind()==Track.Kind.SKILL;
    }

    /** The exact same proficiency and completed-action conditions for any enrolled UUID. */
    public static Combat.Settings combatSettings(MinecraftServer server){return session(server).combat();}
    public static Combat.Effect combatEffect(MinecraftServer server,UUID actor,Combat.Discipline discipline){
        Session s=session(server);return Combat.effect(s.combat(),s.rules(),s.store(),actor,discipline);
    }
    public static Combat.Profile combatProfile(MinecraftServer server,UUID actor){
        Session s=session(server);return Combat.profile(s.combat(),s.rules(),s.store(),actor);
    }
    public static boolean combatActionEnabled(MinecraftServer server,Combat.Discipline discipline,String action){
        Session s=session(server);return s.combat().enabled()&&Combat.actionEnabled(s.rules(),discipline,action);
    }
    /** Trusted combat adapter: bounded fraction of a real, completed hit or defense. */
    static Map<String,Long> awardCombat(MinecraftServer server,UUID actor,Combat.Discipline discipline,String action,int scale){
        if(!combatActionEnabled(server,discipline,action))return Map.of();
        return awardActionsScaled(server,actor,List.of(action),scale);
    }

    /** World-local cooking rules, identical for players and enrolled living NPCs. */
    public static Cooking.Settings cooking(MinecraftServer server){return session(server).cooking();}
    public static Track.Progress cookingProgress(MinecraftServer server,UUID actor){
        var s=session(server);var track=s.rules().tracks().get(Cooking.TRACK);
        return track==null||track.kind()!=Track.Kind.SKILL?null:s.store().progress(actor,s.rules(),Cooking.TRACK);
    }
    public static boolean cookingEnabled(MinecraftServer server,Cooking.Method method){
        var s=session(server);return Cooking.enabled(s.rules(),s.cooking(),method);
    }

    public static Herbalism.Settings herbalism(MinecraftServer server){return session(server).herbalism();}
    public static Track.Progress herbalProgress(MinecraftServer server,UUID actor){
        var s=session(server);var track=s.rules().tracks().get(Herbalism.TRACK);
        return track==null||track.kind()!=Track.Kind.SKILL?null:s.store().progress(actor,s.rules(),Herbalism.TRACK);
    }
    public static boolean herbalEnabled(MinecraftServer server,String action){
        var s=session(server);return Herbalism.enabled(s.rules(),s.herbalism(),action);
    }

    public static Alchemy.Settings alchemy(MinecraftServer server){return session(server).alchemy();}
    public static Track.Progress alchemyProgress(MinecraftServer server,UUID actor){
        var s=session(server);var track=s.rules().tracks().get(Alchemy.TRACK);
        return track==null||track.kind()!=Track.Kind.SKILL?null:s.store().progress(actor,s.rules(),Alchemy.TRACK);
    }
    public static boolean alchemyEnabled(MinecraftServer server,String action){
        var s=session(server);return Alchemy.enabled(s.rules(),s.alchemy(),action);
    }

    /** World-local crop/soil rules and shared Farming progression. */
    public static Farming.Settings farming(MinecraftServer server){return session(server).farming();}
    static FarmRecords farmRecords(MinecraftServer server){return session(server).farmRecords();}
    public static Track.Progress farmingProgress(MinecraftServer server,UUID actor){
        var s=session(server);return Farming.enabled(s.rules(),s.farming())?s.store().progress(actor,s.rules(),Farming.TRACK):null;
    }
    static boolean farmingEnabled(MinecraftServer server){var s=session(server);return Farming.enabled(s.rules(),s.farming());}

    /** Trusted server-side geological query: loaded block eligibility, then static environmental overlay. */
    public static Optional<Geology.Profile> depositProfile(ServerLevel level, BlockPos pos) {
        return depositAssessment(level, pos).map(GeologicalEnvironment.Assessment::deposit);
    }

    public static Optional<GeologicalEnvironment.Assessment> depositAssessment(ServerLevel level, BlockPos pos) {
        Session s = session(level.getServer());
        if (!level.hasChunkAt(pos)) return Optional.empty();
        return assessmentForState(s, level, pos, level.getBlockState(pos));
    }

    private static Optional<GeologicalEnvironment.Assessment> assessmentForState(
            Session s, ServerLevel level, BlockPos pos, BlockState state) {
        var category = MiningActions.categoryOf(state);
        if (category == null || category.isSalvage()) return Optional.empty();
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (!s.geology().mappedBlocks().contains(blockId)) return Optional.empty();
        long seed = level.getSeed();
        var base = s.geology().resolve(seed, level.dimension().location().toString(),
                pos.getX(), pos.getY(), pos.getZ(), blockId, category, OreProvenance.get(level).contains(pos));
        return base.map(profile -> {
            // Generator sampling uses the pocket anchor, not the changing host blocks
            // surrounding the particular exposed ore. No chunk tickets or actual block reads.
            var sample = s.environment().enabled()
                    ? s.samples().get(seed, profile.key().dimension(), s.geology().anchor(seed, profile.key()),
                            () -> sampleGeneratedEnvironment(level, s.geology().anchor(seed, profile.key())))
                    : GeologicalEnvironment.Sample.UNKNOWN_SAMPLE;
            return s.environment().assess(s.geology(), seed, profile, sample);
        });
    }

    static boolean canGradeMaterial(MinecraftServer server, String item) {
        return session(server).quality().canGradeItem(item);
    }

    static boolean matchesMaterialDrop(MinecraftServer server, MaterialQuality.Value value, String item) {
        return session(server).quality().matches(value.material(), item);
    }

    /** Trusted completed-drop adapter only. Evaluate the original state, not the removed block. */
    record RecoveredMaterial(MaterialQuality.Value quality, MaterialTraits traits) {}

    static Optional<RecoveredMaterial> recoveredMaterialQuality(ServerLevel level, BlockPos pos,
            BlockState original, UUID actor, String toolId, MiningTechniques.Mode technique) {
        Session s = session(level.getServer());
        var progress = miningProgress(s, actor);
        if (!s.quality().enabled() || progress == null || !level.hasChunkAt(pos)
                || level.getBlockState(pos).getBlock() == original.getBlock()) return Optional.empty();
        var used = s.miningProficiency().configures(toolId)
                ? s.techniques().active(s.rules(), technique) : MiningTechniques.Mode.NORMAL;
        return assessmentForState(s, level, pos, original).flatMap(assessment -> s.quality().evaluate(
                assessment.deposit(), progress, used, s.miningProficiency().speedBasisPoints(progress, toolId),
                s.techniques().familiarityBasisPoints(s.store(), s.rules(), actor, used))
                .map(result -> new RecoveredMaterial(result.value(), MaterialTraits.assess(assessment))));
    }

    /** Completed, deduplicated server harvest. One conservative deposit unit regardless of Fortune. */
    static Map<String, Integer> recoverSecondaries(ServerLevel level, BlockPos pos, BlockState original,
            UUID actor, String toolId, MiningTechniques.Mode technique, Set<String> originalDrops) {
        Session s = session(level.getServer());
        var progress = miningProgress(s, actor);
        if (!s.recovery().enabled() || progress == null || !level.hasChunkAt(pos)
                || level.getBlockState(pos).getBlock() == original.getBlock()) return Map.of();
        var assessment = assessmentForState(s, level, pos, original).orElse(null);
        if (assessment == null || originalDrops.stream().noneMatch(id ->
                s.quality().recognizes(assessment.deposit().key().material(), id))) return Map.of();
        var used = s.miningProficiency().configures(toolId)
                ? s.techniques().active(s.rules(), technique) : MiningTechniques.Mode.NORMAL;
        var mass = s.recovery().recover(assessment.deposit(), progress, used,
                s.miningProficiency().speedBasisPoints(progress, toolId),
                s.techniques().familiarityBasisPoints(s.store(), s.rules(), actor, used));
        return s.fieldRecords().claim(level.dimension().location().toString(), pos.asLong(), actor, mass);
    }

    public record SurveyResult(Prospecting.Report report, boolean newObservation, Set<MiningHazards.Type> warnings) {}

    /** Only an accepted, immediately removed geological harvest can cause exposure. */
    static Optional<MiningHazards.Exposure> miningExposure(ServerLevel level, BlockPos pos, BlockState original,
            UUID actor, String toolId, MiningTechniques.Mode technique, Set<String> originalDrops) {
        Session s = session(level.getServer());
        if (!s.hazards().enabled() || !level.hasChunkAt(pos)
                || level.getBlockState(pos).getBlock() == original.getBlock()) return Optional.empty();
        var assessment = assessmentForState(s, level, pos, original).orElse(null);
        if (assessment == null || originalDrops.stream().noneMatch(id ->
                s.quality().recognizes(assessment.deposit().key().material(), id))) return Optional.empty();
        var used = s.miningProficiency().configures(toolId)
                ? s.techniques().active(s.rules(), technique) : MiningTechniques.Mode.NORMAL;
        return s.hazards().exposure(assessment, miningProgress(s, actor), used,
                s.techniques().familiarityBasisPoints(s.store(), s.rules(), actor, used));
    }

    /** Trusted adapter must establish the actor's physical access, line of sight and lens. */
    static Optional<SurveyResult> surveyVisibleDeposit(ServerLevel level, BlockPos pos, UUID actor) {
        Session s = session(level.getServer());
        int tier = prospectingTier(s, actor);
        if (tier == 0) return Optional.empty();
        var assessment = depositAssessment(level, pos).orElse(null);
        if (assessment == null) return Optional.empty();
        var report = Prospecting.survey(assessment, tier);
        boolean changed = s.fieldRecords().recordSurvey(actor, assessment.deposit().key(), tier);
        if (changed) awardCompletedAction(level.getServer(), actor, Prospecting.ACTION);
        var warnings = SecondaryRecovery.eligible(true, true, MiningActions.categoryOf(level.getBlockState(pos)))
                ? s.hazards().warnings(assessment) : Set.<MiningHazards.Type>of();
        return Optional.of(new SurveyResult(report, changed, warnings));
    }

    private static int prospectingTier(Session s, UUID actor) {
        Track track = s.rules().tracks().get(Prospecting.TRACK);
        if (track == null || track.kind() != Track.Kind.SKILL || !s.rules().hasAction(Prospecting.ACTION)
                || !s.rules().awardsFor(Prospecting.ACTION).containsKey(Prospecting.TRACK)) return 0;
        return Prospecting.tier(s.store().progress(actor, s.rules(), Prospecting.TRACK));
    }

    enum FieldStatus { OK, INVALID_HOST, INVALID_FOCUS, DISABLED, BUSY }
    record FieldSurveyResult(FieldStatus status, ProspectingSearch.Report report, boolean newObservation) {
        static FieldSurveyResult rejected(FieldStatus status) { return new FieldSurveyResult(status, null, false); }
    }

    /** Trusted server adapter: the caller establishes visible target, lens and actual actor.
     * Read only already loaded LevelChunks; no generator probes, chunk tickets,
     * block mutations, raw coordinates in reports, or extra material drops. */
    static FieldSurveyResult surveyRock(ServerLevel level, BlockPos pos, UUID actor, String focus) {
        Session s = session(level.getServer());
        int tier = prospectingTier(s, actor);
        if (tier == 0 || s.geology().mappedBlocks().isEmpty()) return FieldSurveyResult.rejected(FieldStatus.DISABLED);
        if (focus != null && !s.geology().hasMappedMaterial(focus)) return FieldSurveyResult.rejected(FieldStatus.INVALID_FOCUS);
        int cx = Math.floorDiv(pos.getX(), 16), cz = Math.floorDiv(pos.getZ(), 16);
        var originChunk = level.getChunkSource().getChunkNow(cx, cz);
        if (originChunk == null || pos.getY() < level.getMinBuildHeight() || pos.getY() >= level.getMaxBuildHeight())
            return FieldSurveyResult.rejected(FieldStatus.INVALID_HOST);
        BlockState origin = originChunk.getBlockState(pos);
        var provenance = OreProvenance.get(level);
        if (!MiningActions.isProspectingHost(origin) || provenance.contains(pos))
            return FieldSurveyResult.rejected(FieldStatus.INVALID_HOST);
        var settings = s.prospectingSearch();
        if (!s.prospectingGate().tryAcquire(actor, level.getServer().overworld().getGameTime(), settings.cooldownTicks()))
            return FieldSurveyResult.rejected(FieldStatus.BUSY);

        int radius = settings.tier(tier).radius(), x = pos.getX(), y = pos.getY(), z = pos.getZ();
        int minCX = Math.floorDiv(x - radius, 16), maxCX = Math.floorDiv(x + radius, 16);
        int minCZ = Math.floorDiv(z - radius, 16), maxCZ = Math.floorDiv(z + radius, 16);
        // At configurable max radius 20, this is at most 4x4 loaded chunk references.
        var loaded = new LevelChunk[maxCX - minCX + 1][maxCZ - minCZ + 1];
        for (int i = minCX; i <= maxCX; i++) for (int j = minCZ; j <= maxCZ; j++)
            loaded[i-minCX][j-minCZ] = level.getChunkSource().getChunkNow(i,j);
        int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight();
        String ownMaterial = s.geology().mappedMaterial(BuiltInRegistries.BLOCK.getKey(origin.getBlock()).toString(),
                MiningActions.categoryOf(origin)).orElse(null);
        var known = new IdentityHashMap<Block, ProspectingSearch.Cell>();
        var cursor = new BlockPos.MutableBlockPos();
        var report = ProspectingSearch.scan(settings, tier, (dx,dy,dz) -> {
            int wx = x + dx, wy = y + dy, wz = z + dz;
            // The build-height boundary is known empty, not an unloaded cave.
            if (wy < minY || wy >= maxY) return ProspectingSearch.Cell.EMPTY;
            LevelChunk chunk = loaded[Math.floorDiv(wx,16)-minCX][Math.floorDiv(wz,16)-minCZ];
            if (chunk == null) return ProspectingSearch.Cell.MISSING;
            BlockState state = chunk.getBlockState(cursor.set(wx,wy,wz));
            if (state.isAir()) return ProspectingSearch.Cell.EMPTY;
            ProspectingSearch.Cell candidate = known.computeIfAbsent(state.getBlock(), block -> {
                String id = BuiltInRegistries.BLOCK.getKey(block).toString();
                if (!s.geology().mappedBlocks().contains(id)) return ProspectingSearch.Cell.EMPTY;
                var category = MiningActions.categoryOf(state);
                String material = s.geology().mappedMaterial(id, category).orElse(null);
                // Calcite/obsidian may themselves be hosts. Don't report the
                // surrounding host as a hidden vein of its own material.
                if (material == null || material.equals(ownMaterial)) return ProspectingSearch.Cell.EMPTY;
                return ProspectingSearch.Cell.deposit(material, category == MiningCategory.RICH_ORE);
            });
            return candidate.material() != null && provenance.contains(cursor) ? ProspectingSearch.Cell.EMPTY : candidate;
        }, focus);
        // Empty, fully searched sites are useful observations. Partial coverage
        // is shown honestly but cannot consume the site's one XP receipt.
        boolean changed = report.complete() && s.fieldRecords().recordFieldSurvey(actor,
                ProspectingSearch.FieldKey.at(level.dimension().location().toString(), settings.cellSize(), x,y,z), tier);
        if (changed) awardCompletedAction(level.getServer(), actor, Prospecting.ACTION);
        return new FieldSurveyResult(FieldStatus.OK, report, changed);
    }

    private static GeologicalEnvironment.Sample sampleGeneratedEnvironment(ServerLevel level, Geology.Anchor anchor) {
        // A pocket can extend past the build height/world border. Clamp the fixed
        // anchor independently of the queried block, to retain one profile per pocket.
        int x = (int) Math.max(-30_000_000L, Math.min(30_000_000L, anchor.x()));
        int z = (int) Math.max(-30_000_000L, Math.min(30_000_000L, anchor.z()));
        int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight() - 1;
        int y = (int) Math.max(minY, Math.min((long) maxY, anchor.y()));
        var chunks = level.getChunkSource();
        var column = chunks.getGenerator().getBaseColumn(x, z, level, chunks.randomState());
        var rock = new ArrayList<String>();
        for (int dy : new int[]{0, -4, 4}) {
            int sampleY = y + dy;
            if (sampleY < minY || sampleY > maxY) continue;
            var state = column.getBlock(sampleY);
            rock.add(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        }
        String biome = level.getUncachedNoiseBiome(Math.floorDiv(x, 4), Math.floorDiv(y, 4), Math.floorDiv(z, 4))
                .unwrapKey().map(key -> key.location().toString()).orElse(GeologicalEnvironment.UNKNOWN);
        return new GeologicalEnvironment.Sample(rock, biome);
    }

    /** Read-only snapshot: all visible configured skills/attributes, including untrained ones. */
    public static SkillSnapshot skillSnapshot(MinecraftServer server, UUID actor) {
        Session session = session(server);
        return SkillSnapshot.capture(session.store(), session.rules(), actor);
    }

    /** Only call for a validated, completed action, once per actor contribution. Never expose directly to clients. */
    public static Map<String, Long> awardCompletedAction(MinecraftServer server, UUID actor, String action) {
        return awardActions(server, actor, List.of(action));
    }

    /** Trusted adapter only: technique is captured at the confirmed harvest. */
    public static Map<String, Long> awardCompletedMining(MinecraftServer server, UUID actor, String action,
                                                         MiningTechniques.Mode used) {
        Session s = session(server);
        return awardActions(server, actor, s.techniques().actions(s.rules(), action, used));
    }

    private static Map<String, Long> awardActions(MinecraftServer server, UUID actor, List<String> actions) {
        return awardActionsScaled(server,actor,actions,10000);
    }

    private static Map<String, Long> awardActionsScaled(MinecraftServer server, UUID actor, List<String> actions,int scale) {
        Session session = session(server);
        Track.Progress beforeMining = miningProgress(session, actor);
        Track.Progress beforeWoodcutting = woodcuttingProgress(session, actor);
        var applied = session.store().awardTogetherScaled(actor, session.rules(), actions,scale);
        // This is only post-commit presentation feedback, never an XP authority.
        var player = server.getPlayerList().getPlayer(actor);
        if (player != null && applied.values().stream().anyMatch(xp -> xp > 0)) {
            // Hidden practice is persisted, but never announced as XP or a level-up.
            if (applied.entrySet().stream().anyMatch(e -> e.getValue() > 0
                    && session.rules().track(e.getKey()).kind().visible())) {
                var notice=AwardNotice.capture(session.store(), session.rules(), actor, applied);
                SkillsNetwork.sendAward(player,notice);
                if(notice.gains().stream().anyMatch(g->g.leveledUp()&&Combat.Discipline.forTrack(g.progress().id()).isPresent()))
                    SkillsNetwork.sendCombatProfile(player,combatProfile(server,actor));
            }
            if ((beforeMining != null && applied.getOrDefault(MiningProficiency.TRACK, 0L) > 0
                    && miningProgress(session, actor).level() != beforeMining.level())
                    || applied.entrySet().stream().anyMatch(e -> e.getValue() > 0
                    && session.rules().track(e.getKey()).kind() == Track.Kind.TECHNIQUE)) {
                SkillsNetwork.sendMiningProfile(player, miningProfile(server, actor));
            }
            if (beforeWoodcutting != null && applied.getOrDefault(Forestry.TRACK, 0L) > 0
                    && woodcuttingProgress(session, actor).level() != beforeWoodcutting.level())
                SkillsNetwork.sendWoodcuttingProfile(player, woodcuttingProfile(server, actor),
                        session.forestry().speciesMask());
        }
        return applied;
    }

    static synchronized void start(MinecraftServer server) {
        requireThread(server);
        if (SESSIONS.containsKey(server)) throw new IllegalStateException("RPG session already started");
        Path directory = server.getWorldPath(LevelResource.ROOT).resolve("rpg_core");
        Path config = directory.resolve("progression.rules");
        Path data = directory.resolve("progression.dat");\n        Path arcaneJournalData = directory.resolve("arcane-journal.dat");
        Path miningConfig = directory.resolve("mining-proficiency.rules");
        Path techniqueConfig = directory.resolve("mining-techniques.rules");
        Path geologyConfig = directory.resolve("geology.rules");
        Path environmentConfig = directory.resolve("geology-environment.rules");
        Path qualityConfig = directory.resolve("material-quality.rules");
        Path techniqueData = directory.resolve("mining-techniques.dat");
        Path recoveryConfig = directory.resolve("secondary-recovery.rules");
        Path fieldData = directory.resolve("mining-field.dat");
        Path hazardsConfig = directory.resolve("mining-hazards.rules");
        Path forestryConfig = directory.resolve("forestry.rules");
        Path axeConfig = directory.resolve("woodcutting-proficiency.rules");
        Path forestryData = directory.resolve("forestry.dat");
        Path prospectingConfig = directory.resolve("prospecting.rules");
        Path smithingConfig = directory.resolve("smithing.rules");
        Path combatConfig = directory.resolve("combat.rules");
        Path farmingConfig=directory.resolve("farming.rules"),farmData=directory.resolve("farming.dat");
        Path cookingConfig=directory.resolve("cooking.rules");
        Path herbalConfig=directory.resolve("herbalism.rules");
        Path alchemyConfig=directory.resolve("alchemy.rules");
        Path woodworkingConfig = directory.resolve("woodworking.rules");
        try {
            Files.createDirectories(directory);
            if (Files.notExists(config)) {
                try (InputStream defaults = RpgCoreApi.class.getResourceAsStream("/rpg_core.rules")) {
                    if (defaults == null) throw new IOException("Missing bundled RPG rules");
                    Files.copy(defaults, config);
                }
            } else {
                try (InputStream legacy = RpgCoreApi.class.getResourceAsStream("/rpg_core_phase2_1.rules")) {
                    if (legacy == null) throw new IOException("Missing legacy RPG rules template");
                    if (RulesFileUpgrade.enableStoneOnLegacyDefaults(config,
                            new String(legacy.readAllBytes(), StandardCharsets.UTF_8))) {
                        System.out.println("RPG_CORE_RULES upgraded legacy world rules; original backed up");
                    }
                }
                if (RulesFileUpgrade.retireStockConstruction(config)) {
                    System.out.println("RPG_CORE_RULES retired stock Construction skill; original rules backed up; XP retained");
                }
                try (InputStream defaults = RpgCoreApi.class.getResourceAsStream("/rpg_core.rules")) {
                    if (defaults == null) throw new IOException("Missing bundled RPG rules");
                    String template = new String(defaults.readAllBytes(), StandardCharsets.UTF_8);
                    if (RulesFileUpgrade.enableExpandedMining(config, template)) {
                        System.out.println("RPG_CORE_RULES enabled expanded mining categories; original rules backed up");
                    }
                    if (RulesFileUpgrade.enableSalvaging(config, template)) {
                        System.out.println("RPG_CORE_RULES enabled Salvaging; original rules backed up; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableProspecting(config, template)) {
                        System.out.println("RPG_CORE_RULES enabled Prospecting; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableSmithing(config, template)) {
                        System.out.println("RPG_CORE_RULES enabled Smithing actions; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableMetallurgy(config,template)) {
                        System.out.println("RPG_CORE_RULES enabled advanced metallurgy actions; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableCombat(config,template)) {
                        System.out.println("RPG_CORE_RULES enabled combat disciplines; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableCooking(config,template)) {
                        System.out.println("RPG_CORE_RULES enabled Cooking; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableHerbalism(config,template)) {
                        System.out.println("RPG_CORE_RULES enabled Herbalism; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableAlchemy(config,template)) {
                        System.out.println("RPG_CORE_RULES enabled Alchemy; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableWoodworking(config, template)) {
                        System.out.println("RPG_CORE_RULES enabled Woodworking; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableMiningTechniques(config, template)) {
                        System.out.println("RPG_CORE_RULES enabled mining techniques; original rules backed up; existing XP retained");
                    }
                    if (RulesFileUpgrade.enableMagic(config, template)) {
                        System.out.println("RPG_CORE_RULES enabled magic progression; original rules backed up; existing XP retained");
                    }
                }
            }
            Rules rules;
            try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
                rules = Rules.parse(reader);
            }
            if (Files.notExists(miningConfig)) {
                try (InputStream defaults = RpgCoreApi.class.getResourceAsStream("/rpg_mining_proficiency.rules")) {
                    if (defaults == null) throw new IOException("Missing bundled mining proficiency rules");
                    Files.copy(defaults, miningConfig);
                }
            }
            MiningProficiency miningProficiency;
            try (Reader reader = Files.newBufferedReader(miningConfig, StandardCharsets.UTF_8)) {
                miningProficiency = MiningProficiency.parse(reader);
            }
            if (Files.notExists(techniqueConfig)) {
                try (InputStream defaults = RpgCoreApi.class.getResourceAsStream("/rpg_mining_techniques.rules")) {
                    if (defaults == null) throw new IOException("Missing bundled mining technique rules");
                    Files.copy(defaults, techniqueConfig);
                }
            }
            MiningTechniques techniques;
            try (Reader reader = Files.newBufferedReader(techniqueConfig, StandardCharsets.UTF_8)) {
                techniques = MiningTechniques.parse(reader);
            }
            if (Files.notExists(geologyConfig)) {
                try (InputStream defaults = RpgCoreApi.class.getResourceAsStream("/rpg_geology.rules")) {
                    if (defaults == null) throw new IOException("Missing bundled geology rules");
                    Files.copy(defaults, geologyConfig);
                }
            }
            try (InputStream extension = RpgCoreApi.class.getResourceAsStream("/rpg_catalog_geology.rules")) {
                if (extension == null) throw new IOException("Missing material catalog geology");
                if (ContentRulesUpgrade.geology(geologyConfig, new String(extension.readAllBytes(), StandardCharsets.UTF_8)))
                    System.out.println("RPG_CORE_MATERIAL_CATALOG geological profiles installed");
            }
            Geology geology;
            try (Reader reader = Files.newBufferedReader(geologyConfig, StandardCharsets.UTF_8)) {
                geology = Geology.parse(reader);
            }
            if (Files.notExists(environmentConfig)) {
                try (InputStream defaults = RpgCoreApi.class.getResourceAsStream("/rpg_geology_environment.rules")) {
                    if (defaults == null) throw new IOException("Missing bundled geological environment rules");
                    Files.copy(defaults, environmentConfig);
                }
            }
            GeologicalEnvironment environment;
            try (Reader reader = Files.newBufferedReader(environmentConfig, StandardCharsets.UTF_8)) {
                environment = GeologicalEnvironment.parse(reader);
            }
            if (Files.notExists(qualityConfig)) {
                try (InputStream defaults = RpgCoreApi.class.getResourceAsStream("/rpg_material_quality.rules")) {
                    if (defaults == null) throw new IOException("Missing bundled material quality rules");
                    Files.copy(defaults, qualityConfig);
                }
            }
            try (InputStream extension = RpgCoreApi.class.getResourceAsStream("/rpg_catalog_quality.rules")) {
                if (extension == null) throw new IOException("Missing material catalog quality");
                if (ContentRulesUpgrade.quality(qualityConfig, new String(extension.readAllBytes(), StandardCharsets.UTF_8)))
                    System.out.println("RPG_CORE_MATERIAL_CATALOG quality mappings installed");
            }
            MaterialQuality quality;
            try (Reader reader = Files.newBufferedReader(qualityConfig, StandardCharsets.UTF_8)) {
                quality = MaterialQuality.parse(reader);
            }
            if (Files.notExists(recoveryConfig)) {
                try (InputStream defaults = RpgCoreApi.class.getResourceAsStream("/rpg_secondary_recovery.rules")) {
                    if (defaults == null) throw new IOException("Missing bundled secondary recovery rules");
                    Files.copy(defaults, recoveryConfig);
                }
            }
            SecondaryRecovery recovery;
            try (Reader reader = Files.newBufferedReader(recoveryConfig, StandardCharsets.UTF_8)) {
                recovery = SecondaryRecovery.parse(reader);
            }
            if (Files.notExists(hazardsConfig)) {
                try (InputStream defaults = RpgCoreApi.class.getResourceAsStream("/rpg_mining_hazards.rules")) {
                    if (defaults == null) throw new IOException("Missing bundled mining hazard rules");
                    Files.copy(defaults, hazardsConfig);
                }
            }
            MiningHazards hazards;
            try (Reader reader = Files.newBufferedReader(hazardsConfig, StandardCharsets.UTF_8)) {
                hazards = MiningHazards.parse(reader);
            }
            installDefault(forestryConfig, "/rpg_forestry.rules");
            ContentRulesUpgrade.forestry(forestryConfig);
            installDefault(axeConfig, "/rpg_woodcutting_proficiency.rules");
            Forestry forestry;
            MiningProficiency axeProficiency;
            try (Reader reader = Files.newBufferedReader(forestryConfig, StandardCharsets.UTF_8)) {
                forestry = Forestry.parse(reader);
            }
            try (Reader reader = Files.newBufferedReader(axeConfig, StandardCharsets.UTF_8)) {
                axeProficiency = MiningProficiency.parse(reader, Forestry.TRACK);
            }
            installDefault(prospectingConfig, "/rpg_prospecting.rules");
            ProspectingSearch.Settings prospectingSearch;
            try (Reader reader = Files.newBufferedReader(prospectingConfig, StandardCharsets.UTF_8)) {
                prospectingSearch = ProspectingSearch.Settings.parse(reader);
            }
            installDefault(woodworkingConfig, "/rpg_woodworking.rules");
            Woodworking.Settings woodworking;
            try (Reader reader = Files.newBufferedReader(woodworkingConfig, StandardCharsets.UTF_8)) {
                woodworking = Woodworking.Settings.parse(reader);
            }
            installDefault(smithingConfig, "/rpg_smithing.rules");
            Smithing.Settings smithing;
            try (Reader reader=Files.newBufferedReader(smithingConfig,StandardCharsets.UTF_8)) {smithing=Smithing.Settings.parse(reader);}
            installDefault(combatConfig,"/rpg_combat.rules");
            Combat.Settings combat;
            try(Reader reader=Files.newBufferedReader(combatConfig,StandardCharsets.UTF_8)){combat=Combat.Settings.parse(reader);}
            installDefault(farmingConfig,"/rpg_farming.rules");
            Farming.Settings farming;
            try(Reader reader=Files.newBufferedReader(farmingConfig,StandardCharsets.UTF_8)){farming=Farming.Settings.parse(reader);}
            installDefault(cookingConfig,"/rpg_cooking.rules");
            Cooking.Settings cooking;
            try(Reader reader=Files.newBufferedReader(cookingConfig,StandardCharsets.UTF_8)){cooking=Cooking.Settings.parse(reader);}
            installDefault(herbalConfig,"/rpg_herbalism.rules");
            Herbalism.Settings herbalism;
            try(Reader reader=Files.newBufferedReader(herbalConfig,StandardCharsets.UTF_8)){herbalism=Herbalism.Settings.parse(reader);}
            installDefault(alchemyConfig,"/rpg_alchemy.rules");
            Alchemy.Settings alchemy;
            try(Reader reader=Files.newBufferedReader(alchemyConfig,StandardCharsets.UTF_8)){alchemy=Alchemy.Settings.parse(reader);}
            SESSIONS.put(server, new Session(rules, ProgressionFile.load(data), data,\n                    ArcaneKnowledgeFile.load(arcaneJournalData), arcaneJournalData, miningProficiency,
                    techniques, TechniqueSelections.load(techniqueData), techniqueData, geology, environment, quality, new GeologySampleCache(2048), recovery, MiningFieldRecords.load(fieldData), fieldData, hazards, forestry, axeProficiency, ForestryRecords.load(forestryData), forestryData, prospectingSearch, new ProspectingSearch.ScanGate(), woodworking, smithing,combat,farming,FarmRecords.load(farmData),farmData,cooking,herbalism,alchemy));
            System.out.println("RPG_CORE_ALCHEMY enabled="+alchemy.enabled()+" recipes="+AlchemyCatalog.RECIPES.size());
            System.out.println("RPG_CORE_HERBALISM enabled="+herbalism.enabled()+" recipes="+HerbalCatalog.RECIPES.size());
            System.out.println("RPG_CORE_COOKING enabled="+cooking.enabled()+" recipes="+CookingCatalog.RECIPES.size());
            System.out.println("RPG_CORE_FARMING enabled="+farming.enabled()+" crops="+FarmCatalog.ALL.size());
            System.out.println("RPG_CORE_COMBAT enabled="+combat.enabled()+" pvp_training="+combat.trainPvp());
            System.out.println("RPG_CORE_WOODWORKING species=" + Woodworking.SPECIES.size() + " operations=" + Woodworking.Operation.values().length);
            System.out.println("RPG_CORE_PROSPECTING ranges=" + prospectingSearch.tiers().stream().map(ProspectingSearch.Tier::radius).toList());
            System.out.println("RPG_CORE_FORESTRY species=" + forestry.species().size() + " mappedBlocks=" + forestry.blocks().size());
            System.out.println("RPG_CORE_MINING_HAZARDS enabled=" + hazards.enabled());
            System.out.println("RPG_CORE_SECONDARY_RECOVERY enabled=" + recovery.enabled()
                    + " materials=" + SecondaryRecovery.MATERIALS.size());
            System.out.println("RPG_CORE_MATERIAL_QUALITY file=" + qualityConfig.toAbsolutePath()
                    + " enabled=" + quality.enabled() + " mappedItems=" + quality.mappedItems().size());
            System.out.println("RPG_CORE_GEOLOGY_ENVIRONMENT file=" + environmentConfig.toAbsolutePath()
                    + " enabled=" + environment.enabled());
            System.out.println("RPG_CORE_GEOLOGY file=" + geologyConfig.toAbsolutePath()
                    + " mappedBlocks=" + geology.mappedBlocks().size());
            System.out.println("RPG_CORE_MINING_TECHNIQUES file=" + techniqueConfig.toAbsolutePath());
            System.out.println("RPG_CORE_MINING_PROFICIENCY file=" + miningConfig.toAbsolutePath());
            System.out.println("RPG_CORE_RULES file=" + config.toAbsolutePath());
            if (rules.tracks().containsKey("rpg_core:construction")) {
                System.out.println("RPG_CORE_RULES custom Construction definition retained; review custom rules to remove it");
            }
            if (rules.hasAction("rpg_core:mine_stone")) {
                System.out.println("RPG_CORE_RULES stone training enabled "
                        + rules.awardsFor("rpg_core:mine_stone"));
            } else {
                System.out.println("RPG_CORE_RULES stone training disabled: missing rpg_core:mine_stone action");
            }
            if (!rules.tracks().containsKey("rpg_core:salvaging")
                    || rules.track("rpg_core:salvaging").kind() != Track.Kind.SKILL) {
                System.out.println("RPG_CORE_RULES Salvaging skill not configured; review custom rules if desired");
            }
            var miningActions = new LinkedHashSet<String>();
            for (var category : MiningCategory.values()) miningActions.add(category.action());
            for (String action : miningActions) {
                System.out.println("RPG_CORE_RULES " + action + " "
                        + (rules.hasAction(action) ? rules.awardsFor(action) : "disabled"));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot open RPG Core world data: " + directory, e);
        }
    }

    private static void installDefault(Path destination, String resource) throws IOException {
        if (Files.notExists(destination)) {
            try (InputStream defaults = RpgCoreApi.class.getResourceAsStream(resource)) {
                if (defaults == null) throw new IOException("Missing bundled rules " + resource);
                Files.copy(defaults, destination);
            }
        }
    }

    static void save(MinecraftServer server) {
        Session session = find(server);
        if (session == null) return;
        requireThread(server);
        try {
            ProgressionFile.save(session.path(), session.store());\n            ArcaneKnowledgeFile.save(session.arcaneJournalPath(), session.arcaneJournal());
            session.selections().save(session.selectionFile());
            session.fieldRecords().save(session.fieldData());
            session.forestryRecords().save(session.forestryData());
            session.farmRecords().save(session.farmData());
        }
        catch (IOException e) { throw new UncheckedIOException("Cannot save RPG progression", e); }
    }

    static synchronized void close(MinecraftServer server) { SESSIONS.remove(server); }
    private static synchronized Session find(MinecraftServer server) { return SESSIONS.get(server); }

    private static Session session(MinecraftServer server) {
        requireThread(server);
        Session session = find(server);
        if (session == null) throw new IllegalStateException("RPG Core world is not started");
        return session;
    }

    private static void requireThread(MinecraftServer server) {
        if (!Objects.requireNonNull(server).isSameThread()) throw new IllegalStateException("RPG Core requires the server thread");
    }

    private record Session(Rules rules, ProgressionStore store, Path path, ArcaneKnowledgeStore arcaneJournal,\n                           Path arcaneJournalPath, MiningProficiency miningProficiency,
                           MiningTechniques techniques, TechniqueSelections selections, Path selectionFile, Geology geology, GeologicalEnvironment environment,
                           MaterialQuality quality, GeologySampleCache samples, SecondaryRecovery recovery,
                           MiningFieldRecords fieldRecords, Path fieldData, MiningHazards hazards, Forestry forestry,
                           MiningProficiency axeProficiency, ForestryRecords forestryRecords, Path forestryData,
                           ProspectingSearch.Settings prospectingSearch, ProspectingSearch.ScanGate prospectingGate, Woodworking.Settings woodworking, Smithing.Settings smithing, Combat.Settings combat, Farming.Settings farming, FarmRecords farmRecords, Path farmData, Cooking.Settings cooking, Herbalism.Settings herbalism, Alchemy.Settings alchemy) {}
}
