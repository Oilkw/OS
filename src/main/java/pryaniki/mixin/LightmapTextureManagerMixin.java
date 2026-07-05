

package pryaniki.mixin;

import net.minecraft.client.render.LightmapTextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pryaniki.Initialization;
import pryaniki.modules.impl.render.FullBright;
import pryaniki.modules.impl.render.NoRender;

@Mixin(value={LightmapTextureManager.class})
public class LightmapTextureManagerMixin {
    @Redirect(method={"update"}, at=@At(value="INVOKE", target="Ljava/lang/Double;floatValue()F", ordinal=1))
    private float leet$getValue(Double instance) {
        if (Initialization.getInstance().getManager().getModuleProvider().get(FullBright.class).isState()) {
            return 200.0f;
        }
        return instance.floatValue();
    }

    @Inject(method={"getDarkness"}, at={@At(value="HEAD")}, cancellable=true)
    private void removeDarknessEffect(CallbackInfoReturnable<Float> cir) {
        NoRender noRender = NoRender.getInstance();
        if (noRender != null && noRender.isState() && noRender.modeSetting.isSelected("Darkness")) {
            cir.setReturnValue(0.0f);
        }
    }
}



