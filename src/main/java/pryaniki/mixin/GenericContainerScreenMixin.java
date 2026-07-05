package pryaniki.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = {GenericContainerScreen.class})
public abstract class GenericContainerScreenMixin
        extends HandledScreen<GenericContainerScreenHandler> {

    @Unique private ButtonWidget takeAllButton;
    @Unique private ButtonWidget dropAllButton;
    @Unique private ButtonWidget storeAllButton;
    @Unique private boolean buttonsAdded = false;

    public GenericContainerScreenMixin(GenericContainerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = {"render"}, at = {@At(value = "TAIL")})
    private void onRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!this.buttonsAdded) {
            int baseX = (this.width + this.backgroundWidth) / 2;
            int baseY = (this.height - this.backgroundHeight) / 2;
            this.dropAllButton  = ButtonWidget.builder(Text.literal("Выбросить"), b -> dropAll(mc)).dimensions(baseX, baseY,      80, 20).build();
            this.takeAllButton  = ButtonWidget.builder(Text.literal("Взять всё"), b -> takeAll(mc)).dimensions(baseX, baseY + 22, 80, 20).build();
            this.storeAllButton = ButtonWidget.builder(Text.literal("Сложить всё"), b -> storeAll(mc)).dimensions(baseX, baseY + 44, 80, 20).build();
            this.addDrawableChild(this.dropAllButton);
            this.addDrawableChild(this.takeAllButton);
            this.addDrawableChild(this.storeAllButton);
            this.buttonsAdded = true;
        }
    }

    @Unique
    private void takeAll(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || player.currentScreenHandler == null) return;
        for (Slot slot : player.currentScreenHandler.slots) {
            if (slot.inventory == player.getInventory() || !slot.hasStack()) continue;
            mc.interactionManager.clickSlot(player.currentScreenHandler.syncId, slot.id, 0, SlotActionType.QUICK_MOVE, (PlayerEntity) player);
        }
    }

    @Unique
    private void dropAll(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || player.currentScreenHandler == null) return;
        for (Slot slot : player.currentScreenHandler.slots) {
            if (slot.inventory == player.getInventory() || !slot.hasStack()) continue;
            mc.interactionManager.clickSlot(player.currentScreenHandler.syncId, slot.id, 1, SlotActionType.THROW, (PlayerEntity) player);
        }
    }

    @Unique
    private void storeAll(MinecraftClient mc) {
        ClientPlayerEntity player = mc.player;
        if (player == null || player.currentScreenHandler == null) return;
        for (Slot slot : player.currentScreenHandler.slots) {
            if (slot.inventory != player.getInventory() || !slot.hasStack()) continue;
            mc.interactionManager.clickSlot(player.currentScreenHandler.syncId, slot.id, 0, SlotActionType.QUICK_MOVE, (PlayerEntity) player);
        }
    }
}
