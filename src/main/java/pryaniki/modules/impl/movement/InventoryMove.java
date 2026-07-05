

package pryaniki.modules.impl.movement;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ingame.AbstractCommandBlockScreen;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import net.minecraft.client.gui.screen.ingame.SignEditScreen;
import net.minecraft.client.gui.screen.ingame.StructureBlockScreen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.Window;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClickSlotC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.s2c.play.CloseScreenS2CPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.PlayerInput;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.ClickSlotEvent;
import pryaniki.events.impl.CloseScreenEvent;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.inventory.MovementController;
import pryaniki.util.move.MoveUtil;
import pryaniki.util.string.PlayerInteractionHelper;

public class InventoryMove
extends ModuleStructure {
    private final List<Packet<?>> packets = new ArrayList();
    private final SelectSetting mode = new SelectSetting("Режим", "Выберите режим передвижения в инвентаре").value("Normal", "Legit").selected("Legit");
    private final BooleanSetting grimBypass = new BooleanSetting("Grim Bypass", "Остановка движения при закрытии инвентаря").setValue(true);
    private final MovementController movement = new MovementController();
    private MovePhase movePhase = MovePhase.READY;
    private long actionStartTime = 0L;
    private int currentDelay = 0;
    private boolean wasForwardPressed;
    private boolean wasBackPressed;
    private boolean wasLeftPressed;
    private boolean wasRightPressed;
    private boolean wasJumpPressed;
    private boolean keysOverridden = false;
    private boolean inventoryOpened = false;
    private boolean packetsHeld = false;
    private boolean pendingClose = false;
    private int closeScreenSyncId = -1;

    public InventoryMove() {
        super("InventoryMove", "Inventory Move", ModuleCategory.MOVEMENT);
        this.settings(this.mode, this.grimBypass);
    }

    @Override
    public void deactivate() {
        this.resetState();
    }

    @EventHandler
    public void onInput(InputEvent e) {
        if (InventoryMove.mc.player == null) {
            return;
        }
        if (this.movement.isBlocked()) {
            e.setDirectionalLow(false, false, false, false);
            e.setJumping(false);
        }
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        if (this.mode.isSelected("Legit")) {
            this.handleLegitPackets(e);
        }
    }

    private void handleLegitPackets(PacketEvent e) {
        Packet<?> packet = e.getPacket();
        if (packet instanceof ClickSlotC2SPacket) {
            ClickSlotC2SPacket slot = (ClickSlotC2SPacket)packet;
            if ((this.packetsHeld || MoveUtil.hasPlayerMovement()) && this.shouldSkipExecution()) {
                this.packets.add((Packet<?>)slot);
                e.cancel();
                this.packetsHeld = true;
            }
        } else {
            CloseScreenS2CPacket screen;
            packet = e.getPacket();
            if (packet instanceof CloseScreenS2CPacket && (screen = (CloseScreenS2CPacket)packet).getSyncId() == 0) {
                e.cancel();
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (InventoryMove.mc.player == null) {
            return;
        }
        if (this.mode.isSelected("Legit")) {
            this.processLegitMovement();
        } else if (!this.isServerScreen() && this.shouldSkipExecution()) {
            this.updateMoveKeys();
        }
    }

    private void processLegitMovement() {
        boolean hasOpenScreen;
        boolean bl = hasOpenScreen = InventoryMove.mc.currentScreen != null;
        if (hasOpenScreen && !this.inventoryOpened && this.movePhase == MovePhase.READY) {
            this.startLegitMovement();
            this.inventoryOpened = true;
        }
        if (this.pendingClose) {
            this.handlePendingClose();
            return;
        }
        if (!hasOpenScreen && this.inventoryOpened && this.movePhase != MovePhase.READY) {
            this.inventoryOpened = false;
            if (this.movePhase == MovePhase.ALLOW_MOVEMENT) {
                this.resetState();
            }
            return;
        }
        if (this.movePhase != MovePhase.READY) {
            this.handleMovementStates();
        }
    }

    private void handlePendingClose() {
        long elapsed = System.currentTimeMillis() - this.actionStartTime;
        switch (this.movePhase.ordinal()) {
            case 2: {
                this.movement.block();
                this.movement.stopSprint();
                this.movePhase = MovePhase.WAIT_STOP;
                this.actionStartTime = System.currentTimeMillis();
                break;
            }
            case 3: {
                this.movement.block();
                boolean stopped = this.isPlayerStopped();
                if (!stopped && elapsed < 100L) break;
                this.movePhase = this.packetsHeld ? MovePhase.SEND_PACKETS : MovePhase.CLOSE_INVENTORY;
                this.actionStartTime = System.currentTimeMillis();
                break;
            }
            case 4: {
                this.blockMovementInput();
                if (elapsed <= 1L) break;
                this.movePhase = MovePhase.SEND_PACKETS;
                this.actionStartTime = System.currentTimeMillis();
                break;
            }
            case 5: {
                this.sendHeldPackets();
                this.movePhase = MovePhase.CLOSE_INVENTORY;
                this.actionStartTime = System.currentTimeMillis();
                break;
            }
            case 8: {
                this.closeInventoryNow();
                this.movePhase = MovePhase.RESUMING;
                this.currentDelay = 20 + (int)(Math.random() * 30.0);
                this.actionStartTime = System.currentTimeMillis();
                break;
            }
            case 7: {
                if (elapsed < (long)this.currentDelay) break;
                if (this.movement.isBlocked()) {
                    this.movement.restoreFromCurrent();
                }
                if (this.keysOverridden) {
                    this.restoreKeyStates();
                }
                this.movePhase = MovePhase.FINISHED;
                break;
            }
            case 9: {
                this.resetState();
            }
        }
    }

    private boolean isPlayerStopped() {
        if (InventoryMove.mc.player == null) {
            return true;
        }
        double vx = Math.abs(InventoryMove.mc.player.getVelocity().x);
        double vz = Math.abs(InventoryMove.mc.player.getVelocity().z);
        return vx < 0.03 && vz < 0.03;
    }

    private void blockMovementInput() {
        if (InventoryMove.mc.player != null && InventoryMove.mc.player.input != null) {
            InventoryMove.mc.player.input.playerInput = new PlayerInput(false, false, false, false, InventoryMove.mc.player.input.playerInput.jump(), InventoryMove.mc.player.input.playerInput.sneak(), InventoryMove.mc.player.input.playerInput.sprint());
        }
        if (!this.keysOverridden) {
            InventoryMove.mc.options.forwardKey.setPressed(false);
            InventoryMove.mc.options.backKey.setPressed(false);
            InventoryMove.mc.options.leftKey.setPressed(false);
            InventoryMove.mc.options.rightKey.setPressed(false);
            InventoryMove.mc.options.jumpKey.setPressed(false);
            this.keysOverridden = true;
        }
    }

    private void sendHeldPackets() {
        if (!this.packets.isEmpty()) {
            this.packets.forEach(PlayerInteractionHelper::sendPacketWithOutEvent);
            this.packets.clear();
            this.updateSlots();
        }
        this.packetsHeld = false;
    }

    private void closeInventoryNow() {
        if (InventoryMove.mc.player == null || mc.getNetworkHandler() == null) {
            return;
        }
        if (this.closeScreenSyncId != -1) {
            mc.getNetworkHandler().sendPacket((Packet)new CloseHandledScreenC2SPacket(this.closeScreenSyncId));
        }
        if (InventoryMove.mc.currentScreen != null) {
            InventoryMove.mc.currentScreen.close();
        }
        this.pendingClose = false;
        this.inventoryOpened = false;
        this.closeScreenSyncId = -1;
    }

    private void startLegitMovement() {
        this.wasForwardPressed = this.isKeyPressed(InventoryMove.mc.options.forwardKey.getDefaultKey().getCode());
        this.wasBackPressed = this.isKeyPressed(InventoryMove.mc.options.backKey.getDefaultKey().getCode());
        this.wasLeftPressed = this.isKeyPressed(InventoryMove.mc.options.leftKey.getDefaultKey().getCode());
        this.wasRightPressed = this.isKeyPressed(InventoryMove.mc.options.rightKey.getDefaultKey().getCode());
        this.wasJumpPressed = this.isKeyPressed(InventoryMove.mc.options.jumpKey.getDefaultKey().getCode());
        this.movePhase = MovePhase.ALLOW_MOVEMENT;
        this.keysOverridden = false;
        this.packetsHeld = false;
        this.pendingClose = false;
        this.closeScreenSyncId = -1;
    }

    private void handleMovementStates() {
        long elapsed = System.currentTimeMillis() - this.actionStartTime;
        switch (this.movePhase.ordinal()) {
            case 1: {
                if (this.isServerScreen() || !this.shouldSkipExecution()) break;
                this.updateMoveKeys();
                break;
            }
            case 6: {
                if (this.keysOverridden) {
                    this.restoreKeyStates();
                }
                if (InventoryMove.mc.player != null && elapsed > 1L && this.isKeyPressed(InventoryMove.mc.options.forwardKey.getDefaultKey().getCode()) && !InventoryMove.mc.player.isSprinting()) {
                    InventoryMove.mc.player.setSprinting(true);
                }
                if (elapsed <= 1L) break;
                this.movePhase = MovePhase.FINISHED;
                break;
            }
            case 7: {
                if (elapsed < (long)this.currentDelay) break;
                this.movement.restoreFromCurrent();
                this.movePhase = MovePhase.FINISHED;
                break;
            }
            case 9: {
                this.resetState();
            }
        }
    }

    private void restoreKeyStates() {
        InventoryMove.mc.options.forwardKey.setPressed(this.wasForwardPressed && this.isKeyPressed(InventoryMove.mc.options.forwardKey.getDefaultKey().getCode()));
        InventoryMove.mc.options.backKey.setPressed(this.wasBackPressed && this.isKeyPressed(InventoryMove.mc.options.backKey.getDefaultKey().getCode()));
        InventoryMove.mc.options.leftKey.setPressed(this.wasLeftPressed && this.isKeyPressed(InventoryMove.mc.options.leftKey.getDefaultKey().getCode()));
        InventoryMove.mc.options.rightKey.setPressed(this.wasRightPressed && this.isKeyPressed(InventoryMove.mc.options.rightKey.getDefaultKey().getCode()));
        InventoryMove.mc.options.jumpKey.setPressed(this.wasJumpPressed && this.isKeyPressed(InventoryMove.mc.options.jumpKey.getDefaultKey().getCode()));
        this.keysOverridden = false;
    }

    private void resetState() {
        if (this.movement.isBlocked()) {
            this.movement.restoreFromCurrent();
        }
        if (this.keysOverridden) {
            this.restoreKeyStates();
        }
        this.movePhase = MovePhase.READY;
        this.inventoryOpened = false;
        this.packetsHeld = false;
        this.pendingClose = false;
        this.closeScreenSyncId = -1;
        this.packets.clear();
    }

    @EventHandler
    public void onClickSlot(ClickSlotEvent e) {
        if (this.mode.isSelected("Legit")) {
            SlotActionType actionType = e.getActionType();
            if ((this.packetsHeld || MoveUtil.hasPlayerMovement()) && (e.getButton() == 1 && !actionType.equals((Object)SlotActionType.SWAP) && !actionType.equals((Object)SlotActionType.THROW) || actionType.equals((Object)SlotActionType.PICKUP_ALL))) {
                e.cancel();
            }
        }
    }

    @EventHandler
    public void onCloseScreen(CloseScreenEvent e) {
        if (!this.mode.isSelected("Legit")) {
            return;
        }
        if (this.movePhase != MovePhase.ALLOW_MOVEMENT) {
            return;
        }
        if (!this.shouldSkipExecution()) {
            return;
        }
        boolean needsStop = this.grimBypass.isValue() && MoveUtil.hasPlayerMovement();
        boolean hasPackets = this.packetsHeld;
        if (needsStop || hasPackets) {
            e.cancel();
            this.pendingClose = true;
            this.closeScreenSyncId = InventoryMove.mc.player != null ? InventoryMove.mc.player.currentScreenHandler.syncId : 0;
            this.movePhase = needsStop ? MovePhase.STOPPING : MovePhase.SLOWING_DOWN;
            this.actionStartTime = System.currentTimeMillis();
        }
    }

    private boolean isKeyPressed(int keyCode) {
        return InputUtil.isKeyPressed((Window)mc.getWindow(), (int)keyCode);
    }

    private void updateMoveKeys() {
        InventoryMove.mc.options.forwardKey.setPressed(this.isKeyPressed(InventoryMove.mc.options.forwardKey.getDefaultKey().getCode()));
        InventoryMove.mc.options.backKey.setPressed(this.isKeyPressed(InventoryMove.mc.options.backKey.getDefaultKey().getCode()));
        InventoryMove.mc.options.leftKey.setPressed(this.isKeyPressed(InventoryMove.mc.options.leftKey.getDefaultKey().getCode()));
        InventoryMove.mc.options.rightKey.setPressed(this.isKeyPressed(InventoryMove.mc.options.rightKey.getDefaultKey().getCode()));
        InventoryMove.mc.options.jumpKey.setPressed(this.isKeyPressed(InventoryMove.mc.options.jumpKey.getDefaultKey().getCode()));
    }

    private boolean shouldSkipExecution() {
        return InventoryMove.mc.currentScreen != null && !(InventoryMove.mc.currentScreen instanceof ChatScreen) && !(InventoryMove.mc.currentScreen instanceof SignEditScreen) && !(InventoryMove.mc.currentScreen instanceof AnvilScreen) && !(InventoryMove.mc.currentScreen instanceof AbstractCommandBlockScreen) && !(InventoryMove.mc.currentScreen instanceof StructureBlockScreen);
    }

    private boolean isServerScreen() {
        return InventoryMove.mc.player != null && InventoryMove.mc.player.currentScreenHandler.slots.size() != 46;
    }

    private void updateSlots() {
        if (InventoryMove.mc.player == null || InventoryMove.mc.interactionManager == null) {
            return;
        }
        InventoryMove.mc.interactionManager.clickSlot(InventoryMove.mc.player.currentScreenHandler.syncId, 0, 0, SlotActionType.PICKUP_ALL, (PlayerEntity)InventoryMove.mc.player);
    }

    public List<Packet<?>> getPackets() {
        return this.packets;
    }

    public SelectSetting getMode() {
        return this.mode;
    }

    public BooleanSetting getGrimBypass() {
        return this.grimBypass;
    }

    public MovementController getMovement() {
        return this.movement;
    }

    public MovePhase getMovePhase() {
        return this.movePhase;
    }

    public long getActionStartTime() {
        return this.actionStartTime;
    }

    public int getCurrentDelay() {
        return this.currentDelay;
    }

    public boolean isWasForwardPressed() {
        return this.wasForwardPressed;
    }

    public boolean isWasBackPressed() {
        return this.wasBackPressed;
    }

    public boolean isWasLeftPressed() {
        return this.wasLeftPressed;
    }

    public boolean isWasRightPressed() {
        return this.wasRightPressed;
    }

    public boolean isWasJumpPressed() {
        return this.wasJumpPressed;
    }

    public boolean isKeysOverridden() {
        return this.keysOverridden;
    }

    public boolean isInventoryOpened() {
        return this.inventoryOpened;
    }

    public boolean isPacketsHeld() {
        return this.packetsHeld;
    }

    public boolean isPendingClose() {
        return this.pendingClose;
    }

    public int getCloseScreenSyncId() {
        return this.closeScreenSyncId;
    }

    static enum MovePhase {
        READY,
        ALLOW_MOVEMENT,
        STOPPING,
        WAIT_STOP,
        SLOWING_DOWN,
        SEND_PACKETS,
        SPEEDING_UP,
        RESUMING,
        CLOSE_INVENTORY,
        FINISHED;

    }
}


