package pryaniki.screens.clickgui;

import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.ColorUtil;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Font;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.render.shader.Scissor;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;
import net.minecraft.util.math.MathHelper;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class ClickGuiRenderer {
    private final ClickGuiState state;
    private final ClickGuiSettingRenderer settingRenderer;
    private final int guiScale;

    private static final int ACCENT_COLOR = new Color(74, 158, 255).getRGB();
    private static final int BG_COLOR = new Color(10, 10, 10).getRGB();
    private static final int PANEL_COLOR = new Color(26, 26, 26).getRGB();
    private static final int MODULE_ENABLED_COLOR = new Color(30, 30, 30).getRGB();
    private static final int MODULE_DISABLED_COLOR = new Color(26, 26, 26).getRGB();
    private static final int SEPARATOR_COLOR = new Color(35, 35, 35).getRGB();
    private static final int TEXT_PRIMARY = new Color(235, 235, 238).getRGB();
    private static final int TEXT_SECONDARY = new Color(150, 150, 155).getRGB();
    private static final int TEXT_DISABLED = new Color(120, 120, 125).getRGB();

    public ClickGuiRenderer(ClickGuiState state, ClickGuiSettingRenderer settingRenderer, int guiScale) {
        this.state = state;
        this.settingRenderer = settingRenderer;
        this.guiScale = guiScale;
    }

    public void render(DrawContext context, int mouseX, int mouseY, Window window, float animationProgress) {
        if (window == null) return;

        float alphaMul = MathHelper.clamp(animationProgress, 0.0f, 1.0f);
        int shadeColor = getFadeShadeColor(alphaMul, 120);
        ModuleStructure hoveredModule = null;

        ModuleCategory[] categories = ModuleCategory.values();
        for (int i = 0; i < categories.length; i++) {
            ModuleCategory category = categories[i];
            float panelX = ClickGuiLayout.getCategoryPanelX(state.getX(), i);
            ModuleStructure categoryHoveredModule = renderCategoryPanel(context, mouseX, mouseY, panelX, category, alphaMul, shadeColor);
            if (categoryHoveredModule != null) {
                hoveredModule = categoryHoveredModule;
            }
        }

        renderSearch(context, categories.length, alphaMul, getFadeShadeColor(alphaMul, 95));
        renderDescription(context, window, hoveredModule, alphaMul);
    }

    private ModuleStructure renderCategoryPanel(DrawContext context, int mouseX, int mouseY, float panelX, ModuleCategory category, float alphaMul, int shadeColor) {
        float panelY = state.getY() + state.getRenderOffsetY();
        int panelColorAlpha = applyAlpha(PANEL_COLOR, alphaMul);

        Render2D.rect(panelX, panelY, ClickGuiLayout.WIDTH, ClickGuiLayout.HEIGHT, panelColorAlpha, 8f);

        Render2D.rect(panelX, panelY + 23, ClickGuiLayout.WIDTH, 0.5f, applyAlpha(SEPARATOR_COLOR, alphaMul), 0f);

        String name = getCategoryName(category);
        Font font = Fonts.BOLD;
        float fontSize = 7f;
        float nameWidth = font.getWidth(name, fontSize);
        float textX = panelX + 50 - (nameWidth / 2F);
        font.draw(name, textX, panelY + 9, fontSize, applyAlpha(ACCENT_COLOR, alphaMul));

        String icon = getCategoryIcon(category);
        Font iconFont = Fonts.CATEGORY_ICONS;
        iconFont.draw(icon, panelX + ClickGuiLayout.WIDTH - 15, panelY + 9, fontSize, applyAlpha(ACCENT_COLOR, alphaMul));

        float contentY = ClickGuiLayout.getContentY(panelY);
        float contentHeight = ClickGuiLayout.getContentHeight();
        state.clampScroll(category, contentHeight);
        float moduleY = contentY + state.getScroll(category);
        ModuleStructure hoveredModule = null;

        Scissor.enable(panelX, contentY, ClickGuiLayout.WIDTH, contentHeight, guiScale);

        for (ModuleStructure module : state.getModules(category)) {
            float openProgress = state.getOpenProgress(module);
            float moduleHeight = ClickGuiLayout.getModuleHeight(module, openProgress);

            if (moduleY + moduleHeight + ClickGuiLayout.MODULE_GAP >= contentY && moduleY <= contentY + contentHeight) {
                ModuleStructure moduleHover = renderModule(context, mouseX, mouseY, panelX, moduleY, module, openProgress, moduleHeight, alphaMul, shadeColor);
                if (moduleHover != null) {
                    hoveredModule = moduleHover;
                }
            }

            moduleY += ClickGuiLayout.MODULE_GAP + moduleHeight;
        }

        Scissor.disable();
        return hoveredModule;
    }

    private ModuleStructure renderModule(DrawContext context, int mouseX, int mouseY, float panelX, float moduleY, ModuleStructure module, float openProgress, float moduleHeight, float alphaMul, int shadeColor) {
        renderModuleBackground(panelX, moduleY, moduleHeight, module.isState(), alphaMul, shadeColor);

        String moduleName = module.getName();
        String bindText = "";
        if (state.getBindingModule() == module) {
            bindText = " [...]";
        } else if (module.getKey() != -1) {
            bindText = " [" + getKeyName(module.getKey()) + "]";
        }

        int nameColor = module.isState() ? applyAlpha(TEXT_PRIMARY, alphaMul) : applyAlpha(TEXT_SECONDARY, alphaMul);
        int bindColor = module.isState() ? applyAlpha(TEXT_SECONDARY, alphaMul) : applyAlpha(TEXT_DISABLED, alphaMul);

        Font font = Fonts.BOLD;
        float fontSize = 6f;
        font.draw(moduleName, panelX + ClickGuiLayout.SETTING_LEFT, moduleY + 8, fontSize, nameColor);
        if (!bindText.isEmpty()) {
            float nameWidth = font.getWidth(moduleName, fontSize);
            Fonts.BOLD.draw(bindText, panelX + ClickGuiLayout.SETTING_LEFT + nameWidth, moduleY + 9, 5f, bindColor);
        }

        ModuleStructure hovered = isHovered(mouseX, mouseY, panelX + ClickGuiLayout.MODULE_PADDING, moduleY, ClickGuiLayout.MODULE_INNER_WIDTH, moduleHeight) ? module : null;

        if (openProgress > 0.01f) {
            settingRenderer.render(context, module, panelX, moduleY, openProgress, mouseX, mouseY, state);
        }

        return hovered;
    }

    private void renderModuleBackground(float panelX, float moduleY, float moduleHeight, boolean enabled, float alphaMul, int shadeColor) {
        if (enabled) {
            Render2D.rect(panelX + ClickGuiLayout.MODULE_PADDING, moduleY - 0.5f, ClickGuiLayout.MODULE_INNER_WIDTH, moduleHeight + 1,
                    applyAlpha(darken(MODULE_ENABLED_COLOR, 0.17f), alphaMul), 5f);
            Render2D.rect(panelX + ClickGuiLayout.MODULE_PADDING + 0.5f, moduleY, ClickGuiLayout.MODULE_INNER_WIDTH - 1f, moduleHeight,
                    applyAlpha(MODULE_ENABLED_COLOR, alphaMul), 4f);
            return;
        }

        Render2D.rect(panelX + ClickGuiLayout.MODULE_PADDING, moduleY - 0.5f, ClickGuiLayout.MODULE_INNER_WIDTH, moduleHeight + 1,
                applyAlpha(darken(MODULE_DISABLED_COLOR, 0.10f), alphaMul), 5f);
        Render2D.rect(panelX + ClickGuiLayout.MODULE_PADDING + 0.5f, moduleY, ClickGuiLayout.MODULE_INNER_WIDTH - 1f, moduleHeight,
                applyAlpha(MODULE_DISABLED_COLOR, alphaMul), 4f);
    }

    private void renderSearch(DrawContext context, int categoryCount, float alphaMul, int shadeColor) {
        float searchY = ClickGuiLayout.getSearchY(state.getY() + state.getRenderOffsetY());
        String query = state.getSearchText();
        String tempText = query.isEmpty() ? "Search..." : query;
        float contentWidth = ClickGuiLayout.SEARCH_TEXT_X + Fonts.BOLD.getWidth(tempText, 6f) + ClickGuiLayout.SEARCH_RIGHT_PADDING;
        float searchW = Math.max(ClickGuiLayout.SEARCH_WIDTH, contentWidth);
        float searchX = ClickGuiLayout.getSearchX(state.getX(), categoryCount, searchW);
        float searchH = ClickGuiLayout.SEARCH_HEIGHT;

        int borderColor = applyAlpha(darken(ACCENT_COLOR, 0.12f), alphaMul);
        Render2D.rect(searchX - 0.5f, searchY - 0.5f, searchW + 1f, searchH + 1f, borderColor, 5.5f);
        Render2D.rect(searchX, searchY, searchW, searchH, applyAlpha(darken(MODULE_DISABLED_COLOR, 0.08f), alphaMul), 5f);

        String text = query.isEmpty() ? "Search..." : query;
        int textColor = query.isEmpty()
                ? applyAlpha(TEXT_SECONDARY, alphaMul)
                : applyAlpha(TEXT_PRIMARY, alphaMul);

        float textX = searchX + ClickGuiLayout.SEARCH_TEXT_X;
        float textY = searchY + 6.2f;

        Scissor.enable(textX - 3.0f, searchY, searchW - ClickGuiLayout.SEARCH_TEXT_X - ClickGuiLayout.SEARCH_RIGHT_PADDING + 3.0f, searchH, guiScale);

        if (!query.isEmpty() && state.hasSearchSelection()) {
            int selectionStart = state.getSearchSelectionStart();
            int selectionEnd = state.getSearchSelectionEnd();
            float selectedX = textX + Fonts.BOLD.getWidth(query.substring(0, selectionStart), 6f) - 3.0f;
            float selectedW = Fonts.BOLD.getWidth(query.substring(selectionStart, selectionEnd), 6f) + 4.5f;
            Render2D.rect(selectedX, searchY + 3.8f, selectedW, 10.5f, applyAlpha(new Color(42, 115, 255).getRGB(), alphaMul), 1.5f);
        }

        Fonts.BOLD.draw(text, textX, textY + 1, 6f, textColor);

        long time = System.currentTimeMillis();
        if (state.isSearchActive() && (time / 500L) % 2L == 0L) {
            String beforeCursor = query.substring(0, Math.min(state.getSearchCursor(), query.length()));
            float cursorX = textX + Fonts.BOLD.getWidth(beforeCursor, 6f);
            Render2D.rect(cursorX + 1f, searchY + 4.5f, 0.8f, 9f, applyAlpha(ACCENT_COLOR, alphaMul * 0.9f), 0f);
        }

        Scissor.disable();
    }

    private void renderDescription(DrawContext context, Window window, ModuleStructure hoveredModule, float alphaMul) {
        if (hoveredModule == null) return;

        String description = hoveredModule.getDescription();
        if (description == null || description.isBlank()) return;

        Font descriptionFont = Fonts.BOLD;
        float fontSize = 6f;
        float maxWidth = window.getScaledWidth() - 40.0f;
        List<String> lines = wrapDescription(descriptionFont, description, maxWidth, fontSize);
        if (lines.isEmpty()) return;

        float lineHeight = descriptionFont.getHeight(fontSize) - 2.0f;
        float boxHeight = lines.size() * lineHeight;
        float centerX = window.getScaledWidth() * 0.5f;
        float startY = ClickGuiLayout.getContentY(state.getY() + state.getRenderOffsetY()) - boxHeight - 6.0f;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            float lineX = centerX - descriptionFont.getWidth(line, fontSize) / 2f;
            descriptionFont.draw(line, lineX, startY + i * lineHeight, fontSize,
                    applyAlpha(TEXT_PRIMARY, alphaMul));
        }
    }

    private List<String> wrapDescription(Font font, String text, float maxWidth, float fontSize) {
        List<String> lines = new ArrayList<>();
        String[] words = text.trim().split("\\s+");
        if (words.length == 0) return lines;

        StringBuilder currentLine = new StringBuilder();
        for (String word : words) {
            String candidate = currentLine.isEmpty() ? word : currentLine + " " + word;
            if (font.getWidth(candidate, fontSize) <= maxWidth || currentLine.isEmpty()) {
                currentLine.setLength(0);
                currentLine.append(candidate);
                continue;
            }

            lines.add(currentLine.toString());
            currentLine.setLength(0);
            currentLine.append(word);
        }

        if (!currentLine.isEmpty()) {
            lines.add(currentLine.toString());
        }

        return lines;
    }

    private String getKeyName(int key) {
        if (key == -1) return "None";
        if (key >= 0 && key <= 7) return "M" + (key + 1);
        return switch (key) {
            case 256 -> "Esc";
            case 257 -> "Ent";
            case 258 -> "Tab";
            case 259 -> "Bck";
            case 260 -> "Ins";
            case 261 -> "Del";
            case 262 -> "Rgt";
            case 263 -> "Lft";
            case 264 -> "Dwn";
            case 265 -> "Up";
            case 340 -> "Shft";
            case 341 -> "Ctrl";
            case 342 -> "Alt";
            case 344 -> "F4";
            default -> {
                if (key >= 290 && key <= 323) yield "F" + (key - 289);
                if (key >= 32 && key <= 96) yield String.valueOf((char) key);
                yield "K" + key;
            }
        };
    }

    private String getCategoryName(ModuleCategory category) {
        return switch (category) {
            case COMBAT -> "Combat";
            case MOVEMENT -> "Movement";
            case RENDER -> "Render";
            case PLAYER -> "Player";
            case MISC -> "Other";
        };
    }

    private String getCategoryIcon(ModuleCategory category) {
        return switch (category) {
            case COMBAT -> "c";
            case MOVEMENT -> "m";
            case RENDER -> "v";
            case PLAYER -> "u";
            case MISC -> "g";
        };
    }

    private static int getFadeShadeColor(float alphaMul, int maxAlpha) {
        int alpha = MathHelper.clamp((int) ((1.0f - alphaMul) * maxAlpha), 0, 255);
        return new Color(0, 0, 0, alpha).getRGB();
    }

    private boolean isHovered(double mouseX, double mouseY, float x, float y, float w, float h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    private int applyAlpha(int color, float alphaMul) {
        int a = (int) (((color >> 24) & 0xFF) * alphaMul);
        return (a << 24) | (color & 0x00FFFFFF);
    }

    private int darken(int color, float factor) {
        int r = (int) (((color >> 16) & 0xFF) * (1f - factor));
        int g = (int) (((color >> 8) & 0xFF) * (1f - factor));
        int b = (int) ((color & 0xFF) * (1f - factor));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}
