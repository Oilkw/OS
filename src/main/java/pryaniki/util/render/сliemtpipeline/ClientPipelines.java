

package pryaniki.util.render.сliemtpipeline;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Function;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

public class ClientPipelines {
    public static final RenderPipeline ROMB_ESP_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/wtex").withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0").withBlend(BlendFunction.LIGHTNING).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withCull(false).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).build());
    public static final Function<Identifier, RenderLayer> ROMB_ESP = Util.memoize(texture -> {
        RenderSetup setup = RenderSetup.builder((RenderPipeline)ROMB_ESP_PIPELINE).texture("Sampler0", texture).translucent().expectedBufferSize(1536).build();
        return RenderLayer.of((String)"wtex", (RenderSetup)setup);
    });
    public static final RenderPipeline GHOSTS_ESP_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/wtex").withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0").withBlend(BlendFunction.LIGHTNING).withDepthTestFunction(DepthTestFunction.LESS_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).build());
    public static final Function<Identifier, RenderLayer> GHOSTS_ESP = Util.memoize(texture -> {
        RenderSetup setup = RenderSetup.builder((RenderPipeline)GHOSTS_ESP_PIPELINE).texture("Sampler0", texture).translucent().expectedBufferSize(1536).build();
        return RenderLayer.of((String)"wtex", (RenderSetup)setup);
    });
    public static final RenderPipeline CHAIN_ESP_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/wtex").withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0").withBlend(BlendFunction.LIGHTNING).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).build());
    public static final Function<Identifier, RenderLayer> CHAIN_ESP = Util.memoize(texture -> {
        RenderSetup setup = RenderSetup.builder((RenderPipeline)CHAIN_ESP_PIPELINE).texture("Sampler0", texture).translucent().expectedBufferSize(1536).build();
        return RenderLayer.of((String)"wtex", (RenderSetup)setup);
    });
    public static final RenderPipeline CRYSTAL_FILLED_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/crystal_filled").withVertexShader("core/position_color").withFragmentShader("core/position_color").withBlend(BlendFunction.TRANSLUCENT).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS).build());
    public static final RenderLayer CRYSTAL_FILLED = RenderLayer.of((String)"crystal_filled", (RenderSetup)RenderSetup.builder((RenderPipeline)CRYSTAL_FILLED_PIPELINE).translucent().expectedBufferSize(8192).build());
    public static final RenderPipeline CRYSTAL_GLOW_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/crystal_glow").withVertexShader("core/position_color").withFragmentShader("core/position_color").withBlend(BlendFunction.LIGHTNING).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS).build());
    public static final RenderLayer CRYSTAL_GLOW = RenderLayer.of((String)"crystal_glow", (RenderSetup)RenderSetup.builder((RenderPipeline)CRYSTAL_GLOW_PIPELINE).translucent().expectedBufferSize(4096).build());
    public static final RenderPipeline BLOOM_ESP_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/bloom_esp").withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0").withBlend(BlendFunction.LIGHTNING).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).build());
    public static final Function<Identifier, RenderLayer> BLOOM_ESP = Util.memoize(texture -> {
        RenderSetup setup = RenderSetup.builder((RenderPipeline)BLOOM_ESP_PIPELINE).texture("Sampler0", texture).translucent().expectedBufferSize(2048).build();
        return RenderLayer.of((String)"bloom_esp", (RenderSetup)setup);
    });
    public static final RenderPipeline CHINA_HAT_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/china_hat").withVertexShader("core/position_color").withFragmentShader("core/position_color").withBlend(BlendFunction.TRANSLUCENT).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(true).withCull(false).withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.TRIANGLE_FAN).build());
    public static final RenderLayer CHINA_HAT = RenderLayer.of((String)"china_hat", (RenderSetup)RenderSetup.builder((RenderPipeline)CHINA_HAT_PIPELINE).translucent().expectedBufferSize(8192).build());
    public static final RenderPipeline CHINA_HAT_OUTLINE_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/china_hat_outline").withVertexShader("core/position_color").withFragmentShader("core/position_color").withBlend(BlendFunction.TRANSLUCENT).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(true).withCull(false).withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.DEBUG_LINE_STRIP).build());
    public static final RenderLayer CHINA_HAT_OUTLINE = RenderLayer.of((String)"china_hat_outline", (RenderSetup)RenderSetup.builder((RenderPipeline)CHINA_HAT_OUTLINE_PIPELINE).translucent().expectedBufferSize(4096).build());
    public static final RenderPipeline WORLD_PARTICLES_COLOR_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.POSITION_COLOR_SNIPPET}).withLocation(Identifier.of((String)"pryaniki", (String)"world_particles_color")).withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS).withCull(false).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withBlend(BlendFunction.LIGHTNING).build());
    public static final RenderLayer WORLD_PARTICLES_QUADS = RenderLayer.of((String)"world_particles_cube", (RenderSetup)RenderSetup.builder((RenderPipeline)WORLD_PARTICLES_COLOR_PIPELINE).translucent().expectedBufferSize(2048).build());
    public static final RenderPipeline WORLD_PARTICLES_LINES_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.POSITION_COLOR_SNIPPET}).withLocation(Identifier.of((String)"pryaniki", (String)"world_particles_lines")).withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.DEBUG_LINES).withCull(false).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withBlend(BlendFunction.LIGHTNING).build());
    public static final RenderLayer WORLD_PARTICLES_LINES = RenderLayer.of((String)"world_particles_lines", (RenderSetup)RenderSetup.builder((RenderPipeline)WORLD_PARTICLES_LINES_PIPELINE).translucent().expectedBufferSize(2048).build());
    public static final RenderPipeline WORLD_PARTICLES_GLOW_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.POSITION_TEX_COLOR_SNIPPET}).withLocation(Identifier.of((String)"pryaniki", (String)"world_particles_glow")).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).withCull(false).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withBlend(BlendFunction.LIGHTNING).withSampler("Sampler0").build());
    public static final Function<Identifier, RenderLayer> WORLD_PARTICLES_GLOW = Util.memoize(texture -> {
        RenderSetup setup = RenderSetup.builder((RenderPipeline)WORLD_PARTICLES_GLOW_PIPELINE).texture("Sampler0", texture).translucent().expectedBufferSize(2048).build();
        return RenderLayer.of((String)"world_particles_glow", (RenderSetup)setup);
    });
    public static final RenderPipeline GUI_ARROW_BLEND_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/gui_arrow_blend").withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0").withBlend(BlendFunction.LIGHTNING).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withCull(false).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).build());
    public static final Function<Identifier, RenderLayer> GUI_ARROW_BLEND = Util.memoize(texture -> {
        RenderSetup setup = RenderSetup.builder((RenderPipeline)GUI_ARROW_BLEND_PIPELINE).texture("Sampler0", texture).translucent().expectedBufferSize(256).build();
        return RenderLayer.of((String)"gui_arrow_blend", (RenderSetup)setup);
    });
    public static final RenderPipeline WINGS_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/wings").withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0").withBlend(BlendFunction.TRANSLUCENT).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).build());
    public static final Function<Identifier, RenderLayer> WINGS = Util.memoize(texture -> {
        RenderSetup setup = RenderSetup.builder((RenderPipeline)WINGS_PIPELINE).texture("Sampler0", texture).translucent().expectedBufferSize(2048).build();
        return RenderLayer.of((String)"wings", (RenderSetup)setup);
    });

    public static RenderLayer getWingsRenderLayer(Identifier texture) {
        return WINGS.apply(texture);
    }
}


