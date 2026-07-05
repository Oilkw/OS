

package pryaniki.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pryaniki.IMinecraft;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.PlayerTravelEvent;
import pryaniki.events.impl.PushEvent;
import pryaniki.events.impl.SwimmingEvent;
import pryaniki.modules.impl.combat.PacketCriticals;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;

@Mixin(value={PlayerEntity.class})
public abstract class PlayerEntityMixin
implements IMinecraft {
    @Inject(method={"isPushedByFluids"}, at={@At(value="HEAD")}, cancellable=true)
    public void isPushedByFluids(CallbackInfoReturnable<Boolean> cir) {
        PushEvent event = new PushEvent(PushEvent.Type.WATER);
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            cir.setReturnValue(false);
        }
    }

    @Redirect(
        method = {"attack"},
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;getAttackCooldownProgress(F)F")
    )
    private float redirectAttackCooldown(PlayerEntity self, float baseTime) {
        PacketCriticals pc = PacketCriticals.getInstance();
        if (self == MinecraftClient.getInstance().player && pc != null && pc.isState()) {
            return 1.0f;
        }
        return self.getAttackCooldownProgress(baseTime);
    }

    @Redirect(
        method = {"attack"},
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;isCriticalHit(Lnet/minecraft/entity/Entity;)Z")
    )
    private boolean redirectIsCriticalHit(PlayerEntity self, net.minecraft.entity.Entity target) {
        if (self == MinecraftClient.getInstance().player) {
            PacketCriticals pc = PacketCriticals.getInstance();
            if (pc != null && pc.isState()) {
                return true;
            }
        }
        return self.fallDistance > 0.0F && !self.isOnGround() && !self.isClimbing()
                && !self.isTouchingWater() && !self.hasVehicle()
                && (target instanceof net.minecraft.entity.LivingEntity)
                && !self.isSprinting();
    }

    @ModifyExpressionValue(method={"knockbackTarget"}, at={@At(value="INVOKE", target="Lnet/minecraft/entity/player/PlayerEntity;getYaw()F")})
    private float hookKnockbackRotation(float original) {
        if ((Object)this == PlayerEntityMixin.mc.player && TurnsConnection.INSTANCE.getMoveRotation() != null) {
            return TurnsConnection.INSTANCE.getMoveRotation().getYaw();
        }
        return original;
    }

    @ModifyExpressionValue(method={"doSweepingAttack"}, at={@At(value="INVOKE", target="Lnet/minecraft/entity/player/PlayerEntity;getYaw()F")})
    private float hookSweepRotation(float original) {
        if ((Object)this == PlayerEntityMixin.mc.player && TurnsConnection.INSTANCE.getMoveRotation() != null) {
            return TurnsConnection.INSTANCE.getMoveRotation().getYaw();
        }
        return original;
    }

    @Inject(method={"travel"}, at={@At(value="HEAD")}, cancellable=true)
    private void onTravelPre(Vec3d movementInput, CallbackInfo ci) {
        if (PlayerEntityMixin.mc.player == null) {
            return;
        }
        PlayerTravelEvent event = new PlayerTravelEvent(movementInput, true);
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @ModifyExpressionValue(method={"travel"}, at={@At(value="INVOKE", target="Lnet/minecraft/entity/player/PlayerEntity;getRotationVector()Lnet/minecraft/util/math/Vec3d;")})
    public Vec3d travelHook(Vec3d vec3d) {
        SwimmingEvent event = new SwimmingEvent(vec3d);
        EventManager.callEvent(event);
        return event.getVector();
    }

    @Inject(method={"travel"}, at={@At(value="RETURN")})
    private void onTravelPost(Vec3d movementInput, CallbackInfo ci) {
        if (PlayerEntityMixin.mc.player == null) {
            return;
        }
        PlayerTravelEvent event = new PlayerTravelEvent(movementInput, false);
        EventManager.callEvent(event);
    }
}




