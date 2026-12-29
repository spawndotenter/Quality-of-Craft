package com.qualityofcraft;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

/** Setups you can save and go back to, each a file in config/quality_of_craft_profiles. */
final class Profiles {
    static final int MAX = 20, NAME_LENGTH = 24;

    /** What a profile can keep. */
    enum Part {
        MODULES("Modules"), THEME("Theme"), CONFIG("Config"), KEYBINDS("Keybinds"), NAMES("Module names");

        final String label;

        Part(String label) {
            this.label = label;
        }

        /** Which part a saved setting belongs to, or null if it never comes along. */
        static Part of(String key) {
            if (key.startsWith("profile.") || key.startsWith("friends.") || key.equals("favorites")) return null;
            if (key.startsWith("name.")) return NAMES;
            if (key.startsWith("key.")) return KEYBINDS;
            if (key.startsWith("theme.")) return THEME;
            return key.startsWith("menu.") || key.equals("noLimits") ? CONFIG : MODULES;
        }
    }

    static final class Profile {
        final int number; // its file's name, and its place in the list
        String name;
        boolean fresh; // just made, so saving it for the first time replaces nothing you'd miss
        final Set<Part> parts = EnumSet.noneOf(Part.class);
        private final Properties saved = new Properties();

        Profile(int number, String name) {
            this.number = number;
            this.name = name;
        }

        String summary() {
            List<String> labels = new ArrayList<>();
            for (Part part : parts) labels.add(part.label);
            return labels.isEmpty() ? "Nothing" : String.join(", ", labels);
        }
    }

    static final List<Profile> all = new ArrayList<>();

    private Profiles() {}

    private static Path folder() {
        return FabricLoader.getInstance().getConfigDir().resolve("quality_of_craft_profiles");
    }

    private static Path file(Profile profile) {
        return folder().resolve(profile.number + ".properties");
    }

    /** Finds the saved profiles when the game starts. */
    static void find() {
        all.clear();
        if (!Files.isDirectory(folder())) return;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder(), "*.properties")) {
            for (Path file : files) {
                String number = file.getFileName().toString().replace(".properties", "");
                if (!number.matches("\\d{1,9}")) continue;
                Profile profile = new Profile(Integer.parseInt(number), "Profile " + number);
                try (Reader in = Files.newBufferedReader(file)) {
                    profile.saved.load(in);
                } catch (IOException | IllegalArgumentException e) {
                    System.err.println("[Quality of Craft] Could not read profile " + file + ": " + e);
                    continue;
                }
                profile.name = profile.saved.getProperty("profile.name", profile.name);
                String parts = "," + profile.saved.getProperty("profile.parts", "MODULES") + ",";
                for (Part part : Part.values()) if (parts.contains("," + part + ",")) profile.parts.add(part);
                all.add(profile);
            }
        } catch (IOException e) {
            System.err.println("[Quality of Craft] Could not look for profiles: " + e);
        }
        all.sort(Comparator.comparingInt(profile -> profile.number));
    }

    /** A new one, keeping your modules as they are now. Null if there's no room for more. */
    static Profile create() {
        if (all.size() >= MAX) return null;
        int number = all.isEmpty() ? 1 : all.get(all.size() - 1).number + 1, i = 1;
        while (named("Profile " + i)) i++;
        Profile profile = new Profile(number, "Profile " + i);
        profile.parts.add(Part.MODULES);
        profile.fresh = true;
        all.add(profile);
        save(profile);
        return profile;
    }

    private static boolean named(String name) {
        for (Profile profile : all) if (profile.name.equals(name)) return true;
        return false;
    }

    /** Updates it to how things are now. False if it couldn't be written. */
    static boolean save(Profile profile) {
        profile.saved.clear();
        for (Part part : profile.parts) capture(profile, part);
        return write(profile);
    }

    /** Adds a part as it is now, or leaves it out. What was saved comes back if you change your mind before saving. */
    static void setPart(Profile profile, Part part, boolean on) {
        if (on) {
            profile.parts.add(part);
            boolean has = false;
            for (String key : profile.saved.stringPropertyNames()) has |= Part.of(key) == part;
            if (!has) capture(profile, part);
        } else {
            profile.parts.remove(part);
        }
        write(profile);
    }

    static void rename(Profile profile, String name) {
        if (name.isBlank()) return;
        profile.name = name.trim();
        write(profile);
    }

    static void delete(Profile profile) {
        all.remove(profile);
        try {
            Files.deleteIfExists(file(profile));
        } catch (IOException e) {
            System.err.println("[Quality of Craft] Could not delete profile " + profile.name + ": " + e);
        }
    }

    private static void capture(Profile profile, Part part) {
        Properties now = current();
        for (String key : now.stringPropertyNames()) {
            if (Part.of(key) == part) profile.saved.setProperty(key, now.getProperty(key));
        }
    }

    private static Properties current() {
        Properties now = Config.write();
        for (int i = 0; i < MenuScreen.MODULE_COUNT; i++) {
            KeyBinding key = MenuScreen.moduleKey(i);
            now.setProperty("on." + id(key), Boolean.toString(MenuScreen.isOn(i)));
            now.setProperty("key." + id(key), key.getBoundKeyTranslationKey());
        }
        for (KeyBinding key : otherKeys()) now.setProperty("key." + id(key), key.getBoundKeyTranslationKey());
        return now;
    }

    /** The ones that don't turn a module on or off. */
    private static KeyBinding[] otherKeys() {
        return new KeyBinding[] {QualityOfCraft.openKey, QualityOfCraft.spectatePreviousKey, QualityOfCraft.spectateNextKey};
    }

    static String id(KeyBinding key) {
        return key.getId().replace("key.quality_of_craft.", "");
    }

    private static boolean write(Profile profile) {
        profile.saved.setProperty("profile.name", profile.name);
        List<String> parts = new ArrayList<>();
        for (Part part : profile.parts) parts.add(part.name());
        profile.saved.setProperty("profile.parts", String.join(",", parts));
        try {
            Files.createDirectories(folder());
            try (Writer out = Files.newBufferedWriter(file(profile))) {
                profile.saved.store(out, "Quality of Craft profile");
            }
            return true;
        } catch (IOException e) {
            System.err.println("[Quality of Craft] Could not save profile " + profile.name + ": " + e);
            return false;
        }
    }

    /** Puts back everything it keeps, and leaves the rest alone. */
    static void load(Profile profile) {
        Properties wanted = Config.write(); // so anything it doesn't mention stays as it is
        for (String key : profile.saved.stringPropertyNames()) {
            if (profile.parts.contains(Part.of(key))) wanted.setProperty(key, profile.saved.getProperty(key));
        }
        if (profile.parts.contains(Part.THEME)) { // a hue from before these existed
            if (!profile.saved.containsKey("theme.custom")) wanted.setProperty("theme.custom", "");
            if (!profile.saved.containsKey("theme.rainbow")) wanted.setProperty("theme.rainbow", "false");
        }
        boolean xray = XRay.active, liquids = Config.xrayLiquids;
        boolean instant = Config.flyInstant, legacy = Config.flyLegacy;
        int transparency = Config.xrayTransparency;
        Config.read(wanted);
        Config.save();

        for (int i = 0; i < MenuScreen.MODULE_COUNT; i++) {
            String on = wanted.getProperty("on." + id(MenuScreen.moduleKey(i)));
            if (on != null && Boolean.parseBoolean(on) != MenuScreen.isOn(i)) MenuScreen.toggle(i);
        }
        // Turning these on or off already does this
        if (xray && XRay.active && (liquids != Config.xrayLiquids || transparency != Config.xrayTransparency)) XRay.rebuild();
        if (Fly.active && (instant != Config.flyInstant || legacy != Config.flyLegacy)) Fly.restart();

        if (!profile.parts.contains(Part.KEYBINDS)) return;
        for (int i = 0; i < MenuScreen.MODULE_COUNT; i++) bind(MenuScreen.moduleKey(i), wanted);
        for (KeyBinding key : otherKeys()) bind(key, wanted);
        KeyBinding.updateKeysByCode();
        MinecraftClient.getInstance().options.write();
    }

    private static void bind(KeyBinding key, Properties wanted) {
        String bound = wanted.getProperty("key." + id(key));
        if (bound == null) return;
        try {
            key.setBoundKey(InputUtil.fromTranslationKey(bound));
        } catch (IllegalArgumentException e) {
            // Not a key this version knows, so keep the one you have
        }
    }
}
