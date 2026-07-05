package pryaniki.modules.impl.player;

import java.util.Random;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.timer.TimerUtil;

public class AutoFarm extends ModuleStructure {
    private final BooleanSetting rotations = new BooleanSetting("Ротация", "Наводиться на растительность");
    private final SliderSettings rotationSpeed = new SliderSettings("Скорость Ротации", "Скорость Ротации").range(1.0f, 30.0f).setValue(30.0f);
    private final SliderSettings delay = new SliderSettings("Задержка", "Задержка копания бля").range(50, 500).setValue(50);
    private final SliderSettings range = new SliderSettings("Радиус", "Радиус фармЫ").range(2.0f, 10.0f).setValue(5.5f);
    private final BooleanSetting packetMine = new BooleanSetting("Пакеты ломать ломать боболи", "Пакетно ломать");
    private final BooleanSetting autoMove = new BooleanSetting("Авто ходьба", "Читы сами ходить стрейфы");
    
    private final TimerUtil actionTimer = new TimerUtil();
    private final TimerUtil rotationTimer = new TimerUtil();
    private final Random random = new Random();
    
    private BlockPos currentTarget;
    private float targetYaw;
    private float targetPitch;
    private boolean rotating;
    private int nextDelay;
    private boolean isHarvesting = false;
    
    private final BlockPos point1 = new BlockPos(18, 50, 91);
    private final BlockPos point2 = new BlockPos(3, 50, 106);
    private BlockPos currentDestination;
    private boolean movingToPoint2 = true;

    public AutoFarm() {
        super("AutoFarm", "Automatically farms crops", ModuleCategory.PLAYER);
        this.settings(rotations, rotationSpeed, delay, range, packetMine, autoMove);
    }

    @Override
    public void activate() {
        nextDelay = delay.getInt();
        isHarvesting = false;
        currentDestination = movingToPoint2 ? point2 : point1;
    }

    @Override
    public void deactivate() {
        rotating = false;
        isHarvesting = false;
        releaseMovementKeys();
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (mc.player != null && mc.world != null) {
            if (!isHarvesting && hasReachedDestination()) {
                switchDestination();
            }

            if (actionTimer.hasTimeElapsed(nextDelay) && !rotating) {
                findAndHarvestCrops();
            }

            if (rotations.isValue() && rotating) {
                handleRotations();
            }

            if (autoMove.isValue() && !isHarvesting && !rotating) {
                moveTowardsDestination();
            } else {
                releaseMovementKeys();
            }
        }
    }

    private boolean hasReachedDestination() {
        if (currentDestination == null) {
            return false;
        }
        Vec3d playerPos = mc.player.getEntityPos();
        double dx = playerPos.x - currentDestination.getX();
        double dz = playerPos.z - currentDestination.getZ();
        return Math.sqrt(dx * dx + dz * dz) < 1.5;
    }

    private void switchDestination() {
        movingToPoint2 = !movingToPoint2;
        currentDestination = movingToPoint2 ? point2 : point1;
        isHarvesting = false;
        rotating = false;
    }

    private void findAndHarvestCrops() {
        BlockPos playerPos = mc.player.getBlockPos();
        double rangeVal = range.getValue();
        BlockPos nearestMature = null;
        double nearestDist = Double.MAX_VALUE;

        for (int x = (int)(-rangeVal); (double)x <= rangeVal; ++x) {
            for (int y = -1; y <= 1; ++y) {
                for (int z = (int)(-rangeVal); (double)z <= rangeVal; ++z) {
                    BlockPos checkPos = playerPos.add(x, y, z);
                    BlockState state = mc.world.getBlockState(checkPos);
                    
                    if (state.getBlock() == Blocks.POTATOES && 
                        state.getBlock() instanceof CropBlock &&
                        ((CropBlock)state.getBlock()).getAge(state) == 7) {
                        double dist = mc.player.squaredDistanceTo(Vec3d.ofCenter(checkPos));
                        if (dist < nearestDist) {
                            nearestDist = dist;
                            nearestMature = checkPos;
                        }
                    }
                }
            }
        }

        if (nearestMature != null) {
            isHarvesting = true;
            currentTarget = nearestMature;
            releaseMovementKeys();
            harvestCrop(nearestMature);
            actionTimer.reset();
            nextDelay = delay.getInt() + random.nextInt(50);
        } else if (isHarvesting) {
            isHarvesting = false;
            currentTarget = null;
        }
    }

    private void moveTowardsDestination() {
        if (mc.player != null && currentDestination != null) {
            Vec3d playerPos = mc.player.getEntityPos();
            double dx = currentDestination.getX() - playerPos.x;
            double dz = currentDestination.getZ() - playerPos.z;
            double distance = Math.sqrt(dx * dx + dz * dz);
            
            if (distance < 1.0) {
                releaseMovementKeys();
            } else {
                double targetYawRad = Math.atan2(dz, dx);
                float targetYaw = (float)Math.toDegrees(targetYawRad) - 90.0f;
                targetYaw = wrapAngle(targetYaw);
                float currentYaw = mc.player.getYaw();
                float yawDiff = wrapAngle(targetYaw - currentYaw);
                float maxRot = rotationSpeed.getValue();
                float newYaw;
                
                if (Math.abs(yawDiff) > maxRot) {
                    newYaw = currentYaw + Math.signum(yawDiff) * maxRot;
                } else {
                    newYaw = currentYaw + yawDiff;
                }

                mc.player.setYaw(newYaw);
                releaseMovementKeys();
                
                if (Math.abs(wrapAngle(targetYaw - newYaw)) < 45.0f) {
                    mc.options.forwardKey.setPressed(true);
                }
            }
        }
    }

    private void releaseMovementKeys() {
        mc.options.forwardKey.setPressed(false);
        mc.options.backKey.setPressed(false);
        mc.options.leftKey.setPressed(false);
        mc.options.rightKey.setPressed(false);
    }

    private void harvestCrop(BlockPos pos) {
        if (rotations.isValue()) {
            setRotations(pos);
            rotating = true;
        } else {
            breakBlock(pos);
        }
    }

    private void setRotations(BlockPos pos) {
        Vec3d targetVec = Vec3d.ofCenter(pos);
        double diffX = targetVec.x - mc.player.getX();
        double diffY = targetVec.y - (mc.player.getY() + mc.player.getEyeHeight(mc.player.getPose()));
        double diffZ = targetVec.z - mc.player.getZ();
        double dist = Math.sqrt(diffX * diffX + diffZ * diffZ);
        targetYaw = (float)Math.toDegrees(Math.atan2(diffZ, diffX)) - 90.0f;
        targetPitch = (float)(-Math.toDegrees(Math.atan2(diffY, dist)));
    }

    private void handleRotations() {
        if (rotationTimer.hasTimeElapsed(50)) {
            float currentYaw = mc.player.getYaw();
            float currentPitch = mc.player.getPitch();
            float yawDiff = wrapAngle(targetYaw - currentYaw);
            float pitchDiff = wrapAngle(targetPitch - currentPitch);
            float rotSpeed = rotationSpeed.getValue();
            float newYaw = currentYaw + Math.signum(yawDiff) * Math.min(Math.abs(yawDiff), rotSpeed);
            float newPitch = currentPitch + Math.signum(pitchDiff) * Math.min(Math.abs(pitchDiff), rotSpeed);
            
            mc.player.setYaw(newYaw);
            mc.player.setPitch(newPitch);
            
            if (Math.abs(yawDiff) < 5.0f && Math.abs(pitchDiff) < 5.0f) {
                rotating = false;
                breakBlock(currentTarget);
            }

            rotationTimer.reset();
        }
    }

    private void breakBlock(BlockPos pos) {
        if (packetMine.isValue()) {
            mc.player.networkHandler.sendPacket(new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.START_DESTROY_BLOCK, pos, Direction.UP));
            mc.player.networkHandler.sendPacket(new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, pos, Direction.UP));
        }

        mc.interactionManager.attackBlock(pos, Direction.UP);
        mc.player.swingHand(Hand.MAIN_HAND);
        
        isHarvesting = false;
        rotating = false;
        actionTimer.reset();
        nextDelay = delay.getInt() + random.nextInt(50);
    }

    private float wrapAngle(float angle) {
        angle %= 360.0f;
        if (angle > 180.0f) {
            angle -= 360.0f;
        }
        if (angle < -180.0f) {
            angle += 360.0f;
        }
        return angle;
    }
}
