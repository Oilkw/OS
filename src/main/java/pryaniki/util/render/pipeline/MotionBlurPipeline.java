

package pryaniki.util.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.GpuSampler;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.lwjgl.system.MemoryUtil;

public class MotionBlurPipeline {
    private static final Identifier PIPELINE_ID = Identifier.of((String)"pryaniki", (String)"pipeline/motion_blur");
    private static final Identifier VERTEX_SHADER = Identifier.of((String)"pryaniki", (String)"core/motion_blur");
    private static final Identifier FRAGMENT_SHADER = Identifier.of((String)"pryaniki", (String)"core/motion_blur");
    private static final BlendFunction REPLACE_BLEND = new BlendFunction(SourceFactor.ONE, DestFactor.ZERO, SourceFactor.ONE, DestFactor.ZERO);
    private static final RenderPipeline PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation(PIPELINE_ID).withVertexShader(VERTEX_SHADER).withFragmentShader(FRAGMENT_SHADER).withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES).withUniform("MotionBlurData", UniformType.UNIFORM_BUFFER).withSampler("CurrentSampler").withSampler("PrevSampler").withBlend(REPLACE_BLEND).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).build());
    private static final Vector4f COLOR_MODULATOR = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private static final Vector3f MODEL_OFFSET = new Vector3f(0.0f, 0.0f, 0.0f);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();
    private static final int BUFFER_SIZE = 32;
    private GpuBuffer uniformBuffer;
    private GpuBuffer dummyVertexBuffer;
    private ByteBuffer dataBuffer;
    private GpuTexture currentTexture;
    private GpuTextureView currentTextureView;
    private GpuTexture historyTexture;
    private GpuTextureView historyTextureView;
    private int lastWidth;
    private int lastHeight;
    private boolean initialized;

    private void ensureInitialized() {
        if (this.initialized) {
            return;
        }
        this.dataBuffer = MemoryUtil.memAlloc((int)32);
        ByteBuffer dummyData = MemoryUtil.memAlloc((int)4);
        dummyData.putInt(0);
        dummyData.flip();
        this.dummyVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:motion_blur_dummy_vertex", 32, dummyData);
        MemoryUtil.memFree((Buffer)dummyData);
        this.initialized = true;
    }

    private void ensureTextures(int width, int height) {
        if (this.currentTexture != null && this.historyTexture != null && width == this.lastWidth && height == this.lastHeight) {
            return;
        }
        this.destroyTextures();
        this.currentTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:motion_blur_current", 5, TextureFormat.RGBA8, width, height, 1, 1);
        this.currentTextureView = RenderSystem.getDevice().createTextureView(this.currentTexture);
        this.historyTexture = RenderSystem.getDevice().createTexture(() -> "minecraft:motion_blur_history", 5, TextureFormat.RGBA8, width, height, 1, 1);
        this.historyTextureView = RenderSystem.getDevice().createTextureView(this.historyTexture);
        this.lastWidth = width;
        this.lastHeight = height;
    }

    public void apply(Framebuffer framebuffer, float blendFactor, float tickDelta) {
        if (framebuffer == null || framebuffer.getColorAttachment() == null || framebuffer.getColorAttachmentView() == null) {
            return;
        }
        this.ensureInitialized();
        this.ensureTextures(framebuffer.textureWidth, framebuffer.textureHeight);
        this.prepareUniformData(framebuffer.textureWidth, framebuffer.textureHeight, blendFactor, tickDelta);
        int size = this.dataBuffer.remaining();
        if (this.uniformBuffer == null || this.uniformBuffer.size() < (long)size) {
            if (this.uniformBuffer != null) {
                this.uniformBuffer.close();
            }
            this.uniformBuffer = RenderSystem.getDevice().createBuffer(() -> "minecraft:motion_blur_uniform", 136, (long)size);
        }
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(framebuffer.getColorAttachment(), this.currentTexture, 0, 0, 0, 0, 0, framebuffer.textureWidth, framebuffer.textureHeight);
        encoder.writeToBuffer(this.uniformBuffer.slice(), this.dataBuffer);
        GpuBufferSlice dynamicTransforms = RenderSystem.getDynamicUniforms().write((Matrix4fc)RenderSystem.getModelViewMatrix(), (Vector4fc)COLOR_MODULATOR, (Vector3fc)MODEL_OFFSET, (Matrix4fc)TEXTURE_MATRIX);
        GpuSampler linearSampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
        try (RenderPass renderPass = encoder.createRenderPass(() -> "minecraft:motion_blur_pass", framebuffer.getColorAttachmentView(), OptionalInt.empty(), framebuffer.getDepthAttachmentView(), OptionalDouble.empty());){
            renderPass.setPipeline(PIPELINE);
            renderPass.setVertexBuffer(0, this.dummyVertexBuffer);
            renderPass.bindTexture("CurrentSampler", this.currentTextureView, linearSampler);
            renderPass.bindTexture("PrevSampler", this.historyTextureView, linearSampler);
            RenderSystem.bindDefaultUniforms((RenderPass)renderPass);
            renderPass.setUniform("DynamicTransforms", dynamicTransforms);
            renderPass.setUniform("MotionBlurData", this.uniformBuffer);
            renderPass.draw(0, 6);
        }
        encoder.copyTextureToTexture(framebuffer.getColorAttachment(), this.historyTexture, 0, 0, 0, 0, 0, framebuffer.textureWidth, framebuffer.textureHeight);
    }

    private void prepareUniformData(int width, int height, float blendFactor, float tickDelta) {
        this.dataBuffer.clear();
        this.dataBuffer.putFloat(width);
        this.dataBuffer.putFloat(height);
        this.dataBuffer.putFloat(blendFactor);
        this.dataBuffer.putFloat(tickDelta);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.putFloat(0.0f);
        this.dataBuffer.flip();
    }

    public void reset() {
        this.destroyTextures();
        this.lastWidth = 0;
        this.lastHeight = 0;
    }

    private void destroyTextures() {
        if (this.currentTextureView != null) {
            this.currentTextureView.close();
            this.currentTextureView = null;
        }
        if (this.currentTexture != null) {
            this.currentTexture.close();
            this.currentTexture = null;
        }
        if (this.historyTextureView != null) {
            this.historyTextureView.close();
            this.historyTextureView = null;
        }
        if (this.historyTexture != null) {
            this.historyTexture.close();
            this.historyTexture = null;
        }
    }

    public void close() {
        this.destroyTextures();
        if (this.uniformBuffer != null) {
            this.uniformBuffer.close();
            this.uniformBuffer = null;
        }
        if (this.dummyVertexBuffer != null) {
            this.dummyVertexBuffer.close();
            this.dummyVertexBuffer = null;
        }
        if (this.dataBuffer != null) {
            MemoryUtil.memFree((Buffer)this.dataBuffer);
            this.dataBuffer = null;
        }
        this.lastWidth = 0;
        this.lastHeight = 0;
        this.initialized = false;
    }
}


