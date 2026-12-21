package io.github.meepwned4.rpgcore.core;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

/** Presentation-only notification coalescing, independent of Minecraft and the ledger. */
public final class AwardFeed {
    public static final long DISPLAY_MS = 3500, LEVEL_UP_MS = 5000;
    private Card card;

    public void accept(AwardNotice notice, long now) {
        active(now);
        String primary = notice.gains().getFirst().progress().id();
        // One active notification session, regardless of the newest action's
        // primary skill or whether it shares any tracks with earlier actions.
        Card existing = card;
        var rows = new LinkedHashMap<String, Row>();
        if (existing != null) {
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
        // Most recent action's primary track first, even if an earlier
        // skill has accumulated more XP. All remaining gains stay in the card.
        List<Row> ordered = rows.values().stream()
                .sorted(Comparator.comparing((Row row) -> !row.progress().id().equals(primary))
                        .thenComparing(row -> row.progress().kind())
                        .thenComparing(Comparator.comparingLong(Row::xp).reversed())
                        .thenComparing(row -> row.progress().id()))
                .toList();
        card = new Card(primary, ordered, existing == null ? now : existing.shownAt(), expires);
    }

    public List<Card> active(long now) {
        if (card != null && now >= card.expiresAt()) card = null;
        return card == null ? List.of() : List.of(card);
    }

    public void clear() { card = null; }

    public record Card(String primary, List<Row> rows, long shownAt, long expiresAt) {
        public Card { rows = List.copyOf(rows); }
    }

    public record Row(SkillSnapshot.Entry progress, long xp, long levelUpUntil) {
        public boolean levelUpVisible(long now) { return now < levelUpUntil; }
    }
}
