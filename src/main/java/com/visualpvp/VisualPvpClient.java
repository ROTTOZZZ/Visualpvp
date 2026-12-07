package com.visualpvp;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class VisualPvpClient implements ClientModInitializer {
    private static KeyBinding toggleHud;
    private static KeyBinding cycleStyle;
    private static KeyBinding openSettings;

    @Override
    public void onInitializeClient() {
        Config.load();

        // Seit 1.21.9 braucht ein Keybinding ein Category-Objekt statt eines Strings.
        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("visualpvp", "main"));

        toggleHud = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualpvp.toggle_hud", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, category));
        cycleStyle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualpvp.cycle_style", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_J, category));

        openSettings = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.visualpvp.open_settings", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        HudRenderer.init();

        ClientTickEvents.END_WORLD_TICK.register(CombatEffects::tick);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openSettings.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new SettingsScreen(null));
                }
            }
            while (toggleHud.wasPressed()) {
                Config.hudEnabled = !Config.hudEnabled;
                Config.save();
            }
            while (cycleStyle.wasPressed()) {
                Config.deathStyle = Config.deathStyle.next();
                Config.save();
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("Death style: " + Config.deathStyle.label), true);
                }
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            TpsTracker.reset();
            CombatEffects.clear();
        });
    }
}
