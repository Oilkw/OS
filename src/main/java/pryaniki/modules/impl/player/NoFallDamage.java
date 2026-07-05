

package pryaniki.modules.impl.player;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.move.MoveUtil;

public class NoFallDamage
extends ModuleStructure {
    private final SelectSetting mode = new SelectSetting("Режим", "Выберите тип").value("SpookyTime").selected("SpookyTime");

    public NoFallDamage() {
        super("NoFallDamage", "No Fall Damage", ModuleCategory.PLAYER);
        this.settings(this.mode);
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        if (NoFallDamage.mc.player == null || NoFallDamage.mc.world == null) {
            return;
        }
        if (NoFallDamage.mc.player.fallDistance > 0.0 && MoveUtil.getDistanceToGround() > 4.0) {
            NoFallDamage.mc.player.setVelocity(0.0, 0.0, 0.0);
        }
    }

    public SelectSetting getMode() {
        return this.mode;
    }
}


