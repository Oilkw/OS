

package pryaniki.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.session.Session;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pryaniki.IMinecraft;
import pryaniki.Initialization;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.GameLeftEvent;
import pryaniki.events.impl.HotBarUpdateEvent;
import pryaniki.events.impl.SetScreenEvent;
import pryaniki.modules.impl.combat.NoInteract;
import pryaniki.modules.impl.render.Hud;
import pryaniki.screens.clickgui.ClickGui;
import pryaniki.screens.menu.MainMenuScreen;
import pryaniki.util.config.ConfigSystem;
import pryaniki.util.render.font.FontRenderer;
import pryaniki.util.session.SessionChanger;
import pryaniki.util.window.WindowStyle;

@Mixin(value={MinecraftClient.class})
public abstract class MinecraftClientMixin {
    @Shadow
    @Nullable
    public ClientPlayerEntity player;
    @Shadow
    @Nullable
    public ClientPlayerInteractionManager interactionManager;
    @Shadow
    @Final
    public GameRenderer gameRenderer;
    @Shadow
    public ClientWorld world;
    private static boolean fontsInitialized = false;
    @Shadow
    @Mutable
    private Session session;

    private void setSession(Session newSession) {
        this.session = newSession;
    }

    @Inject(method={"<init>"}, at={@At(value="TAIL")})
    private void onInit(CallbackInfo ci) {
        new Initialization().init();
        SessionChanger.setSessionSetter(this::setSession);
    }

    @Inject(method={"stop"}, at={@At(value="HEAD")})
    private void onStop(CallbackInfo ci) {
        ConfigSystem configSystem = ConfigSystem.getInstance();
        if (configSystem != null) {
            configSystem.shutdown();
        }
    }

    @Inject(method={"setScreen"}, at={@At(value="HEAD")})
    private void onSetScreen(Screen screen, CallbackInfo ci) {
        if (!fontsInitialized && screen != null) {
            try {
                FontRenderer fontRenderer = Initialization.getInstance().getManager().getRenderCore().getFontRenderer();
                if (fontRenderer != null && !fontRenderer.isInitialized()) {
                    fontRenderer.initialize();
                    fontsInitialized = true;
                }
            }
            catch (Exception exception) {
                
            }
        }
    }

    @Inject(method={"setScreen"}, at={@At(value="HEAD")}, cancellable=true)
    private void redirectTitleScreen(Screen screen, CallbackInfo ci) {
        if (screen instanceof TitleScreen && !(screen instanceof MainMenuScreen)) {
            ci.cancel();
            ((MinecraftClient)(Object)this).setScreen((Screen)new MainMenuScreen());
        }
    }

    @Inject(method={"disconnect"}, at={@At(value="HEAD")})
    private void onDisconnect(Text reason, CallbackInfo info) {
        if (this.world != null) {
            EventManager.callEvent(GameLeftEvent.get());
        }
    }

    @Inject(method={"tick"}, at={@At(value="HEAD")})
    private void onTick(CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) {
            return;
        }
        Hud hud = Hud.getInstance();
        if (hud != null && hud.isState() && Initialization.getInstance() != null && Initialization.getInstance().getManager() != null && Initialization.getInstance().getManager().getHudManager() != null) {
            Initialization.getInstance().getManager().getHudManager().tick();
        }
    }

    @Inject(method={"setScreen"}, at={@At(value="HEAD")}, cancellable=true)
    public void setScreenHook(Screen screen, CallbackInfo ci) {
        ClickGui clickGui;
        MinecraftClient client = (MinecraftClient)(Object)this;
        Screen screen2 = client.currentScreen;
        if (screen2 instanceof ClickGui && (clickGui = (ClickGui)screen2).isClosing() && screen == null) {
            ci.cancel();
            return;
        }
        SetScreenEvent event = new SetScreenEvent(screen);
        EventManager.callEvent(event);
        Initialization instance = Initialization.getInstance();
        Screen eventScreen = event.getScreen();
        if (screen != eventScreen) {
            IMinecraft.mc.setScreen(eventScreen);
            ci.cancel();
        }
    }

    @Inject(method={"handleInputEvents"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/network/ClientPlayerEntity;getInventory()Lnet/minecraft/entity/player/PlayerInventory;")}, cancellable=true)
    public void handleInputEventsHook(CallbackInfo ci) {
        HotBarUpdateEvent event = new HotBarUpdateEvent();
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method={"doItemUse"}, at={@At(value="INVOKE", target="Lnet/minecraft/util/Hand;values()[Lnet/minecraft/util/Hand;")}, cancellable=true)
    public void doItemUseHook(CallbackInfo ci) {
        if (NoInteract.getInstance().isState()) {
            for (Hand hand : Hand.values()) {
                ActionResult.Success success;
                ActionResult result;
                if (this.player.getStackInHand(hand).isEmpty() || !(result = this.interactionManager.interactItem((PlayerEntity)this.player, hand)).isAccepted()) continue;
                if (result instanceof ActionResult.Success && (success = (ActionResult.Success)result).swingSource().equals((Object)ActionResult.SwingSource.CLIENT)) {
                    this.gameRenderer.firstPersonRenderer.resetEquipProgress(hand);
                    this.player.swingHand(hand);
                }
                ci.cancel();
            }
        }
    }

    @Inject(method={"onResolutionChanged"}, at={@At(value="TAIL")})
    private void applyDarkMode(CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        WindowStyle.setDarkMode(client.getWindow().getHandle());
    }

    @Inject(method={"shouldBlockMessages"}, at={@At(value="HEAD")}, cancellable=true)
    private void disableSocialBlocklistCheck(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}




