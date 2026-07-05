package pryaniki.modules.impl.combat;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientStatusC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.ClickSlotEvent;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.RotationUpdateEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.aura.point.MultiPoint;
import pryaniki.modules.impl.combat.aura.rotations.constructor.LinearConstructor;
import pryaniki.modules.impl.combat.aura.rotations.constructor.RotateConstructor;
import pryaniki.modules.impl.combat.aura.rotations.impl.AresAngle;
import pryaniki.modules.impl.combat.aura.rotations.impl.LegitAngle;
import pryaniki.modules.impl.combat.aura.rotations.impl.MatrixAngle;
import pryaniki.modules.impl.combat.aura.rotations.impl.SnapAngle;
import pryaniki.modules.impl.combat.aura.striking.StrikerConstructor;
import pryaniki.modules.impl.combat.aura.target.TargetFinder;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.utils.SprintManager;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.impl.movement.ElytraTarget;
import pryaniki.modules.impl.player.AutoPotion;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.math.TaskPriority;
import pryaniki.util.string.PlayerInteractionHelper;

public class Aura extends ModuleStructure {
    private static final float RANGE_MARGIN = 0.253f;

    public static Aura getInstance() {
        return Instance.get(Aura.class);
    }

    private final TargetFinder targetSelector = new TargetFinder();
    private final MultiPoint pointFinder = new MultiPoint();
    public static LivingEntity target;
    private LivingEntity lastTarget;

    private final List<Packet<?>> packets = new CopyOnWriteArrayList<>();
    public static int tickStop = -1;
    private int itemMovePauseTicks = 0;
    private long lastAttackTime = 0L;
    private final SprintManager sprintManager = new SprintManager(SprintManager.SprintType.RAGE);

    private final SelectSetting aimMode = new SelectSetting("Режим наводки", "Выберите тип ротации.")
            .value("Matrix", "Snap", "Legit", "Ares")
            .selected("Matrix");
    private final SliderSettings snapHold = new SliderSettings("Задержка Snap", "Как долго Snap держит цель после удара.")
            .setValue(50.0f).range(1.0f, 300.0f)
            .visible(() -> this.aimMode.isSelected("Snap"));
    private final SliderSettings snapSpeed = new SliderSettings("Скорость Snap", "Скорость входа/возврата Snap.")
            .setValue(50.0f).range(15.0f, 180.0f)
            .visible(() -> this.aimMode.isSelected("Snap"));
    private final SliderSettings legitSpeed = new SliderSettings("Скорость Legit", "Скорость наведения Legit.")
            .setValue(15.0f).range(5.0f, 100.0f)
            .visible(() -> this.aimMode.isSelected("Legit"));
    private final SliderSettings attackRange = new SliderSettings("Дистанция атаки", "Максимальная дистанция атаки.")
            .setValue(3.0f).range(2.5f, 6.0f);
    private final SliderSettings lookRange = new SliderSettings("Радиус поиска", "Дополнительный радиус поиска целей.")
            .setValue(1.5f).range(0.5f, 10.0f);
    private final MultiSelectSetting targetType = new MultiSelectSetting("Типы целей", "Фильтр типов целей.")
            .value("Players", "Friends", "Mobs", "Animals", "Invisible", "Armor Stands")
            .selected("Players");
    private final SelectSetting targetPriority = new SelectSetting("Приоритет", "Приоритет сортировки целей.")
            .value("Distance", "Health", "Armor", "FOV", "Combined")
            .selected("Distance");
    private final MultiSelectSetting options = new MultiSelectSetting("Настройки", "Опции ауры.")
            .value("Break Shield", "UnPress Shield", "No Attack When Eat", "Ignore Walls", "Fake Lag", "Sync TPS", "AutoMace")
            .selected("AutoMace");
    private final SelectSetting moveFix = new SelectSetting("Коррекция движения", "Режим коррекции движения.")
            .value("Focused", "Free", "Chase", "Target")
            .selected("Focused");

    private final BooleanSetting onlyCriticals = new BooleanSetting("Только криты", "Атаковать только критическими ударами.").setValue(true);

    private final BooleanSetting smartCriticals = new BooleanSetting("Умные криты", "Криты только при нажатии пробела.")
            .setValue(false)
            .visible(onlyCriticals::isValue);

    private final BooleanSetting legitPitchCorrecting = new BooleanSetting("Коррекция Pitch", "Коррекция pitch в Legit режиме.")
            .setValue(false)
            .visible(() -> this.aimMode.isSelected("Legit"));

    private final SliderSettings dynamicCooldownRange = new SliderSettings("Dynamic Cooldown", "Случайный разброс задержки атаки (мс). 0 = выкл.")
            .setValue(60.0f).range(0.0f, 67.0f);

    private final java.util.Random dcRng = new java.util.Random();
    private final SelectSetting sprintReset = new SelectSetting("Сброс спринта", "Режим сброса спринта перед ударом.")
            .value("Пакетный", "Легитный", "Отключён")
            .selected("Пакетный");

    public Aura() {
        super("Aura", ModuleCategory.COMBAT);
        this.settings(this.aimMode, this.snapHold, this.snapSpeed, this.legitSpeed,
                     this.attackRange, this.lookRange,
                     this.targetType, this.targetPriority, this.options, this.moveFix,
                     this.onlyCriticals, this.smartCriticals, this.legitPitchCorrecting,
                     this.sprintReset, this.dynamicCooldownRange);
    }

    @Override
    public void deactivate() {
        this.targetSelector.releaseTarget();
        target = null;
        this.packets.forEach(PlayerInteractionHelper::sendPacketWithOutEvent);
        this.packets.clear();
        TurnsConnection.INSTANCE.clear();
        super.deactivate();
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (PlayerInteractionHelper.nullCheck()) return;
        if (this.itemMovePauseTicks > 0) --this.itemMovePauseTicks;
        if (target == null) return;
        if (--tickStop >= 0 && !this.packets.isEmpty() && this.options.isSelected("Fake Lag")) {
            this.packets.forEach(PlayerInteractionHelper::sendPacketWithOutEvent);
            this.packets.clear();
        }
        if (mc.player.distanceTo(target) > this.attackRange.getValue() && this.options.isSelected("Fake Lag")) {
            this.packets.forEach(PlayerInteractionHelper::sendPacketWithOutEvent);
            this.packets.clear();
        }
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        if (this.options.isSelected("Fake Lag") && target != null) {
            if (PlayerInteractionHelper.nullCheck()) return;
            Packet<?> packet = e.getPacket();
            Objects.requireNonNull(packet);
            if (packet instanceof PlayerRespawnS2CPacket || packet instanceof GameJoinS2CPacket) {
                this.setState(false);
                return;
            }
            if (packet instanceof ClientStatusC2SPacket status && status.getMode() == ClientStatusC2SPacket.Mode.PERFORM_RESPAWN) {
                this.setState(false);
                return;
            }
            if (e.isSend() && tickStop < 0) {
                this.packets.add(e.getPacket());
                e.cancel();
            }
        }
    }

    @EventHandler
    public void onClickSlot(ClickSlotEvent event) {
        if (mc.player == null || mc.currentScreen == null) return;
        if (mc.player.currentScreenHandler != null && event.getWindowId() == mc.player.currentScreenHandler.syncId) {
            this.itemMovePauseTicks = 2;
        }
    }

    @EventHandler
    public void onInput(InputEvent event) {
        if (mc.player == null || target == null || !target.isAlive()) return;
        if (this.isMovementCorrectionSuppressed()) return;

        if (!this.moveFix.isSelected("Target")) return;
        Vec3d playerPos = mc.player.getEntityPos();
        Vec3d targetPos = target.getEntityPos();
        float rotationYaw = TurnsConnection.INSTANCE.getRotation().getYaw();
        Vec3d direction = targetPos.subtract(playerPos).normalize();
        float moveAngle = (float) Math.toDegrees(Math.atan2(direction.z, direction.x)) - 90.0f;
        float angleDiff = MathHelper.wrapDegrees(moveAngle - rotationYaw);
        boolean forward = false, back = false, left = false, right = false;
        if (angleDiff >= -22.5f && angleDiff < 22.5f) {
            forward = true;
        } else if (angleDiff >= 22.5f && angleDiff < 67.5f) {
            forward = true; right = true;
        } else if (angleDiff >= 67.5f && angleDiff < 112.5f) {
            right = true;
        } else if (angleDiff >= 112.5f && angleDiff < 157.5f) {
            back = true; right = true;
        } else if (angleDiff >= -67.5f && angleDiff < -22.5f) {
            forward = true; left = true;
        } else if (angleDiff >= -112.5f && angleDiff < -67.5f) {
            left = true;
        } else if (angleDiff >= -157.5f && angleDiff < -112.5f) {
            back = true; left = true;
        } else {
            back = true;
        }
        event.setDirectionalLow(forward, back, left, right);
    }

    @EventHandler
    public void onRotationUpdate(RotationUpdateEvent e) {
        if (PlayerInteractionHelper.nullCheck()) return;

        switch (e.getType()) {
            case 0:
                target = this.updateTarget();
                if (target == null) break;
                StrikerConstructor.AttackPerpetratorConfigurable config = this.getConfig();
                this.rotateToTarget(config);
                break;
            case 2:
                if (target == null) break;
                if (this.isMovementCorrectionSuppressed()) return;
                this.performAttack();
                break;
        }
    }

    private LivingEntity updateTarget() {
        TargetFinder.EntityFilter filter = new TargetFinder.EntityFilter(this.targetType.getSelected());
        float range = this.attackRange.getValue() + RANGE_MARGIN +
                     (mc.player.isGliding() && ElytraTarget.getInstance().isState()
                      ? ElytraTarget.getInstance().elytraFindRange.getValue()
                      : this.lookRange.getValue());
        this.targetSelector.searchTargets(mc.world.getEntities(), range, 360.0f, this.options.isSelected("Ignore Walls"));
        this.targetSelector.validateTarget(filter::isValid);
        return this.targetSelector.getCurrentTarget();
    }

    public StrikerConstructor.AttackPerpetratorConfigurable getConfig() {
        float baseRange = this.attackRange.getValue() + RANGE_MARGIN;
        net.minecraft.util.Pair<Vec3d, Box> pointData = this.pointFinder.computeVector(
            target,
            baseRange,
            TurnsConnection.INSTANCE.getRotation(),
            this.getSmoothMode().randomValue(),
            this.options.isSelected("Ignore Walls")
        );
        Vec3d computedPoint = pointData.getLeft();
        Box hitbox = pointData.getRight();

        if (mc.player.isGliding() && target != null && target.isGliding()) {
            Vec3d targetVelocity = target.getVelocity();
            double targetSpeed = targetVelocity.horizontalLength();
            float leadTicks = 0.0f;
            if (ElytraTarget.shouldElytraTarget) {
                leadTicks = ElytraTarget.getInstance().elytraForward.getValue();
            }
            if (targetSpeed > 0.35) {
                Vec3d predictedPos = target.getEntityPos().add(targetVelocity.multiply(leadTicks));
                computedPoint = predictedPos.add(0.0, target.getHeight() / 2.0f, 0.0);
                hitbox = new Box(
                    predictedPos.x - target.getWidth() / 2.0f,
                    predictedPos.y,
                    predictedPos.z - target.getWidth() / 2.0f,
                    predictedPos.x + target.getWidth() / 2.0f,
                    predictedPos.y + target.getHeight(),
                    predictedPos.z + target.getWidth() / 2.0f
                );
            }
        }

        Turns angle = MathAngle.fromVec3d(computedPoint.subtract(Objects.requireNonNull(mc.player).getEyePos()));
        return new StrikerConstructor.AttackPerpetratorConfigurable(
            target, angle, baseRange, this.options.getSelected(), this.aimMode, hitbox
        );
    }

    public TurnsConfig getRotationConfig() {
        return new TurnsConfig(this.getSmoothMode(), true, this.moveFix.isSelected("Free"));
    }

    private void rotateToTarget(StrikerConstructor.AttackPerpetratorConfigurable config) {
        TurnsConnection controller = TurnsConnection.INSTANCE;
        Turns.VecRotation rotation = new Turns.VecRotation(config.getAngle(), config.getAngle().toVector());
        controller.rotateTo(rotation, target, 1, this.getRotationConfig(), TaskPriority.HIGH_IMPORTANCE_1, this);
    }

    public RotateConstructor getSmoothMode() {
        return switch (this.aimMode.getSelected()) {
            case "Matrix" -> new MatrixAngle();
            case "Snap" -> new SnapAngle();
            case "Legit" -> new LegitAngle();
            case "Ares" -> new AresAngle();
            default -> new LinearConstructor();
        };
    }

    public float attackDistance() {
        return this.attackRange.getValue();
    }

    public float finalDistance() {
        ElytraTarget elytraTarget = ElytraTarget.getInstance();
        if (mc.player != null && mc.player.isGliding() && elytraTarget != null && elytraTarget.isState()) {
            return elytraTarget.elytraFindRange.getValue();
        }
        return this.attackRange.getValue() + this.lookRange.getValue();
    }

    private void performAttack() {
        if (mc.player == null || mc.interactionManager == null || target == null) return;
        if (!this.canAttack()) return;
        if (mc.player.distanceTo(target) > this.attackRange.getValue() + RANGE_MARGIN) return;

        AutoPotion autoPotion = Instance.get(AutoPotion.class);
        if (autoPotion != null && autoPotion.isState() && autoPotion.isActivePotion()) return;

        this.syncSprintManager();
        boolean canStartSprint = mc.player.input != null
                && mc.player.input.playerInput.forward()
                && !mc.player.hasStatusEffect(StatusEffects.BLINDNESS)
                && !mc.player.isGliding()
                && !mc.player.isUsingItem()
                && !mc.player.horizontalCollision
                && mc.player.getHungerManager().getFoodLevel() > 6
                && !mc.player.isSneaking();

        if (this.options.isSelected("UnPress Shield") && mc.player.isUsingItem()
            && mc.player.getActiveItem().isOf(Items.SHIELD)) {
            mc.interactionManager.stopUsingItem(mc.player);
        }

        boolean stoppedSprint = this.sprintManager.rageStop() || this.sprintManager.legitStop();

        if (this.options.isSelected("AutoMace") && this.shouldUseMace()) {
            this.attackWithMace();
        } else {
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
        }

        this.lastAttackTime = System.currentTimeMillis();

        if (this.options.isSelected("Break Shield")) {
            this.shieldBreaker();
        }

        if (stoppedSprint) {
            this.sprintManager.rageResume(canStartSprint);
        }
    }

    private void syncSprintManager() {
        this.sprintManager.sprintType = SprintManager.SprintType.RAGE;
    }

    private boolean canAttack() {
        if (mc.player == null) return false;

        if (this.options.isSelected("No Attack When Eat") && mc.player.isUsingItem()
            && !mc.player.getActiveItem().isOf(Items.SHIELD)) return false;

        boolean isMace = mc.player.getMainHandStack().isOf(Items.MACE);
        if (!isMace) {
            float cooldownProgress = mc.player.getAttackCooldownProgress(0.0f);
            if (cooldownProgress < 0.9f) return false;
            ItemStack mainHandStack = mc.player.getMainHandStack();
            float attackSpeed = this.getEffectiveAttackSpeed(mainHandStack);
            long attackDelay = (long) (1000.0f / attackSpeed);
            if (this.onlyCriticals.isValue()) attackDelay = attackDelay / 2;
            long dc = (long) this.dynamicCooldownRange.getValue();
            long totalDelay = attackDelay + (dc > 0 ? (long)(dcRng.nextDouble() * dc * 2) - dc : 0L);
            if (System.currentTimeMillis() - this.lastAttackTime < totalDelay) return false;
        }

        boolean restrict = mc.player.hasStatusEffect(StatusEffects.BLINDNESS)
                || mc.player.hasStatusEffect(StatusEffects.LEVITATION)
                || mc.player.hasStatusEffect(StatusEffects.SLOW_FALLING)
                || mc.player.isInLava()
                || mc.player.isClimbing()
                || mc.player.hasVehicle()
                || mc.player.getAbilities().flying
                || (mc.player.isInFluid() && !mc.options.jumpKey.isPressed());

        if (this.onlyCriticals.isValue() && !restrict) {
            if (this.smartCriticals.isValue() && mc.player.isOnGround() && !mc.options.jumpKey.isPressed()) return true;
            return !mc.player.isOnGround() && mc.player.fallDistance > 0.0f;
        }
        return true;
    }

    private float getEffectiveAttackSpeed(ItemStack stack) {
        if (mc.player == null || stack.isEmpty()) return 1.6f;
        double attackSpeed = mc.player.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.ATTACK_SPEED);
        return attackSpeed >= 4.0 ? 1.6f : (float) attackSpeed;
    }

    private boolean shouldUseMace() {
        if (mc.player == null) return false;
        if (mc.player.getMainHandStack().isOf(Items.MACE)) return false;
        if (findMaceSlot() == -1) return false;
        return !mc.player.isOnGround() && mc.player.fallDistance >= this.attackRange.getValue();
    }

    private int findMaceSlot() {
        if (mc.player == null) return -1;
        int hotbar = InventoryUtils.findHotbarItem(Items.MACE);
        if (hotbar != -1) return hotbar;
        return InventoryUtils.findItemInInventory(Items.MACE);
    }

    private void attackWithMace() {
        if (mc.player == null || mc.getNetworkHandler() == null || target == null) return;
        int currentSlot = mc.player.getInventory().getSelectedSlot();
        if (this.options.isSelected("Break Shield") && target instanceof PlayerEntity player
                && player.isUsingItem()
                && (player.getOffHandStack().isOf(Items.SHIELD) || player.getMainHandStack().isOf(Items.SHIELD))) {
            this.shieldBreaker();
        }
        int maceHotbar = InventoryUtils.findHotbarItem(Items.MACE);
        if (maceHotbar != -1) {
            mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(maceHotbar));
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
            mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(currentSlot));
        } else {
            int invSlot = InventoryUtils.findItemInInventory(Items.MACE);
            if (invSlot == -1) return;
            int syncId = mc.player.currentScreenHandler.syncId;
            mc.interactionManager.clickSlot(syncId, invSlot, currentSlot, SlotActionType.SWAP, mc.player);
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
            mc.interactionManager.clickSlot(syncId, invSlot, currentSlot, SlotActionType.SWAP, mc.player);
        }
    }

    private int findAxeSlotHotbar() {
        if (mc.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (!stack.isEmpty() && stack.getItem() instanceof AxeItem) return i;
        }
        return -1;
    }

    private boolean shieldBreaker() {
        if (mc.player == null || mc.getNetworkHandler() == null || target == null) return false;
        if (!(target instanceof PlayerEntity player)) return false;
        if (!player.isUsingItem()) return false;
        if (player.getOffHandStack().getItem() != Items.SHIELD && player.getMainHandStack().getItem() != Items.SHIELD) return false;
        int currentSlot = mc.player.getInventory().getSelectedSlot();
        int hotbarAxeSlot = this.findAxeSlotHotbar();
        int inventoryAxeSlot = -1;
        if (hotbarAxeSlot == -1) {
            for (int i = 9; i < 36; i++) {
                ItemStack stack = mc.player.getInventory().getStack(i);
                if (!stack.isEmpty() && stack.getItem() instanceof AxeItem) { inventoryAxeSlot = i; break; }
            }
        }
        if (hotbarAxeSlot == -1 && inventoryAxeSlot == -1) return false;
        if (hotbarAxeSlot != -1) {
            mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(hotbarAxeSlot));
            mc.interactionManager.attackEntity(mc.player, target);
            mc.player.swingHand(Hand.MAIN_HAND);
            mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(currentSlot));
            return true;
        }
        int syncId = mc.player.currentScreenHandler.syncId;
        mc.interactionManager.clickSlot(syncId, inventoryAxeSlot, currentSlot, SlotActionType.SWAP, mc.player);
        mc.getNetworkHandler().sendPacket(new CloseHandledScreenC2SPacket(syncId));
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
        mc.interactionManager.clickSlot(syncId, inventoryAxeSlot, currentSlot, SlotActionType.SWAP, mc.player);
        mc.getNetworkHandler().sendPacket(new CloseHandledScreenC2SPacket(syncId));
        return true;
    }

    private boolean isMovementCorrectionSuppressed() {
        AutoTotem autoTotem = Instance.get(AutoTotem.class);
        if (autoTotem != null && autoTotem.isState() && (autoTotem.getExecutor().isBlocking() || autoTotem.getExecutor().isRunning())) return true;
        AutoSwap autoSwap = Instance.get(AutoSwap.class);
        if (autoSwap != null && autoSwap.isState() && (autoSwap.getExecutor().isBlocking() || autoSwap.getExecutor().isRunning())) return true;
        AutoCrystal autoCrystal = Instance.get(AutoCrystal.class);
        if (autoCrystal != null && autoCrystal.isState() && autoCrystal.isSwapBlocking()) return true;
        AutoArmor autoArmor = Instance.get(AutoArmor.class);
        if (autoArmor != null && autoArmor.isState() && (autoArmor.isSwapBlocking() || autoArmor.isSwapRunning())) return true;
        if (this.itemMovePauseTicks > 0) return true;
        return mc.player != null && mc.currentScreen != null && mc.player.currentScreenHandler != null
               && !mc.player.currentScreenHandler.getCursorStack().isEmpty();
    }

    public float getSpeedValue() { return this.snapSpeed.getValue(); }
    public int getTimeOnTick() { return (int) this.snapHold.getValue(); }
    public float getLegitSpeed() { return this.legitSpeed.getValue(); }
    public boolean isLegitPitchCorrecting() { return this.legitPitchCorrecting.isValue(); }
    public LivingEntity getTarget() { return target; }
    public LivingEntity getLastTarget() { return this.lastTarget; }
    public SelectSetting getAimMode() { return this.aimMode; }
    public MultiSelectSetting getTargetType() { return this.targetType; }
    public SliderSettings getAttackRange() { return this.attackRange; }
    public SliderSettings getLookRange() { return this.lookRange; }
    public SelectSetting getMoveFix() { return this.moveFix; }
    public SelectSetting getTargetPriority() { return this.targetPriority; }
    public MultiSelectSetting getOptions() { return this.options; }
    public BooleanSetting getOnlyCriticals() { return this.onlyCriticals; }
    public BooleanSetting getSmartCriticals() { return this.smartCriticals; }
    public boolean isLegitMode() { return this.aimMode.isSelected("Legit"); }
    public List<Packet<?>> getPackets() { return this.packets; }
    public int getItemMovePauseTicks() { return this.itemMovePauseTicks; }
    public SelectSetting getSprintReset() { return this.sprintReset; }

    public MultiSelectSetting getAttackSetting() { return this.options; }
    public BooleanSetting getSmartCrits() { return this.smartCriticals; }
    public SelectSetting getCorrectionType() { return this.moveFix; }
}
