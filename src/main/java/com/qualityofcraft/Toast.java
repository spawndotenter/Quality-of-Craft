package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** "(G) [Speed Enabled]" at the top of the screen after you press a module's key. */
public final class Toast {
    private static final long SHOW = 2000, FADE = 400; // milliseconds

    private static Text key, message;
    private static boolean on;
    private static long since;

    public static void show(Text boundKey, String module, boolean enabled) {
        key = Text.literal("(").append(boundKey).append(")");
        message = Text.literal("[" + module + (enabled ? " Enabled]" : " Disabled]"));
        on = enabled;
        since = System.nanoTime();
    }

    public static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (message == null || client.options.hudHidden) return; // hidden by F1
        long left = SHOW + FADE - (System.nanoTime() - since) / 1000000;
        if (left <= 0) {
            message = null;
            return;
        }
        int alpha = (int) Math.min(255, 255 * left / FADE);
        if (alpha < 8) return;

        TextRenderer font = client.textRenderer;
        Text a = Theme.apply(key.copy(), Config.font), b = Theme.apply(message.copy(), Config.font);
        int wa = font.getWidth(a), w = wa + 5 + font.getWidth(b);
        int x = (ctx.getScaledWindowWidth() - w) / 2, y = 10;
        MenuScreen.box(ctx, x - 8, y - 6, w + 16, 20, fade(Theme.color(0xFFFF8AE6), alpha));
        MenuScreen.box(ctx, x - 7, y - 5, w + 14, 18, fade(Theme.color(0xFF261328), alpha));
        ctx.drawText(font, a, x, y, fade(Theme.color(0xFFC795BF), alpha), true);
        ctx.drawText(font, b, x + wa + 5, y, fade(on ? Theme.color(0xFFFF8AE6) : 0xFFFFFFFF, alpha), true);
    }

    private static int fade(int color, int alpha) {
        return (color & 0xFFFFFF) | alpha << 24;
    }
}
