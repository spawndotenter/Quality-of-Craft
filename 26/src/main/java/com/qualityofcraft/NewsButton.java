package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** "New version" on the title screen, growing out of the round button. Opens the mod's page. Only there if there is one. */
public class NewsButton extends BaseWidget {
    private static final String NEWS = "New version";
    private static final float SCALE = 1.25f;
    private static final int HEIGHT = MenuButton.SIZE + 2; // as high as the round button with its ring
    private static final int LEFT = 12, RIGHT = 6; // around the text

    /** For a round button at this spot, which has to be drawn after it. */
    public NewsButton(int buttonX, int buttonY) {
        super(0, buttonY - 1, LEFT + (int) Math.ceil(font().width(Theme.text(NEWS)) * SCALE) + RIGHT, HEIGHT, Component.literal(NEWS));
        setX(buttonX - getWidth());
        update();
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    /** The answer can come in while the title screen is already open. */
    void update() {
        visible = Updates.available;
    }

    @Override
    protected void draw(GuiGraphicsExtractor ctx) {
        int pink = Theme.color(isHovered() ? 0xFFFF6BDC : 0xFFFF8AE6), shadow = Theme.color(0xA0B0208A);
        // Round on the left, and ending under the middle of the round button on the right
        ctx.enableScissor(getX(), getY(), getX() + HEIGHT / 2, getY() + HEIGHT);
        Draw.image(ctx, MenuButton.CIRCLE, getX(), getY(), 0, 0,
                HEIGHT, HEIGHT, 96, 96, 96, 96, pink);
        ctx.disableScissor();
        ctx.fill(getX() + HEIGHT / 2, getY(), getX() + getWidth() + MenuButton.SIZE / 2, getY() + HEIGHT, pink);

        Component news = Theme.text(NEWS);
        int w = font().width(news);
        ctx.pose().pushMatrix();
        ctx.pose().translate(getX() + LEFT, getY() + 7);
        ctx.pose().scale(SCALE, SCALE);
        ctx.pose().translate(0.6f, 0.6f);
        ctx.text(font(), news, 0, 0, shadow, false);
        ctx.fill(0, 9, w, 10, shadow);
        ctx.pose().translate(-0.6f, -0.6f);
        ctx.text(font(), news, 0, 0, 0xFFFFFFFF, false);
        ctx.fill(0, 9, w, 10, 0xFFFFFFFF);
        ctx.pose().popMatrix();
    }

    @Override
    public void onClick(MouseButtonEvent click, boolean doubled) {
        Updates.browser.accept(Updates.PAGE);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput builder) {
        defaultButtonNarrationText(builder);
    }
}
