package com.qualityofcraft;

import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;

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
    private static LocalPlayer started; // who has already taken off, instant mode only
    private static int sinceDip;

    public static void toggle() {
        if (active) disable(); else enable();
    }

    private static void enable() {
        active = true;
        started = null;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return; // on the title screen: starts when you join
        Abilities abilities = client.player.getAbilities();
        abilities.mayfly = true;
        abilities.flying = !client.player.onGround();
        if (Config.flyLegacy) client.player.onUpdateAbilities();
        tick(client);
    }

    /** Takes off again, for when "Instant fly" is switched on. */
    public static void restart() {
        started = null;
    }

    public static void tick(Minecraft client) {
        if (!active) return;
        LocalPlayer player = client.player;
        if (player == null) return;
        Abilities abilities = player.getAbilities();
        abilities.mayfly = true;
        abilities.setFlyingSpeed(NORMAL_SPEED * Config.flySpeed);

        if (Config.flyInstant && !player.isPassenger() && !player.isFallFlying()) {
            if (player != started) { // just turned on, joined or respawned: lift off or stop falling
                started = player;
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x, player.onGround() ? 0.3 : 0, v.z);
                abilities.flying = true;
                if (Config.flyLegacy) player.onUpdateAbilities();
            } else if (!abilities.flying && !(player.onGround() && player.isShiftKeyDown())) {
                // Landing normally ends flight, so start it again unless you're sneaking on the ground
                abilities.flying = true;
                if (Config.flyLegacy) player.onUpdateAbilities();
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
    private static void keepServerQuiet(Minecraft client, LocalPlayer player) {
        if (client.isLocalServer() || !player.getAbilities().flying || player.onGround()
                || player.isPassenger() || player.isFallFlying()) {
            sinceDip = 0;
            return;
        }
        if (++sinceDip < DIP_EVERY) return;
        sinceDip = 0;
        dipping = true; // this one packet must read as a fall, so it isn't rewritten below
        try {
            player.connection.send(new ServerboundMovePlayerPacket.Pos(
                    player.getX(), player.getY() - 0.0625, player.getZ(),
                    false, player.horizontalCollision));
        } finally {
            dipping = false;
        }
    }

    /** Default mode on servers: outgoing movement packets say "on the ground" while you're flying. */
    public static boolean spoofGround() {
        if (!active || Config.flyLegacy) return false;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null || client.isLocalServer()) return false;
        if (player.onGround() || player.isInWater() || player.isInLava()) return false;
        if (player.isPassenger() || player.isFallFlying()) return false;
        return player.getAbilities().flying;
    }

    private static void allowOnServer() {
        Minecraft client = Minecraft.getInstance();
        IntegratedServer server = client.getSingleplayerServer();
        if (server == null) return;     // multiplayer
        UUID id = client.player.getUUID();
        boolean flying = client.player.getAbilities().flying;
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null && !player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                player.getAbilities().flying = flying;
                player.onUpdateAbilities();
            }
        });
    }

    /** Puts flight back to whatever your game mode normally allows. */
    private static void disable() {
        active = false;
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null) return;
        player.getAbilities().setFlyingSpeed(NORMAL_SPEED);
        client.gameMode.getPlayerMode().updatePlayerAbilities(player.getAbilities());
        player.onUpdateAbilities();

        IntegratedServer server = client.getSingleplayerServer();
        if (server == null) return;
        UUID id = player.getUUID();
        server.execute(() -> {
            ServerPlayer serverPlayer = server.getPlayerList().getPlayer(id);
            if (serverPlayer != null) {
                serverPlayer.gameMode.getGameModeForPlayer().updatePlayerAbilities(serverPlayer.getAbilities());
                serverPlayer.onUpdateAbilities();
            }
        });
    }
}
