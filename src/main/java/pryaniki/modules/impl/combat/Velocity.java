

package pryaniki.modules.impl.combat;

import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.common.CommonPingS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.Instance;

public class Velocity
extends ModuleStructure {
    private final SelectSetting mode = new SelectSetting("Режим", "Выберите режим уменьшения отдачи").value("NewGrim", "OldGrim", "Matrix", "Normal").selected("NewGrim");
    private boolean flag;
    private int grimTicks;
    private int ccCooldown;
    private Vec3d pendingVelocity;

    public static Velocity getInstance() {
        return Instance.get(Velocity.class);
    }

    public Velocity() {
        super("Velocity", ModuleCategory.COMBAT);
        this.settings(this.mode);
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        EntityVelocityUpdateS2CPacket pac;
        if (!this.state) {
            return;
        }
        if (e.getType() != PacketEvent.Type.RECEIVE) {
            return;
        }
        if (Velocity.mc.player == null || Velocity.mc.player.isTouchingWater() || Velocity.mc.player.isSubmergedInWater() || Velocity.mc.player.isInLava()) {
            return;
        }
        if (this.ccCooldown > 0) {
            --this.ccCooldown;
            return;
        }
        Packet<?> packet = e.getPacket();
        if (packet instanceof EntityVelocityUpdateS2CPacket && (pac = (EntityVelocityUpdateS2CPacket)packet).getEntityId() == Velocity.mc.player.getId()) {
            this.handleVelocityPacket(e, pac);
        }
        this.handleAdditionalPackets(e);
    }

    private void handleVelocityPacket(PacketEvent e, EntityVelocityUpdateS2CPacket pac) {
        Vec3d velocity = pac.getVelocity();
        switch (this.mode.getSelected()) {
            case "Matrix": {
                if (!this.flag) {
                    e.setCancelled(true);
                    this.flag = true;
                    break;
                }
                this.flag = false;
                e.setCancelled(true);
                this.pendingVelocity = new Vec3d(velocity.x * -0.1, velocity.y, velocity.z * -0.1);
                break;
            }
            case "Normal": {
                e.setCancelled(true);
                break;
            }
            case "OldGrim": {
                e.setCancelled(true);
                this.grimTicks = 6;
                break;
            }
            case "NewGrim": {
                e.setCancelled(true);
                this.flag = true;
            }
        }
    }

    private void handleAdditionalPackets(PacketEvent e) {
        if (this.mode.isSelected("OldGrim") && e.getPacket() instanceof CommonPingS2CPacket && this.grimTicks > 0) {
            e.setCancelled(true);
            --this.grimTicks;
        }
        if (e.getPacket() instanceof PlayerPositionLookS2CPacket && this.mode.isSelected("NewGrim")) {
            this.ccCooldown = 5;
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (!this.state || Velocity.mc.player == null || Velocity.mc.player.isTouchingWater() || Velocity.mc.player.isSubmergedInWater()) {
            return;
        }
        if (this.mode.isSelected("Matrix")) {
            this.handleMatrixTick();
        }
        if (this.mode.isSelected("NewGrim") && this.flag) {
            this.handleNewGrimTick();
        }
        if (this.grimTicks > 0) {
            --this.grimTicks;
        }
    }

    private void handleMatrixTick() {
        if (this.pendingVelocity != null) {
            Velocity.mc.player.setVelocity(this.pendingVelocity);
            this.pendingVelocity = null;
        }
        if (Velocity.mc.player.hurtTime > 0 && !Velocity.mc.player.isOnGround()) {
            double yaw = Velocity.mc.player.getYaw() * ((float)Math.PI / 180);
            double speed = Math.sqrt(Velocity.mc.player.getVelocity().x * Velocity.mc.player.getVelocity().x + Velocity.mc.player.getVelocity().z * Velocity.mc.player.getVelocity().z);
            Velocity.mc.player.setVelocity(-Math.sin(yaw) * speed, Velocity.mc.player.getVelocity().y, Math.cos(yaw) * speed);
            Velocity.mc.player.setSprinting(Velocity.mc.player.age % 2 != 0);
        }
    }

    private void handleNewGrimTick() {
        if (this.ccCooldown <= 0) {
            Velocity.mc.player.networkHandler.sendPacket((Packet)new PlayerMoveC2SPacket.Full(Velocity.mc.player.getX(), Velocity.mc.player.getY(), Velocity.mc.player.getZ(), Velocity.mc.player.getYaw(), Velocity.mc.player.getPitch(), Velocity.mc.player.isOnGround(), false));
            Velocity.mc.player.networkHandler.sendPacket((Packet)new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, BlockPos.ofFloored((Position)Velocity.mc.player.getEntityPos()), Direction.DOWN));
        }
        this.flag = false;
    }

    @Override
    public void activate() {
        super.activate();
        this.grimTicks = 0;
        this.flag = false;
        this.ccCooldown = 0;
        this.pendingVelocity = null;
    }

    @Override
    public void deactivate() {
        super.deactivate();
        this.pendingVelocity = null;
    }

    public void setFlag(boolean flag) {
        this.flag = flag;
    }

    public void setGrimTicks(int grimTicks) {
        this.grimTicks = grimTicks;
    }

    public void setCcCooldown(int ccCooldown) {
        this.ccCooldown = ccCooldown;
    }

    public void setPendingVelocity(Vec3d pendingVelocity) {
        this.pendingVelocity = pendingVelocity;
    }

    public SelectSetting getMode() {
        return this.mode;
    }

    public boolean isFlag() {
        return this.flag;
    }

    public int getGrimTicks() {
        return this.grimTicks;
    }

    public int getCcCooldown() {
        return this.ccCooldown;
    }

    public Vec3d getPendingVelocity() {
        return this.pendingVelocity;
    }
}


