

package pryaniki.modules.impl.movement;

import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.timer.StopWatch;

public class Fly
extends ModuleStructure {
    private final SelectSetting mode = new SelectSetting("Режим", "Выберите режим полета").value("Normal", "Dragon Fly").selected("Normal");
    private final SliderSettings speedXZ = new SliderSettings("Скорость XZ", "Горизонтальная скорость").setValue(1.5f).range(1.0f, 10.0f).visible(() -> !this.mode.isSelected("FunTime Up"));
    private final SliderSettings speedY = new SliderSettings("Скорость Y", "Вертикальная скорость").setValue(1.5f).range(0.0f, 10.0f).visible(() -> !this.mode.isSelected("FunTime Up"));
    private StopWatch timer = new StopWatch();

    public static Fly getInstance() {
        return Instance.get(Fly.class);
    }

    public Fly() {
        super("Fly", ModuleCategory.MOVEMENT);
        this.settings(this.mode, this.speedXZ, this.speedY);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (!this.state || Fly.mc.player == null || Fly.mc.world == null) {
            return;
        }
        if (this.mode.isSelected("Normal")) {
            this.handleNormalMode();
        } else if (this.mode.isSelected("Dragon Fly")) {
            this.handleDragonFlyMode();
        }
    }

    private void handleNormalMode() {
        double motionY = this.getMotionY();
        this.setMotion(this.speedXZ.getValue());
        Vec3d v = Fly.mc.player.getVelocity();
        Fly.mc.player.setVelocity(v.x, motionY, v.z);
    }

    private void handleDragonFlyMode() {
        if (Fly.mc.player.getAbilities().flying) {
            this.setMotion(this.speedXZ.getValue());
            double motionY = 0.0;
            if (Fly.mc.options.jumpKey.isPressed()) {
                motionY = this.speedY.getValue();
            }
            if (Fly.mc.options.sneakKey.isPressed()) {
                motionY = -this.speedY.getValue();
            }
            Vec3d v = Fly.mc.player.getVelocity();
            Fly.mc.player.setVelocity(v.x, motionY, v.z);
        }
    }

    private double getMotionY() {
        if (Fly.mc.options.sneakKey.isPressed()) {
            return -this.speedY.getValue();
        }
        if (Fly.mc.options.jumpKey.isPressed()) {
            return this.speedY.getValue();
        }
        return 0.0;
    }

    private void setMotion(float speed) {
        float yaw = Fly.mc.player.getYaw();
        float f = Fly.mc.player.forwardSpeed;
        float s = Fly.mc.player.sidewaysSpeed;
        float speedScale = speed / 3.0f;
        double x = 0.0;
        double z = 0.0;
        if (f != 0.0f || s != 0.0f) {
            float yawRad = yaw * ((float)Math.PI / 180);
            x = -MathHelper.sin((double)yawRad) * speedScale * f + MathHelper.cos((double)yawRad) * speedScale * s;
            z = MathHelper.cos((double)yawRad) * speedScale * f + MathHelper.sin((double)yawRad) * speedScale * s;
        }
        Fly.mc.player.setVelocity(x, Fly.mc.player.getVelocity().y, z);
    }

    @Override
    public void deactivate() {
        super.deactivate();
        this.timer.reset();
    }

    public SelectSetting getMode() {
        return this.mode;
    }

    public SliderSettings getSpeedXZ() {
        return this.speedXZ;
    }

    public SliderSettings getSpeedY() {
        return this.speedY;
    }

    public StopWatch getTimer() {
        return this.timer;
    }
}


