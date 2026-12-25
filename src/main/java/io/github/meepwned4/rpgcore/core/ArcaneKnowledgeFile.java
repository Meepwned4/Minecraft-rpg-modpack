package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.*;

/** Crash-resistant world-local persistence for the arcane journal. */
public final class ArcaneKnowledgeFile {
    private ArcaneKnowledgeFile() {}

    public static ArcaneKnowledgeStore load(Path file) throws IOException {
        try (InputStream input = new BufferedInputStream(Files.newInputStream(file))) {
            return ArcaneKnowledgeStore.read(input);
        } catch (NoSuchFileException e) {
            return new ArcaneKnowledgeStore();
        }
    }

    public static void save(Path file, ArcaneKnowledgeStore store) throws IOException {
        if (!store.isDirty()) return;
        Path target = file.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), "rpg-arcane-journal-", ".tmp");
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE);
                 OutputStream output = new BufferedOutputStream(Channels.newOutputStream(channel))) {
                store.write(output);
                output.flush();
                channel.force(true);
            }
            Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            store.markSaved();
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
