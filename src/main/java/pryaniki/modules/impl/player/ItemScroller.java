

package pryaniki.modules.impl.player;

import java.util.stream.Stream;
import net.minecraft.item.Item;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.ClickSlotEvent;
import pryaniki.events.impl.HandledScreenEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.string.PlayerInteractionHelper;
import pryaniki.util.timer.StopWatch;

public class ItemScroller
extends ModuleStructure {
    private final StopWatch stopWatch = new StopWatch();
    private final SliderSettings scrollerSetting = new SliderSettings("Задержка прокрутки предметов", "Выберите задержку прокрутки предметов").setValue(50.0f).range(0, 200);

    public ItemScroller() {
        super("ItemScroller", "Item Scroller", ModuleCategory.PLAYER);
        this.settings(this.scrollerSetting);
    }

    @EventHandler
    public void onHandledScreen(HandledScreenEvent e) {
        if (ItemScroller.mc.player == null) {
            return;
        }
        Slot hoverSlot = e.getSlotHover();
        SlotActionType actionType = this.getActionType();
        if (PlayerInteractionHelper.isKey(ItemScroller.mc.options.sneakKey) && !PlayerInteractionHelper.isKey(ItemScroller.mc.options.sprintKey) && hoverSlot != null && hoverSlot.hasStack() && actionType != null && this.stopWatch.every(this.scrollerSetting.getValue())) {
            InventoryUtils.click(hoverSlot.id, actionType.equals((Object)SlotActionType.THROW) ? 1 : 0, actionType);
        }
    }

    private SlotActionType getActionType() {
        return PlayerInteractionHelper.isKey(ItemScroller.mc.options.dropKey) ? SlotActionType.THROW : (PlayerInteractionHelper.isKey(ItemScroller.mc.options.attackKey) ? SlotActionType.QUICK_MOVE : null);
    }

    @EventHandler
    public void onClickSlot(ClickSlotEvent e) {
        if (ItemScroller.mc.player == null) {
            return;
        }
        int slotId = e.getSlotId();
        if (slotId < 0 || slotId >= ItemScroller.mc.player.currentScreenHandler.slots.size()) {
            return;
        }
        Slot slot = ItemScroller.mc.player.currentScreenHandler.getSlot(slotId);
        Item item = slot.getStack().getItem();
        if (item != null && PlayerInteractionHelper.isKey(ItemScroller.mc.options.sneakKey) && PlayerInteractionHelper.isKey(ItemScroller.mc.options.sprintKey) && this.stopWatch.every(50.0)) {
            this.processSlotClick(slot, item, e);
        }
    }

    private void processSlotClick(Slot slot, Item item, ClickSlotEvent e) {
        this.getSlots().filter(s -> s.getStack().getItem().equals(item) && s.inventory.equals((Object)slot.inventory)).forEach(s -> InventoryUtils.click(s.id, 1, e.getActionType()));
    }

    private Stream<Slot> getSlots() {
        return ItemScroller.mc.player.currentScreenHandler.slots.stream();
    }
}


