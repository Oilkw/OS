

package pryaniki.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.impl.combat.AutoTotem;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;

public class TargetStrafe
extends ModuleStructure {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    public SelectSetting mode = new SelectSetting("Режим", "Тип стрейфа").value("Matrix", "Grim").selected("Matrix");
    SelectSetting type = new SelectSetting("Точка ходьбы", "Выбирете точку куда будет идти стрейф").value("Cube", "Center", "Circle").selected("Cube").visible(() -> this.mode.isSelected("Grim"));
    SelectSetting typeMatrix = new SelectSetting("Точка для обхода", "Выберите точку обхода в режиме Matrix").value("Cube", "Circle").selected("Circle").visible(() -> this.mode.isSelected("Matrix"));
    SliderSettings grimRadius = new SliderSettings("Радиус обхода", "Радиус обхода вокруг цели").setValue(0.87f).range(0.1f, 1.5f).visible(() -> this.mode.isSelected("Grim") && (this.type.isSelected("Cube") || this.type.isSelected("Circle")));
    MultiSelectSetting setting = new MultiSelectSetting("Настройки", "Позволяет настроить работу стрейфов").value("Auto Jump", "Only Key Pressed", "In front of the target", "Direction Mode").selected("Auto Jump");
    SelectSetting directionMode = new SelectSetting("Направление", "Выберите направление обхода").value("Clockwise", "Counterclockwise", "Random").selected("Clockwise").visible(() -> this.setting.isSelected("Direction Mode"));
    SliderSettings radius = new SliderSettings("Радиус", "Радиус обхода вокруг цели").setValue(2.5f).range(0.1f, 7.0f).visible(() -> this.mode.isSelected("Matrix"));
    SliderSettings speed = new SliderSettings("Скорость", "Скорость стрейфа").setValue(0.3f).range(0.1f, 1.0f).visible(() -> this.mode.isSelected("Matrix"));
    private int grimPointIndex = 0;

    public TargetStrafe() {
        super("TargetStrafe", "Target Strafe", ModuleCategory.MOVEMENT);
        this.settings(this.mode, this.type, this.typeMatrix, this.grimRadius, this.radius, this.speed, this.setting, this.directionMode);
    }

    public static TargetStrafe getInstance() {
        return Instance.get(TargetStrafe.class);
    }

    private boolean isAutoTotemBlocking() {
        AutoTotem autoTotem = Instance.get(AutoTotem.class);
        if (autoTotem == null) {
            return false;
        }
        if (!autoTotem.isState()) {
            return false;
        }
        return autoTotem.getExecutor().isBlocking() || autoTotem.getExecutor().isRunning();
    }

    @EventHandler
    public void onInput(InputEvent event) {
        if (TargetStrafe.mc.player == null || TargetStrafe.mc.world == null) {
            return;
        }
        if (this.isAutoTotemBlocking()) {
            return;
        }
        LivingEntity target = Aura.getInstance().getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        if (!this.mode.isSelected("Grim")) {
            return;
        }
        if (!(!this.setting.isSelected("Only Key Pressed") || TargetStrafe.mc.options.forwardKey.isPressed() || TargetStrafe.mc.options.backKey.isPressed() || TargetStrafe.mc.options.leftKey.isPressed() || TargetStrafe.mc.options.rightKey.isPressed())) {
            return;
        }
        Vec3d nextPoint = this.calculateGrimNextPoint(target);
        this.applyGrimMovement(event, nextPoint);
    }

    private Vec3d calculateGrimNextPoint(LivingEntity target) {
        Vec3d playerPos = TargetStrafe.mc.player.getEntityPos();
        Vec3d targetPos = target.getEntityPos();
        double r = this.grimRadius.getValue();
        int directionMultiplier = this.getDirectionMultiplier();
        if (this.setting.isSelected("In front of the target")) {
            return this.calculateFrontPoint(target, targetPos, r, directionMultiplier);
        }
        return this.calculateNormalPoint(playerPos, targetPos, r, directionMultiplier);
    }

    private Vec3d calculateFrontPoint(LivingEntity target, Vec3d targetPos, double r, int directionMultiplier) {
        float targetYaw = target.getYaw();
        if (this.type.isSelected("Center")) {
            return targetPos.add(-Math.sin(Math.toRadians(targetYaw)) * r * (double)directionMultiplier, 0.0, Math.cos(Math.toRadians(targetYaw)) * r * (double)directionMultiplier);
        }
        double offset = Math.cos((double)System.currentTimeMillis() / 500.0) * r * (double)directionMultiplier;
        return targetPos.add(-Math.sin(Math.toRadians(targetYaw)) * r + Math.cos(Math.toRadians(targetYaw)) * offset, 0.0, Math.cos(Math.toRadians(targetYaw)) * r + Math.sin(Math.toRadians(targetYaw)) * offset);
    }

    private Vec3d calculateNormalPoint(Vec3d playerPos, Vec3d targetPos, double r, int directionMultiplier) {
        if (this.type.isSelected("Cube")) {
            Vec3d[] vec3dArray = new Vec3d[]{new Vec3d(targetPos.x - r, playerPos.y, targetPos.z - r), new Vec3d(targetPos.x - r, playerPos.y, targetPos.z + r), new Vec3d(targetPos.x + r, playerPos.y, targetPos.z + r), new Vec3d(targetPos.x + r, playerPos.y, targetPos.z - r)};
            Vec3d[] points = vec3dArray;
            if (playerPos.distanceTo(points[this.grimPointIndex]) < 0.5) {
                this.grimPointIndex = (this.grimPointIndex + directionMultiplier + points.length) % points.length;
            }
            return points[this.grimPointIndex];
        }
        if (this.type.isSelected("Circle")) {
            double baseAngle = (double)(System.currentTimeMillis() % 3600L) / 3600.0 * 4.0 * Math.PI;
            double angle = directionMultiplier > 0 ? baseAngle : Math.PI * 2 - baseAngle;
            return new Vec3d(targetPos.x + Math.cos(angle) * r, playerPos.y, targetPos.z + Math.sin(angle) * r);
        }
        return new Vec3d(targetPos.x, playerPos.y, targetPos.z);
    }

    private void applyGrimMovement(InputEvent event, Vec3d nextPoint) {
        Vec3d playerPos = TargetStrafe.mc.player.getEntityPos();
        Vec3d direction = nextPoint.subtract(playerPos).normalize();
        float yaw = TurnsConnection.INSTANCE.getRotation().getYaw();
        float movementAngle = (float)Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90.0f;
        float angleDiff = MathHelper.wrapDegrees((float)(movementAngle - yaw));
        boolean forward = false;
        boolean back = false;
        boolean left = false;
        boolean right = false;
        if ((double)angleDiff >= -22.5 && (double)angleDiff < 22.5) {
            forward = true;
        } else if ((double)angleDiff >= 22.5 && (double)angleDiff < 67.5) {
            forward = true;
            right = true;
        } else if ((double)angleDiff >= 67.5 && (double)angleDiff < 112.5) {
            right = true;
        } else if ((double)angleDiff >= 112.5 && (double)angleDiff < 157.5) {
            back = true;
            right = true;
        } else if ((double)angleDiff >= -67.5 && (double)angleDiff < -22.5) {
            forward = true;
            left = true;
        } else if ((double)angleDiff >= -112.5 && (double)angleDiff < -67.5) {
            left = true;
        } else if ((double)angleDiff >= -157.5 && (double)angleDiff < -112.5) {
            back = true;
            left = true;
        } else {
            back = true;
        }
        event.setDirectionalLow(forward, back, left, right);
        if (this.setting.isSelected("Auto Jump") && TargetStrafe.mc.player.isOnGround()) {
            event.setJumping(true);
        }
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (TargetStrafe.mc.player == null || TargetStrafe.mc.world == null) {
            return;
        }
        if (this.isAutoTotemBlocking()) {
            return;
        }
        LivingEntity target = Aura.getInstance().getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        if (!this.mode.isSelected("Matrix")) {
            return;
        }
        if (!(!this.setting.isSelected("Only Key Pressed") || TargetStrafe.mc.options.forwardKey.isPressed() || TargetStrafe.mc.options.backKey.isPressed() || TargetStrafe.mc.options.leftKey.isPressed() || TargetStrafe.mc.options.rightKey.isPressed())) {
            return;
        }
        if (this.setting.isSelected("Auto Jump") && TargetStrafe.mc.player.isOnGround()) {
            TargetStrafe.mc.player.jump();
        }
        this.processMatrixStrafe(target);
    }

    private void processMatrixStrafe(LivingEntity target) {
        Vec3d playerPos = TargetStrafe.mc.player.getEntityPos();
        Vec3d targetPos = target.getEntityPos();
        double r = this.radius.getValue();
        int directionMultiplier = this.getDirectionMultiplier();
        if (this.setting.isSelected("In front of the target")) {
            this.processMatrixFrontStrafe(target, playerPos, targetPos, r, directionMultiplier);
            return;
        }
        if (this.typeMatrix.isSelected("Cube")) {
            this.processMatrixCubeStrafe(playerPos, targetPos, r, directionMultiplier);
        } else if (this.typeMatrix.isSelected("Circle")) {
            this.processMatrixCircleStrafe(playerPos, targetPos, r, directionMultiplier);
        }
    }

    private int getDirectionMultiplier() {
        int directionMultiplier = 1;
        if (this.setting.isSelected("Direction Mode")) {
            if (this.directionMode.isSelected("Counterclockwise")) {
                directionMultiplier = -1;
            } else if (this.directionMode.isSelected("Random")) {
                long time = System.currentTimeMillis() / 3000L;
                directionMultiplier = time % 2L == 0L ? 1 : -1;
            }
        }
        return directionMultiplier;
    }

    private void processMatrixFrontStrafe(LivingEntity target, Vec3d playerPos, Vec3d targetPos, double r, int directionMultiplier) {
        float targetYaw = target.getYaw();
        double x = targetPos.x - Math.sin(Math.toRadians(targetYaw)) * r * (double)directionMultiplier;
        double z = targetPos.z + Math.cos(Math.toRadians(targetYaw)) * r * (double)directionMultiplier;
        float yaw = (float)Math.toDegrees(Math.atan2(z - playerPos.z, x - playerPos.x)) - 90.0f;
        double motionSpeed = this.speed.getValue();
        TargetStrafe.mc.player.setVelocity(-Math.sin(Math.toRadians(yaw)) * motionSpeed, TargetStrafe.mc.player.getVelocity().y, Math.cos(Math.toRadians(yaw)) * motionSpeed);
    }

    private void processMatrixCubeStrafe(Vec3d playerPos, Vec3d targetPos, double r, int directionMultiplier) {
        Vec3d[] vec3dArray = new Vec3d[]{new Vec3d(targetPos.x - r, playerPos.y, targetPos.z - r), new Vec3d(targetPos.x - r, playerPos.y, targetPos.z + r), new Vec3d(targetPos.x + r, playerPos.y, targetPos.z + r), new Vec3d(targetPos.x + r, playerPos.y, targetPos.z - r)};
        Vec3d[] points = vec3dArray;
        if (playerPos.distanceTo(points[this.grimPointIndex]) < 0.5) {
            this.grimPointIndex = (this.grimPointIndex + directionMultiplier + points.length) % points.length;
        }
        Vec3d nextPoint = points[this.grimPointIndex];
        Vec3d dirVec = nextPoint.subtract(playerPos).normalize();
        float yaw = (float)Math.toDegrees(Math.atan2(dirVec.z, dirVec.x)) - 90.0f;
        double motionSpeed = this.speed.getValue();
        TargetStrafe.mc.player.setVelocity(-Math.sin(Math.toRadians(yaw)) * motionSpeed, TargetStrafe.mc.player.getVelocity().y, Math.cos(Math.toRadians(yaw)) * motionSpeed);
    }

    private void processMatrixCircleStrafe(Vec3d playerPos, Vec3d targetPos, double r, int directionMultiplier) {
        double angle = Math.atan2(playerPos.z - targetPos.z, playerPos.x - targetPos.x);
        double x = targetPos.x + r * Math.cos(angle += (double)((float)directionMultiplier * this.speed.getValue()) / Math.max(playerPos.distanceTo(targetPos), r));
        double z = targetPos.z + r * Math.sin(angle);
        float yaw = (float)Math.toDegrees(Math.atan2(z - playerPos.z, x - playerPos.x)) - 90.0f;
        double motionSpeed = this.speed.getValue();
        TargetStrafe.mc.player.setVelocity(-Math.sin(Math.toRadians(yaw)) * motionSpeed, TargetStrafe.mc.player.getVelocity().y, Math.cos(Math.toRadians(yaw)) * motionSpeed);
    }

    @Override
    public void activate() {
        super.activate();
        this.grimPointIndex = 0;
    }
}


