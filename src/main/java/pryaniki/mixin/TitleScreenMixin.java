

package pryaniki.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.screens.menu.MainMenuScreen;

@Mixin(value={TitleScreen.class})
public class TitleScreenMixin {
    @Unique
    private static boolean redirected = false;

    @Inject(method={"init"}, at={@At(value="HEAD")}, cancellable=true)
    private void onInit(CallbackInfo ci) {
        if (!redirected) {
            redirected = true;
            ci.cancel();
            MinecraftClient.getInstance().setScreen((Screen)new MainMenuScreen());
        }
    }
}



