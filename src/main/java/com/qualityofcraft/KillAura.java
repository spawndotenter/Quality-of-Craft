package com.qualityofcraft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;

/** Attacks what's in range all around you, each time your weapon is charged. */
public final class KillAura {
    public static boolean active;
    static final Set<String> first = new TreeSet<>(Set.of("minecraft:player")); // attacked before the rest
    static final Set<String> whitelist = new TreeSet<>(hostile());

    private KillAura() {}

    public static void toggle() {
        active = !active;
    }

    /** Players and hostile mobs, minus the two that leave you alone until you hit one. */
    static List<String> hostile() {
        List<String> ids = new ArrayList<>(List.of("minecraft:player"));
        for (EntityType<?> type : Registries.ENTITY_TYPE) {
            if (type.getSpawnGroup() == SpawnGroup.MONSTER && type != EntityType.ENDERMAN
                    && type != EntityType.ZOMBIFIED_PIGLIN) ids.add(Hitboxes.id(type));
        }
        return ids;
    }

    private static boolean isFirst(Entity entity) {
        return first.contains(Hitboxes.id(entity.getType()));
    }

    /** Whether it can be hurt, and isn't your friend or pet. */
    static boolean fair(ClientPlayerEntity player, Entity entity) {
        if (!entity.isAlive() || !entity.isAttackable() || entity.isConnectedThroughVehicle(player)) return false;
        if (Friends.is(entity)) return false;
        if (entity instanceof PlayerEntity other && (other.isCreative() || other.isSpectator())) return false;
        return !(entity instanceof TameableEntity pet && pet.isOwner(player));
    }

    private static boolean wanted(ClientPlayerEntity player, Entity entity) {
        return fair(player, entity) && (isFirst(entity) || whitelist.contains(Hitboxes.id(entity.getType())))
                && player.canAttackEntityIn(entity.getBoundingBox(), 0); // Reach counts here
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        if (!active || Spectate.away() || client.currentScreen != null || player == null || !player.isAlive()
                || player.isSpectator() || player.isUsingItem() || player.getAttackCooldownProgress(0) < 1) return;
        if (player.getMainHandStack().contains(DataComponentTypes.PIERCING_WEAPON)) return; // spears have to be aimed

        double reach = player.getEntityInteractionRange() + 8;
        List<Entity> targets = client.world.getOtherEntities(
                player, player.getBoundingBox().expand(reach), entity -> wanted(player, entity));
        if (targets.isEmpty()) return;
        targets.sort(Comparator.comparing((Entity entity) -> !isFirst(entity))
                .thenComparingDouble(entity -> entity.squaredDistanceTo(player)));

        Critical.beforeAttack(client, true);
        for (Entity target : targets.subList(0, Math.min(Config.auraTargets, targets.size()))) {
            client.interactionManager.attackEntity(player, target);
        }
        Critical.afterAttack(client);
        player.swingHand(Hand.MAIN_HAND);
    }
}
