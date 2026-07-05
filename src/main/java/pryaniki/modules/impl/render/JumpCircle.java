package pryaniki.modules.impl.render;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionfc;
import pryaniki.IMinecraft;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.JumpEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.impl.render.Hud;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.ColorUtil;
import pryaniki.util.render.сliemtpipeline.ClientPipelines;
import pryaniki.util.timer.StopWatch;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class JumpCircle extends ModuleStructure implements IMinecraft {

    private final SliderSettings lifetime = new SliderSettings("Lifetime", "Время жизни").setValue(800f).range(200f, 3000f);
    private final SliderSettings radius   = new SliderSettings("Radius",   "Радиус").setValue(1.2f).range(0.5f, 5f);

    private final Identifier circleTexture = Identifier.of("pryaniki", "images/circle/circle.png");

    private final List<Circle> circles = new CopyOnWriteArrayList<>();

    public JumpCircle() {
        super("JumpCircle", "Jump Circle", ModuleCategory.RENDER);
        this.settings(this.lifetime, this.radius);
    }

    @Override
    public void deactivate() {
        circles.clear();
    }

    @EventHandler
    public void onJump(JumpEvent event) {
        if (mc.player == null || event.getPlayer() != mc.player) return;
        if (mc.world == null) return;

        Vec3d vec = new Vec3d(mc.player.getX(), Math.floor(mc.player.getY()) + 0.001, mc.player.getZ());
        BlockPos pos = BlockPos.ofFloored(vec);
        BlockState state = mc.world.getBlockState(pos);
        if (state.getBlock() == Blocks.SNOW) vec = vec.add(0.0, 0.125, 0.0);

        circles.add(new Circle(vec, new StopWatch(), lifetime.getValue()));
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {

        circles.removeIf(c -> c.timer.finished(c.lifetime));
        if (circles.isEmpty()) return;

        MatrixStack matrices = e.getStack();
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        Vec3d camPos = mc.gameRenderer.getCamera().getCameraPos();

        for (Circle circle : circles) {
            renderCircle(matrices, immediate, circle, camPos);
        }
        immediate.draw();
    }

    private void renderCircle(MatrixStack matrices, VertexConsumerProvider.Immediate immediate,
                               Circle circle, Vec3d camPos) {
        float elapsed  = circle.timer.elapsedTime();
        float progress = Math.min(elapsed / circle.lifetime, 1.0f);
        if (progress >= 1.0f) return;

        float eased = easeOutCubic(progress);
        float scale = eased * radius.getValue();


        float alpha;
        if (progress < 0.15f) {
            alpha = progress / 0.15f;
        } else if (progress > 0.75f) {
            alpha = 1.0f - (progress - 0.75f) / 0.25f;
        } else {
            alpha = 1.0f;
        }
        alpha = Math.max(0f, Math.min(1f, alpha));

        Hud hud = Hud.getInstance();
        int base = hud != null ? hud.bgColor.getColorNoAlpha() | 0xFF000000 : 0xFF141717;
        int base2 = ColorUtil.lerpColor(base, 0xFFFFFFFF, 0.25f);

        int c1 = ColorUtil.multAlpha(base,  alpha);
        int c2 = ColorUtil.multAlpha(base2, alpha);
        int c3 = ColorUtil.multAlpha(ColorUtil.lerpColor(base, base2, 0.5f), alpha);
        int c4 = ColorUtil.multAlpha(ColorUtil.lerpColor(base2, base, 0.5f), alpha);

        drawTexturedQuad(matrices, immediate, circle.pos, scale, c1, c2, c3, c4, camPos);
    }

    private void drawTexturedQuad(MatrixStack matrices, VertexConsumerProvider.Immediate immediate,
                                   Vec3d pos, float size,
                                   int c1, int c2, int c3, int c4,
                                   Vec3d camPos) {
        VertexConsumer buffer = immediate.getBuffer(ClientPipelines.BLOOM_ESP.apply(circleTexture));

        matrices.push();
        matrices.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
        matrices.multiply((Quaternionfc) RotationAxis.POSITIVE_X.rotationDegrees(90f));
        matrices.scale(size, size, 1f);

        Matrix4f matrix = matrices.peek().getPositionMatrix();
        buffer.vertex((Matrix4fc) matrix, -1f, -1f, 0f).texture(0f, 0f).color(c1);
        buffer.vertex((Matrix4fc) matrix,  1f, -1f, 0f).texture(1f, 0f).color(c2);
        buffer.vertex((Matrix4fc) matrix,  1f,  1f, 0f).texture(1f, 1f).color(c3);
        buffer.vertex((Matrix4fc) matrix, -1f,  1f, 0f).texture(0f, 1f).color(c4);

        matrices.pop();
    }

    private float easeOutCubic(float x) {
        return 1f - (float) Math.pow(1f - x, 3.0);
    }

    public record Circle(Vec3d pos, StopWatch timer, float lifetime) {}
}
