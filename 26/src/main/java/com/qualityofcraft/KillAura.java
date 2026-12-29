package com.qualityofcraft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;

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
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String id = Hitboxes.id(type);
            if (type.getCategory() == MobCategory.MONSTER && !id.equals("minecraft:enderman")
                    && !id.equals("minecraft:zombified_piglin")) ids.add(id);
        }
        return ids;
    }

    private static boolean isFirst(Entity entity) {
        return first.contains(Hitboxes.id(entity.getType()));
    }

    /** Whether it can be hurt, and isn't your friend or pet. */
    static boolean fair(LocalPlayer player, Entity entity) {
        if (!entity.isAlive() || !entity.isAttackable() || entity.isPassengerOfSameVehicle(player)) return false;
        if (Friends.is(entity)) return false;
        if (entity instanceof Player other && (other.isCreative() || other.isSpectator())) return false;
        return !(entity instanceof TamableAnimal pet && pet.isOwnedBy(player));
    }

    private static boolean wanted(LocalPlayer player, Entity entity) {
        return fair(player, entity) && (isFirst(entity) || whitelist.contains(Hitboxes.id(entity.getType())))
                && player.isWithinAttackRange(player.getMainHandItem(), entity.getBoundingBox(), 0); // Reach counts here
    }

    public static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (!active || Spectate.away() || ScreenAccess.get(client) != null || player == null || !player.isAlive()
                || player.isSpectator() || player.isUsingItem() || player.getAttackStrengthScale(0) < 1) return;
        if (player.getMainHandItem().has(DataComponents.PIERCING_WEAPON)) return; // spears have to be aimed

        List<Entity> targets = targets(client, player);
        if (targets.isEmpty() || Critical.holdBack(client, true)) return; // it calls strike once the hop is done
        attack(client, player, targets);
    }

    /** The attack that had to wait for Critical's hop. */
    public static void strike(Minecraft client) {
        if (active) attack(client, client.player, targets(client, client.player));
    }

    private static List<Entity> targets(Minecraft client, LocalPlayer player) {
        double reach = player.entityInteractionRange() + 8;
        List<Entity> targets = client.level.getEntities(
                player, player.getBoundingBox().inflate(reach), entity -> wanted(player, entity));
        targets.sort(Comparator.comparing((Entity entity) -> !isFirst(entity))
                .thenComparingDouble(entity -> entity.distanceToSqr(player)));
        return targets;
    }

    private static void attack(Minecraft client, LocalPlayer player, List<Entity> targets) {
        if (targets.isEmpty()) return;
        Critical.beforeAttack(client, true);
        for (Entity target : targets.subList(0, Math.min(Config.auraTargets, targets.size()))) {
            client.gameMode.attack(player, target);
        }
        Critical.afterAttack(client);
        Swing.hand(player);
    }
}
