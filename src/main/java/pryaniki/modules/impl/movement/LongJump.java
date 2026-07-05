

package pryaniki.modules.impl.movement;

import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.block.SlimeBlock;
import net.minecraft.client.gui.screen.ingame.ShulkerBoxScreen;
import net.minecraft.util.math.BlockPos;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.timer.StopWatch;

public class LongJump
extends ModuleStructure {
    private final SelectSetting modeSetting = new SelectSetting("Режим", "Режим прыжка").value("Boat", "Shulker Screen", "Slime Boost", "FunTime Soul Sand").selected("Always");
    private boolean wasInShulkerScreen = false;
    private boolean wasOnSlimeBlock = false;
    private final StopWatch timer = new StopWatch();

    public LongJump() {
        super("LongJump", "Long Jump", ModuleCategory.MOVEMENT);
        this.settings(this.modeSetting);
    }

    @EventHandler
    private void tickEvent(TickEvent event) {
        if (this.modeSetting.isSelected("Shulker Screen")) {
            this.handleShulkerScreen();
        }
        if (this.modeSetting.isSelected("FunTime Soul Sand") && LongJump.mc.player.isTouchingWater() && !LongJump.mc.player.isSubmergedInWater()) {
            LongJump.mc.player.addVelocity(0.0, 0.56, 0.0);
        }
        if (this.modeSetting.isSelected("Boat")) {
            this.handleBoatMode();
        }
        if (this.modeSetting.isSelected("Slime Boost")) {
            this.handleSlimeBoost();
        }
    }

    private void handleShulkerScreen() {
        if (LongJump.mc.currentScreen instanceof ShulkerBoxScreen) {
            StopWatch speedTimer = new StopWatch();
            float speed = 0.9f;
            LongJump.mc.player.addVelocity(0.0, (double)speed, 0.0);
        }
    }

    private void handleBoatMode() {
        if (LongJump.mc.currentScreen instanceof ShulkerBoxScreen) {
            float yaw = (float)Math.toRadians(LongJump.mc.player.getYaw());
            double x = -Math.sin(yaw) * 1.0;
            double z = Math.cos(yaw) * 1.0;
            LongJump.mc.player.addVelocity(0.0, 1.0, 0.0);
            LongJump.mc.player.setPos(LongJump.mc.player.getX(), LongJump.mc.player.getY() + 0.24, LongJump.mc.player.getZ());
        }
        if (LongJump.mc.currentScreen instanceof ShulkerBoxScreen) {
            this.wasInShulkerScreen = true;
        } else if (this.wasInShulkerScreen && LongJump.mc.currentScreen == null && this.isNearShulkerBox()) {
            this.wasInShulkerScreen = false;
        }
    }

    private void handleSlimeBoost() {
        if (LongJump.mc.player.isOnGround() && this.isOnSlimeBlock()) {
            this.wasOnSlimeBlock = true;
        } else if (this.wasOnSlimeBlock && !LongJump.mc.player.isOnGround() && LongJump.mc.player.getVelocity().getY() > 0.0) {
            LongJump.mc.player.addVelocity(0.0, 1.35, 0.0);
            this.wasOnSlimeBlock = false;
        } else if (!this.isOnSlimeBlock()) {
            this.wasOnSlimeBlock = false;
        }
    }

    private boolean isNearShulkerBox() {
        BlockPos playerPos = LongJump.mc.player.getBlockPos();
        for (int x = -1; x <= 1; ++x) {
            for (int y = -1; y <= 1; ++y) {
                for (int z = -1; z <= 1; ++z) {
                    BlockPos pos = playerPos.add(x, y, z);
                    if (!(LongJump.mc.world.getBlockState(pos).getBlock() instanceof ShulkerBoxBlock)) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isOnSlimeBlock() {
        BlockPos playerPos = LongJump.mc.player.getBlockPos();
        BlockPos belowPos = playerPos.down();
        return LongJump.mc.world.getBlockState(belowPos).getBlock() instanceof SlimeBlock;
    }

    public SelectSetting getModeSetting() {
        return this.modeSetting;
    }

    public boolean isWasInShulkerScreen() {
        return this.wasInShulkerScreen;
    }

    public boolean isWasOnSlimeBlock() {
        return this.wasOnSlimeBlock;
    }

    public StopWatch getTimer() {
        return this.timer;
    }
}


