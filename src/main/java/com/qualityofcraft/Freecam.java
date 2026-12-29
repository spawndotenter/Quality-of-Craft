package com.qualityofcraft;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;

/** The camera flies on its own; the player gets an empty input so it stays put. */
public final class Freecam {
    public static boolean active;
    public static boolean waiting; // turned on outside a world, starts once you are in one
    public static double x, y, z;
    public static float yaw, pitch;
    public static ClientPlayerEntity owner;

    private static Input savedInput;
    private static Perspective savedPerspective;
    private static boolean savedCulling;
    private static long lastFrame;

    public static void toggle() {
        if (active) disable();
        else if (waiting) waiting = false;
        else if (MinecraftClient.getInstance().player == null) waiting = true;
        else enable();
    }

    private static void enable() {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;
        Spectate.disable();
        x = player.getX();
        y = player.getEyeY();
        z = player.getZ();
        yaw = player.getYaw();
        pitch = player.getPitch();

        savedInput = player.input;
        player.input = new Input();           // does nothing, so no walking or jumping
        savedPerspective = client.options.getPerspective();
        client.options.setPerspective(Perspective.THIRD_PERSON_BACK); // third person: shows you, hides the hand
        savedCulling = client.chunkCullingEnabled;
        client.chunkCullingEnabled = false;                     // stops chunks vanishing inside blocks

        owner = player;
        lastFrame = System.nanoTime();
        active = true;
    }

    public static void disable() {
        if (!active) return;
        active = false;
        MinecraftClient client = MinecraftClient.getInstance();
        owner.input = savedInput;
        client.options.setPerspective(savedPerspective);
        client.chunkCullingEnabled = savedCulling;
        owner = null;
    }

    public static void tick(MinecraftClient client) {
        if (waiting && client.player != null && client.currentScreen == null) {
            waiting = false;
            enable();
        }
        if (!active) return;
        // Left the world, respawned or changed dimension
        if (client.player != owner) {
            disable();
            return;
        }
        client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }

    /** Mouse movement turns the camera instead of the player. */
    public static void look(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
    }

    /** Called every frame so movement is smooth. */
    public static void move() {
        long now = System.nanoTime();
        double seconds = Math.min((now - lastFrame) / 1.0e9, 0.1);
        lastFrame = now;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen != null) return;
        GameOptions o = client.options;

        int forward = axis(o.forwardKey, o.backKey);
        int left = axis(o.leftKey, o.rightKey);
        int up = axis(o.jumpKey, o.sneakKey);
        double speed = o.sprintKey.isPressed() ? Config.fastSpeed : Config.speed; // blocks per second
        double step = speed * seconds;
        if (forward != 0 && left != 0) {
            step *= Math.sqrt(0.5);
        }
        double angle = Math.toRadians(yaw);
        x += (-Math.sin(angle) * forward + Math.cos(angle) * left) * step;
        z += (Math.cos(angle) * forward + Math.sin(angle) * left) * step;
        y += up * speed * seconds;
    }

    private static int axis(KeyBinding plus, KeyBinding minus) {
        return (plus.isPressed() ? 1 : 0) - (minus.isPressed() ? 1 : 0);
    }
}
