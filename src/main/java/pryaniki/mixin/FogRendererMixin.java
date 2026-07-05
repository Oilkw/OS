

package pryaniki.mixin;

import java.nio.ByteBuffer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pryaniki.Initialization;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.FogEvent;
import pryaniki.modules.impl.render.Ambience;
import pryaniki.util.ColorUtil;

@Mixin(value={FogRenderer.class})
public class FogRendererMixin {

    @Inject(method={"getFogColor"}, at={@At(value="HEAD")}, cancellable=true)
    private static void onGetFogColor(Camera camera, float tickProgress, ClientWorld world, int viewDistance, float skyDarkness, CallbackInfoReturnable<Vector4f> cir) {
        if (Initialization.getInstance() == null) return;
        FogEvent event = new FogEvent();
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            int color = event.getColor();
            cir.setReturnValue(new Vector4f(ColorUtil.redf(color), ColorUtil.greenf(color), ColorUtil.bluef(color), ColorUtil.alphaf(color)));
        }
    }

    private static Ambience safeGetAmbience() {
        if (Initialization.getInstance() == null) return null;
        return Initialization.getInstance().getManager().getModuleProvider().get(Ambience.class);
    }

    @ModifyVariable(method={"applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"}, at=@At("HEAD"), argsOnly=true, index=4)
    private static float modifyEnvironmentalEnd(float environmentalEnd) {
        Ambience ambience = safeGetAmbience();
        if (ambience != null && ambience.isState()) {
            return ambience.fogDistance.getValue();
        }
        return environmentalEnd;
    }

    @ModifyVariable(method={"applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"}, at=@At("HEAD"), argsOnly=true, index=6)
    private static float modifyRenderDistanceEnd(float renderDistanceEnd) {
        Ambience ambience = safeGetAmbience();
        if (ambience != null && ambience.isState()) {
            return ambience.fogDistance.getValue();
        }
        return renderDistanceEnd;
    }
}
