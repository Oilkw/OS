

package pryaniki.modules.impl.player;

import net.minecraft.client.option.Perspective;
import net.minecraft.util.math.MathHelper;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.CameraEvent;
import pryaniki.events.impl.FovEvent;
import pryaniki.events.impl.KeyEvent;
import pryaniki.events.impl.MouseRotationEvent;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.util.string.PlayerInteractionHelper;

public class FreeLook
extends ModuleStructure {
    private Perspective perspective;
    private Turns angle;
    public static BindSetting freeLookSetting = new BindSetting("Свободный обзор", "Клавиша для свободного обзора");

    public FreeLook() {
        super("FreeLook", "Free Look", ModuleCategory.RENDER);
        this.settings(freeLookSetting);
        this.angle = null;
    }

    public Turns getAngle() {
        return this.angle;
    }

    @EventHandler
    public void onKey(KeyEvent e) {
        if (e.isKeyDown(freeLookSetting.getKey())) {
            this.perspective = FreeLook.mc.options.getPerspective();
            if (this.angle == null) {
                this.angle = MathAngle.cameraAngle();
            }
        }
    }

    @EventHandler
    public void onFov(FovEvent e) {
        if (PlayerInteractionHelper.isKey(freeLookSetting)) {
            this.handleFreeLookActivation();
        } else if (this.perspective != null) {
            this.handleFreeLookDeactivation();
        }
    }

    private void handleFreeLookActivation() {
        if (FreeLook.mc.options.getPerspective().isFirstPerson()) {
            FreeLook.mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
        }
        if (this.angle == null) {
            this.angle = MathAngle.cameraAngle();
        }
    }

    private void handleFreeLookDeactivation() {
        FreeLook.mc.options.setPerspective(this.perspective);
        this.perspective = null;
        this.angle = null;
    }

    @EventHandler
    public void onMouseRotation(MouseRotationEvent e) {
        if (PlayerInteractionHelper.isKey(freeLookSetting)) {
            if (this.angle == null) {
                this.angle = MathAngle.cameraAngle();
            }
            this.angle.setYaw(this.angle.getYaw() + e.getCursorDeltaX() * 0.15f);
            this.angle.setPitch(MathHelper.clamp((float)(this.angle.getPitch() + e.getCursorDeltaY() * 0.15f), (float)-90.0f, (float)90.0f));
            e.cancel();
        } else {
            this.angle = null;
        }
    }

    @EventHandler
    public void onCamera(CameraEvent e) {
        if (PlayerInteractionHelper.isKey(freeLookSetting) && this.angle != null) {
            e.setTurns(this.angle);
            e.cancel();
        }
    }
}


