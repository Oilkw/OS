
package pryaniki.modules.impl.combat;

import net.minecraft.util.math.MathHelper;
import pryaniki.Initialization;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.Instance;
import pryaniki.util.tps.TPSCalculate;

public class TpsSync extends ModuleStructure {

    public static TpsSync getInstance() {
        return Instance.get(TpsSync.class);
    }

    public TpsSync() {
        super("TpsSync", "Синхронизация с TPS сервера", ModuleCategory.COMBAT);
    }

    public float getCurrentTPS() {
        TPSCalculate tpsCalc = Initialization.getInstance().getManager().getTpsCalculate();
        if (tpsCalc != null) {
            float tps = tpsCalc.getTPS();
            return MathHelper.clamp(tps, 0.1f, 20.0f);
        }
        return 20.0f;
    }

    public long getAdjustedCooldown(long baseCooldown) {
        if (!this.isState()) {
            return baseCooldown;
        }
        float tps = this.getCurrentTPS();
        if (tps >= 20.0f) {
            return baseCooldown;
        }
        float multiplier = 20.0f / tps;
        float additionalFactor = 1.0f + (20.0f - tps) * 0.05f;
        long adjusted = (long)((float)baseCooldown * multiplier * additionalFactor);
        return Math.min(adjusted, 3000L);
    }

    public boolean canAttack(long lastAttackTime, long baseCooldown, long currentTime) {
        if (!this.isState()) {
            return currentTime >= lastAttackTime + baseCooldown;
        }
        long adjustedCooldown = this.getAdjustedCooldown(baseCooldown);
        return currentTime >= lastAttackTime + adjustedCooldown;
    }
}
