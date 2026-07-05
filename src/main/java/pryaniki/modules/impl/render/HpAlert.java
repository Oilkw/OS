package pryaniki.modules.impl.render;

import net.minecraft.client.MinecraftClient;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.DrawEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Fonts;

public class HpAlert extends ModuleStructure {
    public final SliderSettings hp = new SliderSettings("Health", "Порог здоровья для уведомления").range(3.0f, 18.0f).setValue(5.0f);
    private float animProgress = 0.0f;
    private float pulsePhase = 0.0f;
    private long lastTime = 0L;

    public HpAlert() {
        super("HpAlert", "Уведомляет о падении здоровья игрока ниже заданного значения", ModuleCategory.RENDER);
        this.settings(this.hp);
    }

    @Override
    public void activate() {
        this.animProgress = 0.0f;
        this.pulsePhase = 0.0f;
        this.lastTime = 0L;
    }

    @EventHandler
    public void onRender2D(DrawEvent event) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) {
            long now = System.nanoTime();
            float dt = this.lastTime == 0L ? 0.016F : (float)(now - this.lastTime) / 1.0E9F;
            dt = Math.min(dt, 0.1F);
            this.lastTime = now;
            
            boolean isAlert = mc.player.getHealth() <= this.hp.getValue();
            float target = isAlert ? 1.0F : 0.0F;
            this.animProgress += (target - this.animProgress) * Math.min(1.0F, dt * 5.0F);
            
            if (!(this.animProgress < 0.01F)) {
                this.pulsePhase += dt * 2.2F;
                float pulse = (float)Math.pow(Math.abs(Math.sin((double)this.pulsePhase)), 2.5);
                
                int W = mc.getWindow().getScaledWidth();
                int H = mc.getWindow().getScaledHeight();
                float intensity = this.animProgress * (0.55F + 0.45F * pulse);

                int strips = 20;
                int stripWidth = (W / 3) / strips;
                
                for (int i = 0; i < strips; i++) {
                    float t = 1.0F - (float)i / strips;
                    float a = intensity * t * t * 0.85F;
                    int alpha = Math.min(255, Math.max(0, (int)(a * 255.0F)));
                    int color = (alpha << 24) | 0xAA0000;
                    Render2D.rect(i * stripWidth, 0, stripWidth, H, color);
                }

                for (int i = 0; i < strips; i++) {
                    float t = (float)i / strips;
                    float a = intensity * t * t * 0.85F;
                    int alpha = Math.min(255, Math.max(0, (int)(a * 255.0F)));
                    int color = (alpha << 24) | 0xAA0000;
                    Render2D.rect(W - W / 3 + i * stripWidth, 0, stripWidth, H, color);
                }


                int topStrips = 10;
                int stripHeight = (H / 4) / topStrips;
                for (int i = 0; i < topStrips; i++) {
                    float t = 1.0F - (float)i / topStrips;
                    float a = intensity * t * t * 0.4F;
                    int alpha = Math.min(255, Math.max(0, (int)(a * 255.0F)));
                    int color = (alpha << 24) | 0xAA0000;
                    Render2D.rect(0, i * stripHeight, W, stripHeight, color);
                }


                for (int i = 0; i < topStrips; i++) {
                    float t = (float)i / topStrips;
                    float a = intensity * t * t * 0.4F;
                    int alpha = Math.min(255, Math.max(0, (int)(a * 255.0F)));
                    int color = (alpha << 24) | 0xAA0000;
                    Render2D.rect(0, H - H / 4 + i * stripHeight, W, stripHeight, color);
                }

            }
        }
    }
}
