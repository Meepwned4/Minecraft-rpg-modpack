package io.github.meepwned4.rpgcore.core;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Add new catalog families once without rewriting existing vanilla/custom rules. */
public final class ContentRulesUpgrade {
    public static final String MARKER = "# Phase 2.6 catalog additions";
    private ContentRulesUpgrade() {}

    /**
     * Each family is migrated atomically. Existing custom definitions of that family
     * or any registered block are kept, not silently overwritten. The marker also
     * respects intentional deletion after installation.
     */
    public static boolean geology(Path path, String extension) throws IOException {
        String old = Files.readString(path, StandardCharsets.UTF_8);
        if (old.lines().anyMatch(l -> l.strip().equals(MARKER))) return false;
        Geology existing = Geology.parse(new StringReader(old));
        // A version-only geology file is the documented disable switch.
        if (existing.mappedBlocks().isEmpty() && families(old, "material").isEmpty()) return false;
        Set<String> priorFamilies = families(old, "material");
        var byFamily = group(extension);
        var added = new ArrayList<String>();
        for (var entry : byFamily.entrySet()) {
            if (priorFamilies.contains(entry.getKey())) continue;
            boolean conflict = entry.getValue().stream().map(line -> line.split("\\s+"))
                    .filter(f -> f[0].equals("blocks")).flatMap(f -> Arrays.stream(f).skip(2))
                    .anyMatch(existing.mappedBlocks()::contains);
            if (!conflict) added.addAll(entry.getValue());
        }
        String next = join(old, added);
        Geology.parse(new StringReader(next)); // validate full merged document before touching disk
        replace(path, next);
        return true;
    }
    public static boolean quality(Path path, String extension) throws IOException {
        String old = Files.readString(path, StandardCharsets.UTF_8);
        if (old.lines().anyMatch(l -> l.strip().equals(MARKER))) return false;
        MaterialQuality prior = MaterialQuality.parse(new StringReader(old));
        Set<String> priorFamilies = families(old, "drops");
        Set<String> items = new HashSet<>(prior.mappedItems());
        var added = new ArrayList<String>();
        for (var entry : group(extension).entrySet()) {
            if (priorFamilies.contains(entry.getKey())) continue;
            boolean conflict = entry.getValue().stream().map(l -> l.split("\\s+"))
                    .flatMap(f -> Arrays.stream(f).skip(2)).anyMatch(items::contains);
            if (!conflict) {
                added.addAll(entry.getValue());
                for (String line : entry.getValue()) items.addAll(Arrays.asList(line.split("\\s+")).subList(2,line.split("\\s+").length));
            }
        }
        String next = join(old, added);
        MaterialQuality.parse(new StringReader(next));
        replace(path, next);
        return true;
    }
    public static final String FORESTRY_MARKER = "# Magical forestry catalog additions";
    public static boolean forestry(Path path) throws IOException {
        String old = Files.readString(path, StandardCharsets.UTF_8);
        if (old.lines().anyMatch(l -> l.strip().equals(FORESTRY_MARKER))) return false;
        Forestry existing = Forestry.parse(new StringReader(old));
        // An explicitly empty forestry catalog is a disable switch.
        if (existing.species().isEmpty()) return false;
        var added = MagicTreeCatalog.TREES.stream().filter(t -> !existing.species().containsKey(t.timber()))
                .map(MagicTreeCatalog.Tree::rule).toList();
        String next = old.stripTrailing() + "\n\n" + FORESTRY_MARKER + "\n" + String.join("\n", added) + "\n";
        Forestry.parse(new StringReader(next));
        replace(path, next, ".pre-magic-trees.bak");
        return true;
    }
    private static String join(String prior, List<String> additions) {
        return prior.stripTrailing() + "\n\n" + MARKER + "\n" + String.join("\n", additions) + "\n";
    }
    private static Set<String> families(String content, String directive) {
        Set<String> result = new HashSet<>();
        content.lines().map(ContentRulesUpgrade::strip).filter(l -> !l.isEmpty())
                .map(l -> l.split("\\s+")).filter(f -> f.length >= 2 && f[0].equals(directive)).forEach(f -> result.add(f[1]));
        return result;
    }
    private static Map<String,List<String>> group(String fragment) throws IOException {
        var groups = new LinkedHashMap<String,List<String>>();
        for (String raw : fragment.lines().toList()) {
            String line = strip(raw);
            if (line.isEmpty()) continue;
            String[] f = line.split("\\s+");
            if (f.length < 3 || !Set.of("material","blocks","secondary","drops").contains(f[0]))
                throw new IOException("Invalid catalog rules fragment");
            groups.computeIfAbsent(Ids.require(f[1]), ignored -> new ArrayList<>()).add(line);
        }
        return groups;
    }
    private static String strip(String line) { return line.split("#",2)[0].strip(); }
    private static void replace(Path config, String next) throws IOException {
        replace(config, next, ".pre-material-catalog.bak");
    }
    private static void replace(Path config, String next, String backupSuffix) throws IOException {
        Path target = config.toAbsolutePath();
        Path backup = target.resolveSibling(target.getFileName() + backupSuffix);
        try { Files.copy(target, backup); } catch (FileAlreadyExistsException ignored) {}
        Path tmp = Files.createTempFile(target.getParent(), "rpg-catalog-", ".tmp");
        try {
            Files.writeString(tmp,next,StandardCharsets.UTF_8);
            try (var channel = FileChannel.open(tmp,StandardOpenOption.WRITE)) { channel.force(true); }
            Files.move(tmp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }
}
