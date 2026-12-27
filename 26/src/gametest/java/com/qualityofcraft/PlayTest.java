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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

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

    private void section(String name, Runnable test) {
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
        Speed.active = AutoStep.active = Jesus.active = NoFallDamage.active = false;
        AutoSwing.active = Critical.active = AirJump.active = SpeedMine.active = false;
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

    private float health() {
        return serverMe(LivingEntity::getHealth);
    }

    private boolean trace;

    private void trace(String when) {
        if (!trace) return;
        System.out.println("@@QOC TRACE " + when + serverMe(p -> " y=" + p.getY() + " hp=" + p.getHealth() + " fire=" + p.getRemainingFireTicks()
                + " lava=" + p.isInLava() + " ground=" + p.onGround() + " by=" + p.getLastDamageSource()) + " client y=" + me(p -> p.getY()));
    }

    private float drop(int height) {
        trace("start");
        run("tp @a 0.5 " + (100 + height) + " 0.5");
        for (int i = 0; i < 200 && serverMe(p -> p.getY()) > 100.95; i++) {
            game.waitTick();
            trace("falling");
        }
        for (int i = 0; i < 10; i++) {
            game.waitTick();
            trace("landed");
        }
        return health();
    }

    private float pigDamage(Runnable hit) {
        run("kill @e[type=pig]", "summon pig 0.5 100 2.3 {NoAI:1b,Silent:1b,Health:10f}");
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
        double scale = game.computeOnClient(mc -> (double) mc.getWindow().getGuiScale());
        input.setCursorPos(x * scale, y * scale);
        game.waitTick();
        input.pressMouse(LEFT);
        game.waitTick();
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        game = context;
        input = context.getInput();
        System.out.println("@@QOC keys G=" + G + " W=" + W + " ~=" + MENU + " esc=" + ESC + " left=" + LEFT + " f8=" + InputConstants.KEY_F8 + " none=" + InputConstants.UNKNOWN.getValue());
        where = "menu: ";
        section("title screen", this::titleScreen);
        where = "singleplayer: ";
        try (var world = context.worldBuilder().create()) {
            server = world.getServer();
            game.waitTicks(60);
            modules(false);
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

    private void titleScreen() {
        game.waitForScreen(TitleScreen.class);
        game.waitTicks(40);
        int width = game.computeOnClient(mc -> mc.getWindow().getGuiScaledWidth());
        game.takeScreenshot("title");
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
                run("fill -4 99 -4 4 99 4 " + fluid);
                trace = dedicated && fluid.equals("lava");
                float hp = drop(25);
                trace = false;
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
            look(0, 0);
            if (!dedicated) game.takeScreenshot("packet-mine");
            check("Packet Mine queues 3", queued == 3, queued);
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
}
