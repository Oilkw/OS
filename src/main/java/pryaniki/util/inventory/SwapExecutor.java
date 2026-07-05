

package pryaniki.util.inventory;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.util.PlayerInput;
import pryaniki.modules.impl.movement.AutoSprint;
import pryaniki.util.inventory.MovementController;
import pryaniki.util.inventory.SwapSettings;
import pryaniki.util.network.NetworkUtility;

public class SwapExecutor {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private Phase phase = Phase.IDLE;
    private final MovementController movement = new MovementController();
    private SwapSettings settings = SwapSettings.defaults();
    private Runnable swapAction;
    private Runnable onComplete;
    private int ticksBlocking;

    public void execute(Runnable swapAction, SwapSettings settings) {
        this.execute(swapAction, settings, null);
    }

    public void execute(Runnable swapAction, SwapSettings settings, Runnable onComplete) {
        if (this.phase != Phase.IDLE) {
            return;
        }
        this.swapAction = swapAction;
        this.settings = settings != null ? settings : SwapSettings.defaults();
        this.onComplete = onComplete;
        this.ticksBlocking = 0;
        if (this.settings.shouldStopMovement()) {
            this.movement.saveState();
            this.movement.block();
            if (this.settings.shouldStopSprint()) {
                this.movement.stopSprint();
            }
            this.phase = Phase.BLOCKING;
        } else {
            this.doSwap();
        }
    }

    public void tick() {
        if (this.phase == Phase.IDLE || this.phase == Phase.FINISHED) {
            return;
        }
        if (SwapExecutor.mc.player == null) {
            this.reset();
            return;
        }
        switch (this.phase.ordinal()) {
            case 1: {
                this.movement.block();
                if (this.settings.shouldStopSprint()) {
                    this.movement.stopSprint();
                }
                ++this.ticksBlocking;
                if (this.ticksBlocking < 1) break;
                this.doSwap();
                break;
            }
            case 2: {
                this.finish();
            }
        }
    }

    private void doSwap() {
        this.phase = Phase.SWAPPING;
        boolean wasSprinting = false;
        if (this.settings.shouldStopMovement() && SwapExecutor.mc.player != null && mc.getNetworkHandler() != null) {
            boolean bl = wasSprinting = AutoSprint.isServerSprinting() || SwapExecutor.mc.player.isSprinting();
            if (wasSprinting) {
                mc.getNetworkHandler().sendPacket((Packet)new ClientCommandC2SPacket((Entity)SwapExecutor.mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
            }
            NetworkUtility.sendInputPacket(false, false, false, false, false, SwapExecutor.mc.player.isSneaking(), false);
        }
        if (this.swapAction != null) {
            this.swapAction.run();
        }
        if (this.settings.shouldStopMovement() && SwapExecutor.mc.player != null && mc.getNetworkHandler() != null && SwapExecutor.mc.player.input != null) {
            PlayerInput input = SwapExecutor.mc.player.input.playerInput;
            if (input != null) {
                NetworkUtility.sendInputPacket(input.forward(), input.backward(), input.left(), input.right(), input.jump(), input.sneak(), input.sprint());
            }
            if (wasSprinting) {
                mc.getNetworkHandler().sendPacket((Packet)new ClientCommandC2SPacket((Entity)SwapExecutor.mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
            }
        }
        this.finish();
    }

    private void finish() {
        if (this.settings.shouldStopMovement()) {
            this.movement.restoreFromCurrent();
        }
        this.phase = Phase.FINISHED;
        if (this.onComplete != null) {
            this.onComplete.run();
        }
        this.reset();
    }

    public void cancel() {
        if (this.movement.isBlocked()) {
            this.movement.restoreFromCurrent();
        }
        this.reset();
    }

    public void reset() {
        this.phase = Phase.IDLE;
        this.swapAction = null;
        this.onComplete = null;
        this.ticksBlocking = 0;
        this.movement.reset();
    }

    public boolean isRunning() {
        return this.phase != Phase.IDLE && this.phase != Phase.FINISHED;
    }

    public boolean isBlocking() {
        return this.movement.isBlocked() || this.isRunning() && this.settings.shouldStopMovement();
    }

    public Phase getPhase() {
        return this.phase;
    }

    public static enum Phase {
        IDLE,
        BLOCKING,
        SWAPPING,
        FINISHED;

    }
}


