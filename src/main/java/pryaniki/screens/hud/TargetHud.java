package pryaniki.screens.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import pryaniki.client.draggables.AbstractHudElement;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.util.ColorUtil;
import pryaniki.util.network.Network;
import pryaniki.util.render.Render2D;
import pryaniki.util.timer.StopWatch;
import pryaniki.util.render.font.Font;
import pryaniki.util.render.font.Fonts;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class TargetHud
extends AbstractHudElement {
    private final StopWatch stopWatch = new StopWatch();
    private LivingEntity target;

    private float lastHealth = 20.0f;
    private float animatedHealth = 20.0f;
    private float displayHealth = 20.0f;
    private long lastHealthChangeTime = 0L;

    private float lastAbsorption = 0.0f;
    private float animatedAbsorption = 0.0f;
    private float displayAbsorption = 0.0f;
    private long lastAbsorptionChangeTime = 0L;

    private float displayedHpNumber = 20.0f;
    private float targetHpNumber = 20.0f;
    private long lastHpNumberChange = 0L;

    private float displayedAbsorptionNumber = 0.0f;
    private float targetAbsorptionNumber = 0.0f;
    private long lastAbsorptionNumberChange = 0L;

    private String lastDisplayedName = "";
    private long nameChangeTime = 0L;
    private float nameAlphaAnimation = 1.0f;

    private boolean tookDamage = false;
    private long damageTime = 0L;
    private final List<GlowParticle> glows = new ArrayList<>();

    private LivingEntity lastRenderTarget;
    private long lastUpdateTime = System.currentTimeMillis();
    private static final Identifier GLOW_TEXTURE = Identifier.of("pryaniki", "images/particle/glow.png");

    private static final class GlowParticle {
        private float x;
        private float y;
        private float velocityX;
        private float velocityY;
        private float size;
        private long spawnTime;
        private long lifeMs;

        private GlowParticle(float x, float y, float velocityX, float velocityY, float size, long lifeMs) {
            this.x = x;
            this.y = y;
            this.velocityX = velocityX;
            this.velocityY = velocityY;
            this.size = size;
            this.spawnTime = System.currentTimeMillis();
            this.lifeMs = lifeMs;
        }

        private void update(float deltaTime) {
            float frame = Math.min(3.0f, deltaTime * 60.0f);
            this.x += this.velocityX * frame;
            this.y += this.velocityY * frame;
            this.velocityX *= 0.985f;
            this.velocityY = this.velocityY * 0.985f + 0.03f * frame;
        }

        private float progress01() {
            return clamp((System.currentTimeMillis() - this.spawnTime) / (float)this.lifeMs, 0.0f, 1.0f);
        }

        private boolean isExpired() {
            return System.currentTimeMillis() - this.spawnTime > this.lifeMs;
        }
    }

    public TargetHud() {
        super("TargetHud", 10, 80, 115, 34, true);
    }

    @Override
    public boolean visible() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity auraTarget = Aura.getInstance().getTarget();
        if (auraTarget != null) {
            this.target = auraTarget;
            this.startAnimation();
            this.stopWatch.reset();
        } else if (this.isChat(this.mc.currentScreen)) {
            this.target = this.mc.player;
            this.startAnimation();
            this.stopWatch.reset();
        } else if (this.stopWatch.finished(10.0)) {
            this.stopAnimation();
        }
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static float easeOutCubic(float t) {
        return 1.0f - (float)Math.pow(1.0f - t, 3.0);
    }

    private static float easeOutBack(float t) {
        float c1 = 1.70158f;
        float c3 = c1 + 1.0f;
        return 1.0f + c3 * (float)Math.pow(t - 1.0f, 3.0) + c1 * (float)Math.pow(t - 1.0f, 2.0);
    }

    private static int withAlpha(int argb, int alpha) {
        return ColorUtil.applyAlpha(argb, alpha);
    }

    private float getHealth(LivingEntity entity) {
        if (entity.isInvisible() && !Network.isSpookyTime() && !Network.isCopyTime()) {
            return entity.getMaxHealth();
        }
        return entity.getHealth();
    }

    private String getHealthString(float health) {
        if (this.target != null && this.target.isInvisible() && !Network.isSpookyTime() && !Network.isCopyTime()) {
            return "??";
        }
        if (health >= 100.0f) {
            return String.valueOf((int)health);
        }
        if (health >= 10.0f) {
            return String.format("%.1f", Float.valueOf(health));
        }
        return String.format("%.2f", Float.valueOf(health));
    }

    @Override
    public void drawDraggable(DrawContext context, int alpha) {
        if (alpha <= 0) {
            return;
        }
        if (this.target == null) {
            return;
        }

        long now = System.currentTimeMillis();
        float deltaTime = (float)(now - this.lastUpdateTime) / 1000.0f;
        this.lastUpdateTime = now;
        deltaTime = Math.min(deltaTime, 0.1f);

        float x = this.getX();
        float y = this.getY();
        float width = 115.0f;
        float height = 34.0f;
        float headSize = 22.0f;
        float padding = 6.0f;

        this.setWidth((int)width);
        this.setHeight((int)height);

        if (this.lastRenderTarget != this.target) {
            float hp = this.getHealth(this.target);
            float absorption = this.target.isInvisible() && !Network.isSpookyTime() && !Network.isCopyTime() ? 0.0f : this.target.getAbsorptionAmount();
            this.lastHealth = hp;
            this.animatedHealth = hp;
            this.displayHealth = hp;
            this.lastAbsorption = absorption;
            this.animatedAbsorption = absorption;
            this.displayAbsorption = absorption;
            this.displayedHpNumber = hp;
            this.targetHpNumber = hp;
            this.displayedAbsorptionNumber = absorption;
            this.targetAbsorptionNumber = absorption;
            this.glows.clear();
            this.tookDamage = false;
            this.damageTime = 0L;
            this.lastDisplayedName = "";
            this.nameChangeTime = now;
            this.nameAlphaAnimation = 1.0f;
            this.lastRenderTarget = this.target;
        }

        float headX = x + padding;
        float headY = y + (height - headSize) / 2.0f;
        float textStartX = headX + headSize + padding;
        float nameY = y + 8.0f;

        this.drawBackground(x, y, width, height, alpha);
        this.drawHead(headX, headY, headSize, alpha);

        this.drawDamageOverlay(headX, headY, headSize, alpha, now);
        this.updateAndDrawGlows(deltaTime, alpha);

        this.drawNameAndHp(textStartX, nameY, width, headSize, padding, alpha, now);
        this.drawBars(textStartX, y, width, height, headSize, padding, alpha, now);
    }

    private void drawBackground(float x, float y, float width, float height, int alpha) {
        HudStyle.panel(x, y, width, height, HudStyle.DEFAULT_RADIUS, alpha);
    }

    private void drawHead(float x, float y, float size, int alpha) {
        EntityRenderer baseRenderer = this.mc.getEntityRenderDispatcher().getRenderer((Entity)this.target);
        if (!(baseRenderer instanceof LivingEntityRenderer)) {
            return;
        }
        LivingEntityRenderer renderer = (LivingEntityRenderer)baseRenderer;
        LivingEntityRenderState state = (LivingEntityRenderState)renderer.getAndUpdateRenderState((Entity)this.target, this.lastTickDelta);
        Identifier textureLocation = renderer.getTexture(state);
        float hurtPercent = this.target.hurtTime > 0 ? (float)this.target.hurtTime / 10.0f : 0.0f;
        int r = 255;
        int g = (int)(255.0f * (1.0f - hurtPercent));
        int b = (int)(255.0f * (1.0f - hurtPercent));
        int color = ColorUtil.IntColor.rgba(r, g, b, alpha);
        float u0 = 0.125f;
        float v0 = 0.125f;
        float u1 = 0.25f;
        float v1 = 0.25f;
        Render2D.texture(textureLocation, x, y, size, size, u0, v0, u1, v1, color, 0.0f, 4.0f);
        float hatScale = 1.1f;
        float hatSize = size * hatScale;
        float hatOffset = (hatSize - size) / 2.0f;
        float hatU0 = 0.625f;
        float hatV0 = 0.125f;
        float hatU1 = 0.75f;
        float hatV1 = 0.25f;
        Render2D.texture(textureLocation, x - hatOffset, y - hatOffset, hatSize, hatSize, hatU0, hatV0, hatU1, hatV1, color, 0.0f, 4.0f);
    }

    private void drawDamageOverlay(float headX, float headY, float headSize, int alpha, long now) {
        long timeSinceDamage = now - this.damageTime;
        if (!this.tookDamage || timeSinceDamage >= 500L) {
            return;
        }

        float damageProgress = clamp(timeSinceDamage / 500.0f, 0.0f, 1.0f);
        float easedProgress = easeOutBack(damageProgress);
        int overlayAlpha = (int)((1.0f - easedProgress) * 100.0f);
        if (overlayAlpha <= 0) {
            return;
        }

        int overlay = ColorUtil.IntColor.rgba(255, 0, 0, (int)(overlayAlpha * (alpha / 255.0f)));
        Render2D.rect(headX, headY, headSize, headSize, overlay, 4.0f);
    }

    private void updateAndDrawGlows(float deltaTime, int alpha) {
        if (this.glows.isEmpty()) {
            return;
        }

        int baseAccent = HudStyle.accent(255);
        for (Iterator<GlowParticle> it = this.glows.iterator(); it.hasNext(); ) {
            GlowParticle glow = it.next();
            if (glow.isExpired()) {
                it.remove();
                continue;
            }

            glow.update(deltaTime);

            float t = glow.progress01();
            float fade = (1.0f - t);
            fade = fade * fade;

            int particleAlpha = (int)(170.0f * fade * (alpha / 255.0f));
            if (particleAlpha <= 0) {
                continue;
            }

            int color = ColorUtil.applyAlpha(baseAccent, particleAlpha);
            float s = glow.size * (0.9f + 0.25f * (1.0f - t));
            Render2D.texture(GLOW_TEXTURE, glow.x - s / 2.0f, glow.y - s / 2.0f, s, s, color);
        }
    }

    private void drawNameAndHp(float textStartX, float nameY, float width, float headSize, float padding, int alpha, long now) {
        Font font = Fonts.REGULARNEW;
        float fontSize = 6.0f;

        float hp = this.getHealth(this.target);
        float absorption = this.target.isInvisible() && !Network.isSpookyTime() && !Network.isCopyTime() ? 0.0f : this.target.getAbsorptionAmount();

        if (Math.abs(hp - this.targetHpNumber) > 0.1f) {
            this.targetHpNumber = hp;
            this.lastHpNumberChange = now;
        }

        if (Math.abs(absorption - this.targetAbsorptionNumber) > 0.1f) {
            this.targetAbsorptionNumber = absorption;
            this.lastAbsorptionNumberChange = now;
        }

        long hpTimeSinceChange = now - this.lastHpNumberChange;
        float hpAnimDuration = 400.0f;
        if (hpTimeSinceChange < (long)hpAnimDuration) {
            float t = clamp(hpTimeSinceChange / hpAnimDuration, 0.0f, 1.0f);
            float eased = easeOutCubic(t);
            this.displayedHpNumber = this.displayedHpNumber + (this.targetHpNumber - this.displayedHpNumber) * eased;
        } else {
            this.displayedHpNumber = this.targetHpNumber;
        }

        long absTimeSinceChange = now - this.lastAbsorptionNumberChange;
        float absAnimDuration = 400.0f;
        if (absTimeSinceChange < (long)absAnimDuration) {
            float t = clamp(absTimeSinceChange / absAnimDuration, 0.0f, 1.0f);
            float eased = easeOutCubic(t);
            this.displayedAbsorptionNumber = this.displayedAbsorptionNumber + (this.targetAbsorptionNumber - this.displayedAbsorptionNumber) * eased;
        } else {
            this.displayedAbsorptionNumber = this.targetAbsorptionNumber;
        }

        String hpMainText = String.valueOf((int)this.displayedHpNumber);
        String hpAbsorptionText = "";
        if (this.displayedAbsorptionNumber > 0.05f && !Network.isFunTime()) {
            if (this.displayedAbsorptionNumber % 1.0f < 0.1f) {
                hpAbsorptionText = String.format(" + %d AB", (int)this.displayedAbsorptionNumber);
            } else {
                hpAbsorptionText = String.format(" + %.1f AB", this.displayedAbsorptionNumber);
            }
        }

        String fullHpText = hpMainText + hpAbsorptionText;
        float hpTextWidth = font.getWidth(fullHpText, fontSize);

        float maxNameWidth = width - (headSize + padding * 3.0f) - hpTextWidth - 5.0f;
        String name = this.target.getName().getString();
        String displayName = name;
        boolean isNameTruncated = false;

        if (font.getWidth(name, fontSize) > maxNameWidth) {
            isNameTruncated = true;
            while (font.getWidth(displayName + "...", fontSize) > maxNameWidth && !displayName.isEmpty()) {
                displayName = displayName.substring(0, displayName.length() - 1);
            }
            displayName = displayName + "...";
        }

        if (!displayName.equals(this.lastDisplayedName)) {
            this.lastDisplayedName = displayName;
            this.nameChangeTime = now;
        }

        long nameTimeSinceChange = now - this.nameChangeTime;
        float nameAnimDuration = 300.0f;
        if (nameTimeSinceChange < (long)nameAnimDuration) {
            float t = clamp(nameTimeSinceChange / nameAnimDuration, 0.0f, 1.0f);
            this.nameAlphaAnimation = easeOutCubic(t);
        } else {
            this.nameAlphaAnimation = 1.0f;
        }

        int white = HudStyle.text(alpha);
        if (isNameTruncated && displayName.length() >= 3) {
            String mainPart = displayName.substring(0, displayName.length() - 3);
            String dotsPart = "...";
            HudStyle.drawWithUnderscore(font, mainPart, textStartX, nameY, fontSize, white);

            float dotsX = textStartX + HudStyle.widthWithUnderscore(font, mainPart, fontSize);
            int dotsAlpha = (int)(this.nameAlphaAnimation * alpha);
            int dotsColor = HudStyle.text(dotsAlpha);
            font.draw(dotsPart, dotsX, nameY, fontSize, dotsColor);
        } else {
            HudStyle.drawWithUnderscore(font, displayName, textStartX, nameY, fontSize, white);
        }

        float hpX = this.getX() + width - padding - hpTextWidth;

        int hpAlpha = alpha;
        if (hpTimeSinceChange < 100L) {
            float fadeProgress = clamp(hpTimeSinceChange / 100.0f, 0.0f, 1.0f);
            hpAlpha = (int)((200.0f + fadeProgress * 55.0f) * (alpha / 255.0f));
        }
        font.draw(hpMainText, hpX, nameY, fontSize, HudStyle.text(hpAlpha));

        if (!hpAbsorptionText.isEmpty()) {
            float mainTextWidth = font.getWidth(hpMainText, fontSize);
            float currentX = hpX + mainTextWidth;

            int absBaseAlpha = alpha;
            if (absTimeSinceChange < 100L) {
                float fadeProgress = clamp(absTimeSinceChange / 100.0f, 0.0f, 1.0f);
                absBaseAlpha = (int)((200.0f + fadeProgress * 55.0f) * (alpha / 255.0f));
            }

            for (int glowLayer = 5; glowLayer >= 1; glowLayer--) {
                int glowAlpha = (20 / glowLayer);
                int glowColor = ColorUtil.IntColor.rgba(255, 215, 0, (int)(glowAlpha * (alpha / 255.0f)));
                font.draw(hpAbsorptionText, currentX, nameY, fontSize, glowColor);
            }

            int mainColor = ColorUtil.IntColor.rgba(255, 215, 0, absBaseAlpha);
            font.draw(hpAbsorptionText, currentX, nameY, fontSize, mainColor);
        }
    }

    private void drawBars(float textStartX, float y, float width, float height, float headSize, float padding, int alpha, long now) {
        float hp = this.getHealth(this.target);
        float maxHp = this.target.getMaxHealth();
        float absorption = this.target.isInvisible() && !Network.isSpookyTime() && !Network.isCopyTime() ? 0.0f : this.target.getAbsorptionAmount();

        if (hp < this.lastHealth - 0.5f) {
            if (!this.tookDamage) {
                this.tookDamage = true;
                this.damageTime = now;

                float headX = this.getX() + padding;
                float headY = y + (height - headSize) / 2.0f;

                float centerX = headX + headSize / 2.0f;
                float centerY = headY + headSize / 2.0f;
                int glowCount = 6 + (int)(Math.random() * 5.0);
                for (int i = 0; i < glowCount; i++) {
                    double angle = Math.random() * Math.PI * 2.0;
                    float speed = 0.9f + (float)Math.random() * 2.2f;
                    float vx = (float)Math.cos(angle) * speed;
                    float vy = (float)Math.sin(angle) * speed - (0.4f + (float)Math.random() * 0.6f);
                    float size = 6.0f + (float)Math.random() * 8.0f;
                    long life = 450L + (long)(Math.random() * 400.0);
                    float spawnJitter = 2.0f;
                    float sx = centerX + (float)(Math.random() * spawnJitter - spawnJitter / 2.0f);
                    float sy = centerY + (float)(Math.random() * spawnJitter - spawnJitter / 2.0f);
                    this.glows.add(new GlowParticle(sx, sy, vx, vy, size, life));
                }
            }
        } else if (hp >= this.lastHealth) {
            this.tookDamage = false;
        }

        if (Math.abs(hp - this.lastHealth) > 0.1f) {
            this.lastHealth = hp;
            this.lastHealthChangeTime = now;
        }

        if (Math.abs(absorption - this.lastAbsorption) > 0.1f) {
            this.lastAbsorption = absorption;
            this.lastAbsorptionChangeTime = now;
        }

        long timeSinceChange = now - this.lastHealthChangeTime;
        float animationDuration = 500.0f;
        if (timeSinceChange < (long)animationDuration) {
            float t = clamp(timeSinceChange / animationDuration, 0.0f, 1.0f);
            float eased = easeOutBack(t);
            this.animatedHealth = this.animatedHealth + (hp - this.animatedHealth) * eased;
        } else {
            this.animatedHealth = hp;
        }

        this.displayHealth = this.displayHealth + (this.animatedHealth - this.displayHealth) * 0.15f;
        float healthPercent = clamp(this.displayHealth / Math.max(1.0f, maxHp), 0.0f, 1.0f);

        float barY = y + height - 13.0f;
        float barHeight = 6.0f;
        float barWidth = width - (headSize + padding * 3.0f);
        float barX = textStartX;

        Render2D.rect(barX, barY, barWidth, barHeight, HudStyle.bgOuter(alpha), 2.0f);

        if (healthPercent > 0.0f) {
            float pulseScale = 1.0f;
            if (timeSinceChange < 200L) {
                float pulseProgress = clamp(timeSinceChange / 200.0f, 0.0f, 1.0f);
                pulseScale = 1.0f + (1.0f - pulseProgress) * 0.15f;
            }

            float animatedBarHeight = barHeight * pulseScale;
            float barOffsetY = (barHeight - animatedBarHeight) / 2.0f;
            float barFilledWidth = barWidth * healthPercent;

            int glowBase = HudStyle.accent(255);
            for (int glowLayer = 5; glowLayer >= 1; glowLayer--) {
                float glowSize = glowLayer * 1.5f;
                int glowAlpha = (20 / glowLayer);
                int glowColor = ColorUtil.applyAlpha(glowBase, (int)(glowAlpha * (alpha / 255.0f)));
                Render2D.rect(
                        barX - glowSize / 2.0f,
                        barY + barOffsetY - glowSize / 2.0f,
                        barFilledWidth + glowSize,
                        animatedBarHeight + glowSize,
                        glowColor,
                        2.0f + glowSize / 2.0f
                );
            }

            int fill1 = HudStyle.accent(alpha);
            int fill2 = HudStyle.text(alpha);
            Render2D.gradientRect(
                    barX,
                    barY + barOffsetY,
                    barFilledWidth,
                    animatedBarHeight,
                    new int[]{fill1, fill2, fill1, fill2},
                    2.0f
            );
        }

        if (absorption <= 0.0f || Network.isFunTime()) {
            return;
        }

        long absorptionTimeSinceChange = now - this.lastAbsorptionChangeTime;
        float absorptionAnimDuration = 500.0f;
        if (absorptionTimeSinceChange < (long)absorptionAnimDuration) {
            float t = clamp(absorptionTimeSinceChange / absorptionAnimDuration, 0.0f, 1.0f);
            float eased = easeOutBack(t);
            this.animatedAbsorption = this.animatedAbsorption + (absorption - this.animatedAbsorption) * eased;
        } else {
            this.animatedAbsorption = absorption;
        }

        this.displayAbsorption = this.displayAbsorption + (this.animatedAbsorption - this.displayAbsorption) * 0.15f;
        float absorptionPercent = clamp(this.displayAbsorption / 20.0f, 0.0f, 1.0f);
        if (absorptionPercent <= 0.0f) {
            return;
        }

        float absorptionPulseScale = 1.0f;
        if (absorptionTimeSinceChange < 200L) {
            float pulseProgress = clamp(absorptionTimeSinceChange / 200.0f, 0.0f, 1.0f);
            absorptionPulseScale = 1.0f + (1.0f - pulseProgress) * 0.15f;
        }

        float absorptionBarHeight = barHeight * absorptionPulseScale;
        float absorptionBarOffsetY = (barHeight - absorptionBarHeight) / 2.0f;
        float absorptionBarWidth = barWidth * absorptionPercent;

        float absorptionBarX = this.getX() + width - padding - absorptionBarWidth;
        float absorptionBarY = barY;

        int absorptionColorFull = ColorUtil.IntColor.rgba(255, 215, 0, alpha);
        int absorptionColorFade = ColorUtil.IntColor.rgba(255, 215, 0, 0);

        for (int glowLayer = 3; glowLayer >= 1; glowLayer--) {
            float glowSize = glowLayer * 1.5f;
            int glowAlpha = (20 / glowLayer);
            int glowColor = ColorUtil.IntColor.rgba(255, 215, 0, (int)(glowAlpha * (alpha / 255.0f)));
            Render2D.rect(
                    absorptionBarX - glowSize / 2.0f,
                    absorptionBarY + absorptionBarOffsetY - glowSize / 2.0f,
                    absorptionBarWidth + glowSize,
                    absorptionBarHeight + glowSize,
                    glowColor,
                    2.0f + glowSize / 2.0f
            );
        }

        Render2D.gradientRect(
                absorptionBarX,
                absorptionBarY + absorptionBarOffsetY,
                absorptionBarWidth,
                absorptionBarHeight,
                new int[]{absorptionColorFade, absorptionColorFull, absorptionColorFade, absorptionColorFull},
                2.0f
        );
    }
}
