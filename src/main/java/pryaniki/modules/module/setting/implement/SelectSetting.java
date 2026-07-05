

package pryaniki.modules.module.setting.implement;

import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import pryaniki.modules.module.setting.Setting;
import pryaniki.util.config.ConfigSystem;

public class SelectSetting
extends Setting {
    private String selected;
    private List<String> list;

    public SelectSetting(String name, String description) {
        super(name, description);
    }

    public SelectSetting value(String ... values) {
        this.list = Arrays.asList(values);
        this.selected = this.list.isEmpty() ? "" : this.list.get(0);
        return this;
    }

    public SelectSetting visible(Supplier<Boolean> visible) {
        this.setVisible(visible);
        return this;
    }

    public SelectSetting selected(String string) {
        if (this.list.contains(string)) {
            if (!string.equals(this.selected)) {
                this.selected = string;
                ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
            }
        }
        return this;
    }

    public boolean isSelected(String name) {
        return this.selected.equals(name);
    }

    public String getSelected() {
        return this.selected;
    }

    public List<String> getList() {
        return this.list;
    }

    public void setSelected(String selected) {
        if (selected != null && selected.equals(this.selected)) {
            return;
        }
        this.selected = selected;
        ConfigSystem configSystem = ConfigSystem.getInstance();
            if (configSystem != null) {
                configSystem.markDirty();
            }
    }
}


