package pryaniki.modules.impl.render;

import net.minecraft.util.Identifier;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.animations.Animation;
import pryaniki.util.animations.Direction;
import pryaniki.util.animations.InOutBack;

public class Wings extends ModuleStructure {
    private static Wings instance;
    public final SelectSetting mode = new SelectSetting("Mode", "Режим крыльев").value("Type 1", "Type 2", "Type 3");
    public static final Animation animationWings = new InOutBack().setMs(550).setValue(1.0);

    public static Wings getInstance() {
        return instance;
    }

    public Wings() {
        super("Wings", "Добавляет игроку крылья за спиной", ModuleCategory.RENDER);
        this.settings(this.mode);
        instance = this;
    }

    @Override
    public void activate() {
        animationWings.reset();
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (animationWings.isFinished(Direction.FORWARDS)) {
            animationWings.setDirection(Direction.BACKWARDS);
        } else if (animationWings.isFinished(Direction.BACKWARDS)) {
            animationWings.setDirection(Direction.FORWARDS);
        }
    }

    public Identifier getMode() {
        String modeName = this.mode.getSelected().toLowerCase().replace(" ", "");
        return Identifier.of("pryaniki", "images/wings/" + modeName + ".png");
    }
}
