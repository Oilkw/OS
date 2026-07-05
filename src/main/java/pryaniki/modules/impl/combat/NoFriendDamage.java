

package pryaniki.modules.impl.combat;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.InteractEntityEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.repository.friend.FriendUtils;

public class NoFriendDamage
extends ModuleStructure {
    public NoFriendDamage() {
        super("NoFriendDamage", "No Friend Damage", ModuleCategory.COMBAT);
    }

    @EventHandler
    public void onAttack(InteractEntityEvent e) {
        e.setCancelled(FriendUtils.isFriend(e.getEntity()));
    }
}


