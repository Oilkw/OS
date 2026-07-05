

package pryaniki.modules.impl.movement;

import java.util.stream.Stream;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.player.PlayerSimulation;
import pryaniki.util.string.PlayerInteractionHelper;
import pryaniki.util.timer.StopWatch;

public class Spider
extends ModuleStructure {
    private final StopWatch stopWatch = new StopWatch();
    private final SelectSetting mode = new SelectSetting("Режим", "Выбирает режим").value("SpookyTime", "FunTime", "Slime Block", "Water Bucket").selected("Slime Block");
    private final SliderSettings delay = new SliderSettings("Задержка", "Задержка использования ведра").range(0.1f, 1.0f).setValue(0.31f).visible(() -> this.mode.isSelected("Water Bucket"));
    private final BooleanSetting silentUse = new BooleanSetting("Брать ведро невидимо", "Визуально брать ведро").setValue(true).visible(() -> this.mode.isSelected("Water Bucket"));
    private final StopWatch waterTimer = new StopWatch();
    private int cooldown;
    private boolean startSetPitch = false;
    private int originalSlot = -1;

    public Spider() {
        super("Spider", ModuleCategory.MOVEMENT);
        this.settings(this.mode, this.delay, this.silentUse);
    }

    @Override
    public void activate() {
        this.waterTimer.reset();
        if (Spider.mc.player != null) {
            this.originalSlot = InventoryUtils.currentSlot();
        }
    }

    private Block getBlockState(BlockPos blockPos) {
        return Spider.mc.world.getBlockState(blockPos).getBlock();
    }

    @Override
    public void deactivate() {
        if (this.mode.isSelected("Slime Block")) {
            Spider.mc.options.jumpKey.setPressed(false);
        }
        if (this.mode.isSelected("Water Bucket") && this.originalSlot != -1 && Spider.mc.player != null) {
            InventoryUtils.selectSlot(this.originalSlot);
        }
        this.originalSlot = -1;
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (Spider.mc.player == null || Spider.mc.world == null) {
            return;
        }
        if (this.mode.isSelected("FunTime")) {
            this.handleFunTimeMode();
        }
        if (this.mode.isSelected("Water Bucket")) {
            this.handleWaterBucketMode();
        }
        if (this.mode.isSelected("SpookyTime") && this.stopWatch.finished(310.0)) {
            this.handleSpookyTimeMode();
        }
        if (this.mode.isSelected("Slime Block")) {
            this.handleSlimeBlock();
        }
    }

    private void handleFunTimeMode() {
        if (Spider.mc.options.jumpKey.isPressed()) {
            return;
        }
        Box playerBox = Spider.mc.player.getBoundingBox().expand(-0.001);
        Box box = new Box(playerBox.minX, playerBox.minY, playerBox.minZ, playerBox.maxX, playerBox.minY + 0.5, playerBox.maxZ);
        if (this.stopWatch.finished(400.0) && PlayerInteractionHelper.isBox(box, this::hasCollision)) {
            box = new Box(playerBox.minX - 0.3, playerBox.minY + 1.0, playerBox.minZ - 0.3, playerBox.maxX, playerBox.maxY, playerBox.maxZ);
            if (PlayerInteractionHelper.isBox(box, this::hasCollision)) {
                Spider.mc.player.setOnGround(true);
                Spider.mc.player.setVelocity(Spider.mc.player.getVelocity().x, 0.6, Spider.mc.player.getVelocity().z);
            } else {
                Spider.mc.player.setOnGround(true);
                Spider.mc.player.jump();
            }
        }
    }

    private void handleWaterBucketMode() {
        if (Spider.mc.player.isTouchingWater()) {
            Spider.mc.player.setVelocity(Spider.mc.player.getVelocity().x, 0.3, Spider.mc.player.getVelocity().z);
        } else {
            boolean hasWaterBucket;
            int waterSlot = InventoryUtils.findItemInHotbar(Items.WATER_BUCKET);
            if (this.silentUse.isValue()) {
                hasWaterBucket = waterSlot != -1 || Spider.mc.player.getMainHandStack().getItem() == Items.WATER_BUCKET || InventoryUtils.findItemAnywhere(Items.WATER_BUCKET) != -1;
            } else {
                boolean bl = hasWaterBucket = waterSlot != -1 || Spider.mc.player.getMainHandStack().getItem() == Items.WATER_BUCKET;
            }
            if (hasWaterBucket && Spider.mc.player.horizontalCollision && this.waterTimer.finished((long)(this.delay.getValue() * 1000.0f))) {
                Spider.mc.player.setPitch(75.0f);
                if (this.silentUse.isValue()) {
                    InventoryUtils.silentUseItem(Items.WATER_BUCKET);
                } else if (waterSlot != -1) {
                    InventoryUtils.selectSlot(waterSlot);
                    InventoryUtils.use(Hand.MAIN_HAND);
                } else {
                    InventoryUtils.use(Hand.MAIN_HAND);
                }
                Spider.mc.player.setVelocity(Spider.mc.player.getVelocity().x, 0.43, Spider.mc.player.getVelocity().z);
                this.waterTimer.reset();
            }
        }
    }

    private void handleSpookyTimeMode() {
        if (Spider.mc.player.getMainHandStack().getItem() == Items.WATER_BUCKET && Spider.mc.player.horizontalCollision) {
            Spider.mc.player.networkHandler.sendPacket((Packet)new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, 0, Spider.mc.player.getYaw(), Spider.mc.player.getPitch()));
            Spider.mc.player.networkHandler.sendPacket((Packet)new HandSwingC2SPacket(Hand.MAIN_HAND));
            Spider.mc.player.setVelocity(Spider.mc.player.getVelocity().x, 0.35, Spider.mc.player.getVelocity().z);
        }
        this.stopWatch.reset();
    }

    private void handleSlimeBlock() {
        BlockPos playerPos = Spider.mc.player.getBlockPos();
        BlockPos[] adjacentBlocks = new BlockPos[]{playerPos.east(), playerPos.west(), playerPos.north(), playerPos.south()};
        boolean hasAdjacentSlime = false;
        for (BlockPos pos : adjacentBlocks) {
            if (this.getBlockState(pos) != Blocks.SLIME_BLOCK) continue;
            hasAdjacentSlime = true;
            break;
        }
        if (!hasAdjacentSlime || !Spider.mc.player.horizontalCollision || Spider.mc.player.getVelocity().y <= -1.0) {
            return;
        }
        HitResult crosshair = Spider.mc.crosshairTarget;
        if (crosshair instanceof BlockHitResult) {
            BlockHitResult blockHit = (BlockHitResult)crosshair;
            Direction face = blockHit.getSide();
            BlockPos targetPos = blockHit.getBlockPos();
            if (this.getBlockState(targetPos) == Blocks.AIR) {
                return;
            }
            int slimeSlot = this.findHotbarSlot(Items.SLIME_BLOCK);
            if (slimeSlot != -1) {
                InventoryUtils.selectSlot(slimeSlot);
                this.startSetPitch = true;
                Spider.mc.player.setPitch(54.0f);
                BlockHitResult interaction = new BlockHitResult(blockHit.getPos(), face, targetPos, false);
                Spider.mc.interactionManager.interactBlock(Spider.mc.player, Hand.MAIN_HAND, interaction);
                Spider.mc.player.swingHand(Hand.MAIN_HAND);
                if ((double)this.cooldown >= 0.5) {
                    Spider.mc.player.setVelocity(Spider.mc.player.getVelocity().x, 0.63, Spider.mc.player.getVelocity().z);
                    this.cooldown = 0;
                } else {
                    ++this.cooldown;
                }
            }
        }
    }

    private int findHotbarSlot(Item item) {
        for (int i = 0; i < 9; ++i) {
            if (Spider.mc.player.getInventory().getStack(i).getItem() != item) continue;
            return i;
        }
        return -1;
    }

    private int findHotbarBlockSlot() {
        for (int i = 0; i < 9; ++i) {
            if (!(Spider.mc.player.getInventory().getStack(i).getItem() instanceof BlockItem)) continue;
            return i;
        }
        return -1;
    }

    private boolean canPlace(ItemStack stack) {
        BlockPos blockPos = this.getBlockPos();
        if (blockPos.getY() >= Spider.mc.player.getBlockY()) {
            return false;
        }
        BlockItem blockItem = (BlockItem)stack.getItem();
        VoxelShape shape = blockItem.getBlock().getDefaultState().getCollisionShape((BlockView)Spider.mc.world, blockPos);
        if (shape.isEmpty()) {
            return false;
        }
        Box box = shape.getBoundingBox().offset(blockPos);
        return !box.intersects(Spider.mc.player.getBoundingBox()) && box.intersects(PlayerSimulation.simulateLocalPlayer((int)4).boundingBox);
    }

    private BlockPos findPos() {
        BlockPos blockPos = this.getBlockPos();
        if (Spider.mc.world.getBlockState(blockPos).isSolid()) {
            return BlockPos.ORIGIN;
        }
        return Stream.of(blockPos.west(), blockPos.east(), blockPos.south(), blockPos.north()).filter(pos -> Spider.mc.world.getBlockState(pos).isSolid()).findFirst().orElse(BlockPos.ORIGIN);
    }

    private BlockPos getBlockPos() {
        return BlockPos.ofFloored((Position)PlayerSimulation.simulateLocalPlayer((int)1).pos.add(0.0, -0.001, 0.0));
    }

    private boolean hasCollision(BlockPos blockPos) {
        return !Spider.mc.world.getBlockState(blockPos).getCollisionShape((BlockView)Spider.mc.world, blockPos).isEmpty();
    }

    public void setCooldown(int cooldown) {
        this.cooldown = cooldown;
    }

    public void setStartSetPitch(boolean startSetPitch) {
        this.startSetPitch = startSetPitch;
    }

    public void setOriginalSlot(int originalSlot) {
        this.originalSlot = originalSlot;
    }

    public StopWatch getStopWatch() {
        return this.stopWatch;
    }

    public SelectSetting getMode() {
        return this.mode;
    }

    public SliderSettings getDelay() {
        return this.delay;
    }

    public BooleanSetting getSilentUse() {
        return this.silentUse;
    }

    public StopWatch getWaterTimer() {
        return this.waterTimer;
    }

    public int getCooldown() {
        return this.cooldown;
    }

    public boolean isStartSetPitch() {
        return this.startSetPitch;
    }

    public int getOriginalSlot() {
        return this.originalSlot;
    }
}


