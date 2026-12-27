package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** The round icon button on the title screen. */
public class MenuButton extends BaseWidget {
    public static final int SIZE = 24;
    private static final Identifier ICON =
            Identifier.fromNamespaceAndPath("quality_of_craft", "textures/gui/menu_button.png");
    private static final Identifier CIRCLE =
            Identifier.fromNamespaceAndPath("quality_of_craft", "textures/gui/circle.png");

    private final Screen parent;

    public MenuButton(Screen parent, int x, int y) {
        super(x, y, SIZE, SIZE, Component.literal("Quality of Craft"));
        this.parent = parent;
    }

    @Override
    protected void draw(GuiGraphicsExtractor ctx) {
        int ring = isHovered() ? 0xFFFFFFFF : Theme.color(0xFFFF8AE6);
        int b = isHovered() ? 2 : 1; // ring thickness
        Draw.image(ctx, CIRCLE, getX() - b, getY() - b, 0, 0,
                SIZE + 2 * b, SIZE + 2 * b, 96, 96, 96, 96, ring);
        Draw.image(ctx, ICON, getX(), getY(), 0, 0,
                SIZE, SIZE, 96, 96, 96, 96);
    }

    @Override
    public void onClick(MouseButtonEvent click, boolean doubled) {
        ScreenAccess.set(Minecraft.getInstance(), new MenuScreen(parent));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {
        defaultButtonNarrationText(builder);
    }
}
