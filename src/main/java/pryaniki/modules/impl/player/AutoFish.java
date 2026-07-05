
package pryaniki.modules.impl.player;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.util.Hand;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.util.Instance;

public class AutoFish extends ModuleStructure {
    private final BooleanSetting takeRod = new BooleanSetting("Автоматически брать удочку", "").setValue(true);
    private boolean isCached = false;
    private boolean needCached = false;
    private int rodHotbarSlot = -1;
    private long lastActionTime = 0L;
    private long catchTime = 0L;

    public static AutoFish getInstance() {
        return Instance.get(AutoFish.class);
    }

    public AutoFish() {
        super("AutoFish", "Автоматизирует процесс рыбалки", ModuleCategory.PLAYER);
        this.settings(this.takeRod);
    }

    @Override
    public void deactivate() {
        this.isCached = false;
        this.needCached = false;
        this.rodHotbarSlot = -1;
        this.lastActionTime = 0L;
        this.catchTime = 0L;
        super.deactivate();
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (mc.player == null || mc.world == null) return;

        if (this.takeRod.isValue() && this.rodHotbarSlot == -1) {
            this.findBestFishingRodInHotbar();
        }

        if (this.rodHotbarSlot != -1 && mc.player.getInventory().getSelectedSlot() != this.rodHotbarSlot) {
            mc.player.getInventory().setSelectedSlot(this.rodHotbarSlot);
            mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(this.rodHotbarSlot));
        }

        long currentTime = System.currentTimeMillis();
        if (this.isCached && currentTime - this.catchTime >= 600L) {
            this.useFishingRod();
            this.isCached = false;
            this.needCached = true;
            this.lastActionTime = currentTime;
        }

        if (this.needCached && currentTime - this.lastActionTime >= 300L) {
            this.useFishingRod();
            this.needCached = false;
            this.lastActionTime = currentTime;
        }
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        if (mc.player == null || mc.world == null) return;
        if (e.getType() != PacketEvent.Type.RECEIVE) return;

        if (e.getPacket() instanceof EntityStatusS2CPacket packet) {
            if (packet.getStatus() == 1) {
                Entity entity = packet.getEntity(mc.world);
                if (entity != null && entity instanceof net.minecraft.entity.projectile.FishingBobberEntity bobber && bobber.getOwner() instanceof PlayerEntity) {
                    this.isCached = true;
                    this.catchTime = System.currentTimeMillis();
                }
            }
        }
    }

    private void useFishingRod() {
        if (mc.player == null || mc.interactionManager == null) return;
        if (this.rodHotbarSlot == -1 || this.rodHotbarSlot >= 9) return;

        ItemStack stack = mc.player.getInventory().getStack(this.rodHotbarSlot);
        if (stack.isOf(Items.FISHING_ROD)) {
            if (mc.player.getInventory().getSelectedSlot() != this.rodHotbarSlot) {
                mc.player.getInventory().setSelectedSlot(this.rodHotbarSlot);
                mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(this.rodHotbarSlot));
            }
            mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        }
    }

    private void findBestFishingRodInHotbar() {
        if (mc.player == null) return;

        int bestRodSlot = -1;
        int maxEnchantments = -1;

        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getStack(i);
            if (stack.isOf(Items.FISHING_ROD)) {
                int enchantmentCount = 0;
                var enchants = stack.get(net.minecraft.component.DataComponentTypes.ENCHANTMENTS);
                if (enchants != null && !enchants.isEmpty()) {
                    for (var entry : enchants.getEnchantments()) {
                        enchantmentCount++;
                    }
                }
                if (enchantmentCount > maxEnchantments) {
                    maxEnchantments = enchantmentCount;
                    bestRodSlot = i;
                }
            }
        }

        if (bestRodSlot != -1) {
            this.rodHotbarSlot = bestRodSlot;
        }
    }
}
