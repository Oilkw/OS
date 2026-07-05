

package pryaniki.util.render.fakeplayer;

import com.mojang.blaze3d.opengl.GlStateManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import pryaniki.IMinecraft;
import pryaniki.modules.impl.player.FreeCam;
import pryaniki.util.ColorUtil;
import pryaniki.util.render.сliemtpipeline.ClientPipelines;

public final class FakePlayerRenderer
implements IMinecraft {
    private static final float HEAD_SIZE = 0.5f;
    private static final float BODY_WIDTH = 0.5f;
    private static final float BODY_HEIGHT = 0.75f;
    private static final float BODY_DEPTH = 0.25f;
    private static final float ARM_WIDTH = 0.25f;
    private static final float ARM_HEIGHT = 0.75f;
    private static final float LEG_HEIGHT = 0.75f;
    private static final float MODEL_CENTER_Y = 1.125f;
    private static int currentAlpha = 255;

    public static void render(Vec3d position, float alpha) {
        if (FakePlayerRenderer.mc.player == null || alpha <= 0.001f) {
            return;
        }
        currentAlpha = (int)(Math.min(1.0f, Math.max(0.0f, alpha)) * 255.0f);
        Vec3d camPos = FakePlayerRenderer.mc.gameRenderer.getCamera().getCameraPos();
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        MatrixStack stack = new MatrixStack();
        GlStateManager._disableCull();
        GlStateManager._enableBlend();
        GlStateManager._blendFuncSeparate((int)770, (int)771, (int)1, (int)0);
        stack.push();
        stack.translate(position.x - camPos.x, position.y - camPos.y, position.z - camPos.z);
        FakePlayerRenderer.renderPlayerModel(stack, immediate);
        stack.pop();
        immediate.draw();
        GlStateManager._disableBlend();
        GlStateManager._enableCull();
    }

    private static void renderPlayerModel(MatrixStack stack, VertexConsumerProvider.Immediate immediate) {
        Box leftLeg = new Box(-0.25, 0.0, -0.125, 0.0, 0.75, 0.125);
        Box rightLeg = new Box(0.0, 0.0, -0.125, 0.25, 0.75, 0.125);
        Box body = new Box(-0.25, 0.75, -0.125, 0.25, 1.5, 0.125);
        Box head = new Box(-0.25, 1.5, -0.25, 0.25, 2.0, 0.25);
        Box leftArm = new Box(-0.5, 0.75, -0.125, -0.25, 1.5, 0.125);
        Box rightArm = new Box(0.25, 0.75, -0.125, 0.5, 1.5, 0.125);
        Box[] bodyParts = new Box[]{leftLeg, rightLeg, body, head, leftArm, rightArm};
        VertexConsumer consumer = immediate.getBuffer(ClientPipelines.CRYSTAL_FILLED);
        Matrix4f matrix = stack.peek().getPositionMatrix();
        float centerX = 0.0f;
        float centerY = 1.125f;
        float centerZ = 0.0f;
        float maxDist = 1.0f;
        for (Box part : bodyParts) {
            FakePlayerRenderer.drawBoxWithVignette(matrix, consumer, part, centerX, centerY, centerZ, maxDist);
        }
    }

    private static void drawBoxWithVignette(Matrix4f matrix, VertexConsumer consumer, Box box, float centerX, float centerY, float centerZ, float maxDist) {
        float x1 = (float)box.minX;
        float y1 = (float)box.minY;
        float z1 = (float)box.minZ;
        float x2 = (float)box.maxX;
        float y2 = (float)box.maxY;
        float z2 = (float)box.maxZ;
        FakePlayerRenderer.drawQuadVignette(matrix, consumer, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, centerX, centerY, centerZ, maxDist);
        FakePlayerRenderer.drawQuadVignette(matrix, consumer, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, centerX, centerY, centerZ, maxDist);
        FakePlayerRenderer.drawQuadVignette(matrix, consumer, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, centerX, centerY, centerZ, maxDist);
        FakePlayerRenderer.drawQuadVignette(matrix, consumer, x2, y1, z2, x2, y2, z2, x1, y2, z2, x1, y1, z2, centerX, centerY, centerZ, maxDist);
        FakePlayerRenderer.drawQuadVignette(matrix, consumer, x1, y1, z2, x1, y2, z2, x1, y2, z1, x1, y1, z1, centerX, centerY, centerZ, maxDist);
        FakePlayerRenderer.drawQuadVignette(matrix, consumer, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, centerX, centerY, centerZ, maxDist);
    }

    private static void drawQuadVignette(Matrix4f matrix, VertexConsumer consumer, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3, float x4, float y4, float z4, float centerX, float centerY, float centerZ, float maxDist) {
        consumer.vertex((Matrix4fc)matrix, x1, y1, z1).color(FakePlayerRenderer.getVignetteColor(x1, y1, z1, centerX, centerY, centerZ, maxDist));
        consumer.vertex((Matrix4fc)matrix, x2, y2, z2).color(FakePlayerRenderer.getVignetteColor(x2, y2, z2, centerX, centerY, centerZ, maxDist));
        consumer.vertex((Matrix4fc)matrix, x3, y3, z3).color(FakePlayerRenderer.getVignetteColor(x3, y3, z3, centerX, centerY, centerZ, maxDist));
        consumer.vertex((Matrix4fc)matrix, x4, y4, z4).color(FakePlayerRenderer.getVignetteColor(x4, y4, z4, centerX, centerY, centerZ, maxDist));
    }

    private static int getVignetteColor(float x, float y, float z, float centerX, float centerY, float centerZ, float maxDist) {
        float modelHalfWidth = 0.7f;
        float modelHalfHeight = 1.0f;
        float modelHalfDepth = 1.0f;
        float dx = Math.abs(x - centerX) / modelHalfWidth;
        float dy = Math.abs(y - centerY) / modelHalfHeight;
        float dz = Math.abs(z - centerZ) / modelHalfDepth;
        float t = Math.max(Math.max(dx, dy), dz);
        t = Math.min(1.0f, t);
        float colorIntensity = 0.6f;
        FreeCam freeCam = new FreeCam();
        int clientColor = freeCam.fakeplayer.getColor();
        int white = ColorUtil.rgba(255, 255, 255, currentAlpha);
        return ColorUtil.interpolateColor(white, clientColor, t *= colorIntensity);
    }

    public static void renderFromBox(Box playerBox, float alpha) {
        double centerX = (playerBox.minX + playerBox.maxX) / 2.0;
        double bottomY = playerBox.minY;
        double centerZ = (playerBox.minZ + playerBox.maxZ) / 2.0;
        FakePlayerRenderer.render(new Vec3d(centerX, bottomY, centerZ), alpha);
    }

    private FakePlayerRenderer() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}


