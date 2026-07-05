package pryaniki.modules.impl.render;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import net.minecraft.util.math.MathHelper;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.CameraEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.impl.player.FreeLook;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.Instance;
import pryaniki.util.string.PlayerInteractionHelper;

@FieldDefaults(level = AccessLevel.PRIVATE)
@Getter
public class CinematicCamera extends ModuleStructure {

    public static CinematicCamera getInstance() {
        return Instance.get(CinematicCamera.class);
    }

    static final float SWITCH_ANIM_SPEED = 0.26F;
    static final float DISTANCE_SPEED = 0.13F;
    static final float ROTATION_SMOOTH = 0.28F;
    static final float CAMERA_DISTANCE = 4.1F;
    static final float SNEAK_OFFSET = 0.5F;
    static final float JUMP_MULTIPLIER = 2.0F;
    static final float ANIM_SPEED = 0.13F;

    float currentDistance;
    float prevDistance;
    float currentYaw;
    float prevYaw;
    float currentPitch;
    float prevPitch;
    float heightOffset;
    float prevHeightOffset;
    boolean switchAnimating;
    boolean wasThirdPerson;
    boolean needsInit = true;

    public CinematicCamera() {
        super("Cinematic Camera", "Плавная камера от ф5", ModuleCategory.RENDER);
    }

    @EventHandler
    public void onUpdate(TickEvent event) {
        if (mc.player == null || mc.world == null) return;

        boolean isThirdPerson = !mc.options.getPerspective().isFirstPerson();

        if (isThirdPerson && !wasThirdPerson) initCamera(true);
        if (!isThirdPerson && wasThirdPerson) {
            needsInit = true;
            switchAnimating = false;
        }

        wasThirdPerson = isThirdPerson;
        if (isThirdPerson) updateCamera();
    }

    @EventHandler
    public void onCamera(CameraEvent event) {
        if (mc.player == null || mc.world == null) return;
        if (mc.options.getPerspective().isFirstPerson()) return;

        float partialTicks = mc.getRenderTickCounter().getTickProgress(false);
        
        float interpolatedYaw = getInterpolatedYaw(partialTicks);
        float interpolatedPitch = getInterpolatedPitch(partialTicks);
        float interpolatedDistance = getInterpolatedDistance(partialTicks);
        float interpolatedHeight = getInterpolatedHeightOffset(partialTicks);

        event.setTurns(new Turns(interpolatedYaw, interpolatedPitch));
        event.setDistance(interpolatedDistance);
        

        if (Math.abs(interpolatedHeight) > 0.001f) {
            event.setCameraClip(false);
        }
    }

    private void initCamera(boolean animateSwitch) {
        if (mc.player == null) return;

        currentYaw = prevYaw = getReferenceYaw();
        currentPitch = prevPitch = getReferencePitch();
        currentDistance = prevDistance = animateSwitch ? 0.0F : CAMERA_DISTANCE;
        heightOffset = prevHeightOffset = 0.0F;
        switchAnimating = animateSwitch;
        needsInit = false;
    }

    private void updateCamera() {
        if (mc.player == null) return;
        if (needsInit) {
            initCamera(true);
            return;
        }

        prevYaw = currentYaw;
        prevPitch = currentPitch;
        prevDistance = currentDistance;
        prevHeightOffset = heightOffset;

        float rotationSpeed = ROTATION_SMOOTH;

        currentYaw += MathHelper.wrapDegrees(getReferenceYaw() - currentYaw) * rotationSpeed;
        currentPitch = MathHelper.clamp(currentPitch + (getReferencePitch() - currentPitch) * rotationSpeed, -90.0F, 90.0F);

        float distanceSpeed = switchAnimating ? SWITCH_ANIM_SPEED : DISTANCE_SPEED;
        currentDistance += (CAMERA_DISTANCE - currentDistance) * distanceSpeed;
        if (switchAnimating && Math.abs(CAMERA_DISTANCE - currentDistance) <= 0.02F) {
            currentDistance = CAMERA_DISTANCE;
            switchAnimating = false;
        }

        float targetOffset = 0.0F;
        if (mc.player.isSneaking()) {
            targetOffset = -SNEAK_OFFSET;
        }
        if (!mc.player.isOnGround()) {
            targetOffset += (float) (-mc.player.getVelocity().y * JUMP_MULTIPLIER);
        }

        heightOffset += (targetOffset - heightOffset) * ANIM_SPEED;
    }

    public float getInterpolatedYaw(float partialTicks) {
        if (mc.player == null) return 0.0F;
        return prevYaw + (currentYaw - prevYaw) * partialTicks;
    }

    public float getInterpolatedPitch(float partialTicks) {
        if (mc.player == null) return 0.0F;
        return MathHelper.clamp(prevPitch + (currentPitch - prevPitch) * partialTicks, -90.0F, 90.0F);
    }

    public float getInterpolatedDistance(float partialTicks) {
        return prevDistance + (currentDistance - prevDistance) * partialTicks;
    }

    public float getInterpolatedHeightOffset(float partialTicks) {
        return prevHeightOffset + (heightOffset - prevHeightOffset) * partialTicks;
    }

    private float getReferenceYaw() {
        if (PlayerInteractionHelper.isKey(FreeLook.freeLookSetting)) {
            FreeLook freeLook = Instance.get(FreeLook.class);
            if (freeLook != null && freeLook.getAngle() != null) {
                return freeLook.getAngle().getYaw();
            }
        }
        return mc.player != null ? mc.player.getYaw() : 0.0F;
    }

    private float getReferencePitch() {
        if (PlayerInteractionHelper.isKey(FreeLook.freeLookSetting)) {
            FreeLook freeLook = Instance.get(FreeLook.class);
            if (freeLook != null && freeLook.getAngle() != null) {
                return freeLook.getAngle().getPitch();
            }
        }
        return mc.player != null ? mc.player.getPitch() : 0.0F;
    }

    @Override
    public void activate() {
        super.activate();
        needsInit = true;
        wasThirdPerson = false;

        if (mc.player != null && !mc.options.getPerspective().isFirstPerson()) {
            initCamera(true);
            wasThirdPerson = true;
        }
    }

    @Override
    public void deactivate() {
        super.deactivate();
        needsInit = true;
        heightOffset = 0.0F;
        prevHeightOffset = 0.0F;
    }
}
