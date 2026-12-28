package com.qualityofcraft.mixin;

/** What this version calls things. */
final class Names {
    static final String HUD = "net.minecraft.client.gui.Hud";
    static final String ENTITIES = "net.minecraft.client.renderer.extract.LevelExtractor"; // picks which ones to draw
    static final String VISIBLE = "isEntityVisible"; // decides whether to skip one
    static final String HANDS = "submitHandsWithItems", HAND = "submitArmWithItem";
}
