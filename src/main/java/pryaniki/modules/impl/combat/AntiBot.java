

package pryaniki.modules.impl.combat;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.PlayerListS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRemoveS2CPacket;
import net.minecraft.util.Hand;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.Instance;

public class AntiBot
extends ModuleStructure {
    private final Set<UUID> suspectSet = new HashSet<UUID>();
    static Set<UUID> botSet = new HashSet<UUID>();
    private final SelectSetting mode = new SelectSetting("Режим", "Выберите режим обнаружения ботов").value("Matrix", "ReallyWorld").selected("ReallyWorld");
    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static AntiBot getInstance() {
        return Instance.get(AntiBot.class);
    }

    public AntiBot() {
        super("AntiBot", "Anti Bot", ModuleCategory.COMBAT);
        this.settings(this.mode);
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        Packet<?> packet = e.getPacket();
        Objects.requireNonNull(packet);
        if (packet instanceof PlayerListS2CPacket list) {
            this.checkPlayerAfterSpawn(list);
        } else if (packet instanceof PlayerRemoveS2CPacket remove) {
            this.removePlayerBecauseLeftServer(remove);
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (!this.suspectSet.isEmpty()) {
            AntiBot.mc.world.getPlayers().stream().filter(p -> this.suspectSet.contains(p.getUuid())).forEach(this::evaluateSuspectPlayer);
        }
        if (this.mode.isSelected("Matrix")) {
            this.matrixMode();
        } else if (this.mode.isSelected("ReallyWorld")) {
            this.ReallyWorldMode();
        }
    }

    private void checkPlayerAfterSpawn(PlayerListS2CPacket listS2CPacket) {
        listS2CPacket.getPlayerAdditionEntries().forEach(entry -> {
            GameProfile profile = entry.profile();
            if (profile == null || this.isRealPlayer((PlayerListS2CPacket.Entry)entry, profile)) {
                return;
            }
            if (this.isDuplicateProfile(profile)) {
                botSet.add(profile.id());
            } else {
                this.suspectSet.add(profile.id());
            }
        });
    }

    private void removePlayerBecauseLeftServer(PlayerRemoveS2CPacket removeS2CPacket) {
        removeS2CPacket.profileIds().forEach(uuid -> {
            this.suspectSet.remove(uuid);
            botSet.remove(uuid);
        });
    }

    private boolean isRealPlayer(PlayerListS2CPacket.Entry entry, GameProfile profile) {
        return entry.latency() < 2 || profile.properties() != null && !profile.properties().isEmpty();
    }

    private void evaluateSuspectPlayer(PlayerEntity player) {
        List<ItemStack> armor = null;
        if (!this.isFullyEquipped(player)) {
            armor = this.getArmorItems(player);
        }
        if (this.isFullyEquipped(player) || this.hasArmorChanged(player, armor)) {
            botSet.add(player.getUuid());
        }
        this.suspectSet.remove(player.getUuid());
    }

    private List<ItemStack> getArmorItems(PlayerEntity entity) {
        ArrayList<ItemStack> armorItems = new ArrayList<ItemStack>();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            armorItems.add(entity.getEquippedStack(slot));
        }
        return armorItems;
    }

    private ItemStack getArmorStack(PlayerEntity entity, int index) {
        if (index >= 0 && index < ARMOR_SLOTS.length) {
            return entity.getEquippedStack(ARMOR_SLOTS[index]);
        }
        return ItemStack.EMPTY;
    }

    private boolean isArmorItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        EquippableComponent equippable = (EquippableComponent)stack.get(DataComponentTypes.EQUIPPABLE);
        if (equippable == null) {
            return false;
        }
        EquipmentSlot slot = equippable.slot();
        return slot == EquipmentSlot.HEAD || slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
    }

    private void matrixMode() {
        Iterator<UUID> iterator = this.suspectSet.iterator();
        while (iterator.hasNext()) {
            UUID susPlayer = iterator.next();
            PlayerEntity entity = AntiBot.mc.world.getPlayerByUuid(susPlayer);
            if (entity != null) {
                boolean isFakeUUID;
                String playerName = entity.getName().getString();
                boolean isNameBot = playerName.startsWith("CIT-") && !playerName.contains("NPC") && !playerName.contains("[ZNPC]");
                int armorCount = 0;
                for (EquipmentSlot slot : ARMOR_SLOTS) {
                    ItemStack item = entity.getEquippedStack(slot);
                    if (item.isEmpty()) continue;
                    ++armorCount;
                }
                boolean isFullArmor = armorCount == 4;
                boolean bl = isFakeUUID = !entity.getUuid().equals(UUID.nameUUIDFromBytes(("OfflinePlayer:" + playerName).getBytes()));
                if (isFullArmor || isNameBot || isFakeUUID) {
                    botSet.add(susPlayer);
                }
            }
            iterator.remove();
        }
        if (AntiBot.mc.player.age % 100 == 0) {
            botSet.removeIf(uuid -> AntiBot.mc.world.getPlayerByUuid(uuid) == null);
        }
    }

    private void ReallyWorldMode() {
        for (PlayerEntity entity : AntiBot.mc.world.getPlayers()) {
            if (entity.getUuid().equals(UUID.nameUUIDFromBytes(("OfflinePlayer:" + entity.getName().getString()).getBytes())) || botSet.contains(entity.getUuid()) || entity.getName().getString().contains("NPC") || entity.getName().getString().startsWith("[ZNPC]")) continue;
            botSet.add(entity.getUuid());
        }
    }

    private void newMatrixMode() {
        for (PlayerEntity entity : AntiBot.mc.world.getPlayers()) {
            if (entity == AntiBot.mc.player) continue;
            List<ItemStack> armorItems = this.getArmorItems(entity);
            boolean allArmorValid = true;
            for (ItemStack item : armorItems) {
                if (!item.isEmpty() && item.isEnchantable() && item.getDamage() <= 0) continue;
                allArmorValid = false;
                break;
            }
            boolean hasSpecificArmor = false;
            for (ItemStack item : armorItems) {
                if (item.getItem() != Items.LEATHER_BOOTS && item.getItem() != Items.LEATHER_LEGGINGS && item.getItem() != Items.LEATHER_CHESTPLATE && item.getItem() != Items.LEATHER_HELMET && item.getItem() != Items.IRON_BOOTS && item.getItem() != Items.IRON_LEGGINGS && item.getItem() != Items.IRON_CHESTPLATE && item.getItem() != Items.IRON_HELMET) continue;
                hasSpecificArmor = true;
                break;
            }
            if (allArmorValid && hasSpecificArmor && entity.getStackInHand(Hand.OFF_HAND).getItem() == Items.AIR && entity.getStackInHand(Hand.MAIN_HAND).getItem() != Items.AIR && entity.getHungerManager().getFoodLevel() == 20 && !entity.getName().getString().contains("NPC") && !entity.getName().getString().startsWith("[ZNPC]")) {
                botSet.add(entity.getUuid());
                continue;
            }
            botSet.remove(entity.getUuid());
        }
    }

    public boolean isDuplicateProfile(GameProfile profile) {
        return Objects.requireNonNull(mc.getNetworkHandler()).getPlayerList().stream().filter(player -> player.getProfile().name().equals(profile.name()) && !player.getProfile().id().equals(profile.id())).count() == 1L;
    }

    public boolean isFullyEquipped(PlayerEntity entity) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = entity.getEquippedStack(slot);
            if (this.isArmorItem(stack) && !stack.hasEnchantments()) continue;
            return false;
        }
        return true;
    }

    public boolean hasArmorChanged(PlayerEntity entity, List<ItemStack> prevArmor) {
        if (prevArmor == null) {
            return true;
        }
        List<ItemStack> currentArmorList = this.getArmorItems(entity);
        if (currentArmorList.size() != prevArmor.size()) {
            return true;
        }
        for (int i = 0; i < currentArmorList.size(); ++i) {
            if (ItemStack.areEqual((ItemStack)currentArmorList.get(i), (ItemStack)prevArmor.get(i))) continue;
            return true;
        }
        return false;
    }

    public boolean isBot(PlayerEntity entity) {
        String playerName = entity.getName().getString();
        boolean isNameBot = playerName.startsWith("CIT-") && !playerName.contains("NPC") && !playerName.startsWith("[ZNPC]");
        boolean isMarkedBot = botSet.contains(entity.getUuid());
        this.isBotU((Entity)entity);
        return isNameBot || isMarkedBot;
    }

    public boolean isBot(UUID uuid) {
        return botSet.contains(uuid);
    }

    public boolean isBotU(Entity entity) {
        return !entity.getUuid().equals(UUID.nameUUIDFromBytes(("OfflinePlayer:" + entity.getName().getString()).getBytes())) && entity.isInvisible() && !entity.getName().getString().contains("NPC") && !entity.getName().getString().startsWith("[ZNPC]");
    }

    public void reset() {
        this.suspectSet.clear();
        botSet.clear();
    }

    @Override
    public void deactivate() {
        this.reset();
        super.deactivate();
    }
}


