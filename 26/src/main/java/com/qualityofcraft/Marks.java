package com.qualityofcraft;

import java.util.Map;
import java.util.TreeMap;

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
        boolean rainbow, tracer;

        Mark(int color, boolean tracer) {
            this.color = color;
            this.tracer = tracer;
        }

        /** What it looks like right now. */
        int rgb() {
            return rainbow ? hue(System.currentTimeMillis() % ROUND * 360f / ROUND) : color;
        }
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

    /** Written as minecraft:pig=FF5555, with a 1 in front of the color for a rainbow and a + at the end for a tracer. */
    void load(String saved) {
        all.clear();
        version++;
        for (String part : saved.split(",")) {
            String[] halves = part.trim().split("=");
            if (halves.length != 2) continue;
            boolean tracer = halves[1].endsWith("+");
            int color = Integer.parseInt(halves[1].replace("+", ""), 16);
            Mark mark = new Mark(color & 0xFFFFFF, tracer);
            mark.rainbow = (color & RAINBOW) != 0;
            all.put(halves[0], mark);
        }
    }

    String save() {
        StringBuilder saved = new StringBuilder();
        all.forEach((id, mark) -> saved.append(saved.length() == 0 ? "" : ",").append(id).append('=')
                .append(String.format("%06X", mark.color | (mark.rainbow ? RAINBOW : 0))).append(mark.tracer ? "+" : ""));
        return saved.toString();
    }
}
