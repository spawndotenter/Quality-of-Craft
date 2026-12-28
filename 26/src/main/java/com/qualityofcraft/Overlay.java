package com.qualityofcraft;

import com.mojang.blaze3d.vertex.PoseStack;
import com.qualityofcraft.mixin.GameRendererAccessor;
import java.util.function.Supplier;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws Block ESP, ESP and Tracers, on top of everything else in the world. */
public final class Overlay {
    private static final float WIDTH = 2;
    private static final float START = 0.5f, NEAREST = 0.1f; // how far in front of the camera

    private static boolean cannotDraw;

    private Overlay() {}

    /** How bobbing and getting hurt move the world on screen this frame, worked out by the game itself. */
    private static Matrix4f sway(Minecraft client) {
        var camera = WorldAccess.state(client).levelRenderState.cameraRenderState;
        GameRendererAccessor game = (GameRendererAccessor) client.gameRenderer;
        PoseStack sway = new PoseStack();
        game.qoc$bobHurt(camera, sway);
        if (client.options.bobView().get()) game.qoc$bobView(camera, sway);
        return new Matrix4f(sway.last().pose());
    }

    /** Called once a frame, with how to start collecting shapes for it. */
    public static void draw(Supplier<Gizmos.TemporaryCollection> start) {
        Minecraft client = Minecraft.getInstance();
        if (cannotDraw || client.level == null || client.player == null) return;
        if (!BlockEsp.active && !Esp.active && !Tracers.active) return;
        try (var scope = start.get()) {
            Camera camera = WorldAccess.camera(client);
            Vec3 eye = camera.position();
            Matrix4f toScreen = sway(client).rotate(camera.rotation().conjugate(new Quaternionf()));
            for (BlockEsp.Found found : BlockEsp.shown) {
                Gizmos.cuboid(found.pos(), style(found.mark().color)).setAlwaysOnTop();
                if (found.mark().tracer) line(eye, toScreen, Vec3.atCenterOf(found.pos()), found.mark().color);
            }
            if (!Esp.active && !Tracers.active) return;
            for (Entity entity : client.level.entitiesForRendering()) {
                if (entity == client.player || entity.isRemoved() || Spectate.isEyes(entity)) continue;
                String id = Hitboxes.id(entity.getType());
                Marks.Mark box = Esp.active ? Esp.marks.all.get(id) : null;
                Marks.Mark line = Tracers.active ? Tracers.marks.all.get(id) : null;
                if (box == null && line == null) continue;
                Vec3 pos = entity.getPosition(camera.getCameraEntityPartialTicks(client.getDeltaTracker())); // smooth between ticks
                AABB hitbox = entity.getBoundingBox().move(
                        pos.x - entity.getX(), pos.y - entity.getY(), pos.z - entity.getZ());
                if (box != null) Gizmos.cuboid(hitbox, style(box.color)).setAlwaysOnTop();
                if (line != null) line(eye, toScreen, hitbox.getCenter(), line.color);
            }
        } catch (LinkageError | RuntimeException e) { // no highlights is better than a crash
            cannotDraw = true;
            System.err.println("[Quality of Craft] Could not draw highlights: " + e);
        }
    }

    private static GizmoStyle style(int color) {
        return GizmoStyle.strokeAndFill(0xFF000000 | color, WIDTH, 0x30000000 | color);
    }

    /**
     * From the crosshair, which stays put while the world sways, so this works with where things end up
     * on screen. Cut off just in front of the camera if the target is behind you.
     */
    private static void line(Vec3 eye, Matrix4f toScreen, Vec3 target, int color) {
        Matrix4f toWorld = toScreen.invert(new Matrix4f());
        Vector3f start = new Vector3f(0, 0, -START); // the screen looks along -z
        Vector3f end = toScreen.transformPosition(target.subtract(eye).toVector3f());
        if (-end.z < NEAREST) {
            end = start.lerp(end, (START - NEAREST) / (START + end.z), new Vector3f());
            target = eye.add(new Vec3(toWorld.transformPosition(end)));
        }
        start = toWorld.transformPosition(start);
        Gizmos.line(eye.add(new Vec3(start)), target, 0xFF000000 | color, WIDTH).setAlwaysOnTop();
    }
}
