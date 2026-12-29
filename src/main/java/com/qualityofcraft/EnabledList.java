package com.qualityofcraft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffectUtil;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * The modules that are on, in the top right of the screen, and your status effects on the left to make room for them.
 * They look like the modules' rows in the menu, and the Theme tab can change that.
 */
final class EnabledList {
    private static final int HEIGHT = 15, GAP = 2, EDGE = 4;

    /** A name after a pink bar, or a status effect's name and time left after its icon. */
    private record Row(Text name, Text time, Identifier icon, int width) {}

    private EnabledList() {}

    /** The game only has room for its own status effects while this is false. */
    static boolean isShown() {
        MinecraftClient client = MinecraftClient.getInstance();
        return !Config.hideEnabled && !client.options.hudHidden && !client.debugHudEntryList.isF3Enabled();
    }

    /** Lines of the F3 screen can be set to always show. They're at the top too, so both lists start below them. */
    private static int top() {
        return EDGE + Math.min(MinecraftClient.getInstance().debugHudEntryList.getVisibleEntries().size(), 6) * 10;
    }

    static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!isShown() || client.player == null) return;
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < MenuScreen.MODULE_COUNT; i++) {
            if (MenuScreen.isOn(i)) rows.add(row(MenuScreen.moduleName(i)));
        }
        rows.sort(Comparator.comparingInt(row -> -row.width)); // the longest at the top
        draw(ctx, rows, ctx.getScaledWindowWidth() - EDGE, top(), true);

        if (Config.hideEffects) return;
        rows.clear();
        List<StatusEffectInstance> effects = new ArrayList<>(client.player.getStatusEffects());
        effects.removeIf(effect -> !effect.shouldShowIcon());
        effects.sort(Comparator.comparing((StatusEffectInstance effect) -> !effect.getEffectType().value().isBeneficial())
                .thenComparing(effect -> effect.getEffectType().value().getName().getString()));
        for (StatusEffectInstance effect : effects) rows.add(row(effect, client.world.getTickManager().getTickRate()));
        draw(ctx, rows, EDGE, top(), false);
    }

    /** Two rows to show in the Theme tab. */
    static void preview(DrawContext ctx, int right, int y) {
        draw(ctx, List.of(row(MenuScreen.moduleName(MenuScreen.KILL_AURA)), row(MenuScreen.moduleName(MenuScreen.SPEED))), right, y, true);
    }

    private static String font() {
        return Config.listFont.equals("menu") ? Config.font : Config.listFont;
    }

    private static Row row(String module) {
        Text name = Theme.apply(Text.literal(module), font());
        return new Row(name, null, null, (Config.listBar ? 16 : 10) + MinecraftClient.getInstance().textRenderer.getWidth(name));
    }

    private static Row row(StatusEffectInstance effect, float tickRate) {
        MutableText name = effect.getEffectType().value().getName().copy();
        int level = effect.getAmplifier() + 1;
        if (level > 1 && level <= 10) name.append(" ").append(Text.translatable("enchantment.level." + level));
        else if (level > 1) name.append(" " + level);
        Text shown = Theme.apply(name, font());
        Text time = Theme.apply(StatusEffectUtil.getDurationText(effect, 1, tickRate).copy(), font());
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        return new Row(shown, time, InGameHud.getEffectTexture(effect.getEffectType()),
                20 + font.getWidth(shown) + 6 + 5 + font.getWidth(time));
    }

    /** One below the other from the top, ending at this edge or starting there. */
    private static void draw(DrawContext ctx, List<Row> rows, int edge, int top, boolean rightSide) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        // Without much of a background, the dark text would be hard to see
        boolean bare = Config.listBackground > 50;
        int text = color(bare ? Shade.ON : Shade.INK, 100), soft = color(bare ? Shade.ACCENT : Shade.INK_MUTED, 100);
        int back = color(Shade.ROW, 100 - Config.listBackground);
        boolean shadow = bare || Config.legacyMenu;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(edge, top);
        ctx.getMatrices().scale(Config.listSize / 100f, Config.listSize / 100f);
        int y = 0;
        for (Row row : rows) {
            int x = rightSide ? -row.width : 0;
            if (Config.listBackground < 100) MenuScreen.box(ctx, x, y, row.width, HEIGHT, back);
            if (row.icon != null) {
                ctx.drawGuiTexture(RenderPipelines.GUI_TEXTURED, row.icon, x + 4, y + 1, 13, 13, MenuScreen.faded(color(0xFFFFFFFF, 100)));
                ctx.drawText(font, row.name, x + 20, y + 4, MenuScreen.faded(text), shadow);
                ctx.drawText(font, row.time, x + row.width - 5 - font.getWidth(row.time), y + 4, MenuScreen.faded(soft), shadow);
            } else {
                if (Config.listBar) MenuScreen.box(ctx, x + 3, y + 3, 4, HEIGHT - 6, color(Shade.ON, 100));
                ctx.drawText(font, row.name, x + (Config.listBar ? 11 : 5), y + 4, MenuScreen.faded(text), shadow);
            }
            y += HEIGHT + GAP;
        }
        ctx.getMatrices().popMatrix();
    }

    private static int color(Shade shade, int visible) {
        return color(Theme.list(shade.plain()), visible);
    }

    private static int color(int argb, int visible) {
        return argb & 0xFFFFFF | 255 * visible * (100 - Config.listTransparency) / 10000 << 24;
    }
}
