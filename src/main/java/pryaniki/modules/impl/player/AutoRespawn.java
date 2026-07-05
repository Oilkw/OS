

package pryaniki.modules.impl.player;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.DeathScreenEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;

public class AutoRespawn
extends ModuleStructure {
    private final SelectSetting modeSetting = new SelectSetting("Режим", "Выберите, что будет использоваться").value("Default");

    public AutoRespawn() {
        super("AutoRespawn", "Auto Respawn", ModuleCategory.PLAYER);
        this.settings(this.modeSetting);
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
    }

    @EventHandler
    public void onDeathScreen(DeathScreenEvent e) {
        if (this.modeSetting.isSelected("Default")) {
            AutoRespawn.mc.player.requestRespawn();
            mc.setScreen(null);
        }
    }
}


