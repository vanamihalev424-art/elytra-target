package com.elytra;

import com.elytra.module.ElytraTargetModule;
import com.elytra.ui.ClickGuiScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ElytraTargetMod implements ClientModInitializer {
    public static ModuleManager manager;
    private static KeyBinding guiKey;

    @Override
    public void onInitializeClient() {
        manager = new ModuleManager();
        manager.register(new ElytraTargetModule());

        KeyBinding.Category CATEGORY = KeyBinding.Category.create(
                Identifier.of("elytratarget", "main")
        );

        guiKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.elytratarget.gui",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (guiKey.wasPressed()) {
                client.setScreen(new ClickGuiScreen(manager));
            }

            if (client.player == null || client.world == null) return;
            manager.onTick();
        });
    }
}
