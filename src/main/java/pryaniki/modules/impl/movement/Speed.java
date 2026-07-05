
package pryaniki.modules.impl.movement;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.PlayerTravelEvent;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.move.MoveUtil;

public class Speed extends ModuleStructure {
    private final SelectSetting mode = new SelectSetting("Режим", "").value("Grim", "Closest");
    private final BooleanSetting pauseInLiquids = new BooleanSetting("Пауза в жидкостях", "").setValue(false);
    private final BooleanSetting pauseWhileSneaking = new BooleanSetting("Пауза при приседе", "").setValue(false);
    private final BooleanSetting onlyPlayers = new BooleanSetting("Только игроки", "").setValue(false);
    private final SliderSettings grimRadius = new SliderSettings("Дистанция", "").setValue(0.5f).range(0.1f, 4.0f);
    private final SliderSettings grimBoost = new SliderSettings("Буст", "").setValue(0.08f).range(0.01f, 0.3f);
    private final BooleanSetting pauseOnFlag = new BooleanSetting("Пауза при флаге", "").setValue(true);

    private long flagPauseUntil = 0;

    public static Speed getInstance() {
        return Instance.get(Speed.class);
    }

    public Speed() {
        super("Speed", "Поможет умереть быстрее", ModuleCategory.MOVEMENT);
        this.grimBoost.visible(() -> this.mode.isSelected("Grim") || this.mode.isSelected("Closest"));
        this.grimRadius.visible(() -> this.mode.isSelected("Closest"));
        this.onlyPlayers.visible(() -> this.mode.isSelected("Closest"));
        this.settings(this.mode, this.pauseInLiquids, this.pauseWhileSneaking, this.onlyPlayers, this.grimRadius, this.grimBoost, this.pauseOnFlag);
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        if (e.getType() != PacketEvent.Type.RECEIVE) return;
        if (e.getPacket() instanceof PlayerPositionLookS2CPacket) {
            if (this.pauseOnFlag.isValue()) {
                this.flagPauseUntil = System.currentTimeMillis() + 1000;
            }
        }
    }

    @EventHandler
    public void onPlayerTravel(PlayerTravelEvent e) {
        if (!e.isPre() || mc.player == null || mc.world == null) return;
        if (this.mode.isSelected("Grim")) {
            this.handleGrimMode();
        } else {
            this.handleCollision();
        }
    }


    private void handleGrimMode() {
        if (mc.player == null || mc.world == null) return;
        if (this.pauseInLiquids.isValue() && mc.player.isTouchingWater()) return;
        if (this.pauseWhileSneaking.isValue() && mc.player.isSneaking()) return;
        if (!MoveUtil.hasPlayerMovement()) return;
        if (this.pauseOnFlag.isValue() && System.currentTimeMillis() < this.flagPauseUntil) return;

        int collisions = 0;
        for (Entity entity : mc.world.getEntities()) {
            if (entity == null || entity == mc.player || entity instanceof ArmorStandEntity) continue;
            if (!(entity instanceof LivingEntity) && !(entity instanceof BoatEntity)) continue;
            if (entity instanceof PlayerEntity player && this.isNPC(player)) continue;
            if (mc.player.getBoundingBox().expand(0.5).intersects(entity.getBoundingBox())) {
                collisions++;
            }
        }

        if (collisions > 0) {
            float yaw = mc.player.getYaw();
            double boost = this.grimBoost.getValue() * collisions;
            mc.player.addVelocity(
                -Math.sin(Math.toRadians(yaw)) * boost,
                0.0,
                Math.cos(Math.toRadians(yaw)) * boost
            );
        }
    }


    private void handleCollision() {
        if (mc.player == null || mc.world == null) return;
        if (this.pauseInLiquids.isValue() && mc.player.isTouchingWater()) return;
        if (this.pauseWhileSneaking.isValue() && mc.player.isSneaking()) return;
        if (!MoveUtil.hasPlayerMovement()) return;
        if (this.pauseOnFlag.isValue() && System.currentTimeMillis() < this.flagPauseUntil) return;

        Entity closestEntity = null;
        double closestDistSq = Double.MAX_VALUE;

        float maxDist = this.grimRadius.getValue();
        double maxDistSq = maxDist * maxDist;

        LivingEntity auraTarget = Aura.getInstance().getTarget();

        for (Entity ent : mc.world.getEntities()) {
            if (ent == mc.player) continue;
            if (ent instanceof ArmorStandEntity) continue;
            if (this.onlyPlayers.isValue() && !(ent instanceof PlayerEntity)) continue;
            if (!(ent instanceof LivingEntity) && !(ent instanceof BoatEntity)) continue;

            if (ent instanceof PlayerEntity player) {
                if (this.isNPC(player)) continue;
            }

            double distSq = mc.player.squaredDistanceTo(ent);
            if (distSq <= maxDistSq && distSq < closestDistSq) {
                closestDistSq = distSq;
                closestEntity = ent;
            }
        }

        if (closestEntity != null) {
            float yaw = mc.player.getYaw();

            if (Aura.getInstance().isState() && auraTarget != null) {
                yaw = (float) Math.toDegrees(Math.atan2(auraTarget.getZ() - mc.player.getZ(), auraTarget.getX() - mc.player.getX())) - 90.0f;
            }

            mc.player.addVelocity(-Math.sin(Math.toRadians(yaw)) * this.grimBoost.getValue(), 0.0, Math.cos(Math.toRadians(yaw)) * this.grimBoost.getValue());
        }
    }

    private boolean isNPC(PlayerEntity player) {
        if (player.getId() < 0) return true;
        if (player.getGameProfile() == null) return true;
        String name = player.getName().getString();
        if (name.startsWith("[NPC]") || name.contains("§")) return true;
        if (mc.getNetworkHandler() != null) {
            var entry = mc.getNetworkHandler().getPlayerListEntry(player.getUuid());
            if (entry == null) return true;
        }
        return false;
    }

    @Override
    public void activate() {
        TargetStrafe targetStrafe = TargetStrafe.getInstance();
        if (targetStrafe != null && targetStrafe.isState()) {
            targetStrafe.setState(false);
        }
        super.activate();
    }
}