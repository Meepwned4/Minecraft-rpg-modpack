# Minecraft RPG Modpack

An original, lightweight, deep RPG built on Minecraft Java Edition. Players and
NPCs develop under the same rules; a party of companions can eventually form an
organic, growing settlement. This repository starts with the shared RPG Core,
rather than a collection of competing progression mods.

**Status:** Phase 1 foundation passed. Phase 2.1 real mining and XP reload were
observed on Steam Deck. Phase 2.2 added stone training, character progression
UI and award HUD. Phase 2.3 expands Mining to 54 vanilla block types.
Phase 2.3.1 permits blocks placed in Creative to train when later mined normally.
Phase 2.3.2 adds structure-resource salvage, for 340 eligible vanilla block types.
Phase 2.3.3 makes Salvaging a distinct skill and splits manufactured-block rewards.
Phase 2.3.4 combines all recent XP into a single notification.
Phase 2.3.5 keeps rows fixed throughout an active notification.
Phase 2.4.1 adds configurable soft pickaxe speed penalties and server-synchronized tooltips.
Phase 2.4.2 adds a Mining proficiency tab, clearer tooltips, next-improvement levels and a server diagnostic.
Phase 2.4.3 adds configurable, deterministic extra wear on confirmed natural-block harvests.
Phase 2.4.4 adds selectable extraction techniques; Phase 2.4.4a makes technique familiarity hidden and continuous instead of a separate skill.
Phase 2.4.5 adds deterministic, server-side geological deposit profiles. Phase 2.4.5a adds geological and magical environmental effects.
Phase 2.4.6 adds retained material quality on recovered primary resources and a material-quality tooltip.
Phase 2.4.7 adds real secondary trace recovery with persistent claims and fractional carry.
Phase 2.4.8 adds bounded environmental extraction hazards. Phase 2.5 adds playable Prospecting with a Survey Lens and a persistent observation journal.
Phase 2.6 adds the complete 62-material catalog, new ore generation, original art, starter smelting/alloy recipes, and material identity/environmental traits.
Phase 2.7 adds playable Woodcutting/Forestry: renewable timber harvesting, 10 species, axe proficiency,
wear, timber quality, bark and resin, recipes and a Forestry tab.
The user reported the preceding combined Mining/catalog update was good (individual acceptance cases were not logged).
Phase 2.5a (after 2.7) revises Prospecting following user feedback: sample natural rock
for live nearby trace, distance and directional clues rather than requiring exposed ore.
Phase 2.5b removes directional clues from novice field surveys so beginners must compare samples.
Phase 2.5c simplifies all player and NPC survey readouts to estimated trace percentages and level-appropriate coarse bearings, with no shown distance bands or scan statistics; 292/292 standalone tests pass.
Phase 2.7a adds six naturally generating magical tree species, renewable saplings, distinct resin yields, and original pixel art. Phase 2.7b improves their growth with 18 irregular, species-specific crown forms chosen at random.
Phase 2.8 adds a dedicated Woodworking Bench with eight operations, four tools,
16 species-specific component families and functional bows with crafted durability.
Phase 2.9 adds Smithing. Phase 2.9a adds progressive, portable workpieces and shared player/NPC order planning. Phase 2.9b adds casting, heat treatment, armor, and shields. Phase 2.9c expands forge smelting to all 19 raw metals, 55 metal ore block variants and ancient debris, with bounded batches and shared player/NPC practice. Phase 2.9d supports separately graded and heated metal in three anvil slots and split-stock forge heating. 300/300 standalone tests pass. Phase 2.10 activates all six combat skills, linked practice awards, bounded damage/defense proficiency, and shared NPC combat participation. Phase 2.11 activates Farming with cultivation, persistent soil and seed inheritance. Phase 2.12 adds Cooking, a kitchen station, 60 actual recipe actions, graded meal properties and shared NPC preparation. Phase 2.12a expands Cooking with twelve enchanted meals using all six arcane crops, including actual quality-scaled status effects and two new defensive wards. Phase 2.13 adds Herbalism, wild herb gathering and identification, a grade-aware herbalist table, 49 preparations, and usable field remedies. Phase 2.14 adds Alchemy: an actual brewing table, 28 distinct drinkable potions and elixirs, 11 splash conversions, and grade-scaled native effects. Phase 3.1 begins actual persistent NPC workers and autonomous standing-order execution using existing skill adapters; 289/289 standalone engine tests pass. Full Minecraft compilation and runtime verification remain pending. Phase 3.1.1 addresses the two Steam Deck compiler diagnostics: an ambiguous FarmingActions LevelEvent import and shadowed ClientSkills workpiece tooltip variable; full build confirmation is pending. The character sheet opened and displayed skill data on Steam Deck (user screenshot);
a rendering-order hotfix disables vanilla blur over the custom sheet. Retest the
hotfix and remaining mining cases in-game. The user reported that stable HUD ordering passed; the user reported that proficiency tooltips did not visibly change. The user subsequently confirmed the proficiency readout update in-game. The user confirmed the extra-wear milestone in-game. The user confirmed the extraction styles in-game. The preceding geothermal/material update was reported good by the user; the user later identified that exposed-only Prospecting did not meet their intent. Phase 2.5a corrects that behavior; its in-game acceptance and Phase 2.7 runtime acceptance remain pending.

## Approved design baseline (v0.1)

- Minecraft 1.21.1, NeoForge, Java 21. Target modest hardware, including Steam Deck.
- Classless, practice-based skills and attributes; every skill can be mastered.
  Overall character level is informational only.
- Players and NPCs use the same experience, progression, proficiency, knowledge,
  and crafting rules. NPCs are not fake players; their skills persist even
  when the NPC is unloaded.
- Smooth progression: diminishing rates of advancement rather than obligatory
  quest chains, global tiers, or abrupt equipment gates.
- Unfamiliar equipment normally imposes proficiency penalties; actual tool,
  material, facility and knowledge requirements remain meaningful.
- Skill proficiency and crafting knowledge are separate. Learn by research,
  practice, discoveries, teachers, apprenticeships and experimentation.
- Six provisional crafting quality grades: Crude, Common, Refined, Superior,
  Exceptional, Masterwork. Craftsmanship should affect real item properties.
- Provisional Mining ranks: Novice 1–19, Apprentice 20–39, Journeyman 40–59,
  Expert 60–79, Master 80–99, Grandmaster 100. Ranks describe proficiency,
  not equipment gates. Numerical balance remains tunable.
- Future NPC behavior is deterministic/task-planned, not LLM-based. Companions
  gather, fight, craft, build, cooperate and can establish settlements.
- Future construction uses a curated, progression-aware blueprint library,
  not unrestricted player schematic imports.
- All custom RPG code is independently developed. Project MMO inspires the
  general practice-based concept; its source is not used.

### Planned attributes and 32 skill design targets

| Category | Planned tracks |
| --- | --- |
| Attributes | Strength, Dexterity, Endurance, Perception, Intellect, Willpower |
| Combat | Blades, Heavy Weapons, Polearms, Archery, Unarmed Combat, Defense |
| Gathering | Mining, Prospecting, Salvaging, Woodcutting, Excavation, Farming, Foraging, Fishing, Herbalism |
| Crafting | Smithing, Woodworking, Masonry, Textileworking, Leatherworking, Cooking, Alchemy, Artificing |
| Survival and utility | Athletics, Survival, Medicine, Hunting, Trading, Leadership |
| Optional magic | Spellcasting, Enchanting, Ritualism |

The current alpha exposes sixteen skills and six attributes; all sixteen skills have completed-action adapters. Extraction styles are choices, not additional skills. Mining,
Salvaging and Woodcutting have actual harvest adapters; Prospecting has rock-sample discovery and exposed-deposit assessment adapters. Woodworking and Smithing have dedicated server-authoritative crafting adapters. Smithing also exposes deterministic progressive work, casting, heat treatment, armor construction, and NPC order planning. Blades, Heavy Weapons, Polearms, Archery, Unarmed Combat and Defense use real combat events. Farming uses native ripe harvests, crop selection, quality, soil, and shared NPC actions. Cooking uses validated kitchen operations and quality-aware food. Herbalism uses confirmed wild herb harvests and a dedicated preparation/compound station. Alchemy uses validated brewing, infusion and splash conversion actions. The 32-skill list is a design target, not a promise that each
skill's mechanics are already defined.

## Phase 1 implementation

```
src/main/java/io/github/meepwned4/rpgcore/
  core/      # Standalone Java progression engine and file persistence
  server/    # NeoForge lifecycle integration and authoritative server API
  network/   # Read-only skill snapshot protocol
  client/    # Client-only key mapping and character progression screen
src/main/resources/rpg_core.rules       # Default data-driven definitions
src/test/java/.../CoreTests.java        # Dependency-free regression suite
scripts/test-core.sh                   # Fast offline engine tests
src/smoke/                             # Separate development-only persistence probe
```

The core stores sparse, world-scoped UUID records: players and future NPCs both
use the same registry, ledger, and award function. No entity or Player object
is required. Levels are derived from cached cumulative thresholds; queries do
not mutate state. A validated action grants all linked progression together.
No experience is earned merely through time, profession assignment or client
requests. At the configured maximum level, actions stop adding XP for that
track; other linked tracks may still advance.

Rules are fixed for a running server. At the next start, the server reads
`<world>/rpg_core/progression.rules` (created from bundled defaults on first
start). Configured tracks and action IDs are extensible without changing Java.
This is a world-local rules format for the first alpha; datapack reloading and
third-party adapter discovery are future work. Existing XP is retained even
when a track is temporarily removed or its curve changes.

### Rules format

```text
version 1
track skill rpg_core:mining 100 4000 600 28
track attribute rpg_core:endurance 100 4000 600 28
action rpg_core:mine_ore rpg_core:mining=12 rpg_core:endurance=3
```

A track defines its kind, namespaced ID, level ceiling, base, linear and
quadratic coefficients. The coefficients use hundredths of an XP unit. For
level L, the next level costs round((base + slope*(L-1) +
quadratic*(L-1)^2)/100), using integer half-up rounding. At the default curve,
level 1 to 2 costs 40 XP and level 2 to 3 costs 46 XP. Skill and attribute
curves can be adjusted independently. The ceiling is configurable from 2 to
1000, with 100 the approved default. The action example awards 12 Mining XP
and 3 Endurance XP. These illustrative values are not final gameplay balance.

Each action refers to one or more defined tracks. Unknown directives, duplicate
IDs, invalid curves and unknown track references are rejected at startup.
Use stable namespaced IDs in integrations. Do not rename an existing track
without an explicit migration if its XP should follow the new identifier.

### Server integration API

Future player and NPC adapters must call the **same server-thread API** after
confirming an action succeeded and each actor's contribution:

```java
RpgCoreApi.awardCompletedAction(server, actorUuid, "rpg_core:mine_ore");
Track.Progress progress =
    RpgCoreApi.progress(server, actorUuid, "rpg_core:mining");
```

The core assumes trusted server mods supply stable UUIDs and dispatch
each validated action once. It does not authenticate arbitrary gameplay events,
deduplicate generic repeat submissions, scale XP by difficulty, or track
automated machinery attribution. Phase 2.1 adds a validated mining-only adapter
and scoped, per-dimension harvest deduplication; the other gameplay adapters
remain to be implemented. No network request or client packet is accepted to award XP. Phase 2.2
adds read-only synchronization for the invoking player's configured tracks. NPC IDs stay stable across world loading; no AI behavior
or NPC entity implementation is included in this milestone.

### Persistence

Data lives in `<world>/rpg_core/progression.dat`, independent of dimensions,
player logins and loaded entities. Normal Overworld saves and server shutdown
flush dirty records. The versioned binary format rejects malformed and unknown
versions instead of silently resetting character progress. Writes use a
temporary file, file flush and atomic replacement. Back up the RPG Core
directory with the world; Minecraft and RPG Core saves are not a single atomic
transaction. A crash between normal saves can lose recent XP. The first alpha
rewrites the complete sparse ledger on save; scalability and save-time
profiling for large settlements are required before promising population limits.

## Phase 2.1 — Mining vertical slice

The first actual gameplay adapter listens to successful, uncancelled
NeoForge ore-drop events on the server and confirms removal by the end of the
level tick. It uses the actor-independent `CompletedBlockActions` receipt
batch to reject duplicate notifications for the same block in that batch.
The production award path is still `RpgCoreApi.awardCompletedAction`, the
same API used by future NPCs. Real NPC adapters remain future work.

- Training ore types are defined by the additive block tag
  `rpg_core:training_ores` (vanilla resource-dropping ore blocks).
- A correct pickaxe and actual non-self drops are required. Silk Touch,
  creative/spectator mode, fake players, and empty drops give no XP.
  Ancient debris is excluded for now because it drops itself.
- Eligible ores normally award 12 Mining XP and 3 Endurance XP in the default
  world rules. Fortune does not multiply XP. Rules and level curves are still
  configurable; removing the mining action disables its awards.
- Non-creative ore placements and piston-moved ore positions are conservatively
  excluded using sparse, dimension-local Minecraft SavedData. Positions remain
  excluded, even after the block is gone, unless explicitly cleared by a real
  creative-mode placement of a training block (Phase 2.3.1). No world scans or
  per-block ticking are introduced. Piston behavior itself is unchanged.
- The read-only `/rpgskills` command displays the invoking player's levels
  and XP and logs a diagnostic line for each track. Eligible mining awards
  show an action-bar notification when Mining XP increases.

This is deliberately limited: the placement history starts at installation,
and direct command/world-editor placements or other mods bypassing tracked
events are not authenticated. Provenance uses Minecraft's own normal saving
mechanism, separate from RPG XP data; crash consistency across these files
is not guaranteed. Heavy-scale provenance growth and piston compatibility
still need profiling/testing. Phase 2.2 extends this adapter to natural rock
and provides a richer UI; other skills, attributes' gameplay effects, and real
NPC contribution tracking remain future work.
The shared receipt queue is a short-lived deduplication layer, not a
permanent generic action-ID ledger.

### Phase 2.1 test procedure

Use a fresh normal development world (not the synthetic smoke world).
From Bash:

```bash
set -o pipefail
./gradlew --console=plain build 2>&1 | tee phase2-build.log
./gradlew --console=plain runClient 2>&1 | tee phase2-mining.log
```

Enable cheats for the disposable test world so negative cases can be tested.
Use `/rpgskills` before and after each check:

1. In Survival, mine exactly four naturally generated coal ore blocks using a
   correct pickaxe. Expect Mining 48 XP (level 2), Endurance 12 XP (level 1).
2. In Creative, obtain an ore block, place it by hand, switch to Survival,
   and mine it. As of Phase 2.3.1, expect the normal ore award (+12/+3).
   Place another ore in Survival and verify no XP, including after saving
   and relaunching to test provenance reload.
3. Test a piston-moved placed ore, a Silk Touch harvest, mining with the
   wrong tool, and creative breaking. Each must give zero additional XP.
4. Save and exit. Relaunch the normal client and run `/rpgskills` again.
   The recorded XP must survive reload; upload the logs.

For the second launch, use:

```bash
./gradlew --console=plain runClient 2>&1 | tee phase2-reload.log
```

## Phase 2.2 — Mining depth and character progression screen

Keep mining as the active milestone before adding more gameplay adapters.

### Mining

- Naturally generated stone, deepslate, granite, diorite, andesite, tuff, and
  calcite are defined by the additive `rpg_core:training_rocks` block tag.
  They award 4 Mining XP and 1 Endurance XP by default. Ores still award 12
  Mining XP and 3 Endurance XP. Ore takes precedence if a block is in both tags.
- All eligible blocks must be harvested in Survival/Adventure by a real player
  using a correct pickaxe with nonempty drops, then confirmed removed at the
  end of the tick. Ore still requires non-self drops; naturally generated
  rock may drop itself. Silk Touch ore is excluded; Silk Touch natural rock
  can train once. Fortune does not multiply XP.
- The original SavedData name is preserved. The same exclusion mechanism now
  records placed training rock, piston-moved training blocks, and positions
  where the fluid-placement event creates training rock (e.g. stone generators).
  Previously excluded positions stay excluded unless a real creative player
  explicitly places a training block there (Phase 2.3.1). No chunk or world scans.
  Old placements/constructed stone from before this update and untracked
  direct mod/command placements are not distinguishable from natural rock.
- XP feedback uses the top-right RPG award HUD described below, replacing
  the original action-bar text and chat level-up messages.
  Levels remain practice-based; no new tool locks or mining speed modifiers.

Construction is no longer a standalone skill: ordinary block placement is
not a meaningful measure of craftsmanship, and counting it would reward
repetitive placement and demolition. Building remains a normal player and
future NPC activity; specific material and structural competencies can live
in Woodworking, Masonry, and Artificing, without requiring a blueprint for
every player-built structure. This does not implement those skills yet.

Existing worlds automatically retire the unmodified Construction placeholder
track and its unused build_component action, with a
`progression.rules.pre-construction-removal.bak` backup. Any historic
Construction XP remains stored in the ledger but is not displayed or earned
under the stock rules. Customized Construction definitions or dependent
actions are retained and reported at startup, rather than silently removing
custom rules.

Existing worlds keep their own rules and XP file. On startup, the exact
unmodified pre-Phase-2.2 default rules are upgraded automatically (with a
`progression.rules.pre-phase2.2.bak` backup). Existing XP is untouched.
The upgrade only matches the legacy stock template and cannot overwrite
custom rules. Each world logs its exact rules path plus whether stone training
is enabled, under `RPG_CORE_RULES` in the client/server log.

To enable rock training in an **existing** world with customized rules,
quit Minecraft completely, back up the world's
`rpg_core/progression.rules`, and add this single action line if absent
(assuming the Mining and Endurance tracks are still configured):

```text
action rpg_core:mine_stone rpg_core:mining=4 rpg_core:endurance=1
```

Do not replace the entire rules file or delete `progression.dat`. Fresh
worlds have the new action by default. Custom worlds can change its XP or
omit it to disable rock training. After an automatic upgrade, keep the
migration comment if removing that action so the world is not treated as a
legacy stock configuration.

### Character progression screen

Press **K** in the world to open the character sheet. The key can be rebound
under Options > Controls > Key Binds > RPG Core. Close with Done or Escape.
The Skills and Attributes tabs show all currently configured tracks, even at
level 1 with zero XP. Each card shows level, lifetime XP, XP remaining to the
next level, and a within-level progress bar; hover for the exact numerator,
denominator, and level cap. Mastered tracks show a full bar. Pagination adapts
to window size and GUI scale; the screen does not pause the world.

On open and while the screen is open (once per second), the client sends an
empty read request. The server derives the actor from the connection, rate
limits responses, and returns a bounded immutable snapshot of the world's
configured tracks. No UUID, XP amount, award action, or write command is
accepted from the client. Only the current screen holds a snapshot; reopening
it fetches fresh authoritative data. `/rpgskills` remains a read-only diagnostic.
The client screen is separated from dedicated-server classloading.

### Top-right XP notification HUD

A compact, dark RPG card appears at the top right when a real online player
earns positive XP through the shared server API. It shows each awarded skill
or attribute's exact gain, current level, progress bar, and XP to the next
level or mastery. A level-up is highlighted for five seconds. Normal notices
fade after 3.5 seconds without new awards. As of Phase 2.3.4, all gains during
the active notification window coalesce into a single card, even across
unrelated primary tracks. As of Phase 2.3.5, the first notice defines the
initial row order; existing rows update in place, and newly gained tracks
are appended at the bottom in award order.
Up to three rows are visible (fewer at large GUI scales), with an overflow
count for additional tracks. The HUD respects F1, does not appear over menus,
and clears on login or logout. No reward is inferred from client activity.

The server sends the actual nonzero applied deltas and resulting progress
after committing the action to the ledger. This adds only a server-to-client
packet, with at most 64 linked tracks. Network protocol version 2 requires
matching updated clients and servers. No XP write endpoint is introduced.
The pure Java award-feed model tests aggregation, expiration, level-up
feedback, stable row ordering, and single-card accumulation. Real NPC progression uses the same shared
award API without requiring a client.

### Phase 2.2 acceptance test

1. Start from the updated development branch and run `./gradlew build`.
   Expect the expanded 33/33 core tests to pass. Run the normal client and open
   the same world; keep a backup before changing existing rules.
2. Press K. Verify the Skills/Attributes tabs, correct totals, progress bar,
   hover details, pagination at the Deck's GUI scale, Done/Escape, and rebind.
   The values should match `/rpgskills`.
3. Record initial Mining and Endurance XP. In Survival, mine one natural stone
   block using a correct pickaxe. Expect +4 Mining and +1 Endurance. Mine one
   natural coal ore block. Expect +12 Mining and +3 Endurance. Inspect after
   each block to catch duplicate awards. Verify that the top-right HUD shows
   the right delta, progress, and linked attributes; repeated mining updates
   the same card and fades after inactivity. Check F1 and GUI scaling.
4. Test zero awards for survival-placed stone/ore, moved rock/ore, stone generated
   after the update in a lava/water generator, wrong tools, creative breaking,
   and Silk Touch ore. Test a natural granite block that drops itself: +4/+1.
5. Cross a level boundary; check the HUD level-up indicator and that the card's level,
   remaining XP and progress bar update. Save and exit, reopen the same world,
   and verify the sheet preserves both XP totals. Confirm other tracks remain
   unchanged. Test a dedicated server with two clients to verify self-only
   responses once dependencies and a test server are available.

## Phase 2.3 — Comprehensive mineral harvesting

Mining is practice-based natural resource extraction; as of Phase 2.3.3,
recovering processed material chiefly trains Salvaging. Neither rewards
repetitive placement and demolition. The initial Phase 2.3 additive data-pack tags
covered 54 distinct 1.21.1 blocks. Phase 2.3.2 expands these same tags to 340,
each in one default category. Phase 2.3.3 redistributes those same blocks
among ten tags, keeping the total unchanged. See that section for the current
manufactured-material rewards.

| Category | Mining / Endurance XP | Original Phase 2.3 blocks |
| --- | --- | --- |
| Soft rock (`training_soft_rocks`) | 2 / 1 | Netherrack, crimson/warped nylium, sandstone/red sandstone, magma block |
| Common rock (`training_rocks`) | 4 / 1 | Stone, deepslate, granite, diorite, andesite, tuff, calcite, basalt, smooth basalt, blackstone, end stone, dripstone block, pointed dripstone, amethyst block, uncolored and six naturally occurring Badlands terracotta colors, packed ice, blue ice |
| Crystal (`training_crystals`) | 8 / 2 | Mature amethyst cluster |
| Ore (`training_ores`, `training_self_drop_ores`) | 12 / 3 | Coal, copper, iron, gold, redstone, lapis, diamond and emerald (including deepslate variants), Nether gold/quartz ore, gilded blackstone |
| Hard rock (`training_hard_rocks`) | 16 / 4 | Obsidian, crying obsidian |
| Rich ore (`training_rich_ores`) | 24 / 6 | Ancient debris, raw iron block, raw copper block |

A correct pickaxe and nonempty drops are still required. Normal ores and
amethyst clusters must yield actual resources rather than the ore/cluster
itself. Rich ore and gilded blackstone may legitimately drop their own
block; eligible rocks may likewise drop themselves. Packed/blue ice can
train when actually harvested with Silk Touch. Immature and budding amethyst,
ordinary renewable ice, dirt, clay, gravel, sand, containers and machinery
are deliberately not Mining targets. Phase 2.3.2 permits suitable masonry
and compact mineral/metal material recovered from structures. Those
belonging to other activity categories are deferred. A datapack may extend each tag; for
overlaps, current priority is rich ore, ore, self-drop ore, crystal, hard
rock, salvage fixtures, salvage masonry, salvage soft masonry, soft rock,
then common rock. Only one linked award can be earned per completed block.

The provenance exclusions apply to all categories: non-creative placements,
piston movement and fluid-generated blocks are excluded. As of Phase 2.3.1,
real players placing eligible blocks in Creative can explicitly clear an
excluded position for later legitimate harvesting. Historical placements of
newly eligible types before the update cannot be authenticated. Natural
crystal and dripstone regrowth is a legitimate harvest. No Fortune
multiplier for XP.

Existing worlds with the stock ore and stone award maps automatically gain
the missing actions and a backup `progression.rules.pre-expanded-mining.bak`.
Unrelated custom rules and explicitly configured new actions are preserved.
A marker comment prevents automatic re-enabling if a category is later
removed. Worlds with customized or disabled base mining awards are left
alone; their owner can opt in by adding the desired action lines from the
bundled `rpg_core.rules`. Startup logs show enabled/disabled mining actions.
No existing level curve or stored XP is changed.

### Phase 2.3 acceptance test

Build and boot the normal client. Check the `RPG_CORE_RULES` output for
the expanded categories, then use naturally generated examples from each
category and compare the top-right XP card with `/rpgskills`. Specifically
test ancient debris with the correct tier, obsidian, mature amethyst clusters
with and without Silk Touch, netherrack, and Badlands terracotta.
Check that a survival-placed example, piston-moved example, fluid-generated
obsidian/basalt/stone, wrong pickaxe, creative break, and empty drops yield
nothing. Save and reload the same world and verify progression and provenance.
Standalone tests cover the category priority, resource conversion, linked
XP, receipt deduplication, and migration; in-world testing remains required.

## Phase 2.3.1 — Creative placement eligibility

A real player placing an eligible training block in Creative mode does not
mark that position as excluded; an existing exclusion at that position is
cleared and the updated provenance is saved normally. This permits setup of
test areas and custom resource deposits. Placement itself never awards XP.
The miner must still harvest in Survival/Adventure with the correct pickaxe,
valid drops, and a confirmed removal. Creative breaking, fake players,
survival placements, piston moves and fluid-generated blocks remain excluded.
All categories retain their configured XP values.

Old provenance records contain only excluded coordinates, not the placing
player's mode. To enable a previously creative-placed block that was excluded
under the old rules, remove and re-place it in Creative after updating.
Existing exclusions, rules and XP are otherwise preserved.

### Phase 2.3.1 acceptance test

1. Place stone and coal ore in Creative, switch to Survival, and harvest
   with a correct pickaxe. Expect +4/+1 and +12/+3 Mining/Endurance XP
   respectively with default rules. Verify the HUD and skill totals.
2. Place stone in Survival and harvest it; expect no XP. In the same excluded position, place stone in Creative,
   save and reload, switch to Survival, and harvest. Expect +4/+1.
3. Re-place eligible stone in Survival at that position and harvest. Expect
   zero XP again. Confirm that breaking in Creative, moving blocks by piston,
   and mining with an invalid tool or invalid drops still grant no XP.

## Phase 2.3.2 — Structure-resource salvage

Expand the existing seven tags to 340 distinct vanilla 1.21.1 block IDs
(286 additions; no former eligible blocks removed). All configured IDs
were checked against the vanilla 1.21.1 pickaxe tag and its wall entries.
These are explicit block IDs, not a blanket award for every pickaxe target.
The following table records the original Phase 2.3.2 classification; the
current reward split and tag counts are in Phase 2.3.3.

| Mining category | Mining / Endurance XP | Additional coverage |
| --- | --- | --- |
| Common rock / structural salvage (`training_rocks`, 285 total) | 4 / 1 | All tuff variants, cobblestone/mossy cobblestone, smooth/polished/chiseled stone, stone bricks, deepslate bricks/tiles and their variants, basalt, blackstone masonry, Nether bricks, End stone bricks, purpur, quartz, prismarine, fired bricks, terracotta and glazed terracotta in every color, concrete in every color, applicable slabs/stairs/walls, bone blocks, infested masonry when it actually drops a resource |
| Common rock / metal salvage (same tag) | 4 / 1 | All 72 copper-family variants (solid, cut, chiseled, slabs, stairs, grates, bulbs, doors and trapdoors, each in all oxidation/wax states), iron doors/trapdoors/bars/chains, compact coal/iron/gold/lapis/redstone/diamond/emerald/netherite blocks |
| Soft rock (`training_soft_rocks`, 29 total) | 2 / 1 | All sandstone/red sandstone masonry variants, packed mud and mud bricks including shaped variants |
| Rich ore (`training_rich_ores`, 4 total) | 24 / 6 | Raw gold block, matching the existing raw iron/copper deposit rules |

Trial Chambers, Ancient Cities, strongholds, dungeons, bastions, Nether
fortresses, desert temples, Trail Ruins, ocean monuments and End cities
therefore offer material salvage in addition to natural ore. Not every
listed material necessarily generates in these structures; matching crafted
variants are covered consistently for custom Creative structures and
datapacks. In Phase 2.3.2 processed metals and gems trained at common rock
rates rather than ore rates; Phase 2.3.3 replaces this with Salvaging-first
linked awards. Existing worlds inherit tag changes at launch if their
corresponding actions are enabled.

Vaults, spawners, unharvestable reinforced deepslate, machines, containers,
standalone lanterns, rails, buttons, pressure plates, heavy cores, coral,
ordinary ice, immature amethyst and excavation resources remain outside
Mining. Copper bulbs and metal doors are eligible exceptions as recoverable
structural fixtures. Valid tools, nonempty drops, server-side receipt
deduplication and confirmed removals are still mandatory.

Both positions of a placed door are tracked for eligibility. Additional
multi-place snapshots only affect newly placed block types, not mere
neighbor shape changes. Direct placements and piston moves of concrete
powder now also track its coordinates so hardening in place cannot bypass
the exclusion; powder itself gives no mining XP. Historical survival
placements of newly eligible types and indirect movement or changes that
bypass placement/piston/fluid events (such as falling powder) cannot be
fully authenticated. No existing provenance or character data is reset.

### Phase 2.3.2 acceptance test

1. Mine generated Trial Chamber tuff bricks, polished tuff, copper grates,
   oxidized/waxed copper and copper bulbs using a valid pickaxe. Expect
   the corresponding Salvaging-first award in Phase 2.3.3 (originally +4/+1
   Mining/Endurance). Test copper doors from both halves for one award at most
   when actual drops are produced.
2. Check generated deepslate tiles, mossy stone bricks, Nether bricks,
   prismarine, sandstone masonry, raw gold blocks (Creative-placed test
   specimen), and terracotta/concrete. Expect their configured category XP.
3. Place the same new block types in Survival; breaking them must not
   award XP. Test both halves of a survival-placed door and same-position
   concrete powder hardening. Creative-placed blocks must train if later
   harvested normally. Test creative breaking, wrong tools, spawners,
   vaults, and Silk Touch ore for zero XP.
4. Save and reload; confirm existing XP and exclusions are preserved.
   The standalone catalog test verifies unique assignments, full copper,
   tuff and colored-material families, representative structures and
   intentional exclusions. Minecraft event and loot behavior still require
   actual client testing.

## Phase 2.3.3 — Salvaging skill and linked harvest rewards

Salvaging is the 30th planned skill and is now registered with the normal
level 1–100 practice-based curve. It trains through valid pickaxe harvests of
processed materials, not arbitrary block breaking, placement, elapsed time,
or client packets. Dismantling equipment, recovering components and knowledge,
and level-dependent salvage yields are planned later; this milestone only
implements valid block harvest XP.

Natural ore and rock remain Mining-first with unchanged awards. No formerly
eligible block was removed. The 340 block IDs are partitioned across seven
natural mining tags (58 IDs total) and three manufactured-material tags
(282 IDs). All categories share the same authoritative action/receipt
validation and UUID ledger. The Salvaging categories are:

| Category / action | Salvaging XP | Mining XP | Endurance XP | Example materials |
| --- | ---: | ---: | ---: | --- |
| Dense processed material (`salvage_masonry`, `training_salvage_masonry`, 223 IDs) | 5 | 2 | 1 | Tuff bricks, polished deepslate, cobbled stone, hard masonry, compact metal and gem blocks, solid/cut/chiseled copper, glazed terracotta, concrete |
| Soft processed material (`salvage_soft_masonry`, `training_salvage_soft_masonry`, 23 IDs) | 4 | 1 | 1 | Cut/chiseled/smooth sandstone, sandstone stairs/slabs/walls, packed mud and mud bricks |
| Manufactured fixtures (`salvage_fixture`, `training_salvage_fixtures`, 36 IDs) | 5 | 0 | 1 | Copper grates, bulbs, doors and trapdoors, iron bars/doors/trapdoors/chains |

The 72 copper variants are still covered at every oxidation/wax state:
solid and shaped copper trains both skills, while fixtures train Salvaging
and Endurance only. Natural tuff, sandstone, stone, deepslate, bone blocks,
raw ore blocks, packed/blue ice and naturally occurring Badlands terracotta
colors retain their mining categories. When a block ID has natural and
manufactured forms (like terracotta or sandstone), the same definition
applies everywhere: the game does not supply the original method of
manufacture for a generated block. The matching structure-material
variants are classified by their material/type, not a structure location
lookup. Existing coordinate provenance guards are retained for all tags,
including normal Survival placements and creative setup eligibility.

The default actions are fully configurable in the existing world rules.
On first upgrade the server appends the Salvaging track and missing actions
and creates `progression.rules.pre-salvaging.bak`. It does not overwrite
custom curves/actions or transfer historic Mining XP into Salvaging.
Existing custom actions and compatible Salvaging definitions are retained.
New actions are enabled only if their prior mining action was enabled;
absent secondary tracks are not reintroduced. Keep the Phase 2.3.3 marker
if intentionally disabling a track/action. Incompatible custom Salvaging
definitions are left intact. No new network write or save format is needed.

The K skill screen automatically includes Salvaging, including at zero XP.
The award notice orders skills by actual positive gain before linked attributes
so the dominant Salvaging award appears first. Phase 2.3.4 combines these
notices into one card instead of separating them by primary skill. A capped
skill only shows actual applied gains.

### Phase 2.3.3 acceptance test

1. Back up the world, launch with the update, and check Salvaging at level 1
   and zero XP in the K menu for an untrained actor. Verify previous Mining
   and Endurance totals and the rules backup.
2. Mine natural tuff (+4 Mining/+1 Endurance, no Salvaging) and coal ore
   (+12 Mining/+3 Endurance). Mine generated tuff bricks (+5 Salvaging,
   +2 Mining/+1 Endurance), cut sandstone (+4/+1/+1) and a copper grate or
   bulb (+5 Salvaging/+1 Endurance, no Mining). Verify the popup order and
   actual totals with the skill menu.
3. Repeat with Creative-placed specimens mined in Survival. Survival
   placements, creative breaking, invalid tools, empty drops, and tracked
   piston/generated placements must still award nothing. Confirm door
   provenance on both halves.
4. Save, quit, reload, and verify all three XP tracks. New standalone tests
   check the partition, linked awards, HUD priority, shared actor parity,
   persistence, migration and custom/disabled-action preservation. Actual
   Minecraft validation is still required.

## Phase 2.3.4 — Unified XP notification

All XP notices received while the notification is active update a single
top-right card. Gains are accumulated by track ID, each row uses its latest
authoritative level/progress. Originally the most recent action's primary
gained track moved to the top; Phase 2.3.5 replaces that behavior with
first-appearance order. The first notice still shows skills before linked
attributes.
Switching activities does not restart the slide-in animation, lose previously
displayed XP, duplicate rows, or create a second card. The card expires 3.5
seconds after the most recent gain, or later if a level-up indicator is still
active (five seconds after the level-up). Once expired, the next notice starts
a fresh total. The actual XP ledger, award rules, skill menu and network
protocol are unchanged. The card tracks all gained rows but renders at most
three to keep the world visible; its overflow indicator also handles small
GUI heights.

### Phase 2.3.4–2.3.5 acceptance test

With the default rules, a suitable pickaxe, and all tracks below mastery,
harvest a natural or Creative-placed coal ore block, a tuff-bricks block,
another coal ore, then a copper grate before the notification expires:

| Latest block | Rows in display order |
| --- | --- |
| Coal ore | Mining +12 XP; Endurance +3 XP |
| Tuff bricks | Mining +14 XP; Endurance +4 XP; Salvaging +5 XP |
| Coal ore | Mining +26 XP; Endurance +7 XP; Salvaging +5 XP |
| Copper grate | Mining +26 XP; Endurance +8 XP; Salvaging +10 XP |

Only one card should be visible. Wait for expiry and mine another ore;
the new card should show only the new gain while the skill sheet still
reports all lifetime XP. Verify a Mining level-up stays highlighted when
Salvaging is added, and check F1 and GUI scale. Repeat with a copper grate
first: Salvaging and Endurance retain their positions and Mining is appended
when the first ore is harvested. No rows move until the whole panel expires.
Standalone tests cover these sequences, expiry, unrelated skills, and
level-up timing; in-game rendering still requires verification.

## Phase 2.3.5 — Stable notification rows

While the unified card is active, update existing rows in their original
positions. New tracks append in first-appearance order, regardless of their
XP totals, skill/attribute kind, or the latest action's primary track.
The card's position, accumulation, fade and level-up timing are unchanged.
A fresh card after expiry takes its order from the next award. The same
three-row display limit and overflow indicator continue to apply; no
progression, network or configuration changes are required.

## Phase 2.4 — Approved Mining design

The completed Mining design is distinct from a simple passive speed/loot
tree. Keep the natural extraction, Prospecting (a separate planned skill),
Salvaging, Smithing and Artificing responsibilities separate. Engineering is
replaced by Artificing in the planned skill roster; neither was registered
in the stock progression rules, so no XP migration is needed.

- Soft tool familiarity penalties rather than skill-level equipment locks;
  provisional caps: 40% speed loss, 30% additional wear and 50% reduction
  **only to future secondary recovery**, never vanilla base drops.
- Normal, Rapid and Precise extraction are available from level 1.
  Rapid and Precise familiarity improves quietly through practice, without
  levels, XP bars or milestone notifications. Normal follows ordinary Mining
  proficiency. The general Mining skill remains visible. Precise consolidates
  the previously separate quality-preserving and selective recovery purposes.
- Regional geology and deposit-pocket profiles are deterministic by world
  seed and location. The initial version groups ore into spatial pockets rather
  than scanning connected vanilla veins. Inherent deposit quality is preserved through skilled
  extraction; later refining can improve it. Vanilla drops are preserved,
  with composition-determined, skill-dependent secondary recovery.
- Preserve vanilla tool recipes and add specialized modular equipment and
  magical customization through Smithing and Artificing. Magical ores and
  metal properties should be functional differences, not a linear upgrade
  ladder. Natural magical deposits, environmentally altered minerals and
  artificially created materials all have a place.
- Deposit-specific hazards are predictable and mitigated by preparation,
  tool choice, skill, knowledge and magic; routine stone mining stays simple.
- Every legitimate completed harvest still grants base XP. Future discovery
  and difficulty awards may supplement it without zeroing ordinary XP.
  Technique practice stays hidden. Existing visible award values are unchanged.
- A player and an NPC with the same skill and tool use the same calculation;
  real NPC task/harvest integration remains future work.

### Phase 2.4.1 — Mining speed proficiency

This first incremental implementation applies a soft speed modifier to
configured pickaxes when breaking natural Mining-category blocks with an
otherwise correct vanilla tool. Manufactured Salvaging blocks, unrelated
blocks, unknown tools, unsuitable tools, Creative/Spectator players and
fake players are unaffected. It **does not** change whether a tool can
harvest a block, XP amounts, Fortune, Silk Touch, provenance, durability or
drops. Extra wear was deferred to Phase 2.4.3; secondary recovery still awaits resource-quality and composition systems.

Default familiarity levels are provisional:

| Pickaxe | Mining level for full speed | Speed at level 1 |
| --- | ---: | ---: |
| Wooden | 1 | 100% |
| Stone | 5 | 93.6% |
| Golden | 10 | 85.6% |
| Iron | 15 | 77.6% |
| Diamond | 30 | 60% |
| Netherite | 50 | 60% |

The multiplier is relative to the current vanilla/modded breaking speed
(not absolute breaking speed). A high-tier pickaxe can still be faster
than a familiar low-tier tool. Familiarity levels are clamped to the
configured Mining level cap, allowing custom low-cap worlds to master tools.
The default formula subtracts 40% × min(level deficit / 25, 1) from 100%;
the result uses deterministic integer basis points.

Each world automatically receives
`<world>/rpg_core/mining-proficiency.rules` from the bundled defaults if
absent. Editing this file with Minecraft stopped allows changing individual
`tool <item ID> <familiar Mining level>` entries (up to 256), the
`max_speed_penalty_percent` (0–40; 0 disables penalties) and
`full_penalty_level_gap` (1–1000). Remove a tool entry for no penalty on that
tool. To enable a modded pickaxe, add its ID (it must also be tagged as a
pickaxe and correct for the block). A missing or non-skill Mining track
means no penalty. Malformed config fails clearly on startup. Existing
`progression.rules`, XP and provenance are not changed by this feature.

The server applies `BreakSpeed` using the actor's authoritative UUID-based
Mining level. The server sends a bounded read-only proficiency profile at
login and when a committed award changes Mining level. The client uses it
for breaking prediction and inventory pickaxe tooltips, and clears it on
logout. Phase 2.4.2 also refreshes profiles on accepted skill requests and
uses network protocol version 4 (superseded by version 5 in Phase 2.4.3 and version 6 in Phase 2.4.4); matching updated client/server versions are required. No XP endpoint, automatic skill activity, new persistence format,
or per-tick world scan is introduced.

#### Phase 2.4.1 acceptance test (Steam Deck)

1. Build and launch with matching updated mod versions. Enter a disposable
   Survival world; confirm `RPG_CORE_MINING_PROFICIENCY file=...` in the log.
2. At Mining level 1, hover over plain wooden, stone, iron and diamond
   pickaxes in the inventory. Compare their natural-mining speed percentages
   with the table. Confirm the diamond pickaxe is usable even at level 1, and
   its tooltip gives level 30 for full speed.
3. Compare breaking identical natural/Creative-placed stone or ore with the
   same pickaxe in two worlds (one with default penalties, one with
   `max_speed_penalty_percent 0`, edited while shut down). Verify slower
   breaking with penalties, no ghost blocks, normal drops and unchanged XP.
   Use the same enchantments, status effects and environment.
4. Train Mining legitimately, then check the tooltip after a level-up.
   A tool becomes fully familiar at its threshold. Exit/rejoin, including
   joining a differently configured world, to verify updated profile and
   XP retention. The skill screen and single XP HUD should behave as before.
5. Test naturally generated manufactured blocks (e.g. tuff bricks), unrelated
   blocks, wrong pickaxes, survival-placed blocks and Creative breaking.
   Salvaging speed and all existing XP eligibility rules must remain unchanged.
6. Check a dedicated-server session with a matching client (still pending).
   The standalone tests verify numeric behavior and shared UUID parity,
   not the live event adapter, client prediction or tooltips.

### Phase 2.4.2 — Observable and refreshed proficiency

The user reported an unchanged tooltip and could not verify increased proficiency.
The previous tooltip suppressed Creative-mode display and relied on login and
level-change pushes. The original formula also intentionally caps the speed
penalty: by default a diamond pickaxe remains at 60% speed through Mining
level 5, improving at level 6; netherite remains at 60% through level 25,
improving at level 26. Fully familiar tools stay at 100%. These are possible
explanations, not a confirmed diagnosis of the user's client.

- Press K and choose **Mining**. A paginated, stable list shows the server's
  actual Mining level, XP to the next level, each configured pickaxe's current
  natural-mining speed percentage, full-speed level and first future level
  with a strictly improved speed (plus the expected percentage). This handles
  both capped penalties and custom fixed-point rounding without changing
  the approved speed formula. Full-speed tools explicitly show no penalty.
- Pickaxe tooltips show the current Mining level and next actual improvement.
  Tooltips are visible in Creative/Spectator too, with a clear notice that
  physical penalties apply only in Survival/Adventure. Pending data is
  displayed explicitly instead of silently omitting proficiency information.
- An accepted existing read-only skill request now refreshes both the
  character snapshot and the Mining profile. Open menus continue polling
  once per second; the client retries the same request once per second after
  joining only until a profile arrives. Empty configured profiles are valid
  responses, not a perpetual loading state. Login and level-change pushes
  are preserved. Client logout clears the profile.
- `/rpgmining` is a read-only, no-cheats-required command that prints the
  current authoritative Mining level and all configured tool percentages,
  familiarity levels and next improvements to chat and the log
  (`RPG_CORE_MINING`). It also refreshes the calling player's client profile.
  Client-side profile changes log `RPG_CORE_MINING_PROFILE received ...`.
  This separates a display/sync issue from the actual server calculation.
- Protocol version 4 includes the next-improvement values. Update client
  and server together. No config migration, XP write path, balance change,
  durability change or new saved data is introduced.

#### Phase 2.4.2 acceptance test

1. In the same existing world, open K > Mining and run `/rpgmining`.
   Verify both show matching actual level and six default tools. Check the
   inventory tooltip in Survival and Creative; Creative is informational only.
2. For an untrained character with stock rules, iron speed begins at 77.60%.
   Mine ten eligible stone blocks in Survival to reach level 2 (40 XP);
   iron speed becomes 79.20%. The diamond percentage stays 60.00% but
   specifies next improvement at level 6 to 61.60%. The current level
   should advance in the readout regardless of whether the percentage changes.
   For an already trained character, use the displayed next-improvement
   level, not a fully familiar or capped tool, to test the change.
3. Compare chat, tooltip and Mining tab before and after leveling. Reload
   the world, open the tab again, and verify these values still agree.
   If a tooltip still fails, upload the log with `RPG_CORE_MINING` and
   `RPG_CORE_MINING_PROFILE` lines plus a screenshot of K > Mining.
4. Actual timing comparison of natural blocks with penalties enabled vs.
   disabled remains a separate gameplay check from correct displayed values.

### Phase 2.4.3 — Deterministic durability proficiency

Mining speed, XP awards and vanilla harvest rules remain unchanged from the
user-confirmed readout milestone. Configured unfamiliar tools now make extra
normal durability-damage attempts on successful natural Mining-category
breaks. The maximum rate is 30%, decreasing toward zero with familiarity.
The same skill deficit and configurable full-penalty gap are used for speed
and wear; no new skill or permanent tool lock is introduced.

| Pickaxe | Mining level for full familiarity | Extra wear at level 1 |
| --- | ---: | ---: |
| Wooden | 1 | 0% |
| Stone | 5 | 4.80% |
| Golden | 10 | 10.80% |
| Iron | 15 | 16.80% |
| Diamond | 30 | 30.00% |
| Netherite | 50 | 30.00% |

- `max_extra_wear_percent 30` is an optional world-local directive in
  `<world>/rpg_core/mining-proficiency.rules`. Existing files with no wear
  directive automatically use 30 without rewriting the file; explicitly add
  `max_extra_wear_percent 0` to disable wear independently of speed. Values
  0–30 are accepted. All existing custom speed settings, XP and provenance
  are preserved. The rate is rounded in integer basis points.
- One normal attempted durability point times the extra-wear rate accrues per
  completed eligible block. At 30%, an ordinary unenchanted pickaxe with
  adequate durability takes three additional durability points per ten
  blocks (13 total instead of 10). Different rates accumulate continuously
  rather than independently rolling dice. Enchanted tools still use the
  ordinary Minecraft durability damage path, including Unbreaking.
- Each physical stack stores its fractional remainder in a namespaced field
  in vanilla CUSTOM_DATA. The existing item-data serialization preserves the
  remainder on normal storage, swapping, transfer and save/reload. Other
  custom data is untouched. Recipe/mod operations that construct a replacement
  item and discard custom data may also discard the fraction; those are not
  guaranteed yet. Familiar tools accrue no additional wear.
- Capture the exact held object and actor before vanilla damages the pickaxe.
  Match the original block and pre-damage loot-tool snapshot at the
  uncancelled player BlockDropsEvent; require the block already removed,
  an eligible live stack and correct pickaxe. Consume the short-lived attempt
  once; clear unfinished attempts each level tick/unload. This avoids extra
  wear on cancelled/failed breaks, duplicate drops notifications, swapped
  tools or tools already destroyed by vanilla. For custom block pipelines
  without confirmable receipts, skip extra wear conservatively. Never mutate
  the loot-tool copy or change drops.
- Natural-material wear is independent of XP provenance (e.g. an eligible
  Survival-placed stone block incurs wear even though it earns no XP).
  Manufactured Salvaging blocks, unrelated/unsuitable/zero-hardness blocks,
  unknown or unbreakable tools, Creative/Spectator and fake players do not
  incur the new mining-specific penalty. The shared pure calculation and
  accumulator are reusable by future NPC adapters; real NPC harvest remains
  pending.
- K > Mining, inventory pickaxe tooltips, and `/rpgmining` show both current
  speed and extra-wear percentage. The command also reports the held pickaxe's
  exact remaining durability and fractional wear carry for live tests. Protocol version 5 requires matching
  client/server versions. No new client write request or world scan. The
  vanilla item representation carries wear; no new RPG ledger format.

#### Phase 2.4.3 acceptance test

1. Back up a test world and build/run the updated client. At Mining level 1,
   hover over an unenchanted diamond pickaxe in Survival and confirm +30%
   extra wear (the tooltip and K > Mining should also match `/rpgmining`).
2. Run /rpgmining while holding the pickaxe to see exact durability and
   fractional carry (or toggle advanced tooltips with F3+H). With a fresh unenchanted diamond pickaxe,
   mine exactly ten natural or Creative-placed stone blocks in Survival at
   the default rules. Expected loss: 13 durability points, Mining +40 XP,
   level 2. Rate remains 30% through Mining level 5. An untrained existing
   tool might have fraction from prior use, so start with a fresh tool.
3. On a fresh comparable pickaxe, mine 3 blocks (3 normal points, fraction
   0.9). Save/quit/reload, then mine the fourth. Expected total loss: 5
   points; the fourth break consumes the accumulated extra point. Swap to
   a different fresh pickaxe and verify it starts its own accumulation.
4. Test a fully familiar pickaxe (e.g. wooden at level 1), a manufactured
   masonry block, Creative breaking, invalid harvest and unrelated blocks.
   Ordinary vanilla durability behavior and prior XP rules stay unchanged.
   Also verify a nearly depleted pickaxe breaks normally without duplicate
   items or lost drops; repeat using an Unbreaking-enchanted tool (actual
   damage is subject to the vanilla enchantment, not an exact per-ten count).
5. To isolate wear from speed, close Minecraft and add
   `max_extra_wear_percent 0` to that world's proficiency rules. In the
   otherwise same setup ten plain blocks cost ten normal durability points.
   Restore the desired setting after testing. Use a fresh tool when testing
   fraction behavior.
6. Confirm Mining level-up still refreshes percentages, and test dedicated
   server with matching client. Standalone tests cover the numeric rate,
   exact receipt matching/once-only consumption, fixed-point accumulation
   and simulated remainder restoration; real Minecraft durability and
   item-data persistence need user verification.

### Phase 2.4.4 / 2.4.4a — Extraction styles and hidden familiarity

Choose **Normal, Rapid or Precise** directly in **K > Mining**. All are available
at Mining level 1 (subject to world configuration). The separate Techniques
tab, technique skill levels, XP bars, XP notifications and public mastery
readouts from 2.4.4 are removed. Mining and Endurance remain visible skills/
attributes. /rpgskills and the skill network snapshot contain visible tracks
only; the extraction packet carries only availability, selected style and
effective modifiers for client prediction.

| Style | Initial → practiced speed (relative to tool familiarity) | Extra-wear adjustment (percentage points) |
|---|---:|---:|
| Normal | 100% | 0 |
| Rapid | 110% → 130% | +10 → +5 |
| Precise | 80% → 95% | -10 → -25 |

Provisional balance is configurable. Normal remains the neutral default, using
the existing Mining proficiency. Rapid and Precise silently accumulate
independent practice on legitimate completed natural harvests with a
configured correctly matched pickaxe. The existing technique ledger entries
are reused as internal practice counters for compatibility, but no level
threshold is consulted for their effects. Familiarity interpolates smoothly
with diminishing returns (square root of capped practice fraction); the
old configured cumulative cap is only a saturation limit. Normal, manufactured
salvage, unconfigured tools, invalid harvests, Creative-mode breaking and
excluded survival-placed blocks do not add specialized practice. Creative-placed
blocks later harvested legitimately in Survival still qualify. Existing
Mining, Salvaging and Endurance XP is unchanged.

Speed multiplies the existing familiarity-adjusted speed. Wear adjusts the
current extra-damage-attempt rate, clamped to 0–30%; it never reduces vanilla
durability damage. The technique wear adjustment is independent of the
proficiency-only maximum wear setting. Precise will eventually cover
quality-preserving and selective secondary-material recovery; deposit profiles
are introduced in Phase 2.4.5 below, while quality preservation and secondary
recovery remain future work.

Selections are server validated, and the network accepts only a bounded mode ID.
Practice is committed with the ordinary XP award from the same confirmed
harvest receipt. Switching style never awards practice. Client profiles refresh
on login, sheet requests, selection and practice changes. The tooltips and
Mining tab continue to report effective speed/wear without revealing hidden
practice, levels or progress. Network protocol version 7 requires matching
client and server builds.

World-local configuration/persistence:
- `rpg_core/progression.rules`: existing technique records (Rapid and internal
  Precision keys) serve only as bounded, hidden practice storage. The existing
  migration adds missing definitions to older worlds and respects the phase
  marker when disabling a technique. No progression ledger rewrite is needed.
- `rpg_core/mining-techniques.rules`: novice/practiced speed and wear endpoints in
  basis points. Delete a directive to disable that style. Existing
  `technique precision ...` directives are supported; obsolete Selective
  directives are parsed and ignored. Fresh configs use `precise`.
- `rpg_core/mining-techniques.dat`: sparse world-local UUID selections.
  Earlier Precision and Selective selections become Precise. Existing Selective
  practice remains in the original ledger and contributes to Precise familiarity,
  capped together with the Precision record. No prior XP is discarded.

#### Phase 2.4.4a acceptance test

1. Build/launch and open K > Mining. Confirm Normal, Rapid and Precise are
   selectable, with no separate Techniques tab or mastery cards. On a fresh
   Rapid track a familiar wooden pickaxe initially shows 110% speed and +10%
   extra wear. Existing worlds may already have hidden practice.
2. Mine ten legitimate stone blocks in Survival with Rapid. Confirm the
   ordinary +40 Mining XP and +10 Endurance XP (subject to existing caps).
   No Rapid XP row or technique level-up should appear. Effective speed/wear
   can improve in small increments as practice accumulates; no skill-level
   threshold is needed.
3. Select Precise; check that effective speed and wear change. Mine more
   eligible stone; no new skill row should appear. Return to Normal and verify
   the earlier base Mining proficiency and ordinary XP behavior.
4. Salvage a manufactured block and verify the existing XP distribution.
   /rpgskills lists only real skills and attributes; /rpgtechnique lists the
   selected mode, not any mastery values. /rpgmining reports effective tool
   speed, wear and held durability. Save/reload to verify the selection and
   effects persist. Earlier Precision/Selective selections should load as
   Precise.
5. Standalone tests verify continuous practice, isolation, hidden notifications
   and snapshots, actor parity, eligibility, old selection/ledger compatibility,
   persistence and disabled modes. Full NeoForge compilation and in-game
   verification remain pending in the agent environment.

### Phase 2.4.5 — Deterministic geological deposit profiles

The user confirmed Phase 2.4.4a extraction styles before this milestone.
Geology is now a read-only, server-side foundation, separate from skill
progression. The same world seed, dimension, coordinates, block family and
geology rules always produce the same profile. Mining order, player/NPC identity,
tool, Fortune, extraction style, skill level, time and reloads cannot reroll a
deposit. Players will eventually learn these properties through Prospecting,
rather than seeing raw geological values in their ordinary skill menu.

The version-1 model maps 25 vanilla ore, rich ore and crystal block types to
11 primary material families: coal, copper, iron, gold, redstone, lapis, diamond,
emerald, quartz, ancient alloy (ancient debris), and amethyst. Regular stone,
deepslate and rich variants of a mapped ore share one material family.
Amethyst blocks and mature clusters share the amethyst family. Generic natural
rock is not a deposit by default; manufactured salvage is never a deposit
even if a custom mapping attempts it. Ordinary Mining/Salvaging/Endurance XP,
durability, extraction speed, tags and vanilla drops are unchanged.

Each profile contains:
- **Pocket identity:** dimension, primary material and three spatial cell
  coordinates. Sites are seeded and slightly jittered, and the nearest site
  defines one stable coherent pocket. Neighboring ore blocks in the same
  pocket and family share every profile property.
- **Region:** wider three-dimensional geology shared across pockets and
  material families; initial spacing is 16 blocks for pockets and 128 blocks
  for regions. Default overworld depth contributes to purity, based on the
  pocket's center (not each block's height).
- **Purity:** primary mineral content as a fraction of the deposit profile.
- **Secondary composition:** a deterministic presence and amount for each
  configured companion mineral; the remainder is other material. Composition
  always totals 100%. These are abstract material descriptors, not extra
  registered items, ore counts, actual geological measurements or loot rolls.
- **Stability** and **magical affinity:** independent bounded properties that
  will later influence hazards and magical material behavior.

This does not replace vanilla world generation, traverse connected veins,
store data per block, scan chunks, or change the map. Two adjacent ore blocks
may lie on opposite pocket boundaries; the entire vanilla vein is not
guaranteed to have a single identity. The bounded nearest-site lookup is
performed only when queried, with no background tick work. A pinned test
fixture guards the version-1 seed/hash algorithm against accidental changes.

The server-side `RpgCoreApi.depositProfile(ServerLevel, BlockPos)` reads only
loaded, eligible mapped blocks using the existing category and provenance
checks. It accepts no client seed, claims or XP. Survival-placed and
piston-excluded training blocks are rejected; Creative-placed blocks remain
eligible for controlled testing and existing harvest behavior. The legacy
provenance model does not prove world-generation origin (including pre-mod
placements or external block editing), so the location profile is not a
guarantee of original natural generation. Future recovery must handle
renewable blocks and other exploit paths explicitly.

**Development diagnostic:** with operator/cheat permissions, look at an
exposed ore or crystal and run `/rpgdeposit`, or use `/rpgdeposit <x> <y> <z>`
for a loaded block in the command's dimension. It prints the material, pocket,
region, purity, stability, affinity, secondaries and remaining composition.
Ordinary players cannot invoke the command. This is not the future
Prospecting ability, and the raw profile is not synchronized to clients.

#### World rules and compatibility

On first startup the bundled `rpg_geology.rules` is copied to
`<world>/rpg_core/geology.rules`. Existing files are never overwritten.
Version 1 supports:
- `scale <pocket spacing> <region size>` (blocks; bounded, region divisible by spacing).
- `depth <dimension> <reference Y> <span>` (optional dimension-local depth influence).
- `material <primary ID> <purity min max> <stability min max> <affinity min max>`.
- `blocks <primary ID> <block ID> ...` (one mapping per block).
- `secondary <primary ID> <material ID> <presence> <content min max>`.

Properties, presence and composition use integer basis points (0–10000).
Presence is fixed for a deposit, not rolled on mining. Invalid ranges,
duplicates, unresolved primary IDs and compositions that could exceed 100%
are rejected. Values are provisional fantasy-game balance, not measured
ore chemistry. An empty version-1 file disables all geological profiles.
Rules are fixed for the session. Editing the file changes subsequently
computed profiles, including existing terrain; keep world configurations
stable when future material persistence matters. No save-data format or
network protocol version changes are required for this milestone.

#### Phase 2.4.5 acceptance test

1. Update/build and enter the existing test world. Confirm the startup log
   contains `RPG_CORE_GEOLOGY` and 25 mapped blocks. In a cheats-enabled world,
   aim at iron ore and run `/rpgdeposit`. Note the pocket and percentages.
2. Query the same ore several times, switch extraction modes, leave and
   reload the world, and inspect the same coordinate. Profile and contents
   should be identical. Compare nearby iron/deepslate iron within one pocket;
   their properties should agree. Inspect another pocket well away, or use
   Creative to place test ores at distant coordinates. Different pockets
   should have different profiles, though individual values may coincide.
3. Inspect copper, diamond, redstone, Nether gold, ancient debris and amethyst
   to verify their family mapping. An ordinary stone block, manufactured
   masonry, and a tracked Survival-placed ore must produce no eligible profile.
4. Mine normally; standard drops, skill XP and hidden technique practice remain
   unchanged. Raw profile inspection should not itself award XP.
5. Standalone tests verify coverage, same-pocket equality, deterministic reload,
   a fixed seed fixture, bounded/immutable composition, seed/dimension isolation,
   coordinate boundaries, config validation, depth influence and eligibility.
   Minecraft compilation/command execution need an in-game test; Gradle download
   remains blocked in the agent environment.

### Phase 2.4.5a — Environmental geology and magical geography

The approved geological improvements extend the existing base profiles, preserving
the original seed algorithm, pocket IDs, mineral-family mapping, provenance
rules and base progression values. The server applies a separate environmental
overlay to the same base profile, so environmental variation affects future
material use without requiring any new blocks, network packets or save format.

- **Generated host rock:** query one base terrain column at the fixed seeded
  pocket anchor, taking the center and two vertical samples (±4 blocks) within
  build height. The dominant configured host family wins, with ties resolved
  by center/earlier sample. This uses the world generator, not live blocks,
  so mining, construction and replacing surrounding stone cannot reroll the
  host. It is an approximation of underlying terrain: blocks placed by
  later features, carvers, structures or other mods are not necessarily
  represented. Unmapped generated hosts are neutral and display as unknown.
- **Generated biome:** sample the generator's noise biome at the same canonical
  anchor. Configure separate dimension and biome effects for heat, pressure
  and corruption (e.g. basalt deltas are hotter, deep dark is more corrupted).
  No live environmental changes or weather are consulted.
- **Volcanic/geothermal potential:** a smooth seeded 3D field, modified by
  host, dimension and biome, determines local thermal intensity. Higher heat
  lowers stability and enriches configured companion minerals already present
  in the base deposit (sulfur, pyrite, nickel, copper, silver, zinc and gold).
  The extra fraction comes only from remaining host material. This is a
  geological heat proxy, not simulated eruptions, lava spreading or an active
  volcano system.
- **Geological pressure:** 80% canonical depth score + 20% regional pressure
  field, plus host/biome/dimension offsets. Pressure improves stability;
  it enhances primary purity more strongly in crystalline minerals such
  as diamond, emerald, amethyst and quartz.
- **Magical ley lines:** two crossing continuous families of corridors, with
  seed/dimension-derived orientation and offsets. Strength falls off toward
  the edges and intersects constructively. Passage near a ley line increases
  magical affinity. The initial spacing and half-width are 192 and 24
  projected block units, respectively; diagonal lines use a fixed integer
  projection. No physical ley-line blocks or particles are generated.
- **Environmental corruption:** a second smooth 3D field creates localized
  hotspots, with dimension/biome/host bias. Corruption increases affinity
  but decreases purity and stability; above the configured threshold it
  converts some otherwise-unused host material to the abstract descriptor
  `rpg_core:tainted_residue`. Corrupted deposits are identified in the
  operator diagnostic. Residue is not yet a registered item or a new drop.

All environmental strengths are bounded to 0–100%. Default effects, prior to
host offsets and subject to composition limits, are:

| Influence at 100% strength | Effect |
| --- | --- |
| Pressure | Up to +4 percentage points of base purity (+16 for diamond, +14 for emerald, +12 for amethyst, +10 for quartz), +6.5 points stability |
| Geothermal potential | -10 points stability; enrich configured existing companion minerals (e.g. up to +60% relative sulfur content) |
| Ley line | +28 points magical affinity |
| Corruption | -9 points purity, -25 points stability, +17 points affinity; at or above 60% corruption, up to 9 points of remaining material becomes tainted residue |

The original family ranges now describe **base** geology; environmental
modifiers can move final values outside those ranges, bounded by 0–100%
and a primary composition greater than zero. Existing secondary contents
are preserved; if thermal enrichment exceeds free host material, bonus
amounts are proportionally scaled. Corrupted residue uses only the remainder
and respects the existing 16-secondary limit. The total primary, secondary
and remaining material composition always equals 100%.

**Compatibility and performance:** `rpg_core/geology.rules` and previous
progression records are unchanged. The new bundled
`rpg_geology_environment.rules` is copied to
`<world>/rpg_core/geology-environment.rules` on first use only.
Set `enabled false` there and restart to return to the original Phase 2.4.5
base values. Defaults deliberately change the final assessed properties
of existing deposits; after Phase 2.4.6 this does not retroactively regrade extracted items.
The algorithm and canonical generator sample preserve a profile across
query order, mining style, and reloads with the same settings and generator.
Changing the generator, world rules, seed or dimension may change the profile.
Actual generated-feature rock composition, dynamic environmental events and
terrain transformations are not simulated. Sampling occurs on demand after
eligibility is established, with one base column and one noise-biome query;
there is no background scanning, forced chunk generation, network
synchronization or new loot. Future mass-harvest integrations should use a
bounded pocket cache and validate performance.

The new file supports these directives (basis points unless specified):
- `enabled true|false`
- `scales <thermal cell> <corruption cell> <ley spacing> <ley half-width>`
- `thresholds <hotspot onset> <alteration threshold>`
- `host <id> <purity offset> <stability offset> <affinity offset> <heat bias> <pressure bias> <corruption bias>`
- `host_blocks <host ID> <block ID> ...`
- `dimension|biome <id> <heat bias> <pressure bias> <corruption bias>`
- `effect <effect key> <maximum>`; see the bundled file for effect keys.
- `material_pressure <primary ID> <maximum purity bonus>`
- `secondary_heat <secondary ID> <maximum relative enrichment>`
- `corruption_residue <material ID> <maximum fraction>`

#### Phase 2.4.5a acceptance test

1. Update/build and run. Check startup log `RPG_CORE_GEOLOGY_ENVIRONMENT`
   with `enabled=true`. In a cheats-enabled test world, inspect an ore with
   `/rpgdeposit`. New lines report generated host family/block, biome,
   volcanic potential, pressure, ley strength and corruption.
2. Inspect the same pocket and family repeatedly, after changing surrounding
   blocks and after saving/reloading. All properties must stay identical.
   Compare different pockets or dimensions; environmental conditions
   should vary. Deep crystal pockets should tend toward higher pressure.
3. Compare an ore pocket in a basalt-deltas biome and one in ordinary
   overworld terrain. Compare several widely separated pockets for high
   ley or corruption. Inspect highly corrupted deposits for the residue
   descriptor where sufficient remaining material is available.
4. Temporarily set `enabled false` in the world environmental rules, restart,
   and confirm the original base profile is restored. Restore `enabled true`.
   Existing progression and vanilla loot must remain unchanged.
5. The standalone suite includes deterministic base/overlay seed fixtures,
   canonical host/biome biases, pressure by material, field coherence,
   composition bounds and transformation, disabled rules and invalid input.
   Runtime generator sampling and diagnostic output require in-game
   verification; the agent environment cannot download Gradle.

### Phase 2.4.6 — Material quality preservation

The quality of a mined material is limited by the geological purity of its
deposit. Extraction does not create purity; Mining level, tool familiarity
and extraction method determine how much inherent quality is retained.
All calculations use the pre-award player/NPC Mining progress and hidden
technique practice. No new skill, level, XP multiplier or loot roll is added.

| Extraction | Starting retention | At maximum Mining, before practice | Maximum hidden practice bonus |
| --- | ---: | ---: | ---: |
| Rapid | 55% | 80% | +5 percentage points |
| Normal | 70% | 95% | None |
| Precise | 85% | 98% | +2 percentage points |

The general retention curve is linear in Mining level across the configured
skill cap. Hidden practice uses the existing continuous square-root curve.
Base tool familiarity (before style speed modifiers) reduces retention by
25% of the unfamiliar fraction: e.g. 60% base mining speed causes a
10% relative quality preservation penalty. Recovered quality = assessed
deposit purity × retention, rounded down to a 5-percentage-point band
by default. An 80%-pure deposit with a familiar tool at Mining level 1
yields 40%, 55%, or 65% material quality with Rapid, Normal or Precise
respectively. Precise at full mastery and practice can preserve 100% of
the inherent purity before banding. Lower inherent quality never becomes
higher as a result of extraction.

Raw material bands: Crude (below 25%), Common (25–44.99%), Fine
(45–59.99%), Superior (60–74.99%), Exceptional (75–89.99%), Pristine
(90% and higher). These describe recovered material, not finished
craftsmanship. The inventory tooltip shows grade and percentage. Only
a versioned quality band and material family are stored on the existing
item stack via vanilla custom data. No unique deposit/actor ID or exact
unrounded quality is stored, so items with the same item type, band,
material family and other identical components can stack. Different
bands and ungraded items do not merge. Untagged legacy items are not
regarded as zero quality or retroactively graded.

- Covers 16 mapped primary item IDs across the 11 existing geological
  families: coal, copper, iron, gold, redstone, lapis, diamond, emerald,
  quartz, ancient alloy and amethyst, including appropriate rich-deposit
  blocks and gold nuggets. It does not alter item counts, Fortune, loot
  rolls, XP, wear, or the existing mining speed policy.
- Only a newly accepted, valid, non-salvage harvest receipt with immediate
  removal and an eligible geological profile can grade its existing
  mapped primary drops. Survival-placed or piston-moved excluded blocks,
  incorrect tools, ordinary ore Silk Touch self-drops, duplicate receipts,
  unrelated drops and already-graded stacks are not graded. Creative
  test placement continues to allow a subsequent legitimate Survival
  harvest; breaking in Creative does not qualify. Modded drop events
  occurring before block removal are conservatively left ungraded.
  XP remains separately confirmed at the end of the tick.
- Existing data components and saved character XP are preserved.
  No new packet is required; vanilla item synchronization carries the
  quality metadata. Actual item persistence, tooltip rendering, event
  timing and recipe compatibility need a Minecraft runtime check.
  Vanilla smelting, crafting, packing/unpacking and other transformations
  are **not** quality-aware yet and can discard the metadata; do not
  process valuable graded materials until the crafting integration.
- A bounded per-session LRU of 2,048 canonical environmental samples
  avoids repeatedly querying the world generator for the same anchor.
  It never scans live terrain or loads chunks; it is discarded on stop.
- `<world>/rpg_core/material-quality.rules` is copied on first use only.
  `enabled false` disables new grading without removing old metadata.
  The retention curves, band width, tool penalty and primary item
  mappings are configurable. Rule changes affect future extraction only.

#### Phase 2.4.6 acceptance test

1. Build and install matching updated client/server versions; start an
   existing or new world and verify the `RPG_CORE_MATERIAL_QUALITY`
   startup line (16 mapped items by default).
2. Find a natural iron or copper pocket (or place test ores in Creative
   and switch back to Survival). Use the existing deposit inspection
   command to check same-pocket purity. Mine with a suitable pickaxe,
   alternating Rapid, Normal and Precise in the skill screen (K).
   Hover over each recovered raw ore: quality should be bounded by
   purity and Precise should retain at least as much as Normal or Rapid
   when skill, tool and deposit are otherwise the same. Banding can
   sometimes make results equal. Mining XP and existing notifications
   must remain unchanged.
3. Compare different pockets. Verify equal-quality raw items stack
   together and distinct bands remain separate. Put them in a chest,
   exit, reload, and check the tooltip persists. Check Fortune still
   changes only normal vanilla drop counts, not the grade calculation.
4. Verify no grade on ordinary Silk Touch ore blocks, survival-placed
   ore, ordinary stone and salvaged masonry; previously graded item
   metadata must not be overwritten. Try ancient debris and gold
   nuggets as well as common ores.
5. Run `bash scripts/test-core.sh` (81/81 standalone tests); the full
   NeoForge build remains unverified because Gradle's distribution
   download is blocked in the agent environment.

### Phase 2.4.7 — Secondary mineral recovery

Eligible normal/rich/self-drop ore harvests can now produce **Sulfur Trace,
Pyrite Trace, Nickel Trace, Zinc Trace, Silver Trace and Tainted Residue**.
These are registered stackable items with distinct IDs and temporary
vanilla texture references, not new ore generation. Their geology
descriptors were already present. Unregistered companion minerals remain
descriptive until a later material-content phase.

Recovery is computed once from the pre-award Mining level, chosen technique,
hidden familiarity, base tool proficiency and deposit stability. Default
retention (before familiarity and stability penalties):

| Style | Novice | Master | Max hidden bonus |
|---|---:|---:|---:|
| Rapid | 25% | 60% | +5 points |
| Normal | 45% | 80% | 0 |
| Precise | 65% | 95% | +5 points |

A 6% nickel deposit at novice Normal with familiar tools and full stability
earns 270 mass points from one harvest. One trace is 500 points (5% of one
conservative deposit unit). Two such valid harvests yield one trace and carry
40 points. Each material is floored independently; insufficient fractions remain
with the actor across legitimate harvests, save/reload, and dimensions.
Fortune and raw-block compression never multiply the secondary budget:
even rich ore supplies one unit. Vanilla counts, grade, XP and wear are
unchanged. Only deposits producing a mapped primary item can recover traces.

A dimension+position receipt is persisted even for a sub-trace recovery
credit; a duplicate or re-placed block cannot pay the same position again.
Survival-placed and piston-tracked blocks, fake/creative actors, cancelled
or failed harvests, wrong tools, ordinary Silk Touch ore, salvage, and
renewable crystal clusters are excluded. Creative setup still works for
new positions, but not to reset a receipt. Records are world-local and
server-authoritative; each actor has independent fractional carry.
Pre-mod/external placements remain an inherited provenance limitation.
The sparse ledger limits receipt, carry and survey collections to 2 million
entries each and fails closed for new entries at capacity. The world and RPG
files are not a single transaction; abrupt crash/rollback reconciliation
is not yet guaranteed.

Pyrite has an initial conservative sorting recipe: eight traces around an
empty crafting-table center produce one ungraded vanilla iron nugget.
Other traces are held as future reagent stock: sulfur for Alchemy, nickel
and zinc for alloying, silver for metallurgy and anti-corruption work,
tainted residue for magical research. Do not assign speculative crafting XP
or convert the remaining reagents before the processing phase.

World config: `rpg_core/secondary-recovery.rules` (enabled, relative
unfamiliarity/instability penalties, three style curves). Fixed trace
unit mass is part of the save format. `rpg_core/mining-field.dat` persists
receipts and carries using atomic file replacement; configuration is not
overwritten on restart.

### Phase 2.4.8 — Environmental extraction hazards

An accepted geological ore harvest may expose the miner to the single
strongest remaining environmental hazard. Defaults: dust when stability
is below 25%, geothermal heat above 80%, corrupted mineral exposure above
80%. Effects are temporary level-I Mining Fatigue, Slowness or Weakness,
respectively, at most five seconds per harvest. No random rolls, direct
damage, fire, block destruction or collapse. Ordinary stone, salvage,
renewable crystals, and invalid harvests do not trigger the effects.
Mining mastery and Precise extraction reduce duration; Precise hidden
familiarity mitigates further. Geological warnings remain internal; the simplified
Prospecting readout no longer exposes them (Phase 2.5c). Actual hazard frequency and duration need
play-balancing.

World config: `rpg_core/mining-hazards.rules` controls enablement, thresholds,
maximum duration (1–200 ticks) and mitigation. The initial design omits
support beams, wards and protective gear integration until relevant systems
exist.

### Phase 2.5 — Prospecting: exposed-deposit assessment (still available)

Craft a **Survey Lens** with one vanilla spyglass and one copper ingot
(shapeless). Hold it in the main hand and right-click an exposed deposit
within five blocks, or use the normal-player `/prospect` command while
aiming at the deposit with the lens. The server raycasts the first visible
block itself, requires a real non-Creative/non-Spectator player, and checks
existing provenance and loaded deposit eligibility. No arbitrary target
coordinates or operator permission requirement. In Phase 2.5a, ordinary rock
sampling also detects nearby deposits as described below.

Prospecting is a new visible practice-based skill (K screen). A first
survey of a pocket/family earns 16 Prospecting, 3 Perception and 2 Intellect
XP by default. At a genuinely higher survey tier, the same pocket can
earn one improved-observation award. Repeated scanning at the same or
lower tier earns no XP, including after reload. The journal is per actor
and stable deposit key, not per block or tool. Existing worlds receive a
backed-up additive rule migration; custom compatible definitions are kept,
and an explicit migration marker preserves deliberate disablement.

Exposed-deposit inspection now displays estimated primary and secondary
composition percentages at all levels (Phase 2.5c). Higher tiers narrow the
estimate intervals; ordinary players no longer receive stability, affinity,
environmental values or hazard diagnostics in their survey chat.
Tier thresholds scale with a custom skill cap. Reports are bounded observations,
not perfect values; the operator-only `/rpgdeposit` diagnostic remains unchanged.
No always-on map, sample-assay station or knowledge sharing yet. The same
immutable survey, recovery and receipt policies use UUIDs and shared
advancement rules.

### Phase 2.5a — Prospecting: live rock sampling

User correction: **the main purpose of Prospecting is finding hidden resources
by examining ordinary rock**, not just inspecting an ore block already exposed.
The Survey Lens now has two complementary uses:

- Hold the same Survey Lens and right-click natural stone, deepslate, granite,
  diorite, andesite, tuff, calcite, basalt, blackstone, netherrack, end stone,
  sandstone, terracotta, obsidian and other tagged host rock within five
  blocks. `/prospect` uses the same visible targeting and field report.
- Right-click an exposed ore for the compact primary and secondary composition
  assessment. Sneak + right-click or `/prospect inspect` explicitly uses
  that assessment, including on mapped minerals that are also host rock
  (calcite and obsidian).
- `/prospect focus iron` or `/prospect focus tin` while aiming at natural
  rock reports only that material (multi-word mineral names and full
  namespaced geological IDs also work). Focus does not change the range,
  bypass proficiency, or create another XP claim for the same site.

Field reports describe **real mineral-bearing blocks currently present** in
the loaded terrain, not conjectured procedural ore coordinates. Both vanilla
and the expanded catalog's stone, deepslate and rich variants are resolved
through the world's geological material mappings. One mineral family is
grouped into one signal, with its approximate simulated trace concentration
shown as a single estimated percentage (Phase 2.5c).
Novices see no direction or distance. Experienced prospectors see only the
general compass bearing and above/below indication of the nearest real source
of each mineral. For example:

```
Iron: 0.04%
Silver: 0.009%
```

At level 26 or above:

```
Iron: 0.035% — E, below
Silver: 0.0085% — N
```

Directions originate at the **sampled rock block**, not the player's eye or
starting position. Trace concentration is a deterministic gameplay signal:
each nearby real matching block contributes inverse-distance weighted trace
mass, rich blocks contribute twice as much, and the sum is capped at 5%.
It is not exact chemical composition or additional extractable material.
The displayed estimate is the midpoint of the existing skill-bounded trace
interval, converted from ppm to percent. Closer/more abundant sources
generally give stronger signals. Moving through tunnels and sampling again
narrows the location. Previously mined/depleted blocks immediately stop
contributing. No coordinates, nearest-distance bands, scan radius, signal
counts, coverage percentages, ore outlines, chunk-wide map, or client-supplied
locations are shown in the normal report. Capped results are listed
alphabetically rather than by distance; the focus query still works for any
mapped material.

| Default level | Internal search radius | Displayed direction | Detailed signals |
| ---: | ---: | --- | ---: |
| 1–25 | 8 blocks | None | 5 |
| 26–50 | 10 blocks | N/E/S/W and above/below | 7 |
| 51–75 | 12 blocks | 8 compass sectors and above/below | 9 |
| 76–100 | 16 blocks | 8 compass sectors and above/below | 12 |

Phase 2.5b originally removed novice bearings. Phase 2.5c also removes
distance and range from the public report, so low-level prospectors have to
compare percentages at different rock faces. Level 26 unlocks coarse bearing;
higher tiers retain the improved range and trace precision without exact
bearing or inclination. Internally, trace bands, search radius, distance bands,
focus, the XP journal and load safeguards continue to operate. Configuration
is in the existing world-local `rpg_core/prospecting.rules`; no migration is
needed. NPCs use the same compact readout at their own skill level and retain
their sample location so their employer can compare samples.
A reload is required for changes. The host-rock block tag is
`rpg_core:prospecting_host_rocks`; a host must also belong to the existing
natural Mining categories so placement provenance is tracked. This preserves
the established creative test-placement convention. Survival-placed or
piston-moved rock cannot be used as a survey sample, and excluded ores do
not contribute. Existing historical blocks or event-bypassing mods still
share the earlier provenance limitations. The sampled material itself
(e.g. calcite when sampling calcite) is omitted from hidden signals.

The server scans a bounded sphere using only already loaded full chunk
references, up to radius 20 (at most 33,400 off-center block reads).
It never loads or generates chunks for a survey. Missing coverage is
indicated with a short `Incomplete sample.` notice; an incomplete survey can show real detected signals
but earns no XP. No periodic world scans or background ore tracking. A
server workload guard accepts at most one field scan per tick and defaults to
a 10-tick per-actor debounce. This is an anti-spam guard, not a gameplay timer.

**Progression:** the first completed field observation in each 12x12x12
world cell earns the existing Prospecting action XP, including legitimate
fully sampled empty sites; higher detail earns another observation once.
Changing focus, repeatedly sampling, or mining a deposit and sampling the
same cell again cannot repeatedly award XP. Exposed-deposit assessments retain
their separate pocket journal. Both use actor UUIDs and shared progression
rules. The `mining-field.dat` reader preserves all earlier v1 claims, carries
and pocket observations, and writes a v2 extension only once there are field
observations. Back up before downgrading to older mod versions, which do not
support this new field record.

**Validation:** Phase 2.5c adds three compact report regressions (292/292 cumulative).
The prior 19 field-survey standalone tests also pass,
including novice orientation invariance, multi-sample discovery, and covering
sphere bounds, actual catalog mappings, distances and compass/vertical
directions, skill tiers, trace strength, live removals, incomplete reads,
multiple/focused signals, the rock tag, budgets, UUID parity and v1/v2
journal preservation. Real NeoForge compile and runtime behavior still require
the user-side build. To check in-game, hold the Lens and sample ordinary
stone before encountering ore; compare readings from several positions
without directional clues at novice level, expose and inspect the ore, mine
it and confirm the reading changes. Try a
focused search, placed rock, previously placed ore, several rock variants,
repeated samples and save/reload. No new Lens item or recipe is needed.

#### Combined mining acceptance (deferred until the larger slice is ready)

1. Build and start a **backed-up** test world. Confirm geology, material
   quality, secondary recovery and hazard startup lines. Verify the new
   Prospecting track appears without resetting existing XP.
2. Survey and mine same-pocket natural or Creative-test ores in Survival.
   Check stable estimates, hidden mode practice, primary grading, stacking,
   vanilla counts/XP, and actual trace accumulation. Normal versus Precise
   should improve retained material and secondary yield over several ores.
3. Verify Fortune affects only vanilla counts, and wrong tools, Silk Touch,
   survival re-placement, piston movement and renewable clusters cannot
   mint traces. Reusing a Creative-set position must not reset a secondary
   claim. Extract eight pyrite traces and confirm the conservative recipe.
4. Craft the lens; confirm right-click and `/prospect` work without operator
   privileges, no held lens/invalid blocks give no report or XP, and the target
   rock must be visible. Hidden ores can be detected through field samples
   but their exact coordinates cannot be inspected. Repeated surveys of
   one pocket or field cell do not grant XP. Survey a new cell or pocket
   and confirm the linked gains and HUD.
5. Inspect dangerous pockets and compare normal versus Precise extraction;
   verify the warnings and temporary effects, not direct damage or collapse.
6. Save/reload with partial carries and prior surveys; confirm quality,
   XP, recovery accounting and discovery deduplication persist. Repeat
   with grading disabled independently, and recovery/hazards disabled.
7. Run standalone tests (93/93 passed in the agent environment). NeoForge
   compile, runtime event ordering, recipes, textures, persistence and
   multiplayer synchronization remain pending on a machine with Gradle
   dependencies. Do not label these features fully runtime-verified yet.

### Phase 2.6 — Full ore and material catalog

The approved 62-material roster is now represented in the content catalog.
13 existing vanilla materials retain their native blocks, items, world generation
and art. The 49 custom conceptual materials comprise 34 new primary geological
families and 15 manufactured alloys. The original art is entirely new for
custom content; do not replace or redistribute Minecraft's existing textures.

| Group | Material identities |
|---|---|
| Natural metals (15) | Copper, Iron, Tin, Zinc, Lead, Nickel, Silver, Gold, Cobalt, Manganese, Chromium, Tungsten, Platinum, Titanium, Bismuth |
| Fantasy metals (4) | Veyral, Hushmetal, Aethral, Emberite |
| Nonmetal minerals (12) | Coal, Sulfur, Pyrite, Graphite, Calcite, Mica, Quartz, Saltpeter, Rock Salt, Redstone, Fluorite, Obsidian |
| Gems and crystals (15) | Diamond, Emerald, Lapis, Amethyst, Ruby, Sapphire, Topaz, Garnet, Opal, Onyx, Moonstone, Aquamarine, Ley Crystal, Null Crystal, Corrupted Crystal |
| Alloys (16) | Bronze, Brass, Steel, High-carbon Steel, Nickel Steel, Chromium Steel, Manganese Steel, Tungsten Steel, Titanium Alloy, Electrum, Nickel Silver, Netherite, Spellsteel, Wardsteel, Aethral Bronze, Embersteel |

**Content totals:** 84 custom mineable ore blocks (34 normal, 34 deepslate,
16 rare rich metal variants); 65 primary/raw/refined/alloy item IDs;
15 trace materials (six existing plus nine newly supported); one Survey Lens;
165 original 16×16 textures for the complete custom field-material catalog.
The native metal resources and Netherite retain their existing recipes.
See [the artwork atlas](docs/material-artwork-atlas.png).

#### World generation and extraction

Each custom family has a real ore configured/placed feature and NeoForge
biome modifier. Ore specs are authored in `scripts/material_catalog.json`.
Normal deposits replace stone and deepslate according to their host tags;
rich metal pockets replace deepslate, are rarer and drop two primary raw
units before Fortune. Ore-specific height ranges, spawn frequencies, cluster
sizes, tool requirements and biome restrictions are separate. The arcane
ores favour cave, deep-dark, or hot/badlands environments; actual placement
is biome/depth based, while the existing deterministic ley/heat/corruption
fields govern assessed properties. Custom generation affects **newly
generated chunks only**; it does not retroactively replace existing terrain.
No per-tick world scan or distant forced chunk generation was added.
Density and rarity values are provisional and need real exploration balance.

All new ores use natural Mining categories, validated receipt XP, tool
proficiency, wear, quality, existing provenance, geological surveys and
hazards. Rich variants require actual converted primary drops, so Silk Touch
does not train or produce extra trace resources. Fortune affects primary
quantity only; every valid harvest still contributes at most one secondary
deposit unit. Mixed composition is represented by deposit profiles and
physical trace drops; multi-family physical connected-vein simulation is
not implemented. Calcite and Obsidian receive profiles on existing natural
blocks. The original 25 geological mappings remain stable, with 111 total
mapped blocks and 52 primary item mappings after the additive upgrade.
Custom ore generation may be tuned/disabled by datapack overrides.

#### Processing and material identity

All 16 custom metal ore families yield a dedicated raw material and have
furnace and blast-furnace recipes to ingots. Fifteen new alloys have
conservative **starter shapeless** blending recipes, including consumed
nonmetal additives for steel. Metal outputs do not exceed the number of
metal inputs. This is an intentionally simple placeholder for actual
heat-aware Smithing/refining; no Smithing skill awards are added. Vanilla
recipes and the starter blending recipes produce ungraded results. Full
quality-aware processing, weighted quality/affinity conservation, specialized
equipment, spell functions and alloying facilities remain future phases.

Each of the 62 materials has its own 0–10 identity attributes: hardness,
toughness, density, heat resistance, arcane conduction, capacity and
suppression. These are game design attributes, not scientific measurements,
and are displayed as material information in tooltips. They provide data
for equipment and magic systems, not yet actual equipment-stat bonuses.

Newly harvested mapped primary resources now retain banded magical affinity
(10-point bands) and deterministic deposit traits in a separate versioned
custom-data record. High-ley copper/silver are Ley-charged; altered deposits
(including iron/gold) are Corrupted; hot nickel is Heat-enriched; deep
high-pressure diamond is Pressure-hardened; high-affinity quartz is
Resonant; high-affinity amethyst is Mana-saturated. Corrupted crystals are
inherently corrupted. Tainted residue remains a real recoverable trace.
These are environmental properties, not duplicative ore types. Legacy graded
stacks stay untouched; different trait or affinity bands do not merge,
including legacy stacks without properties. Current basic recipes do
not transfer these records, so valuable graded/altered raw stock should be
held for the processing integration.

#### Data, art and regression checks

- `scripts/material_catalog.json` is the single content manifest; generated
  Java registry descriptors and datapack assets are committed. Normal builds
  need no generator or Python dependency.
- Run `python3 scripts/generate-material-content.py` to regenerate with
  Python and Pillow (13.0.0 used for the reviewed atlas). `--check` verifies
  reproducibility. `python3 scripts/validate-material-content.py` checks the
  resource graph, original sprite dimensions/uniqueness, loot references,
  alloy input/output budgets, worldgen references, recipe IDs, and tool
  tags. Static validation is not a Minecraft datapack codec/runtime check.
- A world-local additive migration appends the new geology/quality families
  and backs up original files as `.pre-material-catalog.bak`. Existing
  vanilla and custom definitions are not overwritten, and a version-only
  disabled geology config stays disabled. Conflicting custom family or block
  mappings are skipped; the marker protects deliberate removal after upgrade.
  Secondary receipts, actor XP, surveys and old item data are untouched.
- Full content is registered under the Natural Blocks and Ingredients
  creative inventory categories. The six old trace IDs and Survey Lens are
  unchanged and have replacement original artwork; nine new trace IDs cover
  other mapped secondary descriptors.

#### Expanded combined acceptance gate

After a full NeoForge build: load a backed-up existing world and create a
fresh seeded test world. Check startup logs for catalog migration, newly
registered blocks/items, worldgen and recipe errors. Confirm ore features
appear in new terrain at their expected depths and biomes; use several
representative ores and rare rich deposits to check drops, Fortune, Silk
Touch, incorrect tools, provenance, XP, quality, trait tooltips and stack
merging. Craft a sample ingot and each early alloy. Review ore density and
visuals in-world and verify survey/recovery/hazard behavior with the same
combined test pass. Automated 100/100 pure Java tests and static asset
validation passed; full runtime compile, data loader and worldgen acceptance
remain pending.

**Mining gate:** the user reported the combined update was good and requested
the next major milestone. Record this as user-reported acceptance, not as
individually observed worldgen, migration or multiplayer test results.

## Phase 2.7 — Woodcutting and renewable forestry

Woodcutting is now a playable profession rather than a reserved action. It
uses the existing actor-independent XP ledger, HUD, skill curve, and
`rpg_core:harvest_log` rule (8 Woodcutting and 2 Strength XP by default).
Existing worlds already have this definition, so no progression rewrite is
needed. Custom award settings and disabled actions remain respected.

### Timber and harvesting

- 10 vanilla timber species: oak, spruce, birch, jungle, acacia, dark oak,
  mangrove, cherry, crimson, and warped. All 40 corresponding log/wood,
  stem/hyphae and stripped variants are recognized with their original
  vanilla block/item artwork, behavior and recipes.
- A completed axe harvest in Survival/Adventure by a real actor must produce
  the matching original log/stem item. There is one receipt per position per
  level tick, regardless of drop count, Fortune or duplicate events. Breaking
  with a bare hand, wrong tool, creative/fake player, or no matching drop
  does not train. Stripping wood alone does not train.
- Unlike ore, sapling/fungus regrowth at the same position can legitimately
  train again. Survival-placed logs (including crafted six-sided wood) and
  piston-moved timber are excluded from XP, grade and byproducts. A creative
  placement explicitly permits later normal harvest, consistent with Mining.
  After a confirmed removal of a placed block its exclusion is cleared;
  placing a sapling or fungus at an excluded position also clears it.
  A captured bonemeal-style multi-placement batch that actually replaces a
  growth starter with at least two newly generated timber blocks is treated
  as growth, not recycled log placement. This batch heuristic is intended
  for vanilla tree generation, not arbitrary multi-block placement mods.
- Separate dimension-local `rpg_core_wood_provenance` SavedData tracks only
  sparse exclusions, with the existing mineral provenance key untouched.
  No whole-tree scan, per-block tick, forced chunk load, tree auto-felling,
  or altered sapling growth rules. Logs placed before the mod was installed,
  direct command/world-editor changes, or event-bypassing mods cannot be
  authenticated. Stale exclusions after fire/piston/direct removal may
  conservatively suppress a later harvest until removal or sapling placement.

### Axe proficiency and tangible progression

A separate world-local `woodcutting-proficiency.rules` file uses the same
tested fixed-point policy as Mining, scoped to Woodcutting rather than Mining
XP. Default familiarity thresholds:

| Axe | Full familiarity |
| --- | --- |
| Wooden | Level 1 |
| Stone | Level 5 |
| Golden | Level 10 |
| Iron | Level 15 |
| Diamond | Level 30 |
| Netherite | Level 50 |

No equipment lock: unfamiliar axes work with up to 35% lower timber
harvesting speed and up to 25% additional normal durability attempts.
Extra wear accumulates fractionally on the same physical axe with a separate
custom-data key. It uses normal server durability damage, respecting
Unbreaking and tool break behavior. Wear applies to completed axe harvests
of placed timber too; placement exclusions only control material recovery
and XP. Profile and enabled-species mask synchronize at login, level-up and
read-only sheet requests. The Forestry tab of the K skill sheet displays
speed, wear, familiarity and the next improvement; axe tooltips and
`/rpgwoodcutting` show the same values. Mining extraction styles do not
affect Woodcutting. Network protocol 8 requires matching client/server mod versions.

### Timber quality and byproducts

World-local `forestry.rules` defines enabled species, base site quality,
hardness, flexibility, density and max bark/resin recovery rates. Each
16x16 horizontal site derives a stable quality adjustment from world seed,
dimension and species, not from random rerolls or the player. Base timber
quality is retained by 60% at novice and 100% at mastery, with an additional
soft unfamiliar-axe penalty; results round down to 5% bands and never exceed
site quality. Matching original timber drops get the same existing material
quality metadata and visual tooltip as ores, but no unrelated magical traits.
Hardness, flexibility and density are species descriptors, currently shown
by `/rpgwoodcutting` while holding a log; equipment uses are future
Woodworking/Crafting systems. Vanilla plank and stripping recipes do not
transfer timber quality yet; metadata is lost when placing the log.

Two new ingredients, **Tree Bark** and **Tree Resin**, have original
transparent 16x16 sprites, item models, creative Ingredients entries and
starter shapeless recipes: three bark -> one brown dye; one resin and one
stick -> two torches. These are basic uses ahead of leatherworking,
woodworking, adhesives and alchemy. Spruce is particularly resin-rich;
birch and oak give more bark. Stripped timber and Nether fungus species
yield no byproducts. Recovery grows with mastery and tool familiarity and
uses fractional mass carry rather than a probability roll. At most one
combined material unit of mass is earned per block. An actor's independent
bark/resin remainders persist in world-local `forestry.dat`; renewable
timber does not use permanent geological claims. Actual whole-unit yields
can make use of carry from multiple prior legitimate harvests. The two
benefits, grading and recovery, can be tuned or independently disabled.

The new pure rules and saves apply to player/NPC UUIDs alike. Actual NPC
entity adapters, tree tending objectives and settlement wood supply are
reserved for their own roadmap milestones.

### Acceptance

115/115 standalone Java tests pass (15 new forestry cases). Run:

```bash
python3 scripts/generate-forestry-content.py --check
python3 scripts/validate-material-content.py
bash scripts/test-core.sh
./gradlew --console=plain build
./gradlew --console=plain runClient
```

Use a new or backed-up world. In Survival, harvest five natural logs with
a wooden axe (+40 Woodcutting, +10 Strength XP; level 2 from zero), inspect
the K Forestry tab and axe/timber tooltips, and compare to a higher-tier
axe. Then harvest planted/grown trees, spruce and birch, stripped logs and
Nether stems. Check bark/resin yields and starter recipes, confirm
Survival-placed and piston-moved blocks do not yield XP or byproducts,
creative-placed blocks still train when harvested in Survival, and verify
the same site can train after regrowth. Verify wrong tool, creative breaking,
duplicate drops, exact wear, and save/load of XP and fractional carry.
Check Mining and Prospecting coexist unchanged. A full NeoForge build could
not run in this agent environment because the Gradle distribution download
is blocked; runtime/UI/multiplayer and actual tree growth checks still require
the combined playtest.

Next major profession: Smithing, using the extensive ore and alloy catalog.
Woodworking and quality propagation through material processing are also
needed for the broader crafting/knowledge phase.

## Phase 2.7a — Magical forestry

Six original magical species supplement the ten vanilla species, with 24 additional
recognized timber forms (64 total). Each species has a complete set of log, all-bark
wood, stripped log, stripped wood, planks, leaves, sapling and its own resin.
The blocks are real registered blocks, not renamed vanilla items; saplings use the
same tree feature as natural generation and can be grown from bonemeal or natural
growth. Leaves decay normally, can drop their own saplings, and are collectible
with shears or Silk Touch. Axe stripping retains the original log axis. Four
timber forms craft into species-specific planks; four logs craft three wood blocks.

| Species | Habitat | Primary intended crafting niche | Crown |
| --- | --- | --- | --- |
| Leywood | Forest, flower forest, birch forests | Maximum arcane conduction; ley-charged and resonant | Rounded, uneven, branch-supported |
| Aetherbloom | Flower forest, cherry grove, meadow | Maximum mana capacity; mana-saturated | Airy, flowering lobes |
| Hushwood | Dark forest, old-growth taiga | Maximum suppression; negligible affinity | Slender pine or layered conifer |
| Emberbark | Savanna, wooded badlands | Maximum heat resistance; heat-enriched | Uneven, fan-like or split crown |
| Moonwillow | Swamp, river, grove, snowy taiga | Flexible resonance stock | Low spreading or weeping canopy |
| Blightwood | Dark forest, swamp, mangrove swamp | Corrupted high-affinity stock | Tall, crooked and sparse |

Each species uses distinct physical and arcane material ratings shared with the
existing material property query. Those values are exposed in tooltips now;
future woodworking, enchanting, alchemy and magic will consume these properties.
No automatic spellcasting, ward, or mana-storage behavior is implemented yet.
Most leaves emit faint light; Hushwood is dark. Emberbark wood does not spread or
catch ordinary fire from the configured block fire behavior (leaves remain
flammable). This does not grant fire immunity to item entities.

The existing Woodcutting skill grants the same completed-action XP, proficiency,
wear, site quality, natural/placed-log provenance and bark rules for magical trees.
Harvested timber includes the species' intrinsic magical affinity and relevant
traits when quality is enabled. Fractions of magical resin are tracked separately
by actor UUID and species, so generic resin and different magical resins cannot
be converted into one another or multiplied by Fortune. Old fraction records
remain readable; the next dirty save writes forestry data version 2.

Existing worlds automatically get the six new default forestry rules on first
server startup, backed up to `forestry.rules.pre-magic-trees.bak`. Custom rules
and disabled quality/recovery settings are preserved; an empty catalog stays
disabled and a later removal is respected. Trees generate only in newly
generated chunks of the listed biomes. Existing worlds can also acquire saplings
through the Creative Natural Blocks tab. Both client and server must be updated
together (network protocol 9).

Artwork: [original texture atlas](docs/magic-tree-artwork-atlas.png). The 48 original
16×16 textures, models, state variants, loot tables, worldgen, species registry,
and language entries are generated from `scripts/magic_tree_catalog.json`.
Numerical stats and rarity are provisional pending real gameplay balancing.

### Acceptance

138/138 standalone Java regression cases pass, including the magical forestry
catalog, migration, species-specific fraction save/load, and resource completeness.
Asset generation checks also pass. Full NeoForge build, natural generation,
tree growth and in-game art/loot/lighting/stripping are pending runtime validation.

```bash
python3 scripts/generate-magic-tree-content.py --check
python3 scripts/validate-magic-tree-content.py
python3 scripts/generate-material-content.py --check
python3 scripts/generate-forestry-content.py --check
python3 scripts/validate-material-content.py
bash scripts/test-core.sh
./gradlew --console=plain build
./gradlew --console=plain runClient
```

In a disposable test world, obtain all six saplings from Creative or with
`/give @s rpg_core:leywood_sapling` (substitute the species ID). Grow each with
bonemeal on open dirt, inspect rendered models and light, harvest in Survival
using an axe, compare material traits, collect and regrow saplings, strip a
horizontal log, craft planks and all-bark wood, and check species-specific resin
drops and the Forestry skill panel. Verify player-placed log recycling does not
train or produce magical resin. Explore fresh chunks of each habitat and confirm
generation. Test an existing backed-up world for migration and XP retention.

### Phase 2.7b — Natural variation in magical tree growth

Each magical species now selects one of three native tree configurations with
equal probability at growth time. The six original configured-feature IDs remain
stable, so both bonemeal/natural sapling growth and terrain generation use the
improved shapes without registry or save migrations. Random trunk heights,
branch directions, crown sizes and foliage holes make repeats of the same form
vary as well. Native tree placement retains normal leaf-distance updates,
decay, and obstruction checks.

| Species | Three growth forms |
| --- | --- |
| Leywood | Compact, branched, mature |
| Aetherbloom | Spreading, flowered, tall |
| Hushwood | Spindled, layered, ancient |
| Emberbark | Fan, twin, broken |
| Moonwillow | Low, wide, weeping |
| Blightwood | Crooked, split, gnarled |

Moonwillow uses hanging foliage with a higher chance of extended skirts;
Blightwood has sparse, broken foliage; Emberbark retains its dry, spreading
silhouette. Existing trees are unchanged; grow new saplings or explore new
chunks to see these forms. Existing block and item IDs, artwork, forestry
rules, loot and world-generation rarity are unchanged. Log and leaf quantities
per tree can vary with its growth form.

Verify the growth graph, native feature data and existing resource linkage:

```bash
python3 scripts/generate-magic-tree-content.py --growth-only --check
python3 scripts/validate-magic-tree-content.py
bash scripts/test-core.sh
./gradlew --console=plain build
```

In a disposable Creative world, grow at least six saplings of each species
with bonemeal on open dirt, leaving 16 blocks between them. Compare crowns
within a species and across species, check leaves remain attached after random
ticks, and check normal harvest and decay after removing supporting logs.
To examine an individual form, use e.g.
`/place feature rpg_core:moonwillow_tree_weeping` on an open dirt surface.
Full in-game growth and registry decoding remain pending runtime validation.

## Phase 2.8 — Woodworking and modular timber components

Woodworking is an independent, practice-based skill. A purpose-built **Woodworking
Bench** opens an original, compact workshop interface with slots for timber,
a woodworking kit, optional string and the real completed output. It shows
available operations, the actor's skill level, the proposed workmanship and
material grade, tool wear and bow durability before the player commits. There
are no skill-level recipe gates: choose the operation directly, then retrieve
the result from the output slot. A full/incompatible output prevents further
processing until collected. The bench uses a private temporary menu, like a
crafting table; remaining inputs, tools and completed output return through
the usual container cleanup when closed. It is not a shared storage block.

**Starter recipes:** craft the bench from planks, sticks and flint in a normal
crafting table (top row three planks, middle row stick/flint/stick, bottom
row stick/empty/stick). Craft a woodworking kit using three units of the chosen material (M)
and two sticks (S) in this pattern:

```text
MM.
.MS
.S.
```

The four kits use flint, bronze, vanilla iron and steel respectively.
All have finite durability; stronger kits offer higher precision ceilings
but are less familiar to novices. Higher skill gradually removes the
precision penalty and additional nominal wear. Woodworking rules are
world-local and configurable in `woodworking.rules`, including novice
precision, grade bands, unfamiliarity penalty, each kit's familiarity,
precision ceiling and additional wear, and each operation's difficulty
and wear. The server checks nominal remaining kit durability before
committing a batch; normal Minecraft durability damage is applied afterward.

| Operation | Consumes | Produces | Woodworking XP |
| --- | --- | --- | ---: |
| Saw boards | One log/stem/wood (any accepted form) | Four sawn boards | 6 |
| Square beam | One log/stem/wood | One squared beam | 8 |
| Shape haft | One board or plank | One tool haft | 8 |
| Cut shafts | One board or plank | Two shafts | 8 |
| Cut bow stave | One squared beam | One bow stave | 8 |
| Shape staff | One squared beam | One staff blank | 8 |
| Carve fittings | One board or plank | Two carved fittings | 10 |
| String bow | One bow stave and three string | One functional bow | 14 |

All operations preserve species identity; no wood mass is created and no
operation turns components back into higher-volume timber. The 16 wood
families (ten vanilla, six magic) each have eight distinct inventory
products: 112 intermediate components and 16 real bows. The four
woodworking kits and one bench are also registered. Species-specific
building boards can convert to plain matching planks; shafts with flint
and feather can make ordinary arrows. These vanilla conversions intentionally
end the graded chain and do not train Woodworking, so they cannot be used
as reversible XP loops. Shafts, hafts, beams, staff blanks, staves and
fittings are tagged for future Smithing, carpentry, Artificing, and magic.

### Material inheritance and active equipment effects

Workmanship is a separately versioned, banded value. It is derived from
Woodworking level, the kit's precision ceiling and familiarity, operation
difficulty, and the preceding component's workmanship (if any). Each
processing step may preserve or reduce quality but never increases the
source timber grade or improves an existing component by reshaping it.
A valid source's species identity, grade and magical traits follow the
material through successive operations. An ungraded source stays ungraded;
incompatible material metadata is not propagated. Naturally graded magic
wood retains its arcane traits even on the finished bow.

Each bow is a real `BowItem` with its own original held/draw art, ordinary
vanilla ammunition and bow enchantment compatibility tags. Actual maximum
durability is set on the crafted item from the species' flexibility,
toughness and density, retained material quality and workmanship. Flexible
Moonwillow, for example, can make a more durable bow than dense Hushwood.
Ungraded input is treated conservatively for durability, never assigned a
fabricated high quality. The bow does not gain bonus projectile damage,
spellcasting or active suppression yet; those belong to later skills.

Quality, inherited traits, workmanship, species flexibility and actual bow
durability appear in item tooltips. The intrinsic material properties
query now recognizes ordinary timbers and all woodworking products.
The six magical families retain their distinct material characteristics
and are not a linear tier ladder. Physical kit durability and material
ratings are provisional balancing choices.

### Authority, multiplayer, and persistence

The client sends only a requested operation button index to the active
vanilla container. The server revalidates ownership, proximity, active
bench, real Survival/Adventure actor, item IDs, amounts, current kit
durability, the current UUID skill, and exact output stack compatibility.
No client provides XP, quality, recipes, counts or material identity.
The output is prepared and checked before consuming input, binder or
tool wear. Only after the operation has completed does the existing
ledger award one configurable action (with linked Strength/Dexterity XP);
collecting output or converting items in vanilla recipes awards nothing.
Repeated valid requests consume fresh stock every time. A disabled
progression action continues to permit crafting without XP. Creative
players can inspect or obtain components but actual workshop operations
train only in Survival/Adventure; fake players are rejected.

Existing worlds automatically append the new skill and five action
definitions, with `progression.rules.pre-woodworking.bak` backup. Existing
XP, customized curves and actions remain unchanged. The migration does
not re-add deliberately removed entries after its marker is installed.
Both client and server require matching mod versions (protocol 10).
The pure planner and skill ledger are shared for player and NPC UUIDs;
the actual NPC work order adapter remains a later milestone.

### Acceptance

150/150 pure Java tests pass, including all timber families, recipe mass
conservation, malformed settings, low-level tool eligibility, durability,
material and workmanship inheritance, output capacity, player/NPC parity,
rule migration and resource presence. The independent resource validator
checks 128 product definitions/model sets, four kits, a bench, 22 ordinary
starter/conversion recipes and 184 unique 16×16 original artwork textures,
including 48 bow drawing frames. [View the artwork atlas](docs/woodworking-artwork-atlas.png).

```bash
python3 scripts/generate-woodworking-content.py --check
python3 scripts/validate-woodworking-content.py
python3 scripts/generate-magic-tree-content.py --check
python3 scripts/generate-material-content.py --check
python3 scripts/generate-forestry-content.py --check
python3 scripts/validate-material-content.py
bash scripts/test-core.sh
./gradlew --console=plain build
./gradlew --console=plain runClient
```

In a disposable or backed-up world, craft the bench and a flint kit.
Open it in Survival, insert graded oak or magical logs plus the kit,
and run the eight operations using the appropriate intermediate input.
See the Woodworking skill in the K sheet and the normal XP HUD. Compare
an ungraded log, a graded natural log, and a creative-source plain log.
Check stage-to-stage quality and traits, kit wear, button previews,
shift-click transfer and cleanup on close, logout or bench destruction.
Try wrong inputs, too little string, near-broken tools, a full output,
and fast repeated clicks. Verify no XP or item duplication from failed
operations. Craft and shoot several different bows, confirming pulling
frames, durability, repair/enchantment behavior (if using vanilla
enchantments), and that ordinary magic behavior is not present yet.
Check existing-world startup and saved XP. Actual NeoForge build,
UI, item transaction, wood growth and gameplay validation remain pending
because the Gradle distribution is inaccessible in the agent environment.

## Phase 2.9 — Smithing, metallurgy and modular tools

**Historical milestone:** progressive shaping in Phase 2.9a below replaces instant shaping; the base ore, fuel, assembly and repair systems remain.

The Metalworking Forge and Smithing Anvil are dedicated, server-authoritative
workstations with real input and output slots, not crafting-menu placeholders.
Both stations must be used in Survival/Adventure to complete operations.
The former Smithing track and existing forge_item award are retained.

### Starter equipment and workflow

* Forge: eight cobblestone surrounding a furnace.
* Anvil: three iron ingots across the top, cobblestone in the center and
  across the bottom.
* Hammer: three cobblestone across the top and a stick in the center;
  bronze, iron and steel versions use the respective ingot and a
  woodworking tool haft. Higher grades improve workmanship ceilings.
* Coke: smelt coal in a furnace for an optional higher-heat fuel.
* Insert raw ore drops or mined metal ore blocks into any of the three
  metal slots, add fuel and choose Smelt (Phase 2.9c; formerly Refine).
  The first raw stack is processed in batches of up to eight ingots.
  Existing furnace and crafting-table recipes still function but do not
  preserve geological grade or award Smithing action XP. Netherite is
  obtained by smelting ancient debris into scrap, then alloying 4 scrap + 4 gold.
* Alloy: place ingredients in A/B/C in any order, add sufficient fuel.
  Browse all 16 formulas with the forge Recipe buttons and hover the
  selected formula for the required ingredients and heat. Outputs reflect
  the exact catalog ratio and consumed mass, not all items in each slot.
* Heat one, two or three ingots with one fuel per billet. Move the billets
  into the anvil, insert a hammer, and shape the required component while
  heat remains sufficient. Unworked billets can be reheated or cooled into
  ingots without XP or quality improvement. Heat is stored with an
  overworld game-time stamp (does not reset on world reload or dimension
  travel); abandoned billets cool lazily as loaded-world game time passes.
  This is an abstract gameplay heat scale, not physical temperature.
* Shape sword blade (2 billets), axe or pickaxe head (3), shovel head (1),
  hoe head (2), plate (2), or two fittings (1). Assemble a head/blade +
  any one of the sixteen species-specific woodworking hafts at the anvil.
* Repair a damaged forged tool with one matching ingot and hammer. The
  original stack data and enchantments survive; only damage changes.
  Vanilla repairs/enchantments remain available where supported.

All 35 metal identities (19 natural/fantasy, 16 alloys including netherite)
support the same 13 item forms: 455 material-specific items, including
175 functional swords, axes, pickaxes, shovels and hoes. Each started
with original grayscale art; a client color handler applies material
tints and separate actual wooden haft tint layers. See the
[Smithing artwork atlas](docs/smithing-artwork-atlas.png).

Material grade and magical traits remain separate from workmanship.
Refining is skill-capped; alloy quality is a consumed-metal-mass weighted
grade, capped by workmanship; corruption is inherited if any graded
contribution is corrupted, other flags require half the mass.
Unknown/foreign quality is not fabricated, and mixed graded/ungraded
alloys remain ungraded. Previous workmanship caps subsequent operations.
Heat alone cannot raise grade. The actual tool components use intrinsic
metal hardness/toughness/density, skill-dependent workmanship, metal grade,
and haft quality/workmanship/flexibility/density to set durability, mining
speed, attack damage and speed. The harvest tier derives from intrinsic
metal properties; forged tools use the existing Mining/Woodcutting
proficiency rules via their actual tier, or explicit per-item config.

The five completed actions award Smithing XP: refining, alloying, shaping,
assembly and repair. Heating/cooling award none. The station checks actual
input counts, hammer durability, heat, station validity, and exact output
stack capacity before consumption. The pure planning policy is shared
by actor type; NPC task adapters are still future work. Configuration:
world-local `smithing.rules` controls fuels, cooling, workmanship, repair
fraction, hammer thresholds and operation difficulty/wear. The skill rule
migration adds only missing new actions, preserves current levels and
custom awards, backs up rules as `progression.rules.pre-smithing.bak`.
Retain the phase marker to keep custom disabled actions disabled. Client
and server must use the same version (network protocol 11).

### Verification

```bash
python3 scripts/validate-smithing-content.py
python3 scripts/validate-material-content.py
python3 scripts/validate-woodworking-content.py
bash scripts/test-core.sh
./gradlew --console=plain build
./gradlew --console=plain runClient
```

164/164 standalone tests passed, including 14 new Smithing checks.
Asset generator checks and independent resource checks passed. Minecraft
build/runtime validation is still pending because the Gradle download
was inaccessible in the development environment. A disposable-world
smoke test should verify station recipes, raw grade transfer, all 16 alloy
recipes, cooling/reheating, incorrect fuel, repair/enchantments, all five
tool types and actual mining drops/speed, hammer wear, output overflow,
rapid clicking, shift-click, closing stations, multiplayer and save/reload.

Plates and fittings are genuine intermediate stock for the next armor,
machinery, and equipment milestones. Actual armor, casting, advanced
metal heat treatment, and active magical effects are not yet implemented.
The initial balance values are tunable gameplay defaults, not final balance.

## Phase 2.9a — Progressive forging and shared NPC commissions

The previous instant shape buttons now **start** a portable, unstackable
workpiece. One new item per metal (35) brings the catalog to 490 Smithing
forms. Existing finished heads, plates, fittings, equipment and grades
remain valid. All 245 material/shape combinations use this same new policy.
There is no random timing minigame or separate NPC recipe shortcut.

### Manual work at the anvil

1. Prepare the required hot billets and a hammer. Select the intended
   blade, head, plate or fitting. The action consumes the full billet mass
   and setup wear but awards no XP. If exactly enough billets were in
   the stock slot, the new workpiece remains in that slot. Otherwise take
   it from Output and move it to Stock.
2. The anvil now shows the current and target length, width and socket,
   a live abstract shape preview, face, strike force, defects, permanent
   strain, recovery state, and temperature. The workpiece recipe cannot
   be changed to reclaim metal or obtain extra output.
3. **Draw** advances length, **Spread** width, **Punch** socket.
   Heavy strikes advance 2 units (3 with sufficient mastery, heat and
   suitable metal hardness); **Force** switches to light taps of one unit.
   **Turn** alternates faces. Striking consecutive blows on the same face
   produces correctable defects; heavy overshoot and heavy blows near
   minimum heat add permanent strain. Completed dimensions cannot award
   additional progress through repeated strikes. Strike cost and an eight
   tick default recovery interval apply equally to all actors; elapsed
   time alone never completes anything.
4. **Dress** planishes surface defects with further heat and hammer wear;
   it cannot remove permanent strain or improve the workmanship ceiling.
   Workmanship remains limited by the least favorable prior handling and
   hammer/skill capability. Grade and traits are carried separately.
5. If the workpiece gets cold, carry it to the Forge and select **Heat 1**
   with one or two fuel units depending on its original billet mass.
   Reheating preserves geometry, grade, defects, strain, cadence, and
   workmanship. The workpiece cannot be cooled back into loose ingots.
   Ordinary closing, transporting, dimension changes, and world reloads
   preserve the same versioned bounded item state; elapsed loaded-world
   time still cools it.
6. **Finish** becomes available only when all geometry targets are
   reached; it may be done cold and with a broken/missing hammer. The
   result is the originally selected component, with workmanship reduced
   by remaining defects and strain. The workpiece is consumed, output
   capacity is checked first, and the single original forge_item action
   XP award occurs only then. Assembly and repair use their existing
   completed-action rules. A blocked output cannot consume anything.

The actual strike actions swing the actor's arm and play an anvil sound.
Wear is now deterministic for both players and NPCs: the nominal wear
is subtracted directly from hammers without enchantment/random wear rolls.
There is no skill gate; beginner smiths can make every component, if
they have the required supplies and time to perform the operations.

### NPC integration

`SmithingWork` contains the actor-independent progress state and each
transition. `SmithingOrder.next` can plan a commission from available
ingots through heating, shaping, reheating, finishing and haft assembly;
it reports missing stock, fuel, hammer, haft, incompatible stock,
or recovery. No decision generates resources or awards XP.

`SmithingStationActions` is the trusted, server-thread-only execution
adapter. Both a real player's menu and a living NPC entity can call the
same preview and execute methods, with their actual six-slot work
inventory, the correct loaded station, and the normal distance/alive
checks. The actor UUID is read from that entity; its own skill level
and existing progression ledger are used. Fake players are rejected.
`adviseOrder` is a read-only task-planner interface; `recommendWork`
provides the next action at an anvil. To use these methods, NPC job code
must control its inventory, travel to and reserve a station, transfer
outputs, and supply required fuel/materials. There is no client packet
that accepts an arbitrary actor, item or UUID.

This is shared NPC-capable execution and deterministic task planning,
not autonomous villagers or a new NPC colony system. Actual autonomous
pathing, work assignments, storage/reservations and scheduling remain
future work.

### Configuration, migration and testing

The new default `smithing.rules` adds `work_cadence`, `impact_heat`,
`defect_penalty`, seven action balances, and seven length/width/socket
targets. Existing Phase 2.9 files continue to parse with default values
for these new optional definitions without overwriting custom old
settings or resetting XP. Workpiece targets are snapshot on creation.
Client and server must use the same version (network protocol 12).

```bash
python3 scripts/validate-smithing-content.py
python3 scripts/validate-material-content.py
python3 scripts/validate-woodworking-content.py
bash scripts/test-core.sh
./gradlew --console=plain build
./gradlew --console=plain runClient
```

176/176 offline tests pass, including 12 additional progressive-forging
checks. The simulations exercise every metal/shape pair with novice and
master skills and all 175 equipment commissions from ingots through
assembly, using shared actions. Tests also cover cold work, recovery,
overshoot, facing, dressing, reheat, missing supplies, invalid state,
no setup/strike XP, completed award parity, and legacy rules.
Resource regeneration and structural validation pass. Actual NeoForge
build, user interface rendering, networking, entity and NBT round trips
still require the local Minecraft smoke test; the remote Gradle download
is inaccessible from the development environment. For a smoke test, make
a pickaxe head, intentionally create a surface flaw, dress it, try cold
stock and reheating, close/reopen the menu mid-process, finish and
assemble using a graded haft. Verify no XP arrives before finishing and
the output tooltip reflects the actual craftsmanship.

## Phase 2.9b — Casting, heat treatment, armoring and shields

Three original stations expand the existing Forge and Anvil. All 35 metals
now also have a cast blank, four armor pieces and a shield: 700 metal-specific
item identities in total, including 175 tools and 175 protective items.
The [Smithing artwork atlas](docs/smithing-artwork-atlas.png) includes the new
station, mold, blank and inventory sprites. The
[armor artwork atlas](docs/armor-artwork-atlas.png) includes the material
palettes and original worn armor textures (two UV layers for each metal).
Shields have separate held/blocking model transforms and use the material
color plus a tinted woodworking board layer.

### Casting

- Craft a Casting Table using three bricks, two iron ingots, a furnace and
  three cobblestone; craft a reusable clay-and-brick mold for any of the
  seven existing component shapes using its recipe-book recipe.
- Place matching ingots in Stock, the desired mold in Secondary and
  sufficient fuel in Fuel. **Pour** consumes the same metal mass as manual
  forging, one fuel per two ingots rounded up, and mold wear. Fuel must reach
  the metal's melting threshold; molds have 24 base durability.
- A portable cast blank retains the mold shape, heat, grade, traits and
  craftsmanship. Allow it to cool, or replace the mold with a water bucket
  and choose **Cool cast**. Forced cooling sacrifices workmanship and
  returns the empty bucket. Remove the bucket before demolding.
- **Demold** releases the exact original component count (two for fittings)
  only once, and awards casting XP. The default casting workmanship ceiling
  is 80%; a skilled hand-forged component can exceed it. Cast stock has
  different durability and tool-performance properties.

### Heat treatment

Craft the Quenching Trough from four iron ingots, a bucket and three
cobblestone. Quenching oil is a provisional shapeless recipe of two wheat
seeds and a glass bottle. Heat a *finished component* at the Forge with
**Heat 1**, transfer it to the Trough and select an applicable treatment.
Treatment effects are deterministic gameplay abstractions, not real-world
metallurgy instructions.

| Treatment | Durability multiplier | Tool speed multiplier | Attack multiplier |
| --- | ---: | ---: | ---: |
| As forged | 1.00 | 1.00 | 1.00 |
| Cast | 0.85 | 0.92 | 0.92 |
| Water quenched | 0.80 | 1.15 | 1.12 |
| Oil quenched | 0.90 | 1.10 | 1.08 |
| Tempered | 1.25 | 1.06 | 1.06 |
| Annealed | 1.10 | 0.88 | 0.90 |

Sixteen eligible metal types support hardening. Water/oil quenching uses
the corresponding medium and returns the empty container. Quenched stock can
be warmed at the Forge using **Warm** and tempered at the Trough at its
material-specific moderate temperature. Annealing is available for untreated
or cast components across the catalog; it favors durability over sharpness.
These are one-way treatments to prevent repeat XP/stat exploits. Reheating
alone gives no skill XP. Treatment survives final assembly; a plate's
treatment also affects armor protection and durability.

### Armoring

Craft an Armorer Bench using three iron ingots, two bricks, a crafting
table and three cobblestone. Use cool completed plates and matching metal
fittings, leather lining or woodworking boards, and a hammer.

| Equipment | Plates | Fittings | Lining / backing |
| --- | ---: | ---: | --- |
| Helmet | 2 | 1 | 1 leather |
| Chestplate | 4 | 2 | 2 leather |
| Leggings | 3 | 2 | 2 leather |
| Boots | 2 | 1 | 1 leather |
| Shield | 2 | 1 | 2 boards of one species |

Armor supports native armor slots and material-specific worn rendering. The
crafted stack has actual material/quality/workmanship/treatment-dependent
durability, armor, toughness, knockback resistance and movement penalties.
Shields use native Minecraft blocking with a custom metal and timber model,
material-dependent durability and handling penalties. Their board species,
grade and craftsmanship are retained. Existing anvil repairs accept matching
ingots and preserve equipment metadata. No new level gates were added.

### Shared authority and NPCs

The station adapter handles all five stations, including cast/heat
operations and armoring, with the same inventory, supplies, output-capacity,
distance, wear and skill checks for players and living NPCs.
`SmithingMetallurgy` exposes read-only `castingOrder`, `treatmentOrder`
and `protectionOrder`; the server adapter exposes `adviseCasting`,
`adviseTreatment` and `adviseArmor`. An NPC job must still transport
supplies, reserve stations, transfer outputs and move to the station.
Autonomous NPC work assignments and navigation are not yet implemented.

### Compatibility and verification

Existing item IDs, gear, workpieces, XP and custom rules are preserved.
Previously saved configurations receive default optional metallurgy settings.
A separate migration adds the three completed-action XP definitions
(`cast_metal`, `treat_metal`, `assemble_armor`) only where Smithing is
enabled, preserving customized definitions and backing up migrated rules.
Client and server must run the same version (protocol 13).

All 187 standalone tests pass, including the 245 casting metal/shape
combinations, 175 protection identities, treatment eligibility, material
inheritance, real calculated equipment stats, supply costs, invalid actions,
legacy migration and NPC planning. All three content validators pass,
including 70 worn armor textures and 35 blocking shield models.
The Minecraft build and live rendering still require a local test:
the Gradle wrapper could not download its distribution in this environment.

For the next in-game acceptance test, forge or cast a steel component,
quench and temper it, assemble a tool, compare its actual stats, construct
and wear armor, block damage with a shield, repair both, and verify output
and metadata after reopening the world.

## Phase 2.9c — Accessible metal ore smelting

Use the existing **Metalworking Forge** (eight cobblestone around a furnace
in the crafting table; block ID `rpg_core:smithing_forge`). Place it and
open it in Survival/Adventure. Put any of the following raw drops or ore
blocks into Metal A, B or C and fuel in the Fuel slot; press **Smelt**.
No hammer or minimum Smithing level is required. From left to right the forge
selects the first raw stock, leaving the other stacks alone.

* All nineteen natural metal drops: copper, iron, gold, tin, zinc, lead, nickel,
  silver, cobalt, manganese, chromium, tungsten, platinum, titanium, bismuth,
  veyral, hushmetal, aethral and emberite. Each raw drop produces one matching
  ingot.
* The 48 custom stone, deepslate and rich metal ore blocks are also supported,
  plus vanilla copper, iron and gold ore/deepslate ore and nether gold ore.
  Ordinary ore produces one ingot per block; a rich ore block produces two.
  No Fortune bonus or extra grade is generated by the forge.
* Ancient debris produces netherite scrap, not a finished netherite ingot.
  Netherite and the other alloys still use their separate Alloy recipes.

The forge spends one real fuel item per ingot/scrap and processes up to eight
outputs per action, limited by available ore and fuel. Higher-heat metals may
require coal, coke (smelt coal in a furnace) or blaze powder instead of charcoal.
The forge displays the supplied and required fuel heat, and the Smelt tooltip
shows the output and yield. A full or incompatible output slot blocks the
operation without consuming supplies. Take the existing output first if it
cannot fit the next batch. Grades and inherent traits are retained when known,
subject to the existing workmanship ceiling; ungraded material stays ungraded.

Each output earns the existing configured refine_metal action award (default
6 Smithing XP), preserving the experience per ingot from individual smelting.
The NPC explicit Smithing order `op:REFINE` uses the exact same validated plan,
real supplies, fuel and output: load ore in any of its first three supply
slots and fuel in the fourth. A carried hammer is not required or consumed.
NPC standing-order quotas still count work actions/batches, not item quantities.
The existing output-return/depot behavior is unchanged; this order still
requires manually loaded supplies. Furnace and crafting compatibility,
alloy recipes, block/item IDs and skill saves remain unchanged.

Verification: 296/296 standalone tests, including all 19 natural raw metals,
55 ore blocks, ancient debris, bounded batches, non-metal rejection,
fuel and grade checks, and shared player/NPC practice. In-game UI, fuel and
inventory behavior require a Minecraft build and smoke test. Try two raw
copper and one raw tin, smelt them separately, then select Alloy when two
copper ingots and one tin ingot are loaded with suitable fuel to obtain
three bronze ingots.

## Phase 2.9d — Separate billets and batch heating

Hot billets need not stack: differing material grade, traits, workmanship and
heat timestamps can make otherwise identical metals separate inventory stacks.

- The anvil now exposes three stock slots (A, B, C), plus the hammer and
  output. For a pick or axe head, place three hot billets of the same metal
  in A/B/C (or use a stack plus separate billets), then select the shape.
  Two-billet and one-billet shapes use their usual mass.
- The forge's Heat 1/2/3 accepts ingots or billets of one metal across A/B/C,
  with one suitable fuel per billet. Use Heat 3 to prepare all three together.
- Every consumed billet must meet the metal's working temperature. The
  workpiece begins at the coldest consumed billet's heat. The anvil heat
  indicator displays the coldest loaded matching billet.
- Consume exactly the required mass from left to right. Keep any surplus
  stock untouched; the workpiece goes to Output if surplus is present,
  otherwise it appears in Stock A as usual.
- Consolidated grade is the mass-weighted average of known grades; unknown
  input grade yields unknown output grade. Affinity is mass-weighted and
  rounded down to its existing band, traits use the existing alloy aggregation
  rules, and prior workmanship limits the result as before. Heating and
  starting the shape do not award practice; finishing does.
- Use slot B for a haft or repair ingot as before, with C empty.
  Explicit NPC smithing orders share the same validated planner. Existing
  single-stack NPC commissions and save/item/network identities are unchanged.

Verification: 300/300 standalone core tests and all smithing content checks
pass, including all 35 metals and shaping operations with independently
graded and heated billets, exact consumption, cold/mixed-metal rejection,
batch heating, unknown grade, and existing commissions. Full Gradle build
could not download its distribution (network unavailable); Minecraft GUI and
runtime acceptance remain pending.

## Phase 2.10 — Combat skill progression

Combat deliberately retains Minecraft's ordinary movement, attacks, charge,
draw, shield angles, enchantments, durability, invulnerability frames and PvP
rules. No new combo inputs, timing minigames, skill gates, random hit checks
or weapon catalog are required. The original Smithing swords, axes, armor
and shields and the Woodworking bows already have their own models/artwork
and participate alongside vanilla equipment.

| Discipline | Real completed practice | Linked attributes |
| --- | --- | --- |
| Blades | Sword or tagged blade melee damage | Dexterity |
| Heavy Weapons | Axe, mace or tagged heavy-weapon melee damage | Strength, Endurance |
| Polearms | Trident melee/throw or tagged polearm melee damage | Strength, Dexterity |
| Archery | Arrow impact from a bow or crossbow | Dexterity, Perception |
| Unarmed Combat | Empty-handed melee damage | Strength, Endurance |
| Defense | Actual armor mitigation or successful shield block | Endurance; Strength on blocks |

Vanilla tridents are the initial polearm family; a separate spear or modular
weapon catalog is not needed for this milestone. Unrecognized items do not
silently train Unarmed. A projectile is classified from its actual source and
owner, never the shooter's current held item. Proficiency uses the actor's
level at impact. Fire, poison, environmental damage, thorns, explosions and
other unclassified damage are not weapon practice.

### Real skill effects

Default weapon proficiency rises from 85% of normal damage at level 1 to
115% at level 100, respecting custom maximum skill levels. It modifies
incoming physical damage before native armor or blocking. Material and
craftsmanship statistics still matter, and the skill never replaces them.
Defense starts at no extra reduction and adds up to 15% reduction of
remaining armored physical combat damage, plus up to 25% lower shield-wear
input. Actual vanilla wear rounding and minimum wearing-hit threshold remain
in effect. These are deliberately modest, configurable benefits rather than
exponential power progression. Attribute awards train the same existing
attributes but this phase does not add another stacked damage bonus.

### Training and authority

- Offensive practice requires confirmed health damage or consumed absorption
  from the native post-damage event. A miss, swing, impervious target or
  fully shield-blocked hit does not award weapon XP.
- Defense trains from actual armor reduction or a successfully committed shield
  block. A bounded level-tick receipt stores each block's real damage-container
  identity and reads its final blocked amount after the event returns; cancelled
  or zero blocks cannot award XP. Partial shield blocks do not award separate
  armor XP for the same hit.
- A default minimum of 0.5 health points of meaningful damage or mitigation
  qualifies; awards scale up to the configured action at 6 health points.
  This limits weak-hit and overkill farming while allowing unarmed practice.
  Configured linked awards are scaled atomically and remain subject to the
  existing XP caps. Passive livestock, self-hits, allies, fake players,
  Creative/Spectator actors and ordinary environmental damage do not train.
  Hostile creatures and actively engaged neutral opponents are valid.
  Player-target training is disabled by default; PvP damage itself is not
  disabled by this setting. Hostile-mob combat farms are not eliminated.
- The same event adapter and ledger apply to actual enrolled NPCs, whose
  UUIDs remain separate from players. Ordinary transient monsters are not
  automatically enrolled, which avoids creating a persistent record for every
  mob. Villagers and wandering traders are in the default
  `rpg_core:combat_actors` entity-type tag; trusted NPC code can add its own
  types to the tag or use the server-owned `rpg_core_combat_actor` entity tag.
  Enrolled entities still need actual AI, equipment, and native attacks to
  fight. For custom NPC classes using shields, implement their
  `hurtCurrentlyUsedShield(float)` hook via
  `CombatActions.damageNpcShield(this, adjustedDamage)`; this consumes their
  actual equipped shield using the vanilla durability threshold and the
  already-adjusted damage. Vanilla players handle shield wear natively.
  No new autonomous companion behavior, pathing or combat orders are added.

### Readout and configuration

Open the character sheet with **K** and use the **Combat** tab. Each
discipline displays its level, XP to next, the actual server-calculated
damage or defense effect, and practice guidance on hover. Weapon, armor and
shield tooltips also show the relevant current effect. The read-only
`/rpgcombat` command reports your own stats; operators may inspect a loaded
living entity with `/rpgcombat <actor>`. None of these interfaces can grant XP.

World-local `rpg_core/combat.rules` controls the feature, player-target XP,
novice/master damage, maximum armor/ shield reduction and reward thresholds.
`progression.rules` controls skill caps, curves and linked action awards.
Weapon and damage-type tags allow new content to participate without adding
special-case XP logic. Existing Blades XP and custom rules are retained.
Existing worlds with the Blades track receive the other five disciplines and
six missing actions once; a migration backup and marker preserve deliberate
removals. Worlds without Blades are left unchanged. An intentionally removed
action disables its associated combat effect and awards. Protocol 14 requires
matching client/server versions.

### Verification and acceptance

202/202 standalone tests pass (15 additional combat checks): source
classification, all skills and linked attributes, damage and defense curves,
player/NPC parity, fractional XP, cap/atomicity, valid completed damage,
shield receipts, opponent filtering, disabled rules, migration, data tags,
and save/reload. Smithing, material and woodworking content validators remain
compatible. Neither a full NeoForge compile nor actual in-game combat was
possible in the current environment: the Gradle distribution download is
blocked. The new values remain provisional until in-game balance testing.

Recommended local acceptance:
1. In Survival, open the Combat tab and equip a plain sword. Hit a hostile
   mob and verify Blades XP and normal native hit cooldown; empty swings,
   Creative hits and attacks on passive livestock should give no combat XP.
2. Use axes/maces, tridents (both melee and throw), bows/crossbows and bare
   hands; only the matching discipline and linked attributes should advance.
   Swap weapons while an arrow is in flight and verify Archery credit.
3. Wear armor and deliberately block a hostile attack with a shield.
   Check Defense gains, block orientation, shield durability and no duplicate
   armor award on a block. Environmental damage should give no Defense XP.
4. Verify the Combat tab and gear tooltip change after a level-up, and after
   save/reload. An operator can tag a suitable loaded NPC combatant with
   `/tag <entity> add rpg_core_combat_actor` and inspect its separate progress
   with `/rpgcombat <entity>`. The tag does not add AI or make it attack.
5. Verify old world's Smithing/Mining and Blades XP and custom rules survive.

## Phase 2.11 — Farming and renewable ingredient production

Farming is now an actual skill, not a recipe-only profession. The existing Farming
track and five Farming / one Endurance XP for a confirmed ripe harvest are retained.
The same persistent UUID progression and coalescing XP HUD apply to players and
enrolled NPCs. No skill-level gates on planting, separate minigame or custom growth timer.

### Crop catalog and acquisition

| Group | New crops |
| --- | --- |
| Grain | Barley, rye, oats, rice, maize |
| Vegetables and fruit | Onion, garlic, cabbage, tomato, turnip, strawberry, bell pepper |
| Legumes | Beans, peas |
| Culinary and herbal plants | Basil, mint, thyme, chamomile, lavender, ginger |
| Fictional potion reagents | Moonleaf, emberroot, frostpetal, duskblossom, leywort, sunbloom |

Each of the 26 species has a renewable seed and produce item, a native age-0–7
cultivated crop (five visible growth stages), and a distinct wild plant. Wild
patches generate in suitable biomes in newly generated chunks. Breaking a wild
plant yields its seed and produce but does not count as a cultivated harvest.
Plant seeds by right-clicking prepared farmland. Native lighting, hydration,
random ticks, bone meal and block survival still apply. Ripe custom crops yield
two produce and two seeds before proficiency bonuses; immature crops return
only a seed. Selected raw food crops are directly edible.

The 14 supported native crop identities are wheat, carrot, potato, beetroot,
nether wart, cocoa, sweet berries, glow berries, melon, pumpkin, sugar cane,
cactus, kelp and bamboo. Native berry picking works without removing the plant;
directly placed fruit/column blocks are excluded from harvest training, while
naturally generated/grown blocks are eligible. Native fruit/stem and column
crops don't carry selected cultivar lineage through a separate stem or column.

### Soil, output quality and access

- A newly used plot starts with 65% fertility. Ripe farmland harvests draw
  nutrients; planting the same family repeatedly consumes more. Rotating
  families helps quality and reduces nutrient cost. Beans and peas restore
  fertility when rotated. Growth attempts are filtered deterministically by
  soil fertility and inherited seed vigor; poor soil does not stop farming
  entirely.
- Craft **Compost** from three plant materials (crop seeds/produce, leaves, or
  short grass) and dirt. Right-click a cultivated crop or its farmland to
  restore up to 30 fertility percentage points; no extra XP for spamming it.
- Craft a **Soil Tester** from copper ingot, iron ingot and stick arranged
  vertically. Right-click farmland or a supported plant for fertility, water,
  previous crop family, maturity and seed vigor.
- Crop output carries validated quality, vigor and generation stack metadata.
  Quality reflects moisture, fertility, rotation, parent seed and Farming
  proficiency. Selected seeds inherit vigor through actual planting and harvest.
  Output bonuses are deterministic and conserve fractional extra items by
  actor and crop; default theoretical mastery cap is 1.5 extra items per harvest
  scaled by quality. Tooltips expose quality and inheritance.
- K opens the existing skill sheet; /rpgfarming reports proficiency.
  World-local farming.rules configures fertility, compost, growth and bonus;
  farming.dat persists plots, lineage and fractional carry across saves.
  Existing skill XP and unrelated world records remain untouched.

### Downstream professions and original artwork

Crop batch metadata and category tags (farm_cooking, farm_herbal, farm_potion,
farm_grain, farm_vegetable, farm_fruit and others) are the inputs for future
Cooking, Herbalism and potion systems. The magical plants have distinct
fictional reagent affinities. These are ingredient identities, not yet actual
potion effects, herbal treatments, meals or a brewing station. Raw crop
nutrition is fixed; downstream professions can consume quality and vigor.
There are 210 original 16×16 transparent textures (208 crop/seed/produce/wild
sprites and two utility items). [View the illustrated crop atlas](docs/farming-artwork-atlas.png).

### Player/NPC parity

FarmingActions exposes the same real-world cultivation operations to enrolled
living NPCs: advisePlot, tillNpc, compostNpc, plantNpc and harvestNpc. The
adapter requires the actual loaded plot, nearby actor, held tools or supplies,
successful state changes and native loot; respects mobGriefing. The shared
planner returns work or resource needs, waiting, planting, harvesting and
berry picking. No NPC-specific yield or XP shortcut. NPC AI scheduling,
pathfinding, stock hauling and full colony autonomy are separate milestones;
the action layer does not automatically give every vanilla villager the new
farm job routine. Native enrolled mob harvest loot is also checked at tick end when it precedes block removal or replanting. Vanilla villager and custom entity enrollment use
rpg_core:farming_actors or the rpg_core_farming_actor entity tag.

### Validation and remaining runtime gate

216/216 standalone regression tests pass (14 new Farming checks), covering
all identities, maturity, strict rules, rotation/depletion, quality,
inheritance, deterministic growth, receipt eligibility, fractional yield,
world save/load, corrupted records, NPC planner, player/NPC XP parity and
resource references. The generator verifies its 622 output files. Full
NeoForge build and Minecraft worldgen/runtime checks remain pending because
this environment cannot download the Gradle distribution. In-game acceptance
should check actual seed discovery in fresh chunks, crop growth, placement and
harvest/drop attribution, soil probe/compost, inherited seed tooltips and the
NPC action path.

## Phase 2.12 — Cooking and quality-aware meals

Cooking is now a practice-based skill with its own real operations and
registered, functional food items. The kitchen is a single facility; there is
no cooking minigame, skill-level lock, custom countdown, or separate series of
expensive stations required to prepare a meal.

### Build and use a kitchen

Craft the **Cooking Station** using an iron ingot, furnace and five brick items:

```
 . I .
 B F B
 B B B
```

Right-click it to open the Kitchen. Browse its 60 recipes, optionally filter by
preparation method, and select one to inspect its requirements. The five
ingredient slots accept ingredients in any order, including split stacks and
explicit alternatives. There is also a fuel slot, finished-output slot, and a
container-return slot. Shift-click compatible supplies to fill the work slots;
collect completed output from the right before it becomes full. Cook one
batch, or choose Cook All to repeat up to 16 validated batches; each batch is
replanned from the remaining real items, fuel and current skill. Different
quality batches do not silently merge; collect earlier output if necessary.
Closing the menu returns remaining ingredients, fuel, output and containers.

Cooking has five actual operations with default linked practice awards:

| Operation | Cooking XP | Linked XP | Fuel |
| --- | ---: | --- | --- |
| Prepare / grind / churn | 4 | Dexterity 1 | No |
| Mix / assemble | 5 | Dexterity 1 | No |
| Bake | 7 | Intellect 1 | Yes |
| Simmer / steam | 8 | Intellect 1 | Yes |
| Roast / fry | 6 | Dexterity 1 | Yes |

Heated batches consume one to three heat units by default. A stick supplies
one unit, a suitable plank or sawn board two, coal/charcoal four, and a blaze
rod six. Fuel items are deducted by rounding up the recipe's heat requirement
to whole items; unused heat is not stored in this deliberately simple station.
Cold operations consume no fuel. Milk and water buckets return an empty
bucket, and honey bottles return an empty glass bottle. Bowls are actual
ingredients of bowl meals and are returned by the native food-consumption
mechanism; bowl meals follow vanilla-style single-item stacking. Failed
operations do not consume ingredients, fuel or award experience.

### Original 60 recipe catalog (51 new products and nine native food outputs)

| Group | Examples |
| --- | --- |
| Ingredients and preparation | Grain flour, dough, butter, cheese, herb blend, vegetable mix, fruit mix, berry jam, tomato sauce |
| Baking and cereals | Flatbread, rye and barley loaves, oat biscuits, corn cakes, steamed rice, oat porridge, pumpkin bread |
| Simple staple cooking | Quality-aware vanilla steak, pork, chicken, mutton, rabbit, cod, salmon, baked potato and bread |
| Soups and stews | Vegetable soup, bean stew, pea soup, tomato and mushroom soup, chicken stew, beef stew, fish chowder, pumpkin soup |
| Main meals | Herb potatoes, stuffed pepper, herb chicken, steak dinner, roast pork with cabbage, fish and rice, vegetable/cheese omelets, ginger pork, rabbit supper, mutton pie |
| Cold meals | Buttered bread, cheese sandwich, jam toast, garden salad, mint fruit salad |
| Desserts and snacks | Dried fruit, berry tart, apple pie, honey cakes, lavender shortbread, chamomile biscuits, cocoa biscuits, strawberry shortcake, seaweed rice rolls |

Every farm crop tagged as a culinary ingredient is used by at least one
recipe. Vanilla meat, fish, eggs, milk, honey, mushrooms, sugar and other
supplies are valid ingredients. Alternative groups are explicit and
server-validated; overlapping categories use deterministic capacitated
allocation so a single onion cannot satisfy two ingredient requirements.

### Cooking proficiency and actual nourishment

Ingredient quality comes from the Farming batch metadata on crops and from
the Cooking batch metadata on prepared ingredients. Ungraded ingredients
use the configured neutral source quality. Bowls and water do not lower the
food's quality. The provisional default calculation combines base quality
(10%), ingredient quality (55%) and normalized cooking proficiency (35%),
with small novice difficulty penalties on selected hearty dishes. Every
quality rating is stored in 5%-wide bins to keep compatible items stackable.
Higher-quality edible output receives a real saturation increase, with a
bounded nutrition bonus: up to one extra hunger point and 0.3 additional
saturation modifier at default settings. Native food consumption uses the
actual item FOOD component, not a cosmetic tooltip. Tooltips show grade,
quality and the resulting game-food nourishment values. Flour, dough, butter,
sauces and mixes have no food effect until used in meals; cheese and dried
fruit are edible. Normal Minecraft furnace/campfire recipes remain usable
but do not grant Cooking XP—their ownership is often unobservable, especially
with hoppers. Use the kitchen to train.

Cooking settings are installed at world-local `rpg_core/cooking.rules`.
Existing opted-in Farming worlds receive the new Cooking track and actions
once, with a `progression.rules.pre-cooking.bak` backup. Existing XP and custom
rates/curves are retained; keeping the migration marker preserves
intentional disabled actions. The existing K character sheet and coalescing
XP feed automatically show Cooking. No additional character file is required.

### Player/NPC parity and future skills

The menu uses `CookingStationActions.advise` and `execute` on the server. NPC
callers use `cookNpc` with an enrolled, nearby living entity, actual loaded
kitchen and their real eight-slot work inventory. All methods use the same
input allocation, output capacity, fuel, container-return, quality and
progression logic. Actor enrollment is the entity tag
`rpg_core:cooking_actors` or explicit entity marker
`rpg_core_cooking_actor`. The work advisor reports missing ingredients, missing
fuel, blocked output/returns, disabled actions or readiness. Automatic job
assignment, stock transport and NPC meal consumption AI remain separate;
vanilla villagers are not given a new autonomous kitchen routine by this
milestone. Phase 2.13 Herbalism reuses the same crop quality/role metadata; Phase 2.14 adds potion crafting atop these herbal preparations. The original ordinary recipes do not accept arcane
crops; Phase 2.12a uses them in distinct enchanted meals, not ordinary food.

### Art and validation

54 original 16×16 textures: 51 ingredient/meal icons and three stove faces.
[View original Cooking artwork atlas](docs/cooking-artwork-atlas.png).
The JSON manifest and `scripts/generate-cooking-content.py --check` verify
118 generated files; the registered station uses the included model, recipe,
loot table and pickaxe harvest tag. 232/232 cumulative independent Java
tests pass, including 16 new Cooking checks covering identities, recipe
reachability, all 60 operations, split/overlapping ingredients, fuel,
quality/nourishment, prep chains, empty containers, output compatibility,
configuration, player/NPC parity, saved XP, migration and assets.
The Gradle wrapper download is blocked in this environment, so actual
NeoForge compilation, kitchen screen rendering and in-game consumption
remain unverified. In a normal dev world: craft the station, grind flour,
mix dough with a bucket of water, bake bread, compare grades and hunger
restoration, test insufficient fuel and blocked output, verify the empty
bucket, then save/reload and verify Cooking XP and the meal's tooltip.

## Phase 2.12a — Enchanted cuisine

The kitchen now has 72 recipes (63 custom products and nine vanilla outputs).
Twelve magical dishes use actual, graded arcane crops from Farming. None
requires an arbitrary level gate or a new station; novice cooks may prepare
them with the correct ingredients and fuel. The existing cooking transactions,
quality model, XP awards, and NPC work advisor are unchanged. The recipe list
has an Enchanted filter, and ready previews and food tooltips show durations.

| Signature meal | Reagent | Effect (quality 0–100%) |
| --- | --- | --- |
| Moonleaf Tea | Moonleaf | Night Vision I, 90–220 s |
| Emberroot Stew | Emberroot | Fire Resistance I, 35–110 s |
| Glacial Sorbet | Frostpetal | Frost Ward I, 90–240 s |
| Shadowberry Tart | Duskblossom | Invisibility I, 25–90 s |
| Leywort Broth | Leywort | Ley Ward I, 75–210 s |
| Sunbloom Honey Cake | Sunbloom | Regeneration I, 8–22 s |
| Twilight Rice Bowl | Moonleaf + Duskblossom | Night Vision 65–140 s; Invisibility 20–55 s |
| Hearthguard Chowder | Emberroot + Frostpetal | Fire Resistance 25–75 s; Frost Ward 80–180 s |
| Aurora Panna Cotta | Frostpetal + Sunbloom | Frost Ward 70–175 s; Regeneration 5–14 s |
| Wayfarer Tea | Moonleaf + Leywort | Night Vision 65–150 s; Ley Ward 60–140 s |
| Wardsong Loaf | Leywort + Sunbloom | Ley Ward 60–150 s; Regeneration 5–14 s |
| Cinderveil Skewer | Emberroot + Duskblossom | Fire Resistance 25–70 s; Invisibility 20–55 s |

Duration interpolates deterministically with the persisted 5%-bin meal quality;
all culinary effects are rank I. Ungraded dishes receive minimum duration.
Two-reagent meals require both crops and trade individual duration for variety.
Effects apply on completed native eating/drinking by living actors, including
NPCs that actually consume those items; canceled eating is not an award.
Teas consume an empty bottle and water bucket during cooking, return the
bucket immediately and the bottle when drunk. Bowl meals return the bowl
when eaten. Ordinary meals do not inherit magical effects from spare crops in
the kitchen. Native hunger requirements and effect refresh rules remain in
place. NPC autonomous eating/job assignment remains future work. Phase 2.13 adds herbalism and magical resin preparation; Phase 2.14 adds potion crafting.

Frost Ward reduces tagged fire damage by 20%; unlike the shorter Fire
Resistance effect, it does not provide immunity. Ley Ward reduces tagged
arcane damage by 20% (initially magic, indirect magic, wither and dragon
breath). Both act on the incoming damage event after ordinary mitigation;
neither protects against ordinary blunt, blade or arrow attacks, neither
applies to damage that bypasses effects/resistance, and overlapping wards
use the strongest matching reduction rather than stacking. The
`rpg_core:arcane_damage` damage-type tag is extensible by datapacks. These
are native registered status effects with their own HUD icons.

[View the twelve new meal icons](docs/enchanted-cuisine-atlas.png).
There are 14 new original game textures (twelve 16×16 meal icons and two
18×18 ward icons), 68 cooking-related textures total, and 147 generated
files verified. The 243-test standalone suite adds eleven checks for all
six reagents, recipe pairs, exact ingredient and container costs,
quality-based durations, invalid profiles, ward behavior, ordinary meal
isolation, batch identity, player/NPC parity and resource references.
Full NeoForge compilation and runtime acceptance remain pending in this
network-restricted environment. In-game checks should cook low/high-quality
versions, verify actual status effect timers and the bottle/bowl returns,
compare fire/arcane damage with and without wards, and save/reload a graded
meal and active ward.

## Phase 2.13 — Herbalism

A complete, simple profession for gathering, identifying, preparing and using
herbal ingredients. No skill-level locks, waiting minigames, research grind or
random failure rolls. Players and enrolled living NPCs follow identical
quality and progression rules. Four actual completed operations earn practice.

| Operation | Herbalism XP | Linked XP | Requirements |
| --- | ---: | --- | --- |
| Gather wild herb | 8 | Perception 2 | Break a naturally generated herbal wild plant and recover actual produce |
| Prepare powder | 5 | Dexterity 1 | One actual raw herb/resin at table |
| Extract reagent | 9 | Intellect 1 | Two matching powders, water bucket, empty glass bottle |
| Compound remedy | 10 | Intellect 1 | Listed powder, extract and binder |

### The field and the workshop

The thirteen medicinal/magical wild plants already introduced by Farming
now grant Herbalism practice and grade their actual recovered produce:
garlic, basil, mint, thyme, chamomile, lavender, ginger, Moonleaf, Emberroot,
Frostpetal, Duskblossom, Leywort and Sunbloom. Wild search still follows
the existing species-specific world-generation biomes (fresh chunks).
Wild plants are native non-placeable blocks that provide real seed stock;
cultivated crops are renewable and continue to grant Farming, not Herbalism.
No practice for breaking immature cultivated crops or inspecting repeatedly.
A wild plant's grade depends on stable location variation and Herbalism
proficiency; it does not reroll on inspection or chunk reload. Natural wild
plants are removed when gathered, not replenished by a simulated job timer.

Craft a **Herbal Field Guide** from a book, glass bottle and gold nugget.
Right-click a wild herb to identify its reagent affinity and expected
harvest grade. The guide is optional; any eligible actor may gather without it.

Craft a **Herbalist’s Table** with this pattern:

```text
S B S
P C P
  P
S = stone, B = bowl, P = any plank, C = crafting table
```

The table has a four-slot input area, product slot and container return slot.
The recipe list can filter all preparations, loaded reagents, Prepare,
Extract or Compound. Insert ingredients in any order; the server previews
actual output grade and checks product/return capacity before work.
One button makes a batch; Make All completes up to sixteen compatible
batches, stopping when materials or space run out. The station has built-in
preparation tools and requires neither extra fuel nor a waiting timer.
Unused work inventory and produced goods are returned when the menu closes.

### 23 reagent sources and 49 actual recipes

| Sources | Preparation outputs |
| --- | --- |
| Seven ordinary medicinal plants | Garlic, basil, mint, thyme, chamomile, lavender and ginger powders/extracts |
| Six arcane crops | Moonleaf, Emberroot, Frostpetal, Duskblossom, Leywort and Sunbloom powders/extracts |
| Four native ingredients | Nether wart, cocoa, sweet berries and glow berries powders/extracts |
| Six magical resins | Leywood, Aetherbloom, Hushwood, Emberbark, Moonwillow and Blightwood resin powders/extracts |

Each of the 23 original identities is retained separately through two
preparation stages; no generic essence item erases species. A powder consumes
one raw reagent; an extract consumes two matching powders, a real water
bucket and a glass bottle, returning the empty bucket. Mixed-quality powder
stacks are supported in the four input slots. Extracts remain filled reagent
bottles, not drinkable potions. They carry their source-specific affinity and
stored grade for the Alchemy operations introduced in Phase 2.14. The tags
`rpg_core:herbal_raw`, `herbal_powders`, `herbal_extracts`,
`herbal_remedies`, and `alchemy_reagents` are available to future integrations.
Existing farm/cooking ingredients and previous meal recipes stay unchanged.

### Usable, non-potion field remedies

| Remedy | Actual ingredients | Actual use |
| --- | --- | --- |
| Field Poultice | Basil Powder + Chamomile Extract + String | Restore 2–6 HP to a wounded living actor |
| Herbal Antidote | Garlic Powder + Ginger Extract + Honeycomb | Remove Poison and restore up to 1–2 HP |
| Cooling Salve | Mint Powder + Lavender Extract + Honeycomb | Extinguish active burning and restore up to 1–2 HP |

Each compound consumes one powder, one extract, and one binder and returns
the extract's empty glass bottle. Right-click in air to use a remedy on
yourself or interact with an affected living target to administer it.
A remedy is consumed only when its intended condition is present and the
effect succeeds. Healing scales with grade (capped by missing health);
antidote does not cure Wither or other effects; salve does not grant persistent
Fire Resistance or protect against standing in lava. They do not grant XP
on use, and are not substitutes for full potion brewing. The ingredient
affinities and remedy behavior are fictional Minecraft gameplay.

### Skill, quality and persistence

World-local `herbalism.rules` defines enabled state, neutral ungraded
quality, ingredient/mastery weights and wild quality variation.
Default output quality combines base 10%, actual ingredient grade 60% and
normalized Herbalism proficiency 30%, rounded to the existing 5% item bins.
Water, empty bottles, string and honeycomb are ungraded support ingredients.
Wild grade uses a stable location-dependent 25–45% base plus up to 55%
from mastery. Fresh magical tree resin now inherits the recovered timber's
grade; previously ungraded resin remains usable at the configured baseline.
Farming crop and Herbalism batch metadata are identity-checked on the actual
items and preserve quality through save/reload. The existing skill sheet (K)
and XP feed include Herbalism; `/rpgherbalism` reports level and mastery.
No new character or per-plant save files are introduced. Existing opted-in
Farming worlds receive the new track and actions once, retaining custom
curves and rates and making a `progression.rules.pre-herbalism.bak` backup.

### Player/NPC parity and validation

`HerbalismActions.adviseHarvest` and `harvestNpc` require a real loaded,
nearby wild herb and obey mobGriefing. `HerbalStationActions.advise` and
`prepareNpc` use the same actual six-slot work inventory, input accounting,
grade, output and XP transaction as the player menu. NPCs may use remedies
through `HerbalismActions.applyRemedy` with their held item on a nearby living
target. Eligibility is the `rpg_core:herbalism_actors` entity tag (villagers
by default) or `rpg_core_herbalism_actor` entity marker. Autonomous job
selection, route finding, stock transport and treatment selection remain
future NPC AI work, not simulated by free resources or XP.

53 original 16×16 game textures (49 preparation/remedy icons, field guide and
three table faces). [View the herbalism artwork atlas](docs/herbalism-artwork-atlas.png).
`python scripts/generate-herbal-content.py --check` verifies 118 generated
files and the table's axe harvest tag. 258/258 cumulative standalone tests,
15 new Herbalism checks, cover stable identities, actual costs, mixed-grade
allocation, container returns, grade propagation, wild gathering, remedy
conditions, disabled/invalid actions, player/NPC equality, saves, migration,
and distinct resource models. Farming, Cooking, magical tree and Woodworking
content validation also passes. Full NeoForge compilation and in-game
acceptance remain pending because the Gradle wrapper cannot download its
distribution in this environment. In-game acceptance should check guide
inspection/gather XP, cultivated Farming separation, all three station
methods, actual remedy effects and returned bottles, saved grades, and shared
NPC calls.

## Phase 2.14 — Alchemy

Alchemy takes the 23 existing Herbalism reagent identities, including six
magical crop species and six magical tree resins, and turns their preparations
into usable potions. Players and eligible NPCs use the same station, exact
ingredients, quality calculation and practice rewards. No skill-level locks,
fuel, random failure, separate water-base step or brewing timer.

| Operation | Alchemy XP | Linked XP | Inputs |
| --- | ---: | --- | --- |
| Brew potion | 10 | Intellect 2 | One filled herb extract, one specific powder; selected recipes require an extra catalyst |
| Infuse elixir | 16 | Intellect 2, Willpower 1 | Two distinct filled extracts and one particular mined crystal |
| Make splash potion | 6 | Dexterity 1 | One supported finished potion/elixir and gunpowder |

### Alchemy Table

Craft the table in the ordinary crafting grid:

```text
  G
I C I
S S S
G = glass bottle, I = copper ingot, C = cauldron, S = stone
```

Place it and interact. Four input slots accept ingredients in any order.
Filter all recipes, loaded ingredients, Brew, Infuse or Splash. Select a
recipe to see exact costs, readiness, grade, and resulting effect ranks
and durations. Each work action makes one bottle; actual occupied product
or return slots can block work. Work inventory returns when the menu closes.
A brew uses the existing filled extract bottle. An infusion retains one
bottle and returns the other empty. No extra empty bottle is consumed.
Splash conversion preserves the original effect durations, ranks, color
and grade; it does not produce a new quality roll or return the source bottle.

### Complete initial catalog

| Preparation | Actual gameplay effects |
| --- | --- |
| Restorative Draught | Instant Health |
| Vigor Tonic | Strength |
| Quickstep Tonic | Speed |
| Delver’s Tonic, Deepwork Potion | Haste |
| Guardian Draught | Resistance |
| Featherfall Draught | Slow Falling |
| Vitality Tonic | Absorption |
| Rejuvenation Draught, Sunblood Potion | Regeneration |
| Lantern Draught, Moonsight Potion | Night Vision |
| Gills Draught | Water Breathing |
| Flameguard Potion | Fire Resistance |
| Frostguard Potion | Frost Ward |
| Veil Potion | Invisibility |
| Ley Ward Potion | Ley Ward |
| Cloudstep Potion | Jump Boost |
| Venom Potion | Poison |
| Frailty Potion | Weakness |
| Rime Potion | Slowness |
| Ruin Potion | Instant Damage |
| Leyfarer Elixir | Ley Ward + Night Vision |
| Aetherheart Elixir | Health Boost + Regeneration |
| Nullguard Elixir | Resistance + Ley Ward |
| Emberheart Elixir | Fire Resistance + Strength |
| Moonflight Elixir | Jump Boost + Slow Falling |
| Blight Elixir | Poison + Weakness |

The eleven splash conversions cover restoration, vigor, quickstep,
flameguard, ley ward, sunblood, venom, frailty, rime, ruin and blight.
Aquamarine, ley crystal, null crystal, ruby, moonstone, corrupted
crystal and redstone have practical alchemical uses. For example,
Restorative Draught uses Basil Extract and Sweet Berry Powder, and
Leyfarer combines Leywood Resin Extract, Moonleaf Extract and Ley Crystal.
All six elixirs require distinct source extracts. The exact complete
ingredient/effect manifest is [alchemy_catalog.json](scripts/alchemy_catalog.json).

Drink a potion by using it normally; the empty bottle is returned. Splash
potions are actual thrown projectiles that break on impact and use native
radius/falloff behavior, including native instant-effect and undead
interactions. They can affect allies as well as enemies. Native effect
application, durations and saves are retained via the potion-contents
component, including Frost Ward and Ley Ward (20% at I, 30% at II against
their respective damage types, using the existing protections).
Potion items are unstackable. Vanilla brewing remains unchanged and does
not train Alchemy. Recipe discovery, arbitrary experimentation and lingering
potions are not part of this milestone.

### Grade and progression

The default mixture grade is base 10% + average consumed graded ingredient
quality 55% + normalized Alchemy mastery 35%, rounded to 5% bins.
Ungraded ingredients use a 50% baseline; mundane splash gunpowder is not
graded. Crop and resin quality survive Herbalism into Alchemy; identity-checked
mineral grades contribute when used. Duration uses each recipe's configured
range; selected effects achieve rank II at 75% or 80% quality, while
rank-independent effects retain rank I. Instant effects use native potency,
not extended duration. Alchemy mastery never locks a recipe.

World-local `alchemy.rules` configures grade weights and enabled state.
The shared character sheet and XP feed display Alchemy. Opted-in Herbalism
worlds migrate once to the Alchemy track/actions while preserving existing
curves, action rates and intentional configuration choices; the prior
progression file is backed up as `progression.rules.pre-alchemy.bak`.
No separate character save format is introduced.

### Player/NPC access and verification

`AlchemyStationActions.advise`, `execute` and `brewNpc` use the loaded
nearby table, real work inventory and shared server-authoritative transaction.
`drinkNpc` starts native item use in the actual hand;
`throwNpc` launches the held potion along the NPC's current aim.
Actors must be eligible living entities (villagers in the
`rpg_core:alchemy_actors` tag by default, or the
`rpg_core_alchemy_actor` entity marker). NPC job selection, route planning,
stock transport, effect selection and projectile aiming remain future AI
work.

[View the original Alchemy artwork atlas](docs/alchemy-artwork-atlas.png):
42 original textures, including all 39 potion/elixir/splash icons and three
table faces. `python scripts/generate-alchemy-content.py --check` verifies
96 generated files plus the station's pickaxe tag. The standalone core
suite passes 275/275, including 17 new Alchemy regressions for exact costs,
all reagent/effect coverage, grade propagation, bounded potency, bottle
conservation, preserved splash grade, player/NPC rules, migration, rejects
and resource graph. Material and prior profession resource validators pass.
Full NeoForge compilation and in-game verification are pending because
Gradle cannot download its distribution in this environment. In-game
acceptance should cover table placement and each operation, actual timed
and instant effects, splash targets, container returns, saved potion
contents, grade preview and NPC item use.

## Phase 2.15 — Magic composition core

Magic begins as a deterministic composition discipline rather than a tiered spell
list. The pure Java `Magic` model composes a spell from four independent axes:

- **Principle:** Force, Life, Matter, Ward, Perception, Transit, Heat, Motion, Space, Gravity, or Decay.
- **Expression:** Bolt, Touch, Field, Veil, Channel, Accelerate, Condense, Destroy, Restore, Bind, or Transform.
- **Form:** Single, Cone, Burst, Line, Self, Projectile, Beam, Aura, Touch, Field, or Construct.
- **Medium:** Aether, Flame, Water, Stone, Wind, Blood, Ley, Iron, Copper, Amethyst, Moonleaf, Emberstone, or Purified Essence.

Range, duration, and intensity are bounded fixed-point parameters. A casting
assessment checks the relevant Spellcrafting or Ritualism level and calculates
resource cost, potency, and stability from caster skills and reagent potency,
stability, conductivity, resonance, purity, and volatility. Conductivity modifies
the material burden for propagated forms (Cone, Line, Burst); volatility directly
reduces assessed stability. The assessment is deterministic and has no random
roll. The pure `MagicKnowledge` model provides actor-scoped, monotonic
Observation → Investigation → Experimentation → Understanding stages, accumulates
discovery notes, and rejects skipped stages. `ArcaneKnowledgeStore` keeps
those discoveries separately per player/NPC UUID, and `ArcaneKnowledgeFile`
loads/saves them as crash-resistant world-local `rpg_core/arcane-journal.dat`.
`RpgCoreApi` exposes server-thread read, observation, and stage-advance entry
points. Successful wild-herb harvests now add a journal entry with the herb name
and biome key; successful Herbalist Table preparation adds an entry containing
the recipe label, ingredient list, and output. These triggers run only after the
server confirms the action completed. A visible journal book/screen and broader
discovery coverage across other skills are still not connected.
Arcane Research and Enchanting are registered as progression tracks for discovery
and item work.

The first native casting integration adds the **Aether Focus** to the Tools
and Utilities creative tab. Right-click self casts Aether Ward (native Resistance
for 4 seconds); right-click a living target casts Force Bind (native Slowness
for 3 seconds). Both run server-side, use an 80-tick item cooldown, and award
Spellcrafting/Willpower XP only after the effect is successfully applied.
Creative users may test the effects but do not receive progression XP.

Existing world progression rules receive a one-time, backup-preserving magic
track/action migration. This is an early playable prototype, not the completed
magic feature: an in-game composition/casting interface, actual composition
choices from the focus, automatic discovery triggers and a visible journal
book/screen, reagents consumed in casting, ritual station workflows, enchanting
item effects, and NPC casting still need implementation. No conventional mana
bar is part of this design. The pure composition assessment is not yet wired to
the focus's two fixed prototype casts.

## Phase 3.1 — Autonomous NPC workers

First playable NPC AI milestone, on top of the existing skill engine. Workers are
real dedicated Minecraft living entities (`rpg_core:worker`) with normal health,
equipment, movement, combat and UUID progression. They are opt-in: existing
villagers and monsters do not acquire destructive jobs. No fake players, no LLM,
no simulated stock or XP, and no work in unloaded chunks. The initial appearance
uses a native humanoid model and Minecraft's installed default skin; custom NPC
appearance and a settlement management screen are later work.

### Set up a workshop or field camp

Use operator commands in a loaded world. Spawn a worker and right-click it to
open its vanilla 27-slot inventory. Top two rows are supplies (18 slots), bottom
row is cargo (9 slots). Workers may hold actual equipment outside that inventory;
put spare weapons, shield, arrows and armor in supply slots 6–18. The pack is
editable by operators only during this development milestone. Opening the pack
pauses the worker; closing it resumes the standing order. The entity saves its
pack with full item components, equipped items, assigned orders, active order,
dimension, depot and most recent survey. Death uses native equipment drops and
drops the actual pack contents under the normal loot rules; no resurrection or
offscreen production occurs. Skill progress uses the same world-scoped UUID ledger.

Example (replace coordinates with the actual loaded work positions):

```text
/summon rpg_core:worker ~ ~ ~
/rpgworker job @e[type=rpg_core:worker,sort=nearest,limit=1] mining 100 64 100 minecraft:stone
/rpgworker depot @e[type=rpg_core:worker,sort=nearest,limit=1] 104 64 100
/rpgworker status @e[type=rpg_core:worker,sort=nearest,limit=1]
```

Give the miner a real suitable pickaxe. Designate an actual chest or barrel as
depot; it must be loaded and within 24 blocks when assigned. Delivery is physical
and uses only this container, not other nearby player chests. The worker chooses
exposed eligible blocks in the assigned 13×5×13 search area (six horizontally and
two vertically from the anchor), approaches on native navigation, applies work
progress based on hardness, tool mining speed and shared proficiency, and
revalidates the target before actual removal. Only its own generated drops are
collected if reachable; unavailable loot remains in the world. Cargo is
transported to the depot, or retained in the pack if storage is blocked.

### Standing orders and actual skills

`/rpgworker job <worker> <kind> <site x y z> <spec>` replaces the work order.
`/rpgworker addjob <worker> <kind> <site x y z> <spec>` appends one (up to eight,
within a nearby camp). The initial scheduler rotates deterministically after four
completed operations or when an order stalls for roughly 200 ticks; commissions
keep working their current portable billet until completion or a stall. This
is a real goal list, not a scripted succession of individual click actions.
Workers defend themselves against hostile attackers, recover using compatible
carried remedies/potions/enchanted regeneration meals, deliver cargo/collect
their own loot, then resume assigned work. Guard orders actively engage hostile
mobs within the camp. An order is chosen without generating new resources or
awarding XP for a failed task.

| Kind | Site | Spec and supplies |
| --- | --- | --- |
| mining | Center of an explicitly designated excavation | Exact block ID; correct pickaxe |
| salvaging | Center of an explicitly designated dismantling area | Exact manufactured block ID; correct pickaxe |
| prospecting | Natural rock sample area | `-`; actual Survey Lens |
| woodcutting | Designated timber area | Exact log or stem block ID; correct axe |
| farming | Plot root or field center | Exact seed item ID; real seed stock; hoe for designated initial tilling |
| herbal_gather | Wild herb area | `-`; actual wild herbs |
| woodworking | Woodworking Bench | Operation enum: `SAW`, `SQUARE`, `HAFT`, `SHAFT`, `STAVE`, `STAFF`, `FITTINGS`, `BOW`; stock, kit and string as required |
| smithing | Forge/anvil camp or advanced smithing station | Commission e.g. `iron:PICKAXE`, or explicit `op:REFINE`, `op:POUR`, `op:QUENCH_WATER`, etc.; actual metallurgy inputs |
| cooking | Cooking Station | Exact recipe ID, e.g. `rpg_core:vegetable_mix` |
| herbal_prep | Herbalist's Table | Exact recipe ID, e.g. `rpg_core:herb_basil_powder` |
| alchemy | Alchemy Table | Exact recipe ID, e.g. `rpg_core:potion_restoration` |
| guard | Guard area center | `-`; optional weapon, bow/ammunition, armor and shield |

`/rpgworker stop <worker>` clears the order list and pauses work;
`/rpgworker nodepot <worker>` clears the depot. The read-only
`/rpgworker status <worker>` reports current order, failure/status, free cargo
slots, latest actual field-survey signals, and trained skill/attribute levels and
XP. It does not supply extra hidden prospecting information.

Crafting workers allocate exact compatible stacks from supplies, including
different quality stacks and alternatives, load an actual work container, call
the already-authoritative station transaction, then return unconsumed materials
and place outputs/empty containers in cargo. With a depot assigned, cooking,
herbal, alchemy and woodworking jobs fetch missing input supplies. Commission
smithing uses supply slots 1 (exact billet/portable workpiece), 2 (haft),
4 (fuel), 5 (hammer); it can collect these from a depot and follows the existing
SmithingOrder decision through nearby real forge and anvil stations. Advanced
explicit smithing operations use the existing station's five input slots in the
first five supply slots; they do not yet automatically plan every multi-stage
casting, tempering and armor commission. A worker can move materials across
stations without inventing hot stock, resetting recovery or skipping defects.
Supply shortages, invalid tool tiers, full output capacity, invalid sites and
unreachable paths block work rather than create items or practice.

Mining and Woodcutting have been extended from the previous player-only drop
hook to accept a confirmed removal by this worker's synchronous native loot
transaction. They still use the same drop receipts, provenance, quality,
secondary recovery, hazards, skill XP, and extra wear carry. Native tool
damage-per-block is applied to the real living actor without invoking a
player-only mining method. Salvaging uses its existing distinct action.
The worker uses the actual vanilla navigation and block outline reach check;
unloaded, protected/denied, placed-excluded, wrong-kind or unreachable targets
are not valid. Destructive tasks respect mobGriefing and the NeoForge living
block-destruction event; other protection mods may require explicit NPC support
and should be tested before enabling excavation on a shared server. Crop
placement still uses the existing placement event. Cultivation is first focused
on ripe matching plants and already tilled farmland, plus initial tilling at
the designated anchor. Generalized orchard renewal, automated sapling replanting
and all non-farmland planting geometries remain later work.

Prospecting uses the held lens and existing rock-sample API; only actual loaded
host rock and genuine new observation receipts can award practice. It samples
distinct reachable faces and reports the same trace percentages and unlocked
coarse directions as a player, plus the sampled rock location, not coordinates
of underground deposits. Autonomous
triangulation and choosing a mining target from a sequence of samples are not
yet implemented. Combat uses genuine melee strikes (Blades, Heavy Weapons,
Polearms and Unarmed), consumed native arrows and bow wear (Archery), real
equipment and shield use (Defense). NPCs may use their carried healing potion,
herbal remedy and regenerative enchanted meal; deploying offensive splash
potions and advanced tactical abilities is not yet automated. NPC shield and
melee durability operate on the actual held items.

### Verification and scope

289/289 cumulative standalone core tests (14 new NPC planner checks) cover
order/recipe validation, priority, rotation, loaded-target filtering, bounded
stable ranking, exact stack accounting and split inputs/alternatives, all
72 cooking, 49 herbal and 39 Alchemy recipe allocation paths, harvest-progress
bounds, and commissions. All existing material and profession content
validators pass. No fake-player or raw-XP endpoint has been introduced.
The server-side runtime, actual entity renderer, combat, navigation and
inventory persistence require a real NeoForge run. The wrapper still cannot
download Gradle in this environment, so the standalone results are not proof
of Minecraft runtime compatibility.

Recommended first acceptance: spawn and reload a worker; give pickaxe and
designate isolated stone area/depot; watch it navigate, mine, recover actual
stone, deliver and train Mining; order wild herbal gathering and crop harvest;
provide a kitchen or table and real ingredients; verify crafted grade, returned
bottles, shared chest transfers and actual XP. Add a second order, deny
mobGriefing, remove a station, fill storage, obstruct paths, attack with monsters
and unload/reload the area. Check no free resources or XP, preservation of
inventory components, and job resumption. Multiple workers may compete for
the same physical target; server revalidation limits successful harvest to the
actual removal, but settlement-level reservation, logistics prioritization,
need-driven economy, ownership/party UI, automatic job creation and population
profiling are later milestones.

## Build and test

Install a Java 21 **JDK**. The first Gradle run requires internet access to
download Gradle, NeoForge and Minecraft dependencies.

```bash
./gradlew build
./gradlew runClient
# Or start the dedicated development server:
./gradlew runServer
```

For troubleshooting, capture the complete terminal output, including errors,
while still displaying it live. Run from Bash in the repository:

```bash
set -o pipefail
./gradlew --console=plain build 2>&1 | tee build.log
./gradlew --console=plain runClient 2>&1 | tee client.log
```

Upload the resulting log file rather than copying terminal scrollback. Each
command replaces its previous log; rename it first if you need to retain it.

On Steam Deck Desktop Mode, run the commands from a terminal in the repository.
Accept the Minecraft server EULA yourself before starting a dedicated server.
The produced mod JAR should be under `build/libs/` after a successful build.
The wrapper is standard Gradle tooling taken from the official
[NeoForge 1.21.1 ModDevGradle MDK](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle);
the build script and RPG logic are specific to this project.

Fast engine-only tests (Java 21, no Minecraft or Gradle download):

```bash
bash scripts/test-core.sh
```

Gradle `coreTest` runs the standalone regression suite. Both `check` and `test`
require `coreTest` to pass. The conventional `test` task allows zero discovered
framework tests because this alpha does not use JUnit; it does not suppress
failures from the standalone regression suite. Revisit this configuration if a
framework-based test suite is introduced.

### In-Minecraft persistence smoke test

A separate development mod (`rpg_core_smoke`) runs only via the dedicated
`persistenceSmoke` client configuration, with its own game directory
(`runs/persistence-smoke`). It is not included in the distributed RPG Core
JAR or the ordinary client/server launches. It uses synthetic UUIDs rather
than a real player/entity and calls the shared server API from the server
thread, after normal session initialization. It adds no commands or client
XP endpoints. This checks lifecycle integration, not actual gameplay action
validation or a real NPC.

From Bash in the repository:

```bash
set -o pipefail
./gradlew --console=plain build 2>&1 | tee build-smoke.log
./gradlew --console=plain runPersistenceSmoke 2>&1 | tee smoke-award.log
```

On the first launch, create a fresh world named exactly **RPG Core Smoke Test**
with the default RPG rules. The probe must print `RPG_CORE_SMOKE PASS AWARD`
(two synthetic actors each receive four simulated mining awards: 48 Mining XP
at level 2 and 12 Endurance XP at level 1; an untouched actor remains at zero).
Save and quit to title, then exit Minecraft completely. Do not reuse a normal
gameplay world.

```bash
./gradlew --console=plain runPersistenceSmoke 2>&1 | tee smoke-reload.log
```

Open the same smoke world, then save and quit Minecraft. The second log must
contain `RPG_CORE_SMOKE PASS RELOAD` with identical XP and levels, without
awarding any further XP. Both Gradle invocations must finish successfully.
The smoke-world folder can be retained for later verification. To rerun the
initial award stage, use a new disposable smoke world with the exact required
folder name after moving the old smoke world aside. Do not delete unrelated
worlds or ledgers.

### Validation status for this branch

| Test | Result |
| --- | --- |
| Pure Java regression suite | Phase 1 10/10 passed on Steam Deck; Phase 2.2 24/24 and Phase 2.3 27/27 and Phase 2.3.2 28/28 and Phase 2.3.3 31/31 and Phase 2.3.4 32/32 and Phase 2.3.5 33/33 passed locally, full Gradle rerun pending |
| Player vs. NPC identity parity, linked XP | Passed |
| Level boundaries and caps, config validation, independent characters | Passed |
| Deterministic persistence, save/reload, corruption handling, world isolation | Passed |
| Full NeoForge build / mod JAR task | Passed on Steam Deck (`build.log`: successful, JAR task up-to-date, 10/10 regression tests). Development smoke configuration also compiled successfully (`build-smoke.log`: `compileSmokeJava`, `processSmokeResources`, 10/10 regression tests). |
| Minecraft client / integrated server startup and normal shutdown | Passed on Steam Deck: RPG Core resource loading, world creation, player login, chunk saves, clean shutdown (`runClient` log) |
| RPG Core world-local rules creation | Passed (`run/saves/New World/rpg_core/progression.rules`) |
| Non-empty XP save/reload inside Minecraft | Passed: `smoke-award.log` and `smoke-reload.log` each report PASS and BUILD SUCCESSFUL; both synthetic actors have Mining 48 XP (level 2), Endurance 12 XP (level 1); untouched actor 0 XP |
| Phase 2.1 actual mining | Reported on-screen awards and `phase2-mining(2).log` confirmed existing Mining 240 XP / Endurance 60 XP on rejoin, later 252 / 63. Isolated per-block and negative/provenance tests remain pending. Uploaded Gradle logs show 10/10, not 13/13. |
| Phase 2.2 stone mining and skill snapshot | 24/24 standalone tests passed; full NeoForge build blocked here before compilation by Gradle download network failure. User screenshot confirms the sheet opens and receives skill data, but vanilla background blur affected custom graphics. Hotfix implemented; visual retest, rock events, multiplayer, and remaining in-game checks pending. Legacy default rules now upgrade automatically; the migration, backup, and existing XP preservation pass standalone tests. Actual world startup with the migration is pending. Construction retirement, custom rule retention, and historical XP preservation also pass standalone tests. User screenshot confirms stone awarded +4 Mining / +1 Endurance in the old action bar. New top-right HUD, coalescing, and server notice are implemented; 24/24 standalone tests pass, client visual and network testing pending. |
| Phase 2.3 expanded mining | All 54 configured block IDs checked against vanilla 1.21.1 pickaxe tag. 27/27 standalone tests passed; full Gradle build blocked by distribution download (network unreachable). Actual harvesting and HUD verification pending. |
| Phase 2.3.1 creative placement | 27/27 standalone tests passed. Creative placement exclusion clearing and reload require in-world verification; full NeoForge build remains pending. |
| Phase 2.3.2 structure salvage | 340 unique block IDs cross-checked against the 1.21.1 pickaxe tag and its wall entries; 28/28 standalone tests passed. Catalog and existing rules verified. Full NeoForge build remains blocked by Gradle download and real structure harvest/placement verification is pending. |
| Phase 2.3.3 Salvaging | 31/31 standalone tests passed, including all 340 unique block assignments, linked XP, HUD ordering, shared progress, and backward-compatible rules migration/persistence. Full NeoForge build blocked by Gradle distribution download; gameplay, migration on actual worlds, and HUD visual verification pending. |
| Phase 2.3.4 unified HUD | 32/32 standalone tests passed, including Mining-to-Salvaging priority changes, cumulative gains in one card, unrelated tracks, expiry, and retained level-up timing. Full NeoForge build blocked by Gradle distribution download; actual rendering verification pending. |
| Phase 2.3.5 stable rows | 33/33 standalone tests passed, including Mining-first and Salvaging-first ordering, new-track append, combined totals, level-up retention, and fresh order after expiry. Full NeoForge build blocked by Gradle distribution download; visual verification pending. |
| Phase 2.4.1 mining speed proficiency | 39/39 standalone tests passed, including all six prior tiers, configurable soft penalties, monotonic mastery, custom caps, invalid rules, immutable prediction profiles and player/NPC UUID parity. Gradle distribution download blocked by network; full NeoForge compile and in-game checks pending. Wear and recovery remain deferred. |
| Phase 2.4.2 Mining visibility | 42/42 standalone tests passed; exact next-improvement prediction, custom rounding, XP-driven level change, stable tool order and unchanged previous speed calculations. Full Gradle build blocked at distribution download; UI and synchronization not verified in Minecraft yet. |
| Phase 2.4.3 extra wear | 48/48 standalone tests passed, including all previous speed/XP tests, bounded wear rates, independent settings, deterministic accumulation, exact stack/actor/block receipts and duplicate prevention. User confirmed the extra-wear milestone in-game; exact individual acceptance cases were not separately reported. Gradle download blocked in the agent environment. |
| Phase 2.4.4 / 2.4.4a extraction styles | 57/57 standalone tests passed; continuous hidden familiarity, linked atomic awards, hidden snapshots and notices, actor parity, receipt selection, disabled modes, migration and persistence. User confirmed extraction styles in-game; individual acceptance cases not separately reported. |
| Phase 2.4.5 geology | 65/65 standalone tests passed; deterministic seed fixture, 25 mapped blocks, family and dimension identity, bounded composition, stable pocket queries, configuration/eligibility/depth and immutability. |
| Phase 2.4.5a environmental geology | 73/73 standalone tests passed; canonical anchor, host/biome influence, deep compression, thermal enrichment, corrupted composition, seeded coherent fields, stable golden fixture, config validation, disabled overlay and bounds. Gradle wrapper download blocked; real client build, generator sampling and command verification pending. |
| Phase 2.4.6 material quality | Historical 81/81 standalone tests passed; exact retention, mastery, hidden practice, quality bands, eligible receipts, item mappings, parity, configuration, deterministic geology and bounded sample cache. Gradle distribution download blocked; full NeoForge build, runtime drop annotation, tooltips, stack merging and item persistence pending. |
| Phase 2.4.7 secondaries | Pure recovery, receipt conservation, persisted carry and initial item/recipe resources; runtime drops and inventory pending. |
| Phase 2.4.8 hazards | Pure deterministic thresholds and mitigation; runtime effects pending. |
| Phase 2.5 Prospecting | UUID journal, survey estimates, additive migration, lens recipe and player adapter; historical 93/93 cumulative standalone tests passed. Full build/runtime pending. |
| Phase 2.6 full material catalog | 100/100 standalone tests, 62 identities, 84 ore blocks, 65 material items, 15 traces, 165 original textures; static resource graph and asset check passed. Full build, data loading and worldgen runtime pending. |
| Phase 2.12 Cooking | 232/232 cumulative standalone tests; 60 recipes, five genuine kitchen operations, 51 custom products, quality-aware nourishment, shared NPC kitchen transaction, 54 original textures and 118 generated files checked; Minecraft runtime pending. |
| Phase 2.12a Enchanted Cuisine | 243/243 cumulative standalone tests; 72 total recipes, twelve magical dishes, six arcane crops, quality-scaled effects, two registered wards and 14 new textures; Minecraft runtime pending. |
| Phase 2.13 Herbalism | 258/258 cumulative standalone tests; 13 wild herbs, 23 reagent identities, 49 preparations, three functional field remedies, one shared table, field guide and 53 original textures; Minecraft runtime pending. |
| Phase 2.14 Alchemy | 275/275 cumulative standalone tests; 28 drinkable preparations, 11 splash conversions, grade-scaled native effects, shared table and NPC use adapters, 42 original textures; Minecraft runtime pending. |
| Phase 3.1 NPC workers | 289/289 cumulative standalone tests; dedicated persistent worker, bounded standing-order scheduler, physical inventory/depot transfer, shared gathering, production, prospecting and combat adapters; Minecraft runtime pending. |
| Phase 2.11 Farming | 216/216 cumulative standalone tests; 40 recognized crop types, 26 new crops, native cultivation, persistent soil/seed quality, shared NPC actions, 210 original textures and 622 generated resources checked; Minecraft runtime pending. |
| Phase 2.10 Combat | 202/202 cumulative standalone tests; six combat disciplines, native damage and defense proficiency, confirmed shield receipts, enrolled NPC parity, combat tab and gear tooltips; Minecraft runtime pending. |
| Phase 2.9b Advanced Metallurgy | 187/187 standalone tests; casting, heat treatment, 175 protective equipment identities, 70 armor textures, five stations and shared NPC planners; Minecraft runtime pending. |
| Phase 2.9a Progressive Smithing | 176/176 cumulative standalone tests; 35 portable workpiece identities, geometry and defect simulation, shared player/NPC station adapter and order planner; Minecraft runtime pending. |
| Phase 2.9 Smithing | 164/164 historical cumulative standalone tests; 35 metals, 16 alloys, 455 items, forge, anvil, 175 functional equipment identities. Phase 2.9c: 296/296 cumulative tests, 75 smeltable input identities, bounded grade-aware batches, shared NPC execution; actual Minecraft validation pending. |
| Phase 2.8 Woodworking | 150/150 cumulative standalone tests; 16 timber families, 128 products, 4 kits, bench, 184 original textures, live workshop plan and bow durability; actual Minecraft validation pending. |
| Phase 2.7a Magical forestry | 138/138 cumulative standalone tests, 6 magic species, 42 blocks, 6 resins, 48 original textures, natural generation and regrowth resources. Full client acceptance pending. |
| Phase 2.7 Woodcutting and renewable forestry | 115/115 cumulative standalone tests, 10 species, 40 recognized blocks, 6 axe profiles, 2 new items/recipes, generated assets verified. Mining/catalog preceding update user-reported good; this milestone full Gradle and in-game acceptance pending. |
| Phase 2.5a–c live rock Prospecting | 292/292 cumulative tests; percentage-only traces at novice level, coarse directions from level 26, no public distance or scan metrics, shared NPC report, live mapped ore detection, focused query and persistent field journal; full build and runtime acceptance pending. |
| Dedicated server and performance | Pending |

The parity tests use two distinct UUID records, not an actual loaded Minecraft
player and NPC. A real gameplay parity test remains a required acceptance gate.

## Roadmap and acceptance gates

| Phase | Work and gate |
| --- | --- |
| 1 — Core foundation | Shared identities, definitions, XP, linked training, persistence and server API. Complete: pure tests and actual NeoForge build/start/save smoke tests passed. |
| 2 — Playable skill prototype | In progress: 2.4.7 recovery, 2.4.8 reversible hazards, 2.5 Prospecting and 2.6 full ore/material catalog implemented and 100/100 core tests passing; combined runtime reported good by user without individual case logs; 2.7 Woodcutting/Forestry implemented and 115/115 pure tests passing; full build and runtime gate pending; 2.1 mining adapter, 2.2 rock training and character sheet, 2.3 comprehensive mineral harvesting, 2.3.1 creative placement eligibility, 2.3.2 structure-resource salvage, 2.3.3 distinct Salvaging skill, 2.3.4 unified XP HUD, 2.3.5 stable HUD rows; 2.4.1 soft mining speed proficiency and 2.4.2 proficiency readout and 2.4.3 extra wear and 2.4.4/2.4.4a hidden extraction familiarity, 2.4.5/2.4.5a deterministic geological deposits and environmental overlay; Phase 2.9b advanced Smithing is implemented, followed by Phase 2.10 six combat skills with 202/202 cumulative standalone tests; the user-requested Phase 2.5a–b rock-sample Prospecting revisions are implemented and 134/134 cumulative standalone tests pass. Phase 2.11 Farming, Phase 2.12 Cooking, Phase 2.12a Enchanted Cuisine and Phase 2.13 Herbalism and Phase 2.14 Alchemy are implemented (275/275 cumulative standalone tests); full Minecraft runtime acceptance remains pending. |
| 3 — Attributes and proficiency | Derived statistics, proficiency penalties, benefits and skill feedback. |
| 4 — Knowledge and craftsmanship | Recipe knowledge/discovery, facilities, equipment quality and technology progression. |
| 5 — Skill expansion | Remaining skills, perks, richer UI/networking and data-pack/mod compatibility. |
| 6 — NPC validation | Same real action, rules, skill gain and persistence for players and NPCs; profile large populations. |
| Later — Companion and colony systems | Recruitment, parties, task planning, curated construction, settlements and distant simulation. |

Do not integrate external progression systems as dependencies without checking
player/NPC parity, distribution permissions and performance. Keep individual
skill mechanics, numerical balance and content separate from the core engine.
