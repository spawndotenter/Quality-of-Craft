package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** "New version available (QoC)" on the title screen, which opens the mod's page. Only there if there is one. */
public class NewsButton extends BaseWidget {
    private static final String NEWS = "New version available (QoC)";
    private static final float SCALE = 1.25f;
    private static final int PAD = 7, HEIGHT = 22;

    /** Ends at right. */
    public NewsButton(int right, int y) {
        super(0, y, 2 * PAD + (int) Math.ceil(font().width(Theme.text(NEWS)) * SCALE), HEIGHT, Component.literal(NEWS));
        setX(right - getWidth());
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
        int blue = Config.legacyMenu ? 0xFF55AAFF : 0xFF1F6FE5;
        MenuScreen.box(ctx, getX(), getY(), getWidth(), HEIGHT, isHovered() ? 0xFFFFFFFF : Shade.ACCENT.get());
        MenuScreen.box(ctx, getX() + 1, getY() + 1, getWidth() - 2, HEIGHT - 2, Shade.CONTENT.get() | 0xFF000000);
        Component news = Theme.text(NEWS);
        ctx.pose().pushMatrix();
        ctx.pose().translate(getX() + PAD, getY() + 6);
        ctx.pose().scale(SCALE, SCALE);
        ctx.text(font(), news, 0, 0, blue, false);
        if (isHovered()) ctx.fill(0, 9, font().width(news), 10, blue);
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
