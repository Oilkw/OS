package pryaniki.modules.impl.combat.aura.rotations.impl;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.impl.combat.aura.rotations.constructor.RotateConstructor;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.util.math.MathUtils;

public final class LegitAngle extends RotateConstructor {
    public LegitAngle() {
        super("Legit");
    }

    @Override
    public Turns limitAngleChange(Turns currentAngle, Turns targetAngle, Vec3d vec3d, Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        Aura aura = Aura.getInstance();
        if (client.player == null || aura == null) {
            return currentAngle;
        }

        if (entity != null && aura.isLegitPitchCorrecting()) {
            targetAngle = MathAngle.calculateAngle(calculateLegitPitchPoint(entity));
        }

        Turns angleDelta = MathAngle.calculateDelta(currentAngle, targetAngle);
        float yawDelta = angleDelta.getYaw();
        float pitchDelta = angleDelta.getPitch();
        float rotationDifference = (float) Math.hypot(Math.abs(yawDelta), Math.abs(pitchDelta));
        if (rotationDifference < 0.0001F) {
            rotationDifference = 0.0001F;
        }

        float straightLineYaw;
        float straightLinePitch;
        if (entity != null) {
            float speed = aura.getLegitSpeed();
            float minYawSpeed = speed / 4.0F;
            float maxYawSpeed = speed / 2.0F;
            float minPitchSpeed = speed / 24.0F;
            float maxPitchSpeed = speed / 12.0F;
            float angleDiff = Math.abs(yawDelta) + Math.abs(pitchDelta);
            float factor = MathHelper.clamp(1.0F - angleDiff / rotationDifference + 5.0F, 0.0F, 1.0F);
            straightLineYaw = MathHelper.lerp(factor, minYawSpeed, maxYawSpeed);
            straightLinePitch = MathHelper.lerp(factor, minPitchSpeed, maxPitchSpeed);
        } else {
            straightLineYaw = 15.0F;
            straightLinePitch = 5.0F;
        }

        float yaw = currentAngle.getYaw() + MathHelper.clamp(yawDelta, -straightLineYaw, straightLineYaw);
        if (aura.isLegitPitchCorrecting()) {
            float pitch = currentAngle.getPitch() + MathHelper.clamp(pitchDelta, -straightLinePitch, straightLinePitch);
            return new Turns(yaw, pitch);
        }

        return new Turns(yaw, client.player.getPitch() + MathUtils.getRandom(-1.0F, 1.0F));
    }

    @Override
    public Vec3d randomValue() {
        return Vec3d.ZERO;
    }

    private Vec3d calculateLegitPitchPoint(Entity entity) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return new Vec3d(entity.getX(), entity.getY(), entity.getZ());
        }

        Vec3d playerPos = new Vec3d(client.player.getX(), client.player.getY(), client.player.getZ());
        Vec3d entityPos = new Vec3d(entity.getX(), entity.getY(), entity.getZ());
        double distance = playerPos.distanceTo(entityPos);
        double normalizedDistance = MathHelper.clamp(distance / 2.0D, 0.0D, 1.0D);
        double targetHeight = 0.2D + (0.8D - 0.2D) * normalizedDistance;
        return new Vec3d(
                entity.getX(),
                entity.getY() + entity.getHeight() * targetHeight,
                entity.getZ()
        );
    }
}
