package pryaniki.modules.impl.render.chams;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.EntityColorEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.ColorSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.ColorUtil;

import java.awt.Color;

public class Chams
extends ModuleStructure {
    private final MultiSelectSetting entityType = new MultiSelectSetting("Типы", "Типы сущностей").value("Players", "Mobs", "Animals").selected("Players");
    private final BooleanSetting throughWalls = new BooleanSetting("ThroughWalls", "Видеть сквозь стены");
    private final SelectSetting visibleMode = new SelectSetting("Видимый", "Режим видимого").value("Texture", "Flat").selected("Texture");
    private final SelectSetting hiddenMode = new SelectSetting("Невидимый", "Режим невидимого").value("Texture", "Flat").selected("Flat");
    private final ColorSetting visibleColor = new ColorSetting("Цвет видимого", "Цвет когда виден").setColor(new Color(255, 255, 255, 255).getRGB());
    private final ColorSetting hiddenColor = new ColorSetting("Цвет невидимого", "Цвет когда не виден").setColor(new Color(255, 50, 50, 255).getRGB());

    public Chams() {
        super("Chams", "Chams", ModuleCategory.RENDER);
        this.settings(this.entityType, this.throughWalls, this.visibleMode, this.hiddenMode, this.visibleColor, this.hiddenColor);
    }

    @EventHandler
    public void onEntityColor(EntityColorEvent e) {
        if (e.isVisible()) {
            int col = this.visibleColor.getColor();
            if (this.visibleMode.isSelected("Flat")) {
                e.setColor(col);
            } else {
                e.setColor(ColorUtil.multAlpha(0xFFFFFF, this.visibleColor.getAlpha()));
            }
        } else {
            if (this.throughWalls.isValue()) {
                e.cancel();
            }
            int col = this.hiddenColor.getColor();
            if (this.hiddenMode.isSelected("Flat")) {
                e.setColor(col);
            } else {
                e.setColor(ColorUtil.multAlpha(col, 0.5f));
            }
        }
    }
}
