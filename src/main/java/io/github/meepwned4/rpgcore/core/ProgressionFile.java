package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.*;

/** Crash-resistant replacement of a world-scoped ledger; never silently resets invalid data. */
public final class ProgressionFile {
    private ProgressionFile() {}

    public static ProgressionStore load(Path file) throws IOException {
        try (InputStream input = new BufferedInputStream(Files.newInputStream(file))) {
            return ProgressionStore.read(input);
        } catch (NoSuchFileException e) {
            return new ProgressionStore();
        }
    }

    public static void save(Path file, ProgressionStore store) throws IOException {
        if (!store.isDirty()) return;
        Path target = file.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), "rpg-progress-", ".tmp");
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE);
                 OutputStream output = new BufferedOutputStream(Channels.newOutputStream(channel))) {
                store.write(output);
                output.flush();
                channel.force(true);
            }
            // Fail rather than overwriting a valid save non-atomically.
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            store.markSaved();
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
