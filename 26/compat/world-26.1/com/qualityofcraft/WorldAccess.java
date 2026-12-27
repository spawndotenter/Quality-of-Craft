package com.qualityofcraft;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;

/** What draws the world. 26.2 moved parts of it around. */
final class WorldAccess {
    /** Builds all the chunks around you again. */
    static void rebuild(Minecraft client) {
        client.levelRenderer.allChanged();
    }

    static Camera camera(Minecraft client) {
        return client.gameRenderer.getMainCamera();
    }
}
