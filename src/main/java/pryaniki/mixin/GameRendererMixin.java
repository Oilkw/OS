

package pryaniki.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.Initialization;
import pryaniki.client.draggables.Drag;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.AspectRatioEvent;
import pryaniki.events.impl.FovEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.impl.player.NoEntityTrace;
import pryaniki.modules.impl.render.Hud;
import pryaniki.modules.impl.render.NoRender;
import pryaniki.screens.clickgui.ClickGui;
import pryaniki.util.render.Render3D;

@Mixin(value={GameRenderer.class})
public abstract class GameRendererMixin {
    @Shadow
    @Final
    private MinecraftClient client;
    @Shadow
    @Final
    private Camera camera;
    @Shadow
    @Final
    GuiRenderState guiState;
    @Shadow
    @Final
    private GuiRenderer guiRenderer;
    @Shadow
    @Final
    private FogRenderer fogRenderer;
    @Unique
    private final MatrixStack matrices = new MatrixStack();

    @Shadow
    protected abstract void bobView(MatrixStack var1, float var2);

    @Shadow
    protected abstract void tiltViewWhenHurt(MatrixStack var1, float var2);

    @Shadow
    public abstract float getFov(Camera var1, float var2, boolean var3);

    @Inject(method={"close"}, at={@At(value="RETURN")})
    private void onClose(CallbackInfo ci) {
        if (Initialization.getInstance() != null && Initialization.getInstance().getManager() != null && Initialization.getInstance().getManager().getRenderCore() != null) {
            Initialization.getInstance().getManager().getRenderCore().close();
        }
    }

    @ModifyExpressionValue(method={"getFov"}, at={@At(value="INVOKE", target="Ljava/lang/Integer;intValue()I", remap=false)})
    private int hookGetFov(int original) {
        FovEvent event = new FovEvent();
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            return event.getFov();
        }
        return original;
    }

    @ModifyArg(method={"getBasicProjectionMatrix"}, at=@At(value="INVOKE", target="Lorg/joml/Matrix4f;perspective(FFFF)Lorg/joml/Matrix4f;"), index=1)
    private float hookAspectRatio(float originalAspect) {
        AspectRatioEvent event = new AspectRatioEvent();
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            return event.getRatio();
        }
        return originalAspect;
    }

    @Inject(method={"updateCrosshairTarget"}, at={@At(value="HEAD")}, cancellable=true)
    private void updateCrosshairTargetHook(float tickProgress, CallbackInfo ci) {
        Entity entity;
        NoEntityTrace noEntityTrace = NoEntityTrace.getInstance();
        if (noEntityTrace != null && noEntityTrace.shouldIgnoreEntityTrace() && (entity = this.client.getCameraEntity()) != null && this.client.world != null && this.client.player != null) {
            double range = Math.max(this.client.player.getBlockInteractionRange(), this.client.player.getEntityInteractionRange());
            this.client.crosshairTarget = entity.raycast(range, tickProgress, false);
            this.client.targetedEntity = null;
            ci.cancel();
        }
    }

    @Inject(method={"renderWorld"}, at={@At(value="INVOKE_STRING", target="Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V", args={"ldc=hand"})})
    public void hookWorldRender(RenderTickCounter tickCounter, CallbackInfo ci, @Local(ordinal=0) Matrix4f projection, @Local(ordinal=1) Matrix4f view, @Local(ordinal=0) float tickDelta, @Local MatrixStack matrixStack) {
        if (this.client.world == null || this.client.player == null) {
            return;
        }
        MatrixStack worldSpaceStack = new MatrixStack();
        worldSpaceStack.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(this.camera.getPitch()));
        worldSpaceStack.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees(this.camera.getYaw() + 180.0f));
        Render3D.lastProjMat.set((Matrix4fc)this.client.gameRenderer.getBasicProjectionMatrix(this.getFov(this.camera, tickDelta, true)));
        Render3D.lastModMat.set((Matrix4fc)RenderSystem.getModelViewMatrix());
        Render3D.lastWorldSpaceMatrix.set((Matrix4fc)worldSpaceStack.peek().getPositionMatrix());
        Render3D.setLastWorldSpaceEntry(matrixStack.peek());
        Render3D.setLastTickDelta(tickDelta);
        Render3D.setLastCameraPos(this.camera.getCameraPos());
        Render3D.setLastCameraRotation(new Quaternionf((Quaternionfc)this.camera.getRotation()));
        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix().mul((Matrix4fc)view);
        this.matrices.push();
        this.tiltViewWhenHurt(this.matrices, this.camera.getLastTickProgress());
        if (((Boolean)this.client.options.getBobView().getValue()).booleanValue()) {
            this.bobView(this.matrices, this.camera.getLastTickProgress());
        }
        modelViewStack.mul((Matrix4fc)this.matrices.peek().getPositionMatrix().invert(new Matrix4f()));
        this.matrices.pop();
        WorldRenderEvent event = new WorldRenderEvent(matrixStack, tickDelta);
        EventManager.callEvent(event);
        Render3D.onWorldRender(event);
        modelViewStack.popMatrix();
    }

    @Inject(method={"tiltViewWhenHurt"}, at={@At(value="HEAD")}, cancellable=true)
    private void onTiltViewWhenHurt(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
        NoRender noRender = NoRender.getInstance();
        if (noRender != null && noRender.isState() && noRender.modeSetting.isSelected("Damage")) {
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method={"renderWorld"}, at={@At(value="INVOKE", target="Ljava/lang/Math;max(FF)F", ordinal=0)})
    private float onNauseaDistortion(float original) {
        NoRender noRender = NoRender.getInstance();
        if (noRender != null && noRender.isState() && noRender.modeSetting.isSelected("Nausea")) {
            return 0.0f;
        }
        return original;
    }

    @Inject(method={"render"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", shift=At.Shift.AFTER)})
    private void afterGuiRender(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
        Screen screen;
        if (this.client.world == null || this.client.player == null) {
            return;
        }
        if (this.isLoadingScreen(this.client.currentScreen)) {
            return;
        }
        if (this.client.getOverlay() != null) {
            return;
        }
        if (!this.shouldRenderOnTop(this.client.currentScreen)) {
            return;
        }
        this.guiState.clear();
        int mouseX = (int)this.client.mouse.getScaledX(this.client.getWindow());
        int mouseY = (int)this.client.mouse.getScaledY(this.client.getWindow());
        float tickDelta = tickCounter.getTickProgress(false);
        DrawContext context = new DrawContext(this.client, this.guiState, mouseX, mouseY);
        Hud hud = Hud.getInstance();
        if (hud != null && hud.isState()) {
            boolean isChatScreen = this.client.currentScreen instanceof ChatScreen;
            Drag.onDraw(context, mouseX, mouseY, tickDelta, isChatScreen);
        }
        if ((screen = this.client.currentScreen) instanceof ClickGui) {
            ClickGui clickGui = (ClickGui)screen;
            clickGui.renderOverlay(context, tickCounter);
        }
        this.guiRenderer.render(this.fogRenderer.getFogBuffer(FogRenderer.FogType.NONE));
    }

    @Unique
    private boolean shouldRenderOnTop(Screen screen) {
        if (screen == null) {
            return true;
        }
        if (screen instanceof ClickGui) {
            return true;
        }
        return screen instanceof ChatScreen;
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





