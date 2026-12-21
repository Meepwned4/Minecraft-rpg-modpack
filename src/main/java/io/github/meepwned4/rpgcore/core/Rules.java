package io.github.meepwned4.rpgcore.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Versioned, immutable progression registry. Server configuration is authoritative. */
public final class Rules {
    private final Map<String, Track> tracks;
    private final Map<String, Map<String, Long>> actions;

    private Rules(Map<String, Track> tracks, Map<String, Map<String, Long>> actions) {
        this.tracks = Map.copyOf(tracks);
        this.actions = Map.copyOf(actions);
    }

    public static Rules parse(Reader reader) throws IOException {
        var tracks = new LinkedHashMap<String, Track>();
        var actions = new LinkedHashMap<String, Map<String, Long>>();
        var lines = new BufferedReader(reader);
        String line;
        int number = 0;
        boolean version = false;
        while ((line = lines.readLine()) != null) {
            number++;
            line = line.split("#", 2)[0].strip();
            if (line.isEmpty()) continue;
            String[] words = line.split("\\s+");
            try {
                if (!version) {
                    if (!line.equals("version 1")) throw new IllegalArgumentException("Expected version 1");
                    version = true;
                    continue;
                }
                switch (words[0]) {
                    case "track" -> {
                        if (words.length != 7) throw new IllegalArgumentException("Expected seven track fields");
                        Track track = new Track(words[2], Track.Kind.valueOf(words[1].toUpperCase(Locale.ROOT)),
                                Integer.parseInt(words[3]), Long.parseLong(words[4]), Long.parseLong(words[5]), Long.parseLong(words[6]));
                        if (tracks.putIfAbsent(track.id(), track) != null) throw new IllegalArgumentException("Duplicate track");
                        if (tracks.size() > 1024) throw new IllegalArgumentException("Too many tracks");
                    }
                    case "action" -> {
                        if (words.length < 3 || words.length > 66) throw new IllegalArgumentException("Expected 1–64 linked awards");
                        String id = Ids.require(words[1]);
                        var awards = new LinkedHashMap<String, Long>();
                        for (int i = 2; i < words.length; i++) {
                            String[] pair = words[i].split("=", -1);
                            if (pair.length != 2) throw new IllegalArgumentException("Expected track=xp");
                            String track = Ids.require(pair[0]);
                            long xp = Long.parseLong(pair[1]);
                            if (xp <= 0 || xp > 1_000_000L || awards.putIfAbsent(track, xp) != null) {
                                throw new IllegalArgumentException("Invalid or duplicate award");
                            }
                        }
                        if (actions.putIfAbsent(id, Map.copyOf(awards)) != null) throw new IllegalArgumentException("Duplicate action");
                        if (actions.size() > 4096) throw new IllegalArgumentException("Too many actions");
                    }
                    default -> throw new IllegalArgumentException("Unknown directive");
                }
            } catch (IllegalArgumentException e) {
                throw new IOException("Invalid RPG rules at line " + number + ": " + e.getMessage(), e);
            }
        }
        if (!version || tracks.isEmpty()) throw new IOException("Missing rules version or tracks");
        for (var entry : actions.entrySet()) {
            for (String track : entry.getValue().keySet()) {
                if (!tracks.containsKey(track)) throw new IOException("Action " + entry.getKey() + " references unknown track " + track);
            }
        }
        return new Rules(tracks, actions);
    }

    public boolean hasAction(String actionId) { return actions.containsKey(actionId); }

    public Map<String, Track> tracks() { return tracks; }
    public Track track(String id) {
        Track result = tracks.get(id);
        if (result == null) throw new IllegalArgumentException("Unknown track: " + id);
        return result;
    }

    public Map<String, Long> awardsFor(String actionId) {
        Map<String, Long> result = actions.get(actionId);
        if (result == null) throw new IllegalArgumentException("Unknown action: " + actionId);
        return result;
    }
}
