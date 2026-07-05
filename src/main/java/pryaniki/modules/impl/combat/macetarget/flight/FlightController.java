

package pryaniki.modules.impl.combat.macetarget.flight;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.combat.macetarget.prediction.TargetPredictor;
import pryaniki.modules.impl.combat.macetarget.state.MaceState;

public class FlightController {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private final TargetPredictor predictor;
    private boolean predictionEnabled = false;
    private float height = 30.0f;

    public FlightController(TargetPredictor predictor) {
        this.predictor = predictor;
    }

    public void setPredictionEnabled(boolean enabled) {
        this.predictionEnabled = enabled;
    }

    public void setHeight(float height) {
        this.height = height;
    }

    public Vec3d getTargetPosition(LivingEntity target, MaceState.Stage stage) {
        if (target == null) {
            return Vec3d.ZERO;
        }
        if (this.predictionEnabled && this.predictor.isMoving()) {
            return this.predictor.getPredictedPosition(target, stage);
        }
        return target.getEyePos();
    }

    public Turns calculateAngle(LivingEntity target, MaceState.Stage stage) {
        if (target == null || FlightController.mc.player == null) {
            return MathAngle.cameraAngle();
        }
        Vec3d targetPos = this.getTargetPosition(target, stage);
        switch (stage) {
            case FLYING_UP: {
                Vec3d flyTarget = targetPos.add(0.0, (double)this.height, 0.0);
                return MathAngle.fromVec3d(flyTarget.subtract(FlightController.mc.player.getEyePos()));
            }
            case TARGETTING: 
            case ATTACKING: {
                return MathAngle.fromVec3d(targetPos.subtract(FlightController.mc.player.getEyePos()));
            }
        }
        return MathAngle.cameraAngle();
    }

    public TargetPredictor getPredictor() {
        return this.predictor;
    }

    public boolean isPredictionEnabled() {
        return this.predictionEnabled;
    }

    public float getHeight() {
        return this.height;
    }
}


