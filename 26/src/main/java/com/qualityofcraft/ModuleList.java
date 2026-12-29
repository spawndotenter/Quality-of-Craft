package com.qualityofcraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** The names you gave modules, and your favorites, which come first in the menu. */
final class ModuleList {
    static final int NAME_LENGTH = 20;
    private static final String[] names = new String[MenuScreen.MODULE_COUNT]; // null for the usual name
    static final List<Integer> favorites = new ArrayList<>(); // in the order you picked them

    private ModuleList() {}

    /** Null if it still has its usual name. */
    static String custom(int module) {
        return names[module];
    }

    static void rename(int module, String name) {
        names[module] = name.isBlank() ? null : name.trim();
    }

    static void favorite(int module) {
        if (!favorites.remove((Integer) module)) favorites.add(module);
        Config.save();
    }

    /** Every module, in the order the menu lists them. */
    static List<Integer> order() {
        List<Integer> order = new ArrayList<>(favorites);
        for (int i = 0; i < MenuScreen.MODULE_COUNT; i++) if (!favorites.contains(i)) order.add(i);
        return order;
    }

    static void read(Properties p) {
        favorites.clear();
        for (String id : p.getProperty("favorites", "").split(",")) {
            for (int i = 0; i < MenuScreen.MODULE_COUNT; i++) {
                if (id(i).equals(id) && !favorites.contains(i)) favorites.add(i);
            }
        }
        for (int i = 0; i < MenuScreen.MODULE_COUNT; i++) rename(i, p.getProperty("name." + id(i), ""));
    }

    static void write(Properties p) {
        List<String> ids = new ArrayList<>();
        for (int module : favorites) ids.add(id(module));
        p.setProperty("favorites", String.join(",", ids));
        for (int i = 0; i < MenuScreen.MODULE_COUNT; i++) p.setProperty("name." + id(i), names[i] == null ? "" : names[i]);
    }

    private static String id(int module) {
        return Profiles.id(MenuScreen.moduleKey(module));
    }
}
