

package pryaniki.modules.impl.combat;

import net.minecraft.entity.LivingEntity;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.RotationUpdateEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.aura.rotations.constructor.LinearConstructor;
import pryaniki.modules.impl.combat.aura.target.TargetFinder;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.impl.combat.macetarget.armor.ArmorSwapHandler;
import pryaniki.modules.impl.combat.macetarget.armor.FireworkHandler;
import pryaniki.modules.impl.combat.macetarget.attack.AttackHandler;
import pryaniki.modules.impl.combat.macetarget.flight.FlightController;
import pryaniki.modules.impl.combat.macetarget.prediction.TargetPredictor;
import pryaniki.modules.impl.combat.macetarget.stage.StageHandler;
import pryaniki.modules.impl.combat.macetarget.state.MaceState;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.inventory.SwapSettings;
import pryaniki.util.math.TaskPriority;
import pryaniki.util.timer.StopWatch;

public class MaceTarget
extends ModuleStructure {
    private final SelectSetting serverMode = new SelectSetting("Сервер", "Режим работы под сервер").value("Default", "ReallyWorld").selected("Default");
    private final SelectSetting modeSetting = new SelectSetting("Режим", "Способ свапа").value("Silent", "Legit").selected("Silent");
    private final SliderSettings height = new SliderSettings("Высота", "Высота полёта над целью").range(20.0f, 60.0f).setValue(30.0f);
    private final MultiSelectSetting targetType = new MultiSelectSetting("Цели", "Типы целей").value("Игроки", "Мобы", "Животные").selected("Игроки");
    private final BooleanSetting autoEquipChest = new BooleanSetting("Авто-нагрудник", "Одевать нагрудник при выключении").setValue(true);
    private final BooleanSetting predictMovement = new BooleanSetting("Предугадывание", "Предугадывать позицию убегающей цели").setValue(true);
    private final TargetPredictor predictor = new TargetPredictor();
    private final FlightController flightController;
    private final ArmorSwapHandler armorSwapHandler;
    private final FireworkHandler fireworkHandler;
    private final AttackHandler attackHandler = new AttackHandler();
    private final StageHandler stageHandler;
    private final TargetFinder targetFinder = new TargetFinder();
    private final StopWatch fireworkTimer = new StopWatch();
    private LivingEntity target;

    public static MaceTarget getInstance() {
        return Instance.get(MaceTarget.class);
    }

    public MaceTarget() {
        super("MaceTarget", "Mace Target", ModuleCategory.COMBAT);
        this.settings(this.serverMode, this.modeSetting, this.height, this.targetType, this.autoEquipChest, this.predictMovement);
        this.flightController = new FlightController(this.predictor);
        this.armorSwapHandler = new ArmorSwapHandler(this::buildSettings);
        this.fireworkHandler = new FireworkHandler(this::buildSettings);
        this.stageHandler = new StageHandler(this.armorSwapHandler, this.fireworkHandler, this.attackHandler, this.fireworkTimer);
    }

    private boolean isSilentMode() {
        return this.modeSetting.getSelected().equals("Silent");
    }

    private boolean isReallyWorldMode() {
        return this.serverMode.getSelected().equals("ReallyWorld");
    }

    private SwapSettings buildSettings() {
        return this.isSilentMode() ? SwapSettings.instant() : SwapSettings.legit();
    }

    private void updateHandlers() {
        this.stageHandler.setSilentMode(this.isSilentMode());
        this.stageHandler.setReallyWorldMode(this.isReallyWorldMode());
        this.stageHandler.setHeight(this.height.getValue());
        this.flightController.setPredictionEnabled(this.predictMovement.isValue());
        this.flightController.setHeight(this.height.getValue());
    }

    @Override
    public void activate() {
        this.stageHandler.reset();
        this.target = null;
        this.attackHandler.reset();
        this.armorSwapHandler.reset();
        this.fireworkHandler.reset();
        this.predictor.reset();
        this.fireworkTimer.reset();
    }

    @Override
    public void deactivate() {
        if (this.autoEquipChest.isValue() && MaceTarget.mc.player != null) {
            this.equipChestplateOnDisable();
        }
        this.armorSwapHandler.forceRestore();
        this.fireworkHandler.forceRestore();
        this.target = null;
        this.targetFinder.releaseTarget();
        this.armorSwapHandler.reset();
        this.fireworkHandler.reset();
        this.predictor.reset();
        TurnsConnection.INSTANCE.clear();
    }

    private void equipChestplateOnDisable() {
        int slot;
        if (InventoryUtils.hasElytra() && (slot = InventoryUtils.findChestArmorSlot()) != -1) {
            int wrappedSlot = InventoryUtils.wrapSlot(slot);
            InventoryUtils.swap(wrappedSlot, 6);
            InventoryUtils.closeScreen();
        }
    }

    @EventHandler
    public void onRotationUpdate(RotationUpdateEvent event) {
        if (MaceTarget.mc.player == null || MaceTarget.mc.world == null) {
            return;
        }
        if (event.getType() == 0) {
            this.updateHandlers();
            if (this.target == null || !this.target.isAlive()) {
                this.findTarget();
            }
            if (this.target == null) {
                return;
            }
            this.predictor.update(this.target);
            MaceState.Stage currentStage = this.stageHandler.getStage();
            switch (currentStage) {
                case FLYING_UP: {
                    if (!InventoryUtils.hasElytra() || !MaceTarget.mc.player.isGliding()) break;
                    Turns targetAngle = this.flightController.calculateAngle(this.target, currentStage);
                    this.rotateTo(targetAngle);
                    break;
                }
                case TARGETTING: 
                case ATTACKING: {
                    Turns targetAngle = this.flightController.calculateAngle(this.target, currentStage);
                    this.rotateTo(targetAngle);
                }
            }
        }
        if (event.getType() == 2) {
            this.handlePostRotation();
        }
    }

    private void handlePostRotation() {
        if (this.attackHandler.isPendingAttack()) {
            this.attackHandler.performAttack(this.target);
            this.attackHandler.setPendingAttack(false);
            if (this.attackHandler.isShouldDisableAfterAttack()) {
                this.attackHandler.setShouldDisableAfterAttack(false);
                this.setState(false);
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (MaceTarget.mc.player == null || MaceTarget.mc.world == null) {
            this.resetAllStates();
            return;
        }
        if (!this.isSilentMode()) {
            this.armorSwapHandler.processLoop();
            this.fireworkHandler.processLoop();
        }
        if (this.armorSwapHandler.isActive() || this.fireworkHandler.isActive()) {
            return;
        }
        if (this.target == null || !this.target.isAlive()) {
            return;
        }
        this.processStage();
    }

    private void processStage() {
        boolean hasElytra = InventoryUtils.hasElytra();
        MaceState.Stage currentStage = this.stageHandler.getStage();
        switch (currentStage) {
            case PREPARE: {
                this.stageHandler.handlePrepare(hasElytra);
                break;
            }
            case FLYING_UP: {
                this.stageHandler.handleFlyingUp(this.target, hasElytra);
                break;
            }
            case TARGETTING: {
                this.stageHandler.handleTargetting(this.target);
                break;
            }
            case ATTACKING: {
                this.stageHandler.handleAttacking(this.target, hasElytra);
            }
        }
    }

    @EventHandler
    public void onInput(InputEvent event) {
        if (MaceTarget.mc.player == null) {
            return;
        }
        if (this.armorSwapHandler.getMovement().isBlocked() || this.fireworkHandler.getMovement().isBlocked()) {
            event.setDirectionalLow(false, false, false, false);
            event.setJumping(false);
        }
        if (this.target != null && InventoryUtils.hasElytra() && this.stageHandler.getStage() == MaceState.Stage.FLYING_UP) {
            if (MaceTarget.mc.player.isOnGround()) {
                event.setJumping(true);
            } else if (!MaceTarget.mc.player.isGliding() && !MaceTarget.mc.player.getAbilities().flying) {
                event.setJumping(MaceTarget.mc.player.age % 2 == 0);
            }
        }
    }

    private void findTarget() {
        TargetFinder.EntityFilter filter = new TargetFinder.EntityFilter(this.targetType.getSelected());
        this.targetFinder.searchTargets(MaceTarget.mc.world.getEntities(), 128.0f, 360.0f, true);
        this.targetFinder.validateTarget(filter::isValid);
        this.target = this.targetFinder.getCurrentTarget();
    }

    private void rotateTo(Turns angle) {
        TurnsConfig config = new TurnsConfig(new LinearConstructor(), true, false);
        Turns.VecRotation rotation = new Turns.VecRotation(angle, angle.toVector());
        TurnsConnection.INSTANCE.rotateTo(rotation, this.target, 1, config, TaskPriority.HIGH_IMPORTANCE_1, this);
    }

    private void resetAllStates() {
        this.armorSwapHandler.reset();
        this.fireworkHandler.reset();
        this.attackHandler.reset();
        this.predictor.reset();
        this.target = null;
        this.stageHandler.reset();
    }

    public SelectSetting getServerMode() {
        return this.serverMode;
    }

    public SelectSetting getModeSetting() {
        return this.modeSetting;
    }

    public SliderSettings getHeight() {
        return this.height;
    }

    public MultiSelectSetting getTargetType() {
        return this.targetType;
    }

    public BooleanSetting getAutoEquipChest() {
        return this.autoEquipChest;
    }

    public BooleanSetting getPredictMovement() {
        return this.predictMovement;
    }

    public TargetPredictor getPredictor() {
        return this.predictor;
    }

    public FlightController getFlightController() {
        return this.flightController;
    }

    public ArmorSwapHandler getArmorSwapHandler() {
        return this.armorSwapHandler;
    }

    public FireworkHandler getFireworkHandler() {
        return this.fireworkHandler;
    }

    public AttackHandler getAttackHandler() {
        return this.attackHandler;
    }

    public StageHandler getStageHandler() {
        return this.stageHandler;
    }

    public TargetFinder getTargetFinder() {
        return this.targetFinder;
    }

    public StopWatch getFireworkTimer() {
        return this.fireworkTimer;
    }

    public LivingEntity getTarget() {
        return this.target;
    }
}


