

package pryaniki.modules.impl.render;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.Instance;

public class ItemPhysic
extends ModuleStructure {
    public final SelectSetting mode = new SelectSetting("Физика", "").value("Обычная").selected("Обычная");

    public static ItemPhysic getInstance() {
        return Instance.get(ItemPhysic.class);
    }

    public ItemPhysic() {
        super("ItemPhysic", "Item Physic", ModuleCategory.RENDER);
    }

    @EventHandler
    public void onTick(TickEvent e) {
    }
}


