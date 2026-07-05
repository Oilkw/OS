

package pryaniki.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.math.TaskPriority;
import pryaniki.util.move.MoveUtil;

public class Strafe
extends ModuleStructure {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    public SelectSetting mode = new SelectSetting("Режим", "Выберите тип стрейфов").value("Matrix", "Grim").selected("Matrix");
    SliderSettings speed = new SliderSettings("Скорость", "Выберите скорость для стрейфа").setValue(0.42f).range(0.0f, 1.0f).visible(() -> this.mode.isSelected("Matrix"));
    private float lastYaw;
    private float lastPitch;
    private final Turns rot = new Turns(0.0f, 0.0f);

    public Strafe() {
        super("Strafe", "Strafe", ModuleCategory.MOVEMENT);
        this.settings(this.mode, this.speed);
    }

    public static Strafe getInstance() {
        return Instance.get(Strafe.class);
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (Strafe.mc.player == null || Strafe.mc.world == null) {
            return;
        }
        boolean moving = MoveUtil.hasPlayerMovement();
        float yaw = Strafe.mc.player.getYaw();
        if (this.mode.isSelected("Matrix")) {
            this.handleMatrixMode(moving, yaw);
        } else if (this.mode.isSelected("Grim")) {
            this.handleGrimMode(moving, yaw);
        }
        this.lastYaw = yaw;
        this.lastPitch = 0.0f;
    }

    private void handleMatrixMode(boolean moving, float yaw) {
        if (moving) {
            yaw = MoveUtil.moveYaw(Strafe.mc.player.getYaw());
            double motion = this.speed.getValue() * 1.5f;
            MoveUtil.setVelocity(motion);
        } else {
            MoveUtil.setVelocity(0.0);
        }
        Strafe.mc.player.setVelocity(Strafe.mc.player.getVelocity().x, Strafe.mc.player.getVelocity().y, Strafe.mc.player.getVelocity().z);
    }

    private void handleGrimMode(boolean moving, float yaw) {
        if (moving) {
            TurnsConfig.freeCorrection = true;
            yaw = MoveUtil.moveYaw(Strafe.mc.player.getYaw());
            this.rot.setYaw(yaw);
            this.rot.setPitch(Strafe.mc.player.getPitch());
            if (Aura.getInstance().getTarget() == null) {
                TurnsConnection.INSTANCE.rotateTo(this.rot, TurnsConfig.DEFAULT, TaskPriority.HIGH_IMPORTANCE_1, this);
            }
        }
    }

    @Override
    public void activate() {
        super.activate();
        this.lastYaw = Strafe.mc.player != null ? Strafe.mc.player.getYaw() : 0.0f;
        this.lastPitch = Strafe.mc.player != null ? Strafe.mc.player.getPitch() : 0.0f;
    }
}


