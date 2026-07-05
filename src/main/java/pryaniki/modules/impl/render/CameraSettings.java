

package pryaniki.modules.impl.render;

import net.minecraft.util.math.MathHelper;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.CameraEvent;
import pryaniki.events.impl.FovEvent;
import pryaniki.events.impl.HotBarScrollEvent;
import pryaniki.events.impl.KeyEvent;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.player.FreeLook;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.math.MathUtils;
import pryaniki.util.string.PlayerInteractionHelper;

public class CameraSettings
extends ModuleStructure {
    private float fov = 110.0f;
    private float smoothFov = 30.0f;
    private float lastChangedFov = 30.0f;
    private BooleanSetting clipSetting = new BooleanSetting("Проход камеры", "Камера проходит сквозь блоки").setValue(true);
    private SliderSettings distanceSetting = new SliderSettings("Дистанция камеры", "Настройка расстояния камеры").setValue(3.0f).range(2.0f, 5.0f);
    private BindSetting zoomSetting = new BindSetting("Зум", "Клавиша для увеличения камеры");

    public CameraSettings() {
        super("CameraSettings", "Camera Settings", ModuleCategory.RENDER);
        this.settings(this.clipSetting, this.distanceSetting, this.zoomSetting);
    }

    @EventHandler
    public void onKey(KeyEvent e) {
        if (e.isKeyDown(this.zoomSetting.getKey())) {
            this.fov = Math.min(this.lastChangedFov, (float)((Integer)CameraSettings.mc.options.getFov().getValue() - 20));
        }
        if (e.isKeyReleased(this.zoomSetting.getKey(), true)) {
            this.lastChangedFov = this.fov;
            this.fov = ((Integer)CameraSettings.mc.options.getFov().getValue()).intValue();
        }
    }

    @EventHandler
    public void onHotBarScroll(HotBarScrollEvent e) {
        if (PlayerInteractionHelper.isKey(this.zoomSetting)) {
            this.fov = (int)MathHelper.clamp((double)((double)this.fov - e.getVertical() * 10.0), (double)10.0, (double)((Integer)CameraSettings.mc.options.getFov().getValue()).intValue());
            e.cancel();
        }
    }

    @EventHandler
    public void onFov(FovEvent e) {
        this.smoothFov = MathUtils.interpolateSmooth(1.6, this.smoothFov, this.fov);
        e.setFov((int)MathHelper.clamp((float)(this.smoothFov + 1.0f), (float)10.0f, (float)((Integer)CameraSettings.mc.options.getFov().getValue()).intValue()));
        e.cancel();
    }

    @EventHandler
    public void onCamera(CameraEvent e) {
        block3: {
            block2: {
                e.setCameraClip(this.clipSetting.isValue());
                e.setDistance(this.distanceSetting.getValue());

                CinematicCamera cinematicCamera = Instance.get(CinematicCamera.class);
                if (cinematicCamera.isState() && !mc.options.getPerspective().isFirstPerson()) {
                    break block3;
                }

                FreeLook freeLook = Instance.get(FreeLook.class);
                if (!freeLook.isState()) break block2;
                if (PlayerInteractionHelper.isKey(FreeLook.freeLookSetting)) break block3;
            }
            e.setTurns(MathAngle.cameraAngle());
        }
        e.cancel();
    }
}


