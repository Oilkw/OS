package pryaniki.modules.impl.render;

import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.ColorSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;

public class Hud
extends ModuleStructure {
    public final MultiSelectSetting interfaceSettings = new MultiSelectSetting("Элементы", "Настройка элементов интерфейса").value("Watermark", "HotKeys", "Potions", "Staff", "TargetHud", "Info", "Notifications", "CoolDowns", "ArmorHud", "Inventory").selected("Watermark", "HotKeys", "Potions", "Staff", "TargetHud", "Info", "Notifications", "CoolDowns", "ArmorHud", "Inventory");
    public final BooleanSetting showBps = new BooleanSetting("Show BPS", "Показывать блоки в секунду").setValue(true).visible(() -> this.interfaceSettings.isSelected("Info"));
    public final BooleanSetting itemPickup = new BooleanSetting("Подобранные предметы", "Показывать уведомления о подборе редких предметов").setValue(true).visible(() -> this.interfaceSettings.isSelected("Notifications"));
    public final SliderSettings opacity = new SliderSettings("Opacity", "Прозрачность HUD").range(0, 255).setValue(200.0f);
    public final ColorSetting bgColor = new ColorSetting("Background Color", "Цвет фона HUD").value(0xFF141717);

    public static Hud getInstance() {
        return Instance.get(Hud.class);
    }

    public Hud() {
        super("Hud", ModuleCategory.RENDER);
        this.settings(this.interfaceSettings, this.showBps, this.itemPickup, this.opacity, this.bgColor);
    }
}
