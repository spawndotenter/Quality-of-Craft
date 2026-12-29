package com.qualityofcraft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.text.Text;

/** The modules that are on, in the top right of the screen. Looks like their rows in the menu. */
final class EnabledList {
    private static final int HEIGHT = 15, GAP = 2, EDGE = 4;

    private record Row(Text name, int width) {}

    private EnabledList() {}

    static void render(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (!Config.showEnabled || client.options.hudHidden || client.getDebugHud().shouldShowDebugHud()) return;
        TextRenderer font = client.textRenderer;
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < MenuScreen.MODULE_COUNT; i++) {
            if (!MenuScreen.isOn(i)) continue;
            Text name = Theme.text(MenuScreen.moduleName(i));
            rows.add(new Row(name, font.getWidth(name) + 15));
        }
        rows.sort(Comparator.comparingInt(row -> -row.width)); // the longest at the top
        int right = ctx.getScaledWindowWidth() - EDGE, y = EDGE + effects(client);
        for (Row row : rows) {
            int x = right - row.width;
            MenuScreen.box(ctx, x, y, row.width, HEIGHT, Shade.ROW.get());
            MenuScreen.box(ctx, x + 3, y + 3, 3, HEIGHT - 6, Shade.ON.get());
            ctx.drawText(font, row.name, x + 10, y + 4, Shade.INK.get(), Config.legacyMenu);
            y += HEIGHT + GAP;
        }
    }

    /** How much room the game's own potion icons take up there: one row for good ones, and one below it for bad ones. */
    private static int effects(MinecraftClient client) {
        int room = 0;
        for (StatusEffectInstance effect : client.player.getStatusEffects()) {
            if (effect.shouldShowIcon()) room = Math.max(room, effect.getEffectType().value().isBeneficial() ? 24 : 50);
        }
        return room;
    }
}
