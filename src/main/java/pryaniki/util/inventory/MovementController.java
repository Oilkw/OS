

package pryaniki.util.inventory;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;

public class MovementController {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private boolean forward;
    private boolean back;
    private boolean left;
    private boolean right;
    private boolean jump;
    private boolean sprint;
    private boolean saved = false;
    private boolean blocked = false;

    public void saveState() {
        if (MovementController.mc.player == null) {
            return;
        }
        this.forward = this.isKeyPressed(MovementController.mc.options.forwardKey);
        this.back = this.isKeyPressed(MovementController.mc.options.backKey);
        this.left = this.isKeyPressed(MovementController.mc.options.leftKey);
        this.right = this.isKeyPressed(MovementController.mc.options.rightKey);
        this.jump = this.isKeyPressed(MovementController.mc.options.jumpKey);
        this.sprint = MovementController.mc.player.isSprinting();
        this.saved = true;
    }

    public void block() {
        if (MovementController.mc.player == null) {
            return;
        }
        MovementController.mc.options.forwardKey.setPressed(false);
        MovementController.mc.options.backKey.setPressed(false);
        MovementController.mc.options.leftKey.setPressed(false);
        MovementController.mc.options.rightKey.setPressed(false);
        MovementController.mc.options.jumpKey.setPressed(false);
        MovementController.mc.options.sprintKey.setPressed(false);
        this.blocked = true;
    }

    public void stopSprint() {
        if (MovementController.mc.player != null) {
            MovementController.mc.player.setSprinting(false);
            MovementController.mc.options.sprintKey.setPressed(false);
        }
    }

    public void restore() {
        if (!this.saved) {
            return;
        }
        MovementController.mc.options.forwardKey.setPressed(this.forward && this.isCurrentlyPressed(MovementController.mc.options.forwardKey));
        MovementController.mc.options.backKey.setPressed(this.back && this.isCurrentlyPressed(MovementController.mc.options.backKey));
        MovementController.mc.options.leftKey.setPressed(this.left && this.isCurrentlyPressed(MovementController.mc.options.leftKey));
        MovementController.mc.options.rightKey.setPressed(this.right && this.isCurrentlyPressed(MovementController.mc.options.rightKey));
        boolean isGliding = MovementController.mc.player != null && MovementController.mc.player.isGliding();
        MovementController.mc.options.jumpKey.setPressed(!isGliding && this.jump && this.isCurrentlyPressed(MovementController.mc.options.jumpKey));
        this.blocked = false;
        this.saved = false;
    }

    public void restoreFromCurrent() {
        MovementController.mc.options.forwardKey.setPressed(this.isCurrentlyPressed(MovementController.mc.options.forwardKey));
        MovementController.mc.options.backKey.setPressed(this.isCurrentlyPressed(MovementController.mc.options.backKey));
        MovementController.mc.options.leftKey.setPressed(this.isCurrentlyPressed(MovementController.mc.options.leftKey));
        MovementController.mc.options.rightKey.setPressed(this.isCurrentlyPressed(MovementController.mc.options.rightKey));
        boolean isGliding = MovementController.mc.player != null && MovementController.mc.player.isGliding();
        MovementController.mc.options.jumpKey.setPressed(!isGliding && this.isCurrentlyPressed(MovementController.mc.options.jumpKey));
        MovementController.mc.options.sprintKey.setPressed(this.isCurrentlyPressed(MovementController.mc.options.sprintKey));
        this.blocked = false;
    }

    public boolean isPlayerStopped(double threshold) {
        if (MovementController.mc.player == null) {
            return true;
        }
        double vx = Math.abs(MovementController.mc.player.getVelocity().x);
        double vz = Math.abs(MovementController.mc.player.getVelocity().z);
        return vx < threshold && vz < threshold;
    }

    public boolean isBlocked() {
        return this.blocked;
    }

    public void reset() {
        this.saved = false;
        this.blocked = false;
    }

    private boolean isKeyPressed(KeyBinding key) {
        return key.isPressed();
    }

    private boolean isCurrentlyPressed(KeyBinding key) {
        return InputUtil.isKeyPressed((Window)mc.getWindow(), (int)InputUtil.fromTranslationKey((String)key.getBoundKeyTranslationKey()).getCode());
    }
}


