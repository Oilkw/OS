package pryaniki.screens.clickgui;

import pryaniki.util.ColorUtil;

public final class ClickGuiStyle {

    private static final int THEME_NO_ALPHA = 0xFF141717;
    private static final int THEME_ALPHA = 220;

    private ClickGuiStyle() {
    }

    public static int themeNoAlpha() {
        return THEME_NO_ALPHA;
    }

    public static int themeAlpha() {
        return THEME_ALPHA;
    }

    public static int panelOutline(float animAlpha, int baseAlpha) {
        int a = clampAlpha(Math.round(baseAlpha * animAlpha));
        int outlineNoAlpha = ColorUtil.lerpColor(0xFF5A5A60, THEME_NO_ALPHA, 0.14f);
        return ColorUtil.applyAlpha(outlineNoAlpha, a);
    }

    public static int panelOuterFill(float animAlpha, int baseAlpha) {
        int a = clampAlpha(Math.round(baseAlpha * animAlpha) * THEME_ALPHA / 255);
        int outerNoAlpha = ColorUtil.lerpColor(0xFF2A2931, THEME_NO_ALPHA, 0.40f);
        outerNoAlpha = ColorUtil.lerpColor(outerNoAlpha, 0xFF000000, 0.10f);
        return ColorUtil.applyAlpha(outerNoAlpha, a);
    }

    public static int panelInnerTop(float animAlpha, int baseAlpha) {
        int a = clampAlpha(Math.round(baseAlpha * animAlpha) * THEME_ALPHA / 255);
        int innerNoAlpha = ColorUtil.lerpColor(0xFF1F1E25, THEME_NO_ALPHA, 0.45f);
        int topNoAlpha = ColorUtil.lerpColor(innerNoAlpha, 0xFFFFFFFF, 0.05f);
        return ColorUtil.applyAlpha(topNoAlpha, a);
    }

    public static int panelInnerBottom(float animAlpha, int baseAlpha) {
        int a = clampAlpha(Math.round(baseAlpha * animAlpha) * THEME_ALPHA / 255);
        int innerNoAlpha = ColorUtil.lerpColor(0xFF1F1E25, THEME_NO_ALPHA, 0.45f);
        int bottomNoAlpha = ColorUtil.lerpColor(innerNoAlpha, 0xFF000000, 0.07f);
        return ColorUtil.applyAlpha(bottomNoAlpha, a);
    }

    public static int separator(float animAlpha, int baseAlpha) {
        int a = clampAlpha(Math.round(baseAlpha * animAlpha));
        int sepNoAlpha = ColorUtil.lerpColor(0xFF2C2C2F, THEME_NO_ALPHA, 0.22f);
        return ColorUtil.applyAlpha(sepNoAlpha, a);
    }

    public static int itemFill(boolean hovered, float animAlpha, int baseAlpha) {
        int a = clampAlpha(Math.round(baseAlpha * animAlpha) * THEME_ALPHA / 255);
        int baseNoAlpha = ColorUtil.lerpColor(0xFF24242A, THEME_NO_ALPHA, 0.38f);
        int fillNoAlpha = hovered
                ? ColorUtil.lerpColor(baseNoAlpha, 0xFFFFFFFF, 0.05f)
                : ColorUtil.lerpColor(baseNoAlpha, 0xFF000000, 0.02f);
        return ColorUtil.applyAlpha(fillNoAlpha, a);
    }

    public static int itemOutline(boolean hovered, float animAlpha, int baseAlpha) {
        int a = clampAlpha(Math.round(baseAlpha * animAlpha));
        int outlineNoAlpha = ColorUtil.lerpColor(0xFF6A6A72, THEME_NO_ALPHA, hovered ? 0.22f : 0.14f);
        return ColorUtil.applyAlpha(outlineNoAlpha, a);
    }

    public static int accent(float animAlpha, int baseAlpha) {
        int a = clampAlpha(Math.round(baseAlpha * animAlpha));
        int accentNoAlpha = ColorUtil.lerpColor(THEME_NO_ALPHA, 0xFFFFFFFF, 0.22f);
        return ColorUtil.applyAlpha(accentNoAlpha, a);
    }

    private static int clampAlpha(int a) {
        return Math.max(0, Math.min(255, a));
    }
}
