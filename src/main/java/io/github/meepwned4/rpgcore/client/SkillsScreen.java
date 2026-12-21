package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.core.SkillSnapshot;
import io.github.meepwned4.rpgcore.core.Track;
import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;

/** Responsive, paged character sheet. The server supplies all numeric values. */
final class SkillsScreen extends Screen {
    private static final int GOLD = 0xFFEBC47D, TEXT = 0xFFF0E9D8, MUTED = 0xFFBBB4A8;
    private static final int ROW_HEIGHT = 47;
    private SkillSnapshot snapshot;
    private Track.Kind category = Track.Kind.SKILL;
    private List<SkillSnapshot.Entry> visible = List.of();
    private int page, columns, perPage, left, panelWidth, top, bottom, listTop, cardWidth, ticks;
    private Button skills, attributes, previous, next;

    SkillsScreen() { super(Component.translatable("screen.rpg_core.skills")); }

    @Override
    protected void init() {
        panelWidth = Math.min(620, width - 12);
        left = (width - panelWidth) / 2;
        top = 6;
        bottom = height - 6;
        listTop = top + 48;
        columns = panelWidth >= 460 ? 2 : 1;
        cardWidth = (panelWidth - 20 - (columns - 1) * 6) / columns;
        perPage = columns * Math.max(1, (bottom - 32 - listTop) / ROW_HEIGHT);

        int tabWidth = Math.min(116, (panelWidth - 24) / 2);
        skills = addRenderableWidget(Button.builder(Component.translatable("screen.rpg_core.skills.tab"),
                b -> select(Track.Kind.SKILL)).bounds(left + 10, top + 23, tabWidth, 20).build());
        attributes = addRenderableWidget(Button.builder(Component.translatable("screen.rpg_core.attributes.tab"),
                b -> select(Track.Kind.ATTRIBUTE)).bounds(left + 14 + tabWidth, top + 23, tabWidth, 20).build());
        previous = addRenderableWidget(Button.builder(Component.literal("<"),
                b -> changePage(-1)).bounds(left + 10, bottom - 25, 22, 20).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"),
                b -> changePage(1)).bounds(left + 36, bottom - 25, 22, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"),
                b -> onClose()).bounds(left + panelWidth - 70, bottom - 25, 60, 20).build());
        updateView();
        request();
    }

    private void select(Track.Kind kind) {
        category = kind;
        page = 0;
        updateView();
    }

    private int pageCount() { return Math.max(1, (visible.size() + perPage - 1) / perPage); }

    private void changePage(int delta) {
        page = Math.max(0, Math.min(pageCount() - 1, page + delta));
        updateView();
    }

    private void updateView() {
        visible = snapshot == null ? List.of() : snapshot.entries().stream()
                .filter(entry -> entry.kind() == category).toList();
        page = Math.max(0, Math.min(page, pageCount() - 1));
        skills.active = category != Track.Kind.SKILL;
        attributes.active = category != Track.Kind.ATTRIBUTE;
        previous.active = page > 0;
        next.active = page + 1 < pageCount();
    }

    void accept(SkillSnapshot snapshot) {
        boolean first = this.snapshot == null;
        this.snapshot = snapshot;
        updateView();
        if (first) System.out.println("RPG_CORE_UI skill screen received " + snapshot.entries().size() + " tracks");
    }

    private void request() {
        if (minecraft != null && minecraft.getConnection() != null) {
            PacketDistributor.sendToServer(new SkillsNetwork.Request());
        }
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void tick() {
        // Keep the open sheet current without polling while it is closed.
        if (++ticks % 20 == 0) request();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // Screen.render invokes this after our custom content has been drawn.
        // Do not run vanilla's background blur over the cards or their text.
        // The custom dimming and panel background are drawn once in render().
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xD9000000);
        g.fill(left, top, left + panelWidth, bottom, 0xFF171819);
        g.fill(left + 1, top + 1, left + panelWidth - 1, top + 2, GOLD);
        g.drawString(font, getTitle(), left + 10, top + 8, GOLD, false);

        SkillSnapshot.Entry hovered = null;
        if (snapshot == null) {
            g.drawString(font, Component.translatable("screen.rpg_core.loading"), left + 10, listTop + 8, MUTED, false);
        } else if (visible.isEmpty()) {
            g.drawString(font, Component.translatable("screen.rpg_core.empty"), left + 10, listTop + 8, MUTED, false);
        } else {
            int start = page * perPage;
            for (int i = start; i < Math.min(start + perPage, visible.size()); i++) {
                int index = i - start;
                int x = left + 10 + (index % columns) * (cardWidth + 6);
                int y = listTop + (index / columns) * ROW_HEIGHT;
                var entry = visible.get(i);
                boolean hover = mouseX >= x && mouseX < x + cardWidth && mouseY >= y && mouseY < y + ROW_HEIGHT - 5;
                if (hover) hovered = entry;
                drawCard(g, entry, x, y, hover);
            }
        }
        String pageText = (page + 1) + "/" + pageCount();
        g.drawString(font, pageText, left + 64, bottom - 19, MUTED, false);
        super.render(g, mouseX, mouseY, partialTick);
        if (hovered != null) {
            var e = hovered;
            String details = e.mastered() ? "Mastered" : e.xpIntoLevel() + " / " + e.xpForLevel() + " XP this level";
            g.renderComponentTooltip(font, List.of(Component.literal(displayName(e)),
                    Component.literal("Level " + e.level() + " / " + e.maxLevel()),
                    Component.literal(e.totalXp() + " total XP"),
                    Component.literal(details),
                    Component.literal(e.mastered() ? "Maximum level reached" : e.xpToNext() + " XP to next level")), mouseX, mouseY);
        }
    }

    private void drawCard(GuiGraphics g, SkillSnapshot.Entry entry, int x, int y, boolean hover) {
        g.fill(x, y, x + cardWidth, y + ROW_HEIGHT - 5, hover ? 0xFF39342B : 0xFF242627);
        String level = "Lv. " + entry.level();
        int levelW = font.width(level);
        String name = font.plainSubstrByWidth(displayName(entry), Math.max(1, cardWidth - levelW - 17));
        g.drawString(font, name, x + 6, y + 5, TEXT, false);
        g.drawString(font, level, x + cardWidth - 6 - levelW, y + 5, GOLD, false);
        int barW = cardWidth - 12;
        g.fill(x + 6, y + 16, x + 6 + barW, y + 21, 0xFF414244);
        g.fill(x + 6, y + 16, x + 6 + (int) (barW * entry.fraction()), y + 21, GOLD);
        String total = entry.totalXp() + " total XP";
        String next = entry.mastered() ? "Mastered" : entry.xpToNext() + " XP to next";
        g.drawString(font, font.plainSubstrByWidth(total, barW), x + 6, y + 24, MUTED, false);
        g.drawString(font, font.plainSubstrByWidth(next, barW), x + 6, y + 33, entry.mastered() ? GOLD : TEXT, false);
    }

    private static String displayName(SkillSnapshot.Entry entry) {
        String key = "track." + entry.id().replace(':', '.').replace('/', '.');
        var component = Component.translatable(key);
        String translated = component.getString();
        if (!translated.equals(key)) return translated;
        String path = entry.id().substring(entry.id().indexOf(':') + 1).replace('_', ' ').replace('/', ' ');
        if (path.isEmpty()) return entry.id();
        return path.substring(0, 1).toUpperCase(Locale.ROOT) + path.substring(1);
    }
}
