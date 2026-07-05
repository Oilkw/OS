

package pryaniki.modules.impl.player;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;

public class NoDelay
extends ModuleStructure {
    public MultiSelectSetting ignoreSetting = new MultiSelectSetting("Тип", "").value("Прыжок", "Правый клик", "Задержка ломания").selected("Прыжок");

    public NoDelay() {
        super("NoDelay", "No Delay", ModuleCategory.PLAYER);
        this.settings(this.ignoreSetting);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (NoDelay.mc.player == null) {
            return;
        }
        if (this.ignoreSetting.isSelected("Задержка ломания")) {
            NoDelay.mc.interactionManager.blockBreakingCooldown = 0;
        }
        if (this.ignoreSetting.isSelected("Прыжок")) {
            NoDelay.mc.player.jumpingCooldown = 0;
        }
        if (this.ignoreSetting.isSelected("Правый клик")) {
            NoDelay.mc.itemUseCooldown = 0;
        }
    }
}


