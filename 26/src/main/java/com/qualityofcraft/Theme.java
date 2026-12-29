package com.qualityofcraft;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Menu font and colors. */
public final class Theme {
    public static final String[] FONTS = {"rounded", "uniform", "default", "code", "terminal", "cursive"};
    public static final String[] FONT_NAMES = {"Rounded", "Uniform", "Default", "Code", "Terminal", "Cursive"};

    public static final int PINK_HUE = 313;
    // Pink, purple, blue, teal, green, gold, red, gray
    public static final int[] PRESETS = {PINK_HUE, 270, 215, 175, 125, 38, 352, -1};

    private static final int ROUND = 12000; // milliseconds for the rainbow to go through all its colors

    /** Recolors one of the original pink/plum colors to the chosen hue. */
    public static int color(int argb) {
        if (!Config.themeRainbow && Config.themeCustom >= 0) return tint(argb, Config.themeCustom);
        return Config.themeRainbow ? rainbow(argb) : shift(argb, Config.themeHue, Config.themeGray);
    }

    /** The same for the list of modules that are on, which can have a color of its own. */
    static int list(int argb) {
        switch (Config.listColor) {
            case "menu": return color(argb);
            case "rainbow": return rainbow(argb);
            case "gray": return shift(argb, PINK_HUE, true);
            default:
                if (Config.listColor.startsWith("#")) return tint(argb, Integer.parseInt(Config.listColor.substring(1), 16));
                return shift(argb, Integer.parseInt(Config.listColor), false);
        }
    }

    private static int rainbow(int argb) {
        return shift(argb, (int) (System.currentTimeMillis() % ROUND * 360 / ROUND), false);
    }

    static final int PINK = 0xFFFF8AE6; // what the whole look is built around
    private static final float[] PINK_HSV = toHsv(PINK);

    /**
     * Recolors one of the original colors to go with one you mixed: the pink becomes exactly that, and the rest follows.
     * Backgrounds and text stay as light or dark as they are, so you can always read the menu.
     */
    static int tint(int argb, int rgb) {
        float[] from = toHsv(argb), to = toHsv(rgb);
        if (from[1] == 0) return argb; // white stays white
        float more = to[1] / PINK_HSV[1], apart = from[0] - PINK_HSV[0];
        boolean vivid = from[1] > 0.4f && from[2] > 0.7f, border = vivid && from[1] < 0.6f; // the rest of them mark what's on or picked
        float strength = Math.min(1, from[1] * (vivid ? more : Math.min(more, 1.3f))), light = from[2];
        // Without much color, what's left to tell things apart is how light they are
        if (!border) light = shine(argb) + (light - shine(argb)) * Math.min(more, 1);
        if (vivid) light *= to[2];
        if (vivid && !border && !Config.legacyMenu) { // has to stand out from the white of what's off
            float most = shine(argb) * 1.2f + 0.3f * strength, now = shine(hsv(to[0], strength, light));
            if (now > most) light *= most / now;
        }
        return argb & 0xFF000000 | hsv((to[0] + apart * 0.35f + 720) % 360, strength, light);
    }

    /** How light a color appears, up to 1. */
    private static float shine(int rgb) {
        return (0.3f * (rgb >> 16 & 255) + 0.59f * (rgb >> 8 & 255) + 0.11f * (rgb & 255)) / 255;
    }

    /** Its hue in degrees, how strong it is and how light, the last two up to 1. */
    static float[] toHsv(int rgb) {
        float[] hsv = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        hsv[0] *= 360;
        return hsv;
    }

    public static int shift(int argb, int hue, boolean gray) {
        float r = ((argb >> 16) & 255) / 255f, g = ((argb >> 8) & 255) / 255f, b = (argb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        if (d == 0 || (!gray && hue == PINK_HUE)) return argb; // white stays white, pink stays exact
        float h;
        if (max == r) h = 60 * ((g - b) / d);
        else if (max == g) h = 60 * ((b - r) / d + 2);
        else h = 60 * ((r - g) / d + 4);
        h = ((h + hue - PINK_HUE) % 360 + 360) % 360;
        // The bright look's colors are all about equally strong, so gray goes by how light they appear
        if (gray && !Config.legacyMenu) max = 0.3f * r + 0.59f * g + 0.11f * b;
        return (argb & 0xFF000000) | hsv(h, gray ? 0 : d / max, max);
    }

    static int hsv(float h, float s, float v) {
        float c = v * s, m = v - c;
        float x = c * (1 - Math.abs((h / 60) % 2 - 1));
        float r = 0, g = 0, b = 0;
        switch ((int) (h / 60) % 6) {
            case 0: r = c; g = x; break;
            case 1: r = x; g = c; break;
            case 2: g = c; b = x; break;
            case 3: g = x; b = c; break;
            case 4: r = x; b = c; break;
            default: r = c; b = x; break;
        }
        return Math.round((r + m) * 255) << 16 | Math.round((g + m) * 255) << 8 | Math.round((b + m) * 255);
    }

    public static MutableComponent text(String s) {
        return apply(Component.literal(s), Config.font);
    }

    public static MutableComponent apply(MutableComponent text, String font) {
        if (font.equals("default")) return text;
        Identifier id = font.equals("uniform")
                ? Identifier.fromNamespaceAndPath("minecraft", "uniform")
                : Identifier.fromNamespaceAndPath("quality_of_craft", font);
        return text.withStyle(Style.EMPTY.withFont(new FontDescription.Resource(id)));
    }
}
