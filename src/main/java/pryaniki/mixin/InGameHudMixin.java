

package pryaniki.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.IMinecraft;
import pryaniki.Initialization;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.DrawEvent;
import pryaniki.modules.impl.render.Hud;
import pryaniki.modules.impl.render.NoRender;
import pryaniki.screens.clickgui.ClickGui;
import pryaniki.util.render.Render2D;

@Mixin(value={InGameHud.class})
public abstract class InGameHudMixin
implements IMinecraft {
    @Shadow
    @Final
    private MinecraftClient client;



    @Inject(method={"renderNauseaOverlay"}, at={@At(value="HEAD")}, cancellable=true)
    private void onRenderNauseaOverlay(DrawContext context, float nauseaStrength, CallbackInfo ci) {
        NoRender noRender = NoRender.getInstance();
        if (noRender != null && noRender.isState() && noRender.modeSetting.isSelected("Nausea")) {
            ci.cancel();
        }
    }

    @Inject(method={"renderScoreboardSidebar"}, at={@At(value="HEAD")}, cancellable=true)
    private void onRenderScoreboard(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        NoRender noRender = NoRender.getInstance();
        if (noRender != null && noRender.isState() && noRender.modeSetting.isSelected("Scoreboard")) {
            ci.cancel();
        }
    }

    @Inject(method={"renderBossBarHud"}, at={@At(value="HEAD")}, cancellable=true)
    private void onRenderBossBar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        NoRender noRender = NoRender.getInstance();
        if (noRender != null && noRender.isState() && noRender.modeSetting.isSelected("BossBar")) {
            ci.cancel();
        }
    }

    @Inject(method={"render"}, at={@At(value="TAIL")})
    public void onRenderCustomHud(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
        if (this.client.options.hudHidden) {
            return;
        }
        if (this.client.world == null || this.client.player == null) {
            return;
        }
        if (this.client.getOverlay() != null) {
            return;
        }
        Screen screen = this.client.currentScreen;
        if (this.isLoadingScreen(screen)) {
            return;
        }

        if (!this.shouldRenderHud(screen)) {
            return;
        }
        Render2D.beginOverlay();
        context.getMatrices().pushMatrix();
        DrawEvent event = new DrawEvent(context, null, tickCounter.getTickProgress(false));
        EventManager.callEvent(event);
        context.getMatrices().popMatrix();
        int mouseX = (int)this.client.mouse.getScaledX(this.client.getWindow());
        int mouseY = (int)this.client.mouse.getScaledY(this.client.getWindow());
        float tickDelta = tickCounter.getTickProgress(false);
        Hud hud = Hud.getInstance();
        if (hud != null && hud.isState() && Initialization.getInstance() != null && Initialization.getInstance().getManager() != null && Initialization.getInstance().getManager().getHudManager() != null) {
            Initialization.getInstance().getManager().getHudManager().render(context, tickDelta, mouseX, mouseY);
        }
        Render2D.endOverlay();
    }

    @Unique
    private boolean shouldRenderHud(Screen screen) {
        if (screen == null) {
            return true;
        }
        if (screen instanceof ClickGui) {
            return false;
        }
        return !this.isLoadingScreen(screen);
    }

    @Unique
    private boolean isLoadingScreen(Screen screen) {
        if (screen == null) {
            return false;
        }
        String className = screen.getClass().getSimpleName().toLowerCase();
        String fullName = screen.getClass().getName().toLowerCase();
        if (className.contains("loading")) {
            return true;
        }
        if (className.contains("progress")) {
            return true;
        }
        if (className.contains("connecting")) {
            return true;
        }
        if (className.contains("downloading")) {
            return true;
        }
        if (className.contains("terrain")) {
            return true;
        }
        if (className.contains("generating")) {
            return true;
        }
        if (className.contains("saving")) {
            return true;
        }
        if (className.contains("reload")) {
            return true;
        }
        if (className.contains("resource")) {
            return true;
        }
        if (className.contains("pack")) {
            return true;
        }
        return fullName.contains("mojang");
    }
}




