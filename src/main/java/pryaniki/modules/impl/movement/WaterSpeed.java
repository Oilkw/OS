

package pryaniki.modules.impl.movement;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.SwimmingEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;

public class WaterSpeed
extends ModuleStructure {
    private final SelectSetting modeSetting = new SelectSetting("Режим", "Выберите режим обхода").value("FunTime").selected("FunTime");
    private final BooleanSetting iceBoost = new BooleanSetting("Ускорение под льдом", "Ускоряет когда упираешься головой в лёд").setValue(true);
    private final SliderSettings iceBoostSpeed = new SliderSettings("Скорость под льдом", "Множитель скорости под льдом").range(1.0f, 3.0f).setValue(1.5f).visible(() -> this.iceBoost.isValue());

    public WaterSpeed() {
        super("WaterSpeed", "Water Speed", ModuleCategory.MOVEMENT);
        this.settings(this.modeSetting, this.iceBoost, this.iceBoostSpeed);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (WaterSpeed.mc.player == null || WaterSpeed.mc.world == null) {
            return;
        }
        if (this.modeSetting.isSelected("FunTime") && WaterSpeed.mc.player.isSwimming() && WaterSpeed.mc.player.isOnGround()) {
            WaterSpeed.mc.player.jump();
            WaterSpeed.mc.player.setVelocity(WaterSpeed.mc.player.getVelocity().x, 0.1, WaterSpeed.mc.player.getVelocity().z);
        }
        if (this.iceBoost.isValue() && WaterSpeed.mc.player.isSwimming() && this.isHeadUnderIce()) {
            this.applyIceBoost();
        }
    }

    private void applyIceBoost() {
        float speedMultiplier = this.iceBoostSpeed.getValue();
        double yaw = Math.toRadians(WaterSpeed.mc.player.getYaw());
        double pitch = Math.toRadians(WaterSpeed.mc.player.getPitch());
        double baseSpeed = 0.04 * (double)speedMultiplier;
        double horizontalSpeed = Math.cos(pitch) * baseSpeed;
        double motionX = -Math.sin(yaw) * horizontalSpeed;
        double motionZ = Math.cos(yaw) * horizontalSpeed;
        WaterSpeed.mc.player.setVelocity(WaterSpeed.mc.player.getVelocity().x + motionX, WaterSpeed.mc.player.getVelocity().y, WaterSpeed.mc.player.getVelocity().z + motionZ);
    }

    @EventHandler
    public void onSwimming(SwimmingEvent e) {
        if (WaterSpeed.mc.player == null || WaterSpeed.mc.world == null) {
            return;
        }
        if (this.modeSetting.isSelected("FunTime")) {
            this.processSwimmingBoost(e);
        }
    }

    private void processSwimmingBoost(SwimmingEvent e) {
        if (WaterSpeed.mc.options.jumpKey.isPressed()) {
            float pitch = TurnsConnection.INSTANCE.getRotation().getPitch();
            float boost = pitch >= 0.0f ? MathHelper.clamp((float)(pitch / 45.0f), (float)1.0f, (float)2.0f) : 0.5f;
            e.getVector().y = 0.1 * (double)boost;
        }
        if (this.iceBoost.isValue() && this.isHeadUnderIce()) {
            float speedMultiplier = this.iceBoostSpeed.getValue();
            e.getVector().x *= (double)speedMultiplier;
            e.getVector().z *= (double)speedMultiplier;
        }
    }

    private boolean isHeadUnderIce() {
        if (WaterSpeed.mc.player == null || WaterSpeed.mc.world == null) {
            return false;
        }
        BlockPos headPos = WaterSpeed.mc.player.getBlockPos().up(1);
        BlockPos aboveHeadPos = WaterSpeed.mc.player.getBlockPos().up(2);
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                BlockPos checkPos = headPos.add(dx, 0, dz);
                BlockPos checkPosAbove = aboveHeadPos.add(dx, 0, dz);
                if (!this.isIceBlock(checkPos) && !this.isIceBlock(checkPosAbove)) continue;
                return true;
            }
        }
        return false;
    }

    private boolean isIceBlock(BlockPos pos) {
        Block block = WaterSpeed.mc.world.getBlockState(pos).getBlock();
        return block == Blocks.ICE || block == Blocks.PACKED_ICE || block == Blocks.BLUE_ICE || block == Blocks.FROSTED_ICE;
    }
}


