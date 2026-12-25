package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Dependency-free executable tests, also called by Gradle check. */
public final class CoreTests {
    private static int passed;
    private static Forestry forestry;
    private static MiningProficiency axes;
    private static String forestryDefaults;
    private static Rules rules;
    private static MiningProficiency proficiency;
    private static MiningTechniques techniques;
    private static Geology geology;
    private static String geologyDefaults, environmentDefaults;
    private static GeologicalEnvironment environment;
    private static MaterialQuality quality;
    private static SecondaryRecovery recovery;
    private static MiningHazards hazards;
    private static String hazardDefaults;
    private static String recoveryDefaults;
    private static String qualityDefaults;
    private static String legacyDefaults, currentDefaults;
    private static final String SALVAGING = "rpg_core:salvaging";
    private static final String MINING = "rpg_core:mining", ENDURANCE = "rpg_core:endurance", MINE = "rpg_core:mine_ore";

    public static void main(String[] args) throws Exception {
        Path defaultRules = Path.of(args[0]);
        try (var reader = Files.newBufferedReader(defaultRules)) { rules = Rules.parse(reader); }
        legacyDefaults = Files.readString(defaultRules.resolveSibling("rpg_core_phase2_1.rules"));
        currentDefaults = Files.readString(defaultRules);
        try (var reader = Files.newBufferedReader(defaultRules.resolveSibling("rpg_mining_proficiency.rules"))) {
            proficiency = MiningProficiency.parse(reader);
        }
        try (var reader = Files.newBufferedReader(defaultRules.resolveSibling("rpg_mining_techniques.rules"))) {
            techniques = MiningTechniques.parse(reader);
        }
        geologyDefaults = Files.readString(defaultRules.resolveSibling("rpg_geology.rules"));
        geology = Geology.parse(new StringReader(geologyDefaults));
        environmentDefaults = Files.readString(defaultRules.resolveSibling("rpg_geology_environment.rules"));
        environment = GeologicalEnvironment.parse(new StringReader(environmentDefaults));
        qualityDefaults = Files.readString(defaultRules.resolveSibling("rpg_material_quality.rules"));
        quality = MaterialQuality.parse(new StringReader(qualityDefaults));
        recoveryDefaults = Files.readString(defaultRules.resolveSibling("rpg_secondary_recovery.rules"));
        recovery = SecondaryRecovery.parse(new StringReader(recoveryDefaults));
        hazardDefaults = Files.readString(defaultRules.resolveSibling("rpg_mining_hazards.rules"));
        hazards = MiningHazards.parse(new StringReader(hazardDefaults));
        test("default rules + curve boundaries", CoreTests::curve);
        test("magic composition is deterministic, bounded and skill-gated", CoreTests::magicComposition);
        test("arcane knowledge advances staged discoveries monotonically", CoreTests::magicKnowledge);\n        test("arcane journal persists actor-scoped staged discoveries", CoreTests::arcaneJournalPersistence);
        test("player/NPC parity and linked awards", CoreTests::parity);
        test("unknown action is atomic", CoreTests::invalidAction);
        test("read-only queries do not create data", CoreTests::readOnly);
        test("mastery caps and independent actors", CoreTests::cap);
        test("save/reload, dirty tracking and world isolation", CoreTests::save);
        test("deterministic ledger and unknown track retention", CoreTests::retention);
        test("malformed and unsupported saved data", CoreTests::corruption);
        test("invalid rules rejected", CoreTests::invalidRules);
        test("rebalanced curves preserve stored XP", CoreTests::rebalance);
        test("harvest receipt eligibility", CoreTests::harvestEligibility);
        test("harvest deduplication and confirmed removal", CoreTests::harvestDedup);
        test("receipt actor parity and independent batches", CoreTests::harvestParity);
        test("stone and ore progression with receipt deduplication", CoreTests::stoneTraining);
        test("skill snapshot includes visible tracks and isolates actors", CoreTests::skillSnapshot);
        test("skill snapshot boundaries, mastery and rebalanced XP", CoreTests::snapshotBoundaries);
        test("skill snapshot rejects invalid data", CoreTests::invalidSnapshot);
        test("legacy default rules upgrade preserves XP and backup", CoreTests::legacyUpgrade);
        test("magic rules migration adds missing tracks once and backs up", CoreTests::magicUpgrade);
        test("rules upgrade respects custom and disabled stone actions", CoreTests::customUpgrade);
        test("retired construction remains in ledger but not skill menu", CoreTests::retireConstruction);
        test("construction retirement respects custom dependent rules", CoreTests::customConstruction);
        test("award notice reflects committed XP and level transitions", CoreTests::awardNotice);
        test("HUD coalesces gains and expires timed notifications", CoreTests::awardFeed);
        test("HUD combines unrelated tracks in one card and rejects invalid awards", CoreTests::awardFeedBounds);
        test("expanded mining categories and legitimate drop handling", CoreTests::miningCategories);
        test("expanded mining validated receipt awards and parity", CoreTests::expandedMiningAwards);
        test("expanded mining upgrades preserve old progression and custom actions", CoreTests::expandedMiningUpgrade);
        test("structure mining tags cover complete material families and exclude non-targets",
                () -> structureMiningTags(defaultRules.getParent()));
        test("Mining and Salvaging preserve row positions in one HUD card", CoreTests::salvagingHud);
        test("Salvaging-first HUD appends new Mining rows and resets order on expiry", CoreTests::salvagingFirstHud);
        test("Unified HUD retains level-up timing while adding new skills", CoreTests::unifiedHudLevelUp);
        test("Salvaging upgrade preserves ledger, existing rules and automatic reload", CoreTests::salvagingUpgrade);
        test("Salvaging upgrade respects custom and disabled tracks/actions", CoreTests::customSalvaging);
        test("default pickaxe familiarity and bounded soft penalties", CoreTests::proficiencyDefaults);
        test("monotonic speed improvement and full mastery", CoreTests::proficiencyCurve);
        test("player/NPC proficiency parity and read-only queries", CoreTests::proficiencyParity);
        test("proficiency configurable, disabled and custom skill cap", CoreTests::proficiencyCustom);
        test("invalid proficiency settings and duplicate tools rejected", CoreTests::proficiencyInvalid);
        test("immutable read-only prediction profile agrees with authoritative policy", CoreTests::proficiencyProfile);
        test("proficiency readout predicts next improvement across capped plateaus", CoreTests::proficiencyNext);
        test("next improvement is exact across levels and custom rounded penalties", CoreTests::proficiencyNextExact);
        test("readout profiles advance after real XP awards and have stable order", CoreTests::proficiencyReadout);
        test("default wear rates, mastery, and actor-independent policy", CoreTests::miningWearRates);
        test("wear independently configurable and legacy rules retain default", CoreTests::miningWearPolicy);
        test("deterministic wear accumulation, restoration and independent tools", CoreTests::miningWearAccumulation);
        test("wear accumulation bounds and malformed profile rejection", CoreTests::miningWearInvalid);
        test("wear decreases across committed XP level changes", CoreTests::miningWearProgression);
        test("wear receipts require confirmed removal, original actor and exact tool", CoreTests::miningWearReceipts);
        test("hidden familiarity improves continuously with practice and bounded effects", CoreTests::techniqueEffects);
        test("natural extraction trains silently; salvage and Normal unchanged", CoreTests::techniqueAwards);
        test("linked action transaction rejects invalid supplemental action", CoreTests::techniqueAtomic);
        test("technique selections and XP survive separate actor/world reload", CoreTests::techniquePersistence);
        test("techniques upgrade old rules without replacing custom values", CoreTests::techniqueMigration);
        test("confirmed receipt captures technique and rejects duplicate/invalid breaks", CoreTests::techniqueReceipt);
        test("invalid technique data and intentionally disabled modes", CoreTests::techniqueInvalid);
        test("hidden practice never appears in snapshots or award notifications", CoreTests::hiddenPracticePresentation);
        test("old technique selections and Selective practice carry forward", CoreTests::legacyTechniquePractice);
        test("geology covers ore, rich ore and crystal families", () -> geologyCoverage(defaultRules.getParent()));
        test("deposit identity, variants, order independence and deterministic reload", CoreTests::geologyDeterminism);
        test("geology isolates seeds, dimensions, material families and spatial pockets", CoreTests::geologyIsolation);
        test("composition remains bounded and secondary presence is deposit-specific", CoreTests::geologyComposition);
        test("configurable depth influence, regional pockets and pure reads", CoreTests::geologyDepth);
        test("geology excludes salvage, unmapped and provenance-excluded blocks", CoreTests::geologyEligibility);
        test("malformed geology definitions fail without partial acceptance", CoreTests::geologyInvalid);
        test("deposit profiles are immutable, bounded and support extreme coordinates", CoreTests::geologyBounds);
        test("environment overlay is optional and preserves original base profiles", CoreTests::environmentDisabled);
        test("canonical host selection and biome influence", CoreTests::environmentHost);
        test("deep compression and material-specific purity response", CoreTests::environmentPressure);
        test("thermal enrichment and corruption transform only available host material", CoreTests::environmentComposition);
        test("environment profiles are deterministic across pocket variants and reload", CoreTests::environmentDeterminism);
        test("seeded spatial fields have coherent variation and ley corridors", CoreTests::environmentSpatial);
        test("environment rules reject malformed, duplicate and unresolved directives", CoreTests::environmentInvalid);
        test("environment bounds, immutable samples and unknown terrain fallback", CoreTests::environmentBounds);
        test("material quality exact extraction retention and tool penalties", CoreTests::qualityRetention);
        test("material quality increases with mastery and practice and never exceeds purity", CoreTests::qualityMonotonic);
        test("quality bands and grade boundaries", CoreTests::qualityBands);
        test("mapped primary materials and validated quality receipts", CoreTests::qualityEligibility);
        test("hidden practice and material quality player/NPC parity", CoreTests::qualityParity);
        test("material quality configuration validation and disable switch", CoreTests::qualityRules);
        test("material quality deterministic across repeated geology queries", CoreTests::qualityDeterminism);
        test("canonical generator sample cache is bounded and isolated", CoreTests::qualityCache);
        test("secondary recovery bounded by composition and style", CoreTests::secondaryRecovery);
        test("secondary recovery skill, familiarity, stability and hidden practice", CoreTests::secondaryProgression);
        test("secondary recovery eligible categories and invalid configuration", CoreTests::secondaryEligibility);
        test("secondary recovery carries conserve mass and reject duplicate positions", CoreTests::secondaryReceipts);
        test("field records save, reload, actor/dimension isolation and malformed data", CoreTests::fieldPersistence);
        test("prospecting reveals bounded progressively detailed observations", CoreTests::prospectingReports);
        test("prospecting journal records only novel or improved surveys", CoreTests::prospectingJournal);
        test("prospecting migration preserves existing rules and linked XP", CoreTests::prospectingUpgrade);
        test("initial mineral catalog and lens assets", () -> fieldAssets(defaultRules.getParent()));
        test("hazards warn only above thresholds and cap exposure", CoreTests::hazardThresholds);
        test("hazards are deterministic, mastery and Precise mitigate", CoreTests::hazardMitigation);
        test("disabled and invalid hazard rules", CoreTests::hazardRules);
        test("catalog roster, registration IDs and asset coverage", () -> catalogCoverage(defaultRules.getParent()));
        test("catalog additive geology and item mappings preserve original profiles", () -> catalogMigration(defaultRules.getParent()));
        test("catalog migration preserves custom and deliberately disabled mappings", () -> catalogCustom(defaultRules.getParent()));
        test("catalog every ore has bounded deterministic geology and quality", () -> catalogGeology(defaultRules.getParent()));
        test("environmental material traits distinguish alteration and retain bands", CoreTests::materialTraits);
        test("material trait validation and deterministic immutable records", CoreTests::materialTraitValidation);
        test("all 62 materials have identity stats with role tradeoffs", CoreTests::materialIdentity);
        forestryDefaults = Files.readString(defaultRules.resolveSibling("rpg_forestry.rules"));
        forestry = Forestry.parse(new StringReader(forestryDefaults));
        try (var reader = Files.newBufferedReader(defaultRules.resolveSibling("rpg_woodcutting_proficiency.rules"))) {
            axes = MiningProficiency.parse(reader, Forestry.TRACK);
        }
        test("forestry catalog covers ten species and 40 natural timber variants", CoreTests::forestryCatalog);
        test("forestry rules reject malformed or excessive resource rates", CoreTests::forestryInvalid);
        test("forestry species mask preserves explicitly disabled species", CoreTests::forestryMask);
        test("axe familiarity is scoped to Woodcutting and has no hard gate", CoreTests::axeFamiliarity);
        test("axe speed/wear progress monotonically with custom caps", CoreTests::axeProgress);
        test("timber quality is site-specific, stable, bounded and species-aware", CoreTests::timberSite);
        test("timber grading improves with mastery and reduces tool damage to material", CoreTests::timberGrade);
        test("bark and resin are deterministic, bounded and only from unstripped wood", CoreTests::timberRecovery);
        test("renewable harvest receipts reject invalid cases and allow new growth", CoreTests::forestryReceipts);
        test("growth batches recognize actual multi-log regrowth but never single placement", () -> {
            equal(false, Forestry.growthBatch(false, 10));
            equal(false, Forestry.growthBatch(true, 0));
            equal(false, Forestry.growthBatch(true, 1));
            equal(true, Forestry.growthBatch(true, 2));
            equal(true, Forestry.growthBatch(true, 32));
        });
        test("forestry XP, axe familiarity and timber quality use shared UUID rules", CoreTests::forestryParity);
        test("byproduct recovery conserves fractional units and isolates actors", CoreTests::forestryCarry);
        test("forestry carry survives reload, saves deterministically and isolates worlds", CoreTests::forestrySave);
        test("malformed forestry carry data is rejected rather than reset", CoreTests::forestryCorruption);
        test("forestry artwork, item models and starter recipes", () -> forestryAssets(defaultRules.getParent()));
        test("magical forestry catalog extends stable masks and material property search", CoreTests::magicCatalog);
        test("magical forestry migration preserves customized and disabled world rules", CoreTests::magicMigration);
        test("species-specific resin is conserved without converting vanilla carry or crossing species", CoreTests::magicResin);
        test("magic tree resources include renewable growth, world generation, assets and recipes", () -> magicAssets(defaultRules.getParent()));
        String woodRules=Files.readString(defaultRules.resolveSibling("rpg_woodworking.rules"));
        var workshop=Woodworking.Settings.parse(new StringReader(woodRules));
        test("woodworking catalog recognizes every native and magical timber and component", CoreTests::woodCatalog);
        test("workshop rules reject incomplete, duplicate or excessive balance definitions", () -> woodInvalid(woodRules));
        test("all woodworking operations conserve wood mass and preserve species", () -> woodConservation(workshop));
        test("workshop rejects missing/wrong materials, kits, strings and insufficient durability", () -> woodReject(workshop));
        test("woodworking quality and magic traits survive multi-stage processing", () -> woodInheritance(workshop));
        test("foreign or absent material data cannot fabricate a quality or convert traits", () -> woodUngraded(workshop));
        test("workmanship of an intermediate is never raised by later crafting", () -> woodWorkmanship(workshop));
        test("all kits are usable at level one with mastery-driven precision and wear", () -> woodMastery(workshop));
        test("finished bows have meaningful bounded species and quality-dependent durability", () -> woodBow(workshop));
        test("output capacity checks reject every incompatible or overflowing stack", CoreTests::woodCapacity);
        test("woodworking player and NPC skill parity, linked awards, and old rule migration", () -> woodUpgrade(workshop));
        test("workshop resource coverage includes every component, bow draw state, kit and bench", () -> woodAssets(defaultRules.getParent()));
        String smithRules=Files.readString(defaultRules.resolveSibling("rpg_smithing.rules"));
        var smith=Smithing.Settings.parse(new StringReader(smithRules));
        test("smithing covers 35 metals, 16 alloys, 700 products and material properties", CoreTests::smithCatalog);
        test("smithing rejects invalid balance and invalid heat", ()->smithInvalid(smithRules));
        test("all raw metals refine with matching grade; ancient debris maps to scrap", ()->smithRefine(smith));
        test("forge smelts every catalog and vanilla metal ore block with fixed yields", ()->smithOreBlocks(smith));
        test("smelting accepts any raw stock slot without consuming unrelated materials", ()->smithSmeltSlots(smith));
        test("smelting batches are bounded by available metal and suitable fuel", ()->smithSmeltBatches(smith));
        test("smelting preserves grade and awards practice for each actual ingot", ()->smithSmeltPractice(smith));
        test("all sixteen alloys consume exact configured ratios", ()->smithAlloys(smith));
        test("alloy grade and traits use consumed mass and never fabricate provenance", ()->smithBlend(smith));
        test("batch heating and cooling conserve metal and never award or raise quality", ()->smithHeat(smith));
        test("heat is bounded, deterministic, and expires across elapsed world ticks", ()->smithCooling(smith));
        test("every shaping operation validates mass, temperature and hammer durability", ()->smithShape(smith));
        test("separately heated billets forge every shape across all metals", ()->smithSplitBillets(smith));
        test("split billet validation and exact surplus costs", ()->smithSplitReject(smith));
        test("split ingots and billets can be heated together", ()->smithSplitHeating(smith));
        test("split stock cannot create known grade from ungraded inputs", ()->smithSplitUnknown(smith));
        test("all 175 tools assemble with material and actual haft-dependent attributes", ()->smithAssemble(smith));
        test("novice smiths can craft and mastery improves workmanship", ()->smithMastery(smith));
        test("repair consumes matching ingot and restores only actual damage", ()->smithRepair(smith));
        test("forged pickaxes and axes inherit configured proficiency", CoreTests::smithProficiency);
        test("smithing migration retains original curves, rates, disabled tracks and backups", CoreTests::smithUpgrade);
        test("smithing model and station resource coverage", ()->smithAssets(defaultRules.getParent()));
        test("progressive smithing starts portable unstackable stock and cannot award on setup", ()->workpieceStart(smith));
        test("progressive smithing requires all geometry before awarding or consuming a finished workpiece", ()->workpieceFinish(smith));
        test("hammer impacts consume heat and wear, enforce recovery, and reject completed geometry", ()->workpieceImpact(smith));
        test("light taps and turning stock avoid defects; heavy overshoot creates irreversible strain", ()->workpiecePrecision(smith));
        test("dressing removes surface flaws but cannot erase permanent strain or raise provenance", ()->workpieceDress(smith));
        test("workpiece reheating consumes fuel and preserves shape, quality and prior defects", ()->workpieceReheat(smith));
        test("all 245 metal/shape combinations can be planned and completed by NPCs using the same operations", ()->workpieceAll(smith));
        test("player and NPC UUIDs receive identical completed awards, with no intermediate awards", ()->workpieceParity(smith));
        test("progressive smithing accepts legacy rules and validates new tuning directives", ()->workpieceLegacy(smithRules));
        test("workpiece state rejects invalid geometry, hit history and unsupported goals", CoreTests::workpieceMalformed);
        test("NPC order planner completes every modular tool from ingots through heat, shaping and assembly", ()->smithOrderComplete(smith));
        test("order planner reports missing supplies, incompatible stock and recovery without mutation", ()->smithOrderBlocked(smith));
        test("all 245 metal and mold combinations cast, cool, and demold with exact conservation", ()->advancedCasting(smith));
        test("casting rejects insufficient heat, wrong molds, exhausted molds and premature demolding", ()->advancedCastReject(smith));
        test("accelerated cooling returns bucket, reduces workmanship, and never awards XP twice", ()->advancedCastCool(smith));
        test("hardenable stock follows one-way water and oil quench then warm and temper", ()->advancedTreat(smith));
        test("annealing and quenching change actual tool statistics without changing grade", ()->advancedToolStats(smith));
        test("all 175 protective items consume matching parts and use material-dependent real stats", ()->advancedArmor(smith));
        test("armor accepts only matching metal fittings, correct lining, cool stock and usable hammer", ()->advancedArmorReject(smith));
        test("protection repairs preserve original identity and restore only damage", ()->advancedRepair(smith));
        test("NPC casting and treatment decisions use exact shared plans and missing supply status", ()->advancedOrders(smith));
        test("advanced metallurgy migration keeps existing config, custom awards and disabled tracks", ()->advancedMigration(smithRules));
        test("both wearable armor layers, shield blocking models, molds and station assets exist", ()->advancedAssets(defaultRules.getParent()));
        String prospectingDefaults = Files.readString(defaultRules.resolveSibling("rpg_prospecting.rules"));
        var search = ProspectingSearch.Settings.parse(new StringReader(prospectingDefaults));
        test("rock survey settings scale range and precision", () -> rockSurveySettings(search, prospectingDefaults));
        test("rock survey uses exact bounded sphere, excludes sample itself", () -> rockSurveySphere(search));
        test("rock survey detects live mapped vanilla and custom deposit families", () -> rockSurveyMapping(defaultRules.getParent()));
        test("rock survey reveals closest direction and containing distance bands", () -> rockSurveyDirections(search));
        test("rock survey direction sectors improve with mastery", () -> rockSurveyCompass(search));
        test("field readout exposes only trace percentages and unlocked coarse directions", () -> rockSurveyReadout(search));
        test("field readout preserves visible empty and incomplete samples, focus and trace limits", () -> rockSurveyReadoutLimits(search));
        test("exposed survey readout reports estimated composition without geological diagnostics", CoreTests::prospectingCompositionReadout);
        test("novice rock reports reveal no bearing or elevation, including focused surveys", () -> rockSurveyNoviceNoDirection(search));
        test("novice prospectors locate a real deposit by comparing multiple samples", () -> rockSurveyNoviceTriangulation(search));
        test("rock survey range and precision improve without fake detections", () -> rockSurveyRanks(search));
        test("trace estimates strengthen nearer, denser and richer sources", () -> rockSurveyTrace(search));
        test("rock survey recomputes when real deposits are depleted or replaced", () -> rockSurveyLive(search));
        test("rock surveys report incomplete loaded coverage honestly", () -> rockSurveyCoverage(search));
        test("rock survey sorts nearby minerals, caps detail and identifies other signals", () -> rockSurveyOrdering(search));
        test("focused rock survey reveals target independently of detail cap", () -> rockSurveyFocus(search));
        test("field sample cells and tier journal isolate actors and dimensions", CoreTests::rockSurveyJournal);
        test("field journal upgrades old saves, preserves claims, carries and exposed surveys", CoreTests::rockSurveyPersistence);
        test("field journal rejects malformed or duplicate field records", CoreTests::rockSurveyCorruption);
        test("field observation linked XP parity and repeat prevention", CoreTests::rockSurveyXp);
        test("field survey scan budget isolated by actor and server session", () -> rockSurveyGate(search));
        test("host rock tag covers natural variants and excludes manufactured stone", () -> rockSurveyHostTag(defaultRules.getParent()));
        String combatDefaults=Files.readString(defaultRules.resolveSibling("rpg_combat.rules"));
        var combat=Combat.Settings.parse(new StringReader(combatDefaults));
        test("all six combat disciplines have valid linked action definitions", CoreTests::combatDefinitions);
        test("combat classifies actual melee, arrows and thrown polearms without held-item switching", CoreTests::combatClassification);
        test("combat damage curve is bounded, monotonic and respects custom maximum", ()->combatCurves(combat));
        test("armor and shield proficiency reduce actual damage and wear without invulnerability", ()->combatDefense(combat));
        test("combat scaled awards are shared by player and NPC UUIDs, isolated and read-only", ()->combatParity(combat));
        test("scaled awards preserve atomic validation, caps, zero and original full awards", CoreTests::scaledAwards);
        test("combat only rewards completed meaningful damage and bounds overkill", ()->combatDamage(combat));
        test("combat rewards armor mitigation, rejects misses and does not double reward shields", ()->combatProtection(combat));
        test("hostile combat, engaged opponents, PvP policy and passive anti-farming", ()->combatOpponent(combat));
        test("shield receipts confirm final damage once, deduplicate, cap and isolate actors", ()->combatBlocks(combat));
        test("combat config rejects malformed and out-of-range settings", ()->combatConfig(combatDefaults,combat));
        test("combat profile respects disabled action, custom rules and removed tracks", ()->combatDisabled(combat));
        test("combat migration preserves custom legacy XP and intentional removals", CoreTests::combatMigration);
        test("combat data tags cover existing weapons and extensible actor/damage types", ()->combatTags(defaultRules.getParent()));
        test("combat advancement survives reload and remains independent by actor/discipline", ()->combatSave(combat));
        var farm=Farming.Settings.parse(Files.newBufferedReader(defaultRules.resolveSibling("rpg_farming.rules")));
        test("farming includes all 40 unique crop identities and ingredient mappings", CoreTests::farmCatalog);
        test("farming maturity handles age, ripe berries, cave vines and placed provenance", CoreTests::farmMaturity);
        test("cultivation setting bounds and strict world configuration", ()->farmSettings(farm,defaultRules));
        test("farming soil depletes, compost restores and rotation rewards legumes", ()->farmSoil(farm));
        test("farm yield quality responds to moisture, skill, seed and fertility", ()->farmQuality(farm));
        test("seed selection inherits vigor and bounded generation", ()->farmGenes(farm));
        test("growth filter is deterministic and improves with healthier soil", ()->farmGrowth(farm));
        test("confirmed crop harvest gate rejects placed, unripe, unproductive and unconfirmed harvest", CoreTests::farmGate);
        test("farm fractional bonus conserves produce and isolates actor and crop", ()->farmCarry(farm));
        test("soil, seed, exclusions and carry persist independently across dimensions", ()->farmSave(farm));
        test("farming malformed records fail closed", CoreTests::farmCorruption);
        test("NPC plot advisor uses real resources, maturity, soil and existing crops", ()->farmPlan(farm));
        test("farming player and NPC progression use identical action and disabled rules", ()->farmXp(farm));
        test("farm crop resource graph includes seed, produce, stages, wild loot and ingredient tags", ()->farmAssets(defaultRules.getParent()));
        var kitchen=Cooking.Settings.parse(Files.newBufferedReader(defaultRules.resolveSibling("rpg_cooking.rules")));
        test("cooking catalog has 72 unique recipes, outputs, valid ingredient chains and all culinary crops", CoreTests::cookingCatalog);
        test("every kitchen recipe is executable with its actual ingredient counts and fuel", ()->cookingAll(kitchen));
        test("cooking allocation splits stacks and ignores unrelated leftovers", ()->cookingSplit(kitchen));
        test("overlapping alternatives use a capacitated match without consuming a unit twice", ()->cookingOverlap(kitchen));
        test("cooking rejects missing ingredients, wrong fuel, low fuel and disabled progress", ()->cookingReject(kitchen));
        test("cooking fuel work is deterministic and cold preparation consumes no heat", CoreTests::cookingFuel);
        test("ingredient and cooking proficiency increase quality and usable nourishment", ()->cookingQuality(kitchen));
        test("wood and food quality are separate; ungraded ingredients use configured baseline", ()->cookingUngraded(kitchen));
        test("prepared ingredients propagate their actual batch quality into downstream meals", ()->cookingChain(kitchen));
        test("all buckets, bottles and edible bowl returns conserve actual containers", CoreTests::cookingReturns);
        test("output compatibility and capacity block a transaction before consumption", CoreTests::cookingFit);
        test("strict cooking configuration and bounded products", ()->cookingSettings(kitchen,defaultRules));
        test("same cooking methods award player and NPC progression and preserve it on reload", ()->cookingXp(kitchen));
        test("cooking rule migration preserves custom rates/XP and intentional removal", CoreTests::cookingMigration);
        test("cooking disabled actions and absent tracks prevent work", ()->cookingDisabled(kitchen));
        test("cooking asset graph includes all custom products, station, role tags and model references", ()->cookingAssets(defaultRules.getParent()));
        test("enchanted meals cover all six magical crop identities and six distinct pairings", CoreTests::cuisineCatalog);
        test("culinary infusion lengths are deterministic, bounded and quality-scaled", CoreTests::magicDuration);
        test("novice and master can cook genuine enchanted meals, with different potency duration", ()->magicQuality(kitchen));
        test("dual infused food costs both exact crops and trades off duration", ()->magicPair(kitchen));
        test("magical tea costs and returns actual containers", ()->magicContainers(kitchen));
        test("enchanted recipes reject missing or ungraded reagents, vanilla outputs and invalid identity", CoreTests::magicInvalid);
        test("wards only reduce matching non-bypassing damage without stacking", CoreTests::magicWards);
        test("normal meals never acquire infusion from an unused magical crop", ()->magicOrdinary(kitchen));
        test("unchanged recipe identity and saved batch quality reconstruct exactly the same effects", ()->magicSavedBatch(kitchen));
        test("player and NPC enchanted recipe planning and effects are equal at equal practice", ()->magicParity(kitchen));
        test("enchanted tag, translated effects, HUD sprites and arcane damage tag exist", ()->cuisineAssets(defaultRules.getParent()));
        var herbal=Herbalism.Settings.parse(Files.newBufferedReader(defaultRules.resolveSibling("rpg_herbalism.rules")));
        test("herbal catalog includes all 17 herbal crops, 13 wild identities and six magical resins", CoreTests::herbalCatalog);
        test("every herbal preparation is executable with its exact ingredients", ()->herbalRecipes(herbal));
        test("herbal preparation accepts split stacks, rejects missing resources and leaves extras", ()->herbalAllocation(herbal));
        test("herbal extract and remedy container conservation", ()->herbalContainers(herbal));
        test("herbal quality reflects actual raw harvest grade and equal actor mastery", ()->herbalQuality(herbal));
        test("herbal powder grade propagates into extracts and field remedies", ()->herbalChain(herbal));
        test("wild herb quality is stable per position, bounded and improves continuously", ()->herbalWild(herbal));
        test("wild herbs award only on confirmed producing removal with valid actor", CoreTests::herbalHarvest);
        test("herbal remedies apply only to their condition, with bounded quality-based healing", CoreTests::herbalRemedies);
        test("herbal bad definitions, batches and inputs fail closed", CoreTests::herbalInvalid);
        test("herbalism's world-local rule settings reject malformed data", ()->herbalSettings(herbal,defaultRules));
        test("herbalism actions use equal player and NPC XP, keep Farming separate and reload correctly", ()->herbalParity(herbal));
        test("herbalism disabled and missing actions fail closed", ()->herbalDisabled(herbal));
        test("herbalism migration preserves old progression and intentional removal", CoreTests::herbalMigration);
        test("herbal asset graph includes all reagent models, table, guide, remedy art and tags", ()->herbalAssets(defaultRules.getParent()));
        var alchemy=Alchemy.Settings.parse(Files.newBufferedReader(defaultRules.resolveSibling("rpg_alchemy.rules")));
        test("alchemy catalog has 39 unique real recipes, all 23 sources and all effect kinds", CoreTests::alchemyCatalog);
        test("all alchemy operations execute with their actual costs at novice skill", ()->alchemyAll(alchemy));
        test("missing exact extract, catalyst or gunpowder always blocks a recipe", ()->alchemyMissing(alchemy));
        test("alchemy allocation leaves unused stacks and combines differently graded units", ()->alchemyAllocation(alchemy));
        test("alchemy consumes extract bottles correctly, recovers second infusion bottle and preserves splash bottle identity", CoreTests::alchemyContainers);
        test("alchemy quality improves with actual herbal and mineral grade and mastery", ()->alchemyQuality(alchemy));
        test("all potion durations and permitted amplifiers are bounded, deterministic and monotonic", CoreTests::alchemyEffects);
        test("instant and binary status effects have correct bounds and wards use existing actual strength formula", CoreTests::alchemyEffectKinds);
        test("splash conversion preserves exact source grade and effects even for a novice converter", ()->alchemySplash(alchemy));
        test("two-crop infusions require two distinct extract identities and mineral catalysts", ()->alchemyInfusions(alchemy));
        test("alchemy source metadata propagates herbal quality from raw herb to powder, extract and potion", ()->alchemyChain(alchemy,herbal));
        test("alchemy invalid profiles, recipes and batch grades fail closed", CoreTests::alchemyInvalid);
        test("strict alchemy settings parse and reject malformed values", ()->alchemySettings(alchemy,defaultRules));
        test("alchemy player and NPC share recipe work, actual action awards and saved independent progression", ()->alchemyParity(alchemy));
        test("alchemy disabled or removed actions fail closed", ()->alchemyDisabled(alchemy));
        test("alchemy migration preserves custom XP, curves, opt-in and deliberate disabled actions", CoreTests::alchemyMigration);
        test("alchemy original asset graph, source catalyst tags, station and all potion variants", ()->alchemyAssets(defaultRules.getParent()));
        test("NPC job specs validate all shipped recipe and woodworking identities", CoreTests::npcJobCatalog);
        test("NPC job specs fail closed for invalid or unsupported requests", CoreTests::npcInvalidJob);
        test("NPC task priorities enforce pause, defense, recovery and actual cargo", CoreTests::npcPriorities);
        test("NPC standing orders rotate deterministically on quota or stalled work", CoreTests::npcRotation);
        test("NPC target selection excludes unready, unloaded, reserved and out-of-area candidates", CoreTests::npcTargets);
        test("NPC target ranking is stable and bounded", CoreTests::npcTargetOrder);
        test("NPC work allocator conserves split actual inventory stacks", CoreTests::npcSplit);
        test("NPC work allocator resolves overlapping alternative ingredients", CoreTests::npcAlternatives);
        test("NPC work allocator rejects missing, duplicate and over-capacity sources", CoreTests::npcReject);
        test("NPC work allocator favors whole large stacks without erasing their source", CoreTests::npcLargeStack);
        test("NPC exact work inventory can be prepared for all cooking, herbal and alchemy operations", CoreTests::npcRecipes);
        test("NPC harvesting work scales with actual tool speed, hardness and shared skill", CoreTests::npcHarvest);
        test("NPC work area and scheduler bounds remain small for large populations", CoreTests::npcBounds);
        test("NPC smithing commissions use actual existing metal and form planner", CoreTests::npcSmith);
        System.out.println("PASS: " + passed + "/300 RPG Core tests");
    }

    private static void materialIdentity() {
        equal(62,MaterialProperties.BY_MATERIAL.size());
        for (var ore:MaterialCatalog.ORES) {
            equal(true,MaterialProperties.forItem("rpg_core:"+ore.raw()).isPresent());
            for (var block:ore.blocks())
                equal(MaterialProperties.forItem("rpg_core:"+ore.raw()), MaterialProperties.forItem("rpg_core:"+block));
            if (ore.metal()) equal(MaterialProperties.forItem("rpg_core:"+ore.raw()),MaterialProperties.forItem("rpg_core:"+ore.id()+"_ingot"));
        }
        for(String id:MaterialCatalog.ITEMS) equal(true,MaterialProperties.forItem("rpg_core:"+id).isPresent());
        equal(true,MaterialProperties.forItem("rpg_core:veyral_ingot").orElseThrow().conduction()
                > MaterialProperties.forItem("rpg_core:hushmetal_ingot").orElseThrow().conduction());
        equal(true,MaterialProperties.forItem("rpg_core:hushmetal_ingot").orElseThrow().suppression()
                > MaterialProperties.forItem("rpg_core:veyral_ingot").orElseThrow().suppression());
        equal(Optional.empty(),MaterialProperties.forItem("minecraft:stick"));
    }
    private static void catalogCoverage(Path resources) throws Exception {
        equal(62, MaterialCatalog.TOTAL_MATERIALS);
        equal(34, MaterialCatalog.ORES.size());
        equal(84, MaterialCatalog.BLOCKS.size());
        equal(65, MaterialCatalog.ITEMS.size());
        equal(15, MaterialCatalog.TRACES.size());
        var ids = new HashSet<String>();
        var assets = resources.resolve("assets/rpg_core");
        var data = resources.resolve("data/rpg_core");
        for (var o : MaterialCatalog.ORES) {
            for (String block : o.blocks()) {
                equal(true, ids.add(block));
                equal(true, Files.exists(assets.resolve("textures/block/" + block + ".png")));
                equal(true, Files.exists(assets.resolve("blockstates/" + block + ".json")));
                equal(true, Files.exists(data.resolve("loot_table/blocks/" + block + ".json")));
                equal(true, Files.exists(assets.resolve("models/block/" + block + ".json")));
            }
            equal(true, Files.exists(data.resolve("worldgen/configured_feature/ore_" + o.id() + ".json")));
            equal(true, Files.exists(data.resolve("worldgen/placed_feature/ore_" + o.id() + ".json")));
            equal(true, Files.exists(data.resolve("neoforge/biome_modifier/ore_" + o.id() + ".json")));
            if (o.metal()) {
                equal(true, Files.exists(data.resolve("recipe/smelt_" + o.id() + ".json")));
                equal(true, Files.exists(data.resolve("recipe/blast_" + o.id() + ".json")));
                equal(true, Files.exists(data.resolve("worldgen/placed_feature/ore_" + o.id() + "_rich.json")));
            }
        }
        for (String item : MaterialCatalog.ITEMS) {
            equal(true, ids.add(item));
            equal(true, Files.exists(assets.resolve("textures/item/" + item + ".png")));
            equal(true, Files.exists(assets.resolve("models/item/" + item + ".json")));
        }
        for (String trace : MaterialCatalog.TRACES)
            equal(true, Files.exists(assets.resolve("textures/item/" + trace.substring(9) + "_trace.png")));
    }
    private static void catalogMigration(Path resources) throws Exception {
        var dir = Files.createTempDirectory("catalog-migration");
        try {
            Path geo=dir.resolve("geology.rules"), q=dir.resolve("material-quality.rules");
            Files.writeString(geo,geologyDefaults); Files.writeString(q,qualityDefaults);
            String ge=Files.readString(resources.resolve("rpg_catalog_geology.rules")), qe=Files.readString(resources.resolve("rpg_catalog_quality.rules"));
            equal(true, ContentRulesUpgrade.geology(geo,ge)); equal(true, ContentRulesUpgrade.quality(q,qe));
            equal(geologyDefaults,Files.readString(dir.resolve("geology.rules.pre-material-catalog.bak")));
            equal(qualityDefaults,Files.readString(dir.resolve("material-quality.rules.pre-material-catalog.bak")));
            equal(false, ContentRulesUpgrade.geology(geo,ge)); equal(false, ContentRulesUpgrade.quality(q,qe));
            var expanded=Geology.parse(Files.newBufferedReader(geo));var graded=MaterialQuality.parse(Files.newBufferedReader(q));
            equal(111,expanded.mappedBlocks().size()); equal(52,graded.mappedItems().size());
            equal(baseIron(),deposit(expanded,8675309L,OVERWORLD,-24,-32,7,IRON_ORE,MiningCategory.ORE));
        } finally { try(var paths=Files.list(dir)) { for(var path:paths.toList()) Files.deleteIfExists(path); }Files.delete(dir); }
    }
    private static void catalogCustom(Path resources) throws Exception {
        var dir=Files.createTempDirectory("catalog-custom");
        try {
            Path geo=dir.resolve("geology.rules"), q=dir.resolve("material-quality.rules");
            String custom=geologyDefaults+"\nmaterial rpg_core:tin 3000 3000 5000 5000 0 0\nblocks rpg_core:tin rpg_core:tin_ore\n";
            Files.writeString(geo,custom);
            Files.writeString(q,qualityDefaults.replace("enabled true","enabled false")+"\ndrops rpg_core:tin rpg_core:raw_tin\n");
            String ge=Files.readString(resources.resolve("rpg_catalog_geology.rules")), qe=Files.readString(resources.resolve("rpg_catalog_quality.rules"));
            ContentRulesUpgrade.geology(geo,ge); ContentRulesUpgrade.quality(q,qe);
            var g=Geology.parse(Files.newBufferedReader(geo)); var grade=MaterialQuality.parse(Files.newBufferedReader(q));
            equal(3000, deposit(g,42,OVERWORLD,1,5,1,"rpg_core:tin_ore",MiningCategory.ORE).purity());
            equal(false,g.mappedBlocks().contains("rpg_core:deepslate_tin_ore"));
            equal(true,g.mappedBlocks().contains("rpg_core:zinc_ore"));
            equal(false,grade.enabled()); equal(true,grade.recognizes("rpg_core:tin","rpg_core:raw_tin"));
            Files.writeString(geo,Files.readString(geo).replace("rpg_core:zinc_ore ",""));
            equal(false,ContentRulesUpgrade.geology(geo,ge));
            Files.writeString(geo,"version 1\n");
            equal(false,ContentRulesUpgrade.geology(geo,ge));
            equal("version 1\n",Files.readString(geo));
        } finally { try(var paths=Files.list(dir)) { for(var path:paths.toList()) Files.deleteIfExists(path); }Files.delete(dir); }
    }
    private static void catalogGeology(Path resources) throws Exception {
        var g=Geology.parse(new StringReader(geologyDefaults+"\n"+Files.readString(resources.resolve("rpg_catalog_geology.rules"))));
        var q=MaterialQuality.parse(new StringReader(qualityDefaults+"\n"+Files.readString(resources.resolve("rpg_catalog_quality.rules"))));
        var novice=rules.track(MINING).progress(0);
        for (var o:MaterialCatalog.ORES) {
            var p=deposit(g,100,OVERWORLD,5,-24,9,"rpg_core:"+o.stone(),MiningCategory.ORE);
            equal(o.primary(),p.key().material());
            for (String block:o.blocks()) {
                String id="rpg_core:"+block;
                equal(p,deposit(g,100,OVERWORLD,5,-24,9,id,MiningCategory.ORE));
                equal(Optional.empty(),g.resolve(100,OVERWORLD,5,-24,9,id,MiningCategory.ORE,true));
            }
            var assessed=environment.assess(g,100,p,STONE_SAMPLE);
            equal(true,assessed.deposit().purity()+assessed.deposit().secondary().values().stream().mapToInt(Integer::intValue).sum()<=10000);
            equal(true,q.recognizes(o.primary(),"rpg_core:"+o.raw()));
            equal(true,q.evaluate(assessed.deposit(),novice,MiningTechniques.Mode.PRECISE,10000,0).orElseThrow().value().quality()<=assessed.deposit().purity());
            equal(true,assessed.deposit().secondary().keySet().stream().allMatch(MaterialCatalog.TRACES::contains));
        }
    }
    private static GeologicalEnvironment.Assessment traitFixture(String material,int affinity,int heat,int pressure,int ley,boolean corruption) {
        return new GeologicalEnvironment.Assessment(new Geology.Profile(new Geology.DepositKey(OVERWORLD,material,0,0,0),0,0,0,6000,8000,affinity,Map.of()),
                new GeologicalEnvironment.Conditions("rpg_core:stone","minecraft:stone","minecraft:plains",heat,pressure,ley,corruption?9000:0,corruption));
    }
    private static void materialTraits() {
        var ley=MaterialTraits.assess(traitFixture("rpg_core:silver",7890,0,0,7000,false));
        equal(7000,ley.affinity()); equal(List.of(MaterialTraits.Trait.LEY_CHARGED),ley.traits());
        equal(List.of(MaterialTraits.Trait.CORRUPTED),MaterialTraits.assess(traitFixture("rpg_core:iron",2000,0,0,0,true)).traits());
        equal(List.of(MaterialTraits.Trait.HEAT_ENRICHED),MaterialTraits.assess(traitFixture("rpg_core:nickel",500,7000,0,0,false)).traits());
        equal(List.of(MaterialTraits.Trait.PRESSURE_HARDENED),MaterialTraits.assess(traitFixture("rpg_core:diamond",5000,0,7500,0,false)).traits());
        equal(List.of(MaterialTraits.Trait.RESONANT),MaterialTraits.assess(traitFixture("rpg_core:quartz",6600,0,0,0,false)).traits());
        equal(List.of(MaterialTraits.Trait.MANA_SATURATED),MaterialTraits.assess(traitFixture("rpg_core:amethyst",7600,0,0,0,false)).traits());
        equal(List.of(MaterialTraits.Trait.CORRUPTED),MaterialTraits.assess(traitFixture("rpg_core:corrupted_crystal",8500,0,0,0,false)).traits());
    }
    private static void materialTraitValidation() throws Exception {
        var a=traitFixture("rpg_core:copper",5234,0,0,7100,true);
        equal(MaterialTraits.assess(a),MaterialTraits.assess(a));
        equal(5000,MaterialTraits.assess(a).affinity());
        equal(List.of(MaterialTraits.Trait.LEY_CHARGED,MaterialTraits.Trait.CORRUPTED),MaterialTraits.assess(a).traits());
        expect(IllegalArgumentException.class, () -> new MaterialTraits(1234,0));
        expect(IllegalArgumentException.class, () -> new MaterialTraits(1000,64));
    }

    private static Geology.Profile traceDeposit(int stability) {
        return new Geology.Profile(baseIron().key(), 0, 0, 0, 6000, stability, 1000,
                Map.of("rpg_core:nickel", 600, "rpg_core:sulfur", 300, "rpg_core:mica", 200));
    }
    private static void secondaryRecovery() {
        var novice = rules.track(MINING).progress(0);
        var deposit = traceDeposit(10000);
        equal(Map.of("rpg_core:nickel", 150, "rpg_core:sulfur", 75, "rpg_core:mica", 50),
                recovery.recover(deposit, novice, MiningTechniques.Mode.RAPID, 10000, 0));
        equal(Map.of("rpg_core:nickel", 270, "rpg_core:sulfur", 135, "rpg_core:mica", 90),
                recovery.recover(deposit, novice, MiningTechniques.Mode.NORMAL, 10000, 0));
        equal(Map.of("rpg_core:nickel", 390, "rpg_core:sulfur", 195, "rpg_core:mica", 130),
                recovery.recover(deposit, novice, MiningTechniques.Mode.PRECISE, 10000, 0));
        var master = rules.track(MINING).progress(rules.track(MINING).capXp());
        var fullyRecovered = recovery.recover(deposit, master, MiningTechniques.Mode.PRECISE, 10000, 10000);
        equal(Map.of("rpg_core:nickel", 600, "rpg_core:sulfur", 300, "rpg_core:mica", 200), fullyRecovered);
        equal(Map.of(), recovery.recover(qualityDeposit(8000), novice, MiningTechniques.Mode.NORMAL, 10000, 0));
        equal(Map.of(), recovery.recover(deposit, null, MiningTechniques.Mode.NORMAL, 10000, 0));
    }
    private static void secondaryProgression() {
        var track = rules.track(MINING);
        for (var mode : MiningTechniques.Mode.values()) {
            int previous = 0;
            for (int lv = 1; lv <= 100; lv++) {
                var mining = track.progress(track.xpForLevel(lv));
                int mass = recovery.recover(traceDeposit(8000), mining, mode, 10000, 10000).get("rpg_core:nickel");
                equal(true, mass >= previous && mass <= 600);
                previous = mass;
                int unfamiliar = recovery.recover(traceDeposit(8000), mining, mode, 6000, 10000).get("rpg_core:nickel");
                equal(true, unfamiliar <= mass);
                int unstable = recovery.recover(traceDeposit(1000), mining, mode, 10000, 10000).get("rpg_core:nickel");
                equal(true, unstable <= mass);
            }
        }
        var novice = track.progress(0);
        equal(true, recovery.recover(traceDeposit(10000), novice, MiningTechniques.Mode.PRECISE, 10000, 10000)
                .get("rpg_core:nickel") > recovery.recover(traceDeposit(10000), novice, MiningTechniques.Mode.PRECISE, 10000, 0)
                .get("rpg_core:nickel"));
    }
    private static void secondaryEligibility() throws Exception {
        equal(true, SecondaryRecovery.eligible(true, true, MiningCategory.ORE));
        equal(true, SecondaryRecovery.eligible(true, true, MiningCategory.RICH_ORE));
        equal(false, SecondaryRecovery.eligible(true, true, MiningCategory.CRYSTAL));
        equal(false, SecondaryRecovery.eligible(true, true, MiningCategory.SALVAGE_MASONRY));
        equal(false, SecondaryRecovery.eligible(false, true, MiningCategory.ORE));
        equal(false, SecondaryRecovery.eligible(true, false, MiningCategory.ORE));
        expect(IOException.class, () -> SecondaryRecovery.parse(new StringReader(recoveryDefaults + "enabled false\n")));
        expect(IOException.class, () -> SecondaryRecovery.parse(new StringReader("version 1\nenabled true\n")));
        var disabled = SecondaryRecovery.parse(new StringReader(recoveryDefaults.replace("enabled true", "enabled false")));
        equal(Map.of(), disabled.recover(traceDeposit(10000), rules.track(MINING).progress(0),
                MiningTechniques.Mode.PRECISE, 10000, 10000));
    }
    private static void secondaryReceipts() throws Exception {
        var records = new MiningFieldRecords();
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        String dimension = "minecraft:overworld", mineral = "rpg_core:nickel";
        equal(Map.of(), records.claim(dimension, 1, a, Map.of(mineral, 200)));
        equal(Map.of(), records.claim(dimension, 1, b, Map.of(mineral, 1000)));
        equal(Map.of(mineral, 1), records.claim(dimension, 2, a, Map.of(mineral, 350)));
        equal(Map.of(), records.claim(dimension, 2, a, Map.of(mineral, 1000)));
        equal(Map.of(), records.claim(dimension, 3, b, Map.of(mineral, 450)));
        equal(Map.of(mineral, 1), records.claim(dimension, 4, b, Map.of(mineral, 50)));
        // Failed validation cannot consume the position.
        expect(IllegalArgumentException.class, () -> records.claim(dimension, 5, a, Map.of(mineral, -1)));
        equal(Map.of(mineral, 1), records.claim(dimension, 5, a, Map.of(mineral, 450)));
        long earned = 0, emitted = 0;
        for (int i = 10; i < 1000; i++) {
            int amount = i % 300 + 1; earned += amount;
            emitted += records.claim(dimension, i, a, Map.of("rpg_core:sulfur", amount)).getOrDefault("rpg_core:sulfur", 0);
        }
        equal(earned / SecondaryRecovery.TRACE_MASS, emitted);
    }
    private static void fieldPersistence() throws Exception {
        var directory = Files.createTempDirectory("rpg-field-test");
        try {
            var path = directory.resolve("field.dat");
            var records = MiningFieldRecords.load(path);
            UUID a = UUID.randomUUID(), b = UUID.randomUUID();
            String dim = "minecraft:overworld", mineral = "rpg_core:silver";
            var key = baseIron().key();
            records.claim(dim, 42, a, Map.of(mineral, 450));
            records.recordSurvey(a, key, 2);
            records.save(path);
            byte[] saved = Files.readAllBytes(path);
            records = MiningFieldRecords.load(path);
            records.save(path);
            equal(true, Arrays.equals(saved, Files.readAllBytes(path)));
            equal(Map.of(), records.claim(dim, 42, b, Map.of(mineral, 1000)));
            equal(Map.of(mineral, 1), records.claim("minecraft:the_nether", 42, a, Map.of(mineral, 50)));
            equal(2, records.surveyedTier(a, key));
            equal(0, records.surveyedTier(b, key));
            equal(false, records.recordSurvey(a, key, 2));
            Files.writeString(path, "version 1\nclaim minecraft:overworld 2\nclaim minecraft:overworld 2\n");
            expect(IOException.class, () -> MiningFieldRecords.load(path));
            Files.writeString(path, "version 1\ncarry " + a + " " + mineral + " 500\n");
            expect(IOException.class, () -> MiningFieldRecords.load(path));
        } finally { try (var files = Files.list(directory)) { for (var path : files.toList()) Files.deleteIfExists(path); } Files.delete(directory); }
    }
    private static void prospectingReports() {
        var assessment = environment.assess(geology, 8675309L, traceDeposit(5200), STONE_SAMPLE);
        var track = rules.track(Prospecting.TRACK);
        equal(1, Prospecting.tier(track.progress(0)));
        equal(4, Prospecting.tier(track.progress(track.capXp())));
        int prior = 10001;
        for (int tier = 1; tier <= 4; tier++) {
            var report = Prospecting.survey(assessment, tier);
            equal(true, report.purity().lower() <= assessment.deposit().purity()
                    && report.purity().upper() >= assessment.deposit().purity());
            int width = report.purity().upper() - report.purity().lower();
            equal(true, width <= prior); prior = width;
            equal(assessment.deposit().secondary().keySet(), report.secondaries().keySet());
            report.secondaries().forEach((id, estimate) -> {
                var amount = estimate.orElseThrow();
                int actual = assessment.deposit().secondary().get(id);
                equal(true, amount.lower() <= actual && amount.upper() >= actual);
            });
            equal(tier >= 3, report.environment().containsKey("Ley strength"));
        }
    }
    private static void prospectingJournal() {
        var records = new MiningFieldRecords();
        var a = UUID.randomUUID(); var b = UUID.randomUUID(); var key = baseIron().key();
        equal(true, records.recordSurvey(a, key, 1));
        equal(false, records.recordSurvey(a, key, 1));
        equal(true, records.recordSurvey(a, key, 2));
        equal(false, records.recordSurvey(a, key, 1));
        equal(true, records.recordSurvey(b, key, 1));
        equal(true, records.recordSurvey(a, new Geology.DepositKey("minecraft:the_nether", key.material(),
                key.cellX(), key.cellY(), key.cellZ()), 1));
        equal(2, records.surveyedTier(a, key));
    }
    private static void prospectingUpgrade() throws Exception {
        var dir = Files.createTempDirectory("prospecting-upgrade");
        try {
            var config = dir.resolve("progression.rules");
            String old = currentDefaults.substring(0, currentDefaults.indexOf("# Phase 2.5 prospecting"));
            Files.writeString(config, old);
            equal(true, RulesFileUpgrade.enableProspecting(config, currentDefaults));
            equal(old, Files.readString(dir.resolve("progression.rules.pre-prospecting.bak")));
            var updated = Rules.parse(new StringReader(Files.readString(config)));
            equal(Map.of(Prospecting.TRACK, 16L, "rpg_core:perception", 3L, "rpg_core:intellect", 2L),
                    updated.awardsFor(Prospecting.ACTION));
            var store = new ProgressionStore();
            var a = UUID.randomUUID(); var b = UUID.randomUUID();
            equal(store.award(a, updated, Prospecting.ACTION), store.award(b, updated, Prospecting.ACTION));
            equal(16L, store.totalXp(a, Prospecting.TRACK));
            equal(false, RulesFileUpgrade.enableProspecting(config, currentDefaults));
            Files.writeString(config, Files.readString(config).replaceFirst("(?m)^action rpg_core:survey_deposit.*\n", ""));
            equal(false, RulesFileUpgrade.enableProspecting(config, currentDefaults));
        } finally { try (var files = Files.list(dir)) { for (var path : files.toList()) Files.deleteIfExists(path); } Files.delete(dir); }
    }
    private static void fieldAssets(Path resources) throws Exception {
        var models = resources.resolve("assets/rpg_core/models/item");
        var lang = Files.readString(resources.resolve("assets/rpg_core/lang/en_us.json"));
        for (String material : SecondaryRecovery.MATERIALS) {
            String id = material.substring(material.indexOf(':') + 1) + "_trace";
            equal(true, Files.isRegularFile(models.resolve(id + ".json")));
            equal(true, lang.contains("item.rpg_core." + id));
        }
        equal(true, Files.isRegularFile(models.resolve("survey_lens.json")));
        equal(true, Files.isRegularFile(resources.resolve("data/rpg_core/recipe/survey_lens.json")));
        equal(true, Files.isRegularFile(resources.resolve("data/rpg_core/recipe/pyrite_trace_recovery.json")));
    }

    private static GeologicalEnvironment.Assessment hazardFixture(int stability, int heat, int corruption) {
        return new GeologicalEnvironment.Assessment(traceDeposit(stability),
                new GeologicalEnvironment.Conditions("rpg_core:stone", "minecraft:stone", "minecraft:plains",
                        heat, 5000, 0, corruption, false));
    }
    private static void hazardThresholds() {
        var novice = rules.track(MINING).progress(0);
        var safe = hazardFixture(2500, 8000, 8000);
        equal(Set.of(), hazards.warnings(safe));
        equal(Optional.empty(), hazards.exposure(safe, novice, MiningTechniques.Mode.NORMAL, 0));
        var dangerous = hazardFixture(0, 10000, 10000);
        equal(Set.of(MiningHazards.Type.DUST, MiningHazards.Type.HEAT, MiningHazards.Type.CORRUPTION), hazards.warnings(dangerous));
        equal(new MiningHazards.Exposure(MiningHazards.Type.DUST, 100),
                hazards.exposure(dangerous, novice, MiningTechniques.Mode.NORMAL, 0).orElseThrow());
        equal(MiningHazards.Type.HEAT, hazards.exposure(hazardFixture(5000, 10000, 0),
                novice, MiningTechniques.Mode.NORMAL, 0).orElseThrow().type());
        equal(MiningHazards.Type.CORRUPTION, hazards.exposure(hazardFixture(5000, 0, 10000),
                novice, MiningTechniques.Mode.NORMAL, 0).orElseThrow().type());
    }
    private static void hazardMitigation() {
        var track = rules.track(MINING);
        var deposit = hazardFixture(500, 9000, 9000);
        int previous = 101;
        for (int level = 1; level <= 100; level++) {
            var p = track.progress(track.xpForLevel(level));
            var ordinary = hazards.exposure(deposit, p, MiningTechniques.Mode.NORMAL, 0);
            int duration = ordinary.map(MiningHazards.Exposure::ticks).orElse(0);
            equal(true, duration <= previous); previous = duration;
            equal(ordinary, hazards.exposure(deposit, p, MiningTechniques.Mode.NORMAL, 0));
            equal(true, hazards.exposure(deposit, p, MiningTechniques.Mode.PRECISE, 10000)
                    .map(MiningHazards.Exposure::ticks).orElse(0) <= duration);
        }
        equal(0, previous);
    }
    private static void hazardRules() throws Exception {
        var disabled = MiningHazards.parse(new StringReader(hazardDefaults.replace("enabled true", "enabled false")));
        var a = hazardFixture(0, 10000, 10000);
        equal(Set.of(), disabled.warnings(a));
        equal(Optional.empty(), disabled.exposure(a, rules.track(MINING).progress(0), MiningTechniques.Mode.NORMAL, 0));
        expect(IOException.class, () -> MiningHazards.parse(new StringReader(hazardDefaults.replace("max_ticks 100", "max_ticks 201"))));
        expect(IOException.class, () -> MiningHazards.parse(new StringReader(hazardDefaults + "enabled false\n")));
    }

    private static void curve() {
        Track track = rules.track(MINING);
        equal(100, track.maxLevel());
        equal(40L, track.xpForLevel(2));
        equal(86L, track.xpForLevel(3));
        equal(1, track.level(39));
        equal(2, track.level(40));
        equal(100, track.level(Long.MAX_VALUE));
        for (int level = 2; level <= 100; level++) {
            equal(level, track.level(track.xpForLevel(level)));
            equal(level - 1, track.level(track.xpForLevel(level) - 1));
        }
        equal(28, rules.tracks().size());
        equal(false, rules.tracks().containsKey("rpg_core:construction"));
        equal(false, rules.hasAction("rpg_core:build_component"));
    }

    private static void magicKnowledge() {
        var knowledge = new MagicKnowledge();
        equal(true, knowledge.observe("rpg_core:moonleaf", "botanical", "Moonleaf",
                "Observed in temperate forest."));
        equal(false, knowledge.observe("rpg_core:moonleaf", "botanical", "Moonleaf",
                "Duplicate observation."));
        equal(MagicKnowledge.Stage.OBSERVED, knowledge.get("rpg_core:moonleaf").stage());
        expect(IllegalArgumentException.class, () -> knowledge.advance("rpg_core:moonleaf",
                MagicKnowledge.Stage.EXPERIMENTED, "Attempt to skip investigation."));
        equal(true, knowledge.advance("rpg_core:moonleaf", MagicKnowledge.Stage.INVESTIGATED,
                "Harvested and extracted."));
        equal(true, knowledge.advance("rpg_core:moonleaf", MagicKnowledge.Stage.EXPERIMENTED,
                "Tested with Life principle."));
        equal(true, knowledge.advance("rpg_core:moonleaf", MagicKnowledge.Stage.UNDERSTOOD,
                "Restorative composition confirmed."));
        equal(false, knowledge.advance("rpg_core:moonleaf", MagicKnowledge.Stage.EXPERIMENTED,
                "No regression allowed."));
        equal(MagicKnowledge.Stage.UNDERSTOOD, knowledge.get("rpg_core:moonleaf").stage());
        equal(true, knowledge.get("rpg_core:moonleaf").detail().contains("Restorative composition confirmed."));
        equal(1, knowledge.size());
        expect(UnsupportedOperationException.class, () -> knowledge.snapshot().clear());
        equal(null, new MagicKnowledge().get("rpg_core:moonleaf"));
        expect(IllegalArgumentException.class, () -> knowledge.observe("test:outside", "botanical",
                "Not a core entry", ""));
    }

    private static void arcaneJournalPersistence() throws Exception {
        UUID player = UUID.randomUUID(), worker = UUID.randomUUID();
        var journal = new ArcaneKnowledgeStore();
        equal(false, journal.isDirty());
        equal(true, journal.observe(player, "rpg_core:moonleaf", "botanical", "Moonleaf",
                "Found in temperate forest."));
        equal(false, journal.observe(player, "rpg_core:moonleaf", "botanical", "Moonleaf", "Duplicate."));
        equal(true, journal.observe(worker, "rpg_core:moonleaf", "botanical", "Moonleaf",
                "Worker observed a specimen."));
        equal(true, journal.advance(player, "rpg_core:moonleaf", MagicKnowledge.Stage.INVESTIGATED,
                "Harvested successfully."));
        equal(MagicKnowledge.Stage.OBSERVED, journal.knowledge(worker).get("rpg_core:moonleaf").stage());
        equal(true, journal.isDirty());

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        journal.write(output);
        var loaded = ArcaneKnowledgeStore.read(new ByteArrayInputStream(output.toByteArray()));
        equal(false, loaded.isDirty());
        equal(2, loaded.snapshot().size());
        equal(MagicKnowledge.Stage.INVESTIGATED,
                loaded.knowledge(player).get("rpg_core:moonleaf").stage());
        equal("Found in temperate forest.\\nHarvested successfully.",
                loaded.knowledge(player).get("rpg_core:moonleaf").detail());
        equal(MagicKnowledge.Stage.OBSERVED, loaded.knowledge(worker).get("rpg_core:moonleaf").stage());
        equal(false, loaded.observe(player, "rpg_core:moonleaf", "botanical", "Moonleaf", "Repeated"));
        equal(false, loaded.isDirty());
        expect(IllegalArgumentException.class, () -> loaded.advance(UUID.randomUUID(),
                "rpg_core:moonleaf", MagicKnowledge.Stage.INVESTIGATED, "Unknown actor"));
        expect(UnsupportedOperationException.class, () -> loaded.snapshot().clear());

        byte[] malformed = output.toByteArray();
        malformed[7] = 2; // unsupported format version
        expect(IOException.class, () -> ArcaneKnowledgeStore.read(new ByteArrayInputStream(malformed)));
    }

    private static void magicComposition() {
        var spell = new Magic.Spell("rpg_core:practice_bolt", "Practice Bolt",
                Magic.Principle.FORCE, Magic.Expression.BOLT, Magic.Form.SINGLE,
                Magic.Medium.AETHER, Magic.Parameters.baseline(), 1);
        var caster = new Magic.CastingProfile(5, 5, 5, 5);
        var reagent = Magic.ReagentProfile.neutral();
        var assessment = Magic.assess(spell, caster, reagent);
        equal(true, assessment.eligible());
        equal("READY", assessment.reason());
        equal(50, assessment.manaCost());
        equal(5_130, assessment.potency());
        equal(5_100, assessment.stability());
        equal(assessment, Magic.assess(spell, caster, reagent));
        var novice = Magic.assess(spell, new Magic.CastingProfile(1, 1, 1, 1), reagent);
        equal(false, novice.eligible());
        equal("INSUFFICIENT_SKILL", novice.reason());
        expect(IllegalArgumentException.class, () -> new Magic.Parameters(5_001, 1_000, 1_000));
        expect(IllegalArgumentException.class, () -> new Magic.Parameters(1_000, 1_000, 1_000,
                1_000, 1_000, 1_000, 0));
        expect(IllegalArgumentException.class, () -> new Magic.ReagentProfile(-1, 5_000, 5_000, 5_000));
        equal(true, java.util.Arrays.asList(Magic.Principle.values()).contains(Magic.Principle.HEAT));
        equal(true, java.util.Arrays.asList(Magic.Expression.values()).contains(Magic.Expression.RESTORE));
        equal(true, java.util.Arrays.asList(Magic.Form.values()).contains(Magic.Form.CONSTRUCT));
        expect(IllegalArgumentException.class, () -> new Magic.ReagentProfile(5_000, 5_000, 5_000, 5_000, 5_000, 10_001));

        var cone = new Magic.Spell("rpg_core:practice_cone", "Practice Cone",
                Magic.Principle.FORCE, Magic.Expression.BOLT, Magic.Form.CONE,
                Magic.Medium.AETHER, Magic.Parameters.baseline(), 1);
        var conductive = new Magic.ReagentProfile(5_000, 5_000, 10_000, 5_000, 5_000, 0);
        var poorConductivity = new Magic.ReagentProfile(5_000, 5_000, 0, 5_000, 5_000, 0);
        var volatileReagent = new Magic.ReagentProfile(5_000, 5_000, 5_000, 5_000, 5_000, 3_000);
        equal(true, Magic.assess(cone, caster, conductive).manaCost()
                < Magic.assess(cone, caster, poorConductivity).manaCost());
        equal(2_100, Magic.assess(spell, caster, volatileReagent).stability());
    }

    private static void parity() {
        var store = new ProgressionStore();
        UUID player = UUID.randomUUID(), npc = UUID.randomUUID();
        for (int i = 0; i < 20; i++) {
            equal(store.award(player, rules, MINE), store.award(npc, rules, MINE));
        }
        equal(store.snapshot(player), store.snapshot(npc));
        equal(240L, store.totalXp(player, MINING));
        equal(60L, store.totalXp(npc, ENDURANCE));
        equal(store.progress(player, rules, MINING), store.progress(npc, rules, MINING));
        store.award(player, rules, MINE);
        equal(240L, store.totalXp(npc, MINING));
    }

    private static void invalidAction() throws Exception {
        var store = new ProgressionStore();
        UUID actor = UUID.randomUUID();
        expect(IllegalArgumentException.class, () -> store.award(actor, rules, "rpg_core:unknown"));
        equal(Map.of(), store.snapshot(actor));
        equal(false, store.isDirty());
    }

    private static void readOnly() throws Exception {
        var store = new ProgressionStore();
        UUID actor = UUID.randomUUID();
        equal(1, store.progress(actor, rules, MINING).level());
        equal(40L, store.progress(actor, rules, MINING).xpToNext());
        equal(Map.of(), store.snapshot(actor));
        equal(false, store.isDirty());
        // Empty store has just magic, version and count.
        equal(12, bytes(store).length);
    }

    private static void cap() throws Exception {
        var tiny = Rules.parse(new StringReader("version 1\ntrack skill test:a 2 100 0 0\naction test:x test:a=5\n"));
        var store = new ProgressionStore();
        UUID first = UUID.randomUUID(), second = UUID.randomUUID();
        equal(Map.of("test:a", 1L), store.award(first, tiny, "test:x"));
        store.markSaved();
        equal(Map.of("test:a", 0L), store.award(first, tiny, "test:x"));
        equal(false, store.isDirty());
        equal(2, store.progress(first, tiny, "test:a").level());
        equal(0L, store.progress(first, tiny, "test:a").xpToNext());
        equal(0L, store.totalXp(second, "test:a"));
    }

    private static void save() throws Exception {
        Path directory = Files.createTempDirectory("rpg-core-test");
        Path target = directory.resolve("progression.dat");
        UUID actor = UUID.randomUUID();
        try {
            var store = ProgressionFile.load(target);
            store.award(actor, rules, MINE);
            ProgressionFile.save(target, store);
            equal(false, store.isDirty());
            var loaded = ProgressionFile.load(target);
            equal(store.snapshot(actor), loaded.snapshot(actor));
            equal(false, loaded.isDirty());
            loaded.award(actor, rules, MINE);
            ProgressionFile.save(target, loaded);
            equal(24L, ProgressionFile.load(target).totalXp(actor, MINING));
            equal(0L, ProgressionFile.load(directory.resolve("other.dat")).totalXp(actor, MINING));
            try (var files = Files.list(directory)) { equal(1L, files.count()); }
        } finally {
            Files.deleteIfExists(target);
            Files.deleteIfExists(directory);
        }
    }

    private static void retention() throws Exception {
        var store = new ProgressionStore();
        UUID id = UUID.randomUUID();
        store.award(id, rules, MINE);
        byte[] bytes = bytes(store);
        var reloaded = ProgressionStore.read(new ByteArrayInputStream(bytes));
        var alternate = Rules.parse(new StringReader("version 1\ntrack skill test:new 2 100 0 0\n"));
        expect(IllegalArgumentException.class, () -> reloaded.progress(id, alternate, MINING));
        equal(12L, reloaded.totalXp(id, MINING));
        equal(true, Arrays.equals(bytes, bytes(reloaded)));
        expect(UnsupportedOperationException.class, () -> reloaded.snapshot(id).clear());
    }

    private static void corruption() throws Exception {
        var store = new ProgressionStore();
        store.award(UUID.randomUUID(), rules, MINE);
        byte[] bytes = bytes(store);
        expect(IOException.class, () -> ProgressionStore.read(new ByteArrayInputStream(Arrays.copyOf(bytes, bytes.length - 1))));
        byte[] wrongVersion = bytes.clone();
        wrongVersion[7] = 2;
        expect(IOException.class, () -> ProgressionStore.read(new ByteArrayInputStream(wrongVersion)));
        expect(IOException.class, () -> ProgressionStore.read(new ByteArrayInputStream(Arrays.copyOf(bytes, bytes.length + 1))));
        Path file = Files.createTempFile("bad-rpg", ".dat");
        try {
            Files.write(file, wrongVersion);
            expect(IOException.class, () -> ProgressionFile.load(file));
            equal(true, Arrays.equals(wrongVersion, Files.readAllBytes(file)));
        } finally { Files.deleteIfExists(file); }
    }

    private static void invalidRules() throws Exception {
        String[] bad = {
            "version 2\n",
            "version 1\ntrack skill test:a 1 100 0 0\n",
            "version 1\ntrack skill test:a 2 100 0 0\ntrack skill test:a 2 100 0 0\n",
            "version 1\ntrack skill test:a 2 100 0 0\naction test:x test:b=3\n",
            "version 1\ntrack skill test:a 2 100 0 0\naction test:x test:a=-1\n",
            "version 1\ntrack skill test:a 2 100 0 0\naction test:x test:a=1 test:a=2\n"
        };
        for (String rule : bad) expect(IOException.class, () -> Rules.parse(new StringReader(rule)));
    }

    private static void rebalance() throws Exception {
        var store = new ProgressionStore();
        UUID actor = UUID.randomUUID();
        store.award(actor, rules, MINE);
        var alternative = Rules.parse(new StringReader("version 1\ntrack skill rpg_core:mining 2 100 0 0\naction rpg_core:mine_ore rpg_core:mining=1\n"));
        equal(2, store.progress(actor, alternative, MINING).level());
        equal(Map.of(MINING, 0L), store.award(actor, alternative, MINE));
        equal(12L, store.totalXp(actor, MINING));
    }

    private static void harvestEligibility() {
        var batch = new CompletedBlockActions();
        var receipt = new CompletedBlockActions.Receipt(42L, UUID.randomUUID(), MINE);
        equal(false, batch.offer(receipt, false, true, true, false));
        equal(false, batch.offer(receipt, true, false, true, false));
        equal(false, batch.offer(receipt, true, true, false, false));
        equal(false, batch.offer(receipt, true, true, true, true));
        equal(List.of(), batch.finish(p -> true));
        equal(true, rules.hasAction(MINE));
        equal(false, rules.hasAction("rpg_core:unknown"));
    }

    private static void harvestDedup() {
        var batch = new CompletedBlockActions();
        var first = new CompletedBlockActions.Receipt(42L, UUID.randomUUID(), MINE);
        var second = new CompletedBlockActions.Receipt(43L, UUID.randomUUID(), MINE);
        equal(true, batch.offer(first, true, true, true, false));
        equal(false, batch.offer(first, true, true, true, false));
        equal(false, batch.offer(new CompletedBlockActions.Receipt(42L, second.actor(), MINE),
                true, true, true, false));
        equal(true, batch.offer(second, true, true, true, false));
        equal(List.of(first), batch.finish(position -> position == 42L));
        equal(List.of(), batch.finish(p -> true));
    }

    private static void harvestParity() {
        var a = new CompletedBlockActions();
        var b = new CompletedBlockActions();
        UUID player = UUID.randomUUID(), npc = UUID.randomUUID();
        var p = new CompletedBlockActions.Receipt(42L, player, MINE);
        var n = new CompletedBlockActions.Receipt(42L, npc, MINE);
        equal(true, a.offer(p, true, true, true, false));
        equal(true, b.offer(n, true, true, true, false));
        var store = new ProgressionStore();
        for (var receipt : a.finish(pos -> true)) store.award(receipt.actor(), rules, receipt.action());
        for (var receipt : b.finish(pos -> true)) store.award(receipt.actor(), rules, receipt.action());
        equal(store.snapshot(player), store.snapshot(npc));
        equal(12L, store.totalXp(player, MINING));
        equal(3L, store.totalXp(npc, ENDURANCE));
    }

    private static void stoneTraining() {
        String stone = "rpg_core:mine_stone";
        var batch = new CompletedBlockActions();
        var store = new ProgressionStore();
        var actor = UUID.randomUUID();
        var rock = new CompletedBlockActions.Receipt(10, actor, stone);
        var ore = new CompletedBlockActions.Receipt(11, actor, MINE);
        equal(false, batch.offer(rock, true, true, true, true));
        equal(false, batch.offer(rock, true, false, true, false));
        equal(true, batch.offer(rock, true, true, true, false));
        equal(false, batch.offer(rock, true, true, true, false));
        equal(true, batch.offer(ore, true, true, true, false));
        for (var receipt : batch.finish(pos -> true)) store.award(receipt.actor(), rules, receipt.action());
        equal(16L, store.totalXp(actor, MINING));
        equal(4L, store.totalXp(actor, ENDURANCE));
        equal(0L, store.totalXp(actor, "rpg_core:strength"));
        equal(2, store.snapshot(actor).size());
    }

    private static SkillSnapshot.Entry entry(SkillSnapshot snapshot, String id) {
        return snapshot.entries().stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow();
    }

    private static void skillSnapshot() {
        var store = new ProgressionStore();
        UUID player = UUID.randomUUID(), npc = UUID.randomUUID();
        var initial = SkillSnapshot.capture(store, rules, player);
        equal(22, initial.entries().size());
        equal(16L, initial.entries().stream().filter(e -> e.kind() == Track.Kind.SKILL).count());
        equal(0L, entry(initial, SALVAGING).totalXp());
        equal(40L, entry(initial, SALVAGING).xpToNext());
        equal(6L, initial.entries().stream().filter(e -> e.kind() == Track.Kind.ATTRIBUTE).count());
        equal(Map.of(), store.snapshot(player));
        equal(false, store.isDirty());
        equal(40L, entry(initial, MINING).xpToNext());
        equal(0.0, entry(initial, MINING).fraction());

        for (int i = 0; i < 4; i++) {
            store.award(player, rules, MINE);
            store.award(npc, rules, MINE);
        }
        store.markSaved();
        var trained = SkillSnapshot.capture(store, rules, player);
        equal(trained, SkillSnapshot.capture(store, rules, npc));
        var mining = entry(trained, MINING);
        equal(2, mining.level());
        equal(48L, mining.totalXp());
        equal(8L, mining.xpIntoLevel());
        equal(38L, mining.xpToNext());
        equal(46L, mining.xpForLevel());
        equal(8.0 / 46, mining.fraction());
        equal(false, store.isDirty());
        equal(0L, entry(initial, MINING).totalXp()); // immutable old snapshot
        store.award(player, rules, "rpg_core:mine_stone");
        equal(48L, entry(SkillSnapshot.capture(store, rules, npc), MINING).totalXp());
        equal(52L, entry(SkillSnapshot.capture(store, rules, player), MINING).totalXp());
    }

    private static void snapshotBoundaries() throws Exception {
        var store = new ProgressionStore();
        UUID actor = UUID.randomUUID();
        for (int i = 0; i < 10; i++) store.award(actor, rules, "rpg_core:mine_stone");
        var boundary = entry(SkillSnapshot.capture(store, rules, actor), MINING);
        equal(2, boundary.level());
        equal(0L, boundary.xpIntoLevel());
        equal(46L, boundary.xpToNext());
        var tiny = Rules.parse(new StringReader("version 1\ntrack skill rpg_core:mining 2 100 0 0\naction rpg_core:mine_ore rpg_core:mining=1\n"));
        var mastered = entry(SkillSnapshot.capture(store, tiny, actor), MINING);
        equal(true, mastered.mastered());
        equal(40L, mastered.totalXp()); // do not throw away old XP on curve changes
        equal(0L, mastered.xpToNext());
        equal(1.0, mastered.fraction());
    }

    private static void invalidSnapshot() throws Exception {
        var valid = new SkillSnapshot.Entry(MINING, Track.Kind.SKILL, 1, 100, 0, 0, 40);
        expect(IllegalArgumentException.class, () -> new SkillSnapshot(List.of(valid, valid)));
        expect(IllegalArgumentException.class, () -> new SkillSnapshot.Entry(MINING, Track.Kind.SKILL, 0, 100, 0, 0, 40));
        expect(IllegalArgumentException.class, () -> new SkillSnapshot.Entry(MINING, Track.Kind.SKILL, 1, 100, 0, 1, 39));
        expect(IllegalArgumentException.class, () -> new SkillSnapshot.Entry(MINING, Track.Kind.SKILL, 1, 100, 0, 0, 0));
        expect(IllegalArgumentException.class, () -> new SkillSnapshot.Entry(MINING, Track.Kind.SKILL, 100, 100, 100, 0, 1));
    }

    private static void legacyUpgrade() throws Exception {
        Path directory = Files.createTempDirectory("rpg-rules-upgrade");
        Path config = directory.resolve("progression.rules");
        Path backup = directory.resolve("progression.rules.pre-phase2.2.bak");
        Path ledger = directory.resolve("progression.dat");
        UUID actor = UUID.randomUUID();
        try {
            Files.writeString(config, legacyDefaults);
            var oldRules = Rules.parse(new StringReader(legacyDefaults));
            var store = new ProgressionStore();
            store.award(actor, oldRules, MINE);
            ProgressionFile.save(ledger, store);
            byte[] priorLedger = Files.readAllBytes(ledger);
            equal(true, RulesFileUpgrade.enableStoneOnLegacyDefaults(config, legacyDefaults));
            equal(legacyDefaults, Files.readString(backup));
            equal(false, RulesFileUpgrade.enableStoneOnLegacyDefaults(config, legacyDefaults));
            equal(true, Arrays.equals(priorLedger, Files.readAllBytes(ledger)));
            var updated = Rules.parse(new StringReader(Files.readString(config)));
            equal(oldRules.awardsFor(MINE), updated.awardsFor(MINE));
            var loaded = ProgressionFile.load(ledger);
            loaded.award(actor, updated, "rpg_core:mine_stone");
            equal(16L, loaded.totalXp(actor, MINING));
            equal(4L, loaded.totalXp(actor, ENDURANCE));
        } finally {
            Files.deleteIfExists(ledger);
            Files.deleteIfExists(backup);
            Files.deleteIfExists(config);
            Files.deleteIfExists(directory);
        }
    }

    private static void magicUpgrade() throws Exception {
        Path directory = Files.createTempDirectory("rpg-magic-upgrade");
        Path config = directory.resolve("progression.rules");
        Path backup = directory.resolve("progression.rules.pre-magic.bak");
        try {
            Files.writeString(config, legacyDefaults);
            equal(true, RulesFileUpgrade.enableMagic(config, currentDefaults));
            String updated = Files.readString(config);
            equal(legacyDefaults, Files.readString(backup));
            var migrated = Rules.parse(new StringReader(updated));
            for (String track : List.of("rpg_core:spellcrafting", "rpg_core:ritualism",
                    "rpg_core:arcane_research", "rpg_core:enchanting")) {
                equal(true, migrated.tracks().containsKey(track));
            }
            for (String action : List.of("rpg_core:cast_spell", "rpg_core:cast_ritual",
                    "rpg_core:research_arcana", "rpg_core:enchant_item")) {
                equal(true, migrated.hasAction(action));
            }
            equal(false, RulesFileUpgrade.enableMagic(config, currentDefaults));
            equal(updated, Files.readString(config));
        } finally {
            Files.deleteIfExists(backup);
            Files.deleteIfExists(config);
            Files.deleteIfExists(directory);
        }
    }

    private static void customUpgrade() throws Exception {
        Path directory = Files.createTempDirectory("rpg-custom-rules");
        Path config = directory.resolve("progression.rules");
        Path backup = directory.resolve("progression.rules.pre-phase2.2.bak");
        try {
            String custom = legacyDefaults.replace("mining=12", "mining=20");
            Files.writeString(config, custom);
            equal(false, RulesFileUpgrade.enableStoneOnLegacyDefaults(config, legacyDefaults));
            equal(custom, Files.readString(config));
            equal(false, Files.exists(backup));
            Files.writeString(config, legacyDefaults);
            equal(true, RulesFileUpgrade.enableStoneOnLegacyDefaults(config, legacyDefaults));
            String disabled = Files.readString(config).replace(
                    "action rpg_core:mine_stone rpg_core:mining=4 rpg_core:endurance=1", "");
            Files.writeString(config, disabled);
            equal(false, RulesFileUpgrade.enableStoneOnLegacyDefaults(config, legacyDefaults));
            equal(disabled, Files.readString(config));
        } finally {
            Files.deleteIfExists(backup);
            Files.deleteIfExists(config);
            Files.deleteIfExists(directory);
        }
    }

    private static void retireConstruction() throws Exception {
        Path directory = Files.createTempDirectory("rpg-retire-construction");
        Path config = directory.resolve("progression.rules");
        Path backup = directory.resolve("progression.rules.pre-construction-removal.bak");
        try {
            String old = legacyDefaults + "\naction rpg_core:mine_stone rpg_core:mining=4 rpg_core:endurance=1\n";
            Files.writeString(config, old);
            var oldRules = Rules.parse(new StringReader(old));
            var store = new ProgressionStore();
            var actor = UUID.randomUUID();
            store.award(actor, oldRules, "rpg_core:build_component");
            store.award(actor, oldRules, MINE);
            equal(6L, store.totalXp(actor, "rpg_core:construction"));
            equal(true, RulesFileUpgrade.retireStockConstruction(config));
            equal(old, Files.readString(backup));
            equal(false, RulesFileUpgrade.retireStockConstruction(config));
            var retired = Rules.parse(new StringReader(Files.readString(config)));
            equal(11, retired.tracks().size());
            equal(false, retired.hasAction("rpg_core:build_component"));
            equal(oldRules.awardsFor(MINE), retired.awardsFor(MINE));
            equal(oldRules.awardsFor("rpg_core:mine_stone"), retired.awardsFor("rpg_core:mine_stone"));
            equal(false, SkillSnapshot.capture(store, retired, actor).entries().stream()
                    .anyMatch(e -> e.id().equals("rpg_core:construction")));
            store.award(actor, retired, MINE);
            var reloaded = ProgressionStore.read(new ByteArrayInputStream(bytes(store)));
            equal(6L, reloaded.totalXp(actor, "rpg_core:construction"));
            equal(24L, reloaded.totalXp(actor, MINING));
        } finally {
            Files.deleteIfExists(backup);
            Files.deleteIfExists(config);
            Files.deleteIfExists(directory);
        }
    }

    private static void customConstruction() throws Exception {
        Path directory = Files.createTempDirectory("rpg-custom-construction");
        Path config = directory.resolve("progression.rules");
        Path backup = directory.resolve("progression.rules.pre-construction-removal.bak");
        try {
            for (String custom : List.of(
                    legacyDefaults.replace("construction 100 4000", "construction 100 5000"),
                    legacyDefaults.replace("construction=6", "construction=7"),
                    legacyDefaults + "\naction test:custom rpg_core:construction=1\n")) {
                Files.writeString(config, custom);
                equal(false, RulesFileUpgrade.retireStockConstruction(config));
                equal(custom, Files.readString(config));
                equal(false, Files.exists(backup));
            }
            // Unrelated custom mining balance is preserved when retiring stock Construction.
            Files.writeString(config, legacyDefaults.replace("mining=12", "mining=20"));
            equal(true, RulesFileUpgrade.retireStockConstruction(config));
            var updated = Rules.parse(new StringReader(Files.readString(config)));
            equal(20L, updated.awardsFor(MINE).get(MINING));
            equal(false, updated.tracks().containsKey("rpg_core:construction"));
        } finally {
            Files.deleteIfExists(backup);
            Files.deleteIfExists(config);
            Files.deleteIfExists(directory);
        }
    }

    private static AwardNotice earn(ProgressionStore store, UUID actor, String action) {
        return AwardNotice.capture(store, rules, actor, store.award(actor, rules, action));
    }

    private static void awardNotice() {
        var store = new ProgressionStore();
        UUID actor = UUID.randomUUID();
        for (int i = 0; i < 3; i++) store.award(actor, rules, MINE);
        var notice = earn(store, actor, MINE);
        equal(2, notice.gains().size());
        var mining = notice.gains().getFirst();
        equal(MINING, mining.progress().id());
        equal(12L, mining.xp());
        equal(1, mining.previousLevel());
        equal(true, mining.leveledUp());
        equal(2, mining.progress().level());
        equal(48L, mining.progress().totalXp());
        equal(38L, mining.progress().xpToNext());
        var endurance = notice.gains().getLast();
        equal(ENDURANCE, endurance.progress().id());
        equal(3L, endurance.xp());
        equal(false, endurance.leveledUp());
        equal(12L, endurance.progress().totalXp());
        equal(48L, store.totalXp(actor, MINING)); // notice is read-only
    }

    private static void awardFeed() {
        var store = new ProgressionStore();
        var actor = UUID.randomUUID();
        var feed = new AwardFeed();
        feed.accept(earn(store, actor, "rpg_core:mine_stone"), 0);
        feed.accept(earn(store, actor, MINE), 1000);
        equal(1, feed.active(1000).size());
        var card = feed.active(1000).getFirst();
        equal(16L, card.rows().getFirst().xp());
        equal(4L, card.rows().getLast().xp());
        equal(16L, card.rows().getFirst().progress().totalXp());
        equal(24L, card.rows().getFirst().progress().xpToNext());
        equal(4500L, card.expiresAt());
        equal(1, feed.active(4499).size());
        equal(0, feed.active(4500).size());

        feed.accept(earn(store, actor, MINE), 5000);
        feed.accept(earn(store, actor, MINE), 5100);
        card = feed.active(5100).getFirst();
        equal(2, card.rows().getFirst().progress().level());
        equal(true, card.rows().getFirst().levelUpVisible(10099));
        equal(10100L, card.expiresAt());
        feed.accept(earn(store, actor, "rpg_core:mine_stone"), 9000);
        card = feed.active(10100).getFirst();
        equal(false, card.rows().getFirst().levelUpVisible(10100));
        equal(1, feed.active(12499).size());
        equal(0, feed.active(12500).size());
    }

    private static void awardFeedBounds() throws Exception {
        var store = new ProgressionStore();
        var actor = UUID.randomUUID();
        var feed = new AwardFeed();
        var first = earn(store, actor, MINE);
        feed.accept(first, 100);
        feed.accept(earn(store, actor, "rpg_core:harvest_log"), 200);
        feed.accept(earn(store, actor, "rpg_core:forge_item"), 300);
        feed.accept(earn(store, actor, "rpg_core:blade_hit"), 400);
        equal(1, feed.active(400).size());
        var card = feed.active(400).getFirst();
        equal(MINING, card.primary());
        equal(List.of(MINING, ENDURANCE, "rpg_core:woodcutting", "rpg_core:strength",
                        "rpg_core:smithing", "rpg_core:blades", "rpg_core:dexterity"),
                card.rows().stream().map(row -> row.progress().id()).toList());
        // Unrelated primary skills no longer create or evict panels.
        var expected = Map.of(MINING, 12L, ENDURANCE, 3L, "rpg_core:woodcutting", 8L,
                "rpg_core:smithing", 10L, "rpg_core:strength", 4L,
                "rpg_core:blades", 6L, "rpg_core:dexterity", 1L);
        equal(expected.size(), card.rows().size());
        for (var row : card.rows()) equal(expected.get(row.progress().id()), row.xp());
        equal(100L, card.shownAt());
        equal(3900L, card.expiresAt());
        feed.clear();
        equal(List.of(), feed.active(400));
        expect(IllegalArgumentException.class, () -> new AwardNotice(List.of()));
        expect(IllegalArgumentException.class, () -> new AwardNotice(List.of(first.gains().getFirst(), first.gains().getFirst())));
        expect(IllegalArgumentException.class, () -> new AwardNotice.Gain(first.gains().getFirst().progress(), 0, 1));
    }

    private static void miningCategories() {
        equal(MiningCategory.RICH_ORE, MiningCategory.classify(c -> c == MiningCategory.ROCK
                || c == MiningCategory.RICH_ORE));
        equal(MiningCategory.ORE, MiningCategory.classify(c -> c == MiningCategory.ORE
                || c == MiningCategory.ROCK));
        equal(MiningCategory.SALVAGE_MASONRY, MiningCategory.classify(c -> c == MiningCategory.ROCK
                || c == MiningCategory.SALVAGE_MASONRY));
        equal(null, MiningCategory.classify(c -> false));
        for (var category : MiningCategory.values()) {
            equal(false, category.acceptsDrops(false, false));
            equal(true, category.acceptsDrops(true, false));
            equal(category != MiningCategory.ORE && category != MiningCategory.CRYSTAL,
                    category.acceptsDrops(true, true));
            equal(true, rules.hasAction(category.action()));
        }
        equal(Map.of(MINING, 2L, ENDURANCE, 1L), rules.awardsFor(MiningCategory.SOFT_ROCK.action()));
        equal(Map.of(MINING, 4L, ENDURANCE, 1L), rules.awardsFor(MiningCategory.ROCK.action()));
        equal(Map.of(MINING, 8L, ENDURANCE, 2L), rules.awardsFor(MiningCategory.CRYSTAL.action()));
        equal(Map.of(MINING, 12L, ENDURANCE, 3L), rules.awardsFor(MiningCategory.ORE.action()));
        equal(Map.of(MINING, 12L, ENDURANCE, 3L), rules.awardsFor(MiningCategory.SELF_DROP_ORE.action()));
        equal(Map.of(MINING, 16L, ENDURANCE, 4L), rules.awardsFor(MiningCategory.HARD_ROCK.action()));
        equal(Map.of(MINING, 24L, ENDURANCE, 6L), rules.awardsFor(MiningCategory.RICH_ORE.action()));
        equal(Map.of(SALVAGING, 5L, MINING, 2L, ENDURANCE, 1L), rules.awardsFor(MiningCategory.SALVAGE_MASONRY.action()));
        equal(Map.of(SALVAGING, 4L, MINING, 1L, ENDURANCE, 1L), rules.awardsFor(MiningCategory.SALVAGE_SOFT_MASONRY.action()));
        equal(Map.of(SALVAGING, 5L, ENDURANCE, 1L), rules.awardsFor(MiningCategory.SALVAGE_FIXTURE.action()));
    }

    private static void expandedMiningAwards() {
        var store = new ProgressionStore();
        var player = UUID.randomUUID();
        var npc = UUID.randomUUID();
        var batch = new CompletedBlockActions();
        long pos = 0;
        for (var category : MiningCategory.values()) {
            var receipt = new CompletedBlockActions.Receipt(++pos, player, category.action());
            equal(false, batch.offer(receipt, true, true, true, true)); // placed/generated
            equal(false, batch.offer(receipt, true, false, true, false)); // wrong pickaxe
            equal(true, batch.offer(receipt, true, true, true, false));
            equal(false, batch.offer(receipt, true, true, true, false)); // duplicate
            store.award(npc, rules, category.action());
        }
        for (var receipt : batch.finish(ignored -> true)) store.award(receipt.actor(), rules, receipt.action());
        equal(81L, store.totalXp(player, MINING));
        equal(23L, store.totalXp(player, ENDURANCE));
        equal(14L, store.totalXp(player, SALVAGING));
        equal(store.snapshot(player), store.snapshot(npc));
        equal(0L, store.totalXp(player, "rpg_core:strength"));
    }

    private static void expandedMiningUpgrade() throws Exception {
        Path directory = Files.createTempDirectory("rpg-expand-mining");
        Path config = directory.resolve("progression.rules");
        Path backup = directory.resolve("progression.rules.pre-expanded-mining.bak");
        Path oldBackup = directory.resolve("progression.rules.pre-phase2.2.bak");
        Path constructionBackup = directory.resolve("progression.rules.pre-construction-removal.bak");
        Path ledger = directory.resolve("progression.dat");
        var actor = UUID.randomUUID();
        try {
            Files.writeString(config, legacyDefaults);
            var oldRules = Rules.parse(new StringReader(legacyDefaults));
            var store = new ProgressionStore();
            store.award(actor, oldRules, MINE);
            ProgressionFile.save(ledger, store);
            byte[] saved = Files.readAllBytes(ledger);
            equal(true, RulesFileUpgrade.enableStoneOnLegacyDefaults(config, legacyDefaults));
            equal(true, RulesFileUpgrade.retireStockConstruction(config));
            String before = Files.readString(config) + "\naction rpg_core:mine_crystal rpg_core:mining=10 rpg_core:endurance=2\n";
            Files.writeString(config, before);
            equal(true, RulesFileUpgrade.enableExpandedMining(config, currentDefaults));
            equal(before, Files.readString(backup));
            var expanded = Rules.parse(new StringReader(Files.readString(config)));
            equal(10L, expanded.awardsFor("rpg_core:mine_crystal").get(MINING)); // custom already-defined category
            equal(24L, expanded.awardsFor("rpg_core:mine_rich_ore").get(MINING));
            equal(true, Arrays.equals(saved, Files.readAllBytes(ledger)));
            equal(12L, ProgressionFile.load(ledger).totalXp(actor, MINING));
            equal(false, RulesFileUpgrade.enableExpandedMining(config, currentDefaults));
            String disabled = Files.readString(config).lines()
                    .filter(line -> !line.startsWith("action rpg_core:mine_hard_rock "))
                    .reduce((a,b) -> a + "\n" + b).orElseThrow() + "\n";
            Files.writeString(config, disabled);
            equal(false, RulesFileUpgrade.enableExpandedMining(config, currentDefaults));
            equal(disabled, Files.readString(config));
            String customBase = before.replace("mining=12", "mining=20");
            Files.writeString(config, customBase);
            equal(false, RulesFileUpgrade.enableExpandedMining(config, currentDefaults));
            equal(customBase, Files.readString(config));
            Files.writeString(config, currentDefaults);
            equal(false, RulesFileUpgrade.enableExpandedMining(config, currentDefaults));
        } finally {
            for (Path file : List.of(ledger, backup, oldBackup, constructionBackup, config)) Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }

    private static void structureMiningTags(Path resources) throws IOException {
        // The bundled tags are flat lists of explicit vanilla block IDs, so check
        // their actual contents rather than duplicating gameplay classification.
        var blocks = new HashMap<String, MiningCategory>();
        var ids = java.util.regex.Pattern.compile("\"minecraft:([a-z0-9_]+)\"");
        for (var category : MiningCategory.values()) {
            String json = Files.readString(resources.resolve("data/rpg_core/tags/block/"
                    + category.tagPath() + ".json"));
            equal(true, json.contains("\"replace\": false"));
            var matcher = ids.matcher(json);
            int count = 0;
            while (matcher.find()) {
                String id = matcher.group(1);
                equal(null, blocks.putIfAbsent(id, category));
                count++;
            }
            equal(true, count > 0);
        }
        equal(340, blocks.size());

        // Trial Chambers: every tuff variant and all 72 copper block variants,
        // including fixtures, oxidation and waxing.
        equal(MiningCategory.ROCK, blocks.get("tuff"));
        for (String id : List.of("tuff_slab", "tuff_stairs", "tuff_wall",
                "chiseled_tuff", "polished_tuff", "polished_tuff_slab",
                "polished_tuff_stairs", "polished_tuff_wall", "tuff_bricks",
                "tuff_brick_slab", "tuff_brick_stairs", "tuff_brick_wall",
                "chiseled_tuff_bricks")) {
            equal(MiningCategory.SALVAGE_MASONRY, blocks.get(id));
        }
        for (String wax : List.of("", "waxed_")) {
            for (String oxidation : List.of("", "exposed_", "weathered_", "oxidized_")) {
                String prefix = wax + oxidation;
                equal(MiningCategory.SALVAGE_MASONRY, blocks.get(prefix
                        + (oxidation.isEmpty() ? "copper_block" : "copper")));
                for (String shape : List.of("cut_copper", "cut_copper_slab", "cut_copper_stairs",
                        "chiseled_copper")) {
                    equal(MiningCategory.SALVAGE_MASONRY, blocks.get(prefix + shape));
                }
                for (String shape : List.of("copper_grate", "copper_bulb", "copper_door", "copper_trapdoor")) {
                    equal(MiningCategory.SALVAGE_FIXTURE, blocks.get(prefix + shape));
                }
            }
        }
        for (String color : List.of("white", "orange", "magenta", "light_blue", "yellow",
                "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue",
                "brown", "green", "red", "black")) {
            for (String material : List.of("terracotta", "glazed_terracotta", "concrete")) {
                boolean naturalTerracotta = material.equals("terracotta") && Set.of("white", "orange", "yellow",
                        "brown", "red", "light_gray").contains(color);
                equal(naturalTerracotta ? MiningCategory.ROCK : MiningCategory.SALVAGE_MASONRY,
                        blocks.get(color + "_" + material));
            }
        }

        // Other ruins and structures, plus raw resource categories.
        for (String id : List.of("deepslate_tile_wall", "cracked_deepslate_bricks",
                "mossy_cobblestone", "stone_bricks", "infested_stone_bricks",
                "polished_blackstone_bricks", "nether_brick_fence", "prismarine_bricks",
                "end_stone_bricks", "purpur_pillar", "gold_block", "cobbled_deepslate")) {
            equal(MiningCategory.SALVAGE_MASONRY, blocks.get(id));
        }
        for (String id : List.of("iron_door", "iron_trapdoor", "iron_bars", "chain")) {
            equal(MiningCategory.SALVAGE_FIXTURE, blocks.get(id));
        }
        for (String id : List.of("stone", "deepslate", "bone_block", "terracotta", "infested_stone", "smooth_basalt")) {
            equal(MiningCategory.ROCK, blocks.get(id));
        }
        equal(MiningCategory.SOFT_ROCK, blocks.get("sandstone"));
        for (String id : List.of("smooth_sandstone", "cut_red_sandstone_slab",
                "chiseled_sandstone", "mud_brick_wall", "packed_mud")) {
            equal(MiningCategory.SALVAGE_SOFT_MASONRY, blocks.get(id));
        }
        equal(MiningCategory.RICH_ORE, blocks.get("raw_gold_block"));
        equal(MiningCategory.ORE, blocks.get("copper_ore"));
        for (String id : List.of("trial_spawner", "spawner", "vault", "reinforced_deepslate",
                "chest", "furnace", "piston", "stone_button", "sculk", "ice",
                "budding_amethyst", "large_amethyst_bud", "sand", "white_concrete_powder",
                "dead_brain_coral_block")) {
            equal(null, blocks.get(id));
        }
        equal(Map.of(SALVAGING, 5L, ENDURANCE, 1L),
                rules.awardsFor(blocks.get("waxed_oxidized_copper_grate").action()));
    }

    private static void salvagingHud() {
        var store = new ProgressionStore();
        var actor = UUID.randomUUID();
        var feed = new AwardFeed();

        feed.accept(earn(store, actor, MINE), 100);
        assertHud(feed, 100, MINING, List.of(MINING, ENDURANCE), List.of(12L, 3L));

        // Ore followed by tuff bricks: keep Mining and Endurance in their
        // original positions, append Salvaging, and accumulate linked gains.
        var masonry = earn(store, actor, MiningCategory.SALVAGE_MASONRY.action());
        equal(List.of(SALVAGING, MINING, ENDURANCE), masonry.gains().stream().map(g -> g.progress().id()).toList());
        feed.accept(masonry, 200);
        assertHud(feed, 200, MINING, List.of(MINING, ENDURANCE, SALVAGING), List.of(14L, 4L, 5L));
        equal(100L, feed.active(200).getFirst().shownAt());
        equal(3700L, feed.active(200).getFirst().expiresAt());

        feed.accept(earn(store, actor, MINE), 300);
        assertHud(feed, 300, MINING, List.of(MINING, ENDURANCE, SALVAGING), List.of(26L, 7L, 5L));
        var fixture = earn(store, actor, MiningCategory.SALVAGE_FIXTURE.action());
        equal(List.of(SALVAGING, ENDURANCE), fixture.gains().stream().map(g -> g.progress().id()).toList());
        feed.accept(fixture, 400);
        assertHud(feed, 400, MINING, List.of(MINING, ENDURANCE, SALVAGING), List.of(26L, 8L, 10L));
        for (var row : feed.active(400).getFirst().rows()) {
            equal(store.totalXp(actor, row.progress().id()), row.progress().totalXp());
        }
        equal(1, feed.active(3899).size());
        // No explicit draw/active call at the expiry boundary is required.
        feed.accept(earn(store, actor, MINE), 3900);
        assertHud(feed, 3900, MINING, List.of(MINING, ENDURANCE), List.of(12L, 3L));
        equal(3900L, feed.active(3900).getFirst().shownAt());
        equal(38L, feed.active(3900).getFirst().rows().getFirst().progress().totalXp());
        equal(10L, entry(SkillSnapshot.capture(store, rules, actor), SALVAGING).totalXp());
    }

    private static void salvagingFirstHud() {
        var store = new ProgressionStore();
        var actor = UUID.randomUUID();
        var feed = new AwardFeed();
        feed.accept(earn(store, actor, MiningCategory.SALVAGE_FIXTURE.action()), 100);
        assertHud(feed, 100, SALVAGING, List.of(SALVAGING, ENDURANCE), List.of(5L, 1L));
        feed.accept(earn(store, actor, MINE), 200);
        assertHud(feed, 200, SALVAGING, List.of(SALVAGING, ENDURANCE, MINING), List.of(5L, 4L, 12L));
        feed.accept(earn(store, actor, MiningCategory.SALVAGE_MASONRY.action()), 300);
        assertHud(feed, 300, SALVAGING, List.of(SALVAGING, ENDURANCE, MINING), List.of(10L, 5L, 14L));
        // Once the old card expires, the next notice determines the new order.
        feed.accept(earn(store, actor, MINE), 3800);
        assertHud(feed, 3800, MINING, List.of(MINING, ENDURANCE), List.of(12L, 3L));
    }

    private static void assertHud(AwardFeed feed, long now, String primary, List<String> ids, List<Long> xp) {
        var cards = feed.active(now);
        equal(1, cards.size());
        var card = cards.getFirst();
        equal(primary, card.primary());
        equal(ids, card.rows().stream().map(row -> row.progress().id()).toList());
        equal(xp, card.rows().stream().map(AwardFeed.Row::xp).toList());
    }

    private static void unifiedHudLevelUp() {
        var store = new ProgressionStore();
        var actor = UUID.randomUUID();
        var feed = new AwardFeed();
        // Earlier lifetime progress is not part of the notification delta.
        for (int i = 0; i < 3; i++) store.award(actor, rules, MINE);
        feed.accept(earn(store, actor, MINE), 100);
        feed.accept(earn(store, actor, MiningCategory.SALVAGE_FIXTURE.action()), 200);
        assertHud(feed, 200, MINING, List.of(MINING, ENDURANCE, SALVAGING), List.of(12L, 4L, 5L));
        var card = feed.active(200).getFirst();
        equal(5100L, card.expiresAt());
        var mining = card.rows().getFirst();
        equal(2, mining.progress().level());
        equal(48L, mining.progress().totalXp());
        equal(true, mining.levelUpVisible(5099));
        equal(false, mining.levelUpVisible(5100));
        equal(1, feed.active(5099).size());
        equal(0, feed.active(5100).size());
        feed.accept(earn(store, actor, MiningCategory.SALVAGE_FIXTURE.action()), 5200);
        assertHud(feed, 5200, SALVAGING, List.of(SALVAGING, ENDURANCE), List.of(5L, 1L));
        feed.clear();
        equal(List.of(), feed.active(5200));
    }

    private static String preSalvageRules() {
        return String.join("\n", currentDefaults.lines().filter(line ->
                !line.startsWith("# Phase 2.3.3 salvaging")
                && !line.startsWith("track skill " + SALVAGING + " ")
                && !line.startsWith("action rpg_core:salvage_")).toList()) + "\n";
    }

    private static void salvagingUpgrade() throws Exception {
        Path dir = Files.createTempDirectory("rpg-salvage-upgrade");
        Path config = dir.resolve("progression.rules");
        Path ledger = dir.resolve("progression.dat");
        Path backup = dir.resolve("progression.rules.pre-salvaging.bak");
        try {
            var actor = UUID.randomUUID();
            String before = preSalvageRules();
            Files.writeString(config, before);
            var old = Rules.parse(new StringReader(before));
            var store = new ProgressionStore();
            store.award(actor, old, MINE);
            ProgressionFile.save(ledger, store);
            byte[] saved = Files.readAllBytes(ledger);
            equal(true, RulesFileUpgrade.enableSalvaging(config, currentDefaults));
            equal(before, Files.readString(backup));
            var upgraded = Rules.parse(new StringReader(Files.readString(config)));
            equal(old.awardsFor(MINE), upgraded.awardsFor(MINE));
            equal(old.awardsFor("rpg_core:mine_stone"), upgraded.awardsFor("rpg_core:mine_stone"));
            equal(Track.Kind.SKILL, upgraded.track(SALVAGING).kind());
            for (var category : MiningCategory.values()) {
                equal(rules.awardsFor(category.action()), upgraded.awardsFor(category.action()));
            }
            equal(true, Arrays.equals(saved, Files.readAllBytes(ledger)));
            var reloaded = ProgressionFile.load(ledger);
            equal(12L, reloaded.totalXp(actor, MINING));
            equal(0L, reloaded.totalXp(actor, SALVAGING));
            reloaded.award(actor, upgraded, MiningCategory.SALVAGE_MASONRY.action());
            ProgressionFile.save(ledger, reloaded);
            var again = ProgressionFile.load(ledger);
            equal(14L, again.totalXp(actor, MINING));
            equal(5L, again.totalXp(actor, SALVAGING));
            equal(4L, again.totalXp(actor, ENDURANCE));
            equal(false, RulesFileUpgrade.enableSalvaging(config, currentDefaults));
            String disabled = Files.readString(config).lines()
                    .filter(line -> !line.startsWith("action rpg_core:salvage_fixture "))
                    .reduce((a,b) -> a + "\n" + b).orElseThrow() + "\n";
            Files.writeString(config, disabled);
            equal(false, RulesFileUpgrade.enableSalvaging(config, currentDefaults));
            equal(disabled, Files.readString(config));
            Files.writeString(config, currentDefaults);
            equal(false, RulesFileUpgrade.enableSalvaging(config, currentDefaults));
        } finally {
            for (var p : List.of(config, ledger, backup)) Files.deleteIfExists(p);
            Files.deleteIfExists(dir);
        }
    }

    private static void customSalvaging() throws Exception {
        Path dir = Files.createTempDirectory("rpg-custom-salvage");
        Path config = dir.resolve("progression.rules");
        Path backup = dir.resolve("progression.rules.pre-salvaging.bak");
        try {
            String before = preSalvageRules().lines()
                    .filter(line -> !line.startsWith("action rpg_core:mine_soft_rock "))
                    .reduce((a,b) -> a + "\n" + b).orElseThrow() + "\n"
                    + "track skill rpg_core:salvaging 50 7000 0 0\n"
                    + "action rpg_core:salvage_masonry rpg_core:salvaging=9\n";
            Files.writeString(config, before.replace("mining=4", "mining=7"));
            equal(true, RulesFileUpgrade.enableSalvaging(config, currentDefaults));
            var custom = Rules.parse(new StringReader(Files.readString(config)));
            equal(50, custom.track(SALVAGING).maxLevel());
            equal(Map.of(SALVAGING, 9L), custom.awardsFor(MiningCategory.SALVAGE_MASONRY.action()));
            equal(false, custom.hasAction(MiningCategory.SALVAGE_SOFT_MASONRY.action()));
            equal(7L, custom.awardsFor("rpg_core:mine_stone").get(MINING));
            equal(true, custom.hasAction(MiningCategory.SALVAGE_FIXTURE.action()));

            // Minimal custom world with no Mining or Endurance track.
            String minimal = "version 1\ntrack skill test:other 10 100 0 0\n"
                    + "action rpg_core:mine_stone test:other=1\n";
            Files.writeString(config, minimal);
            equal(true, RulesFileUpgrade.enableSalvaging(config, currentDefaults));
            custom = Rules.parse(new StringReader(Files.readString(config)));
            equal(Map.of(SALVAGING, 5L), custom.awardsFor(MiningCategory.SALVAGE_MASONRY.action()));
            equal(false, custom.tracks().containsKey(MINING));
            equal(false, custom.tracks().containsKey(ENDURANCE));
            String incompatible = minimal + "track attribute rpg_core:salvaging 10 100 0 0\n";
            Files.writeString(config, incompatible);
            equal(false, RulesFileUpgrade.enableSalvaging(config, currentDefaults));
            equal(incompatible, Files.readString(config));
        } finally {
            Files.deleteIfExists(config);
            Files.deleteIfExists(backup);
            Files.deleteIfExists(dir);
        }
    }

    private static void proficiencyDefaults() {
        var novice = rules.track(MINING).progress(0);
        equal(10_000, proficiency.speedBasisPoints(novice, "minecraft:wooden_pickaxe"));
        equal(9_360, proficiency.speedBasisPoints(novice, "minecraft:stone_pickaxe"));
        equal(8_560, proficiency.speedBasisPoints(novice, "minecraft:golden_pickaxe"));
        equal(7_760, proficiency.speedBasisPoints(novice, "minecraft:iron_pickaxe"));
        equal(6_000, proficiency.speedBasisPoints(novice, "minecraft:diamond_pickaxe"));
        equal(6_000, proficiency.speedBasisPoints(novice, "minecraft:netherite_pickaxe"));
        equal(10_000, proficiency.speedBasisPoints(novice, "test:unknown_pickaxe"));
        equal(10_000, proficiency.speedBasisPoints(null, "minecraft:netherite_pickaxe"));
    }

    private static void proficiencyCurve() {
        Track track = rules.track(MINING);
        for (var id : List.of("wooden", "stone", "golden", "iron", "diamond", "netherite")) {
            String tool = "minecraft:" + id + "_pickaxe";
            int previous = 6_000;
            for (int level = 1; level <= track.maxLevel(); level++) {
                var progress = track.progress(track.xpForLevel(level));
                int speed = proficiency.speedBasisPoints(progress, tool);
                equal(true, previous <= speed && speed <= MiningProficiency.FULL_SPEED);
                var status = proficiency.status(progress, tool);
                if (level >= status.familiarLevel()) equal(10_000, speed);
                previous = speed;
            }
            equal(10_000, previous);
        }
    }

    private static void proficiencyParity() {
        UUID player = UUID.randomUUID(), npc = UUID.randomUUID(), novice = UUID.randomUUID();
        var store = new ProgressionStore();
        for (int i = 0; i < 40; i++) {
            store.award(player, rules, MINE);
            store.award(npc, rules, MINE);
        }
        store.markSaved();
        var playerProgress = store.progress(player, rules, MINING);
        var npcProgress = store.progress(npc, rules, MINING);
        equal(proficiency.profile(playerProgress), proficiency.profile(npcProgress));
        equal(true, proficiency.speedBasisPoints(playerProgress, "minecraft:iron_pickaxe")
                > proficiency.speedBasisPoints(store.progress(novice, rules, MINING), "minecraft:iron_pickaxe"));
        equal(false, store.isDirty());
        equal(Map.of(), store.snapshot(novice));
    }

    private static void proficiencyCustom() throws Exception {
        var custom = MiningProficiency.parse(new StringReader("version 1\nmax_speed_penalty_percent 20\n"
                + "full_penalty_level_gap 10\ntool test:pickaxe 8\n"));
        Track capped = new Track(MINING, Track.Kind.SKILL, 4, 100, 0, 0);
        equal(new MiningProficiency.ToolStatus(4, 9400, 2, 9600, 900), custom.status(capped.progress(0), "test:pickaxe"));
        equal(10_000, custom.speedBasisPoints(capped.progress(capped.capXp()), "test:pickaxe"));
        equal(10_000, custom.speedBasisPoints(rules.track(ENDURANCE).progress(0), "test:pickaxe"));
        var disabled = new MiningProficiency(0, 25, Map.of("test:pickaxe", 100));
        equal(10_000, disabled.speedBasisPoints(rules.track(MINING).progress(0), "test:pickaxe"));
        equal(MiningProficiency.Profile.EMPTY, custom.profile(null));
    }

    private static void proficiencyInvalid() throws Exception {
        String header = "version 1\nmax_speed_penalty_percent 40\nfull_penalty_level_gap 25\n";
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader(header + "tool test:a 0\n")));
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader(header + "tool test:a 5\ntool test:a 6\n")));
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader(header + "tool invalid 5\n")));
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader(header + "max_speed_penalty_percent 20\n")));
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader(header.replace("40", "41"))));
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader(header.replace("25", "0"))));
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader("version 1\n")));
        expect(IllegalArgumentException.class, () -> new MiningProficiency.ToolStatus(1, 5999, 0, 5999, 0));
        expect(IllegalArgumentException.class, () -> new MiningProficiency.Profile(5,
                Map.of("test:a", new MiningProficiency.ToolStatus(5, 9000, 5, 10000, 0))));
    }

    private static void proficiencyProfile() throws Exception {
        Track track = rules.track(MINING);
        for (int level : List.of(1, 5, 15, 29, 30, 50, 100)) {
            var progress = track.progress(track.xpForLevel(level));
            var profile = proficiency.profile(progress);
            equal(level, profile.level());
            equal(6, profile.tools().size());
            for (String id : profile.tools().keySet()) {
                equal(proficiency.speedBasisPoints(progress, id), profile.speedBasisPoints(id));
            }
            equal(10_000, profile.speedBasisPoints("test:unknown"));
            expect(UnsupportedOperationException.class, () -> profile.tools().clear());
        }
        equal(10_000, MiningProficiency.Profile.EMPTY.speedBasisPoints("minecraft:netherite_pickaxe"));
    }

    private static void proficiencyNext() {
        var novice = rules.track(MINING).progress(0);
        equal(new MiningProficiency.ToolStatus(30, 6000, 6, 6160, 3000),
                proficiency.status(novice, "minecraft:diamond_pickaxe"));
        equal(new MiningProficiency.ToolStatus(50, 6000, 26, 6160, 3000),
                proficiency.status(novice, "minecraft:netherite_pickaxe"));
        equal(new MiningProficiency.ToolStatus(15, 7760, 2, 7920, 1680),
                proficiency.status(novice, "minecraft:iron_pickaxe"));
        equal("Next Lv. 2: 79.20%", proficiency.status(novice, "minecraft:iron_pickaxe").nextLabel());
        equal("No speed penalty", proficiency.status(novice, "minecraft:wooden_pickaxe").nextLabel());
        equal("60.00%", MiningProficiency.speedLabel(6000));
    }

    private static void proficiencyNextExact() {
        Track track = rules.track(MINING);
        var custom = new MiningProficiency(1, 1000, Map.of("test:pickaxe", 100));
        for (var policy : List.of(proficiency, custom)) {
            for (String id : policy.profile(track.progress(0)).tools().keySet()) {
                for (int level = 1; level <= track.maxLevel(); level++) {
                    var status = policy.status(track.progress(track.xpForLevel(level)), id);
                    int next = 0, nextSpeed = status.speedBasisPoints();
                    for (int future = level + 1; future <= track.maxLevel(); future++) {
                        int speed = policy.speedBasisPoints(track.progress(track.xpForLevel(future)), id);
                        if (speed > status.speedBasisPoints()) {
                            next = future;
                            nextSpeed = speed;
                            break;
                        }
                    }
                    equal(next, status.nextImprovementLevel());
                    equal(nextSpeed, status.nextSpeedBasisPoints());
                }
            }
        }
        expectUncheckedInvalidStatus();
    }

    private static void expectUncheckedInvalidStatus() {
        try {
            new MiningProficiency.ToolStatus(30, 6000, 6, 6000, 3000);
            throw new AssertionError("Non-improving next status accepted");
        } catch (IllegalArgumentException expected) {}
    }

    private static void proficiencyReadout() {
        var store = new ProgressionStore();
        UUID actor = UUID.randomUUID();
        var before = proficiency.profile(store.progress(actor, rules, MINING));
        for (int i = 0; i < 10; i++) store.award(actor, rules, "rpg_core:mine_stone");
        var after = proficiency.profile(store.progress(actor, rules, MINING));
        equal(1, before.level());
        equal(2, after.level());
        equal(7760, before.speedBasisPoints("minecraft:iron_pickaxe"));
        equal(7920, after.speedBasisPoints("minecraft:iron_pickaxe"));
        equal(6000, before.speedBasisPoints("minecraft:diamond_pickaxe"));
        equal(6000, after.speedBasisPoints("minecraft:diamond_pickaxe"));
        equal(6, after.tools().get("minecraft:diamond_pickaxe").nextImprovementLevel());
        equal(before.orderedTools().stream().map(Map.Entry::getKey).toList(),
                after.orderedTools().stream().map(Map.Entry::getKey).toList());
        equal(List.of("minecraft:wooden_pickaxe", "minecraft:stone_pickaxe", "minecraft:golden_pickaxe",
                "minecraft:iron_pickaxe", "minecraft:diamond_pickaxe", "minecraft:netherite_pickaxe"),
                after.orderedTools().stream().map(Map.Entry::getKey).toList());
    }

    private static void miningWearRates() {
        var track = rules.track(MINING);
        var novice = track.progress(0);
        var expected = Map.of("wooden", 0, "stone", 480, "golden", 1080, "iron", 1680,
                "diamond", 3000, "netherite", 3000);
        for (var entry : expected.entrySet()) {
            String id = "minecraft:" + entry.getKey() + "_pickaxe";
            equal(entry.getValue(), proficiency.extraWearBasisPoints(novice, id));
            equal(entry.getValue(), proficiency.profile(novice).tools().get(id).extraWearBasisPoints());
            int previous = entry.getValue();
            for (int level = 2; level <= track.maxLevel(); level++) {
                int next = proficiency.extraWearBasisPoints(track.progress(track.xpForLevel(level)), id);
                equal(true, next <= previous && next >= 0);
                previous = next;
            }
            equal(0, previous);
        }
        equal(0, proficiency.extraWearBasisPoints(novice, "test:unknown_pickaxe"));
        equal(0, proficiency.extraWearBasisPoints(null, "minecraft:diamond_pickaxe"));
        equal(0, proficiency.extraWearBasisPoints(rules.track(ENDURANCE).progress(0), "minecraft:diamond_pickaxe"));
    }

    private static void miningWearPolicy() throws Exception {
        String legacy = "version 1\nmax_speed_penalty_percent 40\nfull_penalty_level_gap 25\ntool test:a 30\n";
        var novice = rules.track(MINING).progress(0);
        var old = MiningProficiency.parse(new StringReader(legacy));
        equal(3000, old.extraWearBasisPoints(novice, "test:a"));
        var disabled = MiningProficiency.parse(new StringReader(legacy + "max_extra_wear_percent 0\n"));
        equal(0, disabled.extraWearBasisPoints(novice, "test:a"));
        equal(old.speedBasisPoints(novice, "test:a"), disabled.speedBasisPoints(novice, "test:a"));
        var onlyWear = new MiningProficiency(0, 12, 25, Map.of("test:a", 30));
        equal(new MiningProficiency.ToolStatus(30, 10000, 0, 10000, 1200), onlyWear.status(novice, "test:a"));
        var lowCap = new Track(MINING, Track.Kind.SKILL, 4, 100, 0, 0);
        equal(360, old.extraWearBasisPoints(lowCap.progress(0), "test:a"));
        equal(0, old.extraWearBasisPoints(lowCap.progress(lowCap.capXp()), "test:a"));
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader(legacy + "max_extra_wear_percent 31\n")));
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader(legacy + "max_extra_wear_percent -1\n")));
        expect(IOException.class, () -> MiningProficiency.parse(new StringReader(legacy
                + "max_extra_wear_percent 0\nmax_extra_wear_percent 30\n")));
    }

    private static void miningWearAccumulation() {
        int remainder = 0, attempts = 0;
        for (int block = 0; block < 10; block++) {
            var c = MiningWear.accrue(remainder, 3000);
            remainder = c.remainder();
            attempts += c.damageAttempts();
        }
        equal(3, attempts);
        equal(0, remainder);
        var first = MiningWear.accrue(0, 3000);
        var second = MiningWear.accrue(0, 3000);
        equal(first, second);
        // Simulate persisted integer remainder, transfer, mastery (zero rate), then resuming.
        var restored = MiningWear.accrue(first.remainder(), 0);
        equal(first, restored);
        restored = MiningWear.accrue(restored.remainder(), 3000);
        equal(6000, restored.remainder());
        equal(3000, second.remainder());
        restored = MiningWear.accrue(restored.remainder(), 3000);
        restored = MiningWear.accrue(restored.remainder(), 3000);
        equal(new MiningWear.Charge(2000, 1), restored);
        // Over mixed rates, integer charge plus fraction conserves total extra wear.
        int sum = 0;
        remainder = attempts = 0;
        for (int rate : List.of(1680, 0, 480, 3000, 1080, 3000, 3000, 1560, 0)) {
            sum += rate;
            var c = MiningWear.accrue(remainder, rate);
            remainder = c.remainder();
            attempts += c.damageAttempts();
        }
        equal(sum, attempts * MiningProficiency.FULL_SPEED + remainder);
    }

    private static void miningWearInvalid() throws Exception {
        expect(IllegalArgumentException.class, () -> MiningWear.accrue(-1, 100));
        expect(IllegalArgumentException.class, () -> MiningWear.accrue(10000, 100));
        expect(IllegalArgumentException.class, () -> MiningWear.accrue(0, -1));
        expect(IllegalArgumentException.class, () -> MiningWear.accrue(0, 3001));
        expect(IllegalArgumentException.class, () -> new MiningWear.Charge(0, 2));
        expect(IllegalArgumentException.class, () -> new MiningProficiency.ToolStatus(1, 10000, 0, 10000, 3001));
        expect(IllegalArgumentException.class, () -> new MiningProficiency.Profile(30,
                Map.of("test:a", new MiningProficiency.ToolStatus(30, 10000, 0, 10000, 1))));
    }

    private static void miningWearProgression() {
        UUID player = UUID.randomUUID(), npc = UUID.randomUUID();
        var store = new ProgressionStore();
        for (int i = 0; i < 10; i++) {
            store.award(player, rules, "rpg_core:mine_stone");
            store.award(npc, rules, "rpg_core:mine_stone");
        }
        var playerProgress = store.progress(player, rules, MINING);
        var npcProgress = store.progress(npc, rules, MINING);
        equal(2, playerProgress.level());
        equal(1560, proficiency.extraWearBasisPoints(playerProgress, "minecraft:iron_pickaxe"));
        equal(proficiency.profile(playerProgress), proficiency.profile(npcProgress));
        equal(40L, store.totalXp(player, MINING));
        equal("Extra wear: +15.60%", proficiency.profile(playerProgress).tools().get("minecraft:iron_pickaxe").wearLabel());
    }

    private static void miningWearReceipts() {
        var pending = new MiningWear.Pending<Object, Object>();
        var tool = new Object();
        var otherTool = new Object();
        var block = new Object();
        var otherBlock = new Object();
        UUID actor = UUID.randomUUID(), otherActor = UUID.randomUUID();
        pending.capture(1, actor, block, tool, 10, 3000);
        equal(0, pending.claim(1, actor, block, tool, 10, false, true));
        equal(0, pending.claim(1, actor, block, tool, 10, true, true));
        pending.capture(1, actor, block, tool, 10, 3000);
        equal(0, pending.claim(1, actor, block, otherTool, 10, true, true));
        pending.capture(1, actor, block, tool, 10, 3000);
        equal(0, pending.claim(1, otherActor, block, tool, 10, true, true));
        pending.capture(1, actor, block, tool, 10, 3000);
        equal(0, pending.claim(1, actor, otherBlock, tool, 10, true, true));
        pending.capture(1, actor, block, tool, 10, 3000);
        equal(0, pending.claim(1, actor, block, tool, 11, true, true));
        pending.capture(1, actor, block, tool, 10, 3000);
        equal(0, pending.claim(1, actor, block, tool, 10, true, false));
        pending.capture(1, actor, block, tool, 10, 3000);
        pending.forget(1);
        equal(0, pending.claim(1, actor, block, tool, 10, true, true));
        pending.capture(1, actor, block, tool, 10, 3000);
        pending.capture(2, actor, block, otherTool, 7, 1680);
        equal(3000, pending.claim(1, actor, block, tool, 10, true, true));
        equal(0, pending.claim(1, actor, block, tool, 10, true, true));
        equal(1680, pending.claim(2, actor, block, otherTool, 7, true, true));
    }

    private static byte[] bytes(ProgressionStore store) throws IOException {
        var output = new ByteArrayOutputStream();
        store.write(output);
        return output.toByteArray();
    }

    private static void techniqueEffects() {
        var store = new ProgressionStore();
        var actor = UUID.randomUUID();
        var rapid = MiningTechniques.Mode.RAPID;
        var precise = MiningTechniques.Mode.PRECISE;
        equal(MiningTechniques.Effect.NEUTRAL, techniques.effect(store, rules, actor, MiningTechniques.Mode.NORMAL));
        equal(new MiningTechniques.Effect(11000, 1000), techniques.effect(store, rules, actor, rapid));
        equal(new MiningTechniques.Effect(8000, -1000), techniques.effect(store, rules, actor, precise));
        equal(6600, techniques.effect(store, rules, actor, rapid).speed(6000));
        equal(3000, techniques.effect(store, rules, actor, rapid).wear(3000));
        equal(0, techniques.effect(store, rules, actor, precise).wear(500));
        // A single harvest changes familiarity even below the old first level boundary.
        store.award(actor, rules, rapid.action());
        var afterOne = techniques.effect(store, rules, actor, rapid);
        if (afterOne.speedBasisPoints() <= 11000 || afterOne.wearAdjustment() >= 1000)
            throw new AssertionError("First practice should improve the technique without a level threshold");
        for (int i = 0; i < 9; i++) store.award(actor, rules, rapid.action());
        var profile = techniques.profile(store, rules, actor, rapid);
        equal(Set.of(MiningTechniques.Mode.values()), profile.available());
        equal(rapid, profile.selected());
        equal(new MiningTechniques.Effect(8000, -1000), techniques.effect(store, rules, actor, precise));
        if (profile.selectedEffect().speedBasisPoints() <= afterOne.speedBasisPoints())
            throw new AssertionError("Practice should improve rapid speed");
        var cappedRules = parse(currentDefaults.replace(rapid.track() + "=4", rapid.track() + "=1000000"));
        for (int i = 0; i < 10; i++) store.award(actor, cappedRules, rapid.action());
        equal(new MiningTechniques.Effect(13000, 500), techniques.effect(store, cappedRules, actor, rapid));
        equal(new MiningTechniques.Effect(11000, 1000), techniques.profile(store, rules, UUID.randomUUID(), rapid).selectedEffect());
    }

    private static void techniqueAwards() {
        var store = new ProgressionStore();
        var player = UUID.randomUUID();
        var npc = UUID.randomUUID();
        var rapid = MiningTechniques.Mode.RAPID;
        var precision = MiningTechniques.Mode.PRECISE;
        var standard = MiningTechniques.Mode.NORMAL;
        String stone = MiningCategory.ROCK.action();
        String salvage = MiningCategory.SALVAGE_MASONRY.action();
        var natural = techniques.actions(rules, stone, rapid);
        equal(List.of(stone, rapid.action()), natural);
        equal(Map.of(MINING, 4L, ENDURANCE, 1L, rapid.track(), 4L), store.awardTogether(player, rules, natural));
        equal(store.awardTogether(npc, rules, natural), Map.of(MINING, 4L, ENDURANCE, 1L, rapid.track(), 4L));
        equal(techniques.profile(store, rules, player, rapid), techniques.profile(store, rules, npc, rapid));
        equal(List.of(stone), techniques.actions(rules, stone, standard));
        equal(List.of(salvage), techniques.actions(rules, salvage, precision));
        store.awardTogether(player, rules, techniques.actions(rules, salvage, precision));
        equal(0L, store.totalXp(player, precision.track()));
        equal(4L, store.totalXp(player, rapid.track()));
        store.awardTogether(player, rules, techniques.actions(rules, stone, precision));
        equal(4L, store.totalXp(player, precision.track()));
        equal(4L, store.totalXp(player, rapid.track()));
    }

    private static void techniqueAtomic() throws Exception {
        var store = new ProgressionStore();
        var actor = UUID.randomUUID();
        expect(IllegalArgumentException.class, () -> store.awardTogether(actor, rules, List.of(MINE, "rpg_core:invalid")));
        equal(0L, store.totalXp(actor, MINING));
        equal(0L, store.totalXp(actor, ENDURANCE));
        expect(IllegalArgumentException.class, () -> store.awardTogether(actor, rules, List.of(MINE, MINE)));
        equal(0L, store.totalXp(actor, MINING));
    }

    private static void techniquePersistence() throws Exception {
        var dir = Files.createTempDirectory("rpg-technique-test");
        var selections = new TechniqueSelections();
        var store = new ProgressionStore();
        var a = UUID.randomUUID();
        var b = UUID.randomUUID();
        var rapid = MiningTechniques.Mode.RAPID;
        var precision = MiningTechniques.Mode.PRECISE;
        var standard = MiningTechniques.Mode.NORMAL;
        Path data = dir.resolve("progression.dat"), selection = dir.resolve("mining-techniques.dat");
        try {
            equal(standard, TechniqueSelections.load(selection).get(a));
            selections.select(a, rapid);
            selections.select(b, precision);
            equal(0L, store.totalXp(a, rapid.track()));
            store.awardTogether(a, rules, techniques.actions(rules, MINE, rapid));
            ProgressionFile.save(data, store);
            selections.save(selection);
            var loaded = TechniqueSelections.load(selection);
            var xp = ProgressionFile.load(data);
            equal(rapid, loaded.get(a));
            equal(precision, loaded.get(b));
            equal(4L, xp.totalXp(a, rapid.track()));
            equal(0L, xp.totalXp(b, rapid.track()));
            equal(standard, TechniqueSelections.load(dir.resolve("other-world.dat")).get(a));
            loaded.select(a, standard);
            loaded.save(selection);
            equal(standard, TechniqueSelections.load(selection).get(a));
            equal(precision, TechniqueSelections.load(selection).get(b));
        } finally {
            Files.deleteIfExists(data);
            Files.deleteIfExists(selection);
            Files.deleteIfExists(dir);
        }
    }

    private static void techniqueMigration() throws Exception {
        var dir = Files.createTempDirectory("rpg-techniques-migration");
        Path file = dir.resolve("progression.rules");
        Path backup = dir.resolve("progression.rules.pre-mining-techniques.bak");
        var rapid = MiningTechniques.Mode.RAPID;
        String prior = String.join("\n", currentDefaults.lines().filter(l -> !l.contains("Phase 2.4.4")
                && !l.startsWith("track technique ") && !l.startsWith("action rpg_core:train_")).toList()) + "\n";
        prior += "track technique " + rapid.track() + " 20 5000 0 0\n";
        prior += "action " + rapid.action() + " " + rapid.track() + "=7\n";
        try {
            Files.writeString(file, prior);
            equal(true, RulesFileUpgrade.enableMiningTechniques(file, currentDefaults));
            equal(prior, Files.readString(backup));
            var migrated = Rules.parse(Files.newBufferedReader(file));
            equal(20, migrated.track(rapid.track()).maxLevel());
            equal(7L, migrated.awardsFor(rapid.action()).get(rapid.track()));
            equal(rules.awardsFor(MINE), migrated.awardsFor(MINE));
            equal(true, techniques.available(migrated, MiningTechniques.Mode.PRECISE));
            equal(false, RulesFileUpgrade.enableMiningTechniques(file, currentDefaults));
            Files.writeString(file, Files.readString(file).replace("action " + rapid.action() + " " + rapid.track() + "=7", ""));
            equal(false, RulesFileUpgrade.enableMiningTechniques(file, currentDefaults));
            equal(false, techniques.available(Rules.parse(Files.newBufferedReader(file)), rapid));
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(backup);
            Files.deleteIfExists(dir);
        }
    }

    private static void techniqueReceipt() {
        var actor = UUID.randomUUID();
        var rapid = MiningTechniques.Mode.RAPID;
        var precision = MiningTechniques.Mode.PRECISE;
        var receipts = new CompletedBlockActions();
        var selection = new TechniqueSelections();
        selection.select(actor, rapid);
        String stone = MiningCategory.ROCK.action();
        equal(true, receipts.offer(new CompletedBlockActions.Receipt(1, actor, stone, selection.get(actor)), true, true, true, false));
        selection.select(actor, precision);
        equal(false, receipts.offer(new CompletedBlockActions.Receipt(1, actor, stone, selection.get(actor)), true, true, true, false));
        equal(false, receipts.offer(new CompletedBlockActions.Receipt(2, actor, stone, selection.get(actor)), true, true, true, true));
        equal(true, receipts.offer(new CompletedBlockActions.Receipt(3, actor, stone, selection.get(actor)), true, true, true, false));
        var completed = receipts.finish(pos -> pos == 1L);
        equal(1, completed.size());
        equal(rapid, completed.getFirst().technique());
        var store = new ProgressionStore();
        var receipt = completed.getFirst();
        store.awardTogether(receipt.actor(), rules, techniques.actions(rules, receipt.action(), receipt.technique()));
        equal(4L, store.totalXp(actor, rapid.track()));
        equal(0L, store.totalXp(actor, precision.track()));
        equal(List.of(), receipts.finish(pos -> true));
    }

    private static void techniqueInvalid() throws Exception {
        var rapid = MiningTechniques.Mode.RAPID;
        var actor = UUID.randomUUID();
        expect(IOException.class, () -> MiningTechniques.parse(new StringReader("version 2")));
        expect(IOException.class, () -> MiningTechniques.parse(new StringReader("version 1\ntechnique rapid 4999 12000 0 0")));
        expect(IOException.class, () -> MiningTechniques.parse(new StringReader("version 1\ntechnique rapid 11000 12000 0 0\ntechnique rapid 11000 12000 0 0")));
        expect(IllegalArgumentException.class, () -> MiningTechniques.Mode.fromWire(3));
        expect(IllegalArgumentException.class, () -> new MiningTechniques.Profile(rapid, Set.of(), MiningTechniques.Effect.NEUTRAL));
        var disabled = MiningTechniques.parse(new StringReader("version 1"));
        equal(MiningTechniques.Mode.NORMAL, disabled.active(rules, rapid));
        equal(List.of(MINE), disabled.actions(rules, MINE, rapid));
        equal(MiningTechniques.Profile.EMPTY, disabled.profile(new ProgressionStore(), rules, actor, rapid));
        var modified = parse(currentDefaults.replace(rapid.track() + "=4", rapid.track() + "=4 " + MINING + "=4"));
        equal(false, techniques.available(modified, rapid));
    }

    private static void hiddenPracticePresentation() throws Exception {
        var store = new ProgressionStore();
        var actor = UUID.randomUUID();
        var rapid = MiningTechniques.Mode.RAPID;
        var hidden = rules.track(rapid.track());
        var stone = MiningCategory.ROCK.action();
        AwardNotice previous = null;
        for (int i = 0; i < 10; i++) {
            var award = store.awardTogether(actor, rules, techniques.actions(rules, stone, rapid));
            var notice = AwardNotice.capture(store, rules, actor, award);
            equal(Set.of(MINING, ENDURANCE), new HashSet<>(notice.gains().stream().map(g -> g.progress().id()).toList()));
            previous = notice;
        }
        equal(40L, store.totalXp(actor, rapid.track()));
        equal(22, SkillSnapshot.capture(store, rules, actor).entries().size());
        equal(false, SkillSnapshot.capture(store, rules, actor).entries().stream().anyMatch(e -> e.id().equals(rapid.track())));
        equal(2, entry(SkillSnapshot.capture(store, rules, actor), MINING).level());
        equal(true, previous.gains().stream().anyMatch(g -> g.progress().id().equals(MINING) && g.leveledUp()));
        expect(IllegalArgumentException.class, () -> SkillSnapshot.entry(hidden, 40));
        expect(IllegalArgumentException.class, () -> AwardNotice.capture(store, rules, actor, Map.of(rapid.track(), 4L)));
    }

    private static void legacyTechniquePractice() throws Exception {
        var actor = UUID.randomUUID();
        var store = new ProgressionStore();
        var precise = MiningTechniques.Mode.PRECISE;
        var legacy = parse(currentDefaults + "\ntrack technique rpg_core:mining_selective 100 4000 600 28\n"
                + "action rpg_core:train_selective_extraction rpg_core:mining_selective=4\n");
        var oldConfig = MiningTechniques.parse(new StringReader("version 1\ntechnique rapid 11000 13000 1000 500\n"
                + "technique precision 8000 9500 -1000 -2500\ntechnique selective 9000 10000 -500 -1000\n"));
        equal(techniques.profile(store, rules, actor, precise), oldConfig.profile(store, legacy, actor, precise));
        for (int i = 0; i < 10; i++) store.award(actor, legacy, "rpg_core:train_selective_extraction");
        equal(40L, store.totalXp(actor, "rpg_core:mining_selective"));
        equal(0L, store.totalXp(actor, precise.track()));
        var trained = techniques.effect(store, rules, actor, precise);
        if (trained.speedBasisPoints() <= 8000) throw new AssertionError("Legacy Selective practice should carry over");
        var comparison = UUID.randomUUID();
        for (int i = 0; i < 10; i++) store.award(comparison, rules, precise.action());
        equal(trained, techniques.effect(store, rules, comparison, precise));
        var dir = Files.createTempDirectory("legacy-technique-preferences");
        Path file = dir.resolve("mining-techniques.dat");
        try {
            Files.writeString(file, "version 1\n" + actor + " SELECTIVE\n" + comparison + " PRECISION\n");
            var loaded = TechniqueSelections.load(file);
            equal(precise, loaded.get(actor));
            equal(precise, loaded.get(comparison));
            loaded.save(file);
            equal(precise, TechniqueSelections.load(file).get(actor));
        } finally { Files.deleteIfExists(file); Files.deleteIfExists(dir); }
    }

    private static final String OVERWORLD = "minecraft:overworld", IRON_ORE = "minecraft:iron_ore";
    private static Geology.Profile deposit(Geology g, long seed, String dimension, int x, int y, int z,
                                           String block, MiningCategory category) {
        return g.resolve(seed, dimension, x, y, z, block, category, false).orElseThrow();
    }

    private static void geologyCoverage(Path resources) throws IOException {
        var categories = Map.of("training_ores", MiningCategory.ORE, "training_rich_ores", MiningCategory.RICH_ORE,
                "training_self_drop_ores", MiningCategory.SELF_DROP_ORE, "training_crystals", MiningCategory.CRYSTAL);
        var expected = new HashSet<String>();
        for (var e : categories.entrySet()) {
            String json = Files.readString(resources.resolve("data/rpg_core/tags/block/" + e.getKey() + ".json"));
            var matcher = java.util.regex.Pattern.compile("\"(minecraft:[a-z0-9_]+)\"").matcher(json);
            while (matcher.find()) {
                String id = matcher.group(1);
                expected.add(id);
                equal(true, geology.resolve(4, OVERWORLD, 5, -1, 9, id, e.getValue(), false).isPresent());
            }
        }
        expected.add("minecraft:amethyst_block");
        equal(expected, geology.mappedBlocks());
        equal(25, geology.mappedBlocks().size());
        equal("rpg_core:amethyst", deposit(geology, 4, OVERWORLD, 5, -1, 9,
                "minecraft:amethyst_block", MiningCategory.ROCK).key().material());
    }

    private static void geologyDeterminism() throws Exception {
        var p = deposit(geology, 8675309L, OVERWORLD, -24, -32, 7, IRON_ORE, MiningCategory.ORE);
        // A value-based profile is identical regardless of tool, actor, query order, and host variant.
        equal(p, deposit(geology, 8675309L, OVERWORLD, -24, -32, 7, "minecraft:deepslate_iron_ore", MiningCategory.ORE));
        equal(p, deposit(geology, 8675309L, OVERWORLD, -24, -32, 7, "minecraft:raw_iron_block", MiningCategory.RICH_ORE));
        var byPocket = new HashMap<Geology.DepositKey, Geology.Profile>();
        for (int x = -32; x <= 32; x++) {
            var current = deposit(geology, 8675309L, OVERWORLD, x, -32, 7, IRON_ORE, MiningCategory.ORE);
            var earlier = byPocket.putIfAbsent(current.key(), current);
            if (earlier != null) equal(earlier, current);
        }
        if (byPocket.size() < 2 || byPocket.size() > 10) throw new AssertionError("Expected coherent pockets");
        var reloaded = Geology.parse(new StringReader(geologyDefaults));
        equal(p, deposit(reloaded, 8675309L, OVERWORLD, -24, -32, 7, IRON_ORE, MiningCategory.ORE));
        for (int x = 32; x >= -32; x--) {
            var current = deposit(reloaded, 8675309L, OVERWORLD, x, -32, 7, IRON_ORE, MiningCategory.ORE);
            equal(byPocket.get(current.key()), current);
        }
        // Pin the version-1 algorithm so future refactoring cannot silently alter existing worlds.
        equal(new Geology.Profile(new Geology.DepositKey(OVERWORLD, "rpg_core:iron", -2, -2, 0),
                -1, -1, 0, 4895, 7136, 1025, Map.of("rpg_core:sulfur", 182)), p);
    }

    private static void geologyIsolation() {
        var p = deposit(geology, 8, OVERWORLD, 12, -10, 12, IRON_ORE, MiningCategory.ORE);
        var seedOther = deposit(geology, 9, OVERWORLD, 12, -10, 12, IRON_ORE, MiningCategory.ORE);
        equal(false, p.equals(seedOther));
        var nether = deposit(geology, 8, "minecraft:the_nether", 12, -10, 12, IRON_ORE, MiningCategory.ORE);
        equal(false, p.key().equals(nether.key()));
        var copper = deposit(geology, 8, OVERWORLD, 12, -10, 12, "minecraft:copper_ore", MiningCategory.ORE);
        equal(false, p.key().equals(copper.key()));
        equal(p.regionX(), copper.regionX());
        equal(p.regionY(), copper.regionY());
        equal(p.regionZ(), copper.regionZ());
        var far = deposit(geology, 8, OVERWORLD, 520, -10, 12, IRON_ORE, MiningCategory.ORE);
        equal(false, p.key().equals(far.key()));
        equal(false, p.regionX() == far.regionX());
        equal(false, p.purity() == far.purity() && p.stability() == far.stability());
    }

    private static void geologyComposition() {
        var found = new HashSet<String>();
        var absent = new HashSet<String>();
        for (String block : geology.mappedBlocks()) {
            for (int i = 0; i < 100; i++) {
                var p = deposit(geology, 123456, OVERWORLD, i * 19 - 1500, i % 96 - 64, -400, block, MiningCategory.ORE);
                int secondary = p.secondary().values().stream().mapToInt(Integer::intValue).sum();
                equal(Geology.SCALE, p.purity() + p.gangue() + secondary);
                if (p.purity() < 1 || p.gangue() < 0 || p.stability() < 0 || p.stability() > Geology.SCALE
                        || p.magicalAffinity() < 0 || p.magicalAffinity() > Geology.SCALE)
                    throw new AssertionError("Invalid geology bounds");
                if (p.secondary().containsKey(p.key().material())) throw new AssertionError("Primary is not secondary");
                if (p.secondary().isEmpty()) absent.add(p.key().material());
                else found.add(p.key().material());
                equal(p, deposit(geology, 123456, OVERWORLD, i * 19 - 1500, i % 96 - 64, -400, block, MiningCategory.ORE));
            }
        }
        equal(11, found.size());
        equal(11, absent.size());
    }

    private static void geologyDepth() throws Exception {
        String config = """
                version 1
                scale 16 128
                material test:ore 1000 7000 6000 6000 0 0
                blocks test:ore test:ore_block
                secondary test:ore test:always 10000 1000 1000
                secondary test:ore test:never 0 1000 1000
                """;
        var deep = Geology.parse(new StringReader(config + "depth minecraft:overworld 1000 1\n"));
        var shallow = Geology.parse(new StringReader(config + "depth minecraft:overworld -1000 1\n"));
        var a = deposit(deep, 1, OVERWORLD, -40, 12, -8, "test:ore_block", MiningCategory.ORE);
        var b = deposit(shallow, 1, OVERWORLD, -40, 12, -8, "test:ore_block", MiningCategory.ORE);
        equal(a.key(), b.key());
        equal(1200, a.purity() - b.purity());
        equal(6000, a.stability());
        equal(0, a.magicalAffinity());
        equal(Map.of("test:always", 1000), a.secondary());
        // Geology is independent of skill/actor progression, and rules can omit all deposits.
        var store = new ProgressionStore();
        store.markSaved();
        equal(a, deposit(deep, 1, OVERWORLD, -40, 12, -8, "test:ore_block", MiningCategory.ORE));
        equal(false, store.isDirty());
        equal(Set.of(), Geology.parse(new StringReader("version 1")).mappedBlocks());
    }

    private static void geologyEligibility() {
        equal(Optional.empty(), geology.resolve(7, OVERWORLD, 0, 0, 0, IRON_ORE, MiningCategory.ORE, true));
        equal(Optional.empty(), geology.resolve(7, OVERWORLD, 0, 0, 0, IRON_ORE, MiningCategory.SALVAGE_MASONRY, false));
        equal(Optional.empty(), geology.resolve(7, OVERWORLD, 0, 0, 0, IRON_ORE, null, false));
        equal(Optional.empty(), geology.resolve(7, OVERWORLD, 0, 0, 0, "minecraft:stone", MiningCategory.ROCK, false));
        equal(Optional.empty(), geology.resolve(7, OVERWORLD, 0, 0, 0, "minecraft:iron_block", MiningCategory.SALVAGE_MASONRY, false));
        equal(true, geology.resolve(7, OVERWORLD, 0, 0, 0, IRON_ORE, MiningCategory.ORE, false).isPresent());
    }

    private static void geologyInvalid() throws Exception {
        String base = "version 1\nmaterial test:iron 100 8000 100 9000 0 10000\nblocks test:iron test:ore\n";
        for (String invalid : List.of(
                "", "version 2", "version 1\nscale 7 128", "version 1\nscale 16 127",
                base + "scale 16 128\nscale 16 128", base + "depth minecraft:overworld 64 0",
                base + "depth minecraft:overworld 64 4\ndepth minecraft:overworld 64 4",
                base + "material test:iron 100 8000 100 9000 0 10000",
                base + "material test:other 0 8000 100 9000 0 10000",
                base + "material test:other 100 8000 9000 100 0 10000",
                base + "blocks test:iron test:ore",
                base + "blocks test:unknown test:other",
                base + "secondary test:iron test:iron 10000 1 2",
                base + "secondary test:iron test:other 10001 1 2",
                base + "secondary test:iron test:other 10000 1 2001",
                base + "secondary test:unknown test:other 10000 1 2",
                base + "secondary test:iron test:other 10000 1 2\nsecondary test:iron test:other 10000 1 2",
                base + "unknown foo")) {
            expect(IOException.class, () -> Geology.parse(new StringReader(invalid)));
        }
    }

    private static void geologyBounds() throws Exception {
        for (int x : List.of(Integer.MIN_VALUE, -30_000_000, -1, 0, 30_000_000, Integer.MAX_VALUE)) {
            var p = deposit(geology, Long.MIN_VALUE, OVERWORLD, x, x, x, IRON_ORE, MiningCategory.ORE);
            equal(p, deposit(geology, Long.MIN_VALUE, OVERWORLD, x, x, x, IRON_ORE, MiningCategory.ORE));
        }
        var p = deposit(geology, 17, OVERWORLD, -1, 0, -1, IRON_ORE, MiningCategory.ORE);
        expect(UnsupportedOperationException.class, () -> p.secondary().put("test:fake", 1));
        expect(UnsupportedOperationException.class, () -> geology.mappedBlocks().remove(IRON_ORE));
        var input = new HashMap<String, Integer>();
        input.put("test:other", 100);
        var profile = new Geology.Profile(p.key(), 0, 0, 0, 9000, 8000, 7000, input);
        input.clear();
        equal(Map.of("test:other", 100), profile.secondary());
        expect(IllegalArgumentException.class, () -> new Geology.Profile(p.key(), 0, 0, 0, 9900, 1, 1, Map.of("test:other", 101)));
        expect(IllegalArgumentException.class, () -> new Geology.Profile(p.key(), 0, 0, 0, 5000, 10001, 1, Map.of()));
        expect(IllegalArgumentException.class, () -> new Geology.Profile(p.key(), 0, 0, 0, 5000, 1, 1, Map.of(p.key().material(), 1)));
    }

    private static final GeologicalEnvironment.Sample STONE_SAMPLE =
            new GeologicalEnvironment.Sample(List.of("minecraft:stone", "minecraft:stone", "minecraft:stone"), "minecraft:plains");
    private static Geology.Profile baseIron() {
        return deposit(geology, 8675309L, OVERWORLD, -24, -32, 7, IRON_ORE, MiningCategory.ORE);
    }

    private static void environmentDisabled() throws Exception {
        var base = baseIron();
        var disabled = GeologicalEnvironment.parse(new StringReader("version 1\nenabled false"));
        equal(false, disabled.enabled());
        equal(true, environment.enabled());
        equal(base, disabled.assess(geology, 8675309L, base, STONE_SAMPLE).deposit());
        equal(base, GeologicalEnvironment.parse(new StringReader("version 1")).assess(geology, 8675309L, base,
                GeologicalEnvironment.Sample.UNKNOWN_SAMPLE).deposit());
        equal(base, baseIron()); // The original v1 geology algorithm and its pinned fixture stay unchanged.
    }

    private static void environmentHost() throws Exception {
        var base = baseIron();
        long seed = 8675309L;
        var sample = new GeologicalEnvironment.Sample(List.of("minecraft:tuff", "minecraft:stone", "minecraft:deepslate"),
                "minecraft:deep_dark");
        var deep = environment.assess(geology, seed, base, sample);
        equal("rpg_core:deep_rock", deep.conditions().hostFamily());
        equal("minecraft:tuff", deep.conditions().hostRock());
        equal("minecraft:deep_dark", deep.conditions().biome());
        var sameHost = environment.assess(geology, seed, base,
                new GeologicalEnvironment.Sample(sample.hostBlocks(), "minecraft:plains"));
        equal(true, deep.conditions().corruption() > sameHost.conditions().corruption());
        equal(true, deep.conditions().pressure() >= sameHost.conditions().pressure());
        var tied = environment.assess(geology, seed, base, new GeologicalEnvironment.Sample(
                List.of("minecraft:granite", "minecraft:basalt"), "minecraft:plains"));
        equal("rpg_core:igneous", tied.conditions().hostFamily());
        var volcanic = environment.assess(geology, seed, base, new GeologicalEnvironment.Sample(
                List.of("minecraft:basalt"), "minecraft:basalt_deltas"));
        var plain = environment.assess(geology, seed, base, STONE_SAMPLE);
        equal(true, volcanic.conditions().volcanic() > plain.conditions().volcanic());
        equal(true, volcanic.deposit().secondary().getOrDefault("rpg_core:sulfur", 0)
                >= plain.deposit().secondary().getOrDefault("rpg_core:sulfur", 0));
    }

    private static void environmentPressure() throws Exception {
        var shallowGeo = Geology.parse(new StringReader("version 1\ndepth minecraft:overworld -1000 1"));
        var deepGeo = Geology.parse(new StringReader("version 1\ndepth minecraft:overworld 1000 1"));
        var pressureOnly = GeologicalEnvironment.parse(new StringReader("""
                version 1
                enabled true
                effect pressure_purity 400
                effect pressure_stability 650
                material_pressure rpg_core:diamond 1600
                """));
        var iron = new Geology.Profile(baseIron().key(), 0, 0, 0, 4000, 5000, 1000, Map.of());
        var diamond = new Geology.Profile(new Geology.DepositKey(OVERWORLD, "rpg_core:diamond",
                iron.key().cellX(), iron.key().cellY(), iron.key().cellZ()), 0, 0, 0, 4000, 5000, 1000, Map.of());
        var far = pressureOnly.assess(shallowGeo, 8675309L, iron, STONE_SAMPLE);
        var deep = pressureOnly.assess(deepGeo, 8675309L, iron, STONE_SAMPLE);
        equal(8000, deep.conditions().pressure() - far.conditions().pressure());
        equal(320, deep.deposit().purity() - far.deposit().purity());
        equal(520, deep.deposit().stability() - far.deposit().stability());
        var crystal = pressureOnly.assess(deepGeo, 8675309L, diamond, STONE_SAMPLE);
        equal(deep.conditions(), crystal.conditions());
        equal(true, crystal.deposit().purity() > deep.deposit().purity());
    }

    private static void environmentComposition() throws Exception {
        var rules = GeologicalEnvironment.parse(new StringReader("""
                version 1
                enabled true
                dimension minecraft:overworld 10000 0 10000
                effect corruption_instability 2000
                effect corruption_affinity 1500
                secondary_heat rpg_core:sulfur 6000
                corruption_residue rpg_core:tainted_residue 900
                """));
        var base = new Geology.Profile(baseIron().key(), 0, 0, 0, 7000, 5000, 1000,
                Map.of("rpg_core:sulfur", 1000));
        var result = rules.assess(geology, 8675309L, base, STONE_SAMPLE);
        equal(10000, result.conditions().volcanic());
        equal(10000, result.conditions().corruption());
        equal(true, result.conditions().altered());
        equal(3000, result.deposit().stability());
        equal(2500, result.deposit().magicalAffinity());
        equal(Map.of("rpg_core:sulfur", 1600, "rpg_core:tainted_residue", 900), result.deposit().secondary());
        equal(500, result.deposit().gangue());
        var crowded = new Geology.Profile(base.key(), 0, 0, 0, 8700, 5000, 1000, Map.of("rpg_core:sulfur", 1000));
        var bounded = rules.assess(geology, 8675309L, crowded, STONE_SAMPLE).deposit();
        equal(0, bounded.gangue());
        equal(Map.of("rpg_core:sulfur", 1300), bounded.secondary());
        equal(base.secondary(), Map.of("rpg_core:sulfur", 1000)); // base is never mutated
        var full = new TreeMap<String, Integer>();
        for (int i = 0; i < 16; i++) full.put("test:m" + i, 100);
        var maximum = new Geology.Profile(base.key(), 0, 0, 0, 5000, 5000, 1000, full);
        equal(16, rules.assess(geology, 8675309L, maximum, STONE_SAMPLE).deposit().secondary().size());
    }

    private static void environmentDeterminism() throws Exception {
        var base = baseIron();
        var geoReload = Geology.parse(new StringReader(geologyDefaults));
        var envReload = GeologicalEnvironment.parse(new StringReader(environmentDefaults));
        var sample = new GeologicalEnvironment.Sample(List.of("minecraft:deepslate", "minecraft:stone", "minecraft:deepslate"),
                "minecraft:deep_dark");
        var a = environment.assess(geology, 8675309L, base, sample);
        var other = deposit(geoReload, 8675309L, OVERWORLD, -24, -32, 7, "minecraft:raw_iron_block", MiningCategory.RICH_ORE);
        equal(geology.anchor(8675309L, base.key()), geoReload.anchor(8675309L, other.key()));
        equal(a, envReload.assess(geoReload, 8675309L, other, sample));
        equal(true, a.deposit().key().equals(base.key()));
        equal(false, a.deposit().equals(base));
        var found = false;
        for (int x = -32; x < -16; x++) {
            var adjacent = deposit(geology, 8675309L, OVERWORLD, x, -32, 7, IRON_ORE, MiningCategory.ORE);
            if (adjacent.key().equals(base.key()) && x != -24) {
                found = true;
                equal(a, environment.assess(geology, 8675309L, adjacent, sample));
            }
        }
        equal(true, found);
        // Pin the environmental algorithm and default tuning for this version.
        equal(new GeologicalEnvironment.Assessment(
                new Geology.Profile(base.key(), -1, -1, 0, 4485, 5457, 5076,
                        Map.of("rpg_core:sulfur", 222, "rpg_core:tainted_residue", 848)),
                new GeologicalEnvironment.Conditions("rpg_core:deep_rock", "minecraft:deepslate",
                        "minecraft:deep_dark", 3744, 8470, 8750, 9423, true)), a);
    }

    private static void environmentSpatial() {
        var leyRules = new HashSet<Integer>();
        var heat = new HashSet<Integer>();
        var corruption = new HashSet<Integer>();
        int high = 0, low = 0;
        for (int x = -256; x <= 256; x += 16) for (int z = -256; z <= 256; z += 16) {
            var base = deposit(geology, 123L, OVERWORLD, x, -20, z, IRON_ORE, MiningCategory.ORE);
            var a = environment.assess(geology, 123L, base, STONE_SAMPLE);
            var c = a.conditions();
            leyRules.add(c.ley()); heat.add(c.volcanic()); corruption.add(c.corruption());
            if (c.ley() > 8000) high++;
            if (c.ley() == 0) low++;
            equal(a, environment.assess(geology, 123L, base, STONE_SAMPLE));
            var b = environment.assess(geology, 123L,
                    deposit(geology, 123L, OVERWORLD, x + 1, -20, z, IRON_ORE, MiningCategory.ORE), STONE_SAMPLE);
            // The smooth fields correlate in neighboring pockets; they do not jump independently per block.
            if (Math.abs(c.volcanic() - b.conditions().volcanic()) > 2000
                    || Math.abs(c.pressure() - b.conditions().pressure()) > 2000)
                throw new AssertionError("Unexpected environmental field discontinuity");
        }
        if (high < 10 || low < 10 || leyRules.size() < 10 || heat.size() < 10 || corruption.size() < 10)
            throw new AssertionError("Expected rich spatial variation and both ley corridors and quiet regions");
        var base = baseIron();
        var c = environment.assess(geology, 8675309L, base, STONE_SAMPLE).conditions();
        equal(false, c.equals(environment.assess(geology, 8675310L, base, STONE_SAMPLE).conditions()));
        var nether = deposit(geology, 8675309L, "minecraft:the_nether", -24, -32, 7, IRON_ORE, MiningCategory.ORE);
        equal(false, c.equals(environment.assess(geology, 8675309L, nether, STONE_SAMPLE).conditions()));
    }

    private static void environmentInvalid() throws Exception {
        String base = "version 1\nenabled true\n";
        for (String invalid : List.of("", "version 2", base + "enabled false", "version 1\nenabled yes",
                base + "scales 8 96 192 24", base + "scales 128 96 192 96",
                base + "thresholds 10000 6000", base + "thresholds 0 0",
                base + "host test:rock 10001 0 0 0 0 0",
                base + "host_blocks test:missing minecraft:stone",
                base + "host test:rock 0 0 0 0 0 0\nhost_blocks test:rock minecraft:stone minecraft:stone",
                base + "biome minecraft:plains 0 0 0\nbiome minecraft:plains 0 0 0",
                base + "dimension minecraft:overworld -10001 0 0",
                base + "effect nonexistent 1", base + "effect ley_affinity -1",
                base + "effect ley_affinity 1\neffect ley_affinity 2",
                base + "material_pressure test:ore 10001", base + "secondary_heat test:ore -1",
                base + "corruption_residue test:bad 10001", base + "unknown x"))
            expect(IOException.class, () -> GeologicalEnvironment.parse(new StringReader(invalid)));
    }

    private static void environmentBounds() throws Exception {
        for (String block : geology.mappedBlocks()) for (int i = -12; i < 12; i++) {
            var base = deposit(geology, i, OVERWORLD, i * 19, i * 3, -400, block, MiningCategory.ORE);
            var a = environment.assess(geology, i, base, GeologicalEnvironment.Sample.UNKNOWN_SAMPLE);
            var p = a.deposit();
            equal(10000, p.purity() + p.gangue() + p.secondary().values().stream().mapToInt(Integer::intValue).sum());
            equal(GeologicalEnvironment.UNKNOWN, a.conditions().hostFamily());
        }
        for (int x : List.of(Integer.MIN_VALUE, Integer.MAX_VALUE)) {
            var base = deposit(geology, Long.MIN_VALUE, OVERWORLD, x, x, x, IRON_ORE, MiningCategory.ORE);
            equal(environment.assess(geology, Long.MIN_VALUE, base, STONE_SAMPLE),
                    environment.assess(geology, Long.MIN_VALUE, base, STONE_SAMPLE));
        }
        var source = new ArrayList<>(List.of("minecraft:stone"));
        var sample = new GeologicalEnvironment.Sample(source, "minecraft:plains");
        source.clear();
        equal(List.of("minecraft:stone"), sample.hostBlocks());
        expect(UnsupportedOperationException.class, () -> sample.hostBlocks().clear());
        expect(IllegalArgumentException.class, () -> new GeologicalEnvironment.Sample(List.of("invalid"), "minecraft:plains"));
        expect(IllegalArgumentException.class, () -> new GeologicalEnvironment.Conditions("test:host", "test:rock", "test:biome", 10001, 0, 0, 0, false));
    }

    private static Rules parse(String text) {
        try { return Rules.parse(new StringReader(text)); }
        catch (IOException e) { throw new AssertionError(e); }
    }

    private static Geology.Profile qualityDeposit(int purity) {
        return new Geology.Profile(baseIron().key(), 0, 0, 0, purity, 5000, 1000, Map.of());
    }

    private static void qualityRetention() {
        var deposit = qualityDeposit(8000);
        var track = rules.track(MINING);
        var novice = track.progress(0);
        var master = track.progress(track.capXp());
        var modes = MiningTechniques.Mode.values();
        for (var mode : modes) {
            int raw = switch (mode) { case RAPID -> 4400; case NORMAL -> 5600; case PRECISE -> 6800; };
            var result = quality.evaluate(deposit, novice, mode, 10000, 0).orElseThrow();
            equal(raw, result.rawQuality());
            equal(raw / 500 * 500, result.value().quality());
            int mastered = switch (mode) { case RAPID -> 6800; case NORMAL -> 7600; case PRECISE -> 8000; };
            equal(mastered, quality.evaluate(deposit, master, mode, 10000, 10000).orElseThrow().rawQuality());
        }
        var loss = quality.evaluate(deposit, novice, MiningTechniques.Mode.NORMAL, 6000, 0).orElseThrow();
        equal(6300, loss.retention());
        equal(5040, loss.rawQuality());
        equal(5000, loss.value().quality());
    }

    private static void qualityMonotonic() {
        var track = rules.track(MINING);
        for (var mode : MiningTechniques.Mode.values()) {
            int prior = 0;
            for (int level = 1; level <= track.maxLevel(); level++) {
                var progress = track.progress(track.xpForLevel(level));
                int last = prior;
                for (int familiarity = 0; familiarity <= 10000; familiarity += 1000) {
                    var result = quality.evaluate(qualityDeposit(8435), progress, mode, 10000, familiarity).orElseThrow();
                    equal(true, result.rawQuality() >= last && result.rawQuality() <= 8435);
                    equal(true, result.value().quality() <= result.rawQuality());
                    if (familiarity == 0) prior = result.rawQuality();
                    last = result.rawQuality();
                }
            }
        }
    }

    private static void qualityBands() throws Exception {
        var id = "rpg_core:iron";
        int[] thresholds = {0, 2500, 4500, 6000, 7500, 9000};
        var grades = MaterialQuality.Grade.values();
        for (int i = 0; i < thresholds.length; i++) {
            equal(grades[i], new MaterialQuality.Value(id, thresholds[i]).grade());
            if (i > 0) equal(grades[i-1], new MaterialQuality.Value(id, thresholds[i]-1).grade());
        }
        var novice = rules.track(MINING).progress(0);
        var a = quality.evaluate(qualityDeposit(8000), novice, MiningTechniques.Mode.NORMAL, 10000, 0).orElseThrow();
        var b = quality.evaluate(qualityDeposit(8100), novice, MiningTechniques.Mode.NORMAL, 10000, 0).orElseThrow();
        equal(a.value(), b.value());
        equal(false, a.value().equals(new MaterialQuality.Value("rpg_core:gold", a.value().quality())));
        expect(IllegalArgumentException.class, () -> new MaterialQuality.Value(id, 10001));
        expect(IllegalArgumentException.class, () -> new MaterialQuality.Value("invalid", 5000));
    }

    private static void qualityEligibility() {
        equal(16, quality.mappedItems().size());
        equal(true, quality.matches("rpg_core:iron", "minecraft:raw_iron"));
        equal(true, quality.matches("rpg_core:gold", "minecraft:gold_nugget"));
        equal(true, quality.matches("rpg_core:ancient_alloy", "minecraft:ancient_debris"));
        equal(false, quality.matches("rpg_core:iron", "minecraft:raw_gold"));
        equal(false, quality.canGradeItem("minecraft:iron_ore"));
        equal(false, quality.canGradeItem("minecraft:stone"));
        var receipt = new CompletedBlockActions.Receipt(1, UUID.randomUUID(), MINE);
        var batch = new CompletedBlockActions();
        for (boolean accepted : new boolean[]{batch.offer(receipt, true, false, true, false),
                batch.offer(receipt, true, true, false, false), batch.offer(receipt, true, true, true, true)}) {
            equal(false, MaterialQuality.eligibleReceipt(accepted, true, MiningCategory.ORE));
        }
        equal(true, MaterialQuality.eligibleReceipt(batch.offer(receipt, true, true, true, false), true, MiningCategory.ORE));
        equal(false, MaterialQuality.eligibleReceipt(batch.offer(receipt, true, true, true, false), true, MiningCategory.ORE));
        equal(false, MaterialQuality.eligibleReceipt(true, false, MiningCategory.RICH_ORE));
        equal(false, MaterialQuality.eligibleReceipt(true, true, MiningCategory.SALVAGE_MASONRY));
        equal(false, MaterialQuality.eligibleReceipt(true, true, null));
    }

    private static void qualityParity() {
        var store = new ProgressionStore();
        var player = UUID.randomUUID();
        var npc = UUID.randomUUID();
        var mode = MiningTechniques.Mode.PRECISE;
        equal(0, techniques.familiarityBasisPoints(store, rules, player, mode));
        for (int i = 0; i < 100; i++) {
            store.awardTogether(player, rules, techniques.actions(rules, MINE, mode));
            store.awardTogether(npc, rules, techniques.actions(rules, MINE, mode));
        }
        int practiced = techniques.familiarityBasisPoints(store, rules, player, mode);
        equal(true, practiced > 0 && practiced < 10000);
        equal(practiced, techniques.familiarityBasisPoints(store, rules, npc, mode));
        equal(0, techniques.familiarityBasisPoints(store, rules, player, MiningTechniques.Mode.RAPID));
        equal(0, techniques.familiarityBasisPoints(store, rules, player, MiningTechniques.Mode.NORMAL));
        equal(quality.evaluate(qualityDeposit(8000), store.progress(player, rules, MINING), mode, 10000, practiced),
                quality.evaluate(qualityDeposit(8000), store.progress(npc, rules, MINING), mode, 10000,
                        techniques.familiarityBasisPoints(store, rules, npc, mode)));
    }

    private static void qualityRules() throws Exception {
        var disabled = MaterialQuality.parse(new StringReader(qualityDefaults.replace("enabled true", "enabled false")));
        equal(false, disabled.canGradeItem("minecraft:raw_iron"));
        equal(Optional.empty(), disabled.evaluate(qualityDeposit(8000), rules.track(MINING).progress(0),
                MiningTechniques.Mode.NORMAL, 10000, 0));
        for (var invalid : List.of(qualityDefaults.replace("band 500", "band 333"),
                qualityDefaults.replace("unfamiliarity_penalty 2500", "unfamiliarity_penalty 10001"),
                qualityDefaults.replace("style normal 7000 9500 0", "style normal 7000 9500 1"),
                qualityDefaults.replace("style rapid 5500 8000 500", "style rapid 9000 8000 500"),
                qualityDefaults.replace("style precise 8500 9800 200", "style precise 8500 9800 201"),
                qualityDefaults.replace("style precise 8500 9800 200", ""),
                qualityDefaults + "\nstyle rapid 5500 8000 500",
                qualityDefaults + "\ndrops rpg_core:iron minecraft:raw_iron",
                qualityDefaults + "\ndrops invalid minecraft:stone")) {
            expect(IOException.class, () -> MaterialQuality.parse(new StringReader(invalid)));
        }
        var changed = MaterialQuality.parse(new StringReader(qualityDefaults.replace("band 500", "band 100")));
        equal(100, changed.bandSize());
        equal(Optional.empty(), quality.evaluate(qualityDeposit(8000), null, MiningTechniques.Mode.NORMAL, 10000, 0));
    }

    private static void qualityDeterminism() throws Exception {
        var base = baseIron();
        var first = environment.assess(geology, 123, base, STONE_SAMPLE).deposit();
        var second = GeologicalEnvironment.parse(new StringReader(environmentDefaults))
                .assess(geology, 123, base, STONE_SAMPLE).deposit();
        var progress = rules.track(MINING).progress(1000);
        equal(quality.evaluate(first, progress, MiningTechniques.Mode.PRECISE, 10000, 1234),
                MaterialQuality.parse(new StringReader(qualityDefaults))
                        .evaluate(second, progress, MiningTechniques.Mode.PRECISE, 10000, 1234));
    }

    private static void qualityCache() {
        var cache = new GeologySampleCache(2);
        var anchor = new Geology.Anchor(0, 0, 0);
        int[] loads = {0};
        java.util.function.Supplier<GeologicalEnvironment.Sample> loader = () -> { loads[0]++; return STONE_SAMPLE; };
        cache.get(1, OVERWORLD, anchor, loader);
        cache.get(1, "minecraft:the_nether", anchor, loader);
        cache.get(1, OVERWORLD, anchor, loader);
        equal(2, loads[0]);
        cache.get(2, OVERWORLD, anchor, loader);
        equal(2, cache.size());
        cache.get(1, OVERWORLD, anchor, loader);
        equal(3, loads[0]);
        cache.get(1, "minecraft:the_nether", anchor, loader);
        equal(4, loads[0]);
    }

    private static void forestryCatalog() {
        equal(10, forestry.species().size());
        equal(40, forestry.blocks().size());
        for (String name : Forestry.VANILLA_SPECIES) {
            boolean fungus = name.equals("crimson") || name.equals("warped");
            var species = forestry.species().get("rpg_core:" + name + "_timber");
            for (String suffix : fungus ? List.of("_stem", "_hyphae") : List.of("_log", "_wood")) {
                String plain = "minecraft:" + name + suffix, stripped = "minecraft:stripped_" + name + suffix;
                equal(new Forestry.Timber(species, false), forestry.timber(plain));
                equal(new Forestry.Timber(species, true), forestry.timber(stripped));
                equal(true, Forestry.isVanillaTimber(plain));
                equal(true, Forestry.supports(forestry.speciesMask(), stripped));
            }
        }
        for (String id : List.of("minecraft:oak_planks", "minecraft:bamboo_block", "minecraft:mangrove_roots", "minecraft:oak_leaves",
                "minecraft:oak_sapling", "minecraft:stone", "minecraft:crimson_nylium"))
            equal(false, Forestry.isVanillaTimber(id));
        expectImmutableForestry();
    }
    private static void expectImmutableForestry() {
        try { forestry.blocks().clear(); throw new AssertionError("Mutable forestry map"); }
        catch (UnsupportedOperationException expected) {}
    }
    private static void forestryInvalid() throws Exception {
        for (String bad : List.of("version 2", "version 1\nquality true", forestryDefaults + "\nquality false",
                forestryDefaults + "\nspecies oak 8000 5 5 5 9000 2000",
                forestryDefaults + "\nspecies maple 8000 5 5 5 100 200",
                forestryDefaults.replace("quality true", "quality maybe"),
                forestryDefaults.replace("4200  400", "9900  400"),
                forestryDefaults.replace("8600 6 6 6", "8600 11 6 6")))
            expect(IOException.class, () -> Forestry.parse(new StringReader(bad)));
        expect(IllegalArgumentException.class, () -> new Forestry.Mass(7000, 4000));
        expect(IllegalArgumentException.class, () -> new ForestryRecords.Carry(10000, 0));
    }
    private static void forestryMask() throws Exception {
        var limited = Forestry.parse(new StringReader("version 1\nquality false\nrecovery false\nspecies oak 8000 5 5 5 4000 1000"));
        equal(4, limited.blocks().size());
        equal(true, Forestry.supports(limited.speciesMask(), "minecraft:oak_log"));
        equal(false, Forestry.supports(limited.speciesMask(), "minecraft:spruce_log"));
        equal(true, Forestry.isVanillaTimber("minecraft:spruce_log")); // provenance still tracks it
        var novice = rules.track(Forestry.TRACK).progress(0);
        equal(Optional.empty(), limited.grade(limited.timber("minecraft:oak_log"), novice, 10000, 1, "minecraft:overworld", 0, 0));
        equal(Forestry.Mass.NONE, limited.mass(limited.timber("minecraft:oak_log"), novice, 10000));
    }
    private static void axeFamiliarity() {
        var novice = rules.track(Forestry.TRACK).progress(0);
        equal(10000, axes.speedBasisPoints(novice, "minecraft:wooden_axe"));
        equal(6500, axes.speedBasisPoints(novice, "minecraft:diamond_axe"));
        equal(2500, axes.extraWearBasisPoints(novice, "minecraft:diamond_axe"));
        equal(10000, axes.speedBasisPoints(novice, "minecraft:diamond_pickaxe"));
        equal(10000, axes.speedBasisPoints(rules.track(MINING).progress(0), "minecraft:diamond_axe"));
        equal(MiningProficiency.Profile.EMPTY, axes.profile(rules.track(MINING).progress(0)));
        equal(MiningProficiency.Profile.EMPTY, proficiency.profile(novice));
        equal(6, axes.profile(novice).tools().size());
    }
    private static void axeProgress() {
        var track = rules.track(Forestry.TRACK);
        int lastSpeed = 0, lastWear = Integer.MAX_VALUE;
        for (int level = 1; level <= track.maxLevel(); level++) {
            var p = track.progress(track.xpForLevel(level));
            int speed = axes.speedBasisPoints(p, "minecraft:netherite_axe"), wear = axes.extraWearBasisPoints(p, "minecraft:netherite_axe");
            equal(true, speed >= lastSpeed && wear <= lastWear);
            equal(speed, axes.profile(p).speedBasisPoints("minecraft:netherite_axe"));
            lastSpeed = speed; lastWear = wear;
        }
        equal(10000, lastSpeed); equal(0, lastWear);
        var capped = new Track(Forestry.TRACK, Track.Kind.SKILL, 10, 4000, 600, 28);
        equal(10, axes.status(capped.progress(0), "minecraft:diamond_axe").familiarLevel());
        equal(10000, axes.speedBasisPoints(capped.progress(capped.capXp()), "minecraft:diamond_axe"));
    }
    private static void timberSite() {
        var oak = forestry.timber("minecraft:oak_log").species();
        int a = Forestry.siteQuality(17, "minecraft:overworld", -16, 0, oak);
        equal(a, Forestry.siteQuality(17, "minecraft:overworld", -1, 15, oak));
        equal(a, Forestry.siteQuality(17, "minecraft:overworld", -16, 0, forestry.timber("minecraft:stripped_oak_wood").species()));
        var samples = new HashSet<Integer>();
        for (int x = -128; x <= 128; x += 16) {
            int q = Forestry.siteQuality(17, "minecraft:overworld", x, 0, oak);
            equal(true, q >= oak.quality() - 800 && q <= oak.quality() + 800);
            samples.add(q);
        }
        equal(true, samples.size() > 10);
        equal(true, a != Forestry.siteQuality(18, "minecraft:overworld", -16, 0, oak));
        equal(true, a != Forestry.siteQuality(17, "minecraft:the_nether", -16, 0, oak));
        for (var species : forestry.species().values())
            equal(true, Forestry.siteQuality(Long.MIN_VALUE, "minecraft:the_end", Integer.MIN_VALUE, Integer.MAX_VALUE, species) <= 10000);
    }
    private static void timberGrade() {
        var track = rules.track(Forestry.TRACK);
        for (var timber : forestry.blocks().values()) {
            int max = Forestry.siteQuality(17, "minecraft:overworld", 2, 3, timber.species());
            int previous = 0;
            for (int l = 1; l <= track.maxLevel(); l++) {
                var p = track.progress(track.xpForLevel(l));
                int speed = axes.speedBasisPoints(p, "minecraft:netherite_axe");
                var value = forestry.grade(timber, p, speed, 17, "minecraft:overworld", 2, 3).orElseThrow();
                equal(timber.species().id(), value.material());
                equal(true, value.quality() >= previous && value.quality() <= max && value.quality() % 500 == 0);
                previous = value.quality();
            }
            equal(max / 500 * 500, previous);
        }
        var oak = forestry.timber("minecraft:oak_log");
        var novice = track.progress(0);
        equal(true, forestry.grade(oak, novice, 10000, 17, "minecraft:overworld", 2, 3).orElseThrow().quality()
                > forestry.grade(oak, novice, 6500, 17, "minecraft:overworld", 2, 3).orElseThrow().quality());
        equal(Optional.empty(), forestry.grade(oak, rules.track(MINING).progress(0), 10000, 17, "minecraft:overworld", 2, 3));
    }
    private static void timberRecovery() {
        var track = rules.track(Forestry.TRACK);
        var novice = track.progress(0);
        var master = track.progress(track.capXp());
        for (var timber : forestry.blocks().values()) {
            var a = forestry.mass(timber, novice, 6500);
            var b = forestry.mass(timber, master, 10000);
            equal(true, a.bark() <= b.bark() && a.resin() <= b.resin());
            equal(true, b.bark() + b.resin() <= Forestry.UNIT);
            if (timber.stripped()) equal(Forestry.Mass.NONE, b);
            else equal(new Forestry.Mass(timber.species().bark(), timber.species().resin()), b);
        }
        equal(true, forestry.mass(forestry.timber("minecraft:spruce_log"), master, 10000).resin()
                > forestry.mass(forestry.timber("minecraft:oak_log"), master, 10000).resin());
        equal(Forestry.Mass.NONE, forestry.mass(forestry.timber("minecraft:crimson_stem"), master, 10000));
    }
    private static void forestryReceipts() {
        for (int bits = 0; bits < 32; bits++)
            equal(bits == 23, Forestry.eligible((bits & 1)!=0, (bits & 2)!=0, (bits & 4)!=0,
                    (bits & 8)!=0, (bits & 16)!=0));
        var actor = UUID.randomUUID();
        var batch = new CompletedBlockActions();
        var receipt = new CompletedBlockActions.Receipt(100, actor, Forestry.ACTION);
        equal(true, batch.offer(receipt, true, true, true, false));
        equal(false, batch.offer(receipt, true, true, true, false));
        equal(false, batch.offer(new CompletedBlockActions.Receipt(100, UUID.randomUUID(), Forestry.ACTION), true,true,true,false));
        equal(List.of(receipt), batch.finish(p -> true));
        // Unlike ores, a genuinely regrown tree at the same position is harvestable.
        equal(true, batch.offer(receipt, true, true, true, false));
        equal(List.of(receipt), batch.finish(p -> true));
        equal(false, batch.offer(receipt, true, true, true, true));
    }
    private static void forestryParity() {
        var store = new ProgressionStore();
        var player = UUID.randomUUID(); var npc = UUID.randomUUID();
        for (int i = 0; i < 5; i++) {
            equal(Map.of(Forestry.TRACK, 8L, "rpg_core:strength", 2L), store.award(player, rules, Forestry.ACTION));
            store.award(npc, rules, Forestry.ACTION);
        }
        var p = store.progress(player, rules, Forestry.TRACK); var n = store.progress(npc, rules, Forestry.TRACK);
        equal(p, n); equal(2, p.level()); equal(40L, p.totalXp());
        equal(10L, store.progress(player, rules, "rpg_core:strength").totalXp());
        equal(0L, store.progress(player, rules, MINING).totalXp());
        equal(axes.profile(p), axes.profile(n));
        var timber = forestry.timber("minecraft:spruce_log");
        equal(forestry.grade(timber,p,10000,5,"minecraft:overworld",1,1),
                forestry.grade(timber,n,10000,5,"minecraft:overworld",1,1));
    }
    private static void forestryCarry() {
        var records = new ForestryRecords();
        UUID actor = UUID.randomUUID(), other = UUID.randomUUID();
        long bark = 0, resin = 0, inputBark = 0, inputResin = 0;
        for (int i = 0; i < 321; i++) {
            var mass = new Forestry.Mass(4000 + i, 2500 + i);
            var result = records.recover(actor, mass);
            bark += result.bark(); resin += result.resin(); inputBark += mass.bark(); inputResin += mass.resin();
        }
        equal(inputBark, bark * Forestry.UNIT + records.carry(actor).bark());
        equal(inputResin, resin * Forestry.UNIT + records.carry(actor).resin());
        equal(new ForestryRecords.Carry(0,0), records.carry(other));
        equal(new ForestryRecords.Yield(0,0), records.recover(other, Forestry.Mass.NONE));
        // Separate fractions may sum above one even though each harvest cannot.
        records.recover(other, new Forestry.Mass(6000,4000));
        records.recover(other, new Forestry.Mass(0,4000));
        equal(new ForestryRecords.Carry(6000,8000), records.carry(other));
    }
    private static void forestrySave() throws Exception {
        Path dir = Files.createTempDirectory("rpg-forest-test");
        try {
            Path file = dir.resolve("forestry.dat"), otherWorld = dir.resolve("other.dat");
            var records = ForestryRecords.load(file);
            var a = UUID.fromString("00000000-0000-0000-0000-000000000001");
            var b = UUID.fromString("00000000-0000-0000-0000-000000000002");
            records.recover(b, new Forestry.Mass(1000,0));
            records.recover(a, new Forestry.Mass(6000,4000)); records.save(file);
            String old = Files.readString(file);
            equal(true, old.indexOf(a.toString()) < old.indexOf(b.toString()));
            var restored = ForestryRecords.load(file);
            equal(records.carry(a), restored.carry(a));
            restored.save(file); equal(old, Files.readString(file));
            equal(new ForestryRecords.Yield(1,0), restored.recover(a, new Forestry.Mass(4000,1000)));
            equal(new ForestryRecords.Carry(0,5000), restored.carry(a));
            equal(new ForestryRecords.Carry(0,0), ForestryRecords.load(otherWorld).carry(a));
        } finally {
            try (var files = Files.list(dir)) { for (var f : files.toList()) Files.deleteIfExists(f); }
            Files.deleteIfExists(dir);
        }
    }
    private static void forestryCorruption() throws Exception {
        Path file = Files.createTempFile("rpg-bad-forest", ".dat");
        try {
            String id = "00000000-0000-0000-0000-000000000001";
            for (String text : List.of("version 3\n", "version 1\n" + id + " 10000 0\n",
                    "version 1\n" + id + " 0 0\n", "version 1\n" + id + " 3 4\n" + id + " 1 2\n",
                    "version 1\ninvalid 2 3\n")) {
                Files.writeString(file, text); expect(IOException.class, () -> ForestryRecords.load(file));
            }
        } finally { Files.deleteIfExists(file); }
    }
    private static Woodworking.Input woodInput(String item, int quality, int work) {
        var species=Woodworking.stock(item).orElseThrow().species();
        var grade=quality<0?null:new MaterialQuality.Value(species.material(),quality);
        var magic=MagicTreeCatalog.forTimber(species.material()).map(MagicTreeCatalog.Tree::traits).orElse(null);
        return new Woodworking.Input(item,1,grade,magic,work);
    }
    private static Woodworking.Result woodPlan(Woodworking.Settings s,Track.Progress p,Woodworking.Input i,Woodworking.Operation op) {
        return Woodworking.plan(s,p,i,"rpg_core:steel_woodworking_kit",100,64,op).orElseThrow();
    }
    private static void woodCatalog() {
        equal(16,Woodworking.SPECIES.size());equal(8,Woodworking.PRODUCTS.size());
        Set<String> items=new HashSet<>();
        for(var species:Woodworking.SPECIES){
            String namespace=Forestry.VANILLA_SPECIES.contains(species.id())?"minecraft:":"rpg_core:";
            boolean fungus=Set.of("crimson","warped").contains(species.id());
            for(String prefix:List.of("","stripped_"))
                for(String suffix:fungus?List.of("_stem","_hyphae"):List.of("_log","_wood")){
                    String item=namespace+prefix+species.id()+suffix;
                    equal(Woodworking.Form.LOG,Woodworking.stock(item).orElseThrow().form());
                    equal(true,Woodworking.acceptsStock(item));
                }
            equal(Woodworking.Form.PLANK,Woodworking.stock(namespace+species.id()+"_planks").orElseThrow().form());
            for(var form:Woodworking.PRODUCTS){
                String id=species.product(form);
                equal(true,items.add(id));
                equal(new Woodworking.Stock(species,form),Woodworking.stock(id).orElseThrow());
                equal(Optional.of(species.properties()),MaterialProperties.forItem(id));
            }
        }
        equal(128,items.size());
        equal(false,Woodworking.acceptsStock("rpg_core:leywood_resin"));
        equal(false,Woodworking.acceptsStock("minecraft:bamboo"));
        equal(false,Woodworking.acceptsStock("rpg_core:oak_bow"));
        equal(false,Woodworking.acceptsStock("rpg_core:oak_tool_haft"));
    }
    private static void woodInvalid(String config) throws Exception {
        for(String bad:List.of("version 2","version 1",config+"\nband 500",config.replace("novice 6800","novice -1"),
                config.replace("band 500","band 333"),config.replace("unfamiliar 1600","unfamiliar 9000"),
                config.replace("operation SAW 200 1","operation SAW 200 0"),
                config.replace("operation BOW 1400 2","operation XYZ 1400 2"),
                config.replace("tool rpg_core:flint_woodworking_kit 1 6500 0",""),
                config.replace("tool rpg_core:iron_woodworking_kit 38 9000 1","tool rpg_core:iron_woodworking_kit 38 10001 1")))
            expect(IOException.class,()->Woodworking.Settings.parse(new StringReader(bad)));
    }
    private static void woodConservation(Woodworking.Settings s) {
        var master=rules.track(Woodworking.TRACK).progress(Long.MAX_VALUE);
        for(var species:Woodworking.SPECIES)for(var op:Woodworking.Operation.values()){
            for(var form:op.inputs()){
                String prefix=Forestry.VANILLA_SPECIES.contains(species.id())?"minecraft:":"rpg_core:";
                String id=switch(form){
                    case LOG->prefix+species.id()+(Set.of("crimson","warped").contains(species.id())?"_stem":"_log");
                    case PLANK->prefix+species.id()+"_planks";
                    default->species.product(form);
                };
                var result=woodPlan(s,master,woodInput(id,8500,-1),op);
                equal(species.product(op.output()),result.item());equal(op.count(),result.count());
                equal(true,result.count()*op.output().mass()<=form.mass());
                equal(true,op.output()!=form);
                equal(species.material(),result.grade().material());
                equal(true,Woodworking.ACTIONS.contains(op.action()));
            }
        }
    }
    private static void woodReject(Woodworking.Settings s) {
        var novice=rules.track(Woodworking.TRACK).progress(0);
        var input=woodInput("minecraft:oak_log",8000,-1);
        equal(Optional.empty(),Woodworking.plan(s,novice,input,"minecraft:iron_axe",100,64,Woodworking.Operation.SAW));
        equal(Optional.empty(),Woodworking.plan(s,novice,input,"rpg_core:steel_woodworking_kit",0,64,Woodworking.Operation.SAW));
        equal(Optional.empty(),Woodworking.plan(s,novice,input,"rpg_core:steel_woodworking_kit",100,64,Woodworking.Operation.BOW));
        equal(Optional.empty(),Woodworking.plan(s,novice,woodInput("rpg_core:oak_bow_stave",8000,-1),
                "rpg_core:flint_woodworking_kit",100,2,Woodworking.Operation.BOW));
        equal(Optional.empty(),Woodworking.plan(s,novice,input,"rpg_core:steel_woodworking_kit",1,64,Woodworking.Operation.SAW));
        equal(Optional.empty(),Woodworking.plan(s,rules.track(MINING).progress(0),input,
                "rpg_core:flint_woodworking_kit",20,64,Woodworking.Operation.SAW));
        equal(Optional.empty(),Woodworking.Operation.button(-1));equal(Optional.empty(),Woodworking.Operation.button(8));
        equal(Optional.of(Woodworking.Operation.BOW),Woodworking.Operation.button(7));
    }
    private static void woodInheritance(Woodworking.Settings s) {
        var p=rules.track(Woodworking.TRACK).progress(Long.MAX_VALUE);
        for(var species:MagicTreeCatalog.TREES){
            var beam=woodPlan(s,p,woodInput("rpg_core:"+species.id()+"_log",9000,-1),Woodworking.Operation.SQUARE);
            var stave=woodPlan(s,p,new Woodworking.Input(beam.item(),beam.count(),beam.grade(),beam.traits(),beam.workmanship()),Woodworking.Operation.STAVE);
            var bow=woodPlan(s,p,new Woodworking.Input(stave.item(),stave.count(),stave.grade(),stave.traits(),stave.workmanship()),Woodworking.Operation.BOW);
            equal(new MaterialQuality.Value(species.timber(),9000),bow.grade());
            equal(species.traits(),bow.traits());
            equal(10000,bow.workmanship());equal(true,bow.durability()>0);
        }
        var low=woodPlan(s,p,woodInput("minecraft:oak_log",2350,-1),Woodworking.Operation.SAW);
        equal(2000,low.grade().quality());
    }
    private static void woodUngraded(Woodworking.Settings s) {
        var p=rules.track(Woodworking.TRACK).progress(Long.MAX_VALUE);
        var raw=woodInput("rpg_core:leywood_log",-1,-1);
        var noGrade=woodPlan(s,p,raw,Woodworking.Operation.SAW);
        equal(null,noGrade.grade());equal(null,noGrade.traits());equal(10000,noGrade.workmanship());
        var wrong=new Woodworking.Input("rpg_core:leywood_log",1,new MaterialQuality.Value("rpg_core:copper",10000),
                new MaterialTraits(9000,1),-1);
        var result=woodPlan(s,p,wrong,Woodworking.Operation.SAW);
        equal(null,result.grade());equal(null,result.traits());
        var plank=woodPlan(s,p,woodInput("minecraft:oak_planks",-1,-1),Woodworking.Operation.FITTINGS);
        equal(null,plank.grade());equal(null,plank.traits());
    }
    private static void woodWorkmanship(Woodworking.Settings s) {
        var novice=rules.track(Woodworking.TRACK).progress(0);
        var master=rules.track(Woodworking.TRACK).progress(Long.MAX_VALUE);
        var beam=woodPlan(s,novice,woodInput("minecraft:oak_log",9000,-1),Woodworking.Operation.SQUARE);
        var stave=woodPlan(s,master,new Woodworking.Input(beam.item(),1,beam.grade(),beam.traits(),beam.workmanship()),Woodworking.Operation.STAVE);
        equal(beam.grade(),stave.grade());equal(beam.workmanship(),stave.workmanship());
        var noSource=woodPlan(s,master,woodInput("rpg_core:oak_bow_stave",-1,1500),Woodworking.Operation.BOW);
        equal(1500,noSource.workmanship());equal(null,noSource.grade());
    }
    private static void woodMastery(Woodworking.Settings s) {
        Track track=rules.track(Woodworking.TRACK);
        var input=woodInput("minecraft:oak_log",10000,-1);
        for(String tool:Woodworking.TOOLS){
            int prior=-1,wear=100;
            for(int level=1;level<=100;level++){
                var r=Woodworking.plan(s,track.progress(track.xpForLevel(level)),input,tool,100,64,Woodworking.Operation.SQUARE).orElseThrow();
                equal(true,r.workmanship()>=prior);equal(true,r.wear()<=wear);
                prior=r.workmanship();wear=r.wear();
            }
            equal(s.tools().get(tool).ceiling(),prior);
        }
        var novice=track.progress(0);
        var flint=Woodworking.plan(s,novice,input,Woodworking.TOOLS.get(0),100,64,Woodworking.Operation.SQUARE).orElseThrow();
        var steel=Woodworking.plan(s,novice,input,Woodworking.TOOLS.get(3),100,64,Woodworking.Operation.SQUARE).orElseThrow();
        equal(true,flint.workmanship()>steel.workmanship());
        equal(true,flint.wear()<steel.wear());
    }
    private static void woodBow(Woodworking.Settings s) {
        var master=rules.track(Woodworking.TRACK).progress(Long.MAX_VALUE);
        var moon=woodPlan(s,master,woodInput("rpg_core:moonwillow_bow_stave",10000,-1),Woodworking.Operation.BOW);
        var hush=woodPlan(s,master,woodInput("rpg_core:hushwood_bow_stave",10000,-1),Woodworking.Operation.BOW);
        equal(true,moon.durability()>hush.durability());
        var low=woodPlan(s,master,woodInput("rpg_core:moonwillow_bow_stave",1000,-1),Woodworking.Operation.BOW);
        var unknown=woodPlan(s,master,woodInput("rpg_core:moonwillow_bow_stave",-1,-1),Woodworking.Operation.BOW);
        equal(true,moon.durability()>low.durability());equal(true,low.durability()>unknown.durability());
        for(var species:Woodworking.SPECIES)for(int grade=0;grade<=10000;grade+=500){
            int life=Woodworking.bowDurability(species,new MaterialQuality.Value(species.material(),grade),grade);
            equal(true,life>0&&life<1000);
        }
    }
    private static void woodCapacity() {
        for(int capacity:List.of(1,16,64))for(int existing=0;existing<=capacity+1;existing++)
            for(int count:List.of(0,1,2,4,64))for(boolean same:List.of(false,true))
                equal(existing<=capacity&&count>0&&count<=capacity-existing&&(existing==0||same),
                        Woodworking.canFit(existing,count,capacity,same));
    }
    private static void woodUpgrade(Woodworking.Settings s) throws Exception {
        var store=new ProgressionStore();
        UUID actor=UUID.randomUUID(),npc=UUID.randomUUID();
        for(var op:Woodworking.Operation.values()){
            // Completed operation, not number of output items, controls the action amount.
            equal(store.award(actor,rules,op.action()),store.award(npc,rules,op.action()));
        }
        equal(store.snapshot(actor),store.snapshot(npc));
        equal(70L,store.totalXp(actor,Woodworking.TRACK));
        var input=woodInput("rpg_core:leywood_log",8000,-1);
        equal(woodPlan(s,store.progress(actor,rules,Woodworking.TRACK),input,Woodworking.Operation.SAW),
                woodPlan(s,store.progress(npc,rules,Woodworking.TRACK),input,Woodworking.Operation.SAW));
        var dir=Files.createTempDirectory("rpg-wood-upgrade");
        try{
            var file=dir.resolve("progression.rules");
            String old="version 1\ntrack skill rpg_core:woodcutting 100 4000 600 28\ntrack skill rpg_core:woodworking 20 4000 600 28\naction rpg_core:saw_timber rpg_core:woodworking=3\n";
            Files.writeString(file,old);
            equal(true,RulesFileUpgrade.enableWoodworking(file,currentDefaults));
            equal(old,Files.readString(dir.resolve("progression.rules.pre-woodworking.bak")));
            var merged=Files.readString(file);
            var upgraded=Rules.parse(new StringReader(merged));
            equal(20,upgraded.track(Woodworking.TRACK).maxLevel());
            equal(Map.of(Woodworking.TRACK,3L),upgraded.awardsFor(Woodworking.Operation.SAW.action()));
            equal(Map.of(Woodworking.TRACK,14L),upgraded.awardsFor(Woodworking.Operation.BOW.action()));
            for(String actionId:Woodworking.ACTIONS) equal(true,upgraded.hasAction(actionId));
            equal(false,RulesFileUpgrade.enableWoodworking(file,currentDefaults));
            Files.writeString(file,merged.lines().filter(l->!l.startsWith("action rpg_core:assemble_wooden_bow")).collect(java.util.stream.Collectors.joining("\n")));
            equal(false,RulesFileUpgrade.enableWoodworking(file,currentDefaults));
            equal(false,Rules.parse(new StringReader(Files.readString(file))).hasAction(Woodworking.Operation.BOW.action()));
        }finally{
            try(var files=Files.list(dir)){for(var f:files.toList())Files.deleteIfExists(f);}Files.deleteIfExists(dir);
        }
    }
    private static void woodAssets(Path resources) throws Exception {
        Path asset=resources.resolve("assets/rpg_core"),data=resources.resolve("data/rpg_core");
        for(var species:Woodworking.SPECIES)for(var form:Woodworking.PRODUCTS){
            String id=species.product(form).substring("rpg_core:".length());
            equal(true,Files.size(asset.resolve("models/item/"+id+".json"))>0);
            equal(true,Files.size(asset.resolve("textures/item/"+id+".png"))>60);
            if(form==Woodworking.Form.BOW)for(int i=0;i<3;i++){
                equal(true,Files.size(asset.resolve("models/item/"+id+"_draw_"+i+".json"))>0);
                equal(true,Files.size(asset.resolve("textures/item/"+id+"_draw_"+i+".png"))>60);
            }
        }
        for(String kit:Woodworking.TOOLS){
            String id=kit.substring("rpg_core:".length());
            equal(true,Files.size(asset.resolve("textures/item/"+id+".png"))>60);
            equal(true,Files.size(data.resolve("recipe/"+id+".json"))>0);
        }
        equal(true,Files.size(asset.resolve("blockstates/woodworking_bench.json"))>0);
        equal(true,Files.size(data.resolve("recipe/woodworking_bench.json"))>0);
    }
    private static void magicCatalog() throws Exception {
        String extension = String.join("\n", MagicTreeCatalog.TREES.stream().map(MagicTreeCatalog.Tree::rule).toList());
        var full = Forestry.parse(new StringReader(forestryDefaults + "\n" + extension));
        equal(16, full.species().size());
        equal(64, full.blocks().size());
        equal(1023, forestry.speciesMask());
        equal(65535, full.speciesMask());
        var master = rules.track(Forestry.TRACK).progress(Long.MAX_VALUE);
        for (var tree : MagicTreeCatalog.TREES) {
            for (String form : tree.timberForms()) {
                String id = "rpg_core:" + form;
                equal(true, Forestry.isTimber(id));
                equal(false, Forestry.isVanillaTimber(id));
                equal(true, Forestry.supports(full.speciesMask(), id));
                equal(false, Forestry.supports(forestry.speciesMask(), id));
                var timber = full.timber(id);
                equal(tree.timber(), timber.species().id());
                equal(form.startsWith("stripped_"), timber.stripped());
                equal(timber.stripped() ? Forestry.Mass.NONE :
                      new Forestry.Mass(timber.species().bark(), timber.species().resin()), full.mass(timber, master, 10000));
                equal(Optional.of(tree.properties()), MaterialProperties.forItem(id));
                equal(true, full.grade(timber, master, 10000, 99, "minecraft:overworld", 10, 10).isPresent());
            }
            equal(Optional.of(tree.properties()), MaterialProperties.forItem(tree.resin()));
            equal(Optional.of(tree.properties()), MaterialProperties.forItem("rpg_core:" + tree.id() + "_planks"));
            equal(false, Forestry.isTimber("rpg_core:" + tree.id() + "_planks"));
            equal(false, Forestry.isTimber("rpg_core:" + tree.id() + "_leaves"));
        }
        equal(10, MagicTreeCatalog.forTimber("rpg_core:leywood_timber").orElseThrow().properties().conduction());
        equal(10, MagicTreeCatalog.forTimber("rpg_core:hushwood_timber").orElseThrow().properties().suppression());
    }
    private static void magicMigration() throws Exception {
        Path dir = Files.createTempDirectory("rpg-magic-forest");
        try {
            Path file = dir.resolve("forestry.rules");
            String old = "version 1\nquality false\nrecovery true\nspecies oak 8000 5 5 5 4000 1000\nspecies leywood 7000 5 5 5 1000 1000\n";
            Files.writeString(file, old);
            equal(true, ContentRulesUpgrade.forestry(file));
            equal(old, Files.readString(dir.resolve("forestry.rules.pre-magic-trees.bak")));
            String next = Files.readString(file);
            var full = Forestry.parse(new StringReader(next));
            equal(false, full.qualityEnabled());
            equal(7, full.species().size());
            equal(7000, full.timber("rpg_core:leywood_log").species().quality());
            equal(false, ContentRulesUpgrade.forestry(file));
            Files.writeString(file, next.lines().filter(line -> !line.startsWith("species moonwillow")).collect(java.util.stream.Collectors.joining("\n")));
            equal(false, ContentRulesUpgrade.forestry(file));
            equal(null, Forestry.parse(Files.newBufferedReader(file)).timber("rpg_core:moonwillow_log"));
            Files.writeString(file, "version 1\nquality true\nrecovery true\n");
            equal(false, ContentRulesUpgrade.forestry(file));
        } finally {
            try (var files = Files.list(dir)) { for (var f : files.toList()) Files.deleteIfExists(f); }
            Files.deleteIfExists(dir);
        }
    }
    private static void magicResin() throws Exception {
        Path file = Files.createTempFile("rpg-magic-carry", ".dat");
        UUID actor = UUID.fromString("00000000-0000-0000-0000-000000000001"), other = UUID.randomUUID();
        String ley = "rpg_core:leywood_resin", hush = "rpg_core:hushwood_resin";
        try {
            Files.writeString(file, "version 1\n" + actor + " 6000 8000\n");
            var records = ForestryRecords.load(file);
            equal(new ForestryRecords.Yield(1,0), records.recover(actor,new Forestry.Mass(4000,5000),ley));
            equal(new ForestryRecords.Yield(0,0), records.recover(actor,new Forestry.Mass(1000,5000),hush));
            equal(5000, records.magicCarry(actor,ley));
            equal(5000, records.magicCarry(actor,hush));
            equal(0, records.magicCarry(other,ley));
            equal(8000, records.carry(actor).resin());
            records.save(file); records = ForestryRecords.load(file);
            equal(new ForestryRecords.Yield(0,1), records.recover(actor,new Forestry.Mass(0,5000),ley));
            equal(0, records.magicCarry(actor,ley)); equal(5000, records.magicCarry(actor,hush));
            equal(new ForestryRecords.Yield(0,1), records.recover(actor,new Forestry.Mass(0,2000)));
            equal(0, records.carry(actor).resin());
            for (String bad : List.of("rpg_core:fake_resin 3", ley + " 10000", ley + " 0")) {
                Files.writeString(file, "version 2\nresin " + actor + " " + bad + "\n");
                expect(IOException.class, () -> ForestryRecords.load(file));
            }
        } finally { Files.deleteIfExists(file); }
    }
    private static void magicAssets(Path resources) throws Exception {
        Path asset = resources.resolve("assets/rpg_core"), data = resources.resolve("data/rpg_core");
        for (var tree : MagicTreeCatalog.TREES) {
            String id = tree.id();
            var blocks = new ArrayList<>(tree.timberForms());
            blocks.addAll(List.of(id + "_planks", id + "_leaves", id + "_sapling"));
            for (String block : blocks) {
                for (Path file : List.of(asset.resolve("blockstates/" + block + ".json"), asset.resolve("models/block/" + block + ".json"),
                        asset.resolve("models/item/" + block + ".json"), data.resolve("loot_table/blocks/" + block + ".json")))
                    equal(true, Files.size(file) > 0);
            }
            for (String png : List.of(id+"_log",id+"_log_top","stripped_"+id+"_log","stripped_"+id+"_log_top",id+"_planks",id+"_leaves",id+"_sapling"))
                equal(true, Files.size(asset.resolve("textures/block/" + png + ".png")) > 100);
            equal(true, Files.size(asset.resolve("textures/item/" + id + "_resin.png")) > 100);
            for (String path : List.of("worldgen/configured_feature/"+id+"_tree.json","worldgen/placed_feature/"+id+"_tree.json",
                    "neoforge/biome_modifier/tree_"+id+".json","tags/worldgen/biome/has_"+id+".json","recipe/"+id+"_planks.json"))
                equal(true, Files.size(data.resolve(path)) > 0);
        }
    }
    private static void forestryAssets(Path resources) throws Exception {
        for (String id : List.of("tree_bark", "tree_resin")) {
            Path image = resources.resolve("assets/rpg_core/textures/item/" + id + ".png");
            byte[] bytes = Files.readAllBytes(image);
            var buf = java.nio.ByteBuffer.wrap(bytes);
            equal(16, buf.getInt(16)); equal(16, buf.getInt(20));
            equal(true, Files.readString(resources.resolve("assets/rpg_core/models/item/" + id + ".json")).contains("rpg_core:item/" + id));
        }
        equal(true, Files.readString(resources.resolve("data/rpg_core/recipe/resin_torches.json")).contains("minecraft:torch"));
        equal(true, Files.readString(resources.resolve("data/rpg_core/recipe/bark_brown_dye.json")).contains("minecraft:brown_dye"));
    }

    private static final ProspectingSearch.Cell IRON_CELL = ProspectingSearch.Cell.deposit("rpg_core:iron", false);
    private static final ProspectingSearch.Cell EMPTY_CELL = ProspectingSearch.Cell.EMPTY;
    private record Offset(int x, int y, int z) {}
    private static ProspectingSearch.Report liveScan(ProspectingSearch.Settings settings, int tier,
                                                     Map<Offset, ProspectingSearch.Cell> world) {
        return ProspectingSearch.scan(settings, tier, (x,y,z) -> world.getOrDefault(new Offset(x,y,z), EMPTY_CELL));
    }
    private static ProspectingSearch.Signal only(ProspectingSearch.Report report) {
        equal(1, report.signals().size()); return report.signals().getFirst();
    }
    private static void rockSurveySettings(ProspectingSearch.Settings search, String defaults) throws Exception {
        equal(List.of(8,10,12,16), search.tiers().stream().map(ProspectingSearch.Tier::radius).toList());
        equal(List.of(4,3,2,1), search.tiers().stream().map(ProspectingSearch.Tier::distanceBand).toList());
        for (String bad : List.of("version 2", defaults.replace("tier 4 16","tier 4 21"),
                defaults.replace("tier 4 16","tier 4 6"), defaults.replace("cooldown_ticks 10","cooldown_ticks 0"),
                defaults.replace("sample_cell 12","sample_cell 1"), defaults.replace("tier 3 12 2","tier 3 12 4"),
                defaults + "\ntier 1 8 4 200 5", defaults.replace("tier 4 16 1 20 12","")))
            expect(IOException.class, () -> ProspectingSearch.Settings.parse(new StringReader(bad)));
        expect(IllegalArgumentException.class, () -> search.tier(0));
        expect(IllegalArgumentException.class, () -> ProspectingSearch.Cell.deposit("not-an-id", false));
    }
    private static void rockSurveySphere(ProspectingSearch.Settings search) {
        var seen = new HashSet<Offset>();
        var report = ProspectingSearch.scan(search, 1, (x,y,z) -> {
            equal(true, x*x+y*y+z*z <= 64 && x*x+y*y+z*z > 0);
            equal(true, seen.add(new Offset(x,y,z)));
            return EMPTY_CELL;
        });
        equal(2108, report.readCells()); equal(seen.size(), report.readCells());
        equal(100, report.coveragePercent()); equal(true, report.complete());
        equal(0, report.totalSignals());
        var world = Map.of(new Offset(0,0,0), IRON_CELL, new Offset(8,1,0), IRON_CELL,
                new Offset(8,0,0), ProspectingSearch.Cell.deposit("rpg_core:tin",false));
        equal("rpg_core:tin", only(liveScan(search,1,world)).material());
    }
    private static void rockSurveyMapping(Path resources) throws Exception {
        equal(Optional.of("rpg_core:iron"), geology.mappedMaterial("minecraft:deepslate_iron_ore", MiningCategory.ORE));
        equal(Optional.of("rpg_core:iron"), geology.mappedMaterial("minecraft:raw_iron_block", MiningCategory.RICH_ORE));
        equal(Optional.empty(), geology.mappedMaterial("minecraft:stone", MiningCategory.ROCK));
        equal(Optional.empty(), geology.mappedMaterial("minecraft:iron_ore", MiningCategory.SALVAGE_MASONRY));
        equal(Optional.empty(), geology.mappedMaterial("minecraft:iron_ore", null));
        var dir = Files.createTempDirectory("prospect-catalog");
        try {
            Path config = dir.resolve("geology.rules");
            Files.writeString(config, geologyDefaults);
            ContentRulesUpgrade.geology(config, Files.readString(resources.resolve("rpg_catalog_geology.rules")));
            Geology full = Geology.parse(new StringReader(Files.readString(config)));
            for (var ore : MaterialCatalog.ORES) for (String block : ore.blocks()) {
                String family = full.mappedMaterial("rpg_core:" + block, MiningCategory.ORE).orElseThrow();
                equal(true, full.hasMappedMaterial(family));
            }
            equal(false, full.hasMappedMaterial("rpg_core:made_up"));
            equal(Optional.of("rpg_core:tin"), full.mappedMaterial("rpg_core:rich_tin_ore", MiningCategory.RICH_ORE));
        } finally {
            try (var files = Files.list(dir)) { for (var f : files.toList()) Files.deleteIfExists(f); }
            Files.deleteIfExists(dir);
        }
    }
    private static void rockSurveyDirections(ProspectingSearch.Settings search) {
        var a = only(liveScan(search,3, Map.of(new Offset(3,-2,-4),IRON_CELL,
                new Offset(-7,0,0),IRON_CELL)));
        equal("NE",a.horizontal()); equal("below",a.vertical());
        double distance = Math.sqrt(29);
        equal(true, a.distance().lower() <= distance && distance <= a.distance().upper());
        var above = only(liveScan(search,2,Map.of(new Offset(0,2,0),IRON_CELL)));
        equal("directly above",above.direction());
        var below = only(liveScan(search,2,Map.of(new Offset(0,-3,0),IRON_CELL)));
        equal("directly below",below.direction());
        var north = only(liveScan(search,2,Map.of(new Offset(0,0,-5),IRON_CELL)));
        equal("N, level",north.direction());
        var east = only(liveScan(search,2,Map.of(new Offset(5,0,0),IRON_CELL)));
        equal("E, level",east.direction());
    }
    private static void rockSurveyCompass(ProspectingSearch.Settings search) {
        var world = Map.of(new Offset(2,1,-5),IRON_CELL);
        equal("", only(liveScan(search,1,world)).horizontal());
        equal("N", only(liveScan(search,2,world)).horizontal());
        equal("N", only(liveScan(search,3,world)).horizontal());
        var diagonal = Map.of(new Offset(3,0,-4),IRON_CELL);
        equal("N", only(liveScan(search,2,diagonal)).horizontal());
        equal("NE", only(liveScan(search,3,diagonal)).horizontal());
        equal("N", only(liveScan(search,4,world)).horizontal());
        equal("above", only(liveScan(search,4,world)).vertical());
        equal("below", only(liveScan(search,4,Map.of(new Offset(-1,-6,1),IRON_CELL))).vertical());
    }
    private static void rockSurveyReadout(ProspectingSearch.Settings search) {
        var world = Map.of(new Offset(2,0,0), IRON_CELL,
                new Offset(0,0,-5), ProspectingSearch.Cell.deposit("rpg_core:gold",false));
        equal(List.of("Gold: 0.009%", "Iron: 0.04%"),
                ProspectingReadout.field(liveScan(search,1,world),null));
        equal(List.of("Gold: 0.0085% — N", "Iron: 0.035% — E"),
                ProspectingReadout.field(liveScan(search,2,world),null));
        var nearest = liveScan(search,4,Map.of(new Offset(0,-2,0),IRON_CELL,
                new Offset(6,0,0),IRON_CELL));
        var lines = ProspectingReadout.field(nearest,null);
        equal(1,lines.size());
        equal(true,lines.getFirst().endsWith(" — directly below"));
        var a = ProspectingReadout.field(liveScan(search,1,Map.of(new Offset(7,0,0),IRON_CELL)),null);
        var b = ProspectingReadout.field(liveScan(search,1,Map.of(new Offset(1,0,0),IRON_CELL)),null);
        equal(List.of("Iron: 0.005%"),a);
        equal(List.of("Iron: 0.04%"),b);
    }
    private static void rockSurveyReadoutLimits(ProspectingSearch.Settings search) {
        equal(List.of("No mineral traces detected."),ProspectingReadout.field(liveScan(search,1,Map.of()),null));
        equal(List.of("No Iron traces detected."),
                ProspectingReadout.field(liveScan(search,1,Map.of()),"rpg_core:iron"));
        var partial = ProspectingSearch.scan(search,1,(x,y,z) -> x > 0 ? ProspectingSearch.Cell.MISSING
                : x == -1 && y == 0 && z == 0 ? IRON_CELL : EMPTY_CELL);
        equal(List.of("Iron: 0.04%", "Incomplete sample."),ProspectingReadout.field(partial,null));
        var map = new HashMap<Offset,ProspectingSearch.Cell>();
        for (int x=1;x<=8;x++) map.put(new Offset(x,0,0),
                ProspectingSearch.Cell.deposit("rpg_core:test_"+x,false));
        var report = liveScan(search,1,map);
        equal(5,ProspectingReadout.field(report,null).size());
        equal(true,ProspectingReadout.field(report,null).stream().allMatch(line->line.endsWith("%")));
        var focus = ProspectingSearch.scan(search,1,(x,y,z)->map.getOrDefault(new Offset(x,y,z),EMPTY_CELL),"rpg_core:test_8");
        equal(1,ProspectingReadout.field(focus,"rpg_core:test_8").size());
    }
    private static void prospectingCompositionReadout() {
        var assessment = environment.assess(geology, 8675309L, traceDeposit(5200), STONE_SAMPLE);
        for (int tier=1;tier<=4;tier++) {
            var lines=ProspectingReadout.composition(Prospecting.survey(assessment,tier));
            equal(assessment.deposit().secondary().size()+1,lines.size());
            equal(true,lines.stream().allMatch(line->line.matches("[A-Z][^:]*: [0-9]+(\\.[0-9]+)?%")));
        }
    }
    private static void rockSurveyNoviceNoDirection(ProspectingSearch.Settings search) {
        // Identical distance and abundance, in any direction, must yield identical
        // novice reports. Verify the data itself, not just a hidden UI column.
        var reference = liveScan(search,1,Map.of(new Offset(5,0,0),IRON_CELL));
        for (var offset : List.of(new Offset(5,0,0),new Offset(-5,0,0),new Offset(0,5,0),
                new Offset(0,-5,0),new Offset(0,0,5),new Offset(0,0,-5),
                new Offset(3,4,0),new Offset(3,0,-4),new Offset(-3,-4,0))) {
            var report = liveScan(search,1,Map.of(offset,IRON_CELL));
            equal(reference,report);
            var signal = only(report);
            equal("",signal.horizontal()); equal("",signal.vertical()); equal("",signal.direction());
            equal(false,signal.hasDirection());
            var focused = ProspectingSearch.scan(search,1,(x,y,z) ->
                    offset.equals(new Offset(x,y,z)) ? IRON_CELL : EMPTY_CELL,"rpg_core:iron");
            equal(report,focused);
        }
    }
    private static void rockSurveyNoviceTriangulation(ProspectingSearch.Settings search) {
        // One fixed ore at (7,0,0); compare observations from different rock
        // faces without revealing the ore's heading even at one block away.
        var far = only(ProspectingSearch.scan(search,1,(x,y,z) ->
                x == 7 && y == 0 && z == 0 ? IRON_CELL : EMPTY_CELL));
        var mid = only(ProspectingSearch.scan(search,1,(x,y,z) ->
                x + 3 == 7 && y == 0 && z == 0 ? IRON_CELL : EMPTY_CELL));
        var near = only(ProspectingSearch.scan(search,1,(x,y,z) ->
                x + 6 == 7 && y == 0 && z == 0 ? IRON_CELL : EMPTY_CELL));
        for (var signal : List.of(far,mid,near)) equal(false,signal.hasDirection());
        equal(true,far.distance().lower() > near.distance().lower());
        equal(true,far.tracePpm().upper() < mid.tracePpm().lower());
        equal(true,mid.tracePpm().upper() <= near.tracePpm().lower());
        equal(true,mid.tracePpm().lower() < near.tracePpm().lower());
    }
    private static void rockSurveyRanks(ProspectingSearch.Settings search) {
        var world = Map.of(new Offset(7,0,0),IRON_CELL, new Offset(-9,0,0),ProspectingSearch.Cell.deposit("rpg_core:tin",false),
                new Offset(0,0,-15),ProspectingSearch.Cell.deposit("rpg_core:gold",false));
        equal(1, liveScan(search,1,world).totalSignals());
        equal(2, liveScan(search,2,world).totalSignals());
        equal(2, liveScan(search,3,world).totalSignals());
        equal(3, liveScan(search,4,world).totalSignals());
        var one = Map.of(new Offset(3,2,4),IRON_CELL);
        int width = Integer.MAX_VALUE, traceWidth = Integer.MAX_VALUE;
        for (int tier = 1; tier <= 4; tier++) {
            var signal = only(liveScan(search,tier,one));
            int w = signal.distance().upper() - signal.distance().lower();
            int t = signal.tracePpm().upper() - signal.tracePpm().lower();
            equal(true, w <= width && t <= traceWidth);
            equal(true, signal.distance().lower() <= Math.sqrt(29) && signal.distance().upper() >= Math.sqrt(29));
            width = w; traceWidth = t;
        }
    }
    private static void rockSurveyTrace(ProspectingSearch.Settings search) {
        var far = only(liveScan(search,4,Map.of(new Offset(7,0,0),IRON_CELL)));
        var near = only(liveScan(search,4,Map.of(new Offset(2,0,0),IRON_CELL)));
        var rich = only(liveScan(search,4,Map.of(new Offset(2,0,0),ProspectingSearch.Cell.deposit("rpg_core:iron",true))));
        var dense = only(liveScan(search,4,Map.of(new Offset(2,0,0),IRON_CELL,new Offset(2,1,0),IRON_CELL)));
        equal(true, near.tracePpm().lower() > far.tracePpm().upper());
        equal(true, rich.tracePpm().lower() > near.tracePpm().upper());
        equal(true, dense.tracePpm().lower() > near.tracePpm().upper());
        equal(near.distance(), dense.distance());
        var cap = only(ProspectingSearch.scan(search,4,(x,y,z) -> IRON_CELL));
        equal(ProspectingSearch.MAX_PPM, cap.tracePpm().upper());
    }
    private static void rockSurveyLive(ProspectingSearch.Settings search) {
        var live = new HashMap<Offset, ProspectingSearch.Cell>();
        var a = new Offset(-3,0,0); var b = new Offset(5,0,0);
        live.put(a, IRON_CELL); live.put(b, IRON_CELL);
        var before = only(liveScan(search,4,live));
        equal("W",before.horizontal());
        live.remove(a);
        var after = only(liveScan(search,4,live));
        equal("E",after.horizontal());
        equal(true,after.distance().lower() >= before.distance().upper());
        equal(true,after.tracePpm().upper() < before.tracePpm().lower());
        live.put(b, EMPTY_CELL); equal(0, liveScan(search,4,live).totalSignals());
    }
    private static void rockSurveyCoverage(ProspectingSearch.Settings search) {
        var partial = ProspectingSearch.scan(search,1,(x,y,z) -> x > 0 ? ProspectingSearch.Cell.MISSING
                : x == -1 && y == 0 && z == 0 ? IRON_CELL : EMPTY_CELL);
        equal(false,partial.complete()); equal(true,partial.coveragePercent() > 0 && partial.coveragePercent() < 100);
        equal("",only(partial).horizontal()); equal("",only(partial).vertical());
        equal(false,only(partial).hasDirection());
        equal(2108,partial.readCells()+partial.missingCells());
        var missing = ProspectingSearch.scan(search,1,(x,y,z) -> ProspectingSearch.Cell.MISSING);
        equal(0, missing.totalSignals()); equal(0,missing.coveragePercent()); equal(false,missing.complete());
    }
    private static void rockSurveyOrdering(ProspectingSearch.Settings search) {
        var map = new LinkedHashMap<Offset, ProspectingSearch.Cell>();
        for (int x=1;x<=8;x++) map.put(new Offset(x,0,0),ProspectingSearch.Cell.deposit("rpg_core:test_"+x,false));
        var report = liveScan(search,1,map);
        equal(8,report.totalSignals()); equal(5,report.signals().size()); equal(3,report.omittedSignals());
        equal(List.of("rpg_core:test_6","rpg_core:test_7","rpg_core:test_8"),report.otherMaterials());
        equal("rpg_core:test_1",report.signals().getFirst().material());
        var reverse = new LinkedHashMap<Offset, ProspectingSearch.Cell>();
        for (var e : map.sequencedEntrySet().reversed()) reverse.put(e.getKey(), e.getValue());
        equal(report,liveScan(search,1,reverse));
    }
    private static void rockSurveyFocus(ProspectingSearch.Settings search) throws Exception {
        equal("rpg_core:iron",ProspectingSearch.focusId("Iron"));
        equal("rpg_core:ancient_alloy",ProspectingSearch.focusId(" Ancient Alloy "));
        equal("example:ore",ProspectingSearch.focusId("example:ore"));
        expect(IllegalArgumentException.class, () -> ProspectingSearch.focusId("???"));
        var map = new HashMap<Offset, ProspectingSearch.Cell>();
        for (int x=1;x<=8;x++) map.put(new Offset(x,0,0),ProspectingSearch.Cell.deposit("rpg_core:test_"+x,false));
        var report = ProspectingSearch.scan(search,1,(x,y,z)->map.getOrDefault(new Offset(x,y,z),EMPTY_CELL),"rpg_core:test_8");
        equal("rpg_core:test_8",only(report).material());
        equal(2108,report.readCells());
        equal(0,ProspectingSearch.scan(search,1,(x,y,z)->map.getOrDefault(new Offset(x,y,z),EMPTY_CELL),"rpg_core:not_present").totalSignals());
    }
    private static void rockSurveyJournal() {
        var a = UUID.randomUUID(); var b = UUID.randomUUID();
        var records = new MiningFieldRecords();
        var key = ProspectingSearch.FieldKey.at("minecraft:overworld",12,-1,0,11);
        equal(new ProspectingSearch.FieldKey("minecraft:overworld",12,-1,0,0),key);
        equal(key,ProspectingSearch.FieldKey.at("minecraft:overworld",12,-12,11,0));
        equal(true,records.recordFieldSurvey(a,key,1)); equal(false,records.recordFieldSurvey(a,key,1));
        equal(true,records.recordFieldSurvey(a,key,2)); equal(false,records.recordFieldSurvey(a,key,1));
        equal(true,records.recordFieldSurvey(b,key,1));
        equal(true,records.recordFieldSurvey(a,ProspectingSearch.FieldKey.at("minecraft:the_nether",12,-1,0,11),1));
        equal(true,records.recordFieldSurvey(a,ProspectingSearch.FieldKey.at("minecraft:overworld",12,0,0,11),1));
        equal(2,records.fieldSurveyedTier(a,key)); equal(1,records.fieldSurveyedTier(b,key));
    }
    private static void rockSurveyPersistence() throws Exception {
        Path file = Files.createTempFile("prospect-old-field", ".dat");
        UUID a = UUID.fromString("00000000-0000-0000-0000-000000000001");
        try {
            Files.writeString(file,"version 1\nclaim minecraft:overworld 42\ncarry "+a+" rpg_core:pyrite 400\n"
                    +"survey "+a+" minecraft:overworld rpg_core:iron 1 2 3 2\n");
            var old = MiningFieldRecords.load(file); var ore = new Geology.DepositKey("minecraft:overworld","rpg_core:iron",1,2,3);
            equal(2,old.surveyedTier(a,ore));
            var key = ProspectingSearch.FieldKey.at("minecraft:overworld",12,20,-30,-40);
            equal(true,old.recordFieldSurvey(a,key,1)); old.save(file);
            equal(true,Files.readString(file).startsWith("version 2\n"));
            var updated = MiningFieldRecords.load(file);
            equal(1,updated.fieldSurveyedTier(a,key)); equal(false,updated.recordFieldSurvey(a,key,1));
            equal(2,updated.surveyedTier(a,ore)); equal(false,updated.recordSurvey(a,ore,2));
            equal(Map.of(),updated.claim("minecraft:overworld",42,a,Map.of("rpg_core:pyrite",100)));
            equal(Map.of("rpg_core:pyrite",1),updated.claim("minecraft:overworld",43,a,Map.of("rpg_core:pyrite",100)));
            equal(true,updated.recordFieldSurvey(a,key,3)); updated.save(file);
            equal(3,MiningFieldRecords.load(file).fieldSurveyedTier(a,key));
        } finally { Files.deleteIfExists(file); }
    }
    private static void rockSurveyCorruption() throws Exception {
        Path file = Files.createTempFile("prospect-bad-field", ".dat");
        String a="00000000-0000-0000-0000-000000000001";
        String good = "field "+a+" minecraft:overworld 12 1 2 3 1\n";
        try {
            for (String bad : List.of("version 1\n"+good,"version 2\n"+good+good,
                    "version 2\n"+good.replace(" 12 "," 0 "), "version 2\n"+good.replace(" 3 1"," 3 5"),
                    "version 2\n"+good.replace("minecraft:overworld","invalid"),"version 3\n"+good)) {
                Files.writeString(file,bad); expect(IOException.class,()->MiningFieldRecords.load(file));
            }
        } finally { Files.deleteIfExists(file); }
    }
    private static void rockSurveyXp() {
        var store = new ProgressionStore(); var records = new MiningFieldRecords();
        var player = UUID.randomUUID(); var npc = UUID.randomUUID();
        var key = ProspectingSearch.FieldKey.at("minecraft:overworld",12,10,10,10);
        for (UUID actor : List.of(player,npc)) for (int i=0;i<10;i++) {
            if (records.recordFieldSurvey(actor,key,1)) store.award(actor,rules,Prospecting.ACTION);
        }
        equal(16L,store.totalXp(player,Prospecting.TRACK));
        equal(3L,store.totalXp(player,"rpg_core:perception")); equal(2L,store.totalXp(player,"rpg_core:intellect"));
        equal(store.progress(player,rules,Prospecting.TRACK),store.progress(npc,rules,Prospecting.TRACK));
        equal(0L,store.totalXp(player,MINING));
    }
    private static void rockSurveyGate(ProspectingSearch.Settings search) {
        var gate = new ProspectingSearch.ScanGate(); var independent = new ProspectingSearch.ScanGate();
        UUID a=UUID.randomUUID(),b=UUID.randomUUID(); int cd=search.cooldownTicks();
        equal(true,gate.tryAcquire(a,100,cd)); equal(false,gate.tryAcquire(a,101,cd));
        equal(false,gate.tryAcquire(b,100,cd)); equal(true,gate.tryAcquire(b,101,cd));
        equal(true,independent.tryAcquire(a,101,cd));
        equal(true,gate.tryAcquire(a,100+cd,cd)); equal(false,gate.tryAcquire(b,100+cd,cd));
        equal(true,gate.tryAcquire(b,101+cd,cd));
        equal(true,gate.tryAcquire(a,0,cd)); // world clock reset clears session-only cache
    }
    private static void rockSurveyHostTag(Path resources) throws Exception {
        String tag = Files.readString(resources.resolve("data/rpg_core/tags/block/prospecting_host_rocks.json"));
        for (String id : List.of("stone","deepslate","granite","andesite","diorite","tuff","calcite","basalt",
                "blackstone","end_stone","netherrack","sandstone","terracotta","obsidian"))
            equal(true,tag.contains("\"minecraft:"+id+"\""));
        for (String id : List.of("stone_bricks","cobblestone","polished_andesite","stone_slab","oak_log","iron_ore","bricks"))
            equal(false,tag.contains("\"minecraft:"+id+"\""));
    }

    private static Smithing.Input sm(String item,int n,String material,int q,int w,MaterialTraits t,Smithing.Heat heat,int damage,int max){
        return new Smithing.Input(item,n,q<0?null:new MaterialQuality.Value(material,q),t,w,heat,damage,max);
    }
    private static Smithing.Input sm(String item,int n){return sm(item,n,"rpg_core:none",-1,-1,null,null,0,0);}
    private static Smithing.Input hammer(int damage){return sm(Smithing.HAMMERS.getLast(),1,"rpg_core:none",-1,-1,null,null,damage,100);}
    private static List<Smithing.Input> smSlots(Smithing.Input a,Smithing.Input b,Smithing.Input c,Smithing.Input fuel,Smithing.Input hammer){return Arrays.asList(a,b,c,fuel,hammer);}
    private static Optional<Smithing.Plan> smPlan(Smithing.Settings s,Smithing.Operation op,int level,long time,Smithing.Input a,Smithing.Input b,Smithing.Input c,Smithing.Input fuel,Smithing.Input hammer){return Smithing.plan(s,op,smSlots(a,b,c,fuel,hammer),level,time);}
    private static void smithCatalog(){
        equal(35,SmithingCatalog.METALS.size());equal(16,SmithingCatalog.ALLOYS.size());
        Set<String> ids=new HashSet<>();
        for(var m:SmithingCatalog.METALS) for(var f:Smithing.Form.values()){
            String id=m.product(f);equal(true,ids.add(id));equal(m.properties(),MaterialProperties.forItem(id).orElseThrow());
            equal(new Smithing.Stock(m,f),Smithing.stock(id).orElseThrow());
        }
        equal(700,ids.size());equal(7,Smithing.operations(Smithing.Station.FORGE).size());equal(16,Smithing.operations(Smithing.Station.ANVIL).size());
    }
    private static void smithInvalid(String config)throws Exception{
        for(String bad:List.of(config.replace("cooling 4","cooling 0"),config.replace("band 500","band 333"),
                config.replace("fuel minecraft:coal 1450","fuel minecraft:coal 3000"),config.replace("operation BLADE 600 2","operation BLADE 600 0"),
                config.replace("operation COOL 0 0",""),config+"\nnovice 6000"))
            expect(IOException.class,()->Smithing.Settings.parse(new StringReader(bad)));
        expect(IllegalArgumentException.class,()->new Smithing.Heat(2501,0));
    }
    private static void smithRefine(Smithing.Settings s){
        for(var m:SmithingCatalog.METALS){
            if(m.raw()==null&&!m.id().equals("netherite"))continue;
            String raw=m.raw()==null?"minecraft:ancient_debris":m.raw();
            var t=new MaterialTraits(6000,3);
            var out=smPlan(s,Smithing.Operation.REFINE,100,0,sm(raw,2,m.raw()==null?"rpg_core:ancient_alloy":m.material(),8000,-1,t,null,0,0),null,null,sm("rpg_core:forge_coke",4),null).orElseThrow();
            equal(m.raw()==null?"minecraft:netherite_scrap":m.ingot(),out.item());equal(2,out.count());equal(2,out.costs().first());equal(2,out.costs().fuel());equal(2,out.awardCount());
            equal(m.material(),out.grade().material());equal(8000,out.grade().quality());equal(t,out.traits());
        }
    }
    private static void smithOreBlocks(Smithing.Settings s){
        int checked=0;
        var fuel=sm("rpg_core:forge_coke",8);
        for(var ore:MaterialCatalog.ORES){
            for(String block:ore.blocks()){
                String id="rpg_core:"+block;
                if(!ore.metal()){
                    equal(Optional.empty(),Smithing.refiningInput(id));
                    equal(false,Smithing.forgeInput(id));
                    continue;
                }
                var raw=Smithing.refiningInput(id).orElseThrow();
                equal(true,Smithing.forgeInput(id));
                var metal=Smithing.metal(ore.id()).orElseThrow();
                int yield=block.equals(ore.rich())?2:1;
                var p=smPlan(s,Smithing.Operation.REFINE,1,0,sm(id,1),null,null,fuel,null).orElseThrow();
                equal(metal.ingot(),raw.output());equal(metal.ingot(),p.item());
                equal(yield,p.count());equal(yield,p.costs().fuel());equal(1,p.costs().first());
                equal(null,p.grade());equal(yield,p.awardCount());checked++;
            }
        }
        for(String metal:List.of("copper","iron","gold"))for(String prefix:List.of("","deepslate_")){
            var p=smPlan(s,Smithing.Operation.REFINE,1,0,sm("minecraft:"+prefix+metal+"_ore",1),null,null,fuel,null).orElseThrow();
            equal("minecraft:"+metal+"_ingot",p.item());equal(1,p.count());checked++;
        }
        var nether=smPlan(s,Smithing.Operation.REFINE,1,0,sm("minecraft:nether_gold_ore",1),null,null,fuel,null).orElseThrow();
        equal("minecraft:gold_ingot",nether.item());equal(1,nether.count());
        equal(55,checked+1);
    }
    private static void smithSmeltSlots(Smithing.Settings s){
        var fuel=sm("minecraft:coal",4);
        var a=sm("minecraft:copper_ingot",2);
        var b=sm("rpg_core:raw_tin",3);
        var c=sm("minecraft:raw_iron",5);
        var p=smPlan(s,Smithing.Operation.REFINE,1,0,a,b,c,fuel,null).orElseThrow();
        equal("rpg_core:tin_ingot",p.item());equal(3,p.count());equal(new Smithing.Costs(0,3,0,3,0),p.costs());
        p=smPlan(s,Smithing.Operation.REFINE,1,0,null,null,c,fuel,null).orElseThrow();
        equal("minecraft:iron_ingot",p.item());equal(new Smithing.Costs(0,0,4,4,0),p.costs());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.REFINE,1,0,a,null,null,fuel,null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.REFINE,1,0,a,b,c,fuel,hammer(0)));
    }
    private static void smithSmeltBatches(Smithing.Settings s){
        var raw=sm("minecraft:raw_copper",64);
        var p=smPlan(s,Smithing.Operation.REFINE,1,0,raw,null,null,sm("minecraft:coal",64),null).orElseThrow();
        equal(Smithing.MAX_SMELT_INGOTS,p.count());equal(p.count(),p.costs().first());equal(p.count(),p.costs().fuel());
        p=smPlan(s,Smithing.Operation.REFINE,1,0,raw,null,null,sm("minecraft:coal",3),null).orElseThrow();
        equal(3,p.count());equal(3,p.costs().fuel());
        p=smPlan(s,Smithing.Operation.REFINE,1,0,sm("rpg_core:rich_tin_ore",64),null,null,sm("minecraft:coal",7),null).orElseThrow();
        equal(6,p.count());equal(3,p.costs().first());equal(6,p.costs().fuel());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.REFINE,1,0,sm("rpg_core:rich_tin_ore",1),null,null,sm("minecraft:coal",1),null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.REFINE,1,0,raw,null,null,null,null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.REFINE,1,0,sm("rpg_core:raw_tungsten",1),null,null,sm("minecraft:charcoal",64),null));
        equal("rpg_core:tungsten_ingot",smPlan(s,Smithing.Operation.REFINE,1,0,sm("rpg_core:raw_tungsten",1),null,null,sm("rpg_core:forge_coke",1),null).orElseThrow().item());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.REFINE,1,0,raw,null,null,sm("minecraft:stick",64),null));
    }
    private static void smithSmeltPractice(Smithing.Settings s){
        var raw=sm("rpg_core:raw_veyral",5,"rpg_core:veyral",9500,-1,new MaterialTraits(7000,3),null,0,0);
        var fuel=sm("rpg_core:forge_coke",5);
        var a=smPlan(s,Smithing.Operation.REFINE,1,0,raw,null,null,fuel,null).orElseThrow();
        var b=smPlan(s,Smithing.Operation.REFINE,100,0,raw,null,null,fuel,null).orElseThrow();
        equal(5,a.awardCount());equal("rpg_core:refine_metal",a.awardAction());
        equal(a.work(),a.grade().quality());equal(true,a.grade().quality()<b.grade().quality());
        equal(raw.traits(),a.traits());equal("rpg_core:veyral",a.grade().material());
        var store=new ProgressionStore();var player=UUID.randomUUID();var npc=UUID.randomUUID();
        for(int i=0;i<a.awardCount();i++){
            store.award(player,rules,a.awardAction());store.award(npc,rules,a.awardAction());
        }
        equal(30L,store.totalXp(player,Smithing.TRACK));equal(30L,store.totalXp(npc,Smithing.TRACK));
        var alloy=smPlan(s,Smithing.Operation.ALLOY,1,0,sm("minecraft:copper_ingot",2),sm("rpg_core:tin_ingot",1),null,sm("minecraft:coal",1),null).orElseThrow();
        equal(1,alloy.awardCount());
        var heat=smPlan(s,Smithing.Operation.HEAT_ONE,1,0,sm("minecraft:iron_ingot",1),null,null,sm("rpg_core:forge_coke",1),null).orElseThrow();
        equal(0,heat.awardCount());
    }
    private static void smithAlloys(Smithing.Settings s){
        for(var recipe:SmithingCatalog.ALLOYS){
            var in=new ArrayList<Smithing.Input>();
            recipe.ingredients().forEach((id,n)->in.add(sm(id,n)));
            while(in.size()<3)in.add(null);
            var p=smPlan(s,Smithing.Operation.ALLOY,100,0,in.get(0),in.get(1),in.get(2),sm("rpg_core:forge_coke",8),null).orElseThrow();
            equal(Smithing.metal(recipe.metal()).orElseThrow().ingot(),p.item());equal(recipe.count(),p.count());
            for(int i=0;i<3;i++)equal(in.get(i)==null?0:in.get(i).count(),p.costs().slot(i));
            equal(null,p.grade());
        }
        equal(Optional.empty(),smPlan(s,Smithing.Operation.ALLOY,100,0,sm("minecraft:copper_ingot",1),sm("rpg_core:tin_ingot",1),null,sm("rpg_core:forge_coke",2),null));
    }
    private static void smithBlend(Smithing.Settings s){
        var copper=sm("minecraft:copper_ingot",2,"rpg_core:copper",8500,8000,new MaterialTraits(9000,1),null,0,0);
        var tin=sm("rpg_core:tin_ingot",1,"rpg_core:tin",5500,7000,new MaterialTraits(3000,2),null,0,0);
        var fuel=sm("rpg_core:forge_coke",2);
        var p=smPlan(s,Smithing.Operation.ALLOY,100,0,copper,tin,null,fuel,null).orElseThrow();
        equal(7000,p.grade().quality());equal(7000,p.work());equal(new MaterialTraits(7000,3),p.traits());
        var ungraded=smPlan(s,Smithing.Operation.ALLOY,100,0,copper,sm("rpg_core:tin_ingot",1),null,fuel,null).orElseThrow();
        equal(null,ungraded.grade());equal(null,ungraded.traits());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.ALLOY,100,0,copper,tin,sm("minecraft:iron_ingot",1),fuel,null));
    }
    private static void smithHeat(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();var t=new MaterialTraits(3000,4);
        var ingot=sm(m.ingot(),3,m.material(),7500,7000,t,null,0,0);
        var p=smPlan(s,Smithing.Operation.HEAT_THREE,1,100,ingot,null,null,sm("rpg_core:forge_coke",3),null).orElseThrow();
        equal(3,p.count());equal(3,p.costs().first());equal(3,p.costs().fuel());equal(ingot.grade(),p.grade());equal(t,p.traits());equal(null,p.operation().action());
        var hot=sm(p.item(),3,m.material(),7500,7000,t,p.heat(),0,0);
        var cooled=smPlan(s,Smithing.Operation.COOL,100,20000,hot,null,null,null,null).orElseThrow();
        equal(m.ingot(),cooled.item());equal(3,cooled.count());equal(ingot.grade(),cooled.grade());equal(7000,cooled.work());equal(null,cooled.operation().action());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.HEAT_THREE,1,0,ingot,null,null,sm("minecraft:coal",2),null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.HEAT_ONE,100,0,sm("minecraft:netherite_scrap",1),null,null,sm("rpg_core:forge_coke",2),null));
    }
    private static void smithCooling(Smithing.Settings s){
        var heat=new Smithing.Heat(1400,500);
        equal(1400,heat.current(519,s));equal(1396,heat.current(520,s));equal(0,heat.current(499,s));equal(0,heat.current(Long.MAX_VALUE,s));
    }
    private static void smithShape(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();
        for(var op:Smithing.operations(Smithing.Station.ANVIL)){
            if(op.form()==null)continue;
            var good=sm(m.product(Smithing.Form.HOT),op.input(),m.material(),8000,8000,null,new Smithing.Heat(Smithing.workHeat(m)+100,100),0,0);
            var out=smPlan(s,op,100,100,good,null,null,null,hammer(0)).orElseThrow();
            equal(m.product(Smithing.Form.WORKPIECE),out.item());equal(op.input(),out.costs().first());equal(1,out.count());equal(good.grade(),out.grade());equal(op,out.workpiece().recipe());equal(null,out.awardAction());
            equal(Optional.empty(),smPlan(s,op,100,10000,good,null,null,null,hammer(0)));
            equal(Optional.empty(),smPlan(s,op,100,100,good,null,null,null,hammer(100)));
            equal(Optional.empty(),smPlan(s,op,100,100,sm(m.ingot(),3),null,null,null,hammer(0)));
        }
    }
    private static void smithSplitBillets(Smithing.Settings s){
        for(var m:SmithingCatalog.METALS)for(var op:Smithing.operations(Smithing.Station.ANVIL)){
            if(op.form()==null)continue;
            int n=op.input(),base=Smithing.workHeat(m);
            var a=sm(m.product(Smithing.Form.HOT),1,m.material(),8000,8000,new MaterialTraits(6000,3),new Smithing.Heat(base+180,0),0,0);
            var b=sm(m.product(Smithing.Form.HOT),1,m.material(),7000,6500,new MaterialTraits(3000,1),new Smithing.Heat(base+120,10),0,0);
            var c=sm(m.product(Smithing.Form.HOT),1,m.material(),6000,7000,new MaterialTraits(10000,4),new Smithing.Heat(base+60,20),0,0);
            var p=smPlan(s,op,100,20,a,n>=2?b:null,n==3?c:null,null,hammer(0)).orElseThrow();
            equal(m.product(Smithing.Form.WORKPIECE),p.item());equal(1,p.count());equal(1,p.costs().first());
            equal(n>=2?1:0,p.costs().second());equal(n==3?1:0,p.costs().third());equal(0,p.awardCount());
            equal(true,p.inPlace());equal(n==3?c.heat():n==2?b.heat():a.heat(),p.heat());
            equal(n==3?7000:n==2?7500:8000,p.grade().quality());
            equal(new MaterialTraits(n==3?6000:n==2?4000:6000,3),p.traits());
            equal(true,p.work()<=(n>=2?6500:8000));
            equal(op,p.workpiece().recipe());
        }
    }
    private static void smithSplitReject(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();var op=Smithing.Operation.PICKAXE_HEAD;
        var heat=new Smithing.Heat(Smithing.workHeat(m)+200,0);
        var a=sm(m.product(Smithing.Form.HOT),1,m.material(),8000,7500,null,heat,0,0);
        var b=sm(m.product(Smithing.Form.HOT),1,m.material(),6500,6500,null,heat,0,0);
        var cold=sm(m.product(Smithing.Form.HOT),1,m.material(),5000,5000,null,new Smithing.Heat(Smithing.workHeat(m)-1,0),0,0);
        var missing=sm(m.product(Smithing.Form.HOT),1);
        var copper=Smithing.metal("copper").orElseThrow();
        var other=sm(copper.product(Smithing.Form.HOT),1,copper.material(),8000,8000,null,heat,0,0);
        equal(Optional.empty(),smPlan(s,op,100,0,a,b,null,null,hammer(0)));
        for(var bad:List.of(cold,missing,other,sm(m.ingot(),1)))
            equal(Optional.empty(),smPlan(s,op,100,0,a,b,bad,null,hammer(0)));
        equal(Optional.empty(),smPlan(s,op,100,0,a,b,b,null,hammer(100)));
        var a2=sm(a.item(),2,m.material(),8000,7500,null,heat,0,0);
        var b2=sm(b.item(),2,m.material(),6500,6500,null,heat,0,0);
        var p=smPlan(s,op,100,0,a2,b2,null,null,hammer(0)).orElseThrow();
        equal(2,p.costs().first());equal(1,p.costs().second());equal(0,p.costs().third());
        equal(false,p.inPlace());equal(7500,p.grade().quality());
        // Existing workpiece cannot accidentally consume or ignore another slot.
        equal(Optional.empty(),smPlan(s,Smithing.Operation.DRAW,100,100,workInput(p),null,b,null,hammer(0)));
    }
    private static void smithSplitHeating(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();
        var a=sm(m.ingot(),1,m.material(),8000,8000,new MaterialTraits(6000,3),null,0,0);
        var b=sm(m.ingot(),1,m.material(),7000,6500,new MaterialTraits(3000,1),null,0,0);
        var c=sm(m.product(Smithing.Form.HOT),1,m.material(),6000,7000,new MaterialTraits(10000,4),new Smithing.Heat(600,0),0,0);
        var fuel=sm("rpg_core:forge_coke",3);
        var p=smPlan(s,Smithing.Operation.HEAT_THREE,1,100,a,b,c,fuel,null).orElseThrow();
        equal(3,p.count());equal(m.product(Smithing.Form.HOT),p.item());equal(new Smithing.Costs(1,1,1,3,0),p.costs());
        equal(7000,p.grade().quality());equal(new MaterialTraits(6000,3),p.traits());equal(6500,p.work());
        equal(true,p.heat().current(100,s)>=Smithing.workHeat(m));equal(0,p.awardCount());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.HEAT_THREE,1,100,a,b,c,sm("rpg_core:forge_coke",2),null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.HEAT_THREE,1,100,a,b,sm("minecraft:copper_ingot",1),fuel,null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.HEAT_THREE,1,100,a,b,sm("minecraft:netherite_scrap",1),fuel,null));
    }
    private static void smithSplitUnknown(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();var heat=new Smithing.Heat(Smithing.workHeat(m)+100,0);
        var a=sm(m.product(Smithing.Form.HOT),2,m.material(),8000,7500,new MaterialTraits(9000,2),heat,0,0);
        var b=sm(a.item(),1,"rpg_core:none",-1,-1,null,heat,0,0);
        var p=smPlan(s,Smithing.Operation.PICKAXE_HEAD,100,0,a,null,b,null,hammer(0)).orElseThrow();
        equal(null,p.grade());equal(null,p.traits());equal(1,p.costs().third());equal(true,p.inPlace());
    }
    private static void smithAssemble(Smithing.Settings s){
        var oak=Woodworking.SPECIES.getFirst();var handle=sm(oak.product(Woodworking.Form.HAFT),1,oak.material(),9000,9000,new MaterialTraits(5000,16),null,0,0);
        Set<Integer> lifetimes=new HashSet<>();
        for(var m:SmithingCatalog.METALS)for(var form:Smithing.Form.values()){
            if(form.assembled()==null)continue;
            var head=sm(m.product(form),1,m.material(),9000,9000,null,null,0,0);
            var p=smPlan(s,Smithing.Operation.ASSEMBLE,100,0,head,handle,null,null,hammer(0)).orElseThrow();
            equal(m.product(form.assembled()),p.item());equal(oak.id(),p.handle().species());equal(new MaterialTraits(5000,16),p.handle().traits());
            equal(1,p.costs().first());equal(1,p.costs().second());equal(true,p.stats().durability()>0);lifetimes.add(p.stats().durability());
            var low=smPlan(s,Smithing.Operation.ASSEMBLE,1,0,head,sm(oak.product(Woodworking.Form.HAFT),1),null,null,hammer(0)).orElseThrow();
            equal(true,p.stats().durability()>low.stats().durability());
        }
        equal(true,lifetimes.size()>20);
    }
    private static void smithMastery(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();
        var stock=sm(m.product(Smithing.Form.HOT),3,m.material(),9500,-1,null,new Smithing.Heat(1800,0),0,0);
        var novice=smPlan(s,Smithing.Operation.PICKAXE_HEAD,1,0,stock,null,null,null,hammer(0)).orElseThrow();
        var master=smPlan(s,Smithing.Operation.PICKAXE_HEAD,100,0,stock,null,null,null,hammer(0)).orElseThrow();
        equal(true,master.work()>novice.work());equal(true,master.costs().wear()<novice.costs().wear());
    }
    private static void smithRepair(Smithing.Settings s){
        var m=Smithing.metal("steel").orElseThrow();
        var damaged=sm(m.product(Smithing.Form.AXE),1,m.material(),7500,7000,new MaterialTraits(2000,4),null,500,1000);
        var out=smPlan(s,Smithing.Operation.REPAIR,100,0,damaged,sm(m.ingot(),1),null,null,hammer(0)).orElseThrow();
        equal(250,out.repairDamage());equal(damaged.grade(),out.grade());equal(damaged.work(),out.work());equal(damaged.traits(),out.traits());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.REPAIR,100,0,damaged,sm("minecraft:iron_ingot",1),null,null,hammer(0)));
    }
    private static void smithProficiency(){
        for(var metal:SmithingCatalog.METALS){
            String pick=metal.product(Smithing.Form.PICKAXE),axe=metal.product(Smithing.Form.AXE);
            var p=rules.track(MINING).progress(0);var w=rules.track(Forestry.TRACK).progress(0);
            equal(true,proficiency.configures(pick));equal(true,axes.configures(axe));
            equal(proficiency.speedBasisPoints(p,Smithing.proficiencyItem(pick)),proficiency.speedBasisPoints(p,pick));
            equal(proficiency.speedBasisPoints(p,pick),proficiency.profile(p).speedBasisPoints(pick));
            equal(axes.speedBasisPoints(w,axe),axes.profile(w).speedBasisPoints(axe));
        }
    }
    private static void smithUpgrade()throws Exception{
        var dir=Files.createTempDirectory("smith-upgrade");var f=dir.resolve("progression.rules");
        try{
            String old="version 1\ntrack skill rpg_core:smithing 20 4000 600 28\naction rpg_core:forge_item rpg_core:smithing=3\n";
            Files.writeString(f,old);equal(true,RulesFileUpgrade.enableSmithing(f,currentDefaults));
            equal(old,Files.readString(dir.resolve("progression.rules.pre-smithing.bak")));
            var r=Rules.parse(Files.newBufferedReader(f));equal(20,r.track(Smithing.TRACK).maxLevel());equal(3L,r.awardsFor("rpg_core:forge_item").get(Smithing.TRACK));
            for(String action:Smithing.ACTIONS)equal(true,r.hasAction(action));
            equal(false,RulesFileUpgrade.enableSmithing(f,currentDefaults));
            Files.writeString(f,"version 1\ntrack skill rpg_core:mining 20 4000 600 28\n");equal(false,RulesFileUpgrade.enableSmithing(f,currentDefaults));
        }finally{try(var stream=Files.walk(dir)){for(var file:stream.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(file);}}
    }
    private static void smithAssets(Path resources)throws Exception{
        var assets=resources.resolve("assets/rpg_core");var recipes=resources.resolve("data/rpg_core/recipe");
        for(var m:SmithingCatalog.METALS)for(var form:Smithing.Form.values())
            equal(true,Files.size(assets.resolve("models/item/"+m.product(form).substring(9)+".json"))>0);
        for(String id:List.of("smithing_forge","smithing_anvil","forge_coke","stone_smithing_hammer","bronze_smithing_hammer","iron_smithing_hammer","steel_smithing_hammer"))
            equal(true,Files.size(recipes.resolve(id+".json"))>0);
    }

    /** The simulated inventory adapter applies the exact same pure plans as the real station adapter. */
    private static Smithing.Input workInput(Smithing.Plan p){
        return new Smithing.Input(p.item(),p.count(),p.grade(),p.traits(),p.work(),p.heat(),0,0,p.workpiece());
    }
    private static Smithing.Plan startWork(Smithing.Settings s,SmithingCatalog.Metal m,Smithing.Operation recipe,int level,int quantity){
        return smPlan(s,recipe,level,0,sm(m.product(Smithing.Form.HOT),quantity,m.material(),9500,-1,new MaterialTraits(7000,5),
                new Smithing.Heat(Math.min(2200,Smithing.workHeat(m)+400),0),0,0),null,null,null,hammer(0)).orElseThrow();
    }
    private static Smithing.Plan step(Smithing.Settings s,Smithing.Input in,Smithing.Operation op,int level,long now){
        return smPlan(s,op,level,now,in,null,null,null,hammer(0)).orElseThrow();
    }
    private static void workpieceStart(Smithing.Settings s){
        var m=Smithing.metal("steel").orElseThrow();
        var a=startWork(s,m,Smithing.Operation.BLADE,50,2);
        equal(true,a.inPlace());equal(1,a.count());equal(2,a.costs().first());equal(m.product(Smithing.Form.WORKPIECE),a.item());
        equal(null,a.awardAction());equal(false,a.workpiece().complete());equal(0,a.workpiece().hits());
        var b=startWork(s,m,Smithing.Operation.BLADE,50,3);equal(false,b.inPlace());equal(2,b.costs().first());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.FINISH,100,0,workInput(a),null,null,null,hammer(0)));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.ASSEMBLE,100,0,workInput(a),sm("rpg_core:oak_tool_haft",1),null,null,hammer(0)));
    }
    private static void workpieceFinish(Smithing.Settings s){
        var m=Smithing.metal("copper").orElseThrow();
        var result=finishWork(s,m,Smithing.Operation.FITTING,100);
        equal(m.product(Smithing.Form.FITTING),result.item());equal(2,result.count());equal(1,result.costs().first());
        equal("rpg_core:forge_item",result.awardAction());equal(null,result.workpiece());equal(null,result.heat());
        equal(new MaterialQuality.Value(m.material(),9500),result.grade());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.FINISH,100,10000,workInput(result),null,null,null,hammer(0)));
    }
    private static void workpieceImpact(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();var start=workInput(startWork(s,m,Smithing.Operation.BLADE,1,2));
        var hit=step(s,start,Smithing.Operation.DRAW,1,0);equal(2,hit.workpiece().length());
        equal(true,hit.costs().wear()>0);equal(true,hit.heat().initial()<start.heat().initial());equal(null,hit.awardAction());equal(true,hit.inPlace());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.DRAW,1,0,workInput(hit),null,null,null,hammer(0)));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.PUNCH,1,10,workInput(hit),null,null,null,hammer(0)));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.DRAW,1,100000,workInput(hit),null,null,null,hammer(0)));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.DRAW,1,10,workInput(hit),null,null,null,hammer(100)));
    }
    private static void workpiecePrecision(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();var in=workInput(startWork(s,m,Smithing.Operation.SHOVEL_HEAD,100,1));
        // Three unit heavy draw reaches length; repeated face creates flaws on spread.
        var hit=step(s,in,Smithing.Operation.DRAW,100,0);
        equal(3,hit.workpiece().length());
        var wrong=step(s,workInput(hit),Smithing.Operation.SPREAD,100,10);
        equal(2,wrong.workpiece().defects());
        var turn=step(s,workInput(hit),Smithing.Operation.TURN,100,10);
        var correct=step(s,workInput(turn),Smithing.Operation.SPREAD,100,10);
        equal(0,correct.workpiece().defects());
        var flipped=step(s,workInput(correct),Smithing.Operation.TURN,100,20);
        var overshoot=step(s,workInput(flipped),Smithing.Operation.SPREAD,100,20);
        equal(1,overshoot.workpiece().strain());equal(2,overshoot.workpiece().defects());
        var light=step(s,workInput(flipped),Smithing.Operation.FORCE,100,20);
        var exact=step(s,workInput(light),Smithing.Operation.SPREAD,100,20);
        equal(0,exact.workpiece().strain());equal(0,exact.workpiece().defects());equal(4,exact.workpiece().width());
    }
    private static void workpieceDress(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();var in=workInput(startWork(s,m,Smithing.Operation.SHOVEL_HEAD,100,1));
        var hit=step(s,in,Smithing.Operation.DRAW,100,0);
        var wrong=step(s,workInput(hit),Smithing.Operation.PUNCH,100,10);
        equal(1,wrong.workpiece().strain());equal(3,wrong.workpiece().defects());
        var dressed=step(s,workInput(wrong),Smithing.Operation.DRESS,100,20);
        equal(0,dressed.workpiece().defects());equal(1,dressed.workpiece().strain());equal(wrong.grade(),dressed.grade());equal(wrong.traits(),dressed.traits());
        equal(wrong.workpiece().ceiling(),dressed.workpiece().ceiling());equal(null,dressed.awardAction());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.DRESS,100,30,workInput(dressed),null,null,null,hammer(0)));
    }
    private static void workpieceReheat(Smithing.Settings s){
        var m=Smithing.metal("tungsten").orElseThrow();var a=startWork(s,m,Smithing.Operation.PICKAXE_HEAD,100,3);
        var hit=step(s,workInput(a),Smithing.Operation.DRAW,100,0);
        var in=workInput(hit);
        equal(Optional.empty(),smPlan(s,Smithing.Operation.HEAT_ONE,100,1000,in,null,null,sm("rpg_core:forge_coke",1),null));
        var reheated=smPlan(s,Smithing.Operation.HEAT_ONE,100,10000,in,null,null,sm("rpg_core:forge_coke",2),null).orElseThrow();
        equal(2,reheated.costs().fuel());equal(hit.workpiece(),reheated.workpiece());equal(hit.grade(),reheated.grade());equal(hit.traits(),reheated.traits());equal(null,reheated.awardAction());
        equal(true,reheated.heat().initial()>=Smithing.workHeat(m)+100);
        equal(Optional.empty(),smPlan(s,Smithing.Operation.COOL,100,10000,in,null,null,null,null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.HEAT_TWO,100,10000,in,null,null,sm("rpg_core:forge_coke",4),null));
    }
    private static Smithing.Plan finishWork(Smithing.Settings s,SmithingCatalog.Metal m,Smithing.Operation recipe,int level){
        var p=startWork(s,m,recipe,level,recipe.input());long now=0;
        for(int n=0;n<256;n++){
            var in=workInput(p);var next=SmithingWork.recommend(s,in,hammer(0),level,now).orElseThrow();
            if(next==Smithing.Operation.HEAT_ONE)
                p=smPlan(s,next,level,now,in,null,null,sm("rpg_core:forge_coke",8),null).orElseThrow();
            else p=step(s,in,next,level,now);
            if(next==Smithing.Operation.FINISH){equal("rpg_core:forge_item",p.awardAction());return p;}
            equal(null,p.awardAction());
            now+=s.workRules().cadence();
        }
        throw new AssertionError("Planner failed to finish "+recipe+" "+m.id());
    }
    private static void workpieceAll(Smithing.Settings s){
        for(var m:SmithingCatalog.METALS)for(var op:SmithingWork.DEFAULT_TARGETS.keySet()){
            var novice=finishWork(s,m,op,1);var master=finishWork(s,m,op,100);
            equal(m.product(op.form()),novice.item());equal(novice.item(),master.item());equal(op.count(),master.count());
            equal(true,master.work()>=novice.work());equal(novice.grade(),master.grade());equal(novice.traits(),master.traits());
        }
    }
    private static void workpieceParity(Smithing.Settings s)throws Exception{
        var m=Smithing.metal("bronze").orElseThrow();
        var p=finishWork(s,m,Smithing.Operation.AXE_HEAD,38);var n=finishWork(s,m,Smithing.Operation.AXE_HEAD,38);
        equal(p,n);var store=new ProgressionStore();var player=UUID.randomUUID();var npc=UUID.randomUUID();
        earn(store,player,p.awardAction());earn(store,npc,n.awardAction());
        equal(store.progress(player,rules,Smithing.TRACK),store.progress(npc,rules,Smithing.TRACK));
        equal(10L,store.progress(player,rules,Smithing.TRACK).totalXp());
    }
    private static void workpieceLegacy(String config)throws Exception{
        String legacy=config.lines().filter(l->!l.startsWith("work_cadence")&&!l.startsWith("impact_heat")&&!l.startsWith("defect_penalty")
                &&!l.startsWith("target ")&&!Arrays.stream(Smithing.Operation.values()).filter(SmithingWork::workOperation).anyMatch(op->l.startsWith("operation "+op.name()+" "))).reduce("",(a,b)->a+b+"\n");
        equal(SmithingWork.defaults(),Smithing.Settings.parse(new StringReader(legacy)).workRules());
        for(String bad:List.of(config.replace("work_cadence 8","work_cadence 0"),config.replace("impact_heat 12","impact_heat 101"),
                config.replace("target BLADE 8 3 0","target BLADE 99 3 0"),config+"\ntarget BLADE 1 2 3"))
            expect(IOException.class,()->Smithing.Settings.parse(new StringReader(bad)));
    }
    private static void workpieceMalformed()throws Exception{
        var target=new SmithingWork.Target(8,3,0);
        expect(IllegalArgumentException.class,()->new SmithingWork.State(Smithing.Operation.BLADE,target,9,0,0,0,0,true,0,0,4,5000,0));
        expect(IllegalArgumentException.class,()->new SmithingWork.State(Smithing.Operation.BLADE,target,8,3,0,0,0,true,0,0,1,5000,0));
        expect(IllegalArgumentException.class,()->new SmithingWork.State(Smithing.Operation.REPAIR,target,0,0,0,0,-1,true,0,0,0,5000,0));
    }

    private static void smithOrderComplete(Smithing.Settings s){
        for(var m:SmithingCatalog.METALS)for(var form:Smithing.Form.values()){
            if(!form.tool())continue;
            var order=new SmithingOrder.Order(m.id(),form);
            int mass=SmithingWork.DEFAULT_TARGETS.keySet().stream().filter(o->o.form().assembled()==form).findFirst().orElseThrow().input();
            var stock=sm(m.ingot(),mass,m.material(),8500,-1,null,null,0,0);
            var fuel=sm("rpg_core:forge_coke",64);var haft=sm("rpg_core:oak_tool_haft",1,"rpg_core:oak_timber",7500,7000,null,null,0,0);
            int awards=0;long now=0;
            for(int i=0;i<256;i++){
                var choice=SmithingOrder.next(s,order,stock,fuel,hammer(0),haft,38,now);
                if(choice.status()==SmithingOrder.Status.COMPLETE)break;
                equal(SmithingOrder.Status.READY,choice.status());
                var op=choice.operation();
                var plan=op.station()==Smithing.Station.FORGE?smPlan(s,op,38,now,stock,null,null,fuel,null).orElseThrow():
                        smPlan(s,op,38,now,stock,op==Smithing.Operation.ASSEMBLE?haft:null,null,null,hammer(0)).orElseThrow();
                if(plan.awardAction()!=null)awards++;
                stock=workInput(plan);now+=s.workRules().cadence();
            }
            equal(m.product(form),stock.item());equal(2,awards);
        }
    }
    private static void smithOrderBlocked(Smithing.Settings s){
        var order=new SmithingOrder.Order("iron",Smithing.Form.PICKAXE);
        var fuel=sm("rpg_core:forge_coke",8);var m=Smithing.metal("iron").orElseThrow();
        equal(SmithingOrder.Status.NEED_STOCK,SmithingOrder.next(s,order,sm(m.ingot(),2),fuel,hammer(0),null,1,0).status());
        equal(SmithingOrder.Status.NEED_FUEL,SmithingOrder.next(s,order,sm(m.ingot(),3),null,hammer(0),null,1,0).status());
        equal(SmithingOrder.Status.INCOMPATIBLE_STOCK,SmithingOrder.next(s,order,sm("minecraft:gold_ingot",3),fuel,hammer(0),null,1,0).status());
        equal(SmithingOrder.Status.NEED_HAFT,SmithingOrder.next(s,order,sm(m.product(Smithing.Form.PICKAXE_HEAD),1),fuel,hammer(0),null,1,0).status());
        var in=workInput(startWork(s,m,Smithing.Operation.PICKAXE_HEAD,1,3));
        var hit=step(s,in,Smithing.Operation.DRAW,1,0);
        equal(SmithingOrder.Status.WAIT_FOR_RECOVERY,SmithingOrder.next(s,order,workInput(hit),fuel,hammer(0),null,1,0).status());
        equal(SmithingOrder.Status.NEED_HAMMER,SmithingOrder.next(s,order,sm(m.product(Smithing.Form.PICKAXE_HEAD),1),fuel,null,sm("rpg_core:oak_tool_haft",1),1,0).status());
    }

    private static Smithing.Input advInput(Smithing.Plan p){
        return new Smithing.Input(p.item(),p.count(),p.grade(),p.traits(),p.work(),p.heat(),0,0,p.workpiece(),p.metallurgy().treatment(),p.metallurgy().cast());
    }
    private static Smithing.Input advComponent(SmithingCatalog.Metal m,Smithing.Form f,int n,SmithingMetallurgy.Treatment t,Smithing.Heat heat){
        return new Smithing.Input(m.product(f),n,new MaterialQuality.Value(m.material(),8500),new MaterialTraits(6000,3),8000,heat,0,0,null,t,null);
    }
    private static Smithing.Input mold(Smithing.Operation shape,int damage){
        return sm("rpg_core:"+shape.form().suffix()+"_mold",1,"rpg_core:none",-1,-1,null,null,damage,24);
    }
    private static Smithing.Plan pour(Smithing.Settings s,SmithingCatalog.Metal m,Smithing.Operation shape){
        return smPlan(s,Smithing.Operation.POUR,100,0,sm(m.ingot(),shape.input(),m.material(),9000,9000,new MaterialTraits(7000,5),null,0,0),
                mold(shape,0),null,sm("rpg_core:forge_coke",8),null).orElseThrow();
    }
    private static void advancedCasting(Smithing.Settings s){
        int n=0;
        for(var m:SmithingCatalog.METALS)for(var shape:SmithingWork.DEFAULT_TARGETS.keySet()){
            var p=pour(s,m,shape);equal(m.product(Smithing.Form.CAST_BLANK),p.item());equal(shape.input(),p.costs().first());
            equal(1,p.metallurgy().moldWear());equal(null,p.awardAction());equal(shape,p.metallurgy().cast().shape());
            equal(9000,p.grade().quality());equal(new MaterialTraits(7000,5),p.traits());equal(true,p.work()<=s.metallurgy().castingCeiling());
            var cooled=smPlan(s,Smithing.Operation.DEMOLD,100,100000,advInput(p),null,null,null,null).orElseThrow();
            equal(m.product(shape.form()),cooled.item());equal(shape.count(),cooled.count());equal("rpg_core:cast_metal",cooled.awardAction());
            equal(SmithingMetallurgy.Treatment.CAST,cooled.metallurgy().treatment());equal(null,cooled.metallurgy().cast());n++;
        }equal(245,n);
    }
    private static void advancedCastReject(Smithing.Settings s){
        var metal=Smithing.metal("tungsten").orElseThrow();var shape=Smithing.Operation.PICKAXE_HEAD;var a=sm(metal.ingot(),3);
        equal(Optional.empty(),smPlan(s,Smithing.Operation.POUR,1,0,a,mold(shape,0),null,sm("minecraft:charcoal",8),null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.POUR,1,0,a,mold(shape,24),null,sm("rpg_core:forge_coke",8),null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.POUR,1,0,sm(metal.ingot(),2),mold(shape,0),null,sm("rpg_core:forge_coke",8),null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.POUR,1,0,a,sm("minecraft:brick",1),null,sm("rpg_core:forge_coke",8),null));
        var p=pour(s,metal,shape);
        equal(Optional.empty(),smPlan(s,Smithing.Operation.DEMOLD,100,0,advInput(p),null,null,null,null));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.HEAT_ONE,100,1,advInput(p),null,null,sm("rpg_core:forge_coke",2),null));
    }
    private static void advancedCastCool(Smithing.Settings s){
        var metal=Smithing.metal("bronze").orElseThrow();var p=pour(s,metal,Smithing.Operation.FITTING);
        var cooled=smPlan(s,Smithing.Operation.COOL_CAST,100,0,advInput(p),sm("minecraft:water_bucket",1),null,null,null).orElseThrow();
        equal("minecraft:bucket",cooled.metallurgy().remainder());equal(1,cooled.costs().second());equal(true,cooled.inPlace());equal(null,cooled.awardAction());
        equal(Math.max(0,p.work()-s.metallurgy().forcedCoolPenalty()),cooled.work());equal(p.grade(),cooled.grade());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.COOL_CAST,100,0,advInput(cooled),sm("minecraft:water_bucket",1),null,null,null));
        var finalPart=smPlan(s,Smithing.Operation.DEMOLD,100,0,advInput(cooled),null,null,null,null).orElseThrow();
        equal(2,finalPart.count());equal("rpg_core:cast_metal",finalPart.awardAction());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.DEMOLD,100,0,advInput(finalPart),null,null,null,null));
    }
    private static void advancedTreat(Smithing.Settings s){
        int count=0;
        for(var m:SmithingCatalog.METALS){
            var a=advComponent(m,Smithing.Form.PICKAXE_HEAD,1,SmithingMetallurgy.Treatment.FORGED,null);
            var hot=smPlan(s,Smithing.Operation.HEAT_ONE,100,0,a,null,null,sm("rpg_core:forge_coke",1),null).orElseThrow();
            equal(null,hot.awardAction());
            for(var q:List.of(Smithing.Operation.QUENCH_OIL,Smithing.Operation.QUENCH_WATER)){
                var liquid=sm(q==Smithing.Operation.QUENCH_WATER?"minecraft:water_bucket":SmithingMetallurgy.OIL,1);
                var result=smPlan(s,q,100,0,advInput(hot),liquid,null,null,null);
                equal(SmithingMetallurgy.hardenable(m),result.isPresent());if(result.isEmpty())continue;count++;
                var quench=result.get();equal("rpg_core:treat_metal",quench.awardAction());
                equal(q==Smithing.Operation.QUENCH_WATER?"minecraft:bucket":"minecraft:glass_bottle",quench.metallurgy().remainder());
                equal(true,quench.metallurgy().treatment().quenched());equal(a.grade(),quench.grade());
                equal(Optional.empty(),smPlan(s,q,100,0,advInput(quench),liquid,null,null,null));
                var warm=smPlan(s,Smithing.Operation.WARM,100,0,advInput(quench),null,null,sm("minecraft:coal",1),null).orElseThrow();
                var temper=smPlan(s,Smithing.Operation.TEMPER,100,0,advInput(warm),null,null,null,null).orElseThrow();
                equal(SmithingMetallurgy.Treatment.TEMPERED,temper.metallurgy().treatment());equal(a.grade(),temper.grade());equal(a.traits(),temper.traits());
                equal(Optional.empty(),smPlan(s,Smithing.Operation.WARM,100,0,advInput(temper),null,null,sm("minecraft:coal",1),null));
                equal(Optional.empty(),smPlan(s,Smithing.Operation.HEAT_ONE,100,0,advInput(temper),null,null,sm("minecraft:coal",1),null));
            }
        }equal(32,count);
    }
    private static void advancedToolStats(Smithing.Settings s){
        var m=Smithing.metal("steel").orElseThrow();var f=Smithing.Form.PICKAXE_HEAD;var h=sm("rpg_core:oak_tool_haft",1);
        var normal=smPlan(s,Smithing.Operation.ASSEMBLE,100,0,advComponent(m,f,1,SmithingMetallurgy.Treatment.FORGED,null),h,null,null,hammer(0)).orElseThrow();
        var quenched=smPlan(s,Smithing.Operation.ASSEMBLE,100,0,advComponent(m,f,1,SmithingMetallurgy.Treatment.WATER_QUENCHED,null),h,null,null,hammer(0)).orElseThrow();
        var tempered=smPlan(s,Smithing.Operation.ASSEMBLE,100,0,advComponent(m,f,1,SmithingMetallurgy.Treatment.TEMPERED,null),h,null,null,hammer(0)).orElseThrow();
        equal(true,quenched.stats().speed()>normal.stats().speed());equal(true,quenched.stats().durability()<normal.stats().durability());
        equal(true,tempered.stats().durability()>normal.stats().durability());equal(normal.grade(),tempered.grade());equal(normal.traits(),tempered.traits());
        var heated=advComponent(m,f,1,SmithingMetallurgy.Treatment.FORGED,new Smithing.Heat(Smithing.workHeat(m)+100,0));
        var annealed=smPlan(s,Smithing.Operation.ANNEAL,100,0,heated,null,null,null,null).orElseThrow();
        equal(SmithingMetallurgy.Treatment.ANNEALED,annealed.metallurgy().treatment());
        equal(Optional.empty(),smPlan(s,Smithing.Operation.ANNEAL,100,0,advInput(annealed),null,null,null,null));
    }
    private static void advancedArmor(Smithing.Settings s){
        Set<Integer> armor=new HashSet<>(),life=new HashSet<>();int total=0;
        for(var m:SmithingCatalog.METALS)for(var e:SmithingMetallurgy.ARMOR.entrySet()){
            var r=e.getValue();var a=advComponent(m,Smithing.Form.PLATE,r.plates(),SmithingMetallurgy.Treatment.FORGED,null);
            var b=advComponent(m,Smithing.Form.FITTING,r.fittings(),SmithingMetallurgy.Treatment.FORGED,null);
            var lining=sm(r.wooden()?"rpg_core:oak_sawn_board":"minecraft:leather",r.padding());
            var p=smPlan(s,e.getKey(),100,0,a,b,lining,null,hammer(0)).orElseThrow();total++;
            equal(m.product(r.product()),p.item());equal(r.plates(),p.costs().first());equal(r.fittings(),p.costs().second());equal(r.padding(),p.costs().third());
            equal("rpg_core:assemble_armor",p.awardAction());equal(8500,p.grade().quality());
            var stats=p.metallurgy().protection();equal(true,stats.durability()>0);equal(true,stats.weight()>0);
            equal(true,stats.speedPenalty()>0);equal(!r.wooden(),stats.armor()>0);
            if(r.wooden())equal("oak",p.handle().species());
            armor.add(stats.armor());life.add(stats.durability());
        }
        equal(175,total);equal(true,armor.size()>20);equal(true,life.size()>20);
        var lead=Smithing.metal("lead").orElseThrow();var titanium=Smithing.metal("titanium").orElseThrow();
        var heavy=SmithingMetallurgy.protection(lead,Smithing.Form.CHESTPLATE,8500,8500,SmithingMetallurgy.Treatment.FORGED,null,10000);
        var light=SmithingMetallurgy.protection(titanium,Smithing.Form.CHESTPLATE,8500,8500,SmithingMetallurgy.Treatment.FORGED,null,10000);
        equal(true,heavy.speedPenalty()>light.speedPenalty());
    }
    private static void advancedArmorReject(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();var a=advComponent(m,Smithing.Form.PLATE,4,SmithingMetallurgy.Treatment.FORGED,null);
        var b=advComponent(m,Smithing.Form.FITTING,2,SmithingMetallurgy.Treatment.FORGED,null);var leather=sm("minecraft:leather",2);
        equal(Optional.empty(),smPlan(s,Smithing.Operation.CHESTPLATE,100,0,a,sm("rpg_core:forged_gold_fitting",2),leather,null,hammer(0)));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.CHESTPLATE,100,0,a,b,sm("minecraft:leather",1),null,hammer(0)));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.CHESTPLATE,100,0,a,b,leather,null,hammer(100)));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.CHESTPLATE,100,0,advComponent(m,Smithing.Form.PLATE,4,SmithingMetallurgy.Treatment.FORGED,new Smithing.Heat(1500,0)),b,leather,null,hammer(0)));
        equal(Optional.empty(),smPlan(s,Smithing.Operation.SHIELD,100,0,a,b,leather,null,hammer(0)));
    }
    private static void advancedRepair(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();
        for(var f:List.of(Smithing.Form.HELMET,Smithing.Form.CHESTPLATE,Smithing.Form.LEGGINGS,Smithing.Form.BOOTS,Smithing.Form.SHIELD)){
            var a=new Smithing.Input(m.product(f),1,new MaterialQuality.Value(m.material(),9000),null,9000,null,250,500,null,SmithingMetallurgy.Treatment.TEMPERED,null);
            var p=smPlan(s,Smithing.Operation.REPAIR,100,0,a,sm(m.ingot(),1),null,null,hammer(0)).orElseThrow();
            equal(a.item(),p.item());equal(125,p.repairDamage());equal(a.grade(),p.grade());equal(9000,p.work());
        }
    }
    private static void advancedOrders(Smithing.Settings s){
        var m=Smithing.metal("iron").orElseThrow();var shape=Smithing.Operation.BLADE;var ingots=sm(m.ingot(),2);var fuel=sm("rpg_core:forge_coke",8);
        equal(SmithingMetallurgy.Status.NEED_MOLD,SmithingMetallurgy.castingOrder(s,shape,ingots,null,fuel,null,50,0).status());
        equal(Smithing.Operation.POUR,SmithingMetallurgy.castingOrder(s,shape,ingots,mold(shape,0),fuel,null,50,0).operation());
        var cast=pour(s,m,shape);equal(SmithingMetallurgy.Status.WAIT_FOR_COOLING,SmithingMetallurgy.castingOrder(s,shape,advInput(cast),null,null,null,50,0).status());
        equal(Smithing.Operation.COOL_CAST,SmithingMetallurgy.castingOrder(s,shape,advInput(cast),null,null,sm("minecraft:water_bucket",1),50,0).operation());
        var cool=smPlan(s,Smithing.Operation.COOL_CAST,50,0,advInput(cast),sm("minecraft:water_bucket",1),null,null,null).orElseThrow();
        equal(Smithing.Operation.DEMOLD,SmithingMetallurgy.castingOrder(s,shape,advInput(cool),null,null,null,50,0).operation());
        var a=advComponent(m,Smithing.Form.BLADE,1,SmithingMetallurgy.Treatment.FORGED,null);
        equal(Smithing.Operation.HEAT_ONE,SmithingMetallurgy.treatmentOrder(s,SmithingMetallurgy.Treatment.TEMPERED,a,fuel,null,50,0).operation());
        var hot=smPlan(s,Smithing.Operation.HEAT_ONE,50,0,a,null,null,fuel,null).orElseThrow();
        equal(SmithingMetallurgy.Status.NEED_MEDIUM,SmithingMetallurgy.treatmentOrder(s,SmithingMetallurgy.Treatment.TEMPERED,advInput(hot),fuel,null,50,0).status());
        equal(Smithing.Operation.QUENCH_OIL,SmithingMetallurgy.treatmentOrder(s,SmithingMetallurgy.Treatment.TEMPERED,advInput(hot),fuel,sm(SmithingMetallurgy.OIL,1),50,0).operation());
        var plate=advComponent(m,Smithing.Form.PLATE,4,SmithingMetallurgy.Treatment.FORGED,null);var fitting=advComponent(m,Smithing.Form.FITTING,2,SmithingMetallurgy.Treatment.FORGED,null);
        equal(SmithingMetallurgy.Status.NEED_LINING,SmithingMetallurgy.protectionOrder(s,Smithing.Operation.CHESTPLATE,plate,fitting,null,hammer(0),50,0).status());
        equal(Smithing.Operation.CHESTPLATE,SmithingMetallurgy.protectionOrder(s,Smithing.Operation.CHESTPLATE,plate,fitting,sm("minecraft:leather",2),hammer(0),50,0).operation());
    }
    private static void advancedMigration(String cfg)throws Exception{
        String legacy=cfg.lines().filter(l->!l.startsWith("casting_ceiling")&&!l.startsWith("cast_release")&&!l.startsWith("forced_cool_penalty")&&!l.startsWith("armor_weight_scale")
                &&!SmithingMetallurgy.OPERATIONS.keySet().stream().anyMatch(op->l.startsWith("operation "+op.name()+" "))).reduce("",(a,b)->a+b+"\n");
        equal(SmithingMetallurgy.defaults(),Smithing.Settings.parse(new StringReader(legacy)).metallurgy());
        expect(IOException.class,()->Smithing.Settings.parse(new StringReader(cfg.replace("cast_release 500","cast_release 999"))));
        Path dir=Files.createTempDirectory("metallurgy-upgrade"),f=dir.resolve("progression.rules");
        try{
            String old="version 1\ntrack skill rpg_core:smithing 20 4000 600 28\naction rpg_core:cast_metal rpg_core:smithing=3\n";
            Files.writeString(f,old);equal(true,RulesFileUpgrade.enableMetallurgy(f,currentDefaults));
            equal(old,Files.readString(dir.resolve("progression.rules.pre-metallurgy.bak")));
            var rules=Rules.parse(Files.newBufferedReader(f));equal(3L,rules.awardsFor("rpg_core:cast_metal").get(Smithing.TRACK));
            for(String action:SmithingMetallurgy.ACTIONS)equal(true,rules.hasAction(action));
            equal(false,RulesFileUpgrade.enableMetallurgy(f,currentDefaults));
            Files.writeString(f,"version 1\ntrack skill rpg_core:mining 20 4000 600 28\n");
            equal(false,RulesFileUpgrade.enableMetallurgy(f,currentDefaults));
        }finally{try(var stream=Files.walk(dir)){for(var file:stream.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(file);}}
    }
    private static void advancedAssets(Path resources)throws Exception{
        Path art=resources.resolve("assets/rpg_core");
        for(var m:SmithingCatalog.METALS){
            for(int layer=1;layer<=2;layer++)equal(true,Files.size(art.resolve("textures/models/armor/forged_"+m.id()+"_layer_"+layer+".png"))>60);
            equal(true,Files.size(art.resolve("models/item/forged_"+m.id()+"_shield_blocking.json"))>60);
        }
        for(String id:SmithingMetallurgy.MOLDS.keySet())equal(true,Files.size(resources.resolve("data/rpg_core/recipe/"+id.substring(9)+".json"))>60);
        for(String id:List.of("casting_table","quenching_trough","armorer_bench"))equal(true,Files.size(art.resolve("blockstates/"+id+".json"))>30);
    }

    private static void combatDefinitions(){
        equal(6,Combat.Discipline.values().length);
        for(var d:Combat.Discipline.values()){
            equal(Track.Kind.SKILL,rules.track(d.track()).kind());
            equal(d,Combat.Discipline.forTrack(d.track()).orElseThrow());
            for(String action:d.actions()){
                equal(true,Combat.actionEnabled(rules,d,action));
                equal(true,rules.awardsFor(action).get(d.track())>0);
                equal(true,rules.awardsFor(action).entrySet().stream().anyMatch(e->rules.track(e.getKey()).kind()==Track.Kind.ATTRIBUTE));
            }
        }
        equal(false,Combat.actionEnabled(rules,Combat.Discipline.ARCHERY,Combat.Discipline.BLADES.action()));
        equal(false,Combat.Discipline.forTrack(MINING).isPresent());
    }
    private static void combatClassification(){
        for(var held:Combat.Discipline.values()){
            equal(Combat.Discipline.ARCHERY,Combat.discipline(Combat.DamageKind.ARROW,held));
            equal(Combat.Discipline.POLEARMS,Combat.discipline(Combat.DamageKind.THROWN_POLEARM,held));
            equal(null,Combat.discipline(Combat.DamageKind.OTHER,held));
            equal(held==Combat.Discipline.ARCHERY||held==Combat.Discipline.DEFENSE?null:held,
                    Combat.discipline(Combat.DamageKind.MELEE,held));
        }
        equal(null,Combat.discipline(Combat.DamageKind.MELEE,null));
        equal(Combat.Discipline.ARCHERY,Combat.discipline(Combat.DamageKind.ARROW,null));
    }
    private static void combatCurves(Combat.Settings s)throws Exception{
        for(var d:Combat.Discipline.values()){
            if(d==Combat.Discipline.DEFENSE)continue;
            var t=rules.track(d.track());int previous=0;
            for(int level=1;level<=t.maxLevel();level++){
                var e=Combat.effect(s,t.progress(t.xpForLevel(level)),d,false,false);
                equal(level,e.level());equal(true,e.damage()>=previous);equal(true,e.damage()>=8500&&e.damage()<=11500);
                equal(0,e.armorReduction());equal(0,e.shieldWearReduction());previous=e.damage();
            }
            equal(8500,Combat.effect(s,t.progress(0),d,false,false).damage());
            equal(11500,Combat.effect(s,t.progress(t.capXp()),d,false,false).damage());
        }
        var shortTrack=new Track(Combat.Discipline.BLADES.track(),Track.Kind.SKILL,12,4000,600,28);
        equal(11500,Combat.effect(s,shortTrack.progress(shortTrack.capXp()),Combat.Discipline.BLADES,false,false).damage());
        equal(8.5f,Combat.effect(s,shortTrack.progress(0),Combat.Discipline.BLADES,false,false).attack(10));
        equal(11.5f,Combat.effect(s,shortTrack.progress(shortTrack.capXp()),Combat.Discipline.BLADES,false,false).attack(10));
    }
    private static void combatDefense(Combat.Settings s){
        var d=Combat.Discipline.DEFENSE;var t=rules.track(d.track());int armor=0,shield=0;
        for(int level=1;level<=t.maxLevel();level++){
            var effect=Combat.effect(s,t.progress(t.xpForLevel(level)),d,true,true);
            equal(10000,effect.damage());equal(true,effect.armorReduction()>=armor);equal(true,effect.shieldWearReduction()>=shield);
            equal(true,effect.defend(10)>0&&effect.defend(10)<=10);equal(true,effect.shieldWear(10)>=1&&effect.shieldWear(10)<=10);
            equal(1f,effect.shieldWear(1));equal(0f,effect.shieldWear(0));equal(3f,effect.shieldWear(3));armor=effect.armorReduction();shield=effect.shieldWearReduction();
        }
        var max=Combat.effect(s,t.progress(t.capXp()),d,true,true);
        equal(1500,max.armorReduction());equal(2500,max.shieldWearReduction());equal(8.5f,max.defend(10));equal(7.5f,max.shieldWear(10));
        equal(0,Combat.shieldDamageAttempts(2.99f));equal(4,Combat.shieldDamageAttempts(max.shieldWear(3.5f)));
        equal(8,Combat.shieldDamageAttempts(max.shieldWear(10)));equal(0,Combat.shieldDamageAttempts(Float.NaN));
        equal(0,Combat.effect(s,t.progress(t.capXp()),d,false,true).armorReduction());
        equal(0,Combat.effect(s,t.progress(t.capXp()),d,true,false).shieldWearReduction());
    }
    private static void combatParity(Combat.Settings s){
        var store=new ProgressionStore();UUID player=UUID.randomUUID(),npc=UUID.randomUUID(),other=UUID.randomUUID();
        equal(Combat.profile(s,rules,store,player),Combat.profile(s,rules,store,npc));
        equal(6,Combat.profile(s,rules,store,player).effects().size());equal(false,store.isDirty());equal(Map.of(),store.snapshot(player));
        for(var d:Combat.Discipline.values())for(var action:d.actions())for(int i=0;i<20;i++){
            int scale=Combat.rewardScale(s,Combat.Opponent.HOSTILE,3+i%5);
            equal(store.awardScaled(player,rules,action,scale),store.awardScaled(npc,rules,action,scale));
        }
        equal(store.snapshot(player),store.snapshot(npc));equal(Combat.profile(s,rules,store,player),Combat.profile(s,rules,store,npc));
        equal(Map.of(),store.snapshot(other));
        equal(true,Combat.effect(s,rules,store,npc,Combat.Discipline.BLADES).level()>1);
        equal(1,Combat.effect(s,rules,store,other,Combat.Discipline.BLADES).level());
    }
    private static void scaledAwards()throws Exception{
        var store=new ProgressionStore();UUID actor=UUID.randomUUID();String action=Combat.Discipline.BLADES.action();
        equal(Map.of("rpg_core:blades",3L,"rpg_core:dexterity",1L),store.awardScaled(actor,rules,action,5000));
        equal(3L,store.totalXp(actor,"rpg_core:blades"));
        var prior=store.snapshot(actor);store.markSaved();
        equal(Map.of("rpg_core:blades",0L,"rpg_core:dexterity",0L),store.awardScaled(actor,rules,action,0));
        equal(prior,store.snapshot(actor));equal(false,store.isDirty());
        expect(IllegalArgumentException.class,()->store.awardScaled(actor,rules,action,-1));
        expect(IllegalArgumentException.class,()->store.awardScaled(actor,rules,action,10001));
        expect(IllegalArgumentException.class,()->store.awardScaled(actor,rules,"rpg_core:missing",5000));
        expect(IllegalArgumentException.class,()->store.awardTogetherScaled(actor,rules,List.of(action,"rpg_core:missing"),5000));
        equal(prior,store.snapshot(actor));equal(false,store.isDirty());
        var one=new ProgressionStore();var two=new ProgressionStore();
        equal(one.award(actor,rules,action),two.awardScaled(actor,rules,action,10000));
        equal(one.snapshot(actor),two.snapshot(actor));
        var huge=parse("version 1\ntrack skill rpg_core:blades 2 100 0 0\naction rpg_core:blade_hit rpg_core:blades=1000000\n");
        store.awardScaled(actor,huge,action,10000);
        equal(0L,store.awardScaled(actor,huge,action,10000).get("rpg_core:blades"));
    }
    private static void combatDamage(Combat.Settings s){
        var hostile=Combat.Opponent.HOSTILE;
        equal(0,Combat.attackRewardScale(s,hostile,0,0,20));
        equal(0,Combat.attackRewardScale(s,hostile,.49f,0,20));
        equal(833,Combat.attackRewardScale(s,hostile,.5f,0,20));
        equal(5000,Combat.attackRewardScale(s,hostile,3,0,20));
        equal(5000,Combat.attackRewardScale(s,hostile,0,3,20));
        equal(5000,Combat.attackRewardScale(s,hostile,2,1,20));
        equal(10000,Combat.attackRewardScale(s,hostile,100,0,20));
        equal(1667,Combat.attackRewardScale(s,hostile,100,0,1));
        equal(0,Combat.attackRewardScale(s,hostile,Float.NaN,0,20));
        equal(0,Combat.attackRewardScale(s,hostile,Float.POSITIVE_INFINITY,0,20));
        equal(0,Combat.attackRewardScale(s,hostile,-1,3,20));
        equal(0,Combat.attackRewardScale(s,hostile,3,-1,20));
    }
    private static void combatProtection(Combat.Settings s){
        var hostile=Combat.Opponent.HOSTILE;
        equal(0,Combat.armorRewardScale(s,hostile,0,0));
        equal(0,Combat.armorRewardScale(s,hostile,3,1));
        equal(0,Combat.armorRewardScale(s,hostile,3,Float.NaN));
        equal(5000,Combat.armorRewardScale(s,hostile,3,0));
        equal(10000,Combat.armorRewardScale(s,hostile,20,0));
        equal(0,Combat.armorRewardScale(s,Combat.Opponent.PASSIVE,3,0));
    }
    private static void combatOpponent(Combat.Settings s){
        for(var o:Combat.Opponent.values()){
            boolean trains=o==Combat.Opponent.HOSTILE||o==Combat.Opponent.ENGAGED;
            equal(trains,Combat.trainingOpponent(s,o));equal(trains?10000:0,Combat.rewardScale(s,o,6));
        }
        var pvp=new Combat.Settings(true,true,8500,11500,1500,2500,50,600);
        equal(10000,Combat.rewardScale(pvp,Combat.Opponent.PLAYER,6));
        equal(0,Combat.rewardScale(pvp,Combat.Opponent.INVALID,6));
        var disabled=new Combat.Settings(false,true,8500,11500,1500,2500,50,600);
        equal(0,Combat.rewardScale(disabled,Combat.Opponent.HOSTILE,6));
    }
    private static void combatBlocks(Combat.Settings s){
        var batch=new Combat.BlockBatch<String>(3);UUID player=UUID.randomUUID(),npc=UUID.randomUUID();
        String a=new String("hit"),b=new String("hit"),cancelled=new String("cancelled");
        equal(true,batch.record(a,player,Combat.Opponent.HOSTILE));
        equal(false,batch.record(a,npc,Combat.Opponent.HOSTILE));
        equal(true,batch.record(b,npc,Combat.Opponent.HOSTILE));
        equal(true,batch.record(cancelled,player,Combat.Opponent.HOSTILE));
        equal(false,batch.record("overflow",player,Combat.Opponent.HOSTILE));equal(3,batch.size());
        var result=batch.finish(s,k->k==cancelled?0:3);
        equal(List.of(new Combat.ShieldAward(player,5000),new Combat.ShieldAward(npc,5000)),result);
        equal(0,batch.size());equal(List.of(),batch.finish(s,k->6));
        equal(true,batch.record(a,player,Combat.Opponent.PASSIVE));
        equal(List.of(),batch.finish(s,k->6));
    }
    private static void combatConfig(String defaults,Combat.Settings s)throws Exception{
        equal(Combat.Settings.defaults(),s);
        for(String changed:List.of(defaults.replace("version 1","version 2"),defaults+"unknown 1\n",
                defaults+"enabled true\n",defaults.replace("enabled true","enabled yes"),
                defaults.replace("novice_damage 8500","novice_damage 0"),defaults.replace("master_damage 11500","master_damage 16000"),
                defaults.replace("armor_master 1500","armor_master 5000"),defaults.replace("shield_master 2500","shield_master -1"),
                defaults.replace("minimum_damage 50","minimum_damage 700"),defaults.replace("full_damage 600","full_damage 10"),
                defaults.replace("train_pvp false",""))){
            expect(IOException.class,()->Combat.Settings.parse(new StringReader(changed)));
        }
        var custom=Combat.Settings.parse(new StringReader(defaults.replace("novice_damage 8500","novice_damage 10000").replace("train_pvp false","train_pvp true")));
        equal(10000,custom.noviceDamage());equal(true,custom.trainPvp());
    }
    private static void combatDisabled(Combat.Settings s)throws Exception{
        var store=new ProgressionStore();UUID actor=UUID.randomUUID();
        var noBlade=parse(String.join("\n",currentDefaults.lines().filter(l->!l.startsWith("action rpg_core:blade_hit ")).toList()));
        equal(Combat.Effect.NEUTRAL,Combat.effect(s,noBlade,store,actor,Combat.Discipline.BLADES));
        var shieldOnly=parse(String.join("\n",currentDefaults.lines().filter(l->!l.startsWith("action rpg_core:armor_defend ")).toList()));
        for(int i=0;i<30;i++)store.award(actor,shieldOnly,Combat.BLOCK_ACTION);
        var defense=Combat.effect(s,shieldOnly,store,actor,Combat.Discipline.DEFENSE);
        equal(0,defense.armorReduction());equal(true,defense.shieldWearReduction()>0);
        var disabled=new Combat.Settings(false,false,8500,11500,1500,2500,50,600);
        equal(Combat.Profile.EMPTY,Combat.profile(disabled,rules,store,actor));
        expect(IllegalArgumentException.class,()->new Combat.Profile(Map.of(Combat.Discipline.BLADES,new Combat.Effect(1,100,10000,100,0))));
        expect(IllegalArgumentException.class,()->new Combat.Profile(Map.of(Combat.Discipline.DEFENSE,Combat.Effect.NEUTRAL)));
        expect(IllegalArgumentException.class,()->new Combat.Effect(0,0,9000,0,0));
    }
    private static void combatMigration()throws Exception{
        String marker="# Phase 2.10 combat;";
        String legacy=currentDefaults.substring(0,currentDefaults.indexOf(marker)).replace("rpg_core:blades=6","rpg_core:blades=9");
        legacy+="\ntrack skill rpg_core:heavy_weapons 50 4000 600 28\naction rpg_core:heavy_weapon_hit rpg_core:heavy_weapons=11\n";
        Path dir=Files.createTempDirectory("combat-upgrade"),config=dir.resolve("progression.rules");
        try{
            Files.writeString(config,legacy);var old=parse(legacy);var store=new ProgressionStore();UUID actor=UUID.randomUUID();
            store.award(actor,old,Combat.Discipline.BLADES.action());store.award(actor,old,Combat.Discipline.HEAVY_WEAPONS.action());
            equal(true,RulesFileUpgrade.enableCombat(config,currentDefaults));
            equal(legacy,Files.readString(dir.resolve("progression.rules.pre-combat.bak")));
            var upgraded=parse(Files.readString(config));
            equal(9L,upgraded.awardsFor(Combat.Discipline.BLADES.action()).get(Combat.Discipline.BLADES.track()));
            equal(50,upgraded.track(Combat.Discipline.HEAVY_WEAPONS.track()).maxLevel());
            equal(11L,upgraded.awardsFor(Combat.Discipline.HEAVY_WEAPONS.action()).get(Combat.Discipline.HEAVY_WEAPONS.track()));
            equal(9L,store.totalXp(actor,Combat.Discipline.BLADES.track()));equal(11L,store.totalXp(actor,Combat.Discipline.HEAVY_WEAPONS.track()));
            for(var d:Combat.Discipline.values())for(String action:d.actions())equal(true,Combat.actionEnabled(upgraded,d,action));
            String removed=String.join("\n",Files.readString(config).lines().filter(l->!l.startsWith("action rpg_core:archery_hit ")).toList());
            Files.writeString(config,removed);equal(false,RulesFileUpgrade.enableCombat(config,currentDefaults));equal(removed,Files.readString(config));
            String noBlade=String.join("\n",legacy.lines().filter(l->!l.startsWith("action rpg_core:blade_hit ")).toList());
            Files.writeString(config,noBlade);equal(true,RulesFileUpgrade.enableCombat(config,currentDefaults));equal(false,parse(Files.readString(config)).hasAction("rpg_core:blade_hit"));
            Files.writeString(config,"version 1\ntrack skill rpg_core:mining 20 4000 600 28\n");
            equal(false,RulesFileUpgrade.enableCombat(config,currentDefaults));
        }finally{Files.deleteIfExists(config);Files.deleteIfExists(dir.resolve("progression.rules.pre-combat.bak"));Files.deleteIfExists(dir);}
    }
    private static void combatTags(Path resources)throws Exception{
        Path root=resources.resolve("data/rpg_core/tags");
        for(String item:List.of("combat_blades","combat_heavy_weapons","combat_polearms","combat_archery","combat_shields"))
            equal(true,Files.size(root.resolve("item/"+item+".json"))>40);
        equal(true,Files.readString(root.resolve("item/combat_blades.json")).contains("#minecraft:swords"));
        equal(true,Files.readString(root.resolve("item/combat_heavy_weapons.json")).contains("#minecraft:axes"));
        equal(true,Files.readString(root.resolve("item/combat_archery.json")).contains("#rpg_core:woodworking_bows"));
        equal(true,Files.readString(root.resolve("item/combat_shields.json")).contains("#rpg_core:smithing_shields"));
        for(var m:SmithingCatalog.METALS){
            equal(true,Files.readString(resources.resolve("data/minecraft/tags/item/swords.json")).contains(m.product(Smithing.Form.SWORD)));
            equal(true,Files.readString(resources.resolve("data/minecraft/tags/item/axes.json")).contains(m.product(Smithing.Form.AXE)));
            equal(true,Files.readString(root.resolve("item/smithing_shields.json")).contains(m.product(Smithing.Form.SHIELD)));
        }
        for(String id:List.of("combat_melee","combat_arrow","combat_thrown_polearm"))equal(true,Files.size(root.resolve("damage_type/"+id+".json"))>40);
        equal(true,Files.readString(root.resolve("entity_type/combat_actors.json")).contains("minecraft:villager"));
    }
    private static void combatSave(Combat.Settings s)throws Exception{
        var store=new ProgressionStore();UUID player=UUID.randomUUID(),npc=UUID.randomUUID();
        for(int i=0;i<25;i++){
            store.awardScaled(player,rules,Combat.Discipline.ARCHERY.action(),10000);
            store.awardScaled(npc,rules,Combat.BLOCK_ACTION,5000);
        }
        var bytes=new ByteArrayOutputStream();store.write(bytes);var loaded=ProgressionStore.read(new ByteArrayInputStream(bytes.toByteArray()));
        equal(store.snapshot(player),loaded.snapshot(player));equal(store.snapshot(npc),loaded.snapshot(npc));
        equal(Combat.profile(s,rules,store,npc),Combat.profile(s,rules,loaded,npc));
        equal(0L,loaded.totalXp(player,Combat.Discipline.DEFENSE.track()));
        equal(0L,loaded.totalXp(npc,Combat.Discipline.ARCHERY.track()));
        equal(true,Combat.effect(s,rules,loaded,player,Combat.Discipline.ARCHERY).damage()>s.noviceDamage());
    }


    private static FarmCatalog.Crop fc(String id){return FarmCatalog.crop(id).orElseThrow();}
    private static void farmCatalog(){
        equal(40,FarmCatalog.ALL.size());equal(26,FarmCustomCatalog.CROPS.size());
        var ids=new HashSet<String>();
        for(var c:FarmCatalog.ALL){
            equal(true,ids.add(c.id()));equal(c,FarmCatalog.block(c.block()).orElseThrow());
            equal(c,FarmCatalog.seed(c.seed()).orElseThrow());equal(c,FarmCatalog.ingredient(c.produce()).orElseThrow());
            if(c.custom()){equal(FarmCatalog.Mode.AGE,c.mode());equal(7,c.matureAge());equal(true,c.roles().size()>0);}
        }
        equal(true,FarmCatalog.role("cooking").size()>=25);equal(true,FarmCatalog.role("potion").size()>=8);
        equal(fc("minecraft:glow_berries"),FarmCatalog.block("minecraft:cave_vines_plant").orElseThrow());
        equal(fc("minecraft:kelp"),FarmCatalog.block("minecraft:kelp_plant").orElseThrow());
        equal(Optional.empty(),FarmCatalog.block("rpg_core:moonleaf_wild"));
    }
    private static void farmMaturity(){
        for(var c:FarmCatalog.ALL){
            if(c.mode()==FarmCatalog.Mode.AGE||c.mode()==FarmCatalog.Mode.BERRY){
                equal(false,c.ripe(c.matureAge()-1,false));equal(true,c.ripe(c.matureAge(),false));
            }else if(c.mode()==FarmCatalog.Mode.GLOW){equal(false,c.ripe(0,false));equal(true,c.ripe(0,true));}
            else{equal(true,c.ripe(0,false));equal(false,c.plantingTracked());}
        }
    }
    private static void farmSettings(Farming.Settings s,Path rulesPath)throws Exception{
        equal(Farming.Settings.defaults(),s);String raw=Files.readString(rulesPath.resolveSibling("rpg_farming.rules"));
        for(String bad:List.of(raw.replace("enabled true","enabled yes"), raw.replace("initial_fertility 6500","initial_fertility -1"),
                raw.replace("minimum_growth 5000","minimum_growth 0"),raw.replace("maximum_bonus 15000","maximum_bonus 30001"),
                raw.replace("version 1","version 2"),raw+"extra 0\n",raw+"enabled true\n"))
            expect(IOException.class,()->Farming.Settings.parse(new StringReader(bad)));
    }
    private static void farmSoil(Farming.Settings s){
        var wheat=fc("minecraft:wheat");var beans=fc("rpg_core:bean");var p=Farming.Plot.initial(s);
        var first=Farming.harvest(s,p,wheat,10000,5000,true);equal(true,first.next().fertility()<p.fertility());
        var repeat=Farming.harvest(s,first.next(),wheat,10000,5000,true);
        equal(wheat.soilCost()+s.repeatedCost(),first.next().fertility()-repeat.next().fertility());
        var rotated=Farming.harvest(s,repeat.next(),beans,10000,5000,true);
        equal(true,rotated.next().fertility()>repeat.next().fertility());
        var repeatedBean=Farming.harvest(s,rotated.next(),beans,10000,5000,true);
        equal(true,repeatedBean.next().fertility()<rotated.next().fertility());
        equal(10000,Farming.compost(s,Farming.compost(s,p)).fertility());
        equal(p.fertility(),Farming.harvest(s,p,fc("minecraft:nether_wart"),10000,5000,false).next().fertility());
    }
    private static void farmQuality(Farming.Settings s){
        var c=fc("rpg_core:barley");var poor=new Farming.Plot(0,FarmCatalog.Family.NONE,new Farming.Seed(c.id(),1000,0));
        var rich=new Farming.Plot(10000,FarmCatalog.Family.ROOT,new Farming.Seed(c.id(),10000,5));
        var low=Farming.harvest(s,poor,c,0,0,true);var high=Farming.harvest(s,rich,c,10000,10000,true);
        equal(true,high.batch().quality()>low.batch().quality());equal(0,low.bonusMass());
        equal(true,high.bonusMass()<=s.maximumBonus());equal(0,high.batch().quality()%500);
        equal(true,Farming.harvest(s,poor,c,10000,0,true).batch().quality()>low.batch().quality());
        equal(true,Farming.harvest(s,poor,c,0,10000,true).batch().quality()>low.batch().quality());
    }
    private static void farmGenes(Farming.Settings s){
        var c=fc("rpg_core:rye");var p=new Farming.Plot(10000,FarmCatalog.Family.NONE,new Farming.Seed(c.id(),2000,19));
        var batch=Farming.harvest(s,p,c,10000,10000,true).batch();
        equal(20,batch.generation());equal(true,batch.vigor()>2000);equal(0,batch.vigor()%500);
        var next=Farming.harvest(s,Farming.plant(p,batch.seed()),c,10000,10000,true);equal(20,next.batch().generation());
        equal(Farming.Seed.stock(fc("rpg_core:oats")),p.seed(fc("rpg_core:oats")));
        expectNoValidSeed(c);
    }
    private static void expectNoValidSeed(FarmCatalog.Crop c){
        try{new Farming.Seed(c.id(),10001,0);throw new AssertionError("Invalid vigor accepted");}catch(IllegalArgumentException expected){}
        try{new Farming.Seed("rpg_core:unknown",1000,0);throw new AssertionError("Unknown crop accepted");}catch(IllegalArgumentException expected){}
    }
    private static void farmGrowth(Farming.Settings s){
        var c=fc("rpg_core:barley");var poor=new Farming.Plot(0,FarmCatalog.Family.NONE,new Farming.Seed(c.id(),0,0));
        var rich=new Farming.Plot(10000,FarmCatalog.Family.NONE,new Farming.Seed(c.id(),10000,1));
        equal(s.minimumGrowth(),Farming.growthAllowance(s,poor,c));equal(10000,Farming.growthAllowance(s,rich,c));
        int passed=0;for(int i=0;i<1000;i++){
            boolean a=Farming.growthPass(s,poor,c,45,i);equal(a,Farming.growthPass(s,poor,c,45,i));
            equal(true,Farming.growthPass(s,rich,c,45,i));if(a)passed++;
        }equal(true,passed>400&&passed<600);
    }
    private static void farmGate(){
        equal(true,Farming.eligible(true,true,true,true,false));
        equal(false,Farming.eligible(false,true,true,true,false));equal(false,Farming.eligible(true,false,true,true,false));
        equal(false,Farming.eligible(true,true,false,true,false));equal(false,Farming.eligible(true,true,true,false,false));
        equal(false,Farming.eligible(true,true,true,true,true));
    }
    private static void farmCarry(Farming.Settings s){
        var records=new FarmRecords();var k=new FarmRecords.Key("minecraft:overworld",8);var c=fc("rpg_core:barley");
        var who=UUID.randomUUID();var other=UUID.randomUUID();int expected=0,extra=0;
        for(int i=0;i<30;i++){
            var p=records.plot(s,k);expected+=Farming.harvest(s,p,c,10000,7500,true).bonusMass();
            extra+=records.harvest(s,k,c,10000,7500,who,true).extra();
        }
        equal(expected,extra*Farming.UNIT+records.carry(who,c.id()));equal(0,records.carry(other,c.id()));
        equal(0,records.carry(who,"rpg_core:rye"));
    }
    private static void farmSave(Farming.Settings s)throws Exception{
        var r=new FarmRecords();var a=new FarmRecords.Key("minecraft:overworld",10);var b=new FarmRecords.Key("minecraft:the_nether",10);
        var c=fc("rpg_core:moonleaf");var actor=UUID.randomUUID();
        equal(false,r.dirty());equal(Farming.Plot.initial(s),r.plot(s,a));equal(false,r.dirty());
        r.plant(s,a,new Farming.Seed(c.id(),7000,4));r.exclude(b);
        r.harvest(s,a,c,10000,5800,actor,true);r.plant(s,a,new Farming.Seed(c.id(),7500,5));
        Path dir=Files.createTempDirectory("farm-save"),file=dir.resolve("farming.dat");
        try{r.save(file);equal(false,r.dirty());var loaded=FarmRecords.load(file);
            equal(r.plot(s,a),loaded.plot(s,a));equal(Farming.Plot.initial(s),loaded.plot(s,b));
            equal(true,loaded.placed(b));equal(false,loaded.placed(a));equal(r.carry(actor,c.id()),loaded.carry(actor,c.id()));
            loaded.allow(b);equal(false,loaded.placed(b));loaded.clearPlant(s,a);equal(null,loaded.plot(s,a).planted());
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir);}
    }
    private static void farmCorruption()throws Exception{
        Path file=Files.createTempFile("farm-invalid",".dat");
        try{for(String bad:List.of("version 2\n","version 1\nplaced minecraft:overworld 1\nplaced minecraft:overworld 1\n",
                "version 1\nplot minecraft:overworld 1 -1 NONE - 0 0\n","version 1\nplot minecraft:overworld 1 1 NONE rpg_core:absent 1 1\n")){
            Files.writeString(file,bad);expect(IOException.class,()->FarmRecords.load(file));}
        }finally{Files.deleteIfExists(file);}
    }
    private static void farmPlan(Farming.Settings s){
        var c=fc("rpg_core:barley");var p=Farming.Plot.initial(s);
        equal(Farming.Task.NEED_HOE,Farming.next(s,p,c,null,false,true,false,true,false,true,false));
        equal(Farming.Task.TILL,Farming.next(s,p,c,null,false,true,false,true,true,true,false));
        equal(Farming.Task.NEED_SEED,Farming.next(s,p,c,null,false,true,true,false,true,false,false));
        equal(Farming.Task.PLANT,Farming.next(s,p,c,null,false,true,true,false,true,true,false));
        equal(Farming.Task.WAIT_GROWTH,Farming.next(s,p,c,c,false,false,true,false,true,true,false));
        equal(Farming.Task.HARVEST,Farming.next(s,p,c,c,true,false,true,false,true,true,false));
        equal(Farming.Task.OCCUPIED,Farming.next(s,p,c,fc("rpg_core:rye"),true,false,true,false,true,true,false));
        var depleted=new Farming.Plot(0,FarmCatalog.Family.GRAIN,null);
        equal(Farming.Task.FERTILIZE,Farming.next(s,depleted,c,null,false,true,true,false,true,true,true));
        var berries=fc("minecraft:sweet_berries");equal(Farming.Task.PICK,Farming.next(s,p,berries,berries,true,false,false,true,true,true,false));
    }
    private static void farmXp(Farming.Settings s)throws Exception{
        equal(true,Farming.enabled(rules,s));var store=new ProgressionStore();var player=UUID.randomUUID();var npc=UUID.randomUUID();
        for(int i=0;i<50;i++){store.award(player,rules,Farming.ACTION);store.award(npc,rules,Farming.ACTION);}
        equal(250L,store.totalXp(player,Farming.TRACK));equal(store.snapshot(player),store.snapshot(npc));
        equal(Farming.skill(store.progress(player,rules,Farming.TRACK)),Farming.skill(store.progress(npc,rules,Farming.TRACK)));
        equal(50L,store.totalXp(npc,"rpg_core:endurance"));
        var missing=parse(String.join("\n",currentDefaults.lines().filter(l->!l.startsWith("action "+Farming.ACTION+" ")).toList()));
        equal(false,Farming.enabled(missing,s));
        equal(false,Farming.enabled(rules,new Farming.Settings(false,6500,3000,5000,15000,400,200)));
    }
    private static void farmAssets(Path res)throws Exception{
        var a=res.resolve("assets/rpg_core");var d=res.resolve("data/rpg_core");
        for(var c:FarmCustomCatalog.CROPS){
            String n=c.id().substring(9);
            for(int i=0;i<5;i++){
                equal(true,Files.size(a.resolve("textures/block/"+n+"_stage_"+i+".png"))>80);
                equal(true,Files.size(a.resolve("models/block/"+n+"_stage_"+i+".json"))>50);
            }
            for(String id:List.of(n,n+"_seeds"))equal(true,Files.size(a.resolve("textures/item/"+id+".png"))>80);
            String variants=Files.readString(a.resolve("blockstates/"+n+"_crop.json"));
            for(int i=0;i<8;i++)equal(true,variants.contains("age="+i));
            equal(true,Files.readString(d.resolve("loot_table/blocks/"+n+"_crop.json")).contains("\"age\": \"7\""));
            equal(true,Files.readString(d.resolve("loot_table/blocks/"+n+"_wild.json")).contains(c.seed()));
            equal(true,Files.readString(d.resolve("worldgen/configured_feature/wild_"+n+".json")).contains("rpg_core:"+n+"_wild"));
            equal(true,Files.exists(d.resolve("neoforge/biome_modifier/wild_"+n+".json")));
            for(String role:c.roles())equal(true,Files.readString(d.resolve("tags/item/farm_"+role+".json")).contains(c.produce()));
        }
    }


    private static Cooking.Recipe cr(String id){return CookingCatalog.recipe("rpg_core:"+id).orElseThrow();}
    private static Track.Progress cookSkill(boolean master){return rules.track(Cooking.TRACK).progress(master?Long.MAX_VALUE:0);}
    private static List<Cooking.Input> cinputs(Cooking.Input... in){
        var inputs=new ArrayList<Cooking.Input>(Arrays.asList(in));while(inputs.size()<Cooking.INPUTS)inputs.add(null);return inputs;
    }
    private static Cooking.Input ci(String item,int count,int quality){return new Cooking.Input(item.contains(":")?item:"minecraft:"+item,count,quality);}
    private static Cooking.Input coal(){return ci("coal",64,-1);}
    private static Cooking.Plan cp(Cooking.Settings s,Cooking.Recipe r,List<Cooking.Input> inputs,Cooking.Input fuel,boolean master){
        var d=Cooking.advise(s,cookSkill(master),r,inputs,fuel);equal(Cooking.Status.READY,d.status());return d.plan();
    }
    private static void cookingCatalog(){
        equal(72,CookingCatalog.RECIPES.size());equal(63L,CookingCatalog.RECIPES.stream().filter(r->r.output().startsWith("rpg_core:")).count());
        Set<String> ids=new HashSet<>(),products=new HashSet<>(),available=new HashSet<>();
        for(var r:CookingCatalog.RECIPES){equal(true,ids.add(r.id()));equal(true,products.add(r.output()));
            equal(r,CookingCatalog.recipe(r.id()).orElseThrow());equal(r,CookingCatalog.product(r.output()).orElseThrow());
            for(var i:r.ingredients())for(var item:i.ids())equal(true,CookingCatalog.accepts(item));
        }
        for(var r:CookingCatalog.RECIPES){
            for(var i:r.ingredients())for(var item:i.ids())if(!products.contains(item))available.add(item);
        }
        // Iterative reachability catches circular-only intermediate chains.
        for(int pass=0;pass<CookingCatalog.RECIPES.size();pass++)for(var r:CookingCatalog.RECIPES)
            if(r.ingredients().stream().allMatch(i->i.ids().stream().anyMatch(available::contains)))available.add(r.output());
        equal(true,available.containsAll(products));
        for(var crop:FarmCustomCatalog.CROPS){
            if(crop.roles().contains("cooking"))equal(true,CookingCatalog.accepts(crop.produce()));
            if(crop.family()==FarmCatalog.Family.ARCANE)equal(true,CookingCatalog.accepts(crop.produce()));
        }
    }
    private static void cookingAll(Cooking.Settings s){
        for(var r:CookingCatalog.RECIPES){
            var slots=cinputs(r.ingredients().stream().map(i->ci(i.ids().getFirst(),i.count(),7000)).toArray(Cooking.Input[]::new));
            var p=cp(s,r,slots,coal(),true);
            equal(r.ingredients().stream().mapToInt(Cooking.Ingredient::count).sum(),p.consumed().stream().mapToInt(Integer::intValue).sum());
            equal(r.edible(),p.batch().nutrition()>0);equal(r.heat()>0,p.fuel()>0);equal(0,p.batch().quality()%500);
            equal(true,p.batch().nutrition()<=20&&p.batch().saturation()<=15000);
        }
    }
    private static void cookingSplit(Cooking.Settings s){
        var r=cr("flour");
        var p=cp(s,r,cinputs(ci("wheat",1,2000),ci("rpg_core:rye",1,9000),ci("apple",5,5000)),null,false);
        equal(List.of(1,1,0,0,0),p.consumed());equal(0,p.fuel());equal(2,p.recipe().count());
        equal(Cooking.Status.MISSING_INGREDIENTS,Cooking.advise(s,cookSkill(false),r,cinputs(ci("wheat",1,5000)),null).status());
    }
    private static void cookingOverlap(Cooking.Settings s){
        var r=cr("vegetable_mix");
        var p=cp(s,r,cinputs(ci("rpg_core:onion",1,5000),ci("carrot",2,7000)),null,false);
        equal(List.of(1,2,0,0,0),p.consumed());
        equal(Cooking.Status.MISSING_INGREDIENTS,Cooking.advise(s,cookSkill(false),r,cinputs(ci("rpg_core:onion",1,5000),ci("carrot",1,7000)),null).status());
        var p2=cp(s,r,cinputs(ci("rpg_core:onion",3,5000)),null,false);equal(3,p2.consumed().getFirst());
    }
    private static void cookingReject(Cooking.Settings s){
        var r=cr("cooked_beef");var food=cinputs(ci("beef",2,-1));
        equal(Cooking.Status.MISSING_INGREDIENTS,Cooking.advise(s,cookSkill(false),r,cinputs(ci("mutton",2,-1)),coal()).status());
        equal(Cooking.Status.NEED_FUEL,Cooking.advise(s,cookSkill(false),r,food,ci("apple",64,-1)).status());
        equal(Cooking.Status.NEED_FUEL,Cooking.advise(s,cookSkill(false),r,food,ci("stick",1,-1)).status());
        equal(Cooking.Status.DISABLED,Cooking.advise(s,null,r,food,coal()).status());
        equal(Cooking.Status.DISABLED,Cooking.advise(new Cooking.Settings(false,5000,1000,5500,3500,3000,1),cookSkill(false),r,food,coal()).status());
    }
    private static void cookingFuel(){
        equal(1,Cooking.fuelPower("minecraft:stick"));equal(4,Cooking.fuelPower("minecraft:coal"));equal(4,Cooking.fuelPower("minecraft:charcoal"));
        equal(2,Cooking.fuelPower("minecraft:oak_planks"));equal(0,Cooking.fuelPower("minecraft:crimson_planks"));
        equal(0,Cooking.fuelPower("minecraft:warped_planks"));equal(0,Cooking.fuelPower("minecraft:diamond"));
        equal(3,Cooking.fuelCount(cr("bread"),ci("stick",3,-1)));equal(2,Cooking.fuelCount(cr("bread"),ci("oak_planks",2,-1)));
        equal(1,Cooking.fuelCount(cr("bread"),coal()));equal(0,Cooking.fuelCount(cr("flour"),null));
    }
    private static void cookingQuality(Cooking.Settings s){
        var r=cr("cooked_beef");var low=cp(s,r,cinputs(ci("beef",2,0)),coal(),false).batch();
        var highIngredient=cp(s,r,cinputs(ci("beef",2,10000)),coal(),false).batch();
        var master=cp(s,r,cinputs(ci("beef",2,10000)),coal(),true).batch();
        equal(true,highIngredient.quality()>low.quality());equal(true,master.quality()>highIngredient.quality());
        equal(true,master.saturation()>low.saturation());equal(true,master.nutrition()>low.nutrition());
        equal(10000,master.quality());equal(9,master.nutrition());equal(11000,master.saturation());
        equal(master,cp(s,r,cinputs(ci("beef",2,10000)),coal(),true).batch());
    }
    private static void cookingUngraded(Cooking.Settings s){
        var r=cr("dough");
        var a=cp(s,r,cinputs(ci("rpg_core:cook_flour",2,8000),ci("water_bucket",1,0)),null,false);
        var b=cp(s,r,cinputs(ci("rpg_core:cook_flour",2,8000),ci("water_bucket",1,10000)),null,false);
        equal(a.batch(),b.batch());
        var ungraded=cp(s,r,cinputs(ci("rpg_core:cook_flour",2,-1),ci("water_bucket",1,-1)),null,false);
        var graded=cp(s,r,cinputs(ci("rpg_core:cook_flour",2,s.ungradedQuality()),ci("water_bucket",1,-1)),null,false);
        equal(ungraded.batch(),graded.batch());
    }
    private static void cookingChain(Cooking.Settings s){
        var flourCr=cr("flour");var doughCr=cr("dough");var breadCr=cr("bread");
        var high=cp(s,flourCr,cinputs(ci("rpg_core:barley",2,10000)),null,true).batch();
        var low=cp(s,flourCr,cinputs(ci("rpg_core:barley",2,1000)),null,false).batch();
        var highDough=cp(s,doughCr,cinputs(ci(flourCr.output(),2,high.quality()),ci("water_bucket",1,-1)),null,true).batch();
        var lowDough=cp(s,doughCr,cinputs(ci(flourCr.output(),2,low.quality()),ci("water_bucket",1,-1)),null,false).batch();
        var highBread=cp(s,breadCr,cinputs(ci(doughCr.output(),2,highDough.quality())),coal(),true).batch();
        var lowBread=cp(s,breadCr,cinputs(ci(doughCr.output(),2,lowDough.quality())),coal(),true).batch();
        equal(true,highBread.quality()>lowBread.quality());equal(true,highBread.saturation()>lowBread.saturation());
    }
    private static void cookingReturns(){
        equal("minecraft:bucket",cr("dough").remainder());equal(1,cr("dough").remainderCount());
        equal("minecraft:glass_bottle",cr("ginger_pork").remainder());equal(1,cr("ginger_pork").remainderCount());
        for(var r:CookingCatalog.RECIPES){
            if(r.bowl())equal(r.count(),r.ingredients().stream().filter(i->i.ids().contains("minecraft:bowl")).mapToInt(Cooking.Ingredient::count).sum());
            equal(r.remainder()!=null,r.remainderCount()>0);
        }
    }
    private static void cookingFit(){
        equal(true,Cooking.fits(0,2,64,true));equal(true,Cooking.fits(62,2,64,true));
        equal(false,Cooking.fits(63,2,64,true));equal(false,Cooking.fits(1,2,64,false));
        equal(false,Cooking.fits(0,2,1,true));equal(false,Cooking.fits(1,1,1,true));equal(false,Cooking.fits(0,0,64,true));
    }
    private static void cookingSettings(Cooking.Settings s,Path path)throws Exception{
        equal(Cooking.Settings.defaults(),s);var raw=Files.readString(path.resolveSibling("rpg_cooking.rules"));
        for(String bad:List.of(raw.replace("enabled true","enabled yes"),raw.replace("base_quality 1000","base_quality 9000"),
                raw.replace("nutrition_bonus 1","nutrition_bonus 3"),raw.replace("saturation_bonus 3000","saturation_bonus -1"),
                raw.replace("version 1","version 2"),raw+"enabled true\n",raw+"strange 10\n"))
            expect(IOException.class,()->Cooking.Settings.parse(new StringReader(bad)));
        expect(IllegalArgumentException.class,()->new Cooking.Batch("rpg_core:bread",10001,5,6000));
        expect(IllegalArgumentException.class,()->new Cooking.Input("minecraft:beef",0,5000));
    }
    private static void cookingXp(Cooking.Settings s)throws Exception{
        var player=UUID.randomUUID();var npc=UUID.randomUUID();var store=new ProgressionStore();
        for(var method:Cooking.Method.values()){
            equal(true,Cooking.enabled(rules,s,method));
            for(int i=0;i<20;i++){store.award(player,rules,method.action());store.award(npc,rules,method.action());}
        }
        equal(store.snapshot(player),store.snapshot(npc));equal(600L,store.totalXp(player,Cooking.TRACK));
        equal(Cooking.mastery(store.progress(player,rules,Cooking.TRACK)),Cooking.mastery(store.progress(npc,rules,Cooking.TRACK)));
        var bytes=new ByteArrayOutputStream();store.write(bytes);var loaded=ProgressionStore.read(new ByteArrayInputStream(bytes.toByteArray()));
        equal(store.snapshot(npc),loaded.snapshot(npc));equal(store.snapshot(player),loaded.snapshot(player));
    }
    private static void cookingMigration()throws Exception{
        String marker="# Phase 2.12 cooking;";
        String previous=currentDefaults.substring(0,currentDefaults.indexOf(marker))+"\ntrack skill rpg_core:cooking 50 4000 600 28\naction rpg_core:bake_food rpg_core:cooking=9\n";
        Path dir=Files.createTempDirectory("cook-migration"),file=dir.resolve("progression.rules");
        try{
            Files.writeString(file,previous);var prior=parse(previous);var store=new ProgressionStore();var who=UUID.randomUUID();
            store.award(who,prior,"rpg_core:bake_food");equal(true,RulesFileUpgrade.enableCooking(file,currentDefaults));
            var upgraded=parse(Files.readString(file));equal(9L,upgraded.awardsFor("rpg_core:bake_food").get(Cooking.TRACK));
            equal(50,upgraded.track(Cooking.TRACK).maxLevel());equal(9L,store.totalXp(who,Cooking.TRACK));
            equal(previous,Files.readString(dir.resolve("progression.rules.pre-cooking.bak")));
            for(var method:Cooking.Method.values())equal(true,Cooking.enabled(upgraded,Cooking.Settings.defaults(),method));
            String removed=String.join("\n",Files.readString(file).lines().filter(l->!l.startsWith("action rpg_core:roast_food ")).toList());
            Files.writeString(file,removed);equal(false,RulesFileUpgrade.enableCooking(file,currentDefaults));equal(removed,Files.readString(file));
            Files.writeString(file,"version 1\ntrack skill rpg_core:mining 20 4000 600 28\n");equal(false,RulesFileUpgrade.enableCooking(file,currentDefaults));
            Files.writeString(file,currentDefaults.substring(0,currentDefaults.indexOf(marker)));equal(true,RulesFileUpgrade.enableCooking(file,currentDefaults));
            equal(true,parse(Files.readString(file)).hasAction("rpg_core:prepare_food"));
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir.resolve("progression.rules.pre-cooking.bak"));Files.deleteIfExists(dir);}
    }
    private static void cookingDisabled(Cooking.Settings s)throws Exception{
        var noBake=parse(String.join("\n",currentDefaults.lines().filter(l->!l.startsWith("action rpg_core:bake_food ")).toList()));
        equal(false,Cooking.enabled(noBake,s,Cooking.Method.BAKE));equal(true,Cooking.enabled(noBake,s,Cooking.Method.MIX));
        var noTrack=parse(String.join("\n",currentDefaults.lines().filter(l->!l.startsWith("track skill "+Cooking.TRACK+" ")&&!Cooking.ACTIONS.stream().anyMatch(a->l.startsWith("action "+a+" "))).toList()));
        equal(false,Cooking.enabled(noTrack,s,Cooking.Method.MIX));
    }
    private static void cookingAssets(Path resources)throws Exception{
        Path a=resources.resolve("assets/rpg_core"),d=resources.resolve("data/rpg_core");Set<Long> hashes=new HashSet<>();
        for(var r:CookingCatalog.RECIPES){
            equal(true,Files.readString(d.resolve("tags/item/cooking_products.json")).contains(r.output()));
            for(var i:r.ingredients())for(var id:i.ids())equal(true,Files.readString(d.resolve("tags/item/cooking_ingredients.json")).contains(id));
            if(r.edible())equal(true,Files.readString(d.resolve("tags/item/cooking_meals.json")).contains(r.output()));
            if(r.output().startsWith("rpg_core:")){
                String n=r.output().substring(9);Path png=a.resolve("textures/item/"+n+".png");
                equal(true,Files.size(png)>80);equal(true,Files.readString(a.resolve("models/item/"+n+".json")).contains("rpg_core:item/"+n));
            }
        }
        equal(true,Files.exists(a.resolve("blockstates/cooking_station.json")));
        equal(true,Files.exists(d.resolve("recipe/cooking_station.json")));equal(true,Files.exists(d.resolve("loot_table/blocks/cooking_station.json")));
        for(String side:List.of("front","side","top"))equal(true,Files.size(a.resolve("textures/block/cooking_station_"+side+".png"))>80);
        equal(true,Files.readString(resources.resolve("data/minecraft/tags/block/mineable/pickaxe.json")).contains("rpg_core:cooking_station"));
        equal(true,Files.readString(d.resolve("tags/entity_type/cooking_actors.json")).contains("minecraft:villager"));
    }

    private static List<Cooking.Recipe> enchanted(){return CookingCatalog.RECIPES.stream().filter(Cooking.Recipe::enchanted).toList();}
    private static List<Cooking.Input> magicInputs(Cooking.Recipe r,int quality){
        return cinputs(r.ingredients().stream().map(x->ci(x.ids().getFirst(),x.count(),quality)).toArray(Cooking.Input[]::new));
    }
    private static void cuisineCatalog(){
        equal(12,enchanted().size());equal(6L,enchanted().stream().filter(r->r.magic().size()==1).count());
        equal(6L,enchanted().stream().filter(r->r.magic().size()==2).count());
        Set<Set<EnchantedCuisine.Kind>> pairs=new HashSet<>();
        for(var r:enchanted()){
            equal(true,r.edible());equal(true,r.output().startsWith("rpg_core:"));
            Set<EnchantedCuisine.Kind> kinds=new HashSet<>();
            for(var m:r.magic()){
                equal(true,kinds.add(m.kind()));
                equal(1L,r.ingredients().stream().filter(i->i.grade()&&i.count()==1&&i.ids().equals(List.of(m.kind().reagent()))).count());
            }
            equal(true,pairs.add(kinds));
        }
        for(var k:EnchantedCuisine.Kind.values()){
            equal(1L,enchanted().stream().filter(r->r.magic().size()==1&&r.magic().getFirst().kind()==k).count());
            equal(true,FarmCustomCatalog.CROPS.stream().anyMatch(c->c.produce().equals(k.reagent())&&c.family()==FarmCatalog.Family.ARCANE));
            equal(false,CookingCatalog.RECIPES.stream().anyMatch(r->!r.enchanted()&&r.ingredients().stream().anyMatch(i->i.accepts(k.reagent()))));
        }
        equal(true,CookingCatalog.RECIPES.subList(0,60).stream().noneMatch(Cooking.Recipe::enchanted));
    }
    private static void magicDuration()throws Exception{
        for(var r:enchanted())for(var m:r.magic()){
            equal(m.minimumSeconds(),m.durationSeconds(0));equal(m.maximumSeconds(),m.durationSeconds(Cooking.UNIT));
            int last=0;
            for(int q=0;q<=Cooking.UNIT;q+=500){
                var e=EnchantedCuisine.effects(r,q).stream().filter(x->x.kind()==m.kind()).findFirst().orElseThrow();
                equal(m.durationSeconds(q)*20,e.durationTicks());equal(0,e.amplifier());equal(m.durationSeconds(q),e.seconds());
                equal(true,e.seconds()>=last);last=e.seconds();
            }
            expect(IllegalArgumentException.class,()->m.durationSeconds(-1));
            expect(IllegalArgumentException.class,()->m.durationSeconds(10001));
        }
    }
    private static void magicQuality(Cooking.Settings s){
        for(var r:enchanted()){
            var novice=cp(s,r,magicInputs(r,1000),coal(),false).batch();
            var skilled=cp(s,r,magicInputs(r,10000),coal(),true).batch();
            equal(true,skilled.quality()>novice.quality());
            var a=EnchantedCuisine.effects(r,novice);var b=EnchantedCuisine.effects(r,skilled);
            for(int i=0;i<a.size();i++)equal(true,b.get(i).durationTicks()>a.get(i).durationTicks());
            equal(Cooking.Status.MISSING_INGREDIENTS,Cooking.advise(s,cookSkill(false),r,cinputs(),coal()).status());
            if(r.heat()>0)equal(Cooking.Status.NEED_FUEL,Cooking.advise(s,cookSkill(false),r,magicInputs(r,5000),null).status());
        }
    }
    private static void magicPair(Cooking.Settings s){
        for(var r:enchanted())if(r.magic().size()==2){
            var slots=magicInputs(r,5000);
            for(var m:r.magic()){
                var single=enchanted().stream().filter(x->x.magic().size()==1&&x.magic().getFirst().kind()==m.kind()).findFirst().orElseThrow().magic().getFirst();
                equal(true,m.maximumSeconds()<single.maximumSeconds());
                var incomplete=new ArrayList<>(slots);
                for(int i=0;i<incomplete.size();i++)if(incomplete.get(i)!=null&&incomplete.get(i).item().equals(m.kind().reagent()))incomplete.set(i,null);
                equal(Cooking.Status.MISSING_INGREDIENTS,Cooking.advise(s,cookSkill(false),r,incomplete,coal()).status());
            }
            equal(2,EnchantedCuisine.effects(r,cp(s,r,slots,coal(),false).batch()).size());
        }
    }
    private static void magicContainers(Cooking.Settings s){
        for(var r:enchanted())if(r.bottle()){
            equal(false,r.bowl());equal(1,r.count());equal("minecraft:bucket",r.remainder());equal(1,r.remainderCount());
            var inputs=magicInputs(r,5000);for(int i=0;i<inputs.size();i++)if(inputs.get(i)!=null&&inputs.get(i).item().equals("minecraft:glass_bottle"))inputs.set(i,null);
            equal(Cooking.Status.MISSING_INGREDIENTS,Cooking.advise(s,cookSkill(false),r,inputs,coal()).status());
        }
        equal(2L,enchanted().stream().filter(Cooking.Recipe::bottle).count());
        equal("minecraft:glass_bottle",cr("sunbloom_honey_cake").remainder());
    }
    private static void magicInvalid()throws Exception{
        var kind=EnchantedCuisine.Kind.NIGHT_VISION;
        var m=new EnchantedCuisine.Infusion(kind,10,20);
        var reagent=new Cooking.Ingredient("Moonleaf",List.of(kind.reagent()),1,true);
        var ungraded=new Cooking.Ingredient("Moonleaf",List.of(kind.reagent()),1,false);
        var other=new Cooking.Ingredient("Wheat",List.of("minecraft:wheat"),1,true);
        expect(IllegalArgumentException.class,()->new EnchantedCuisine.Infusion(kind,0,20));
        expect(IllegalArgumentException.class,()->new EnchantedCuisine.Infusion(kind,10,301));
        expect(IllegalArgumentException.class,()->new EnchantedCuisine.Infusion(kind,20,10));
        expect(IllegalArgumentException.class,()->new Cooking.Recipe("rpg_core:test","Test",Cooking.Method.MIX,"rpg_core:food",1,3,1000,0,0,List.of(other),false,null,false,List.of(m)));
        expect(IllegalArgumentException.class,()->new Cooking.Recipe("rpg_core:test","Test",Cooking.Method.MIX,"rpg_core:food",1,3,1000,0,0,List.of(ungraded),false,null,false,List.of(m)));
        expect(IllegalArgumentException.class,()->new Cooking.Recipe("rpg_core:test","Test",Cooking.Method.MIX,"rpg_core:food",1,3,1000,0,0,List.of(reagent),false,null,false,List.of(m,m)));
        expect(IllegalArgumentException.class,()->new Cooking.Recipe("rpg_core:test","Test",Cooking.Method.MIX,"minecraft:apple",1,3,1000,0,0,List.of(reagent),false,null,false,List.of(m)));
        expect(IllegalArgumentException.class,()->new Cooking.Recipe("rpg_core:test","Test",Cooking.Method.MIX,"rpg_core:food",1,0,0,0,0,List.of(reagent),false,null,false,List.of(m)));
        expect(IllegalArgumentException.class,()->new Cooking.Recipe("rpg_core:test","Test",Cooking.Method.MIX,"rpg_core:food",1,3,1000,0,0,List.of(other),false,null,true,List.of()));
        expect(IllegalArgumentException.class,()->new Cooking.Recipe("rpg_core:test","Test",Cooking.Method.MIX,"rpg_core:food",1,3,1000,0,0,List.of(reagent),false,null));
        expect(IllegalArgumentException.class,()->EnchantedCuisine.effects(cr("moonleaf_tea"),new Cooking.Batch("rpg_core:other",5000,3,1000)));
    }
    private static void magicWards(){
        equal(2000,EnchantedCuisine.reduction(true,false,false,0,-1));
        equal(2000,EnchantedCuisine.reduction(false,true,false,-1,0));
        equal(0,EnchantedCuisine.reduction(true,false,false,-1,0));
        equal(0,EnchantedCuisine.reduction(false,true,false,0,-1));
        equal(0,EnchantedCuisine.reduction(false,false,false,4,4));
        equal(0,EnchantedCuisine.reduction(true,true,true,4,4));
        equal(3000,EnchantedCuisine.reduction(true,true,false,0,1));
        equal(4000,EnchantedCuisine.wardReduction(Integer.MAX_VALUE));equal(0,EnchantedCuisine.wardReduction(-1));
        equal(8f,EnchantedCuisine.defend(10f,true,false,false,0,-1));
        equal(10f,EnchantedCuisine.defend(10f,false,false,false,0,0));
        equal(true,Float.isFinite(EnchantedCuisine.defend(Float.MAX_VALUE,true,false,false,0,0)));
    }
    private static void magicOrdinary(Cooking.Settings s){
        var r=cr("bread");var plan=cp(s,r,cinputs(ci("rpg_core:cook_dough",2,5000),ci("rpg_core:moonleaf",1,10000)),coal(),true);
        equal(0,plan.consumed().get(1));equal(List.of(),EnchantedCuisine.effects(r,plan.batch()));
    }
    private static void magicSavedBatch(Cooking.Settings s){
        for(var r:enchanted()){
            var b=cp(s,r,magicInputs(r,7500),coal(),true).batch();
            var restored=new Cooking.Batch(b.recipe(),b.quality(),b.nutrition(),b.saturation());
            equal(EnchantedCuisine.effects(r,b),EnchantedCuisine.effects(r,restored));
            equal(EnchantedCuisine.effects(r,0),EnchantedCuisine.effects(r,(Cooking.Batch)null));
        }
    }
    private static void magicParity(Cooking.Settings s){
        var p=UUID.randomUUID();var npc=UUID.randomUUID();var store=new ProgressionStore();
        for(var r:enchanted()){
            store.award(p,rules,r.method().action());store.award(npc,rules,r.method().action());
            var before=store.snapshot(p);
            var a=Cooking.advise(s,store.progress(p,rules,Cooking.TRACK),r,magicInputs(r,8000),coal());
            var b=Cooking.advise(s,store.progress(npc,rules,Cooking.TRACK),r,magicInputs(r,8000),coal());
            equal(Cooking.Status.READY,a.status());equal(a,b);
            equal(EnchantedCuisine.effects(r,a.plan().batch()),EnchantedCuisine.effects(r,b.plan().batch()));
            equal(before,store.snapshot(p));equal(before,store.snapshot(npc));
        }
    }
    private static void cuisineAssets(Path resources)throws Exception{
        Path a=resources.resolve("assets/rpg_core"),d=resources.resolve("data/rpg_core");
        String tag=Files.readString(d.resolve("tags/item/enchanted_meals.json"));
        for(var r:CookingCatalog.RECIPES)equal(r.enchanted(),tag.contains("\""+r.output()+"\""));
        String damage=Files.readString(d.resolve("tags/damage_type/arcane_damage.json"));
        for(String id:List.of("magic","indirect_magic","wither","dragon_breath"))equal(true,damage.contains("\"minecraft:"+id+"\""));
        for(String id:List.of("frost_ward","ley_ward")){
            equal(true,Files.size(a.resolve("textures/mob_effect/"+id+".png"))>80);
            equal(true,Files.readString(a.resolve("lang/en_us.json")).contains("effect.rpg_core."+id));
        }
    }

    private static Herbalism.Recipe hr(String id){return HerbalCatalog.recipe("rpg_core:"+id).orElseThrow();}
    private static Track.Progress herbSkill(boolean master){return rules.track(Herbalism.TRACK).progress(master?Long.MAX_VALUE:0);}
    private static Herbalism.Input hi(String item,int count,int q){return new Herbalism.Input(item.contains(":")?item:"minecraft:"+item,count,q);}
    private static List<Herbalism.Input> hins(Herbalism.Input... in){
        var list=new ArrayList<Herbalism.Input>(Arrays.asList(in));while(list.size()<Herbalism.INPUTS)list.add(null);return list;
    }
    private static List<Herbalism.Input> herbInputs(Herbalism.Recipe r,int q){
        return hins(r.ingredients().stream().map(x->hi(x.item(),x.count(),q)).toArray(Herbalism.Input[]::new));
    }
    private static Herbalism.Plan hp(Herbalism.Settings s,Herbalism.Recipe r,List<Herbalism.Input> inputs,boolean master){
        var d=Herbalism.advise(s,herbSkill(master),r,inputs);equal(Herbalism.Status.READY,d.status());return d.plan();
    }
    private static void herbalCatalog(){
        equal(23,HerbalCatalog.SOURCES.size());equal(49,HerbalCatalog.RECIPES.size());
        equal(13L,HerbalCatalog.SOURCES.stream().filter(s->s.wildBlock()!=null).count());
        equal(17,FarmCatalog.role("herbal").size());
        for(var c:FarmCatalog.role("herbal")){
            var s=HerbalCatalog.raw(c.produce()).orElseThrow();
            if(c.custom())equal(s,HerbalCatalog.wild("rpg_core:"+c.id().substring(9)+"_wild").orElseThrow());
            else equal(null,s.wildBlock());
        }
        for(var t:MagicTreeCatalog.TREES)equal(t.resin(),HerbalCatalog.raw(t.resin()).orElseThrow().raw());
        equal(false,HerbalCatalog.wild("rpg_core:barley_wild").isPresent());
        equal(false,HerbalCatalog.wild("rpg_core:basil_crop").isPresent());
        var ids=new HashSet<String>();var outputs=new HashSet<String>();
        for(var r:HerbalCatalog.RECIPES){
            equal(true,ids.add(r.id()));equal(true,outputs.add(r.output()));equal(r,HerbalCatalog.recipe(r.id()).orElseThrow());
            equal(r,HerbalCatalog.product(r.output()).orElseThrow());r.ingredients().forEach(x->equal(true,HerbalCatalog.accepts(x.item())));
        }
        equal(23L,HerbalCatalog.RECIPES.stream().filter(r->r.method()==Herbalism.Method.PREPARE).count());
        equal(23L,HerbalCatalog.RECIPES.stream().filter(r->r.method()==Herbalism.Method.EXTRACT).count());
        equal(3L,HerbalCatalog.RECIPES.stream().filter(r->r.method()==Herbalism.Method.COMPOUND).count());
    }
    private static void herbalRecipes(Herbalism.Settings s){
        for(var r:HerbalCatalog.RECIPES){
            var p=hp(s,r,herbInputs(r,7000),false);
            equal(r.ingredients().stream().mapToInt(Herbalism.Ingredient::count).sum(),p.consumed().stream().mapToInt(Integer::intValue).sum());
            equal(r.id(),p.batch().recipe());equal(0,p.batch().quality()%500);
            equal(Herbalism.Status.MISSING_INGREDIENTS,Herbalism.advise(s,herbSkill(false),r,hins()).status());
        }
    }
    private static void herbalAllocation(Herbalism.Settings s){
        var r=hr("herb_basil_powder");
        var p=hp(s,r,hins(hi("rpg_core:basil",8,7000),hi("rpg_core:moonleaf",4,10000)),false);
        equal(List.of(1,0,0,0),p.consumed());equal(Herbalism.Status.MISSING_INGREDIENTS,Herbalism.advise(s,herbSkill(false),r,hins(hi("rpg_core:mint",1,7000))).status());
        // A two-powder recipe genuinely requires two units, never a duplicated slot or free extract.
        var extract=hr("herb_basil_extract");
        equal(Herbalism.Status.MISSING_INGREDIENTS,Herbalism.advise(s,herbSkill(false),extract,hins(hi("rpg_core:herb_basil_powder",1,7000),hi("water_bucket",1,-1),hi("glass_bottle",1,-1))).status());
        equal(List.of(1,2,1,0),hp(s,extract,hins(hi("glass_bottle",1,-1),hi("rpg_core:herb_basil_powder",8,7000),hi("water_bucket",1,-1)),false).consumed());
        var mixed=hp(s,extract,hins(hi("rpg_core:herb_basil_powder",1,1000),hi("rpg_core:herb_basil_powder",1,9000),hi("water_bucket",1,-1),hi("glass_bottle",1,-1)),false);
        equal(List.of(1,1,1,1),mixed.consumed());equal(hp(s,extract,herbInputs(extract,5000),false).batch(),mixed.batch());
        var twoPowder=new Herbalism.Recipe("rpg_core:test_herb","Test",Herbalism.Method.PREPARE,"rpg_core:test_powder",List.of(new Herbalism.Ingredient("rpg_core:basil","Basil",2,true)),null,"restoration",Herbalism.Remedy.NONE);
        equal(List.of(1,1,0,0),hp(s,twoPowder,hins(hi("rpg_core:basil",1,0),hi("rpg_core:basil",1,10000)),false).consumed());
    }
    private static void herbalContainers(Herbalism.Settings s){
        for(var r:HerbalCatalog.RECIPES)if(r.method()==Herbalism.Method.EXTRACT){
            equal("minecraft:bucket",r.returned());equal(List.of(2,1,1,0),hp(s,r,herbInputs(r,7000),true).consumed());
            var bad=herbInputs(r,5000);bad.set(2,null);
            equal(Herbalism.Status.MISSING_INGREDIENTS,Herbalism.advise(s,herbSkill(false),r,bad).status());
        }
        equal("minecraft:glass_bottle",hr("herbal_antidote").returned());equal("minecraft:glass_bottle",hr("cooling_salve").returned());
        equal("minecraft:glass_bottle",hr("field_poultice").returned());
        for(var r:HerbalCatalog.RECIPES)if(r.remedy()!=Herbalism.Remedy.NONE)equal(1L,r.ingredients().stream().filter(i->"minecraft:glass_bottle".equals(Herbalism.container(i.item()))).count());
    }
    private static void herbalQuality(Herbalism.Settings s){
        var r=hr("herb_moonleaf_powder");
        var low=hp(s,r,herbInputs(r,1000),false).batch();var rich=hp(s,r,herbInputs(r,10000),false).batch();
        var high=hp(s,r,herbInputs(r,10000),true).batch();
        equal(true,rich.quality()>low.quality());equal(true,high.quality()>rich.quality());equal(10000,high.quality());
        equal(hp(s,r,herbInputs(r,-1),false).batch(),hp(s,r,herbInputs(r,s.ungradedQuality()),false).batch());
        equal(high,new Herbalism.Batch(high.recipe(),high.quality()));
        var extract=hr("herb_moonleaf_extract");var in=herbInputs(extract,8000);var out=hp(s,extract,in,true).batch();
        in.set(1,hi("water_bucket",1,0));in.set(2,hi("glass_bottle",1,0));equal(out,hp(s,extract,in,true).batch());
    }
    private static void herbalChain(Herbalism.Settings s){
        for(var source:HerbalCatalog.SOURCES){
            var p=HerbalCatalog.product(source.powder()).orElseThrow();var e=HerbalCatalog.product(source.extract()).orElseThrow();
            var low=hp(s,p,herbInputs(p,1000),false).batch();var high=hp(s,p,herbInputs(p,10000),true).batch();
            var lo=hp(s,e,herbInputs(e,low.quality()),false).batch();var hi=hp(s,e,herbInputs(e,high.quality()),true).batch();
            equal(true,hi.quality()>lo.quality());equal(p.affinity(),e.affinity());equal(source.affinity(),e.affinity());
        }
        var r=hr("field_poultice");var low=hp(s,r,herbInputs(r,1000),false).batch();var high=hp(s,r,herbInputs(r,10000),true).batch();
        equal(true,Herbalism.healing(r.remedy(),high.quality())>Herbalism.healing(r.remedy(),low.quality()));
    }
    private static void herbalWild(Herbalism.Settings s){
        Set<Integer> qualities=new HashSet<>();
        for(int pos=-100;pos<100;pos++){
            int last=-1;
            for(int mastery=0;mastery<=10000;mastery+=500){
                int q=Herbalism.wildQuality(s,42,pos,"rpg_core:moonleaf",mastery);
                equal(q,Herbalism.wildQuality(s,42,pos,"rpg_core:moonleaf",mastery));
                equal(true,q>=last&&q>=0&&q<=10000&&q%500==0);last=q;
                if(mastery==0)qualities.add(q);
            }
            equal(true,last>Herbalism.wildQuality(s,42,pos,"rpg_core:moonleaf",0));
        }
        equal(true,qualities.size()>1);
    }
    private static void herbalHarvest(){
        equal(true,Herbalism.harvestEligible(true,true,true,true));
        equal(false,Herbalism.harvestEligible(false,true,true,true));equal(false,Herbalism.harvestEligible(true,false,true,true));
        equal(false,Herbalism.harvestEligible(true,true,false,true));equal(false,Herbalism.harvestEligible(true,true,true,false));
        var batch=new CompletedBlockActions();var actor=UUID.randomUUID();var r=new CompletedBlockActions.Receipt(42,actor,Herbalism.GATHER);
        equal(true,batch.offer(r,true,true,true,false));equal(false,batch.offer(r,true,true,true,false));equal(List.of(r),batch.finish(p->true));equal(List.of(),batch.finish(p->true));
    }
    private static void herbalRemedies(){
        equal(false,Herbalism.remedyApplicable(Herbalism.Remedy.NONE,true,true,true));
        equal(true,Herbalism.remedyApplicable(Herbalism.Remedy.HEAL,true,false,false));
        equal(false,Herbalism.remedyApplicable(Herbalism.Remedy.HEAL,false,true,true));
        equal(true,Herbalism.remedyApplicable(Herbalism.Remedy.CLEANSE,false,true,false));
        equal(false,Herbalism.remedyApplicable(Herbalism.Remedy.CLEANSE,true,false,true));
        equal(true,Herbalism.remedyApplicable(Herbalism.Remedy.EXTINGUISH,false,false,true));
        equal(false,Herbalism.remedyApplicable(Herbalism.Remedy.EXTINGUISH,true,true,false));
        equal(2,Herbalism.healing(Herbalism.Remedy.HEAL,0));equal(6,Herbalism.healing(Herbalism.Remedy.HEAL,10000));
        equal(1,Herbalism.healing(Herbalism.Remedy.CLEANSE,0));equal(2,Herbalism.healing(Herbalism.Remedy.EXTINGUISH,10000));
    }
    private static void herbalInvalid()throws Exception{
        expect(IllegalArgumentException.class,()->new Herbalism.Batch("rpg_core:test",501));expect(IllegalArgumentException.class,()->new Herbalism.Batch("rpg_core:test",10500));
        expect(IllegalArgumentException.class,()->hi("rpg_core:basil",0,5000));expect(IllegalArgumentException.class,()->hi("rpg_core:basil",1,10001));
        var raw=new Herbalism.Ingredient("rpg_core:basil","Basil",1,true);
        expect(IllegalArgumentException.class,()->new Herbalism.Recipe("rpg_core:test","Test",Herbalism.Method.PREPARE,"rpg_core:basil",List.of(raw),null,"restoration",Herbalism.Remedy.NONE));
        expect(IllegalArgumentException.class,()->new Herbalism.Recipe("rpg_core:test","Test",Herbalism.Method.PREPARE,"rpg_core:powder",List.of(raw,raw),null,"restoration",Herbalism.Remedy.NONE));
        expect(IllegalArgumentException.class,()->new Herbalism.Recipe("rpg_core:test","Test",Herbalism.Method.EXTRACT,"rpg_core:extract",List.of(raw),null,"restoration",Herbalism.Remedy.NONE));
        expect(IllegalArgumentException.class,()->new Herbalism.Recipe("rpg_core:test","Test",Herbalism.Method.COMPOUND,"rpg_core:remedy",List.of(raw),null,"restoration",Herbalism.Remedy.NONE));
    }
    private static void herbalSettings(Herbalism.Settings s,Path defaults)throws Exception{
        equal(Herbalism.Settings.defaults(),s);String raw=Files.readString(defaults.resolveSibling("rpg_herbalism.rules"));
        for(String bad:List.of(raw.replace("enabled true","enabled yes"),raw.replace("version 1","version 2"),raw.replace("wild_variation 1000","wild_variation 4000"),raw.replace("ingredient_weight 6000","ingredient_weight 10000"),raw+"enabled true\n",raw+"other 1\n"))
            expect(IOException.class,()->Herbalism.Settings.parse(new StringReader(bad)));
    }
    private static void herbalParity(Herbalism.Settings s)throws Exception{
        var player=UUID.randomUUID();var npc=UUID.randomUUID();var store=new ProgressionStore();
        for(String action:Herbalism.ACTIONS){equal(true,Herbalism.enabled(rules,s,action));store.award(player,rules,action);store.award(npc,rules,action);}
        equal(store.snapshot(player),store.snapshot(npc));equal(32L,store.totalXp(player,Herbalism.TRACK));equal(0L,store.totalXp(player,Farming.TRACK));
        var r=hr("herb_leywort_extract");var a=Herbalism.advise(s,store.progress(player,rules,Herbalism.TRACK),r,herbInputs(r,7500));
        var b=Herbalism.advise(s,store.progress(npc,rules,Herbalism.TRACK),r,herbInputs(r,7500));equal(a,b);
        store.award(player,rules,Farming.ACTION);equal(32L,store.totalXp(player,Herbalism.TRACK));
        var data=new ByteArrayOutputStream();store.write(data);var restored=ProgressionStore.read(new ByteArrayInputStream(data.toByteArray()));
        equal(store.snapshot(player),restored.snapshot(player));equal(store.snapshot(npc),restored.snapshot(npc));
    }
    private static void herbalDisabled(Herbalism.Settings s)throws Exception{
        var noGather=parse(String.join("\n",currentDefaults.lines().filter(l->!l.startsWith("action "+Herbalism.GATHER+" ")).toList()));
        equal(false,Herbalism.enabled(noGather,s,Herbalism.GATHER));equal(true,Herbalism.enabled(noGather,s,Herbalism.Method.PREPARE.action()));
        var noExtract=parse(String.join("\n",currentDefaults.lines().filter(l->!l.startsWith("action "+Herbalism.Method.EXTRACT.action()+" ")).toList()));
        equal(false,Herbalism.enabled(noExtract,s,Herbalism.Method.EXTRACT.action()));
        var disabled=new Herbalism.Settings(false,5000,1000,6000,3000,3500,1000,5500);
        equal(false,Herbalism.enabled(rules,disabled,Herbalism.GATHER));
        var r=hr("herb_moonleaf_powder");
        equal(Herbalism.Status.DISABLED,Herbalism.advise(disabled,herbSkill(false),r,herbInputs(r,5000)).status());
        equal(Herbalism.Status.DISABLED,Herbalism.advise(s,null,r,herbInputs(r,5000)).status());
    }
    private static void herbalMigration()throws Exception{
        String marker="# Phase 2.13 herbalism;";
        String previous=currentDefaults.substring(0,currentDefaults.indexOf(marker))+"\ntrack skill rpg_core:herbalism 50 4000 600 28\naction rpg_core:gather_herb rpg_core:herbalism=12\n";
        Path dir=Files.createTempDirectory("herbal-migration"),file=dir.resolve("progression.rules");
        try{
            Files.writeString(file,previous);var old=parse(previous);var store=new ProgressionStore();var who=UUID.randomUUID();
            store.award(who,old,Herbalism.GATHER);equal(true,RulesFileUpgrade.enableHerbalism(file,currentDefaults));
            var upgraded=parse(Files.readString(file));equal(12L,upgraded.awardsFor(Herbalism.GATHER).get(Herbalism.TRACK));
            equal(50,upgraded.track(Herbalism.TRACK).maxLevel());equal(12L,store.totalXp(who,Herbalism.TRACK));equal(previous,Files.readString(dir.resolve("progression.rules.pre-herbalism.bak")));
            for(String action:Herbalism.ACTIONS)equal(true,Herbalism.enabled(upgraded,Herbalism.Settings.defaults(),action));
            String removed=String.join("\n",Files.readString(file).lines().filter(l->!l.startsWith("action "+Herbalism.GATHER+" ")).toList());
            Files.writeString(file,removed);equal(false,RulesFileUpgrade.enableHerbalism(file,currentDefaults));equal(removed,Files.readString(file));
            Files.writeString(file,currentDefaults.substring(0,currentDefaults.indexOf(marker)));equal(true,RulesFileUpgrade.enableHerbalism(file,currentDefaults));
            equal(true,parse(Files.readString(file)).hasAction(Herbalism.GATHER));
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir.resolve("progression.rules.pre-herbalism.bak"));Files.deleteIfExists(dir);}
    }
    private static void herbalAssets(Path resources)throws Exception{
        Path a=resources.resolve("assets/rpg_core"),d=resources.resolve("data/rpg_core");
        String raw=Files.readString(d.resolve("tags/item/herbal_raw.json")),powders=Files.readString(d.resolve("tags/item/herbal_powders.json")),extracts=Files.readString(d.resolve("tags/item/herbal_extracts.json"));
        String alchemy=Files.readString(d.resolve("tags/item/alchemy_reagents.json")),remedies=Files.readString(d.resolve("tags/item/herbal_remedies.json"));
        var distinct=new HashSet<String>();
        for(var source:HerbalCatalog.SOURCES){
            equal(true,raw.contains("\""+source.raw()+"\""));equal(true,powders.contains("\""+source.powder()+"\""));equal(true,extracts.contains("\""+source.extract()+"\""));
            equal(true,alchemy.contains("\""+source.powder()+"\""));equal(true,alchemy.contains("\""+source.extract()+"\""));
            if(source.wildBlock()!=null)equal(true,Files.readString(d.resolve("loot_table/blocks/"+source.wildBlock().substring(9)+".json")).contains(source.raw()));
        }
        for(var r:HerbalCatalog.RECIPES){
            String id=r.output().substring(9);var png=a.resolve("textures/item/"+id+".png");
            equal(true,Files.size(png)>80);equal(true,distinct.add(java.util.Base64.getEncoder().encodeToString(Files.readAllBytes(png))));
            equal(true,Files.readString(a.resolve("models/item/"+id+".json")).contains("rpg_core:item/"+id));
            equal(r.remedy()!=Herbalism.Remedy.NONE,remedies.contains("\""+r.output()+"\""));
        }
        for(String recipe:List.of("herbal_field_guide","herbalist_table"))equal(true,Files.exists(d.resolve("recipe/"+recipe+".json")));
        equal(true,Files.exists(a.resolve("blockstates/herbalist_table.json")));
        equal(true,Files.exists(d.resolve("loot_table/blocks/herbalist_table.json")));
        for(String face:List.of("top","side","front"))equal(true,Files.size(a.resolve("textures/block/herbalist_table_"+face+".png"))>80);
        equal(true,Files.size(a.resolve("textures/item/herbal_field_guide.png"))>80);
        equal(true,Files.readString(d.resolve("tags/entity_type/herbalism_actors.json")).contains("minecraft:villager"));
        equal(true,Files.readString(resources.resolve("data/minecraft/tags/block/mineable/axe.json")).contains("rpg_core:herbalist_table"));
    }

    private static Alchemy.Recipe ar(String name){return AlchemyCatalog.recipe("rpg_core:"+name).orElseThrow();}
    private static Track.Progress alchemySkill(boolean master){return rules.track(Alchemy.TRACK).progress(master?Long.MAX_VALUE:0);}
    private static Alchemy.Input ai(String item,int count,int q){return new Alchemy.Input(item.contains(":")?item:"minecraft:"+item,count,q);}
    private static List<Alchemy.Input> ainputs(Alchemy.Input... in){
        var list=new ArrayList<Alchemy.Input>(Arrays.asList(in));while(list.size()<Alchemy.INPUTS)list.add(null);return list;
    }
    private static List<Alchemy.Input> ainputs(Alchemy.Recipe r,int grade){
        return ainputs(r.ingredients().stream().map(x->ai(x.item(),x.count(),grade)).toArray(Alchemy.Input[]::new));
    }
    private static Alchemy.Plan ap(Alchemy.Settings s,Alchemy.Recipe r,List<Alchemy.Input> in,boolean master){
        var d=Alchemy.advise(s,alchemySkill(master),r,in);equal(Alchemy.Status.READY,d.status());return d.plan();
    }
    private static void alchemyCatalog(){
        equal(39,AlchemyCatalog.RECIPES.size());equal(22L,AlchemyCatalog.RECIPES.stream().filter(r->r.method()==Alchemy.Method.BREW).count());
        equal(6L,AlchemyCatalog.RECIPES.stream().filter(r->r.method()==Alchemy.Method.INFUSE).count());
        equal(11L,AlchemyCatalog.RECIPES.stream().filter(Alchemy.Recipe::splash).count());
        var ids=new HashSet<String>();var allIngredients=new HashSet<String>();var kinds=new HashSet<Alchemy.Kind>();
        for(var r:AlchemyCatalog.RECIPES){
            equal(true,ids.add(r.id()));equal(r,AlchemyCatalog.product(r.id()).orElseThrow());
            r.ingredients().forEach(i->{allIngredients.add(i.item());equal(true,AlchemyCatalog.accepts(i.item()));});
            r.profiles().forEach(p->kinds.add(p.kind()));
        }
        for(var source:HerbalCatalog.SOURCES)equal(true,allIngredients.contains(source.powder())||allIngredients.contains(source.extract()));
        equal(Set.of(Alchemy.Kind.values()),kinds);
        for(var i:allIngredients)if(i.startsWith("rpg_core:")&&!i.startsWith("rpg_core:herb_")&&!ids.contains(i))
            equal(true,MaterialCatalog.ITEMS.contains(i.substring(9)));
        equal(false,AlchemyCatalog.accepts("minecraft:glass_bottle"));equal(false,AlchemyCatalog.accepts("rpg_core:basil"));
    }
    private static void alchemyAll(Alchemy.Settings s){
        for(var r:AlchemyCatalog.RECIPES){
            var p=ap(s,r,ainputs(r,5000),false);
            equal(r.id(),p.batch().recipe());equal(0,p.batch().quality()%500);
            equal(r.ingredients().stream().mapToInt(Alchemy.Ingredient::count).sum(),p.consumed().stream().mapToInt(Integer::intValue).sum());
            equal(r.profiles().size(),r.effects(p.batch().quality()).size());
        }
    }
    private static void alchemyMissing(Alchemy.Settings s){
        for(var r:AlchemyCatalog.RECIPES){
            var correct=ainputs(r,5000);
            for(int i=0;i<r.ingredients().size();i++){
                var absent=new ArrayList<>(correct);absent.set(i,null);
                equal(Alchemy.Status.MISSING_INGREDIENTS,Alchemy.advise(s,alchemySkill(false),r,absent).status());
                absent.set(i,ai("minecraft:dirt",64,10000));
                equal(Alchemy.Status.MISSING_INGREDIENTS,Alchemy.advise(s,alchemySkill(true),r,absent).status());
            }
        }
    }
    private static void alchemyAllocation(Alchemy.Settings s){
        var r=ar("potion_restoration");
        var a=ap(s,r,ainputs(ai("rpg_core:herb_sweet_berries_powder",4,5000),ai("rpg_core:herb_basil_extract",3,5000),ai("rpg_core:herb_garlic_powder",1,10000)),false);
        equal(List.of(1,1,0,0),a.consumed());equal(ap(s,r,ainputs(r,5000),false).batch(),a.batch());
        var doublePowder=new Alchemy.Recipe("rpg_core:test_potion","Test",Alchemy.Method.BREW,List.of(
                new Alchemy.Ingredient("rpg_core:herb_basil_extract","Extract",1,true),
                new Alchemy.Ingredient("rpg_core:herb_sweet_berries_powder","Powder",2,true)),0x123456,List.of(new Alchemy.Profile(Alchemy.Kind.HEALING,0,0,7500)),null);
        var mixed=ap(s,doublePowder,ainputs(ai("rpg_core:herb_basil_extract",1,5000),ai("rpg_core:herb_sweet_berries_powder",1,0),ai("rpg_core:herb_sweet_berries_powder",1,10000)),false);
        equal(List.of(1,1,1,0),mixed.consumed());equal(ap(s,doublePowder,ainputs(doublePowder,5000),false).batch(),mixed.batch());
        equal(Alchemy.Status.UNAVAILABLE,Alchemy.advise(s,alchemySkill(false),r,List.of()).status());
    }
    private static void alchemyContainers(){
        for(var r:AlchemyCatalog.RECIPES){
            int count=r.ingredients().stream().filter(i->HerbalCatalog.product(i.item()).map(h->h.method()==Herbalism.Method.EXTRACT).orElse(false)).mapToInt(Alchemy.Ingredient::count).sum();
            equal(r.splash()?0:1+r.returnedBottles(),count);
            if(r.method()==Alchemy.Method.INFUSE)equal(1,r.returnedBottles());else equal(0,r.returnedBottles());
            equal(false,r.ingredients().stream().anyMatch(i->i.item().equals("minecraft:glass_bottle")||i.item().equals("minecraft:water_bucket")));
        }
    }
    private static void alchemyQuality(Alchemy.Settings s){
        for(var r:AlchemyCatalog.RECIPES)if(!r.splash()){
            var low=ap(s,r,ainputs(r,0),false).batch();var rich=ap(s,r,ainputs(r,10000),false).batch();var high=ap(s,r,ainputs(r,10000),true).batch();
            equal(true,rich.quality()>low.quality());equal(true,high.quality()>rich.quality());equal(10000,high.quality());
            equal(ap(s,r,ainputs(r,-1),false).batch(),ap(s,r,ainputs(r,s.ungradedQuality()),false).batch());
        }
        var infusion=ar("potion_leyfarer");
        var lowGem=ainputs(infusion,8000);lowGem.set(2,ai("rpg_core:ley_crystal",1,0));
        equal(true,ap(s,infusion,ainputs(infusion,8000),true).batch().quality()>ap(s,infusion,lowGem,true).batch().quality());
    }
    private static void alchemyEffects(){
        for(var r:AlchemyCatalog.RECIPES)for(var p:r.profiles()){
            int lastTicks=0,lastAmp=0;
            for(int q=0;q<=10000;q+=500){
                var e=p.at(q);equal(e,p.at(q));equal(true,e.durationTicks()>=lastTicks&&e.amplifier()>=lastAmp);
                equal(p.kind().instant()?1:20*(p.minimumSeconds()+(p.maximumSeconds()-p.minimumSeconds())*q/10000),e.durationTicks());
                equal(p.rankTwoQuality()>=0&&q>=p.rankTwoQuality()?1:0,e.amplifier());
                lastTicks=e.durationTicks();lastAmp=e.amplifier();
            }
        }
    }
    private static void alchemyEffectKinds(){
        var heal=ar("potion_restoration").profiles().getFirst();
        equal(1,heal.at(0).durationTicks());equal(0,heal.at(7000).amplifier());equal(1,heal.at(7500).amplifier());
        equal(1,ar("potion_ruin").effects(10000).getFirst().durationTicks());
        for(var r:AlchemyCatalog.RECIPES)for(var p:r.profiles())if(!p.kind().scalable())equal(0,p.at(10000).amplifier());
        var frost=ar("potion_frostguard").profiles().getFirst();equal(2000,EnchantedCuisine.wardReduction(frost.at(0).amplifier()));
        equal(3000,EnchantedCuisine.wardReduction(frost.at(10000).amplifier()));
        var ley=ar("potion_ward").profiles().getFirst();equal(3000,EnchantedCuisine.wardReduction(ley.at(10000).amplifier()));
    }
    private static void alchemySplash(Alchemy.Settings s){
        for(var r:AlchemyCatalog.RECIPES)if(r.splash()){
            var source=AlchemyCatalog.product(r.sourcePotion()).orElseThrow();equal(false,source.splash());equal(source.profiles(),r.profiles());equal(source.color(),r.color());
            for(int q=0;q<=10000;q+=500){
                var in=ainputs(ai(source.id(),1,q),ai("gunpowder",1,10000));
                var a=ap(s,r,in,false);var b=ap(s,r,in,true);equal(a,b);equal(q,a.batch().quality());
                equal(source.effects(q),r.effects(a.batch().quality()));
            }
            equal(0,ap(s,r,ainputs(ai(source.id(),1,-1),ai("gunpowder",1,10000)),true).batch().quality());
        }
    }
    private static void alchemyInfusions(Alchemy.Settings s){
        for(var r:AlchemyCatalog.RECIPES)if(r.method()==Alchemy.Method.INFUSE){
            equal(2,r.profiles().size());equal(3,r.ingredients().size());equal(true,r.ingredients().get(2).graded());
            var i1=r.ingredients().getFirst();var i2=r.ingredients().get(1);equal(false,i1.item().equals(i2.item()));
            equal(true,i1.item().endsWith("_extract")&&i2.item().endsWith("_extract"));
            equal(1,r.returnedBottles());
            var wrong=ainputs(r,6000);wrong.set(0,ai(i2.item(),2,10000));wrong.set(1,null);
            equal(Alchemy.Status.MISSING_INGREDIENTS,Alchemy.advise(s,alchemySkill(true),r,wrong).status());
        }
    }
    private static void alchemyChain(Alchemy.Settings s,Herbalism.Settings herbal){
        var source=HerbalCatalog.raw("rpg_core:moonleaf").orElseThrow();
        var p=HerbalCatalog.product(source.powder()).orElseThrow();var e=HerbalCatalog.product(source.extract()).orElseThrow();
        var low=hp(herbal,p,herbInputs(p,1000),false).batch();var high=hp(herbal,p,herbInputs(p,10000),true).batch();
        var le=hp(herbal,e,herbInputs(e,low.quality()),false).batch();var he=hp(herbal,e,herbInputs(e,high.quality()),true).batch();
        var r=ar("potion_moonsight");var in=ainputs(r,5000);in.set(0,ai(source.extract(),1,le.quality()));var lowPotion=ap(s,r,in,false).batch();
        in.set(0,ai(source.extract(),1,he.quality()));var highPotion=ap(s,r,in,true).batch();
        equal(true,highPotion.quality()>lowPotion.quality());equal(true,r.effects(highPotion.quality()).getFirst().durationTicks()>r.effects(lowPotion.quality()).getFirst().durationTicks());
        var restored=new Alchemy.Batch(highPotion.recipe(),highPotion.quality());equal(r.effects(highPotion.quality()),r.effects(restored.quality()));
    }
    private static void alchemyInvalid()throws Exception{
        expect(IllegalArgumentException.class,()->new Alchemy.Profile(Alchemy.Kind.NIGHT_VISION,5,10,7500));
        expect(IllegalArgumentException.class,()->new Alchemy.Profile(Alchemy.Kind.HEALING,1,10,7500));
        expect(IllegalArgumentException.class,()->new Alchemy.Profile(Alchemy.Kind.POISON,10,601,7500));
        expect(IllegalArgumentException.class,()->new Alchemy.Profile(Alchemy.Kind.POISON,20,10,-1));
        expect(IllegalArgumentException.class,()->new Alchemy.Profile(Alchemy.Kind.HEALING,0,0,3000));
        expect(IllegalArgumentException.class,()->new Alchemy.Batch("rpg_core:potion_test",5501));
        expect(IllegalArgumentException.class,()->new Alchemy.Batch("rpg_core:potion_test",10500));
        var extract=new Alchemy.Ingredient("rpg_core:herb_basil_extract","Basil extract",1,true);
        var powder=new Alchemy.Ingredient("rpg_core:herb_sweet_berries_powder","Sweet berry powder",1,true);
        var effect=new Alchemy.Profile(Alchemy.Kind.HEALING,0,0,7500);
        expect(IllegalArgumentException.class,()->new Alchemy.Recipe("rpg_core:potion_test","Test",Alchemy.Method.BREW,List.of(powder),0,List.of(effect),null));
        expect(IllegalArgumentException.class,()->new Alchemy.Recipe("rpg_core:potion_test","Test",Alchemy.Method.BREW,List.of(extract,extract),0,List.of(effect),null));
        expect(IllegalArgumentException.class,()->new Alchemy.Recipe("rpg_core:potion_test","Test",Alchemy.Method.BREW,List.of(extract,powder),0,List.of(effect,effect),null));
        expect(IllegalArgumentException.class,()->new Alchemy.Recipe("rpg_core:potion_test","Test",Alchemy.Method.BREW,List.of(extract,powder,new Alchemy.Ingredient("minecraft:glass_bottle","Bottle",1,false)),0,List.of(effect),null));
        expect(IllegalArgumentException.class,()->new Alchemy.Recipe("rpg_core:potion_test","Test",Alchemy.Method.SPLASH,List.of(extract,powder),0,List.of(effect),null));
    }
    private static void alchemySettings(Alchemy.Settings settings,Path defaults)throws Exception{
        equal(Alchemy.Settings.defaults(),settings);String raw=Files.readString(defaults.resolveSibling("rpg_alchemy.rules"));
        for(String bad:List.of(raw.replace("enabled true","enabled yes"),raw.replace("version 1","version 2"),raw.replace("skill_weight 3500","skill_weight 4000"),raw.replace("ungraded_quality 5000","ungraded_quality -1"),raw+"enabled true\n",raw+"unknown 1\n"))
            expect(IOException.class,()->Alchemy.Settings.parse(new StringReader(bad)));
    }
    private static void alchemyParity(Alchemy.Settings s)throws Exception{
        var player=UUID.randomUUID();var npc=UUID.randomUUID();var store=new ProgressionStore();
        for(var method:Alchemy.Method.values()){
            equal(true,Alchemy.enabled(rules,s,method.action()));store.award(player,rules,method.action());store.award(npc,rules,method.action());
        }
        equal(store.snapshot(player),store.snapshot(npc));equal(32L,store.totalXp(player,Alchemy.TRACK));
        equal(0L,store.totalXp(player,Herbalism.TRACK));equal(0L,store.totalXp(player,Cooking.TRACK));
        for(var r:AlchemyCatalog.RECIPES){
            var a=Alchemy.advise(s,store.progress(player,rules,Alchemy.TRACK),r,ainputs(r,7500));
            var b=Alchemy.advise(s,store.progress(npc,rules,Alchemy.TRACK),r,ainputs(r,7500));equal(a,b);
        }
        equal(32L,store.totalXp(player,Alchemy.TRACK));
        store.award(player,rules,Herbalism.Method.PREPARE.action());equal(32L,store.totalXp(player,Alchemy.TRACK));
        var data=new ByteArrayOutputStream();store.write(data);var restored=ProgressionStore.read(new ByteArrayInputStream(data.toByteArray()));
        equal(store.snapshot(player),restored.snapshot(player));equal(store.snapshot(npc),restored.snapshot(npc));
    }
    private static void alchemyDisabled(Alchemy.Settings s)throws Exception{
        var noBrew=parse(String.join("\n",currentDefaults.lines().filter(l->!l.startsWith("action "+Alchemy.Method.BREW.action()+" ")).toList()));
        equal(false,Alchemy.enabled(noBrew,s,Alchemy.Method.BREW.action()));equal(true,Alchemy.enabled(noBrew,s,Alchemy.Method.INFUSE.action()));
        var disabled=new Alchemy.Settings(false,5000,1000,5500,3500);var r=ar("potion_restoration");
        equal(false,Alchemy.enabled(rules,disabled,Alchemy.Method.BREW.action()));
        equal(Alchemy.Status.DISABLED,Alchemy.advise(disabled,alchemySkill(false),r,ainputs(r,5000)).status());
        equal(Alchemy.Status.DISABLED,Alchemy.advise(s,null,r,ainputs(r,5000)).status());
        equal(Alchemy.Status.DISABLED,Alchemy.advise(s,herbSkill(false),r,ainputs(r,5000)).status());
    }
    private static void alchemyMigration()throws Exception{
        String marker="# Phase 2.14 alchemy;";
        String previous=currentDefaults.substring(0,currentDefaults.indexOf(marker))+"\ntrack skill rpg_core:alchemy 50 4000 600 28\naction rpg_core:brew_potion rpg_core:alchemy=13\n";
        Path dir=Files.createTempDirectory("alchemy-migration"),file=dir.resolve("progression.rules");
        try{
            Files.writeString(file,previous);var old=parse(previous);var store=new ProgressionStore();var who=UUID.randomUUID();
            store.award(who,old,Alchemy.Method.BREW.action());equal(true,RulesFileUpgrade.enableAlchemy(file,currentDefaults));
            var upgraded=parse(Files.readString(file));equal(13L,upgraded.awardsFor(Alchemy.Method.BREW.action()).get(Alchemy.TRACK));
            equal(50,upgraded.track(Alchemy.TRACK).maxLevel());equal(13L,store.totalXp(who,Alchemy.TRACK));
            equal(previous,Files.readString(dir.resolve("progression.rules.pre-alchemy.bak")));
            for(String action:Alchemy.ACTIONS)equal(true,Alchemy.enabled(upgraded,Alchemy.Settings.defaults(),action));
            String removed=String.join("\n",Files.readString(file).lines().filter(l->!l.startsWith("action "+Alchemy.Method.INFUSE.action()+" ")).toList());
            Files.writeString(file,removed);equal(false,RulesFileUpgrade.enableAlchemy(file,currentDefaults));equal(removed,Files.readString(file));
            Files.writeString(file,currentDefaults.substring(0,currentDefaults.indexOf(marker)));equal(true,RulesFileUpgrade.enableAlchemy(file,currentDefaults));
            var noHerbal=currentDefaults.substring(0,currentDefaults.indexOf("# Phase 2.13 herbalism"));
            Files.writeString(file,noHerbal);equal(false,RulesFileUpgrade.enableAlchemy(file,currentDefaults));equal(noHerbal,Files.readString(file));
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir.resolve("progression.rules.pre-alchemy.bak"));Files.deleteIfExists(dir);}
    }
    private static void alchemyAssets(Path resources)throws Exception{
        Path a=resources.resolve("assets/rpg_core"),d=resources.resolve("data/rpg_core");var seen=new HashSet<String>();
        String all=Files.readString(d.resolve("tags/item/alchemy_potions.json")),drinks=Files.readString(d.resolve("tags/item/alchemy_drinkables.json")),
                splash=Files.readString(d.resolve("tags/item/alchemy_splash.json")),infusion=Files.readString(d.resolve("tags/item/alchemy_infusions.json")),
                catalysts=Files.readString(d.resolve("tags/item/alchemy_catalysts.json")),lang=Files.readString(a.resolve("lang/en_us.json"));
        for(var r:AlchemyCatalog.RECIPES){
            String name=r.id().substring(9);var png=a.resolve("textures/item/"+name+".png");
            equal(true,Files.size(png)>80);equal(true,seen.add(java.util.Base64.getEncoder().encodeToString(Files.readAllBytes(png))));
            equal(true,Files.readString(a.resolve("models/item/"+name+".json")).contains("rpg_core:item/"+name));
            equal(true,all.contains("\""+r.id()+"\""));equal(!r.splash(),drinks.contains("\""+r.id()+"\""));
            equal(r.splash(),splash.contains("\""+r.id()+"\""));equal(r.method()==Alchemy.Method.INFUSE,infusion.contains("\""+r.id()+"\""));
            equal(true,lang.contains("item.rpg_core."+name));
            if(!r.splash())for(var i:r.ingredients())if(!i.item().startsWith("rpg_core:herb_"))equal(true,catalysts.contains("\""+i.item()+"\""));
        }
        equal(true,Files.exists(a.resolve("blockstates/alchemy_table.json")));equal(true,Files.exists(d.resolve("recipe/alchemy_table.json")));
        equal(true,Files.exists(d.resolve("loot_table/blocks/alchemy_table.json")));
        for(String face:List.of("top","side","front"))equal(true,Files.size(a.resolve("textures/block/alchemy_table_"+face+".png"))>80);
        equal(true,Files.readString(d.resolve("tags/entity_type/alchemy_actors.json")).contains("minecraft:villager"));
        equal(true,Files.readString(resources.resolve("data/minecraft/tags/block/mineable/pickaxe.json")).contains("rpg_core:alchemy_table"));
    }

    private static void npcJobCatalog(){
        for(var r:CookingCatalog.RECIPES)equal(true,NpcWork.validJob(NpcWork.Job.COOKING,r.id()));
        for(var r:HerbalCatalog.RECIPES)equal(true,NpcWork.validJob(NpcWork.Job.HERBAL_PREP,r.id()));
        for(var r:AlchemyCatalog.RECIPES)equal(true,NpcWork.validJob(NpcWork.Job.ALCHEMY,r.id()));
        for(var op:Woodworking.Operation.values())equal(true,NpcWork.validJob(NpcWork.Job.WOODWORKING,op.name()));
        equal(true,NpcWork.validJob(NpcWork.Job.FARMING,"minecraft:wheat_seeds"));
        equal(true,NpcWork.validJob(NpcWork.Job.MINING,"minecraft:stone"));
        equal(true,NpcWork.validJob(NpcWork.Job.GUARD,"-"));
    }
    private static void npcInvalidJob(){
        equal(false,NpcWork.validJob(NpcWork.Job.ALCHEMY,"rpg_core:not_real"));
        equal(false,NpcWork.validJob(NpcWork.Job.MINING,"*"));
        equal(false,NpcWork.validJob(NpcWork.Job.FARMING,"minecraft:stone"));
        equal(false,NpcWork.validJob(NpcWork.Job.SMITHING,"iron:INVALID"));
        equal(false,NpcWork.validJob(NpcWork.Job.GUARD,"minecraft:player"));
        equal(false,NpcWork.validJob(null,"-"));
    }
    private static void npcPriorities(){
        var t=NpcWork.Task.class;
        equal(NpcWork.Task.PAUSED,NpcWork.next(true,true,true,true,true,true,true,true,true));
        equal(NpcWork.Task.DEFEND,NpcWork.next(false,true,true,true,true,true,true,true,true));
        equal(NpcWork.Task.RECOVER,NpcWork.next(false,false,true,true,true,true,true,true,true));
        equal(NpcWork.Task.DELIVER,NpcWork.next(false,false,false,false,true,true,true,true,false));
        equal(NpcWork.Task.COLLECT,NpcWork.next(false,false,false,false,true,false,true,true,true));
        equal(NpcWork.Task.WORK,NpcWork.next(false,false,false,false,false,false,false,true,true));
        equal(NpcWork.Task.REST,NpcWork.next(false,false,false,false,false,false,false,true,false));
    }
    private static void npcRotation()throws Exception{
        equal(0,NpcWork.nextOrder(0,1,10,1000,false));
        equal(0,NpcWork.nextOrder(0,3,3,199,false));
        equal(1,NpcWork.nextOrder(0,3,4,0,false));
        equal(0,NpcWork.nextOrder(2,3,0,200,false));
        equal(2,NpcWork.nextOrder(1,3,1,0,true));
        expect(IllegalArgumentException.class,()->NpcWork.nextOrder(2,2,0,0,false));
    }
    private static void npcTargets(){
        var p=new NpcWork.Point(0,0,0);var good=new NpcWork.Point(1,0,0);
        var candidates=List.of(new NpcWork.Candidate(good,true,true,false),new NpcWork.Candidate(p,true,false,false),
                new NpcWork.Candidate(new NpcWork.Point(0,1,0),true,true,true),new NpcWork.Candidate(new NpcWork.Point(0,0,1),false,true,false),
                new NpcWork.Candidate(new NpcWork.Point(7,0,0),true,true,false));
        equal(List.of(good),NpcWork.rank(p,p,candidates));
    }
    private static void npcTargetOrder(){
        var p=new NpcWork.Point(0,0,0);var candidates=new ArrayList<NpcWork.Candidate>();
        for(int x=-3;x<=3;x++)candidates.add(new NpcWork.Candidate(new NpcWork.Point(x,0,0),true,true,false));
        var expected=List.of(p,new NpcWork.Point(-1,0,0),new NpcWork.Point(1,0,0),new NpcWork.Point(-2,0,0));
        equal(expected,NpcWork.rank(p,p,candidates));Collections.reverse(candidates);equal(expected,NpcWork.rank(p,p,candidates));
    }
    private static NpcWork.Need npcNeed(String id,int n){return new NpcWork.Need(Set.of(id),n);}
    private static void npcSplit(){
        var source=List.of(new NpcWork.Stack(0,"minecraft:wheat",1),new NpcWork.Stack(3,"minecraft:wheat",2),new NpcWork.Stack(4,"minecraft:egg",1));
        var moves=NpcWork.allocate(source,List.of(npcNeed("minecraft:wheat",3)),4).orElseThrow();
        equal(3,moves.stream().mapToInt(NpcWork.Move::count).sum());equal(Set.of(0,3),moves.stream().map(NpcWork.Move::from).collect(java.util.stream.Collectors.toSet()));
        equal(2,moves.size());equal(1,source.get(0).count());
    }
    private static void npcAlternatives(){
        var src=List.of(new NpcWork.Stack(0,"minecraft:wheat",1),new NpcWork.Stack(1,"minecraft:egg",1));
        var need=List.of(new NpcWork.Need(Set.of("minecraft:wheat","minecraft:egg"),1),npcNeed("minecraft:wheat",1));
        var moves=NpcWork.allocate(src,need,2).orElseThrow();
        equal(2,moves.stream().mapToInt(NpcWork.Move::count).sum());
    }
    private static void npcReject(){
        var src=List.of(new NpcWork.Stack(0,"minecraft:wheat",1),new NpcWork.Stack(1,"minecraft:wheat",1));
        equal(true,NpcWork.allocate(src,List.of(npcNeed("minecraft:wheat",3)),4).isEmpty());
        equal(true,NpcWork.allocate(src,List.of(npcNeed("minecraft:wheat",2)),1).isEmpty());
        equal(true,NpcWork.allocate(List.of(src.get(0),src.get(0)),List.of(npcNeed("minecraft:wheat",2)),2).isEmpty());
        equal(true,NpcWork.allocate(src,List.of(npcNeed("minecraft:egg",1)),4).isEmpty());
    }
    private static void npcLargeStack(){
        var src=List.of(new NpcWork.Stack(0,"minecraft:wheat",1),new NpcWork.Stack(5,"minecraft:wheat",10));
        equal(List.of(new NpcWork.Move(5,0,2)),NpcWork.allocate(src,List.of(npcNeed("minecraft:wheat",2)),1).orElseThrow());
    }
    private static void npcRecipes(){
        for(var r:CookingCatalog.RECIPES){
            var needs=r.ingredients().stream().map(i->new NpcWork.Need(Set.copyOf(i.ids()),i.count())).toList();npcExact(needs,Cooking.INPUTS);
        }
        for(var r:HerbalCatalog.RECIPES)npcExact(r.ingredients().stream().map(i->npcNeed(i.item(),i.count())).toList(),Herbalism.INPUTS);
        for(var r:AlchemyCatalog.RECIPES)npcExact(r.ingredients().stream().map(i->npcNeed(i.item(),i.count())).toList(),Alchemy.INPUTS);
    }
    private static void npcExact(List<NpcWork.Need> needs,int slots){
        var source=new ArrayList<NpcWork.Stack>();for(var n:needs)source.add(new NpcWork.Stack(source.size(),n.ids().stream().sorted().findFirst().orElseThrow(),n.count()));
        var moves=NpcWork.allocate(source,needs,slots).orElseThrow();
        equal(needs.stream().mapToInt(NpcWork.Need::count).sum(),moves.stream().mapToInt(NpcWork.Move::count).sum());
        for(var m:moves)if(m.count()>source.get(m.from()).count())throw new AssertionError("NPC input duplication");
    }
    private static void npcHarvest(){
        double slow=NpcWork.miningProgress(3,4,5000),fast=NpcWork.miningProgress(3,4,10000);
        if(!(slow>0&&fast>slow&&fast<1))throw new AssertionError("Skill should change completed mining rate");
        equal(0.0,NpcWork.miningProgress(-1,4,10000));equal(0.0,NpcWork.miningProgress(1,0,10000));
        equal(1.0,NpcWork.miningProgress(0,1,10000));
    }
    private static void npcBounds(){
        equal(845,NpcWork.MAX_CANDIDATES);equal(27,NpcWork.PACK);equal(18,NpcWork.SUPPLIES);equal(8,NpcWork.MAX_ORDERS);
        var p=new NpcWork.Point(0,0,0);equal(true,new NpcWork.Point(6,2,-6).inArea(p));equal(false,new NpcWork.Point(6,3,-6).inArea(p));
    }
    private static void npcSmith(){
        equal(true,NpcWork.validJob(NpcWork.Job.SMITHING,"iron:PICKAXE"));
        for(var op:Smithing.Operation.values())equal(true,NpcWork.validJob(NpcWork.Job.SMITHING,"op:"+op.name()));
        equal(false,NpcWork.validJob(NpcWork.Job.SMITHING,"notreal:PICKAXE"));
    }

    private static void test(String name, Checked action) throws Exception {
        action.run();
        passed++;
        System.out.println("PASS: " + name);
    }
    private static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) throw new AssertionError("Expected " + expected + ", got " + actual);
    }
    private static void expect(Class<? extends Throwable> type, Checked action) throws Exception {
        try { action.run(); }
        catch (Throwable ex) {
            if (type.isInstance(ex)) return;
            throw new AssertionError("Expected " + type + ", got " + ex, ex);
        }
        throw new AssertionError("Expected " + type.getName());
    }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
}
