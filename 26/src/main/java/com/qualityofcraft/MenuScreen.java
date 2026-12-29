package com.qualityofcraft;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;

public class MenuScreen extends BaseScreen {
    private static final int W = 440, H = 250;
    private static final int CELL_W = 144, CELL_H = 28; // one module in the two-column grid
    private static final int LIST_Y = 10, BAR_Y = 12, BAR_H = H - 24;
    private static final int HUE_X = 124, HUE_Y = 196, HUE_W = 268, DROPPER_X = 400;
    private static final int WHITE = 0xFFFFFFFF;
    private static final String[] TABS = {"MODULES", "THEME", "CONFIG", "FRIENDS", "PROFILES"};
    // 7x7 pixel icons
    private static final String[][] ICONS = {
        {"..###..", ".#.#.#.", "#######", "#..#..#", "#######", ".#.#.#.", "..###.."},
        {"...#...", "...#...", "..###..", "#######", "..###..", "...#...", "...#..."},
        {"#.#.#..", "#.#.###", "###.#.#", ".#..###", ".#...#.", ".#...#.", ".#...#."},
        {".##.##.", "#######", "#######", "#######", ".#####.", "..###..", "...#..."},
        {".....##", "....##.", "...###.", "..###..", ".###...", "###....", "##....."},
    };

    private static final String[] STAR = {
            "....#....", "....#....", "...###...", "#########", ".#######.", "..#####..", "..#####..", ".###.###.", ".#.....#."};
    private static final String[] DROPPER = {
            "......##.", ".....####", "...#.####", "....####.", "...#.##..", "..#.#.#..", ".#.#.....", "#.#......", "##......."};
    private static final String[] GEAR = {
        "...###...", ".#.###.#.", ".#######.", "###...###", "###...###", "###...###", ".#######.", ".#.###.#.", "...###..."};

    private static final String[] MODULES = {"FREECAM", "SPEED", "AUTO STEP", "FLY", "JESUS", "NO FALL DAMAGE",
        "AUTO SWING", "CRITICAL",
        "AIR JUMP", "SPEED MINE", "PACKET MINE",
        "X-RAY", "REACH", "HITBOXES", "AUTO TOTEM", "KILL AURA",
        "BLOCK ESP", "TRACERS", "ESP",
        "LONG JUMP", "JUMP POWER", "ANTI-HUNGER", "TOGGLE SNEAK", "SPECTATE", "AIM ASSIST", "BLINK"};
    static final int FREECAM = 0, SPEED = 1, AUTO_STEP = 2, FLY = 3, JESUS = 4, NO_FALL = 5,
            AUTO_SWING = 6, CRITICAL = 7,
            AIR_JUMP = 8, SPEED_MINE = 9, PACKET_MINE = 10,
            XRAY = 11, REACH = 12, HITBOXES = 13, AUTO_TOTEM = 14, KILL_AURA = 15,
            BLOCK_ESP = 16, TRACERS = 17, ESP = 18,
            LONG_JUMP = 19, JUMP_POWER = 20, ANTI_HUNGER = 21, TOGGLE_SNEAK = 22, SPECTATE = 23, AIM_ASSIST = 24,
            BLINK = 25;

    static final int MODULE_COUNT = MODULES.length;

    static String moduleName(int i) {
        String custom = ModuleList.custom(i);
        return custom != null ? custom : MODULES[i];
    }

    /** What the message about using a module's key calls it. */
    static String nameOf(KeyMapping key, String usual) {
        for (int i = 0; i < MODULE_COUNT; i++) {
            if (moduleKey(i) == key && ModuleList.custom(i) != null) return ModuleList.custom(i);
        }
        return usual;
    }

    // Read from fabric.mod.json, so it always matches the jar
    private static final String VERSION = version();

    private static String version() {
        String version = versionOf("quality_of_craft");
        int pre = version.indexOf("-pre."); // 1.2.0-pre.2 is version 1.2.0, Pre-Release 2
        return pre < 0 ? "v" + version : "Pre-Release " + version.substring(pre + 5) + " "
                + versionOf("minecraft") + " v" + version.substring(0, pre);
    }

    static String versionOf(String mod) {
        return FabricLoader.getInstance().getModContainer(mod)
                .map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    private static final int THEME = 1, CONFIG = 2, FRIENDS = 3, PROFILES = 4; // tabs
    private static int tab = 0;
    private final MenuAnimation animation = new MenuAnimation();
    private static float alpha = 1; // below 1 while fading in or out
    private final Screen parent; // where closing goes back to, null in game
    private boolean draggingHue, draggingScroll;
    private static float scroll; // how far down the module list is
    private boolean settingsOpen;
    private int module; // whose settings are open, an index into MODULES
    // The list of blocks or entities that some settings open
    private static final int PICK_Y = 64, PICK_ROW = 20;
    private static final Picks HITBOX_PICKS = new Picks(Hitboxes.targets), AURA_FIRST = new Picks(KillAura.first),
            AURA_PICKS = new Picks(KillAura.whitelist), AIM_PICKS = new Picks(AimAssist.whitelist),
            BLOCK_PICKS = new Picks(BlockEsp.marks, true),
            TRACER_PICKS = new Picks(Tracers.marks, false), ESP_PICKS = new Picks(Esp.marks, false);

    private record Entry(String id, String name, String lower) {}

    private List<Entry> entries, found; // everything, and what matches the search
    private Picks picked = HITBOX_PICKS; // the list being changed
    private Marks.Mark coloring; // whose color is being changed, or null
    private String coloringName;
    private boolean canTrace; // whether it can have a tracer of its own
    private boolean draggingColor;
    private boolean picking, draggingPick;
    private String search = "";
    private float pickScroll;
    private Setting typing; // the number being typed in, or null
    private String typed = "";
    private boolean listening; // waiting for a new keybind
    private KeyMapping rebinding; // the one it's for
    private String takenBy; // the module that already has the key picked for the menu
    private ColorMixer mixer; // open on top of the page with the color it changes, or null

    // What right-clicking a module opens, and where
    private static final int OPTION_W = 84, OPTION_H = 17;
    private int optionsFor = -1, optionsX, optionsY, renaming = -1; // modules, or -1 for none
    private boolean styling; // the Theme tab's page about the list of enabled modules
    private boolean draggingListHue;

    // The Friends tab
    private static final int FRIEND_Y = 64, FRIEND_ROW = 26;
    private List<String> people; // everyone it lists: once there, they stay until you leave the tab, so you can undo a click
    private float friendScroll;
    private boolean befriending, draggingFriends; // typing a name
    private String friendName = "";

    // The Profiles tab
    private static final int PROFILE_Y = 42, PROFILE_ROW = 30;
    private static float profileScroll;
    private Profiles.Profile profile; // the one whose page is open, or null
    private boolean naming, deleting, draggingProfiles;
    private Profiles.Profile confirming, confirmed; // whose Save asks to be clicked again, and whose just was
    private Profiles.Profile answered; // whose button last did something, what it says now, and since when
    private String button = "", answer = "";
    private long answeredAt;
    private float scale = 1, left, top;

    public MenuScreen(Screen parent) {
        super(Component.literal("Quality of Craft"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        if (!animation.close()) ScreenAccess.set(Minecraft.getInstance(), parent);
    }

    /** The menu that's open, or null. */
    public static MenuScreen current() {
        Minecraft client = Minecraft.getInstance();
        return client != null && ScreenAccess.get(client) instanceof MenuScreen menu ? menu : null;
    }

    /** How strong the game should blur what's behind the menu right now. */
    public int blurriness(int chosen) {
        return Math.round((chosen > 0 ? chosen : 5) * animation.blur()); // 5 is the game's default
    }

    @Override
    protected boolean fadesIn() {
        animation.start();
        return Config.blur && Config.blurFade;
    }

    @Override
    protected void darken(GuiGraphicsExtractor ctx) {
        ctx.fill(0, 0, width, height, (int) (animation.blur() * 0x60) << 24); // darken along with it
    }

    // The theme's colors, see Shade
    static int pink() { return Shade.ACCENT.get(); }
    static int ink() { return Shade.INK.get(); }
    private static int pale() { return Shade.INK_SOFT.get(); }
    private static int muted() { return Shade.INK_MUTED.get(); }
    static int chosen() { return Shade.CHOSEN.get(); }

    private static int tabY(int i) {
        return i == PROFILES ? H - 36 : 10 + i * 27; // Profiles sits at the bottom
    }

    private float fit() {
        return Math.min((width - 44f) / W, (height - 32f) / H);
    }

    private void layout() {
        scale = Math.min(Config.menuSize / 100f, fit());
        left = (width - W * scale) / 2f;
        top = (height - H * scale) / 2f;
        float zoom = animation.zoom();
        left += W * scale * (1 - zoom) / 2;
        top += H * scale * (1 - zoom) / 2;
        scale *= zoom;
    }

    @Override
    protected void draw(GuiGraphicsExtractor ctx, int mouseX, int mouseY) {
        if (animation.isGone()) {
            ScreenAccess.set(Minecraft.getInstance(), parent);
            return;
        }
        animation.start();
        alpha = animation.alpha();
        window(ctx, mouseX, mouseY);
        if (Toast.isSaying()) Toast.render(ctx);
        alpha = 1;
    }

    private void window(GuiGraphicsExtractor ctx, int mouseX, int mouseY) {
        layout();
        int mx = (int) ((mouseX - left) / scale);
        int my = (int) ((mouseY - top) / scale);

        ctx.pose().pushMatrix();
        ctx.pose().translate(left, top);
        ctx.pose().scale(scale, scale);

        if (alpha < 1) { // only the edges, or their color would show through the panel
            frame(ctx, -3, -3, W + 6, H + 6, 2, WHITE);
            frame(ctx, -1, -1, W + 2, H + 2, 3, pink());
        } else {
            box(ctx, -3, -3, W + 6, H + 6, WHITE);
            box(ctx, -1, -1, W + 2, H + 2, pink());
        }
        box(ctx, 2, 2, W - 4, H - 4, Shade.PANEL.get());
        if (!Config.legacyMenu) streaks(ctx);

        for (int i = 0; i < TABS.length; i++) {
            int y = tabY(i);
            boolean selected = i == tab;
            boolean hover = inside(mx, my, 8, y, 100, 23);
            if (selected) box(ctx, 8, y, 100, 23, chosen());
            box(ctx, 9, y + 1, 98, 21, (selected ? Shade.TAB_CHOSEN : hover ? Shade.TAB_HOVER : Shade.TAB).get());
            int color = selected ? ink() : muted();
            icon(ctx, ICONS[i], 16, y + 8, color);
            textFit(ctx, TABS[i], 30, y + 8, 1f, 74, color);
        }

        box(ctx, 116, 8, W - 124, H - 16, Shade.CONTENT.get());
        if (tab == 0 && settingsOpen && picking && coloring == null) {
            int size = pickHandle();
            box(ctx, W - 14, BAR_Y, 3, BAR_H, Shade.GROOVE.get());
            int offset = pickMax() == 0 ? 0 : Math.round(pickScroll / pickMax() * (BAR_H - size));
            box(ctx, W - 14, BAR_Y + offset, 3, size, pink());
        } else if (tab == FRIENDS) {
            box(ctx, W - 14, BAR_Y, 3, BAR_H, Shade.GROOVE.get());
            int offset = friendMax() == 0 ? 0 : Math.round(friendScroll / friendMax() * (BAR_H - friendHandle()));
            box(ctx, W - 14, BAR_Y + offset, 3, friendHandle(), pink());
        } else if (tab == PROFILES && profile == null) {
            box(ctx, W - 14, BAR_Y, 3, BAR_H, Shade.GROOVE.get());
            int offset = profileMax() == 0 ? 0 : Math.round(profileScroll / profileMax() * (BAR_H - profileHandle()));
            box(ctx, W - 14, BAR_Y + offset, 3, profileHandle(), pink());
        } else if (tab == 0 && !settingsOpen) { // scroll bar: dark track, pink handle
            box(ctx, W - 14, BAR_Y, 3, BAR_H, Shade.GROOVE.get());
            box(ctx, W - 14, BAR_Y + Math.round(scroll / maxScroll() * (BAR_H - handle())), 3, handle(), pink());
        } else {
            box(ctx, W - 14, BAR_Y, 3, BAR_H, pink());
        }

        if (mixer != null) {
            mixer.draw(ctx, mx, my);
        } else if (tab == THEME) {
            if (styling) stylePage(ctx, mx, my);
            else themeTab(ctx, mx, my);
        } else if (tab == CONFIG) {
            configTab(ctx, mx, my);
        } else if (tab == FRIENDS) {
            friendsTab(ctx, mx, my);
        } else if (tab == PROFILES) {
            if (profile != null) profilePage(ctx, mx, my);
            else profilesTab(ctx, mx, my);
        } else if (settingsOpen && coloring != null) {
            colorPage(ctx, mx, my);
        } else if (settingsOpen && picking) {
            picker(ctx, mx, my);
        } else if (settingsOpen) {
            settings(ctx, mx, my);
        } else {
            clip(ctx, LIST_Y, listBottom());
            int hoverY = inList(my) ? my : -1000;
            if (optionsFor >= 0 && inside(mx, my, optionsX, optionsY, OPTION_W, optionsHeight())) hoverY = -1000;
            List<Integer> order = ModuleList.order();
            for (int i = 0; i < order.size(); i++) {
                if (cellY(i) + CELL_H > LIST_Y && cellY(i) < listBottom()) {
                    moduleRow(ctx, i, order.get(i), mx, hoverY);
                }
            }
            ctx.disableScissor();
            if (Minecraft.getInstance().player == null) {
                centered(ctx, "These start when you join a world", 271, H - 24, 290, muted());
            }
            if (optionsFor >= 0) options(ctx, mx, my);
        }
        ctx.pose().popMatrix();

        ctx.text(font, Theme.text(VERSION), 5, height - 11, faded(WHITE), true); // bottom left of the screen

        // Back arrow, top left of the screen
        for (int i = 0; i < 12; i++) {
            fill(ctx, 6 + i, 17 - i - 1, 7 + i, 17 + i + 2, WHITE);
        }
        for (int i = 2; i < 11; i++) {
            fill(ctx, 6 + i, 17 - i + 1, 7 + i, 17 + i, pink());
        }
    }

    /** Diagonal scribbles like the icon's, over the whole window. */
    private void streaks(GuiGraphicsExtractor ctx) {
        clip(ctx, 4, 4, W - 4, H - 4);
        ctx.pose().pushMatrix();
        ctx.pose().rotate(0.6f); // leaning right, like the icon's
        int[][] strokes = {{-40, 22}, {12, 9}, {58, 30}, {104, 12}, {150, 24}, {196, 8}, {226, 28}, {290, 14}, {330, 26}, {392, 10}, {428, 24}, {480, 16}};
        for (int[] stroke : strokes) fill(ctx, stroke[0], -300, stroke[0] + stroke[1], 500, Shade.STREAK.get());
        ctx.pose().popMatrix();
        ctx.disableScissor();
    }

    private void clip(GuiGraphicsExtractor ctx, int from, int to) {
        clip(ctx, 116, from, W - 16, to);
    }

    /** Draws only inside this part of the window. Done without the scaling, in plain screen coordinates. */
    private void clip(GuiGraphicsExtractor ctx, int fromX, int from, int toX, int to) {
        ctx.pose().popMatrix();
        ctx.enableScissor((int) Math.ceil(left + fromX * scale), (int) Math.ceil(top + from * scale),
                (int) (left + toX * scale), (int) (top + to * scale));
        ctx.pose().pushMatrix();
        ctx.pose().translate(left, top);
        ctx.pose().scale(scale, scale);
    }

    /** What matches the search: the ones you picked first, then by name. */
    private List<Entry> found() {
        if (entries == null) {
            entries = new ArrayList<>();
            if (picked.blocks) {
                for (Block block : BuiltInRegistries.BLOCK) {
                    if (!block.defaultBlockState().isAir()) addEntry(Picks.id(block));
                }
            } else {
                for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) addEntry(Picks.id(type));
            }
            entries.sort(Comparator.comparing((Entry entry) -> !picked.has(entry.id)).thenComparing(Entry::name));
        }
        if (found == null) {
            String wanted = search.toLowerCase(Locale.ROOT);
            found = new ArrayList<>(entries);
            found.removeIf(entry -> !entry.lower.contains(wanted));
        }
        return found;
    }

    private void addEntry(String id) {
        String name = picked.name(id);
        entries.add(new Entry(id, name, name.toLowerCase(Locale.ROOT)));
    }

    private void search(String text) {
        search = text;
        found = null;
        pickScroll = 0;
    }

    private int pickMax() {
        return Math.max(0, (found().size() + 1) / 2 * PICK_ROW - (H - 10 - PICK_Y));
    }

    private int pickHandle() {
        int view = H - 10 - PICK_Y;
        return Math.max(12, BAR_H * view / (view + pickMax()));
    }

    private void pickScrollTo(double value) {
        pickScroll = (float) Math.max(0, Math.min(pickMax(), value));
    }

    private void dragPick(double my) {
        pickScrollTo((my - BAR_Y - pickHandle() / 2.0) / (BAR_H - pickHandle()) * pickMax());
    }

    private int pickY(int i) {
        return PICK_Y + i / 2 * PICK_ROW - Math.round(pickScroll);
    }

    private void openPicker(boolean open) {
        picking = open;
        entries = null; // sort again
        coloring = null;
        search("");
    }

    private void picker(GuiGraphicsExtractor ctx, int mx, int my) {
        button(ctx, "<", 124, 16, 18, mx, my);
        textFit(ctx, picked.blocks ? "WHICH BLOCKS" : "WHICH ENTITIES", 150, 20, 1.25f, 140, ink());
        if (!picked.blocks) button(ctx, "All", 306, 16, 50, mx, my); // every block at once is only a mess
        button(ctx, "None", 362, 16, 56, mx, my);
        box(ctx, 124, 40, 294, 18, pink());
        box(ctx, 125, 41, 292, 16, Shade.FIELD.get());
        String hint = picked.marks == null ? "Type to search" : "Type to search. MouseButtonEvent a color to change it.";
        textFit(ctx, search.isEmpty() ? hint : search + "_", 130, 45, 1f, 282, search.isEmpty() ? muted() : ink());

        List<Entry> list = found();
        if (list.isEmpty()) centered(ctx, "Nothing found", 271, 90, 290, muted());
        clip(ctx, PICK_Y, H - 10);
        boolean inside = my >= PICK_Y && my < H - 10;
        for (int i = 0; i < list.size(); i++) {
            int x = cellX(i), y = pickY(i);
            if (y + PICK_ROW <= PICK_Y || y >= H - 10) continue;
            Entry entry = list.get(i);
            boolean on = picked.has(entry.id), color = on && picked.marks != null;
            box(ctx, x, y, CELL_W, PICK_ROW - 2,
                    (inside && inside(mx, my, x, y, CELL_W, PICK_ROW - 2) ? Shade.ROW_HOVER : Shade.ROW).get());
            box(ctx, x + 4, y + 4, 10, 10, on ? chosen() : muted());
            box(ctx, x + 5, y + 5, 8, 8, (on ? Shade.ON : Shade.FIELD).get());
            textFit(ctx, entry.name, x + 20, y + 5, 1f, CELL_W - (color ? 50 : 26), on ? ink() : muted());
            if (color) {
                boolean hover = inside && inside(mx, my, x + CELL_W - 25, y, 25, PICK_ROW - 2);
                box(ctx, x + CELL_W - 23, y + 3, 19, 12, hover ? chosen() : muted());
                box(ctx, x + CELL_W - 22, y + 4, 17, 10, 0xFF000000 | picked.marks.all.get(entry.id).rgb());
            }
        }
        ctx.disableScissor();
    }

    private void pickerClick(int mx, int my) {
        List<Entry> list = found();
        if (inside(mx, my, 124, 16, 18, 18)) {
            openPicker(false);
        } else if (!picked.blocks && inside(mx, my, 306, 16, 50, 18)) { // all or none of what the search shows
            for (Entry entry : list) picked.set(entry.id, true);
            Config.save();
        } else if (inside(mx, my, 362, 16, 56, 18)) {
            for (Entry entry : list) picked.set(entry.id, false);
            Config.save();
        } else if (inside(mx, my, W - 17, BAR_Y, 9, BAR_H)) {
            draggingPick = true;
            dragPick(my);
        } else if (my >= PICK_Y && my < H - 10) {
            for (int i = 0; i < list.size(); i++) {
                int x = cellX(i), y = pickY(i);
                if (!inside(mx, my, x, y, CELL_W, PICK_ROW - 2)) continue;
                String id = list.get(i).id;
                if (picked.marks != null && picked.has(id) && mx >= x + CELL_W - 25) {
                    color(picked.marks.all.get(id), picked.name(id), picked.blocks);
                    return;
                }
                picked.set(id, !picked.has(id));
                Config.save();
                return;
            }
        }
    }

    private void color(Marks.Mark mark, String name, boolean traceable) {
        coloring = mark;
        coloringName = name;
        canTrace = traceable;
    }

    /** The color of a picked block or entity or of your friends, and for blocks whether it gets a tracer. */
    private void colorPage(GuiGraphicsExtractor ctx, int mx, int my) {
        Marks.Mark mark = coloring;
        button(ctx, "<", 124, 16, 18, mx, my);
        textFit(ctx, coloringName, 150, 20, 1.25f, 220, ink());
        box(ctx, 384, 15, 34, 20, chosen());
        box(ctx, 385, 16, 32, 18, 0xFF000000 | mark.rgb());
        text(ctx, "Color", 126, 48, 1f, pale());
        for (int i = 0; i < Marks.COLORS.length; i++) {
            int x = swatchX(i);
            if (!mark.rainbow && mark.color == Marks.COLORS[i] || inside(mx, my, x, 64, 20, 20)) box(ctx, x - 2, 62, 24, 24, chosen());
            box(ctx, x, 64, 20, 20, 0xFF000000 | Marks.COLORS[i]);
        }
        int last = swatchX(Marks.COLORS.length);
        if (mark.rainbow || inside(mx, my, last, 64, 20, 20)) box(ctx, last - 2, 62, 24, 24, chosen());
        rainbow(ctx, last, 64, 20);
        for (int i = 0; i < HUE_W; i++) { // any color
            fill(ctx, HUE_X + i, 98, HUE_X + i + 1, 110, 0xFF000000 | Marks.hue(i * 360 / HUE_W));
        }
        dropper(ctx, 95, false, mx, my);
        if (!canTrace) return;
        textFit(ctx, "Tracer leading to it", 126, 129, 1f, 178, ink());
        button(ctx, mark.tracer ? "ON" : "OFF", 310, 124, 108, mx, my);
    }

    /** Opens a page to mix any color. Ringed if the color in use was made there. */
    private void dropper(GuiGraphicsExtractor ctx, int y, boolean used, int mx, int my) {
        if (used) box(ctx, DROPPER_X - 2, y - 2, 22, 22, chosen());
        button(ctx, "", DROPPER_X, y, 18, mx, my);
        icon(ctx, DROPPER, DROPPER_X + 4, y + 5, ink());
    }

    private static int swatchX(int i) {
        return 126 + i * 30;
    }

    /** A swatch with every color in it, running from corner to corner. */
    private static void rainbow(GuiGraphicsExtractor ctx, int x, int y, int size) {
        for (int row = 0; row < size; row++) {
            for (int column = 0; column < size; column++) {
                if (Math.min(row, size - 1 - row) < 2 && Math.min(column, size - 1 - column) < 2) continue; // like box's corners
                fill(ctx, x + column, y + row, x + column + 1, y + row + 1,
                        0xFF000000 | Marks.hue((row + column) * 180f / size));
            }
        }
    }

    private void colorClick(int mx, int my) {
        Marks.Mark mark = coloring;
        for (int i = 0; i < Marks.COLORS.length; i++) {
            if (!inside(mx, my, swatchX(i), 64, 20, 20)) continue;
            mark.color = Marks.COLORS[i];
            mark.rainbow = false;
        }
        if (inside(mx, my, 124, 16, 18, 18)) {
            coloring = null;
        } else if (inside(mx, my, DROPPER_X, 95, 18, 18)) {
            boolean outline = module == ESP; // the game's own, which is always solid
            mixer = new ColorMixer(this, coloringName, mark.rgb(), rgb -> {
                mark.color = rgb;
                mark.rainbow = false;
            }, outline ? null : () -> mark.alpha, alpha -> mark.alpha = alpha);
        } else if (inside(mx, my, HUE_X, 96, HUE_W, 16)) {
            draggingColor = true;
            dragColor(mx);
        } else if (inside(mx, my, swatchX(Marks.COLORS.length), 64, 20, 20)) {
            mark.rainbow = true;
        } else if (canTrace && inside(mx, my, 310, 124, 108, 18)) {
            mark.tracer = !mark.tracer;
        }
        Config.save();
    }

    private void dragColor(int mx) {
        Marks.Mark mark = coloring;
        mark.color = Marks.hue(Config.clamp((mx - HUE_X) * 360 / HUE_W, 0, 359));
        mark.rainbow = false;
    }

    /** Whether friends show up, and in which color. */
    private void friendRows(GuiGraphicsExtractor ctx, Marks marks, int mx, int my) {
        textFit(ctx, "Show friends", 126, 121, 1f, 158, ink());
        button(ctx, marks.showFriends ? "ON" : "OFF", 290, 116, 108, mx, my);
        textFit(ctx, "Their color", 126, 145, 1f, 158, ink());
        button(ctx, "", 290, 140, 108, mx, my);
        box(ctx, 294, 143, 22, 12, muted());
        box(ctx, 295, 144, 20, 10, 0xFF000000 | marks.friend.rgb());
        textFit(ctx, "Change", 322, 145, 1f, 70, ink());
    }

    /** A row with a button that opens a list to pick from. */
    private void pickRow(GuiGraphicsExtractor ctx, String label, Picks picks, int y, int mx, int my) {
        textFit(ctx, label, 126, y + 5, 1f, 150, ink());
        button(ctx, "", 290, y, 108, mx, my);
        textFit(ctx, picks.summary(), 296, y + 5, 1f, 84, ink());
        for (int i = 0; i < 4; i++) fill(ctx, 384 + i, y + 7 + i, 391 - i, y + 8 + i, pink()); // down arrow
    }

    private void pick(Picks picks) {
        picked = picks;
        openPicker(true);
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (mixer != null && mixer.isTyping()) {
            mixer.type(input.codepointAsString());
            return true;
        }
        if (befriending) {
            if (input.isAllowedChatCharacter() && !input.codepointAsString().isBlank() && friendName.length() < Friends.NAME_LENGTH) friendName += input.codepointAsString();
            return true;
        }
        if (naming) {
            if (input.isAllowedChatCharacter() && typed.length() < Profiles.NAME_LENGTH) typed += input.codepointAsString();
            return true;
        }
        if (renaming >= 0) {
            if (input.isAllowedChatCharacter() && typed.length() < ModuleList.NAME_LENGTH) typed += input.codepointAsString();
            return true;
        }
        if (typing != null) {
            String c = input.codepointAsString();
            if (typed.length() < 7 && (c.length() == 1 && Character.isDigit(c.charAt(0))
                    || c.equals(".") && !typed.contains("."))) typed += c;
            return true;
        }
        if (settingsOpen && picking) {
            if (coloring == null && input.isAllowedChatCharacter() && search.length() < 24) search(search + input.codepointAsString());
            return true;
        }
        return super.charTyped(input);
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
        if (tab == FRIENDS) {
            friendScrollTo(friendScroll - vertical * 18);
            return true;
        }
        if (tab == 0 && settingsOpen && picking) {
            pickScrollTo(pickScroll - vertical * 18);
            return true;
        }
        if (tab == PROFILES && profile == null) {
            profileScrollTo(profileScroll - vertical * 18);
            return true;
        }
        if (tab == 0 && !settingsOpen) {
            optionsFor = -1;
            scrollTo(scroll - vertical * 18);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private String[] optionNames() {
        String favorite = ModuleList.favorites.contains(optionsFor) ? "Unfavorite" : "Favorite";
        return ModuleList.custom(optionsFor) == null ? new String[] {favorite, "Rename"}
                : new String[] {favorite, "Rename", "Reset name"};
    }

    private int optionsHeight() {
        return optionNames().length * OPTION_H + 4;
    }

    private void openOptions(int module, int mx, int my) {
        optionsFor = module;
        optionsX = Math.min(mx, W - 12 - OPTION_W);
        optionsY = Math.min(my, H - 10 - optionsHeight());
    }

    private void options(GuiGraphicsExtractor ctx, int mx, int my) {
        String[] names = optionNames();
        box(ctx, optionsX - 1, optionsY - 1, OPTION_W + 2, optionsHeight() + 2, chosen());
        box(ctx, optionsX, optionsY, OPTION_W, optionsHeight(), Shade.BUTTON.get());
        for (int i = 0; i < names.length; i++) {
            int y = optionsY + 2 + i * OPTION_H;
            if (inside(mx, my, optionsX, y, OPTION_W, OPTION_H)) box(ctx, optionsX + 2, y, OPTION_W - 4, OPTION_H, Shade.BUTTON_HOVER.get());
            textFit(ctx, names[i], optionsX + 8, y + 5, 1f, OPTION_W - 14, ink());
        }
    }

    private void optionsClick(int mx, int my) {
        int module = optionsFor, picked = (my - optionsY - 2) / OPTION_H;
        if (picked == 0) {
            ModuleList.favorite(module);
        } else if (picked == 1) {
            renaming = module;
            typed = "";
        } else {
            ModuleList.rename(module, "");
            Config.save();
        }
        optionsFor = -1;
    }

    /** The bar is white when off and pink when on. */
    private void moduleRow(GuiGraphicsExtractor ctx, int i, int module, int mx, int my) {
        boolean on = isOn(module), favorite = ModuleList.favorites.contains(module);
        int x = cellX(i), y = cellY(i);
        box(ctx, x, y, CELL_W, CELL_H,
                (inside(mx, my, x, y, CELL_W, CELL_H) ? Shade.ROW_HOVER : Shade.ROW).get());
        box(ctx, x + 5, y + 4, 4, 20, (on ? Shade.ON : Shade.OFF).get());
        int room = CELL_W - (favorite ? 55 : 43);
        if (renaming == module) {
            box(ctx, x + 12, y + 4, room + 6, 20, chosen());
            box(ctx, x + 13, y + 5, room + 4, 18, Shade.FIELD.get());
            textFit(ctx, typed.isEmpty() ? "Type a name" : typed + "_", x + 16, y + 10, 1f, room - 2, typed.isEmpty() ? muted() : ink());
        } else {
            textFit(ctx, moduleName(module), x + 15, y + 9, 1.5f, room, ink());
        }
        if (favorite) icon(ctx, STAR, x + CELL_W - 37, y + 10, Shade.ON.get());
        int gx = x + CELL_W - 23, gy = y + 6;
        box(ctx, gx, gy, 17, 17, inside(mx, my, gx, gy, 17, 17) ? pink() : Shade.GROOVE.get());
        icon(ctx, GEAR, gx + 4, gy + 4, ink());
    }

    private int fitPercent() {
        return (int) (fit() * 100);
    }

    /** The size actually on screen, which a small window can limit. */
    private int shownSize() {
        return Math.min(Config.menuSize, fitPercent());
    }

    private void configTab(GuiGraphicsExtractor ctx, int mx, int my) {
        text(ctx, "Opening animation", 126, 15, 1f, pale());
        if (!Config.openAnimation.equals("instant")) time(ctx, Config.openMs, 10, mx, my);
        animations(ctx, Config.openAnimation, 30, mx, my);
        text(ctx, "Closing animation", 126, 60, 1f, pale());
        if (!Config.closeAnimation.equals("instant")) time(ctx, Config.closeMs, 55, mx, my);
        animations(ctx, Config.closeAnimation, 75, mx, my);

        text(ctx, "Background blur", 126, 105, 1f, pale());
        if (Config.blur && Config.blurFade) time(ctx, Config.blurMs, 100, mx, my);
        option(ctx, "Off", optionX(0), 120, !Config.blur, mx, my);
        option(ctx, "Instant", optionX(1), 120, Config.blur && !Config.blurFade, mx, my);
        option(ctx, "Fade in", optionX(2), 120, Config.blur && Config.blurFade, mx, my);

        check(ctx, "Hide enabled modules", 0, Config.hideEnabled, mx, my);
        check(ctx, "Hide on/off popups", 1, Config.hidePopups, mx, my);
        check(ctx, "Hide status effects", 2, Config.hideEffects, mx, my);
        check(ctx, "No setting limits", 3, Config.noLimits, mx, my);
        textFit(ctx, listening ? "Press a key, or Esc to keep it" : "Key that opens this menu", 126, 213, 1f, 178, pale());
        button(ctx, "", 310, 208, 108, mx, my);
        if (listening) textFit(ctx, "...", 316, 213, 1f, 96, ink());
        else if (takenBy != null) textFit(ctx, "Used by " + takenBy, 316, 213, 1f, 96, ink());
        else keyName(ctx, QualityOfCraft.openKey, 316, 213);
    }

    private static final int CHECK_H = 20;

    private static int checkY(int i) {
        return 152 + i / 2 * 25;
    }

    /** Something to tick, two in a row. */
    private void check(GuiGraphicsExtractor ctx, String label, int i, boolean on, int mx, int my) {
        int x = cellX(i), y = checkY(i);
        box(ctx, x, y, CELL_W, CHECK_H, (inside(mx, my, x, y, CELL_W, CHECK_H) ? Shade.ROW_HOVER : Shade.ROW).get());
        box(ctx, x + 5, y + 5, 10, 10, on ? chosen() : muted());
        box(ctx, x + 6, y + 6, 8, 8, (on ? Shade.ON : Shade.FIELD).get());
        textFit(ctx, label, x + 21, y + 6, 1f, CELL_W - 26, ink());
    }

    private static int optionX(int i) {
        return 124 + i * 100;
    }

    private void animations(GuiGraphicsExtractor ctx, String chosen, int y, int mx, int my) {
        for (int i = 0; i < MenuAnimation.NAMES.length; i++) {
            option(ctx, MenuAnimation.LABELS[i], optionX(i), y, MenuAnimation.NAMES[i].equals(chosen), mx, my);
        }
    }

    /** How long an animation takes, in seconds. */
    private void time(GuiGraphicsExtractor ctx, int ms, int y, int mx, int my) {
        button(ctx, "-", 310, y, 18, mx, my);
        centered(ctx, ms / 1000.0 + "s", 364, y + 5, 66, ink());
        button(ctx, "+", 400, y, 18, mx, my);
    }

    /** Which way a click changes the time shown at this height: -1, 0 or 1 steps. */
    private static int timeStep(int mx, int my, int y) {
        int direction = inside(mx, my, 310, y, 18, 18) ? -1 : inside(mx, my, 400, y, 18, 18) ? 1 : 0;
        return direction * MenuAnimation.STEP_MS;
    }

    /** One of several choices, with a white border when it's the chosen one. */
    private void option(GuiGraphicsExtractor ctx, String label, int x, int y, boolean selected, int mx, int my) {
        box(ctx, x, y, 94, 20, selected ? chosen() : pink());
        int b = selected ? 2 : 1;
        box(ctx, x + b, y + b, 94 - 2 * b, 20 - 2 * b,
                (inside(mx, my, x, y, 94, 20) ? Shade.BUTTON_HOVER : Shade.BUTTON).get());
        centered(ctx, label, x + 47, y + 6, 84, ink());
    }

    private void configClick(int mx, int my) {
        listening = false;
        takenBy = null;
        for (int i = 0; i < MenuAnimation.NAMES.length; i++) { // picking one shows what it looks like
            if (inside(mx, my, optionX(i), 30, 94, 20)) {
                Config.openAnimation = MenuAnimation.NAMES[i];
                animation.open();
            } else if (inside(mx, my, optionX(i), 75, 94, 20)) {
                Config.closeAnimation = MenuAnimation.NAMES[i];
                animation.previewClose();
            }
        }
        if (!Config.openAnimation.equals("instant")) {
            Config.openMs = Config.clampTime(Config.openMs + timeStep(mx, my, 10));
        }
        if (!Config.closeAnimation.equals("instant")) {
            Config.closeMs = Config.clampTime(Config.closeMs + timeStep(mx, my, 55));
        }
        if (Config.blur && Config.blurFade) Config.blurMs = Config.clampTime(Config.blurMs + timeStep(mx, my, 100));
        for (int i = 0; i < 3; i++) {
            if (!inside(mx, my, optionX(i), 120, 94, 20)) continue;
            Config.blur = i > 0;
            Config.blurFade = i == 2;
            if (Config.blurFade) animation.openBlur();
        }
        if (inside(mx, my, 310, 208, 108, 18)) {
            listen(QualityOfCraft.openKey);
        } else if (inside(mx, my, cellX(0), checkY(0), CELL_W, CHECK_H)) {
            Config.hideEnabled = !Config.hideEnabled;
        } else if (inside(mx, my, cellX(1), checkY(1), CELL_W, CHECK_H)) {
            Config.hidePopups = !Config.hidePopups;
        } else if (inside(mx, my, cellX(2), checkY(2), CELL_W, CHECK_H)) {
            Config.hideEffects = !Config.hideEffects;
        } else if (inside(mx, my, cellX(3), checkY(3), CELL_W, CHECK_H)) {
            Config.noLimits = !Config.noLimits;
            Setting.limitAll(); // turning it off brings everything back in range
        }
        Config.save();
    }

    private int friendMax() {
        return Math.max(0, (people().size() + 1) / 2 * FRIEND_ROW - (H - 10 - FRIEND_Y));
    }

    private int friendHandle() {
        int view = H - 10 - FRIEND_Y;
        return Math.max(12, BAR_H * view / (view + friendMax()));
    }

    private void friendScrollTo(double value) {
        friendScroll = (float) Math.max(0, Math.min(friendMax(), value));
    }

    private void dragFriends(double my) {
        int room = BAR_H - friendHandle();
        if (room > 0) friendScrollTo((my - BAR_Y - friendHandle() / 2.0) / room * friendMax());
    }

    private int friendY(int i) {
        return FRIEND_Y + i / 2 * FRIEND_ROW - Math.round(friendScroll);
    }

    /** Your friends first, then whoever else is on the server. */
    private List<String> people() {
        if (people == null) people = new ArrayList<>(Friends.names);
        for (String name : Friends.names) if (!lists(name)) people.add(name);
        Minecraft client = Minecraft.getInstance();
        if (client.getConnection() == null || client.player == null) return people;
        List<String> others = new ArrayList<>();
        for (PlayerInfo entry : client.getConnection().getOnlinePlayers()) {
            String name = entry.getProfile().name();
            // Servers also put things in there that aren't players
            if (name.isBlank() || name.contains(" ") || name.contains("\u00a7") || lists(name)) continue;
            if (!name.equals(client.player.getScoreboardName())) others.add(name);
        }
        others.sort(String.CASE_INSENSITIVE_ORDER);
        people.addAll(others);
        return people;
    }

    private boolean lists(String name) {
        return people.stream().anyMatch(name::equalsIgnoreCase);
    }

    private void friendsTab(GuiGraphicsExtractor ctx, int mx, int my) {
        textFit(ctx, "FRIENDS", 126, 20, 1.25f, 100, ink());
        textFit(ctx, "Kill Aura leaves them alone", 214, 21, 1f, 204, muted());
        box(ctx, 124, 40, 228, 18, befriending ? chosen() : pink());
        box(ctx, 125, 41, 226, 16, Shade.FIELD.get());
        boolean hint = friendName.isEmpty() && !befriending;
        textFit(ctx, hint ? "Type a player's name" : friendName + (befriending ? "_" : ""), 130, 45, 1f, 216, hint ? muted() : ink());
        button(ctx, "Add", 356, 40, 62, mx, my);

        List<String> list = people();
        if (list.isEmpty()) {
            centered(ctx, "No friends yet", 271, 112, 290, ink());
            centered(ctx, "Players on your server show up here too", 271, 128, 290, muted());
            return;
        }
        Minecraft client = Minecraft.getInstance();
        clip(ctx, FRIEND_Y, H - 10);
        int hoverY = my >= FRIEND_Y && my < H - 10 ? my : -1000;
        for (int i = 0; i < list.size(); i++) {
            int x = cellX(i), y = friendY(i);
            if (y + FRIEND_ROW <= FRIEND_Y || y >= H - 10) continue;
            String name = list.get(i);
            boolean friend = Friends.names.contains(name);
            PlayerInfo online = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(name);
            box(ctx, x, y, CELL_W, FRIEND_ROW - 4, (inside(mx, hoverY, x, y, CELL_W, FRIEND_ROW - 4) ? Shade.ROW_HOVER : Shade.ROW).get());
            box(ctx, x + 4, y + 4, 3, 14, (friend ? Shade.ON : Shade.OFF).get()); // like the modules
            if (online != null) PlayerFaceExtractor.extractRenderState(ctx, online.getSkin(), x + 12, y + 5, 12, faded(WHITE));
            else box(ctx, x + 12, y + 5, 12, 12, Shade.GROOVE.get());
            textFit(ctx, name, x + 30, y + 7, 1f, CELL_W - 36, online != null ? ink() : muted());
        }
        ctx.disableScissor();
    }

    private void befriend() {
        if (!friendName.isEmpty() && !Friends.names.contains(friendName)) Friends.toggle(friendName);
        friendName = "";
    }

    private void friendsClick(int mx, int my) {
        befriending = inside(mx, my, 124, 40, 228, 18);
        if (inside(mx, my, 356, 40, 62, 18)) {
            befriending = friendName.isEmpty(); // nothing to add yet, so let you type it
            befriend();
        } else if (inside(mx, my, W - 17, BAR_Y, 9, BAR_H)) {
            draggingFriends = true;
            dragFriends(my);
        } else if (my >= FRIEND_Y && my < H - 10) {
            List<String> list = people();
            for (int i = 0; i < list.size(); i++) {
                if (inside(mx, my, cellX(i), friendY(i), CELL_W, FRIEND_ROW - 4)) Friends.toggle(list.get(i));
            }
        }
    }

    private static int profileMax() {
        return Math.max(0, Profiles.all.size() * PROFILE_ROW - (H - 10 - PROFILE_Y));
    }

    private static int profileHandle() {
        int view = H - 10 - PROFILE_Y;
        return BAR_H * view / (view + profileMax());
    }

    private static void profileScrollTo(double value) {
        profileScroll = (float) Math.max(0, Math.min(profileMax(), value));
    }

    private static void dragProfiles(double my) {
        int room = BAR_H - profileHandle();
        if (room > 0) profileScrollTo((my - BAR_Y - profileHandle() / 2.0) / room * profileMax());
    }

    private static int profileY(int i) {
        return PROFILE_Y + i * PROFILE_ROW - Math.round(profileScroll);
    }

    private void profilesTab(GuiGraphicsExtractor ctx, int mx, int my) {
        textFit(ctx, "PROFILES", 126, 20, 1.25f, 100, ink());
        textFit(ctx, Profiles.all.size() + " of " + Profiles.MAX, 214, 21, 1f, 60, muted());
        if (Profiles.all.size() < Profiles.MAX) button(ctx, "+ New profile", 310, 16, 108, mx, my);
        if (Profiles.all.isEmpty()) {
            centered(ctx, "No profiles yet", 271, 112, 290, ink());
            centered(ctx, "A new one keeps your modules as they are now", 271, 128, 290, muted());
        }
        clip(ctx, PROFILE_Y, H - 10);
        int hoverY = my >= PROFILE_Y && my < H - 10 ? my : -1000;
        for (int i = 0; i < Profiles.all.size(); i++) {
            int y = profileY(i);
            if (y + PROFILE_ROW <= PROFILE_Y || y >= H - 10) continue;
            Profiles.Profile row = Profiles.all.get(i);
            box(ctx, 124, y, 294, 26, (inside(mx, hoverY, 124, y, 294, 26) ? Shade.ROW_HOVER : Shade.ROW).get());
            textFit(ctx, row.name, 131, y + 4, 1f, 154, ink());
            textFit(ctx, row.summary(), 131, y + 16, 0.7f, 154, muted());
            button(ctx, label(row, "Save"), 290, y + 4, 48, mx, hoverY);
            button(ctx, label(row, "Load"), 342, y + 4, 48, mx, hoverY);
            box(ctx, 395, y + 4, 17, 17, inside(mx, hoverY, 395, y + 4, 17, 17) ? pink() : Shade.GROOVE.get());
            icon(ctx, GEAR, 399, y + 8, ink());
        }
        ctx.disableScissor();
    }

    /** One profile's name and what it keeps. */
    private void profilePage(GuiGraphicsExtractor ctx, int mx, int my) {
        button(ctx, "<", 124, 16, 18, mx, my);
        textFit(ctx, "PROFILE SETTINGS", 150, 20, 1.25f, 268, ink());
        text(ctx, "Name", 126, 49, 1f, ink());
        box(ctx, 190, 44, 228, 18, naming ? chosen() : pink());
        box(ctx, 191, 45, 226, 16, Shade.FIELD.get());
        if (naming && typed.isEmpty()) textFit(ctx, "Type a name", 196, 49, 1f, 216, muted());
        else textFit(ctx, naming ? typed + "_" : profile.name, 196, 49, 1f, 216, ink());

        text(ctx, "What this profile keeps", 126, 74, 1f, pale());
        for (Profiles.Part part : Profiles.Part.values()) {
            int y = partY(part);
            textFit(ctx, part == Profiles.Part.MODULES ? "Modules and their settings" : part.label, 126, y + 5, 1f, 178, ink());
            button(ctx, profile.parts.contains(part) ? "ON" : "OFF", 310, y, 108, mx, my);
        }
        button(ctx, label(profile, "Save"), optionX(0), 192, 94, mx, my);
        button(ctx, label(profile, "Load"), optionX(1), 192, 94, mx, my);
        button(ctx, deleting ? "Sure?" : "Delete", optionX(2), 192, 94, mx, my);
        textFit(ctx, "Save updates the profile to how things are now.", 126, 220, 1f, 290, muted());
    }

    private static int partY(Profiles.Part part) {
        return 88 + part.ordinal() * 20;
    }

    /** Asks to be sure, or says for a moment that a button worked. */
    private String label(Profiles.Profile of, String name) {
        if (of == confirming && name.equals("Save")) return "Confirm?";
        boolean recent = of == answered && name.equals(button) && System.nanoTime() - answeredAt < 1_500_000_000L;
        return recent ? answer : name;
    }

    private void useProfile(Profiles.Profile of, String name) {
        if (name.equals("Save") && !of.fresh && of != confirmed) {
            confirming = of; // this would replace what it has
            return;
        }
        of.fresh = false;
        if (name.equals("Save")) {
            answer = Profiles.save(of) ? "Saved" : "Failed";
        } else {
            Profiles.load(of);
            answer = "Loaded";
        }
        answered = of;
        button = name;
        answeredAt = System.nanoTime();
    }

    private void openProfile(Profiles.Profile of) {
        profile = of;
        confirming = null;
        naming = deleting = false;
    }

    private void profilesClick(int mx, int my) {
        if (inside(mx, my, 310, 16, 108, 18)) {
            Profiles.Profile made = Profiles.create();
            if (made == null) return;
            profileScrollTo(profileMax());
            openProfile(made);
            naming = true; // ready to be named
            typed = "";
        } else if (inside(mx, my, W - 17, BAR_Y, 9, BAR_H)) {
            draggingProfiles = true;
            dragProfiles(my);
        } else if (my >= PROFILE_Y && my < H - 10) {
            for (int i = 0; i < Profiles.all.size(); i++) {
                int y = profileY(i);
                if (!inside(mx, my, 124, y, 294, 26)) continue;
                Profiles.Profile row = Profiles.all.get(i);
                if (inside(mx, my, 290, y + 4, 48, 18)) useProfile(row, "Save");
                else if (inside(mx, my, 342, y + 4, 48, 18)) useProfile(row, "Load");
                else openProfile(row);
                return;
            }
        }
    }

    private void profileClick(int mx, int my) {
        boolean sure = deleting;
        deleting = false;
        if (inside(mx, my, 124, 16, 18, 18)) {
            openProfile(null);
        } else if (inside(mx, my, 190, 44, 228, 18)) {
            naming = true;
            typed = profile.name;
        } else if (inside(mx, my, optionX(0), 192, 94, 18)) {
            useProfile(profile, "Save");
        } else if (inside(mx, my, optionX(1), 192, 94, 18)) {
            useProfile(profile, "Load");
        } else if (inside(mx, my, optionX(2), 192, 94, 18)) {
            if (sure) {
                Profiles.delete(profile);
                openProfile(null);
                profileScrollTo(profileScroll);
            } else {
                deleting = true;
            }
        } else {
            for (Profiles.Part part : Profiles.Part.values()) {
                if (inside(mx, my, 310, partY(part), 108, 18)) {
                    Profiles.setPart(profile, part, !profile.parts.contains(part));
                }
            }
        }
    }

    private void themeTab(GuiGraphicsExtractor ctx, int mx, int my) {
        text(ctx, "Font", 126, 15, 1f, pale());
        for (int i = 0; i < Theme.FONTS.length; i++) {
            int x = 124 + (i % 3) * 100, y = 28 + (i / 3) * 24;
            boolean selected = Theme.FONTS[i].equals(Config.font);
            box(ctx, x, y, 94, 20, selected ? chosen() : pink());
            int b = selected ? 2 : 1;
            box(ctx, x + b, y + b, 94 - 2 * b, 20 - 2 * b,
                    (inside(mx, my, x, y, 94, 20) ? Shade.BUTTON_HOVER : Shade.BUTTON).get());
            // each button is written in its own font
            Component label = Theme.apply(Component.literal(Theme.FONT_NAMES[i]), Theme.FONTS[i]);
            ctx.text(font, label, x + (94 - font.width(label)) / 2, y + 6, faded(ink()), Config.legacyMenu);
        }

        // In the middle of the window, so the buttons barely move as it resizes
        textFit(ctx, "Window size", 126, 117, 1f, 70, pale());
        button(ctx, "-", 200, 112, 18, mx, my);
        centered(ctx, shownSize() + "%", 243, 117, 44, ink());
        button(ctx, "+", 268, 112, 18, mx, my);
        button(ctx, "Module display", 310, 112, 108, mx, my);
        if (Config.menuSize >= fitPercent() && fitPercent() < Config.MAX_SIZE) {
            textFit(ctx, "Largest that fits your screen", 126, 136, 1f, 290, muted());
        }

        text(ctx, "Color", 126, 153, 1f, pale());
        for (int i = 0; i < Theme.PRESETS.length; i++) {
            int x = presetX(i), hue = Theme.PRESETS[i];
            boolean gray = hue < 0;
            boolean selected = !Config.themeRainbow && Config.themeCustom < 0 && (gray ? Config.themeGray : !Config.themeGray && Config.themeHue == hue);
            if (selected || inside(mx, my, x, 166, 18, 18)) box(ctx, x - 2, 164, 22, 22, chosen());
            box(ctx, x, 166, 18, 18, Theme.shift(0xFFFF8AE6, gray ? Theme.PINK_HUE : hue, gray));
        }
        int last = presetX(Theme.PRESETS.length);
        if (Config.themeRainbow || inside(mx, my, last, 166, 18, 18)) box(ctx, last - 2, 164, 22, 22, chosen());
        rainbow(ctx, last, 166, 18);
        for (int i = 0; i < HUE_W; i++) { // any color
            fill(ctx, HUE_X + i, HUE_Y, HUE_X + i + 1, HUE_Y + 10,
                    Theme.shift(0xFFFF8AE6, i * 360 / HUE_W, false));
        }
        if (!Config.themeGray && !Config.themeRainbow && Config.themeCustom < 0) {
            int x = HUE_X + Config.themeHue * HUE_W / 360;
            box(ctx, x - 2, HUE_Y - 2, 5, 14, chosen());
        }

        dropper(ctx, HUE_Y - 4, !Config.themeRainbow && Config.themeCustom >= 0, mx, my);

        textFit(ctx, "Dark mode", 126, 221, 1f, 70, pale());
        button(ctx, Config.legacyMenu ? "ON" : "OFF", 200, 216, 60, mx, my);
        button(ctx, "Reset theme", 318, 216, 100, mx, my);
    }

    private static int presetX(int i) {
        return 124 + i * 34;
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
            if (inside(mx, my, presetX(i), 166, 18, 18)) {
                Config.themeRainbow = false;
                Config.themeCustom = -1;
                Config.themeGray = Theme.PRESETS[i] < 0;
                if (!Config.themeGray) Config.themeHue = Theme.PRESETS[i];
                Config.save();
                return;
            }
        }
        if (inside(mx, my, 310, 112, 108, 18)) {
            styling = true;
            return;
        }
        int shown = shownSize();
        if (inside(mx, my, presetX(Theme.PRESETS.length), 166, 18, 18)) {
            Config.themeRainbow = true;
            Config.save();
        } else if (inside(mx, my, HUE_X, HUE_Y - 2, HUE_W, 14)) {
            draggingHue = true;
            pickHue(mx);
        } else if (inside(mx, my, DROPPER_X, HUE_Y - 4, 18, 18)) {
            mixer = new ColorMixer(this, "MENU COLOR", Theme.color(Theme.PINK), rgb -> {
                Config.themeCustom = rgb;
                Config.themeGray = Config.themeRainbow = false;
            }, null, null);
        } else if (inside(mx, my, 200, 112, 18, 18)) {
            Config.menuSize = Config.clamp((shown - 1) / 10 * 10, 60, Config.MAX_SIZE);
            Config.save();
        } else if (inside(mx, my, 268, 112, 18, 18) && shown < fitPercent()) {
            Config.menuSize = Config.clamp((shown / 10 + 1) * 10, 60, Config.MAX_SIZE);
            Config.save();
        } else if (inside(mx, my, 200, 216, 60, 18)) {
            Config.legacyMenu = !Config.legacyMenu;
            Config.save();
        } else if (inside(mx, my, 318, 216, 100, 18)) {
            Config.legacyMenu = false;
            Config.themeHue = Theme.PINK_HUE;
            Config.themeCustom = -1;
            Config.themeGray = Config.themeRainbow = false;
            Config.font = Config.DEFAULT_FONT;
            Config.menuSize = Config.DEFAULT_SIZE;
            Config.resetList();
            Config.save();
        }
    }

    private static final Setting[] LIST_NUMBERS = {Setting.LIST_SIZE, Setting.LIST_TRANSPARENCY, Setting.LIST_BACKGROUND};

    /** How the list of enabled modules looks on your screen. */
    private void stylePage(GuiGraphicsExtractor ctx, int mx, int my) {
        button(ctx, "<", 124, 16, 18, mx, my);
        textFit(ctx, "MODULE DISPLAY", 150, 20, 1.25f, 190, ink());
        button(ctx, "Reset", 362, 16, 56, mx, my);
        for (int i = 0; i < LIST_NUMBERS.length; i++) stepper(ctx, LIST_NUMBERS[i], 40 + i * 21, mx, my);

        textFit(ctx, "Font", 126, 108, 1f, 150, ink());
        button(ctx, "", 290, 103, 108, mx, my);
        int f = java.util.Arrays.asList(Theme.FONTS).indexOf(Config.listFont);
        Component example = Theme.apply(Component.literal(f < 0 ? "Same as menu" : Theme.FONT_NAMES[f]), f < 0 ? Config.font : Config.listFont);
        ctx.text(font, example, 344 - font.width(example) / 2, 108, faded(ink()), Config.legacyMenu);
        textFit(ctx, "Colored bar", 126, 129, 1f, 150, ink());
        button(ctx, Config.listBar ? "ON" : "OFF", 290, 124, 108, mx, my);

        textFit(ctx, "Color", 126, 150, 1f, 150, ink());
        button(ctx, Config.listColor.equals("menu") ? "Same as menu" : "Its own", 290, 145, 108, mx, my);
        for (int i = 0; i < Theme.PRESETS.length; i++) {
            int x = presetX(i), hue = Theme.PRESETS[i];
            if (Config.listColor.equals(listColor(hue)) || inside(mx, my, x, 170, 18, 18)) box(ctx, x - 2, 168, 22, 22, chosen());
            box(ctx, x, 170, 18, 18, Theme.shift(0xFFFF8AE6, hue < 0 ? Theme.PINK_HUE : hue, hue < 0));
        }
        int last = presetX(Theme.PRESETS.length);
        if (Config.listColor.equals("rainbow") || inside(mx, my, last, 170, 18, 18)) box(ctx, last - 2, 168, 22, 22, chosen());
        rainbow(ctx, last, 170, 18);
        for (int i = 0; i < HUE_W; i++) fill(ctx, HUE_X + i, 195, HUE_X + i + 1, 203, Theme.shift(0xFFFF8AE6, i * 360 / HUE_W, false));
        dropper(ctx, 190, Config.listColor.startsWith("#"), mx, my);

        // On something like the sky and grass, so you can tell how see-through it is
        fill(ctx, 124, 212, 418, 226, 0xFF8DB4F2);
        fill(ctx, 124, 226, 418, 240, 0xFF6F9A48);
        clip(ctx, 212, 240);
        EnabledList.preview(ctx, 412, 215);
        ctx.disableScissor();
        text(ctx, "Preview", 131, 215, 1f, WHITE);
    }

    private static String listColor(int preset) {
        return preset < 0 ? "gray" : Integer.toString(preset);
    }

    private void styleClick(int mx, int my) {
        if (steppersClick(LIST_NUMBERS, 40, 21, mx, my)) return;
        if (inside(mx, my, 124, 16, 18, 18)) {
            styling = false;
        } else if (inside(mx, my, 362, 16, 56, 18)) {
            Config.resetList();
        } else if (inside(mx, my, 290, 103, 108, 18)) { // the next one, and after the last the menu's again
            int f = java.util.Arrays.asList(Theme.FONTS).indexOf(Config.listFont) + 1;
            Config.listFont = f == Theme.FONTS.length ? "menu" : Theme.FONTS[f];
        } else if (inside(mx, my, 290, 124, 108, 18)) {
            Config.listBar = !Config.listBar;
        } else if (inside(mx, my, 290, 145, 108, 18)) {
            boolean same = Config.listColor.equals("menu");
            Config.listColor = !same ? "menu" : Config.themeRainbow ? "rainbow" : Config.themeCustom >= 0 ? Config.hex(Config.themeCustom) : listColor(Config.themeGray ? -1 : Config.themeHue);
        } else if (inside(mx, my, presetX(Theme.PRESETS.length), 170, 18, 18)) {
            Config.listColor = "rainbow";
        } else if (inside(mx, my, HUE_X, 193, HUE_W, 12)) {
            draggingListHue = true;
            pickListHue(mx);
        } else if (inside(mx, my, DROPPER_X, 190, 18, 18)) {
            mixer = new ColorMixer(this, "MODULE DISPLAY COLOR", Theme.list(Theme.PINK), rgb -> Config.listColor = Config.hex(rgb),
                    () -> 255 * (100 - Config.listTransparency) / 100,
                    alpha -> Config.listTransparency = Math.min(90, 100 - Math.round(alpha * 100 / 255f)));
            return;
        }
        for (int i = 0; i < Theme.PRESETS.length; i++) {
            if (inside(mx, my, presetX(i), 170, 18, 18)) Config.listColor = listColor(Theme.PRESETS[i]);
        }
        Config.save();
    }

    private void pickListHue(int mx) {
        Config.listColor = Integer.toString(Config.clamp((mx - HUE_X) * 360 / HUE_W, 0, 359));
    }

    private void pickHue(int mx) {
        Config.themeGray = Config.themeRainbow = false;
        Config.themeCustom = -1;
        Config.themeHue = Config.clamp((mx - HUE_X) * 360 / HUE_W, 0, 359);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        if (mixer != null) {
            layout();
            return mixer.drag((int) ((click.x() - left) / scale), (int) ((click.y() - top) / scale));
        }
        if (draggingColor) {
            layout();
            dragColor((int) ((click.x() - left) / scale));
            return true;
        }
        if (draggingPick) {
            layout();
            dragPick((click.y() - top) / scale);
            return true;
        }
        if (draggingFriends) {
            layout();
            dragFriends((click.y() - top) / scale);
            return true;
        }
        if (draggingProfiles) {
            layout();
            dragProfiles((click.y() - top) / scale);
            return true;
        }
        if (draggingScroll) {
            layout();
            dragScroll((click.y() - top) / scale);
            return true;
        }
        if (draggingListHue) {
            layout();
            pickListHue((int) ((click.x() - left) / scale));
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
        if (mixer != null && mixer.release()) return true;
        if (draggingColor) {
            draggingColor = false;
            Config.save();
            return true;
        }
        if (draggingPick) {
            draggingPick = false;
            return true;
        }
        if (draggingFriends) {
            draggingFriends = false;
            return true;
        }
        if (draggingProfiles) {
            draggingProfiles = false;
            return true;
        }
        if (draggingScroll) {
            draggingScroll = false;
            return true;
        }
        if (draggingListHue) {
            draggingListHue = false;
            Config.save();
            return true;
        }
        if (draggingHue) {
            draggingHue = false;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
    }

    static boolean isOn(int module) {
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
            case XRAY: return XRay.active;
            case REACH: return Reach.active;
            case HITBOXES: return Hitboxes.active;
            case AUTO_TOTEM: return AutoTotem.active;
            case KILL_AURA: return KillAura.active;
            case AIM_ASSIST: return AimAssist.active;
            case BLOCK_ESP: return BlockEsp.active;
            case TRACERS: return Tracers.active;
            case ESP: return Esp.active;
            case LONG_JUMP: return LongJump.active;
            case JUMP_POWER: return JumpPower.active;
            case ANTI_HUNGER: return AntiHunger.active;
            case TOGGLE_SNEAK: return ToggleSneak.active;
            case SPECTATE: return Spectate.active;
            case BLINK: return Blink.active;
            default: return Fly.active;
        }
    }

    static void toggle(int module) {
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
            case XRAY: XRay.toggle(); break;
            case REACH: Reach.toggle(); break;
            case HITBOXES: Hitboxes.toggle(); break;
            case AUTO_TOTEM: AutoTotem.toggle(); break;
            case KILL_AURA: KillAura.toggle(); break;
            case AIM_ASSIST: AimAssist.toggle(); break;
            case BLOCK_ESP: BlockEsp.toggle(); break;
            case TRACERS: Tracers.toggle(); break;
            case ESP: Esp.toggle(); break;
            case LONG_JUMP: LongJump.toggle(); break;
            case JUMP_POWER: JumpPower.toggle(); break;
            case ANTI_HUNGER: AntiHunger.toggle(); break;
            case TOGGLE_SNEAK: ToggleSneak.toggle(); break;
            case SPECTATE: Spectate.toggle(); break;
            case BLINK: Blink.toggle(); break;
            default: Fly.toggle(); break;
        }
    }

    static KeyMapping moduleKey(int module) {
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
            case XRAY: return QualityOfCraft.xrayKey;
            case REACH: return QualityOfCraft.reachKey;
            case HITBOXES: return QualityOfCraft.hitboxesKey;
            case AUTO_TOTEM: return QualityOfCraft.autoTotemKey;
            case KILL_AURA: return QualityOfCraft.killAuraKey;
            case AIM_ASSIST: return QualityOfCraft.aimAssistKey;
            case BLOCK_ESP: return QualityOfCraft.blockEspKey;
            case TRACERS: return QualityOfCraft.tracersKey;
            case ESP: return QualityOfCraft.espKey;
            case LONG_JUMP: return QualityOfCraft.longJumpKey;
            case JUMP_POWER: return QualityOfCraft.jumpPowerKey;
            case ANTI_HUNGER: return QualityOfCraft.antiHungerKey;
            case TOGGLE_SNEAK: return QualityOfCraft.toggleSneakKey;
            case SPECTATE: return QualityOfCraft.spectateKey;
            case BLINK: return QualityOfCraft.blinkKey;
            default: return QualityOfCraft.flyKey;
        }
    }

    private void settings(GuiGraphicsExtractor ctx, int mx, int my) {
        button(ctx, "<", 124, 16, 18, mx, my);
        textFit(ctx, moduleName(module) + " SETTINGS", 150, 20, 1.25f, 268, ink());

        if (module == FREECAM) {
            description(ctx, "Fly the camera while you stay still.",
                    "WASD, Space and Shift move, Sprint is faster.", "Click a player to spectate them.");
        } else if (module == SPEED) {
            if (Config.speedAdded) {
                description(ctx, "Move this much faster than normal, in",
                        "blocks per second. Sprinting, potions", "and jumping still count.");
            } else {
                description(ctx, "Move at one fixed speed, in blocks",
                        "per second. Walking is about 4.3,", "sprinting about 5.6.");
            }
            textFit(ctx, "Mode", 126, 97, 1f, 150, ink());
            button(ctx, Config.speedAdded ? "ADDED" : "FLAT", 290, 92, 108, mx, my);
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
        } else if (module == AIR_JUMP) {
            description(ctx, "Tap jump while you're in the air to",
                    "jump again, as often as you like.", "Falls can still hurt.");
        } else if (module == SPEED_MINE) {
            description(ctx, "Mine faster. Servers time your",
                    "breaks themselves, so expect less", "of it away from singleplayer.");
        } else if (module == PACKET_MINE) {
            description(ctx, "MouseButtonEvent blocks, or hold and sweep over",
                    "them, to queue them for mining. They", "go red. MouseButtonEvent a waiting one to drop it.");
        } else if (module == XRAY) {
            description(ctx, "Makes every block invisible except ores.",
                    "Lower the transparency to keep the", "other blocks faintly visible.");
            textFit(ctx, "Show liquids", 126, 121, 1f, 150, ink());
            button(ctx, Config.xrayLiquids ? "ON" : "OFF", 290, 116, 108, mx, my);
        } else if (module == REACH) {
            description(ctx, "Reach further than normal, in blocks.",
                    "Servers allow at most 3 extra to hit", "and 1 to mine or place, so it stops there.");
        } else if (module == HITBOXES) {
            description(ctx, "Your aim still counts a little outside",
                    "the entities you pick, as if they", "were bigger.");
            pickRow(ctx, "Entity whitelist", HITBOX_PICKS, 116, mx, my);
        } else if (module == AUTO_TOTEM) {
            if (Config.totemStrict) {
                description(ctx, "Always holds a totem in your offhand.", "", "");
            } else {
                description(ctx, "Holds a totem in your offhand when your",
                        "health is this low, or could be after", "one of the dangers picked below.");
                option(ctx, "Elytra", optionX(0), 164, Config.totemElytra, mx, my);
                option(ctx, "Fall", optionX(1), 164, Config.totemFall, mx, my);
                option(ctx, "Explosion", optionX(2), 164, Config.totemExplosion, mx, my);
            }
            textFit(ctx, "Mode", 126, 97, 1f, 150, ink());
            button(ctx, Config.totemStrict ? "Strict" : "Smart", 290, 92, 108, mx, my);
        } else if (module == KILL_AURA) {
            description(ctx, "Attacks everything on your lists that's in",
                    "range, all around you, each time your", "weapon is charged. Skips friends and pets.");
            pickRow(ctx, "Target first", AURA_FIRST, 116, mx, my);
            pickRow(ctx, "Entity whitelist", AURA_PICKS, 140, mx, my);
        } else if (module == AIM_ASSIST) {
            description(ctx, "Turns you toward whatever on your list is",
                    "closest to your crosshair, if you can see", "it and it's within this range and angle.");
            pickRow(ctx, "Entity whitelist", AIM_PICKS, 164, mx, my);
        } else if (module == BLOCK_ESP) {
            description(ctx, "Highlights the blocks you pick through",
                    "walls. Each has its own color, and a", "tracer leading to it if you like.");
            pickRow(ctx, "Blocks", BLOCK_PICKS, 92, mx, my);
        } else if (module == TRACERS) {
            description(ctx, "Draws a line from your crosshair to the",
                    "entities you pick, each in its own color.", "");
            pickRow(ctx, "Entities", TRACER_PICKS, 92, mx, my);
            friendRows(ctx, Tracers.marks, mx, my);
        } else if (module == ESP) {
            description(ctx, "Outlines the entities you pick, even",
                    "through walls, each in its own color.", "");
            pickRow(ctx, "Entities", ESP_PICKS, 92, mx, my);
            friendRows(ctx, Esp.marks, mx, my);
        } else if (module == LONG_JUMP) {
            description(ctx, "Jump this many times farther than normal.",
                    "Servers allow about 10 blocks a tick, so", "very long jumps come out shorter there.");
        } else if (module == JUMP_POWER) {
            description(ctx, "Jump this many times higher than normal.",
                    "Falls still hurt, so turn on No Fall", "Damage for the big ones.");
        } else if (module == SPECTATE) {
            description(ctx, "See what the players around you see.",
                    "With F5 you can look around them.", "Esc or Ctrl gets you back.");
            textFit(ctx, "Stop if you take damage", 126, 97, 1f, 158, ink());
            button(ctx, Config.spectateStop ? "ON" : "OFF", 290, 92, 108, mx, my);
            keyRow(ctx, "Previous player", QualityOfCraft.spectatePreviousKey, 116, mx, my);
            keyRow(ctx, "Next player", QualityOfCraft.spectateNextKey, 140, mx, my);
        } else if (module == BLINK) {
            description(ctx, "The server doesn't see you move until you",
                    "turn this off. Then it quickly gets all of", "it, as if you had a lag spike.");
        } else if (module == TOGGLE_SNEAK) {
            description(ctx, "Always sneak, even in menus and Freecam.",
                    "Flying and swimming stay normal, and it", "pauses while you ride something.");
        } else if (module == ANTI_HUNGER) {
            description(ctx, "Lose hunger slower by not telling the",
                    "server about these. Healing, fighting", "and mining still make you hungry.");
            textFit(ctx, "Hide sprinting", 126, 97, 1f, 150, ink());
            button(ctx, Config.hungerSprint ? "ON" : "OFF", 290, 92, 108, mx, my);
            textFit(ctx, "Hide touching ground", 126, 121, 1f, 150, ink());
            button(ctx, Config.hungerGround ? "ON" : "OFF", 290, 116, 108, mx, my);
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
            textFit(ctx, "Instant fly", 126, 121, 1f, 150, ink());
            button(ctx, Config.flyInstant ? "ON" : "OFF", 290, 116, 108, mx, my);
            textFit(ctx, "Legacy fly", 126, 145, 1f, 150, ink());
            button(ctx, Config.flyLegacy ? "ON" : "OFF", 290, 140, 108, mx, my);
        }

        Setting[] numbers = numbers(module);
        for (int i = 0; i < numbers.length; i++) stepper(ctx, numbers[i], numbersY() + i * 24, mx, my);

        int ky = keyY();
        keyRow(ctx, "Keybind", moduleKey(module), ky, mx, my);
        if (listening) textFit(ctx, "Esc removes the keybind", 126, ky + 25, 1f, 290, muted());
    }

    /** A button showing a key, which you click to pick another. */
    private void keyRow(GuiGraphicsExtractor ctx, String label, KeyMapping key, int y, int mx, int my) {
        textFit(ctx, label, 126, y + 5, 1f, 158, ink());
        button(ctx, "", 290, y, 108, mx, my);
        if (listening && rebinding == key) textFit(ctx, "Press a key...", 296, y + 5, 1f, 98, ink());
        else keyName(ctx, key, 296, y + 5);
    }

    private void listen(KeyMapping key) {
        listening = true;
        rebinding = key;
    }

    private void keyName(GuiGraphicsExtractor ctx, KeyMapping key, int x, int y) {
        Component name = Theme.apply(key.getTranslatedKeyMessage().copy(), Config.font);
        ctx.text(font, name, x, y, faded(ink()), Config.legacyMenu);
    }

    private void description(GuiGraphicsExtractor ctx, String a, String b, String c) {
        textFit(ctx, a, 126, 44, 1f, 290, pale());
        textFit(ctx, b, 126, 56, 1f, 290, pale());
        textFit(ctx, c, 126, 68, 1f, 290, pale());
    }

    /** The numbers a module lets you change, from the top row down. */
    private static Setting[] numbers(int module) {
        switch (module) {
            case FREECAM: return new Setting[] {Setting.FREECAM_SPEED, Setting.FREECAM_SPRINT};
            case SPEED: return new Setting[] {Config.speedAdded ? Setting.ADDED_SPEED : Setting.SPEED};
            case FLY: return new Setting[] {Setting.FLY_SPEED};
            case CRITICAL: return new Setting[] {Setting.CRIT_CHANCE};
            case SPEED_MINE: return new Setting[] {Setting.MINE_SPEED};
            case XRAY: return new Setting[] {Setting.XRAY_TRANSPARENCY};
            case REACH: return new Setting[] {Setting.ENTITY_REACH, Setting.BLOCK_REACH};
            case HITBOXES: return new Setting[] {Setting.HITBOX_SCALE};
            case KILL_AURA: return new Setting[] {Setting.AURA_TARGETS};
            case AIM_ASSIST: return new Setting[] {Setting.AIM_STRENGTH, Setting.AIM_RANGE, Setting.AIM_ANGLE};
            case LONG_JUMP: return new Setting[] {Setting.LONG_JUMP};
            case JUMP_POWER: return new Setting[] {Setting.JUMP_POWER};
            case AUTO_TOTEM: return Config.totemStrict ? new Setting[] {Setting.TOTEM_DELAY}
                    : new Setting[] {Setting.TOTEM_DELAY, Setting.TOTEM_HEALTH};
            default: return new Setting[0];
        }
    }

    /** Minus and plus, with the number between them. MouseButtonEvent the number to type one. */
    private void stepper(GuiGraphicsExtractor ctx, Setting setting, int y, int mx, int my) {
        textFit(ctx, setting.label, 126, y + 5, 1f, 150, ink());
        button(ctx, "-", 290, y, 18, mx, my);
        boolean editing = typing == setting;
        if (editing || inside(mx, my, 311, y, 66, 18)) {
            box(ctx, 311, y, 66, 18, editing ? chosen() : muted());
            box(ctx, 312, y + 1, 64, 16, Shade.FIELD.get());
        }
        centered(ctx, editing ? typed + "_" : setting.shown(), 344, y + 5, 58, ink());
        button(ctx, "+", 380, y, 18, mx, my);
    }

    private void change(Setting setting, double value) {
        double before = setting.get();
        setting.set(value);
        if (setting == Setting.XRAY_TRANSPARENCY && XRay.active && setting.get() != before) XRay.rebuild();
        Config.save();
    }

    /** Uses the number or name being typed, if there is one. */
    private void finishTyping() {
        if (naming) {
            naming = false;
            Profiles.rename(profile, typed);
        }
        if (renaming >= 0) {
            if (!typed.isBlank()) ModuleList.rename(renaming, typed); // or it keeps the one it had
            renaming = -1;
            Config.save();
        }
        Setting setting = typing;
        typing = null;
        if (setting == null) return;
        try {
            change(setting, Double.parseDouble(typed));
        } catch (NumberFormatException e) {
            // Nothing usable was typed, so leave it as it was
        }
    }

    void button(GuiGraphicsExtractor ctx, String label, int x, int y, int w, int mx, int my) {
        box(ctx, x, y, w, 18, pink());
        box(ctx, x + 1, y + 1, w - 2, 16, (inside(mx, my, x, y, w, 18) ? Shade.BUTTON_HOVER : Shade.BUTTON).get());
        centered(ctx, label, x + w / 2, y + 5, w - 4, ink());
    }

    /** Whether you clicked one of these numbers, or the buttons next to it. */
    private boolean steppersClick(Setting[] numbers, int top, int apart, int mx, int my) {
        for (int i = 0; i < numbers.length; i++) {
            Setting setting = numbers[i];
            int y = top + i * apart;
            if (inside(mx, my, 290, y, 18, 18)) {
                change(setting, setting.get() - setting.step);
            } else if (inside(mx, my, 380, y, 18, 18)) {
                change(setting, setting.get() + setting.step);
            } else if (inside(mx, my, 311, y, 66, 18)) {
                typing = setting;
                typed = "";
            } else {
                continue;
            }
            return true;
        }
        return false;
    }

    private void settingsClick(int mx, int my) {
        listening = false;
        if (steppersClick(numbers(module), numbersY(), 24, mx, my)) return;
        if (inside(mx, my, 124, 16, 18, 18)) {
            settingsOpen = false;
        } else if (module == SPEED && inside(mx, my, 290, 92, 108, 18)) {
            Config.speedAdded = !Config.speedAdded;
            Config.save();
        } else if (module == AUTO_TOTEM && inside(mx, my, 290, 92, 108, 18)) {
            Config.totemStrict = !Config.totemStrict;
            Config.save();
        } else if (module == AUTO_TOTEM && !Config.totemStrict && my >= 164 && my < 184) {
            if (inside(mx, my, optionX(0), 164, 94, 20)) Config.totemElytra = !Config.totemElytra;
            if (inside(mx, my, optionX(1), 164, 94, 20)) Config.totemFall = !Config.totemFall;
            if (inside(mx, my, optionX(2), 164, 94, 20)) Config.totemExplosion = !Config.totemExplosion;
            Config.save();
        } else if (module == XRAY && inside(mx, my, 290, 116, 108, 18)) {
            Config.xrayLiquids = !Config.xrayLiquids;
            Config.save();
            if (XRay.active) XRay.rebuild();
        } else if (module == SPECTATE && inside(mx, my, 290, 92, 108, 18)) {
            Config.spectateStop = !Config.spectateStop;
            Config.save();
        } else if (module == ANTI_HUNGER && inside(mx, my, 290, 92, 108, 18)) {
            Config.hungerSprint = !Config.hungerSprint;
            Config.save();
        } else if (module == ANTI_HUNGER && inside(mx, my, 290, 116, 108, 18)) {
            Config.hungerGround = !Config.hungerGround;
            Config.save();
        } else if (module == HITBOXES && inside(mx, my, 290, 116, 108, 18)) {
            pick(HITBOX_PICKS);
        } else if (module >= BLOCK_ESP && module <= ESP && inside(mx, my, 290, 92, 108, 18)) {
            pick(module == BLOCK_ESP ? BLOCK_PICKS : module == TRACERS ? TRACER_PICKS : ESP_PICKS);
        } else if ((module == ESP || module == TRACERS) && inside(mx, my, 290, 116, 108, 18)) {
            Marks marks = module == ESP ? Esp.marks : Tracers.marks;
            marks.showFriends = !marks.showFriends;
            Config.save();
        } else if ((module == ESP || module == TRACERS) && inside(mx, my, 290, 140, 108, 18)) {
            color((module == ESP ? Esp.marks : Tracers.marks).friend, "Friends", false);
        } else if (module == KILL_AURA && inside(mx, my, 290, 116, 108, 18)) {
            pick(AURA_FIRST);
        } else if (module == KILL_AURA && inside(mx, my, 290, 140, 108, 18)) {
            pick(AURA_PICKS);
        } else if (module == AIM_ASSIST && inside(mx, my, 290, 164, 108, 18)) {
            pick(AIM_PICKS);
        } else if (module == FLY && inside(mx, my, 290, 116, 108, 18)) {
            Config.flyInstant = !Config.flyInstant;
            Fly.restart();
            Config.save();
        } else if (module == FLY && inside(mx, my, 290, 140, 108, 18)) {
            Config.flyLegacy = !Config.flyLegacy;
            Fly.restart();
            Config.save();
        } else if (module == SPECTATE && inside(mx, my, 290, 116, 108, 18)) {
            listen(QualityOfCraft.spectatePreviousKey);
        } else if (module == SPECTATE && inside(mx, my, 290, 140, 108, 18)) {
            listen(QualityOfCraft.spectateNextKey);
        } else if (inside(mx, my, 290, keyY(), 108, 18)) {
            listen(moduleKey(module));
        }
    }

    /** The mode of Auto Totem and Speed comes before their numbers. */
    private int numbersY() {
        return module == AUTO_TOTEM || module == SPEED ? 116 : 92;
    }

    /** Some have extra rows, so their keybind sits lower. */
    private int keyY() {
        if (module == AUTO_TOTEM && !Config.totemStrict || module == AIM_ASSIST) return 194;
        return module == FLY || module == KILL_AURA || module == SPECTATE || module == ESP || module == TRACERS ? 170 : 145;
    }

    private void bind(KeyEvent key) {
        listening = false;
        if (rebinding == QualityOfCraft.openKey) {
            if (key.key() == InputConstants.KEY_ESCAPE) return; // Esc: the menu always needs a key
            for (int i = 0; i < MODULE_COUNT; i++) {
                if (!moduleKey(i).matches(key)) continue;
                takenBy = moduleName(i);
                return;
            }
        } else if (QualityOfCraft.openKey.matches(key)) {
            return; // keep the menu key free
        }
        rebinding.setKey(key.key() == InputConstants.KEY_ESCAPE ? InputConstants.UNKNOWN : InputConstants.getKey(key)); // Esc removes it
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (animation.isClosing()) return true;
        animation.endPreview();
        finishTyping(); // clicking anywhere else keeps what you typed
        if (click.button() == InputConstants.MOUSE_BUTTON_RIGHT && tab == 0 && !settingsOpen) {
            layout();
            int mx = (int) ((click.x() - left) / scale), my = (int) ((click.y() - top) / scale);
            optionsFor = -1;
            finishTyping();
            List<Integer> order = ModuleList.order();
            for (int i = 0; inList(my) && i < order.size(); i++) {
                if (inside(mx, my, cellX(i), cellY(i), CELL_W, CELL_H)) openOptions(order.get(i), mx, my);
            }
            return true;
        }
        if (click.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            confirmed = confirming; // clicking anything else cancels it
            confirming = null;
            layout();
            double sx = click.x(), sy = click.y();
            if (sx >= 4 && sx <= 22 && sy >= 4 && sy <= 31) {
                if (mixer != null) {
                    mixer = null;
                } else if (settingsOpen && coloring != null) {
                    coloring = null;
                } else if (settingsOpen && picking) {
                    openPicker(false);
                } else if (settingsOpen) {
                    settingsOpen = false;
                    listening = false;
                } else if (tab == PROFILES && profile != null) {
                    openProfile(null);
                } else if (tab == THEME && styling) {
                    styling = false;
                } else {
                    onClose();
                }
                return true;
            }
            int mx = (int) ((sx - left) / scale);
            int my = (int) ((sy - top) / scale);
            if (optionsFor >= 0) { // picks one of them, or closes them
                if (inside(mx, my, optionsX, optionsY + 2, OPTION_W, optionsHeight() - 4)) optionsClick(mx, my);
                optionsFor = -1;
                return true;
            }
            for (int i = 0; i < TABS.length; i++) {
                if (inside(mx, my, 8, tabY(i), 100, 23)) {
                    tab = i;
                    mixer = null;
                    styling = false;
                    people = null;
                    befriending = false;
                    friendName = "";
                    friendScroll = 0;
                    openPicker(false);
                    openProfile(null);
                    settingsOpen = false;
                    listening = false;
                    takenBy = null;
                    return true;
                }
            }
            if (mixer != null) {
                if (!mixer.click(mx, my)) mixer = null;
                return true;
            }
            if (tab == CONFIG) {
                configClick(mx, my);
                return true;
            }
            if (tab == FRIENDS) {
                friendsClick(mx, my);
                return true;
            }
            if (tab == PROFILES) {
                if (profile != null) profileClick(mx, my);
                else profilesClick(mx, my);
                return true;
            }
            if (tab == THEME) {
                if (styling) styleClick(mx, my);
                else themeClick(mx, my);
                return true;
            }
            if (tab == 0 && settingsOpen) {
                if (coloring != null) colorClick(mx, my);
                else if (picking) pickerClick(mx, my);
                else settingsClick(mx, my);
                return true;
            }
            if (tab == 0 && inside(mx, my, W - 17, BAR_Y, 9, BAR_H)) {
                draggingScroll = true;
                dragScroll(my);
                return true;
            }
            List<Integer> order = ModuleList.order();
            for (int i = 0; tab == 0 && inList(my) && i < order.size(); i++) {
                int x = cellX(i), y = cellY(i);
                if (inside(mx, my, x + CELL_W - 23, y + 6, 17, 17)) {
                    module = order.get(i);
                    settingsOpen = true;
                    return true;
                }
                if (inside(mx, my, x, y, CELL_W, CELL_H)) {
                    toggle(order.get(i));
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyEvent key) {
        if (animation.isClosing()) return true;
        animation.endPreview();
        if (listening) {
            bind(key);
            return true;
        }
        if (mixer != null && mixer.isTyping()) {
            if (key.key() == InputConstants.KEY_RETURN || key.key() == InputConstants.KEY_NUMPADENTER) mixer.finishTyping(); // either Enter key
            if (key.key() == InputConstants.KEY_ESCAPE) mixer.cancelTyping(); // Esc
            if (key.key() == InputConstants.KEY_BACKSPACE) mixer.backspace(); // Backspace
            return true;
        }
        if (mixer != null && key.key() == InputConstants.KEY_ESCAPE) { // Esc goes back
            mixer = null;
            return true;
        }
        if (befriending) {
            if (key.key() == InputConstants.KEY_RETURN || key.key() == InputConstants.KEY_NUMPADENTER) befriend(); // either Enter key, ready for another
            if (key.key() == InputConstants.KEY_ESCAPE) befriending = false; // Esc
            if (key.key() == InputConstants.KEY_BACKSPACE && !friendName.isEmpty()) friendName = friendName.substring(0, friendName.length() - 1); // Backspace
            return true;
        }
        if (naming || renaming >= 0) {
            if (key.key() == InputConstants.KEY_RETURN || key.key() == InputConstants.KEY_NUMPADENTER) finishTyping(); // either Enter key
            if (key.key() == InputConstants.KEY_ESCAPE) { // Esc
                naming = false;
                renaming = -1;
            }
            if (key.key() == InputConstants.KEY_BACKSPACE && !typed.isEmpty()) typed = typed.substring(0, typed.length() - 1); // Backspace
            return true;
        }
        if (tab == PROFILES && profile != null && key.key() == InputConstants.KEY_ESCAPE) { // Esc goes back to the list
            openProfile(null);
            return true;
        }
        if (typing != null) {
            if (key.key() == InputConstants.KEY_RETURN || key.key() == InputConstants.KEY_NUMPADENTER) finishTyping(); // either Enter key
            if (key.key() == InputConstants.KEY_ESCAPE) typing = null; // Esc
            if (key.key() == InputConstants.KEY_BACKSPACE && !typed.isEmpty()) typed = typed.substring(0, typed.length() - 1); // Backspace
            return true;
        }
        if (optionsFor >= 0 && key.key() == InputConstants.KEY_ESCAPE) { // Esc
            optionsFor = -1;
            return true;
        }
        if (tab == THEME && styling && typing == null && key.key() == InputConstants.KEY_ESCAPE) { // Esc goes back to the rest of the theme
            styling = false;
            return true;
        }
        if (settingsOpen && coloring != null) {
            if (key.key() == InputConstants.KEY_ESCAPE) coloring = null; // Esc goes back
            return true;
        }
        if (settingsOpen && picking) {
            if (key.key() == InputConstants.KEY_ESCAPE) openPicker(false); // Esc
            if (key.key() == InputConstants.KEY_BACKSPACE && !search.isEmpty()) { // Backspace
                search(search.substring(0, search.length() - 1));
            }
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

    static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static int faded(int color) {
        return alpha >= 1 ? color : (int) ((color >>> 24) * alpha) << 24 | color & 0xFFFFFF;
    }

    static void fill(GuiGraphicsExtractor ctx, int x1, int y1, int x2, int y2, int color) {
        ctx.fill(x1, y1, x2, y2, faded(color));
    }

    /** Rectangle with the corner pixels cut off. */
    static void box(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int color) {
        int r = Math.min(2, Math.min(w, h) / 3);
        fill(ctx, x + r, y, x + w - r, y + h, color);
        fill(ctx, x, y + r, x + r, y + h - r, color);
        fill(ctx, x + w - r, y + r, x + w, y + h - r, color);
    }

    private static void frame(GuiGraphicsExtractor ctx, int x, int y, int w, int h, int size, int color) {
        fill(ctx, x + size, y, x + w - size, y + size, color);
        fill(ctx, x + size, y + h - size, x + w - size, y + h, color);
        fill(ctx, x, y + size, x + size, y + h - size, color);
        fill(ctx, x + w - size, y + size, x + w, y + h - size, color);
    }

    private static void icon(GuiGraphicsExtractor ctx, String[] rows, int x, int y, int color) {
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == '#') fill(ctx, x + c, y + r, x + c + 1, y + r + 1, color);
            }
        }
    }

    void text(GuiGraphicsExtractor ctx, String s, int x, int y, float size, int color) {
        ctx.pose().pushMatrix();
        ctx.pose().translate(x, y);
        ctx.pose().scale(size, size);
        ctx.text(font, Theme.text(s), 0, 0, faded(color), Config.legacyMenu); // shadows only suit light text
        ctx.pose().popMatrix();
    }

    /** Component that shrinks if the chosen font makes it wider than maxWidth. */
    void textFit(GuiGraphicsExtractor ctx, String s, int x, int y, float size, int maxWidth, int color) {
        int w = font.width(Theme.text(s));
        text(ctx, s, x, y, w * size > maxWidth ? (float) maxWidth / w : size, color);
    }

    void centered(GuiGraphicsExtractor ctx, String s, int cx, int y, int maxWidth, int color) {
        int w = Math.min(maxWidth, font.width(Theme.text(s)));
        textFit(ctx, s, cx - w / 2, y, 1f, maxWidth, color);
    }
}
