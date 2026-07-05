

package pryaniki.util.tps;

import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.util.math.MathHelper;
import pryaniki.Initialization;
import pryaniki.events.api.EventHandler;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.PacketEvent;

public class TPSCalculate {
    private static TPSCalculate instance;
    private float TPS = 20.0f;
    private float adjustTicks = 0.0f;
    private long timestamp;

    public TPSCalculate() {
        instance = this;
        Initialization.getInstance().getManager().getEventManager();
        EventManager.register(this);
    }

    public static TPSCalculate getInstance() {
        return instance;
    }

    @EventHandler
    private void onPacket(PacketEvent e) {
        if (e.getPacket() instanceof WorldTimeUpdateS2CPacket) {
            this.updateTPS();
        }
    }

    private void updateTPS() {
        long delay = System.nanoTime() - this.timestamp;
        float maxTPS = 20.0f;
        float rawTPS = maxTPS * (1.0E9f / (float)delay);
        float boundedTPS = MathHelper.clamp((float)rawTPS, (float)0.0f, (float)maxTPS);
        this.TPS = (float)this.round(boundedTPS);
        this.adjustTicks = boundedTPS - maxTPS;
        this.timestamp = System.nanoTime();
    }

    public double round(double input) {
        return (double)Math.round(input * 100.0) / 100.0;
    }

    public float getTpsRounded() {
        return (float)((double)Math.round(this.TPS * 2.0f) / 2.0);
    }

    public float getTPS() {
        return this.TPS;
    }

    public float getAdjustTicks() {
        return this.adjustTicks;
    }

    public long getTimestamp() {
        return this.timestamp;
    }
}


