package com.qualityofcraft;

import java.util.function.BooleanSupplier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import net.minecraft.client.option.KeyBinding;

public class QualityOfCraft implements ClientModInitializer {
    public static KeyBinding openKey;

    public static KeyBinding freecamKey;
    public static KeyBinding speedKey;
    public static KeyBinding autoStepKey;
    public static KeyBinding flyKey;
    public static KeyBinding jesusKey;
    public static KeyBinding noFallDamageKey;
    public static KeyBinding autoSwingKey;
    public static KeyBinding criticalKey;
    public static KeyBinding airJumpKey;
    public static KeyBinding speedMineKey;
    public static KeyBinding packetMineKey;
    public static KeyBinding xrayKey;
    public static KeyBinding reachKey;
    public static KeyBinding hitboxesKey;
    public static KeyBinding autoTotemKey;
    public static KeyBinding killAuraKey;
    public static KeyBinding blockEspKey;
    public static KeyBinding tracersKey;
    public static KeyBinding espKey;
    public static KeyBinding longJumpKey;
    public static KeyBinding jumpPowerKey;
    public static KeyBinding antiHungerKey;
    public static KeyBinding toggleSneakKey;
    public static KeyBinding aimAssistKey;
    public static KeyBinding blinkKey;
    public static KeyBinding spectateKey;
    public static KeyBinding spectatePreviousKey;
    public static KeyBinding spectateNextKey;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = KeyBinding.Category.create(
                Identifier.of("quality_of_craft", "main"));
        // 96 = the ` / ~ key
        openKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.open", 96, category));
        // 297 = F8
        freecamKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.freecam", 297, category));
        // 71 = G
        speedKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.speed", 71, category));
        // 78 = N
        aimAssistKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.aim", 78, category));
        // -1 = no key until you pick one
        autoStepKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.auto_step", -1, category));
        flyKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.fly", -1, category));
        jesusKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.jesus", -1, category));
        noFallDamageKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.no_fall_damage", -1, category));
        autoSwingKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.auto_swing", -1, category));
        criticalKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.critical", -1, category));
        airJumpKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.air_jump", -1, category));
        speedMineKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.speed_mine", -1, category));
        packetMineKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.packet_mine", -1, category));
        // 88 = X
        xrayKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.xray", 88, category));
        reachKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.reach", -1, category));
        hitboxesKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.hitboxes", -1, category));
        autoTotemKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.auto_totem", -1, category));
        killAuraKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.kill_aura", -1, category));
        blockEspKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.block_esp", -1, category));
        tracersKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.tracers", -1, category));
        espKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.esp", -1, category));
        longJumpKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.long_jump", -1, category));
        jumpPowerKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.jump_power", -1, category));
        antiHungerKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.anti_hunger", -1, category));
        toggleSneakKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.toggle_sneak", -1, category));
        blinkKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.blink", -1, category));
        spectateKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.spectate", -1, category));
        // 81 = Q, 69 = E
        spectatePreviousKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.spectate_previous", 81, category));
        spectateNextKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding("key.quality_of_craft.spectate_next", 69, category));
        Config.load();
        Updates.check(MenuScreen.versionOf("quality_of_craft"));
        Profiles.find();
        XRay.register();
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(PacketMine::render);
        HudElementRegistry.addLast(Identifier.of("quality_of_craft", "enabled"),
                (ctx, tickCounter) -> EnabledList.render(ctx));
        HudElementRegistry.addLast(Identifier.of("quality_of_craft", "toast"),
                (ctx, tickCounter) -> Toast.render(ctx));
        // The enabled modules are where the game shows your status effects, so those go to the left
        HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, effects -> (ctx, tickCounter) -> {
            if (!EnabledList.isShown() && !Config.hideEffects) effects.render(ctx, tickCounter);
        });
        // The list of players moves down for it. Moving all of its layer works no matter which mod draws the list.
        HudElementRegistry.replaceElement(VanillaHudElements.PLAYER_LIST, list -> (ctx, tickCounter) -> {
            ctx.getMatrices().pushMatrix();
            ctx.getMatrices().translate(0, Toast.room());
            list.render(ctx, tickCounter);
            ctx.getMatrices().popMatrix();
        });
        // Round button in the top right of the title screen and pause menu, and next to it whether there's a new version
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            int x = width - MenuButton.SIZE - 8, y = 8;
            if (screen instanceof TitleScreen) { // first, so the round button ends up on top
                NewsButton news = new NewsButton(x, y);
                Screens.getButtons(screen).add(news);
                ScreenEvents.afterTick(screen).register(open -> news.update());
            }
            if (screen instanceof TitleScreen || screen instanceof GameMenuScreen) {
                Screens.getButtons(screen).add(new MenuButton(screen, x, y));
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
            while (openKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new MenuScreen(null));
                }
            }
        });
    }

    /** Toggles a module when its key is pressed and shows that at the top of the screen. */
    private static void onKey(MinecraftClient client, KeyBinding key, String name,
            Runnable toggle, BooleanSupplier active) {
        while (key.wasPressed()) {
            if (client.currentScreen != null) continue;
            boolean before = active.getAsBoolean();
            toggle.run();
            if (active.getAsBoolean() == before && Toast.isSaying()) continue; // it said why not
            if (!Config.hidePopups) Toast.show(key.getBoundKeyLocalizedText(), MenuScreen.nameOf(key, name), active.getAsBoolean());
        }
    }
}
