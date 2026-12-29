package com.qualityofcraft;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

/** Plays through every module in the real game, in singleplayer and on a dedicated server. */
public class PlayTest implements FabricClientGameTest {
    private static final int W = InputConstants.KEY_W, SPACE = InputConstants.KEY_SPACE, G = InputConstants.KEY_G;
    private static final int MENU = InputConstants.KEY_GRAVE, ESC = InputConstants.KEY_ESCAPE, LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private final List<String> failures = new ArrayList<>();
    private ClientGameTestContext game;
    private TestInput input;
    private TestServerContext server;
    private String where = "";

    private void check(String name, boolean ok, Object detail) {
        System.out.println("@@QOC " + (ok ? "PASS " : "FAIL ") + where + name + " (" + detail + ")");
        if (!ok) failures.add(where + name + " (" + detail + ")");
    }

    // A commit message with "[play: hitboxes, menu]" runs only the sections whose names contain those words
    private static final java.util.regex.Matcher ONLY = java.util.regex.Pattern.compile("\\[play: ([^\\]]+)]")
            .matcher(String.valueOf(System.getenv("COMMIT")));
    private static final String[] WANTED = ONLY.find() ? ONLY.group(1).split(", *") : new String[] {""};

    private void section(String name, Runnable test) {
        boolean wanted = false;
        for (String word : WANTED) wanted |= name.contains(word);
        if (!wanted) return;
        try {
            test.run();
        } catch (Throwable e) {
            check(name + " crashed", false, e);
            e.printStackTrace();
        }
        game.runOnClient(mc -> allOff());
        for (int key : new int[] {SPACE, W}) input.releaseKey(key);
        input.releaseMouse(LEFT);
    }

    private static void allOff() {
        if (Fly.active) Fly.toggle();
        if (Freecam.active || Freecam.waiting) Freecam.toggle();
        if (PacketMine.active) PacketMine.toggle();
        Spectate.disable();
        Speed.active = AutoStep.active = Jesus.active = NoFallDamage.active = false;
        AutoSwing.active = Critical.active = AirJump.active = SpeedMine.active = false;
        if (XRay.active) XRay.toggle();
        Reach.active = Hitboxes.active = AutoTotem.active = KillAura.active = false;
        BlockEsp.active = Tracers.active = Esp.active = false;
        LongJump.active = JumpPower.active = AntiHunger.active = ToggleSneak.active = false;
        Config.longJump = Config.jumpPower = 2;
        Config.auraTargets = 1;
        Config.flyLegacy = false;
        Config.critChance = 100;
    }

    private <T> T me(Function<LocalPlayer, T> f) {
        return game.computeOnClient(mc -> f.apply(mc.player));
    }

    private <T> T serverMe(Function<ServerPlayer, T> f) {
        return server.computeOnServer(s -> f.apply(s.getPlayerList().getPlayers().get(0)));
    }

    private void on(Runnable action) {
        game.runOnClient(mc -> action.run());
    }

    private void run(String... commands) {
        for (String c : commands) server.runCommand(c);
        game.waitTicks(4);
    }

    private void look(float yaw, float pitch) {
        game.runOnClient(mc -> {
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
        });
        game.waitTicks(3);
    }

    /** A clean spot in the sky to test on: a stone floor at y=99, feet at y=100. */
    private void arena() {
        run("gamemode survival @a", "fill -12 99 -12 12 99 12 stone", "fill -12 100 -12 12 110 12 air",
                "kill @e[type=!player]", "effect give @a instant_health 1 20 true", "tp @a 0.5 100 0.5 0 0", "clear @a");
        game.waitTicks(15);
    }

    /** For Alice and bob: whether Kill Aura would hit them, and what color ESP and Tracers show them in. */
    private String friendly() {
        return game.computeOnClient(mc -> {
            StringBuilder got = new StringBuilder();
            for (int i = 0; i < 2; i++) {
                var fake = mc.level.getEntity(1_000_000 + i);
                Marks.Mark tracer = Tracers.marks.of(fake);
                got.append(fake.getScoreboardName()).append(' ').append(KillAura.fair(mc.player, fake)).append(' ');
                if (Esp.active) got.append(Integer.toHexString(Esp.color(fake))).append(' ');
                got.append(Integer.toHexString(tracer.rgb())).append(' ');
            }
            return got.toString();
        });
    }

    /** How many degrees off the husk's middle you're aiming, to the side. */
    private double[] aim() {
        return new double[] {me(p -> Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot() + 45)))};
    }

    /** Waits for Aim Assist to get there: where you're aiming then, and how many ticks it took. */
    private double[] assisted() {
        int ticks = 0;
        while (ticks < 400 && aim()[0] > 1) {
            game.waitTick();
            ticks++;
        }
        game.waitTicks(2);
        return new double[] {aim()[0], ticks};
    }

    /** Blocks per second while walking or sprinting in a straight line. */
    private double pace(boolean sprint) {
        arena();
        run("tp @a 0.5 100 -11 0 0");
        game.waitTicks(5);
        if (sprint) input.holdKey(InputConstants.KEY_LCONTROL);
        input.holdKey(W);
        game.waitTicks(15);
        double z = me(p -> p.getZ());
        game.waitTicks(20);
        double moved = me(p -> p.getZ()) - z;
        input.releaseKey(W);
        if (sprint) input.releaseKey(InputConstants.KEY_LCONTROL);
        game.waitTicks(5);
        return moved;
    }

    private float health() {
        return serverMe(LivingEntity::getHealth);
    }

    private float drop(int height) {
        run("tp @a 0.5 " + (100 + height) + " 0.5");
        for (int i = 0; i < 200 && serverMe(p -> p.getY()) > 100.95; i++) {
            game.waitTick();
        }
        for (int i = 0; i < 10; i++) {
            game.waitTick();
        }
        return health();
    }

    private float pigDamage(Runnable hit) {
        return pigDamage(2.3, hit);
    }

    private float pigDamage(double z, Runnable hit) {
        run("kill @e[type=pig]", "summon pig 0.5 100 " + z + " {NoAI:1b,Silent:1b,Health:10f}");
        look(0, 35);
        game.waitTicks(15);
        hit.run();
        game.waitTicks(4);
        return 10 - server.computeOnServer(s -> {
            List<LivingEntity> pigs = s.overworld().getEntitiesOfClass(LivingEntity.class,
                    new AABB(-5, 95, -5, 5, 105, 5), e -> !(e instanceof ServerPlayer));
            return pigs.isEmpty() ? 0f : pigs.get(0).getHealth();
        });
    }

    private boolean airAt(int x, int y, int z) {
        return server.computeOnServer(s -> s.overworld().getBlockState(new BlockPos(x, y, z)).isAir());
    }

    private void clickGui(double x, double y) {
        clickGui(x, y, LEFT);
    }

    private void clickGui(double x, double y, int button) {
        double scale = game.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        input.setCursorPos(x * scale, y * scale);
        game.waitTick();
        input.pressMouse(button);
        game.waitTick();
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        game = context;
        input = context.getInput();
        keepAwake();
        System.out.println("@@QOC keys G=" + G + " W=" + W + " ~=" + MENU + " esc=" + ESC + " left=" + LEFT + " f8=" + InputConstants.KEY_F8 + " none=" + InputConstants.UNKNOWN.getValue());
        where = "menu: ";
        section("title screen", this::titleScreen);
        where = "singleplayer: ";
        try (var world = context.worldBuilder().create()) {
            server = world.getServer();
            game.waitTicks(60);
            modules(false);
            newModules(false);
            section("config tab", this::configTab);
            section("limits", this::limits);
            section("new version", () -> {
                String page = "<script src='/three-v9.9.9.js'></script><!-- v8.0.0 --><p>For v1.21.11 and Minecraft version 26.4.1</p>"
                        + "<a href='#'>Pre-Release 3 1.21.11 v5.0.0</a> <h2>Version <b>1.2.1</b></h2> <a href='quality-of-craft-1.3.2-mc26.4.jar'>get</a>";
                String found = java.util.Arrays.toString(Updates.newest(page));
                check("finds the newest version on a page", found.equals("[1, 3, 2]") && Updates.newest("<p>For Minecraft v26.4.1</p>") == null
                        && java.util.Arrays.toString(Updates.newest("{ version :  v1.4 , x")).equals("[1, 4, 0]"), found);
                int[] v = {1, 3, 1};
                check("knows which is newer", Updates.isNewer(v, "1.3.0") && Updates.isNewer(v, "1.2.9-pre.3") && Updates.isNewer(v, "1.3.1-pre.3")
                        && !Updates.isNewer(v, "1.3.1") && !Updates.isNewer(v, "1.4.0-pre.4") && !Updates.isNewer(v, "1.10.0"), "");
                game.waitTicks(60);
                check("nothing newer than this one", !Updates.available, "");
                Updates.check("1.2.0"); // as if this were an old one, asking the real places
                for (int i = 0; i < 40 && !Updates.available; i++) game.waitTicks(20);
                check("an old version hears about the new one", Updates.available, "");
                on(() -> Updates.available = false);
            });
            section("menu key", () -> {
                input.pressKey(MENU);
                game.waitTicks(2);
                clickMenu(50, 75);
                clickMenu(364, 219);
                game.takeScreenshot("menu-key-listening");
                input.pressKey(G); // Speed's
                game.waitTicks(1);
                game.takeScreenshot("menu-key-taken");
                boolean taken = game.computeOnClient(mc -> QualityOfCraft.openKey.saveString()).equals("key.keyboard.grave.accent");
                clickMenu(364, 219);
                input.pressKey(ESC);
                game.waitTicks(1);
                boolean kept = game.computeOnClient(mc -> ScreenAccess.get(mc) instanceof MenuScreen
                        && QualityOfCraft.openKey.saveString().equals("key.keyboard.grave.accent"));
                clickMenu(364, 219);
                input.pressKey(InputConstants.KEY_M);
                game.waitTicks(1);
                game.takeScreenshot("menu-key-new");
                clickMenu(50, 47);
                game.takeScreenshot("dark-mode");
                input.pressKey(InputConstants.KEY_M);
                game.waitTicks(2);
                boolean closes = game.computeOnClient(mc -> ScreenAccess.get(mc) == null);
                input.pressKey(MENU);
                game.waitTicks(2);
                boolean old = game.computeOnClient(mc -> ScreenAccess.get(mc) == null);
                input.pressKey(InputConstants.KEY_M);
                game.waitTicks(2);
                boolean opens = game.computeOnClient(mc -> ScreenAccess.get(mc) instanceof MenuScreen);
                check("the menu's key can be changed", taken && kept && closes && old && opens,
                        taken + " " + kept + " " + closes + " " + old + " " + opens);
                clickMenu(50, 20);
                openSettings(16);
                clickMenu(340, 101);
                clickMenu(331, 25); // where All used to be
                check("no All for blocks", game.computeOnClient(mc -> BlockEsp.marks.all.size()) == 2, "");
                game.takeScreenshot("blocks-no-all");
                for (int i = 0; i < 3; i++) input.pressKey(ESC);
                game.waitTicks(2);
                on(() -> {
                    QualityOfCraft.openKey.setKey(InputConstants.getKey("key.keyboard.grave.accent"));
                    KeyMapping.resetMapping();
                });
            });
            section("profiles", this::profiles);
            section("looks", this::looks);
            section("fog", () -> { // under water, where fog is thickest
                arena();
                run("fill -8 100 -2 8 103 12 water", "effect give @a water_breathing infinite 0 true",
                        "summon cow 2.5 100 12.0 {NoAI:1b,Silent:1b,NoGravity:1b}", "summon cow -1.5 100 4.0 {NoAI:1b,Silent:1b,NoGravity:1b}",
                        "setblock 0 101 12 gold_block", "setblock 2 101 5 gold_block");
                look(0, 0);
                on(() -> {
                    Esp.marks.load("minecraft:cow=FF5555");
                    Tracers.marks.load("minecraft:cow=FFFF55");
                    BlockEsp.marks.load("minecraft:gold_block=55FF55");
                    Esp.toggle();
                    Tracers.toggle();
                    BlockEsp.toggle();
                });
                game.waitTicks(40);
                game.takeScreenshot("fog");
                on(() -> {
                    Esp.marks.load("minecraft:player=FF5555");
                    Tracers.marks.load("minecraft:player=FF5555");
                    BlockEsp.marks.load("minecraft:deepslate_diamond_ore=55FFFF,minecraft:diamond_ore=55FFFF");
                    Config.menuSize = 200;
                });
                game.waitTicks(3);
                input.pressKey(MENU);
                game.waitTicks(3);
                game.takeScreenshot("size-200");
                input.pressKey(MENU);
                on(() -> Config.menuSize = Config.DEFAULT_SIZE);
                check("done", true, "");
            });
            section("highlights", this::highlights);
            section("tracer sway", () -> {
                arena();
                run("fill -3 99 -12 3 99 60 black_concrete", "fill -3 100 -12 3 106 60 air", "summon cow 2.5 100 34.0 {NoAI:1b,Silent:1b}",
                        "summon husk -2.5 100 -11.0 {NoAI:1b,Silent:1b}");
                on(() -> {
                    Tracers.marks.load("minecraft:cow=FFFF55,minecraft:husk=FF55CC");
                    Tracers.active = true;
                });
                look(0, 20);
                check("view bobbing is on", game.computeOnClient(mc -> mc.options.bobView().get()), "");
                input.holdKey(W);
                game.waitTicks(20);
                for (int i = 0; i < 6; i++) {
                    game.waitTicks(3);
                    game.takeScreenshot("sway-" + i);
                }
                input.releaseKey(W);
                on(() -> Tracers.marks.load("minecraft:player=FF5555"));
            });
            section("kill aura and totem menu", () -> {
                input.pressKey(MENU);
                game.waitTicks(2);
                input.scroll(20);
                input.scroll(-12); // Kill Aura and Auto Totem share the second row now
                game.waitTicks(1);
                game.takeScreenshot("menu-end");
                clickMenu(403, 68);
                game.takeScreenshot("settings-aura");
                clickMenu(340, 149);
                game.takeScreenshot("aura-list");
                input.pressKey(ESC);
                input.pressKey(ESC);
                game.waitTicks(1);
                clickMenu(253, 68);
                game.takeScreenshot("settings-totem");
                input.pressKey(ESC);
                input.pressKey(MENU);
                game.waitTicks(2);
            });
            section("pause menu", this::pauseMenu);
        }
        where = "server: ";
        Properties props = new Properties();
        props.setProperty("allow-flight", "false");
        props.setProperty("gamemode", "survival");
        props.setProperty("difficulty", "easy");
        props.setProperty("spawn-protection", "0");
        try (var dedicated = context.worldBuilder().createServer(props)) {
            server = dedicated;
            try (var connection = dedicated.connect()) {
                game.waitTicks(60);
                modules(true);
                newModules(true);
                section("fly is not kicked", () -> {
                    arena();
                    on(Fly::toggle);
                    game.waitTicks(260);
                    check("hovering 13 seconds is not kicked", me(p -> p != null && p.getY() > 100.2), me(p -> p.getY()));
                });
            }
        }
        System.out.println("@@QOC DONE " + failures.size() + " failures");
        if (!failures.isEmpty()) throw new AssertionError(failures.size() + " failed: " + failures);
    }

    /**
     * The test tool checks for packets and only then starts waiting for them, so one that arrives in between
     * goes unnoticed, and it gives up after 10 seconds. Waking it now and then is enough.
     */
    private static void keepAwake() {
        try {
            Class<?> tool = Class.forName("net.fabricmc.fabric.impl.client.gametest.threading.NetworkSynchronizer");
            var wake = tool.getDeclaredMethod("signalMorePackets");
            wake.setAccessible(true);
            Object client = tool.getField("CLIENTBOUND").get(null), server = tool.getField("SERVERBOUND").get(null);
            Thread thread = new Thread(() -> {
                try {
                    while (true) {
                        Thread.sleep(200);
                        wake.invoke(client);
                        wake.invoke(server);
                    }
                } catch (ReflectiveOperationException | InterruptedException e) {
                    System.out.println("@@QOC stopped waking the test tool: " + e);
                }
            }, "Keep test tool awake");
            thread.setDaemon(true);
            thread.start();
        } catch (ReflectiveOperationException e) {
            System.out.println("@@QOC no need to wake the test tool: " + e);
        }
    }

    private void titleScreen() {
        game.waitForScreen(TitleScreen.class);
        game.waitTicks(40);
        int width = game.computeOnClient(mc -> mc.getWindow().getGuiScaledWidth());
        game.takeScreenshot("title");
        String[] opened = {""};
        var usual = Updates.browser;
        on(() -> {
            Updates.available = false;
            Updates.browser = page -> opened[0] += page;
        });
        game.waitTicks(2);
        clickGui(width - 80, 20);
        String before = opened[0];
        on(() -> Updates.available = true);
        game.waitTicks(2);
        game.takeScreenshot("title-news");
        clickGui(width - 80, 20);
        check("the new version link opens the page", before.isEmpty() && opened[0].equals("https://spawndotenter.men/QoC"), before + " " + opened[0]);
        on(() -> Config.legacyMenu = true);
        game.waitTicks(2);
        game.takeScreenshot("title-news-dark");
        on(() -> {
            Config.legacyMenu = false;
            Updates.available = false;
            Updates.browser = usual;
        });
        clickGui(width - 20, 20);
        check("round button opens the menu", game.computeOnClient(mc -> ScreenAccess.get(mc) instanceof MenuScreen),
                String.valueOf((Object) game.computeOnClient(mc -> String.valueOf(ScreenAccess.get(mc)))));
        game.waitTicks(5);
        game.takeScreenshot("menu-modules");
        input.pressKey(MENU);
        game.waitTicks(2);
        check("~ goes back to the title", game.computeOnClient(mc -> ScreenAccess.get(mc) instanceof TitleScreen), "");
    }

    private void pauseMenu() {
        input.pressKey(ESC);
        game.waitForScreen(PauseScreen.class);
        game.waitTicks(3);
        game.takeScreenshot("pause");
        int width = game.computeOnClient(mc -> mc.getWindow().getGuiScaledWidth());
        clickGui(width - 20, 20);
        check("pause menu button", game.computeOnClient(mc -> ScreenAccess.get(mc) instanceof MenuScreen), "");
        for (String font : Theme.FONTS) {
            on(() -> Config.font = font);
            game.waitTicks(2);
            if (!font.equals("rounded")) game.takeScreenshot("font-" + font);
        }
        on(() -> Config.font = Config.DEFAULT_FONT);
        input.scroll(-3);
        game.waitTicks(2);
        game.takeScreenshot("menu-scrolled");
        input.pressKey(MENU);
        game.waitTicks(2);
        input.pressKey(ESC);
        game.waitTicks(5);
    }

    private void modules(boolean dedicated) {
        section("keybinds", () -> {
            arena();
            input.pressKey(G);
            game.waitTicks(3);
            check("G turns Speed on", game.computeOnClient(mc -> Speed.active), "");
            if (!dedicated) game.takeScreenshot("toast");
            double z = me(p -> p.getZ());
            input.holdKeyFor(W, 20);
            double moved = me(p -> p.getZ()) - z;
            check("Speed moves 6.5 blocks a second", moved > 5.3 && moved < 7.2, moved);
            input.pressKey(MENU);
            game.waitTicks(3);
            check("~ opens the menu", game.computeOnClient(mc -> ScreenAccess.get(mc) instanceof MenuScreen), "");
            input.pressKey(MENU);
            game.waitTicks(3);
            check("~ closes it", game.computeOnClient(mc -> ScreenAccess.get(mc) == null), "");
        });
        section("speed modes", () -> {
            double walk = pace(false), sprint = pace(true);
            on(() -> { Speed.active = true; Config.speedAdded = true; Config.addedSpeed = 2; });
            double walkMore = pace(false), sprintMore = pace(true);
            check("added speed goes on top", Math.abs(walkMore - walk - 2) < 0.15 && Math.abs(sprintMore - sprint - 2) < 0.15,
                    walk + " -> " + walkMore + ", sprinting " + sprint + " -> " + sprintMore);
            on(() -> Config.speedAdded = false);
            double flat = pace(false), flatSprint = pace(true);
            check("flat speed is always the same", Math.abs(flat - 6.5) < 0.1 && Math.abs(flatSprint - 6.5) < 0.1, flat + ", " + flatSprint);
            on(() -> Speed.active = false);
            if (dedicated) return;
            input.pressKey(MENU);
            game.waitTicks(2);
            openSettings(1);
            game.takeScreenshot("settings-speed");
            clickMenu(344, 101); // mode
            clickMenu(389, 125); // plus
            game.waitTicks(1);
            game.takeScreenshot("settings-speed-added");
            String kept = game.computeOnClient(mc -> {
                Config.speedAdded = false;
                Config.addedSpeed = 9;
                Config.load();
                return Config.speedAdded + " " + Config.addedSpeed + " " + Config.moveSpeed;
            });
            check("the mode and both speeds are kept", kept.equals("true 2.5 6.5"), kept);
            clickMenu(344, 101);
            check("and it goes back", game.computeOnClient(mc -> !Config.speedAdded && Setting.SPEED.get() == 6.5), "");
            on(() -> { Config.addedSpeed = 2; Config.save(); });
            input.pressKey(MENU);
            game.waitTicks(2);
        });
        section("fall damage", () -> {
            arena();
            float normal = drop(12);
            check("falls hurt normally", normal < 15 && normal > 0, normal);
            arena();
            on(() -> NoFallDamage.active = true);
            float safe = drop(40);
            check("No Fall Damage", safe >= 20, safe);
        });
        section("jesus", () -> {
            for (String fluid : new String[] {"water", "lava"}) {
                arena();
                run("fill -4 98 -4 4 98 4 stone", "tp @a 0.5 120 0.5");
                on(() -> Jesus.active = true);
                // A server burns you on lava whatever the client does, so check it with Fire Resistance
                if (dedicated && fluid.equals("lava")) run("effect give @a fire_resistance infinite 0 true");
                run("fill -4 99 -4 4 99 4 " + fluid);
                float hp = drop(25);
                double y = me(p -> p.getY());
                check("stands on " + fluid, y > 99.8 && y < 100, y);
                check("lands on " + fluid + " unhurt", hp >= 20, hp);
                game.waitTicks(40);
                check("stays on " + fluid + " unhurt", health() >= 20, health());
                on(() -> Jesus.active = false);
                run("fill -4 98 -4 4 99 4 stone");
            }
        });
        section("auto step", () -> {
            arena();
            run("fill -3 100 3 3 100 8 stone");
            input.holdKeyFor(W, 25);
            double without = me(p -> p.getY());
            run("tp @a 0.5 100 0.5 0 0");
            game.waitTicks(5);
            on(() -> AutoStep.active = true);
            input.holdKeyFor(W, 25);
            game.waitTicks(5);
            double with = me(p -> p.getY());
            check("Auto Step climbs a block", without < 100.5 && with >= 101, without + " -> " + with);
        });
        section("critical", () -> {
            arena();
            float normal = pigDamage(() -> input.pressMouse(LEFT));
            check("normal hit", normal > 0.9 && normal < 1.1, normal);
            on(() -> Critical.active = true);
            float crit = pigDamage(() -> input.pressMouse(LEFT));
            check("Critical makes it 1.5x", crit > 1.4 && crit < 1.6, crit);
            on(() -> AutoSwing.active = true);
            float auto = pigDamage(() -> game.waitTicks(4));
            check("Critical works with Auto Swing", auto > 1.4 && auto < 1.6, auto);
            on(() -> AutoSwing.active = false);
        });
        section("auto swing", () -> {
            arena();
            float hit = pigDamage(() -> {
                on(() -> AutoSwing.active = true);
                game.waitTicks(8);
            });
            check("Auto Swing hits by itself", hit > 0.5, hit);
        });
        section("air jump", () -> {
            arena();
            input.holdKeyFor(SPACE, 1);
            double plain = 0;
            for (int i = 0; i < 12; i++) {
                game.waitTick();
                plain = Math.max(plain, me(p -> p.getY()));
            }
            game.waitTicks(20);
            on(() -> AirJump.active = true);
            double best = 0;
            for (int i = 0; i < 6; i++) {
                input.holdKeyFor(SPACE, 2);
                game.waitTicks(4);
                best = Math.max(best, me(p -> p.getY()));
            }
            check("Air Jump goes higher and higher", plain < 101.4 && best > 103, plain + " -> " + best);
        });
        section("speed mine", () -> {
            arena();
            int slow = mineTime();
            on(() -> SpeedMine.active = true);
            int fast = mineTime();
            check("Speed Mine is faster", fast < slow, slow + " -> " + fast + " ticks");
        });
        section("packet mine", () -> {
            arena();
            for (int x = -1; x <= 1; x++) run("setblock " + x + " 101 2 dirt");
            on(PacketMine::toggle);
            for (int x = -1; x <= 1; x++) {
                int bx = x;
                aim(bx, 101, 2);
                input.pressMouse(LEFT);
                game.waitTicks(2);
            }
            int queued = game.computeOnClient(mc -> PacketMine.size());
            int broken = 0;
            for (int x = -1; x <= 1; x++) if (airAt(x, 101, 2)) broken++;
            look(0, 0);
            if (!dedicated) game.takeScreenshot("packet-mine");
            check("Packet Mine takes 3 clicks", queued + broken >= 3, queued + " queued, " + broken + " broken");
            game.waitTicks(90);
            check("Packet Mine breaks all 3", airAt(-1, 101, 2) && airAt(0, 101, 2) && airAt(1, 101, 2),
                    airAt(-1, 101, 2) + " " + airAt(0, 101, 2) + " " + airAt(1, 101, 2));
            run("fill 0 101 2 0 101 4 dirt");
            aim(0, 101, 2);
            input.holdMouseFor(LEFT, 110);
            check("holding digs through", airAt(0, 101, 2) && airAt(0, 101, 3), airAt(0, 101, 2) + " " + airAt(0, 101, 3));
        });
        section("freecam", () -> {
            arena();
            on(Freecam::toggle);
            double z = me(p -> p.getZ()), start = game.computeOnClient(mc -> Freecam.z);
            input.holdKeyFor(W, 20);
            game.waitTicks(3);
            double body = Math.abs(me(p -> p.getZ()) - z), cam = game.computeOnClient(mc -> Freecam.z) - start;
            check("Freecam flies while you stay", body < 0.01 && cam > 3, body + " / " + cam);
            on(() -> { Freecam.yaw = 180; Freecam.pitch = 20; Freecam.y += 2; });
            game.waitTicks(3);
            if (!dedicated) game.takeScreenshot("freecam");
        });
        section("click to spectate", () -> {
            arena();
            // Alice is close, bob is far behind her, and carol is behind a wall
            run("fill 10 100 -3 10 104 3 stone");
            game.runOnClient(mc -> {
                double[][] spots = {{0.5, 6.5}, {0.5, 40.5}, {14.5, 0.5}};
                String[] names = {"Alice", "bob", "carol"};
                for (int i = 0; i < 3; i++) {
                    var fake = new net.minecraft.client.player.RemotePlayer(mc.level,
                            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), names[i]));
                    fake.setId(1_000_000 + i);
                    fake.snapTo(spots[i][0], 100, spots[i][1], 180, 0);
                    mc.level.addEntity(fake);
                }
            });
            game.waitTicks(3);
            StringBuilder got = new StringBuilder();
            float[] yaws = {0, -90, 90, 0};
            for (int i = 0; i < yaws.length; i++) {
                float yaw = yaws[i];
                boolean second = i == 3; // from up high, past Alice
                on(Freecam::toggle);
                on(() -> {
                    Freecam.yaw = yaw;
                    Freecam.pitch = second ? (float) Math.toDegrees(Math.atan2(4, 40)) : 0;
                    Freecam.x = 0.5;
                    Freecam.y = second ? 105 : 101;
                    Freecam.z = 0.5;
                });
                game.waitTicks(3);
                if (i == 0 && !dedicated) game.takeScreenshot("click-aim");
                input.pressMouse(i == 1 ? InputConstants.MOUSE_BUTTON_RIGHT : LEFT);
                game.waitTicks(3);
                String now = game.computeOnClient(mc -> Spectate.active ? Spectate.label() : Freecam.active ? "freecam" : "nothing");
                got.append(now).append(' ');
                if (i == 0 && !dedicated) game.takeScreenshot("click-done");
                on(() -> { Spectate.disable(); Freecam.disable(); });
                game.waitTicks(2);
            }
            check("clicking a player in Freecam", got.toString().equals("Alice (1/3) carol (3/3) freecam bob (2/3) ")
                    && game.computeOnClient(mc -> mc.options.getCameraType().isFirstPerson()), got);
            game.runOnClient(mc -> {
                for (int i = 0; i < 3; i++) mc.level.removeEntity(1_000_000 + i, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            });
        });
        section("fly", () -> {
            arena();
            on(Fly::toggle);
            game.waitTicks(20);
            double y = me(p -> p.getY());
            check("Fly lifts off at once", y > 100.2 && me(p -> p.getAbilities().flying), y);
            input.holdKeyFor(SPACE, 20);
            double up = me(p -> p.getY());
            check("Fly goes up", up > y + 3, up);
            on(Fly::toggle);
            game.waitTicks(3);
            check("Fly turns off", !me(p -> p.getAbilities().flying), "");
        });
    }

    private double typeSpeed(String number) {
        clickMenu(344, 125);
        input.typeChars(number);
        game.waitTicks(1);
        if (number.equals("250")) game.takeScreenshot("typing");
        input.pressKey(InputConstants.KEY_RETURN);
        game.waitTicks(1);
        return game.computeOnClient(mc -> Config.moveSpeed);
    }

    /** Nothing to check, only pictures of the menu's colors. */
    private void looks() {
        on(() -> { Speed.active = Esp.active = Jesus.active = true; });
        input.pressKey(G);
        game.waitTicks(2);
        input.pressKey(G);
        game.waitTicks(2);
        game.takeScreenshot("look-toast");
        input.pressKey(MENU);
        game.waitTicks(2);
        clickMenu(50, 20);
        input.scroll(20);
        game.waitTicks(1);
        game.takeScreenshot("look-modules");
        clickMenu(50, 47);
        game.takeScreenshot("look-theme");
        clickMenu(50, 75);
        game.takeScreenshot("look-config");
        clickMenu(50, 20);
        input.scroll(-15);
        game.waitTicks(1);
        clickMenu(403, 32); // Kill Aura
        game.takeScreenshot("look-settings");
        clickMenu(340, 149);
        game.takeScreenshot("look-list");
        clickMenu(50, 47);
        for (int hue : new int[] {215, 38, -1}) {
            on(() -> { Config.themeGray = hue < 0; if (hue >= 0) Config.themeHue = hue; });
            game.waitTicks(1);
            game.takeScreenshot("look-hue" + hue);
        }
        clickMenu(230, 225);
        on(() -> { Config.themeGray = false; Config.themeHue = Theme.PINK_HUE; });
        game.waitTicks(1);
        game.takeScreenshot("look-legacy");
        check("legacy menu", game.computeOnClient(mc -> Config.legacyMenu), "");
        clickMenu(230, 225);
        clickMenu(50, 20);
        input.pressKey(MENU);
        game.waitTicks(2);
    }

    private void highlights() {
        arena();
        run("fill -7 100 5 7 107 9 stone", "setblock -3 102 7 diamond_ore", "setblock -4 104 7 deepslate_diamond_ore",
                "setblock 3 102 7 chest", "summon cow 0.5 100 11.0 {NoAI:1b,Silent:1b}",
                "summon husk 4.5 100 11.0 {NoAI:1b,Silent:1b}", "summon cow 2.5 100 -5.0 {NoAI:1b,Silent:1b}");
        look(0, -5);
        on(() -> {
            BlockEsp.marks.load("minecraft:diamond_ore=55FFFF+,minecraft:deepslate_diamond_ore=5588FF,minecraft:chest=FFAA33");
            Esp.marks.load("minecraft:cow=55FF55,minecraft:husk=FF5555");
            Tracers.marks.load("minecraft:cow=FFFF55,minecraft:husk=FF55CC");
            BlockEsp.toggle();
            Esp.toggle();
            Tracers.toggle();
        });
        game.waitTicks(60);
        int blocks = game.computeOnClient(mc -> BlockEsp.shown.size());
        game.takeScreenshot("highlights");
        String glow = game.computeOnClient(mc -> {
            StringBuilder got = new StringBuilder();
            for (var entity : mc.level.entitiesForRendering()) {
                if (mc.shouldEntityAppearGlowing(entity)) got.append(Hitboxes.id(entity.getType())).append(' ')
                        .append(Integer.toHexString(entity.getTeamColor())).append(' ');
            }
            return got.toString();
        });
        check("ESP outlines what's picked", glow.contains("cow 55ff55") && glow.contains("husk ff5555") && !glow.contains("player"), glow);
        // A cow in a cave that can't be seen into, so the game doesn't draw what's in there
        run("fill -16 48 0 31 61 47 stone", "fill -16 62 0 31 75 47 stone", "fill -16 76 0 31 89 47 stone", "fill -16 90 0 31 95 47 stone",
                "fill 5 70 21 10 73 26 air", "summon cow 8 70 24 {NoAI:1b,Silent:1b}");
        look(-17.7f, 51.5f);
        on(() -> { BlockEsp.toggle(); Tracers.toggle(); });
        game.waitTicks(60);
        game.takeScreenshot("esp-cave");
        on(() -> { BlockEsp.toggle(); Tracers.toggle(); });
        run("fill -16 48 0 31 61 47 air", "fill -16 62 0 31 75 47 air", "fill -16 76 0 31 89 47 air", "fill -16 90 0 31 95 47 air");
        look(0, -5);
        run("setblock 3 102 7 stone", "setblock 2 105 5 diamond_ore", "setblock 1 105 5 diamond_ore");
        game.waitTicks(60);
        int after = game.computeOnClient(mc -> BlockEsp.shown.size());
        check("Block ESP finds blocks and keeps up", blocks == 3 && after == 4, blocks + " -> " + after);
        on(() -> { Esp.toggle(); Tracers.toggle(); BlockEsp.marks.add("minecraft:stone"); });
        long start = System.nanoTime();
        game.waitTicks(100);
        check("lots of blocks stay fast", game.computeOnClient(mc -> BlockEsp.shown.size()) == 1000,
                game.computeOnClient(mc -> BlockEsp.shown.size()) + " in " + (System.nanoTime() - start) / 1_000_000 + " ms");
        on(() -> { BlockEsp.marks.load("minecraft:diamond_ore=55FFFF+"); BlockEsp.toggle(); });

        input.pressKey(MENU);
        game.waitTicks(2);
        clickMenu(50, 20);
        openSettings(18);
        game.takeScreenshot("settings-esp");
        clickMenu(133, 25);
        openSettings(16);
        clickMenu(340, 101);
        game.takeScreenshot("block-list");
        input.typeChars("gold ore");
        game.waitTicks(1);
        clickMenu(180, 73);
        game.takeScreenshot("block-search");
        clickMenu(257, 73); // its color
        clickMenu(256, 74); // the fifth swatch
        clickMenu(364, 133);
        clickMenu(406, 74); // rainbow
        game.waitTicks(5);
        game.takeScreenshot("block-color");
        String rainbow = game.computeOnClient(mc -> {
            Marks.Mark mark = BlockEsp.marks.all.get("minecraft:deepslate_gold_ore");
            Marks again = new Marks(BlockEsp.marks.save());
            return mark.rainbow + " " + (mark.rgb() != mark.color) + " " + again.all.get("minecraft:deepslate_gold_ore").rainbow + " " + BlockEsp.marks.save();
        });
        check("rainbow", rainbow.startsWith("true true true ") && rainbow.contains("gold_ore=155FFFF+"), rainbow);
        clickMenu(256, 74); // picking a color ends it
        check("picking a block, its color and tracer", game.computeOnClient(mc -> BlockEsp.marks.save())
                .contains("gold_ore=55FFFF+"), game.computeOnClient(mc -> BlockEsp.marks.save()));
        on(() -> {
            BlockEsp.marks.load("minecraft:deepslate_diamond_ore=55FFFF,minecraft:diamond_ore=55FFFF");
            Esp.marks.load("minecraft:player=FF5555");
            Tracers.marks.load("minecraft:player=FF5555");
            Config.save();
        });
        for (int i = 0; i < 4; i++) {
            input.pressKey(ESC);
            game.waitTicks(1);
        }
    }

    private String setup() {
        return game.computeOnClient(mc -> Speed.active + " " + Reach.active + " " + XRay.active + " " + Config.moveSpeed + " " + Esp.marks.save()
                + " | " + Config.themeHue + " " + Config.font + " | " + Config.openAnimation + " " + Config.noLimits
                + " | " + QualityOfCraft.speedKey.saveString());
    }

    private void profiles() {
        on(() -> { while (!Profiles.all.isEmpty()) Profiles.delete(Profiles.all.get(0)); });
        input.pressKey(MENU);
        game.waitTicks(2);
        clickMenu(50, 225);
        game.takeScreenshot("profiles-empty");
        Runnable first = () -> {
            Speed.active = true;
            Reach.active = false;
            if (XRay.active) XRay.toggle();
            Config.moveSpeed = 9;
            Esp.marks.load("minecraft:cow=55FF55+");
            Config.themeHue = 215;
            Config.font = "code";
            Config.openAnimation = "zoom";
            QualityOfCraft.speedKey.setKey(InputConstants.getKey("key.keyboard.j"));
        };
        Runnable second = () -> {
            Speed.active = false;
            Reach.active = true;
            if (!XRay.active) XRay.toggle();
            Config.moveSpeed = 3;
            Esp.marks.load("minecraft:player=FF5555");
            Config.themeHue = Theme.PINK_HUE;
            Config.font = Config.DEFAULT_FONT;
            Config.openAnimation = "instant";
            QualityOfCraft.speedKey.setKey(InputConstants.getKey("key.keyboard.g"));
        };
        String a = "true false false 9.0 minecraft:cow=55FF55+", b = "false true true 3.0 minecraft:player=FF5555";
        String pink = " | 313 rounded | instant false | key.keyboard.g", blue = " | 215 code | zoom false | key.keyboard.j";
        on(first);
        clickMenu(364, 25); // new
        input.typeChars("PvP");
        input.pressKey(InputConstants.KEY_RETURN);
        game.waitTicks(1);
        on(second);
        game.waitTicks(1);
        game.takeScreenshot("profile-page");
        input.pressKey(ESC);
        game.waitTicks(1);
        clickMenu(366, 55); // load
        game.takeScreenshot("profiles-one");
        check("a profile keeps only the modules by default", setup().equals(a + pink), setup());
        check("and its name", game.computeOnClient(mc -> Profiles.all.get(0).name).equals("PvP"), "");

        on(first);
        clickMenu(200, 55); // open it
        for (int y : new int[] {117, 137, 157}) clickMenu(364, y);
        on(second);
        clickMenu(271, 201); // load
        check("theme, config and keybinds too", setup().equals(a + blue), setup());
        game.takeScreenshot("profile-all");
        on(second);
        clickMenu(171, 201); // save, which has to ask by now
        game.waitTicks(1);
        game.takeScreenshot("profile-confirm");
        on(first);
        clickMenu(271, 201); // loading instead cancels it
        check("saving asks first", setup().equals(a + blue), setup());
        on(second);
        clickMenu(171, 201);
        clickMenu(171, 201);
        game.takeScreenshot("profile-saved");
        on(first);
        clickMenu(271, 201);
        check("saving updates it", setup().equals(b + pink), setup());
        clickMenu(364, 117); // theme off
        on(first);
        clickMenu(271, 201);
        check("parts you leave out stay as they are", setup().equals(b + " | 215 code | instant false | key.keyboard.g"), setup());
        on(second);
        game.waitTicks(1);

        clickMenu(133, 25);
        clickMenu(364, 25); // a new one, which the first save is for
        input.pressKey(InputConstants.KEY_RETURN);
        on(() -> Config.moveSpeed = 12);
        clickMenu(171, 201);
        on(() -> Config.moveSpeed = 13);
        clickMenu(171, 201); // asks
        game.waitTicks(1);
        clickMenu(300, 235); // nothing there, so it only cancels
        clickMenu(171, 201); // asks again
        on(() -> Config.moveSpeed = 14);
        input.pressKey(ESC);
        clickMenu(314, 85); // the button in the list asks too
        game.waitTicks(1);
        game.takeScreenshot("profiles-confirm");
        on(() -> Profiles.load(Profiles.all.get(1)));
        double once = game.computeOnClient(mc -> Config.moveSpeed);
        on(() -> Config.moveSpeed = 15);
        clickMenu(314, 85);
        on(() -> { Config.moveSpeed = 16; Profiles.load(Profiles.all.get(1)); });
        double twice = game.computeOnClient(mc -> Config.moveSpeed);
        check("only the first save doesn't ask", once == 12 && twice == 15, once + ", " + twice);
        on(() -> Profiles.delete(Profiles.all.get(1)));
        on(second);
        game.waitTicks(1);
        for (int i = 0; i < 19; i++) {
            clickMenu(364, 25);
            input.pressKey(ESC); // stop naming it
            input.pressKey(ESC); // back to the list
        }
        clickMenu(364, 25); // no room for another
        check("up to 20", game.computeOnClient(mc -> Profiles.all.size()) == 20, game.computeOnClient(mc -> Profiles.all.size()));
        input.scroll(40);
        game.waitTicks(1);
        game.takeScreenshot("profiles-full");
        String names = game.computeOnClient(mc -> { Profiles.find(); return Profiles.all.get(0).name + Profiles.all.get(0).parts + Profiles.all.get(19).name; });
        check("they're still there after a restart", names.equals("PvP[MODULES, CONFIG, KEYBINDS]Profile 19"), names);
        clickMenu(200, 55);
        clickMenu(371, 201);
        game.takeScreenshot("profile-delete");
        int asked = game.computeOnClient(mc -> Profiles.all.size());
        clickMenu(371, 201);
        check("deleting asks first", asked == 20 && game.computeOnClient(mc -> Profiles.all.size()) == 19
                && game.computeOnClient(mc -> Profiles.all.get(0).name).equals("Profile 1"), asked);
        on(() -> {
            while (!Profiles.all.isEmpty()) Profiles.delete(Profiles.all.get(0));
            Config.moveSpeed = 6.5;
            Config.save();
        });
        clickMenu(50, 20);
        input.pressKey(MENU);
        game.waitTicks(2);
    }

    private void limits() {
        input.pressKey(MENU);
        game.waitTicks(2);
        clickMenu(50, 20);
        input.scroll(40);
        game.waitTicks(1);
        clickMenu(403, 32); // Speed's settings
        double limited = typeSpeed("250"), exact = typeSpeed("7.25");
        clickMenu(389, 125);
        double stepped = game.computeOnClient(mc -> Config.moveSpeed);
        clickMenu(50, 75);
        clickMenu(340, 187);
        game.takeScreenshot("no-limits");
        clickMenu(50, 20);
        clickMenu(403, 32);
        double free = typeSpeed("250"), top = typeSpeed("99999");
        clickMenu(50, 75);
        clickMenu(340, 187);
        double back = game.computeOnClient(mc -> Config.moveSpeed);
        check("typing and limits", limited == 30 && exact == 7.25 && stepped == 7.75 && free == 250 && top == 1000 && back == 30,
                limited + " " + exact + " " + stepped + " " + free + " " + top + " " + back);
        on(() -> { Config.moveSpeed = 6.5; Config.save(); });
        clickMenu(50, 20);
        input.pressKey(MENU);
        game.waitTicks(2);
    }

    private long now; // what the menu's animations think the time is, in ms

    private void shot(String name, long ms) {
        on(() -> now = ms);
        game.waitTicks(2);
        game.takeScreenshot(name);
    }

    private void configTab() {
        run("fill -6 100 6 6 106 6 bricks");
        look(0, -5);
        on(() -> MenuAnimation.clock = () -> now);
        input.pressKey(MENU);
        game.waitTicks(3);
        clickMenu(50, 75);
        game.takeScreenshot("config-tab");
        clickMenu(371, 40); // open: Zoom
        on(() -> now += 5000);
        game.waitTicks(1);
        for (int i = 0; i < 3; i++) clickMenu(409, 19);
        clickMenu(271, 85); // close: Fade, which plays once
        on(() -> now += 250);
        game.waitTicks(2);
        game.takeScreenshot("config-preview");
        on(() -> now += 5000);
        game.waitTicks(2);
        for (int i = 0; i < 2; i++) clickMenu(319, 64);
        check("picking animations and times", game.computeOnClient(mc -> ScreenAccess.get(mc) instanceof MenuScreen
                && Config.openAnimation.equals("zoom") && Config.openMs == 800
                && Config.closeAnimation.equals("fade") && Config.closeMs == 300),
                game.computeOnClient(mc -> Config.openAnimation + Config.openMs + Config.closeAnimation + Config.closeMs));
        clickMenu(171, 130);
        check("blur turns off", game.computeOnClient(mc -> !Config.blur && mc.options.getMenuBackgroundBlurriness() == 0), "");
        game.takeScreenshot("config-no-blur");
        clickMenu(371, 130);
        for (int i = 0; i < 5; i++) clickMenu(409, 109);
        check("blur fade and time", game.computeOnClient(mc -> Config.blur && Config.blurFade && Config.blurMs == 1000),
                game.computeOnClient(mc -> Config.blurMs));
        on(() -> now += 5000);
        game.waitTicks(1);
        game.takeScreenshot("config-all");
        on(() -> {
            Config.openAnimation = Config.closeAnimation = "zoom";
            Config.openMs = Config.closeMs = Config.blurMs = 1;
            Config.load();
        });
        check("settings are saved", game.computeOnClient(mc -> Config.openAnimation + Config.openMs + Config.closeAnimation
                + Config.closeMs + "/" + Config.blurMs).equals("zoom800fade300/1000"), "");
        input.pressKey(MENU);
        game.waitTicks(2);
        on(() -> now += 5000);
        game.waitTicks(3);
        for (String in : MenuAnimation.NAMES) {
            for (String out : MenuAnimation.NAMES) {
                on(() -> {
                    Config.openAnimation = in;
                    Config.closeAnimation = out;
                    Config.openMs = 1000;
                    Config.closeMs = 2000;
                    now = 10000;
                });
                input.pressKey(MENU);
                game.waitTicks(2);
                if (out.equals("fade")) shot("open-" + in, 10200);
                shot("done", 11100);
                int blur = game.computeOnClient(mc -> mc.options.getMenuBackgroundBlurriness());
                input.pressKey(ESC);
                game.waitTicks(2);
                if (in.equals("fade")) shot("close-" + out, 12600);
                on(() -> now = 13000); // 1.9 of 2 seconds
                game.waitTicks(3);
                boolean still = game.computeOnClient(mc -> ScreenAccess.get(mc) instanceof MenuScreen);
                on(() -> now = 13200);
                game.waitTicks(3);
                boolean closed = game.computeOnClient(mc -> ScreenAccess.get(mc) == null);
                check("opens with " + in + ", closes with " + out, blur == 5 && still != out.equals("instant") && closed,
                        blur + " " + still + " " + closed);
            }
        }
        on(() -> {
            MenuAnimation.clock = () -> System.nanoTime() / 1_000_000;
            Config.openAnimation = Config.closeAnimation = "instant";
            Config.openMs = Config.closeMs = Config.blurMs = 500;
            Config.blurFade = false;
        });
        input.pressKey(MENU);
        game.waitTicks(2);
        clickMenu(50, 20);
        input.pressKey(MENU);
        game.waitTicks(2);
    }

    /** What the last moments cost, in the game's own measure: 4 is one point of hunger or saturation. */
    private double hunger(boolean reset) {
        return serverMe(p -> {
            var food = p.getFoodData();
            try {
                var field = food.getClass().getDeclaredField("exhaustionLevel");
                field.setAccessible(true);
                double cost = field.getFloat(food) + 4 * (40 - food.getFoodLevel() - food.getSaturationLevel());
                if (reset) {
                    field.setFloat(food, 0);
                    food.setFoodLevel(20);
                    food.setSaturation(20);
                }
                return cost;
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        });
    }

    /** Sprints for 4 seconds, jumping if asked. Returns the hunger it cost and how far it went. */
    private double[] sprint(boolean jumping, Runnable partway) {
        run("tp @a 0.5 100 -10.5 0 0");
        game.waitTicks(10);
        hunger(true);
        input.holdKey(InputConstants.KEY_LCONTROL);
        input.holdKey(W);
        game.waitTicks(10);
        partway.run();
        if (jumping) input.holdKey(SPACE);
        game.waitTicks(70);
        double far = me(p -> p.getZ()) + 10.5;
        for (int key : new int[] {SPACE, W, InputConstants.KEY_LCONTROL}) input.releaseKey(key);
        game.waitTicks(20);
        return new double[] {hunger(false), far};
    }

    /** Jumps once, walking, and returns how high and how far that went. */
    private double[] jump() {
        run("tp @a 0.5 100 -10.5 0 0");
        game.waitTicks(10);
        input.holdKey(W);
        game.waitTicks(8);
        input.holdKey(SPACE);
        double from = 0, top = 0;
        while (me(p -> p.onGround())) {
            from = me(p -> p.getZ());
            game.waitTick();
        }
        input.releaseKey(SPACE);
        for (int i = 0; i < 400 && !me(p -> p.onGround()); i++) {
            top = Math.max(top, me(p -> p.getY()));
            game.waitTick();
        }
        double far = me(p -> p.getZ()) - from;
        input.releaseKey(W);
        game.waitTicks(20);
        return new double[] {top - 100, far};
    }

    private void aimAt(double x, double y, double z) {
        double dx = x - me(p -> p.getX()), dy = y - me(p -> p.getEyeY()), dz = z - me(p -> p.getZ());
        look((float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }

    private boolean digs(int z) {
        run("setblock 0 102 " + z + " dirt");
        aimAt(0.5, 102.5, z + 0.5);
        input.holdMouseFor(LEFT, 40);
        game.waitTicks(10);
        boolean gone = airAt(0, 102, z);
        run("setblock 0 102 " + z + " air");
        return gone;
    }

    private void totemStart() {
        run("tp @a 0.5 100 0.5");
        arena();
        run("effect clear @a", "item replace entity @a weapon.offhand with torch 5", "item replace entity @a weapon.mainhand with iron_sword",
                "item replace entity @a inventory.4 with totem_of_undying", "item replace entity @a inventory.9 with totem_of_undying");
    }

    private String hands() {
        return serverMe(p -> p.getMainHandItem().getItem() + " " + p.getOffhandItem().getItem()).replace("minecraft:", "");
    }

    /** The kinds of mob that have lost health, in order. */
    private String hurt() {
        return server.computeOnServer(s -> {
            List<String> names = new ArrayList<>();
            for (LivingEntity e : s.overworld().getEntitiesOfClass(LivingEntity.class, new AABB(-12, 95, -12, 12, 105, 12),
                    e -> !(e instanceof ServerPlayer) && e.getHealth() < e.getMaxHealth())) {
                names.add(Hitboxes.id(e.getType()).replace("minecraft:", ""));
            }
            java.util.Collections.sort(names);
            return String.join(" ", names);
        });
    }

    private boolean aimingAtPig() {
        return game.computeOnClient(mc -> mc.hitResult instanceof EntityHitResult hit
                && Hitboxes.id(hit.getEntity().getType()).equals("minecraft:pig"));
    }

    /** Opens a module's settings from the list, by its place in it. */
    private void openSettings(int module) {
        input.scroll(40);
        input.scroll(-(module / 2) * 2); // two notches a row, so it ends up at the top
        game.waitTicks(1);
        clickMenu(module % 2 == 0 ? 253 : 403, 32);
    }

    /** Clicks a spot in the menu, given in the menu's own 440x250 coordinates. */
    private void clickMenu(double x, double y) {
        clickMenu(x, y, LEFT);
    }

    private void rightClickMenu(double x, double y) {
        clickMenu(x, y, InputConstants.MOUSE_BUTTON_RIGHT);
    }

    private void clickMenu(double x, double y, int button) {
        double[] at = game.computeOnClient(mc -> {
            double w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
            double scale = Math.min(Config.menuSize / 100.0, Math.min((w - 44) / 440, (h - 32) / 250));
            return new double[] {(w - 440 * scale) / 2 + x * scale, (h - 250 * scale) / 2 + y * scale};
        });
        clickGui(at[0], at[1], button);
        game.waitTicks(2);
    }

    private void newModules(boolean dedicated) {
        section("x-ray", () -> {
            arena();
            run("fill -7 100 6 7 108 12 stone", "setblock 0 102 8 diamond_ore", "setblock 2 103 9 iron_ore",
                    "setblock -2 104 9 deepslate_gold_ore", "fill -5 101 8 -4 101 9 lava", "fill 4 101 8 5 101 9 water",
                    "setblock 0 105 9 chest", "effect give @a fire_resistance infinite 0 true");
            look(0, -5);
            game.waitTicks(20);
            if (!dedicated) game.takeScreenshot("xray-off");
            input.pressKey(InputConstants.KEY_X);
            game.waitTicks(60);
            check("X turns X-Ray on", game.computeOnClient(mc -> XRay.active), "");
            if (dedicated) return;
            game.takeScreenshot("xray-on");
            on(() -> { Config.xrayLiquids = false; XRay.rebuild(); });
            game.waitTicks(40);
            game.takeScreenshot("xray-no-liquids");
            on(() -> { Config.xrayLiquids = true; Config.xrayTransparency = 60; XRay.rebuild(); });
            game.waitTicks(40);
            game.takeScreenshot("xray-60");
            on(() -> { Config.xrayTransparency = 100; XRay.toggle(); });
            game.waitTicks(40);
            game.takeScreenshot("xray-off-again");
        });
        section("reach", () -> {
            arena();
            Runnable hit = () -> {
                aimAt(0.5, 100.45, 4.7);
                input.pressMouse(LEFT);
            };
            float normal = pigDamage(4.7, hit);
            boolean digsNormal = digs(5);
            on(() -> Reach.active = true);
            float far = pigDamage(4.7, hit);
            check("Reach hits a pig 3.9 blocks away", normal == 0 && far > 0.9, normal + " -> " + far);
            run("kill @e[type=pig]");
            boolean digsFar = digs(5);
            check("Reach mines 4.6 blocks away", !digsNormal && digsFar, digsNormal + " -> " + digsFar);
            boolean further = digs(6);
            check(dedicated ? "Reach stops where the server does" : "Reach mines 5.6 blocks away", further != dedicated, further);
        });
        section("jumps", () -> {
            arena();
            double[] normal = jump();
            on(() -> LongJump.active = true);
            double[] far = jump();
            on(() -> { LongJump.active = false; JumpPower.active = true; });
            double[] high = jump();
            check("Long Jump goes 2x farther", Math.abs(far[1] / normal[1] - 2) < 0.1 && Math.abs(far[0] - normal[0]) < 0.01,
                    normal[1] + " -> " + far[1]);
            check("Jump Power goes 2x higher", Math.abs(high[0] / normal[0] - 2) < 0.02, normal[0] + " -> " + high[0]);
            on(() -> { NoFallDamage.active = true; Config.jumpPower = 100; });
            double[] top = jump();
            check("Jump Power at 100x", Math.abs(top[0] / normal[0] - 100) < 1 && health() >= 20, top[0] + ", health " + health());
            on(() -> { JumpPower.active = false; LongJump.active = true; Config.longJump = 50; });
            double[] longest = jump();
            double gap = Math.abs(me(p -> p.getZ()) - serverMe(p -> p.getZ()));
            check("Long Jump at 50x", longest[1] > 40 * normal[1] && gap < 0.1 && health() >= 20, longest[1] / normal[1] + "x, off by " + gap);
            on(() -> { JumpPower.active = true; Config.jumpPower = 100; });
            double[] both = jump();
            gap = Math.abs(me(p -> p.getZ()) - serverMe(p -> p.getZ()));
            check("both at once", both[0] > 20 && gap < 0.1 && health() >= 20, both[0] + ", " + both[1] + ", off by " + gap);
            if (dedicated) return;
            input.pressKey(MENU);
            game.waitTicks(2);
            openSettings(19);
            game.takeScreenshot("settings-long-jump");
            clickMenu(133, 25);
            openSettings(20);
            game.takeScreenshot("settings-jump-power");
            input.pressKey(ESC);
            input.pressKey(MENU);
            game.waitTicks(2);
        });
        section("anti-hunger", () -> {
            arena();
            run("fill -3 99 -12 3 99 60 stone", "fill -3 100 -12 3 106 60 air");
            double[] run = sprint(false, () -> {}), jump = sprint(true, () -> {});
            run("tp @a 0.5 100 0.5");
            mineTime(); // the game pauses a little after each block, so skip the first
            int dig = mineTime();
            run("item replace entity @a weapon.mainhand with iron_sword");
            on(() -> AntiHunger.active = true);
            game.waitTicks(110);
            check("standing still is not kicked", me(p -> p != null && p.onGround()), "");
            double[] free = sprint(false, () -> {}), hop = sprint(true, () -> {});
            check("sprinting costs almost nothing", run[0] > 1.5 && free[0] < 0.1, run[0] + " -> " + free[0]);
            check("jumping costs almost nothing", jump[0] > 1.5 && hop[0] < 0.1, jump[0] + " -> " + hop[0]);
            check("you're just as fast", Math.abs(free[1] - run[1]) < 0.5 && Math.abs(hop[1] - jump[1]) < 1,
                    run[1] + " -> " + free[1] + ", " + jump[1] + " -> " + hop[1]);
            on(() -> AntiHunger.active = false);
            double[] midway = sprint(false, () -> on(() -> AntiHunger.active = true));
            check("turning it on doesn't slow you down", Math.abs(midway[1] - run[1]) < 0.5, run[1] + " -> " + midway[1]);
            on(() -> { Config.hungerGround = false; });
            double[] sprintOnly = sprint(true, () -> {});
            on(() -> { Config.hungerGround = true; Config.hungerSprint = false; });
            double[] groundOnly = sprint(true, () -> {});
            on(() -> { Config.hungerSprint = true; });
            check("each option helps by itself", sprintOnly[0] < jump[0] * 0.25 && groundOnly[0] < jump[0] * 0.25,
                    sprintOnly[0] + ", " + groundOnly[0]);
            run("clear @a", "tp @a 0.5 100 0.5");
            int digStill = mineTime();
            check("digging is as fast", Math.abs(digStill - dig) <= 1, dig + " -> " + digStill + " ticks");
            // Short grass breaks at once, and only if the server agrees
            run("setblock 0 99 2 grass_block", "setblock 0 100 2 short_grass");
            aim(0, 100, 2);
            input.pressMouse(LEFT);
            game.waitTicks(6);
            check("plants break at once", airAt(0, 100, 2) && game.computeOnClient(mc -> mc.level.getBlockState(new BlockPos(0, 100, 2)).isAir()), "");
            float hurt = drop(12);
            check("falls hurt as usual", hurt < 15 && hurt > 0, hurt);
            arena();
            run("item replace entity @a weapon.mainhand with iron_sword");
            String quiet = " {NoAI:1b,Silent:1b,PersistenceRequired:1b,equipment:{head:{id:stone_button}}}";
            run("summon husk 0.5 100 2.5" + quiet, "summon husk 1.4 100 2.5" + quiet);
            aimAt(0.5, 101, 2.5);
            game.waitTicks(20);
            input.pressMouse(LEFT);
            game.waitTicks(4);
            check("sword sweeps still work", hurt().equals("husk husk"), hurt());
            if (dedicated) {
                run("kill @e[type=husk]", "clear @a");
                on(() -> Critical.active = true);
                float crit = pigDamage(() -> input.pressMouse(LEFT));
                check("Critical still works", crit > 1.4 && crit < 1.6, crit);
                return;
            }
            input.pressKey(MENU);
            game.waitTicks(2);
            openSettings(21);
            game.takeScreenshot("settings-anti-hunger");
            input.pressKey(ESC);
            input.pressKey(MENU);
            game.waitTicks(2);
        });
        section("toggle sneak", () -> {
            arena();
            Supplier<Boolean> sneaking = () -> {
                game.waitTicks(5);
                return serverMe(p -> p.isShiftKeyDown() && p.isCrouching());
            };
            boolean before = sneaking.get();
            on(() -> ToggleSneak.active = true);
            boolean plain = sneaking.get();
            input.pressKey(MENU);
            boolean menu = sneaking.get();
            if (!dedicated) {
                openSettings(22);
                game.takeScreenshot("settings-toggle-sneak");
                input.pressKey(ESC);
            }
            input.pressKey(MENU);
            game.waitTicks(2);
            input.pressKey(InputConstants.KEY_E);
            boolean inventory = sneaking.get() && game.computeOnClient(mc -> ScreenAccess.get(mc) != null);
            input.pressKey(ESC);
            game.waitTicks(2);
            on(Freecam::toggle);
            boolean freecam = sneaking.get();
            if (!dedicated) game.takeScreenshot("freecam-sneak");
            on(() -> ToggleSneak.active = false);
            boolean stops = !sneaking.get();
            on(() -> { ToggleSneak.active = true; });
            boolean again = sneaking.get();
            on(Freecam::toggle);
            boolean after = sneaking.get();
            check("sneaks everywhere", !before && plain && menu && inventory && freecam && again && after,
                    plain + " menu " + menu + " inventory " + inventory + " freecam " + freecam + " " + again + " after " + after);
            check("stops in Freecam too", stops, "");
            run("fill -12 99 6 12 99 12 air", "tp @a 0.5 100 3.5 0 0");
            input.holdKeyFor(W, 60);
            game.waitTicks(5);
            check("holds you at an edge", me(p -> p.getY()) == 100 && me(p -> p.getZ()) > 5.9, me(p -> p.getZ()));
            on(Fly::toggle);
            game.waitTicks(20);
            double y = me(p -> p.getY());
            game.waitTicks(30);
            double later = me(p -> p.getY());
            input.holdKeyFor(InputConstants.KEY_LSHIFT, 10);
            double down = me(p -> p.getY());
            check("flying only goes down with Shift", y > 100.2 && later == y && down < later - 0.5, y + " " + later + " " + down);
            on(Fly::toggle);
            arena();
            on(() -> ToggleSneak.active = false);
            game.waitTicks(5);
            run("summon pig 0.5 100 3.5 {NoAI:1b,Silent:1b,equipment:{saddle:{id:saddle}}}", "ride @p mount @e[type=pig,limit=1]");
            on(() -> ToggleSneak.active = true);
            game.waitTicks(20);
            check("doesn't throw you off what you ride", serverMe(p -> p.isPassenger()) && me(p -> p.isPassenger()), "");
            run("ride @p dismount");
            check("and goes on after", sneaking.get(), "");
            server.runOnServer(s -> s.getPlayerList().getPlayers().get(0).setShiftKeyDown(false));
            game.waitTicks(15);
            check("reminds a server that forgot", sneaking.get(), "");
            on(() -> ToggleSneak.active = false);
            check("stands up again", !sneaking.get(), "");
        });
        section("spectate", () -> {
            arena();
            run("item replace entity @a weapon.mainhand with iron_sword");
            on(Spectate::toggle);
            check("needs someone to spectate", game.computeOnClient(mc -> !Spectate.active && Toast.isSaying()), "");
            if (!dedicated) {
                input.pressKey(MENU);
                game.waitTicks(2);
                game.takeScreenshot("spectate-nobody");
                openSettings(23);
                clickMenu(344, 101);
                game.takeScreenshot("settings-spectate");
                check("the damage setting", game.computeOnClient(mc -> !Config.spectateStop), "");
                clickMenu(344, 101);
                clickMenu(344, 149);
                game.takeScreenshot("spectate-listening");
                input.pressKey(InputConstants.KEY_F); // swaps hands
                clickMenu(344, 125);
                input.pressKey(InputConstants.KEY_G); // Speed's
                game.waitTicks(1);
                game.takeScreenshot("spectate-keys");
                check("picking its keys", game.computeOnClient(mc -> QualityOfCraft.spectatePreviousKey.saveString()
                        + QualityOfCraft.spectateNextKey.saveString()).equals("key.keyboard.gkey.keyboard.f"), "");
                on(() -> {
                    QualityOfCraft.spectatePreviousKey.setKey(InputConstants.getKey("key.keyboard.q"));
                    QualityOfCraft.spectateNextKey.setKey(InputConstants.getKey("key.keyboard.e"));
                    KeyMapping.resetMapping();
                });
                input.pressKey(ESC);
                input.pressKey(MENU);
                game.waitTicks(2);
            }
            // Only your own game knows about these two, which is all the module needs
            game.runOnClient(mc -> {
                for (int i = 0; i < 2; i++) {
                    var fake = new net.minecraft.client.player.RemotePlayer(mc.level,
                            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), i == 0 ? "Alice" : "bob"));
                    fake.setId(1_000_000 + i);
                    fake.snapTo(i == 0 ? 0.5 : 8.5, 100, i == 0 ? 6.5 : 0.5, i == 0 ? 180 : 90, 10);
                    fake.setYHeadRot(fake.getYRot());
                    fake.yHeadRotO = fake.getYRot();
                    if (i == 0) {
                        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_AXE));
                        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD));
                        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET));
                        var chest = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE);
                        chest.setDamageValue(300);
                        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, chest);
                        fake.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLDEN_BOOTS));
                        fake.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(11);
                        fake.setHealth(7);
                    } else {
                        fake.setHealth(14);
                    }
                    mc.level.addEntity(fake);
                }
            });
            game.waitTicks(3);
            Supplier<String> camera = () -> game.computeOnClient(mc -> {
                var at = WorldAccess.camera(mc);
                return Math.round(at.position().x * 10) / 10.0 + " " + Math.round(at.position().z * 10) / 10.0 + " " + Math.round(at.yRot());
            });
            double z = me(p -> p.getZ());
            float yaw = me(p -> p.getYRot());
            on(Spectate::toggle);
            game.waitTicks(5);
            String alice = camera.get(), first = game.computeOnClient(mc -> Spectate.label());
            game.waitTicks(10); // until the hands are up
            if (!dedicated) {
                game.takeScreenshot("spectate-alice");
                // The locator bar shows these, one above and one below so they get arrows, and air bubbles
                for (String at : new String[] {"-8 140", "8 60", "0 100"}) {
                    run("summon armor_stand " + at + " -11 {NoGravity:1b,attributes:[{id:\"minecraft:waypoint_transmit_range\",base:1000}]}");
                }
                game.runOnClient(mc -> mc.level.getEntity(1_000_000).setAirSupply(150));
                game.waitTicks(5);
                game.takeScreenshot("spectate-locator");
                game.runOnClient(mc -> mc.level.getEntity(1_000_000).setAirSupply(300));
            }
            input.pressKey(InputConstants.KEY_E);
            game.waitTicks(3);
            String bob = camera.get(), second = game.computeOnClient(mc -> Spectate.label());
            boolean shut = game.computeOnClient(mc -> ScreenAccess.get(mc) == null);
            game.waitTicks(10);
            if (!dedicated) game.takeScreenshot("spectate-bob");
            input.pressKey(InputConstants.KEY_E);
            game.waitTicks(3);
            String around = camera.get();
            input.pressKey(InputConstants.KEY_Q);
            game.waitTicks(3);
            String back = camera.get();
            String held = serverMe(p -> p.getMainHandItem().getItem().toString());
            check("Q and E switch players", alice.equals("0.5 6.5 180") && bob.equals("8.5 0.5 90") && around.equals(alice) && back.equals(bob)
                    && shut && held.equals("minecraft:iron_sword"), alice + " / " + bob + " / " + around + " / " + back + " / " + shut + " " + held);
            check("says which one it is", first.equals("Alice (1/2)") && second.equals("bob (2/2)"), first + ", " + second);
            if (!dedicated) { // the keys picked in the menu
                on(() -> {
                    QualityOfCraft.spectatePreviousKey.setKey(InputConstants.getKey("key.keyboard.g"));
                    QualityOfCraft.spectateNextKey.setKey(InputConstants.getKey("key.keyboard.f"));
                    KeyMapping.resetMapping();
                });
                input.pressKey(InputConstants.KEY_F);
                game.waitTicks(3);
                String f = camera.get();
                input.pressKey(InputConstants.KEY_G);
                game.waitTicks(3);
                String g = camera.get();
                check("other keys work, and only for this", f.equals(alice) && g.equals(bob) && !game.computeOnClient(mc -> Speed.active)
                        && serverMe(p -> p.getOffhandItem().isEmpty()), f + " / " + g);
                on(() -> {
                    QualityOfCraft.spectatePreviousKey.setKey(InputConstants.getKey("key.keyboard.q"));
                    QualityOfCraft.spectateNextKey.setKey(InputConstants.getKey("key.keyboard.e"));
                    KeyMapping.resetMapping();
                });
            }
            game.runOnClient(mc -> mc.player.turn(200, 0));
            game.waitTicks(2);
            String still = camera.get();
            input.pressKey(InputConstants.KEY_F5);
            game.waitTicks(3);
            String behind = camera.get();
            game.runOnClient(mc -> mc.player.turn(-400, 100));
            game.waitTicks(3);
            String orbit = camera.get();
            if (!dedicated) game.takeScreenshot("spectate-f5");
            input.pressKey(InputConstants.KEY_F5);
            game.waitTicks(3);
            String front = camera.get();
            check("F5 lets you look around", still.equals(bob) && behind.equals("12.4 0.5 90") && orbit.endsWith(" 30") && front.endsWith(" 210"),
                    still + " / " + behind + " / " + orbit + " / " + front);
            input.holdKeyFor(W, 10);
            input.pressMouse(LEFT);
            check("your body stays put", Math.abs(me(p -> p.getZ()) - z) < 0.01 && me(p -> p.getYRot()) == yaw, me(p -> p.getZ()) + " " + me(p -> p.getYRot()));
            StringBuilder left = new StringBuilder();
            for (int key : new int[] {InputConstants.KEY_ESCAPE, InputConstants.KEY_LCONTROL, InputConstants.KEY_RCONTROL}) {
                input.pressKey(key);
                game.waitTicks(3);
                boolean out = game.computeOnClient(mc -> !Spectate.active && ScreenAccess.get(mc) == null);
                left.append(out);
                on(Spectate::toggle);
                game.waitTicks(2);
            }
            check("Esc and Ctrl leave", left.toString().equals("truetruetrue"), left);
            on(Freecam::toggle);
            boolean swapped = game.computeOnClient(mc -> !Spectate.active && Freecam.active);
            on(Freecam::toggle);
            if (!dedicated) game.takeScreenshot("spectate-done");
            on(Spectate::toggle);
            game.waitTicks(3);
            on(() -> Config.spectateStop = false);
            run("damage @a[limit=1] 1");
            game.waitTicks(3);
            boolean stays = game.computeOnClient(mc -> Spectate.active);
            on(() -> Config.spectateStop = true);
            game.waitTicks(15);
            check("can keep going when hurt", stays && game.computeOnClient(mc -> Spectate.active), stays);
            run("damage @a[limit=1] 1");
            game.waitTicks(3);
            check("stops when you take damage", game.computeOnClient(mc -> !Spectate.active && Toast.isSaying()
                    && mc.options.getCameraType().isFirstPerson()), "");
            game.waitTicks(15);
            on(Spectate::toggle);
            game.waitTicks(2);
            game.runOnClient(mc -> mc.level.removeEntity(1_000_000, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED));
            game.waitTicks(3);
            String next = camera.get(), only = game.computeOnClient(mc -> Spectate.label());
            game.runOnClient(mc -> mc.level.removeEntity(1_000_001, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED));
            game.waitTicks(3);
            check("moves on when they leave, and stops after the last", swapped && next.equals(bob) && only.equals("bob (1/1)")
                    && game.computeOnClient(mc -> !Spectate.active && mc.options.getCameraType().isFirstPerson()), swapped + " " + next);
            input.pressKey(InputConstants.KEY_E);
            game.waitTicks(3);
            boolean inventory = game.computeOnClient(mc -> ScreenAccess.get(mc) != null);
            input.pressKey(ESC);
            game.waitTicks(2);
            input.pressKey(InputConstants.KEY_Q);
            game.waitTicks(5);
            check("E and Q work as usual again", inventory && serverMe(p -> p.getMainHandItem().isEmpty()), inventory);
        });
        section("tab list", () -> {
            if (!dedicated) return; // there's no list alone
            arena();
            game.runOnClient(mc -> clearNotices(mc));
            input.holdKey(InputConstants.KEY_TAB);
            game.waitTicks(3);
            game.takeScreenshot("tab-plain");
            game.runOnClient(mc -> {
                var fake = new net.minecraft.client.player.RemotePlayer(mc.level,
                        new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "Alice"));
                fake.setId(1_000_000);
                fake.snapTo(0.5, 100, 6.5, 180, 10);
                mc.level.addEntity(fake);
                Spectate.toggle();
            });
            game.waitTicks(3);
            game.takeScreenshot("tab-spectate");
            input.pressKey(G);
            game.waitTicks(3);
            game.takeScreenshot("tab-both");
            on(Spectate::disable);
            game.waitTicks(3);
            game.takeScreenshot("tab-toast");
            input.releaseKey(InputConstants.KEY_TAB);
            game.waitTicks(60);
            check("the list moves back", game.computeOnClient(mc -> Toast.room()) == 0f, "");
            game.runOnClient(mc -> mc.level.removeEntity(1_000_000, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED));
        });
        section("hitboxes", () -> {
            arena();
            run("summon pig 0.5 100 3.0 {NoAI:1b,Silent:1b,Health:10f}");
            aimAt(1.0, 100.6, 2.55); // just past the pig's side
            boolean off = aimingAtPig();
            on(() -> Hitboxes.active = true);
            game.waitTicks(3);
            boolean players = aimingAtPig();
            on(() -> Hitboxes.targets.add("minecraft:pig"));
            game.waitTicks(3);
            boolean pig = aimingAtPig();
            input.pressMouse(LEFT);
            game.waitTicks(4);
            float hp = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(LivingEntity.class,
                    new AABB(-5, 95, -5, 5, 105, 5), e -> !(e instanceof ServerPlayer)).get(0).getHealth());
            on(() -> Hitboxes.targets.remove("minecraft:pig"));
            check("Hitboxes only grows what you picked", !off && !players && pig, off + " " + players + " " + pig);
            check("and that hit counts", hp < 10, hp);
            run("kill @e[type=pig]", "summon pig 0.5 100 6.0 {NoAI:1b,Silent:1b,Health:10f}");
            aimAt(2.0, 101, 2.5); // the pig is 5 blocks away and well to the side
            boolean small = aimingAtPig();
            on(() -> { Hitboxes.targets.add("minecraft:pig"); Setting.HITBOX_SCALE.set(10); });
            game.waitTicks(3);
            boolean big = aimingAtPig();
            on(() -> { Hitboxes.targets.remove("minecraft:pig"); Config.hitboxScale = 1.25; });
            check("Hitboxes at 10x", !small && big, small + " " + big);
        });
        section("auto totem", () -> {
            totemStart();
            on(() -> AutoTotem.active = true);
            game.waitTicks(10);
            String calm = hands();
            run("damage @a[limit=1] 12");
            game.waitTicks(15);
            String low = hands();
            run("damage @a[limit=1] 100");
            game.waitTicks(25); // hurt again once the first hit's protection wears off
            run("damage @a[limit=1] 100");
            game.waitTicks(5);
            check("Smart waits until you're low", calm.equals("iron_sword torch") && low.equals("iron_sword totem_of_undying"),
                    calm + " / " + low);
            check("Auto Totem saves you twice", serverMe(p -> p.isAlive()), health());

            totemStart();
            run("summon tnt 2.5 100 0.5 {fuse:200}");
            game.waitTicks(10);
            String tnt = hands();
            totemStart();
            run("tp @a 0.5 150 0.5");
            for (int i = 0; i < 100 && me(p -> p.fallDistance) < 20; i++) game.waitTick();
            game.waitTicks(4);
            String falling = hands();
            on(() -> Config.totemStrict = true);
            totemStart();
            game.waitTicks(10);
            String strict = hands();
            on(() -> { Config.totemStrict = false; AutoTotem.active = false; });
            check("TNT, falling and Strict", (tnt + falling + strict).equals("iron_sword totem_of_undying".repeat(3)),
                    tnt + " / " + falling + " / " + strict);
            run("effect clear @a", "clear @a");
        });
        section("friends", () -> {
            arena();
            game.runOnClient(mc -> {
                String[] names = {"Alice", "bob"};
                for (int i = 0; i < 2; i++) {
                    var fake = new net.minecraft.client.player.RemotePlayer(mc.level,
                            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), names[i]));
                    fake.setId(1_000_000 + i);
                    fake.snapTo(1.5 - 2 * i, 100, 5.5, 180, 0);
                    mc.level.addEntity(fake);
                }
            });
            look(0, 0);
            String before = friendly();
            on(() -> { Friends.toggle("ALICE"); Esp.active = Tracers.active = true; });
            String one = friendly();
            if (!dedicated) game.takeScreenshot("friends-esp");
            on(() -> { Esp.marks.showFriends = false; Tracers.marks.friend.color = 0x5588FF; });
            String hidden = friendly();
            on(() -> { Friends.toggle("alice"); Esp.marks.showFriends = true; Tracers.marks.friend.color = Marks.FRIEND; });
            String after = friendly();
            on(() -> Esp.active = Tracers.active = false);
            check("friends are left alone and have their own color", before.equals("Alice true ff5555 bob true ff5555 ")
                    && one.equals("Alice false 55ff55 55ff55 bob true ff5555 ff5555 ")
                    && hidden.equals("Alice false ffffffff 5588ff bob true ff5555 ff5555 ")
                    && after.equals("Alice true ff5555 ff5555 bob true ff5555 ff5555 "), before + "| " + one + "| " + hidden + "| " + after);
            game.runOnClient(mc -> {
                for (int i = 0; i < 2; i++) mc.level.removeEntity(1_000_000 + i, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            });
            if (dedicated) return;
            input.pressKey(MENU);
            game.waitTicks(2);
            clickMenu(50, 101);
            game.takeScreenshot("friends-empty");
            clickMenu(230, 49);
            input.typeChars("Alice");
            input.pressKey(InputConstants.KEY_RETURN);
            input.typeChars("bob");
            game.waitTicks(1);
            game.takeScreenshot("friends-typing");
            clickMenu(387, 49);
            String both = game.computeOnClient(mc -> String.join(",", Friends.names));
            clickMenu(190, 75);
            String without = game.computeOnClient(mc -> String.join(",", Friends.names));
            String me = game.computeOnClient(mc -> mc.player.getScoreboardName()); // the only one here with a face
            on(() -> Friends.toggle(me));
            game.waitTicks(1);
            game.takeScreenshot("friends");
            on(() -> Friends.toggle(me));
            clickMenu(190, 75);
            String kept = game.computeOnClient(mc -> { Friends.names.clear(); Config.load(); return String.join(",", Friends.names); });
            check("adding and removing friends", both.equals("Alice,bob") && without.equals("bob") && kept.equals("Alice,bob"),
                    both + " " + without + " " + kept);
            on(() -> { Friends.toggle("Alice"); Friends.toggle("bob"); });
            clickMenu(50, 20);
            openSettings(18);
            clickMenu(344, 125); // friends off
            clickMenu(344, 149); // their color
            clickMenu(406, 74); // rainbow
            game.waitTicks(1);
            game.takeScreenshot("friends-color");
            input.pressKey(ESC);
            game.waitTicks(1);
            game.takeScreenshot("settings-esp-friends");
            String saved = game.computeOnClient(mc -> { Config.load(); return Esp.marks.showFriends + " " + Esp.marks.friend.save() + " " + Tracers.marks.friend.save(); });
            check("friends have their own color setting", saved.equals("false 155FF55 55FF55"), saved);
            clickMenu(344, 125);
            on(() -> { Esp.marks.friend.rainbow = false; Config.save(); });
            input.pressKey(ESC);
            clickMenu(50, 47);
            clickMenu(405, 175); // rainbow
            game.waitTicks(1);
            game.takeScreenshot("theme-rainbow");
            boolean rainbow = game.computeOnClient(mc -> { Config.themeRainbow = false; Config.load(); return Config.themeRainbow; });
            clickMenu(133, 175);
            check("rainbow theme", rainbow && game.computeOnClient(mc -> !Config.themeRainbow && Config.themeHue == Theme.PINK_HUE), "");
            clickMenu(50, 75);
            game.waitTicks(1);
            game.takeScreenshot("config-list");
            clickMenu(50, 20);
            input.pressKey(MENU);
            game.waitTicks(2);
        });
        section("enabled list", () -> {
            if (dedicated) return;
            arena();
            input.pressKey(InputConstants.KEY_N);
            game.waitTicks(2);
            check("N turns Aim Assist on", game.computeOnClient(mc -> AimAssist.active), "");
            on(() -> { Speed.active = Esp.active = KillAura.active = NoFallDamage.active = true; Toast.clear(); });
            game.waitTicks(2);
            game.takeScreenshot("enabled");
            game.runOnClient(mc -> { // an F3 line that always shows, like a counter for your FPS
                mc.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.FPS,
                        net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.ALWAYS_ON);
            });
            game.waitTicks(2);
            boolean withFps = game.computeOnClient(mc -> EnabledList.isShown());
            run("effect give @a speed 100 1");
            game.takeScreenshot("enabled-fps");
            game.runOnClient(mc -> {
                mc.debugEntries.setOverlayVisible(true);
            });
            game.waitTicks(2);
            boolean withF3 = game.computeOnClient(mc -> EnabledList.isShown());
            game.runOnClient(mc -> {
                mc.debugEntries.setOverlayVisible(false);
                mc.debugEntries.setStatus(net.minecraft.client.gui.components.debug.DebugScreenEntries.FPS,
                        net.minecraft.client.gui.components.debug.DebugScreenEntryStatus.IN_OVERLAY);
            });
            check("shown next to an FPS counter, but not with F3", withFps && !withF3, withFps + " " + withF3);
            run("effect give @a speed 100 1", "effect give @a hunger 100");
            on(() -> Config.legacyMenu = true);
            game.waitTicks(10);
            game.takeScreenshot("enabled-dark");
            on(() -> { Config.legacyMenu = false; Config.listBackground = 100; Config.listColor = "rainbow"; Config.listFont = "code"; });
            game.waitTicks(2);
            game.takeScreenshot("enabled-own-look");
            on(() -> { Config.resetList(); Config.hideEffects = true; });
            game.waitTicks(2);
            game.takeScreenshot("enabled-no-effects");
            on(() -> { Config.hideEffects = false; Config.hideEnabled = true; });
            game.waitTicks(2);
            game.takeScreenshot("enabled-off");
            on(() -> { Config.hidePopups = true; Toast.clear(); });
            input.pressKey(InputConstants.KEY_N);
            game.waitTicks(2);
            game.takeScreenshot("no-popup");
            on(() -> { Config.hideEnabled = Config.hidePopups = false; Speed.active = Esp.active = KillAura.active = NoFallDamage.active = AimAssist.active = false; });
            run("effect clear @a");
        });
        section("color mixer", () -> {
            if (dedicated) return;
            input.pressKey(MENU);
            game.waitTicks(2);
            clickMenu(50, 47);
            game.takeScreenshot("dropper-theme");
            clickMenu(409, 201);
            game.takeScreenshot("mixer-start");
            String[] numbers = {"0", "255", "184"};
            for (int i = 0; i < 3; i++) {
                clickMenu(326, 52 + i * 28);
                input.typeChars(numbers[i]);
                if (i == 1) game.takeScreenshot("mixer-typing");
                input.pressKey(InputConstants.KEY_RETURN);
            }
            game.waitTicks(1);
            game.takeScreenshot("mixer");
            String typed = game.computeOnClient(mc -> { Config.load(); return Integer.toHexString(Config.themeCustom) + " " + Integer.toHexString(Theme.color(Theme.PINK)); });
            check("a mixed theme color", typed.equals("ffb8 ff00ffb8"), typed);
            clickMenu(205, 122); // the middle of the square
            String middle = game.computeOnClient(mc -> Integer.toHexString(Config.themeCustom));
            clickMenu(145, 216); // an eighth into the bar
            String turned = game.computeOnClient(mc -> Integer.toHexString(Config.themeCustom));
            clickMenu(415, 108); // all the way up on blue
            String slid = game.computeOnClient(mc -> Integer.toHexString(Config.themeCustom));
            check("the square, bar and sliders", middle.matches("[34].[78].[67].") && turned.matches("[78].[67].[34].")
                    && slid.equals(turned.substring(0, 4) + "ff"), middle + " " + turned + " " + slid);
            for (int color : new int[] {0x000000, 0xFFFFFF, 0x104020, 0xFFFF00, 0x00FFB8, 0xFF0000}) {
                on(() -> Config.themeCustom = color);
                game.waitTicks(1);
                input.pressKey(ESC);
                game.waitTicks(1);
                on(() -> { Config.themeCustom = color; Freecam.active = false; Speed.active = true; });
                clickMenu(50, 20);
                game.waitTicks(1);
                game.takeScreenshot("mixed-" + Integer.toHexString(color));
                clickMenu(50, 47);
                clickMenu(409, 201);
                on(() -> Speed.active = false);
            }
            input.pressKey(ESC);
            clickMenu(133, 175); // pink again
            check("picking another color ends it", game.computeOnClient(mc -> Config.themeCustom == -1 && Theme.color(Theme.PINK) == Theme.PINK), "");
            clickMenu(364, 121);
            clickMenu(409, 199);
            clickMenu(326, 52);
            input.typeChars("20");
            input.pressKey(InputConstants.KEY_RETURN);
            clickMenu(326, 136); // alpha
            input.typeChars("128");
            input.pressKey(InputConstants.KEY_RETURN);
            game.waitTicks(1);
            game.takeScreenshot("mixer-list");
            input.pressKey(ESC);
            game.waitTicks(1);
            game.takeScreenshot("mixer-list-done");
            String list = game.computeOnClient(mc -> { Config.load(); return Config.listColor + " " + Config.listTransparency; });
            check("the module display's color", list.equals("#148AE6 50"), list);
            on(() -> { Config.resetList(); Config.save(); });
            input.pressKey(ESC);
            clickMenu(50, 20);
            openSettings(17); // Tracers
            clickMenu(344, 149); // friends' color
            clickMenu(409, 104);
            clickMenu(326, 136);
            input.typeChars("64");
            input.pressKey(InputConstants.KEY_RETURN);
            game.waitTicks(1);
            game.takeScreenshot("mixer-mark");
            String faint = game.computeOnClient(mc -> { Config.load(); return Tracers.marks.friend.save() + " " + Integer.toHexString(Tracers.marks.friend.argb()); });
            check("a see-through tracer", faint.equals("55FF55@40 4055ff55"), faint);
            input.pressKey(ESC);
            game.waitTicks(1);
            game.takeScreenshot("dropper-mark");
            on(() -> { Tracers.marks.friend.alpha = 255; Config.save(); });
            input.pressKey(ESC);
            input.pressKey(ESC);
            clickMenu(50, 20);
            input.pressKey(MENU);
            game.waitTicks(2);
        });
        section("blink", () -> {
            arena();
            run("fill -3 99 -12 3 99 60 stone", "fill -3 100 -12 3 106 60 air", "tp @a 0.5 100 -10 0 0");
            game.waitTicks(25);
            Supplier<Double> seen = () -> serverMe(p -> p.getZ());
            on(Blink::toggle);
            double from = seen.get();
            input.holdKey(InputConstants.KEY_LCONTROL);
            input.holdKey(W);
            game.waitTicks(150); // long enough for the server to kick you if it thought you were floating
            double frozen = seen.get(), here = me(p -> p.getZ());
            check("Blink keeps you still on the server", Math.abs(frozen - from) < 0.01 && here > from + 30, from + " " + frozen + " " + here);
            on(Blink::toggle); // still running
            game.waitTicks(1);
            input.releaseKey(W);
            input.releaseKey(InputConstants.KEY_LCONTROL);
            int ticks = 0;
            while (ticks++ < 100 && Math.abs(seen.get() - me(p -> p.getZ())) > 0.05) game.waitTick();
            game.waitTicks(10);
            double end = seen.get(), mine = me(p -> p.getZ());
            check("then the server catches up without putting you back", mine >= here && Math.abs(end - mine) < 0.05 && ticks < 40,
                    here + " " + end + " " + mine + " in " + ticks + " ticks");

            run("tp @a 0.5 100 -10 0 0");
            game.waitTicks(25);
            input.holdKey(InputConstants.KEY_SPACE);
            game.waitTicks(3);
            on(Blink::toggle); // on the way up
            input.releaseKey(InputConstants.KEY_SPACE);
            game.waitTicks(20);
            input.holdKey(W);
            game.waitTicks(110);
            input.releaseKey(W);
            double jumped = seen.get(), walked = me(p -> p == null ? -99.0 : p.getZ());
            check("turning it on in the air is not kicked", jumped < -9 && walked > jumped + 10, jumped + " " + walked);
            run("tp @a 0.5 100 30 0 0");
            game.waitTicks(5);
            on(Blink::toggle);
            game.waitTicks(20);
            check("what you did before a teleport is dropped", Math.abs(seen.get() - 30.5) < 0.05 && Math.abs(me(p -> p.getZ()) - 30.5) < 0.05, seen.get());
            on(Blink::toggle);
            input.holdKey(W);
            game.waitTicks(10);
            input.releaseKey(W);
            run("kill @a");
            game.waitTicks(5);
            on(() -> Minecraft.getInstance().player.respawn());
            game.waitTicks(20);
            check("it turns off when you die", game.computeOnClient(mc -> !Blink.active && mc.player.isAlive()), "");
            on(() -> { ScreenAccess.set(Minecraft.getInstance(), null); });
            game.waitTicks(3);
            if (dedicated) return;
            input.pressKey(MENU);
            game.waitTicks(2);
            openSettings(25);
            game.takeScreenshot("settings-blink");
            input.pressKey(ESC);
            input.pressKey(MENU);
            game.waitTicks(2);
        });
        section("favorites", () -> {
            if (dedicated) return;
            input.pressKey(MENU);
            game.waitTicks(2);
            clickMenu(50, 20);
            input.scroll(60);
            game.waitTicks(1);
            rightClickMenu(300, 45); // Speed, second in the list
            game.takeScreenshot("module-options");
            clickMenu(320, 55);
            check("favorites come first", game.computeOnClient(mc -> ModuleList.order().get(0) == MenuScreen.SPEED && ModuleList.order().get(1) == MenuScreen.FREECAM
                    && ModuleList.order().size() == MenuScreen.MODULE_COUNT), "");
            game.takeScreenshot("module-favorite");
            boolean before = game.computeOnClient(mc -> Speed.active);
            clickMenu(150, 45);
            check("and clicking works where they are now", game.computeOnClient(mc -> Speed.active) != before, "");
            clickMenu(150, 45);
            rightClickMenu(150, 45);
            clickMenu(170, 72); // rename
            input.typeChars("Zoomies");
            game.waitTicks(1);
            game.takeScreenshot("module-renaming");
            input.pressKey(InputConstants.KEY_RETURN);
            game.waitTicks(1);
            String saved = game.computeOnClient(mc -> { Config.load(); return MenuScreen.moduleName(MenuScreen.SPEED) + ModuleList.favorites; });
            check("a new name", saved.equals("Zoomies[1]"), saved);
            String kept = game.computeOnClient(mc -> {
                Profiles.Profile without = Profiles.create(), with = Profiles.create();
                boolean off = !without.parts.contains(Profiles.Part.NAMES);
                Profiles.setPart(with, Profiles.Part.NAMES, true);
                ModuleList.rename(MenuScreen.SPEED, "Other");
                Profiles.load(without);
                String names = off + " " + MenuScreen.moduleName(MenuScreen.SPEED);
                Profiles.load(with);
                names += " " + MenuScreen.moduleName(MenuScreen.SPEED);
                Profiles.delete(without);
                Profiles.delete(with);
                return names;
            });
            check("profiles only keep names if you ask", kept.equals("true Other Zoomies"), kept);
            rightClickMenu(150, 45);
            game.takeScreenshot("module-options-renamed");
            clickMenu(170, 89); // the usual name again
            rightClickMenu(150, 45);
            clickMenu(170, 55); // not a favorite
            String usual = game.computeOnClient(mc -> MenuScreen.moduleName(MenuScreen.SPEED) + ModuleList.favorites);
            check("and back", usual.equals("SPEED[]"), usual);

            clickMenu(50, 47);
            clickMenu(364, 121); // module display
            game.takeScreenshot("display-page");
            clickMenu(299, 49); // smaller
            clickMenu(389, 70); // more transparent
            clickMenu(389, 91);
            clickMenu(344, 112); // font
            clickMenu(344, 133); // bar
            clickMenu(405, 179); // rainbow
            game.takeScreenshot("display-page-changed");
            String look = game.computeOnClient(mc -> { Config.load(); return Config.listSize + " " + Config.listTransparency + " " + Config.listBackground
                    + " " + !Config.listFont.equals("menu") + " " + Config.listBar + " " + Config.listColor; });
            check("the list's look", look.equals("60 10 10 true false rainbow"), look);
            clickMenu(390, 25); // reset
            input.pressKey(ESC);
            clickMenu(50, 75);
            for (int[] at : new int[][] {{190, 162}, {340, 162}, {190, 187}}) clickMenu(at[0], at[1]);
            game.takeScreenshot("config-hidden");
            check("hiding things", game.computeOnClient(mc -> Config.hideEnabled && Config.hidePopups && Config.hideEffects && Config.listSize == 65), "");
            for (int[] at : new int[][] {{190, 162}, {340, 162}, {190, 187}}) clickMenu(at[0], at[1]);
            clickMenu(50, 20);
            input.pressKey(MENU);
            game.waitTicks(2);
        });
        section("aim assist", () -> {
            arena();
            String still = " {NoAI:1b,Silent:1b,PersistenceRequired:1b,equipment:{head:{id:stone_button}}}";
            // 45 degrees to the left. The cow is nearer to the crosshair, but isn't on the list.
            run("summon husk 2.3 100 2.3" + still, "summon cow 1.5 100 3.5 {NoAI:1b,Silent:1b}");
            look(0, -20);
            game.waitTicks(5);
            double[] off = aim();
            on(() -> AimAssist.active = true);
            game.waitTicks(1);
            double[] start = aim();
            double[] end = assisted();
            check("Aim Assist turns to the target", off[0] > 40 && start[0] > end[0] + 5 && end[0] < 1.5,
                    off[0] + " -> " + start[0] + " -> " + end[0] + " after " + end[1] + " ticks");
            check("and ends up aiming at it", game.computeOnClient(mc -> mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit
                    && Hitboxes.id(hit.getEntity().getType()).equals("minecraft:husk")), "");
            if (!dedicated) game.takeScreenshot("aim-assist");
            input.pressKey(MENU);
            game.waitTicks(3);
            look(0, 0);
            game.waitTicks(20);
            double inMenu = me(p -> p.getYRot());
            input.pressKey(MENU);
            on(() -> { AimAssist.active = false; Config.aimAngle = 30; });
            look(0, 0);
            on(() -> AimAssist.active = true);
            game.waitTicks(20);
            double tooWide = me(p -> p.getYRot());
            on(() -> { Config.aimAngle = 60; Config.aimRange = 1; });
            game.waitTicks(20);
            double tooFar = me(p -> p.getYRot());
            on(() -> Config.aimRange = 6);
            on(() -> AimAssist.active = false);
            run("fill 1 100 1 1 102 1 stone");
            game.waitTicks(10);
            on(() -> AimAssist.active = true);
            game.waitTicks(20);
            double hidden = me(p -> p.getYRot());
            on(() -> AimAssist.active = false);
            check("leaves you alone otherwise", inMenu == 0 && tooWide == 0 && tooFar == 0 && hidden == 0,
                    inMenu + " " + tooWide + " " + tooFar + " " + hidden);
            if (dedicated) return;
            input.pressKey(MENU);
            game.waitTicks(2);
            openSettings(24);
            game.takeScreenshot("settings-aim");
            clickMenu(389, 101);
            clickMenu(340, 173);
            game.waitTicks(1);
            game.takeScreenshot("aim-list");
            input.pressKey(ESC);
            String kept = game.computeOnClient(mc -> {
                AimAssist.whitelist.clear();
                Config.aimStrength = 1;
                Config.load();
                return Config.aimStrength + " " + Config.aimRange + " " + Config.aimAngle + " " + AimAssist.whitelist.equals(KillAura.whitelist);
            });
            check("its settings are kept", kept.equals("5.0 6.0 60 true"), kept);
            on(() -> { Config.aimStrength = 4; Config.save(); });
            input.pressKey(ESC);
            input.pressKey(MENU);
            game.waitTicks(2);
        });
        section("kill aura", () -> {
            arena();
            String quiet = " {NoAI:1b,Silent:1b,PersistenceRequired:1b,equipment:{head:{id:stone_button}}}";
            run("summon husk 0.5 100 -1.5" + quiet, "summon husk 2.5 100 0.5" + quiet, "summon husk -5.5 100 0.5" + quiet,
                    "summon cow 0.5 100 2.5 {NoAI:1b,Silent:1b}");
            look(0, 0);
            game.waitTicks(15);
            on(() -> KillAura.active = true);
            game.waitTicks(3);
            on(() -> KillAura.active = false);
            game.waitTicks(3);
            String one = hurt();
            on(() -> { Config.auraTargets = 2; });
            game.waitTicks(15);
            on(() -> KillAura.active = true);
            game.waitTicks(3);
            on(() -> { KillAura.active = false; KillAura.first.add("minecraft:cow"); Config.auraTargets = 1; });
            game.waitTicks(3);
            String two = hurt();
            game.waitTicks(15);
            on(() -> KillAura.active = true);
            game.waitTicks(3);
            on(() -> { KillAura.active = false; KillAura.first.remove("minecraft:cow"); });
            game.waitTicks(3);
            String cow = hurt();
            check("Kill Aura hits one behind you", one.equals("husk"), one);
            check("2 targets hits both in range", two.equals("husk husk"), two);
            check("Target first goes first", cow.equals("cow husk husk"), cow);
            arena();
            on(() -> { KillAura.whitelist.add("minecraft:pig"); Critical.active = true; });
            look(0, 0);
            float crit = pigDamage(() -> {
                on(() -> KillAura.active = true);
                game.waitTicks(5);
                on(() -> Speed.active = false);
            });
            on(() -> { KillAura.whitelist.remove("minecraft:pig"); Critical.active = false; });
            check("Kill Aura works with Critical", crit > 1.4 && crit < 1.6, crit);
        });
        if (dedicated) return;
        section("new settings", () -> {
            input.pressKey(MENU);
            game.waitTicks(3);
            input.scroll(-6);
            game.waitTicks(2);
            game.takeScreenshot("menu-new-modules");
            for (int i = 0; i < 3; i++) {
                openSettings(11 + i); // X-Ray, Reach, Hitboxes
                game.takeScreenshot("settings-" + new String[] {"xray", "reach", "hitboxes"}[i]);
                if (i == 0) {
                    clickMenu(299, 101);
                    check("X-Ray transparency button", game.computeOnClient(mc -> Config.xrayTransparency) == 90, "");
                    clickMenu(389, 101);
                }
                if (i < 2) clickMenu(133, 25);
            }
            clickMenu(340, 125);
            game.takeScreenshot("entity-list");
            input.typeChars("zom");
            game.waitTicks(2);
            game.takeScreenshot("entity-search");
            clickMenu(180, 73);
            check("picking from the list", game.computeOnClient(mc -> Hitboxes.targets.size()) == 2,
                    game.computeOnClient(mc -> Hitboxes.targets.toString()));
            on(() -> Hitboxes.setTargets(List.of(Hitboxes.DEFAULT_TARGETS)));
            input.pressKey(ESC);
            game.waitTicks(1);
            input.pressKey(ESC);
            game.waitTicks(1);
            input.pressKey(MENU);
            game.waitTicks(2);
            check("menu closes again", game.computeOnClient(mc -> ScreenAccess.get(mc) == null), "");
        });
    }

    private void aim(int x, int y, int z) {
        double dx = x + 0.5 - me(p -> p.getX()), dy = y + 0.5 - me(p -> p.getEyeY()), dz = z + 0.5 - me(p -> p.getZ());
        look((float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
    }

    private int mineTime() {
        run("setblock 0 101 2 dirt");
        aim(0, 101, 2);
        input.holdMouse(LEFT);
        int t = 0;
        while (t < 100 && !airAt(0, 101, 2)) {
            game.waitTick();
            t++;
        }
        input.releaseMouse(LEFT);
        game.waitTicks(10);
        return t;
    }

    /** 26.2 moved these too. */
    private static void clearNotices(Minecraft mc) {
        for (Object from : new Object[] {mc, mc.gui}) {
            for (var method : from.getClass().getMethods()) {
                if (method.getReturnType() != net.minecraft.client.gui.components.toasts.ToastManager.class) continue;
                try {
                    ((net.minecraft.client.gui.components.toasts.ToastManager) method.invoke(from)).clear();
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }
}
