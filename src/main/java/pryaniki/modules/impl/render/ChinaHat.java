package pryaniki.modules.impl.render;

import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;

public class ChinaHat extends ModuleStructure {
    private static ChinaHat instance;

    public static ChinaHat getInstance() {
        return instance;
    }

    public ChinaHat() {
        super("ChinaHat", "China Hat", ModuleCategory.RENDER);
        instance = this;
    }

    /** Primary theme color */
    public int getColor1() {
        Hud hud = Hud.getInstance();
        return hud != null ? hud.bgColor.getColorNoAlpha() | 0xFF000000 : 0xFF141717;
    }

    /** Lighter variant */
    public int getColor2() {
        int base = getColor1();
        int r = Math.min(255, ((base >> 16) & 0xFF) + 50);
        int g = Math.min(255, ((base >>  8) & 0xFF) + 50);
        int b = Math.min(255, ( base        & 0xFF) + 80);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
