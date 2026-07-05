

package pryaniki.screens.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pryaniki.client.draggables.AbstractHudElement;
import pryaniki.modules.impl.render.Hud;
import pryaniki.util.animations.Animation;
import pryaniki.util.animations.Direction;
import pryaniki.util.animations.OutBack;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.render.item.ItemRender;

public class Notifications
extends AbstractHudElement {
    private static final int FORCED_GUI_SCALE = 2;
    private static Notifications instance;
    private final List<Notification> list = new ArrayList<Notification>();
    private static final float NOTIFICATION_HEIGHT = 16.0f;
    private static final float NOTIFICATION_GAP = 3.0f;
    private static final int TOTAL_SLOTS = 41;
    private ItemStack[] prevInventory;
    private boolean trackingInitialized;

    public static Notifications getInstance() {
        return instance;
    }

    public Notifications() {
        super("Notifications", 0, 0, 110, 16, false);
        instance = this;
    }

    private int getCurrentGuiScale() {
        int scale = (Integer)this.mc.options.getGuiScale().getValue();
        if (scale == 0) {
            scale = this.mc.getWindow().calculateScaleFactor(0, this.mc.forcesUnicodeFont());
        }
        return scale;
    }

    private float getScaleFactor() {
        return (float)this.getCurrentGuiScale() / 2.0f;
    }

    private float getVirtualWidth() {
        return (float)this.mc.getWindow().getFramebufferWidth() / 2.0f;
    }

    private float getVirtualHeight() {
        return (float)this.mc.getWindow().getFramebufferHeight() / 2.0f;
    }

    @Override
    public boolean visible() {
        return !this.list.isEmpty();
    }

    @Override
    public void tick() {
        boolean hasHiNotification;
        this.list.forEach(notif -> {
            if (System.currentTimeMillis() > notif.removeTime || notif.text.contains("Hi I'm a notification") && !this.isChat(this.mc.currentScreen)) {
                notif.anim.setDirection(Direction.BACKWARDS);
            }
        });
        this.list.removeIf(notif -> notif.anim.isFinished(Direction.BACKWARDS));
        if (this.isChat(this.mc.currentScreen) && !(hasHiNotification = this.list.stream().anyMatch(n -> n.text.contains("Hi I'm a notification")))) {
            this.addNotification("Hi I'm a notification", 99999999L);
        }
        this.trackItemPickups();
        this.updatePosition();
    }

    private void trackItemPickups() {
        Hud hud = Hud.getInstance();
        if (hud == null || !hud.isState() || !hud.itemPickup.isValue()) {
            return;
        }
        if (this.mc.player == null) {
            this.prevInventory = null;
            this.trackingInitialized = false;
            return;
        }
        ItemStack[] currentInventory = this.snapshotInventory();
        if (!this.trackingInitialized) {
            this.prevInventory = currentInventory;
            this.trackingInitialized = true;
            return;
        }
        for (int i = 0; i < TOTAL_SLOTS; ++i) {
            ItemStack currentStack = currentInventory[i];
            ItemStack prevStack = this.prevInventory[i];
            if (currentStack.isEmpty() || ItemStack.areItemsAndComponentsEqual(currentStack, prevStack)) continue;
            int prevCount = prevStack.isEmpty() ? 0 : prevStack.getCount();
            int diff = currentStack.getCount() - prevCount;
            if (diff <= 0) continue;
            if (this.isRareItem(currentStack)) {
                this.addPickupNotification(currentStack, diff);
            }
        }
        this.prevInventory = currentInventory;
    }

    private ItemStack[] snapshotInventory() {
        ItemStack[] snapshot = new ItemStack[TOTAL_SLOTS];
        for (int i = 0; i < TOTAL_SLOTS; ++i) {
            snapshot[i] = this.mc.player.getInventory().getStack(i).copy();
        }
        return snapshot;
    }

    private boolean isRareItem(ItemStack stack) {
        Item item = stack.getItem();
        if (item == Items.ELYTRA) return true;
        if (item == Items.TOTEM_OF_UNDYING) return true;
        if (item == Items.SHULKER_BOX) return true;
        if (item == Items.WHITE_SHULKER_BOX) return true;
        if (item == Items.ORANGE_SHULKER_BOX) return true;
        if (item == Items.MAGENTA_SHULKER_BOX) return true;
        if (item == Items.LIGHT_BLUE_SHULKER_BOX) return true;
        if (item == Items.YELLOW_SHULKER_BOX) return true;
        if (item == Items.LIME_SHULKER_BOX) return true;
        if (item == Items.PINK_SHULKER_BOX) return true;
        if (item == Items.GRAY_SHULKER_BOX) return true;
        if (item == Items.LIGHT_GRAY_SHULKER_BOX) return true;
        if (item == Items.CYAN_SHULKER_BOX) return true;
        if (item == Items.PURPLE_SHULKER_BOX) return true;
        if (item == Items.BLUE_SHULKER_BOX) return true;
        if (item == Items.BROWN_SHULKER_BOX) return true;
        if (item == Items.GREEN_SHULKER_BOX) return true;
        if (item == Items.RED_SHULKER_BOX) return true;
        if (item == Items.BLACK_SHULKER_BOX) return true;
        if (item == Items.PLAYER_HEAD) return true;
        if (item == Items.NETHERITE_HELMET) return true;
        if (item == Items.NETHERITE_CHESTPLATE) return true;
        if (item == Items.NETHERITE_LEGGINGS) return true;
        if (item == Items.NETHERITE_BOOTS) return true;
        if (item == Items.NETHERITE_SWORD) return true;
        if (item == Items.NETHERITE_PICKAXE) return true;
        if (item == Items.NETHERITE_AXE) return true;
        if (item == Items.NETHERITE_SHOVEL) return true;
        if (item == Items.NETHERITE_HOE) return true;
        if (item == Items.NETHERITE_BLOCK) return true;
        if (item == Items.NETHERITE_SCRAP) return true;
        if (item == Items.NETHERITE_INGOT) return true;
        if (item == Items.MACE) return true;
        if (stack.hasEnchantments()) return true;
        return false;
    }

    private int getItemColor(ItemStack stack) {
        Item item = stack.getItem();
        if (item == Items.NETHERITE_HELMET || item == Items.NETHERITE_CHESTPLATE || item == Items.NETHERITE_LEGGINGS || item == Items.NETHERITE_BOOTS || item == Items.NETHERITE_SWORD || item == Items.NETHERITE_PICKAXE || item == Items.NETHERITE_AXE || item == Items.NETHERITE_SHOVEL || item == Items.NETHERITE_HOE || item == Items.NETHERITE_BLOCK || item == Items.NETHERITE_SCRAP || item == Items.NETHERITE_INGOT) {
            return 0xFFFFFF;
        }
        if (item == Items.ELYTRA) {
            return 0xFF55FF;
        }
        if (item == Items.TOTEM_OF_UNDYING) {
            return 0xFFAA00;
        }
        if (item == Items.MACE) {
            return 0x55FFFF;
        }
        if (Registries.ITEM.getId(item).getPath().contains("shulker")) {
            return 0xFFAA00;
        }
        if (item == Items.PLAYER_HEAD) {
            return 0x55FFFF;
        }
        if (stack.hasEnchantments()) {
            return 0xFF55FF;
        }
        Formatting rarity = stack.getRarity().getFormatting();
        return rarity.getColorValue() != null ? rarity.getColorValue() : 0xFFFFFF;
    }

    public void addPickupNotification(ItemStack stack, int count) {
        String itemName = stack.getName().getString();
        String text = "Подобрано ["+ count +"] " + itemName;
        int color = this.getItemColor(stack);
        Animation anim = new OutBack().setMs(700).setValue(1.0);
        anim.setDirection(Direction.FORWARDS);
        int targetIndex = this.list.size();
        float targetY = (float)targetIndex * 19.0f;
        Notification notification = new Notification(text, anim, System.currentTimeMillis(), System.currentTimeMillis() + 3000L);
        notification.itemStack = stack.copy();
        notification.itemCount = count;
        notification.itemColor = color;
        notification.currentY = targetY;
        notification.targetY = targetY;
        notification.velocityY = 0.0f;
        this.list.add(notification);
        if (this.list.size() > 12) {
            this.list.removeFirst();
        }
        this.list.sort(Comparator.comparingDouble(notif -> -notif.removeTime));
        this.updateTargetPositions();
    }

    private void updatePosition() {
        if (this.mc.getWindow() == null) {
            return;
        }
        float virtualWidth = this.getVirtualWidth();
        float virtualHeight = this.getVirtualHeight();
        float crosshairX = virtualWidth / 2.0f;
        float crosshairY = virtualHeight / 2.0f;
        this.setX((int)(crosshairX - 60.0f));
        this.setY((int)(crosshairY + 100.0f));
    }

    public void addNotification(String text, long duration) {
        Animation anim = new OutBack().setMs(700).setValue(1.0);
        anim.setDirection(Direction.FORWARDS);
        int targetIndex = this.list.size();
        float targetY = (float)targetIndex * 19.0f;
        Notification notification = new Notification(text, anim, System.currentTimeMillis(), System.currentTimeMillis() + duration);
        notification.currentY = targetY;
        notification.targetY = targetY;
        notification.velocityY = 0.0f;
        this.list.add(notification);
        if (this.list.size() > 12) {
            this.list.removeFirst();
        }
        this.list.sort(Comparator.comparingDouble(notif -> -notif.removeTime));
        this.updateTargetPositions();
    }

    private void updateTargetPositions() {
        float offsetY = 0.0f;
        for (int i = 0; i < this.list.size(); ++i) {
            Notification notif = this.list.get(i);
            float anim = notif.anim.getOutput().floatValue();
            notif.targetY = offsetY;
            offsetY += 19.0f * anim;
        }
    }

    private int clampAlpha(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private int clampAlpha(float value) {
        return Math.max(0, Math.min(255, (int)value));
    }

    private int withAlpha(int rgb, int alpha) {
        return (rgb & 0xFFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    @Override
    public void drawDraggable(DrawContext context, int alpha) {
        if ((alpha = this.clampAlpha(alpha)) <= 0) {
            return;
        }
        float alphaFactor = (float)alpha / 255.0f;
        this.updatePosition();
        this.updateTargetPositions();
        float springStiffness = 180.0f;
        float damping = 12.0f;
        float deltaTime = 0.016f;
        for (Notification notification : this.list) {
            float diff = notification.targetY - notification.currentY;
            float springForce = diff * springStiffness;
            float dampingForce = notification.velocityY * damping;
            float acceleration = springForce - dampingForce;
            notification.velocityY += acceleration * deltaTime;
            notification.currentY += notification.velocityY * deltaTime;
            if (!(Math.abs(diff) < 0.01f) || !(Math.abs(notification.velocityY) < 0.01f)) continue;
            notification.currentY = notification.targetY;
            notification.velocityY = 0.0f;
        }
        float offsetX = 5.0f;
        float maxWidth = 0.0f;
        float totalHeight = 0.0f;
        for (Notification notification : this.list) {
            float anim = notification.anim.getOutput().floatValue();
            if (anim <= 0.01f) continue;
            anim = Math.max(0.0f, Math.min(1.0f, anim));
            if (notification.itemStack != null) {
                float iconSize = 8.0f;
                String prefix = "Подобрано [" + notification.itemCount + "] ";
                float prefixWidth = Fonts.BOLD.getWidth(prefix, 6.0f);
                String itemName = notification.itemStack.getName().getString();
                float nameWidth = Fonts.BOLD.getWidth(itemName, 6.0f);
                float width = prefixWidth + nameWidth + offsetX * 2.0f + iconSize + 4.0f;
                maxWidth = Math.max(maxWidth, width);
                float startY = (float)this.getY() + notification.currentY;
                float startX = (float)this.getX() + (120.0f - width) / 2.0f;
                int bgAlpha = this.clampAlpha(225.0f * anim * alphaFactor);
                if (bgAlpha > 0) {
                    HudStyle.panel(startX, startY, width, 16.0f, 6.0f, bgAlpha);
                    float textX = startX + offsetX + iconSize + 2.0f;
                    Fonts.BOLD.draw(prefix, textX, startY + 4.5f, 6.0f, HudStyle.text(bgAlpha));
                    float nameX = textX + prefixWidth;
                    Fonts.BOLD.draw(itemName, nameX, startY + 4.5f, 6.0f, HudStyle.text(bgAlpha));
                    ItemRender.drawItemWithContext(context, notification.itemStack, startX + offsetX, startY + 4.0f, 0.5f, anim * alphaFactor);
                }
            } else {
                float textWidth = Fonts.BOLD.getWidth(notification.text, 6.0f);
                float width = textWidth + offsetX * 2.0f + 22.0f;
                maxWidth = Math.max(maxWidth, width);
                float startY = (float)this.getY() + notification.currentY;
                float startX = (float)this.getX() + (120.0f - width) / 2.0f;
                int bgAlpha = this.clampAlpha(225.0f * anim * alphaFactor);
                int icAlpha = this.clampAlpha(155.0f * anim * alphaFactor);
                if (bgAlpha > 0) {
                    HudStyle.panel(startX, startY, width, 16.0f, 6.0f, bgAlpha);
                    Fonts.BOLD.draw(notification.text, startX + offsetX + 16.0f, startY + 4.5f, 6.0f, HudStyle.text(bgAlpha));
                    Fonts.GUI_ICONS.draw("C", startX + 5.0f, startY + 4.0f, 8.0f, HudStyle.accent(icAlpha));
                }
            }
            totalHeight = Math.max(totalHeight, notification.currentY + 16.0f);
        }
        if (maxWidth > 0.0f) {
            this.setWidth((int)Math.ceil(maxWidth));
        }
        this.setHeight((int)Math.ceil(Math.max(16.0f, totalHeight)));
    }

    public static class Notification {
        String text;
        Animation anim;
        long startTime;
        long removeTime;
        float currentY;
        float targetY;
        float velocityY;
        ItemStack itemStack;
        int itemCount;
        int itemColor;

        Notification(String text, Animation anim, long startTime, long removeTime) {
            this.text = text;
            this.anim = anim;
            this.startTime = startTime;
            this.removeTime = removeTime;
            this.currentY = 0.0f;
            this.targetY = 0.0f;
            this.velocityY = 0.0f;
            this.itemStack = null;
            this.itemCount = 0;
            this.itemColor = 0xFFFFFF;
        }

        boolean isExpired() {
            return System.currentTimeMillis() > this.removeTime;
        }
    }
}

