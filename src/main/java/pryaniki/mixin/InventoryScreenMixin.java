

package pryaniki.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={InventoryScreen.class})
public abstract class InventoryScreenMixin {
    @Inject(method={"init"}, at={@At(value="TAIL")})
    private void addDropAllButton(CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        InventoryScreen screen = (InventoryScreen)(Object)this;
        int x = screen.width / 2 - 40;
        int y = screen.height / 2 - 120;
        ButtonWidget dropAllButton = ButtonWidget.builder((Text)Text.of((String)"Выкинуть всё"), button -> this.dropAllItems(mc)).position(x, y).size(80, 20).build();
        screen.addDrawableChild(dropAllButton);
    }

    private void dropAllItems(MinecraftClient mc) {
        ItemStack stack;
        int i;
        ClientPlayerEntity player = mc.player;
        if (player == null || player.currentScreenHandler == null) {
            return;
        }
        for (i = 9; i < 36; ++i) {
            stack = player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            mc.interactionManager.clickSlot(player.currentScreenHandler.syncId, i, 1, SlotActionType.THROW, (PlayerEntity)player);
        }
        for (i = 0; i < 9; ++i) {
            stack = player.getInventory().getStack(i);
            if (stack.isEmpty()) continue;
            mc.interactionManager.clickSlot(player.currentScreenHandler.syncId, i + 36, 1, SlotActionType.THROW, (PlayerEntity)player);
        }
        for (i = 5; i < 9; ++i) {
            stack = player.currentScreenHandler.getSlot(i).getStack();
            if (stack.isEmpty()) continue;
            mc.interactionManager.clickSlot(player.currentScreenHandler.syncId, i, 1, SlotActionType.THROW, (PlayerEntity)player);
        }
        stack = player.currentScreenHandler.getSlot(45).getStack();
        if (!stack.isEmpty()) {
            mc.interactionManager.clickSlot(player.currentScreenHandler.syncId, 45, 1, SlotActionType.THROW, (PlayerEntity)player);
        }
    }
}



