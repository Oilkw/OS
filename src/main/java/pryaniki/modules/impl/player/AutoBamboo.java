package pryaniki.modules.impl.player;

import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import pryaniki.Initialization;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.animations.Animation;
import pryaniki.util.animations.Direction;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AutoBamboo extends ModuleStructure {
    private final SliderSettings searchRange = new SliderSettings("Радиус поиска", "Дальность поиска стеблей бамбука вокруг").range(1.0f, 10.0f).setValue(6.0f);
    private final SliderSettings attackRange = new SliderSettings("Радиус удара", "Предельная дистанция до ближайшего стебля").range(1.0f, 5.0f).setValue(2.0f);
    private final SliderSettings breakDelay = new SliderSettings("Задержка (мс)", "Задержка между сломами").range(100, 1000).setValue(300).setInteger(true);

    private long lastBreakTime;
    private BlockPos currentTarget;
    private int skipIndex;
    private int stuckTicks;
    private long startTime;

    public AutoBamboo() {
        super("AutoBamboo", "ФАРМ БАМБУКА ФРИ", ModuleCategory.PLAYER);
        this.settings(this.searchRange, this.attackRange, this.breakDelay);
    }

    @Override
    public void activate() {
        this.lastBreakTime = System.currentTimeMillis();
        this.currentTarget = null;
        this.skipIndex = 0;
        this.stuckTicks = 0;
        this.startTime = System.currentTimeMillis();
    }

    @Override
    public void deactivate() {
        this.stopMoving();
    }

    private void enableBinds() {
        pryaniki.events.api.EventManager.register(this);
    }

    private void disableBinds() {
        pryaniki.events.api.EventManager.unregister(this);
    }

    @pryaniki.events.api.EventHandler
    public void onTick(TickEvent event) {
        if (mc.player == null || mc.world == null) return;

        if (System.currentTimeMillis() - this.startTime > 10000) {
            this.stuckTicks = 0;
            this.skipIndex = 0;
            this.currentTarget = null;
            this.startTime = System.currentTimeMillis();
        }

        float searchR = this.searchRange.getValue();
        float hitR = this.attackRange.getValue();
        BlockPos playerPos = BlockPos.ofFloored(mc.player.getEntityPos());
        List<BlockPos> targets = this.findBambooTargets(playerPos, searchR);

        if (targets.isEmpty()) {
            this.stopMoving();
            this.currentTarget = null;
            return;
        }

        targets.sort(Comparator.comparingDouble(pos -> mc.player.getEntityPos().squaredDistanceTo(Vec3d.ofCenter(pos))));

        if (mc.player.horizontalCollision) {
            this.stuckTicks += 3;
        }

        int idx = Math.min(this.skipIndex, targets.size() - 1);
        BlockPos nearest = targets.get(idx);
        Vec3d playerVec = mc.player.getEntityPos();
        Vec3d approachPos = this.findApproachPos(nearest, playerVec);
        double distToBlock = mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(nearest));

        if (distToBlock > hitR) {
            this.walkTowards(approachPos);
        } else {
            this.stopMoving();
            if (System.currentTimeMillis() - this.lastBreakTime >= this.breakDelay.getValue()) {
                this.breakBamboo(nearest);
                this.lastBreakTime = System.currentTimeMillis();
                this.skipIndex = 0;
                this.stuckTicks = 0;
            }
        }
    }

    private List<BlockPos> findBambooTargets(BlockPos playerPos, float r) {
        List<BlockPos> targets = new ArrayList<>();
        int radius = (int) r;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                for (int y = -3; y <= 5; y++) {
                    BlockPos pos = playerPos.add(x, y, z);
                    if (mc.world.getBlockState(pos).isOf(Blocks.BAMBOO)) {
                        BlockPos below = pos.down();
                        if (mc.world.getBlockState(below).isOf(Blocks.BAMBOO)) {
                            BlockPos twoBelow = below.down();
                            if (!mc.world.getBlockState(twoBelow).isOf(Blocks.BAMBOO)) {
                                double dist = mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(pos));
                                if (dist <= r + 1.5) {
                                    targets.add(pos);
                                }
                            }
                        }
                    }
                }
            }
        }
        return targets;
    }

    private Vec3d findApproachPos(BlockPos target, Vec3d playerPos) {
        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}};
        Vec3d best = null;
        double bestDist = Double.MAX_VALUE;
        for (int[] off : offsets) {
            BlockPos candidate = target.add(off[0], 0, off[1]);
            if (this.isFreeCell(candidate)) {
                Vec3d pos = new Vec3d(candidate.getX() + 0.5, playerPos.y, candidate.getZ() + 0.5);
                double dist = playerPos.distanceTo(pos);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos;
                }
            }
        }
        if (best == null) {
            return new Vec3d(target.getX() + 0.5, playerPos.y, target.getZ() + 0.5);
        }
        return best;
    }

    private boolean isFreeCell(BlockPos pos) {
        boolean feetFree = !mc.world.getBlockState(pos).isSolid() && !mc.world.getBlockState(pos).isOf(Blocks.BAMBOO);
        boolean headFree = !mc.world.getBlockState(pos.up()).isSolid() && !mc.world.getBlockState(pos.up()).isOf(Blocks.BAMBOO);
        return feetFree && headFree;
    }

    private void walkTowards(Vec3d approachPos) {
        Vec3d playerPos = mc.player.getEntityPos();
        double dx = approachPos.x - playerPos.x;
        double dz = approachPos.z - playerPos.z;
        float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;

        if (mc.player.horizontalCollision) {
            long t = System.currentTimeMillis() / 500L;
            targetYaw += (t % 2 == 0) ? 30 : -30;
        }

        float currentYaw = mc.player.getYaw();
        float diff = (targetYaw - currentYaw + 540) % 360 - 180;
        mc.player.setYaw(currentYaw + diff * 0.5f);
        mc.options.forwardKey.setPressed(true);
        mc.options.jumpKey.setPressed(false);
    }

    private void stopMoving() {
        if (mc.player != null) {
            mc.options.forwardKey.setPressed(false);
        }
    }

    private void breakBamboo(BlockPos target) {
        Vec3d eyePos = mc.player.getEyePos();
        Vec3d blockCenter = Vec3d.ofCenter(target);
        double dx = blockCenter.x - eyePos.x;
        double dy = blockCenter.y - eyePos.y;
        double dz = blockCenter.z - eyePos.z;
        double hDist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, hDist)));

        mc.player.setYaw(yaw);
        mc.player.setPitch(pitch);
        mc.player.swingHand(Hand.MAIN_HAND);

        BlockPos down = target.down();
        mc.interactionManager.attackBlock(down, net.minecraft.util.math.Direction.UP);
        mc.interactionManager.cancelBlockBreaking();
    }
}
