package pryaniki.util.movement;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class CollisionUtil {

    public static List<Entity> getCollisionsAtDistance(World world, Vec3d center, float distance, float precision) {
        List<Entity> collisions = new ArrayList<>();
        
        if (world == null || center == null) {
            return collisions;
        }
        
        Box searchBox = Box.from(center).expand(distance);
        double distanceSq = distance * distance;

        List<Entity> entities = world.getEntitiesByClass(Entity.class, searchBox, entity -> true);
        
        for (Entity entity : entities) {
            if (isValidCollisionEntity(entity)) {
                double entityDistanceSq = getDistanceSquared(center, entity);
                
                if (entityDistanceSq <= distanceSq) {
                    if (entityDistanceSq <= (distance - precision) * (distance - precision)) {
                        collisions.add(entity);
                    }
                }
            }
        }
        
        return collisions;
    }

    public static double calculateCollisionEffect(List<Entity> collisions, Vec3d playerPos, 
                                                 float maxDistance, float distanceMultiplier) {
        if (collisions.isEmpty()) {
            return 0.0;
        }
        
        double totalEffect = 0.0;
        
        for (Entity entity : collisions) {
            double distance = getDistance(playerPos, entity);
            
            double normalizedDistance = distance / maxDistance;
            double effect = 1.0 / (normalizedDistance * distanceMultiplier + 0.1);
            
            totalEffect += effect;
        }
        
        return totalEffect / collisions.size();
    }

    public static Vec3d generateSafeMotionVector(double speed, int tickCounter, float randomness) {
        double baseX = Math.sin(Math.toRadians(getYaw())) * speed;
        double baseZ = Math.cos(Math.toRadians(getYaw())) * speed;
        
        double fluctuationX = Math.sin(tickCounter * 0.15) * speed * 0.1 * randomness;
        double fluctuationZ = Math.cos(tickCounter * 0.17) * speed * 0.1 * randomness;
        
        double randomX = (Math.random() - 0.5) * speed * 0.05 * randomness;
        double randomZ = (Math.random() - 0.5) * speed * 0.05 * randomness;
        
        return new Vec3d(
            baseX + fluctuationX + randomX,
            0.0,
            baseZ + fluctuationZ + randomZ
        );
    }

    public static Vec3d createNaturalMovementPattern(double baseSpeed, int tick, float complexity) {
        double t = tick * 0.1;
        
        double pattern1 = Math.sin(t) * 0.3;
        double pattern2 = Math.sin(t * 1.7) * 0.2;
        double pattern3 = Math.sin(t * 3.1) * 0.1;
        double pattern4 = Math.cos(t * 0.5) * 0.15;
        
        double combinedPattern = (pattern1 + pattern2 + pattern3 + pattern4) * complexity;
        double modulatedSpeed = baseSpeed * (0.8 + 0.4 * combinedPattern);
        
        modulatedSpeed = Math.max(baseSpeed * 0.5, Math.min(baseSpeed * 1.5, modulatedSpeed));
        
        return generateSafeMotionVector(modulatedSpeed, tick, 0.3f);
    }

    public static boolean isAtCriticalDistance(Entity entity, Vec3d playerPos, 
                                              float minDistance, float maxDistance) {
        double distance = getDistance(playerPos, entity);
        return distance >= minDistance && distance <= maxDistance;
    }

    public static float calculateOptimalBypassDistance(int tick) {
        float baseDistance = 3.2f;
        
        float cycle1 = (float) Math.sin(tick * 0.05) * 0.5f;
        float cycle2 = (float) Math.cos(tick * 0.03) * 0.3f;
        
        return baseDistance + cycle1 + cycle2;
    }

    public static List<Entity> createDivergingCollisions(List<Entity> originalCollisions, 
                                                        int tick, float divergenceStrength) {
        List<Entity> diverged = new ArrayList<>(originalCollisions);
        
        if (tick % 7 == 0 && !originalCollisions.isEmpty()) {
            if (Math.random() < 0.3 * divergenceStrength) {
            }
        }
        
        if (tick % 11 == 0 && diverged.size() > 1) {
            if (Math.random() < 0.2 * divergenceStrength) {
                int index = (int) (Math.random() * diverged.size());
                diverged.remove(index);
            }
        }
        
        return diverged;
    }

    private static boolean isValidCollisionEntity(Entity entity) {
        if (entity == null) {
            return false;
        }
        
        if (entity instanceof ArmorStandEntity) {
            return false;
        }
        
        if (!(entity instanceof LivingEntity) && !(entity instanceof BoatEntity)) {
            return false;
        }
        
        return true;
    }

    private static float getYaw() {
        return 0.0f;
    }

    public static float calculateBypassCoefficient(String tactic, int tick) {
        switch (tactic) {
            case "aggressive":
                return 1.0f + (float) Math.sin(tick * 0.1) * 0.3f;
                
            case "stealth":
                return 0.5f + (float) Math.sin(tick * 0.05) * 0.1f;
                
            case "adaptive":
                float base = 0.7f;
                float adapt = (float) Math.sin(tick * 0.07) * 0.2f;
                float random = (float) (Math.random() * 0.1f);
                return base + adapt + random;
                
            default:
                return 1.0f;
        }
    }

    private static double getDistanceSquared(Vec3d pos, Entity entity) {
        double dx = pos.x - entity.getX();
        double dy = pos.y - entity.getY();
        double dz = pos.z - entity.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    private static double getDistance(Vec3d pos, Entity entity) {
        return Math.sqrt(getDistanceSquared(pos, entity));
    }
    

}