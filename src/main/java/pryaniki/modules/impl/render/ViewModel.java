

package pryaniki.modules.impl.render;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.CrossbowItem;
import net.minecraft.util.Hand;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.HandOffsetEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;

public class ViewModel
extends ModuleStructure {
    private final SliderSettings mainHandXSetting = new SliderSettings("Основная рука X", "Настройка значения X для основной руки").setValue(0.0f).range(-1.0f, 1.0f);
    private final SliderSettings mainHandYSetting = new SliderSettings("Основная рука Y", "Настройка значения Y для основной руки").setValue(0.0f).range(-1.0f, 1.0f);
    private final SliderSettings mainHandZSetting = new SliderSettings("Основная рука Z", "Настройка значения Z для основной руки").setValue(0.0f).range(-2.5f, 2.5f);
    private final SliderSettings offHandXSetting = new SliderSettings("Второстепенная рука X", "Настройка значения X для второстепенной руки").setValue(0.0f).range(-1.0f, 1.0f);
    private final SliderSettings offHandYSetting = new SliderSettings("Второстепенная рука Y", "Настройка значения Y для второстепенной руки").setValue(0.0f).range(-1.0f, 1.0f);
    private final SliderSettings offHandZSetting = new SliderSettings("Второстепенная рука Z", "Настройка значения Z для второстепенной руки").setValue(0.0f).range(-2.5f, 2.5f);

    public ViewModel() {
        super("ViewModel", "View Model", ModuleCategory.RENDER);
        this.settings(this.mainHandXSetting, this.mainHandYSetting, this.mainHandZSetting, this.offHandXSetting, this.offHandYSetting, this.offHandZSetting);
    }

    @EventHandler
    public void onHandOffset(HandOffsetEvent e) {
        Hand hand = e.getHand();
        if (hand.equals((Object)Hand.MAIN_HAND) && e.getStack().getItem() instanceof CrossbowItem) {
            return;
        }
        MatrixStack matrix = e.getMatrices();
        if (hand.equals((Object)Hand.MAIN_HAND)) {
            matrix.translate(this.mainHandXSetting.getValue(), this.mainHandYSetting.getValue(), this.mainHandZSetting.getValue());
        } else {
            matrix.translate(this.offHandXSetting.getValue(), this.offHandYSetting.getValue(), this.offHandZSetting.getValue());
        }
    }
}


