package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** "(G) [Speed Enabled]" at the top of the screen after you press a module's key. */
public final class Toast {
    private static final long SHOW = 2000, FADE = 400; // milliseconds
    private static final int ROW = 24; // from one to the next

    private static Component key, message;
    private static boolean on;
    private static long since;

    public static void show(Component boundKey, String module, boolean enabled) {
        key = Component.literal("(").append(boundKey).append(")");
        message = Component.literal("[" + module + (enabled ? " Enabled]" : " Disabled]"));
        on = enabled;
        since = System.nanoTime();
    }

    /** Something you should know that isn't a module turning on or off. */
    static void say(String text) {
        key = null;
        message = Component.literal(text);
        on = false;
        since = System.nanoTime();
    }

    static void clear() {
        message = null;
    }

    /** These can come up while the menu is open, so it shows them too. */
    static boolean isSaying() {
        return message != null && key == null;
    }

    public static void render(GuiGraphicsExtractor ctx) {
        Minecraft client = Minecraft.getInstance();
        if (ScreenAccess.hudHidden(client)) return; // hidden by F1
        int y = 10;
        if (Spectate.active) {
            Component keys = Component.literal("(").append(QualityOfCraft.spectatePreviousKey.getTranslatedKeyMessage()).append(" / ")
                    .append(QualityOfCraft.spectateNextKey.getTranslatedKeyMessage()).append(")");
            bar(ctx, keys, Component.literal("[Spectating " + Spectate.label() + "]"), true, 255, y);
            y += ROW;
        }
        if (message == null) return;
        long left = left();
        if (left <= 0) {
            message = null;
            return;
        }
        int alpha = (int) Math.min(255, 255 * left / FADE);
        if (alpha >= 8) bar(ctx, key, message, on, alpha, y);
    }

    private static long left() {
        return SHOW + FADE - (System.nanoTime() - since) / 1000000;
    }

    /** How far down the list of players has to go to stay clear. Slides back as the message fades. */
    public static float room() {
        if (ScreenAccess.hudHidden(Minecraft.getInstance())) return 0;
        float rows = Spectate.active ? 1 : 0;
        if (message != null) rows += Math.max(0, Math.min(1, left() / (float) FADE));
        return Math.max(0, rows * ROW - 5); // the list starts a little down already
    }

    private static void bar(GuiGraphicsExtractor ctx, Component key, Component message, boolean on, int alpha, int y) {
        Font font = Minecraft.getInstance().font;
        Component a = key == null ? Component.empty() : Theme.apply(key.copy(), Config.font);
        Component b = Theme.apply(message.copy(), Config.font);
        int wa = key == null ? 0 : font.width(a) + 5, w = wa + font.width(b);
        int x = (ctx.guiWidth() - w) / 2;
        MenuScreen.box(ctx, x - 8, y - 6, w + 16, 20, fade(Shade.ACCENT.get(), alpha));
        MenuScreen.box(ctx, x - 7, y - 5, w + 14, 18, fade(Shade.CONTENT.get(), alpha));
        ctx.text(font, a, x, y, fade(Shade.INK_MUTED.get(), alpha), Config.legacyMenu);
        ctx.text(font, b, x + wa, y, fade(on ? Shade.ON.get() : Shade.INK.get(), alpha), Config.legacyMenu);
    }

    private static int fade(int color, int alpha) {
        return (color & 0xFFFFFF) | alpha << 24;
    }
}
