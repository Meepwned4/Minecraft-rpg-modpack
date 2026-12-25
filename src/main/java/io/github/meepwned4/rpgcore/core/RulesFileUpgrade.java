package io.github.meepwned4.rpgcore.core;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.util.LinkedHashSet;
import java.util.TreeMap;
import java.util.TreeSet;

/** Backward-compatible, narrowly scoped world rule upgrades. */
public final class RulesFileUpgrade {
    private static final String STONE_ACTION = "action rpg_core:mine_stone rpg_core:mining=4 rpg_core:endurance=1";
    private static final String CONSTRUCTION_TRACK = "track skill rpg_core:construction 100 4000 600 28";
    private static final String CONSTRUCTION_ACTION = "action rpg_core:build_component rpg_core:construction=6 rpg_core:dexterity=1";
    private static final String EXPANDED_MINING_MARKER =
            "# Phase 2.3 mining categories; keep this marker when disabling a category.";
    private static final String SALVAGING_MARKER =
            "# Phase 2.3.3 salvaging; keep this marker when disabling an action or track.";
    private static final String SALVAGING_ID = "rpg_core:salvaging";
    private RulesFileUpgrade() {}

    /** Install the first magic progression set into existing world configs once, without replacing custom entries. */
    public static boolean enableMagic(Path config, String defaults) throws IOException {
        final String marker = "# Phase 2.15 magic progression; remove this marker to re-evaluate installation.";
        String existing = Files.readString(config, StandardCharsets.UTF_8);
        if (existing.lines().anyMatch(line -> line.strip().equals(marker))) return false;
        Rules old = Rules.parse(new StringReader(existing));
        Rules stock = Rules.parse(new StringReader(defaults));
        var next = new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        for (String id : new String[]{"rpg_core:spellcrafting", "rpg_core:ritualism",
                "rpg_core:arcane_research", "rpg_core:enchanting"}) {
            if (old.tracks().containsKey(id)) continue;
            String line = defaults.lines().map(RulesFileUpgrade::directive)
                    .filter(raw -> raw.startsWith("track skill " + id + " ")).findFirst().orElse(null);
            if (line != null && old.tracks().size() < SkillSnapshot.MAX_ENTRIES) next.append(line).append("\n");
        }
        for (String id : new String[]{"rpg_core:cast_spell", "rpg_core:cast_ritual",
                "rpg_core:research_arcana", "rpg_core:enchant_item"}) {
            if (old.hasAction(id)) continue;
            var awards = stock.awardsFor(id);
            if (awards.isEmpty()) continue;
            next.append("action ").append(id);
            for (var entry : new TreeMap<>(awards).entrySet()) {
                if (old.tracks().containsKey(entry.getKey()) || entry.getKey().startsWith("rpg_core:spellcrafting")
                        || entry.getKey().startsWith("rpg_core:ritualism") || entry.getKey().startsWith("rpg_core:arcane_research")
                        || entry.getKey().startsWith("rpg_core:enchanting")) {
                    // Include newly-added magic tracks only if their definition was included above.
                    boolean trackPresent = old.tracks().containsKey(entry.getKey())
                            || next.toString().lines().anyMatch(line -> directive(line).startsWith("track skill " + entry.getKey() + " "));
                    if (trackPresent) next.append(" ").append(entry.getKey()).append("=").append(entry.getValue());
                }
            }
            next.append("\n");
        }
        try { Rules.parse(new StringReader(next.toString())); }
        catch (IOException invalid) { return false; }
        replaceWithBackup(config, next.toString(), ".pre-magic.bak");
        return true;
    }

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
        // This older migration must not install actions referencing the new
        // Salvaging track before that track has been installed.
        for (var category : MiningCategory.values()) {
            if (!category.isSalvage()) actions.add(category.action());
        }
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

    /**
     * Add Salvaging to an existing world without rewriting existing definitions,
     * actions or XP. New actions inherit eligibility (not XP amounts) from the
     * former mining category so disabled training stays disabled.
     */
    public static boolean enableSalvaging(Path config, String currentDefaults) throws IOException {
        String existing = Files.readString(config, StandardCharsets.UTF_8);
        if (existing.lines().anyMatch(line -> line.strip().equals(SALVAGING_MARKER))) return false;
        Rules old = Rules.parse(new StringReader(existing));
        Rules defaults = Rules.parse(new StringReader(currentDefaults));
        Track prior = old.tracks().get(SALVAGING_ID);
        // Do not overwrite a custom incompatible track or exceed the track cap.
        if (prior != null && prior.kind() != Track.Kind.SKILL) return false;
        if (prior == null && old.tracks().size() >= SkillSnapshot.MAX_ENTRIES) return false;
        StringBuilder updated = new StringBuilder(existing.stripTrailing()).append("\n\n")
                .append(SALVAGING_MARKER).append("\n");
        if (prior == null) {
            String track = currentDefaults.lines().map(RulesFileUpgrade::directive)
                    .filter(line -> line.startsWith("track skill " + SALVAGING_ID + " "))
                    .findFirst().orElseThrow(() -> new IOException("Missing default Salvaging track"));
            updated.append(track).append("\n");
        }
        for (var category : MiningCategory.values()) {
            if (!category.isSalvage() || old.hasAction(category.action())
                    || !old.hasAction(category.previousMiningAction())) continue;
            updated.append("action ").append(category.action());
            for (var entry : new TreeMap<>(defaults.awardsFor(category.action())).entrySet()) {
                // If a custom world removed a secondary track, don't re-add it
                // or leave a dangling reference. Salvaging itself is registered above.
                if (entry.getKey().equals(SALVAGING_ID) || old.tracks().containsKey(entry.getKey())) {
                    updated.append(" ").append(entry.getKey()).append("=").append(entry.getValue());
                }
            }
            updated.append("\n");
        }
        // Leave unusual custom worlds intact if the added actions would exceed
        // the rule limits, rather than corrupting their existing valid config.
        try {
            Rules.parse(new StringReader(updated.toString()));
        } catch (IOException incompatible) {
            return false;
        }
        replaceWithBackup(config, updated.toString(), ".pre-salvaging.bak");
        return true;
    }

    /** Add only missing technique definitions to existing Mining worlds. */
    public static boolean enableMiningTechniques(Path config, String defaults) throws IOException {
        String marker = "# Phase 2.4.4 mining techniques; keep this marker when disabling a track/action.";
        String existing = Files.readString(config, StandardCharsets.UTF_8);
        if (existing.lines().anyMatch(line -> line.strip().equals(marker))) return false;
        Rules old = Rules.parse(new StringReader(existing));
        Track mining = old.tracks().get(MiningProficiency.TRACK);
        if (mining == null || mining.kind() != Track.Kind.SKILL) return false;
        var updated = new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        for (var mode : MiningTechniques.Mode.values()) {
            if (mode == MiningTechniques.Mode.NORMAL) continue;
            Track track = old.tracks().get(mode.track());
            if (track != null && track.kind() != Track.Kind.TECHNIQUE) continue;
            if (track == null) {
                var line = defaults.lines().map(RulesFileUpgrade::directive)
                        .filter(l -> l.startsWith("track technique " + mode.track() + " ")).findFirst().orElseThrow();
                updated.append(line).append("\n");
            }
            if (!old.hasAction(mode.action())) {
                var line = defaults.lines().map(RulesFileUpgrade::directive)
                        .filter(l -> l.startsWith("action " + mode.action() + " ")).findFirst().orElseThrow();
                updated.append(line).append("\n");
            }
        }
        try { Rules.parse(new StringReader(updated.toString())); }
        catch (IOException incompatible) { return false; }
        replaceWithBackup(config, updated.toString(), ".pre-mining-techniques.bak");
        return true;
    }

    /** Add Prospecting without overwriting world-specific tracks or award rules. */
    public static boolean enableProspecting(Path config, String defaults) throws IOException {
        String marker = "# Phase 2.5 prospecting; retain marker to intentionally disable the track/action.";
        String existing = Files.readString(config, StandardCharsets.UTF_8);
        if (existing.lines().anyMatch(line -> line.strip().equals(marker))) return false;
        Rules old = Rules.parse(new StringReader(existing));
        Rules stock = Rules.parse(new StringReader(defaults));
        Track track = old.tracks().get(Prospecting.TRACK);
        if (track != null && track.kind() != Track.Kind.SKILL) return false;
        var updated = new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        if (track == null) {
            String definition = defaults.lines().map(RulesFileUpgrade::directive)
                    .filter(l -> l.startsWith("track skill " + Prospecting.TRACK + " ")).findFirst().orElseThrow();
            updated.append(definition).append("\n");
        }
        if (!old.hasAction(Prospecting.ACTION)) {
            updated.append("action ").append(Prospecting.ACTION);
            for (var e : new TreeMap<>(stock.awardsFor(Prospecting.ACTION)).entrySet())
                if (e.getKey().equals(Prospecting.TRACK) || old.tracks().containsKey(e.getKey()))
                    updated.append(" ").append(e.getKey()).append("=").append(e.getValue());
            updated.append("\n");
        }
        try { Rules.parse(new StringReader(updated.toString())); }
        catch (IOException incompatible) { return false; }
        replaceWithBackup(config, updated.toString(), ".pre-prospecting.bak");
        return true;
    }

    /** First installation of Woodworking. Preserve custom action rates, curves and removed secondary tracks. */
    public static boolean enableWoodworking(Path config, String defaults) throws IOException {
        String marker = "# Phase 2.8 woodworking; retain marker to intentionally disable the track/action.";
        String existing = Files.readString(config, StandardCharsets.UTF_8);
        if (existing.lines().anyMatch(line -> line.strip().equals(marker))) return false;
        Rules old = Rules.parse(new StringReader(existing));
        Rules stock = Rules.parse(new StringReader(defaults));
        Track track = old.tracks().get(Woodworking.TRACK);
        if (track != null && track.kind() != Track.Kind.SKILL) return false;
        if (track == null && old.tracks().size() >= SkillSnapshot.MAX_ENTRIES) return false;
        var updated = new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        if (track == null) {
            String definition = defaults.lines().map(RulesFileUpgrade::directive)
                    .filter(l -> l.startsWith("track skill " + Woodworking.TRACK + " ")).findFirst().orElseThrow();
            updated.append(definition).append("\n");
        }
        for (String action : new java.util.TreeSet<>(Woodworking.ACTIONS)) {
            if (old.hasAction(action)) continue;
            updated.append("action ").append(action);
            for (var e : new TreeMap<>(stock.awardsFor(action)).entrySet()) {
                if (e.getKey().equals(Woodworking.TRACK) || old.tracks().containsKey(e.getKey()))
                    updated.append(" ").append(e.getKey()).append("=").append(e.getValue());
            }
            updated.append("\n");
        }
        try { Rules.parse(new StringReader(updated.toString())); }
        catch (IOException incompatible) { return false; }
        replaceWithBackup(config, updated.toString(), ".pre-woodworking.bak");
        return true;
    }

    /** Existing Smithing track and custom forge_item rule were introduced in Phase 1. */
    public static boolean enableSmithing(Path config, String defaults) throws IOException {
        String marker="# Phase 2.9 smithing; retain marker to intentionally disable actions.";
        String existing=Files.readString(config,StandardCharsets.UTF_8);
        if(existing.lines().anyMatch(line->line.strip().equals(marker)))return false;
        Rules old=Rules.parse(new StringReader(existing)),stock=Rules.parse(new StringReader(defaults));
        Track track=old.tracks().get(Smithing.TRACK);
        if(track==null||track.kind()!=Track.Kind.SKILL)return false;
        var updated=new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        for(String action:new java.util.TreeSet<>(Smithing.ACTIONS)){
            if(old.hasAction(action)||action.equals("rpg_core:forge_item"))continue;
            updated.append("action ").append(action);
            for(var e:new TreeMap<>(stock.awardsFor(action)).entrySet())
                if(old.tracks().containsKey(e.getKey()))updated.append(" ").append(e.getKey()).append("=").append(e.getValue());
            updated.append("\n");
        }
        try{Rules.parse(new StringReader(updated.toString()));}catch(IOException incompatible){return false;}
        replaceWithBackup(config,updated.toString(),".pre-smithing.bak");return true;
    }

    public static boolean enableMetallurgy(Path config,String defaults)throws IOException{
        String marker="# Phase 2.9b metallurgy; retain marker to intentionally disable actions.";
        String existing=Files.readString(config,StandardCharsets.UTF_8);
        if(existing.lines().anyMatch(line->line.strip().equals(marker)))return false;
        Rules old=Rules.parse(new StringReader(existing)),stock=Rules.parse(new StringReader(defaults));
        Track track=old.tracks().get(Smithing.TRACK);
        if(track==null||track.kind()!=Track.Kind.SKILL)return false;
        var updated=new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        for(String action:new java.util.TreeSet<>(SmithingMetallurgy.ACTIONS)){
            if(old.hasAction(action))continue;
            updated.append("action ").append(action);
            for(var e:new TreeMap<>(stock.awardsFor(action)).entrySet())
                if(old.tracks().containsKey(e.getKey()))updated.append(" ").append(e.getKey()).append("=").append(e.getValue());
            updated.append("\n");
        }
        try{Rules.parse(new StringReader(updated.toString()));}catch(IOException incompatible){return false;}
        replaceWithBackup(config,updated.toString(),".pre-metallurgy.bak");return true;
    }

    /** Enable the new disciplines once, preserve custom tracks/actions and deliberate removal of Blades. */
    public static boolean enableCombat(Path config,String defaults)throws IOException{
        String marker="# Phase 2.10 combat; retain marker to intentionally disable tracks/actions.";
        String existing=Files.readString(config,StandardCharsets.UTF_8);
        if(existing.lines().anyMatch(line->line.strip().equals(marker)))return false;
        Rules old=Rules.parse(new StringReader(existing)),stock=Rules.parse(new StringReader(defaults));
        // Blades was the existing combat placeholder; a custom world without it is not opted into combat.
        Track blades=old.tracks().get(Combat.Discipline.BLADES.track());
        if(blades==null||blades.kind()!=Track.Kind.SKILL)return false;
        var updated=new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        var available=new LinkedHashSet<>(old.tracks().keySet());
        for(var d:Combat.Discipline.values()){
            Track track=old.tracks().get(d.track());
            if(track!=null&&track.kind()!=Track.Kind.SKILL)continue;
            if(track==null){
                String line=defaults.lines().map(RulesFileUpgrade::directive)
                        .filter(l->l.startsWith("track skill "+d.track()+" ")).findFirst().orElseThrow();
                updated.append(line).append("\n");available.add(d.track());
            }
            for(String action:d.actions()){
                // Do not re-enable an explicitly removed legacy Blades action.
                if(old.hasAction(action)||d==Combat.Discipline.BLADES)continue;
                updated.append("action ").append(action);
                for(var e:new TreeMap<>(stock.awardsFor(action)).entrySet())
                    if(available.contains(e.getKey()))updated.append(" ").append(e.getKey()).append("=").append(e.getValue());
                updated.append("\n");
            }
        }
        try{Rules.parse(new StringReader(updated.toString()));}catch(IOException incompatible){return false;}
        replaceWithBackup(config,updated.toString(),".pre-combat.bak");return true;
    }

    /** Introduce Cooking once on an opted-in Farming world. Preserve custom tracks and awards. */
    public static boolean enableCooking(Path config,String defaults)throws IOException{
        String marker="# Phase 2.12 cooking; retain marker to intentionally disable the track/actions.";
        String existing=Files.readString(config,StandardCharsets.UTF_8);
        if(existing.lines().anyMatch(line->line.strip().equals(marker)))return false;
        Rules old=Rules.parse(new StringReader(existing)),stock=Rules.parse(new StringReader(defaults));
        var prior=old.tracks().get(Cooking.TRACK);var farming=old.tracks().get(Farming.TRACK);
        if(prior==null&&(farming==null||farming.kind()!=Track.Kind.SKILL)||prior!=null&&prior.kind()!=Track.Kind.SKILL)return false;
        if(prior==null&&old.tracks().size()>=SkillSnapshot.MAX_ENTRIES)return false;
        var updated=new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        if(prior==null)updated.append(defaults.lines().map(RulesFileUpgrade::directive)
                .filter(l->l.startsWith("track skill "+Cooking.TRACK+" ")).findFirst().orElseThrow()).append("\n");
        for(String action:new TreeSet<>(Cooking.ACTIONS)){
            if(old.hasAction(action))continue;
            updated.append("action ").append(action);
            for(var e:new TreeMap<>(stock.awardsFor(action)).entrySet())
                if(e.getKey().equals(Cooking.TRACK)||old.tracks().containsKey(e.getKey()))
                    updated.append(" ").append(e.getKey()).append("=").append(e.getValue());
            updated.append("\n");
        }
        try{Rules.parse(new StringReader(updated.toString()));}catch(IOException incompatible){return false;}
        replaceWithBackup(config,updated.toString(),".pre-cooking.bak");return true;
    }

    /** Introduce Herbalism once on an opted-in Farming world. Preserve custom tracks and awards. */
    public static boolean enableHerbalism(Path config,String defaults)throws IOException{
        String marker="# Phase 2.13 herbalism; retain marker to intentionally disable the track/actions.";
        String existing=Files.readString(config,StandardCharsets.UTF_8);
        if(existing.lines().anyMatch(line->line.strip().equals(marker)))return false;
        Rules old=Rules.parse(new StringReader(existing)),stock=Rules.parse(new StringReader(defaults));
        var prior=old.tracks().get(Herbalism.TRACK);var farming=old.tracks().get(Farming.TRACK);
        if(prior==null&&(farming==null||farming.kind()!=Track.Kind.SKILL)||prior!=null&&prior.kind()!=Track.Kind.SKILL)return false;
        if(prior==null&&old.tracks().size()>=SkillSnapshot.MAX_ENTRIES)return false;
        var updated=new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        if(prior==null)updated.append(defaults.lines().map(RulesFileUpgrade::directive)
                .filter(l->l.startsWith("track skill "+Herbalism.TRACK+" ")).findFirst().orElseThrow()).append("\n");
        for(String action:new TreeSet<>(Herbalism.ACTIONS)){
            if(old.hasAction(action))continue;
            updated.append("action ").append(action);
            for(var e:new TreeMap<>(stock.awardsFor(action)).entrySet())
                if(e.getKey().equals(Herbalism.TRACK)||old.tracks().containsKey(e.getKey()))
                    updated.append(" ").append(e.getKey()).append("=").append(e.getValue());
            updated.append("\n");
        }
        try{Rules.parse(new StringReader(updated.toString()));}catch(IOException incompatible){return false;}
        replaceWithBackup(config,updated.toString(),".pre-herbalism.bak");return true;
    }

    /** Introduce Alchemy once on an opted-in Herbalism world. Preserve custom tracks and awards. */
    public static boolean enableAlchemy(Path config,String defaults)throws IOException{
        String marker="# Phase 2.14 alchemy; retain marker to intentionally disable the track/actions.";
        String existing=Files.readString(config,StandardCharsets.UTF_8);
        if(existing.lines().anyMatch(line->line.strip().equals(marker)))return false;
        Rules old=Rules.parse(new StringReader(existing)),stock=Rules.parse(new StringReader(defaults));
        var prior=old.tracks().get(Alchemy.TRACK);var herbalism=old.tracks().get(Herbalism.TRACK);
        if(prior==null&&(herbalism==null||herbalism.kind()!=Track.Kind.SKILL)||prior!=null&&prior.kind()!=Track.Kind.SKILL)return false;
        if(prior==null&&old.tracks().size()>=SkillSnapshot.MAX_ENTRIES)return false;
        var updated=new StringBuilder(existing.stripTrailing()).append("\n\n").append(marker).append("\n");
        if(prior==null)updated.append(defaults.lines().map(RulesFileUpgrade::directive)
                .filter(l->l.startsWith("track skill "+Alchemy.TRACK+" ")).findFirst().orElseThrow()).append("\n");
        for(String action:new TreeSet<>(Alchemy.ACTIONS)){
            if(old.hasAction(action))continue;
            updated.append("action ").append(action);
            for(var e:new TreeMap<>(stock.awardsFor(action)).entrySet())
                if(e.getKey().equals(Alchemy.TRACK)||old.tracks().containsKey(e.getKey()))
                    updated.append(" ").append(e.getKey()).append("=").append(e.getValue());
            updated.append("\n");
        }
        try{Rules.parse(new StringReader(updated.toString()));}catch(IOException incompatible){return false;}
        replaceWithBackup(config,updated.toString(),".pre-alchemy.bak");return true;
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
