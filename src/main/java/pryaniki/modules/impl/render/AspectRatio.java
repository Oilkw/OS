

package pryaniki.modules.impl.render;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.AspectRatioEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;

public class AspectRatio
extends ModuleStructure {
    private final SliderSettings ratioSetting = new SliderSettings("Соотношение", "Настройка значения соотношения сторон").setValue(1.0f).range(0.1f, 2.0f);

    public static AspectRatio getInstance() {
        return Instance.get(AspectRatio.class);
    }

    public AspectRatio() {
        super("AspectRatio", "Aspect Ratio", ModuleCategory.RENDER);
        this.settings(this.ratioSetting);
    }

    @EventHandler
    public void onAspectRatio(AspectRatioEvent event) {
        event.setRatio(this.ratioSetting.getValue());
        event.cancel();
    }
}


