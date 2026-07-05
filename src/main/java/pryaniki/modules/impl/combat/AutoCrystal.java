

package pryaniki.modules.impl.combat;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.EntitySpawnEvent;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.inventory.SwapExecutor;
import pryaniki.util.inventory.SwapSettings;
import pryaniki.util.repository.friend.FriendUtils;
import pryaniki.util.string.PlayerInteractionHelper;

public class AutoCrystal
extends ModuleStructure {
    private final MultiSelectSetting protections = new MultiSelectSetting("Защита", "Что не взрывать").value("Себя", "Друзей", "Ресурсы").selected("Себя", "Друзей", "Ресурсы");
    private final SliderSettings itemRange = new SliderSettings("Дистанция до ресурсов", "Минимальное расстояние до ресурсов").range(1.0f, 12.0f).setValue(6.0f);
    private final BooleanSetting legitMode = new BooleanSetting("Легит режим", "Останавливать движение перед свапом").setValue(false);
    private final SliderSettings swapDelay = new SliderSettings("Задержка свапа", "Мс перед свапом кристалла").range(0, 200).setValue(50.0f).visible(() -> this.legitMode.isValue());
    private final SwapExecutor swapExecutor = new SwapExecutor();
    private BlockPos obsPosition;
    private boolean waitingForCrystal;
    private int resetTicks = 0;

    public AutoCrystal() {
        super("AutoCrystal", "Auto Crystal", ModuleCategory.COMBAT);
        this.settings(this.protections, this.itemRange, this.legitMode, this.swapDelay);
    }

    public boolean isSwapBlocking() {
        return this.swapExecutor.isBlocking() || this.swapExecutor.isRunning();
    }

    @Override
    public void activate() {
        this.obsPosition = null;
        this.waitingForCrystal = false;
    }

    @Override
    public void deactivate() {
        this.swapExecutor.cancel();
        this.obsPosition = null;
        this.waitingForCrystal = false;
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        PlayerInteractBlockC2SPacket interact;
        if (AutoCrystal.mc.player == null || AutoCrystal.mc.world == null) {
            return;
        }
        if (this.swapExecutor.isRunning() || this.waitingForCrystal) {
            return;
        }
        Packet<?> packet = e.getPacket();
        if (packet instanceof PlayerInteractBlockC2SPacket && (interact = (PlayerInteractBlockC2SPacket)packet).getSequence() != 0) {
            BlockPos interactPos = interact.getBlockHitResult().getBlockPos();
            BlockPos spawnPos = interactPos.offset(interact.getBlockHitResult().getSide());
            BlockPos blockPos = null;
            if (AutoCrystal.mc.world.getBlockState(spawnPos).getBlock().equals(Blocks.OBSIDIAN)) {
                blockPos = spawnPos;
            } else if (AutoCrystal.mc.world.getBlockState(interactPos).getBlock().equals(Blocks.OBSIDIAN)) {
                blockPos = interactPos;
            }
            if (blockPos == null) {
                return;
            }
            Slot crystalSlot = this.findCrystalSlot();
            if (crystalSlot == null) {
                return;
            }
            if (!this.isSafePosition(blockPos)) {
                return;
            }
            BlockPos finalBlockPos = blockPos;
            this.obsPosition = blockPos;
            this.waitingForCrystal = true;
            SwapSettings settings = this.legitMode.isValue() ? new SwapSettings().stopMovement(true).stopSprint(true).preSwapDelay(this.swapDelay.getInt(), this.swapDelay.getInt() + 30).postSwapDelay(20, 50) : SwapSettings.instant();
            this.swapExecutor.execute(() -> this.placeCrystal(crystalSlot, finalBlockPos), settings, () -> this.scheduleReset());
        }
    }

    private void placeCrystal(Slot crystalSlot, BlockPos blockPos) {
        if (crystalSlot == null || blockPos == null) {
            return;
        }
        int currentSlot = InventoryUtils.currentSlot();
        if (crystalSlot.id >= 36 && crystalSlot.id <= 44) {
            int hotbarSlot = crystalSlot.id - 36;
            InventoryUtils.selectSlot(hotbarSlot);
            PlayerInteractionHelper.sendSequencedPacket(i -> new PlayerInteractBlockC2SPacket(Hand.MAIN_HAND, new BlockHitResult(blockPos.toCenterPos(), Direction.UP, blockPos, false), i));
            InventoryUtils.selectSlot(currentSlot);
        } else {
            InventoryUtils.swapHotbar(crystalSlot.id, currentSlot);
            PlayerInteractionHelper.sendSequencedPacket(i -> new PlayerInteractBlockC2SPacket(Hand.MAIN_HAND, new BlockHitResult(blockPos.toCenterPos(), Direction.UP, blockPos, false), i));
            InventoryUtils.swapHotbar(crystalSlot.id, currentSlot);
            InventoryUtils.closeScreen();
        }
    }

    private void scheduleReset() {
        this.resetTicks = 6;
    }

    @EventHandler
    public void onEntitySpawnEvent(EntitySpawnEvent e) {
        if (AutoCrystal.mc.player == null || AutoCrystal.mc.world == null) {
            return;
        }
        Entity entity = e.getEntity();
        if (entity instanceof EndCrystalEntity) {
            EndCrystalEntity crystal = (EndCrystalEntity)entity;
            if (this.obsPosition != null && this.obsPosition.equals((Object)crystal.getBlockPos().down())) {
                if (this.isSafeToDamage(crystal)) {
                    AutoCrystal.mc.interactionManager.attackEntity((PlayerEntity)AutoCrystal.mc.player, (Entity)crystal);
                }
                this.resetState();
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (AutoCrystal.mc.player == null || AutoCrystal.mc.world == null) {
            return;
        }
        this.swapExecutor.tick();
        if (this.resetTicks > 0) {
            --this.resetTicks;
            if (this.resetTicks == 0) {
                this.resetState();
            }
        }
    }

    @EventHandler(value=0)
    public void onInput(InputEvent e) {
        if (this.swapExecutor.isBlocking()) {
            e.setDirectionalLow(false, false, false, false);
            e.setJumping(false);
            if (AutoCrystal.mc.player != null) {
                AutoCrystal.mc.player.setSprinting(false);
            }
        }
    }

    private void resetState() {
        this.obsPosition = null;
        this.waitingForCrystal = false;
        this.resetTicks = 0;
    }

    private Slot findCrystalSlot() {
        return InventoryUtils.findSlot(Items.END_CRYSTAL);
    }

    private boolean isSafePosition(BlockPos pos) {
        if (this.protections.isSelected("Себя") && AutoCrystal.mc.player.getY() > (double)pos.getY()) {
            return false;
        }
        if (this.protections.isSelected("Друзей")) {
            for (PlayerEntity player : AutoCrystal.mc.world.getPlayers()) {
                if (player == AutoCrystal.mc.player || !FriendUtils.isFriend((Entity)player) || !(player.getY() > (double)pos.getY())) continue;
                return false;
            }
        }
        if (this.protections.isSelected("Ресурсы")) {
            Vec3d crystalPos = pos.up().toCenterPos();
            double range = this.itemRange.getValue();
            Box box = new Box(crystalPos.x - range, crystalPos.y - range, crystalPos.z - range, crystalPos.x + range, crystalPos.y + range, crystalPos.z + range);
            List<Entity> entities = AutoCrystal.mc.world.getOtherEntities((Entity)AutoCrystal.mc.player, box);
            for (Entity entity : entities) {
                if (!(entity instanceof ItemEntity)) continue;
                return false;
            }
        }
        return true;
    }

    private boolean isSafeToDamage(EndCrystalEntity crystal) {
        BlockPos crystalBlock = crystal.getBlockPos().down();
        if (this.protections.isSelected("Себя") && AutoCrystal.mc.player.getY() > (double)crystalBlock.getY()) {
            return false;
        }
        if (this.protections.isSelected("Друзей")) {
            for (PlayerEntity player : AutoCrystal.mc.world.getPlayers()) {
                if (player == AutoCrystal.mc.player || !FriendUtils.isFriend((Entity)player) || !(player.getY() > (double)crystalBlock.getY())) continue;
                return false;
            }
        }
        if (this.protections.isSelected("Ресурсы")) {
            Vec3d crystalPos = crystal.getEntityPos();
            double range = this.itemRange.getValue();
            Box box = new Box(crystalPos.x - range, crystalPos.y - range, crystalPos.z - range, crystalPos.x + range, crystalPos.y + range, crystalPos.z + range);
            List<Entity> entities = AutoCrystal.mc.world.getOtherEntities((Entity)AutoCrystal.mc.player, box);
            for (Entity entity : entities) {
                if (!(entity instanceof ItemEntity)) continue;
                return false;
            }
        }
        return true;
    }

    public MultiSelectSetting getProtections() {
        return this.protections;
    }

    public SliderSettings getItemRange() {
        return this.itemRange;
    }

    public BooleanSetting getLegitMode() {
        return this.legitMode;
    }

    public SliderSettings getSwapDelay() {
        return this.swapDelay;
    }

    public SwapExecutor getSwapExecutor() {
        return this.swapExecutor;
    }

    public BlockPos getObsPosition() {
        return this.obsPosition;
    }

    public boolean isWaitingForCrystal() {
        return this.waitingForCrystal;
    }

    public int getResetTicks() {
        return this.resetTicks;
    }
}


