package com.qualityofcraft;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Module settings, saved in config/quality_of_craft.properties. Keybinds are saved by Minecraft. */
public final class Config {
    public static boolean noLimits; // lets module settings go past their usual limits
    public static int speed = 10;
    public static int fastSpeed = 30;
    public static double moveSpeed = 6.5; // Speed module, blocks per second
    public static double addedSpeed = 2;
    public static boolean speedAdded; // on top of your normal speed, instead of one flat speed
    public static int flySpeed = 1; // times creative flying speed
    public static int critChance = 100; // percent
    public static int mineSpeed = 5;     // times the normal mining speed
    public static int xrayTransparency = 100;  // percent, how see-through ordinary blocks are
    public static boolean xrayLiquids = true;
    public static double entityReach = 1;      // extra blocks
    public static double blockReach = 2;
    public static double hitboxScale = 1.25;
    public static boolean totemStrict;      // Auto Totem: always hold one, or only when it could matter
    public static int totemDelay = 0;       // ticks
    public static int totemHealth = 10;     // half hearts
    public static boolean totemElytra = true, totemFall = true, totemExplosion = true;
    public static double longJump = 2, jumpPower = 2; // times a normal jump
    public static boolean hungerSprint = true, hungerGround = true; // what Anti-Hunger keeps from the server
    public static boolean spectateStop = true; // when you take damage
    public static int auraTargets = 1; // attacked at once
    public static double aimStrength = 4, aimRange = 6; // Aim Assist
    public static int aimAngle = 60; // how far from your crosshair a target can be
    public static boolean flyInstant = true; // flying as soon as it is turned on
    public static boolean flyLegacy = false; // the 1.7 behavior: jump once to take off

    public static String openAnimation = "instant"; // one of MenuAnimation.NAMES
    public static String closeAnimation = "instant";
    public static int openMs = 500, closeMs = 500, blurMs = 500; // how long each one takes
    public static boolean hideEnabled; // the modules that are on, in the corner of the screen
    public static boolean hidePopups;  // about turning a module on or off with its key
    public static boolean hideEffects; // your status effects, which are on the left while the modules are shown
    public static boolean blur = true;      // the background, while the menu is open
    public static boolean blurFade = false; // or all at once

    public static int themeHue = Theme.PINK_HUE;
    public static boolean themeGray;
    public static int themeCustom = -1; // a color you mixed (RGB) to use instead of the hue, or -1
    public static boolean themeRainbow; // going through every color, instead of one
    // How the list of enabled modules looks
    public static int listSize, listTransparency, listBackground; // percent
    public static String listColor, listFont; // "menu" for the same as the menu. Colors are a hue, "gray", "rainbow" or mixed like #00FFB8
    public static boolean listBar;

    static {
        resetList();
    }

    static String hex(int rgb) {
        return String.format("#%06X", rgb);
    }

    static void resetList() {
        listSize = 65;
        listTransparency = listBackground = 0;
        listColor = listFont = "menu";
        listBar = true;
    }

    public static boolean legacyMenu; // the dark look of 1.0.0
    public static final String DEFAULT_FONT = "rounded";
    public static final int DEFAULT_SIZE = 150, MAX_SIZE = 200;
    public static String font = DEFAULT_FONT;
    public static int menuSize = DEFAULT_SIZE; // percent, shrunk if the screen is too small

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("quality_of_craft.properties");
    }

    public static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file())) {
            p.load(in);
        } catch (IOException | IllegalArgumentException e) {
            System.err.println("[Quality of Craft] Could not read settings: " + e);
            return;
        }
        read(p);
    }

    static void read(Properties p) {
        try {
            noLimits = Boolean.parseBoolean(p.getProperty("noLimits", "false"));
            speed = Integer.parseInt(p.getProperty("freecam.speed", "10"));
            fastSpeed = Integer.parseInt(p.getProperty("freecam.fastSpeed", "30"));
            moveSpeed = Double.parseDouble(p.getProperty("speed.speed", "6.5"));
            addedSpeed = Double.parseDouble(p.getProperty("speed.added", "2"));
            speedAdded = p.getProperty("speed.mode", "flat").equals("added");
            flySpeed = Integer.parseInt(p.getProperty("fly.speed", "1"));
            critChance = Integer.parseInt(p.getProperty("critical.chance", "100"));
            mineSpeed = Integer.parseInt(p.getProperty("speedMine.speed", "5"));
            xrayTransparency = Integer.parseInt(p.getProperty("xray.transparency", "100"));
            xrayLiquids = Boolean.parseBoolean(p.getProperty("xray.liquids", "true"));
            entityReach = Double.parseDouble(p.getProperty("reach.entity", "1"));
            blockReach = Double.parseDouble(p.getProperty("reach.block", "2"));
            hitboxScale = Double.parseDouble(p.getProperty("hitboxes.scale", "1.25"));
            totemStrict = Boolean.parseBoolean(p.getProperty("autoTotem.strict", "false"));
            totemDelay = Integer.parseInt(p.getProperty("autoTotem.delay", "0"));
            totemHealth = Integer.parseInt(p.getProperty("autoTotem.health", "10"));
            totemElytra = Boolean.parseBoolean(p.getProperty("autoTotem.elytra", "true"));
            totemFall = Boolean.parseBoolean(p.getProperty("autoTotem.fall", "true"));
            totemExplosion = Boolean.parseBoolean(p.getProperty("autoTotem.explosion", "true"));
            auraTargets = Integer.parseInt(p.getProperty("killAura.targets", "1"));
            aimStrength = Double.parseDouble(p.getProperty("aimAssist.strength", "4"));
            aimRange = Double.parseDouble(p.getProperty("aimAssist.range", "6"));
            aimAngle = Integer.parseInt(p.getProperty("aimAssist.angle", "60"));
            longJump = Double.parseDouble(p.getProperty("longJump.distance", "2"));
            jumpPower = Double.parseDouble(p.getProperty("jumpPower.height", "2"));
            hungerSprint = Boolean.parseBoolean(p.getProperty("antiHunger.sprint", "true"));
            hungerGround = Boolean.parseBoolean(p.getProperty("antiHunger.ground", "true"));
            spectateStop = Boolean.parseBoolean(p.getProperty("spectate.stopWhenHurt", "true"));
            Friends.load(java.util.Arrays.asList(p.getProperty("friends.names", "").split(",")));
            for (Marks marks : new Marks[] {Esp.marks, Tracers.marks}) {
                String name = marks == Esp.marks ? "esp" : "tracers";
                marks.showFriends = Boolean.parseBoolean(p.getProperty(name + ".friends", "true"));
                marks.friend = Marks.Mark.parse(p.getProperty(name + ".friendColor", String.format("%06X", Marks.FRIEND)));
            }
            listSize = Integer.parseInt(p.getProperty("theme.list.size", "65"));
            listTransparency = Integer.parseInt(p.getProperty("theme.list.transparency", "0"));
            listBackground = Integer.parseInt(p.getProperty("theme.list.background", "0"));
            listBar = Boolean.parseBoolean(p.getProperty("theme.list.bar", "true"));
            String color = p.getProperty("theme.list.color", "menu"), look = p.getProperty("theme.list.font", "menu");
            listColor = color.matches("gray|rainbow|\\d{1,3}|#[0-9A-F]{6}") ? color : "menu";
            listFont = java.util.Arrays.asList(Theme.FONTS).contains(look) ? look : "menu";
            ModuleList.read(p);
            Setting.limitAll();
            for (String key : new String[] {"blockEsp.blocks", "tracers.entities", "esp.entities"}) {
                if (p.containsKey(key)) marks(key).load(p.getProperty(key));
            }
            if (p.containsKey("killAura.first")) {
                Hitboxes.fill(KillAura.first, java.util.Arrays.asList(p.getProperty("killAura.first").split(",")));
            }
            if (p.containsKey("killAura.whitelist")) {
                Hitboxes.fill(KillAura.whitelist, java.util.Arrays.asList(p.getProperty("killAura.whitelist").split(",")));
            }
            if (p.containsKey("aimAssist.whitelist")) {
                Hitboxes.fill(AimAssist.whitelist, java.util.Arrays.asList(p.getProperty("aimAssist.whitelist").split(",")));
            }
            Hitboxes.setTargets(java.util.Arrays.asList(
                    p.getProperty("hitboxes.entities", Hitboxes.DEFAULT_TARGETS).split(",")));
            flyInstant = Boolean.parseBoolean(p.getProperty("fly.instant", "true"));
            flyLegacy = Boolean.parseBoolean(p.getProperty("fly.legacy", "false"));
            String both = p.getProperty("menu.animation", "instant"); // some pre-releases had one setting for both ways
            openAnimation = animation(p.getProperty("menu.open", both));
            closeAnimation = animation(p.getProperty("menu.close", both));
            openMs = clampTime(Integer.parseInt(p.getProperty("menu.openMs", "500")));
            closeMs = clampTime(Integer.parseInt(p.getProperty("menu.closeMs", "500")));
            blurMs = clampTime(Integer.parseInt(p.getProperty("menu.blurMs", "500")));
            hideEnabled = Boolean.parseBoolean(p.getProperty("menu.hideEnabled",
                    p.getProperty("menu.showEnabled", "true").equals("false") ? "true" : "false")); // its name in 1.3.2
            hidePopups = Boolean.parseBoolean(p.getProperty("menu.hidePopups", "false"));
            hideEffects = Boolean.parseBoolean(p.getProperty("menu.hideEffects", "false"));
            blur = Boolean.parseBoolean(p.getProperty("menu.blur", "true"));
            blurFade = Boolean.parseBoolean(p.getProperty("menu.blurFade", "false"));
            themeHue = clamp(Integer.parseInt(
                    p.getProperty("theme.hue", Integer.toString(Theme.PINK_HUE))), 0, 359);
            legacyMenu = Boolean.parseBoolean(p.getProperty("theme.legacy", "false"));
            themeRainbow = Boolean.parseBoolean(p.getProperty("theme.rainbow", "false"));
            String custom = p.getProperty("theme.custom", "");
            themeCustom = custom.matches("#[0-9A-F]{6}") ? Integer.parseInt(custom.substring(1), 16) : -1;
            themeGray = Boolean.parseBoolean(p.getProperty("theme.gray", "false"));
            menuSize = clamp(Integer.parseInt(p.getProperty("theme.size", Integer.toString(DEFAULT_SIZE))), 60, MAX_SIZE);
            String f = p.getProperty("theme.font", DEFAULT_FONT);
            font = java.util.Arrays.asList(Theme.FONTS).contains(f) ? f : DEFAULT_FONT;
            if (p.getProperty("theme.defaults") == null) { // saved before 1.8.2: move old defaults to the new ones
                if (menuSize == 100) menuSize = DEFAULT_SIZE;
                if (font.equals("default")) font = DEFAULT_FONT;
            }
        } catch (IllegalArgumentException e) {
            System.err.println("[Quality of Craft] Could not read settings: " + e);
        }
    }

    public static void save() {
        try (Writer out = Files.newBufferedWriter(file())) {
            write().store(out, "Quality of Craft");
        } catch (IOException e) {
            System.err.println("[Quality of Craft] Could not save settings: " + e);
        }
    }

    /** Every setting as it is now. */
    static Properties write() {
        Properties p = new Properties();
        p.setProperty("noLimits", Boolean.toString(noLimits));
        p.setProperty("freecam.speed", Integer.toString(speed));
        p.setProperty("freecam.fastSpeed", Integer.toString(fastSpeed));
        p.setProperty("speed.speed", Double.toString(moveSpeed));
        p.setProperty("speed.added", Double.toString(addedSpeed));
        p.setProperty("speed.mode", speedAdded ? "added" : "flat");
        p.setProperty("fly.speed", Integer.toString(flySpeed));
        p.setProperty("critical.chance", Integer.toString(critChance));
        p.setProperty("speedMine.speed", Integer.toString(mineSpeed));
        p.setProperty("xray.transparency", Integer.toString(xrayTransparency));
        p.setProperty("xray.liquids", Boolean.toString(xrayLiquids));
        p.setProperty("reach.entity", Double.toString(entityReach));
        p.setProperty("reach.block", Double.toString(blockReach));
        p.setProperty("hitboxes.scale", Double.toString(hitboxScale));
        p.setProperty("hitboxes.entities", String.join(",", Hitboxes.targets));
        p.setProperty("autoTotem.strict", Boolean.toString(totemStrict));
        p.setProperty("autoTotem.delay", Integer.toString(totemDelay));
        p.setProperty("autoTotem.health", Integer.toString(totemHealth));
        p.setProperty("autoTotem.elytra", Boolean.toString(totemElytra));
        p.setProperty("autoTotem.fall", Boolean.toString(totemFall));
        p.setProperty("autoTotem.explosion", Boolean.toString(totemExplosion));
        p.setProperty("killAura.targets", Integer.toString(auraTargets));
        p.setProperty("longJump.distance", Double.toString(longJump));
        p.setProperty("jumpPower.height", Double.toString(jumpPower));
        p.setProperty("antiHunger.sprint", Boolean.toString(hungerSprint));
        p.setProperty("antiHunger.ground", Boolean.toString(hungerGround));
        p.setProperty("spectate.stopWhenHurt", Boolean.toString(spectateStop));
        p.setProperty("aimAssist.strength", Double.toString(aimStrength));
        p.setProperty("aimAssist.range", Double.toString(aimRange));
        p.setProperty("aimAssist.angle", Integer.toString(aimAngle));
        p.setProperty("aimAssist.whitelist", String.join(",", AimAssist.whitelist));
        p.setProperty("theme.list.size", Integer.toString(listSize));
        p.setProperty("theme.list.transparency", Integer.toString(listTransparency));
        p.setProperty("theme.list.background", Integer.toString(listBackground));
        p.setProperty("theme.list.bar", Boolean.toString(listBar));
        p.setProperty("theme.list.color", listColor);
        p.setProperty("theme.list.font", listFont);
        ModuleList.write(p);
        p.setProperty("friends.names", String.join(",", Friends.names));
        p.setProperty("esp.friends", Boolean.toString(Esp.marks.showFriends));
        p.setProperty("esp.friendColor", Esp.marks.friend.save());
        p.setProperty("tracers.friends", Boolean.toString(Tracers.marks.showFriends));
        p.setProperty("tracers.friendColor", Tracers.marks.friend.save());
        p.setProperty("killAura.first", String.join(",", KillAura.first));
        p.setProperty("killAura.whitelist", String.join(",", KillAura.whitelist));
        for (String key : new String[] {"blockEsp.blocks", "tracers.entities", "esp.entities"}) {
            p.setProperty(key, marks(key).save());
        }
        p.setProperty("fly.instant", Boolean.toString(flyInstant));
        p.setProperty("fly.legacy", Boolean.toString(flyLegacy));
        p.setProperty("menu.open", openAnimation);
        p.setProperty("menu.close", closeAnimation);
        p.setProperty("menu.openMs", Integer.toString(openMs));
        p.setProperty("menu.closeMs", Integer.toString(closeMs));
        p.setProperty("menu.blurMs", Integer.toString(blurMs));
        p.setProperty("menu.blur", Boolean.toString(blur));
        p.setProperty("menu.hideEnabled", Boolean.toString(hideEnabled));
        p.setProperty("menu.hidePopups", Boolean.toString(hidePopups));
        p.setProperty("menu.hideEffects", Boolean.toString(hideEffects));
        p.setProperty("menu.blurFade", Boolean.toString(blurFade));
        p.setProperty("theme.hue", Integer.toString(themeHue));
        p.setProperty("theme.legacy", Boolean.toString(legacyMenu));
        p.setProperty("theme.custom", themeCustom < 0 ? "" : hex(themeCustom));
        p.setProperty("theme.gray", Boolean.toString(themeGray));
        p.setProperty("theme.rainbow", Boolean.toString(themeRainbow));
        p.setProperty("theme.size", Integer.toString(menuSize));
        p.setProperty("theme.font", font);
        p.setProperty("theme.defaults", "2");
        return p;
    }

    private static Marks marks(String key) {
        return key.startsWith("blockEsp") ? BlockEsp.marks : key.startsWith("esp") ? Esp.marks : Tracers.marks;
    }

    private static String animation(String name) {
        return java.util.Arrays.asList(MenuAnimation.NAMES).contains(name) ? name : "instant";
    }

    public static int clampTime(int ms) {
        return clamp(ms, MenuAnimation.MIN_MS, MenuAnimation.MAX_MS);
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
