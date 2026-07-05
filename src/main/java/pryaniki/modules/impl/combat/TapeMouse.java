

package pryaniki.modules.impl.combat;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.timer.StopWatch;

public class TapeMouse
extends ModuleStructure {
    private final SelectSetting modeClick = new SelectSetting("Тип", "Тип клика").value("Левая кнопка", "Правая кнопка").selected("Левая кнопка");
    private final SliderSettings delayForClick = new SliderSettings("Задержка", "Задержка между кликами").range(1.0f, 15.0f).setValue(1.0f);
    private final StopWatch delay = new StopWatch();

    public TapeMouse() {
        super("TapeMouse", "Tape Mouse", ModuleCategory.COMBAT);
        this.settings(this.modeClick, this.delayForClick);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (TapeMouse.mc.player == null || TapeMouse.mc.world == null) {
            return;
        }
        if (TapeMouse.mc.currentScreen != null) {
            return;
        }
        long delayMs = (long)(this.delayForClick.getValue() * 300.0f);
        if (!this.delay.finished(delayMs)) {
            return;
        }
        this.performClick();
        this.delay.reset();
    }

    private void performClick() {
        if (this.modeClick.isSelected("Левая кнопка")) {
            this.leftClick();
        } else {
            this.rightClick();
        }
    }

    private void leftClick() {
        if (TapeMouse.mc.interactionManager == null) {
            return;
        }
        if (TapeMouse.mc.targetedEntity != null) {
            TapeMouse.mc.interactionManager.attackEntity((PlayerEntity)TapeMouse.mc.player, TapeMouse.mc.targetedEntity);
            TapeMouse.mc.player.swingHand(Hand.MAIN_HAND);
        } else if (TapeMouse.mc.crosshairTarget != null) {
            mc.doAttack();
        }
    }

    private void rightClick() {
        if (TapeMouse.mc.interactionManager == null) {
            return;
        }
        mc.doItemUse();
    }

    public SelectSetting getModeClick() {
        return this.modeClick;
    }

    public SliderSettings getDelayForClick() {
        return this.delayForClick;
    }

    public StopWatch getDelay() {
        return this.delay;
    }
}


