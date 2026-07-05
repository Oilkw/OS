package pryaniki.screens.clickgui;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import pryaniki.IMinecraft;
import pryaniki.Initialization;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.screens.clickgui.dropdown.DropdownPanel;
import pryaniki.util.animations.Direction;
import pryaniki.util.animations.GuiAnimation;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.render.shader.Scissor;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ClickGui extends Screen implements IMinecraft {
    public static ClickGui INSTANCE = new ClickGui();
    private static final int FIXED_GUI_SCALE = 2;
    private static final boolean EXPENSIVE_BLUR = false;

    private final GuiAnimation openAnimation = new GuiAnimation();
    private boolean closing = false;

    private final List<DropdownPanel> panels = new ArrayList<>();
    private float panelWidth = 115f;
    private float panelHeight = 240f;
    private float panelSpacing = 10f;

    private String searchText = "";
    private boolean searchFocused = false;
    private float searchX;
    private float searchY;
    private float searchW;
    private float searchH;

    private int lastMouseX;
    private int lastMouseY;
    private float lastDelta;

    public ClickGui() {
        super(Text.of("MenuScreen"));
    }

    public boolean isClosing() {
        return closing;
    }

    @Override
    protected void init() {
        super.init();
        closing = false;
        openAnimation.setMs(300).setValue(1.0).setDirection(Direction.FORWARDS).reset();
        searchText = "";
        searchFocused = false;
        buildPanels();
    }

    private void buildPanels() {
        panels.clear();

        Map<ModuleCategory, List<ModuleStructure>> byCategory = new EnumMap<>(ModuleCategory.class);
        for (ModuleCategory category : ModuleCategory.values()) {
            byCategory.put(category, new ArrayList<>());
        }

        try {
            var repo = Initialization.getInstance().getManager().getModuleRepository();
            if (repo != null) {
                for (ModuleStructure module : repo.modules()) {
                    byCategory.computeIfAbsent(module.getCategory(), k -> new ArrayList<>()).add(module);
                }
            }
        } catch (Exception ignored) {
        }

        for (ModuleCategory category : ModuleCategory.values()) {
            DropdownPanel panel = new DropdownPanel(category);
            panel.updateModules(byCategory.getOrDefault(category, List.of()));
            panels.add(panel);
        }
    }

    public void openGui() {
        if (mc.currentScreen == null) {
            closing = false;
            openAnimation.setMs(300).setValue(1.0).setDirection(Direction.FORWARDS).reset();
            mc.setScreen(this);
        }
    }

    @Override
    public void tick() {
        for (DropdownPanel panel : panels) {
            panel.tick();
        }
        super.tick();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        lastDelta = delta;

        if (closing && openAnimation.isFinished(Direction.BACKWARDS)) {
            closing = false;
            mc.currentScreen = null;
        }
    }

    public void renderOverlay(DrawContext context, RenderTickCounter tickCounter) {
        if (mc.getWindow() == null) return;

        float animValue = openAnimation.getOutput().floatValue();

        context.createNewRootLayer();
        int dimAlpha = (int) (125 * animValue);
        if (dimAlpha > 0) {
            Render2D.rect(0, 0, 5000, 5000, argb(dimAlpha, 0, 0, 0), 0);
        }

        int guiScale = mc.getWindow().calculateScaleFactor(mc.options.getGuiScale().getValue(), mc.forcesUnicodeFont());
        float scale = (float) FIXED_GUI_SCALE / guiScale;
        float mx = lastMouseX / scale;
        float my = lastMouseY / scale;

        context.getMatrices().pushMatrix();
        context.getMatrices().scale(scale, scale);

        float viewportW = Render2D.getFixedScaledWidth();
        float viewportH = Render2D.getFixedScaledHeight();

        float totalWidth = panels.size() * panelWidth + (panels.size() - 1) * panelSpacing;
        float startX = (viewportW - totalWidth) / 2f;
        float startY = (viewportH - panelHeight) / 2f;

        float yOffset = (1f - animValue) * -15f;

        float x = startX;
        for (DropdownPanel panel : panels) {
            panel.layout(x, startY + yOffset, panelWidth, panelHeight);
            panel.render(context, mx, my, guiScale, animValue, searchText, lastDelta);
            x += panelWidth + panelSpacing;
        }

        renderSearchBar(context, viewportW, viewportH, animValue, mx, my);

        Scissor.reset();
        context.getMatrices().popMatrix();
    }

    private void renderSearchBar(DrawContext context, float viewportW, float viewportH, float alpha, float mx, float my) {
        float w = 120f;
        float h = 18f;
        float baseY = (viewportH + panelHeight) / 2f + 12f;
        float y = Math.min(viewportH - 30f, baseY);
        float x = viewportW / 2f - w / 2f;

        searchX = x;
        searchY = y;
        searchW = w;
        searchH = h;

        if (EXPENSIVE_BLUR && (int) (120 * alpha) > 0) {
            Render2D.blur(x, y, w, h, 16f, 6f, ClickGuiStyle.panelOuterFill(alpha, 120));
        }

        Render2D.rect(x + 1.5f, y + 2f, w, h, argb((int) (45 * alpha), 0, 0, 0), 6f);
        Render2D.outline(x, y, w, h, 0.5f, ClickGuiStyle.panelOutline(alpha, searchFocused ? 145 : 105), 6f);
        int top = ClickGuiStyle.panelInnerTop(alpha, 175);
        int center = ClickGuiStyle.panelOuterFill(alpha, 170);
        int bottom = ClickGuiStyle.panelInnerBottom(alpha, 175);
        Render2D.gradientRect9(x + 0.7f, y + 0.7f, w - 1.4f, h - 1.4f,
                top, top, top,
                center, center, center,
                bottom, bottom, bottom,
                5f);

        boolean empty = searchText == null || searchText.isBlank();
        String text = empty && !searchFocused ? "Search..." : searchText;
        int textAlphaBase = empty && !searchFocused ? 140 : 210;
        int textAlpha = (int) (textAlphaBase * alpha);
        int textColor = empty && !searchFocused ? argb(textAlpha, 140, 140, 140) : argb(textAlpha, 220, 220, 220);
        Fonts.BOLD.draw(text, x + 8, y + (h - Fonts.BOLD.getHeight(6)) / 2f, 6, textColor);

        if (searchFocused && System.currentTimeMillis() / 500 % 2 == 0) {
            float caretX = x + 8 + Fonts.BOLD.getWidth(searchText, 6);
            Render2D.rect(caretX, y + 4, 1, h - 8, ClickGuiStyle.accent(alpha, textAlphaBase), 0);
        }

        if (searchFocused) {
            Render2D.rect(x + 8, y + h - 3f, w - 16, 0.6f, ClickGuiStyle.accent(alpha, 160), 0);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) return false;

        int guiScale = mc.getWindow().calculateScaleFactor(mc.options.getGuiScale().getValue(), mc.forcesUnicodeFont());
        float scale = (float) FIXED_GUI_SCALE / guiScale;
        double mx = click.x() / scale;
        double my = click.y() / scale;

        if (click.button() == 0 && isSearchHovered(mx, my)) {
            searchFocused = true;
            return true;
        }

        if (searchFocused && click.button() == 0 && !isSearchHovered(mx, my)) {
            searchFocused = false;
        }

        for (DropdownPanel panel : panels) {
            if (panel.mouseClicked(mx, my, click.button())) {
                return true;
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (closing) return false;

        int guiScale = mc.getWindow().calculateScaleFactor(mc.options.getGuiScale().getValue(), mc.forcesUnicodeFont());
        float scale = (float) FIXED_GUI_SCALE / guiScale;
        double mx = click.x() / scale;
        double my = click.y() / scale;

        for (DropdownPanel panel : panels) {
            if (panel.mouseReleased(mx, my, click.button())) {
                return true;
            }
        }

        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (closing) return false;

        int guiScale = mc.getWindow().calculateScaleFactor(mc.options.getGuiScale().getValue(), mc.forcesUnicodeFont());
        float scale = (float) FIXED_GUI_SCALE / guiScale;
        double mx = mouseX / scale;
        double my = mouseY / scale;

        for (DropdownPanel panel : panels) {
            if (panel.mouseScrolled(mx, my, vertical)) {
                return true;
            }
        }

        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            for (DropdownPanel panel : panels) {
                if (panel.keyPressed(input.key(), input.scancode(), input.modifiers())) {
                    return true;
                }
            }
            if (searchFocused) {
                searchFocused = false;
                return true;
            }
            close();
            return true;
        }

        if (closing) return false;

        if (input.key() == GLFW.GLFW_KEY_F && (input.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0) {
            searchFocused = true;
            return true;
        }

        if (searchFocused) {
            if (input.key() == GLFW.GLFW_KEY_BACKSPACE) {
                if (!searchText.isEmpty()) {
                    searchText = searchText.substring(0, searchText.length() - 1);
                }
                return true;
            }
            if (input.key() == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
                return true;
            }
        }

        for (DropdownPanel panel : panels) {
            if (panel.keyPressed(input.key(), input.scancode(), input.modifiers())) {
                return true;
            }
        }

        return super.keyPressed(input);
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (closing) return false;

        if (searchFocused) {
            char chr = (char) input.codepoint();
            if (chr >= 32 && !Character.isISOControl(chr)) {
                if (searchText.length() < 32) {
                    searchText += chr;
                }
            }
            return true;
        }

        for (DropdownPanel panel : panels) {
            if (panel.charTyped((char) input.codepoint(), input.modifiers())) {
                return true;
            }
        }
        return super.charTyped(input);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private boolean isSearchHovered(double mouseX, double mouseY) {
        return mouseX >= searchX && mouseX <= searchX + searchW && mouseY >= searchY && mouseY <= searchY + searchH;
    }

    private static int argb(int alpha, int red, int green, int blue) {
        return (alpha << 24) | (red << 16) | (green << 8) | blue;
    }

    @Override
    public void close() {
        if (!closing) {
            closing = true;
            openAnimation.setDirection(Direction.BACKWARDS);
            openAnimation.reset();

            if (mc.getWindow() != null) {
                long handle = mc.getWindow().getHandle();
                GLFW.glfwSetInputMode(handle, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
                GLFW.glfwSetCursorPos(handle, mc.getWindow().getWidth() / 2.0, mc.getWindow().getHeight() / 2.0);
            }
        }
    }
}
