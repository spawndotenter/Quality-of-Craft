package com.qualityofcraft;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** Makes chosen mobs and players easier to hit, by letting your aim land a little outside them. */
public final class Hitboxes {
    public static final String DEFAULT_TARGETS = "minecraft:player";

    public static boolean active;
    static final Set<String> targets = new TreeSet<>(Set.of(DEFAULT_TARGETS)); // entity ids

    private Hitboxes() {}

    public static void toggle() {
        active = !active;
    }

    static String id(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }

    static void setTargets(Collection<String> ids) {
        fill(targets, ids);
    }

    /** Replaces what's picked in a list of entities. */
    static void fill(Set<String> picked, Collection<String> ids) {
        picked.clear();
        for (String id : ids) if (!id.isBlank()) picked.add(id.trim());
    }

    /** The most that any picked kind grows by, on each side. */
    public static double largestMargin() {
        if (!active) return 0;
        float widest = 0;
        for (String id : targets) {
            Identifier key = Identifier.tryParse(id);
            if (key != null && BuiltInRegistries.ENTITY_TYPE.containsKey(key)) {
                widest = Math.max(widest, BuiltInRegistries.ENTITY_TYPE.getValue(key).getWidth());
            }
        }
        return (Config.hitboxScale - 1) * widest / 2;
    }

    /** The margin around an entity that still counts as aiming at it. */
    public static float margin(Entity entity, float margin) {
        if (!active || !entity.level().isClientSide() || !targets.contains(id(entity.getType()))) return margin;
        return margin + (float) (Config.hitboxScale - 1) * entity.getBbWidth() / 2;
    }
}
