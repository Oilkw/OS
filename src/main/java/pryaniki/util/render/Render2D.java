

package pryaniki.util.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.Window;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import pryaniki.Initialization;
import pryaniki.util.render.pipeline.Arc2D;
import pryaniki.util.render.pipeline.ArcOutline2D;

public class Render2D {
    private static boolean inOverlayMode = false;
    private static boolean savedDepthTest = false;
    private static boolean savedDepthMask = false;
    private static boolean savedBlend = false;
    private static final Identifier BACKGROUND_TEXTURE = Identifier.of((String)"pryaniki", (String)"textures/menu/backmenu.png");
    private static final int[] SOLID_COLORS_9 = new int[9];
    private static final int[] SOLID_COLORS_8 = new int[8];
    private static final int[] GRADIENT_COLORS_9 = new int[9];
    private static final float[] RECT_RADII = new float[4];
    private static final float[] OUTLINE_THICKNESSES = new float[8];
    private static final float[] OUTLINE_RADII = new float[4];
    private static final int[] TEXTURE_COLORS_4 = new int[4];
    private static final int[] FRAMEBUFFER_COLORS_4 = new int[4];
    private static final float[] BLUR_RADII = new float[4];
    private static final float[] TEXTURE_RADII = new float[4];
    private static final float[] GLOW_RADII = new float[4];
    private static final List<Runnable> OVERRIDE_TASKS = new ArrayList<Runnable>();
    private static final float Z_OVERRIDE = 0.0f;
    private static final float FIXED_GUI_SCALE = 2.0f;

    public static int getFixedScaledWidth() {
        Window window = MinecraftClient.getInstance().getWindow();
        return (int)Math.ceil((double)window.getFramebufferWidth() / 2.0);
    }

    public static int getFixedScaledHeight() {
        Window window = MinecraftClient.getInstance().getWindow();
        return (int)Math.ceil((double)window.getFramebufferHeight() / 2.0);
    }

    public static float getFixedGuiScale() {
        return 2.0f;
    }

    public static float getScaleMultiplier() {
        MinecraftClient client = MinecraftClient.getInstance();
        float currentScale = client.getWindow().getScaleFactor();
        return 2.0f / currentScale;
    }

    public static void beginOverlay() {
        inOverlayMode = true;
        savedDepthTest = GL11.glIsEnabled((int)2929);
        savedDepthMask = GL11.glGetBoolean((int)2930);
        savedBlend = GL11.glIsEnabled((int)3042);
        GL11.glDisable((int)2929);
        GL11.glDepthMask((boolean)false);
        GL11.glEnable((int)3042);
        GL14.glBlendFuncSeparate((int)770, (int)771, (int)1, (int)771);
    }

    public static void endOverlay() {
        if (savedDepthMask) {
            GL11.glDepthMask((boolean)true);
        }
        if (savedDepthTest) {
            GL11.glEnable((int)2929);
        } else {
            GL11.glDisable((int)2929);
        }
        if (!savedBlend) {
            GL11.glDisable((int)3042);
        }
        inOverlayMode = false;
    }

    public static void clearDepth() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getFramebuffer() != null) {
            GL11.glClear((int)256);
        }
    }

    public static void enableBlend() {
        GL11.glEnable((int)3042);
        GL14.glBlendFuncSeparate((int)770, (int)771, (int)1, (int)771);
    }

    public static void disableBlend() {
        GL11.glDisable((int)3042);
    }

    public static void enableDepthTest() {
        GL11.glEnable((int)2929);
    }

    public static void disableDepthTest() {
        GL11.glDisable((int)2929);
    }

    public static void depthMask(boolean mask) {
        GL11.glDepthMask((boolean)mask);
    }

    public static void backgroundImage(float opacity) {
        Render2D.backgroundImage(opacity, 1.0f);
    }

    public static void backgroundImage(float opacity, float zoom) {
        int screenWidth = Render2D.getFixedScaledWidth();
        int screenHeight = Render2D.getFixedScaledHeight();
        float zoomedWidth = (float)screenWidth * zoom;
        float zoomedHeight = (float)screenHeight * zoom;
        float offsetX = ((float)screenWidth - zoomedWidth) / 2.0f;
        float offsetY = ((float)screenHeight - zoomedHeight) / 2.0f;
        int alpha = (int)(opacity * 255.0f);
        int color = alpha << 24 | 0xFFFFFF;
        Render2D.texture(BACKGROUND_TEXTURE, offsetX, offsetY, zoomedWidth, zoomedHeight, color);
    }

    public static void backgroundImage(float x, float y, float width, float height, float opacity) {
        int alpha = (int)(opacity * 255.0f);
        int color = alpha << 24 | 0xFFFFFF;
        Render2D.texture(BACKGROUND_TEXTURE, x, y, width, height, color);
    }

    public static void rect(float x, float y, float width, float height, int color) {
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, solid9(color), radii(0.0f));
    }

    public static void rect(float x, float y, float width, float height, int color, float radius) {
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, solid9(color), radii(radius));
    }

    public static void rect(float x, float y, float width, float height, int color, float topLeft, float topRight, float bottomRight, float bottomLeft) {
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, solid9(color), radii(topLeft, topRight, bottomRight, bottomLeft));
    }

    public static void gradientRect(float x, float y, float width, float height, int[] colors, float radius) {
        if (shouldSkip(width, height, colors)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, colors, radii(radius));
    }

    public static void gradientRect(float x, float y, float width, float height, int[] colors, float topLeft, float topRight, float bottomRight, float bottomLeft) {
        if (shouldSkip(width, height, colors)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, colors, radii(topLeft, topRight, bottomRight, bottomLeft));
    }

    public static void gradientRect9(float x, float y, float width, float height, int topLeft, int topCenter, int topRight, int leftCenter, int center, int rightCenter, int bottomLeft, int bottomCenter, int bottomRight, float radius) {
        int[] colors = gradient9(topLeft, topCenter, topRight, leftCenter, center, rightCenter, bottomLeft, bottomCenter, bottomRight);
        if (shouldSkip(width, height, colors)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, colors, radii(radius));
    }

    public static void gradientRect9(float x, float y, float width, float height, int[] colors9, float radius) {
        if (shouldSkip(width, height, colors9)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, colors9, radii(radius));
    }

    public static void gradientRect9(float x, float y, float width, float height, int[] colors9, float topLeft, float topRight, float bottomRight, float bottomLeft) {
        if (shouldSkip(width, height, colors9)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, colors9, radii(topLeft, topRight, bottomRight, bottomLeft));
    }

    public static void gradientRect9(float x, float y, float width, float height, int topLeft, int topCenter, int topRight, int leftCenter, int center, int rightCenter, int bottomLeft, int bottomCenter, int bottomRight, float radius, float innerBlur) {
        int[] colors = gradient9(topLeft, topCenter, topRight, leftCenter, center, rightCenter, bottomLeft, bottomCenter, bottomRight);
        if (shouldSkip(width, height, colors)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, colors, radii(radius), innerBlur);
    }

    public static void gradientRect9(float x, float y, float width, float height, int[] colors9, float radius, float innerBlur) {
        if (shouldSkip(width, height, colors9)) return;
        Initialization.getInstance().getManager().getRenderCore().getRectPipeline().drawRect(x, y, width, height, colors9, radii(radius), innerBlur);
    }

    public static void outline(float x, float y, float width, float height, float thickness, int color) {
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getOutlinePipeline().drawOutline(x, y, width, height, solid8(color), thicknesses(thickness), outlineRadii(0.0f), 1.0f);
    }

    public static void outline(float x, float y, float width, float height, float thickness, int color, float radius) {
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getOutlinePipeline().drawOutline(x, y, width, height, solid8(color), thicknesses(thickness), outlineRadii(radius), 1.0f);
    }

    public static void outline(float x, float y, float width, float height, float thickness, int color, float topLeft, float topRight, float bottomRight, float bottomLeft) {
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getOutlinePipeline().drawOutline(x, y, width, height, solid8(color), thicknesses(thickness), outlineRadii(topLeft, topRight, bottomRight, bottomLeft), 1.0f);
    }

    public static void gradientOutline(float x, float y, float width, float height, float thickness, int[] colors, float radius) {
        if (shouldSkip(width, height, colors)) return;
        Initialization.getInstance().getManager().getRenderCore().getOutlinePipeline().drawOutline(x, y, width, height, colors, thicknesses(thickness), outlineRadii(radius), 1.0f);
    }

    private static boolean shouldSkip(float width, float height, int color) {
        return width <= 0.0f || height <= 0.0f || ((color >>> 24) == 0);
    }

    private static boolean shouldSkipDimensions(float width, float height) {
        return width <= 0.0f || height <= 0.0f;
    }

    private static boolean shouldSkip(float width, float height, int[] colors) {
        if (width <= 0.0f || height <= 0.0f || colors == null || colors.length == 0) {
            return true;
        }
        for (int color : colors) {
            if ((color >>> 24) != 0) {
                return false;
            }
        }
        return true;
    }

    private static int[] solid9(int color) {
        for (int i = 0; i < SOLID_COLORS_9.length; i++) {
            SOLID_COLORS_9[i] = color;
        }
        return SOLID_COLORS_9;
    }

    private static int[] solid8(int color) {
        for (int i = 0; i < SOLID_COLORS_8.length; i++) {
            SOLID_COLORS_8[i] = color;
        }
        return SOLID_COLORS_8;
    }

    private static int[] gradient9(int topLeft, int topCenter, int topRight, int leftCenter, int center, int rightCenter, int bottomLeft, int bottomCenter, int bottomRight) {
        GRADIENT_COLORS_9[0] = topLeft;
        GRADIENT_COLORS_9[1] = topCenter;
        GRADIENT_COLORS_9[2] = topRight;
        GRADIENT_COLORS_9[3] = leftCenter;
        GRADIENT_COLORS_9[4] = center;
        GRADIENT_COLORS_9[5] = rightCenter;
        GRADIENT_COLORS_9[6] = bottomLeft;
        GRADIENT_COLORS_9[7] = bottomCenter;
        GRADIENT_COLORS_9[8] = bottomRight;
        return GRADIENT_COLORS_9;
    }

    private static float[] radii(float radius) {
        return radii(radius, radius, radius, radius);
    }

    private static float[] radii(float topLeft, float topRight, float bottomRight, float bottomLeft) {
        RECT_RADII[0] = topLeft;
        RECT_RADII[1] = topRight;
        RECT_RADII[2] = bottomRight;
        RECT_RADII[3] = bottomLeft;
        return RECT_RADII;
    }

    private static float[] thicknesses(float thickness) {
        for (int i = 0; i < OUTLINE_THICKNESSES.length; i++) {
            OUTLINE_THICKNESSES[i] = thickness;
        }
        return OUTLINE_THICKNESSES;
    }

    private static float[] outlineRadii(float radius) {
        return outlineRadii(radius, radius, radius, radius);
    }

    private static float[] outlineRadii(float topLeft, float topRight, float bottomRight, float bottomLeft) {
        OUTLINE_RADII[0] = topLeft;
        OUTLINE_RADII[1] = topRight;
        OUTLINE_RADII[2] = bottomRight;
        OUTLINE_RADII[3] = bottomLeft;
        return OUTLINE_RADII;
    }

    private static int[] textureColors(int color) {
        for (int i = 0; i < TEXTURE_COLORS_4.length; i++) {
            TEXTURE_COLORS_4[i] = color;
        }
        return TEXTURE_COLORS_4;
    }

    private static int[] framebufferColors(int color) {
        for (int i = 0; i < FRAMEBUFFER_COLORS_4.length; i++) {
            FRAMEBUFFER_COLORS_4[i] = color;
        }
        return FRAMEBUFFER_COLORS_4;
    }

    private static float[] blurRadii(float radius) {
        return blurRadii(radius, radius, radius, radius);
    }

    private static float[] blurRadii(float topLeft, float topRight, float bottomRight, float bottomLeft) {
        BLUR_RADII[0] = topLeft;
        BLUR_RADII[1] = topRight;
        BLUR_RADII[2] = bottomRight;
        BLUR_RADII[3] = bottomLeft;
        return BLUR_RADII;
    }

    private static float[] textureRadii(float radius) {
        for (int i = 0; i < TEXTURE_RADII.length; i++) {
            TEXTURE_RADII[i] = radius;
        }
        return TEXTURE_RADII;
    }

    private static float[] glowRadii(float radius) {
        return glowRadii(radius, radius, radius, radius);
    }

    private static float[] glowRadii(float topLeft, float topRight, float bottomRight, float bottomLeft) {
        GLOW_RADII[0] = topLeft;
        GLOW_RADII[1] = topRight;
        GLOW_RADII[2] = bottomRight;
        GLOW_RADII[3] = bottomLeft;
        return GLOW_RADII;
    }

    public static void blur(float x, float y, float width, float height, float blurRadius, int tintColor) {
        if (shouldSkipDimensions(width, height)) return;
        Initialization.getInstance().getManager().getRenderCore().getBlurPipeline().drawBlur(x, y, width, height, blurRadius, blurRadii(0.0f), tintColor);
    }

    public static void blur(float x, float y, float width, float height, float blurRadius, float cornerRadius, int tintColor) {
        if (shouldSkipDimensions(width, height)) return;
        Initialization.getInstance().getManager().getRenderCore().getBlurPipeline().drawBlur(x, y, width, height, blurRadius, blurRadii(cornerRadius), tintColor);
    }

    public static void blur(float x, float y, float width, float height, float blurRadius, float topLeft, float topRight, float bottomRight, float bottomLeft, int tintColor) {
        if (shouldSkipDimensions(width, height)) return;
        Initialization.getInstance().getManager().getRenderCore().getBlurPipeline().drawBlur(x, y, width, height, blurRadius, blurRadii(topLeft, topRight, bottomRight, bottomLeft), tintColor);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, int color) {
        Render2D.texture(id, x, y, width, height, 0.0f, 0.0f, 1.0f, 1.0f, color, 1.0f, 0.0f);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float smoothness, int color) {
        Render2D.texture(id, x, y, width, height, 0.0f, 0.0f, 1.0f, 1.0f, color, smoothness, 0.0f);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float smoothness, float radius, int color) {
        Render2D.texture(id, x, y, width, height, 0.0f, 0.0f, 1.0f, 1.0f, color, smoothness, radius);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int color) {
        Render2D.texture(id, x, y, width, height, u0, v0, u1, v1, color, 1.0f, 0.0f);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int color, float radius) {
        Render2D.texture(id, x, y, width, height, u0, v0, u1, v1, color, 1.0f, radius);
    }

    public static void texture(Identifier id, float x, float y, float width, float height, float u0, float v0, float u1, float v1, int color, float smoothness, float radius) {
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getTexturePipeline().drawTexture(id, x, y, width, height, u0, v0, u1, v1, textureColors(color), textureRadii(radius), smoothness);
    }

    public static void drawTexture(DrawContext context, Identifier id, float x, float y, float width, float height, float u, float v, float regionWidth, float regionHeight, float textureWidth, float textureHeight, int color) {
        float u0 = u / textureWidth;
        float v0 = v / textureHeight;
        float u1 = (u + regionWidth) / textureWidth;
        float v1 = (v + regionHeight) / textureHeight;
        Render2D.texture(id, x, y, width, height, u0, v0, u1, v1, color, 1.0f, 0.0f);
    }

    public static void drawTexture(DrawContext context, Identifier id, float x, float y, float width, float height, float u, float v, float regionWidth, float regionHeight, float textureWidth, float textureHeight, int color, float radius) {
        float u0 = u / textureWidth;
        float v0 = v / textureHeight;
        float u1 = (u + regionWidth) / textureWidth;
        float v1 = (v + regionHeight) / textureHeight;
        Render2D.texture(id, x, y, width, height, u0, v0, u1, v1, color, 1.0f, radius);
    }

    public static void drawSprite(Sprite sprite, float x, float y, float width, float height, int color) {
        Render2D.drawSprite(sprite, x, y, width, height, color, true);
    }

    public static void drawSprite(Sprite sprite, float x, float y, float width, float height, int color, boolean pixelPerfect) {
        if (sprite == null || width == 0.0f || height == 0.0f) {
            return;
        }
        float smoothness = pixelPerfect ? 1.0f : 0.0f;
        Render2D.texture(sprite.getAtlasId(), x, y, width, height, sprite.getMinU(), sprite.getMinV(), sprite.getMaxU(), sprite.getMaxV(), color, smoothness, 0.0f);
    }

    public static void drawSpriteSmooth(Sprite sprite, float x, float y, float width, float height, int color) {
        Render2D.drawSprite(sprite, x, y, width, height, color, false);
    }

    public static void drawFramebufferTexture(int textureId, float x, float y, float width, float height, float r, float g, float b, float a) {
        int color = (int)(a * 255.0f) << 24 | (int)(r * 255.0f) << 16 | (int)(g * 255.0f) << 8 | (int)(b * 255.0f);
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getTexturePipeline().drawFramebufferTexture(textureId, x, y, width, height, framebufferColors(color), textureRadii(0.0f), a);
    }

    public static void glowOutline(float x, float y, float width, float height, float thickness, int color, float radius, float progress, float baseAlpha) {
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getGlowOutlinePipeline().drawGlowOutline(x, y, width, height, color, thickness, glowRadii(radius), progress, baseAlpha);
    }

    public static void glowOutline(float x, float y, float width, float height, float thickness, int color, float topLeft, float topRight, float bottomRight, float bottomLeft, float progress, float baseAlpha) {
        if (shouldSkip(width, height, color)) return;
        Initialization.getInstance().getManager().getRenderCore().getGlowOutlinePipeline().drawGlowOutline(x, y, width, height, color, thickness, glowRadii(topLeft, topRight, bottomRight, bottomLeft), progress, baseAlpha);
    }

    public static Matrix4f createProjection() {
        int width = Render2D.getFixedScaledWidth();
        int height = Render2D.getFixedScaledHeight();
        return new Matrix4f().ortho(0.0f, (float)width, (float)height, 0.0f, -1000.0f, 1000.0f);
    }

    public static void arc(DrawContext context, float x, float y, float size, float thickness, float degree, float rotation, int color, boolean overrideContext) {
        Render2D.arc(Render2D.createProjection(), x, y, size, thickness, degree, rotation, color, overrideContext);
    }

    public static void arc(DrawContext context, float x, float y, float size, float thickness, float degree, float rotation, boolean overrideContext, int ... colors) {
        Render2D.arc(Render2D.createProjection(), x, y, size, thickness, degree, rotation, overrideContext, colors);
    }

    public static void arc(Matrix4f matrix, float x, float y, float size, float thickness, float degree, float rotation, int color, boolean overrideContext) {
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> Arc2D.draw(matrix, x, y, size, thickness, degree, rotation, 0.0f, color));
            return;
        }
        Arc2D.draw(matrix, x, y, size, thickness, degree, rotation, 0.0f, color);
    }

    public static void arc(Matrix4f matrix, float x, float y, float size, float thickness, float degree, float rotation, boolean overrideContext, int ... colors) {
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> Arc2D.draw(matrix, x, y, size, thickness, degree, rotation, 0.0f, colors));
            return;
        }
        Arc2D.draw(matrix, x, y, size, thickness, degree, rotation, 0.0f, colors);
    }

    public static void arc(float x, float y, float size, float thickness, float degree, float rotation, int color) {
        Arc2D.draw(Render2D.createProjection(), x, y, size, thickness, degree, rotation, 0.0f, color);
    }

    public static void arc(float x, float y, float size, float thickness, float degree, float rotation, int ... colors) {
        Arc2D.draw(Render2D.createProjection(), x, y, size, thickness, degree, rotation, 0.0f, colors);
    }

    public static void arcOutline(float x, float y, float size, float arcThickness, float degree, float rotation, float outlineThickness, int fillColor, int outlineColor) {
        ArcOutline2D.draw(Render2D.createProjection(), x, y, size, arcThickness, degree, rotation, outlineThickness, fillColor, outlineColor, 0.0f);
    }

    public static void arcOutline(DrawContext context, float x, float y, float size, float arcThickness, float degree, float rotation, float outlineThickness, int fillColor, int outlineColor, boolean overrideContext) {
        Matrix4f matrix = Render2D.createProjection();
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> ArcOutline2D.draw(matrix, x, y, size, arcThickness, degree, rotation, outlineThickness, fillColor, outlineColor, 0.0f));
            return;
        }
        ArcOutline2D.draw(matrix, x, y, size, arcThickness, degree, rotation, outlineThickness, fillColor, outlineColor, 0.0f);
    }

    public static void arcOutline(Matrix4f matrix, float x, float y, float size, float arcThickness, float degree, float rotation, float outlineThickness, int fillColor, int outlineColor) {
        ArcOutline2D.draw(matrix, x, y, size, arcThickness, degree, rotation, outlineThickness, fillColor, outlineColor, 0.0f);
    }

    public static void flushOverrideTasks() {
        for (Runnable task : OVERRIDE_TASKS) {
            task.run();
        }
        OVERRIDE_TASKS.clear();
    }

    public static boolean isInOverlayMode() {
        return inOverlayMode;
    }

    public static void cleanup() {
        OVERRIDE_TASKS.clear();
        Arc2D.shutdown();
        ArcOutline2D.shutdown();
    }
}
