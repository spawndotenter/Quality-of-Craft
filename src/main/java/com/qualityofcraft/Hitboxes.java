package com.qualityofcraft;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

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
        return Registries.ENTITY_TYPE.getId(type).toString();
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
            if (key != null && Registries.ENTITY_TYPE.containsId(key)) {
                widest = Math.max(widest, Registries.ENTITY_TYPE.get(key).getWidth());
            }
        }
        return (Config.hitboxScale - 1) * widest / 2;
    }

    /** The margin around an entity that still counts as aiming at it. */
    public static float margin(Entity entity, float margin) {
        if (!active || !entity.getEntityWorld().isClient() || !targets.contains(id(entity.getType()))) return margin;
        return margin + (float) (Config.hitboxScale - 1) * entity.getWidth() / 2;
    }
}
