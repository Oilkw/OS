

package pryaniki.modules.impl.player;

import pryaniki.events.api.EventHandler;
import pryaniki.events.api.events.render.TextFactoryEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.TextSetting;
import pryaniki.util.repository.friend.FriendUtils;

public class NameProtect
extends ModuleStructure {
    private final TextSetting nameSetting = new TextSetting("Имя", "Никнейм, который будет заменен на ваш").setText("Protected").setMax(32);
    private final BooleanSetting friendsSetting = new BooleanSetting("Друзья", "Скрывает никнеймы друзей").setValue(true);

    public NameProtect() {
        super("NameProtect", "Name Protect", ModuleCategory.PLAYER);
        this.settings(this.nameSetting, this.friendsSetting);
    }

    @EventHandler
    public void onTextFactory(TextFactoryEvent e) {
        e.replaceText(mc.getSession().getUsername(), this.nameSetting.getText());
        if (this.friendsSetting.isValue()) {
            this.replaceFriendNames(e);
        }
    }

    private void replaceFriendNames(TextFactoryEvent e) {
        FriendUtils.getFriends().forEach(friend -> e.replaceText(friend.getName(), this.nameSetting.getText()));
    }
}


