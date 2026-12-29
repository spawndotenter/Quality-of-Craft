package com.qualityofcraft;

import java.util.Map;
import java.util.TreeMap;
import net.minecraft.world.entity.Entity;

/** Picked blocks or entities, each with its own color or a rainbow, and a tracer if it should have one. */
final class Marks {
    static final int[] COLORS = {0xFF5555, 0xFFAA33, 0xFFFF55, 0x55FF55, 0x55FFFF, 0x5588FF, 0xAA55FF, 0xFF55CC, 0xFFFFFF};

    private static final int ROUND = 4000; // milliseconds for the rainbow to go through all its colors
    private static final int RAINBOW = 0x1000000; // saved with the color, where versions that don't know it ignore it

    static int hue(float degrees) {
        return java.awt.Color.HSBtoRGB(degrees / 360, 0.7f, 1) & 0xFFFFFF;
    }

    static final class Mark {
        int color; // RGB
        int alpha = 255; // how solid it is, where that works
        boolean rainbow, tracer;

        Mark(int color, boolean tracer) {
            this.color = color;
            this.tracer = tracer;
        }

        /** What it looks like right now. */
        int rgb() {
            return rainbow ? hue(System.currentTimeMillis() % ROUND * 360f / ROUND) : color;
        }

        int argb() {
            return alpha << 24 | rgb();
        }

        /** Written as FF5555, with a 1 in front of it for a rainbow, @80 behind it for its alpha and a + at the end for a tracer. */
        static Mark parse(String saved) {
            String[] halves = saved.replace("+", "").split("@");
            int color = Integer.parseInt(halves[0], 16);
            Mark mark = new Mark(color & 0xFFFFFF, saved.endsWith("+"));
            mark.rainbow = (color & RAINBOW) != 0;
            if (halves.length > 1) mark.alpha = Integer.parseInt(halves[1], 16) & 255;
            return mark;
        }

        String save() {
            return String.format("%06X", color | (rainbow ? RAINBOW : 0)) + (alpha < 255 ? String.format("@%02X", alpha) : "") + (tracer ? "+" : "");
        }
    }

    static final int FRIEND = 0x55FF55;

    boolean showFriends = true; // in their own color, whether or not players are picked
    Mark friend = new Mark(FRIEND, false);

    /** How this entity should look, or null if it shouldn't be shown. */
    Mark of(Entity entity) {
        if (Friends.is(entity)) return showFriends ? friend : null;
        return all.get(Hitboxes.id(entity.getType()));
    }

    final Map<String, Mark> all = new TreeMap<>(); // by id
    int version; // goes up when something is added or removed

    Marks(String saved) {
        load(saved);
    }

    /** New ones each start with the next color. */
    void add(String id) {
        if (all.putIfAbsent(id, new Mark(COLORS[all.size() % COLORS.length], false)) == null) version++;
    }

    void remove(String id) {
        if (all.remove(id) != null) version++;
    }

    /** Written as minecraft:pig=FF5555,minecraft:cow=55FF55. */
    void load(String saved) {
        all.clear();
        version++;
        for (String part : saved.split(",")) {
            String[] halves = part.trim().split("=");
            if (halves.length == 2) all.put(halves[0], Mark.parse(halves[1]));
        }
    }

    String save() {
        StringBuilder saved = new StringBuilder();
        all.forEach((id, mark) -> saved.append(saved.length() == 0 ? "" : ",").append(id).append('=').append(mark.save()));
        return saved.toString();
    }
}
