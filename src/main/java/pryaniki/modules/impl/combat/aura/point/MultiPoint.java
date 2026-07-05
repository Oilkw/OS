

package pryaniki.modules.impl.combat.aura.point;

import java.security.SecureRandom;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Pair;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import pryaniki.IMinecraft;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.utils.RaycastAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;

public class MultiPoint
implements IMinecraft {
    private final Random random = new SecureRandom();
    private Vec3d offset = Vec3d.ZERO;

    public Pair<Vec3d, Box> computeVector(LivingEntity entity, float maxDistance, Turns initialAngle, Vec3d velocity, boolean ignoreWalls) {
        Pair<List<Vec3d>, Box> candidatePoints = this.generateCandidatePoints(entity, maxDistance, ignoreWalls);
        Vec3d bestVector = this.findBestVector((List)candidatePoints.getLeft(), initialAngle);
        this.updateOffset(velocity);
        return new Pair((Object)(bestVector == null ? entity.getEyePos() : bestVector).add(this.offset), (Object)((Box)candidatePoints.getRight()));
    }

    public Pair<List<Vec3d>, Box> generateCandidatePoints(LivingEntity entity, float maxDistance, boolean ignoreWalls) {
        Box entityBox = entity.getBoundingBox();
        double stepY = entityBox.getLengthY() / 10.0;
        List<Vec3d> list = Stream.iterate(entityBox.minY, y -> y <= entityBox.maxY, y -> y + stepY).map(y -> new Vec3d(entityBox.getCenter().x, y.doubleValue(), entityBox.getCenter().z)).filter(point -> this.isValidPoint(MultiPoint.mc.player.getEyePos(), (Vec3d)point, maxDistance, ignoreWalls)).toList();
        return new Pair(list, (Object)entityBox);
    }

    public boolean hasValidPoint(LivingEntity entity, float maxDistance, boolean ignoreWalls) {
        Box entityBox = entity.getBoundingBox();
        double stepY = entityBox.getLengthY() / 10.0;
        return Stream.iterate(entityBox.minY, y -> y < entityBox.maxY, y -> y + stepY).map(y -> new Vec3d(entityBox.getCenter().x, y.doubleValue(), entityBox.getCenter().z)).anyMatch(point -> this.isValidPoint(MultiPoint.mc.player.getEyePos(), (Vec3d)point, maxDistance, ignoreWalls));
    }

    private boolean isValidPoint(Vec3d startPoint, Vec3d endPoint, float maxDistance, boolean ignoreWalls) {
        return startPoint.distanceTo(endPoint) <= (double)maxDistance && (ignoreWalls || !RaycastAngle.raycast(startPoint, endPoint, RaycastContext.ShapeType.COLLIDER).getType().equals((Object)HitResult.Type.BLOCK));
    }

    private Vec3d findBestVector(List<Vec3d> candidatePoints, Turns initialAngle) {
        return candidatePoints.stream().min(Comparator.comparing(point -> this.calculateRotationDifference(MultiPoint.mc.player.getEyePos(), (Vec3d)point, initialAngle))).orElse(null);
    }

    private double calculateRotationDifference(Vec3d startPoint, Vec3d endPoint, Turns initialAngle) {
        Turns targetAngle = MathAngle.fromVec3d(endPoint.subtract(startPoint));
        Turns delta = MathAngle.calculateDelta(initialAngle, targetAngle);
        return Math.hypot(delta.getYaw(), delta.getPitch());
    }

    private void updateOffset(Vec3d velocity) {
        this.offset = this.offset.add(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian()).multiply(velocity);
    }

    public Random getRandom() {
        return this.random;
    }

    public Vec3d getOffset() {
        return this.offset;
    }
}


