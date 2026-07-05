package pryaniki.modules.impl.combat.aura.rotations.impl;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.Initialization;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.impl.combat.aura.rotations.constructor.RotateConstructor;
import pryaniki.modules.impl.combat.aura.striking.StrikeManager;
import pryaniki.modules.impl.combat.aura.striking.StrikerConstructor;
import pryaniki.modules.impl.combat.aura.utils.RaycastAngle;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.util.math.MathUtils;

public class MatrixAngle extends RotateConstructor {
    public MatrixAngle() {
        super("Matrix");
    }

    @Override
    public Turns limitAngleChange(Turns currentAngle, Turns targetAngle, Vec3d vec3d, Entity entity) {
        Aura aura = Aura.getInstance();
        if (aura == null) {
            return currentAngle;
        }
        StrikeManager attackHandler = Initialization.getInstance().getManager().getAttackPerpetrator().getAttackHandler();
        if (attackHandler == null) {
            return currentAngle;
        }
        StrikerConstructor.AttackPerpetratorConfigurable config = aura.getConfig();
        Turns angleDelta = MathAngle.calculateDelta(currentAngle, targetAngle);
        float yawDelta = angleDelta.getYaw();
        float pitchDelta = angleDelta.getPitch();
        float rotationDifference = (float) Math.hypot(Math.abs(yawDelta), Math.abs(pitchDelta));
        if (rotationDifference < 0.0001F) {
            rotationDifference = 0.0001F;
        }
        boolean shouldAttack = entity != null && attackHandler.canAttack(config, 2);
        boolean shouldAttack2 = entity != null && attackHandler.canAttack(config, 0);
        boolean shouldAttack3 = entity != null && attackHandler.canAttack(config, 5);
        boolean rayTrace = entity != null && RaycastAngle.rayTrace(aura.getAttackRange().getValue(), config.getBox());
        float straightLineYaw = Math.abs(yawDelta / rotationDifference) * (shouldAttack2 ? 100 : MathUtils.getRandom(25, 50));
        float straightLinePitch = Math.abs(pitchDelta / rotationDifference) * (shouldAttack2 ? 100 : MathUtils.getRandom(5, 25));
        if (!attackHandler.getAttackTimer().finished(MathUtils.getRandom(0, 300))) {
            straightLinePitch = -4;
            straightLineYaw = -4;
        }
        float jitterY = shouldAttack3 ? (!rayTrace && shouldAttack ? 0 : MathUtils.getRandom(-3, 3)) : 0;
        float jitterX = shouldAttack3 ? (!rayTrace && shouldAttack ? 0 : MathUtils.getRandom(-3, 3)) : 0;
        return new Turns(
                currentAngle.getYaw() + Math.min(Math.max(yawDelta, -straightLineYaw), straightLineYaw) + jitterX,
                currentAngle.getPitch() + Math.min(Math.max(pitchDelta, -straightLinePitch), straightLinePitch) + jitterY
        );
    }

    @Override
    public Vec3d randomValue() {
        return Vec3d.ZERO;
    }
}
