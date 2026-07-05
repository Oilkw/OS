

package pryaniki.mixin;

import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.RegistryKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value={ItemGroups.class})
public interface ItemGroupsAccessor {
    @Accessor(value="INVENTORY")
    public static RegistryKey<ItemGroup> meteor$getInventory() {
        throw new AssertionError();
    }
}



