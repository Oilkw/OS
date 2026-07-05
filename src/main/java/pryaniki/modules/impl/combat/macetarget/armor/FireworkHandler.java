

package pryaniki.modules.impl.combat.macetarget.armor;

import java.util.function.IntFunction;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PendingUpdateManager;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import pryaniki.mixin.ClientWorldAccessor;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.impl.combat.macetarget.state.MaceState;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.inventory.MovementController;
import pryaniki.util.inventory.SwapSettings;

public class FireworkHandler {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private final MovementController movement = new MovementController();
    private MaceState.FireworkPhase phase = MaceState.FireworkPhase.IDLE;
    private int slot = -1;
    private int savedSlot = -1;
    private boolean fromInventory = false;
    private long phaseStartTime = 0L;
    private int currentDelay = 0;
    private final SwapSettingsProvider settingsProvider;

    public FireworkHandler(SwapSettingsProvider settingsProvider) {
        this.settingsProvider = settingsProvider;
    }

    public boolean isActive() {
        return this.phase != MaceState.FireworkPhase.IDLE;
    }

    public void useFirework(boolean isSilent) {
        if (isSilent) {
            this.useSilent();
        } else {
            this.startLegit();
        }
    }

    private void useSilent() {
        if (FireworkHandler.mc.player == null) {
            return;
        }
        int hotbarSlot = InventoryUtils.findHotbarItem(Items.FIREWORK_ROCKET);
        if (hotbarSlot != -1) {
            int currentSlot = FireworkHandler.mc.player.getInventory().getSelectedSlot();
            if (hotbarSlot != currentSlot) {
                mc.getNetworkHandler().sendPacket((Packet)new UpdateSelectedSlotC2SPacket(hotbarSlot));
            }
            Turns rotation = this.getRotation();
            this.sendSequencedPacket(sequence -> new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, sequence, rotation.getYaw(), rotation.getPitch()));
            if (hotbarSlot != currentSlot) {
                mc.getNetworkHandler().sendPacket((Packet)new UpdateSelectedSlotC2SPacket(currentSlot));
            }
            return;
        }
        int invSlot = InventoryUtils.findItemInInventory(Items.FIREWORK_ROCKET);
        if (invSlot != -1) {
            int currentHotbarSlot = FireworkHandler.mc.player.getInventory().getSelectedSlot();
            int wrappedSlot = InventoryUtils.wrapSlot(invSlot);
            InventoryUtils.click(wrappedSlot, currentHotbarSlot, SlotActionType.SWAP);
            Turns rotation = this.getRotation();
            this.sendSequencedPacket(sequence -> new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, sequence, rotation.getYaw(), rotation.getPitch()));
            InventoryUtils.click(wrappedSlot, currentHotbarSlot, SlotActionType.SWAP);
            InventoryUtils.closeScreen();
        }
    }

    private void startLegit() {
        if (FireworkHandler.mc.player == null) {
            return;
        }
        this.savedSlot = FireworkHandler.mc.player.getInventory().getSelectedSlot();
        SwapSettings settings = this.settingsProvider.get();
        int hotbarSlot = InventoryUtils.findHotbarItem(Items.FIREWORK_ROCKET);
        if (hotbarSlot != -1) {
            this.slot = hotbarSlot;
            this.fromInventory = false;
            if (settings.shouldStopMovement()) {
                this.startPhase(MaceState.FireworkPhase.PRE_STOP, settings.randomPreStopDelay());
            } else {
                InventoryUtils.selectSlot(this.slot);
                this.startPhase(MaceState.FireworkPhase.AWAIT_ITEM, 0);
            }
            return;
        }
        int invSlot = InventoryUtils.findItemInInventory(Items.FIREWORK_ROCKET);
        if (invSlot != -1) {
            this.slot = invSlot;
            this.fromInventory = true;
            if (settings.shouldStopMovement()) {
                this.startPhase(MaceState.FireworkPhase.PRE_STOP, settings.randomPreStopDelay());
            } else {
                this.startPhase(MaceState.FireworkPhase.SWAP_TO_HAND, 0);
            }
        }
    }

    public void processLoop() {
        if (this.phase == MaceState.FireworkPhase.IDLE) {
            return;
        }
        boolean continueProcessing = true;
        for (int iterations = 0; continueProcessing && iterations < 10; ++iterations) {
            continueProcessing = this.processTick();
        }
    }

    private boolean processTick() {
        if (FireworkHandler.mc.player == null) {
            this.reset();
            return false;
        }
        long elapsed = System.currentTimeMillis() - this.phaseStartTime;
        SwapSettings settings = this.settingsProvider.get();
        switch (this.phase) {
            case PRE_STOP: {
                if (elapsed < (long)this.currentDelay) break;
                this.movement.saveState();
                this.movement.block();
                if (settings.shouldStopSprint()) {
                    this.movement.stopSprint();
                }
                this.startPhase(MaceState.FireworkPhase.STOPPING, 0);
                return true;
            }
            case STOPPING: {
                this.movement.block();
                if (settings.shouldStopSprint()) {
                    this.movement.stopSprint();
                }
                this.startPhase(MaceState.FireworkPhase.WAIT_STOP, settings.randomWaitStopDelay());
                return this.currentDelay == 0;
            }
            case WAIT_STOP: {
                boolean timeout;
                this.movement.block();
                boolean stopped = this.movement.isPlayerStopped(settings.getVelocityThreshold());
                boolean bl = timeout = elapsed >= (long)this.currentDelay;
                if (!stopped && !timeout) break;
                this.startPhase(MaceState.FireworkPhase.PRE_SWAP, settings.randomPreSwapDelay());
                return this.currentDelay == 0;
            }
            case PRE_SWAP: {
                this.movement.block();
                if (elapsed < (long)this.currentDelay) break;
                this.startPhase(MaceState.FireworkPhase.SWAP_TO_HAND, 0);
                return true;
            }
            case SWAP_TO_HAND: {
                if (this.fromInventory) {
                    int hotbarSlot = FireworkHandler.mc.player.getInventory().getSelectedSlot();
                    InventoryUtils.click(this.slot, hotbarSlot, SlotActionType.SWAP);
                } else {
                    InventoryUtils.selectSlot(this.slot);
                }
                this.startPhase(MaceState.FireworkPhase.AWAIT_ITEM, 0);
                return true;
            }
            case AWAIT_ITEM: {
                if (FireworkHandler.mc.player.getMainHandStack().getItem() != Items.FIREWORK_ROCKET) break;
                this.startPhase(MaceState.FireworkPhase.USE, 0);
                return true;
            }
            case USE: {
                Turns rotation = this.getRotation();
                this.sendSequencedPacket(sequence -> new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, sequence, rotation.getYaw(), rotation.getPitch()));
                FireworkHandler.mc.player.swingHand(Hand.MAIN_HAND);
                this.startPhase(MaceState.FireworkPhase.POST_USE, settings.randomPostSwapDelay());
                return this.currentDelay == 0;
            }
            case POST_USE: {
                if (elapsed < (long)this.currentDelay) break;
                if (this.fromInventory) {
                    this.startPhase(MaceState.FireworkPhase.SWAP_BACK, 0);
                    return true;
                }
                InventoryUtils.selectSlot(this.savedSlot);
                this.startPhase(MaceState.FireworkPhase.RESUMING, settings.randomResumeDelay());
                return this.currentDelay == 0;
            }
            case SWAP_BACK: {
                int hotbarSlot = FireworkHandler.mc.player.getInventory().getSelectedSlot();
                InventoryUtils.click(this.slot, hotbarSlot, SlotActionType.SWAP);
                InventoryUtils.selectSlot(this.savedSlot);
                if (settings.shouldCloseInventory()) {
                    InventoryUtils.closeScreen();
                }
                this.startPhase(MaceState.FireworkPhase.RESUMING, settings.randomResumeDelay());
                return this.currentDelay == 0;
            }
            case RESUMING: {
                if (elapsed < (long)this.currentDelay) break;
                this.movement.restoreFromCurrent();
                this.reset();
                return false;
            }
        }
        return false;
    }

    private Turns getRotation() {
        Turns rotation = TurnsConnection.INSTANCE.getRotation();
        return rotation != null ? rotation : MathAngle.cameraAngle();
    }

    private void sendSequencedPacket(IntFunction<Packet<?>> packetCreator) {
        if (FireworkHandler.mc.player == null || mc.getNetworkHandler() == null || FireworkHandler.mc.world == null) {
            return;
        }
        try {
            ClientWorldAccessor worldAccessor = (ClientWorldAccessor)FireworkHandler.mc.world;
            PendingUpdateManager pendingUpdateManager = worldAccessor.getPendingUpdateManager().incrementSequence();
            int sequence = pendingUpdateManager.getSequence();
            mc.getNetworkHandler().sendPacket(packetCreator.apply(sequence));
            pendingUpdateManager.close();
        }
        catch (Exception e) {
            mc.getNetworkHandler().sendPacket(packetCreator.apply(0));
        }
    }

    private void startPhase(MaceState.FireworkPhase phase, int delay) {
        this.phase = phase;
        this.phaseStartTime = System.currentTimeMillis();
        this.currentDelay = delay;
    }

    public void reset() {
        this.movement.reset();
        this.phase = MaceState.FireworkPhase.IDLE;
        this.slot = -1;
        this.savedSlot = -1;
        this.fromInventory = false;
        this.phaseStartTime = 0L;
        this.currentDelay = 0;
    }

    public void forceRestore() {
        if (this.movement.isBlocked()) {
            this.movement.restoreFromCurrent();
        }
    }

    public MovementController getMovement() {
        return this.movement;
    }

    public MaceState.FireworkPhase getPhase() {
        return this.phase;
    }

    public int getSlot() {
        return this.slot;
    }

    public int getSavedSlot() {
        return this.savedSlot;
    }

    public boolean isFromInventory() {
        return this.fromInventory;
    }

    public long getPhaseStartTime() {
        return this.phaseStartTime;
    }

    public int getCurrentDelay() {
        return this.currentDelay;
    }

    public SwapSettingsProvider getSettingsProvider() {
        return this.settingsProvider;
    }

    public void setPhase(MaceState.FireworkPhase phase) {
        this.phase = phase;
    }

    @FunctionalInterface
    public static interface SwapSettingsProvider {
        public SwapSettings get();
    }
}


