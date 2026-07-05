

package pryaniki.modules.impl.render;

import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.util.Instance;

public class NoRender
extends ModuleStructure {
    public final MultiSelectSetting modeSetting = new MultiSelectSetting("Элементы", "Выберите элементы для игнорирования").value("Fire", "Bad Effects", "Block Overlay", "Darkness", "Damage", "Nausea", "Scoreboard", "BossBar").selected("Fire", "Bad Effects", "Block Overlay", "Darkness", "Damage", "Nausea");

    public static NoRender getInstance() {
        return Instance.get(NoRender.class);
    }

    public NoRender() {
        super("NoRender", "No Render", ModuleCategory.RENDER);
        this.settings(this.modeSetting);
    }
}


