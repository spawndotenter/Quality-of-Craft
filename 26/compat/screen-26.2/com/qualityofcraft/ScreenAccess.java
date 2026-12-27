package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** The open screen and HUD state. 26.2 moved these from Minecraft to its gui. */
final class ScreenAccess {
    static Screen get(Minecraft client) {
        return client.gui.screen();
    }

    static void set(Minecraft client, Screen screen) {
        client.gui.setScreen(screen);
    }

    /** Hidden with F1. */
    static boolean hudHidden(Minecraft client) {
        return client.gui.hud.isHidden();
    }
}
