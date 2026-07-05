

package pryaniki.modules.impl.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import net.minecraft.block.Blocks;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.DrawEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.impl.combat.aura.utils.RaycastAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.ColorUtil;
import pryaniki.util.Instance;
import pryaniki.util.math.MathUtils;
import pryaniki.util.math.Projection;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.Render3D;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.render.item.ItemRender;
import pryaniki.util.string.PlayerInteractionHelper;

public class ProjectilePrediction
extends ModuleStructure {
    private static final RenderPipeline PROJECTILE_LINES_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET}).withLocation("pipeline/projectile_prediction_lines").withVertexShader("core/position_color").withFragmentShader("core/position_color").withBlend(BlendFunction.LIGHTNING).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.DEBUG_LINES).build());
    private static final RenderLayer PROJECTILE_LINES = RenderLayer.of((String)"projectile_prediction_lines", (RenderSetup)RenderSetup.builder((RenderPipeline)PROJECTILE_LINES_PIPELINE).translucent().expectedBufferSize(8192).build());
    private static final RenderPipeline PROJECTILE_GLOW_PIPELINE = RenderPipelines.register((RenderPipeline)RenderPipeline.builder((RenderPipeline.Snippet[])new RenderPipeline.Snippet[]{RenderPipelines.POSITION_TEX_COLOR_SNIPPET}).withLocation(Identifier.of((String)"pryaniki", (String)"projectile_prediction_glow")).withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS).withCull(false).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withBlend(BlendFunction.LIGHTNING).withSampler("Sampler0").build());
    private static final Function<Identifier, RenderLayer> PROJECTILE_GLOW = Util.memoize(texture -> {
        RenderSetup setup = RenderSetup.builder((RenderPipeline)PROJECTILE_GLOW_PIPELINE).texture("Sampler0", texture).translucent().expectedBufferSize(2048).build();
        return RenderLayer.of((String)"projectile_prediction_glow", (RenderSetup)setup);
    });
    private static final Identifier GLOW_TEXTURE = Identifier.of((String)"pryaniki", (String)"textures/world/dashbloom.png");
    private static final Identifier GLOW_TEXTURE_SECONDARY = Identifier.of((String)"pryaniki", (String)"textures/world/dashbloomsample.png");
    private static final float ICON_VERTICAL_NUDGE = -1.0f;
    private final List<Point> points = new ArrayList<Point>();
    private final List<ParticlePoint> particlePoints = new ArrayList<ParticlePoint>();
    private final List<TrajectoryLine> trajectoryLines = new ArrayList<TrajectoryLine>();

    public ProjectilePrediction() {
        super("ProjectilePrediction", "Projectile Prediction", ModuleCategory.RENDER);
    }

    public static ProjectilePrediction getInstance() {
        return Instance.get(ProjectilePrediction.class);
    }

    @EventHandler
    public void onDraw(DrawEvent event) {
        DrawContext context = event.getDrawContext();
        ArrayList<Float> usedY = new ArrayList<Float>();
        for (Point point : this.points) {
            Vec3d screen = Projection.worldSpaceToScreenSpace(point.pos);
            if (screen.z <= 0.0 || screen.z >= 1.0) continue;
            double time = (double)(point.ticks * 50) / 1000.0;
            String text = String.format("%.1fs", time);
            float fontSize = 5.4f;
            float textWidth = Fonts.TEST.getWidth(text, fontSize);
            float textHeight = Fonts.TEST.getHeight(fontSize);
            float iconSize = 7.0f;
            float padding = 1.0f;
            float gap = 1.0f;
            float boxWidth = iconSize + gap + textWidth + padding * 2.0f;
            float boxHeight = Math.max(iconSize, textHeight) + padding * 2.0f;
            float posX = (float)screen.x;
            float posY = (float)screen.y;
            Iterator iterator = usedY.iterator();
            while (iterator.hasNext()) {
                float y = ((Float)iterator.next()).floatValue();
                if (!(Math.abs(y - posY) < boxHeight + 1.0f)) continue;
                posY -= boxHeight + 1.0f;
            }
            usedY.add(Float.valueOf(posY));
            float boxX = posX - boxWidth / 2.0f;
            float boxY = posY - boxHeight / 2.0f;
            Render2D.rect(boxX, boxY, boxWidth, boxHeight, ColorUtil.HALF_BLACK, 1.0f);
            ItemRender.drawItemWithContext(context, point.stack, boxX + padding, boxY + (boxHeight - iconSize) / 2.0f + -1.0f, 0.5f, 1.0f);
            int txtColor = time <= 1.0 ? -43691 : -1;
            Fonts.TEST.draw(text, boxX + padding + iconSize + gap, boxY + (boxHeight - textHeight) / 2.0f, fontSize, txtColor);
        }
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent event) {
        if (ProjectilePrediction.mc.player == null || ProjectilePrediction.mc.world == null) {
            return;
        }
        this.points.clear();
        this.particlePoints.clear();
        this.trajectoryLines.clear();
        this.drawPredictionInHand(event.getStack(), List.of(ProjectilePrediction.mc.player.getMainHandStack(), ProjectilePrediction.mc.player.getOffHandStack()), TurnsConnection.INSTANCE.getRotation());
        block0: for (Entity entity : this.getProjectiles()) {
            Vec3d motion = entity.getVelocity();
            Vec3d pos = entity.getEntityPos();
            for (int i = 0; i < 300; ++i) {
                Vec3d prevPos = pos;
                pos = pos.add(motion);
                motion = this.calculateMotion(entity, prevPos, motion);
                BlockHitResult blockHit = RaycastAngle.raycast(prevPos, pos, RaycastContext.ShapeType.COLLIDER, entity);
                if (blockHit.getType() != HitResult.Type.MISS) {
                    pos = blockHit.getPos();
                }
                int base = ColorUtil.fade(12, i * 4, -11677441, -6067201);
                float alpha = MathHelper.clamp((float)((float)i / 20.0f), (float)0.35f, (float)1.0f);
                int color = ColorUtil.multAlpha(base, alpha);
                for (int s = 1; s <= 6; ++s) {
                    double t = (double)s / 6.0;
                    Vec3d interp = prevPos.lerp(pos, t);
                    this.particlePoints.add(new ParticlePoint(interp, color));
                }
                this.trajectoryLines.add(new TrajectoryLine(prevPos, pos, color));
                if (blockHit.getType() == HitResult.Type.MISS && !(pos.y < -128.0)) continue;
                this.addPoint(entity, pos, i);
                continue block0;
            }
        }
        this.renderTrajectoryLines(event.getStack());
        this.renderGlowTrajectory();
    }

    public void drawPredictionInHand(MatrixStack matrix, Iterable<ItemStack> stacks, Turns angle) {
        if (ProjectilePrediction.mc.player == null || ProjectilePrediction.mc.world == null) {
            return;
        }
        for (ItemStack stack : stacks) {
            List<HitResult> results;
            Item item = stack.getItem();
            if (item instanceof EnderPearlItem) {
                results = this.checkTrajectory(new EnderPearlEntity(ProjectilePrediction.mc.world, ProjectilePrediction.mc.player, stack), 1.5, angle);
            } else {
                results = null;
            }
            if (results == null || (results = results.stream().filter(Objects::nonNull).toList()).isEmpty()) continue;
            this.renderProjectileResults(matrix, results);
        }
    }

    public void renderProjectileResults(MatrixStack matrix, List<HitResult> results) {
        if (ProjectilePrediction.mc.player == null) {
            return;
        }
        for (HitResult result : results) {
            Direction direction = this.getDirection(result);
            int color = result.getType() == HitResult.Type.ENTITY ? Color.RED.getRGB() : -10177025;
            double width = 0.3;
            Quaternionf quaternion = switch (direction) {
                case Direction.WEST, Direction.EAST -> RotationAxis.POSITIVE_Z.rotationDegrees(90.0f);
                case Direction.SOUTH, Direction.NORTH -> RotationAxis.POSITIVE_X.rotationDegrees(90.0f);
                default -> new Quaternionf();
            };
            matrix.push();
            matrix.translate(result.getPos().x, result.getPos().y, result.getPos().z);
            matrix.multiply((Quaternionfc)quaternion);
            MatrixStack.Entry entry = matrix.peek();
            int size = 90;
            for (int i = 0; i <= size; ++i) {
                Render3D.drawLine(entry, MathUtils.cosSin(i, size, width), MathUtils.cosSin(i + 1, size, width), color, color, 1.0f, false);
            }
            Render3D.drawLine(entry, new Vec3d(0.0, 0.0, -width), new Vec3d(0.0, 0.0, width), color, color, 1.0f, false);
            Render3D.drawLine(entry, new Vec3d(-width, 0.0, 0.0), new Vec3d(width, 0.0, 0.0), color, color, 1.0f, false);
            matrix.pop();
        }
    }

    public List<Entity> getProjectiles() {
        return PlayerInteractionHelper.streamEntities().filter(e -> e instanceof EnderPearlEntity && !this.visible((Entity)e)).toList();
    }

    public List<HitResult> checkTrajectory(ProjectileEntity entity, double velocity, Turns angle) {
        return new ArrayList<HitResult>(Collections.singleton(this.checkTrajectory(angle.toVector(), entity, velocity)));
    }

    public HitResult checkTrajectory(Vec3d lookVec, ProjectileEntity entity, double velocity) {
        Vec3d vec3d;
        if (ProjectilePrediction.mc.player == null) {
            return null;
        }
        float sqrt = MathHelper.sqrt((float)lookVec.toVector3f().lengthSquared());
        if (entity instanceof ArrowEntity arrow && arrow.getItemStack().getItem().equals(Items.CROSSBOW)) {
            vec3d = Vec3d.ZERO;
        } else {
            vec3d = ProjectilePrediction.mc.player.getVelocity();
        }
        Vec3d motion = vec3d;
        return this.traceTrajectory(ProjectilePrediction.mc.player.getEyePos().add(MathUtils.interpolate((Entity)ProjectilePrediction.mc.player).subtract(ProjectilePrediction.mc.player.getEntityPos())), lookVec.multiply(velocity / (double)sqrt).add(motion), entity);
    }

    public HitResult calcTrajectory(ProjectileEntity entity) {
        return this.traceTrajectory(entity.getEntityPos(), entity.getVelocity(), entity);
    }

    public HitResult traceTrajectory(Vec3d pos, Vec3d motion, ProjectileEntity entity) {
        for (int i = 0; i < 300; ++i) {
            Vec3d prevPos = pos;
            pos = pos.add(motion);
            motion = this.calculateMotion((Entity)entity, prevPos, motion);
            BlockHitResult blockHit = RaycastAngle.raycast(prevPos, pos, RaycastContext.ShapeType.COLLIDER, (Entity)entity);
            if (blockHit.getType() != HitResult.Type.MISS) {
                return blockHit;
            }
            Vec3d finalPos = pos;
            Vec3d finalPrevPos = prevPos;
            boolean hitEntity = PlayerInteractionHelper.streamEntities().filter(ent -> {
                LivingEntity living;
                return ent instanceof LivingEntity && (living = (LivingEntity)ent) != entity.getOwner() && living.isAlive();
            }).anyMatch(ent -> ProjectileUtil.raycast((Entity)entity, (Vec3d)finalPrevPos, (Vec3d)finalPos, (Box)ent.getBoundingBox().expand(0.3), e -> true, (double)finalPrevPos.squaredDistanceTo(finalPos)) != null);
            if (hitEntity) {
                Vec3d hitPos = finalPos;
                return new HitResult(hitPos){

                    @Override
                    public HitResult.Type getType() {
                        return HitResult.Type.ENTITY;
                    }
                };
            }
            if (pos.y < -128.0) break;
        }
        return null;
    }

    public Vec3d calculateMotion(Entity entity, Vec3d prevPos, Vec3d motion) {
        double d;
        boolean isInWater = ProjectilePrediction.mc.world.getFluidState(BlockPos.ofFloored((Position)prevPos)).isIn(FluidTags.WATER);
        if (entity instanceof TridentEntity) {
            d = 0.99;
        } else if (entity instanceof PersistentProjectileEntity && isInWater) {
            d = 0.6;
        } else if (isInWater) {
            d = 0.8;
        } else {
            d = 0.99;
        }
        double multiply = d;
        return motion.multiply(multiply).add(0.0, -entity.getFinalGravity(), 0.0);
    }

    private void addPoint(Entity entity, Vec3d pos, int ticks) {
        if (entity instanceof EnderPearlEntity) {
            this.points.add(new Point(Items.ENDER_PEARL.getDefaultStack(), pos, ticks));
        }
    }

    private Direction getDirection(HitResult result) {
        if (ProjectilePrediction.mc.player == null) {
            return Direction.UP;
        }
        if (result instanceof BlockHitResult) {
            BlockHitResult blockHitResult = (BlockHitResult)result;
            return blockHitResult.getSide();
        }
        Vec3d look = result.getPos().subtract(ProjectilePrediction.mc.player.getEyePos()).normalize();
        return Direction.getFacing((double)look.x, (double)look.y, (double)look.z);
    }

    private boolean visible(Entity entity) {
        boolean posChange = entity.getX() == entity.lastX && entity.getY() == entity.lastY && entity.getZ() == entity.lastZ;
        boolean itemEntityCheck = entity instanceof ItemEntity && (entity.isOnGround() || PlayerInteractionHelper.isBoxInBlock(entity.getBoundingBox().expand(2.0), Blocks.WATER));
        return posChange || itemEntityCheck;
    }

    private void renderGlowTrajectory() {
        if (this.particlePoints.isEmpty()) {
            return;
        }
        Vec3d camPos = ProjectilePrediction.mc.gameRenderer.getCamera().getCameraPos();
        float camYaw = ProjectilePrediction.mc.gameRenderer.getCamera().getYaw();
        float camPitch = ProjectilePrediction.mc.gameRenderer.getCamera().getPitch();
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        RenderLayer glowLayer = PROJECTILE_GLOW.apply(GLOW_TEXTURE);
        RenderLayer coreLayer = PROJECTILE_GLOW.apply(GLOW_TEXTURE_SECONDARY);
        VertexConsumer glowBuffer = immediate.getBuffer(glowLayer);
        VertexConsumer coreBuffer = immediate.getBuffer(coreLayer);
        for (ParticlePoint pp : this.particlePoints) {
            this.renderParticleBillboard(glowBuffer, pp.position, 1.0f, this.getGlowColor(pp.color), camPos, camYaw, camPitch);
            this.renderParticleBillboard(coreBuffer, pp.position, 0.5f, pp.color, camPos, camYaw, camPitch);
        }
        immediate.draw(glowLayer);
        immediate.draw(coreLayer);
    }

    private void renderTrajectoryLines(MatrixStack matrixStack) {
        if (this.trajectoryLines.isEmpty()) {
            return;
        }
        Vec3d camPos = ProjectilePrediction.mc.gameRenderer.getCamera().getCameraPos();
        Matrix4f matrix = matrixStack.peek().getPositionMatrix();
        VertexConsumerProvider.Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
        VertexConsumer buffer = immediate.getBuffer(PROJECTILE_LINES);
        for (TrajectoryLine line : this.trajectoryLines) {
            float x1 = (float)(line.start.x - camPos.x);
            float y1 = (float)(line.start.y - camPos.y);
            float z1 = (float)(line.start.z - camPos.z);
            float x2 = (float)(line.end.x - camPos.x);
            float y2 = (float)(line.end.y - camPos.y);
            float z2 = (float)(line.end.z - camPos.z);
            buffer.vertex((Matrix4fc)matrix, x1, y1, z1).color(line.color);
            buffer.vertex((Matrix4fc)matrix, x2, y2, z2).color(line.color);
        }
        immediate.draw(PROJECTILE_LINES);
    }

    private void renderParticleBillboard(VertexConsumer buffer, Vec3d worldPos, float size, int color, Vec3d camPos, float camYaw, float camPitch) {
        MatrixStack matrices = new MatrixStack();
        matrices.translate(worldPos.x - camPos.x, worldPos.y - camPos.y, worldPos.z - camPos.z);
        matrices.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees(-camYaw));
        matrices.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(camPitch));
        Matrix4f matrix = matrices.peek().getPositionMatrix();
        float h = size / 2.0f;
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        int a = color >> 24 & 0xFF;
        buffer.vertex((Matrix4fc)matrix, -h, h, 0.0f).texture(0.0f, 1.0f).color(r, g, b, a);
        buffer.vertex((Matrix4fc)matrix, h, h, 0.0f).texture(1.0f, 1.0f).color(r, g, b, a);
        buffer.vertex((Matrix4fc)matrix, h, -h, 0.0f).texture(1.0f, 0.0f).color(r, g, b, a);
        buffer.vertex((Matrix4fc)matrix, -h, -h, 0.0f).texture(0.0f, 0.0f).color(r, g, b, a);
    }

    private int getGlowColor(int baseColor) {
        int r = baseColor >> 16 & 0xFF;
        int g = baseColor >> 8 & 0xFF;
        int b = baseColor & 0xFF;
        int a = (int)((float)(baseColor >> 24 & 0xFF) * 0.4f);
        return a << 24 | r << 16 | g << 8 | b;
    }

    private record Point(ItemStack stack, Vec3d pos, int ticks) {
    }

    private record ParticlePoint(Vec3d position, int color) {
    }

    private record TrajectoryLine(Vec3d start, Vec3d end, int color) {
    }
}


