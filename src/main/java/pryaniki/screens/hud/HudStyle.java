package pryaniki.screens.hud;

import pryaniki.modules.impl.render.Hud;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Font;

final class HudStyle {

    private static final int FALLBACK_BG  = 0x141717;
    private static final int OUTLINE_RGB  = 0x252836;
    private static final int BLUR_TINT    = 0x060810;

    static final float DEFAULT_RADIUS = 8.0f;

    private HudStyle() {
    }

    private static int withAlpha(int rgb, int alpha) {
        return (rgb & 0xFFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    private static int withHudOpacity(int alpha) {
        if (alpha <= 0) return 0;
        Hud hud = Hud.getInstance();
        if (hud == null) return Math.min(255, alpha);
        int opacity = Math.max(0, Math.min(255, (int) hud.opacity.getValue()));
        return Math.min(255, alpha) * opacity / 255;
    }

    /** Returns the raw RGB (no alpha) of the user-chosen background color. */
    private static int bgRgb() {
        Hud hud = Hud.getInstance();
        if (hud == null) return FALLBACK_BG;
        return hud.bgColor.getColorNoAlpha() & 0xFFFFFF;
    }

    static int text(int alpha) {
        return withAlpha(0xFFFFFF, alpha);
    }

    static int accent(int alpha) {
        return text(alpha);
    }

    static int bgOuter(int alpha) {
        alpha = withHudOpacity(alpha);
        return withAlpha(bgRgb(), alpha);
    }

    static void panel(float x, float y, float width, float height, float radius, int alpha) {
        alpha = withHudOpacity(alpha);
        if (alpha <= 0) return;

        int bg = bgRgb();


        int bgTopLeft     = withAlpha(bg, alpha * 150 / 255);
        int bgTopRight    = withAlpha(lighten(bg, 0x040709), alpha * 150 / 255);
        int bgBottomRight = withAlpha(bg, alpha * 150 / 255);
        int bgBottomLeft  = withAlpha(darken(bg, 0x040303), alpha * 150 / 255);

        int blurAlpha    = alpha * 80  / 255;
        int outlineAlpha = alpha * 150 / 255;

        Render2D.blur(x, y, width, height, 15.0f, radius, withAlpha(BLUR_TINT, blurAlpha));
        Render2D.gradientRect(x, y, width, height,
                new int[]{bgTopLeft, bgTopRight, bgBottomRight, bgBottomLeft}, radius);
        Render2D.outline(x, y, width, height, 1.0f, withAlpha(OUTLINE_RGB, outlineAlpha), radius);
    }

    /** Add a small offset to each channel without overflow. */
    private static int lighten(int rgb, int offset) {
        int r = Math.min(255, ((rgb >> 16) & 0xFF) + ((offset >> 16) & 0xFF));
        int g = Math.min(255, ((rgb >>  8) & 0xFF) + ((offset >>  8) & 0xFF));
        int b = Math.min(255, ( rgb        & 0xFF) + ( offset        & 0xFF));
        return r << 16 | g << 8 | b;
    }

    /** Subtract a small offset from each channel without underflow. */
    private static int darken(int rgb, int offset) {
        int r = Math.max(0, ((rgb >> 16) & 0xFF) - ((offset >> 16) & 0xFF));
        int g = Math.max(0, ((rgb >>  8) & 0xFF) - ((offset >>  8) & 0xFF));
        int b = Math.max(0, ( rgb        & 0xFF) - ( offset        & 0xFF));
        return r << 16 | g << 8 | b;
    }

    /**
     * Draws text with proper underscore support.
     * '_' is rendered as a small rect since most custom fonts lack this glyph.
     */
    static void drawWithUnderscore(Font font, String text, float x, float y, float size, int color) {
        if (text == null || text.isEmpty()) return;
        if (!text.contains("_")) {
            font.draw(text, x, y, size, color);
            return;
        }
        float curX = x;
        float charH  = font.getHeight(size);
        float underW = font.getWidth("i", size) * 1.1f;
        float underH = Math.max(0.5f, size * 0.09f);
        float underY = y + charH - underH - 0.5f;
        StringBuilder seg = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '_') {
                if (seg.length() > 0) {
                    font.draw(seg.toString(), curX, y, size, color);
                    curX += font.getWidth(seg.toString(), size);
                    seg.setLength(0);
                }
                Render2D.rect(curX, underY, underW, underH, color);
                curX += underW;
            } else {
                seg.append(c);
            }
        }
        if (seg.length() > 0) font.draw(seg.toString(), curX, y, size, color);
    }

    /** Returns the width of text accounting for underscore rendering. */
    static float widthWithUnderscore(Font font, String text, float size) {
        if (text == null || text.isEmpty()) return 0f;
        if (!text.contains("_")) return font.getWidth(text, size);
        float underW = font.getWidth("i", size) * 1.1f;
        float total = 0f;
        StringBuilder seg = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '_') {
                if (seg.length() > 0) { total += font.getWidth(seg.toString(), size); seg.setLength(0); }
                total += underW;
            } else {
                seg.append(c);
            }
        }
        if (seg.length() > 0) total += font.getWidth(seg.toString(), size);
        return total;
    }
}
