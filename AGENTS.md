# Repository development instructions

Read README.md before making changes. It contains the approved architecture,
scope, phase gates and current validation status. Update it when implemented
behavior, configuration, or verification status changes.

- Preserve identical skill rules for player and NPC UUIDs. Do not introduce a
  player-only experience implementation, fake-player bypass, or LLM dependency.
- Keep the pure Java engine independent of Minecraft and NeoForge classes.
- All gameplay advancement must be server-authoritative and based on validated
  completed actions. Do not create client-accessible raw XP endpoints.
- Prefer data-driven definitions, backward-compatible persistence, and
  deterministic tests. Do not silently discard old character records.
- Keep numerical balance configurable and do not prematurely expand gameplay
  content or NPC behavior before Phase 1 gates are satisfied.
- Run `bash scripts/test-core.sh` and, when dependencies are available,
  `./gradlew build`. Distinguish actual Minecraft validation from standalone tests.
