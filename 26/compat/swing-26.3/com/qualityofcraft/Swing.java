package com.qualityofcraft;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;

final class Swing {
    static void hand(LocalPlayer player) {
        player.swing(InteractionHand.MAIN_HAND, player.getMainHandItem().getAttackAnimation(), false);
    }
}
