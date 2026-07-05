

package pryaniki.modules.impl.combat.aura.warp;

import java.util.Objects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.IMinecraft;
import pryaniki.Initialization;
import pryaniki.events.api.EventHandler;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.PlayerVelocityStrafeEvent;
import pryaniki.events.impl.RotationUpdateEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConstructor;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.util.math.TaskPriority;
import pryaniki.util.math.TaskProcessor;

public class TurnsConnection
implements IMinecraft {
    public static TurnsConnection INSTANCE = new TurnsConnection();
    private TurnsConstructor lastRotationPlan;
    private final TaskProcessor<TurnsConstructor> rotationPlanTaskProcessor = new TaskProcessor();
    public Turns currentAngle;
    private Turns previousAngle;
    private Turns serverAngle = Turns.DEFAULT;
    private Turns fakeAngle;

    public TurnsConnection() {
        Initialization.getInstance().getManager().getEventManager();
        EventManager.register(this);
    }

    public void setRotation(Turns value) {
        this.previousAngle = value == null ? (this.currentAngle != null ? this.currentAngle : MathAngle.cameraAngle()) : this.currentAngle;
        this.currentAngle = value;
    }

    public Turns getRotation() {
        return this.currentAngle != null ? this.currentAngle : MathAngle.cameraAngle();
    }

    public Turns getFakeRotation() {
        if (this.fakeAngle != null) {
            return this.fakeAngle;
        }
        return this.currentAngle != null ? this.currentAngle : (this.previousAngle != null ? this.previousAngle : MathAngle.cameraAngle());
    }

    public void setFakeRotation(Turns angle) {
        this.fakeAngle = angle;
    }

    public Turns getPreviousRotation() {
        return this.currentAngle != null && this.previousAngle != null ? this.previousAngle : new Turns(TurnsConnection.mc.player.lastYaw, TurnsConnection.mc.player.lastPitch);
    }

    public Turns getMoveRotation() {
        TurnsConstructor rotationPlan = this.getCurrentRotationPlan();
        return this.currentAngle != null && rotationPlan != null && rotationPlan.isMoveCorrection() ? this.currentAngle : MathAngle.cameraAngle();
    }

    public TurnsConstructor getCurrentRotationPlan() {
        return this.rotationPlanTaskProcessor.fetchActiveTaskValue() != null ? this.rotationPlanTaskProcessor.fetchActiveTaskValue() : this.lastRotationPlan;
    }

    public void rotateTo(Turns.VecRotation vecRotation, LivingEntity entity, int reset, TurnsConfig configurable, TaskPriority taskPriority, ModuleStructure provider) {
        this.rotateTo(configurable.createRotationPlan(vecRotation.getAngle(), vecRotation.getVec(), (Entity)entity, reset), taskPriority, provider);
    }

    public void rotateTo(Turns angle, int reset, TurnsConfig configurable, TaskPriority taskPriority, ModuleStructure provider) {
        this.rotateTo(configurable.createRotationPlan(angle, angle.toVector(), null, reset), taskPriority, provider);
    }

    public void rotateTo(Turns angle, TurnsConfig configurable, TaskPriority taskPriority, ModuleStructure provider) {
        this.rotateTo(configurable.createRotationPlan(angle, angle.toVector(), null, 1), taskPriority, provider);
    }

    public void rotateTo(TurnsConstructor plan, TaskPriority taskPriority, ModuleStructure provider) {
        this.rotationPlanTaskProcessor.addTask(new TaskProcessor.Task<TurnsConstructor>(1, taskPriority.getPriority(), provider, plan));
    }

    public void update() {
        TurnsConstructor activePlan = this.getCurrentRotationPlan();
        if (activePlan == null) {
            return;
        }
        Turns clientAngle = MathAngle.cameraAngle();
        if (this.lastRotationPlan != null) {
            double differenceFromCurrentToPlayer = TurnsConnection.computeRotationDifference(this.serverAngle, clientAngle);
            if (activePlan.getTicksUntilReset() <= this.rotationPlanTaskProcessor.tickCounter && differenceFromCurrentToPlayer < (double)activePlan.getResetThreshold()) {
                this.setRotation(null);
                this.lastRotationPlan = null;
                this.rotationPlanTaskProcessor.tickCounter = 0;
                return;
            }
        }
        Turns newAngle = activePlan.nextRotation(this.currentAngle != null ? this.currentAngle : clientAngle, this.rotationPlanTaskProcessor.fetchActiveTaskValue() == null).adjustSensitivity();
        this.setRotation(newAngle);
        this.lastRotationPlan = activePlan;
        this.rotationPlanTaskProcessor.tick(1);
    }

    public static double computeRotationDifference(Turns a, Turns b) {
        return Math.hypot(Math.abs(TurnsConnection.computeAngleDifference(a.getYaw(), b.getYaw())), Math.abs(a.getPitch() - b.getPitch()));
    }

    public static float computeAngleDifference(float a, float b) {
        return MathHelper.wrapDegrees((float)(a - b));
    }

    private Vec3d fixVelocity(Vec3d currVelocity, Vec3d movementInput, float speed) {
        if (this.currentAngle != null) {
            float yaw = this.currentAngle.getYaw();
            double d = movementInput.lengthSquared();
            if (d < 1.0E-7) {
                return Vec3d.ZERO;
            }
            Vec3d vec3d = (d > 1.0 ? movementInput.normalize() : movementInput).multiply((double)speed);
            float f = MathHelper.sin((double)(yaw * ((float)Math.PI / 180)));
            float g = MathHelper.cos((double)(yaw * ((float)Math.PI / 180)));
            return new Vec3d(vec3d.getX() * (double)g - vec3d.getZ() * (double)f, vec3d.getY(), vec3d.getZ() * (double)g + vec3d.getX() * (double)f);
        }
        return currVelocity;
    }

    private void resetRotationState(Turns newServerAngle) {
        this.rotationPlanTaskProcessor.activeTasks.clear();
        this.rotationPlanTaskProcessor.tickCounter = 0;
        this.currentAngle = null;
        this.previousAngle = null;
        this.lastRotationPlan = null;
        this.fakeAngle = null;
        this.serverAngle = newServerAngle != null ? newServerAngle : (TurnsConnection.mc.player != null ? MathAngle.cameraAngle() : Turns.DEFAULT);
    }

    public void clear() {
        this.resetRotationState(null);
    }

    @EventHandler
    public void onPlayerVelocityStrafe(PlayerVelocityStrafeEvent e) {
        TurnsConstructor currentRotationPlan = this.getCurrentRotationPlan();
        if (currentRotationPlan != null && currentRotationPlan.isMoveCorrection()) {
            e.setVelocity(this.fixVelocity(e.getVelocity(), e.getMovementInput(), e.getSpeed()));
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        EventManager.callEvent(new RotationUpdateEvent((byte)0));
        this.update();
        EventManager.callEvent(new RotationUpdateEvent((byte)2));
    }

    @EventHandler
    public void onPacket(PacketEvent event) {
        if (event.isCancelled()) {
            return;
        }
        Packet<?> packet = event.getPacket();
        Objects.requireNonNull(packet);
        if (packet instanceof PlayerMoveC2SPacket player && player.changesLook()) {
            this.serverAngle = new Turns(player.getYaw(1.0f), player.getPitch(1.0f));
        } else if (packet instanceof PlayerPositionLookS2CPacket player) {
            this.resetRotationState(new Turns(player.change().yaw(), player.change().pitch()));
        }
    }

    public TurnsConstructor getLastRotationPlan() {
        return this.lastRotationPlan;
    }

    public TaskProcessor<TurnsConstructor> getRotationPlanTaskProcessor() {
        return this.rotationPlanTaskProcessor;
    }

    public Turns getCurrentAngle() {
        return this.currentAngle;
    }

    public Turns getPreviousAngle() {
        return this.previousAngle;
    }

    public Turns getServerAngle() {
        return this.serverAngle;
    }

    public Turns getFakeAngle() {
        return this.fakeAngle;
    }
}


