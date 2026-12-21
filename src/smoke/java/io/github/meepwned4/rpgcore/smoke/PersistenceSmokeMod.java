package io.github.meepwned4.rpgcore.smoke;

import io.github.meepwned4.rpgcore.core.Track;
import io.github.meepwned4.rpgcore.server.RpgCoreApi;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * Development-only lifecycle probe. Uses synthetic actors, never a real player
 * or NPC, and only in the isolated persistence smoke run.
 */
@Mod("rpg_core_smoke")
public final class PersistenceSmokeMod {
    private static final UUID ACTOR_A = UUID.fromString("4f4b8d8b-7a97-4e50-a001-000000000001");
    private static final UUID ACTOR_B = UUID.fromString("4f4b8d8b-7a97-4e50-a001-000000000002");
    private static final UUID UNTOUCHED = UUID.fromString("4f4b8d8b-7a97-4e50-a001-000000000003");
    private static final String MINING = "rpg_core:mining";
    private static final String ENDURANCE = "rpg_core:endurance";

    public PersistenceSmokeMod() {
        // The production mod starts its session at NORMAL priority.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onStart);
    }

    private void onStart(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        Path world = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        Path smokeRoot = Path.of("saves").toAbsolutePath().normalize();
        if (!Boolean.getBoolean("rpg_core.persistence_smoke")
                || !world.startsWith(smokeRoot)
                || !world.getFileName().toString().equals("RPG Core Smoke Test")) {
            System.out.println("RPG_CORE_SMOKE SKIPPED: requires the isolated smoke run and world RPG Core Smoke Test");
            return;
        }

        try {
            Path ledger = world.resolve("rpg_core/progression.dat");
            boolean reloading = Files.exists(ledger);
            if (!reloading) {
                verify(server, ACTOR_A, 0, 0, 1);
                verify(server, ACTOR_B, 0, 0, 1);
                for (int i = 0; i < 4; i++) {
                    RpgCoreApi.awardCompletedAction(server, ACTOR_A, "rpg_core:mine_ore");
                    RpgCoreApi.awardCompletedAction(server, ACTOR_B, "rpg_core:mine_ore");
                }
            }
            verify(server, ACTOR_A, 48, 12, 2);
            verify(server, ACTOR_B, 48, 12, 2);
            verify(server, UNTOUCHED, 0, 0, 1);
            System.out.println("RPG_CORE_SMOKE PASS " + (reloading ? "RELOAD" : "AWARD")
                    + ": both synthetic actors: Mining 48 XP (level 2), Endurance 12 XP (level 1); untouched actor 0 XP");
        } catch (RuntimeException failure) {
            System.err.println("RPG_CORE_SMOKE FAIL: " + failure);
            throw failure;
        }
    }

    private static void verify(MinecraftServer server, UUID actor, long miningXp, long enduranceXp, int miningLevel) {
        Track.Progress mining = RpgCoreApi.progress(server, actor, MINING);
        Track.Progress endurance = RpgCoreApi.progress(server, actor, ENDURANCE);
        if (mining.totalXp() != miningXp || mining.level() != miningLevel
                || endurance.totalXp() != enduranceXp || endurance.level() != 1) {
            throw new IllegalStateException("Unexpected progress for " + actor + ": " + mining + "; " + endurance);
        }
    }
}
