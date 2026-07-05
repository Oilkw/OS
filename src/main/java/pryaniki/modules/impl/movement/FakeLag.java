

package pryaniki.modules.impl.movement;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.math.Box;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.render.Render3D;
import pryaniki.util.timer.StopWatch;

public class FakeLag
extends ModuleStructure {
    private final List<Packet<?>> buffered = new CopyOnWriteArrayList();
    private final StopWatch phaseWatch = new StopWatch();
    private SliderSettings delayMs = new SliderSettings("Задержка", "Задержка в миллисекундах").range(1.0f, 1000.0f).setValue(300.0f);
    private Box box;
    private boolean buffering;
    private boolean releasing;

    public FakeLag() {
        super("FakeLag", "Эмуляция задержки пакетов", ModuleCategory.MOVEMENT);
        this.settings(this.delayMs);
    }

    @Override
    public void activate() {
        this.buffering = true;
        this.phaseWatch.reset();
        if (FakeLag.mc.player != null) {
            this.box = FakeLag.mc.player.getBoundingBox();
        }
    }

    @Override
    public void deactivate() {
        this.flush();
        this.buffered.clear();
        this.box = null;
        this.buffering = false;
    }

    private void flush() {
        if (this.buffered.isEmpty()) {
            return;
        }
        boolean prevBuffering = this.buffering;
        this.buffering = false;
        this.releasing = true;
        this.buffered.forEach(packet -> {
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket(packet);
            }
        });
        this.buffered.clear();
        this.releasing = false;
        this.buffering = prevBuffering;
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (FakeLag.mc.player == null || FakeLag.mc.world == null) {
            return;
        }
        long lag = (long)this.delayMs.getValue();
        if (this.buffering) {
            if (this.phaseWatch.finished(lag)) {
                this.buffering = false;
                this.flush();
                this.phaseWatch.reset();
            }
        } else if (this.phaseWatch.finished(1.0)) {
            this.buffering = true;
            if (FakeLag.mc.player != null) {
                this.box = FakeLag.mc.player.getBoundingBox();
            }
            this.phaseWatch.reset();
        }
    }

    @EventHandler
    public void onPacketSend(PacketEvent event) {
        ClientStatusC2SPacket status;
        if (!event.isSend() || this.releasing || FakeLag.mc.player == null || FakeLag.mc.world == null) {
            return;
        }
        Packet<?> packet = event.getPacket();
        if (packet instanceof PlayerInteractEntityC2SPacket) {
            this.flush();
            this.buffering = false;
            this.phaseWatch.reset();
            return;
        }
        if (packet instanceof ClientStatusC2SPacket && (status = (ClientStatusC2SPacket)packet).getMode() == ClientStatusC2SPacket.Mode.PERFORM_RESPAWN) {
            this.setState(false);
            return;
        }
        if (this.buffering) {
            this.buffered.add(packet);
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPacketReceive(PacketEvent event) {
        if (event.isSend() || FakeLag.mc.player == null || FakeLag.mc.world == null) {
            return;
        }
        Packet<?> packet = event.getPacket();
        if (packet instanceof PlayerRespawnS2CPacket || packet instanceof GameJoinS2CPacket) {
            this.setState(false);
        }
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent event) {
        if (this.box != null && this.buffering) {
            int white = -1;
            Render3D.drawBox(this.box, white, 1.0f, true, false, false);
        }
    }
}


