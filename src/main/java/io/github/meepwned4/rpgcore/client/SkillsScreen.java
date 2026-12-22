package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.core.SkillSnapshot;
import io.github.meepwned4.rpgcore.core.MiningProficiency;
import io.github.meepwned4.rpgcore.core.MiningTechniques;
import io.github.meepwned4.rpgcore.core.Track;
import io.github.meepwned4.rpgcore.network.SkillsNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Responsive, paged character sheet. The server supplies all numeric values. */
final class SkillsScreen extends Screen {
    private static final int GOLD = 0xFFEBC47D, TEXT = 0xFFF0E9D8, MUTED = 0xFFBBB4A8;
    private static final int ROW_HEIGHT = 47, MINING_ROW_HEIGHT = 56;
    private SkillSnapshot snapshot;
    private MiningProficiency.Profile miningProfile;
    private boolean miningView, techniqueView;
    private MiningTechniques.Profile techniqueProfile;
    private List<MiningTechniques.Mode> visibleTechniques = List.of();
    private final Map<MiningTechniques.Mode, Button> modeButtons = new java.util.EnumMap<>(MiningTechniques.Mode.class);
    private List<Map.Entry<String, MiningProficiency.ToolStatus>> visibleTools = List.of();
    private Track.Kind category = Track.Kind.SKILL;
    private List<SkillSnapshot.Entry> visible = List.of();
    private int page, columns, perPage, left, panelWidth, top, bottom, listTop, cardWidth, ticks;
    private Button skills, attributes, mining, techniques, previous, next;

    SkillsScreen() { super(Component.translatable("screen.rpg_core.skills")); }

    @Override
    protected void init() {
        panelWidth = Math.min(620, width - 12);
        left = (width - panelWidth) / 2;
        top = 6;
        bottom = height - 6;
        listTop = top + 48;
        miningProfile = SkillsNetwork.hasClientMiningProfile() ? SkillsNetwork.clientMiningProfile() : null;
        techniqueProfile = SkillsNetwork.hasClientTechniqueProfile() ? SkillsNetwork.clientTechniqueProfile() : null;
        columns = panelWidth >= 460 ? 2 : 1;
        cardWidth = (panelWidth - 20 - (columns - 1) * 6) / columns;
        perPage = columns * Math.max(1, (bottom - 32 - listTop) / ROW_HEIGHT);

        int tabWidth = Math.min(116, (panelWidth - 32) / 4);
        skills = addRenderableWidget(Button.builder(Component.translatable("screen.rpg_core.skills.tab"),
                b -> select(Track.Kind.SKILL)).bounds(left + 10, top + 23, tabWidth, 20).build());
        attributes = addRenderableWidget(Button.builder(Component.translatable("screen.rpg_core.attributes.tab"),
                b -> select(Track.Kind.ATTRIBUTE)).bounds(left + 14 + tabWidth, top + 23, tabWidth, 20).build());
        mining = addRenderableWidget(Button.builder(Component.translatable("screen.rpg_core.mining.tab"),
                b -> selectMining()).bounds(left + 18 + 2 * tabWidth, top + 23, tabWidth, 20).build());
        techniques = addRenderableWidget(Button.builder(Component.literal("Techniques"),
                b -> selectTechniques()).bounds(left + 22 + 3 * tabWidth, top + 23, tabWidth, 20).build());
        modeButtons.clear();
        for (var mode : MiningTechniques.Mode.values()) {
            modeButtons.put(mode, addRenderableWidget(Button.builder(Component.literal(mode.label()),
                    b -> choose(mode)).bounds(left + 10 + mode.ordinal() * (tabWidth + 4), top + 61, tabWidth, 18).build()));
        }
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
        miningView = false;
        techniqueView = false;
        category = kind;
        page = 0;
        updateView();
    }

    private void selectMining() {
        miningView = true;
        techniqueView = false;
        page = 0;
        updateView();
        request();
    }

    private void selectTechniques() {
        miningView = false;
        techniqueView = true;
        page = 0;
        updateView();
        request();
    }

    private void choose(MiningTechniques.Mode mode) {
        if (minecraft != null && minecraft.getConnection() != null) {
            PacketDistributor.sendToServer(new SkillsNetwork.SelectTechnique(mode));
        }
    }

    private MiningTechniques.Effect selectedEffect() {
        return techniqueProfile == null ? MiningTechniques.Effect.NEUTRAL : techniqueProfile.selectedEffect();
    }

    private int pageCount() {
        int count = techniqueView ? visibleTechniques.size() : miningView ? visibleTools.size() : visible.size();
        return Math.max(1, (count + perPage - 1) / perPage);
    }

    private void changePage(int delta) {
        page = Math.max(0, Math.min(pageCount() - 1, page + delta));
        updateView();
    }

    private void updateView() {
        visible = snapshot == null ? List.of() : snapshot.entries().stream()
                .filter(entry -> entry.kind() == category).toList();
        visibleTools = miningProfile == null ? List.of() : miningProfile.orderedTools();
        visibleTechniques = techniqueProfile == null ? List.of() : java.util.Arrays.stream(MiningTechniques.Mode.values())
                .filter(techniqueProfile.statuses()::containsKey).toList();
        listTop = top + (techniqueView ? 84 : miningView ? 62 : 48);
        perPage = columns * Math.max(1, (bottom - 32 - listTop) / ((miningView || techniqueView) ? MINING_ROW_HEIGHT : ROW_HEIGHT));
        page = Math.max(0, Math.min(page, pageCount() - 1));
        skills.active = miningView || techniqueView || category != Track.Kind.SKILL;
        attributes.active = miningView || techniqueView || category != Track.Kind.ATTRIBUTE;
        mining.active = !miningView;
        techniques.active = !techniqueView;
        modeButtons.forEach((mode, button) -> {
            button.visible = techniqueView;
            button.active = techniqueView && techniqueProfile != null && mode != techniqueProfile.selected()
                    && (mode == MiningTechniques.Mode.STANDARD || techniqueProfile.statuses().containsKey(mode));
        });
        previous.active = page > 0;
        next.active = page + 1 < pageCount();
    }

    void accept(SkillSnapshot snapshot) {
        boolean first = this.snapshot == null;
        this.snapshot = snapshot;
        updateView();
        if (first) System.out.println("RPG_CORE_UI skill screen received " + snapshot.entries().size() + " tracks");
    }

    void acceptMining(MiningProficiency.Profile profile) {
        miningProfile = profile;
        updateView();
    }

    void acceptTechniques(MiningTechniques.Profile profile) {
        techniqueProfile = profile;
        updateView();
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
        Map.Entry<String, MiningProficiency.ToolStatus> hoveredTool = null;
        if (techniqueView) {
            if (techniqueProfile == null) {
                g.drawString(font, "Waiting for technique data...", left + 10, top + 49, MUTED, false);
            } else {
                g.drawString(font, "Active extraction: " + techniqueProfile.selected().label(), left + 10, top + 49, GOLD, false);
                if (visibleTechniques.isEmpty()) g.drawString(font, "No configured techniques.", left + 10, listTop + 5, MUTED, false);
                int start = page * perPage;
                for (int i = start; i < Math.min(start + perPage, visibleTechniques.size()); i++) {
                    int index = i - start;
                    int x = left + 10 + (index % columns) * (cardWidth + 6);
                    int y = listTop + (index / columns) * MINING_ROW_HEIGHT;
                    var mode = visibleTechniques.get(i);
                    var status = techniqueProfile.statuses().get(mode);
                    boolean hover = mouseX >= x && mouseX < x + cardWidth && mouseY >= y && mouseY < y + MINING_ROW_HEIGHT - 5;
                    if (hover) hovered = status.progress();
                    drawTechniqueCard(g, mode, status, x, y, hover);
                }
            }
        } else if (miningView) {
            if (miningProfile == null) {
                g.drawString(font, "Waiting for Mining data...", left + 10, listTop + 8, MUTED, false);
            } else if (miningProfile.level() == 0) {
                g.drawString(font, "Mining skill not configured.", left + 10, listTop + 8, MUTED, false);
            } else {
                String heading = "Mining Lv. " + miningProfile.level();
                if (snapshot != null) {
                    var progress = snapshot.entries().stream()
                            .filter(e -> e.id().equals(MiningProficiency.TRACK) && e.level() == miningProfile.level())
                            .findFirst().orElse(null);
                    if (progress != null) heading += progress.mastered() ? " | Mastered" : " | " + progress.xpToNext() + " XP to next";
                }
                if (techniqueProfile != null) heading += " | " + techniqueProfile.selected().label();
                g.drawString(font, font.plainSubstrByWidth(heading, panelWidth - 20), left + 10, top + 49, GOLD, false);
                if (visibleTools.isEmpty()) {
                    g.drawString(font, "No configured tool penalties.", left + 10, listTop + 8, MUTED, false);
                } else {
                    int start = page * perPage;
                    for (int i = start; i < Math.min(start + perPage, visibleTools.size()); i++) {
                        int index = i - start;
                        int x = left + 10 + (index % columns) * (cardWidth + 6);
                        int y = listTop + (index / columns) * MINING_ROW_HEIGHT;
                        var entry = visibleTools.get(i);
                        boolean hover = mouseX >= x && mouseX < x + cardWidth && mouseY >= y && mouseY < y + MINING_ROW_HEIGHT - 5;
                        if (hover) hoveredTool = entry;
                        drawMiningCard(g, entry, x, y, hover);
                    }
                }
            }
        } else if (snapshot == null) {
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
        if (hoveredTool != null) {
            var status = hoveredTool.getValue();
            g.renderComponentTooltip(font, List.of(Component.literal(toolName(hoveredTool.getKey())),
                    Component.literal("Natural mining speed: " + MiningProficiency.speedLabel(selectedEffect().speed(status.speedBasisPoints()))),
                    Component.literal("Extra wear: +" + MiningProficiency.speedLabel(selectedEffect().wear(status.extraWearBasisPoints()))),
                    Component.literal("Full familiarity at Mining Lv. " + status.familiarLevel()),
                    Component.literal("Base familiarity: " + status.nextLabel()),
                    Component.literal("Relative to normal tool speed; no skill lock")), mouseX, mouseY);
        } else if (hovered != null) {
            var e = hovered;
            String details = e.mastered() ? "Mastered" : e.xpIntoLevel() + " / " + e.xpForLevel() + " XP this level";
            g.renderComponentTooltip(font, List.of(Component.literal(displayName(e)),
                    Component.literal("Level " + e.level() + " / " + e.maxLevel()),
                    Component.literal(e.totalXp() + " total XP"),
                    Component.literal(details),
                    Component.literal(e.mastered() ? "Maximum level reached" : e.xpToNext() + " XP to next level")), mouseX, mouseY);
        }
    }

    private void drawMiningCard(GuiGraphics g, Map.Entry<String, MiningProficiency.ToolStatus> entry,
                                int x, int y, boolean hover) {
        var status = entry.getValue();
        g.fill(x, y, x + cardWidth, y + MINING_ROW_HEIGHT - 5, hover ? 0xFF39342B : 0xFF242627);
        int effectiveSpeed = selectedEffect().speed(status.speedBasisPoints());
        int effectiveWear = selectedEffect().wear(status.extraWearBasisPoints());
        String speed = MiningProficiency.speedLabel(effectiveSpeed);
        int speedW = font.width(speed);
        String name = font.plainSubstrByWidth(toolName(entry.getKey()), Math.max(1, cardWidth - speedW - 17));
        int color = effectiveSpeed >= MiningProficiency.FULL_SPEED ? 0xFF91C88C : GOLD;
        g.drawString(font, name, x + 6, y + 5, TEXT, false);
        g.drawString(font, speed, x + cardWidth - 6 - speedW, y + 5, color, false);
        int barW = cardWidth - 12;
        g.fill(x + 6, y + 16, x + 6 + barW, y + 21, 0xFF414244);
        g.fill(x + 6, y + 16, x + 6 + barW * Math.min(effectiveSpeed, MiningProficiency.FULL_SPEED) / MiningProficiency.FULL_SPEED, y + 21, color);
        String full = "Fully familiar at Lv. " + status.familiarLevel();
        g.drawString(font, font.plainSubstrByWidth("Extra wear: +" + MiningProficiency.speedLabel(effectiveWear), barW), x + 6, y + 24,
                effectiveWear == 0 ? 0xFF91C88C : GOLD, false);
        g.drawString(font, font.plainSubstrByWidth(full, barW), x + 6, y + 33, MUTED, false);
        g.drawString(font, font.plainSubstrByWidth("Base: " + status.nextLabel(), barW), x + 6, y + 42, color, false);
    }

    private void drawTechniqueCard(GuiGraphics g, MiningTechniques.Mode mode, MiningTechniques.Status status,
                                   int x, int y, boolean hover) {
        var e = status.progress();
        g.fill(x, y, x + cardWidth, y + MINING_ROW_HEIGHT - 5, hover ? 0xFF39342B : 0xFF242627);
        String level = "Lv. " + e.level();
        int levelW = font.width(level);
        int barW = cardWidth - 12;
        g.drawString(font, mode.label(), x + 6, y + 5, TEXT, false);
        g.drawString(font, level, x + cardWidth - 6 - levelW, y + 5, GOLD, false);
        g.fill(x + 6, y + 16, x + 6 + barW, y + 21, 0xFF414244);
        g.fill(x + 6, y + 16, x + 6 + (int) (barW * e.fraction()), y + 21, GOLD);
        String xp = e.mastered() ? "Mastered" : e.xpToNext() + " XP to next";
        g.drawString(font, font.plainSubstrByWidth(e.totalXp() + " XP | " + xp, barW), x + 6, y + 24, MUTED, false);
        g.drawString(font, font.plainSubstrByWidth("Speed multiplier: " + MiningProficiency.speedLabel(status.effect().speedBasisPoints()), barW), x + 6, y + 33, TEXT, false);
        g.drawString(font, font.plainSubstrByWidth("Wear adjustment: " + status.effect().wearLabel(), barW), x + 6, y + 42, TEXT, false);
    }

    private static String toolName(String id) {
        String key = "item." + id.replace(':', '.').replace('/', '.');
        String translated = Component.translatable(key).getString();
        return translated.equals(key) ? id : translated;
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

    static String displayName(SkillSnapshot.Entry entry) {
        String key = "track." + entry.id().replace(':', '.').replace('/', '.');
        var component = Component.translatable(key);
        String translated = component.getString();
        if (!translated.equals(key)) return translated;
        String path = entry.id().substring(entry.id().indexOf(':') + 1).replace('_', ' ').replace('/', ' ');
        if (path.isEmpty()) return entry.id();
        return path.substring(0, 1).toUpperCase(Locale.ROOT) + path.substring(1);
    }
}
