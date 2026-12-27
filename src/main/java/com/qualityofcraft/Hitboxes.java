package com.qualityofcraft;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;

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
        targets.clear();
        for (String id : ids) if (!id.isBlank()) targets.add(id.trim());
    }

    /** The margin around an entity that still counts as aiming at it. */
    public static float margin(Entity entity, float margin) {
        if (!active || !entity.getEntityWorld().isClient() || !targets.contains(id(entity.getType()))) return margin;
        return margin + (float) (Config.hitboxScale - 1) * entity.getWidth() / 2;
    }
}
