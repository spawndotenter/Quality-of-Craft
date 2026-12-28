package com.qualityofcraft;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * See what the players around you see, with their hearts, armor and hands, while your body stays put.
 * In third person you look around them yourself.
 */
public final class Spectate {
    public static boolean active;

    private static AbstractClientPlayer target;
    private static LocalPlayer owner; // you
    private static ClientInput savedInput;
    private static CameraType savedPerspective;
    private static String place = ""; // which one this is, out of everyone you can switch to
    private static float lastHealth; // yours
    private static int lastHurt;
    private static boolean orbiting;
    private static float yaw, pitch; // of the camera, while orbiting

    private Spectate() {}

    public static void toggle() {
        if (active) disable();
        else enable();
    }

    private static void enable() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            Toast.say("Join a world first");
            return;
        }
        List<AbstractClientPlayer> others = others(client);
        if (others.isEmpty()) {
            Toast.say("No other players nearby");
            return;
        }
        start(client, others.stream().min(Comparator.comparingDouble(player -> player.distanceToSqr(client.player))).get());
    }

    private static void start(Minecraft client, AbstractClientPlayer who) {
        Freecam.disable();
        owner = client.player;
        target = who;
        savedInput = owner.input;
        owner.input = new ClientInput(); // does nothing, so no walking or jumping
        savedPerspective = client.options.getCameraType();
        client.options.setCameraType(CameraType.FIRST_PERSON);
        lastHealth = owner.getHealth();
        lastHurt = owner.hurtTime;
        orbiting = false;
        Toast.clear();
        count(client);
        active = true;
    }

    /** Freecam: spectates the player at the crosshair, however far away and even behind walls. */
    public static void click(Minecraft client) {
        if (!Freecam.active || client.player == null) return;
        Vec3 eye = new Vec3(Freecam.x, Freecam.y, Freecam.z), way = Vec3.directionFromRotation(Freecam.pitch, Freecam.yaw);
        AbstractClientPlayer best = null;
        double bestScore = Double.MAX_VALUE;
        for (AbstractClientPlayer player : others(client)) {
            double distance = Math.sqrt(player.distanceToSqr(eye));
            Vec3 end = eye.add(way.scale(distance + 2));
            boolean exact = player.getBoundingBox().contains(eye) || player.getBoundingBox().clip(eye, end).isPresent();
            // Far away they're only a few pixels, so a near miss will do
            if (!exact && player.getBoundingBox().inflate(0.1 + distance * 0.015).clip(eye, end).isEmpty()) continue;
            double score = exact ? distance : distance + 100000; // the nearest one, but only a near miss if nobody is hit
            if (score < bestScore) {
                bestScore = score;
                best = player;
            }
        }
        if (best != null) start(client, best);
    }

    public static void disable() {
        if (!active) return;
        active = false;
        owner.input = savedInput;
        Minecraft.getInstance().options.setCameraType(savedPerspective);
        owner = null;
        target = null;
    }

    /** Whether the camera is somewhere else, so clicks and the like shouldn't do anything. */
    public static boolean away() {
        return active || Freecam.active;
    }

    /** The game only knows about players close enough to be sent to you. Always in the same order. */
    private static List<AbstractClientPlayer> others(Minecraft client) {
        List<AbstractClientPlayer> others = new ArrayList<>(client.level.players());
        others.removeIf(player -> player == client.player || player.isRemoved() || !player.isAlive());
        others.sort(Comparator.comparing((AbstractClientPlayer player) -> player.getScoreboardName(),
                String.CASE_INSENSITIVE_ORDER).thenComparing(Entity::getUUID));
        return others;
    }

    private static void count(Minecraft client) {
        List<AbstractClientPlayer> others = others(client);
        place = "(" + (others.indexOf(target) + 1) + "/" + others.size() + ")";
    }

    private static void step(Minecraft client, int direction) {
        List<AbstractClientPlayer> others = others(client);
        if (others.isEmpty()) return;
        int index = others.indexOf(target);
        target = others.get(index < 0 ? 0 : Math.floorMod(index + direction, others.size()));
    }

    /** Q and E usually drop your item and open your inventory. Runs before the game gets to that, or to whatever else shares them. */
    public static void beforeKeys(Minecraft client) {
        if (!active) return;
        presses(client.options.keyDrop);
        KeyMapping previous = QualityOfCraft.spectatePreviousKey, next = QualityOfCraft.spectateNextKey;
        for (KeyMapping key : client.options.keyMappings) {
            if (key != previous && key != next && !key.isUnbound() && (key.same(previous) || key.same(next))) presses(key);
        }
    }

    /** Called for every key press, before the game sees it. True if it ended this. */
    public static boolean leaves(int key) {
        boolean leave = key == InputConstants.KEY_ESCAPE || key == InputConstants.KEY_LCONTROL
                || key == InputConstants.KEY_RCONTROL; // Esc and either Ctrl
        if (!leave || !active || ScreenAccess.get(Minecraft.getInstance()) != null) return false;
        disable();
        return true;
    }

    private static int presses(KeyMapping key) {
        int presses = 0;
        while (key.consumeClick()) presses++;
        return presses;
    }

    public static void tick(Minecraft client) {
        int steps = presses(QualityOfCraft.spectateNextKey) - presses(QualityOfCraft.spectatePreviousKey);
        if (!active) return;
        if (client.player != owner) { // left the world, respawned or changed dimension
            disable();
            return;
        }
        boolean hurt = owner.getHealth() < lastHealth || owner.hurtTime > lastHurt;
        lastHealth = owner.getHealth();
        lastHurt = owner.hurtTime;
        if (hurt && Config.spectateStop) { // you're needed
            disable();
            Toast.say("You took damage");
            return;
        }
        if (target.isRemoved() || !target.isAlive()) {
            if (others(client).isEmpty()) {
                disable();
                Toast.say("No other players nearby");
                return;
            }
            step(client, 1);
        }
        if (steps != 0) step(client, steps);
        count(client);
    }

    /** Who the camera follows, asked every frame. */
    public static Entity follow(Entity usual) {
        if (!active) return usual;
        boolean third = !Minecraft.getInstance().options.getCameraType().isFirstPerson();
        if (third && !orbiting) { // start from where they're looking
            yaw = target.getYHeadRot();
            pitch = target.getXRot();
        }
        orbiting = third;
        return target;
    }

    public static float yaw(float usual) {
        return active && orbiting ? yaw : usual;
    }

    public static float pitch(float usual) {
        return active && orbiting ? pitch : usual;
    }

    /** Your mouse turns the camera instead of you, or nothing while you see through their eyes. */
    public static void look(double dx, double dy) {
        if (!orbiting) return;
        yaw += (float) dx * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
    }

    /** Whose hearts, armor and hands to show. Null while you're not spectating. */
    public static AbstractClientPlayer shown() {
        return active ? target : null;
    }

    /** Whether this is the player whose eyes you're looking through. */
    static boolean isEyes(Entity entity) {
        return active && !orbiting && entity == target;
    }

    /** Like "Steve (1/3)". */
    static String label() {
        return target.getScoreboardName() + " " + place;
    }
}
