package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** The round icon button on the title screen. */
public class MenuButton extends ClickableWidget {
    public static final int SIZE = 24;
    private static final Identifier ICON =
            Identifier.of("quality_of_craft", "textures/gui/menu_button.png");
    private static final Identifier CIRCLE =
            Identifier.of("quality_of_craft", "textures/gui/circle.png");

    private final Screen parent;

    public MenuButton(Screen parent, int x, int y) {
        super(x, y, SIZE, SIZE, Text.literal("Quality of Craft"));
        this.parent = parent;
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int ring = isHovered() ? 0xFFFFFFFF : Theme.color(0xFFFF8AE6);
        int b = isHovered() ? 2 : 1; // ring thickness
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, CIRCLE, getX() - b, getY() - b, 0, 0,
                SIZE + 2 * b, SIZE + 2 * b, 96, 96, 96, 96, ring);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ICON, getX(), getY(), 0, 0,
                SIZE, SIZE, 96, 96, 96, 96);
    }

    @Override
    public void onClick(Click click, boolean doubled) {
        MinecraftClient.getInstance().setScreen(new MenuScreen(parent));
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
