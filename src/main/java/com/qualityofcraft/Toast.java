package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

/** "(G) [Speed Enabled]" at the top of the screen after you press a module's key. */
public final class Toast {
    private static final long SHOW = 2000, FADE = 400; // milliseconds
    private static final int ROW = 24; // from one to the next

    private static Text key, message;
    private static boolean on;
    private static long since;

    public static void show(Text boundKey, String module, boolean enabled) {
        key = Text.literal("(").append(boundKey).append(")");
        message = Text.literal("[" + module + (enabled ? " Enabled]" : " Disabled]"));
        on = enabled;
        since = System.nanoTime();
    }

    /** Something you should know that isn't a module turning on or off. */
    static void say(String text) {
        key = null;
        message = Text.literal(text);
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

    public static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden) return; // hidden by F1
        int y = 10;
        if (Spectate.active) {
            Text keys = Text.literal("(").append(QualityOfCraft.spectatePreviousKey.getBoundKeyLocalizedText()).append(" / ")
                    .append(QualityOfCraft.spectateNextKey.getBoundKeyLocalizedText()).append(")");
            bar(ctx, keys, Text.literal("[Spectating " + Spectate.label() + "]"), true, 255, y);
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
        if (MinecraftClient.getInstance().options.hudHidden) return 0;
        float rows = Spectate.active ? 1 : 0;
        if (message != null) rows += Math.max(0, Math.min(1, left() / (float) FADE));
        return Math.max(0, rows * ROW - 5); // the list starts a little down already
    }

    private static void bar(DrawContext ctx, Text key, Text message, boolean on, int alpha, int y) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        Text a = key == null ? Text.empty() : Theme.apply(key.copy(), Config.font);
        Text b = Theme.apply(message.copy(), Config.font);
        int wa = key == null ? 0 : font.getWidth(a) + 5, w = wa + font.getWidth(b);
        int x = (ctx.getScaledWindowWidth() - w) / 2;
        MenuScreen.box(ctx, x - 8, y - 6, w + 16, 20, fade(Shade.ACCENT.get(), alpha));
        MenuScreen.box(ctx, x - 7, y - 5, w + 14, 18, fade(Shade.CONTENT.get(), alpha));
        ctx.drawText(font, a, x, y, fade(Shade.INK_MUTED.get(), alpha), Config.legacyMenu);
        ctx.drawText(font, b, x + wa, y, fade(on ? Shade.ON.get() : Shade.INK.get(), alpha), Config.legacyMenu);
    }

    private static int fade(int color, int alpha) {
        return (color & 0xFFFFFF) | alpha << 24;
    }
}
