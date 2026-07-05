package pryaniki.modules.impl.combat.aura.rotations.constructor;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;

public class BackAngle extends RotateConstructor {
    private final float speed;

    public BackAngle(float speed) {
        super("UseBack");
        this.speed = MathHelper.clamp(speed, 0.05F, 1.0F);
    }

    @Override
    public Turns limitAngleChange(Turns currentAngle, Turns targetAngle, Vec3d vec3d, Entity entity) {
        Turns delta = MathAngle.calculateDelta(currentAngle, targetAngle);
        float yawStep = delta.getYaw() * speed;
        float pitchStep = delta.getPitch() * speed;
        if (Math.abs(yawStep) < 0.01F) {
            yawStep = delta.getYaw();
        }
        if (Math.abs(pitchStep) < 0.01F) {
            pitchStep = delta.getPitch();
        }
        return new Turns(currentAngle.getYaw() + yawStep, currentAngle.getPitch() + pitchStep);
    }

    @Override
    public Vec3d randomValue() {
        return Vec3d.ZERO;
    }
}
