

package pryaniki.modules.impl.movement;

import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.util.Instance;

public class AutoSprint
extends ModuleStructure {
    public static int tickStop;
    private static volatile boolean serverSprintState;
    private final BooleanSetting noReset = new BooleanSetting("Не сбрасывать спринт", "Don't reset sprint for crits").setValue(false);

    public static AutoSprint getInstance() {
        return Instance.get(AutoSprint.class);
    }

    public AutoSprint() {
        super("AutoSprint", ModuleCategory.MOVEMENT);
        this.settings(this.noReset);
    }

    @EventHandler
    public void onPacket(PacketEvent event) {
        if (event.getType() != PacketEvent.Type.SEND) {
            return;
        }
        Packet<?> packet = event.getPacket();
        if (!(packet instanceof ClientCommandC2SPacket)) {
            return;
        }
        ClientCommandC2SPacket packet2 = (ClientCommandC2SPacket)packet;
        if (packet2.getMode() == ClientCommandC2SPacket.Mode.START_SPRINTING) {
            if (serverSprintState) {
                event.cancel();
                return;
            }
            serverSprintState = true;
        } else if (packet2.getMode() == ClientCommandC2SPacket.Mode.STOP_SPRINTING) {
            if (!serverSprintState) {
                event.cancel();
                return;
            }
            serverSprintState = false;
        }
    }

    public static boolean isServerSprinting() {
        return serverSprintState;
    }

    public static void resetServerState() {
        serverSprintState = false;
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (AutoSprint.mc.player == null) {
            return;
        }
        this.processSprint();
    }

    private void processSprint() {
        boolean sneaking;
        boolean horizontal = AutoSprint.mc.player.horizontalCollision && !AutoSprint.mc.player.collidedSoftly;
        boolean bl = sneaking = AutoSprint.mc.player.isSneaking() && !AutoSprint.mc.player.isSwimming();
        if (tickStop > 0 || sneaking) {
            AutoSprint.mc.player.setSprinting(false);
        } else if (!horizontal && AutoSprint.mc.player.forwardSpeed > 0.0f) {
            AutoSprint.mc.player.setSprinting(true);
        }
        --tickStop;
    }

    @Override
    public void deactivate() {
        AutoSprint.resetServerState();
    }

    public BooleanSetting getNoReset() {
        return this.noReset;
    }

    static {
        serverSprintState = false;
    }
}


