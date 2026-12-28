package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

/** "New version available (QoC)" on the title screen, which opens the mod's page. Only there if there is one. */
public class NewsButton extends ClickableWidget {
    private static final String NEWS = "New version available (QoC)";
    private static final float SCALE = 1.25f;
    private static final int PAD = 7, HEIGHT = 22;

    /** Ends at right. */
    public NewsButton(int right, int y) {
        super(0, y, 2 * PAD + (int) Math.ceil(font().getWidth(Theme.text(NEWS)) * SCALE), HEIGHT, Text.literal(NEWS));
        setX(right - getWidth());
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
        int blue = Config.legacyMenu ? 0xFF55AAFF : 0xFF1F6FE5;
        MenuScreen.box(ctx, getX(), getY(), getWidth(), HEIGHT, isHovered() ? 0xFFFFFFFF : Shade.ACCENT.get());
        MenuScreen.box(ctx, getX() + 1, getY() + 1, getWidth() - 2, HEIGHT - 2, Shade.CONTENT.get() | 0xFF000000);
        Text news = Theme.text(NEWS);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(getX() + PAD, getY() + 6);
        ctx.getMatrices().scale(SCALE, SCALE);
        ctx.drawText(font(), news, 0, 0, blue, false);
        if (isHovered()) ctx.fill(0, 9, font().getWidth(news), 10, blue);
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
