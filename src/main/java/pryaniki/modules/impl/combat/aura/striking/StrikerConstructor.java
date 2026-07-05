

package pryaniki.modules.impl.combat.aura.striking;

import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import pryaniki.IMinecraft;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.UsingItemEvent;
import pryaniki.modules.impl.combat.aura.striking.StrikeManager;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.module.setting.implement.SelectSetting;

public class StrikerConstructor
implements IMinecraft {
    StrikeManager attackHandler = new StrikeManager();

    public void tick() {
        this.attackHandler.tick();
    }

    public void onPacket(PacketEvent e) {
        this.attackHandler.onPacket(e);
    }

    public void onUsingItem(UsingItemEvent e) {
        this.attackHandler.onUsingItem(e);
    }

    public void performAttack(AttackPerpetratorConfigurable configurable) {
        this.attackHandler.handleAttack(configurable);
    }

    public StrikeManager getAttackHandler() {
        return this.attackHandler;
    }

    public static class AttackPerpetratorConfigurable {
        private final LivingEntity target;
        private final Turns angle;
        private final float maximumRange;
        private final boolean onlyCritical;
        private final boolean shouldBreakShield;
        private final boolean shouldUnPressShield;
        private final boolean eatAndAttack;
        private final Box box;
        private final SelectSetting aimMode;

        public AttackPerpetratorConfigurable(LivingEntity target, Turns angle, float maximumRange, List<String> options, SelectSetting aimMode, Box box) {
            this.target = target;
            this.angle = angle;
            this.maximumRange = maximumRange;
            this.onlyCritical = options.contains("Only Critical");
            this.shouldBreakShield = options.contains("Break Shield");
            this.shouldUnPressShield = options.contains("UnPress Shield");
            this.eatAndAttack = options.contains("No Attack When Eat");
            this.box = box;
            this.aimMode = aimMode;
        }

        public LivingEntity getTarget() {
            return this.target;
        }

        public Turns getAngle() {
            return this.angle;
        }

        public float getMaximumRange() {
            return this.maximumRange;
        }

        public boolean isOnlyCritical() {
            return this.onlyCritical;
        }

        public boolean isShouldBreakShield() {
            return this.shouldBreakShield;
        }

        public boolean isShouldUnPressShield() {
            return this.shouldUnPressShield;
        }

        public boolean isEatAndAttack() {
            return this.eatAndAttack;
        }

        public Box getBox() {
            return this.box;
        }

        public SelectSetting getAimMode() {
            return this.aimMode;
        }
    }
}


