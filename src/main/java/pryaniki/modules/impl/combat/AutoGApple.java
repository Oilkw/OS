

package pryaniki.modules.impl.combat;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;

public class AutoGApple
extends ModuleStructure {
    private final SliderSettings healthThreshold = new SliderSettings("Здоровье", "Порог здоровья для еды").range(3.0f, 20.0f).setValue(16.0f);
    private final BooleanSetting smartMode = new BooleanSetting("Умный", "Есть из хотбара, иначе только с левой руки").setValue(true);
    private final BooleanSetting goldenHearts = new BooleanSetting("Золотые сердца", "Учитывать absorption").setValue(true);
    private final BooleanSetting returnSlot = new BooleanSetting("Возвращать слот", "Возвращать предыдущий слот после еды").setValue(true);
    private boolean isEating = false;
    private int previousSlot = -1;

    public AutoGApple() {
        super("AutoGApple", "Auto GApple", ModuleCategory.COMBAT);
        this.settings(this.healthThreshold, this.smartMode, this.goldenHearts, this.returnSlot);
    }

    @Override
    public void activate() {
        this.isEating = false;
        this.previousSlot = -1;
    }

    @Override
    public void deactivate() {
        this.stopEating();
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (AutoGApple.mc.player == null || AutoGApple.mc.world == null) {
            return;
        }
        this.handleEating();
    }

    private void handleEating() {
        if (this.canEat()) {
            if (this.smartMode.isValue()) {
                if (!this.hasGappleInHand()) {
                    this.swapToGappleSlot();
                }
                this.startEating();
            } else if (this.hasGappleInOffhand()) {
                this.startEating();
            }
        } else if (this.isEating && !this.shouldContinueEating()) {
            this.stopEating();
        }
    }

    private boolean hasGappleInHand() {
        ItemStack mainHand = AutoGApple.mc.player.getMainHandStack();
        return mainHand.getItem() == Items.GOLDEN_APPLE;
    }

    private boolean canEat() {
        if (AutoGApple.mc.player.isDead()) {
            return false;
        }
        if (AutoGApple.mc.player.getItemCooldownManager().isCoolingDown(Items.GOLDEN_APPLE.getDefaultStack())) {
            return false;
        }
        if (this.smartMode.isValue() ? !this.hasGapple() : !this.hasGappleInOffhand()) {
            return false;
        }
        float health = this.getEffectiveHealth();
        return health <= this.healthThreshold.getValue();
    }

    private boolean shouldContinueEating() {
        if (AutoGApple.mc.player.isDead()) {
            return false;
        }
        if (!AutoGApple.mc.player.isUsingItem()) {
            return false;
        }
        ItemStack usingItem = AutoGApple.mc.player.getActiveItem();
        return usingItem.getItem() == Items.GOLDEN_APPLE;
    }

    private float getEffectiveHealth() {
        float health = AutoGApple.mc.player.getHealth();
        if (this.goldenHearts.isValue()) {
            health += AutoGApple.mc.player.getAbsorptionAmount();
        }
        return health;
    }

    private boolean hasGappleInOffhand() {
        ItemStack offhandStack = AutoGApple.mc.player.getOffHandStack();
        return offhandStack.getItem() == Items.GOLDEN_APPLE;
    }

    private boolean hasGappleInHotbar() {
        for (int i = 0; i < 9; ++i) {
            ItemStack stack = AutoGApple.mc.player.getInventory().getStack(i);
            if (stack.getItem() != Items.GOLDEN_APPLE) continue;
            return true;
        }
        return false;
    }

    private boolean hasGapple() {
        return this.hasGappleInOffhand() || this.hasGappleInHotbar();
    }

    private int findGappleInHotbar() {
        for (int i = 0; i < 9; ++i) {
            ItemStack stack = AutoGApple.mc.player.getInventory().getStack(i);
            if (stack.getItem() != Items.GOLDEN_APPLE) continue;
            return i;
        }
        return -1;
    }

    private void swapToGappleSlot() {
        int gappleSlot = this.findGappleInHotbar();
        if (gappleSlot == -1) {
            return;
        }
        int currentSlot = AutoGApple.mc.player.getInventory().getSelectedSlot();
        if (currentSlot != gappleSlot) {
            if (this.previousSlot == -1 && this.returnSlot.isValue()) {
                this.previousSlot = currentSlot;
            }
            AutoGApple.mc.player.getInventory().setSelectedSlot(gappleSlot);
        }
    }

    private void startEating() {
        if (!this.isEating && !AutoGApple.mc.options.useKey.isPressed()) {
            AutoGApple.mc.options.useKey.setPressed(true);
            this.isEating = true;
        }
    }

    private void stopEating() {
        if (this.isEating) {
            AutoGApple.mc.options.useKey.setPressed(false);
            this.isEating = false;
            if (this.previousSlot != -1 && this.returnSlot.isValue()) {
                AutoGApple.mc.player.getInventory().setSelectedSlot(this.previousSlot);
                this.previousSlot = -1;
            }
        }
    }

    public SliderSettings getHealthThreshold() {
        return this.healthThreshold;
    }

    public BooleanSetting getSmartMode() {
        return this.smartMode;
    }

    public BooleanSetting getGoldenHearts() {
        return this.goldenHearts;
    }

    public BooleanSetting getReturnSlot() {
        return this.returnSlot;
    }

    public boolean isEating() {
        return this.isEating;
    }

    public int getPreviousSlot() {
        return this.previousSlot;
    }
}


