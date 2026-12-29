package com.qualityofcraft;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The page behind every dropper button: a square and a bar to pick any color from, and its numbers to type or slide. */
final class ColorMixer {
    private static final int X = 125, Y = 43, SIZE = 160;           // the square
    private static final int BAR_Y = 211, BAR_H = 10;               // every hue, below it
    private static final int ROWS_X = 298, ROW_H = 28;              // the numbers, right of it
    private static final int FIELD_X = 310, FIELD_W = 32, SLIDER_X = 354, SLIDER_W = 61;
    private static final int NOTHING = -1, SQUARE = 10, BAR = 11;   // or the row of a slider
    private static final String[] LABELS = {"R", "G", "B", "A"};

    private final MenuScreen menu;
    private final String title;
    private final IntConsumer onColor, onAlpha;
    private final int rows; // without A for what can't be see-through

    private int rgb, alpha;
    private float hue, strength, light; // of rgb, kept apart so gray and black don't forget the rest
    private int dragging = NOTHING, typing = NOTHING;
    private String typed = "";

    ColorMixer(MenuScreen menu, String title, int rgb, IntConsumer onColor, IntSupplier alpha, IntConsumer onAlpha) {
        this.menu = menu;
        this.title = title;
        this.onColor = onColor;
        this.onAlpha = onAlpha;
        this.alpha = alpha == null ? 255 : alpha.getAsInt();
        rows = alpha == null ? 3 : 4;
        measure(rgb & 0xFFFFFF);
    }

    private void measure(int color) {
        rgb = color;
        float[] hsv = Theme.toHsv(color);
        if (hsv[1] > 0) hue = hsv[0];
        if (hsv[2] > 0) strength = hsv[1];
        light = hsv[2];
    }

    void draw(GuiGraphicsExtractor ctx, int mx, int my) {
        menu.button(ctx, "<", 124, 16, 18, mx, my);
        menu.textFit(ctx, title, 150, 20, 1.25f, 220, MenuScreen.ink());
        MenuScreen.box(ctx, 384, 15, 34, 20, MenuScreen.chosen());
        MenuScreen.box(ctx, 385, 16, 32, 18, 0xFFFFFFFF);
        if (alpha < 255) { // squares to see through to
            for (int i = 0; i < 8; i++) MenuScreen.fill(ctx, 385 + i * 4, i % 2 == 0 ? 17 : 25, 389 + i * 4, i % 2 == 0 ? 25 : 33, 0xFFB5B5B5);
        }
        MenuScreen.box(ctx, 385, 16, 32, 18, alpha << 24 | rgb);

        MenuScreen.box(ctx, X - 1, Y - 1, SIZE + 2, SIZE + 2, MenuScreen.pink());
        for (int i = 0; i < SIZE; i++) {
            int corner = i < 2 || i >= SIZE - 2 ? 2 : 0;
            ctx.fillGradient(X + i, Y + corner, X + i + 1, Y + SIZE - corner,
                    MenuScreen.faded(0xFF000000 | Theme.hsv(hue, i / (SIZE - 1f), 1)), MenuScreen.faded(0xFF000000));
        }
        int x = X + Math.round(strength * (SIZE - 1)), y = Y + Math.round((1 - light) * (SIZE - 1));
        MenuScreen.box(ctx, x - 5, y - 5, 11, 11, MenuScreen.chosen());
        MenuScreen.box(ctx, x - 4, y - 4, 9, 9, 0xFFFFFFFF);
        MenuScreen.box(ctx, x - 2, y - 2, 5, 5, 0xFF000000 | rgb);

        for (int i = 0; i < SIZE; i++) {
            int corner = i < 2 || i >= SIZE - 2 ? 2 : 0;
            MenuScreen.fill(ctx, X + i, BAR_Y + corner, X + i + 1, BAR_Y + BAR_H - corner, 0xFF000000 | Theme.hsv(i * 360f / SIZE, 1, 1));
        }
        MenuScreen.box(ctx, X + Math.round(hue / 360 * (SIZE - 1)) - 2, BAR_Y - 2, 5, BAR_H + 4, MenuScreen.chosen());

        for (int i = 0; i < rows; i++) {
            int row = Y + i * ROW_H, value = channel(i);
            boolean editing = typing == i;
            menu.text(ctx, LABELS[i], ROWS_X, row + 5, 1f, MenuScreen.ink());
            MenuScreen.box(ctx, FIELD_X, row, FIELD_W, 18, editing ? MenuScreen.chosen() : MenuScreen.pink());
            MenuScreen.box(ctx, FIELD_X + 1, row + 1, FIELD_W - 2, 16, Shade.FIELD.get());
            menu.centered(ctx, editing ? typed + "_" : Integer.toString(value), FIELD_X + FIELD_W / 2, row + 5, FIELD_W - 4, MenuScreen.ink());
            int filled = value * SLIDER_W / 255;
            MenuScreen.box(ctx, SLIDER_X, row + 7, SLIDER_W, 4, Shade.GROOVE.get());
            MenuScreen.box(ctx, SLIDER_X, row + 7, filled, 4, Shade.ON.get());
            MenuScreen.box(ctx, SLIDER_X + filled - 3, row + 3, 6, 12, MenuScreen.chosen());
        }
    }

    private int channel(int i) {
        return i == 3 ? alpha : rgb >> 16 - 8 * i & 255;
    }

    private void set(int i, int value) {
        value = Config.clamp(value, 0, 255);
        if (i == 3) {
            alpha = value;
            onAlpha.accept(value);
            return;
        }
        int shift = 16 - 8 * i;
        measure(rgb & ~(255 << shift) | value << shift);
        onColor.accept(rgb);
    }

    /** False if it should close. */
    boolean click(int mx, int my) {
        finishTyping();
        if (MenuScreen.inside(mx, my, 124, 16, 18, 18)) return false;
        if (MenuScreen.inside(mx, my, X, Y, SIZE, SIZE)) dragging = SQUARE;
        if (MenuScreen.inside(mx, my, X, BAR_Y - 3, SIZE, BAR_H + 6)) dragging = BAR;
        for (int i = 0; i < rows; i++) {
            int row = Y + i * ROW_H;
            if (MenuScreen.inside(mx, my, SLIDER_X - 4, row, SLIDER_W + 8, 18)) dragging = i;
            if (MenuScreen.inside(mx, my, FIELD_X, row, FIELD_W, 18)) {
                typing = i;
                typed = "";
            }
        }
        drag(mx, my);
        return true;
    }

    /** Whether something is being dragged. */
    boolean drag(int mx, int my) {
        if (dragging == NOTHING) return false;
        if (dragging < SQUARE) {
            set(dragging, Math.round((mx - SLIDER_X) * 255f / SLIDER_W));
            return true;
        }
        if (dragging == SQUARE) {
            strength = Math.clamp((mx - X) / (SIZE - 1f), 0f, 1f);
            light = 1 - Math.clamp((my - Y) / (SIZE - 1f), 0f, 1f);
        } else {
            hue = Math.clamp((mx - X) * 360f / (SIZE - 1), 0f, 359f);
        }
        rgb = Theme.hsv(hue, strength, light);
        onColor.accept(rgb);
        return true;
    }

    boolean release() {
        boolean dragged = dragging != NOTHING;
        dragging = NOTHING;
        if (dragged) Config.save();
        return dragged;
    }

    boolean isTyping() {
        return typing != NOTHING;
    }

    void type(String c) {
        if (typed.length() < 3 && c.length() == 1 && c.charAt(0) >= '0' && c.charAt(0) <= '9') typed += c;
    }

    void backspace() {
        if (!typed.isEmpty()) typed = typed.substring(0, typed.length() - 1);
    }

    void cancelTyping() {
        typing = NOTHING;
    }

    /** Uses the number being typed, if there is one. */
    void finishTyping() {
        int row = typing;
        typing = NOTHING;
        if (row == NOTHING || typed.isEmpty()) return;
        set(row, Integer.parseInt(typed));
        Config.save();
    }
}
