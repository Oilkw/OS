

package pryaniki.modules.impl.render;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.GlassHandsRenderEvent;
import pryaniki.events.impl.WorldChangeEvent;
import pryaniki.modules.impl.render.Hud;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.ColorSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.render.shader.GlassHandsRenderer;

public class GlassHands
extends ModuleStructure {
    private static GlassHands instance;
    private final SliderSettings blurRadius = new SliderSettings("Сила размытия", "Сила эффекта размытия стекла").setValue(2.5f).range(1.0f, 5.0f);
    private final SliderSettings blurIterations = new SliderSettings("Качество", "Количество итераций размытия").setValue(3.0f).range(1, 5);
    private final SliderSettings saturation = new SliderSettings("Насыщенность", "Насыщенность цвета").setValue(0.0f).range(0.0f, 2.0f);
    private final BooleanSetting enableTint = new BooleanSetting("Оттенок", "Включить цветной оттенок стекла").setValue(true);
    private final SliderSettings tintIntensity = new SliderSettings("Сила оттенка", "Интенсивность оттенка").setValue(0.2f).range(0.0f, 0.5f).visible(this.enableTint::isValue);
    private final ColorSetting tintColor = new ColorSetting("Цвет оттенка", "Цвет оттенка стекла").value(-16711681).visible(this.enableTint::isValue);
    private final BooleanSetting enableEdgeGlow = new BooleanSetting("Свечение краёв", "Свечение по краям стекла").setValue(true);
    private final SliderSettings edgeGlowIntensity = new SliderSettings("Сила свечения", "Интенсивность свечения краёв").setValue(0.2f).range(0.0f, 1.0f).visible(this.enableEdgeGlow::isValue);

    public GlassHands() {
        super("GlassHands", "Делает руки и предметы стеклянными", ModuleCategory.RENDER);
        this.settings(this.blurRadius, this.blurIterations, this.saturation, this.enableTint, this.tintIntensity, this.tintColor, this.enableEdgeGlow, this.edgeGlowIntensity);
        instance = this;
    }

    public static GlassHands getInstance() {
        return instance;
    }

    @Override
    public void activate() {
        GlassHandsRenderer renderer = GlassHandsRenderer.getInstance();
        if (renderer != null) {
            renderer.invalidate();
            renderer.setEnabled(true);
            this.updateRendererSettings();
        }
    }

    @Override
    public void deactivate() {
        GlassHandsRenderer renderer = GlassHandsRenderer.getInstance();
        if (renderer != null) {
            renderer.setEnabled(false);
        }
    }

    @EventHandler
    public void onWorldChange(WorldChangeEvent event) {
        if (!this.isState()) {
            return;
        }
        GlassHandsRenderer renderer = GlassHandsRenderer.getInstance();
        if (renderer != null) {
            renderer.invalidate();
            renderer.setEnabled(true);
            this.updateRendererSettings();
        }
    }

    @EventHandler
    public void onGlassHandsRender(GlassHandsRenderEvent event) {
        if (!this.isState()) {
            return;
        }
        GlassHandsRenderer renderer = GlassHandsRenderer.getInstance();
        if (renderer == null) {
            return;
        }
        this.updateRendererSettings();
        if (event.getPhase() == GlassHandsRenderEvent.Phase.PRE) {
            renderer.captureSceneBeforeHands();
        } else if (event.getPhase() == GlassHandsRenderEvent.Phase.POST) {
            renderer.captureSceneAfterHands();
            renderer.renderGlassEffect();
        }
    }

    private void updateRendererSettings() {
        GlassHandsRenderer renderer = GlassHandsRenderer.getInstance();
        if (renderer == null) {
            return;
        }
        renderer.setBlurRadius(this.blurRadius.getValue());
        renderer.setBlurIterations(this.blurIterations.getInt());
        renderer.setSaturation(this.saturation.getValue());
        renderer.setReflect(true);
        if (this.enableTint.isValue()) {
            Hud hud = Hud.getInstance();
            int themeColor = hud != null ? hud.bgColor.getColorNoAlpha() | 0xFF000000 : 0xFF141717;
            renderer.setTintColor(themeColor);
            renderer.setTintIntensity(this.tintIntensity.getValue());
        } else {
            renderer.setTintColor(0);
            renderer.setTintIntensity(0.0f);
        }
        if (this.enableEdgeGlow.isValue()) {
            renderer.setEdgeGlowIntensity(this.edgeGlowIntensity.getValue());
        } else {
            renderer.setEdgeGlowIntensity(0.0f);
        }
    }

    public SliderSettings getBlurRadius() {
        return this.blurRadius;
    }

    public SliderSettings getBlurIterations() {
        return this.blurIterations;
    }

    public SliderSettings getSaturation() {
        return this.saturation;
    }

    public BooleanSetting getEnableTint() {
        return this.enableTint;
    }

    public SliderSettings getTintIntensity() {
        return this.tintIntensity;
    }

    public ColorSetting getTintColor() {
        return this.tintColor;
    }

    public BooleanSetting getEnableEdgeGlow() {
        return this.enableEdgeGlow;
    }

    public SliderSettings getEdgeGlowIntensity() {
        return this.edgeGlowIntensity;
    }
}


