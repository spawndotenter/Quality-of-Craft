package com.qualityofcraft;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;

/** The camera flies on its own; the player gets an empty input so it stays put. */
public final class Freecam {
    public static boolean active;
    public static boolean waiting; // turned on outside a world, starts once you are in one
    public static double x, y, z;
    public static float yaw, pitch;
    public static LocalPlayer owner;

    private static ClientInput savedInput;
    private static CameraType savedPerspective;
    private static boolean savedCulling;
    private static long lastFrame;

    public static void toggle() {
        if (active) disable();
        else if (waiting) waiting = false;
        else if (Minecraft.getInstance().player == null) waiting = true;
        else enable();
    }

    private static void enable() {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null) return;
        Spectate.disable();
        x = player.getX();
        y = player.getEyeY();
        z = player.getZ();
        yaw = player.getYRot();
        pitch = player.getXRot();

        savedInput = player.input;
        player.input = new ClientInput();           // does nothing, so no walking or jumping
        savedPerspective = client.options.getCameraType();
        client.options.setCameraType(CameraType.THIRD_PERSON_BACK); // third person: shows you, hides the hand
        savedCulling = client.smartCull;
        client.smartCull = false;                     // stops chunks vanishing inside blocks

        owner = player;
        lastFrame = System.nanoTime();
        active = true;
    }

    public static void disable() {
        if (!active) return;
        active = false;
        Minecraft client = Minecraft.getInstance();
        owner.input = savedInput;
        client.options.setCameraType(savedPerspective);
        client.smartCull = savedCulling;
        owner = null;
    }

    public static void tick(Minecraft client) {
        if (waiting && client.player != null && ScreenAccess.get(client) == null) {
            waiting = false;
            enable();
        }
        if (!active) return;
        // Left the world, respawned or changed dimension
        if (client.player != owner) {
            disable();
            return;
        }
        client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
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

        Minecraft client = Minecraft.getInstance();
        if (ScreenAccess.get(client) != null) return;
        Options o = client.options;

        int forward = axis(o.keyUp, o.keyDown);
        int left = axis(o.keyLeft, o.keyRight);
        int up = axis(o.keyJump, o.keyShift);
        double speed = o.keySprint.isDown() ? Config.fastSpeed : Config.speed; // blocks per second
        double step = speed * seconds;
        if (forward != 0 && left != 0) {
            step *= Math.sqrt(0.5);
        }
        double angle = Math.toRadians(yaw);
        x += (-Math.sin(angle) * forward + Math.cos(angle) * left) * step;
        z += (Math.cos(angle) * forward + Math.sin(angle) * left) * step;
        y += up * speed * seconds;
    }

    private static int axis(KeyMapping plus, KeyMapping minus) {
        return (plus.isDown() ? 1 : 0) - (minus.isDown() ? 1 : 0);
    }
}
