package com.qualityofcraft;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.DrawStyle;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.debug.gizmo.GizmoDrawing;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws Block ESP and Tracers, on top of everything else in the world. */
public final class Overlay {
    private static final float WIDTH = 2;
    private static final float START = 0.5f, NEAREST = 0.1f; // how far in front of the camera

    private static boolean cannotDraw;
    private static Matrix4f sway; // how bobbing and getting hurt move the world on screen, this frame

    /** Set while the world is being drawn. */
    public static void sway(Matrix4f matrix) {
        sway = matrix == null ? null : new Matrix4f(matrix);
    }

    private Overlay() {}

    /** Called once a frame. */
    public static void draw() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (cannotDraw || client.world == null || client.player == null) return;
        if (!BlockEsp.active && !Tracers.active) return;
        try (var scope = client.worldRenderer.startDrawingGizmos()) {
            Camera camera = client.gameRenderer.getCamera();
            Vec3d eye = camera.getCameraPos();
            Matrix4f toScreen = (sway == null ? new Matrix4f() : new Matrix4f(sway))
                    .rotate(camera.getRotation().conjugate(new Quaternionf()));
            for (BlockEsp.Found found : BlockEsp.shown) {
                GizmoDrawing.box(found.pos(), style(found.mark().rgb())).ignoreOcclusion();
                if (found.mark().tracer) line(eye, toScreen, Vec3d.ofCenter(found.pos()), found.mark().rgb());
            }
            if (!Tracers.active) return;
            for (Entity entity : client.world.getEntities()) {
                if (entity == client.player || entity.isRemoved() || Spectate.isEyes(entity)) continue;
                Marks.Mark mark = Tracers.marks.all.get(Hitboxes.id(entity.getType()));
                if (mark == null) continue;
                Vec3d pos = entity.getLerpedPos(camera.getLastTickProgress()); // smooth between ticks
                Box hitbox = entity.getBoundingBox().offset(
                        pos.x - entity.getX(), pos.y - entity.getY(), pos.z - entity.getZ());
                line(eye, toScreen, hitbox.getCenter(), mark.rgb());
            }
        } catch (LinkageError | RuntimeException e) { // no highlights is better than a crash
            cannotDraw = true;
            System.err.println("[Quality of Craft] Could not draw highlights: " + e);
        }
    }

    private static DrawStyle style(int color) {
        return DrawStyle.filledAndStroked(0xFF000000 | color, WIDTH, 0x30000000 | color);
    }

    /**
     * From the crosshair, which stays put while the world sways, so this works with where things end up
     * on screen. Cut off just in front of the camera if the target is behind you.
     */
    private static void line(Vec3d eye, Matrix4f toScreen, Vec3d target, int color) {
        Matrix4f toWorld = toScreen.invert(new Matrix4f());
        Vector3f start = new Vector3f(0, 0, -START); // the screen looks along -z
        Vector3f end = toScreen.transformPosition(target.subtract(eye).toVector3f());
        if (-end.z < NEAREST) {
            end = start.lerp(end, (START - NEAREST) / (START + end.z), new Vector3f());
            target = eye.add(new Vec3d(toWorld.transformPosition(end)));
        }
        start = toWorld.transformPosition(start);
        GizmoDrawing.line(eye.add(new Vec3d(start)), target, 0xFF000000 | color, WIDTH).ignoreOcclusion();
    }
}
