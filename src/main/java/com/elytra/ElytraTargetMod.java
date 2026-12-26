package com.elytra;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

public class ElytraTargetMod implements ClientModInitializer {
    private static KeyMapping toggleKey;
    private static boolean enabled = false;

    private static final double RANGE = 20.0;

    private static boolean lastTargetBoosting = false;
    private static long targetBoostStartTime = 0;
    private static boolean extraShotDone = false;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.elytratarget.toggle",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.elytratarget"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) {
                enabled = !enabled;
                if (client.player != null) {
                    client.player.displayClientMessage(
                            net.minecraft.network.chat.Component.literal("Elytra Target: " + (enabled ? "ON" : "OFF")),
                            true
                    );
                }
            }

            if (!enabled || client.player == null || client.level == null) return;
            if (!client.player.isFallFlying()) return;

            Player target = findClosestTarget(client);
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

    private static Player findClosestTarget(Minecraft client) {
        Player best = null;
        double bestDist = RANGE * RANGE;
        for (Player p : client.level.players()) {
            if (p == client.player || !p.isAlive()) continue;
            double d = client.player.distanceToSqr(p);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private static void rotateTo(Minecraft client, Player target) {
        double dx = target.getX() - client.player.getX();
        double dy = (target.getY() + target.getEyeHeight()) - (client.player.getY() + client.player.getEyeHeight());
        double dz = target.getZ() - client.player.getZ();
        double distXZ = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, distXZ)));

        client.player.setYRot(yaw);
        client.player.setXRot(pitch);
    }

    private static boolean isUsingFirework(Player target) {
        if (!target.isFallFlying()) return false;
        boolean holdingFirework = target.getMainHandItem().is(Items.FIREWORK_ROCKET)
                || target.getOffhandItem().is(Items.FIREWORK_ROCKET);
        double speed = target.getDeltaMovement().length();
        return holdingFirework && speed > 1.0;
    }

    private static void useFirework(Minecraft client) {
        if (client.player == null || client.gameMode == null) return;
        int slot = findFireworkSlot(client);
        if (slot == -1) return;

        client.player.getInventory().selected = slot;
        client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND);
    }

    private static int findFireworkSlot(Minecraft client) {
        if (client.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            if (client.player.getInventory().getItem(i).is(Items.FIREWORK_ROCKET)) {
                return i;
            }
        }
        return -1;
    }
}
