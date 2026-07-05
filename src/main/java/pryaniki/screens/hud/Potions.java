package pryaniki.screens.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import pryaniki.client.draggables.AbstractHudElement;
import pryaniki.util.animations.Direction;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Fonts;

import java.util.*;

public class Potions extends AbstractHudElement {

    private static final float CARD_HEIGHT = 28f;
    private static final float CARD_GAP    = 4f;
    private static final float ICON_SIZE   = 18f;
    private static final float ICON_PAD    = 5f;
    private static final float TEXT_PAD    = 5f;
    private static final float RIGHT_PAD   = 8f;
    private static final float RADIUS      = HudStyle.DEFAULT_RADIUS;
    private static final float ANIM_SPEED  = 8f;
    private static final int   BLINK_TICKS = 200;

    private final Map<String, Float>                effectAnimations = new LinkedHashMap<>();
    private final Map<String, StatusEffectInstance> cachedEffects    = new LinkedHashMap<>();
    private final Set<String>                       activeEffectIds  = new HashSet<>();

    private long lastUpdateTime = System.currentTimeMillis();

    public Potions() {
        super("Potions", 10, 60, 80, 23, true);
        stopAnimation();
    }

    @Override
    public boolean visible() {
        return !scaleAnimation.isFinished(Direction.BACKWARDS);
    }

    @Override
    public void tick() {
        if (mc.player == null) {
            activeEffectIds.clear();
            stopAnimation();
            return;
        }
        Collection<StatusEffectInstance> effects = mc.player.getStatusEffects();
        activeEffectIds.clear();
        for (StatusEffectInstance e : effects) {
            if (!e.shouldShowIcon()) continue;
            String id = effectId(e);
            activeEffectIds.add(id);
            cachedEffects.put(id, e);
            effectAnimations.putIfAbsent(id, 0f);
        }
        boolean hasContent = !activeEffectIds.isEmpty() || !effectAnimations.isEmpty();
        if (hasContent || isChat(mc.currentScreen)) startAnimation();
        else stopAnimation();
    }

    @Override
    public void drawDraggable(DrawContext context, int alpha) {
        if (alpha <= 0) return;

        float af = alpha / 255f;
        long now = System.currentTimeMillis();
        float dt = Math.min((now - lastUpdateTime) / 1000f, 0.1f);
        lastUpdateTime = now;

        List<String> toRemove = new ArrayList<>();
        for (Map.Entry<String, Float> e : effectAnimations.entrySet()) {
            float target = activeEffectIds.contains(e.getKey()) ? 1f : 0f;
            float next = lerp(e.getValue(), target, dt);
            if (Math.abs(next - target) < 0.01f) next = target;
            if (next <= 0.01f && target == 0f) toRemove.add(e.getKey());
            else effectAnimations.put(e.getKey(), next);
        }
        toRemove.forEach(id -> { effectAnimations.remove(id); cachedEffects.remove(id); });

        boolean showExample = effectAnimations.isEmpty() && isChat(mc.currentScreen);

        int screenW = mc.getWindow().getScaledWidth();
        boolean iconLeft = (getX() + getWidth() / 2f) < screenW / 2f;

        float x = getX();
        float y = getY();
        float maxW = 0f;


        record CardData(StatusEffectInstance eff, String name, String amp, String dur, float anim) {}
        List<CardData> cards = new ArrayList<>();

        if (showExample) {
            maxW = cardWidth("Example II", "00:00");
            cards.add(new CardData(null, "Example", "II", "00:00", 1f));
        } else {
            for (Map.Entry<String, Float> e : effectAnimations.entrySet()) {
                if (e.getValue() <= 0.01f) continue;
                StatusEffectInstance eff = cachedEffects.get(e.getKey());
                if (eff == null) continue;
                String name = eff.getEffectType().value().getName().getString();
                String amp  = amplifier(eff.getAmplifier());
                String dur  = formatDuration(eff.getDuration());
                String nameStr = amp.equals("I") ? name : name + " " + amp;
                float w = cardWidth(nameStr, dur);
                if (w > maxW) maxW = w;
                cards.add(new CardData(eff, name, amp, dur, e.getValue()));
            }
        }


        float totalH = 0f;
        for (CardData c : cards) {
            totalH += CARD_HEIGHT * c.anim() + CARD_GAP * c.anim();
        }
        if (!cards.isEmpty()) totalH -= CARD_GAP * cards.get(cards.size() - 1).anim();


        int screenW2 = mc.getWindow().getScaledWidth();
        int screenH2 = mc.getWindow().getScaledHeight();
        x = Math.max(0, Math.min(x, screenW2 - maxW));


        float startY = Math.min(y, screenH2 - totalH);
        float curY = startY;
        for (CardData c : cards) {
            float cardH = CARD_HEIGHT * c.anim();
            drawCard(context, x, curY, maxW, cardH, c.eff(), c.name(), c.amp(), c.dur(), c.anim(), af, iconLeft);
            curY += cardH + CARD_GAP * c.anim();
        }

        setWidth((int) Math.max(1, maxW));
        setHeight((int) Math.max(1, totalH > 0 ? totalH : CARD_HEIGHT));
    }

    /** Computes card width to fit content snugly. */
    private float cardWidth(String nameStr, String dur) {
        float textW = Math.max(
            Fonts.BOLD.getWidth(nameStr, 7f),
            Fonts.BOLD.getWidth(dur, 6.5f)
        );
        return ICON_PAD + ICON_SIZE + TEXT_PAD + textW + RIGHT_PAD;
    }

    private void drawCard(DrawContext context, float x, float y, float w, float h,
                          StatusEffectInstance eff, String name, String amp, String dur,
                          float anim, float af, boolean iconLeft) {
        int baseAlpha  = (int)(255 * anim * af);
        int blinkAlpha = eff != null ? getBlinkAlpha(eff.getDuration(), baseAlpha) : baseAlpha;

        HudStyle.panel(x, y, w, h, RADIUS, baseAlpha);

        float iconX, textX;
        if (iconLeft) {
            iconX = x + ICON_PAD;
            textX = iconX + ICON_SIZE + TEXT_PAD;
        } else {
            iconX = x + w - ICON_PAD - ICON_SIZE;
            textX = x + RIGHT_PAD;
        }

        float iconY = y + (h - ICON_SIZE) / 2f;

        if (eff != null) {
            Identifier texId = getEffectTexture(eff.getEffectType());
            if (texId != null) {
                Render2D.texture(texId, iconX, iconY, ICON_SIZE, ICON_SIZE, HudStyle.text(blinkAlpha));
            }
        } else {
            Render2D.rect(iconX, iconY, ICON_SIZE, ICON_SIZE, HudStyle.text((int)(blinkAlpha * 0.25f)), 3f);
        }

        float nameY = y + h / 2f - Fonts.BOLD.getHeight(7f) - 0.5f;
        float durY  = y + h / 2f + 0.5f;

        String nameStr = amp.equals("I") ? name : name + " " + amp;

        int durColor = (eff != null && eff.getDuration() > 0 && eff.getDuration() <= BLINK_TICKS)
                ? new java.awt.Color(255, 80, 80, blinkAlpha).getRGB()
                : HudStyle.text((int)(blinkAlpha * 0.7f));

        if (iconLeft) {
            Fonts.BOLD.draw(nameStr, textX, nameY, 7f, HudStyle.text(blinkAlpha));
            Fonts.BOLD.draw(dur, textX, durY, 6.5f, durColor);
        } else {
            float maxTextRight = iconX - TEXT_PAD;
            float nameW = Fonts.BOLD.getWidth(nameStr, 7f);
            float durW  = Fonts.BOLD.getWidth(dur, 6.5f);
            Fonts.BOLD.draw(nameStr, maxTextRight - nameW, nameY, 7f, HudStyle.text(blinkAlpha));
            Fonts.BOLD.draw(dur, maxTextRight - durW, durY, 6.5f, durColor);
        }
    }

    private Identifier getEffectTexture(RegistryEntry<StatusEffect> effectType) {
        try {
            var key = effectType.getKey();
            if (key.isEmpty()) return null;
            var val = key.get().getValue();
            return Identifier.of(val.getNamespace(), "textures/mob_effect/" + val.getPath() + ".png");
        } catch (Exception e) {
            return null;
        }
    }

    private float lerp(float cur, float target, float dt) {
        float f = (float)(1.0 - Math.pow(0.001, dt * ANIM_SPEED));
        return cur + (target - cur) * f;
    }

    private String amplifier(int amp) {
        return switch (amp) {
            case 0 -> "I";
            case 1 -> "II";
            case 2 -> "III";
            case 3 -> "IV";
            case 4 -> "V";
            default -> String.valueOf(amp + 1);
        };
    }

    private String formatDuration(int ticks) {
        if (ticks == -1) return "∞";
        int s = ticks / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    private int getBlinkAlpha(int duration, int base) {
        if (duration == -1 || duration > BLINK_TICKS) return base;
        double wave = Math.sin(System.currentTimeMillis() * 0.008);
        float f = (float)((wave + 1.0) / 2.0);
        int min = Math.max(50, base - 150);
        return (int)(min + (base - min) * (1f - f));
    }

    private String effectId(StatusEffectInstance e) {
        return e.getEffectType().getKey()
                .map(k -> k.getValue().toString())
                .orElse("unknown_" + e.hashCode());
    }
}
