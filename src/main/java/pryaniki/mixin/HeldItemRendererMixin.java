

package pryaniki.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.GlassHandsRenderEvent;
import pryaniki.events.impl.HandAnimationEvent;
import pryaniki.events.impl.HandOffsetEvent;
import pryaniki.events.impl.HeldItemUpdateEvent;
import pryaniki.modules.impl.render.GlassHands;

@Mixin(value={HeldItemRenderer.class})
public abstract class HeldItemRendererMixin {
    @Shadow
    private ItemStack mainHand;
    @Shadow
    private ItemStack offHand;
    @Unique
    private boolean pryanikiCustomAnimation = false;
    @Unique
    private static boolean glassHandsFrameCaptured = false;

    @Inject(method={"updateHeldItems"}, at={@At(value="TAIL")})
    private void onUpdateHeldItems(CallbackInfo ci) {
        HeldItemUpdateEvent event = new HeldItemUpdateEvent(this.mainHand, this.offHand);
        EventManager.callEvent(event);
        if (event.getMainHand() != this.mainHand) {
            this.mainHand = event.getMainHand();
        }
        if (event.getOffHand() != this.offHand) {
            this.offHand = event.getOffHand();
        }
    }

    @Inject(method={"renderFirstPersonItem"}, at={@At(value="HEAD")})
    private void onRenderFirstPersonItemPre(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack stack, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue orderedRenderCommandQueue, int light, CallbackInfo ci) {
        GlassHands glassHands = GlassHands.getInstance();
        if (glassHands != null && glassHands.isState() && hand == Hand.MAIN_HAND && !glassHandsFrameCaptured) {
            GlassHandsRenderEvent event = new GlassHandsRenderEvent(GlassHandsRenderEvent.Phase.PRE, matrices, tickDelta);
            EventManager.callEvent(event);
            glassHandsFrameCaptured = true;
        }
    }

    @Inject(method={"renderFirstPersonItem"}, at={@At(value="RETURN")})
    private void onRenderFirstPersonItemPost(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack stack, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue orderedRenderCommandQueue, int light, CallbackInfo ci) {
        GlassHands glassHands = GlassHands.getInstance();
        if (glassHands != null && glassHands.isState() && hand == Hand.OFF_HAND && glassHandsFrameCaptured) {
            GlassHandsRenderEvent event = new GlassHandsRenderEvent(GlassHandsRenderEvent.Phase.POST, matrices, tickDelta);
            EventManager.callEvent(event);
            glassHandsFrameCaptured = false;
        }
    }

    @Inject(method={"renderFirstPersonItem"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/util/math/MatrixStack;push()V", shift=At.Shift.AFTER)})
    private void renderFirstPersonItemHook(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swingProgress, ItemStack stack, float equipProgress, MatrixStack matrices, OrderedRenderCommandQueue orderedRenderCommandQueue, int light, CallbackInfo ci) {
        HandOffsetEvent event = new HandOffsetEvent(matrices, stack, hand);
        EventManager.callEvent(event);
        float scale = event.getScale();
        if (scale != 1.0f) {
            matrices.scale(scale, scale, scale);
        }
    }

    @WrapOperation(method={"renderFirstPersonItem"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/render/item/HeldItemRenderer;applyEquipOffset(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/util/Arm;F)V")})
    private void wrapApplyEquipOffset(HeldItemRenderer instance, MatrixStack matrices, Arm arm, float equipProgress, Operation<Void> original, @Local(ordinal=0, argsOnly=true) AbstractClientPlayerEntity player, @Local(ordinal=0, argsOnly=true) Hand hand, @Local(ordinal=2, argsOnly=true) float swingProgress, @Local(ordinal=0, argsOnly=true) ItemStack stack) {
        boolean isUsingItem;
        boolean bl = isUsingItem = player.isUsingItem() && player.getActiveHand() == hand;
        if (isUsingItem) {
            this.pryanikiCustomAnimation = false;
            original.call(new Object[]{instance, matrices, arm, Float.valueOf(equipProgress)});
            return;
        }
        HandAnimationEvent event = new HandAnimationEvent(matrices, hand, swingProgress);
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            this.pryanikiCustomAnimation = true;
            return;
        }
        this.pryanikiCustomAnimation = false;
        original.call(new Object[]{instance, matrices, arm, Float.valueOf(equipProgress)});
    }

    @WrapOperation(method={"renderFirstPersonItem"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/render/item/HeldItemRenderer;swingArm(FLnet/minecraft/client/util/math/MatrixStack;ILnet/minecraft/util/Arm;)V")})
    private void wrapSwingArm(HeldItemRenderer instance, float swingProgress, MatrixStack matrices, int armX, Arm arm, Operation<Void> original) {
        if (this.pryanikiCustomAnimation) {
            return;
        }
        original.call(new Object[]{instance, Float.valueOf(swingProgress), matrices, armX, arm});
    }
}





