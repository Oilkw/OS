

package pryaniki.modules.module.setting.implement;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import pryaniki.modules.module.setting.Setting;
import pryaniki.util.config.ConfigSystem;

public class MultiSelectSetting
extends Setting {
    private List<String> list;
    private List<String> selected = new ArrayList<String>();

    public MultiSelectSetting(String name, String description) {
        super(name, description);
    }

    public MultiSelectSetting value(String ... settings) {
        this.list = Arrays.asList(settings);
        return this;
    }

    public MultiSelectSetting selected(String ... settings) {
        this.selected = new ArrayList<String>(Arrays.asList(settings));
        ConfigSystem configSystem = ConfigSystem.getInstance();
        if (configSystem != null) {
            configSystem.markDirty();
        }
        return this;
    }

    public MultiSelectSetting visible(Supplier<Boolean> visible) {
        this.setVisible(visible);
        return this;
    }

    public boolean isSelected(String name) {
        return this.selected.contains(name);
    }

    public List<String> getList() {
        return this.list;
    }

    public List<String> getSelected() {
        return this.selected;
    }

    public void setList(List<String> list) {
        this.list = list;
    }

    public void setSelected(List<String> selected) {
        this.selected = selected;
        ConfigSystem configSystem = ConfigSystem.getInstance();
        if (configSystem != null) {
            configSystem.markDirty();
        }
    }
}


