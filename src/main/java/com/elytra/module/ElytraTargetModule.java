package com.elytra.module;

import com.elytra.Category;
import com.elytra.Module;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

public class ElytraTargetModule extends Module {
    private static final double RANGE = 20.0;
    private static final float TURN_SPEED = 0.18f;
    private static final float MAX_TURN_PER_TICK = 4.0f;
    private static final float DEAD_ZONE = 2.0f;
    private static final double PREDICTION_TICKS = 4.0;

    private boolean lastTargetBoosting = false;
    private long targetBoostStartTime = 0;
    private boolean extraShotDone = false;

    private int previousSlot = -1;
    private long fireworkSwitchTime = 0;
    private boolean waitingToSwitchBack = false;

    public ElytraTargetModule() {
        super("Elytra Target", Category.MOVEMENT);
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.world == null) return;

        if (!mc.player.isGliding()) {
            if (waitingToSwitchBack) switchBack();
            return;
        }

        if (waitingToSwitchBack && System.currentTimeMillis() - fireworkSwitchTime > 1000) {
            switchBack();
        }

        PlayerEntity target = findClosestTarget();
        if (target == null) {
            lastTargetBoosting = false;
            extraShotDone = false;
            return;
        }

        rotateTo(target);

        boolean targetBoosting = isUsingFirework(target);
        long now = System.currentTimeMillis();

        if (targetBoosting && !lastTargetBoosting) {
            useFirework();
            targetBoostStartTime = now;
            extraShotDone = false;
        } else if (targetBoosting && lastTargetBoosting) {
            if (!extraShotDone && now - targetBoostStartTime > 250) {
                useFirework();
                extraShotDone = true;
            }
        }

        lastTargetBoosting = targetBoosting;
    }

    private PlayerEntity findClosestTarget() {
        PlayerEntity best = null;
        double bestDist = RANGE * RANGE;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || !p.isAlive()) continue;
            double d = mc.player.squaredDistanceTo(p);
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    private void rotateTo(PlayerEntity target) {
        double px = target.getX() + target.getVelocity().x * PREDICTION_TICKS;
        double py = target.getY() + target.getVelocity().y * PREDICTION_TICKS;
        double pz = target.getZ() + target.getVelocity().z * PREDICTION_TICKS;

        double dx = px - mc.player.getX();
        double dy = (py + target.getEyeHeight(target.getPose()))
                - (mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()));
        double dz = pz - mc.player.getZ();
        double distXZ = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, distXZ)));

        float currentYaw = mc.player.getYaw();
        float currentPitch = mc.player.getPitch();

        float yawDiff = angleDelta(currentYaw, targetYaw);
        float pitchDiff = targetPitch - currentPitch;

        if (Math.abs(yawDiff) < DEAD_ZONE && Math.abs(pitchDiff) < DEAD_ZONE) return;

        float stepYaw = clamp(yawDiff * TURN_SPEED, -MAX_TURN_PER_TICK, MAX_TURN_PER_TICK);
        float stepPitch = clamp(pitchDiff * TURN_SPEED, -MAX_TURN_PER_TICK, MAX_TURN_PER_TICK);

        mc.player.setYaw(currentYaw + stepYaw);
        mc.player.setPitch(clamp(currentPitch + stepPitch, -90f, 90f));
    }

    private float angleDelta(float current, float target) {
        float delta = target - current;
        while (delta > 180) delta -= 360;
        while (delta < -180) delta += 360;
        return delta;
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private boolean isUsingFirework(PlayerEntity target) {
        if (!target.isGliding()) return false;
        boolean holdingFirework = target.getMainHandStack().isOf(Items.FIREWORK_ROCKET)
                || target.getOffHandStack().isOf(Items.FIREWORK_ROCKET);
        double speed = target.getVelocity().length();
        return holdingFirework && speed > 1.0;
    }

    private void useFirework() {
        if (mc.player == null || mc.interactionManager == null) return;

        if (mc.player.getOffHandStack().isOf(Items.FIREWORK_ROCKET)) {
            mc.interactionManager.interactItem(mc.player, Hand.OFF_HAND);
            return;
        }

        int slot = findFireworkSlot();
        if (slot == -1) return;

        if (previousSlot == -1) {
            previousSlot = mc.player.getInventory().getSelectedSlot();
        }

        mc.player.getInventory().setSelectedSlot(slot);
        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);

        waitingToSwitchBack = true;
        fireworkSwitchTime = System.currentTimeMillis();
    }

    private void switchBack() {
        if (mc.player == null || previousSlot == -1) return;
        mc.player.getInventory().setSelectedSlot(previousSlot);
        previousSlot = -1;
        waitingToSwitchBack = false;
    }

    private int findFireworkSlot() {
        if (mc.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).isOf(Items.FIREWORK_ROCKET)) {
                return i;
            }
        }
        return -1;
    }
}
