package pryaniki.modules.impl.combat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.EntitySpawnS2CPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.repository.friend.FriendUtils;

import java.util.*;

public class TargetPearl extends ModuleStructure {

    public static TargetPearl getInstance() {
        return Instance.get(TargetPearl.class);
    }

    private final SliderSettings aimDelay = new SliderSettings("Задержка прицела мс",
            "Сколько мс ждать перед броском жемчуга")
            .range(0f, 300f)
            .setValue(50f);

    private final SliderSettings minDistance = new SliderSettings("Мин. дистанция жемчуга",
            "Минимальное расстояние до жемчуга чтобы реагировать")
            .range(3f, 20f)
            .setValue(5f);

    private final SliderSettings maxDistance = new SliderSettings("Макс. дистанция жемчуга",
            "Максимальное расстояние до жемчуга чтобы реагировать")
            .range(5f, 64f)
            .setValue(40f);

    private final BooleanSetting ignoreFriends = new BooleanSetting("Игнорировать друзей",
            "Не кидать жемчуги на игроков из списка друзей")
            .setValue(true);

    private final BooleanSetting mirrorThrow = new BooleanSetting("Зеркальный бросок",
            "Кидать пёрку в ту же точку куда летит пёрка врага")
            .setValue(false);

    private final Map<Integer, String> pearlOwners   = new HashMap<>();
    private final Set<Integer>         trackedPearls = new HashSet<>();

    private int     pearlsToThrow  = 0;
    private int     pearlsThrown   = 0;
    private Vec3d   targetPosition = null;
    private long    aimStartTime   = 0L;
    private float   targetYaw      = 0f;
    private float   targetPitch    = 0f;
    private int     lastThrowTick  = 0;
    public  boolean isThrowing     = false;

    public TargetPearl() {
        super("TargetPearl", ModuleCategory.COMBAT);
        settings(aimDelay, minDistance, maxDistance, ignoreFriends, mirrorThrow);
    }

    @Override
    public void deactivate() {
        resetState();
    }

    @EventHandler
    public void onPacket(PacketEvent event) {
        if (mc.player == null || mc.world == null) return;
        if (!(event.getPacket() instanceof EntitySpawnS2CPacket packet)) return;
        if (packet.getEntityType() != EntityType.ENDER_PEARL) return;

        int pearlId = packet.getEntityId();
        if (pearlOwners.containsKey(pearlId)) return;

        double spawnX = packet.getX();
        double spawnY = packet.getY();
        double spawnZ = packet.getZ();

        PlayerEntity closest = null;
        double closestDist = 9.0;

        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player) continue;
            double distSq = player.squaredDistanceTo(spawnX, spawnY, spawnZ);
            if (distSq < closestDist) {
                closestDist = distSq;
                closest = player;
            }
        }

        pearlOwners.put(pearlId, closest != null ? closest.getName().getString() : "");
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (mc.player == null || mc.world == null) return;

        cleanupDeadPearls();

        if (isOwnPearlActive()) { resetState(); return; }
        if (!hasPearlsInHotbar()) { resetState(); return; }

        int newPearls = countNewPearls();
        if (newPearls > 0) pearlsToThrow += newPearls;

        if (pearlsToThrow > pearlsThrown && !isThrowing && targetPosition == null && !isOwnPearlActive()) {
            EnderPearlEntity pearl = findValidPearl();
            if (pearl != null) prepareThrow(pearl);
        }

        if (targetPosition != null && System.currentTimeMillis() - aimStartTime >= (long) aimDelay.getValue()) {
            boolean thrown = throwPearl();
            if (thrown) {
                pearlsThrown++;
                lastThrowTick = mc.player.age;
            }
            resetAim();
        }
    }

    private void prepareThrow(EnderPearlEntity pearl) {
        if (!hasPearlsInHotbar()) return;

        Vec3d landingPos = simulatePearlLanding(pearl);
        if (landingPos == null) {
            pearlsThrown++;
            return;
        }

        double distSq = mc.player.squaredDistanceTo(landingPos.x, landingPos.y, landingPos.z);
        if (distSq < minDistance.getValue() * minDistance.getValue()) {
            pearlsThrown++;
            return;
        }

        float[] angles = findBestThrowAngles(landingPos);
        if (angles == null) {
            pearlsThrown++;
            return;
        }

        targetYaw      = angles[0];
        targetPitch    = angles[1];
        targetPosition = landingPos;
        aimStartTime   = System.currentTimeMillis();
        isThrowing     = true;
    }

    private Vec3d simulatePearlLanding(EnderPearlEntity pearl) {
        Vec3d pos    = new Vec3d(pearl.getX(), pearl.getY(), pearl.getZ());
        Vec3d motion = pearl.getVelocity();

        for (int i = 0; i < 300; i++) {
            Vec3d nextPos = pos.add(motion);
            motion = new Vec3d(motion.x * 0.99, motion.y * 0.99 - 0.03, motion.z * 0.99);

            BlockHitResult blockHit = mc.world.raycast(new RaycastContext(
                    pos, nextPos,
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    mc.player));

            if (blockHit.getType() != HitResult.Type.MISS) {
                return blockHit.getPos();
            }

            Entity entityHit = getEntityOnPath(pos, nextPos, pearl);
            if (entityHit != null) {
                return null;
            }

            if (nextPos.y <= mc.world.getBottomY()) return nextPos;
            pos = nextPos;
        }
        return pos;
    }

    private Vec3d simulateOwnThrow(float yaw, float pitch, Vec3d startPos, Vec3d playerVelocity) {
        double yawRad   = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);

        double vx = -Math.sin(yawRad) * Math.cos(pitchRad) * 1.5;
        double vy = -Math.sin(pitchRad) * 1.5;
        double vz =  Math.cos(yawRad)  * Math.cos(pitchRad) * 1.5;

        Vec3d pos = startPos;
        Vec3d vel = new Vec3d(vx + playerVelocity.x, vy + playerVelocity.y, vz + playerVelocity.z);

        for (int i = 0; i < 300; i++) {
            Vec3d nextPos = pos.add(vel);
            vel = new Vec3d(vel.x * 0.99, vel.y * 0.99 - 0.03, vel.z * 0.99);

            BlockHitResult blockHit = mc.world.raycast(new RaycastContext(
                    pos, nextPos,
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    mc.player));

            if (blockHit.getType() != HitResult.Type.MISS) {
                return blockHit.getPos();
            }

            Entity entityHit = getEntityOnPath(pos, nextPos, null);
            if (entityHit != null) {
                return entityHit.getBoundingBox().getCenter();
            }

            if (nextPos.y <= mc.world.getBottomY()) return nextPos;
            pos = nextPos;
        }
        return pos;
    }

    private float[] findBestThrowAngles(Vec3d targetPos) {
        Vec3d eyePos   = mc.player.getEyePos();
        Vec3d velocity = mc.player.getVelocity();

        Vec3d dir = targetPos.subtract(eyePos);
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));

        float bestPitch   = Float.MAX_VALUE;
        double bestDist   = Double.MAX_VALUE;


        float roughBest = 0f;
        double roughDist = Double.MAX_VALUE;
        for (float pitch = -85f; pitch <= 85f; pitch += 2f) {
            Vec3d landing = simulateOwnThrow(yaw, pitch, eyePos, velocity);
            double dist = landing.squaredDistanceTo(targetPos);
            if (dist < roughDist) {
                roughDist = dist;
                roughBest = pitch;
            }
        }


        for (float pitch = roughBest - 3f; pitch <= roughBest + 3f; pitch += 0.1f) {
            Vec3d landing = simulateOwnThrow(yaw, pitch, eyePos, velocity);
            double dist = landing.squaredDistanceTo(targetPos);
            if (dist < bestDist) {
                bestDist  = dist;
                bestPitch = pitch;
            }
        }

        if (bestPitch == Float.MAX_VALUE) return null;
        if (bestDist > 9.0) return null;

        return new float[]{yaw, bestPitch};
    }

    private Entity getEntityOnPath(Vec3d from, Vec3d to, Entity exclude) {
        if (mc.world == null) return null;
        Box searchBox = new Box(from, to).expand(0.3);
        Entity found = null;
        double minDist = Double.MAX_VALUE;

        for (Entity entity : mc.world.getEntitiesByClass(Entity.class, searchBox, e ->
                e != mc.player && e != exclude && e.isAlive() && !(e instanceof EnderPearlEntity))) {
            Optional<Vec3d> hit = entity.getBoundingBox().expand(0.3).raycast(from, to);
            if (hit.isPresent()) {
                double dist = from.squaredDistanceTo(hit.get());
                if (dist < minDist) {
                    minDist = dist;
                    found = entity;
                }
            }
        }
        return found;
    }

    private void cleanupDeadPearls() {
        Set<Integer> existingIds = new HashSet<>();
        for (Entity entity : mc.world.getEntities()) {
            if (entity instanceof EnderPearlEntity) existingIds.add(entity.getId());
        }
        pearlOwners.keySet().removeIf(id -> !existingIds.contains(id));
        trackedPearls.removeIf(id -> !existingIds.contains(id));
    }

    private boolean isPearlFromFriend(EnderPearlEntity pearl) {
        if (!ignoreFriends.isValue()) return false;
        String ownerName = pearlOwners.get(pearl.getId());
        if (ownerName == null || ownerName.isEmpty()) return false;
        return FriendUtils.isFriend(ownerName);
    }

    private boolean isOwnPearlActive() {
        if (mc.player.age - lastThrowTick > 20) return false;
        for (Entity entity : mc.world.getEntities()) {
            if (entity instanceof EnderPearlEntity pearl) {
                String owner = pearlOwners.get(pearl.getId());
                if (owner != null && owner.isEmpty()) return true;
            }
        }
        return false;
    }

    private boolean hasPearlsInHotbar() {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == Items.ENDER_PEARL) return true;
        }
        return false;
    }

    private int countNewPearls() {
        int count = 0;
        double minDist = minDistance.getValue();
        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof EnderPearlEntity pearl)) continue;
            if (trackedPearls.contains(pearl.getId())) continue;
            String owner = pearlOwners.get(pearl.getId());
            if (owner != null && owner.isEmpty()) continue;
            if (isPearlFromFriend(pearl)) continue;
            if (mc.player.squaredDistanceTo(pearl) < minDist * minDist) continue;
            count++;
            trackedPearls.add(pearl.getId());
        }
        return count;
    }

    private EnderPearlEntity findValidPearl() {
        EnderPearlEntity closest = null;
        double closestDist = Double.MAX_VALUE;
        double minDist = minDistance.getValue();
        double maxDist = maxDistance.getValue();

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof EnderPearlEntity pearl)) continue;
            String owner = pearlOwners.get(pearl.getId());
            if (owner != null && owner.isEmpty()) continue;
            if (isPearlFromFriend(pearl)) continue;
            double distSq = mc.player.squaredDistanceTo(pearl);
            if (distSq < minDist * minDist || distSq > maxDist * maxDist) continue;
            if (distSq < closestDist) {
                closestDist = distSq;
                closest = pearl;
            }
        }
        return closest;
    }

    private boolean throwPearl() {
        int pearlSlot = findPearlSlot();
        if (pearlSlot == -1) return false;

        int oldSlot = InventoryUtils.currentSlot();
        try {
            mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(pearlSlot));
            mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                    targetYaw, targetPitch, mc.player.isOnGround(), mc.player.horizontalCollision));
            mc.player.networkHandler.sendPacket(
                    new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, 0, targetYaw, targetPitch));
            mc.player.swingHand(Hand.MAIN_HAND);
        } finally {
            mc.player.networkHandler.sendPacket(new UpdateSelectedSlotC2SPacket(oldSlot));
            isThrowing = false;
        }
        return true;
    }

    private int findPearlSlot() {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == Items.ENDER_PEARL) return i;
        }
        return -1;
    }

    private void resetAim() {
        targetPosition = null;
        targetYaw      = 0f;
        targetPitch    = 0f;
    }

    private void resetState() {
        resetAim();
        pearlsToThrow = 0;
        pearlsThrown  = 0;
        trackedPearls.clear();
        pearlOwners.clear();
        isThrowing    = false;
    }
}