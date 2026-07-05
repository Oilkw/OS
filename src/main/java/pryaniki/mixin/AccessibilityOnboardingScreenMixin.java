

package pryaniki.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.screens.menu.MainMenuScreen;

@Mixin(value={AccessibilityOnboardingScreen.class})
public class AccessibilityOnboardingScreenMixin {
    @Inject(method={"init"}, at={@At(value="HEAD")}, cancellable=true)
    private void onInit(CallbackInfo ci) {
        ci.cancel();
        MinecraftClient.getInstance().setScreen((Screen)new MainMenuScreen());
    }
}



