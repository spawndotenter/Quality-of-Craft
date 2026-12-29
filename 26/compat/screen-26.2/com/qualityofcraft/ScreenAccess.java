package com.qualityofcraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;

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

    /** What F3 shows. */
    static boolean debugShown(Minecraft client) {
        return client.gui.hud.getDebugOverlay().showDebugScreen();
    }

    static Identifier effectIcon(Holder<MobEffect> effect) {
        return Hud.getMobEffectSprite(effect);
    }
}
