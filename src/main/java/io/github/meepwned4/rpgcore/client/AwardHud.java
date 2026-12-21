package io.github.meepwned4.rpgcore.client;

import io.github.meepwned4.rpgcore.core.AwardFeed;
import io.github.meepwned4.rpgcore.core.AwardNotice;
import io.github.meepwned4.rpgcore.core.Track;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Single top-right XP card; no screens, chat messages or gameplay input needed. */
@EventBusSubscriber(modid = "rpg_core", value = Dist.CLIENT)
public final class AwardHud {
    private static final AwardFeed FEED = new AwardFeed();
    private static final int GOLD = 0xFFEBC47D, TEAL = 0xFF93CCBC, TEXT = 0xFFF3EBDD, MUTED = 0xFFBAB8AE;
    private static final int ROW_HEIGHT = 32, MAX_VISIBLE_ROWS = 3;

    private AwardHud() {}

    static void receive(AwardNotice notice) {
        if (Minecraft.getInstance().player != null) FEED.accept(notice, Util.getMillis());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) { FEED.clear(); }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) { FEED.clear(); }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen != null) return;
        long now = Util.getMillis();
        GuiGraphics g = event.getGuiGraphics();
        int width = Math.min(174, Math.max(108, g.guiWidth() / 2));
        int top = 8;
        var active = FEED.active(now);
        if (active.isEmpty()) return;
        var card = active.getFirst();
        float opacity = Math.min(1f, (card.expiresAt() - now) / 350f);
        if (opacity < 0.06f) return;
        int rows = Math.min(MAX_VISIBLE_ROWS, card.rows().size());
        // A merged card can be taller than the former individual cards.
        // At very large GUI scales, show as many rows as fit rather than
        // hiding the whole card; the remaining tracks stay in the feed.
        int available = g.guiHeight() - 36 - top;
        while (rows > 0 && 8 + rows * ROW_HEIGHT
                + (card.rows().size() > rows ? 12 : 0) > available) rows--;
        if (rows == 0) return;
        int extra = card.rows().size() > rows ? 12 : 0;
        int height = 8 + rows * ROW_HEIGHT + extra;
        int slide = (int) Math.max(0, 10 * (1.0 - (now - card.shownAt()) / 140.0));
        int x = g.guiWidth() - 8 - width + slide;

        g.fill(x + 2, top + 2, x + width + 2, top + height + 2, fade(0x80000000, opacity));
        g.fill(x, top, x + width, top + height, fade(0xE8202123, opacity));
        g.fill(x, top, x + 2, top + height, fade(GOLD, opacity));

        for (int index = 0; index < rows; index++) {
            if (index > 0) {
                int lineY = top + 4 + index * ROW_HEIGHT;
                g.fill(x + 8, lineY, x + width - 7, lineY + 1, fade(0xFF383A3B, opacity));
            }
            drawRow(g, mc.font, card.rows().get(index), x + 8, top + 5 + index * ROW_HEIGHT,
                    width - 15, opacity, now);
        }
        if (extra > 0) {
            g.drawString(mc.font, "+" + (card.rows().size() - rows) + " more tracks", x + 8,
                    top + height - 11, fade(MUTED, opacity), false);
        }
    }

    private static void drawRow(GuiGraphics g, Font font, AwardFeed.Row row, int x, int y,
                                int width, float opacity, long now) {
        var progress = row.progress();
        int accent = progress.kind() == Track.Kind.ATTRIBUTE ? TEAL : GOLD;
        String gain = "+" + row.xp() + " XP";
        String name = SkillsScreen.displayName(progress);
        rightLeft(g, font, name, gain, x, y, width, TEXT, accent, opacity);

        int barY = y + 12;
        g.fill(x, barY, x + width, barY + 4, fade(0xFF414447, opacity));
        int filled = (int) Math.round(width * progress.fraction());
        if (filled > 0) g.fill(x, barY, x + filled, barY + 4, fade(accent, opacity));

        boolean leveled = row.levelUpVisible(now);
        String level = (leveled ? "Level up! " : "Lv. ") + progress.level();
        String remaining = progress.mastered() ? "Mastered" : progress.xpToNext() + " XP to next";
        rightLeft(g, font, level, remaining, x, y + 19, width, leveled ? accent : MUTED, MUTED, opacity);
    }

    private static void rightLeft(GuiGraphics g, Font font, String left, String right, int x, int y,
                                  int width, int leftColor, int rightColor, float opacity) {
        String clippedRight = font.plainSubstrByWidth(right, Math.max(1, width - 20));
        int rightWidth = font.width(clippedRight);
        String clippedLeft = font.plainSubstrByWidth(left, Math.max(1, width - rightWidth - 4));
        g.drawString(font, clippedLeft, x, y, fade(leftColor, opacity), false);
        g.drawString(font, clippedRight, x + width - rightWidth, y, fade(rightColor, opacity), false);
    }

    private static int fade(int argb, float opacity) {
        return (Math.max(4, Math.round((argb >>> 24) * opacity)) << 24) | (argb & 0xFFFFFF);
    }
}
