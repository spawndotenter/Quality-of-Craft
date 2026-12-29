package com.qualityofcraft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;

/**
 * See what the players around you see, with their hearts, armor and hands, while your body stays put.
 * In third person you look around them yourself.
 */
public final class Spectate {
    public static boolean active;

    private static AbstractClientPlayerEntity target;
    private static ClientPlayerEntity owner; // you
    private static Input savedInput;
    private static Perspective savedPerspective;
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
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            Toast.say("Join a world first");
            return;
        }
        List<AbstractClientPlayerEntity> others = others(client);
        if (others.isEmpty()) {
            Toast.say("No other players nearby");
            return;
        }
        start(client, others.stream().min(Comparator.comparingDouble(player -> player.squaredDistanceTo(client.player))).get());
    }

    private static void start(MinecraftClient client, AbstractClientPlayerEntity who) {
        Freecam.disable();
        owner = client.player;
        target = who;
        savedInput = owner.input;
        owner.input = new Input(); // does nothing, so no walking or jumping
        savedPerspective = client.options.getPerspective();
        client.options.setPerspective(Perspective.FIRST_PERSON);
        lastHealth = owner.getHealth();
        lastHurt = owner.hurtTime;
        orbiting = false;
        Toast.clear();
        count(client);
        active = true;
    }

    /** Freecam: spectates the player at the crosshair, however far away and even behind walls. */
    public static void click(MinecraftClient client) {
        if (!Freecam.active || client.player == null) return;
        Vec3d eye = new Vec3d(Freecam.x, Freecam.y, Freecam.z), way = Vec3d.fromPolar(Freecam.pitch, Freecam.yaw);
        AbstractClientPlayerEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (AbstractClientPlayerEntity player : others(client)) {
            double distance = Math.sqrt(player.squaredDistanceTo(eye));
            Vec3d end = eye.add(way.multiply(distance + 2));
            boolean exact = player.getBoundingBox().contains(eye) || player.getBoundingBox().raycast(eye, end).isPresent();
            // Far away they're only a few pixels, so a near miss will do
            if (!exact && player.getBoundingBox().expand(0.1 + distance * 0.015).raycast(eye, end).isEmpty()) continue;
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
        MinecraftClient.getInstance().options.setPerspective(savedPerspective);
        owner = null;
        target = null;
    }

    /** Whether the camera is somewhere else, so clicks and the like shouldn't do anything. */
    public static boolean away() {
        return active || Freecam.active;
    }

    /** The game only knows about players close enough to be sent to you. Always in the same order. */
    private static List<AbstractClientPlayerEntity> others(MinecraftClient client) {
        List<AbstractClientPlayerEntity> others = new ArrayList<>(client.world.getPlayers());
        others.removeIf(player -> player == client.player || player.isRemoved() || !player.isAlive());
        others.sort(Comparator.comparing((AbstractClientPlayerEntity player) -> player.getNameForScoreboard(),
                String.CASE_INSENSITIVE_ORDER).thenComparing(Entity::getUuid));
        return others;
    }

    private static void count(MinecraftClient client) {
        List<AbstractClientPlayerEntity> others = others(client);
        place = "(" + (others.indexOf(target) + 1) + "/" + others.size() + ")";
    }

    private static void step(MinecraftClient client, int direction) {
        List<AbstractClientPlayerEntity> others = others(client);
        if (others.isEmpty()) return;
        int index = others.indexOf(target);
        target = others.get(index < 0 ? 0 : Math.floorMod(index + direction, others.size()));
    }

    /** Q and E usually drop your item and open your inventory. Runs before the game gets to that, or to whatever else shares them. */
    public static void beforeKeys(MinecraftClient client) {
        if (!active) return;
        presses(client.options.dropKey);
        KeyBinding previous = QualityOfCraft.spectatePreviousKey, next = QualityOfCraft.spectateNextKey;
        for (KeyBinding key : client.options.allKeys) {
            if (key != previous && key != next && !key.isUnbound() && (key.equals(previous) || key.equals(next))) presses(key);
        }
    }

    /** Called for every key press, before the game sees it. True if it ended this. */
    public static boolean leaves(int key) {
        boolean leave = key == 256 || key == 341 || key == 345; // Esc and either Ctrl
        if (!leave || !active || MinecraftClient.getInstance().currentScreen != null) return false;
        disable();
        return true;
    }

    private static int presses(KeyBinding key) {
        int presses = 0;
        while (key.wasPressed()) presses++;
        return presses;
    }

    public static void tick(MinecraftClient client) {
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
        boolean third = !MinecraftClient.getInstance().options.getPerspective().isFirstPerson();
        if (third && !orbiting) { // start from where they're looking
            yaw = target.getHeadYaw();
            pitch = target.getPitch();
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
    public static AbstractClientPlayerEntity shown() {
        return active ? target : null;
    }

    /** Whether this is the player whose eyes you're looking through. */
    static boolean isEyes(Entity entity) {
        return active && !orbiting && entity == target;
    }

    /** Like "Steve (1/3)". */
    static String label() {
        return target.getNameForScoreboard() + " " + place;
    }
}
