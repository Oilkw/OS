

package pryaniki.modules.impl.combat;

import net.minecraft.client.MinecraftClient;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.AttackEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;

public class ShiftTap
extends ModuleStructure {
    private long shiftTapEndTime = 0L;
    private boolean isModuleControllingSneak = false;
    private int shiftTapDuration = 100;
    private final MinecraftClient mc = MinecraftClient.getInstance();

    public ShiftTap() {
        super("ShiftTap", "Shift Tap", ModuleCategory.COMBAT);
    }

    private void startShiftTap() {
        this.shiftTapEndTime = System.currentTimeMillis() + 25L;
        if (!this.isModuleControllingSneak) {
            this.mc.options.sneakKey.setPressed(true);
            this.isModuleControllingSneak = true;
        }
    }

    private void stopShiftTap() {
        if (this.isModuleControllingSneak) {
            this.mc.options.sneakKey.setPressed(false);
            this.isModuleControllingSneak = false;
        }
    }

    @EventHandler
    public void onAttack(AttackEvent event) {
        if (this.mc.player == null) {
            return;
        }
        this.startShiftTap();
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (this.mc.player == null || this.mc.player.isSpectator()) {
            this.stopShiftTap();
            return;
        }
        long currentTime = System.currentTimeMillis();
        if (this.isModuleControllingSneak && currentTime > this.shiftTapEndTime) {
            this.stopShiftTap();
        }
    }
}


