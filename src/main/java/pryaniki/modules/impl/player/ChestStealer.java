

package pryaniki.modules.impl.player;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.timer.StopWatch;

public class ChestStealer
extends ModuleStructure {
    private final StopWatch stopWatch = new StopWatch();
    private final SelectSetting modeSetting = new SelectSetting("Тип", "Выбирает тип стила").value("FunTime", "WhiteList", "Default").selected("FunTime");
    private final SliderSettings delaySetting = new SliderSettings("Задержка", "Задержка между кликами по слоту").setValue(100.0f).range(0, 1000).visible(() -> this.modeSetting.isSelected("WhiteList") || this.modeSetting.isSelected("Default"));
    private final MultiSelectSetting itemSettings = new MultiSelectSetting("Предметы", "Выберите предметы, которые вор будет подбирать").value("Player Head", "Totem Of Undying", "Elytra", "Netherite Sword", "Netherite Helmet", "Netherite ChestPlate", "Netherite Leggings", "Netherite Boots", "Netherite Ingot", "Netherite Scrap").visible(() -> this.modeSetting.isSelected("WhiteList"));

    public ChestStealer() {
        super("ChestStealer", "Chest Stealer", ModuleCategory.PLAYER);
        this.settings(this.modeSetting, this.delaySetting, this.itemSettings);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (ChestStealer.mc.player == null) {
            return;
        }
        switch (this.modeSetting.getSelected()) {
            case "FunTime": {
                this.handleFunTimeMode();
                break;
            }
            case "WhiteList": 
            case "Default": {
                this.handleDefaultMode();
            }
        }
    }

    private void handleFunTimeMode() {
        GenericContainerScreen sh;
        Screen screen = ChestStealer.mc.currentScreen;
        if (screen instanceof GenericContainerScreen && (sh = (GenericContainerScreen)screen).getTitle().getString().toLowerCase().contains("мистический") && !ChestStealer.mc.player.getItemCooldownManager().isCoolingDown(Items.GUNPOWDER.getDefaultStack())) {
            ((GenericContainerScreenHandler)sh.getScreenHandler()).slots.stream().filter(s -> s.hasStack() && !s.inventory.equals((Object)ChestStealer.mc.player.getInventory()) && this.stopWatch.every(150.0)).forEach(s -> InventoryUtils.click(s.id, 0, SlotActionType.QUICK_MOVE));
        }
    }

    private void handleDefaultMode() {
        ScreenHandler screenHandler = ChestStealer.mc.player.currentScreenHandler;
        if (screenHandler instanceof GenericContainerScreenHandler) {
            GenericContainerScreenHandler sh = (GenericContainerScreenHandler)screenHandler;
            sh.slots.forEach(s -> {
                if (s.hasStack() && !s.inventory.equals((Object)ChestStealer.mc.player.getInventory()) && (this.modeSetting.isSelected("Default") || this.whiteList(s.getStack().getItem())) && this.stopWatch.every(this.delaySetting.getValue())) {
                    InventoryUtils.click(s.id, 0, SlotActionType.QUICK_MOVE);
                }
            });
        }
    }

    private boolean whiteList(Item item) {
        return this.itemSettings.getSelected().toString().toLowerCase().contains(item.toString().toLowerCase().replace("_", ""));
    }
}


