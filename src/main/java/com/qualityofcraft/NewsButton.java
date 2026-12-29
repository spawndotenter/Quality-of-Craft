package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/** "New version" on the title screen, growing out of the round button. Opens the mod's page. Only there if there is one. */
public class NewsButton extends ClickableWidget {
    private static final String NEWS = "New version";
    private static final float SCALE = 1.25f;
    private static final int HEIGHT = MenuButton.SIZE + 2; // as high as the round button with its ring
    private static final int LEFT = 12, RIGHT = 6; // around the text

    /** For a round button at this spot, which has to be drawn after it. */
    public NewsButton(int buttonX, int buttonY) {
        super(0, buttonY - 1, LEFT + (int) Math.ceil(font().getWidth(Theme.text(NEWS)) * SCALE) + RIGHT, HEIGHT, Text.literal(NEWS));
        setX(buttonX - getWidth());
        update();
    }

    private static TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    /** The answer can come in while the title screen is already open. */
    void update() {
        visible = Updates.available;
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int pink = Theme.color(isHovered() ? 0xFFFF6BDC : 0xFFFF8AE6), shadow = Theme.color(0xA0B0208A);
        // Round on the left, and ending under the middle of the round button on the right
        ctx.enableScissor(getX(), getY(), getX() + HEIGHT / 2, getY() + HEIGHT);
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, MenuButton.CIRCLE, getX(), getY(), 0, 0,
                HEIGHT, HEIGHT, 96, 96, 96, 96, pink);
        ctx.disableScissor();
        ctx.fill(getX() + HEIGHT / 2, getY(), getX() + getWidth() + MenuButton.SIZE / 2, getY() + HEIGHT, pink);

        Text news = Theme.text(NEWS);
        int w = font().getWidth(news);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(getX() + LEFT, getY() + 7);
        ctx.getMatrices().scale(SCALE, SCALE);
        ctx.getMatrices().translate(0.6f, 0.6f);
        ctx.drawText(font(), news, 0, 0, shadow, false);
        ctx.fill(0, 9, w, 10, shadow);
        ctx.getMatrices().translate(-0.6f, -0.6f);
        ctx.drawText(font(), news, 0, 0, 0xFFFFFFFF, false);
        ctx.fill(0, 9, w, 10, 0xFFFFFFFF);
        ctx.getMatrices().popMatrix();
    }

    @Override
    public void onClick(Click click, boolean doubled) {
        Updates.browser.accept(Updates.PAGE);
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
        appendDefaultNarrations(builder);
    }
}
