package pryaniki.modules.impl.render.wings;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import pryaniki.modules.impl.render.Wings;
import pryaniki.modules.impl.render.Hud;
import pryaniki.util.render.сliemtpipeline.ClientPipelines;

public class WingsFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    
    public WingsFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    public void render(MatrixStack matrixStack, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Wings wings = Wings.getInstance();
        if (wings == null || !wings.isState()) {
            return;
        }
        if (mc.player == null) {
            return;
        }
        if (mc.options.getPerspective().isFirstPerson()) {
            return;
        }
        if (!this.isLocalPlayer(state, mc)) {
            return;
        }
        
        matrixStack.push();
        ((PlayerEntityModel)this.getContextModel()).body.applyTransform(matrixStack);
        
        float animValue = (float)Wings.animationWings.getOutput().doubleValue();
        float wingAngle = animValue * 0.5f;
        
        matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(wingAngle * 30.0f));
        matrixStack.translate(0.0f, -0.3f, 0.15f);
        
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        this.renderWings(matrixStack, immediate, wings, light);
        immediate.draw();
        matrixStack.pop();
    }

    private boolean isLocalPlayer(PlayerEntityRenderState state, MinecraftClient mc) {
        try {
            if (state.id == mc.player.getId()) {
                return true;
            }
        }
        catch (Exception exception) {
            
        }
        try {
            if (state.playerName != null && mc.player.getName() != null) {
                return state.playerName.getString().equals(mc.player.getName().getString());
            }
        }
        catch (Exception exception) {
            
        }
        return false;
    }

    private void renderWings(MatrixStack stack, VertexConsumerProvider provider, Wings wings, int light) {

        Identifier textureId = wings.getMode();
        VertexConsumer consumer = provider.getBuffer(ClientPipelines.getWingsRenderLayer(textureId));
        
        stack.push();
        this.renderWingSide(stack, consumer, textureId, light, true);
        stack.pop();
        
        stack.push();
        this.renderWingSide(stack, consumer, textureId, light, false);
        stack.pop();
    }

    private void renderWingSide(MatrixStack stack, VertexConsumer consumer, Identifier texture, int light, boolean isLeft) {
        float wingWidth = 2.3f;
        float wingHeight = 2.5f;
        
        if (isLeft) {
            stack.translate(-0.7f, 0.0f, 0.2f);
        } else {
            stack.translate(0.7f, 0.0f, 0.2f);
            stack.scale(-1.0f, 1.0f, 1.0f);
        }
        
        Matrix4f matrix = stack.peek().getPositionMatrix();
        
        float x1 = 0.0f;
        float x2 = wingWidth;
        float y1 = 0.0f;
        float y2 = wingHeight;
        float z = 0.0f;
        
        float u1 = 0.0f;
        float u2 = 1.0f;
        float v1 = 0.0f;
        float v2 = 1.0f;
        
        int color = 0xFFFFFFFF;
        
        consumer.vertex(matrix, x1, y1, z).color(color).texture(u1, v1).light(light);
        consumer.vertex(matrix, x1, y2, z).color(color).texture(u1, v2).light(light);
        consumer.vertex(matrix, x2, y2, z).color(color).texture(u2, v2).light(light);
        consumer.vertex(matrix, x2, y1, z).color(color).texture(u2, v1).light(light);
    }
}
