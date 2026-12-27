package com.qualityofcraft;

import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws Block ESP, ESP and Tracers, on top of everything else in the world. */
public final class Overlay {
    private static final float WIDTH = 2;
    private static final double START = 0.5, NEAREST = 0.1; // how far in front of the camera

    private static boolean cannotDraw;

    private Overlay() {}

    /** Called once a frame, with how to start collecting shapes for it. */
    public static void draw(Supplier<Gizmos.TemporaryCollection> start) {
        Minecraft client = Minecraft.getInstance();
        if (cannotDraw || client.level == null || client.player == null) return;
        if (!BlockEsp.active && !Esp.active && !Tracers.active) return;
        try (var scope = start.get()) {
            Camera camera = WorldAccess.camera(client);
            Vec3 eye = camera.position();
            Vec3 ahead = Vec3.directionFromRotation(camera.xRot(), camera.yRot());
            for (BlockEsp.Found found : BlockEsp.shown) {
                Gizmos.cuboid(found.pos(), style(found.mark().color)).setAlwaysOnTop();
                if (found.mark().tracer) line(eye, ahead, Vec3.atCenterOf(found.pos()), found.mark().color);
            }
            if (!Esp.active && !Tracers.active) return;
            for (Entity entity : client.level.entitiesForRendering()) {
                if (entity == client.player || entity.isRemoved()) continue;
                String id = Hitboxes.id(entity.getType());
                Marks.Mark box = Esp.active ? Esp.marks.all.get(id) : null;
                Marks.Mark line = Tracers.active ? Tracers.marks.all.get(id) : null;
                if (box == null && line == null) continue;
                Vec3 pos = entity.getPosition(camera.getCameraEntityPartialTicks(client.getDeltaTracker())); // smooth between ticks
                AABB hitbox = entity.getBoundingBox().move(
                        pos.x - entity.getX(), pos.y - entity.getY(), pos.z - entity.getZ());
                if (box != null) Gizmos.cuboid(hitbox, style(box.color)).setAlwaysOnTop();
                if (line != null) line(eye, ahead, hitbox.getCenter(), line.color);
            }
        } catch (LinkageError | RuntimeException e) { // no highlights is better than a crash
            cannotDraw = true;
            System.err.println("[Quality of Craft] Could not draw highlights: " + e);
        }
    }

    private static GizmoStyle style(int color) {
        return GizmoStyle.strokeAndFill(0xFF000000 | color, WIDTH, 0x30000000 | color);
    }

    /** From the crosshair. Cut off just in front of the camera if the target is behind you. */
    private static void line(Vec3 eye, Vec3 ahead, Vec3 target, int color) {
        Vec3 start = eye.add(ahead.scale(START));
        double depth = target.subtract(eye).dot(ahead);
        if (depth < NEAREST) target = start.lerp(target, (START - NEAREST) / (START - depth));
        Gizmos.line(start, target, 0xFF000000 | color, WIDTH).setAlwaysOnTop();
    }
}
