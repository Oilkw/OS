

package pryaniki.mixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.KeyEvent;
import pryaniki.screens.clickgui.ClickGui;
import pryaniki.util.config.impl.bind.BindConfig;

@Mixin(value={Keyboard.class})
public class KeyboardMixin {
    @Final
    @Shadow
    private MinecraftClient client;

    @Inject(method={"onKey"}, at={@At(value="HEAD")})
    private void onKey(long window, int action, KeyInput input, CallbackInfo ci) {
        if (input.key() != -1 && window == this.client.getWindow().getHandle()) {
            if (action == 0 && input.key() == BindConfig.getInstance().getBindKey() && this.canOpenClickGui()) {
                ClickGui.INSTANCE.openGui();
            }
            EventManager.callEvent(new KeyEvent(this.client.currentScreen, InputUtil.Type.KEYSYM, input.key(), action));
        }
    }

    private boolean canOpenClickGui() {
        if (this.client.world == null || this.client.player == null) {
            return false;
        }
        return this.client.currentScreen == null;
    }
}




