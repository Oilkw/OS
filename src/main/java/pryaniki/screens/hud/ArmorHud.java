
package pryaniki.screens.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import pryaniki.client.draggables.AbstractHudElement;
import pryaniki.util.animations.Direction;
import pryaniki.util.math.MathUtils;

public class ArmorHud
extends AbstractHudElement {
    private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};

    public ArmorHud() {
        super("ArmorHud", 60, 25, 80, 30, true);
        this.stopAnimation();
    }

    @Override
    public boolean visible() {
        return !this.scaleAnimation.isFinished(Direction.BACKWARDS);
    }

    @Override
    public void tick() {
        if (this.mc.player == null) {
            this.stopAnimation();
            return;
        }
        boolean hasArmor = false;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (this.mc.player.getEquippedStack(slot).isEmpty()) continue;
            hasArmor = true;
            break;
        }
        boolean inChat = this.isChat(this.mc.currentScreen);
        if (hasArmor || inChat) {
            this.startAnimation();
        } else {
            this.stopAnimation();
        }
    }

    @Override
    public void drawDraggable(DrawContext context, int alpha) {
        if (alpha <= 0 || this.mc.player == null) return;
        int x = (int)this.getX();
        int y = (int)this.getY();
        this.setWidth(ARMOR_SLOTS.length * 20);
        this.setHeight(30);
        int i = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack is = this.mc.player.getEquippedStack(slot);
            i++;
            if (is.isEmpty()) continue;
            int slotX = x + (ARMOR_SLOTS.length - i) * 20;
            int slotY = y + 10;
            context.drawItem(is, slotX, slotY);
            if (is.getCount() > 1) {
                String count = String.valueOf(is.getCount());
                context.drawText(this.mc.textRenderer, count, slotX + 19 - 2 - this.mc.textRenderer.getWidth(count), slotY + 9, 16777215, true);
            }
            if (!is.isDamageable()) continue;
            float green = (float)(is.getMaxDamage() - is.getDamage()) / (float)is.getMaxDamage();
            float red = 1.0f - green;
            int dmg = (int)(green * 100.0f);
            int r = (int)MathUtils.clamp(red * 255.0f, 0.0f, 255.0f);
            int g = (int)MathUtils.clamp(green * 255.0f, 0.0f, 255.0f);
            int color = new java.awt.Color(r, g, 0).getRGB();
            String dmgText = dmg + "";
            context.drawText(this.mc.textRenderer, dmgText, slotX + 8 - this.mc.textRenderer.getWidth(dmgText) / 2, slotY - 11, color, true);
        }
    }
}
