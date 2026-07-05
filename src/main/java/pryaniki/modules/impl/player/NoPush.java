

package pryaniki.modules.impl.player;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PlayerCollisionEvent;
import pryaniki.events.impl.PushEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;

public class NoPush
extends ModuleStructure {
    MultiSelectSetting ignoreSetting = new MultiSelectSetting("Игнорировать", "").value("Вода", "Блоки", "Коллизию сущностей", "Рыхлый снег", "Ягоды");

    public NoPush() {
        super("AntiPush", "Anti Push", ModuleCategory.PLAYER);
        this.settings(this.ignoreSetting);
    }

    @EventHandler
    public void onPush(PushEvent e) {
        switch (e.getType()) {
            case COLLISION: {
                e.setCancelled(this.ignoreSetting.isSelected("Коллизию сущностей"));
                break;
            }
            case WATER: {
                e.setCancelled(this.ignoreSetting.isSelected("Вода"));
                break;
            }
            case BLOCK: {
                e.setCancelled(this.ignoreSetting.isSelected("Блоки"));
            }
        }
    }

    @EventHandler
    public void onPlayerCollision(PlayerCollisionEvent e) {
        Block block = e.getBlock();
        if (block.equals(Blocks.POWDER_SNOW)) {
            e.setCancelled(this.ignoreSetting.isSelected("Рыхлый снег"));
        } else if (block.equals(Blocks.SWEET_BERRY_BUSH)) {
            e.setCancelled(this.ignoreSetting.isSelected("Ягоды"));
        }
    }
}


