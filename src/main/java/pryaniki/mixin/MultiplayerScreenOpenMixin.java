

package pryaniki.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.mixin.IScreen;
import pryaniki.util.config.impl.proxy.ProxyConfig;
import pryaniki.util.proxy.GuiProxy;
import pryaniki.util.proxy.ProxyServer;

@Mixin(value={MultiplayerScreen.class})
public class MultiplayerScreenOpenMixin {
    @Inject(method={"init"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/gui/screen/multiplayer/MultiplayerScreen;updateButtonActivationStates()V")})
    public void multiplayerGuiOpen(CallbackInfo ci) {
        MultiplayerScreen ms = (MultiplayerScreen)(Object)this;
        MinecraftClient client = MinecraftClient.getInstance();
        ProxyConfig config = ProxyConfig.getInstance();
        String buttonText = config.isProxyEnabled() && !config.getDefaultProxy().isEmpty() ? "§aПрокси: Активен" : "§7Proxy";
        ProxyServer.proxyMenuButton = ButtonWidget.builder((Text)Text.literal((String)buttonText), buttonWidget -> MinecraftClient.getInstance().setScreen((Screen)new GuiProxy((Screen)ms))).dimensions(5, 5, 100, 20).build();
        IScreen si = (IScreen)ms;
        si.getDrawables().add((Drawable)ProxyServer.proxyMenuButton);
        si.getSelectables().add((Selectable)ProxyServer.proxyMenuButton);
        si.getChildren().add((Element)ProxyServer.proxyMenuButton);
    }
}




