

package pryaniki.modules.module.setting.implement;

import java.util.function.Supplier;
import pryaniki.modules.module.setting.Setting;
import pryaniki.util.config.ConfigSystem;

public class BooleanSetting
extends Setting {
    private boolean value;
    private int key = -1;
    private int type = 1;

    public BooleanSetting(String name, String description) {
        super(name, description);
    }

    public BooleanSetting visible(Supplier<Boolean> visible) {
        this.setVisible(visible);
        return this;
    }

    public boolean isValue() {
        return this.value;
    }

    public int getKey() {
        return this.key;
    }

    public int getType() {
        return this.type;
    }

    public BooleanSetting setValue(boolean value) {
        if (this.value != value) {
            this.value = value;
            ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
        }
        return this;
    }

    public BooleanSetting setKey(int key) {
        if (this.key != key) {
            this.key = key;
            ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
        }
        return this;
    }

    public BooleanSetting setType(int type) {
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


