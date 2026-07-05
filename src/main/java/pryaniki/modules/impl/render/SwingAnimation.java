

package pryaniki.modules.impl.render;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.joml.Quaternionfc;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.HandAnimationEvent;
import pryaniki.events.impl.SwingDurationEvent;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;

public class SwingAnimation
extends ModuleStructure {
    private final SelectSetting swingType = new SelectSetting("Тип взмаха", "Выберите тип взмаха").value("Chop", "Swipe", "Down", "Smooth", "Smooth 2", "Power", "Feast", "Twist", "Jelly", "Default");
    private final SliderSettings hitStrengthSetting = new SliderSettings("Сила взмаха", "Сила анимации взмаха").range(0.1f, 3.0f).setValue(1.0f);
    private final SliderSettings swingSpeedSetting = new SliderSettings("Длительность взмаха", "Длительность анимации удара").range(0.1f, 4.0f).setValue(1.0f);
    private final BooleanSetting onlySwing = new BooleanSetting("Только при взмахе", "Показывает анимацию только при взмахе").setValue(false);
    private final BooleanSetting onlyAura = new BooleanSetting("Только при включенной КиллАуре", "Показывает анимацию только при включенной киллауре").setValue(false);
    private float spinAngle = 0.0f;
    private float spinBackTimer = 0.0f;
    private boolean wasSwinging = false;

    public SwingAnimation() {
        super("SwingAnimation", "Swing Animation", ModuleCategory.RENDER);
        this.settings(this.swingType, this.hitStrengthSetting, this.swingSpeedSetting, this.onlySwing, this.onlyAura);
    }

    @EventHandler
    public void onSwingDuration(SwingDurationEvent e) {
        if (!this.onlyAura.isValue() || Aura.getInstance().isState() && Aura.getInstance().getTarget() != null) {
            e.setAnimation(this.swingSpeedSetting.getValue());
            e.cancel();
        }
    }

    @EventHandler
    public void onHandAnimation(HandAnimationEvent e) {
        boolean isMainHand = e.getHand().equals((Object)Hand.MAIN_HAND);
        if (isMainHand) {
            MatrixStack matrix = e.getMatrices();
            float swingProgress = e.getSwingProgress();
            int i = SwingAnimation.mc.player.getMainArm().equals((Object)Arm.RIGHT) ? 1 : -1;
            float sin1 = MathHelper.sin((double)(swingProgress * swingProgress * (float)Math.PI));
            float sin2 = MathHelper.sin((double)(MathHelper.sqrt((float)swingProgress) * (float)Math.PI));
            float sinSmooth = (float)(Math.sin((double)swingProgress * Math.PI) * 0.5);
            float strength = this.hitStrengthSetting.getValue();
            if (!this.onlyAura.isValue() || Aura.getInstance().isState() && Aura.getInstance().getTarget() != null) {
                if (!this.onlySwing.isValue() || SwingAnimation.mc.player.handSwingTicks != 0) {
                    switch (this.swingType.getSelected()) {
                        case "Chop": {
                            matrix.translate(0.56f * (float)i, -0.44f, -0.72f);
                            matrix.translate(0.0f, -0.19800001f, 0.0f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees(45.0f * (float)i));
                            float f = MathHelper.sin((double)(swingProgress * swingProgress * (float)Math.PI));
                            float f2 = MathHelper.sin((double)(MathHelper.sqrt((float)swingProgress) * (float)Math.PI));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Z.rotationDegrees(f2 * -20.0f * (float)i * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(f2 * -80.0f * strength));
                            matrix.translate(0.4f, 0.2f, 0.2f);
                            matrix.translate(-0.5f, 0.08f, 0.0f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees(20.0f));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(-80.0f));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees(20.0f));
                            break;
                        }
                        case "Twist": {
                            matrix.translate((float)i * 0.56f, -0.36f, -0.72f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)(80 * i)));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(sin2 * -90.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Z.rotationDegrees((sin1 - sin2) * 60.0f * (float)i * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(-30.0f));
                            matrix.translate(0.0f, -0.1f, 0.05f);
                            break;
                        }
                        case "Swipe": {
                            matrix.translate(0.56f * (float)i, -0.32f, -0.72f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)(70 * i)));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Z.rotationDegrees((float)(-20 * i)));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees(sin2 * sin1 * -5.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(sin2 * sin1 * -120.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(-70.0f));
                            break;
                        }
                        case "Default": {
                            matrix.translate((float)i * 0.56f, -0.52f - sin2 * 0.5f * strength, -0.72f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)(45 * i)));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)(-45 * i)));
                            break;
                        }
                        case "Down": {
                            matrix.translate((float)i * 0.56f, -0.32f, -0.72f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)(76 * i)));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees(sin2 * -5.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.NEGATIVE_X.rotationDegrees(sin2 * -100.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(sin2 * -155.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(-100.0f));
                            break;
                        }
                        case "Smooth": {
                            matrix.translate((float)i * 0.56f, -0.42f, -0.72f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)i * (45.0f + sin1 * -20.0f * strength)));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Z.rotationDegrees((float)i * sin2 * -20.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(sin2 * -80.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)i * -45.0f));
                            matrix.translate(0.0, -0.1, 0.0);
                            break;
                        }
                        case "Smooth 2": {
                            matrix.translate((float)i * 0.56f, -0.42f, -0.72f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(sin2 * -80.0f * strength));
                            matrix.translate(0.0, -0.1, 0.0);
                            break;
                        }
                        case "Power": {
                            matrix.translate((float)i * 0.56f, -0.32f, -0.72f);
                            matrix.translate(-sinSmooth * sinSmooth * sin1 * (float)i * strength, 0.0f, 0.0f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)(61 * i)));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Z.rotationDegrees(sin2 * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees(sin2 * sin1 * -5.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(sin2 * sin1 * -30.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(-60.0f));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(sinSmooth * -60.0f * strength));
                            break;
                        }
                        case "Feast": {
                            matrix.translate((float)i * 0.56f, -0.32f, -0.72f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)(30 * i)));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees(sin2 * 75.0f * (float)i * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(sin2 * -45.0f * strength));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)(30 * i)));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(-80.0f));
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_Y.rotationDegrees((float)(35 * i)));
                            break;
                        }
                        case "Jelly": {
                            float anim = MathHelper.sin((double)(swingProgress * (float)Math.PI));
                            matrix.translate((float)i * 0.55f, -0.5f, -(0.7f + anim * 0.002f));
                            matrix.scale(1.0f, 1.0f, anim + 1.0f);
                            matrix.multiply((Quaternionfc)RotationAxis.POSITIVE_X.rotationDegrees(-90.0f * anim * strength * 0.3f));
                        }
                    }
                } else {
                    matrix.translate((float)i * 0.56f, -0.52f, -0.72f);
                }
            } else {
                return;
            }
            e.cancel();
        }
    }
}


