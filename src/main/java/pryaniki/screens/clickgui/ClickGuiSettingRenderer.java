package pryaniki.screens.clickgui;

import pryaniki.IMinecraft;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.setting.Setting;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.modules.module.setting.implement.TextSetting;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Font;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.render.shader.Scissor;
import net.minecraft.client.gui.DrawContext;

import java.awt.*;
import java.util.List;

public class ClickGuiSettingRenderer implements IMinecraft {
    private static final float HOVER_SCROLL_OVERFLOW_THRESHOLD = 6.0f;

    private static final int ACCENT_COLOR = new Color(91, 63, 212).getRGB();
    private static final int TEXT_PRIMARY = new Color(245, 245, 248).getRGB();
    private static final int TEXT_SECONDARY = new Color(186, 186, 194).getRGB();
    private static final int SLIDER_BG = new Color(50, 53, 55).getRGB();
    private static final int TOGGLE_OFF_BG = new Color(50, 53, 55).getRGB();
    private static final int BIND_BG = new Color(35, 38, 40).getRGB();
    private static final int BIND_TEXT = new Color(140, 139, 145).getRGB();
    private static final int SETTINGS_BG = new Color(24, 27, 28).getRGB();

    public void render(DrawContext context, ModuleStructure module, float panelX, float moduleY, float openProgress, double mouseX, double mouseY, ClickGuiState state) {
        List<Setting> settings = module.settings();
        if (settings == null || settings.isEmpty() || openProgress <= 0.01f) return;

        float maxSettingHeight = ClickGuiLayout.calculateSettingsHeight(module);
        float settingsClipY = moduleY + ClickGuiLayout.SETTING_START_Y;
        float settingsClipHeight = maxSettingHeight * openProgress;

        int guiScale = mc.getWindow().calculateScaleFactor(mc.options.getGuiScale().getValue(), mc.forcesUnicodeFont());
        Scissor.enable(panelX + ClickGuiLayout.MODULE_PADDING, settingsClipY, ClickGuiLayout.MODULE_INNER_WIDTH, settingsClipHeight, guiScale);

        float settingYoffset = ClickGuiLayout.SETTING_START_Y;
        for (Setting setting : settings) {
            if (setting == null || !setting.isVisible()) continue;

            float settingY = moduleY + settingYoffset + ClickGuiLayout.SETTING_PADDING;
            int alpha = (int) (255 * openProgress);

            if (setting instanceof BooleanSetting booleanSetting) {
                renderBooleanSetting(context, panelX, settingY, alpha, mouseX, mouseY, booleanSetting, state);
                settingYoffset += 12f;
            } else if (setting instanceof TextSetting textSetting) {
                renderTextSetting(context, panelX, settingY, alpha, mouseX, mouseY, textSetting, state);
                settingYoffset += 12f;
            } else if (setting instanceof SliderSettings sliderSetting) {
                renderSliderSetting(context, panelX, settingY, alpha, mouseX, mouseY, sliderSetting, state);
                settingYoffset += 22f;
            } else if (setting instanceof SelectSetting selectSetting) {
                float selectOpenProgress = state.getModeSettingOpenProgress(selectSetting);
                renderSelectSetting(context, panelX, settingY, alpha, mouseX, mouseY, selectSetting, selectOpenProgress, state);
                settingYoffset += ClickGuiLayout.calculateSelectSettingHeight(selectSetting, selectOpenProgress);
            } else if (setting instanceof MultiSelectSetting multiSelectSetting) {
                renderMultiSelectSetting(context, panelX, settingY, alpha, mouseX, mouseY, multiSelectSetting, state);
                settingYoffset += ClickGuiLayout.calculateMultiSelectSettingHeight(multiSelectSetting);
            } else if (setting instanceof BindSetting bindSetting) {
                renderBindSetting(context, panelX, settingY, alpha, mouseX, mouseY, bindSetting, state);
                settingYoffset += 12f;
            } else {
                settingYoffset += 12f;
            }
        }

        Scissor.disable();
    }

    private void renderBooleanSetting(DrawContext context, float panelX, float settingY, int alpha, double mouseX, double mouseY, BooleanSetting booleanSetting, ClickGuiState state) {
        ClickGuiAnimation backgroundAnimation = state.getBooleanBackgroundAnimation(booleanSetting);
        ClickGuiAnimation circleAnimation = state.getBooleanCircleAnimation(booleanSetting);
        backgroundAnimation.update(booleanSetting.isValue() ? 1f : 0f);
        circleAnimation.update(booleanSetting.isValue() ? 1f : 0f);

        float backgroundProgress = backgroundAnimation.getValue();
        float circleProgress = circleAnimation.getValue();

        Color offColor = new Color(TOGGLE_OFF_BG);
        Color onColor = new Color(ACCENT_COLOR);
        int r = (int) (offColor.getRed() + (onColor.getRed() - offColor.getRed()) * backgroundProgress);
        int g = (int) (offColor.getGreen() + (onColor.getGreen() - offColor.getGreen()) * backgroundProgress);
        int b = (int) (offColor.getBlue() + (onColor.getBlue() - offColor.getBlue()) * backgroundProgress);
        int interpolatedColor = new Color(r, g, b, alpha).getRGB();

        float maxWidth = (panelX + 73f) - (panelX + ClickGuiLayout.SETTING_LEFT);
        drawTextWithScroll(Fonts.BOLD, context, booleanSetting.getName(), panelX + ClickGuiLayout.SETTING_LEFT, settingY, maxWidth, applyAlpha(TEXT_PRIMARY, alpha), mouseX, mouseY, state, getSettingTextKey(booleanSetting), 6f);

        Render2D.rect(panelX + 75, settingY - 2, 16, 9, interpolatedColor, 3.5f);

        float circleX = panelX + 79.5f + (circleProgress * 6.2f);
        float squish = 1f - 0.35f * (float) Math.sin(circleProgress * Math.PI);
        float circleHeight = 7f * squish;
        float circleY = settingY + 0.5f + (7f - circleHeight) / 2f;
        Render2D.rect(circleX, circleY, 7, circleHeight, applyAlpha(0xFFFFFFFF, alpha), 3.5f);
    }

    private void renderSliderSetting(DrawContext context, float panelX, float settingY, int alpha, double mouseX, double mouseY, SliderSettings sliderSetting, ClickGuiState state) {
        ClickGuiAnimation sliderAnimation = state.getSliderAnimation(sliderSetting);
        sliderAnimation.update(state.getSliderPos(sliderSetting));
        float animatedPos = sliderAnimation.getValue();

        String valueString = formatSliderValue(sliderSetting);
        float valueFontSize = 5f;
        float valueX = panelX + ClickGuiLayout.SETTING_RIGHT - Fonts.BOLD.getWidth(valueString, valueFontSize);
        float nameMaxWidth = (valueX - 4f) - (panelX + ClickGuiLayout.SETTING_LEFT);

        drawTextWithScroll(Fonts.BOLD, context, sliderSetting.getName(), panelX + ClickGuiLayout.SETTING_LEFT, settingY + 1, nameMaxWidth, applyAlpha(TEXT_PRIMARY, alpha), mouseX, mouseY, state, getSettingTextKey(sliderSetting), 5.5f);
        Fonts.BOLD.draw(valueString, valueX, settingY + 1, valueFontSize, applyAlpha(TEXT_PRIMARY, alpha));

        Render2D.rect(panelX + ClickGuiLayout.SETTING_LEFT, settingY + 9, ClickGuiLayout.SLIDER_WIDTH, 4.5f,
                applyAlpha(SLIDER_BG, alpha), 1.25f);

        Render2D.rect(panelX + ClickGuiLayout.SETTING_LEFT, settingY + 9, animatedPos * ClickGuiLayout.SLIDER_WIDTH, 4.5f,
                applyAlpha(ACCENT_COLOR, (int) (alpha * 0.85f)), 1.25f);

        float circleX = panelX + ClickGuiLayout.SETTING_LEFT + animatedPos * ClickGuiLayout.SLIDER_WIDTH;
        float circleSize = 7f;
        float circleY = settingY + 9f + (4.5f / 2f) - (circleSize / 2f);
        Render2D.rect(circleX - circleSize / 2f, circleY, circleSize, circleSize, applyAlpha(0xFFFFFFFF, alpha), circleSize / 2f);
    }

    private void renderTextSetting(DrawContext context, float panelX, float settingY, int alpha, double mouseX, double mouseY, TextSetting textSetting, ClickGuiState state) {
        String value = textSetting.getText();
        boolean editing = state.getEditingTextSetting() == textSetting;
        String preview = value == null || value.isEmpty() ? "..." : value;
        String boxText = editing ? preview + "_" : preview;
        float boxWidth = ClickGuiLayout.TEXT_SETTING_WIDTH;
        float boxX = panelX + 49f;

        drawTextWithScroll(Fonts.BOLD, context, textSetting.getName(), panelX + ClickGuiLayout.SETTING_LEFT, settingY, (boxX - 1f) - (panelX + ClickGuiLayout.SETTING_LEFT), applyAlpha(TEXT_PRIMARY, alpha), mouseX, mouseY, state, getSettingTextKey(textSetting), 5.5f);

        int bgColor = editing ? applyAlpha(ACCENT_COLOR, alpha) : applyAlpha(BIND_BG, alpha);
        float boxY = settingY - 2.5f;
        Render2D.rect(boxX, boxY, boxWidth, 9f, bgColor, 1.5f);

        Fonts.BOLD.draw(boxText, boxX + 3f, settingY + 1f, 5f, applyAlpha(TEXT_PRIMARY, alpha));
    }

    private void renderSelectSetting(DrawContext context, float panelX, float settingY, int alpha, double mouseX, double mouseY, SelectSetting selectSetting, float openProgress, ClickGuiState state) {
        drawTextWithScroll(Fonts.BOLD, context, selectSetting.getName(), panelX + ClickGuiLayout.SETTING_LEFT, settingY + 1, ClickGuiLayout.SETTING_RIGHT - ClickGuiLayout.SETTING_LEFT, applyAlpha(TEXT_PRIMARY, alpha), mouseX, mouseY, state, getSettingTextKey(selectSetting), 5.5f);

        if (openProgress <= 0.01f) return;

        float modeStartY = settingY + 10;
        float modeHeight = ClickGuiLayout.calculateSelectSettingHeight(selectSetting, 1f);
        float clipHeight = modeHeight * openProgress;

        int guiScale = mc.getWindow().calculateScaleFactor(mc.options.getGuiScale().getValue(), mc.forcesUnicodeFont());
        Scissor.enable(panelX + ClickGuiLayout.SETTING_LEFT, modeStartY, ClickGuiLayout.MODULE_INNER_WIDTH - ClickGuiLayout.SETTING_LEFT, clipHeight, guiScale);

        float modeY = modeStartY + (1f - openProgress) * modeHeight;
        for (String mode : selectSetting.getList()) {
            boolean selected = selectSetting.isSelected(mode);
            ClickGuiAnimation animation = state.getModeAnimation(getModeKey(selectSetting, mode), selected);
            animation.update(selected ? 1f : 0f);
            float progress = animation.getValue();
            int itemAlpha = (int) (alpha * openProgress);

            int outerColor = applyAlpha(ACCENT_COLOR, (int) (itemAlpha * (0.3f + 0.7f * progress)));
            int innerColor = selected ? applyAlpha(darken(ACCENT_COLOR, 0.4f), itemAlpha) : applyAlpha(0xFFFFFFFF, itemAlpha);

            Fonts.BOLD.draw(mode, panelX + ClickGuiLayout.SETTING_LEFT, modeY, 6f, applyAlpha(TEXT_SECONDARY, itemAlpha));
            Render2D.rect(panelX + 83, modeY - 1, 18, 18, outerColor, 9f);
            float innerSize = (6f - (progress * 2f)) + 3f;
            Render2D.rect(panelX + 86, modeY + 2, innerSize, innerSize, innerColor, innerSize / 2f);

            modeY += 10f;
        }

        Scissor.disable();
    }

    private void renderMultiSelectSetting(DrawContext context, float panelX, float settingY, int alpha, double mouseX, double mouseY, MultiSelectSetting multiSelectSetting, ClickGuiState state) {
        drawTextWithScroll(Fonts.BOLD, context, multiSelectSetting.getName(), panelX + ClickGuiLayout.SETTING_LEFT, settingY + 1, ClickGuiLayout.SETTING_RIGHT - ClickGuiLayout.SETTING_LEFT, applyAlpha(TEXT_PRIMARY, alpha), mouseX, mouseY, state, getSettingTextKey(multiSelectSetting), 5.5f);

        float listY = settingY + 10;
        for (String entry : multiSelectSetting.getList()) {
            boolean selected = multiSelectSetting.isSelected(entry);
            ClickGuiAnimation animation = state.getSelectAnimation(getSelectKey(multiSelectSetting, entry), selected);
            animation.update(selected ? 1f : 0f);
            float progress = animation.getValue();

            int outerColor = applyAlpha(ACCENT_COLOR, (int) (alpha * (0.3f + 0.7f * progress)));
            int innerColor = selected ? applyAlpha(darken(ACCENT_COLOR, 0.4f), alpha) : applyAlpha(0xFFFFFFFF, alpha);

            Fonts.BOLD.draw(entry, panelX + ClickGuiLayout.SETTING_LEFT, listY, 6f, applyAlpha(TEXT_SECONDARY, alpha));
            Render2D.rect(panelX + 83, listY - 1, 18, 18, outerColor, 9f);
            float innerSize = (6f - (progress * 2f)) + 3f;
            Render2D.rect(panelX + 86, listY + 2, innerSize, innerSize, innerColor, innerSize / 2f);

            listY += 10f;
        }
    }

    private void renderBindSetting(DrawContext context, float panelX, float settingY, int alpha, double mouseX, double mouseY, BindSetting bindSetting, ClickGuiState state) {
        String bindString = state.getBindingSetting() == bindSetting ? "..." : getBindName(bindSetting.getKey());
        float bindTextWidth = Fonts.BOLD.getWidth(bindString, 5f);
        float bindWidth = bindTextWidth + 6f;
        float bindX = panelX + ClickGuiLayout.SETTING_RIGHT - bindWidth;

        int bindBgColor = applyAlpha(BIND_BG, alpha);
        int bindTextColor = applyAlpha(BIND_TEXT, alpha);

        Render2D.rect(bindX, settingY - 2.5f, bindWidth, 9, bindBgColor, 1.5f);
        Fonts.BOLD.draw(bindString, bindX + 3, settingY + 1, 5f, bindTextColor);
        drawTextWithScroll(Fonts.BOLD, context, bindSetting.getName(), panelX + ClickGuiLayout.SETTING_LEFT, settingY + 1, (bindX - 4f) - (panelX + ClickGuiLayout.SETTING_LEFT), applyAlpha(TEXT_PRIMARY, alpha), mouseX, mouseY, state, getSettingTextKey(bindSetting), 5.5f);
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

    private String getModeKey(SelectSetting setting, String mode) {
        return System.identityHashCode(setting) + "_mode_" + mode;
    }

    private String getSelectKey(MultiSelectSetting setting, String entry) {
        return setting.hashCode() + "_select_" + entry;
    }

    private String formatSliderValue(SliderSettings setting) {
        float value = setting.getValue();
        if (setting.isInteger()) return String.valueOf((int) value);
        if (Math.abs(value - Math.round(value)) < 0.01f) return String.valueOf((int) value);
        return String.format("%.1f", value);
    }

    private void drawSimpleText(Font font, String text, float x, float y, int color, float fontSize) {
        font.draw(text, x, y, fontSize, color);
    }

    private void drawTextWithScroll(Font font, DrawContext context, String text, float x, float y, float maxWidth, int color, double mouseX, double mouseY, ClickGuiState state, String animationKey, float fontSize) {
        if (text == null || text.isEmpty() || maxWidth <= 0f) return;

        float totalWidth = font.getWidth(text, fontSize);
        float overflow = totalWidth - maxWidth;
        if (overflow <= HOVER_SCROLL_OVERFLOW_THRESHOLD) {
            drawSimpleText(font, text, x, y, color, fontSize);
            return;
        }

        boolean hovered = isTextHovered(x, y, maxWidth, font.getHeight(fontSize), mouseX, mouseY);
        float scrollPhase = state.advanceTextScrollPhase(animationKey, hovered);
        boolean scrollActive = state.isTextScrollActive(animationKey, hovered);
        ClickGuiAnimation hoverAnimation = state.getTextHoverAnimation(animationKey, scrollActive);
        hoverAnimation.update(scrollActive ? 1f : 0f);
        float hoverProgress = hoverAnimation.getValue();
        float scrollOffset = getHoverScrollOffset(overflow, scrollPhase) * hoverProgress;

        int guiScale = mc.getWindow().calculateScaleFactor(mc.options.getGuiScale().getValue(), mc.forcesUnicodeFont());
        Scissor.enable(x, y - 2.0f, maxWidth, font.getHeight(fontSize) + 4.0f, guiScale);
        drawSimpleText(font, text, x - scrollOffset, y, color, fontSize);
        Scissor.disable();
    }

    private int applyAlpha(int color, float alphaMul) {
        int a = (int) (((color >> 24) & 0xFF) * alphaMul);
        return (a << 24) | (color & 0x00FFFFFF);
    }

    private int applyAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private int darken(int color, float factor) {
        int r = (int) (((color >> 16) & 0xFF) * (1f - factor));
        int g = (int) (((color >> 8) & 0xFF) * (1f - factor));
        int b = (int) ((color & 0xFF) * (1f - factor));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private boolean isTextHovered(float x, float y, float width, float height, double mouseX, double mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y - 2.0f && mouseY <= y + height + 2.0f;
    }

    private float getHoverScrollOffset(float maxOffset, float phase) {
        if (maxOffset <= 0.0f) return 0.0f;
        float pingPong = phase < 0.5f ? (phase * 2.0f) : (2.0f - phase * 2.0f);
        float eased = pingPong * pingPong * (3.0f - 2.0f * pingPong);
        return maxOffset * eased;
    }

    private String getSettingTextKey(Setting setting) {
        return "setting_text_" + System.identityHashCode(setting);
    }
}
