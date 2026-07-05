

package pryaniki.modules.impl.player;

import net.minecraft.block.Blocks;
import net.minecraft.client.network.PendingUpdateManager;
import net.minecraft.client.network.SequencedPacketCreator;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Hand;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.RotationUpdateEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.mixin.ClientWorldAccessor;
import pryaniki.modules.impl.combat.aura.rotations.constructor.LinearConstructor;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConfig;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.util.math.TaskPriority;
import pryaniki.util.timer.StopWatch;

public class AutoPotion
extends ModuleStructure {
    private final BooleanSetting autoOff = new BooleanSetting("Авто отключение", "Автоматически выключать модуль после использования").setValue(false);
    private final MultiSelectSetting potions = new MultiSelectSetting("Бросать", "Выберите зелья для автоброса").value("Силу", "Скорость", "Огнестойкость").selected("Силу", "Скорость");
    private final StopWatch timer = new StopWatch();
    private boolean spoofed = false;
    private boolean isActivePotion = false;
    private int rotationTicks = 0;
    private int selectedSlot = -1;
    private final float THROW_PITCH = 90.0f;
    private final int ROTATION_WAIT_TICKS = 2;

    public AutoPotion() {
        super("AutoPotion", ModuleCategory.PLAYER);
        this.settings(this.potions, this.autoOff);
    }

    @Override
    public void deactivate() {
        this.isActivePotion = false;
        this.spoofed = false;
        this.rotationTicks = 0;
        this.selectedSlot = -1;
        TurnsConnection.INSTANCE.clear();
    }

    private int findPotionSlot(PotionType type) {
        if (AutoPotion.mc.player == null) {
            return -1;
        }
        for (int i = 0; i < 9; ++i) {
            PotionContentsComponent potionComponent;
            ItemStack stack = AutoPotion.mc.player.getInventory().getStack(i);
            if (!stack.isOf(Items.SPLASH_POTION) || (potionComponent = (PotionContentsComponent)stack.get(DataComponentTypes.POTION_CONTENTS)) == null) continue;
            for (StatusEffectInstance effect : potionComponent.getEffects()) {
                if (effect.getEffectType() != type.effect) continue;
                return i;
            }
        }
        return -1;
    }

    private boolean hasEffect(RegistryEntry<StatusEffect> effect) {
        return AutoPotion.mc.player != null && AutoPotion.mc.player.hasStatusEffect(effect);
    }

    private boolean canBuff(PotionType type) {
        if (this.hasEffect(type.effect)) {
            return false;
        }
        return type.isEnabled(this) && this.findPotionSlot(type) != -1;
    }

    private boolean canBuff() {
        if (AutoPotion.mc.player == null || AutoPotion.mc.world == null) {
            return false;
        }
        return (this.canBuff(PotionType.STRENGTH) || this.canBuff(PotionType.SPEED) || this.canBuff(PotionType.FIRE_RESISTANCE)) && AutoPotion.mc.player.isOnGround() && this.timer.finished(500.0);
    }

    private boolean isActive() {
        return this.isActivePotion || this.canBuff(PotionType.STRENGTH) || this.canBuff(PotionType.SPEED) || this.canBuff(PotionType.FIRE_RESISTANCE);
    }

    public boolean isActivePotion() {
        return this.isActivePotion;
    }

    private boolean shouldThrow() {
        if (AutoPotion.mc.player == null || AutoPotion.mc.world == null) {
            return false;
        }
        return this.isActive() && this.canBuff() && AutoPotion.mc.world.getBlockState(AutoPotion.mc.player.getBlockPos().down()).getBlock() != Blocks.AIR;
    }

    @EventHandler
    public void onRotationUpdate(RotationUpdateEvent event) {
        if (AutoPotion.mc.player == null || AutoPotion.mc.world == null) {
            return;
        }
        if (event.getType() == 0 && (this.shouldThrow() || this.spoofed)) {
            this.performRotation();
        }
    }

    private void performRotation() {
        Turns throwAngle = new Turns(AutoPotion.mc.player.getYaw(), 90.0f);
        TurnsConfig config = new TurnsConfig(new LinearConstructor(), true, true);
        TurnsConnection.INSTANCE.rotateTo(throwAngle, 3, config, TaskPriority.HIGH_IMPORTANCE_1, this);
        if (!this.spoofed) {
            this.spoofed = true;
            this.isActivePotion = true;
            this.rotationTicks = 0;
            this.selectedSlot = AutoPotion.mc.player.getInventory().getSelectedSlot();
        }
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (AutoPotion.mc.player == null || AutoPotion.mc.world == null) {
            return;
        }
        if (this.isActivePotion && !this.shouldThrow() && !this.spoofed) {
            this.isActivePotion = false;
            if (this.autoOff.isValue()) {
                this.setState(false);
            }
        }
        if (this.spoofed) {
            this.processThrow();
        }
    }

    private void processThrow() {
        boolean waitedEnough;
        ++this.rotationTicks;
        Turns currentRotation = TurnsConnection.INSTANCE.getRotation();
        boolean rotationReady = currentRotation != null && currentRotation.getPitch() >= 80.0f;
        boolean bl = waitedEnough = this.rotationTicks >= 2;
        if (rotationReady && waitedEnough) {
            boolean threwAny = false;
            if (this.canBuff(PotionType.STRENGTH)) {
                this.throwPotion(PotionType.STRENGTH);
                threwAny = true;
            }
            if (this.canBuff(PotionType.SPEED)) {
                this.throwPotion(PotionType.SPEED);
                threwAny = true;
            }
            if (this.canBuff(PotionType.FIRE_RESISTANCE)) {
                this.throwPotion(PotionType.FIRE_RESISTANCE);
                threwAny = true;
            }
            if (this.selectedSlot != -1) {
                AutoPotion.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(this.selectedSlot));
            }
            this.timer.reset();
            this.spoofed = false;
            this.rotationTicks = 0;
            this.isActivePotion = false;
            if (this.autoOff.isValue() || !threwAny) {
                this.setState(false);
            }
        }
        if (this.rotationTicks > 10) {
            this.resetThrowState();
        }
    }

    private void resetThrowState() {
        this.spoofed = false;
        this.rotationTicks = 0;
        this.isActivePotion = false;
        if (this.selectedSlot != -1) {
            AutoPotion.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(this.selectedSlot));
        }
    }

    private void throwPotion(PotionType type) {
        if (!type.isEnabled(this) || this.hasEffect(type.effect)) {
            return;
        }
        if (AutoPotion.mc.player == null || AutoPotion.mc.player.networkHandler == null) {
            return;
        }
        int slot = this.findPotionSlot(type);
        if (slot == -1) {
            return;
        }
        AutoPotion.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(slot));
        this.sendSequencedPacket(id -> new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, id, AutoPotion.mc.player.getYaw(), 90.0f));
    }

    private void sendSequencedPacket(SequencedPacketCreator packetCreator) {
        if (AutoPotion.mc.player == null || AutoPotion.mc.player.networkHandler == null || AutoPotion.mc.world == null) {
            return;
        }
        try {
            ClientWorldAccessor worldAccessor = (ClientWorldAccessor)AutoPotion.mc.world;
            PendingUpdateManager pendingUpdateManager = worldAccessor.getPendingUpdateManager().incrementSequence();
            int sequence = pendingUpdateManager.getSequence();
            AutoPotion.mc.player.networkHandler.sendPacket(packetCreator.predict(sequence));
            pendingUpdateManager.close();
        }
        catch (Exception e) {
            AutoPotion.mc.player.networkHandler.sendPacket(packetCreator.predict(0));
        }
    }

    private static enum PotionType {
        STRENGTH((RegistryEntry<StatusEffect>)StatusEffects.STRENGTH, "Силу"),
        SPEED((RegistryEntry<StatusEffect>)StatusEffects.SPEED, "Скорость"),
        FIRE_RESISTANCE((RegistryEntry<StatusEffect>)StatusEffects.FIRE_RESISTANCE, "Огнестойкость");

        final RegistryEntry<StatusEffect> effect;
        final String settingName;

        private PotionType(RegistryEntry<StatusEffect> effect, String settingName) {
            this.effect = effect;
            this.settingName = settingName;
        }

        public boolean isEnabled(AutoPotion module) {
            return module.potions.isSelected(this.settingName);
        }
    }
}


