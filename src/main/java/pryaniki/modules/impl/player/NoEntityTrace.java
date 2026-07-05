

package pryaniki.modules.impl.player;

import net.minecraft.item.ItemStack;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.util.Instance;

public class NoEntityTrace
extends ModuleStructure {
    private final BooleanSetting noSword = new BooleanSetting("Выключать с мечом", "d").setValue(true);

    public NoEntityTrace() {
        super("NoEntityTrace", "No Entity Trace", ModuleCategory.PLAYER);
        this.settings(this.noSword);
    }

    public static NoEntityTrace getInstance() {
        return Instance.get(NoEntityTrace.class);
    }

    public boolean shouldIgnoreEntityTrace() {
        if (!this.isState() || NoEntityTrace.mc.player == null) {
            return false;
        }
        if (!this.noSword.isValue()) {
            return true;
        }
        ItemStack stack = NoEntityTrace.mc.player.getMainHandStack();
        String key = stack.getItem().getTranslationKey().toLowerCase();
        return !key.contains("sword");
    }
}


