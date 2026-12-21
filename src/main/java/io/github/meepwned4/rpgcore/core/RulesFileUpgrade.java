package io.github.meepwned4.rpgcore.core;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.util.LinkedHashSet;
import java.util.TreeMap;

/** Backward-compatible, narrowly scoped world rule upgrades. */
public final class RulesFileUpgrade {
    private static final String STONE_ACTION = "action rpg_core:mine_stone rpg_core:mining=4 rpg_core:endurance=1";
    private static final String CONSTRUCTION_TRACK = "track skill rpg_core:construction 100 4000 600 28";
    private static final String CONSTRUCTION_ACTION = "action rpg_core:build_component rpg_core:construction=6 rpg_core:dexterity=1";
    private static final String EXPANDED_MINING_MARKER =
            "# Phase 2.3 mining categories; keep this marker when disabling a category.";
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

    /**
     * Add the new action categories to already-existing worlds with the stock
     * ore/stone award balance. Preserve all custom actions, comments and XP.
     * A persistent comment distinguishes a deliberate removal on a later start.
     */
    public static boolean enableExpandedMining(Path config, String currentDefaults) throws IOException {
        String existing = Files.readString(config, StandardCharsets.UTF_8);
        if (existing.lines().anyMatch(line -> line.strip().equals(EXPANDED_MINING_MARKER))) return false;
        Rules old = Rules.parse(new StringReader(existing));
        Rules defaults = Rules.parse(new StringReader(currentDefaults));
        for (String base : new String[]{"rpg_core:mine_ore", "rpg_core:mine_stone"}) {
            if (!old.hasAction(base) || !old.awardsFor(base).equals(defaults.awardsFor(base))) return false;
        }
        var actions = new LinkedHashSet<String>();
        for (var category : MiningCategory.values()) actions.add(category.action());
        var updated = new StringBuilder(existing.stripTrailing()).append("\n\n").append(EXPANDED_MINING_MARKER).append("\n");
        for (String action : actions) {
            if (old.hasAction(action)) continue;
            updated.append("action ").append(action);
            for (var entry : new TreeMap<>(defaults.awardsFor(action)).entrySet()) {
                updated.append(" ").append(entry.getKey()).append("=").append(entry.getValue());
            }
            updated.append("\n");
        }
        Rules.parse(new StringReader(updated.toString()));
        replaceWithBackup(config, updated.toString(), ".pre-expanded-mining.bak");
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
