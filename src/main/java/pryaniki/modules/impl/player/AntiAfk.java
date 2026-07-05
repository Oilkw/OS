
package pryaniki.modules.impl.player;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.math.TaskPriority;

public class AntiAfk
extends ModuleStructure {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private float yaw;
    private float pitch = 15.0f;
    Turns rot = new Turns(0.0f, 0.0f);

    public AntiAfk() {
        super("AntiAfk", "Prevents being kicked for AFK", ModuleCategory.PLAYER);
    }

    @Override
    public void activate() {
        if (mc.player != null) {
            this.yaw = mc.player.getYaw();
        }
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (mc.player == null || mc.world == null) {
            return;
        }

        this.yaw += 3.0f;
        this.yaw = MathHelper.wrapDegrees(this.yaw);

        mc.player.setYaw(this.yaw);
        mc.player.setPitch(this.pitch);

        this.rot.setYaw(this.yaw);
        this.rot.setPitch(this.pitch);
        TurnsConnection.INSTANCE.rotateTo(this.rot, TurnsConfig.DEFAULT, TaskPriority.HIGH_IMPORTANCE_1, this);
    }
}
