package pryaniki.modules.impl.movement;

import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.Full;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.LookAndOnGround;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.PositionAndOnGround;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.ExplosionS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.MoveEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.mixin.IExplosionS2CPacket;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.Instance;

import java.lang.annotation.Native;

public class Velocity extends ModuleStructure {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private final SelectSetting mode = new SelectSetting("Режим", "Выберите режим работы Velocity").value("Cancel", "OnGround", "AirStuck").selected("Cancel");
    public final BooleanSetting onlyAura = new BooleanSetting("Только с килкой", "Работать только с активной Aura").setValue(false);
    public final BooleanSetting cc = new BooleanSetting("Выкл. при флаге", "Отключаться при получении флага").setValue(false);
    private int ccCooldown;
    private boolean wasDisabledByFlag;
    private boolean blockMovementPackets;
    private int packetTimer;
    private double anchorX;
    private double anchorY;
    private double anchorZ;

    public static Velocity getInstance() {
        return Instance.get(Velocity.class);
    }

    public Velocity() {
        super("Velocity", "Отменяет движение", ModuleCategory.MOVEMENT);
        this.settings(this.mode, this.onlyAura, this.cc);
    }

    @EventHandler
    public void onPacketReceive(PacketEvent e) {
        if (!this.state) {
            return;
        }
        if (e.getType() != PacketEvent.Type.RECEIVE) {
            return;
        }
        if (mc.player == null || !mc.player.isTouchingWater() && !mc.player.isSubmergedInWater() && !mc.player.isInLava()) {
            if (mc.player == null || !mc.player.isOnFire() || mc.player.hurtTime <= 0) {
                Packet<?> packet = e.getPacket();
                if (packet instanceof PlayerPositionLookS2CPacket) {
                    PlayerPositionLookS2CPacket positionLookPacket = (PlayerPositionLookS2CPacket) packet;
                    if (this.cc.isValue() && !this.wasDisabledByFlag) {
                        this.wasDisabledByFlag = true;
                        this.ccCooldown = 100;
                        this.blockMovementPackets = false;
                        this.deactivate();
                    }
                    if (this.mode.isSelected("OnGround") || this.mode.isSelected("AirStuck")) {
                        this.blockMovementPackets = false;
                        this.packetTimer = 0;
                    }
                    return;
                }
                if (this.onlyAura.isValue()) {
                    if (!Aura.getInstance().isState() || Aura.getInstance().getTarget() == null) {
                        return;
                    }
                }
                if (packet instanceof EntityVelocityUpdateS2CPacket) {
                    EntityVelocityUpdateS2CPacket pac = (EntityVelocityUpdateS2CPacket) packet;
                    if (pac.getEntityId() == mc.player.getId()) {
                        switch (this.mode.getSelected()) {
                            case "Cancel": {
                                e.setCancelled(true);
                                break;
                            }
                            case "OnGround": {
                                if (mc.player.isOnGround()) {
                                    e.setCancelled(true);
                                    this.blockMovementPackets = true;
                                    this.packetTimer = 5;
                                    this.anchorX = mc.player.getX();
                                    this.anchorY = mc.player.getY();
                                    this.anchorZ = mc.player.getZ();
                                }
                                break;
                            }
                            case "AirStuck": {
                                e.setCancelled(true);
                                break;
                            }
                        }
                    }
                }
                if (packet instanceof ExplosionS2CPacket) {
                    IExplosionS2CPacket explosion = (IExplosionS2CPacket) packet;
                    switch (this.mode.getSelected()) {
                        case "Cancel": {
                            explosion.setPlayerKnockback(java.util.Optional.of(new Vec3d(0.0D, 0.0D, 0.0D)));
                            break;
                        }
                        case "OnGround": {
                            if (mc.player.isOnGround()) {
                                explosion.setPlayerKnockback(java.util.Optional.of(new Vec3d(0.0D, 0.0D, 0.0D)));
                                this.blockMovementPackets = true;
                                this.packetTimer = 5;
                                this.anchorX = mc.player.getX();
                                this.anchorY = mc.player.getY();
                                this.anchorZ = mc.player.getZ();
                            }
                            break;
                        }
                        case "AirStuck": {
                            explosion.setPlayerKnockback(java.util.Optional.of(new Vec3d(0.0D, 0.0D, 0.0D)));
                            break;
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    public void onPacketSend(PacketEvent e) {
        if (!this.state) {
            return;
        }
        if ((this.mode.isSelected("OnGround") || this.mode.isSelected("AirStuck")) && this.blockMovementPackets && e.getPacket() instanceof PlayerMoveC2SPacket) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onMove(MoveEvent e) {
        if (!this.state) {
            return;
        }
        if (this.mode.isSelected("AirStuck") && this.blockMovementPackets) {
            e.setMovement(new Vec3d(0.0D, 0.0D, 0.0D));
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (mc.player == null || !this.state) {
            return;
        }
        if (!mc.player.isTouchingWater() && !mc.player.isSubmergedInWater()) {
            if (this.ccCooldown > 0) {
                --this.ccCooldown;
                if (this.ccCooldown == 0) {
                    this.wasDisabledByFlag = false;
                }
            }
            if (this.mode.isSelected("OnGround") && this.blockMovementPackets) {
                if (!mc.player.isOnGround()) {
                    this.blockMovementPackets = false;
                    this.packetTimer = 0;
                } else if (this.packetTimer > 0) {
                    --this.packetTimer;
                    if (this.packetTimer == 0) {
                        mc.player.networkHandler.sendPacket(new PositionAndOnGround(mc.player.getX(), mc.player.getY(), mc.player.getZ(), true, false));
                        this.packetTimer = 5;
                    }
                }
            }
            if (this.mode.isSelected("AirStuck")) {
                this.handleAirStuckMode();
            }
        } else {
            this.blockMovementPackets = false;
        }
    }

    private void handleAirStuckMode() {
        if (mc.player.getVelocity().getY() < -0.1D && !mc.player.isOnGround() && mc.player.fallDistance > 0.7F && !this.blockMovementPackets) {
            this.blockMovementPackets = true;
            this.packetTimer = 5;
            this.anchorX = mc.player.getX();
            this.anchorY = mc.player.getY();
            this.anchorZ = mc.player.getZ();
        }
        if (this.blockMovementPackets) {
            if (!mc.player.isOnGround() && !(mc.player.getVelocity().getY() >= -0.1D) && !(mc.player.fallDistance <= 0.7F)) {
                double distance = Math.sqrt(Math.pow(mc.player.getX() - this.anchorX, 2.0D) + Math.pow(mc.player.getY() - this.anchorY, 2.0D) + Math.pow(mc.player.getZ() - this.anchorZ, 2.0D));
                if (distance > 2.0D) {
                    this.blockMovementPackets = false;
                    this.packetTimer = 0;
                } else {
                    mc.player.networkHandler.sendPacket(new LookAndOnGround(mc.player.getYaw(), mc.player.getPitch(), false, false));
                    if (this.packetTimer > 0) {
                        --this.packetTimer;
                        if (this.packetTimer == 0) {
                            mc.player.networkHandler.sendPacket(new Full(this.anchorX, this.anchorY, this.anchorZ, mc.player.getYaw(), mc.player.getPitch(), false, false));
                            this.packetTimer = 5;
                        }
                    }
                }
            } else {
                this.blockMovementPackets = false;
                this.packetTimer = 0;
            }
        } else {
            this.blockMovementPackets = false;
            this.packetTimer = 0;
        }
    }

    public boolean isAirStuckActive() {
        return this.state && this.mode.isSelected("AirStuck") && this.blockMovementPackets && !mc.player.isOnGround() && mc.player.getVelocity().getY() < 0.0D;
    }

    @Override
    public void activate() {
        super.activate();
        this.ccCooldown = 0;
        this.wasDisabledByFlag = false;
        this.blockMovementPackets = false;
        this.packetTimer = 0;
        this.anchorX = 0.0D;
        this.anchorY = 0.0D;
        this.anchorZ = 0.0D;
    }

    @Override
    public void deactivate() {
        super.deactivate();
        this.ccCooldown = 0;
        this.wasDisabledByFlag = false;
        this.blockMovementPackets = false;
        this.packetTimer = 0;
        this.anchorX = 0.0D;
        this.anchorY = 0.0D;
        this.anchorZ = 0.0D;
    }

    public SelectSetting getMode() {
        return this.mode;
    }

    public BooleanSetting getOnlyAura() {
        return this.onlyAura;
    }

    public BooleanSetting getCc() {
        return this.cc;
    }

    public int getCcCooldown() {
        return this.ccCooldown;
    }

    public boolean isWasDisabledByFlag() {
        return this.wasDisabledByFlag;
    }

    public boolean isBlockMovementPackets() {
        return this.blockMovementPackets;
    }

    public int getPacketTimer() {
        return this.packetTimer;
    }

    public double getAnchorX() {
        return this.anchorX;
    }

    public double getAnchorY() {
        return this.anchorY;
    }

    public double getAnchorZ() {
        return this.anchorZ;
    }
}