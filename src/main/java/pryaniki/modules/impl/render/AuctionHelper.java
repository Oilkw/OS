

package pryaniki.modules.impl.render;

import java.util.ArrayList;
import java.util.Comparator;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.Slot;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.HandledScreenEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AuctionHelper
extends ModuleStructure {
    private final BooleanSetting filterThorns = new BooleanSetting("Фильтр шипов", "Не показывать броню с шипами").setValue(true);
    private final BooleanSetting showPricePerItem = new BooleanSetting("Цена за штуку", "Учитывать цену за 1 предмет").setValue(false);
    private Slot firstSlot = null;
    private Slot secondSlot = null;
    private Slot thirdSlot = null;
    private boolean needUpdate = false;
    private int updateDelay = 0;
    static final int GREEN_COLOR = -16711936;
    static final int ORANGE_COLOR = -29696;
    static final int RED_COLOR = -52429;

    public AuctionHelper() {
        super("AuctionHelper", "Auction Helper", ModuleCategory.RENDER);
        this.settings(this.filterThorns, this.showPricePerItem);
    }

    @Override
    public void activate() {
        this.firstSlot = null;
        this.secondSlot = null;
        this.thirdSlot = null;
        this.needUpdate = false;
        this.updateDelay = 0;
    }

    @Override
    public void deactivate() {
        this.firstSlot = null;
        this.secondSlot = null;
        this.thirdSlot = null;
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        if (e.getPacket() instanceof ScreenHandlerSlotUpdateS2CPacket) {
            this.needUpdate = true;
            this.updateDelay = 2;
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        Screen screen;
        if (AuctionHelper.mc.player == null || AuctionHelper.mc.world == null) {
            return;
        }
        if (this.updateDelay > 0) {
            --this.updateDelay;
            return;
        }
        if (this.needUpdate && (screen = AuctionHelper.mc.currentScreen) instanceof GenericContainerScreen) {
            GenericContainerScreen screen2 = (GenericContainerScreen)screen;
            this.updateSlots(screen2);
            this.needUpdate = false;
        }
    }

    private void updateSlots(GenericContainerScreen screen) {
        ArrayList<SlotData> validSlots = new ArrayList<SlotData>();
        for (Slot slot : ((GenericContainerScreenHandler)screen.getScreenHandler()).slots) {
            int price;
            ItemStack stack = slot.getStack();
            if (stack.isEmpty() || (price = getPrice(stack)) <= 0 || this.filterThorns.isValue() && isArmorItem(stack) && hasThornsEnchantment(stack)) continue;
            int effectivePrice = this.showPricePerItem.isValue() && stack.getCount() > 1 ? price / stack.getCount() : price;
            validSlots.add(new SlotData(slot, effectivePrice));
        }
        validSlots.sort(Comparator.comparingInt(data -> data.price));
        this.firstSlot = validSlots.size() > 0 ? ((SlotData)validSlots.get((int)0)).slot : null;
        this.secondSlot = validSlots.size() > 1 ? ((SlotData)validSlots.get((int)1)).slot : null;
        this.thirdSlot = validSlots.size() > 2 ? ((SlotData)validSlots.get((int)2)).slot : null;
    }

    private static final Pattern PRICE_PATTERN = Pattern.compile("\\$([\\d]+(?:[\\s,][\\d]{3})*(?:\\.[\\d]{2})?)");
    private static final Pattern DIGIT_PATTERN = Pattern.compile("([\\d][\\d\\s,.]*)");

    private static int getPrice(ItemStack stack) {
        String priceStr = null;
        var lore = stack.get(net.minecraft.component.DataComponentTypes.LORE);
        if (lore != null && !lore.lines().isEmpty()) {
            for (net.minecraft.text.Text line : lore.lines()) {
                String lineStr = line.getString();
                if (lineStr.contains("$") || lineStr.toLowerCase().contains("цена")) {
                    Matcher m = PRICE_PATTERN.matcher(lineStr);
                    if (m.find()) { priceStr = m.group(1); break; }
                    m = DIGIT_PATTERN.matcher(lineStr);
                    if (m.find()) { priceStr = m.group(1); break; }
                }
            }
        }
        if (priceStr == null) {
            String name = stack.getName().getString();
            Matcher m = PRICE_PATTERN.matcher(name);
            if (m.find()) priceStr = m.group(1);
        }
        if (priceStr == null) return -1;
        try {
            priceStr = priceStr.replaceAll("[\\s,.$]", "").trim();
            return priceStr.isEmpty() ? -1 : Integer.parseInt(priceStr);
        } catch (NumberFormatException e) { return -1; }
    }

    private static boolean isArmorItem(ItemStack stack) {
        net.minecraft.item.Item item = stack.getItem();
        return item == net.minecraft.item.Items.NETHERITE_HELMET || item == net.minecraft.item.Items.NETHERITE_CHESTPLATE
            || item == net.minecraft.item.Items.NETHERITE_LEGGINGS || item == net.minecraft.item.Items.NETHERITE_BOOTS
            || item == net.minecraft.item.Items.DIAMOND_HELMET || item == net.minecraft.item.Items.DIAMOND_CHESTPLATE
            || item == net.minecraft.item.Items.DIAMOND_LEGGINGS || item == net.minecraft.item.Items.DIAMOND_BOOTS
            || item == net.minecraft.item.Items.IRON_HELMET || item == net.minecraft.item.Items.IRON_CHESTPLATE
            || item == net.minecraft.item.Items.IRON_LEGGINGS || item == net.minecraft.item.Items.IRON_BOOTS
            || item == net.minecraft.item.Items.GOLDEN_HELMET || item == net.minecraft.item.Items.GOLDEN_CHESTPLATE
            || item == net.minecraft.item.Items.GOLDEN_LEGGINGS || item == net.minecraft.item.Items.GOLDEN_BOOTS
            || item == net.minecraft.item.Items.CHAINMAIL_HELMET || item == net.minecraft.item.Items.CHAINMAIL_CHESTPLATE
            || item == net.minecraft.item.Items.CHAINMAIL_LEGGINGS || item == net.minecraft.item.Items.CHAINMAIL_BOOTS
            || item == net.minecraft.item.Items.LEATHER_HELMET || item == net.minecraft.item.Items.LEATHER_CHESTPLATE
            || item == net.minecraft.item.Items.LEATHER_LEGGINGS || item == net.minecraft.item.Items.LEATHER_BOOTS
            || item == net.minecraft.item.Items.TURTLE_HELMET;
    }

    private static boolean hasThornsEnchantment(ItemStack stack) {
        var enchants = stack.get(net.minecraft.component.DataComponentTypes.ENCHANTMENTS);
        if (enchants == null || enchants.isEmpty()) return false;
        for (net.minecraft.registry.entry.RegistryEntry<net.minecraft.enchantment.Enchantment> e : enchants.getEnchantments()) {
            String id = e.getIdAsString();
            if (id != null && (id.toLowerCase().contains("thorns") || id.toLowerCase().contains("шип"))) return true;
        }
        return false;
    }

    @EventHandler
    public void onHandledScreen(HandledScreenEvent e) {
        if (AuctionHelper.mc.player == null) {
            return;
        }
        Screen screen = AuctionHelper.mc.currentScreen;
        if (!(screen instanceof GenericContainerScreen)) {
            return;
        }
        GenericContainerScreen screen2 = (GenericContainerScreen)screen;
        DrawContext context = e.getDrawContext();
        int offsetX = (screen2.width - e.getBackgroundWidth()) / 2;
        int offsetY = (screen2.height - e.getBackgroundHeight()) / 2;
        this.highlightSlot(context, this.firstSlot, offsetX, offsetY, this.getBlinkingColor(-16711936));
        this.highlightSlot(context, this.secondSlot, offsetX, offsetY, this.getBlinkingColor(-29696));
        this.highlightSlot(context, this.thirdSlot, offsetX, offsetY, this.getBlinkingColor(-52429));
    }

    private int getBlinkingColor(int color) {
        float alpha = (float)Math.abs(Math.sin((double)System.currentTimeMillis() / 800.0 * Math.PI));
        int a = (int)((float)(color >> 24 & 0xFF) * (alpha = 0.1f + alpha * 0.4f));
        if (a < 50) {
            a = 50;
        }
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        return a << 24 | r << 16 | g << 8 | b;
    }

    private void highlightSlot(DrawContext context, Slot slot, int offsetX, int offsetY, int color) {
        if (slot == null) {
            return;
        }
        int x1 = offsetX + slot.x;
        int y1 = offsetY + slot.y;
        int x2 = x1 + 16;
        int y2 = y1 + 16;
        context.fill(x1, y1, x2, y2, color);
    }

    public BooleanSetting getFilterThorns() {
        return this.filterThorns;
    }

    public BooleanSetting getShowPricePerItem() {
        return this.showPricePerItem;
    }

    public Slot getFirstSlot() {
        return this.firstSlot;
    }

    public Slot getSecondSlot() {
        return this.secondSlot;
    }

    public Slot getThirdSlot() {
        return this.thirdSlot;
    }

    public boolean isNeedUpdate() {
        return this.needUpdate;
    }

    public int getUpdateDelay() {
        return this.updateDelay;
    }

    private record SlotData(Slot slot, int price) {
    }
}


