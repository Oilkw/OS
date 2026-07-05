

package pryaniki.modules.module.setting.implement;

import java.util.function.Supplier;
import pryaniki.modules.module.setting.Setting;
import pryaniki.util.config.ConfigSystem;

public class TextSetting
extends Setting {
    private String text;
    private int min;
    private int max;

    public TextSetting(String name, String description) {
        super(name, description);
    }

    public TextSetting visible(Supplier<Boolean> visible) {
        this.setVisible(visible);
        return this;
    }

    public String getText() {
        return this.text;
    }

    public int getMin() {
        return this.min;
    }

    public int getMax() {
        return this.max;
    }

    public TextSetting setText(String text) {
        if (text != null && text.equals(this.text) || text == null && this.text == null) {
            return this;
        }
        this.text = text;
        ConfigSystem configSystem = ConfigSystem.getInstance();
        if (configSystem != null) {
            configSystem.markDirty();
        }
        return this;
    }

    public TextSetting setMin(int min) {
        this.min = min;
        return this;
    }

    public TextSetting setMax(int max) {
        this.max = max;
        return this;
    }
}


