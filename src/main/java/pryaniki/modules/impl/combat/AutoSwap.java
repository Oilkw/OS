

package pryaniki.modules.impl.combat;

import java.util.Comparator;
import java.util.function.Predicate;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.KeyEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.inventory.SwapExecutor;
import pryaniki.util.inventory.SwapSettings;
import pryaniki.util.string.chat.ChatMessage;

public class AutoSwap
extends ModuleStructure {
    private final SelectSetting modeSetting = new SelectSetting("Режим", "Способ свапа").value("Instant", "Legit", "Custom").selected("Legit");
    private final BindSetting swapBind = new BindSetting("Кнопка свапа", "Кнопка для обмена предметов");
    private final SelectSetting firstItem = new SelectSetting("Основной предмет", "Первый предмет").value("Totem of Undying", "Player Head", "Golden Apple", "Shield", "Доспехи Ареса", "Сила Зевса", "Чешуя Василиска", "Защитный панцирь", "Крыло Василиска", "Тотем Ареса", "Тотем Диониса", "Тотем спешки", "Гнев богов");
    private final SelectSetting secondItem = new SelectSetting("Вторичный предмет", "Второй предмет").value("Totem of Undying", "Player Head", "Golden Apple", "Shield", "Доспехи Ареса", "Сила Зевса", "Чешуя Василиска", "Защитный панцирь", "Крыло Василиска", "Тотем Ареса", "Тотем Диониса", "Тотем спешки", "Гнев богов");
    private final BooleanSetting stopMovement = new BooleanSetting("Стоп движение", "Остановить WASD").setValue(true).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final BooleanSetting stopSprint = new BooleanSetting("Стоп спринт", "Остановить спринт").setValue(true).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final BooleanSetting closeInventory = new BooleanSetting("Закрыть инвентарь", "Отправить пакет закрытия").setValue(true).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings preStopDelayMin = new SliderSettings("До стопа (мин)", "Мс до остановки").range(0, 300).setValue(0.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings preStopDelayMax = new SliderSettings("До стопа (макс)", "Мс до остановки").range(0, 300).setValue(50.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings waitStopDelayMin = new SliderSettings("Ожидание стопа (мин)", "Мс ожидания остановки").range(0, 500).setValue(50.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings waitStopDelayMax = new SliderSettings("Ожидание стопа (макс)", "Мс ожидания остановки").range(0, 500).setValue(150.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings preSwapDelayMin = new SliderSettings("До свапа (мин)", "Мс перед свапом").range(0, 300).setValue(20.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings preSwapDelayMax = new SliderSettings("До свапа (макс)", "Мс перед свапом").range(0, 300).setValue(100.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings postSwapDelayMin = new SliderSettings("После свапа (мин)", "Мс после свапа").range(0, 300).setValue(20.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings postSwapDelayMax = new SliderSettings("После свапа (макс)", "Мс после свапа").range(0, 300).setValue(80.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings resumeDelayMin = new SliderSettings("Восстановление (мин)", "Мс до восстановления").range(0, 300).setValue(50.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings resumeDelayMax = new SliderSettings("Восстановление (макс)", "Мс до восстановления").range(0, 300).setValue(150.0f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SliderSettings velocityThreshold = new SliderSettings("Порог скорости", "Порог для определения остановки").range(1.0E-4f, 0.05f).setValue(0.001f).visible(() -> this.modeSetting.getSelected().equals("Custom"));
    private final SwapExecutor executor = new SwapExecutor();

    public AutoSwap() {
        super("AutoSwap", "Auto Swap", ModuleCategory.COMBAT);
        this.settings(this.modeSetting, this.swapBind, this.firstItem, this.secondItem, this.stopMovement, this.stopSprint, this.closeInventory, this.preStopDelayMin, this.preStopDelayMax, this.waitStopDelayMin, this.waitStopDelayMax, this.preSwapDelayMin, this.preSwapDelayMax, this.postSwapDelayMin, this.postSwapDelayMax, this.resumeDelayMin, this.resumeDelayMax, this.velocityThreshold);
    }

    @EventHandler
    public void onKey(KeyEvent e) {
        Slot targetSlot;
        if (AutoSwap.mc.player == null || AutoSwap.mc.world == null) {
            return;
        }
        if (AutoSwap.mc.currentScreen != null) {
            return;
        }
        if (!e.isKeyDown(this.swapBind.getKey())) {
            return;
        }
        if (this.executor.isRunning()) {
            return;
        }
        Slot hotbarSlot = this.findValidSlot(s -> s.id >= 36 && s.id <= 44);
        Slot slot = targetSlot = hotbarSlot != null ? hotbarSlot : this.findValidSlot(s -> s.id >= 9 && s.id <= 35);
        if (targetSlot == null) {
            ChatMessage.brandmessage("Предмет не найден в инвентаре");
            return;
        }
        SwapSettings settings = this.buildSettings();
        int slotId = targetSlot.id;
        this.executor.execute(() -> InventoryUtils.swap(slotId, 45), settings);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (AutoSwap.mc.player == null || AutoSwap.mc.world == null) {
            return;
        }
        this.executor.tick();
    }

    @EventHandler(value=0)
    public void onInput(InputEvent e) {
        if (AutoSwap.mc.player == null) {
            return;
        }
        if (this.executor.isBlocking()) {
            e.setDirectionalLow(false, false, false, false);
            e.setJumping(false);
            AutoSwap.mc.player.setSprinting(false);
        }
    }

    private SwapSettings buildSettings() {
        String mode;
        return switch (mode = this.modeSetting.getSelected()) {
            case "Instant" -> SwapSettings.instant();
            case "Legit" -> SwapSettings.legit();
            default -> new SwapSettings().stopMovement(this.stopMovement.isValue()).stopSprint(this.stopSprint.isValue()).closeInventory(this.closeInventory.isValue()).preStopDelay(this.preStopDelayMin.getInt(), this.preStopDelayMax.getInt()).waitStopDelay(this.waitStopDelayMin.getInt(), this.waitStopDelayMax.getInt()).preSwapDelay(this.preSwapDelayMin.getInt(), this.preSwapDelayMax.getInt()).postSwapDelay(this.postSwapDelayMin.getInt(), this.postSwapDelayMax.getInt()).resumeDelay(this.resumeDelayMin.getInt(), this.resumeDelayMax.getInt()).velocityThreshold(this.velocityThreshold.getValue());
        };
    }

    private Slot findValidSlot(Predicate<Slot> slotPredicate) {
        Slot first;
        Slot second;
        boolean offhandMatchesSecond;
        boolean offhandMatchesFirst;
        Predicate<Slot> secondPredicate;
        Predicate<Slot> combinedPredicate = s -> s.id != 45 && !s.getStack().isEmpty() && slotPredicate.test((Slot)s);
        String firstName = this.firstItem.getSelected();
        String secondName = this.secondItem.getSelected();
        String offHandItemName = AutoSwap.mc.player.getOffHandStack().getName().getString();
        boolean firstIsName = this.isNameBasedItem(firstName);
        boolean secondIsName = this.isNameBasedItem(secondName);
        Predicate<Slot> firstPredicate = firstIsName ? s -> s.getStack().getName().getString().equals(firstName) : s -> s.getStack().getItem() == this.getItemByType(firstName);
        Predicate<Slot> predicate = secondPredicate = secondIsName ? s -> s.getStack().getName().getString().equals(secondName) : s -> s.getStack().getItem() == this.getItemByType(secondName);
        offhandMatchesFirst = firstIsName ? offHandItemName.equals(firstName) : AutoSwap.mc.player.getOffHandStack().getItem() == this.getItemByType(firstName);
        offhandMatchesSecond = secondIsName ? offHandItemName.equals(secondName) : AutoSwap.mc.player.getOffHandStack().getItem() == this.getItemByType(secondName);
        if (offhandMatchesFirst && (second = InventoryUtils.findSlot(combinedPredicate.and(secondPredicate).and(s -> !s.getStack().getName().getString().equals(offHandItemName)), Comparator.comparing(s -> s.getStack().hasEnchantments()))) != null) {
            return second;
        }
        if (offhandMatchesSecond && (first = InventoryUtils.findSlot(combinedPredicate.and(firstPredicate).and(s -> !s.getStack().getName().getString().equals(offHandItemName)), Comparator.comparing(s -> s.getStack().hasEnchantments()))) != null) {
            return first;
        }
        if (!offhandMatchesFirst && !offhandMatchesSecond) {
            first = InventoryUtils.findSlot(combinedPredicate.and(firstPredicate).and(s -> !s.getStack().getName().getString().equals(offHandItemName)), Comparator.comparing(s -> s.getStack().hasEnchantments()));
            if (first != null) {
                return first;
            }
            Slot second2 = InventoryUtils.findSlot(combinedPredicate.and(secondPredicate).and(s -> !s.getStack().getName().getString().equals(offHandItemName)), Comparator.comparing(s -> s.getStack().hasEnchantments()));
            if (second2 != null) {
                return second2;
            }
        }
        return null;
    }

    private boolean isNameBasedItem(String itemType) {
        return switch (itemType) {
            case "Totem of Undying", "Player Head", "Golden Apple", "Shield" -> false;
            default -> true;
        };
    }

    private Item getItemByType(String itemType) {
        return switch (itemType) {
            case "Totem of Undying" -> Items.TOTEM_OF_UNDYING;
            case "Player Head" -> Items.PLAYER_HEAD;
            case "Golden Apple" -> Items.GOLDEN_APPLE;
            case "Shield" -> Items.SHIELD;
            default -> Items.AIR;
        };
    }

    @Override
    public void deactivate() {
        this.executor.cancel();
    }

    public SelectSetting getModeSetting() {
        return this.modeSetting;
    }

    public BindSetting getSwapBind() {
        return this.swapBind;
    }

    public SelectSetting getFirstItem() {
        return this.firstItem;
    }

    public SelectSetting getSecondItem() {
        return this.secondItem;
    }

    public BooleanSetting getStopMovement() {
        return this.stopMovement;
    }

    public BooleanSetting getStopSprint() {
        return this.stopSprint;
    }

    public BooleanSetting getCloseInventory() {
        return this.closeInventory;
    }

    public SliderSettings getPreStopDelayMin() {
        return this.preStopDelayMin;
    }

    public SliderSettings getPreStopDelayMax() {
        return this.preStopDelayMax;
    }

    public SliderSettings getWaitStopDelayMin() {
        return this.waitStopDelayMin;
    }

    public SliderSettings getWaitStopDelayMax() {
        return this.waitStopDelayMax;
    }

    public SliderSettings getPreSwapDelayMin() {
        return this.preSwapDelayMin;
    }

    public SliderSettings getPreSwapDelayMax() {
        return this.preSwapDelayMax;
    }

    public SliderSettings getPostSwapDelayMin() {
        return this.postSwapDelayMin;
    }

    public SliderSettings getPostSwapDelayMax() {
        return this.postSwapDelayMax;
    }

    public SliderSettings getResumeDelayMin() {
        return this.resumeDelayMin;
    }

    public SliderSettings getResumeDelayMax() {
        return this.resumeDelayMax;
    }

    public SliderSettings getVelocityThreshold() {
        return this.velocityThreshold;
    }

    public SwapExecutor getExecutor() {
        return this.executor;
    }
}


