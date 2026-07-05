

package pryaniki.modules.impl.combat;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.RotationUpdateEvent;
import pryaniki.modules.impl.combat.aura.target.TargetFinder;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.math.MathUtils;
import pryaniki.util.math.TaskPriority;
import pryaniki.util.repository.friend.FriendUtils;

public class ProjectileHelper
extends ModuleStructure {
    private final SliderSettings searchDistance = new SliderSettings("Дистанция поиска", "Радиус поиска цели вокруг игрока").setValue(16.0f).range(5.0f, 64.0f);
    private final MultiSelectSetting targetType = new MultiSelectSetting("Тип таргета", "Фильтрует цели по типу").value("Players", "Mobs", "Animals", "Armor Stand").selected("Players", "Mobs", "Animals");
    private final TargetFinder targetFinder = new TargetFinder();
    private LivingEntity currentTarget;

    public ProjectileHelper() {
        super("ProjectileHelper", "Projectile Helper", ModuleCategory.COMBAT);
        this.settings(this.searchDistance, this.targetType);
    }

    public LivingEntity getTarget(World world, Iterable<Entity> entities) {
        List<Entity> entityList = StreamSupport.stream(entities.spliterator(), false).collect(Collectors.toList());
        List<LivingEntity> validTargets = entityList.stream().filter(e -> e instanceof LivingEntity).map(e -> (LivingEntity)e).filter(this::isValidTarget).collect(Collectors.toList());
        LivingEntity nearestTarget = null;
        double nearestDistance = Double.MAX_VALUE;
        Vec3d playerPos = ProjectileHelper.mc.player.getEntityPos();
        for (LivingEntity target : validTargets) {
            double distance = target.getEntityPos().distanceTo(playerPos);
            if (!(distance < nearestDistance) || !(distance <= (double)this.searchDistance.getValue())) continue;
            nearestDistance = distance;
            nearestTarget = target;
        }
        this.currentTarget = nearestTarget;
        return this.currentTarget;
    }

    private boolean isValidTarget(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        if (entity == ProjectileHelper.mc.player) {
            return false;
        }
        if (!entity.isAlive()) {
            return false;
        }
        if (!this.targetType.isSelected("Players") && entity instanceof PlayerEntity) {
            return false;
        }
        if (!this.targetType.isSelected("Mobs") && entity instanceof MobEntity) {
            return false;
        }
        if (!this.targetType.isSelected("Animals") && entity instanceof AnimalEntity) {
            return false;
        }
        return this.targetType.isSelected("Armor Stand") || !(entity instanceof ArmorStandEntity);
    }

    public Vec3d getPredictedPosition(LivingEntity target, Vec3d shooterPos, float projectileSpeed, float gravity) {
        double t;
        double c;
        Vec3d targetPos = target.getEntityPos().add(0.0, (double)target.getHeight() * 0.5, 0.0);
        Vec3d targetVelocity = target.getVelocity();
        Vec3d delta = targetPos.subtract(shooterPos);
        double a = (double)(projectileSpeed * projectileSpeed) - targetVelocity.lengthSquared();
        double b = -2.0 * delta.dotProduct(targetVelocity);
        double discriminant = b * b - 4.0 * a * (c = -delta.lengthSquared());
        if (discriminant > 0.0) {
            double t1 = (-b + Math.sqrt(discriminant)) / (2.0 * a);
            double t2 = (-b - Math.sqrt(discriminant)) / (2.0 * a);
            t = Math.max(t1, t2);
        } else {
            t = delta.length() / (double)projectileSpeed;
        }
        Vec3d predicted = targetPos.add(targetVelocity.multiply(t));
        predicted = predicted.add(0.0, 0.5 * (double)gravity * t * t, 0.0);
        return predicted;
    }

    private boolean isHoldingProjectile() {
        ItemStack main = ProjectileHelper.mc.player.getMainHandStack();
        return main.getItem() instanceof BowItem || main.getItem() instanceof CrossbowItem || main.getItem() instanceof TridentItem;
    }

    @EventHandler
    public void onRotationUpdate(RotationUpdateEvent e) {
        if (e.getType() != 0) {
            return;
        }
        ItemStack stack = ProjectileHelper.mc.player.getMainHandStack();
        if (!this.isValidWeaponState(stack)) {
            this.currentTarget = null;
            return;
        }
        this.updateTarget();
        if (this.currentTarget != null) {
            this.performAim();
        }
    }

    


    private boolean isValidWeaponState(ItemStack stack) {
        boolean holdingBow = stack.getItem() instanceof BowItem;
        boolean holdingCrossbow = stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack);
        boolean holdingTrident = stack.getItem() instanceof TridentItem;
        if (!(holdingBow || holdingCrossbow || holdingTrident)) {
            return false;
        }
        return !holdingBow || ProjectileHelper.mc.player.getActiveItem() == stack;
    }

    private void updateTarget() {
        if (this.currentTarget != null && !this.currentTarget.isAlive()) {
            this.currentTarget = null;
        }
        if (this.currentTarget == null) {
            this.currentTarget = this.getTarget((World)ProjectileHelper.mc.world, ProjectileHelper.mc.world.getEntities());
            if (this.currentTarget == ProjectileHelper.mc.player) {
                this.currentTarget = null;
            }
        }
        if (FriendUtils.isFriend((Entity)this.currentTarget)) {
            this.currentTarget = null;
        }
    }

    private void performAim() {
        Vec3d shooterPos = ProjectileHelper.mc.player.getEntityPos().add(0.0, (double)ProjectileHelper.mc.player.getEyeHeight(ProjectileHelper.mc.player.getPose()), 0.0).add(ProjectileHelper.mc.player.getVelocity());
        float projectileSpeed = 6.0f;
        float gravity = 0.02f;
        Vec3d predictedPos = this.getPredictedPosition(this.currentTarget, shooterPos, projectileSpeed, gravity);
        double dx = predictedPos.x - shooterPos.x;
        double dy = predictedPos.y - shooterPos.y;
        double dz = predictedPos.z - shooterPos.z;
        double distanceXZ = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0f + (float)MathUtils.getRandom(-1, 1);
        float pitch = (float)(-Math.toDegrees(Math.atan2(dy, distanceXZ))) + (float)MathUtils.getRandom(-1, 1);
        TurnsConnection.INSTANCE.rotateTo(new Turns(yaw, pitch), TurnsConfig.DEFAULT, TaskPriority.HIGH_IMPORTANCE_1, this);
    }
}


