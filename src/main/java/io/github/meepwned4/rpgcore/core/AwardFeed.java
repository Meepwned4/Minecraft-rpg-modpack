package io.github.meepwned4.rpgcore.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/** Presentation-only notification coalescing, independent of Minecraft and the ledger. */
public final class AwardFeed {
    public static final int MAX_CARDS = 3;
    public static final long DISPLAY_MS = 3500, LEVEL_UP_MS = 5000;
    private final List<Card> cards = new ArrayList<>();

    public void accept(AwardNotice notice, long now) {
        active(now);
        String primary = notice.gains().getFirst().progress().id();
        Card existing = cards.stream().filter(card -> card.primary().equals(primary)).findFirst().orElse(null);
        var rows = new LinkedHashMap<String, Row>();
        if (existing != null) {
            cards.remove(existing);
            for (var row : existing.rows()) rows.put(row.progress().id(), row);
        }
        for (var gain : notice.gains()) {
            String id = gain.progress().id();
            var prior = rows.get(id);
            long previous = prior == null ? 0 : prior.xp();
            // The combined display delta can never exceed current lifetime XP.
            long sum = previous > gain.progress().totalXp() - gain.xp()
                    ? gain.progress().totalXp() : previous + gain.xp();
            long levelUpUntil = gain.leveledUp() ? now + LEVEL_UP_MS : prior == null ? 0 : prior.levelUpUntil();
            rows.put(id, new Row(gain.progress(), sum, levelUpUntil));
        }
        long expires = Math.max(now + DISPLAY_MS,
                rows.values().stream().mapToLong(Row::levelUpUntil).max().orElse(0));
        cards.addFirst(new Card(primary, List.copyOf(rows.values()), existing == null ? now : existing.shownAt(), expires));
        if (cards.size() > MAX_CARDS) cards.removeLast();
    }

    public List<Card> active(long now) {
        cards.removeIf(card -> now >= card.expiresAt());
        return List.copyOf(cards);
    }

    public void clear() { cards.clear(); }

    public record Card(String primary, List<Row> rows, long shownAt, long expiresAt) {
        public Card { rows = List.copyOf(rows); }
    }

    public record Row(SkillSnapshot.Entry progress, long xp, long levelUpUntil) {
        public boolean levelUpVisible(long now) { return now < levelUpUntil; }
    }
}
