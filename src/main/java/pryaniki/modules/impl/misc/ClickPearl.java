

package pryaniki.modules.impl.misc;

import java.util.function.IntFunction;
import net.minecraft.client.network.PendingUpdateManager;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.PlayerInput;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.HotBarScrollEvent;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.KeyEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.mixin.ClientWorldAccessor;
import pryaniki.modules.impl.movement.AutoSprint;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.inventory.MovementController;
import pryaniki.util.inventory.SwapSettings;
import pryaniki.util.network.NetworkUtility;
import pryaniki.util.string.chat.ChatMessage;

public class ClickPearl
extends ModuleStructure {
    private final SelectSetting modeSetting = new SelectSetting("Режим", "Способ броска").value("Instant", "Legit").selected("Legit");
    private final BindSetting keySetting = new BindSetting("Кнопка", "Кнопка для броска");
    private final MovementController movement = new MovementController();
    private Phase phase = Phase.IDLE;
    private int savedSlot = -1;
    private int pearlSlot = -1;
    private boolean fromInventory = false;
    private long phaseStartTime = 0L;
    private int currentDelay = 0;
    private int ticksInPhase = 0;
    private boolean wasSprinting = false;
    private long lastThrowTime = 0L;

    public ClickPearl() {
        super("ClickPearl", "Click Pearl", ModuleCategory.MISC);
        this.settings(this.modeSetting, this.keySetting);
    }

    @EventHandler
    public void onKey(KeyEvent e) {
        if (ClickPearl.mc.player == null || ClickPearl.mc.world == null) {
            return;
        }
        if (ClickPearl.mc.currentScreen != null) {
            return;
        }
        if (this.phase != Phase.IDLE) {
            return;
        }
        if (e.action() != 1) {
            return;
        }
        int bindKey = this.keySetting.getKey();
        int bindType = this.keySetting.getType();
        if (bindKey == -1 || bindKey == -1) {
            return;
        }
        boolean matches = false;
        if (bindType == 2) {
            if (bindKey == 1002 && e.type() == InputUtil.Type.MOUSE && e.key() == 2) {
                matches = true;
            }
        } else if (bindType == 0 && e.type() == InputUtil.Type.MOUSE) {
            matches = e.key() == bindKey;
        } else if (bindType == 1 && e.type() == InputUtil.Type.KEYSYM) {
            boolean bl = matches = e.key() == bindKey;
        }
        if (matches) {
            this.tryThrowPearl();
        }
    }

    @EventHandler
    public void onScroll(HotBarScrollEvent e) {
        if (ClickPearl.mc.player == null || ClickPearl.mc.world == null) {
            return;
        }
        if (ClickPearl.mc.currentScreen != null) {
            return;
        }
        if (this.phase != Phase.IDLE) {
            return;
        }
        int bindKey = this.keySetting.getKey();
        int bindType = this.keySetting.getType();
        if (bindType != 2) {
            return;
        }
        boolean matches = false;
        if (bindKey == 1000 && e.getVertical() > 0.0) {
            matches = true;
        } else if (bindKey == 1001 && e.getVertical() < 0.0) {
            matches = true;
        }
        if (matches) {
            e.setCancelled(true);
            this.tryThrowPearl();
        }
    }

    private void tryThrowPearl() {
        if (System.currentTimeMillis() - this.lastThrowTime < 100L) {
            return;
        }
        this.lastThrowTime = System.currentTimeMillis();
        this.startPearlProcess();
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (ClickPearl.mc.player == null || ClickPearl.mc.world == null) {
            this.resetState();
            return;
        }
        if (this.phase != Phase.IDLE) {
            boolean continueProcessing = true;
            for (int iterations = 0; continueProcessing && iterations < 10; ++iterations) {
                continueProcessing = this.processTick();
            }
        }
    }

    @EventHandler(value=0)
    public void onInput(InputEvent e) {
        if (ClickPearl.mc.player == null) {
            return;
        }
        if (this.movement.isBlocked()) {
            e.setDirectionalLow(false, false, false, false);
            e.setJumping(false);
            ClickPearl.mc.player.setSprinting(false);
        }
    }

    private void startPearlProcess() {
        this.savedSlot = ClickPearl.mc.player.getInventory().getSelectedSlot();
        int hotbarSlot = InventoryUtils.findItemInHotbar(Items.ENDER_PEARL);
        if (hotbarSlot != -1) {
            this.pearlSlot = hotbarSlot;
            this.fromInventory = false;
            InventoryUtils.selectSlot(this.pearlSlot);
            this.startPhase(Phase.AWAIT_ITEM, 0);
            return;
        }
        int invSlot = InventoryUtils.findItemInInventory(Items.ENDER_PEARL);
        if (invSlot != -1) {
            this.pearlSlot = invSlot;
            this.fromInventory = true;
            SwapSettings settings = this.buildSettings();
            if (settings.shouldStopMovement()) {
                this.startPhase(Phase.PRE_STOP, 0);
            } else {
                this.startPhase(Phase.SWAP_TO_HAND, 0);
            }
        } else {
            ChatMessage.brandmessage("Нету жемчуга");
            this.resetState();
        }
    }

    private boolean processTick() {
        if (ClickPearl.mc.player == null || ClickPearl.mc.currentScreen != null) {
            this.resetState();
            return false;
        }
        long elapsed = System.currentTimeMillis() - this.phaseStartTime;
        SwapSettings settings = this.buildSettings();
        switch (this.phase.ordinal()) {
            case 1: {
                this.movement.saveState();
                this.movement.block();
                if (settings.shouldStopSprint()) {
                    this.movement.stopSprint();
                }
                this.wasSprinting = AutoSprint.isServerSprinting() || ClickPearl.mc.player.isSprinting();
                this.startPhase(Phase.SWAP_TO_HAND, 0);
                return true;
            }
            case 2: {
                this.sendAntiCheatPreamble();
                int hotbarSlot = ClickPearl.mc.player.getInventory().getSelectedSlot();
                InventoryUtils.click(this.pearlSlot, hotbarSlot, SlotActionType.SWAP);
                this.sendAntiCheatPostamble();
                this.startPhase(Phase.AWAIT_ITEM, 0);
                return true;
            }
            case 3: {
                if (ClickPearl.mc.player.getMainHandStack().getItem() != Items.ENDER_PEARL) break;
                this.startPhase(Phase.THROW, 0);
                return true;
            }
            case 4: {
                this.sendSequencedPacket(sequence -> new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, sequence, ClickPearl.mc.player.getYaw(), ClickPearl.mc.player.getPitch()));
                ClickPearl.mc.player.swingHand(Hand.MAIN_HAND);
                this.startPhase(Phase.POST_THROW, 0);
                return true;
            }
            case 5: {
                if (this.fromInventory) {
                    this.startPhase(Phase.SWAP_BACK, 0);
                    return true;
                }
                InventoryUtils.selectSlot(this.savedSlot);
                this.startPhase(Phase.RESUMING, 0);
                return true;
            }
            case 6: {
                this.sendAntiCheatPreamble();
                int hotbarSlot = ClickPearl.mc.player.getInventory().getSelectedSlot();
                InventoryUtils.click(this.pearlSlot, hotbarSlot, SlotActionType.SWAP);
                this.sendAntiCheatPostamble();
                InventoryUtils.selectSlot(this.savedSlot);
                if (settings.shouldCloseInventory()) {
                    InventoryUtils.closeScreen();
                }
                this.startPhase(Phase.RESUMING, 0);
                return false;
            }
            case 7: {
                if (this.buildSettings().shouldStopMovement()) {
                    this.movement.restoreFromCurrent();
                }
                this.resetState();
                return false;
            }
        }
        return false;
    }

    private void sendSequencedPacket(IntFunction<Packet<?>> packetCreator) {
        if (ClickPearl.mc.player == null || mc.getNetworkHandler() == null || ClickPearl.mc.world == null) {
            return;
        }
        try {
            ClientWorldAccessor worldAccessor = (ClientWorldAccessor)ClickPearl.mc.world;
            PendingUpdateManager pendingUpdateManager = worldAccessor.getPendingUpdateManager().incrementSequence();
            int sequence = pendingUpdateManager.getSequence();
            mc.getNetworkHandler().sendPacket(packetCreator.apply(sequence));
            pendingUpdateManager.close();
        }
        catch (Exception e) {
            mc.getNetworkHandler().sendPacket(packetCreator.apply(0));
        }
    }

    private SwapSettings buildSettings() {
        String mode;
        return switch (mode = this.modeSetting.getSelected()) {
            case "Instant" -> SwapSettings.instant();
            default -> SwapSettings.legit();
        };
    }

    private void startPhase(Phase newPhase, int delay) {
        this.phase = newPhase;
        this.phaseStartTime = System.currentTimeMillis();
        this.currentDelay = delay;
        this.ticksInPhase = 0;
    }

    private void sendAntiCheatPreamble() {
        if (mc.getNetworkHandler() == null || ClickPearl.mc.player == null) {
            return;
        }
        boolean bl = this.wasSprinting = AutoSprint.isServerSprinting() || ClickPearl.mc.player.isSprinting();
        if (this.wasSprinting) {
            mc.getNetworkHandler().sendPacket((Packet)new ClientCommandC2SPacket((Entity)ClickPearl.mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
        }
        NetworkUtility.sendInputPacket(false, false, false, false, false, ClickPearl.mc.player.isSneaking(), false);
    }

    private void sendAntiCheatPostamble() {
        PlayerInput input;
        if (mc.getNetworkHandler() == null || ClickPearl.mc.player == null) {
            return;
        }
        if (ClickPearl.mc.player.input != null && (input = ClickPearl.mc.player.input.playerInput) != null) {
            NetworkUtility.sendInputPacket(input.forward(), input.backward(), input.left(), input.right(), input.jump(), input.sneak(), input.sprint());
        }
        if (this.wasSprinting) {
            mc.getNetworkHandler().sendPacket((Packet)new ClientCommandC2SPacket((Entity)ClickPearl.mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
        }
    }

    private void resetState() {
        this.movement.reset();
        this.phase = Phase.IDLE;
        this.savedSlot = -1;
        this.pearlSlot = -1;
        this.fromInventory = false;
        this.phaseStartTime = 0L;
        this.currentDelay = 0;
        this.ticksInPhase = 0;
        this.wasSprinting = false;
    }

    public boolean isRunning() {
        return this.phase != Phase.IDLE;
    }

    @Override
    public void deactivate() {
        if (this.movement.isBlocked()) {
            this.movement.restoreFromCurrent();
        }
        this.resetState();
    }

    public SelectSetting getModeSetting() {
        return this.modeSetting;
    }

    public BindSetting getKeySetting() {
        return this.keySetting;
    }

    public MovementController getMovement() {
        return this.movement;
    }

    public Phase getPhase() {
        return this.phase;
    }

    public int getSavedSlot() {
        return this.savedSlot;
    }

    public int getPearlSlot() {
        return this.pearlSlot;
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

    public int getTicksInPhase() {
        return this.ticksInPhase;
    }

    public boolean isWasSprinting() {
        return this.wasSprinting;
    }

    public long getLastThrowTime() {
        return this.lastThrowTime;
    }

    static enum Phase {
        IDLE,
        PRE_STOP,
        SWAP_TO_HAND,
        AWAIT_ITEM,
        THROW,
        POST_THROW,
        SWAP_BACK,
        RESUMING;

    }
}


