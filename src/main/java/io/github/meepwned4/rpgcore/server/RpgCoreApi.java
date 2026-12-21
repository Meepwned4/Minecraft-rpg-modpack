package io.github.meepwned4.rpgcore.server;

import io.github.meepwned4.rpgcore.core.*;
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
        return session.store().award(actor, session.rules(), action);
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
            }
            Rules rules;
            try (Reader reader = Files.newBufferedReader(config, StandardCharsets.UTF_8)) {
                rules = Rules.parse(reader);
            }
            SESSIONS.put(server, new Session(rules, ProgressionFile.load(data), data));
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
