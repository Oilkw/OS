

package pryaniki.mixin;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.CameraEvent;
import pryaniki.events.impl.CameraPositionEvent;
import pryaniki.modules.impl.combat.aura.warp.Turns;

@Mixin(value={Camera.class})
public abstract class CameraMixin {
    @Shadow
    private Vec3d pos;
    @Shadow
    @Final
    private BlockPos.Mutable blockPos;
    @Shadow
    private float yaw;
    @Shadow
    private float pitch;

    @Shadow
    public abstract void setRotation(float var1, float var2);

    @Shadow
    protected abstract void moveBy(float var1, float var2, float var3);

    @Shadow
    protected abstract float clipToSpace(float var1);

    @Inject(method={"update"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/render/Camera;setPos(DDD)V", shift=At.Shift.AFTER)}, cancellable=true)
    private void updateHook(World area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickProgress, CallbackInfo ci) {
        ClientPlayerEntity player;
        CameraEvent event = new CameraEvent(false, 4.0f, new Turns(this.yaw, this.pitch));
        EventManager.callEvent(event);
        Turns angle = event.getTurns();
        if (event.isCancelled() && focusedEntity instanceof ClientPlayerEntity && !(player = (ClientPlayerEntity)focusedEntity).isSleeping() && thirdPerson) {
            float pitch = inverseView ? -angle.getPitch() : angle.getPitch();
            float yaw = angle.getYaw() - (float)(inverseView ? 180 : 0);
            float distance = event.getDistance();
            this.setRotation(yaw, pitch);
            
            float heightOffset = 0.0f;
            pryaniki.modules.impl.render.CinematicCamera cinematicCamera = pryaniki.modules.impl.render.CinematicCamera.getInstance();
            if (cinematicCamera != null && cinematicCamera.isState()) {
                heightOffset = cinematicCamera.getInterpolatedHeightOffset(tickProgress);
            }
            
            this.moveBy(event.isCameraClip() ? -distance : -this.clipToSpace(distance), heightOffset, 0.0f);
            ci.cancel();
        }
    }

    @Inject(method={"setPos"}, at={@At(value="HEAD")}, cancellable=true)
    private void posHook(double x, double y, double z, CallbackInfo ci) {
        Vec3d pos = new Vec3d(x, y, z);
        CameraPositionEvent event = new CameraPositionEvent(pos);
        EventManager.callEvent(event);
        this.pos = pos = event.getPos();
        this.blockPos.set(pos.x, pos.y, pos.z);
        ci.cancel();
    }
}




