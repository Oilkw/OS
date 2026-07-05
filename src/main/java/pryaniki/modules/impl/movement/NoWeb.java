

package pryaniki.modules.impl.movement;

import net.minecraft.block.Blocks;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.Instance;
import pryaniki.util.move.MoveUtil;
import pryaniki.util.string.PlayerInteractionHelper;

public class NoWeb
extends ModuleStructure {
    public final SelectSetting webMode = new SelectSetting("Режим", "Выберите режим обхода").value("Grim");

    public static NoWeb getInstance() {
        return Instance.get(NoWeb.class);
    }

    public NoWeb() {
        super("NoWeb", "No Web", ModuleCategory.MOVEMENT);
        this.settings(this.webMode);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (PlayerInteractionHelper.isPlayerInBlock(Blocks.COBWEB)) {
            double[] speed = MoveUtil.calculateDirection(0.35);
            NoWeb.mc.player.addVelocity(speed[0], 0.0, speed[1]);
            NoWeb.mc.player.setVelocity(speed[0], NoWeb.mc.options.jumpKey.isPressed() ? (double)0.65f : (NoWeb.mc.options.sneakKey.isPressed() ? (double)-0.65f : 0.0), speed[1]);
        }
    }
}


