

package pryaniki.modules.impl.player;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.MathHelper;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.Instance;
import pryaniki.util.math.TaskPriority;

public class AutoPilot
extends ModuleStructure {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    public ItemEntity target;
    private float lastYaw;
    private float lastPitch;
    private float targetYaw;
    private float targetPitch;
    Turns rot = new Turns(0.0f, 0.0f);

    public AutoPilot() {
        super("AutoPilot", "Auto Pilot", ModuleCategory.MISC);
    }

    public static AutoPilot getInstance() {
        return Instance.get(AutoPilot.class);
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (AutoPilot.mc.player == null || AutoPilot.mc.world == null || mc.getNetworkHandler() == null) {
            this.target = null;
            return;
        }
        this.target = this.findTarget();
        if (this.target != null) {
            this.processRotation();
        } else {
            this.lastYaw = AutoPilot.mc.player.getYaw();
            this.lastPitch = AutoPilot.mc.player.getPitch();
        }
    }

    private void processRotation() {
        double dx = this.target.getEntityPos().getX() - AutoPilot.mc.player.getEntityPos().getX();
        double dy = this.target.getEntityPos().getY() - (AutoPilot.mc.player.getEntityPos().getY() + (double)AutoPilot.mc.player.getEyeHeight(AutoPilot.mc.player.getPose()));
        double dz = this.target.getEntityPos().getZ() - AutoPilot.mc.player.getEntityPos().getZ();
        this.targetYaw = (float)(Math.atan2(dz, dx) * 180.0 / Math.PI - 90.0);
        this.targetPitch = (float)(-Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI);
        float maxRotation = 1024.0f;
        float yawDiff = MathHelper.wrapDegrees((float)(this.targetYaw - this.lastYaw));
        float yawStep = MathHelper.clamp((float)yawDiff, (float)(-maxRotation), (float)maxRotation);
        this.lastYaw += yawStep;
        float pitchDiff = MathHelper.wrapDegrees((float)(this.targetPitch - this.lastPitch));
        float pitchStep = MathHelper.clamp((float)pitchDiff, (float)(-maxRotation), (float)maxRotation);
        this.lastPitch += pitchStep;
        AutoPilot.mc.player.setYaw(this.lastYaw);
        AutoPilot.mc.player.setPitch(this.lastPitch);
        this.rot.setYaw(this.lastYaw);
        this.rot.setPitch(this.lastPitch);
        TurnsConnection.INSTANCE.rotateTo(this.rot, TurnsConfig.DEFAULT, TaskPriority.HIGH_IMPORTANCE_1, this);
    }

    private ItemEntity findTarget() {
        List items = AutoPilot.mc.world.getEntitiesByClass(ItemEntity.class, AutoPilot.mc.player.getBoundingBox().expand(50.0), e -> e.isAlive() && this.isValidItem((ItemEntity)e)).stream().sorted(Comparator.comparingDouble(e -> AutoPilot.mc.player.squaredDistanceTo((Entity)e))).collect(Collectors.toList());
        return items.isEmpty() ? null : (ItemEntity)items.get(0);
    }

    private boolean isValidItem(ItemEntity item) {
        ItemStack stack = item.getStack();
        return stack.getItem() == Items.SPAWNER || stack.getItem() == Items.PLAYER_HEAD || stack.getItem() == Items.ENCHANTED_GOLDEN_APPLE || stack.getItem().toString().contains("_spawn_egg");
    }

    @Override
    public void deactivate() {
        this.target = null;
        if (AutoPilot.mc.player != null) {
            mc.getNetworkHandler().sendPacket((Packet)new PlayerMoveC2SPacket.Full(AutoPilot.mc.player.getEntityPos().getX(), AutoPilot.mc.player.getEntityPos().getY(), AutoPilot.mc.player.getEntityPos().getZ(), AutoPilot.mc.player.getYaw(), AutoPilot.mc.player.getPitch(), AutoPilot.mc.player.isOnGround(), false));
        }
    }
}


