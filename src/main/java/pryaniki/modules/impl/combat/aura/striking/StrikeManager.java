

package pryaniki.modules.impl.combat.aura.striking;

import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.network.packet.c2s.play.HandSwingC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.IMinecraft;
import pryaniki.events.api.types.EventListener;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.UsingItemEvent;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.impl.combat.TriggerBot;
import pryaniki.modules.impl.combat.aura.striking.StrikerConstructor;
import pryaniki.modules.impl.combat.aura.utils.Pressing;
import pryaniki.modules.impl.combat.aura.utils.RaycastAngle;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.impl.movement.AutoSprint;
import pryaniki.modules.impl.movement.ElytraTarget;
import pryaniki.util.player.PlayerSimulation;
import pryaniki.util.string.PlayerInteractionHelper;
import pryaniki.util.timer.StopWatch;

public class StrikeManager
implements IMinecraft {
    private final StopWatch attackTimer = new StopWatch();
    private final StopWatch shieldWatch = new StopWatch();
    private final StopWatch sprintCooldown = new StopWatch();
    private final Pressing clickScheduler = new Pressing();
    private int count = 0;
    private boolean prevSprinting;
    private ClientCommandC2SPacket.Mode lastSprintCommand = null;
    private boolean pendingStartSprint = false;
    private boolean pendingStopSprint = false;
    private boolean didStopSprint = false;
    private static final long SPRINT_COOLDOWN_MS = 200L;

    void tick() {
    }

    void onPacket(PacketEvent e) {
        Packet<?> packet = e.getPacket();
        if (packet instanceof HandSwingC2SPacket || packet instanceof UpdateSelectedSlotC2SPacket) {
            this.clickScheduler.recalculate();
        }
    }

    void onUsingItem(UsingItemEvent e) {
        if (e.getType() == -1 && !this.shieldWatch.finished(50.0)) {
            e.cancel();
        }
    }

    void handleAttack(StrikerConstructor.AttackPerpetratorConfigurable config) {
        String sprintMode;
        boolean elytraMode;
        if (this.canAttack(config, 0)) {
            this.preAttackEntity(config);
        }
        boolean bl = elytraMode = Aura.getInstance().getTarget() != null && Aura.getInstance().getTarget().isGliding() && StrikeManager.mc.player.isGliding();
        if (elytraMode) {
            Vec3d lookVec;
            Vec3d eyePos;
            Vec3d targetVelocity = config.getTarget().getVelocity();
            double targetSpeed = targetVelocity.horizontalLength();
            float leadTicks = 0.0f;
            if (ElytraTarget.shouldElytraTarget) {
                leadTicks = ElytraTarget.getInstance().elytraForward.getValue();
            }
            Vec3d predictedPos = config.getTarget().getEntityPos().add(targetVelocity.multiply((double)leadTicks));
            Box predictedBox = new Box(predictedPos.x - (double)(config.getTarget().getWidth() / 2.0f), predictedPos.y, predictedPos.z - (double)(config.getTarget().getWidth() / 2.0f), predictedPos.x + (double)(config.getTarget().getWidth() / 2.0f), predictedPos.y + (double)config.getTarget().getHeight(), predictedPos.z + (double)(config.getTarget().getWidth() / 2.0f));
            if (!predictedBox.raycast(eyePos = StrikeManager.mc.player.getEyePos(), eyePos.add((lookVec = TurnsConnection.INSTANCE.getRotation().toVector()).multiply((double)config.getMaximumRange()))).isPresent()) {
                return;
            }
            if (!RaycastAngle.rayTrace(config) || !this.canAttack(config, 0)) {
                return;
            }
        } else if (!RaycastAngle.rayTrace(config) || !this.canAttack(config, 0)) {
            return;
        }
        if ((sprintMode = this.getSprintMode()).equals("Legit") && !this.isSprinting()) {
            this.attackEntity(config);
        }
        if (sprintMode.equals("Packet")) {
            StrikeManager.mc.player.setSprinting(false);
            StrikeManager.mc.player.sendSprintingPacket();
            this.attackEntity(config);
        }
    }

    private String getSprintMode() {
        if (Aura.getInstance().isState()) {
            return Aura.getInstance().getSprintReset().getSelected();
        }
        if (TriggerBot.getInstance().isState()) {
            return TriggerBot.getInstance().sprintReset.getSelected();
        }
        return "Legit";
    }

    void preAttackEntity(StrikerConstructor.AttackPerpetratorConfigurable config) {
        String sprintMode;
        if (config.isShouldUnPressShield() && StrikeManager.mc.player.isUsingItem() && StrikeManager.mc.player.getActiveItem().getItem().equals(Items.SHIELD)) {
            StrikeManager.mc.interactionManager.stopUsingItem((PlayerEntity)StrikeManager.mc.player);
            this.shieldWatch.reset();
        }
        if ((sprintMode = this.getSprintMode()).equals("Legit")) {
            if (StrikeManager.mc.player.isSprinting() && this.getTargetDistance() <= (double)this.getAttackRange()) {
                AutoSprint.tickStop = 2;
                StrikeManager.mc.options.sprintKey.setPressed(false);
                StrikeManager.mc.player.setSprinting(false);
                return;
            }
            return;
        }
    }

    void postAttackEntity(StrikerConstructor.AttackPerpetratorConfigurable config) {
    }

    void attackEntity(StrikerConstructor.AttackPerpetratorConfigurable config) {
        if (Aura.getInstance().isState() && Aura.getInstance().getAttackSetting().isSelected("Fake Lag")) {
            Aura.getInstance();
            Aura.tickStop = 1;
        }
        this.attack(config);
        this.breakShield(config);
        this.attackTimer.reset();
        ++this.count;
    }

    private boolean breakShield(StrikerConstructor.AttackPerpetratorConfigurable config) {
        boolean isBlocking;
        if (!config.isShouldBreakShield()) {
            return false;
        }
        LivingEntity target = config.getTarget();
        if (!(target instanceof PlayerEntity)) {
            return false;
        }
        PlayerEntity player = (PlayerEntity)target;
        boolean bl = isBlocking = player.isUsingItem() && player.getActiveItem().getItem().equals(Items.SHIELD);
        if (!isBlocking) {
            return false;
        }
        float targetYaw = player.getYaw();
        double dx = StrikeManager.mc.player.getX() - player.getX();
        double dz = StrikeManager.mc.player.getZ() - player.getZ();
        float toPlayerYaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float angleDiff = Math.abs(MathHelper.wrapDegrees((float)(targetYaw - toPlayerYaw)));
        if (angleDiff >= 90.0f) {
            return false;
        }
        int axeSlot = this.findAxeSlot();
        if (axeSlot == -1) {
            return false;
        }
        int currentSlot = StrikeManager.mc.player.getInventory().getSelectedSlot();
        if (axeSlot < 9) {
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket((Packet)new UpdateSelectedSlotC2SPacket(axeSlot));
            }
            StrikeManager.mc.interactionManager.attackEntity((PlayerEntity)StrikeManager.mc.player, (Entity)config.getTarget());
            StrikeManager.mc.player.swingHand(Hand.MAIN_HAND);
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket((Packet)new UpdateSelectedSlotC2SPacket(currentSlot));
            }
        } else {
            StrikeManager.mc.interactionManager.clickSlot(StrikeManager.mc.player.currentScreenHandler.syncId, axeSlot, currentSlot, SlotActionType.SWAP, (PlayerEntity)StrikeManager.mc.player);
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket((Packet)new CloseHandledScreenC2SPacket(StrikeManager.mc.player.currentScreenHandler.syncId));
            }
            StrikeManager.mc.interactionManager.attackEntity((PlayerEntity)StrikeManager.mc.player, (Entity)config.getTarget());
            StrikeManager.mc.player.swingHand(Hand.MAIN_HAND);
            StrikeManager.mc.interactionManager.clickSlot(StrikeManager.mc.player.currentScreenHandler.syncId, axeSlot, currentSlot, SlotActionType.SWAP, (PlayerEntity)StrikeManager.mc.player);
            if (mc.getNetworkHandler() != null) {
                mc.getNetworkHandler().sendPacket((Packet)new CloseHandledScreenC2SPacket(StrikeManager.mc.player.currentScreenHandler.syncId));
            }
        }
        return true;
    }

    private int findAxeSlot() {
        if (StrikeManager.mc.player == null) {
            return -1;
        }
        for (int i = 0; i < 36; ++i) {
            ItemStack stack = StrikeManager.mc.player.getInventory().getStack(i);
            if (stack.isEmpty() || !stack.isIn(ItemTags.AXES)) continue;
            return i;
        }
        return -1;
    }

    private void attack(StrikerConstructor.AttackPerpetratorConfigurable config) {
        StrikeManager.mc.interactionManager.attackEntity((PlayerEntity)StrikeManager.mc.player, (Entity)config.getTarget());
        StrikeManager.mc.player.swingHand(Hand.MAIN_HAND);
    }

    private boolean isSprinting() {
        return EventListener.serverSprint && !StrikeManager.mc.player.isGliding() && !StrikeManager.mc.player.isTouchingWater();
    }

    private float getAttackRange() {
        if (Aura.getInstance().isState()) {
            return Aura.getInstance().getAttackRange().getValue();
        }
        if (TriggerBot.getInstance().isState()) {
            return TriggerBot.getInstance().attackRange.getValue();
        }
        return 3.0f;
    }

    private double getTargetDistance() {
        if (Aura.getInstance().isState() && Aura.getInstance().getTarget() != null) {
            return StrikeManager.mc.player.distanceTo((Entity)Aura.getInstance().getTarget());
        }
        if (TriggerBot.getInstance().isState() && TriggerBot.getInstance().target != null) {
            return StrikeManager.mc.player.distanceTo((Entity)TriggerBot.getInstance().target);
        }
        return 0.0;
    }

    public boolean canAttack(StrikerConstructor.AttackPerpetratorConfigurable config, int ticks) {
        for (int i = 0; i <= ticks; ++i) {
            if (!this.canCrit(config, i)) continue;
            return true;
        }
        return false;
    }

    public boolean canCrit(StrikerConstructor.AttackPerpetratorConfigurable config, int ticks) {
        if (StrikeManager.mc.player.isUsingItem() && !StrikeManager.mc.player.getActiveItem().getItem().equals(Items.SHIELD) && config.isEatAndAttack()) {
            return false;
        }
        if (!this.clickScheduler.isCooldownComplete(false, 1)) {
            return false;
        }
        PlayerSimulation simulated = PlayerSimulation.simulateLocalPlayer(ticks);
        boolean noRestrict = !this.hasMovementRestrictions(simulated);
        boolean critState = this.isPlayerInCriticalState(simulated, ticks);
        if (Aura.getInstance().getSmartCrits().isValue() && Aura.getInstance().isState()) {
            if (noRestrict) {
                return critState || simulated.onGround;
            }
            return true;
        }
        if (TriggerBot.getInstance().smartCrits.isValue() && TriggerBot.getInstance().isState()) {
            if (noRestrict) {
                return critState || simulated.onGround;
            }
            return true;
        }
        if (config.isOnlyCritical() && !this.hasMovementRestrictions(simulated)) {
            return this.isPlayerInCriticalState(simulated, ticks);
        }
        return true;
    }

    private boolean hasMovementRestrictions(PlayerSimulation simulated) {
        return simulated.hasStatusEffect((RegistryEntry<StatusEffect>)StatusEffects.BLINDNESS) || simulated.hasStatusEffect((RegistryEntry<StatusEffect>)StatusEffects.LEVITATION) || PlayerInteractionHelper.isBoxInBlock(simulated.boundingBox.expand(-0.001), Blocks.COBWEB) || simulated.isSubmergedInWater() || simulated.isInLava() || simulated.isClimbing() || !PlayerInteractionHelper.canChangeIntoPose(EntityPose.STANDING, simulated.pos) || simulated.player.getAbilities().flying;
    }

    private boolean isPlayerInCriticalState(PlayerSimulation simulated, int ticks) {
        boolean fall = simulated.fallDistance > 0.0f;
        return !simulated.onGround && fall;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public void setPrevSprinting(boolean prevSprinting) {
        this.prevSprinting = prevSprinting;
    }

    public void setLastSprintCommand(ClientCommandC2SPacket.Mode lastSprintCommand) {
        this.lastSprintCommand = lastSprintCommand;
    }

    public void setPendingStartSprint(boolean pendingStartSprint) {
        this.pendingStartSprint = pendingStartSprint;
    }

    public void setPendingStopSprint(boolean pendingStopSprint) {
        this.pendingStopSprint = pendingStopSprint;
    }

    public void setDidStopSprint(boolean didStopSprint) {
        this.didStopSprint = didStopSprint;
    }

    public StopWatch getAttackTimer() {
        return this.attackTimer;
    }

    public StopWatch getShieldWatch() {
        return this.shieldWatch;
    }

    public StopWatch getSprintCooldown() {
        return this.sprintCooldown;
    }

    public Pressing getClickScheduler() {
        return this.clickScheduler;
    }

    public int getCount() {
        return this.count;
    }

    public boolean isPrevSprinting() {
        return this.prevSprinting;
    }

    public ClientCommandC2SPacket.Mode getLastSprintCommand() {
        return this.lastSprintCommand;
    }

    public boolean isPendingStartSprint() {
        return this.pendingStartSprint;
    }

    public boolean isPendingStopSprint() {
        return this.pendingStopSprint;
    }

    public boolean isDidStopSprint() {
        return this.didStopSprint;
    }
}


