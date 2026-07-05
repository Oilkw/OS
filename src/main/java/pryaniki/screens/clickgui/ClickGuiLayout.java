package pryaniki.screens.clickgui;

import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.setting.Setting;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.modules.module.setting.implement.TextSetting;

import java.util.List;

public final class ClickGuiLayout {
    public static final float WIDTH = 100f;
    public static final float HEIGHT = 275f;
    public static final float CATEGORY_PANEL_STEP = 108f;

    public static final float MODULE_PADDING = 3f;
    public static final float MODULE_GAP = 0f;
    public static final float MODULE_HEADER_HEIGHT = 20f;
    public static final float MODULE_INNER_WIDTH = 93.5f;
    public static final float SETTING_START_Y = 20f;
    public static final float SETTING_PADDING = 4f;
    public static final float SETTING_BOTTOM_PADDING = 3f;
    public static final float SETTING_LEFT = 10f;
    public static final float SETTING_RIGHT = 89f;
    public static final float SLIDER_WIDTH = 79f;
    public static final float TEXT_SETTING_WIDTH = 42f;
    public static final float CLICKABLE_WIDTH = 79f;
    public static final int SEARCH_MAX_CHARS = 24;
    public static final float SEARCH_WIDTH = 75f;
    public static final float SEARCH_HEIGHT = 18f;
    public static final float SEARCH_GAP = 8f;
    public static final float SEARCH_TEXT_X = 19f;
    public static final float SEARCH_RIGHT_PADDING = 8f;

    private ClickGuiLayout() {
    }

    public static float getTotalCategoriesWidth(int categoryCount) {
        return (WIDTH * categoryCount) + (8f * (categoryCount - 1));
    }

    public static float getCategoryPanelX(float x, int index) {
        return x + (index * CATEGORY_PANEL_STEP);
    }

    public static float getContentY(float y) {
        return y + 25f;
    }

    public static float getContentHeight() {
        return HEIGHT - 30f;
    }

    public static float getSearchX(float x, int categoryCount, float searchWidth) {
        return x + (getTotalCategoriesWidth(categoryCount) / 2f) - (searchWidth / 2f);
    }

    public static float getSearchY(float y) {
        return y + HEIGHT + SEARCH_GAP;
    }

    public static boolean hasVisibleSettings(List<Setting> settings) {
        for (Setting setting : settings) {
            if (setting != null && setting.isVisible()) {
                return true;
            }
        }
        return false;
    }

    public static float calculateSelectSettingHeight(SelectSetting selectSetting, float openProgress) {
        int count = 0;
        for (String value : selectSetting.getList()) {
            count++;
        }
        return (count * 10 + 12) * openProgress;
    }

    public static float calculateMultiSelectSettingHeight(MultiSelectSetting multiSelectSetting) {
        int visibleCount = 0;
        for (String entry : multiSelectSetting.getList()) {
            visibleCount++;
        }
        return visibleCount * 10 + 12;
    }

    public static float calculateSettingsHeight(ModuleStructure module) {
        return calculateSettingsHeight(module, 1f);
    }

    public static float calculateSettingsHeight(ModuleStructure module, float selectOpenProgress) {
        float height = 0f;
        List<Setting> settings = module.settings();
        if (settings == null || settings.isEmpty()) {
            return 0f;
        }

        boolean hasVisibleSetting = false;
        for (Setting setting : settings) {
            if (setting == null || !setting.isVisible()) continue;

            hasVisibleSetting = true;
            if (setting instanceof BooleanSetting || setting instanceof BindSetting) {
                height += 12f;
            } else if (setting instanceof TextSetting) {
                height += 12f;
            } else if (setting instanceof SliderSettings) {
                height += 22f;
            } else if (setting instanceof SelectSetting selectSetting) {
                height += calculateSelectSettingHeight(selectSetting, selectOpenProgress);
            } else if (setting instanceof MultiSelectSetting multiSelectSetting) {
                height += calculateMultiSelectSettingHeight(multiSelectSetting);
            } else {
                height += 12f;
            }
        }

        if (hasVisibleSetting) {
            height += SETTING_BOTTOM_PADDING;
        }
        return height;
    }

    public static float getModuleHeight(ModuleStructure module, float openProgress) {
        return getModuleHeight(module, openProgress, 1f);
    }

    public static float getModuleHeight(ModuleStructure module, float openProgress, float selectOpenProgress) {
        return MODULE_HEADER_HEIGHT + (calculateSettingsHeight(module, selectOpenProgress) * openProgress);
    }
}
