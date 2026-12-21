package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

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

    /** Read-only snapshot: all currently configured tracks, including untrained ones. */
    public static SkillSnapshot skillSnapshot(MinecraftServer server, UUID actor) {
        Session session = session(server);
        return SkillSnapshot.capture(session.store(), session.rules(), actor);
    }

    /** Only call for a validated, completed action, once per actor contribution. Never expose directly to clients. */
    public static Map<String, Long> awardCompletedAction(MinecraftServer server, UUID actor, String action) {
        Session session = session(server);
        var applied = session.store().award(actor, session.rules(), action);
        // This is only post-commit presentation feedback, never an XP authority.
        var player = server.getPlayerList().getPlayer(actor);
        if (player != null && applied.values().stream().anyMatch(xp -> xp > 0)) {
            SkillsNetwork.sendAward(player, AwardNotice.capture(session.store(), session.rules(), actor, applied));
        }
        return applied;
    }

    static synchronized void start(MinecraftServer server) {
        requireThread(server);
        if (SESSIONS.containsKey(server)) throw new IllegalStateException("RPG session already started");
        Path directory = server.getWorldPath(LevelResource.ROOT).resolve("rpg_core");
        Path config = directory.resolve("progression.rules");
        Path data = directory.resolve("progression.dat");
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
                }
            }
            Rules rules;
            try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
                rules = Rules.parse(reader);
            }
            SESSIONS.put(server, new Session(rules, ProgressionFile.load(data), data));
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

    static void save(MinecraftServer server) {
        Session session = find(server);
        if (session == null) return;
        requireThread(server);
        try { ProgressionFile.save(session.path(), session.store()); }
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

    private record Session(Rules rules, ProgressionStore store, Path path) {}
}
