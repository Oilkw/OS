

package pryaniki.modules.impl.combat.aura.utils;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec2f;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.NotNull;
import pryaniki.IMinecraft;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.impl.combat.aura.warp.Turns;

public final class MathAngle
implements IMinecraft {
    public static Turns fromVec2f(Vec2f vector2f) {
        return new Turns(vector2f.y, vector2f.x);
    }

    public static float computeAngleDifference(float a, float b) {
        return MathHelper.wrapDegrees((float)(a - b));
    }

    public static Turns fromVec3d(Vec3d vector) {
        return new Turns((float)MathHelper.wrapDegrees((double)(Math.toDegrees(Math.atan2(vector.z, vector.x)) - 90.0)), (float)MathHelper.wrapDegrees((double)Math.toDegrees(-Math.atan2(vector.y, Math.hypot(vector.x, vector.z)))));
    }

    public static Turns calculateDelta(Turns start, Turns end) {
        float deltaYaw = MathHelper.wrapDegrees((float)(end.getYaw() - start.getYaw()));
        float deltaPitch = MathHelper.wrapDegrees((float)(end.getPitch() - start.getPitch()));
        return new Turns(deltaYaw, deltaPitch);
    }

    public static Turns calculateAngle(Vec3d to) {
        return MathAngle.fromVec3d(to.subtract(MathAngle.mc.player.getEyePos()));
    }

    public static Turns pitch(float pitch) {
        return new Turns(MathAngle.mc.player.getYaw(), pitch);
    }

    public static Turns cameraAngle() {
        return new Turns(MathAngle.mc.player.getYaw(), MathAngle.mc.player.getPitch());
    }

    public static boolean rayTrace(float yaw, float pitch, float distance, float wallDistance, Entity entity) {
        double maxDistance;
        Box entityArea;
        Vec3d rotationVector;
        Vec3d endPoint;
        EntityHitResult ehr;
        HitResult result = MathAngle.rayTrace(distance, yaw, pitch);
        Vec3d startPoint = MathAngle.mc.player.getEntityPos().add(0.0, (double)MathAngle.mc.player.getEyeHeight(MathAngle.mc.player.getPose()), 0.0);
        double distancePow2 = Math.pow(distance, 2.0);
        Aura attackAuraModule1 = Aura.getInstance();
        if (result != null) {
            distancePow2 = startPoint.squaredDistanceTo(result.getPos());
        }
        if ((ehr = ProjectileUtil.raycast((Entity)MathAngle.mc.player, (Vec3d)startPoint, (Vec3d)(endPoint = startPoint.add(rotationVector = MathAngle.getRotationVector(pitch, yaw).multiply((double)distance))), (Box)(entityArea = MathAngle.mc.player.getBoundingBox().stretch(rotationVector).expand(1.0, 1.0, 1.0)), e -> !e.isSpectator() && e.canHit() && e == entity, (double)(maxDistance = Math.max(distancePow2, Math.pow(wallDistance, 2.0))))) != null) {
            double targetHeight;
            double minY;
            double minHitY;
            boolean wallBehindEntity;
            boolean allowedWallDistance = startPoint.squaredDistanceTo(ehr.getPos()) <= Math.pow(wallDistance, 2.0);
            boolean wallMissing = result == null;
            boolean bl = wallBehindEntity = startPoint.squaredDistanceTo(ehr.getPos()) < distancePow2;
            if (startPoint.squaredDistanceTo(ehr.getPos()) <= Math.pow(distance, 2.0) && ehr.getPos().y >= (minHitY = (minY = entity.getY()) + (targetHeight = (double)entity.getHeight()) * 0.3)) {
                return ehr.getEntity() == entity;
            }
        }
        return false;
    }

    public static HitResult rayTrace(double dst, float yaw, float pitch) {
        Vec3d vec3d = MathAngle.mc.player.getCameraPosVec(1.0f);
        Vec3d vec3d2 = MathAngle.getRotationVector(pitch, yaw);
        Vec3d vec3d3 = vec3d.add(vec3d2.x * dst, vec3d2.y * dst, vec3d2.z * dst);
        return MathAngle.mc.world.raycast(new RaycastContext(vec3d, vec3d3, RaycastContext.ShapeType.OUTLINE, RaycastContext.FluidHandling.NONE, (Entity)MathAngle.mc.player));
    }

    @NotNull
    public static Vec3d getRotationVector(float yaw, float pitch) {
        return new Vec3d((double)(MathHelper.sin((double)(-pitch * ((float)Math.PI / 180))) * MathHelper.cos((double)(yaw * ((float)Math.PI / 180)))), (double)(-MathHelper.sin((double)(yaw * ((float)Math.PI / 180)))), (double)(MathHelper.cos((double)(-pitch * ((float)Math.PI / 180))) * MathHelper.cos((double)(yaw * ((float)Math.PI / 180)))));
    }

    private MathAngle() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}


