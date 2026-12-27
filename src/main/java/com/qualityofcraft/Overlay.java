package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;

/** Draws Block ESP, ESP and Tracers, on top of everything else in the world. */
public final class Overlay {
    private static final float WIDTH = 2;
    private static final double START = 0.5, NEAREST = 0.1; // how far in front of the camera

    private static boolean cannotDraw;

    private Overlay() {}

    /** Called once a frame. */
    public static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (cannotDraw || client.world == null || client.player == null) return;
        if (!BlockEsp.active && !Esp.active && !Tracers.active) return;
        try (var scope = client.worldRenderer.startDrawingGizmos()) {
            Camera camera = client.gameRenderer.getCamera();
            Vec3d eye = camera.getCameraPos();
            Vec3d ahead = Vec3d.fromPolar(camera.getPitch(), camera.getYaw());
            for (BlockEsp.Found found : BlockEsp.shown) {
                GizmoDrawing.box(found.pos(), style(found.mark().color)).ignoreOcclusion();
                if (found.mark().tracer) line(eye, ahead, Vec3d.ofCenter(found.pos()), found.mark().color);
            }
            if (!Esp.active && !Tracers.active) return;
            for (Entity entity : client.world.getEntities()) {
                if (entity == client.player || entity.isRemoved()) continue;
                String id = Hitboxes.id(entity.getType());
                Marks.Mark box = Esp.active ? Esp.marks.all.get(id) : null;
                Marks.Mark line = Tracers.active ? Tracers.marks.all.get(id) : null;
                if (box == null && line == null) continue;
                Vec3d pos = entity.getLerpedPos(camera.getLastTickProgress()); // smooth between ticks
                Box hitbox = entity.getBoundingBox().offset(
                        pos.x - entity.getX(), pos.y - entity.getY(), pos.z - entity.getZ());
                if (box != null) GizmoDrawing.box(hitbox, style(box.color)).ignoreOcclusion();
                if (line != null) line(eye, ahead, hitbox.getCenter(), line.color);
            }
        } catch (LinkageError | RuntimeException e) { // no highlights is better than a crash
            cannotDraw = true;
            System.err.println("[Quality of Craft] Could not draw highlights: " + e);
        }
    }

    private static DrawStyle style(int color) {
        return DrawStyle.filledAndStroked(0xFF000000 | color, WIDTH, 0x30000000 | color);
    }

    /** From the crosshair. Cut off just in front of the camera if the target is behind you. */
    private static void line(Vec3d eye, Vec3d ahead, Vec3d target, int color) {
        Vec3d start = eye.add(ahead.multiply(START));
        double depth = target.subtract(eye).dotProduct(ahead);
        if (depth < NEAREST) target = start.lerp(target, (START - NEAREST) / (START - depth));
        GizmoDrawing.line(start, target, 0xFF000000 | color, WIDTH).ignoreOcclusion();
    }
}
