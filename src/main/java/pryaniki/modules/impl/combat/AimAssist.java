
package pryaniki.modules.impl.combat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.repository.friend.FriendUtils;
import pryaniki.util.timer.TimerUtil;

import static net.minecraft.util.hit.HitResult.Type.ENTITY;
import static net.minecraft.util.math.MathHelper.wrapDegrees;

public class AimAssist extends ModuleStructure {
    private final SliderSettings aimRange = new SliderSettings("Range", "Range").setValue(20f).range(1f, 30f);
    private final SliderSettings aimStrength = new SliderSettings("Strength", "Aim strength").setValue(30f).range(1f, 100f);
    private final SliderSettings aimSmooth = new SliderSettings("Smooth", "Aim smooth").setValue(45f).range(1f, 180f);
    private final SliderSettings aimTime = new SliderSettings("AimTime", "Ticks to activate").setValue(2).range(1, 10);
    private final BooleanSetting ignoreWalls = new BooleanSetting("IgnoreWalls", "Ignore walls").setValue(true);
    private final BooleanSetting ignoreTeam = new BooleanSetting("IgnoreTeam", "Ignore team").setValue(true);
    private final SliderSettings reactionTime = new SliderSettings("ReactionTime", "Reaction time").setValue(80f).range(1f, 500f).visible(() -> !ignoreWalls.isValue());
    private final BooleanSetting ignoreInvisible = new BooleanSetting("IgnoreInvis", "Ignore invisible").setValue(false);

    private float rotationYaw = Float.NaN;
    private float assistAcceleration;
    private int aimTicks;
    private final TimerUtil visibleTimer = new TimerUtil();

    public AimAssist() {
        super("AimAssist", "Aim Assist", ModuleCategory.COMBAT);
        this.settings(aimRange, aimStrength, aimSmooth, aimTime, ignoreWalls, ignoreTeam, reactionTime, ignoreInvisible);
    }

    public static AimAssist getInstance() {
        return Instance.get(AimAssist.class);
    }

    @Override
    public void activate() {
        rotationYaw = Float.NaN;
        assistAcceleration = 0;
        aimTicks = 0;
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (mc.player == null || mc.world == null) return;

        if (mc.crosshairTarget != null && mc.crosshairTarget.getType() == ENTITY)
            aimTicks++;
        else
            aimTicks = 0;

        if (aimTicks >= aimTime.getInt()) {
            assistAcceleration = 0;
            return;
        }

        PlayerEntity target = findNearestTarget();
        assistAcceleration = Math.min(1f, assistAcceleration + aimStrength.getValue() / 10000f);

        if (target != null) {
            if (!mc.player.canSee(target) && !ignoreWalls.isValue())
                visibleTimer.reset();

            if (!visibleTimer.isReached((long) reactionTime.getValue())) {
                rotationYaw = Float.NaN;
                return;
            }

            if (Float.isNaN(rotationYaw))
                rotationYaw = mc.player.getYaw();

            float targetYaw = (float) Math.toDegrees(Math.atan2(target.getZ() - mc.player.getZ(), target.getX() - mc.player.getX())) - 90;
            float delta_yaw = wrapDegrees(targetYaw - rotationYaw);

            float deltaYaw = MathHelper.clamp(Math.abs(delta_yaw), 0f, aimSmooth.getValue());
            rotationYaw += (delta_yaw > 0 ? deltaYaw : -deltaYaw);
        } else {
            rotationYaw = Float.NaN;
        }
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {
        if (mc.player == null || Float.isNaN(rotationYaw)) return;

        float diff = wrapDegrees(rotationYaw - mc.player.getYaw());
        mc.player.setYaw(mc.player.getYaw() + diff * assistAcceleration);
    }

    private PlayerEntity findNearestTarget() {
        PlayerEntity nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (Entity entity : mc.world.getEntities()) {
            if (!(entity instanceof PlayerEntity pl)) continue;
            if (pl == mc.player) continue;
            if (!pl.isAlive()) continue;
            if (pl.isInvisible() && ignoreInvisible.isValue()) continue;
            if (FriendUtils.isFriend(pl)) continue;
            if (ignoreTeam.isValue() && mc.player.getScoreboardTeam() != null
                    && mc.player.getScoreboardTeam() == pl.getScoreboardTeam())
                continue;

            double dist = mc.player.distanceTo(pl);
            if (dist > aimRange.getValue()) continue;
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = pl;
            }
        }

        return nearest;
    }
}
