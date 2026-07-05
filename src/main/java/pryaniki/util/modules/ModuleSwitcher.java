package pryaniki.util.modules;

import java.util.List;
import pryaniki.IMinecraft;
import pryaniki.events.api.EventHandler;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.KeyEvent;
import pryaniki.modules.module.ModuleStructure;
import net.minecraft.client.util.InputUtil;

public class ModuleSwitcher
implements IMinecraft {
    private final List<ModuleStructure> moduleStructures;

    public ModuleSwitcher(List<ModuleStructure> moduleStructures, EventManager eventManager) {
        this.moduleStructures = moduleStructures;
        EventManager.register(this);
    }

    @EventHandler
    public void onKey(KeyEvent event) {
        int key = event.key();
        int action = event.action();
        boolean isMouseEvent = event.type() == InputUtil.Type.MOUSE;
        
        for (ModuleStructure moduleStructure : this.moduleStructures) {
            if (key != moduleStructure.getKey() || ModuleSwitcher.mc.currentScreen != null) continue;
            
            int bindType = moduleStructure.getType();
            int expectedType = isMouseEvent ? 0 : 1;
            if (bindType != expectedType) continue;
            
            if (action == 1) {
                System.out.println("[ModuleSwitcher] KeyEvent toggle: module=" + moduleStructure.getName() + ", key=" + key + ", type=" + (isMouseEvent ? "MOUSE" : "KEYBOARD"));
                this.handleModuleState(moduleStructure, action);
            }
            break;
        }
    }

    private void handleModuleState(ModuleStructure moduleStructure, int action) {
        if (action == 1) {
            moduleStructure.switchState();
        }
    }
}
