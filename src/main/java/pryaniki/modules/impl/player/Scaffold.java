package pryaniki.modules.impl.player;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.AttackEvent;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.aura.rotations.constructor.LinearConstructor;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.math.TaskPriority;
import pryaniki.util.timer.StopWatch;

public class Scaffold extends ModuleStructure {
    private static final List<Block> BLACKLIST = Arrays.asList(
            Blocks.CHEST,
            Blocks.TRAPPED_CHEST,
            Blocks.ENDER_CHEST,
            Blocks.CRAFTING_TABLE,
            Blocks.FURNACE,
            Blocks.BLAST_FURNACE,
            Blocks.SMOKER,
            Blocks.ANVIL,
            Blocks.CHIPPED_ANVIL,
            Blocks.DAMAGED_ANVIL,
            Blocks.SAND,
            Blocks.RED_SAND,
            Blocks.GRAVEL,
            Blocks.WHITE_SHULKER_BOX,
            Blocks.ORANGE_SHULKER_BOX,
            Blocks.MAGENTA_SHULKER_BOX,
            Blocks.LIGHT_BLUE_SHULKER_BOX,
            Blocks.YELLOW_SHULKER_BOX,
            Blocks.LIME_SHULKER_BOX,
            Blocks.PINK_SHULKER_BOX,
            Blocks.GRAY_SHULKER_BOX,
            Blocks.LIGHT_GRAY_SHULKER_BOX,
            Blocks.CYAN_SHULKER_BOX,
            Blocks.PURPLE_SHULKER_BOX,
            Blocks.BLUE_SHULKER_BOX,
            Blocks.BROWN_SHULKER_BOX,
            Blocks.GREEN_SHULKER_BOX,
            Blocks.RED_SHULKER_BOX,
            Blocks.BLACK_SHULKER_BOX
    );

    private final SelectSetting rotationMode = new SelectSetting("Rotation Mode", "Rotation mode").value("None", "Packet", "Silent").selected("Silent");
    private final SliderSettings placeDelay = new SliderSettings("Place Delay", "Delay between placements").range(0, 200).setValue(50.0f);
    private final BooleanSetting keepY = new BooleanSetting("Keep Y", "Keep initial scaffold height").setValue(true);
    private final BooleanSetting safeWalk = new BooleanSetting("Safe Walk", "Sneak near block edges").setValue(true);
    private final BooleanSetting placeInAir = new BooleanSetting("Place In Air", "Try to place without neighbour").setValue(false).visible(() -> this.rotationMode.isSelected("None"));
    private final BooleanSetting fakeLag = new BooleanSetting("Fake Lag", "Buffer outgoing packets while scaffolding").setValue(false);
    private final SliderSettings fakeLagDelay = new SliderSettings("Fake Lag Delay", "Packet release delay").range(50, 1000).setValue(250.0f).visible(this.fakeLag::isValue);
    private final List<Packet<?>> packets = new CopyOnWriteArrayList<>();
    private final StopWatch placeTimer = new StopWatch();
    private final StopWatch lagTimer = new StopWatch();
    private int originalSlot = -1;
    private int tickDelay;
    private int savedY;
    private boolean releasingPackets;

    public Scaffold() {
        super("Scaffold", "Automatically places blocks under you", ModuleCategory.PLAYER);
        this.settings(this.rotationMode, this.placeDelay, this.keepY, this.safeWalk, this.placeInAir, this.fakeLag, this.fakeLagDelay);
    }

    @Override
    public void activate() {
        if (mc.player == null || mc.world == null) {
            this.setState(false);
            return;
        }
        this.originalSlot = mc.player.getInventory().getSelectedSlot();
        this.savedY = MathHelper.floor(mc.player.getY() - 1.0);
        this.tickDelay = 0;
        this.placeTimer.reset();
        this.lagTimer.reset();
        this.packets.clear();
        this.releasingPackets = false;
    }

    @Override
    public void deactivate() {
        this.flushPackets();
        this.packets.clear();
        if (mc.player != null && this.originalSlot >= 0 && this.originalSlot < 9) {
            mc.player.getInventory().setSelectedSlot(this.originalSlot);
        }
        this.originalSlot = -1;
        this.releasingPackets = false;
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) {
            return;
        }
        if (this.fakeLag.isValue() && this.lagTimer.finished(this.fakeLagDelay.getValue())) {
            this.flushPackets();
            this.lagTimer.reset();
        }
        if (this.tickDelay > 0) {
            --this.tickDelay;
            return;
        }
        if (mc.player.isOnGround() && this.keepY.isValue()) {
            this.savedY = MathHelper.floor(mc.player.getY() - 1.0);
        }

        BlockPos target = this.getPredictedPos();
        if (!mc.world.getBlockState(target).isAir()) {
            return;
        }
        int slot = this.findBlockSlot();
        if (slot == -1) {
            return;
        }
        if (mc.player.getInventory().getSelectedSlot() != slot) {
            mc.player.getInventory().setSelectedSlot(slot);
        }
        if (!this.placeTimer.finished(this.placeDelay.getValue())) {
            return;
        }

        BlockHitResult hit = this.findHit(target);
        if (hit == null && this.rotationMode.isSelected("None") && this.placeInAir.isValue()) {
            hit = this.createAirPlacement(target);
        }
        if (hit == null) {
            return;
        }

        Turns rotation = this.rotationAt(hit.getPos());
        this.applyRotation(rotation);
        if (this.fakeLag.isValue()) {
            this.flushPackets();
            this.lagTimer.reset();
        }
        ActionResult result = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        if (result.isAccepted()) {
            mc.player.swingHand(Hand.MAIN_HAND);
            this.placeTimer.reset();
            this.tickDelay = 1;
        }
    }

    @EventHandler
    public void onInput(InputEvent event) {
        if (!this.safeWalk.isValue() || mc.player == null || mc.world == null || !mc.player.isOnGround()) {
            return;
        }
        BlockPos below = mc.player.getBlockPos().down();
        if (!mc.world.getBlockState(below).isAir()) {
            return;
        }
        PlayerInput input = event.getInput();
        event.setDirectional(input.forward(), input.backward(), input.left(), input.right(), true, input.sprint(), input.jump());
    }

    @EventHandler
    public void onPacket(PacketEvent event) {
        if (!this.fakeLag.isValue() || this.releasingPackets || mc.player == null || mc.world == null) {
            return;
        }
        Packet<?> packet = event.getPacket();
        if (!event.isSend()) {
            if (packet instanceof PlayerRespawnS2CPacket || packet instanceof GameJoinS2CPacket) {
                this.setState(false);
            }
            return;
        }
        if (packet instanceof PlayerInteractEntityC2SPacket) {
            this.flushPackets();
            this.lagTimer.reset();
            return;
        }
        if (packet instanceof ClientStatusC2SPacket status && status.getMode() == ClientStatusC2SPacket.Mode.PERFORM_RESPAWN) {
            this.setState(false);
            return;
        }
        if (this.shouldLagPacket(packet)) {
            this.packets.add(packet);
            event.cancel();
        }
    }

    @EventHandler
    public void onAttack(AttackEvent event) {
        if (this.fakeLag.isValue()) {
            this.flushPackets();
            this.lagTimer.reset();
        }
    }

    private void flushPackets() {
        if (this.packets.isEmpty() || mc.getNetworkHandler() == null) {
            return;
        }
        this.releasingPackets = true;
        for (Packet<?> packet : this.packets) {
            mc.getNetworkHandler().sendPacket(packet);
        }
        this.packets.clear();
        this.releasingPackets = false;
    }

    private boolean shouldLagPacket(Packet<?> packet) {
        return packet instanceof PlayerMoveC2SPacket;
    }

    private void applyRotation(Turns rotation) {
        if (this.rotationMode.isSelected("None")) {
            return;
        }
        if (this.rotationMode.isSelected("Packet")) {
            mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.Full(
                    mc.player.getX(),
                    mc.player.getY(),
                    mc.player.getZ(),
                    rotation.getYaw(),
                    rotation.getPitch(),
                    mc.player.isOnGround(),
                    mc.player.horizontalCollision
            ));
            return;
        }
        TurnsConfig config = new TurnsConfig(new LinearConstructor(), true, true);
        TurnsConnection.INSTANCE.rotateTo(rotation, 3, config, TaskPriority.HIGH_IMPORTANCE_1, this);
    }

    private BlockPos getPredictedPos() {
        Vec3d velocity = mc.player.getVelocity();
        int dx = (int)Math.round(velocity.x);
        int dz = (int)Math.round(velocity.z);
        int y = this.keepY.isValue() ? this.savedY : MathHelper.floor(mc.player.getY() - 1.0);
        BlockPos playerPos = mc.player.getBlockPos();
        return new BlockPos(playerPos.getX() + dx, y, playerPos.getZ() + dz);
    }

    private BlockHitResult createAirPlacement(BlockPos target) {
        return new BlockHitResult(Vec3d.ofCenter(target), Direction.UP, target, false);
    }

    private int findBlockSlot() {
        for (int i = 0; i < 9; ++i) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
                continue;
            }
            if (!BLACKLIST.contains(blockItem.getBlock())) {
                return i;
            }
        }
        return -1;
    }

    private BlockHitResult findHit(BlockPos target) {
        Direction[] faces = new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (Direction face : faces) {
            BlockPos neighbour = target.offset(face);
            if (mc.world.getBlockState(neighbour).isAir()) {
                continue;
            }
            Vec3d hitVec = Vec3d.ofCenter(neighbour).add(Vec3d.of(face.getVector()).multiply(0.5));
            return new BlockHitResult(hitVec, face.getOpposite(), neighbour, false);
        }
        return null;
    }

    private Turns rotationAt(Vec3d target) {
        Vec3d eyes = mc.player.getEyePos();
        double dx = target.x - eyes.x;
        double dy = target.y - eyes.y;
        double dz = target.z - eyes.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = MathHelper.wrapDegrees((float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0f);
        float pitch = MathHelper.clamp((float)-Math.toDegrees(Math.atan2(dy, horizontal)), -90.0f, 90.0f);
        return new Turns(yaw, pitch).adjustSensitivity();
    }
}
