package com.qualityofcraft;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;

/** Players that Kill Aura, Aim Assist and Auto Swing leave alone. ESP and Tracers can give them their own color. */
final class Friends {
    static final int NAME_LENGTH = 16;
    static final Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);

    private Friends() {}

    static boolean is(Entity entity) {
        return entity instanceof PlayerEntity && names.contains(entity.getNameForScoreboard());
    }

    static void toggle(String name) {
        if (!names.remove(name)) names.add(name);
        Config.save();
    }

    static void load(Collection<String> saved) {
        names.clear();
        for (String name : saved) if (!name.isBlank()) names.add(name.trim());
    }
}
