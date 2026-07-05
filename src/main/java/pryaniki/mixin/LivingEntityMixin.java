

package pryaniki.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.lang.reflect.Method;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffectUtil;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.JumpEvent;
import pryaniki.events.impl.PushEvent;
import pryaniki.events.impl.SwingDurationEvent;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.impl.combat.aura.warp.TurnsConstructor;

@Mixin(value={LivingEntity.class})
public abstract class LivingEntityMixin {
    @Shadow
    public float bodyYaw;
    @Unique
    private static boolean baritoneChecked = false;
    @Unique
    private static boolean baritoneAvailable = false;
    @Unique
    private static Method getProviderMethod;
    @Unique
    private static Method getPrimaryBaritoneMethod;
    @Unique
    private static Method getPathingBehaviorMethod;
    @Unique
    private static Method isPathingMethod;

    @Shadow
    public abstract boolean hasStatusEffect(RegistryEntry<StatusEffect> var1);

    @Shadow
    @Nullable
    public abstract StatusEffectInstance getStatusEffect(RegistryEntry<StatusEffect> var1);

    @Shadow
    public abstract boolean isInSwimmingPose();

    @Shadow
    protected abstract double getEffectiveGravity();

    @Unique
    private boolean isBaritonePathing() {
        try {
            if (!baritoneChecked) {
                baritoneChecked = true;
                try {
                    Class<?> apiClass = Class.forName("baritone.api.BaritoneAPI");
                    getProviderMethod = apiClass.getMethod("getProvider", new Class[0]);
                    Class<?> providerClass = Class.forName("baritone.api.IBaritoneProvider");
                    getPrimaryBaritoneMethod = providerClass.getMethod("getPrimaryBaritone", new Class[0]);
                    Class<?> baritoneClass = Class.forName("baritone.api.IBaritone");
                    getPathingBehaviorMethod = baritoneClass.getMethod("getPathingBehavior", new Class[0]);
                    Class<?> pathingClass = Class.forName("baritone.api.behavior.IPathingBehavior");
                    isPathingMethod = pathingClass.getMethod("isPathing", new Class[0]);
                    baritoneAvailable = true;
                }
                catch (ClassNotFoundException | NoSuchMethodException e) {
                    baritoneAvailable = false;
                }
            }
            if (!baritoneAvailable) {
                return false;
            }
            Object provider = getProviderMethod.invoke(null, new Object[0]);
            if (provider == null) {
                return false;
            }
            Object baritone = getPrimaryBaritoneMethod.invoke(provider, new Object[0]);
            if (baritone == null) {
                return false;
            }
            Object pathingBehavior = getPathingBehaviorMethod.invoke(baritone, new Object[0]);
            if (pathingBehavior == null) {
                return false;
            }
            Object result = isPathingMethod.invoke(pathingBehavior, new Object[0]);
            return Boolean.TRUE.equals(result);
        }
        catch (Exception e) {
            return false;
        }
    }

    @Unique
    private boolean shouldApplypryanikiMoveCorrection() {
        TurnsConnection rotationManager = TurnsConnection.INSTANCE;
        Turns rotation = rotationManager.getRotation();
        TurnsConstructor configurable = rotationManager.getCurrentRotationPlan();
        return rotation != null && configurable != null && configurable.isMoveCorrection();
    }

    @Inject(method={"isPushable"}, at={@At(value="HEAD")}, cancellable=true)
    public void isPushable(CallbackInfoReturnable<Boolean> infoReturnable) {
        PushEvent event = new PushEvent(PushEvent.Type.COLLISION);
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            infoReturnable.setReturnValue(false);
        }
    }

    @ModifyExpressionValue(method={"jump"}, at={@At(value="NEW", target="(DDD)Lnet/minecraft/util/math/Vec3d;")})
    private Vec3d hookFixRotation(Vec3d original) {
        if ((Object)this != MinecraftClient.getInstance().player) {
            return original;
        }
        if (this.isBaritonePathing()) {
            return original;
        }
        if (!this.shouldApplypryanikiMoveCorrection()) {
            return original;
        }
        float yaw = TurnsConnection.INSTANCE.getMoveRotation().getYaw() * ((float)Math.PI / 180);
        return new Vec3d((double)(-MathHelper.sin((double)yaw) * 0.2f), 0.0, (double)(MathHelper.cos((double)yaw) * 0.2f));
    }

    @Inject(method={"jump"}, at={@At(value="HEAD")}, cancellable=true)
    private void jump(CallbackInfo info) {
        if ((Object)this instanceof ClientPlayerEntity player) {
            if (this.isBaritonePathing()) {
                return;
            }
            JumpEvent event = new JumpEvent((PlayerEntity)player);
            EventManager.callEvent(event);
            if (event.isCancelled()) {
                info.cancel();
            }
        }
    }

    @Inject(method={"getHandSwingDuration"}, at={@At(value="HEAD")}, cancellable=true)
    private void swingProgressHook(CallbackInfoReturnable<Integer> cir) {
        if ((Object)this != MinecraftClient.getInstance().player) {
            return;
        }
        SwingDurationEvent event = new SwingDurationEvent();
        EventManager.callEvent(event);
        if (event.isCancelled()) {
            float animation = event.getAnimation();
            LivingEntity self = (LivingEntity)(Object)this;
            animation = StatusEffectUtil.hasHaste((LivingEntity)self) ? (animation *= (float)(6 - (1 + StatusEffectUtil.getHasteAmplifier((LivingEntity)self)))) : (animation *= (float)(this.hasStatusEffect((RegistryEntry<StatusEffect>)StatusEffects.MINING_FATIGUE) ? 6 + (1 + this.getStatusEffect((RegistryEntry<StatusEffect>)StatusEffects.MINING_FATIGUE).getAmplifier()) * 2 : 6));
            cir.setReturnValue((int)animation);
        }
    }
}






