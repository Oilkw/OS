

package pryaniki.modules.impl.combat.aura.target;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import pryaniki.IMinecraft;
import pryaniki.modules.impl.combat.AntiBot;
import pryaniki.modules.impl.combat.aura.point.MultiPoint;
import pryaniki.modules.impl.combat.aura.rotations.constructor.LinearConstructor;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.utils.RaycastAngle;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.util.repository.friend.FriendUtils;

public class TargetFinder
implements IMinecraft {
    private final MultiPoint pointFinder = new MultiPoint();
    private LivingEntity currentTarget = null;
    private Stream<LivingEntity> potentialTargets;

    public void lockTarget(LivingEntity target) {
        if (this.currentTarget == null) {
            this.currentTarget = target;
        }
    }

    public void releaseTarget() {
        this.currentTarget = null;
    }

    public void validateTarget(Predicate<LivingEntity> predicate) {
        this.findFirstMatch(predicate).ifPresent(this::lockTarget);
        if (this.currentTarget != null && !predicate.test(this.currentTarget)) {
            this.releaseTarget();
        }
    }

    public void searchTargets(Iterable<Entity> entities, float maxDistance, float maxFov, boolean ignoreWalls) {
        if (this.currentTarget != null && (!this.pointFinder.hasValidPoint(this.currentTarget, maxDistance, ignoreWalls) || this.getFov(this.currentTarget, maxDistance, ignoreWalls) > (double)maxFov)) {
            this.releaseTarget();
        }
        this.potentialTargets = this.createStreamFromEntities(entities, maxDistance, maxFov, ignoreWalls);
    }

    private double getFov(LivingEntity entity, float maxDistance, boolean ignoreWalls) {
        Vec3d attackVector = (Vec3d)this.pointFinder.computeVector(entity, maxDistance, TurnsConnection.INSTANCE.getRotation(), new LinearConstructor().randomValue(), ignoreWalls).getLeft();
        return RaycastAngle.rayTrace(maxDistance, entity.getBoundingBox()) ? 0.0 : TurnsConnection.computeRotationDifference(MathAngle.cameraAngle(), MathAngle.calculateAngle(attackVector));
    }

    private Stream<LivingEntity> createStreamFromEntities(Iterable<Entity> entities, float maxDistance, float maxFov, boolean ignoreWalls) {
        return StreamSupport.stream(entities.spliterator(), false).filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).filter(entity -> this.pointFinder.hasValidPoint((LivingEntity)entity, maxDistance, ignoreWalls) && this.getFov((LivingEntity)entity, maxDistance, ignoreWalls) < (double)maxFov).sorted(Comparator.comparingDouble(entity -> entity.distanceTo((Entity)TargetFinder.mc.player)));
    }

    private Optional<LivingEntity> findFirstMatch(Predicate<LivingEntity> predicate) {
        return this.potentialTargets.filter(predicate).findFirst();
    }

    public MultiPoint getPointFinder() {
        return this.pointFinder;
    }

    public LivingEntity getCurrentTarget() {
        return this.currentTarget;
    }

    public Stream<LivingEntity> getPotentialTargets() {
        return this.potentialTargets;
    }

    public static class EntityFilter {
        private final List<String> targetSettings;

        public boolean isValid(LivingEntity entity) {
            if (this.isLocalPlayer(entity)) {
                return false;
            }
            if (this.isInvalidHealth(entity)) {
                return false;
            }
            if (this.isBotPlayer(entity)) {
                return false;
            }
            return this.isValidEntityType(entity);
        }

        private boolean isLocalPlayer(LivingEntity entity) {
            return entity == IMinecraft.mc.player;
        }

        private boolean isInvalidHealth(LivingEntity entity) {
            return !entity.isAlive() || entity.getHealth() <= 0.0f;
        }

        



        private boolean isBotPlayer(LivingEntity entity) {
            if (!(entity instanceof PlayerEntity)) return false;
            PlayerEntity player = (PlayerEntity)entity;
            if (!AntiBot.getInstance().isBot(player)) return false;
            return true;
        }

        private boolean isNakedPlayer(LivingEntity entity) {
            return entity.isPlayer();
        }

        private boolean isValidEntityType(LivingEntity entity) {
            Objects.requireNonNull(entity);
            if (entity instanceof PlayerEntity player) {
                if (!this.targetSettings.contains("Friends") && FriendUtils.isFriend((Entity)player)) {
                    return false;
                }
                return this.targetSettings.contains("Players");
            }
            if (entity instanceof AnimalEntity) {
                return this.targetSettings.contains("Animals");
            }
            if (entity instanceof MobEntity) {
                return this.targetSettings.contains("Mobs");
            }
            if (entity instanceof ArmorStandEntity) {
                return this.targetSettings.contains("Armor Stand");
            }
            return false;
        }

        public EntityFilter(List<String> targetSettings) {
            this.targetSettings = targetSettings;
        }
    }
}


