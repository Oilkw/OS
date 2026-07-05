

package pryaniki.modules.impl.misc;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.common.ResourcePackStatusC2SPacket;
import net.minecraft.network.packet.s2c.common.ResourcePackSendS2CPacket;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.timer.TimerUtil;

public class ServerRPSpoofer
extends ModuleStructure {
    private ResourcePackAction currentAction = ResourcePackAction.WAIT;
    private final TimerUtil counter = TimerUtil.create();

    public ServerRPSpoofer() {
        super("ServerRPSpoof", "Server RP Spoof", ModuleCategory.MISC);
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        if (e.getPacket() instanceof ResourcePackSendS2CPacket) {
            this.currentAction = ResourcePackAction.ACCEPT;
            e.cancel();
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        ClientPlayNetworkHandler networkHandler = mc.getNetworkHandler();
        if (networkHandler != null) {
            this.processResourcePackAction(networkHandler);
        }
    }

    private void processResourcePackAction(ClientPlayNetworkHandler networkHandler) {
        if (this.currentAction == ResourcePackAction.ACCEPT) {
            networkHandler.sendPacket((Packet)new ResourcePackStatusC2SPacket(ServerRPSpoofer.mc.player.getUuid(), ResourcePackStatusC2SPacket.Status.ACCEPTED));
            this.currentAction = ResourcePackAction.SEND;
            this.counter.resetCounter();
        } else if (this.currentAction == ResourcePackAction.SEND && this.counter.isReached(300L)) {
            networkHandler.sendPacket((Packet)new ResourcePackStatusC2SPacket(ServerRPSpoofer.mc.player.getUuid(), ResourcePackStatusC2SPacket.Status.SUCCESSFULLY_LOADED));
            this.currentAction = ResourcePackAction.WAIT;
        }
    }

    @Override
    public void deactivate() {
        this.currentAction = ResourcePackAction.WAIT;
        super.deactivate();
    }

    public static enum ResourcePackAction {
        ACCEPT,
        SEND,
        WAIT;

    }
}


