

package pryaniki.modules.impl.combat.aura.rotations.constructor;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import pryaniki.IMinecraft;
import pryaniki.modules.impl.combat.aura.warp.Turns;

public abstract class RotateConstructor
implements IMinecraft {
    private final String name;

    public Turns limitAngleChange(Turns currentAngle, Turns targetAngle) {
        return this.limitAngleChange(currentAngle, targetAngle, null, null);
    }

    public Turns limitAngleChange(Turns currentAngle, Turns targetAngle, Vec3d vec3d) {
        return this.limitAngleChange(currentAngle, targetAngle, vec3d, null);
    }

    public abstract Turns limitAngleChange(Turns var1, Turns var2, Vec3d var3, Entity var4);

    public abstract Vec3d randomValue();

    public String getName() {
        return this.name;
    }

    public RotateConstructor(String name) {
        this.name = name;
    }
}


