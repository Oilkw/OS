

package pryaniki.modules.impl.misc;

import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.ModuleToggleEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.sounds.SoundManager;

public class ClientSounds
extends ModuleStructure {
    private final SelectSetting soundType = new SelectSetting("Тип звука", "Select sound type").value("New", "Old").selected("New");
    private final SliderSettings volume = new SliderSettings("Громкость", "Set volume").range(0.1f, 2.0f).setValue(1.0f);

    public static ClientSounds getInstance() {
        return Instance.get(ClientSounds.class);
    }

    public ClientSounds() {
        super("ClientSounds", ModuleCategory.MISC);
        this.settings(this.soundType, this.volume);
    }

    @EventHandler
    public void onModuleToggle(ModuleToggleEvent event) {
        if (ClientSounds.mc.player == null || ClientSounds.mc.world == null) {
            return;
        }
        if (event.getModule() == this) {
            return;
        }
        this.playToggleSound(event.isEnabled());
    }

    private void playToggleSound(boolean enabled) {
        float vol = this.volume.getValue();
        if (enabled) {
            if (this.soundType.isSelected("New")) {
                SoundManager.playSound(SoundManager.MODULE_ENABLE, vol, 1.0f);
            } else {
                SoundManager.playSound(SoundManager.ON, vol, 1.0f);
            }
        } else if (this.soundType.isSelected("New")) {
            SoundManager.playSound(SoundManager.MODULE_DISABLE, vol, 1.0f);
        } else {
            SoundManager.playSound(SoundManager.OFF, vol, 1.0f);
        }
    }
}


