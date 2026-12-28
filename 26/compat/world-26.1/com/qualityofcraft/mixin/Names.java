package com.qualityofcraft.mixin;

/** What this version calls things. */
final class Names {
    static final String HUD = "net.minecraft.client.gui.Gui";
    static final String ENTITIES = "net.minecraft.client.renderer.LevelRenderer"; // picks which ones to draw
    static final String VISIBLE = "extractVisibleEntities"; // decides whether to skip one
    static final String HANDS = "renderHandsWithItems", HAND = "renderArmWithItem";
}
