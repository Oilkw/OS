package pryaniki.screens.clickgui;

import pryaniki.IMinecraft;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.Setting;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.modules.module.setting.implement.TextSetting;
import pryaniki.util.render.font.Fonts;
import net.minecraft.client.util.Window;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class ClickGuiInputHandler implements IMinecraft {
    private final ClickGuiState state;

    public ClickGuiInputHandler(ClickGuiState state) {
        this.state = state;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button, Window window) {
        if (window != null && button == 0) {
            int categoryCount = ModuleCategory.values().length;
            String query = state.getSearchText();
            String tempText = query.isEmpty() ? "Search..." : query;
            float contentWidth = ClickGuiLayout.SEARCH_TEXT_X + Fonts.BOLD.getWidth(tempText, 6f) + ClickGuiLayout.SEARCH_RIGHT_PADDING;
            float searchW = Math.max(ClickGuiLayout.SEARCH_WIDTH, contentWidth);
            float searchX = ClickGuiLayout.getSearchX(state.getX(), categoryCount, searchW);
            float searchY = ClickGuiLayout.getSearchY(state.getY() + state.getRenderOffsetY());
            boolean searchHovered = isHovered(mouseX, mouseY, searchX, searchY, searchW, ClickGuiLayout.SEARCH_HEIGHT);
            state.setSearchActive(searchHovered);
            if (searchHovered) {
                state.setEditingTextSetting(null);
                state.startSearchSelection(getSearchIndexAt(mouseX, searchX));
                return true;
            }
        }

        if (state.getBindingModule() != null && button >= 2) {
            state.getBindingModule().setKey(createMouseBind(button));
            state.setBindingModule(null);
            return true;
        }

        if (state.getBindingSetting() != null && button >= 2) {
            state.getBindingSetting().setKey(createMouseBind(button));
            state.setBindingSetting(null);
            return true;
        }

        state.setEditingTextSetting(null);

        ModuleCategory[] categories = ModuleCategory.values();
        for (int i = 0; i < categories.length; i++) {
            ModuleCategory category = categories[i];
            float panelX = ClickGuiLayout.getCategoryPanelX(state.getX(), i);
            float contentY = ClickGuiLayout.getContentY(state.getY() + state.getRenderOffsetY());
            float contentHeight = ClickGuiLayout.getContentHeight();

            if (!isHovered(mouseX, mouseY, panelX, contentY, ClickGuiLayout.WIDTH, contentHeight)) continue;

            float moduleY = contentY + state.getScroll(category);
            for (ModuleStructure module : state.getModules(category)) {
                float openProgress = state.getOpenProgress(module);
                float moduleHeight = ClickGuiLayout.getModuleHeight(module, openProgress);

                if (isHovered(mouseX, mouseY, panelX + ClickGuiLayout.MODULE_PADDING, moduleY, ClickGuiLayout.MODULE_INNER_WIDTH, ClickGuiLayout.MODULE_HEADER_HEIGHT)) {
                    if (button == 0) {
                        module.switchState();
                        return true;
                    }
                    if (button == 1) {
                        state.setSearchActive(false);
                        return true;
                    }
                    if (button == 2) {
                        state.setBindingModule(module);
                        return true;
                    }
                    return true;
                }

                if (module.isState() && openProgress > 0.1f) {
                    List<Setting> settings = module.settings();
                    if (settings != null && handleSettingClick(mouseX, mouseY, button, panelX, moduleY, settings)) {
                        return true;
                    }
                }

                moduleY += ClickGuiLayout.MODULE_GAP + moduleHeight;
            }
        }

        return false;
    }

    public boolean mouseReleased(int button) {
        state.stopSearchSelection();
        if (button == 0) {
            for (ModuleStructure module : state.getAllModules()) {
                List<Setting> settings = module.settings();
                if (settings == null) continue;
                for (Setting setting : settings) {
                    if (setting instanceof SliderSettings sliderSetting) {
                        state.endSliderDrag(sliderSetting);
                    }
                }
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double verticalAmount) {
        ModuleCategory[] categories = ModuleCategory.values();
        for (int i = 0; i < categories.length; i++) {
            ModuleCategory category = categories[i];
            float panelX = ClickGuiLayout.getCategoryPanelX(state.getX(), i);
            float contentY = ClickGuiLayout.getContentY(state.getY() + state.getRenderOffsetY());
            float contentHeight = ClickGuiLayout.getContentHeight();
            if (isHovered(mouseX, mouseY, panelX, contentY, ClickGuiLayout.WIDTH, contentHeight)) {
                state.addScroll(category, verticalAmount, contentHeight);
                return true;
            }
        }
        return false;
    }

    public boolean keyPressed(int keyCode, int modifiers) {
        if (state.getEditingTextSetting() != null) {
            TextSetting textSetting = state.getEditingTextSetting();
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                state.setEditingTextSetting(null);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                String current = textSetting.getText();
                if (current != null && !current.isEmpty()) {
                    textSetting.setText(current.substring(0, current.length() - 1));
                }
                return true;
            }
            return true;
        }

        if (state.isSearchActive()) {
            if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
                if (keyCode == GLFW.GLFW_KEY_A) {
                    state.selectAllSearchText();
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_C) {
                    if (state.hasSearchSelection()) {
                        mc.keyboard.setClipboard(state.getSelectedSearchText());
                    }
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_V) {
                    state.replaceSearchSelection(mc.keyboard.getClipboard());
                    return true;
                }
                if (keyCode == GLFW.GLFW_KEY_Z) {
                    state.restoreSearchUndo();
                    return true;
                }
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                state.setSearchActive(false);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                state.removeLastSearchChar();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_DELETE) {
                state.clearSearchText();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_LEFT) {
                state.setSearchCursor(state.getSearchCursor() - 1, (modifiers & GLFW.GLFW_MOD_SHIFT) != 0);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_RIGHT) {
                state.setSearchCursor(state.getSearchCursor() + 1, (modifiers & GLFW.GLFW_MOD_SHIFT) != 0);
                return true;
            }
        }

        if (state.getBindingModule() != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                state.setBindingModule(null);
            } else if (keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                state.getBindingModule().setKey(-1);
                state.setBindingModule(null);
            } else {
                state.getBindingModule().setKey(keyCode);
                state.setBindingModule(null);
            }
            return true;
        }

        if (state.getBindingSetting() != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                state.setBindingSetting(null);
            } else if (keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                state.getBindingSetting().setKey(-1);
                state.setBindingSetting(null);
            } else {
                state.getBindingSetting().setKey(keyCode);
                state.setBindingSetting(null);
            }
            return true;
        }

        return false;
    }

    public boolean charTyped(char chr) {
        if (state.getEditingTextSetting() != null) {
            if (!Character.isISOControl(chr)) {
                TextSetting textSetting = state.getEditingTextSetting();
                String current = textSetting.getText();
                if (current == null) current = "";
                textSetting.setText(current + chr);
            }
            return true;
        }

        if (!state.isSearchActive()) return false;
        state.appendSearchChar(chr);
        return true;
    }

    private int getSearchIndexAt(double mouseX, float searchX) {
        String text = state.getSearchText();
        float textX = searchX + ClickGuiLayout.SEARCH_TEXT_X;
        float localX = (float) mouseX - textX;
        if (localX <= 0f || text.isEmpty()) return 0;

        float fontSize = 6f;
        for (int i = 1; i <= text.length(); i++) {
            float previousWidth = Fonts.BOLD.getWidth(text.substring(0, i - 1), fontSize);
            float currentWidth = Fonts.BOLD.getWidth(text.substring(0, i), fontSize);
            float midpoint = previousWidth + (currentWidth - previousWidth) * 0.5f;
            if (localX < midpoint) return i - 1;
        }
        return text.length();
    }

    private int createMouseBind(int button) {
        return button;
    }

    private boolean isHovered(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    private boolean handleSettingClick(double mouseX, double mouseY, int button, float panelX, float moduleY, List<Setting> settings) {
        float settingYoffset = ClickGuiLayout.SETTING_START_Y;
        for (Setting setting : settings) {
            if (setting == null || !setting.isVisible()) continue;

            float settingY = moduleY + settingYoffset + ClickGuiLayout.SETTING_PADDING;
            if (setting instanceof BooleanSetting booleanSetting) {
                if (button == 0 && isHovered(mouseX, mouseY, panelX + 75, settingY - 2, 16, 10)) {
                    booleanSetting.setValue(!booleanSetting.isValue());
                    return true;
                }
                settingYoffset += 12f;
            } else if (setting instanceof TextSetting textSetting) {
                float boxWidth = ClickGuiLayout.TEXT_SETTING_WIDTH;
                float boxX = panelX + 49f;
                if (button == 0 && isHovered(mouseX, mouseY, boxX, settingY - 2.5f, boxWidth, 9)) {
                    state.setSearchActive(false);
                    state.stopSearchSelection();
                    state.setEditingTextSetting(textSetting);
                    return true;
                }
                settingYoffset += 12f;
            } else if (setting instanceof SliderSettings sliderSetting) {
                if (button == 0 && isHovered(mouseX, mouseY, panelX + ClickGuiLayout.SETTING_LEFT, settingY + 9, ClickGuiLayout.SLIDER_WIDTH, 6)) {
                    sliderSetting.setValue(state.getSliderValue(sliderSetting, panelX + ClickGuiLayout.SETTING_LEFT, mouseX));
                    state.beginSliderDrag(sliderSetting, mouseX);
                    return true;
                }
                settingYoffset += 22f;
            } else if (setting instanceof SelectSetting selectSetting) {
                if (button == 1 && isHovered(mouseX, mouseY, panelX + ClickGuiLayout.SETTING_LEFT, settingY, ClickGuiLayout.CLICKABLE_WIDTH, 10)) {
                    state.toggleModeSettingOpen(selectSetting);
                    return true;
                }
                float selectOpenProgress = state.getModeSettingOpenProgress(selectSetting);
                if (selectOpenProgress > 0.1f) {
                    float modeY = settingY + 10;
                    for (String mode : selectSetting.getList()) {
                        if (button == 0 && isHovered(mouseX, mouseY, panelX + ClickGuiLayout.SETTING_LEFT, modeY - 2, ClickGuiLayout.CLICKABLE_WIDTH, 10)) {
                            selectSetting.selected(mode);
                            return true;
                        }
                        modeY += 10f;
                    }
                }
                settingYoffset += ClickGuiLayout.calculateSelectSettingHeight(selectSetting, selectOpenProgress);
            } else if (setting instanceof MultiSelectSetting multiSelectSetting) {
                float listY = settingY + 10;
                for (String entry : multiSelectSetting.getList()) {
                    if (button == 0 && isHovered(mouseX, mouseY, panelX + ClickGuiLayout.SETTING_LEFT, listY - 2, ClickGuiLayout.CLICKABLE_WIDTH, 10)) {
                        if (multiSelectSetting.isSelected(entry)) {
                            List<String> selected = new java.util.ArrayList<>(multiSelectSetting.getSelected());
                            selected.remove(entry);
                            multiSelectSetting.setSelected(selected);
                        } else {
                            List<String> selected = new java.util.ArrayList<>(multiSelectSetting.getSelected());
                            selected.add(entry);
                            multiSelectSetting.setSelected(selected);
                        }
                        return true;
                    }
                    listY += 10f;
                }
                settingYoffset += ClickGuiLayout.calculateMultiSelectSettingHeight(multiSelectSetting);
            } else if (setting instanceof BindSetting bindSetting) {
                String bindString = state.getBindingSetting() == bindSetting ? "..." : getBindName(bindSetting.getKey());
                float bindWidth = Fonts.BOLD.getWidth(bindString, 5f) + 6f;
                float bindX = panelX + ClickGuiLayout.SETTING_RIGHT - bindWidth;
                if (button == 0 && isHovered(mouseX, mouseY, bindX, settingY - 2.5f, bindWidth, 9)) {
                    state.setBindingSetting(bindSetting);
                    return true;
                }
                settingYoffset += 12f;
            } else {
                settingYoffset += 12f;
            }
        }
        return false;
    }

    private String getBindName(int key) {
        if (key == -1) return "None";
        if (key >= 0 && key <= 7) return "Mouse" + (key + 1);
        return switch (key) {
            case 256 -> "Esc";
            case 257 -> "Enter";
            case 258 -> "Tab";
            case 259 -> "Back";
            case 260 -> "Ins";
            case 261 -> "Del";
            case 262 -> "Right";
            case 263 -> "Left";
            case 264 -> "Down";
            case 265 -> "Up";
            case 340 -> "Shift";
            case 341 -> "Ctrl";
            case 342 -> "Alt";
            case 344 -> "F4";
            default -> {
                if (key >= 290 && key <= 323) yield "F" + (key - 289);
                if (key >= 32 && key <= 96) yield String.valueOf((char) key);
                yield "Key" + key;
            }
        };
    }
}
