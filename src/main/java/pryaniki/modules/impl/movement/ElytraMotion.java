

package pryaniki.modules.impl.movement;

import java.util.Random;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.impl.movement.Fly;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.Instance;
import pryaniki.util.timer.StopWatch;

public class ElytraMotion
extends ModuleStructure {
    private StopWatch timer = new StopWatch();
    private Vec3d targetPosition = null;
    private Random random = new Random();
    private double rotationAngle = 0.0;

    public static Fly getInstance() {
        return Instance.get(Fly.class);
    }

    public ElytraMotion() {
        super("ElytraMotion", "Elytra Motion", ModuleCategory.MOVEMENT);
        this.settings();
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (!this.state || ElytraMotion.mc.player == null || ElytraMotion.mc.world == null || !ElytraMotion.mc.player.isGliding()) {
            return;
        }
        Aura aura = Instance.get(Aura.class);
        if (aura.isState()) {
            this.handleAuraMotion(aura);
        }
    }

    private void handleAuraMotion(Aura aura) {
        if (aura.isState() && aura.getTarget() != null && ElytraMotion.mc.player.distanceTo((Entity)aura.getTarget()) < aura.getAttackRange().getValue() - 1.0f) {
            ElytraMotion.mc.player.setVelocity(0.0, 0.02, 0.0);
        }
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        Aura aura = Instance.get(Aura.class);
        if (aura.isState() && aura.getTarget() != null && ElytraMotion.mc.player.distanceTo((Entity)aura.getTarget()) < aura.getAttackRange().getValue() - 1.0f) {
            return;
        }
    }

    @Override
    public void deactivate() {
        super.deactivate();
    }

    public StopWatch getTimer() {
        return this.timer;
    }

    public Vec3d getTargetPosition() {
        return this.targetPosition;
    }

    public Random getRandom() {
        return this.random;
    }

    public double getRotationAngle() {
        return this.rotationAngle;
    }
}


