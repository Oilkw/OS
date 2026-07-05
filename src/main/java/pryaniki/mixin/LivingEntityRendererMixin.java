

package pryaniki.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import pryaniki.IMinecraft;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.EntityColorEvent;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;

@Mixin(value={LivingEntityRenderer.class})
public abstract class LivingEntityRendererMixin<S extends LivingEntityRenderState, M extends EntityModel<? super S>>
implements IMinecraft {
    @Shadow
    @Nullable
    protected abstract RenderLayer getRenderLayer(S var1, boolean var2, boolean var3, boolean var4);

    @ModifyExpressionValue(method={"updateRenderState"}, at={@At(value="INVOKE", target="Lnet/minecraft/util/math/MathHelper;lerpAngleDegrees(FFF)F")})
    private float lerpAngleDegreesHook(float original, @Local(ordinal=0, argsOnly=true) LivingEntity entity, @Local(ordinal=0, argsOnly=true) float delta) {
        TurnsConnection controller = TurnsConnection.INSTANCE;
        if (entity.equals((Object)LivingEntityRendererMixin.mc.player) && controller.getCurrentAngle() != null && !(LivingEntityRendererMixin.mc.currentScreen instanceof HandledScreen)) {
            float prevYaw = controller.getPreviousRotation().getYaw();
            float currentYaw = controller.getRotation().getYaw();
            return MathHelper.lerpAngleDegrees((float)delta, (float)prevYaw, (float)currentYaw);
        }
        return original;
    }

    @ModifyExpressionValue(method={"updateRenderState"}, at={@At(value="INVOKE", target="Lnet/minecraft/entity/LivingEntity;getLerpedPitch(F)F")})
    private float getLerpedPitchHook(float original, @Local(ordinal=0, argsOnly=true) LivingEntity entity, @Local(ordinal=0, argsOnly=true) float delta) {
        TurnsConnection controller = TurnsConnection.INSTANCE;
        if (entity.equals((Object)LivingEntityRendererMixin.mc.player) && controller.getCurrentAngle() != null && !(LivingEntityRendererMixin.mc.currentScreen instanceof HandledScreen)) {
            float prevPitch = controller.getPreviousRotation().getPitch();
            float currentPitch = controller.getRotation().getPitch();
            return MathHelper.lerp((float)delta, (float)prevPitch, (float)currentPitch);
        }
        return original;
    }

    @Redirect(method={"render"}, at=@At(value="INVOKE", target="Lnet/minecraft/client/render/entity/LivingEntityRenderer;getRenderLayer(Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;ZZZ)Lnet/minecraft/client/render/RenderLayer;"))
    private RenderLayer renderLayerHook(LivingEntityRenderer<?, ?, ?> instance, LivingEntityRenderState state, boolean showBody, boolean translucent, boolean showOutline) {
        if (!translucent) {
            EntityColorEvent event = new EntityColorEvent(-1);
            event.setVisible(false);
            EventManager.callEvent(event);
            if (event.isCancelled()) {
                translucent = true;
            }
        }
        @SuppressWarnings("unchecked")
        S typedState = (S)state;
        return this.getRenderLayer(typedState, showBody, translucent, showOutline);
    }

    @ModifyArg(method={"render"}, at=@At(value="INVOKE", target="Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/RenderLayer;IIILnet/minecraft/client/texture/Sprite;ILnet/minecraft/client/render/command/ModelCommandRenderer$CrumblingOverlayCommand;)V"), index=6)
    private int modifyColor(int color, @Local(argsOnly=true) S renderState) {
        boolean invisible = ((LivingEntityRenderState)renderState).invisibleToPlayer;
        EntityColorEvent event = new EntityColorEvent(color);
        event.setVisible(!invisible);
        EventManager.callEvent(event);
        return event.getColor();
    }
}






