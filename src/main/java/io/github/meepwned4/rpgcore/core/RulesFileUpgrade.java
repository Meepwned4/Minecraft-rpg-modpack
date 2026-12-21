package io.github.meepwned4.rpgcore.core;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.channels.FileChannel;

/** Backward-compatible, narrowly scoped world rule upgrades. */
public final class RulesFileUpgrade {
    private static final String STONE_ACTION = "action rpg_core:mine_stone rpg_core:mining=4 rpg_core:endurance=1";
    private static final String CONSTRUCTION_TRACK = "track skill rpg_core:construction 100 4000 600 28";
    private static final String CONSTRUCTION_ACTION = "action rpg_core:build_component rpg_core:construction=6 rpg_core:dexterity=1";
    private RulesFileUpgrade() {}

    public static boolean enableStoneOnLegacyDefaults(Path config, String legacyDefaults) throws IOException {
        String existing = Files.readString(config, StandardCharsets.UTF_8);
        // Do not rewrite custom rules or re-enable an intentionally disabled
        // action in a newer template. Tolerate platform line endings.
        if (!existing.lines().toList().equals(legacyDefaults.lines().toList())) return false;
        String upgraded = existing.stripTrailing() + "\n\n"
                + "# Phase 2.2 upgrade: natural rock training; remove the action to disable it.\n"
                + STONE_ACTION + "\n";
        Rules.parse(new StringReader(upgraded)); // Validate before touching disk.

        replaceWithBackup(config, upgraded, ".pre-phase2.2.bak");
        return true;
    }

    /**
     * Retire the built-in placeholder without disturbing other custom rules.
     * If another action references Construction, or its definition/action has
     * been customized, leave the configuration intact for its owner.
     */
    public static boolean retireStockConstruction(Path config) throws IOException {
        String existing = Files.readString(config, StandardCharsets.UTF_8);
        Rules old = Rules.parse(new StringReader(existing));
        if (!old.tracks().containsKey("rpg_core:construction")) return false;
        var lines = existing.lines().toList();
        if (lines.stream().noneMatch(line -> directive(line).equals(CONSTRUCTION_TRACK))) return false;
        if (old.hasAction("rpg_core:build_component")
                && lines.stream().noneMatch(line -> directive(line).equals(CONSTRUCTION_ACTION))) return false;
        String updated = String.join("\n", lines.stream()
                .filter(line -> !directive(line).equals(CONSTRUCTION_TRACK)
                        && !directive(line).equals(CONSTRUCTION_ACTION)).toList()) + "\n";
        try {
            Rules.parse(new StringReader(updated));
        } catch (IOException remainingReference) {
            // The original was valid; some custom action depends on this track.
            return false;
        }
        replaceWithBackup(config, updated, ".pre-construction-removal.bak");
        return true;
    }

    private static String directive(String line) {
        return line.split("#", 2)[0].strip().replaceAll("\\s+", " ");
    }

    private static void replaceWithBackup(Path config, String upgraded, String suffix) throws IOException {
        Path target = config.toAbsolutePath();
        Path backup = target.resolveSibling(target.getFileName() + suffix);
        try {
            Files.copy(target, backup);
        } catch (FileAlreadyExistsException ignored) {
            // A prior interrupted migration may already have made the backup.
            // Preserve it rather than overwriting it.
        }
        Path temporary = Files.createTempFile(target.getParent(), "rpg-rules-", ".tmp");
        try {
            Files.writeString(temporary, upgraded, StandardCharsets.UTF_8);
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
