

package pryaniki.util.render.draw;

import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector4i;
import pryaniki.IMinecraft;
import pryaniki.util.render.draw.DrawEngine;

public class DrawEngineImpl
implements DrawEngine,
IMinecraft {
    @Override
    public void quad(Matrix4f matrix4f, BufferBuilder buffer, float x, float y, float width, float height) {
        buffer.vertex((Matrix4fc)matrix4f, x, y, 0.0f);
        buffer.vertex((Matrix4fc)matrix4f, x, y + height, 0.0f);
        buffer.vertex((Matrix4fc)matrix4f, x + width, y + height, 0.0f);
        buffer.vertex((Matrix4fc)matrix4f, x + width, y, 0.0f);
    }

    @Override
    public void quad(Matrix4f matrix4f, BufferBuilder buffer, float x, float y, float width, float height, int color) {
        buffer.vertex((Matrix4fc)matrix4f, x, y, 0.0f).color(color);
        buffer.vertex((Matrix4fc)matrix4f, x, y + height, 0.0f).color(color);
        buffer.vertex((Matrix4fc)matrix4f, x + width, y + height, 0.0f).color(color);
        buffer.vertex((Matrix4fc)matrix4f, x + width, y, 0.0f).color(color);
    }

    @Override
    public void quad(Matrix4f matrix4f, float x, float y, float width, float height, int color) {
        BufferBuilder buffer = tessellator.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE_COLOR);
        buffer.vertex((Matrix4fc)matrix4f, x, y + height, 0.0f).texture(0.0f, 0.0f).color(color);
        buffer.vertex((Matrix4fc)matrix4f, x + width, y + height, 0.0f).texture(0.0f, 1.0f).color(color);
        buffer.vertex((Matrix4fc)matrix4f, x + width, y, 0.0f).texture(1.0f, 1.0f).color(color);
        buffer.vertex((Matrix4fc)matrix4f, x, y, 0.0f).texture(1.0f, 0.0f).color(color);
    }

    @Override
    public void quadTexture(MatrixStack.Entry entry, BufferBuilder buffer, float x, float y, float width, float height, Vector4i color) {
        buffer.vertex(entry, x, y + height, 0.0f).texture(0.0f, 0.0f).color(color.x);
        buffer.vertex(entry, x + width, y + height, 0.0f).texture(0.0f, 1.0f).color(color.y);
        buffer.vertex(entry, x + width, y, 0.0f).texture(1.0f, 1.0f).color(color.w);
        buffer.vertex(entry, x, y, 0.0f).texture(1.0f, 0.0f).color(color.z);
    }
}


