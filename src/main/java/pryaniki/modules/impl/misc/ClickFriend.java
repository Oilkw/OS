

package pryaniki.modules.impl.misc;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.KeyEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.util.repository.friend.FriendUtils;

public class ClickFriend
extends ModuleStructure {
    private final BindSetting friendBind = new BindSetting("Добавить друга", "Добавить/удалить друга");

    public ClickFriend() {
        super("ClickFriend", "Click Friend", ModuleCategory.MISC);
        this.settings(this.friendBind);
    }

    @EventHandler
    public void onKey(KeyEvent e) {
        if (!e.isKeyDown(this.friendBind.getKey())) {
            return;
        }
        HitResult crosshair = ClickFriend.mc.crosshairTarget;
        if (!(crosshair instanceof EntityHitResult entityHit)) {
            return;
        }
        Entity entity = entityHit.getEntity();
        if (!(entity instanceof PlayerEntity player)) {
            return;
        }
        if (FriendUtils.isFriend(player)) {
            FriendUtils.removeFriend(player);
        } else {
            FriendUtils.addFriend(player);
        }
    }
}


