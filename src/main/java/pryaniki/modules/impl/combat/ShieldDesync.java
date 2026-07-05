

package pryaniki.modules.impl.combat;

import com.mojang.datafixers.util.Pair;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.util.Hand;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.repository.friend.FriendUtils;

public class ShieldDesync
extends ModuleStructure {
    private final BooleanSetting smart = new BooleanSetting("Смарт", "Щит опущен пока таргет держит топор").setValue(false);
    private final SliderSettings range = new SliderSettings("Дистанция", "Максимальное расстояние для срабатывания").setValue(4.5f).range(1.0f, 8.0f);
    private final SliderSettings releaseTicks = new SliderSettings("Тики сброса", "Сколько тиков держать щит опущенным").setValue(6.0f).range(1, 20).visible(() -> !this.smart.isValue());
    private final BooleanSetting ignoreFriends = new BooleanSetting("Игнорировать друзей", "Не реагировать на друзей с топором").setValue(true);
    private final BooleanSetting onlyWhenBlocking = new BooleanSetting("Только при блоке", "Срабатывать только если ты блокируешь щитом").setValue(true);
    private int forcedReleaseTicks = 0;
    private PlayerEntity smartTarget = null;
    private boolean smartReleased = false;

    public static ShieldDesync getInstance() {
        return Instance.get(ShieldDesync.class);
    }

    public ShieldDesync() {
        super("ShieldDesync", "Автоматически опускает щит при виде топора у врага", ModuleCategory.COMBAT);
        this.settings(this.smart, this.range, this.releaseTicks, this.ignoreFriends, this.onlyWhenBlocking);
    }

    @EventHandler
    public void onPacketReceive(PacketEvent event) {
        PlayerEntity player;
        if (event.getType() != PacketEvent.Type.RECEIVE) {
            return;
        }
        if (ShieldDesync.mc.world == null || ShieldDesync.mc.player == null) {
            return;
        }
        Packet<?> packet = event.getPacket();
        if (!(packet instanceof EntityEquipmentUpdateS2CPacket)) {
            return;
        }
        EntityEquipmentUpdateS2CPacket packet2 = (EntityEquipmentUpdateS2CPacket)packet;
        Entity entity = ShieldDesync.mc.world.getEntityById(packet2.getEntityId());
        if (!(entity instanceof PlayerEntity) || (player = (PlayerEntity)entity) == ShieldDesync.mc.player) {
            return;
        }
        if (this.ignoreFriends.isValue() && FriendUtils.isFriend((Entity)player)) {
            return;
        }
        double maxDistanceSq = this.range.getValue() * this.range.getValue();
        for (Pair pair : packet2.getEquipmentList()) {
            if (pair.getFirst() != EquipmentSlot.MAINHAND) continue;
            boolean isAxe = ((ItemStack)pair.getSecond()).getItem() instanceof AxeItem;
            if (this.smart.isValue() && this.smartReleased && this.smartTarget == player && !isAxe) {
                this.restoreShield();
                return;
            }
            if (!isAxe || player.squaredDistanceTo((Entity)ShieldDesync.mc.player) > maxDistanceSq || this.onlyWhenBlocking.isValue() && !this.isShieldBlocking()) continue;
            if (this.smart.isValue()) {
                this.smartTarget = player;
                this.smartReleased = true;
            }
            this.triggerShieldRelease();
            break;
        }
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (ShieldDesync.mc.player == null || ShieldDesync.mc.options == null || ShieldDesync.mc.world == null) {
            return;
        }
        if (this.smart.isValue()) {
            this.handleSmartTick();
            return;
        }
        if (this.forcedReleaseTicks > 0) {
            ShieldDesync.mc.options.useKey.setPressed(false);
            --this.forcedReleaseTicks;
            if (this.forcedReleaseTicks == 0) {
                ShieldDesync.mc.options.useKey.setPressed(true);
            }
        }
    }

    private void handleSmartTick() {
        double maxDistSq = this.range.getValue() * this.range.getValue();
        if (this.smartReleased) {
            if (this.smartTarget == null || !this.smartTarget.isAlive() || this.smartTarget.squaredDistanceTo((Entity)ShieldDesync.mc.player) > maxDistSq || !(this.smartTarget.getMainHandStack().getItem() instanceof AxeItem)) {
                this.restoreShield();
            } else {
                ShieldDesync.mc.options.useKey.setPressed(false);
            }
            return;
        }
        PlayerEntity axeHolder = this.findNearbyAxeHolder(maxDistSq);
        if (axeHolder != null) {
            if (this.onlyWhenBlocking.isValue() && !this.isShieldBlocking()) {
                return;
            }
            this.smartTarget = axeHolder;
            this.smartReleased = true;
            this.triggerShieldRelease();
        }
    }

    private PlayerEntity findNearbyAxeHolder(double maxDistSq) {
        for (PlayerEntity player : ShieldDesync.mc.world.getPlayers()) {
            if (player == ShieldDesync.mc.player || this.ignoreFriends.isValue() && FriendUtils.isFriend((Entity)player) || player.squaredDistanceTo((Entity)ShieldDesync.mc.player) > maxDistSq || !(player.getMainHandStack().getItem() instanceof AxeItem)) continue;
            return player;
        }
        return null;
    }

    private void triggerShieldRelease() {
        if (!this.smart.isValue()) {
            this.forcedReleaseTicks = this.releaseTicks.getInt();
        }
        ShieldDesync.mc.player.stopUsingItem();
        ShieldDesync.mc.options.useKey.setPressed(false);
    }

    private void restoreShield() {
        this.smartReleased = false;
        this.smartTarget = null;
        this.tryStartShieldBlock();
    }

    private boolean isShieldBlocking() {
        if (!ShieldDesync.mc.player.isUsingItem()) {
            return false;
        }
        ItemStack active = ShieldDesync.mc.player.getActiveItem();
        return !active.isEmpty() && active.getItem() == Items.SHIELD;
    }

    private void tryStartShieldBlock() {
        if (ShieldDesync.mc.player == null || ShieldDesync.mc.interactionManager == null || ShieldDesync.mc.options == null) {
            return;
        }
        Hand shieldHand = this.getShieldHand();
        if (shieldHand == null) {
            return;
        }
        if (!this.isShieldBlocking()) {
            InventoryUtils.use(shieldHand);
        }
        ShieldDesync.mc.options.useKey.setPressed(true);
    }

    private Hand getShieldHand() {
        if (ShieldDesync.mc.player == null) {
            return null;
        }
        if (ShieldDesync.mc.player.getOffHandStack().getItem() == Items.SHIELD) {
            return Hand.OFF_HAND;
        }
        if (ShieldDesync.mc.player.getMainHandStack().getItem() == Items.SHIELD) {
            return Hand.MAIN_HAND;
        }
        return null;
    }

    @Override
    public void deactivate() {
        super.deactivate();
        this.forcedReleaseTicks = 0;
        this.smartReleased = false;
        this.smartTarget = null;
    }
}


