package pryaniki.screens.clickgui;

import pryaniki.Initialization;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.Setting;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.modules.module.setting.implement.TextSetting;
import pryaniki.util.animations.Easings;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ClickGuiState {
    private static final Map<Character, Character> RU_TO_EN = new HashMap<>();

    static {
        String ru = "йцукенгшщзхъфывапролджэячсмитьбю"
                + "ЙЦУКЕНГШЩЗХЪФЫВАПРОЛДЖЭЯЧСМИТЬБЮ";
        String en = "qwertyuiop[]asdfghjkl;'zxcvbnm,.QWERTYUIOP[]ASDFGHJKL;'ZXCVBNM,.";
        int length = Math.min(ru.length(), en.length());
        for (int i = 0; i < length; i++) {
            RU_TO_EN.put(ru.charAt(i), en.charAt(i));
        }
    }

    private final Map<ModuleStructure, Float> dotsRotation = new HashMap<>();
    private final Map<ModuleStructure, ClickGuiAnimation> moduleOpenAnimation = new HashMap<>();
    private final Map<BooleanSetting, ClickGuiAnimation> booleanBackgroundAnimation = new HashMap<>();
    private final Map<BooleanSetting, ClickGuiAnimation> booleanCircleAnimation = new HashMap<>();
    private final Map<SliderSettings, ClickGuiAnimation> sliderAnimation = new HashMap<>();
    private final Map<SliderSettings, Double> sliderDragMouseX = new HashMap<>();
    private final Map<String, ClickGuiAnimation> modeAnimation = new HashMap<>();
    private final Map<String, ClickGuiAnimation> selectAnimation = new HashMap<>();
    private final Map<String, ClickGuiAnimation> bindAnimation = new HashMap<>();
    private final Map<String, ClickGuiAnimation> textHoverAnimation = new HashMap<>();
    private final Map<String, Float> textScrollPhase = new HashMap<>();
    private final Map<String, Boolean> textScrollFinishing = new HashMap<>();
    private final Map<String, Boolean> textScrollHovered = new HashMap<>();
    private final Map<String, Boolean> modeSettingOpen = new HashMap<>();
    private final Map<String, ClickGuiAnimation> modeSettingOpenAnimation = new HashMap<>();
    private final Map<ModuleCategory, Float> categoryScrollTarget = new EnumMap<>(ModuleCategory.class);
    private final Map<ModuleCategory, ClickGuiAnimation> categoryScrollAnimation = new EnumMap<>(ModuleCategory.class);
    private final Map<ModuleCategory, List<ModuleStructure>> modulesByCategory = new EnumMap<>(ModuleCategory.class);
    private final List<ModuleStructure> allModules = new ArrayList<>();

    private float x;
    private float y;
    private ModuleStructure bindingModule;
    private BindSetting bindingSetting;
    private TextSetting editingTextSetting;
    private float renderOffsetY;
    private boolean searchActive;
    private String searchText = "";
    private String undoSearchText = "";
    private int searchCursor = 0;
    private int searchSelectionAnchor = 0;
    private int searchSelectionCursor = 0;
    private boolean searchDragging;

    public ClickGuiState() {
        refreshModules();
    }

    public void refreshModules() {
        allModules.clear();
        try {
            allModules.addAll(Initialization.getInstance().getManager().getModuleRepository().modules());
        } catch (Exception ignored) {
        }
        for (ModuleCategory category : ModuleCategory.values()) {
            modulesByCategory.put(category, allModules.stream()
                    .filter(module -> module.getCategory() == category)
                    .toList());
            categoryScrollTarget.putIfAbsent(category, 0f);
            categoryScrollAnimation.putIfAbsent(category, new ClickGuiAnimation(125L, 0f, Easings.CUBIC_OUT));
        }
    }

    public void updatePosition(int scaledWidth, int scaledHeight, int categoryCount) {
        float totalCategoriesWidth = ClickGuiLayout.getTotalCategoriesWidth(categoryCount);
        this.x = (scaledWidth / 2F) - (totalCategoriesWidth / 2F);
        this.y = (scaledHeight / 2F) - (ClickGuiLayout.HEIGHT / 2F);
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public float getRenderOffsetY() {
        return renderOffsetY;
    }

    public void setRenderOffsetY(float renderOffsetY) {
        this.renderOffsetY = renderOffsetY;
    }

    public List<ModuleStructure> getModules(ModuleCategory category) {
        List<ModuleStructure> modules = modulesByCategory.getOrDefault(category, List.of());
        if (searchText.isBlank()) {
            return modules;
        }

        String query = searchText.toLowerCase(Locale.ROOT);
        return modules.stream()
                .filter(module -> module.getName().toLowerCase(Locale.ROOT).contains(query)
                        || module.getDescription().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    public List<ModuleStructure> getAllModules() {
        return allModules;
    }

    public String toEnglish(String text) {
        StringBuilder result = new StringBuilder();
        for (char c : text.toCharArray()) {
            result.append(RU_TO_EN.getOrDefault(c, c));
        }
        return result.toString();
    }

    public float getSliderPos(SliderSettings setting) {
        float delta = setting.getMax() - setting.getMin();
        if (delta <= 0) return 0f;
        return (setting.getValue() - setting.getMin()) / delta;
    }

    public float getSliderValue(SliderSettings setting, float posX, double mouseX) {
        float delta = setting.getMax() - setting.getMin();
        float clickedX = (float) mouseX - posX;
        float value = Math.max(0f, Math.min(1f, clickedX / ClickGuiLayout.SLIDER_WIDTH));
        float outValue = setting.getMin() + delta * value;
        float increment = setting.isInteger() ? 1f : Math.max(0.1f, delta / 100f);
        outValue = Math.round(outValue / increment) * increment;
        return Math.max(setting.getMin(), Math.min(setting.getMax(), outValue));
    }

    private final Map<SliderSettings, Double> sliderDragRemainder = new HashMap<>();

    public void beginSliderDrag(SliderSettings setting, double mouseX) {
        sliderDragMouseX.put(setting, mouseX);
        sliderDragRemainder.put(setting, 0.0D);
    }

    public void endSliderDrag(SliderSettings setting) {
        sliderDragMouseX.remove(setting);
        sliderDragRemainder.remove(setting);
    }

    public float updateActiveSliderValue(SliderSettings setting, double mouseX) {
        double lastMouseX = sliderDragMouseX.getOrDefault(setting, mouseX);
        sliderDragMouseX.put(setting, mouseX);

        double deltaX = mouseX - lastMouseX;
        if (Math.abs(deltaX) < 0.0001D) {
            return setting.getValue();
        }

        float range = setting.getMax() - setting.getMin();
        float increment = setting.isInteger() ? 1f : Math.max(0.1f, range / 100f);
        if (range <= 0.0f || increment <= 0.0f) {
            return setting.getValue();
        }

        double steps = range / increment;
        if (steps <= 0.0D) {
            return setting.getValue();
        }

        double pixelsPerStep = ClickGuiLayout.SLIDER_WIDTH / steps;
        if (pixelsPerStep <= 0.0D) {
            return setting.getValue();
        }

        double accumulated = sliderDragRemainder.getOrDefault(setting, 0.0D) + deltaX;
        int wholeSteps = (int) (accumulated / pixelsPerStep);
        if (wholeSteps == 0) {
            sliderDragRemainder.put(setting, accumulated);
            return setting.getValue();
        }

        sliderDragRemainder.put(setting, accumulated - wholeSteps * pixelsPerStep);

        float value = setting.getValue() + wholeSteps * increment;
        value = Math.round(value / increment) * increment;
        return Math.max(setting.getMin(), Math.min(setting.getMax(), value));
    }

    public float getScroll(ModuleCategory category) {
        ClickGuiAnimation animation = categoryScrollAnimation.computeIfAbsent(category, key -> new ClickGuiAnimation(125L, 0f, Easings.CUBIC_OUT));
        animation.update(categoryScrollTarget.getOrDefault(category, 0f));
        return animation.getValue();
    }

    public void clampScroll(ModuleCategory category, float contentHeight) {
        float totalHeight = getTotalModulesHeight(category);
        float maxScroll = Math.min(0f, contentHeight - totalHeight);
        float currentTarget = categoryScrollTarget.getOrDefault(category, 0f);
        if (currentTarget < maxScroll || currentTarget > 0f) {
            categoryScrollTarget.put(category, Math.max(maxScroll, Math.min(0f, currentTarget)));
        }
    }

    public void addScroll(ModuleCategory category, double verticalAmount, float contentHeight) {
        float totalHeight = getTotalModulesHeight(category);
        float maxScroll = Math.min(0f, contentHeight - totalHeight);
        float currentTarget = categoryScrollTarget.getOrDefault(category, 0f);
        float newTarget = currentTarget + (float) (verticalAmount * 20);
        categoryScrollTarget.put(category, Math.max(maxScroll, Math.min(0f, newTarget)));
    }

    public float getTotalModulesHeight(ModuleCategory category) {
        float totalHeight = 0f;
        for (ModuleStructure module : getModules(category)) {
            totalHeight += ClickGuiLayout.MODULE_GAP + ClickGuiLayout.getModuleHeight(module, getOpenProgress(module));
        }
        return totalHeight;
    }

    public float getOpenProgress(ModuleStructure module) {
        ClickGuiAnimation animation = moduleOpenAnimation.computeIfAbsent(
                module,
                key -> new ClickGuiAnimation(220L, module.isState() ? 1f : 0f, Easings.CUBIC_OUT)
        );
        animation.update(module.isState() ? 1f : 0f);
        return animation.getValue();
    }

    public float updateDotsRotation(ModuleStructure module, float targetAngle) {
        float currentAngle = dotsRotation.getOrDefault(module, targetAngle);
        currentAngle += (targetAngle - currentAngle) * 0.06f;
        if (Math.abs(targetAngle - currentAngle) < 0.001f) {
            currentAngle = targetAngle;
        }
        dotsRotation.put(module, currentAngle);
        return currentAngle;
    }

    public ClickGuiAnimation getBooleanBackgroundAnimation(BooleanSetting setting) {
        return booleanBackgroundAnimation.computeIfAbsent(
                setting,
                key -> new ClickGuiAnimation(235L, setting.isValue() ? 1f : 0f, Easings.CUBIC_OUT)
        );
    }

    public ClickGuiAnimation getBooleanCircleAnimation(BooleanSetting setting) {
        return booleanCircleAnimation.computeIfAbsent(
                setting,
                key -> new ClickGuiAnimation(130L, setting.isValue() ? 1f : 0f, Easings.BACK_OUT)
        );
    }

    public ClickGuiAnimation getSliderAnimation(SliderSettings setting) {
        return sliderAnimation.computeIfAbsent(
                setting,
                key -> new ClickGuiAnimation(188L, getSliderPos(setting), Easings.CUBIC_OUT)
        );
    }

    public ClickGuiAnimation getModeAnimation(String key, boolean selected) {
        return modeAnimation.computeIfAbsent(
                key,
                unused -> new ClickGuiAnimation(160L, selected ? 1f : 0f, Easings.CUBIC_OUT)
        );
    }

    public ClickGuiAnimation getSelectAnimation(String key, boolean selected) {
        return selectAnimation.computeIfAbsent(
                key,
                unused -> new ClickGuiAnimation(160L, selected ? 1f : 0f, Easings.CUBIC_OUT)
        );
    }

    public ClickGuiAnimation getBindAnimation(String key, boolean binding) {
        return bindAnimation.computeIfAbsent(
                key,
                unused -> new ClickGuiAnimation(160L, binding ? 1f : 0f, Easings.CUBIC_OUT)
        );
    }

    public ClickGuiAnimation getTextHoverAnimation(String key, boolean hovered) {
        return textHoverAnimation.computeIfAbsent(
                key,
                unused -> new ClickGuiAnimation(140L, hovered ? 1f : 0f, Easings.CUBIC_OUT)
        );
    }

    public float advanceTextScrollPhase(String key, boolean hovered) {
        float phase = textScrollPhase.getOrDefault(key, 0.0f);
        boolean wasHovered = textScrollHovered.getOrDefault(key, false);
        boolean finishing = textScrollFinishing.getOrDefault(key, false);

        if (hovered) {
            phase += 0.004f;
            if (phase > 1.0f) {
                phase -= 1.0f;
            }
            finishing = false;
        } else {
            if (wasHovered && phase > 0.0f) {
                finishing = true;
            }
            if (finishing) {
                phase += 0.004f;
                if (phase >= 1.0f) {
                    phase = 0.0f;
                    finishing = false;
                }
            }
        }

        textScrollHovered.put(key, hovered);
        textScrollFinishing.put(key, finishing);
        textScrollPhase.put(key, phase);
        return phase;
    }

    public boolean isTextScrollActive(String key, boolean hovered) {
        return hovered || textScrollFinishing.getOrDefault(key, false);
    }

    public boolean isModeSettingOpen(SelectSetting setting) {
        return modeSettingOpen.getOrDefault(getSettingKey(setting), true);
    }

    public void toggleModeSettingOpen(SelectSetting setting) {
        String key = getSettingKey(setting);
        modeSettingOpen.put(key, !modeSettingOpen.getOrDefault(key, true));
    }

    public float getModeSettingOpenProgress(SelectSetting setting) {
        String key = getSettingKey(setting);
        ClickGuiAnimation anim = modeSettingOpenAnimation.computeIfAbsent(
                key,
                k -> new ClickGuiAnimation(200L, 1f, Easings.CUBIC_OUT)
        );
        anim.update(isModeSettingOpen(setting) ? 1f : 0f);
        return anim.getValue();
    }

    private String getSettingKey(SelectSetting setting) {
        return "select_open_" + System.identityHashCode(setting);
    }

    public ModuleStructure getBindingModule() {
        return bindingModule;
    }

    public void setBindingModule(ModuleStructure bindingModule) {
        this.bindingModule = bindingModule;
    }

    public BindSetting getBindingSetting() {
        return bindingSetting;
    }

    public void setBindingSetting(BindSetting bindingSetting) {
        this.bindingSetting = bindingSetting;
    }

    public TextSetting getEditingTextSetting() {
        return editingTextSetting;
    }

    public void setEditingTextSetting(TextSetting editingTextSetting) {
        this.editingTextSetting = editingTextSetting;
    }

    public boolean isSearchActive() {
        return searchActive;
    }

    public void setSearchActive(boolean searchActive) {
        this.searchActive = searchActive;
    }

    public String getSearchText() {
        return searchText;
    }

    public void appendSearchChar(char chr) {
        if (Character.isISOControl(chr) || (searchText.length() >= ClickGuiLayout.SEARCH_MAX_CHARS && !hasSearchSelection())) {
            return;
        }
        replaceSearchSelection(String.valueOf(chr));
    }

    public void removeLastSearchChar() {
        if (hasSearchSelection()) {
            replaceSearchSelection("");
            return;
        }
        if (searchCursor > 0) {
            rememberSearchUndo();
            searchText = searchText.substring(0, searchCursor - 1) + searchText.substring(searchCursor);
            searchCursor--;
            clearSearchSelection();
        }
    }

    public void clearSearchText() {
        rememberSearchUndo();
        searchText = "";
        searchCursor = 0;
        clearSearchSelection();
    }

    public void setSearchText(String searchText) {
        rememberSearchUndo();
        this.searchText = sanitizeSearchText(searchText);
        searchCursor = this.searchText.length();
        clearSearchSelection();
    }

    public void restoreSearchUndo() {
        String current = searchText;
        searchText = undoSearchText == null ? "" : undoSearchText;
        undoSearchText = current;
        searchCursor = searchText.length();
        clearSearchSelection();
    }

    public int getSearchCursor() {
        return searchCursor;
    }

    public int getSearchSelectionStart() {
        return Math.min(searchSelectionAnchor, searchSelectionCursor);
    }

    public int getSearchSelectionEnd() {
        return Math.max(searchSelectionAnchor, searchSelectionCursor);
    }

    public boolean hasSearchSelection() {
        return getSearchSelectionStart() != getSearchSelectionEnd();
    }

    public String getSelectedSearchText() {
        if (!hasSearchSelection()) {
            return "";
        }
        return searchText.substring(getSearchSelectionStart(), getSearchSelectionEnd());
    }

    public void selectAllSearchText() {
        searchSelectionAnchor = 0;
        searchSelectionCursor = searchText.length();
        searchCursor = searchText.length();
    }

    public void setSearchCursor(int cursor, boolean keepSelection) {
        searchCursor = clampSearchIndex(cursor);
        if (keepSelection) {
            searchSelectionCursor = searchCursor;
        } else {
            searchSelectionAnchor = searchCursor;
            searchSelectionCursor = searchCursor;
        }
    }

    public void startSearchSelection(int index) {
        searchCursor = clampSearchIndex(index);
        searchSelectionAnchor = searchCursor;
        searchSelectionCursor = searchCursor;
        searchDragging = true;
    }

    public void updateSearchSelection(int index) {
        if (!searchDragging) return;
        searchCursor = clampSearchIndex(index);
        searchSelectionCursor = searchCursor;
    }

    public void stopSearchSelection() {
        searchDragging = false;
    }

    public boolean isSearchDragging() {
        return searchDragging;
    }

    public void replaceSearchSelection(String text) {
        rememberSearchUndo();
        String insert = sanitizeSearchText(text);
        int selectionStart = getSearchSelectionStart();
        int selectionEnd = getSearchSelectionEnd();
        if (!hasSearchSelection()) {
            selectionStart = searchCursor;
            selectionEnd = searchCursor;
        }
        int available = Math.max(0, ClickGuiLayout.SEARCH_MAX_CHARS - (searchText.length() - (selectionEnd - selectionStart)));
        if (insert.length() > available) {
            insert = insert.substring(0, available);
        }
        searchText = searchText.substring(0, selectionStart) + insert + searchText.substring(selectionEnd);
        searchCursor = selectionStart + insert.length();
        clearSearchSelection();
    }

    private void clearSearchSelection() {
        searchSelectionAnchor = searchCursor;
        searchSelectionCursor = searchCursor;
        searchDragging = false;
    }

    private int clampSearchIndex(int index) {
        return Math.max(0, Math.min(searchText.length(), index));
    }

    private void rememberSearchUndo() {
        undoSearchText = searchText;
    }

    private String sanitizeSearchText(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < text.length() && builder.length() < ClickGuiLayout.SEARCH_MAX_CHARS; i++) {
            char chr = text.charAt(i);
            if (!Character.isISOControl(chr)) {
                builder.append(chr);
            }
        }
        return builder.toString();
    }
}
