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
    private static final float TURN_SPEED = 0.18f;
    private static final float MAX_TURN_PER_TICK = 4.0f;
    private static final float DEAD_ZONE = 2.0f;
    private static final double PREDICTION_TICKS = 4.0;

    private static boolean lastTargetBoosting = false;
    private static long targetBoostStartTime = 0;
    private static boolean extraShotDone = false;

    private static int previousSlot = -1;
    private static long fireworkSwitchTime = 0;
    private static boolean waitingToSwitchBack = false;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category CATEGORY = KeyBinding.Category.create(
                Identifier.of("elytratarget", "main")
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
                if (client.player != null && client.inGameHud != null) {
                    client.inGameHud.setOverlayMessage(
                            net.minecraft.text.Text.literal("Elytra Target: " + (enabled ? "ON" : "OFF")),
                            false
                    );
                }
            }

            if (!enabled || client.player == null || client.world == null) return;

            if (!client.player.isGliding()) {
                if (waitingToSwitchBack) switchBack(client);
                return;
            }

            if (waitingToSwitchBack && System.currentTimeMillis() - fireworkSwitchTime > 1000) {
                switchBack(client);
            }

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
        double px = target.getX() + target.getVelocity().x * PREDICTION_TICKS;
        double py = target.getY() + target.getVelocity().y * PREDICTION_TICKS;
        double pz = target.getZ() + target.getVelocity().z * PREDICTION_TICKS;

        double dx = px - client.player.getX();
        double dy = (py + target.getEyeHeight(target.getPose()))
                - (client.player.getY() + client.player.getEyeHeight(client.player.getPose()));
        double dz = pz - client.player.getZ();
        double distXZ = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, distXZ)));

        float currentYaw = client.player.getYaw();
        float currentPitch = client.player.getPitch();

        float yawDiff = angleDelta(currentYaw, targetYaw);
        float pitchDiff = targetPitch - currentPitch;

        if (Math.abs(yawDiff) < DEAD_ZONE && Math.abs(pitchDiff) < DEAD_ZONE) return;

        float stepYaw = clamp(yawDiff * TURN_SPEED, -MAX_TURN_PER_TICK, MAX_TURN_PER_TICK);
        float stepPitch = clamp(pitchDiff * TURN_SPEED, -MAX_TURN_PER_TICK, MAX_TURN_PER_TICK);

        client.player.setYaw(currentYaw + stepYaw);
        client.player.setPitch(clamp(currentPitch + stepPitch, -90f, 90f));
    }

    private static float angleDelta(float current, float target) {
        float delta = target - current;
        while (delta > 180) delta -= 360;
        while (delta < -180) delta += 360;
        return delta;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static boolean isUsingFirework(PlayerEntity target) {
        if (!target.isGliding()) return false;
        boolean holdingFirework = target.getMainHandStack().isOf(Items.FIREWORK_ROCKET)
                || target.getOffHandStack().isOf(Items.FIREWORK_ROCKET);
        double speed = target.getVelocity().length();
        return holdingFirework && speed > 1.0;
    }

    private static void useFirework(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;

        if (client.player.getOffHandStack().isOf(Items.FIREWORK_ROCKET)) {
            client.interactionManager.interactItem(client.player, Hand.OFF_HAND);
            return;
        }

        int slot = findFireworkSlot(client);
        if (slot == -1) return;

        if (previousSlot == -1) {
            previousSlot = client.player.getInventory().getSelectedSlot();
        }

        client.player.getInventory().setSelectedSlot(slot);
        client.interactionManager.interactItem(client.player, Hand.MAIN_HAND);

        waitingToSwitchBack = true;
        fireworkSwitchTime = System.currentTimeMillis();
    }

    private static void switchBack(MinecraftClient client) {
        if (client.player == null || previousSlot == -1) return;
        client.player.getInventory().setSelectedSlot(previousSlot);
        previousSlot = -1;
        waitingToSwitchBack = false;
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
