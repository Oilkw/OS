

package pryaniki.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pryaniki.IMinecraft;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.BoundingBoxControlEvent;
import pryaniki.events.impl.PlayerVelocityStrafeEvent;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;

@Mixin(value={Entity.class})
public abstract class EntityMixin
implements IMinecraft {
    @Shadow
    private Box boundingBox;
    @Shadow
    public float yaw;
    @Unique
    private boolean client$local;
    @Unique
    private final MinecraftClient client = MinecraftClient.getInstance();

    @Inject(method={"<init>"}, at={@At(value="TAIL")})
    private void onInit(EntityType<?> type, World world, CallbackInfo ci) {
        this.client$local = (Object)this instanceof ClientPlayerEntity;
    }

    @Inject(method={"getBoundingBox"}, at={@At(value="HEAD")}, cancellable=true)
    public final void getBoundingBox(CallbackInfoReturnable<Box> cir) {
        BoundingBoxControlEvent event = new BoundingBoxControlEvent(this.boundingBox, (Entity)(Object)this);
        EventManager.callEvent(event);
        cir.setReturnValue(event.getBox());
    }

    @Redirect(method={"updateVelocity"}, at=@At(value="INVOKE", target="Lnet/minecraft/entity/Entity;movementInputToVelocity(Lnet/minecraft/util/math/Vec3d;FF)Lnet/minecraft/util/math/Vec3d;"))
    public Vec3d hookVelocity(Vec3d movementInput, float speed, float yaw) {
        if ((Object)this == EntityMixin.mc.player) {
            float reportYaw = TurnsConnection.INSTANCE.getRotation().getYaw();
            if (Float.isNaN(reportYaw)) {
                System.err.println("EntityMixin: TurnsConnection" + yaw);
                reportYaw = yaw;
            }
            PlayerVelocityStrafeEvent event = new PlayerVelocityStrafeEvent(movementInput, speed, reportYaw, Entity.movementInputToVelocity((Vec3d)movementInput, (float)speed, (float)reportYaw));
            EventManager.callEvent(event);
            return event.getVelocity();
        }
        return Entity.movementInputToVelocity((Vec3d)movementInput, (float)speed, (float)yaw);
    }

    @ModifyVariable(method={"getRotationVector"}, at=@At(value="HEAD"), ordinal=0, argsOnly=true)
    private float modifyPitch(float pitch) {
        if ((Object)this instanceof ClientPlayerEntity && TurnsConnection.INSTANCE.getCurrentAngle() != null) {
            return TurnsConnection.INSTANCE.getCurrentAngle().getPitch();
        }
        return pitch;
    }
}





