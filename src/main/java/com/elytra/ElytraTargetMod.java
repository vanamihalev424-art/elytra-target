package com.elytra;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class ElytraTargetMod implements ClientModInitializer {
    private static KeyBinding toggleKey;
    private static boolean enabled = false;

    private static final double RANGE = 20.0;

    private static boolean lastTargetBoosting = false;
    private static long targetBoostStartTime = 0;
    private static boolean extraShotDone = false;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category CATEGORY = KeyBinding.Category.register(
                Identifier.fromNamespaceAndPath("elytratarget", "main")
        );

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.elytratarget.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                enabled = !enabled;
                if (client.player != null) {
                    client.player.sendMessage(
                            net.minecraft.text.Text.literal("Elytra Target: " + (enabled ? "ON" : "OFF")),
                            true
                    );
                }
            }

            if (!enabled || client.player == null || client.world == null) return;
            if (!client.player.isFallFlying()) return;

            PlayerEntity target = findClosestTarget(client);
            if (target == null) {
                lastTargetBoosting = false;
                extraShotDone = false;
                return;
            }

            rotateTo(client, target);

            boolean targetBoosting = isUsingFirework(target);
            long now = System.currentTimeMillis();

            if (targetBoosting && !lastTargetBoosting) {
                useFirework(client);
                targetBoostStartTime = now;
                extraShotDone = false;
            } else if (targetBoosting && lastTargetBoosting) {
                if (!extraShotDone && now - targetBoostStartTime > 250) {
                    useFirework(client);
                    extraShotDone = true;
                }
            }

            lastTargetBoosting = targetBoosting;
        });
    }

    private static PlayerEntity findClosestTarget(MinecraftClient client) {
        PlayerEntity best = null;
        double bestDist = RANGE * RANGE;
        for (PlayerEntity p : client.world.getPlayers()) {
            if (p == client.player || !p.isAlive()) continue;
            double d = client.player.squaredDistanceTo(p);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private static void rotateTo(MinecraftClient client, PlayerEntity target) {
        double dx = target.getX() - client.player.getX();
        double dy = (target.getY() + target.getEyeHeight(target.getPose())) - (client.player.getY() + client.player.getEyeHeight(client.player.getPose()));
        double dz = target.getZ() - client.player.getZ();
        double distXZ = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, distXZ)));

        client.player.setYaw(yaw);
        client.player.setPitch(pitch);
    }

    private static boolean isUsingFirework(PlayerEntity target) {
        if (!target.isFallFlying()) return false;
        boolean holdingFirework = target.getMainHandStack().isOf(Items.FIREWORK_ROCKET)
                || target.getOffHandStack().isOf(Items.FIREWORK_ROCKET);
        double speed = target.getVelocity().length();
        return holdingFirework && speed > 1.0;
    }

    private static void useFirework(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;
        int slot = findFireworkSlot(client);
        if (slot == -1) return;

        client.player.getInventory().setSelectedSlot(slot);
        client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);
    }

    private static int findFireworkSlot(MinecraftClient client) {
        if (client.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getStack(i).isOf(Items.FIREWORK_ROCKET)) {
                return i;
            }
        }
        return -1;
    }
}
