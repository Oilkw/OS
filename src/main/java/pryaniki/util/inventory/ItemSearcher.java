

package pryaniki.util.inventory;

import net.minecraft.item.ItemStack;

@FunctionalInterface
public interface ItemSearcher {
    public boolean matches(ItemStack var1);
}


