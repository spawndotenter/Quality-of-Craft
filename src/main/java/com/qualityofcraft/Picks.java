package com.qualityofcraft;

import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** A list the menu's picker can change: blocks or entities, with a color for each or without. */
final class Picks {
    final boolean blocks;
    final Marks marks; // null for lists without colors
    private final Set<String> ids;

    Picks(Set<String> ids) {
        this.blocks = false;
        this.marks = null;
        this.ids = ids;
    }

    Picks(Marks marks, boolean blocks) {
        this.blocks = blocks;
        this.marks = marks;
        this.ids = marks.all.keySet();
    }

    boolean has(String id) {
        return ids.contains(id);
    }

    void set(String id, boolean on) {
        if (marks == null) {
            if (on) ids.add(id);
            else ids.remove(id);
        } else if (on) {
            marks.add(id);
        } else {
            marks.remove(id);
        }
    }

    /** What the button that opens the list says. */
    String summary() {
        if (ids.isEmpty()) return "None";
        if (ids.size() > 1) return ids.size() + " kinds";
        String id = ids.iterator().next();
        return id.equals("minecraft:player") ? "Players" : name(id);
    }

    String name(String id) {
        Identifier key = Identifier.tryParse(id);
        if (key == null) return id;
        return (blocks ? Registries.BLOCK.get(key).getName() : Registries.ENTITY_TYPE.get(key).getName()).getString();
    }

    static String id(Block block) {
        return Registries.BLOCK.getId(block).toString();
    }

    static String id(EntityType<?> type) {
        return Hitboxes.id(type);
    }
}
