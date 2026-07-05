package pryaniki.events.impl;

import net.minecraft.item.ItemStack;
import pryaniki.events.api.events.Event;

public class ItemPickupEvent implements Event {
    private final ItemStack stack;
    private final int count;

    public ItemPickupEvent(ItemStack stack, int count) {
        this.stack = stack;
        this.count = count;
    }

    public ItemStack getStack() {
        return this.stack;
    }

    public int getCount() {
        return this.count;
    }
}
