

package pryaniki.modules.impl.player;

import java.util.Comparator;
import java.util.Objects;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.BlockBreakingEvent;
import pryaniki.events.impl.HeldItemUpdateEvent;
import pryaniki.events.impl.HotBarScrollEvent;
import pryaniki.events.impl.HotBarUpdateEvent;
import pryaniki.events.impl.HotbarItemRenderEvent;
import pryaniki.events.impl.ItemRendererEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;

public class AutoTool
extends ModuleStructure {
    private final BooleanSetting silentSwap = new BooleanSetting("Визуально", "Скрывать смену инструмента визуально").setValue(true);
    private long lastSwapTime = 0L;
    private long lastBreakTime = 0L;
    private ItemStack originalStack = null;
    private ItemStack toolStack = null;
    private int originalSlotIndex = -1;
    private int toolSlotIndex = -1;
    private BlockPos lastBreakPos = null;
    private boolean isActive = false;
    private Slot swapBackSlot = null;

    public AutoTool() {
        super("AutoTool", "Auto Tool", ModuleCategory.PLAYER);
        this.settings(this.silentSwap);
    }

    @Override
    public void activate() {
        this.resetState();
    }

    @Override
    public void deactivate() {
        this.resetState();
    }

    private void resetState() {
        this.lastSwapTime = 0L;
        this.lastBreakTime = 0L;
        this.originalStack = null;
        this.toolStack = null;
        this.originalSlotIndex = -1;
        this.toolSlotIndex = -1;
        this.lastBreakPos = null;
        this.isActive = false;
        this.swapBackSlot = null;
    }

    private void clearRenderState() {
        this.originalStack = null;
        this.toolStack = null;
        this.originalSlotIndex = -1;
        this.toolSlotIndex = -1;
    }

    @EventHandler
    public void onHeldItemUpdate(HeldItemUpdateEvent e) {
        if (!this.silentSwap.isValue()) {
            return;
        }
        if (!this.isActive) {
            return;
        }
        if (this.originalStack == null || AutoTool.mc.player == null) {
            return;
        }
        if (AutoTool.mc.player.getInventory().getSelectedSlot() != this.originalSlotIndex) {
            this.clearRenderState();
            return;
        }
        e.setMainHand(this.originalStack);
    }

    @EventHandler
    public void onItemRenderer(ItemRendererEvent e) {
        if (!this.silentSwap.isValue()) {
            return;
        }
        if (!this.isActive) {
            return;
        }
        if (this.originalStack == null) {
            return;
        }
        if (e.getHand() != Hand.MAIN_HAND) {
            return;
        }
        if (!Objects.equals(AutoTool.mc.player, e.getPlayer())) {
            return;
        }
        if (AutoTool.mc.player.getInventory().getSelectedSlot() != this.originalSlotIndex) {
            this.clearRenderState();
            return;
        }
        e.setStack(this.originalStack);
    }

    @EventHandler
    public void onHotbarItemRender(HotbarItemRenderEvent e) {
        if (!this.silentSwap.isValue()) {
            return;
        }
        if (!this.isActive) {
            return;
        }
        if (this.originalStack == null || AutoTool.mc.player == null) {
            return;
        }
        int currentSelectedSlot = AutoTool.mc.player.getInventory().getSelectedSlot();
        if (currentSelectedSlot != this.originalSlotIndex) {
            this.clearRenderState();
            return;
        }
        if (e.getHotbarIndex() == this.originalSlotIndex) {
            e.setStack(this.originalStack);
        }
        if (this.toolSlotIndex != -1 && this.toolSlotIndex != this.originalSlotIndex && e.getHotbarIndex() == this.toolSlotIndex) {
            e.setStack(this.toolStack);
        }
    }

    @EventHandler
    public void onHotBarUpdate(HotBarUpdateEvent e) {
        if (this.isActive) {
            e.cancel();
        }
    }

    @EventHandler
    public void onHotBarScroll(HotBarScrollEvent e) {
        if (this.isActive) {
            e.cancel();
        }
    }

    @EventHandler
    public void onBlockBreaking(BlockBreakingEvent e) {
        if (AutoTool.mc.player == null || AutoTool.mc.world == null) {
            return;
        }
        this.lastBreakTime = System.currentTimeMillis();
        this.lastBreakPos = e.blockPos();
        if (AutoTool.mc.player.isCreative()) {
            return;
        }
        if (this.isActive) {
            return;
        }
        if (!this.hasSwapCooldownPassed()) {
            return;
        }
        Slot bestSlot = this.findBestTool(this.lastBreakPos);
        Slot mainHandSlot = this.getMainHandSlot();
        if (bestSlot == null || mainHandSlot == null) {
            return;
        }
        if (bestSlot.id == mainHandSlot.id) {
            return;
        }
        int selectedSlot = AutoTool.mc.player.getInventory().getSelectedSlot();
        int bestToolHotbarIndex = bestSlot.id - 36;
        if (this.silentSwap.isValue()) {
            this.originalStack = AutoTool.mc.player.getInventory().getStack(selectedSlot).copy();
            this.toolStack = AutoTool.mc.player.getInventory().getStack(bestToolHotbarIndex).copy();
            this.originalSlotIndex = selectedSlot;
            this.toolSlotIndex = bestToolHotbarIndex;
        }
        this.swapBackSlot = bestSlot;
        this.swapToHand(bestSlot);
        this.isActive = true;
        this.lastSwapTime = System.currentTimeMillis();
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (AutoTool.mc.player == null || AutoTool.mc.world == null) {
            return;
        }
        if (!this.isActive) {
            if (this.originalStack != null) {
                this.clearRenderState();
            }
            return;
        }
        if (this.silentSwap.isValue()) {
            int currentSlot = AutoTool.mc.player.getInventory().getSelectedSlot();
            if (this.originalSlotIndex != -1 && currentSlot != this.originalSlotIndex) {
                this.forceReset();
                return;
            }
        }
        if (!this.hasSwapCooldownPassed()) {
            return;
        }
        boolean breakingStopped = this.hasBreakingCooldownPassed();
        if (breakingStopped) {
            if (this.swapBackSlot != null) {
                this.swapToHand(this.swapBackSlot);
            }
            this.clearRenderState();
            this.isActive = false;
            this.swapBackSlot = null;
            this.lastSwapTime = System.currentTimeMillis();
        }
    }

    private void forceReset() {
        this.clearRenderState();
        this.isActive = false;
        this.swapBackSlot = null;
    }

    private boolean hasSwapCooldownPassed() {
        return System.currentTimeMillis() - this.lastSwapTime >= 350L;
    }

    private boolean hasBreakingCooldownPassed() {
        return System.currentTimeMillis() - this.lastBreakTime >= 100L;
    }

    private Slot getMainHandSlot() {
        if (AutoTool.mc.player == null) {
            return null;
        }
        int selectedSlot = AutoTool.mc.player.getInventory().getSelectedSlot();
        return AutoTool.mc.player.playerScreenHandler.getSlot(36 + selectedSlot);
    }

    private void swapToHand(Slot slot) {
        if (AutoTool.mc.player == null || AutoTool.mc.interactionManager == null || slot == null) {
            return;
        }
        int hotbarSlot = AutoTool.mc.player.getInventory().getSelectedSlot();
        AutoTool.mc.interactionManager.clickSlot(AutoTool.mc.player.playerScreenHandler.syncId, slot.id, hotbarSlot, SlotActionType.SWAP, (PlayerEntity)AutoTool.mc.player);
    }

    private Slot findBestTool(BlockPos blockPos) {
        if (AutoTool.mc.player == null || AutoTool.mc.world == null || blockPos == null) {
            return this.getMainHandSlot();
        }
        BlockState state = AutoTool.mc.world.getBlockState(blockPos);
        if (state.isAir()) {
            return this.getMainHandSlot();
        }
        Slot mainHandSlot = this.getMainHandSlot();
        float currentSpeed = mainHandSlot != null ? mainHandSlot.getStack().getMiningSpeedMultiplier(state) : 1.0f;
        Slot bestSlot = AutoTool.mc.player.playerScreenHandler.slots.stream().filter(slot -> slot.id >= 36 && slot.id <= 44).filter(slot -> !slot.getStack().isEmpty()).filter(slot -> slot.getStack().getMiningSpeedMultiplier(state) > 1.0f).max(Comparator.comparingDouble(slot -> slot.getStack().getMiningSpeedMultiplier(state))).orElse(null);
        if (bestSlot != null && bestSlot.getStack().getMiningSpeedMultiplier(state) > currentSpeed) {
            return bestSlot;
        }
        return mainHandSlot;
    }

    public BooleanSetting getSilentSwap() {
        return this.silentSwap;
    }

    public long getLastSwapTime() {
        return this.lastSwapTime;
    }

    public long getLastBreakTime() {
        return this.lastBreakTime;
    }

    public ItemStack getOriginalStack() {
        return this.originalStack;
    }

    public ItemStack getToolStack() {
        return this.toolStack;
    }

    public int getOriginalSlotIndex() {
        return this.originalSlotIndex;
    }

    public int getToolSlotIndex() {
        return this.toolSlotIndex;
    }

    public BlockPos getLastBreakPos() {
        return this.lastBreakPos;
    }

    public boolean isActive() {
        return this.isActive;
    }

    public Slot getSwapBackSlot() {
        return this.swapBackSlot;
    }
}


