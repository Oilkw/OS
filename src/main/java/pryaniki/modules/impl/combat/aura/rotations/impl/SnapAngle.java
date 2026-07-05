package pryaniki.modules.impl.combat.aura.rotations.impl;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import pryaniki.Initialization;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.impl.combat.aura.rotations.constructor.RotateConstructor;
import pryaniki.modules.impl.combat.aura.striking.StrikeManager;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;

public class SnapAngle extends RotateConstructor {
    public SnapAngle() {
        super("Snap");
    }

    @Override
    public Turns limitAngleChange(Turns currentAngle, Turns targetAngle, Vec3d vec3d, Entity entity) {
        Aura aura = Aura.getInstance();
        MinecraftClient client = MinecraftClient.getInstance();
        if (aura == null || client.player == null) {
            return currentAngle;
        }
        StrikeManager attackHandler = Initialization.getInstance().getManager().getAttackPerpetrator().getAttackHandler();
        if (entity != null && attackHandler != null && attackHandler.canAttack(aura.getConfig(), 1)) {
            return step(currentAngle, targetAngle, aura.getSpeedValue() * 1.5F);
        }
        Turns playerViewAngle = new Turns(client.player.getYaw(), client.player.getPitch());
        float speed = attackHandler != null && !attackHandler.getAttackTimer().finished(aura.getTimeOnTick()) ? 0.0F : aura.getSpeedValue() / 1.5F;
        return step(currentAngle, playerViewAngle, speed);
    }

    @Override
    public Vec3d randomValue() {
        return Vec3d.ZERO;
    }

    private Turns step(Turns currentAngle, Turns targetAngle, float speed) {
        Turns delta = MathAngle.calculateDelta(currentAngle, targetAngle);
        float yawDelta = delta.getYaw();
        float pitchDelta = delta.getPitch();
        float difference = (float) Math.hypot(Math.abs(yawDelta), Math.abs(pitchDelta));
        if (difference < 0.0001F) {
            difference = 0.0001F;
        }
        float straightLineYaw = Math.abs(yawDelta / difference) * speed;
        float straightLinePitch = Math.abs(pitchDelta / difference) * speed;
        return new Turns(
                currentAngle.getYaw() + Math.min(Math.max(yawDelta, -straightLineYaw), straightLineYaw),
                currentAngle.getPitch() + Math.min(Math.max(pitchDelta, -straightLinePitch), straightLinePitch)
        );
    }
}
