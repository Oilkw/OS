

package pryaniki.modules.impl.misc;

import java.util.function.IntFunction;
import net.minecraft.client.network.PendingUpdateManager;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.HotBarScrollEvent;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.KeyEvent;
import pryaniki.events.impl.RotationUpdateEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.mixin.ClientWorldAccessor;
import pryaniki.modules.impl.combat.aura.rotations.constructor.LinearConstructor;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.inventory.MovementController;
import pryaniki.util.inventory.SwapSettings;
import pryaniki.util.math.TaskPriority;
import pryaniki.util.string.chat.ChatMessage;

public class WindJump
extends ModuleStructure {
    private final SelectSetting modeSetting = new SelectSetting("Режим", "Способ броска").value("Instant", "Legit").selected("Legit");
    private final BindSetting keySetting = new BindSetting("Кнопка", "Кнопка для заряда ветра");
    private final MovementController movement = new MovementController();
    private final float THROW_PITCH = 90.0f;
    private Phase phase = Phase.IDLE;
    private int savedSlot = -1;
    private int chargeSlot = -1;
    private boolean fromInventory = false;
    private long phaseStartTime = 0L;
    private int currentDelay = 0;
    private long lastThrowTime = 0L;
    private int rotationTicks = 0;
    private boolean pendingThrow = false;

    public WindJump() {
        super("WindJump", "Wind Jump", ModuleCategory.MISC);
        this.settings(this.modeSetting, this.keySetting);
    }

    @EventHandler
    public void onKey(KeyEvent e) {
        if (WindJump.mc.player == null || WindJump.mc.world == null) {
            return;
        }
        if (WindJump.mc.currentScreen != null) {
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
            this.tryThrowCharge();
        }
    }

    @EventHandler
    public void onScroll(HotBarScrollEvent e) {
        if (WindJump.mc.player == null || WindJump.mc.world == null) {
            return;
        }
        if (WindJump.mc.currentScreen != null) {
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
            this.tryThrowCharge();
        }
    }

    private void tryThrowCharge() {
        if (System.currentTimeMillis() - this.lastThrowTime < 100L) {
            return;
        }
        this.lastThrowTime = System.currentTimeMillis();
        this.startChargeProcess();
    }

    @EventHandler
    public void onRotationUpdate(RotationUpdateEvent event) {
        if (WindJump.mc.player == null || WindJump.mc.world == null) {
            return;
        }
        if (event.getType() == 0 && (this.phase == Phase.ROTATE_DOWN || this.phase == Phase.THROW)) {
            Turns throwAngle = new Turns(WindJump.mc.player.getYaw(), 90.0f);
            TurnsConfig config = new TurnsConfig(new LinearConstructor(), true, true);
            TurnsConnection.INSTANCE.rotateTo(throwAngle, 3, config, TaskPriority.HIGH_IMPORTANCE_1, this);
        }
        if (event.getType() == 2 && this.pendingThrow) {
            this.performThrow();
            this.pendingThrow = false;
        }
    }

    private void performThrow() {
        if (WindJump.mc.player == null) {
            return;
        }
        Turns rotation = TurnsConnection.INSTANCE.getRotation();
        if (rotation == null) {
            rotation = MathAngle.cameraAngle();
        }
        Turns finalRotation = rotation;
        this.sendSequencedPacket(sequence -> new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, sequence, finalRotation.getYaw(), finalRotation.getPitch()));
        WindJump.mc.player.swingHand(Hand.MAIN_HAND);
        SwapSettings settings = this.buildSettings();
        this.startPhase(Phase.POST_THROW, settings.randomPostSwapDelay());
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (WindJump.mc.player == null || WindJump.mc.world == null) {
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

    @EventHandler
    public void onInput(InputEvent e) {
        if (WindJump.mc.player == null) {
            return;
        }
        if (this.movement.isBlocked()) {
            e.setDirectionalLow(false, false, false, false);
            e.setJumping(false);
        }
    }

    private void startChargeProcess() {
        this.savedSlot = WindJump.mc.player.getInventory().getSelectedSlot();
        int hotbarSlot = InventoryUtils.findItemInHotbar(Items.WIND_CHARGE);
        if (hotbarSlot != -1) {
            this.chargeSlot = hotbarSlot;
            this.fromInventory = false;
            InventoryUtils.selectSlot(this.chargeSlot);
            this.startPhase(Phase.AWAIT_ITEM, 0);
            return;
        }
        int invSlot = InventoryUtils.findItemInInventory(Items.WIND_CHARGE);
        if (invSlot != -1) {
            this.chargeSlot = invSlot;
            this.fromInventory = true;
            SwapSettings settings = this.buildSettings();
            if (settings.shouldStopMovement()) {
                this.startPhase(Phase.PRE_STOP, settings.randomPreStopDelay());
            } else {
                this.startPhase(Phase.SWAP_TO_HAND, 0);
            }
        } else {
            ChatMessage.brandmessage("Нету заряда ветра");
            this.resetState();
        }
    }

    private boolean processTick() {
        if (WindJump.mc.player == null || WindJump.mc.currentScreen != null) {
            this.resetState();
            return false;
        }
        long elapsed = System.currentTimeMillis() - this.phaseStartTime;
        SwapSettings settings = this.buildSettings();
        switch (this.phase.ordinal()) {
            case 1: {
                if (elapsed < (long)this.currentDelay) break;
                this.movement.saveState();
                this.movement.block();
                if (settings.shouldStopSprint()) {
                    this.movement.stopSprint();
                }
                this.startPhase(Phase.STOPPING, 0);
                return true;
            }
            case 2: {
                this.movement.block();
                if (settings.shouldStopSprint()) {
                    this.movement.stopSprint();
                }
                this.startPhase(Phase.WAIT_STOP, settings.randomWaitStopDelay());
                return this.currentDelay == 0;
            }
            case 3: {
                boolean timeout;
                this.movement.block();
                boolean stopped = this.movement.isPlayerStopped(settings.getVelocityThreshold());
                boolean bl = timeout = elapsed >= (long)this.currentDelay;
                if (!stopped && !timeout) break;
                this.startPhase(Phase.PRE_SWAP, settings.randomPreSwapDelay());
                return this.currentDelay == 0;
            }
            case 4: {
                this.movement.block();
                if (elapsed < (long)this.currentDelay) break;
                this.startPhase(Phase.SWAP_TO_HAND, 0);
                return true;
            }
            case 5: {
                int hotbarSlot = WindJump.mc.player.getInventory().getSelectedSlot();
                InventoryUtils.click(this.chargeSlot, hotbarSlot, SlotActionType.SWAP);
                this.startPhase(Phase.AWAIT_ITEM, 0);
                return true;
            }
            case 6: {
                if (WindJump.mc.player.getMainHandStack().getItem() != Items.WIND_CHARGE) break;
                this.rotationTicks = 0;
                this.startPhase(Phase.ROTATE_DOWN, 0);
                return true;
            }
            case 7: {
                boolean waitedEnough;
                ++this.rotationTicks;
                Turns currentRotation = TurnsConnection.INSTANCE.getRotation();
                boolean rotationReady = currentRotation != null && currentRotation.getPitch() >= 80.0f;
                boolean bl = waitedEnough = this.rotationTicks >= 2;
                if (rotationReady && waitedEnough) {
                    this.startPhase(Phase.THROW, 0);
                    return true;
                }
                if (this.rotationTicks <= 10) break;
                this.resetState();
                return false;
            }
            case 8: {
                this.pendingThrow = true;
                return false;
            }
            case 9: {
                if (elapsed < (long)this.currentDelay) break;
                if (this.fromInventory) {
                    this.startPhase(Phase.SWAP_BACK, 0);
                    return true;
                }
                InventoryUtils.selectSlot(this.savedSlot);
                this.startPhase(Phase.RESUMING, settings.randomResumeDelay());
                return this.currentDelay == 0;
            }
            case 10: {
                int hotbarSlot = WindJump.mc.player.getInventory().getSelectedSlot();
                InventoryUtils.click(this.chargeSlot, hotbarSlot, SlotActionType.SWAP);
                InventoryUtils.selectSlot(this.savedSlot);
                if (settings.shouldCloseInventory()) {
                    InventoryUtils.closeScreen();
                }
                this.startPhase(Phase.RESUMING, settings.randomResumeDelay());
                return this.currentDelay == 0;
            }
            case 11: {
                if (elapsed < (long)this.currentDelay) break;
                if (this.buildSettings().shouldStopMovement()) {
                    this.movement.restoreFromCurrent();
                }
                TurnsConnection.INSTANCE.clear();
                this.resetState();
                return false;
            }
        }
        return false;
    }

    private void sendSequencedPacket(IntFunction<Packet<?>> packetCreator) {
        if (WindJump.mc.player == null || mc.getNetworkHandler() == null || WindJump.mc.world == null) {
            return;
        }
        try {
            ClientWorldAccessor worldAccessor = (ClientWorldAccessor)WindJump.mc.world;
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
    }

    private void resetState() {
        this.movement.reset();
        this.phase = Phase.IDLE;
        this.savedSlot = -1;
        this.chargeSlot = -1;
        this.fromInventory = false;
        this.phaseStartTime = 0L;
        this.currentDelay = 0;
        this.rotationTicks = 0;
        this.pendingThrow = false;
    }

    public boolean isRunning() {
        return this.phase != Phase.IDLE;
    }

    @Override
    public void deactivate() {
        if (this.movement.isBlocked()) {
            this.movement.restoreFromCurrent();
        }
        TurnsConnection.INSTANCE.clear();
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

    public float getTHROW_PITCH() {
        return this.THROW_PITCH;
    }

    public Phase getPhase() {
        return this.phase;
    }

    public int getSavedSlot() {
        return this.savedSlot;
    }

    public int getChargeSlot() {
        return this.chargeSlot;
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

    public long getLastThrowTime() {
        return this.lastThrowTime;
    }

    public int getRotationTicks() {
        return this.rotationTicks;
    }

    public boolean isPendingThrow() {
        return this.pendingThrow;
    }

    static enum Phase {
        IDLE,
        PRE_STOP,
        STOPPING,
        WAIT_STOP,
        PRE_SWAP,
        SWAP_TO_HAND,
        AWAIT_ITEM,
        ROTATE_DOWN,
        THROW,
        POST_THROW,
        SWAP_BACK,
        RESUMING;

    }
}


