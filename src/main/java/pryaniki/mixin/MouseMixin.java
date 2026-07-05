

package pryaniki.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.MouseInput;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.FovEvent;
import pryaniki.events.impl.HotBarScrollEvent;
import pryaniki.events.impl.KeyEvent;
import pryaniki.events.impl.MouseButtonEvent;
import pryaniki.events.impl.MouseRotationEvent;
import pryaniki.screens.clickgui.ClickGui;

@Mixin(value={Mouse.class})
public abstract class MouseMixin {
    @Final
    @Shadow
    private MinecraftClient client;
    @Shadow
    private boolean cursorLocked;
    @Shadow
    private double x;
    @Shadow
    private double y;
    @Shadow
    private double cursorDeltaX;
    @Shadow
    private double cursorDeltaY;
    @Shadow
    private boolean hasResolutionChanged;

    @Inject(method={"onMouseButton"}, at={@At(value="HEAD")})
    public void onMouseButtonHook(long window, MouseInput input, int action, CallbackInfo ci) {
        if (window == this.client.getWindow().getHandle()) {
            int buttonCode = input.button();
            if (buttonCode >= 0) {
                System.out.println("[MouseMixin] Button=" + buttonCode + ", action=" + action);
                EventManager.callEvent(new MouseButtonEvent(window, buttonCode, action));
                EventManager.callEvent(new KeyEvent(this.client.currentScreen, InputUtil.Type.MOUSE, buttonCode, action));
            } else {
                System.out.println("[MouseMixin] Invalid button code: " + buttonCode + ", action=" + action);
            }
        }
    }

    @Inject(method={"onMouseScroll"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/network/ClientPlayerEntity;getInventory()Lnet/minecraft/entity/player/PlayerInventory;")}, cancellable=true)
    public void onMouseScrollHook(long window, double horizontal, double vertical, CallbackInfo ci) {
        HotBarScrollEvent event = new HotBarScrollEvent(horizontal, vertical);
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method={"lockCursor"}, at={@At(value="HEAD")}, cancellable=true)
    private void onLockCursor(CallbackInfo ci) {
        ClickGui clickGui;
        Screen screen = this.client.currentScreen;
        if (screen instanceof ClickGui && (clickGui = (ClickGui)screen).isClosing()) {
            this.cursorLocked = true;
            this.cursorDeltaX = 0.0;
            this.cursorDeltaY = 0.0;
            this.x = (double)this.client.getWindow().getWidth() / 2.0;
            this.y = (double)this.client.getWindow().getHeight() / 2.0;
            this.hasResolutionChanged = true;
            ci.cancel();
        }
    }

    @Inject(method={"updateMouse"}, at={@At(value="HEAD")})
    private void onUpdateMouse(double timeDelta, CallbackInfo ci) {
        FovEvent event = new FovEvent();
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            double slowdown = (double)event.getFov() / (double)((Integer)this.client.options.getFov().getValue()).intValue();
            this.cursorDeltaX *= slowdown;
            this.cursorDeltaY *= slowdown;
        }
    }

    @WrapWithCondition(method={"updateMouse"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/network/ClientPlayerEntity;changeLookDirection(DD)V")}, require=1, allow=1)
    private boolean modifyMouseRotationInput(ClientPlayerEntity instance, double cursorDeltaX, double cursorDeltaY) {
        MouseRotationEvent event = new MouseRotationEvent((float)cursorDeltaX, (float)cursorDeltaY);
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            return false;
        }
        instance.changeLookDirection((double)event.getCursorDeltaX(), (double)event.getCursorDeltaY());
        return false;
    }

    @Inject(method={"tick"}, at={@At(value="HEAD")})
    private void onTick(CallbackInfo ci) {
        ClickGui clickGui;
        Screen screen = this.client.currentScreen;
        if (screen instanceof ClickGui && (clickGui = (ClickGui)screen).isClosing() && !this.cursorLocked) {
            this.cursorLocked = true;
            this.cursorDeltaX = 0.0;
            this.cursorDeltaY = 0.0;
            this.hasResolutionChanged = true;
        }
    }
}





