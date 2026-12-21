# Minecraft RPG Modpack

An original, lightweight, deep RPG built on Minecraft Java Edition. Players and
NPCs develop under the same rules; a party of companions can eventually form an
organic, growing settlement. This repository starts with the shared RPG Core,
rather than a collection of competing progression mods.

**Status:** Phase 1 foundation (initial alpha). The pure Java engine is tested.
The NeoForge build and development client passed on Steam Deck. World-local
rules creation is verified; the non-empty XP save/reload smoke test remains
pending.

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
- Provisional ranks: Novice 1–9, Apprentice 10–24, Journeyman 25–49, Expert
  50–74, Master 75–89, Grandmaster 90–100. Numerical balance remains tunable.
- Future NPC behavior is deterministic/task-planned, not LLM-based. Companions
  gather, fight, craft, build, cooperate and can establish settlements.
- Future construction uses a curated, progression-aware blueprint library,
  not unrestricted player schematic imports.
- All custom RPG code is independently developed. Project MMO inspires the
  general practice-based concept; its source is not used.

### Planned attributes and 30 skill design targets

| Category | Planned tracks |
| --- | --- |
| Attributes | Strength, Dexterity, Endurance, Perception, Intellect, Willpower |
| Combat | Blades, Heavy Weapons, Polearms, Archery, Unarmed Combat, Defense |
| Gathering | Mining, Woodcutting, Excavation, Farming, Foraging, Fishing |
| Crafting | Smithing, Woodworking, Masonry, Textileworking, Leatherworking, Cooking, Alchemy, Engineering |
| Survival and utility | Athletics, Survival, Medicine, Construction, Hunting, Trading, Leadership |
| Optional magic | Spellcasting, Enchanting, Ritualism |

The first alpha registers six example skills and six attributes only. This is
not yet a gameplay implementation of these skills. The thirty skill list is a
design target, not a promise that each skill's mechanics are already defined.

## Phase 1 implementation

```
src/main/java/io/github/meepwned4/rpgcore/
  core/      # Standalone Java progression engine and file persistence
  server/    # NeoForge lifecycle integration and authoritative server API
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

The first alpha assumes trusted server mods supply stable UUIDs and dispatch
each validated action once. It does not yet authenticate gameplay events,
deduplicate repeat submissions, prevent placed-block XP exploits, scale XP by
difficulty, track automated machinery attribution, or wire vanilla events to
the registry. These checks belong in the shared action validation layer before
Phase 2 can award real gameplay experience. No network request or client packet
is accepted to award XP. Client synchronization and skill UI are deferred
until they are needed. NPC IDs stay stable across world loading; no AI behavior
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
| Pure Java regression suite | 10/10 passed locally and via Gradle `coreTest` on Steam Deck (user-reported) |
| Player vs. NPC identity parity, linked XP | Passed |
| Level boundaries and caps, config validation, independent characters | Passed |
| Deterministic persistence, save/reload, corruption handling, world isolation | Passed |
| Full NeoForge build / mod JAR task | Passed on Steam Deck (`build.log`: successful, JAR task up-to-date, 10/10 regression tests). Development smoke configuration also compiled successfully (`build-smoke.log`: `compileSmokeJava`, `processSmokeResources`, 10/10 regression tests). |
| Minecraft client / integrated server startup and normal shutdown | Passed on Steam Deck: RPG Core resource loading, world creation, player login, chunk saves, clean shutdown (`runClient` log) |
| RPG Core world-local rules creation | Passed (`run/saves/New World/rpg_core/progression.rules`) |
| Non-empty XP save/reload inside Minecraft | Smoke probe built successfully; awaiting award and reload logs |
| Dedicated server and performance | Pending |

The parity tests use two distinct UUID records, not an actual loaded Minecraft
player and NPC. A real gameplay parity test remains a required acceptance gate.

## Roadmap and acceptance gates

| Phase | Work and gate |
| --- | --- |
| 1 — Core foundation | Shared identities, definitions, XP, linked training, persistence and server API. Complete when pure tests and actual NeoForge build/start/save smoke tests pass. |
| 2 — Playable skill prototype | Mining, woodcutting, smithing, blades, farming and construction; validated events, deduplication, contribution tracking and anti-exploits. |
| 3 — Attributes and proficiency | Derived statistics, proficiency penalties, benefits and skill feedback. |
| 4 — Knowledge and craftsmanship | Recipe knowledge/discovery, facilities, equipment quality and technology progression. |
| 5 — Skill expansion | Remaining skills, perks, UI, networking and data-pack/mod compatibility. |
| 6 — NPC validation | Same real action, rules, skill gain and persistence for players and NPCs; profile large populations. |
| Later — Companion and colony systems | Recruitment, parties, task planning, curated construction, settlements and distant simulation. |

Do not integrate external progression systems as dependencies without checking
player/NPC parity, distribution permissions and performance. Keep individual
skill mechanics, numerical balance and content separate from the core engine.
