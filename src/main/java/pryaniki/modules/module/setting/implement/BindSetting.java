

package pryaniki.modules.module.setting.implement;

import java.util.function.Supplier;
import pryaniki.modules.module.setting.Setting;
import pryaniki.util.config.ConfigSystem;

public class BindSetting
extends Setting {
    private int key = -1;
    private int type = 1;

    public BindSetting(String name, String description) {
        super(name, description);
    }

    public BindSetting visible(Supplier<Boolean> visible) {
        this.setVisible(visible);
        return this;
    }

    public int getKey() {
        return this.key;
    }

    public int getType() {
        return this.type;
    }

    public BindSetting setKey(int key) {
        if (this.key != key) {
            this.key = key;
            ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
        }
        return this;
    }

    public BindSetting setType(int type) {
        if (this.type != type) {
            this.type = type;
            ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
        }
        return this;
    }
}


