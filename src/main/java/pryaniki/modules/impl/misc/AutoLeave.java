

package pryaniki.modules.impl.misc;

import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.network.Network;
import pryaniki.util.repository.friend.FriendUtils;

public class AutoLeave
extends ModuleStructure {
    private final SelectSetting leaveType = new SelectSetting("Тип выхода", "Позволяет выбрать тип выхода").value("Hub", "Main Menu").selected("Main Menu");
    private final MultiSelectSetting triggerSetting = new MultiSelectSetting("Триггеры", "Выберите, в каких случаях произойдет выход").value("Players", "Staff").selected("Players", "Staff");
    private final SliderSettings distanceSetting = new SliderSettings("Максимальная дистанция", "Максимальная дистанция для активации авто-выхода").setValue(10.0f).range(5, 40).visible(() -> this.triggerSetting.isSelected("Players"));

    public AutoLeave() {
        super("AutoLeave", "Auto Leave", ModuleCategory.MISC);
        this.settings(this.leaveType, this.triggerSetting, this.distanceSetting);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (Network.isPvp()) {
            return;
        }
        if (this.triggerSetting.isSelected("Players")) {
            AutoLeave.mc.world.getPlayers().stream().filter(p -> AutoLeave.mc.player.distanceTo((Entity)p) < this.distanceSetting.getValue() && AutoLeave.mc.player != p && !FriendUtils.isFriend((Entity)p)).findFirst().ifPresent(p -> this.leave((Text)p.getName().copy().append(" - Появился рядом " + AutoLeave.mc.player.distanceTo((Entity)p) + "м")));
        }
    }

    public void leave(Text text) {
        switch (this.leaveType.getSelected()) {
            case "Hub": {
                mc.getNetworkHandler().sendChatCommand("hub");
                break;
            }
            case "Main Menu": {
                mc.getNetworkHandler().getConnection().disconnect((Text)Text.of((String)"[Auto Leave] \n").copy().append(text));
            }
        }
        this.setState(false);
    }
}


