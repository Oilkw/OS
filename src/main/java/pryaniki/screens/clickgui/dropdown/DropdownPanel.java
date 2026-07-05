package pryaniki.screens.clickgui.dropdown;

import net.minecraft.client.gui.DrawContext;
import org.lwjgl.glfw.GLFW;
import pryaniki.IMinecraft;
import pryaniki.Initialization;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.screens.clickgui.ClickGuiStyle;
import pryaniki.modules.module.setting.SettingComponentAdder;
import pryaniki.screens.clickgui.impl.settingsrender.CheckboxComponent;
import pryaniki.screens.clickgui.impl.settingsrender.ColorComponent;
import pryaniki.screens.clickgui.impl.settingsrender.MultiSelectComponent;
import pryaniki.screens.clickgui.impl.settingsrender.SelectComponent;
import pryaniki.util.animations.Easings;
import pryaniki.util.animations.SmoothAnimation;
import pryaniki.util.interfaces.AbstractSettingComponent;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.FontRenderer;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.render.shader.Scissor;
import pryaniki.util.string.KeyHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DropdownPanel implements IMinecraft {
    private static final float HEADER_HEIGHT = 24f;
    private static final float SEPARATOR_HEIGHT = 0f;
    private static final float ITEM_HEIGHT = 20f;
    private static final float ITEM_SPACING = 2f;
    private static final float PANEL_RADIUS = 10f;
    private static final boolean EXPENSIVE_BLUR = false;

    private final ModuleCategory category;
    private final SmoothAnimation swapAnimation = new SmoothAnimation();

    private List<ModuleStructure> modules = new ArrayList<>();
    private final List<ModuleStructure> filteredModules = new ArrayList<>();
    private final Map<ModuleStructure, String> moduleSearchNames = new IdentityHashMap<>();
    private String cachedSearchText = null;
    private ModuleStructure selectedModule;
    private ModuleStructure bindingModule;
    private final List<AbstractSettingComponent> settingComponents = new ArrayList<>();

    private float x;
    private float y;
    private float width;
    private float height;

    private double moduleScroll;
    private double moduleScrollTarget;
    private double settingsScroll;
    private double settingsScrollTarget;

    private float lastMouseX;
    private float lastMouseY;
    private int lastGuiScale = 1;
    private String lastSearch = "";

    public DropdownPanel(ModuleCategory category) {
        this.category = category;
        this.swapAnimation.set(0);
    }

    public void updateModules(List<ModuleStructure> modules) {
        this.modules = new ArrayList<>(modules);
        this.modules.sort(Comparator.comparing(ModuleStructure::getName));
        this.moduleSearchNames.clear();
        for (ModuleStructure module : this.modules) {
            String name = module.getName();
            String normalized = name == null ? "" : name.toLowerCase(Locale.ROOT);
            this.moduleSearchNames.put(module, normalized + '|' + normalized.replace(" ", ""));
        }
        this.cachedSearchText = null;
        this.filteredModules.clear();
        if (selectedModule != null && !this.modules.contains(selectedModule)) {
            selectedModule = null;
            settingComponents.clear();
        }
    }

    public ModuleCategory getCategory() {
        return category;
    }

    public ModuleStructure getBindingModule() {
        return bindingModule;
    }

    public void layout(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public void render(DrawContext context, float mouseX, float mouseY, int guiScale, float alpha, String searchText, float delta) {
        this.lastMouseX = mouseX;
        this.lastMouseY = mouseY;
        this.lastGuiScale = guiScale;
        this.lastSearch = searchText == null ? "" : searchText;

        float swapTarget = selectedModule != null ? 1f : 0f;
        swapAnimation.run(swapTarget, 0.25, Easings.EXPO_OUT, true);
        swapAnimation.update();
        float swap = swapAnimation.get();

        renderPanelBackground(alpha);
        renderHeader(alpha);

        float bodyY = y + HEADER_HEIGHT + SEPARATOR_HEIGHT;
        float bodyH = height - HEADER_HEIGHT - SEPARATOR_HEIGHT;

        float listX = x - width * swap;
        float settingsX = x + width * (1f - swap);

        if (swap < 0.999f) {
            renderModuleList(context, listX, bodyY, width, bodyH, mouseX, mouseY, alpha, lastSearch);
        }

        if (swap > 0.001f) {
            renderSettings(context, settingsX, y, width, height, mouseX, mouseY, alpha, delta);
        }
    }

    private void renderPanelBackground(float alpha) {
        int blurBaseAlpha = 140;
        int outerBaseAlpha = 180;

        if (EXPENSIVE_BLUR && (int) (blurBaseAlpha * alpha) > 0) {
            Render2D.blur(x, y, width, height, 18f, PANEL_RADIUS, ClickGuiStyle.panelOuterFill(alpha, 140));
        }

        Render2D.rect(x + 1.8f, y + 2.4f, width, height, argb((int) (55 * alpha), 0, 0, 0), PANEL_RADIUS);
        Render2D.outline(x, y, width, height, 0.55f, ClickGuiStyle.panelOutline(alpha, 115), PANEL_RADIUS);
        Render2D.rect(x + 0.8f, y + 0.8f, width - 1.6f, height - 1.6f,
                ClickGuiStyle.panelOuterFill(alpha, outerBaseAlpha), PANEL_RADIUS - 1f);

        int top = ClickGuiStyle.panelInnerTop(alpha, 205);
        int center = ClickGuiStyle.panelOuterFill(alpha, 190);
        int bottom = ClickGuiStyle.panelInnerBottom(alpha, 205);
        Render2D.gradientRect9(x + 2f, y + 2f, width - 4f, height - 4f,
                top, top, top,
                center, center, center,
                bottom, bottom, bottom,
                PANEL_RADIUS - 2f);
    }

    private void renderHeader(float alpha) {
        int textAlpha = (int) (220 * alpha);
        float textY = y + (HEADER_HEIGHT - Fonts.BOLD.getHeight(7)) / 2f;
        Fonts.BOLD.draw(category.getReadableName(), x + 10, textY + 1, 7, argb(textAlpha, 230, 230, 230));
        Render2D.rect(x + 10, y + HEADER_HEIGHT - 2.5f, width - 20, 0.5f, ClickGuiStyle.separator(alpha, 85), 0);

    }

    private void renderModuleList(DrawContext context, float listX, float bodyY, float bodyW, float bodyH,
                                  float mouseX, float mouseY, float alpha, String searchText) {
        List<ModuleStructure> filtered = filterModules(searchText);
        float contentHeight = filtered.size() * (ITEM_HEIGHT + ITEM_SPACING);
        float maxScroll = Math.max(0, contentHeight - bodyH);

        moduleScrollTarget = clamp(moduleScrollTarget, 0, maxScroll);
        moduleScroll += (moduleScrollTarget - moduleScroll) * 0.2;

        Scissor.enable(x, bodyY, width, bodyH, lastGuiScale);

        float startY = bodyY - (float) moduleScroll;
        float itemX = listX + 6;
        float itemW = bodyW - 12;

        FontRenderer fontRenderer = Initialization.getInstance().getManager().getRenderCore().getFontRenderer();
        fontRenderer.beginBatch();
        try {
            for (int i = 0; i < filtered.size(); i++) {
                ModuleStructure module = filtered.get(i);
                float itemY = startY + i * (ITEM_HEIGHT + ITEM_SPACING);

                if (itemY + ITEM_HEIGHT < bodyY || itemY > bodyY + bodyH) continue;

                boolean hovered = isHovered(mouseX, mouseY, itemX, itemY, itemW, ITEM_HEIGHT);
                boolean enabled = module.isState();

                int outlineBaseAlpha = hovered ? 135 : 80;

                if (hovered) {
                    Render2D.rect(itemX, itemY, itemW, ITEM_HEIGHT, ClickGuiStyle.itemFill(true, alpha, 70), 6);
                    Render2D.outline(itemX, itemY, itemW, ITEM_HEIGHT, 0.5f, ClickGuiStyle.itemOutline(true, alpha, outlineBaseAlpha), 6);
                } else if (enabled) {
                    Render2D.rect(itemX, itemY, itemW, ITEM_HEIGHT, ClickGuiStyle.itemFill(false, alpha, 44), 6);
                }

                int textAlpha = (int) (200 * alpha);
                int textColor = enabled ? argb(textAlpha, 235, 235, 235) : argb(textAlpha, 180, 180, 180);
                Fonts.BOLD.draw(module.getName(), itemX + 12, itemY + (ITEM_HEIGHT - Fonts.BOLD.getHeight(6)) / 2f, 6, textColor);

                String keyText = null;
                if (bindingModule == module) {
                    keyText = "...";
                } else if (module.getKey() != GLFW.GLFW_KEY_UNKNOWN && module.getKey() != -1) {
                    keyText = KeyHelper.getKeyName(module.getKey());
                }

                if (keyText != null) {
                    float keyWidth = Fonts.BOLD.getWidth(keyText, 5);
                    Fonts.BOLD.draw(keyText, itemX + itemW - keyWidth - 8, itemY + (ITEM_HEIGHT - Fonts.BOLD.getHeight(5)) / 2f, 5,
                            argb((int) (170 * alpha), 150, 150, 150));
                } else if (!module.settings().isEmpty()) {
                    Fonts.BOLD.draw("...", itemX + itemW - 12, itemY + (ITEM_HEIGHT - Fonts.BOLD.getHeight(6)) / 2f - 1, 6,
                            argb((int) (140 * alpha), 140, 140, 140));
                }
            }
        } finally {
            fontRenderer.endBatch();
            Scissor.disable();
        }
    }

    private void renderSettings(DrawContext context, float settingsX, float baseY, float w, float h,
                                float mouseX, float mouseY, float alpha, float delta) {
        float backHeight = 20f;
        float backY = baseY + HEADER_HEIGHT;

        Render2D.rect(settingsX + 2, backY + 1, w - 4, backHeight - 2,
                ClickGuiStyle.itemFill(false, alpha, 60), 6);

        Fonts.BOLD.draw("< Back", settingsX + 10, backY + (backHeight - Fonts.BOLD.getHeight(6)) / 2f,
                6, argb((int) (200 * alpha), 190, 190, 190));

        if (selectedModule != null) {
            float titleX = settingsX + w - 10 - Fonts.BOLD.getWidth(selectedModule.getName(), 6);
            Fonts.BOLD.draw(selectedModule.getName(), titleX, backY + (backHeight - Fonts.BOLD.getHeight(6)) / 2f, 6,
                    argb((int) (180 * alpha), 160, 160, 160));
        }

        float bodyY = backY + backHeight + 2;
        float bodyH = h - HEADER_HEIGHT - backHeight - 4;

        float contentHeight = 0f;
        for (AbstractSettingComponent c : settingComponents) {
            if (!c.getSetting().isVisible()) continue;
            contentHeight += getComponentBaseHeight(c) + 2f;
        }

        float maxScroll = Math.max(0, contentHeight - bodyH);
        settingsScrollTarget = clamp(settingsScrollTarget, 0, maxScroll);
        settingsScroll += (settingsScrollTarget - settingsScroll) * 0.2;

        float padding = 6f;
        float posY = bodyY - (float) settingsScroll;

        Scissor.enable(x, bodyY, width, bodyH, lastGuiScale);

        for (AbstractSettingComponent c : settingComponents) {
            if (!c.getSetting().isVisible()) continue;
            float componentHeight = getComponentBaseHeight(c);

            if (posY + componentHeight < bodyY || posY > bodyY + bodyH) {
                posY += componentHeight + 2f;
                continue;
            }

            c.position(settingsX + padding, posY);
            c.size(w - padding * 2, getComponentCollapsedHeight(c));
            c.setAlphaMultiplier(alpha);

            c.render(context, (int) mouseX, (int) mouseY, delta);
            posY += componentHeight + 2f;
        }

        Scissor.disable();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isHovered(mouseX, mouseY, x, y, width, height)) {
            return false;
        }

        if (selectedModule != null) {
            float backY = y + HEADER_HEIGHT;
            float backHeight = 20f;
            if (isHovered(mouseX, mouseY, x, backY, width, backHeight)) {
                selectedModule = null;
                settingComponents.clear();
                return true;
            }
        }

        float swap = swapAnimation.get();
        boolean showModules = swap < 0.999f;
        boolean showSettings = swap > 0.001f && selectedModule != null;

        if (showModules) {
            float bodyY = y + HEADER_HEIGHT + SEPARATOR_HEIGHT;
            float bodyH = height - HEADER_HEIGHT - SEPARATOR_HEIGHT;
            float itemX = x + 6;
            float itemW = width - 12;
            float startY = bodyY - (float) moduleScroll;
            List<ModuleStructure> filtered = filterModules(lastSearch);

            for (int i = 0; i < filtered.size(); i++) {
                ModuleStructure module = filtered.get(i);
                float itemY = startY + i * (ITEM_HEIGHT + ITEM_SPACING);
                if (!isHovered(mouseX, mouseY, itemX, itemY, itemW, ITEM_HEIGHT)) continue;

                if (button == 0) {
                    module.switchState();
                    return true;
                }
                if (button == 1) {
                    if (!module.settings().isEmpty()) {
                        selectModule(module);
                    }
                    return true;
                }
                if (button == 2) {
                    bindingModule = module;
                    return true;
                }
            }
        }

        if (showSettings) {
            for (AbstractSettingComponent c : settingComponents) {
                if (!c.getSetting().isVisible()) continue;
                if (c.mouseClicked(mouseX, mouseY, button)) {
                    return true;
                }
            }
        }

        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (selectedModule != null) {
            for (AbstractSettingComponent c : settingComponents) {
                if (!c.getSetting().isVisible()) continue;
                if (c.mouseReleased(mouseX, mouseY, button)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double vertical) {
        if (!isHovered(mouseX, mouseY, x, y, width, height)) {
            return false;
        }

        float swap = swapAnimation.get();
        boolean showSettings = swap > 0.5f && selectedModule != null;

        float bodyY = y + HEADER_HEIGHT + SEPARATOR_HEIGHT;
        float bodyH = height - HEADER_HEIGHT - SEPARATOR_HEIGHT;

        if (showSettings) {
            float backHeight = 20f;
            float settingsY = y + HEADER_HEIGHT + backHeight + 2;
            float settingsH = height - HEADER_HEIGHT - backHeight - 4;

            if (isHovered(mouseX, mouseY, x, settingsY, width, settingsH)) {
                settingsScrollTarget -= vertical * 12;
                return true;
            }
        } else {
            if (isHovered(mouseX, mouseY, x, bodyY, width, bodyH)) {
                moduleScrollTarget -= vertical * 12;
                return true;
            }
        }
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (bindingModule != null) {
            if (keyCode == GLFW.GLFW_KEY_DELETE || keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                bindingModule.setKey(GLFW.GLFW_KEY_UNKNOWN);
            } else {
                bindingModule.setKey(keyCode);
            }
            bindingModule = null;
            return true;
        }

        if (selectedModule != null) {
            for (AbstractSettingComponent c : settingComponents) {
                if (!c.getSetting().isVisible()) continue;
                if (c.keyPressed(keyCode, scanCode, modifiers)) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean charTyped(char chr, int modifiers) {
        if (selectedModule != null) {
            for (AbstractSettingComponent c : settingComponents) {
                if (!c.getSetting().isVisible()) continue;
                if (c.charTyped(chr, modifiers)) {
                    return true;
                }
            }
        }
        return false;
    }

    public void tick() {
        for (AbstractSettingComponent c : settingComponents) {
            c.tick();
        }
    }

    private void selectModule(ModuleStructure module) {
        if (module == null || module == selectedModule) return;
        if (module.settings().isEmpty()) return;
        selectedModule = module;
        settingComponents.clear();
        new SettingComponentAdder().addSettingComponent(module.settings(), settingComponents);
        settingsScroll = 0;
        settingsScrollTarget = 0;
    }

    private List<ModuleStructure> filterModules(String searchText) {
        String needle = searchText == null ? "" : searchText.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return modules;
        }
        if (needle.equals(cachedSearchText)) {
            return filteredModules;
        }

        cachedSearchText = needle;
        filteredModules.clear();
        for (ModuleStructure m : modules) {
            String searchName = moduleSearchNames.get(m);
            if (searchName != null && searchName.contains(needle)) {
                filteredModules.add(m);
            }
        }
        return filteredModules;
    }

    private float getComponentBaseHeight(AbstractSettingComponent c) {
        if (c instanceof SelectComponent select) return select.getTotalHeight();
        if (c instanceof MultiSelectComponent multi) return multi.getTotalHeight();
        if (c instanceof ColorComponent color) return color.getTotalHeight();
        if (c instanceof CheckboxComponent) return 19f;
        return 16f;
    }

    private float getComponentCollapsedHeight(AbstractSettingComponent c) {
        if (c instanceof CheckboxComponent) return 19f;
        return 16f;
    }

    private boolean isHovered(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    private static int argb(int alpha, int red, int green, int blue) {
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
