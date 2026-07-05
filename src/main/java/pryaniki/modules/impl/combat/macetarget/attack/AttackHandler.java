

package pryaniki.modules.impl.combat.macetarget.attack;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import pryaniki.util.inventory.InventoryUtils;

public class AttackHandler {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private boolean pendingAttack = false;
    private boolean shouldDisableAfterAttack = false;

    public void performAttack(LivingEntity target) {
        if (AttackHandler.mc.player == null || target == null) {
            return;
        }
        int maceSlot = InventoryUtils.findHotbarItem(Items.MACE);
        int prevSlot = AttackHandler.mc.player.getInventory().getSelectedSlot();
        if (maceSlot != -1 && maceSlot != prevSlot) {
            mc.getNetworkHandler().sendPacket((Packet)new UpdateSelectedSlotC2SPacket(maceSlot));
        }
        AttackHandler.mc.interactionManager.attackEntity((PlayerEntity)AttackHandler.mc.player, (Entity)target);
        AttackHandler.mc.player.swingHand(Hand.MAIN_HAND);
        if (maceSlot != -1 && maceSlot != prevSlot) {
            mc.getNetworkHandler().sendPacket((Packet)new UpdateSelectedSlotC2SPacket(prevSlot));
        }
    }

    public void reset() {
        this.pendingAttack = false;
        this.shouldDisableAfterAttack = false;
    }

    public boolean isPendingAttack() {
        return this.pendingAttack;
    }

    public boolean isShouldDisableAfterAttack() {
        return this.shouldDisableAfterAttack;
    }

    public void setPendingAttack(boolean pendingAttack) {
        this.pendingAttack = pendingAttack;
    }

    public void setShouldDisableAfterAttack(boolean shouldDisableAfterAttack) {
        this.shouldDisableAfterAttack = shouldDisableAfterAttack;
    }
}


