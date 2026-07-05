

package pryaniki.modules.impl.combat;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.PlayerInput;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.movement.AutoSprint;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.network.NetworkUtility;

public class AutoArmor
extends ModuleStructure {
    private final SelectSetting modeSetting = new SelectSetting("Режим свапа", "Способ свапа брони").value("Default", "Legit").selected("Default");
    private boolean wasSprinting = false;
    private static final int SLOT_HEAD = 5;
    private static final int SLOT_CHEST = 6;
    private static final int SLOT_LEGS = 7;
    private static final int SLOT_FEET = 8;
    private static final EquipmentSlot[] ARMOR_EQUIPMENT_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final int[] ARMOR_SCREEN_SLOTS = new int[]{5, 6, 7, 8};

    public AutoArmor() {
        super("AutoArmor", "Auto Armor", ModuleCategory.COMBAT);
        this.settings(this.modeSetting);
    }

    @Override
    public void activate() {
        this.resetState();
    }

    @Override
    public void deactivate() {
        this.resetState();
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (AutoArmor.mc.player == null || AutoArmor.mc.world == null) {
            this.resetState();
            return;
        }
        if (AutoArmor.mc.currentScreen != null) {
            return;
        }
        ArmorUpgrade upgrade = this.findBestUpgrade();
        if (upgrade != null) {
            this.performSwap(upgrade);
        }
    }

    private void performSwap(ArmorUpgrade upgrade) {
        if (upgrade == null || AutoArmor.mc.player == null || AutoArmor.mc.interactionManager == null) {
            return;
        }
        this.sendAntiCheatPreamble();
        InventoryUtils.swap(upgrade.sourceSlotId, upgrade.targetArmorSlotId);
        this.sendAntiCheatPostamble();
    }

    private void sendAntiCheatPreamble() {
        if (mc.getNetworkHandler() == null || AutoArmor.mc.player == null) {
            return;
        }
        boolean bl = this.wasSprinting = AutoSprint.isServerSprinting() || AutoArmor.mc.player.isSprinting();
        if (this.wasSprinting) {
            mc.getNetworkHandler().sendPacket((Packet)new ClientCommandC2SPacket((Entity)AutoArmor.mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
        }
        NetworkUtility.sendInputPacket(false, false, false, false, false, AutoArmor.mc.player.isSneaking(), false);
    }

    private void sendAntiCheatPostamble() {
        PlayerInput input;
        if (mc.getNetworkHandler() == null || AutoArmor.mc.player == null) {
            return;
        }
        if (AutoArmor.mc.player.input != null && (input = AutoArmor.mc.player.input.playerInput) != null) {
            NetworkUtility.sendInputPacket(input.forward(), input.backward(), input.left(), input.right(), input.jump(), input.sneak(), input.sprint());
        }
        if (this.wasSprinting) {
            mc.getNetworkHandler().sendPacket((Packet)new ClientCommandC2SPacket((Entity)AutoArmor.mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
        }
    }

    private ArmorUpgrade findBestUpgrade() {
        if (AutoArmor.mc.player == null) {
            return null;
        }
        for (int i = 0; i < ARMOR_EQUIPMENT_SLOTS.length; ++i) {
            EquipmentSlot equipSlot = ARMOR_EQUIPMENT_SLOTS[i];
            int armorScreenSlot = ARMOR_SCREEN_SLOTS[i];
            ItemStack currentArmor = AutoArmor.mc.player.getEquippedStack(equipSlot);
            if (currentArmor.getItem() == Items.ELYTRA) continue;
            ArmorCandidate currentCandidate = currentArmor.isEmpty() ? null : this.evaluateArmor(currentArmor);
            ArmorCandidate bestCandidate = null;
            int bestSlotId = -1;
            for (int slotIdx = 9; slotIdx <= 44; ++slotIdx) {
                ArmorCandidate candidate;
                ItemStack stack;
                EquippableComponent equippable;
                Slot slot = AutoArmor.mc.player.playerScreenHandler.getSlot(slotIdx);
                if (slot == null || slot.getStack().isEmpty() || (equippable = (EquippableComponent)(stack = slot.getStack()).get(DataComponentTypes.EQUIPPABLE)) == null || equippable.slot() != equipSlot || (candidate = this.evaluateArmor(stack)) == null || bestCandidate != null && candidate.compareTo(bestCandidate) <= 0) continue;
                bestCandidate = candidate;
                bestSlotId = slot.id;
            }
            if (bestCandidate == null || currentCandidate != null && bestCandidate.compareTo(currentCandidate) <= 0) continue;
            return new ArmorUpgrade(bestSlotId, armorScreenSlot, bestCandidate);
        }
        return null;
    }

    private ArmorCandidate evaluateArmor(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        int protectionLevel = this.getProtectionLevel(stack);
        int baseDefense = this.getBaseDefense(stack);
        return new ArmorCandidate(protectionLevel, baseDefense);
    }

    private int getProtectionLevel(ItemStack stack) {
        ItemEnchantmentsComponent enchants = (ItemEnchantmentsComponent)stack.get(DataComponentTypes.ENCHANTMENTS);
        if (enchants == null || enchants.isEmpty()) {
            return 0;
        }
        int bestProtection = 0;
        for (RegistryEntry entry : enchants.getEnchantments()) {
            int level = 0;
            try {
                level = enchants.getLevel(entry);
            }
            catch (Throwable throwable) {
                
            }
            if (entry.matchesKey(Enchantments.PROTECTION)) {
                bestProtection = Math.max(bestProtection, level * 100);
                continue;
            }
            if (entry.matchesKey(Enchantments.BLAST_PROTECTION)) {
                bestProtection = Math.max(bestProtection, level * 50);
                continue;
            }
            if (entry.matchesKey(Enchantments.FIRE_PROTECTION)) {
                bestProtection = Math.max(bestProtection, level * 50);
                continue;
            }
            if (!entry.matchesKey(Enchantments.PROJECTILE_PROTECTION)) continue;
            bestProtection = Math.max(bestProtection, level * 50);
        }
        return bestProtection;
    }

    private int getBaseDefense(ItemStack stack) {
        Item item = stack.getItem();
        if (item == Items.NETHERITE_HELMET) {
            return 3;
        }
        if (item == Items.DIAMOND_HELMET) {
            return 3;
        }
        if (item == Items.IRON_HELMET) {
            return 2;
        }
        if (item == Items.GOLDEN_HELMET) {
            return 2;
        }
        if (item == Items.CHAINMAIL_HELMET) {
            return 2;
        }
        if (item == Items.LEATHER_HELMET) {
            return 1;
        }
        if (item == Items.TURTLE_HELMET) {
            return 2;
        }
        if (item == Items.NETHERITE_CHESTPLATE) {
            return 8;
        }
        if (item == Items.DIAMOND_CHESTPLATE) {
            return 8;
        }
        if (item == Items.IRON_CHESTPLATE) {
            return 6;
        }
        if (item == Items.GOLDEN_CHESTPLATE) {
            return 5;
        }
        if (item == Items.CHAINMAIL_CHESTPLATE) {
            return 5;
        }
        if (item == Items.LEATHER_CHESTPLATE) {
            return 3;
        }
        if (item == Items.NETHERITE_LEGGINGS) {
            return 6;
        }
        if (item == Items.DIAMOND_LEGGINGS) {
            return 6;
        }
        if (item == Items.IRON_LEGGINGS) {
            return 5;
        }
        if (item == Items.GOLDEN_LEGGINGS) {
            return 3;
        }
        if (item == Items.CHAINMAIL_LEGGINGS) {
            return 4;
        }
        if (item == Items.LEATHER_LEGGINGS) {
            return 2;
        }
        if (item == Items.NETHERITE_BOOTS) {
            return 3;
        }
        if (item == Items.DIAMOND_BOOTS) {
            return 3;
        }
        if (item == Items.IRON_BOOTS) {
            return 2;
        }
        if (item == Items.GOLDEN_BOOTS) {
            return 1;
        }
        if (item == Items.CHAINMAIL_BOOTS) {
            return 1;
        }
        if (item == Items.LEATHER_BOOTS) {
            return 1;
        }
        return 0;
    }

    private void resetState() {
        this.wasSprinting = false;
    }

    public boolean isSwapRunning() {
        return false;
    }

    public boolean isSwapBlocking() {
        return false;
    }

    public SelectSetting getModeSetting() {
        return this.modeSetting;
    }

    public boolean isWasSprinting() {
        return this.wasSprinting;
    }

    private record ArmorUpgrade(int sourceSlotId, int targetArmorSlotId, ArmorCandidate candidate) {
    }

    private static class ArmorCandidate
    implements Comparable<ArmorCandidate> {
        final int protectionLevel;
        final int baseDefense;

        ArmorCandidate(int protectionLevel, int baseDefense) {
            this.protectionLevel = protectionLevel;
            this.baseDefense = baseDefense;
        }

        @Override
        public int compareTo(ArmorCandidate other) {
            if (this.baseDefense != other.baseDefense) {
                return Integer.compare(this.baseDefense, other.baseDefense);
            }
            return Integer.compare(this.protectionLevel, other.protectionLevel);
        }
    }
}


