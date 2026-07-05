

package pryaniki.modules.impl.combat.aura.utils;

import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import pryaniki.IMinecraft;
import pryaniki.Initialization;
import pryaniki.util.network.Network;

public class Pressing
implements IMinecraft {
    private final int[] funTimeTicks = new int[]{10, 11, 10, 13};
    private final int[] spookyTicks = new int[]{11, 10, 13, 10, 12, 11, 12};
    private final int[] defaultTicks = new int[]{10, 11};
    private long lastClickTime = System.currentTimeMillis();

    public boolean isCooldownComplete(boolean dynamicCooldown, int ticks) {
        if (Pressing.mc.player == null) {
            return false;
        }
        boolean isMace = this.isHoldingMace();
        if (isMace) {
            return this.lastClickPassed() >= 50L;
        }
        float cooldownTicks = this.getCooldownTicks();
        float tpsMultiplier = 20.0f / Math.max(Network.TPS, 1.0f);
        long requiredDelayMs = (long)(cooldownTicks * 50.0f * tpsMultiplier);
        long minDelayMs = (long)((float)requiredDelayMs * 0.9f);
        minDelayMs = Math.max(minDelayMs, 100L);
        boolean vanillaCooldownReady = Pressing.mc.player.getAttackCooldownProgress(0.0f) > 0.9f;
        return vanillaCooldownReady && this.lastClickPassed() >= minDelayMs;
    }

    private float getCooldownTicks() {
        StatusEffectInstance fatigueEffect;
        if (Pressing.mc.player == null) {
            return 10.0f;
        }
        double attackSpeed = Pressing.mc.player.getAttributeValue(EntityAttributes.ATTACK_SPEED);
        StatusEffectInstance hasteEffect = Pressing.mc.player.getStatusEffect(StatusEffects.HASTE);
        if (hasteEffect != null) {
            int amplifier = hasteEffect.getAmplifier() + 1;
            attackSpeed *= 1.0 + 0.1 * (double)amplifier;
        }
        if ((fatigueEffect = Pressing.mc.player.getStatusEffect(StatusEffects.MINING_FATIGUE)) != null) {
            int amplifier = fatigueEffect.getAmplifier() + 1;
            attackSpeed *= 1.0 - 0.1 * (double)amplifier;
        }
        attackSpeed = Math.max(attackSpeed, 0.1);
        return (float)(1.0 / attackSpeed * 20.0);
    }

    public boolean hasTicksElapsedSinceLastClick(int ticks) {
        return (float)this.lastClickPassed() >= (float)((long)ticks * 50L) * (20.0f / Network.TPS);
    }

    public long lastClickPassed() {
        return System.currentTimeMillis() - this.lastClickTime;
    }

    public void recalculate() {
        this.lastClickTime = System.currentTimeMillis();
    }

    int tickCount() {
        int count = Initialization.getInstance().getManager().getAttackPerpetrator().getAttackHandler().getCount();
        switch (Network.server) {
            default: 
        }
        return this.defaultTicks[count % this.defaultTicks.length];
    }

    private boolean isHoldingMace() {
        ItemStack mainHand = Pressing.mc.player.getMainHandStack();
        return mainHand.getItem().getTranslationKey().toLowerCase().contains("mace");
    }
}


