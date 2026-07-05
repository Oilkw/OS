

package pryaniki.modules.impl.movement;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.move.MoveUtil;
import pryaniki.util.timer.StopWatch;

public class Jesus
extends ModuleStructure {
    private final SelectSetting mode = new SelectSetting("Режим", "Выберите режим передвижения по воде").value("Matrix", "MetaHVH", "FunTime New").selected("Matrix");
    private final SliderSettings funtimeSpeed = new SliderSettings("Скорость FT", "Скорость передвижения по воде").range(0.01f, 0.2f).setValue(0.08f).visible(() -> this.mode.isSelected("FunTime New"));
    private final StopWatch timer = new StopWatch();
    private boolean isMoving;
    private int tickCounter = 0;
    private final float melonBallSpeed = 0.44f;

    public Jesus() {
        super("Jesus", ModuleCategory.MOVEMENT);
        this.settings(this.mode, this.funtimeSpeed);
    }

    @Override
    public void deactivate() {
        this.tickCounter = 0;
    }

    @EventHandler
    public void tick(TickEvent event) {
        if (Jesus.mc.player == null || Jesus.mc.world == null) {
            return;
        }
        if (this.mode.isSelected("Matrix")) {
            this.handleMatrixMode();
        } else if (this.mode.isSelected("MetaHVH")) {
            this.handleMetaHVHMode();
        } else if (this.mode.isSelected("FunTime New")) {
            this.handleFunTimeNewMode();
        }
    }

    private void handleMatrixMode() {
        if (Jesus.mc.player.isTouchingWater() || Jesus.mc.player.isInLava()) {
            StatusEffectInstance speedEffect = Jesus.mc.player.getStatusEffect(StatusEffects.SPEED);
            StatusEffectInstance slowEffect = Jesus.mc.player.getStatusEffect(StatusEffects.SLOWNESS);
            ItemStack offHandItem = Jesus.mc.player.getOffHandStack();
            String itemName = offHandItem.getName().getString();
            float appliedSpeed = 0.0f;
            if (itemName.contains("Ломтик Дыни") && speedEffect != null && speedEffect.getAmplifier() == 2) {
                appliedSpeed = 0.49254498f;
            } else if (speedEffect != null) {
                if (speedEffect.getAmplifier() == 2) {
                    appliedSpeed = 0.506f;
                } else if (speedEffect.getAmplifier() == 1) {
                    appliedSpeed = 0.44f;
                }
            } else {
                appliedSpeed = 0.2992f;
            }
            if (slowEffect != null) {
                appliedSpeed *= 0.85f;
            }
            MoveUtil.setVelocity(appliedSpeed);
            boolean bl = this.isMoving = Jesus.mc.options.forwardKey.isPressed() || Jesus.mc.options.backKey.isPressed() || Jesus.mc.options.leftKey.isPressed() || Jesus.mc.options.rightKey.isPressed();
            if (!this.isMoving) {
                Jesus.mc.player.setVelocity(0.0, Jesus.mc.player.getVelocity().y, 0.0);
            }
            double yMotion = Jesus.mc.options.jumpKey.isPressed() ? 0.019 : 0.003;
            Jesus.mc.player.setVelocity(Jesus.mc.player.getVelocity().x, yMotion, Jesus.mc.player.getVelocity().z);
        }
    }

    private void handleMetaHVHMode() {
        if (Jesus.mc.player.isTouchingWater() || Jesus.mc.player.isInLava()) {
            StatusEffectInstance speedEffect = Jesus.mc.player.getStatusEffect(StatusEffects.SPEED);
            StatusEffectInstance slowEffect = Jesus.mc.player.getStatusEffect(StatusEffects.SLOWNESS);
            float appliedSpeed = 0.47f;
            if (speedEffect != null) {
                if (speedEffect.getAmplifier() == 2) {
                    appliedSpeed = 0.564f;
                } else if (speedEffect.getAmplifier() == 1) {
                    appliedSpeed = 0.49349996f;
                }
            } else {
                appliedSpeed = 0.329f;
            }
            if (slowEffect != null) {
                appliedSpeed *= 0.8f;
            }
            MoveUtil.setVelocity(appliedSpeed);
            boolean bl = this.isMoving = Jesus.mc.options.forwardKey.isPressed() || Jesus.mc.options.backKey.isPressed() || Jesus.mc.options.leftKey.isPressed() || Jesus.mc.options.rightKey.isPressed();
            if (!this.isMoving) {
                Jesus.mc.player.setVelocity(0.0, Jesus.mc.player.getVelocity().y, 0.0);
            }
            double yMotion = Jesus.mc.options.jumpKey.isPressed() ? 0.025 : 0.005;
            Jesus.mc.player.setVelocity(Jesus.mc.player.getVelocity().x, yMotion, Jesus.mc.player.getVelocity().z);
        }
    }

    private void handleFunTimeNewMode() {
        if (Jesus.mc.player.isInFluid() || Jesus.mc.player.isTouchingWater()) {
            ++this.tickCounter;
            if (this.tickCounter > 2) {
                this.tickCounter = 0;
            }
            if (MoveUtil.hasPlayerMovement()) {
                double speed = this.funtimeSpeed.getValue();
                double yaw = Math.toRadians(Jesus.mc.player.getYaw());
                double motionX = -Math.sin(yaw) * speed;
                double motionZ = Math.cos(yaw) * speed;
                double motionY = this.tickCounter == 0 ? 0.05 : (this.tickCounter == 2 ? -0.05 : 0.0);
                Jesus.mc.player.setVelocity(motionX, motionY, motionZ);
            } else {
                Jesus.mc.player.setVelocity(0.0, 0.0, 0.0);
            }
        } else {
            this.tickCounter = 0;
        }
    }

    public SelectSetting getMode() {
        return this.mode;
    }

    public SliderSettings getFuntimeSpeed() {
        return this.funtimeSpeed;
    }

    public StopWatch getTimer() {
        return this.timer;
    }

    public boolean isMoving() {
        return this.isMoving;
    }

    public int getTickCounter() {
        return this.tickCounter;
    }

    public float getMelonBallSpeed() {
        return this.melonBallSpeed;
    }
}


