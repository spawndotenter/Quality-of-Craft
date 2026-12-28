package com.qualityofcraft;

import java.util.UUID;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

/**
 * Creative-style flight.
 * Default: handles flight client-side only, keeps the server from seeing you hover, and needs no
 * server flag. Legacy mode is the plain old module: it asks the game for flight and does nothing
 * to avoid a kick, so a server needs allow-flight=true.
 */
public final class Fly {
    private static final float NORMAL_SPEED = 0.05f;

    /** How often to dip, in ticks. Vanilla kicks after 80 ticks of "floating". */
    private static final int DIP_EVERY = 20;

    public static boolean active;
    public static boolean dipping; // true only while the dip packet below is being built
    private static ClientPlayerEntity started; // who has already taken off, instant mode only
    private static int sinceDip;

    public static void toggle() {
        if (active) disable(); else enable();
    }

    private static void enable() {
        active = true;
        started = null;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) return; // on the title screen: starts when you join
        PlayerAbilities abilities = client.player.getAbilities();
        abilities.allowFlying = true;
        abilities.flying = !client.player.isOnGround();
        if (Config.flyLegacy) client.player.sendAbilitiesUpdate();
        tick(client);
    }

    /** Takes off again, for when "Instant fly" is switched on. */
    public static void restart() {
        started = null;
    }

    public static void tick(MinecraftClient client) {
        if (!active) return;
        ClientPlayerEntity player = client.player;
        if (player == null) return;
        PlayerAbilities abilities = player.getAbilities();
        abilities.allowFlying = true;
        abilities.setFlySpeed(NORMAL_SPEED * Config.flySpeed);

        if (Config.flyInstant && !player.hasVehicle() && !player.isGliding()) {
            if (player != started) { // just turned on, joined or respawned: lift off or stop falling
                started = player;
                Vec3d v = player.getVelocity();
                player.setVelocity(v.x, player.isOnGround() ? 0.3 : 0, v.z);
                abilities.flying = true;
                if (Config.flyLegacy) player.sendAbilitiesUpdate();
            } else if (!abilities.flying && !(player.isOnGround() && ToggleSneak.byHand(player))) {
                // Landing normally ends flight, so start it again unless you're sneaking on the ground
                abilities.flying = true;
                if (Config.flyLegacy) player.sendAbilitiesUpdate();
            }
        }

        if (Config.flyLegacy) {
            allowOnServer(); // the plain old module: the server grants the flight
        } else {
            keepServerQuiet(client, player);
        }
    }

    /**
     * Vanilla kicks you for "flying" after about four seconds in the air. Its check is whether you
     * have moved down by more than 1/32 of a block lately, so a small dip once a second clears it.
     * Your next ordinary movement packet puts the position back, so nothing moves on screen.
     */
    private static void keepServerQuiet(MinecraftClient client, ClientPlayerEntity player) {
        if (client.isInSingleplayer() || !player.getAbilities().flying || player.isOnGround()
                || player.hasVehicle() || player.isGliding()) {
            sinceDip = 0;
            return;
        }
        if (++sinceDip < DIP_EVERY) return;
        sinceDip = 0;
        dipping = true; // this one packet must read as a fall, so it isn't rewritten below
        try {
            player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                    player.getX(), player.getY() - 0.0625, player.getZ(),
                    false, player.horizontalCollision));
        } finally {
            dipping = false;
        }
    }

    /** Default mode on servers: outgoing movement packets say "on the ground" while you're flying. */
    public static boolean spoofGround() {
        if (!active || Config.flyLegacy) return false;
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.isInSingleplayer()) return false;
        if (player.isOnGround() || player.isTouchingWater() || player.isInLava()) return false;
        if (player.hasVehicle() || player.isGliding()) return false;
        return player.getAbilities().flying;
    }

    private static void allowOnServer() {
        MinecraftClient client = MinecraftClient.getInstance();
        IntegratedServer server = client.getServer();
        if (server == null) return;     // multiplayer
        UUID id = client.player.getUuid();
        boolean flying = client.player.getAbilities().flying;
        server.execute(() -> {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(id);
            if (player != null && !player.getAbilities().allowFlying) {
                player.getAbilities().allowFlying = true;
                player.getAbilities().flying = flying;
                player.sendAbilitiesUpdate();
            }
        });
    }

    /** Puts flight back to whatever your game mode normally allows. */
    private static void disable() {
        active = false;
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null) return;
        player.getAbilities().setFlySpeed(NORMAL_SPEED);
        client.interactionManager.getCurrentGameMode().setAbilities(player.getAbilities());
        player.sendAbilitiesUpdate();

        IntegratedServer server = client.getServer();
        if (server == null) return;
        UUID id = player.getUuid();
        server.execute(() -> {
            ServerPlayerEntity serverPlayer = server.getPlayerManager().getPlayer(id);
            if (serverPlayer != null) {
                serverPlayer.interactionManager.getGameMode().setAbilities(serverPlayer.getAbilities());
                serverPlayer.sendAbilitiesUpdate();
            }
        });
    }
}
