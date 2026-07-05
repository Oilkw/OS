

package pryaniki.modules.impl.render;

import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.FogEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;

public class Ambience
extends ModuleStructure {
    public SliderSettings time = new SliderSettings("Время", "Время суток (0-24000)").range(0, 24000).setValue(1000.0f);
    public BooleanSetting fogEnabled = new BooleanSetting("Туман", "Включить туман").setValue(true);
    public SliderSettings fogDistance = new SliderSettings("Дистанция тумана", "Дистанция тумана").range(1, 200).setValue(100.0f);
    private double animatedTime = 1000.0;

    public static Ambience getInstance() {
        return Instance.get(Ambience.class);
    }

    public Ambience() {
        super("Ambience", "Изменяет время и туман мира", ModuleCategory.RENDER);
        this.settings(this.time, this.fogEnabled, this.fogDistance);
    }

    @Override
    public void activate() {
        this.animatedTime = this.time.getValue();
    }

    @EventHandler
    public void onTick(TickEvent event) {
        double targetTime = this.time.getValue();
        double speed = 0.15;
        double diff = targetTime - this.animatedTime;
        this.animatedTime += diff * speed;
    }

    @EventHandler
    public void onPacket(PacketEvent event) {
        if (event.getPacket() instanceof WorldTimeUpdateS2CPacket) {
            event.cancel();
        }
    }

    @EventHandler
    public void onFog(FogEvent event) {
        if (!this.fogEnabled.isValue()) return;
        event.setDistance(this.fogDistance.getValue());
        event.setColor(this.getThemeColor());
        event.cancel();
    }

    private int getThemeColor() {
        Hud hud = Hud.getInstance();
        return hud != null ? hud.bgColor.getColorNoAlpha() | 0xFF000000 : 0xFF141717;
    }

    public long getCustomTime() {
        return (long)this.animatedTime;
    }
}


