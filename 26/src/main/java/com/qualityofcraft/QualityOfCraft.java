package com.qualityofcraft;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;

public class QualityOfCraft implements ClientModInitializer {
    public static KeyMapping openKey;

    public static KeyMapping freecamKey;
    public static KeyMapping speedKey;
    public static KeyMapping autoStepKey;
    public static KeyMapping flyKey;
    public static KeyMapping jesusKey;
    public static KeyMapping noFallDamageKey;
    public static KeyMapping autoSwingKey;
    public static KeyMapping criticalKey;
    public static KeyMapping airJumpKey;
    public static KeyMapping speedMineKey;
    public static KeyMapping packetMineKey;
    public static KeyMapping xrayKey;
    public static KeyMapping reachKey;
    public static KeyMapping hitboxesKey;
    public static KeyMapping autoTotemKey;
    public static KeyMapping killAuraKey;
    public static KeyMapping blockEspKey;
    public static KeyMapping tracersKey;
    public static KeyMapping espKey;
    public static KeyMapping longJumpKey;
    public static KeyMapping jumpPowerKey;
    public static KeyMapping antiHungerKey;
    public static KeyMapping toggleSneakKey;
    public static KeyMapping aimAssistKey;
    public static KeyMapping blinkKey;
    public static KeyMapping spectateKey;
    public static KeyMapping spectatePreviousKey;
    public static KeyMapping spectateNextKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("quality_of_craft", "main"));
        openKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.open", InputConstants.KEY_GRAVE, category));
        freecamKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.freecam", InputConstants.KEY_F8, category));
        speedKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.speed", InputConstants.KEY_G, category));
        int none = InputConstants.UNKNOWN.getValue(); // no key until you pick one
        aimAssistKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.aim", InputConstants.KEY_N, category));
        autoStepKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.auto_step", none, category));
        flyKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.fly", none, category));
        jesusKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.jesus", none, category));
        noFallDamageKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.no_fall_damage", none, category));
        autoSwingKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.auto_swing", none, category));
        criticalKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.critical", none, category));
        airJumpKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.air_jump", none, category));
        speedMineKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.speed_mine", none, category));
        packetMineKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.packet_mine", none, category));
        xrayKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.xray", InputConstants.KEY_X, category));
        reachKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.reach", none, category));
        hitboxesKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.hitboxes", none, category));
        autoTotemKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.auto_totem", none, category));
        killAuraKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.kill_aura", none, category));
        blockEspKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.block_esp", none, category));
        tracersKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.tracers", none, category));
        espKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.esp", none, category));
        longJumpKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.long_jump", none, category));
        jumpPowerKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.jump_power", none, category));
        antiHungerKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.anti_hunger", none, category));
        toggleSneakKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.toggle_sneak", none, category));
        blinkKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.blink", none, category));
        spectateKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.spectate", none, category));
        spectatePreviousKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.spectate_previous", InputConstants.KEY_Q, category));
        spectateNextKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.quality_of_craft.spectate_next", InputConstants.KEY_E, category));
        Config.load();
        Updates.check(MenuScreen.versionOf("quality_of_craft"));
        Profiles.find();
        XRay.register();
        Draw.hud(Identifier.fromNamespaceAndPath("quality_of_craft", "enabled"), EnabledList::render);
        Draw.hud(Identifier.fromNamespaceAndPath("quality_of_craft", "toast"), Toast::render);
        Draw.replaceEffects();
        Draw.belowToast();
        // Round button in the top right of the title screen and pause menu, and next to it whether there's a new version
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            int x = width - MenuButton.SIZE - 8, y = 8;
            if (screen instanceof TitleScreen) { // first, so the round button ends up on top
                NewsButton news = new NewsButton(x, y);
                Screens.getWidgets(screen).add(news);
                ScreenEvents.afterTick(screen).register(open -> news.update());
            }
            if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
                Screens.getWidgets(screen).add(new MenuButton(screen, x, y));
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Freecam.tick(client);
            Spectate.tick(client);
            Blink.tick(client);
            Fly.tick(client);
            LongJump.tick(client);
            AntiHunger.tick(client);
            AirJump.tick(client);
            PacketMine.tick(client);
            AutoTotem.tick(client);
            KillAura.tick(client);
            AimAssist.tick(client);
            BlockEsp.tick(client);
            onKey(client, autoStepKey, "Auto Step", AutoStep::toggle, () -> AutoStep.active);
            onKey(client, jesusKey, "Jesus", Jesus::toggle, () -> Jesus.active);
            onKey(client, noFallDamageKey, "No Fall Damage", NoFallDamage::toggle, () -> NoFallDamage.active);
            onKey(client, autoSwingKey, "Auto Swing", AutoSwing::toggle, () -> AutoSwing.active);
            onKey(client, criticalKey, "Critical", Critical::toggle, () -> Critical.active);
            onKey(client, airJumpKey, "Air Jump", AirJump::toggle, () -> AirJump.active);
            onKey(client, speedMineKey, "Speed Mine", SpeedMine::toggle, () -> SpeedMine.active);
            onKey(client, packetMineKey, "Packet Mine", PacketMine::toggle, () -> PacketMine.active);
            onKey(client, xrayKey, "X-Ray", XRay::toggle, () -> XRay.active);
            onKey(client, reachKey, "Reach", Reach::toggle, () -> Reach.active);
            onKey(client, hitboxesKey, "Hitboxes", Hitboxes::toggle, () -> Hitboxes.active);
            onKey(client, autoTotemKey, "Auto Totem", AutoTotem::toggle, () -> AutoTotem.active);
            onKey(client, killAuraKey, "Kill Aura", KillAura::toggle, () -> KillAura.active);
            onKey(client, blockEspKey, "Block ESP", BlockEsp::toggle, () -> BlockEsp.active);
            onKey(client, tracersKey, "Tracers", Tracers::toggle, () -> Tracers.active);
            onKey(client, espKey, "ESP", Esp::toggle, () -> Esp.active);
            onKey(client, longJumpKey, "Long Jump", LongJump::toggle, () -> LongJump.active);
            onKey(client, jumpPowerKey, "Jump Power", JumpPower::toggle, () -> JumpPower.active);
            onKey(client, antiHungerKey, "Anti-Hunger", AntiHunger::toggle, () -> AntiHunger.active);
            onKey(client, toggleSneakKey, "Toggle Sneak", ToggleSneak::toggle, () -> ToggleSneak.active);
            onKey(client, aimAssistKey, "Aim Assist", AimAssist::toggle, () -> AimAssist.active);
            onKey(client, blinkKey, "Blink", Blink::toggle, () -> Blink.active);
            onKey(client, spectateKey, "Spectate", Spectate::toggle, () -> Spectate.active);
            onKey(client, flyKey, "Fly", Fly::toggle, () -> Fly.active);
            onKey(client, speedKey, "Speed", Speed::toggle, () -> Speed.active);
            onKey(client, freecamKey, "Freecam", Freecam::toggle, () -> Freecam.active);
            while (openKey.consumeClick()) {
                if (ScreenAccess.get(client) == null) {
                    ScreenAccess.set(client, new MenuScreen(null));
                }
            }
        });
    }

    /** Toggles a module when its key is pressed and shows that at the top of the screen. */
    private static void onKey(Minecraft client, KeyMapping key, String name,
            Runnable toggle, BooleanSupplier active) {
        while (key.consumeClick()) {
            if (ScreenAccess.get(client) != null) continue;
            boolean before = active.getAsBoolean();
            toggle.run();
            if (active.getAsBoolean() == before && Toast.isSaying()) continue; // it said why not
            if (!Config.hidePopups) Toast.show(key.getTranslatedKeyMessage(), MenuScreen.nameOf(key, name), active.getAsBoolean());
        }
    }
}
