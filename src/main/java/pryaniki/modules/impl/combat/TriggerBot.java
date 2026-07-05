

package pryaniki.modules.impl.combat;

import java.util.Objects;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.Pair;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.aura.point.MultiPoint;
import pryaniki.modules.impl.combat.aura.rotations.constructor.LinearConstructor;
import pryaniki.modules.impl.combat.aura.rotations.constructor.RotateConstructor;
import pryaniki.modules.impl.combat.aura.striking.StrikerConstructor;
import pryaniki.modules.impl.combat.aura.target.TargetFinder;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.string.PlayerInteractionHelper;

public class TriggerBot
extends ModuleStructure {
    private static final float RANGE_MARGIN = 0.253f;
    private final TargetFinder targetSelector = new TargetFinder();
    private final MultiPoint pointFinder = new MultiPoint();
    public LivingEntity target;
    public SliderSettings attackRange = new SliderSettings("Range", "").setValue(3f).range(1f, 6f);
    MultiSelectSetting targetType = new MultiSelectSetting("Тип таргета", "Фильтрует список целей по типу").value("Players", "Mobs", "Animals", "Armor Stand").selected("Players", "Mobs", "Animals");
    public MultiSelectSetting attackSetting = new MultiSelectSetting("Настройки", "Параметры атаки").value("Только криты", "Рандомизация крита", "Бить сквозь стены").selected();
    public SelectSetting sprintReset = new SelectSetting("Сброс спринта", "Выбор сброса спринта перед ударом").value("Легитный", "Интенсивный").selected("Легитный");
    public BooleanSetting smartCrits = new BooleanSetting("Умные криты", "Атака на земле когда кулдаун готов").setValue(true).visible(() -> this.attackSetting.isSelected("Только криты"));

    public TriggerBot() {
        super("TriggerBot", "Trigger Bot", ModuleCategory.COMBAT);
        this.settings(this.targetType, this.attackSetting, this.sprintReset, this.smartCrits);
    }

    public static TriggerBot getInstance() {
        return Instance.get(TriggerBot.class);
    }

    @Override
    public void deactivate() {
        this.target = null;
    }

    private LivingEntity updateTarget() {
        TargetFinder.EntityFilter filter = new TargetFinder.EntityFilter(this.targetType.getSelected());
        float range = attackRange.getValue() + 0.253f;
        this.targetSelector.searchTargets(TriggerBot.mc.world.getEntities(), range, 360.0f, this.attackSetting.isSelected("Бить сквозь стены"));
        this.targetSelector.validateTarget(filter::isValid);
        return this.targetSelector.getCurrentTarget();
    }

    public StrikerConstructor.AttackPerpetratorConfigurable getConfig() {
        float baseRange = attackRange.getValue() + 0.253f;
        Pair<Vec3d, Box> pointData = this.pointFinder.computeVector(this.target, baseRange, TurnsConnection.INSTANCE.getRotation(), this.getSmoothMode().randomValue(), this.attackSetting.isSelected("Бить сквозь стены"));
        Vec3d computedPoint = (Vec3d)pointData.getLeft();
        Box hitbox = (Box)pointData.getRight();
        Turns angle = MathAngle.fromVec3d(computedPoint.subtract(Objects.requireNonNull(TriggerBot.mc.player).getEyePos()));
        return new StrikerConstructor.AttackPerpetratorConfigurable(this.target, angle, baseRange, this.attackSetting.getSelected(), null, hitbox);
    }

    public RotateConstructor getSmoothMode() {
        return new LinearConstructor();
    }

    public boolean isResetSprintLegit() {
        return this.sprintReset.isSelected("Легитный");
    }

    public boolean isResetSprintPacket() {
        return this.sprintReset.isSelected("Интенсивный");
    }

    public boolean isOnlyCrits() {
        return this.attackSetting.isSelected("Только криты");
    }

    public boolean isRandomizeCrit() {
        return this.attackSetting.isSelected("Рандомизация крита");
    }

    @EventHandler
    public void tick(TickEvent e) {
        if (PlayerInteractionHelper.nullCheck() || mc.interactionManager == null) {
            target = null;
            return;
        }

        if (mc.crosshairTarget == null || mc.crosshairTarget.getType() != net.minecraft.util.hit.HitResult.Type.ENTITY) {
            target = null;
            return;
        }

        Entity hitEntity = ((EntityHitResult) mc.crosshairTarget).getEntity();
        if (!(hitEntity instanceof LivingEntity living)) {
            target = null;
            return;
        }

        TargetFinder.EntityFilter filter = new TargetFinder.EntityFilter(targetType.getSelected());
        if (!filter.isValid(living)) {
            target = null;
            return;
        }

        if (!attackSetting.isSelected("Бить сквозь стены") && !mc.player.canSee(living)) {
            target = null;
            return;
        }

        float range = attackRange.getValue() + RANGE_MARGIN;
        if (mc.player.distanceTo(living) > range) {
            target = null;
            return;
        }

        target = living;

        if (mc.player.getAttackCooldownProgress(0f) < 0.9f) return;

        if (isOnlyCrits()) {
            boolean canCrit = !mc.player.isOnGround() && mc.player.getVelocity().y < 0;
            boolean smartCrit = smartCrits.isValue() && mc.player.isOnGround();
            if (!canCrit && !smartCrit) return;
        }

        boolean stoppedSprint = false;
        if (isResetSprintPacket()) {
            if (mc.player.isSprinting()) {
                mc.getNetworkHandler().sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
                stoppedSprint = true;
            }
        } else if (isResetSprintLegit()) {
            if (mc.player.isSprinting()) {
                mc.player.setSprinting(false);
                stoppedSprint = true;
            }
        }

        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);

        if (stoppedSprint) {
            mc.getNetworkHandler().sendPacket(new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
        }
    }

    public SelectSetting getSprintReset() {
        return this.sprintReset;
    }

    public BooleanSetting getSmartCrits() {
        return this.smartCrits;
    }
}


