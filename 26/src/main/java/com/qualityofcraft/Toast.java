package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** "(G) [Speed Enabled]" at the top of the screen after you press a module's key. */
public final class Toast {
    private static final long SHOW = 2000, FADE = 400; // milliseconds

    private static Component key, message;
    private static boolean on;
    private static long since;

    public static void show(Component boundKey, String module, boolean enabled) {
        key = Component.literal("(").append(boundKey).append(")");
        message = Component.literal("[" + module + (enabled ? " Enabled]" : " Disabled]"));
        on = enabled;
        since = System.nanoTime();
    }

    public static void render(GuiGraphicsExtractor ctx) {
        Minecraft client = Minecraft.getInstance();
        if (message == null || ScreenAccess.hudHidden(client)) return; // hidden by F1
        long left = SHOW + FADE - (System.nanoTime() - since) / 1000000;
        if (left <= 0) {
            message = null;
            return;
        }
        int alpha = (int) Math.min(255, 255 * left / FADE);
        if (alpha < 8) return;

        Font font = client.font;
        Component a = Theme.apply(key.copy(), Config.font), b = Theme.apply(message.copy(), Config.font);
        int wa = font.width(a), w = wa + 5 + font.width(b);
        int x = (ctx.guiWidth() - w) / 2, y = 10;
        MenuScreen.box(ctx, x - 8, y - 6, w + 16, 20, fade(Theme.color(0xFFFF8AE6), alpha));
        MenuScreen.box(ctx, x - 7, y - 5, w + 14, 18, fade(Theme.color(0xFF261328), alpha));
        ctx.text(font, a, x, y, fade(Theme.color(0xFFC795BF), alpha), true);
        ctx.text(font, b, x + wa + 5, y, fade(on ? Theme.color(0xFFFF8AE6) : 0xFFFFFFFF, alpha), true);
    }

    private static int fade(int color, int alpha) {
        return (color & 0xFFFFFF) | alpha << 24;
    }
}
