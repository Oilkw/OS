

package pryaniki.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.input.KeyboardInput;
import net.minecraft.util.PlayerInput;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import pryaniki.IMinecraft;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.InputEvent;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.aura.warp.TurnsConnection;
import pryaniki.modules.impl.combat.aura.warp.TurnsConstructor;

@Mixin(value={KeyboardInput.class})
public class KeyboardInputMixin {
    @ModifyExpressionValue(method={"tick"}, at={@At(value="NEW", target="(ZZZZZZZ)Lnet/minecraft/util/PlayerInput;")})
    private PlayerInput tickHook(PlayerInput original) {
        InputEvent event = new InputEvent(original);
        EventManager.callEvent(event);
        return this.transformInput(event.getInput());
    }

    @Unique
    private PlayerInput transformInput(PlayerInput input) {
        TurnsConnection rotationController = TurnsConnection.INSTANCE;
        Turns angle = rotationController.getCurrentAngle();
        TurnsConstructor configurable = rotationController.getCurrentRotationPlan();
        if (IMinecraft.mc.player == null || angle == null || configurable == null || !configurable.isMoveCorrection() || !configurable.isFreeCorrection()) {
            return input;
        }
        float deltaYaw = IMinecraft.mc.player.getYaw() - angle.getYaw();
        float z = KeyboardInput.getMovementMultiplier((boolean)input.forward(), (boolean)input.backward());
        float x = KeyboardInput.getMovementMultiplier((boolean)input.left(), (boolean)input.right());
        float newX = x * MathHelper.cos((double)(deltaYaw * ((float)Math.PI / 180))) - z * MathHelper.sin((double)(deltaYaw * ((float)Math.PI / 180)));
        float newZ = z * MathHelper.cos((double)(deltaYaw * ((float)Math.PI / 180))) + x * MathHelper.sin((double)(deltaYaw * ((float)Math.PI / 180)));
        int movementSideways = Math.round(newX);
        int movementForward = Math.round(newZ);
        return new PlayerInput((float)movementForward > 0.0f, (float)movementForward < 0.0f, (float)movementSideways > 0.0f, (float)movementSideways < 0.0f, input.jump(), input.sneak(), input.sprint());
    }
}




