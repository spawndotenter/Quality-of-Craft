package com.qualityofcraft;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class MenuScreen extends BaseScreen {
    private static final int W = 440, H = 250;
    private static final int CELL_W = 144, CELL_H = 28; // one module in the two-column grid
    private static final int LIST_Y = 10, BAR_Y = 12, BAR_H = H - 24;
    private static final int HUE_X = 124, HUE_Y = 196, HUE_W = 294;
    private static final int WHITE = 0xFFFFFFFF;
    private static final String[] TABS = {"MODULES", "THEME", "PROFILES"};
    // 7x7 pixel icons
    private static final String[][] ICONS = {
        {"..###..", ".#.#.#.", "#######", "#..#..#", "#######", ".#.#.#.", "..###.."},
        {"...#...", "...#...", "..###..", "#######", "..###..", "...#...", "...#..."},
        {".....##", "....##.", "...###.", "..###..", ".###...", "###....", "##....."},
    };

    private static final String[] GEAR = {
        "...###...", ".#.###.#.", ".#######.", "###...###", "###...###", "###...###", ".#######.", ".#.###.#.", "...###..."};

    private static final String[] MODULES = {"FREECAM", "SPEED", "AUTO STEP", "FLY", "JESUS", "NO FALL DAMAGE",
        "AUTO SWING", "CRITICAL",
        "AIR JUMP", "SPEED MINE", "PACKET MINE"};
    private static final int FREECAM = 0, SPEED = 1, AUTO_STEP = 2, FLY = 3, JESUS = 4, NO_FALL = 5,
            AUTO_SWING = 6, CRITICAL = 7,
            AIR_JUMP = 8, SPEED_MINE = 9, PACKET_MINE = 10;

    // Read from fabric.mod.json, so it always matches the jar
    private static final String VERSION = FabricLoader.getInstance().getModContainer("quality_of_craft")
            .map(mod -> "v" + mod.getMetadata().getVersion().getFriendlyString()).orElse("");

    private static int tab = 0;
    private final Screen parent; // where closing goes back to, null in game
    private boolean draggingHue, draggingScroll;
    private static float scroll; // how far down the module list is
    private boolean settingsOpen;
    private int module; // whose settings are open, an index into MODULES
    private boolean listening; // waiting for a new keybind
    private float scale = 1, left, top;

    public MenuScreen(Screen parent) {
        super(Component.literal("Quality of Craft"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        ScreenAccess.set(Minecraft.getInstance(), parent);
    }

    // The theme's colors, starting from the original pink
    private static int pink() { return Theme.color(0xFFFF8AE6); }
    private static int pale() { return Theme.color(0xFFFFE6F9); }
    private static int muted() { return Theme.color(0xFFC795BF); }

    private static int tabY(int i) {
        return i == 2 ? H - 36 : 10 + i * 27; // Profiles sits at the bottom
    }

    private float fit() {
        return Math.min((width - 44f) / W, (height - 32f) / H);
    }

    private void layout() {
        scale = Math.min(Config.menuSize / 100f, fit());
        left = (width - W * scale) / 2f;
        top = (height - H * scale) / 2f;
    }

    @Override
    protected void draw(GuiGraphicsExtractor ctx, int mouseX, int mouseY) {
        layout();
        int mx = (int) ((mouseX - left) / scale);
        int my = (int) ((mouseY - top) / scale);

        ctx.pose().pushMatrix();
        ctx.pose().translate(left, top);
        ctx.pose().scale(scale, scale);

        box(ctx, -3, -3, W + 6, H + 6, WHITE);
        box(ctx, -1, -1, W + 2, H + 2, pink());
        box(ctx, 2, 2, W - 4, H - 4, Theme.color(0xFF3A1F3C));

        for (int i = 0; i < TABS.length; i++) {
            int y = tabY(i);
            boolean selected = i == tab;
            boolean hover = inside(mx, my, 8, y, 100, 23);
            if (selected) box(ctx, 8, y, 100, 23, WHITE);
            box(ctx, 9, y + 1, 98, 21, Theme.color(selected ? 0xFF261328 : hover ? 0xFF4D2A50 : 0xFF2F1931));
            int color = selected ? WHITE : muted();
            icon(ctx, ICONS[i], 16, y + 8, color);
            textFit(ctx, TABS[i], 30, y + 8, 1f, 74, color);
        }

        box(ctx, 116, 8, W - 124, H - 16, Theme.color(0xFF261328));
        if (tab == 0 && !settingsOpen) { // scroll bar: dark track, pink handle
            box(ctx, W - 14, BAR_Y, 3, BAR_H, Theme.color(0xFF4D2A50));
            box(ctx, W - 14, BAR_Y + Math.round(scroll / maxScroll() * (BAR_H - handle())), 3, handle(), pink());
        } else {
            box(ctx, W - 14, BAR_Y, 3, BAR_H, pink());
        }

        if (tab == 1) {
            themeTab(ctx, mx, my);
        } else if (tab == 2) {
            centered(ctx, "Nothing here yet", 271, H / 2 - 4, 250, muted());
        } else if (settingsOpen) {
            settings(ctx, mx, my);
        } else {
            // Clip the list to its panel. Done without the scaling, in plain screen coordinates.
            ctx.pose().popMatrix();
            ctx.enableScissor((int) Math.ceil(left + 116 * scale), (int) Math.ceil(top + LIST_Y * scale),
                    (int) (left + (W - 16) * scale), (int) (top + listBottom() * scale));
            ctx.pose().pushMatrix();
            ctx.pose().translate(left, top);
            ctx.pose().scale(scale, scale);
            int hoverY = inList(my) ? my : -1000;
            for (int i = 0; i < MODULES.length; i++) {
                if (cellY(i) + CELL_H > LIST_Y && cellY(i) < listBottom()) {
                    moduleRow(ctx, i, MODULES[i], isOn(i), mx, hoverY);
                }
            }
            ctx.disableScissor();
            if (Minecraft.getInstance().player == null) {
                centered(ctx, "These start when you join a world", 271, H - 24, 290, muted());
            }
        }
        ctx.pose().popMatrix();

        text(ctx, VERSION, 5, height - 11, 1f, WHITE); // bottom left of the screen

        // Back arrow, top left of the screen
        for (int i = 0; i < 12; i++) {
            ctx.fill(6 + i, 17 - i - 1, 7 + i, 17 + i + 2, WHITE);
        }
        for (int i = 2; i < 11; i++) {
            ctx.fill(6 + i, 17 - i + 1, 7 + i, 17 + i, pink());
        }
    }

    // Two modules per row
    private static int cellX(int i) {
        return 124 + (i % 2) * (CELL_W + 6);
    }

    private static int cellY(int i) {
        return 18 + (i / 2) * (CELL_H + 8) - Math.round(scroll);
    }

    /** The list ends higher up on the title screen, to leave room for the note. */
    private static int listBottom() {
        return Minecraft.getInstance().player == null ? H - 30 : H - 10;
    }

    private static boolean inList(int my) {
        return my >= LIST_Y && my < listBottom();
    }

    /** You can scroll until the last row is at the top. */
    private static int maxScroll() {
        return (MODULES.length - 1) / 2 * (CELL_H + 8);
    }

    private static int handle() {
        int view = listBottom() - LIST_Y;
        return BAR_H * view / (view + maxScroll());
    }

    private static void scrollTo(double value) {
        scroll = (float) Math.max(0, Math.min(maxScroll(), value));
    }

    /** Centers the scroll bar's handle on the mouse. */
    private static void dragScroll(double my) {
        scrollTo((my - BAR_Y - handle() / 2.0) / (BAR_H - handle()) * maxScroll());
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (tab == 0 && !settingsOpen) {
            scrollTo(scroll - vertical * 18);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    /** The bar is white when off and pink when on. */
    private void moduleRow(GuiGraphicsExtractor ctx, int i, String name, boolean on, int mx, int my) {
        int x = cellX(i), y = cellY(i);
        box(ctx, x, y, CELL_W, CELL_H,
                Theme.color(inside(mx, my, x, y, CELL_W, CELL_H) ? 0xFF3A1F3C : 0xFF2F1931));
        box(ctx, x + 5, y + 4, 4, 20, on ? pink() : WHITE);
        textFit(ctx, name, x + 15, y + 9, 1.5f, CELL_W - 43, WHITE);
        int gx = x + CELL_W - 23, gy = y + 6;
        box(ctx, gx, gy, 17, 17, inside(mx, my, gx, gy, 17, 17) ? pink() : Theme.color(0xFF4D2A50));
        icon(ctx, GEAR, gx + 4, gy + 4, WHITE);
    }

    private int fitPercent() {
        return (int) (fit() * 100);
    }

    /** The size actually on screen, which a small window can limit. */
    private int shownSize() {
        return Math.min(Config.menuSize, fitPercent());
    }

    private void themeTab(GuiGraphicsExtractor ctx, int mx, int my) {
        text(ctx, "Font", 126, 15, 1f, pale());
        for (int i = 0; i < Theme.FONTS.length; i++) {
            int x = 124 + (i % 3) * 100, y = 28 + (i / 3) * 24;
            boolean selected = Theme.FONTS[i].equals(Config.font);
            box(ctx, x, y, 94, 20, selected ? WHITE : pink());
            int b = selected ? 2 : 1;
            box(ctx, x + b, y + b, 94 - 2 * b, 20 - 2 * b,
                    Theme.color(inside(mx, my, x, y, 94, 20) ? 0xFF6A3466 : 0xFF3A1F3C));
            // each button is written in its own font
            Component label = Theme.apply(Component.literal(Theme.FONT_NAMES[i]), Theme.FONTS[i]);
            ctx.text(font, label, x + (94 - font.width(label)) / 2, y + 6, WHITE, true);
        }

        // In the middle of the window, so the buttons barely move as it resizes
        textFit(ctx, "Window size", 126, 117, 1f, 70, pale());
        button(ctx, "-", 200, 112, 18, mx, my);
        centered(ctx, shownSize() + "%", 243, 117, 44, WHITE);
        button(ctx, "+", 268, 112, 18, mx, my);
        if (Config.menuSize >= fitPercent() && fitPercent() < 150) {
            textFit(ctx, "Largest that fits your screen", 126, 136, 1f, 290, muted());
        }

        text(ctx, "Color", 126, 153, 1f, pale());
        for (int i = 0; i < Theme.PRESETS.length; i++) {
            int x = 124 + i * 39, hue = Theme.PRESETS[i];
            boolean gray = hue < 0;
            boolean selected = gray ? Config.themeGray : !Config.themeGray && Config.themeHue == hue;
            if (selected || inside(mx, my, x, 166, 18, 18)) box(ctx, x - 2, 164, 22, 22, WHITE);
            box(ctx, x, 166, 18, 18, Theme.shift(0xFFFF8AE6, gray ? Theme.PINK_HUE : hue, gray));
        }
        for (int i = 0; i < HUE_W; i++) { // any color
            ctx.fill(HUE_X + i, HUE_Y, HUE_X + i + 1, HUE_Y + 10,
                    Theme.shift(0xFFFF8AE6, i * 360 / HUE_W, false));
        }
        if (!Config.themeGray) {
            int x = HUE_X + Config.themeHue * HUE_W / 360;
            box(ctx, x - 2, HUE_Y - 2, 5, 14, WHITE);
        }

        button(ctx, "Reset theme", 221, 216, 100, mx, my);
    }

    private void themeClick(int mx, int my) {
        for (int i = 0; i < Theme.FONTS.length; i++) {
            if (inside(mx, my, 124 + (i % 3) * 100, 28 + (i / 3) * 24, 94, 20)) {
                Config.font = Theme.FONTS[i];
                Config.save();
                return;
            }
        }
        for (int i = 0; i < Theme.PRESETS.length; i++) {
            if (inside(mx, my, 124 + i * 39, 166, 18, 18)) {
                Config.themeGray = Theme.PRESETS[i] < 0;
                if (!Config.themeGray) Config.themeHue = Theme.PRESETS[i];
                Config.save();
                return;
            }
        }
        int shown = shownSize();
        if (inside(mx, my, HUE_X, HUE_Y - 2, HUE_W, 14)) {
            draggingHue = true;
            pickHue(mx);
        } else if (inside(mx, my, 200, 112, 18, 18)) {
            Config.menuSize = Config.clamp((shown - 1) / 10 * 10, 60, 150);
            Config.save();
        } else if (inside(mx, my, 268, 112, 18, 18) && shown < fitPercent()) {
            Config.menuSize = Config.clamp((shown / 10 + 1) * 10, 60, 150);
            Config.save();
        } else if (inside(mx, my, 221, 216, 100, 18)) {
            Config.themeHue = Theme.PINK_HUE;
            Config.themeGray = false;
            Config.font = Config.DEFAULT_FONT;
            Config.menuSize = Config.DEFAULT_SIZE;
            Config.save();
        }
    }

    private void pickHue(int mx) {
        Config.themeGray = false;
        Config.themeHue = Config.clamp((mx - HUE_X) * 360 / HUE_W, 0, 359);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        if (draggingScroll) {
            layout();
            dragScroll((click.y() - top) / scale);
            return true;
        }
        if (draggingHue) {
            layout();
            pickHue((int) ((click.x() - left) / scale));
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        if (draggingScroll) {
            draggingScroll = false;
            return true;
        }
        if (draggingHue) {
            draggingHue = false;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    private static boolean isOn(int module) {
        switch (module) {
            case FREECAM: return Freecam.active || Freecam.waiting;
            case SPEED: return Speed.active;
            case AUTO_STEP: return AutoStep.active;
            case JESUS: return Jesus.active;
            case NO_FALL: return NoFallDamage.active;
            case AUTO_SWING: return AutoSwing.active;
            case CRITICAL: return Critical.active;
            case AIR_JUMP: return AirJump.active;
            case SPEED_MINE: return SpeedMine.active;
            case PACKET_MINE: return PacketMine.active;
            default: return Fly.active;
        }
    }

    private static void toggle(int module) {
        switch (module) {
            case FREECAM: Freecam.toggle(); break;
            case SPEED: Speed.toggle(); break;
            case AUTO_STEP: AutoStep.toggle(); break;
            case JESUS: Jesus.toggle(); break;
            case NO_FALL: NoFallDamage.toggle(); break;
            case AUTO_SWING: AutoSwing.toggle(); break;
            case CRITICAL: Critical.toggle(); break;
            case AIR_JUMP: AirJump.toggle(); break;
            case SPEED_MINE: SpeedMine.toggle(); break;
            case PACKET_MINE: PacketMine.toggle(); break;
            default: Fly.toggle(); break;
        }
    }

    private static KeyMapping moduleKey(int module) {
        switch (module) {
            case FREECAM: return QualityOfCraft.freecamKey;
            case SPEED: return QualityOfCraft.speedKey;
            case AUTO_STEP: return QualityOfCraft.autoStepKey;
            case JESUS: return QualityOfCraft.jesusKey;
            case NO_FALL: return QualityOfCraft.noFallDamageKey;
            case AUTO_SWING: return QualityOfCraft.autoSwingKey;
            case CRITICAL: return QualityOfCraft.criticalKey;
            case AIR_JUMP: return QualityOfCraft.airJumpKey;
            case SPEED_MINE: return QualityOfCraft.speedMineKey;
            case PACKET_MINE: return QualityOfCraft.packetMineKey;
            default: return QualityOfCraft.flyKey;
        }
    }

    private void settings(GuiGraphicsExtractor ctx, int mx, int my) {
        button(ctx, "<", 124, 16, 18, mx, my);
        textFit(ctx, MODULES[module] + " SETTINGS", 150, 20, 1.25f, 268, WHITE);

        if (module == FREECAM) {
            description(ctx, "Fly the camera while you stay still.",
                    "WASD move, Space up, Shift down,", "Sprint to go faster.");
            stepper(ctx, "Speed", Integer.toString(Config.speed), 92, mx, my);
            stepper(ctx, "Sprint speed", Integer.toString(Config.fastSpeed), 116, mx, my);
        } else if (module == SPEED) {
            description(ctx, "Move at one fixed speed, in blocks",
                    "per second. Walking is about 4.3,", "sprinting about 5.6.");
            stepper(ctx, "Speed", Double.toString(Config.moveSpeed), 92, mx, my);
        } else if (module == AUTO_STEP) {
            description(ctx, "Walk straight up one-block ledges",
                    "like stairs, without jumping.", "Pauses while you sneak.");
        } else if (module == JESUS) {
            description(ctx, "Walk on water and lava.",
                    "Hold sneak to go under.", "Landing on them never hurts, even on servers.");
        } else if (module == NO_FALL) {
            description(ctx, "Falling never hurts you.",
                    "Works on servers too.", "");
        } else if (module == AUTO_SWING) {
            description(ctx, "Aim at a mob or player in reach and",
                    "you attack it, each time your weapon", "is charged. Skips your own pets.");
        } else if (module == CRITICAL) {
            description(ctx, "Makes every melee hit critical, even",
                    "weak, sprinting or standing hits.", "Vanilla servers only.");
            stepper(ctx, "Crit chance", Config.critChance + "%", 92, mx, my);
        } else if (module == AIR_JUMP) {
            description(ctx, "Tap jump while you're in the air to",
                    "jump again, as often as you like.", "Falls can still hurt.");
        } else if (module == SPEED_MINE) {
            description(ctx, "Mine faster. Servers time your",
                    "breaks themselves, so expect less", "of it away from singleplayer.");
            stepper(ctx, "Mine speed", Config.mineSpeed + "x", 92, mx, my);
        } else if (module == PACKET_MINE) {
            description(ctx, "Click blocks, or hold and sweep over",
                    "them, to queue them for mining. They", "go red. Click a waiting one to drop it.");
        } else {
            if (Config.flyLegacy) {
                description(ctx, "Legacy fly: the plain old module.",
                        "The server has to allow flying,", "and will kick you if it doesn't.");
            } else if (Config.flyInstant) {
                description(ctx, "Fly like in creative. You take off",
                        "the moment you turn this on.", "Space up, Shift down.");
            } else {
                description(ctx, "Fly like in creative: double-tap",
                        "Space to take off, Space up,", "Shift down.");
            }
            stepper(ctx, "Fly speed", Config.flySpeed + "x", 92, mx, my);
            textFit(ctx, "Instant fly", 126, 121, 1f, 150, WHITE);
            button(ctx, Config.flyInstant ? "ON" : "OFF", 290, 116, 108, mx, my);
            textFit(ctx, "Legacy fly", 126, 145, 1f, 150, WHITE);
            button(ctx, Config.flyLegacy ? "ON" : "OFF", 290, 140, 108, mx, my);
        }

        int ky = keyY();
        text(ctx, "Keybind", 126, ky + 5, 1f, WHITE);
        button(ctx, "", 290, ky, 108, mx, my);
        if (listening) {
            textFit(ctx, "Press a key...", 296, ky + 5, 1f, 98, WHITE);
            textFit(ctx, "Esc removes the keybind", 126, ky + 25, 1f, 290, muted());
        } else {
            Component key = Theme.apply(moduleKey(module).getTranslatedKeyMessage().copy(), Config.font);
            ctx.text(font, key, 296, ky + 5, WHITE, true);
        }
    }

    private void description(GuiGraphicsExtractor ctx, String a, String b, String c) {
        textFit(ctx, a, 126, 44, 1f, 290, pale());
        textFit(ctx, b, 126, 56, 1f, 290, pale());
        textFit(ctx, c, 126, 68, 1f, 290, pale());
    }

    private void stepper(GuiGraphicsExtractor ctx, String label, String value, int y, int mx, int my) {
        textFit(ctx, label, 126, y + 5, 1f, 150, WHITE);
        button(ctx, "-", 290, y, 18, mx, my);
        centered(ctx, value, 344, y + 5, 60, WHITE);
        button(ctx, "+", 380, y, 18, mx, my);
    }

    private void button(GuiGraphicsExtractor ctx, String label, int x, int y, int w, int mx, int my) {
        box(ctx, x, y, w, 18, pink());
        box(ctx, x + 1, y + 1, w - 2, 16, Theme.color(inside(mx, my, x, y, w, 18) ? 0xFF6A3466 : 0xFF3A1F3C));
        centered(ctx, label, x + w / 2, y + 5, w - 4, WHITE);
    }

    private void settingsClick(int mx, int my) {
        listening = false;
        if (inside(mx, my, 124, 16, 18, 18)) {
            settingsOpen = false;
        } else if ((module == FREECAM || module == SPEED || module == FLY || module == CRITICAL
                || module == SPEED_MINE) && inside(mx, my, 290, 92, 18, 18)) {
            changeSpeed(-1);
        } else if ((module == FREECAM || module == SPEED || module == FLY || module == CRITICAL
                || module == SPEED_MINE) && inside(mx, my, 380, 92, 18, 18)) {
            changeSpeed(1);
        } else if (module == FREECAM && inside(mx, my, 290, 116, 18, 18)) {
            Config.fastSpeed = Config.clamp(Config.fastSpeed - 5, 5, 100);
            Config.save();
        } else if (module == FREECAM && inside(mx, my, 380, 116, 18, 18)) {
            Config.fastSpeed = Config.clamp(Config.fastSpeed + 5, 5, 100);
            Config.save();
        } else if (module == FLY && inside(mx, my, 290, 116, 108, 18)) {
            Config.flyInstant = !Config.flyInstant;
            Fly.restart();
            Config.save();
        } else if (module == FLY && inside(mx, my, 290, 140, 108, 18)) {
            Config.flyLegacy = !Config.flyLegacy;
            Fly.restart();
            Config.save();
        } else if (inside(mx, my, 290, keyY(), 108, 18)) {
            listening = true;
        }
    }

    /** Fly has an extra row, so its keybind sits lower. */
    private int keyY() {
        return module == FLY ? 170 : 145;
    }

    private void changeSpeed(int direction) {
        if (module == FREECAM) {
            Config.speed = Config.clamp(Config.speed + direction, 1, 50);
        } else if (module == SPEED) {
            Config.moveSpeed = Config.clampMove(Config.moveSpeed + direction * 0.5);
        } else if (module == CRITICAL) {
            Config.critChance = Config.clamp(Config.critChance + direction * 5, 0, 100);
        } else if (module == SPEED_MINE) {
            Config.mineSpeed = Config.clamp(Config.mineSpeed + direction, 1, 20);
        } else {
            Config.flySpeed = Config.clamp(Config.flySpeed + direction, 1, 10);
        }
        Config.save();
    }

    private void bind(KeyEvent key) {
        listening = false;
        if (QualityOfCraft.openKey.matches(key)) return; // keep the menu key free
        moduleKey(module).setKey(
                key.key() == InputConstants.KEY_ESCAPE ? InputConstants.UNKNOWN : InputConstants.getKey(key));
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            layout();
            double sx = click.x(), sy = click.y();
            if (sx >= 4 && sx <= 22 && sy >= 4 && sy <= 31) {
                if (settingsOpen) {
                    settingsOpen = false;
                    listening = false;
                } else {
                    onClose();
                }
                return true;
            }
            int mx = (int) ((sx - left) / scale);
            int my = (int) ((sy - top) / scale);
            for (int i = 0; i < TABS.length; i++) {
                if (inside(mx, my, 8, tabY(i), 100, 23)) {
                    tab = i;
                    settingsOpen = false;
                    listening = false;
                    return true;
                }
            }
            if (tab == 1) {
                themeClick(mx, my);
                return true;
            }
            if (tab == 0 && settingsOpen) {
                settingsClick(mx, my);
                return true;
            }
            if (tab == 0 && inside(mx, my, W - 17, BAR_Y, 9, BAR_H)) {
                draggingScroll = true;
                dragScroll(my);
                return true;
            }
            for (int i = 0; tab == 0 && inList(my) && i < MODULES.length; i++) {
                int x = cellX(i), y = cellY(i);
                if (inside(mx, my, x + CELL_W - 23, y + 6, 17, 17)) {
                    module = i;
                    settingsOpen = true;
                    return true;
                }
                if (inside(mx, my, x, y, CELL_W, CELL_H)) {
                    toggle(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        if (listening) {
            bind(key);
            return true;
        }
        if (settingsOpen && key.key() == InputConstants.KEY_ESCAPE) { // Esc goes back to the module list
            settingsOpen = false;
            return true;
        }
        if (QualityOfCraft.openKey.matches(key)) {
            onClose();
            return true;
        }
        return super.keyPressed(key);
    }

    @Override
    public boolean isPauseScreen() {
        return parent instanceof PauseScreen; // stay paused if opened from the pause menu
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Rectangle with the corner pixels cut off. */
    static void box(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int color) {
        int r = Math.min(2, Math.min(w, h) / 3);
        ctx.fill(x + r, y, x + w - r, y + h, color);
        ctx.fill(x, y + r, x + r, y + h - r, color);
        ctx.fill(x + w - r, y + r, x + w, y + h - r, color);
    }

    private static void icon(GuiGraphicsExtractor ctx, String[] rows, int x, int y, int color) {
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == '#') ctx.fill(x + c, y + r, x + c + 1, y + r + 1, color);
            }
        }
    }

    private void text(GuiGraphicsExtractor ctx, String s, int x, int y, float size, int color) {
        ctx.pose().pushMatrix();
        ctx.pose().translate(x, y);
        ctx.pose().scale(size, size);
        ctx.text(font, Theme.text(s), 0, 0, color, true);
        ctx.pose().popMatrix();
    }

    /** Text that shrinks if the chosen font makes it wider than maxWidth. */
    private void textFit(GuiGraphicsExtractor ctx, String s, int x, int y, float size, int maxWidth, int color) {
        int w = font.width(Theme.text(s));
        text(ctx, s, x, y, w * size > maxWidth ? (float) maxWidth / w : size, color);
    }

    private void centered(GuiGraphicsExtractor ctx, String s, int cx, int y, int maxWidth, int color) {
        int w = Math.min(maxWidth, font.width(Theme.text(s)));
        textFit(ctx, s, cx - w / 2, y, 1f, maxWidth, color);
    }
}
