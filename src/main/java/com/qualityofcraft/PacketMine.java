package com.qualityofcraft;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;

/**
 * Click blocks, or hold the button and sweep over them, to queue them, and they get mined with packets alone, so your hands stay free.
 *
 * A server works on two blocks per player: the one you're mining, and one you "let go of" too
 * early, which it finishes by itself. This keeps both busy and moves down the queue as they break.
 * Starting a block again resets its timer, so each one is only started once.
 */
public final class PacketMine {
    private static final int RED = 0xFFFF3030;
    private static final float ENOUGH = 0.7f; // the server accepts "done" from 70%

    public static boolean active;

    private static final class Job {
        final BlockPos pos;
        final Direction side;
        final Block block;
        int started = -1;

        Job(BlockPos pos, Direction side, Block block) {
            this.pos = pos;
            this.side = side;
            this.block = block;
        }
    }

    private static final Map<BlockPos, Job> queued = new LinkedHashMap<>();
    private static Job mining;    // started, waiting to say "done"
    private static Job finishing; // let go early, the server completes it
    private static ClientWorld world;
    private static int ticks;
    private static boolean cannotDraw;
    private static boolean holdAdds = true; // false while holding a click that dropped a block
    private static int holdWait;            // ticks until holding may queue another block

    public static void toggle() {
        active = !active;
        MinecraftClient client = MinecraftClient.getInstance();
        if (active) {
            // Stop whatever you were mining by hand
            if (client.player != null) client.interactionManager.cancelBlockBreaking();
        } else {
            if (mining != null && client.player != null) {
                send(client.player, PlayerActionC2SPacket.Action.ABORT_DESTROY_BLOCK, mining);
            }
            mining = null;
            queued.clear();
        }
    }

    /** Anything started that the server is still working on, or about to be. */
    static boolean isBusy() {
        return !queued.isEmpty() || finishing != null;
    }

    public static int size() {
        return queued.size();
    }

    /** Left click on a block: queue it, or take it off again if it's still waiting. */
    public static boolean onAttack(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (!active || player == null || client.world == null) return false;
        if (!(client.crosshairTarget instanceof BlockHitResult)) return false;
        BlockHitResult hit = (BlockHitResult) client.crosshairTarget;
        BlockPos pos = hit.getBlockPos();
        BlockState state = client.world.getBlockState(pos);
        if (state.isAir()) return false;
        player.swingHand(Hand.MAIN_HAND);

        Job job = queued.get(pos);
        if (finishing != null && finishing.pos.equals(pos)) {
            queued.put(pos, finishing); // the server can't be told to stop this one
        } else if (job != null) {
            queued.remove(pos);
            holdAdds = false;
            if (job == mining) {
                send(player, PlayerActionC2SPacket.Action.ABORT_DESTROY_BLOCK, job);
                mining = null;
            }
        } else {
            add(client, player, hit, state);
        }
        return true;
    }

    private static void add(MinecraftClient client, ClientPlayerEntity player, BlockHitResult hit, BlockState state) {
        boolean creative = player.getAbilities().creativeMode;
        float perTick = state.calcBlockBreakingDelta(player, client.world, hit.getBlockPos());
        if (!creative && perTick <= 0) return; // bedrock
        queued.put(hit.getBlockPos(), new Job(hit.getBlockPos(), hit.getSide(), state.getBlock()));
        // These break at once, so without a pause a quick click would dig several blocks deep
        holdWait = creative || perTick >= 1 ? 6 : 0;
    }

    /** Holding the button queues every new block you aim at, including the one behind a broken one. */
    private static void hold(MinecraftClient client, ClientPlayerEntity player) {
        if (holdWait > 0) holdWait--;
        if (client.currentScreen != null || !client.options.attackKey.isPressed()) {
            holdAdds = true;
            return;
        }
        if (!holdAdds || holdWait > 0 || Spectate.away() || player.isUsingItem()) return;
        if (!(client.crosshairTarget instanceof BlockHitResult)) return;
        BlockHitResult hit = (BlockHitResult) client.crosshairTarget;
        BlockPos pos = hit.getBlockPos();
        BlockState state = client.world.getBlockState(pos);
        if (state.isAir() || queued.containsKey(pos)) return;
        if (finishing != null && finishing.pos.equals(pos)) return;
        add(client, player, hit, state);
        if (queued.containsKey(pos)) player.swingHand(Hand.MAIN_HAND);
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (player == null || client.world != world) { // left, joined or changed dimension
            world = client.world;
            queued.clear();
            mining = null;
            finishing = null;
        }
        if (player == null || world == null) return;
        ticks++;

        queued.values().removeIf(PacketMine::gone);
        if (mining != null && gone(mining)) mining = null;
        if (finishing != null && gone(finishing)) finishing = null;
        if (!active) return;
        hold(client, player);
        if (queued.isEmpty()) return;

        if (player.getAbilities().creativeMode) { // breaks as soon as it's started
            for (Job job : queued.values()) {
                if (inReach(player, job) && (job.started < 0 || ticks - job.started >= 20)) start(player, job);
            }
            return;
        }

        if (stuck(player, finishing)) {
            retryLater(finishing);
            finishing = null;
        }
        if (stuck(player, mining)) {
            retryLater(mining);
            mining = null;
        }

        if (mining != null && inReach(player, mining)) {
            boolean enough = progress(player, mining) >= ENOUGH;
            if (finishing == null || enough) {
                send(player, PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, mining);
            }
            if (finishing == null && !enough) { // hand it over and move on to the next one
                finishing = mining;
                mining = null;
            }
        }
        if (mining == null || !inReach(player, mining)) {
            for (Job job : queued.values()) {
                if (job == mining || job == finishing || !inReach(player, job)) continue;
                if (mining != null) mining.started = -1; // walked away from it, start over later
                mining = job;
                start(player, job);
                break;
            }
        }
    }

    private static void start(ClientPlayerEntity player, Job job) {
        if (AntiHunger.active) AntiHunger.sayGround(player);
        job.started = ticks;
        send(player, PlayerActionC2SPacket.Action.START_DESTROY_BLOCK, job);
    }

    private static void send(ClientPlayerEntity player, PlayerActionC2SPacket.Action action, Job job) {
        player.networkHandler.sendPacket(new PlayerActionC2SPacket(action, job.pos, job.side));
    }

    /** Broken, or replaced by something else (like the water a block was holding). */
    private static boolean gone(Job job) {
        BlockState state = world.getBlockState(job.pos);
        return state.isAir() || state.getBlock() != job.block;
    }

    private static boolean inReach(ClientPlayerEntity player, Job job) {
        // The server allows one block past the normal reach, and the Reach module may already use some of it
        double margin = MinecraftClient.getInstance().isInSingleplayer() ? 0.5 : Math.min(0.5, 1 - Reach.blocks());
        return player.canInteractWithBlockAt(job.pos, margin);
    }

    /** How far along the server should be, from 0 to 1, with the tool you're holding now. */
    private static float progress(ClientPlayerEntity player, Job job) {
        float perTick = world.getBlockState(job.pos).calcBlockBreakingDelta(player, world, job.pos);
        return perTick / SpeedMine.unknownToServer() * (ticks - job.started);
    }

    /** Should have broken long ago, so the server must have ignored it. */
    private static boolean stuck(ClientPlayerEntity player, Job job) {
        return job != null && ticks - job.started > 60 && progress(player, job) > 2;
    }

    private static void retryLater(Job job) {
        job.started = -1;
        if (queued.remove(job.pos) != null) queued.put(job.pos, job); // to the back of the queue
    }

    /** A red box around every queued block. */
    public static void render(WorldRenderContext context) {
        if (queued.isEmpty() || cannotDraw) return;
        try {
            Vec3d camera = context.worldState().cameraRenderState.pos;
            VertexConsumer lines = context.consumers().getBuffer(RenderLayers.lines());
            for (BlockPos pos : queued.keySet()) {
                VertexRendering.drawOutline(context.matrices(), lines, VoxelShapes.fullCube(),
                        pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z, RED, 3.0f);
            }
        } catch (LinkageError | RuntimeException e) { // no outline is better than a crash
            cannotDraw = true;
            System.err.println("[Quality of Craft] Could not draw Packet Mine outlines: " + e);
        }
    }
}
