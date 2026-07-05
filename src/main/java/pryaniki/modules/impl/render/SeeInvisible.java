

package pryaniki.modules.impl.render;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.EntityColorEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.ColorUtil;

public class SeeInvisible
extends ModuleStructure {
    private final SliderSettings alphaSetting = new SliderSettings("Прозрачность", "Прозрачность игрока").setValue(0.5f).range(0.1f, 1.0f);

    public SeeInvisible() {
        super("SeeInvisible", "See Invisible", ModuleCategory.RENDER);
        this.settings(this.alphaSetting);
    }

    @EventHandler
    public void onEntityColor(EntityColorEvent e) {
        if (e.isVisible()) return;
        e.setColor(ColorUtil.multAlpha(e.getColor(), this.alphaSetting.getValue()));
        e.cancel();
    }
}


