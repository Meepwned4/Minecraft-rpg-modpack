package io.github.meepwned4.rpgcore.core;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.channels.FileChannel;

/** One-time upgrade of the exact unmodified pre-stone rules template. */
public final class RulesFileUpgrade {
    private static final String STONE_ACTION = "action rpg_core:mine_stone rpg_core:mining=4 rpg_core:endurance=1";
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

        Path target = config.toAbsolutePath();
        Path backup = target.resolveSibling(target.getFileName() + ".pre-phase2.2.bak");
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
        return true;
    }
}
