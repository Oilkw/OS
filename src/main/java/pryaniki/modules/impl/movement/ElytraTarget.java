

package pryaniki.modules.impl.movement;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.KeyEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.sounds.SoundManager;

public class ElytraTarget
extends ModuleStructure {
    public SliderSettings elytraFindRange = new SliderSettings("Дистанция наводки", "Дальность поиска цели во время полета на элитре").setValue(32.0f).range(6.0f, 64.0f);
    public SliderSettings elytraForward = new SliderSettings("Значение перегона", "заебался").setValue(3.0f).range(0.0f, 6.0f);
    final BindSetting forward = new BindSetting("Кнопка вкл/выкл перегона", "");
    public static boolean shouldElytraTarget = false;

    public static ElytraTarget getInstance() {
        return Instance.get(ElytraTarget.class);
    }

    public ElytraTarget() {
        super("ElytraTarget", "Elytra Target", ModuleCategory.MOVEMENT);
        this.settings(this.elytraFindRange, this.elytraForward, this.forward);
    }

    @EventHandler
    private void onEventKey(KeyEvent e) {
        if (e.isKeyDown(this.forward.getKey())) {
            shouldElytraTarget = !shouldElytraTarget;
            SoundManager.playSound(shouldElytraTarget ? SoundManager.MODULE_ENABLE : SoundManager.MODULE_DISABLE, 1.0f, 1.0f);
        }
    }
}


