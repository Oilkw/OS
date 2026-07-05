

package pryaniki.modules.module.setting.implement;

import java.util.function.Supplier;
import pryaniki.modules.module.setting.Setting;
import pryaniki.util.config.ConfigSystem;

public class SliderSettings
extends Setting {
    private float value;
    private float min;
    private float max;
    private boolean integer;

    public SliderSettings(String name, String description) {
        super(name, description);
    }

    public SliderSettings range(float min, float max) {
        this.min = min;
        this.max = max;
        return this;
    }

    public SliderSettings range(int min, int max) {
        this.min = min;
        this.max = max;
        this.integer = true;
        return this;
    }

    public int getInt() {
        return (int)this.value;
    }

    public SliderSettings visible(Supplier<Boolean> visible) {
        this.setVisible(visible);
        return this;
    }

    public float getValue() {
        return this.value;
    }

    public float getMin() {
        return this.min;
    }

    public float getMax() {
        return this.max;
    }

    public boolean isInteger() {
        return this.integer;
    }

    public SliderSettings setValue(float value) {
        if (this.value != value) {
            this.value = value;
            ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
        }
        return this;
    }

    public SliderSettings setMin(float min) {
        this.min = min;
        return this;
    }

    public SliderSettings setMax(float max) {
        this.max = max;
        return this;
    }

    public SliderSettings setInteger(boolean integer) {
        this.integer = integer;
        return this;
    }
}


