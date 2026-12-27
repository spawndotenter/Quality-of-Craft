package com.qualityofcraft;

import java.util.Map;
import java.util.TreeMap;

/** Picked blocks or entities, each with its own color, and a tracer if it should have one. */
final class Marks {
    static final int[] COLORS = {0xFF5555, 0xFFAA33, 0xFFFF55, 0x55FF55, 0x55FFFF, 0x5588FF, 0xAA55FF, 0xFF55CC, 0xFFFFFF};

    static final class Mark {
        int color; // RGB
        boolean tracer;

        Mark(int color, boolean tracer) {
            this.color = color;
            this.tracer = tracer;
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

    /** Written as minecraft:pig=FF5555, with a + at the end for a tracer. */
    void load(String saved) {
        all.clear();
        version++;
        for (String part : saved.split(",")) {
            String[] halves = part.trim().split("=");
            if (halves.length != 2) continue;
            boolean tracer = halves[1].endsWith("+");
            all.put(halves[0], new Mark(Integer.parseInt(halves[1].replace("+", ""), 16) & 0xFFFFFF, tracer));
        }
    }

    String save() {
        StringBuilder saved = new StringBuilder();
        all.forEach((id, mark) -> saved.append(saved.length() == 0 ? "" : ",").append(id).append('=')
                .append(String.format("%06X", mark.color)).append(mark.tracer ? "+" : ""));
        return saved.toString();
    }
}
