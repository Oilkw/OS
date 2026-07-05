package pryaniki.screens.hud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import pryaniki.Initialization;
import pryaniki.client.draggables.AbstractHudElement;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.animations.Animation;
import pryaniki.util.animations.Decelerate;
import pryaniki.util.animations.Direction;
import pryaniki.util.render.shader.Scissor;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.string.KeyHelper;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

public class HotKeys extends AbstractHudElement {

    private static final float MIN_WIDTH = 80f;
    private static final float PANEL_PADDING_X = 6f;
    private static final float PANEL_PADDING_TOP = 2f;
    private static final float PANEL_PADDING_BOTTOM = 2f;
    private static final float HEADER_HEIGHT = 15f;
    private static final float BODY_TOP_GAP = 0f;
    private static final float ROW_HEIGHT = 13f;
    private static final float ROW_SPACING = 0f;
    private static final float COLUMN_GAP = 4f;
    private static final String HEADER_TITLE = "Hotkeys";
    private static final String HEADER_ICON = "g";

    private final LinkedHashSet<KeyModule> keyModules = new LinkedHashSet<>();
    private float animatedWidth = MIN_WIDTH;
    private float animatedHeight = 23;
    private long lastUpdateTime = System.currentTimeMillis();
    private static final float ANIMATION_SPEED = 8.0f;
    private boolean showExample = false;

    public HotKeys() {
        super("HotKeys", 300, 40, 80, 23, true);
        startAnimation();
    }

    @Override
    public boolean visible() {
        return !scaleAnimation.isFinished(Direction.BACKWARDS);
    }

    @Override
    public void tick() {
        if (Initialization.getInstance() == null ||
                Initialization.getInstance().getManager() == null ||
                Initialization.getInstance().getManager().getModuleProvider() == null) {
            keyModules.clear();
            showExample = isChat(mc.currentScreen);

            boolean hasContent = !keyModules.isEmpty() || showExample;
            if (hasContent) {
                startAnimation();
            } else {
                stopAnimation();
            }
            return;
        }

        List<ModuleStructure> activeModules = Initialization.getInstance().getManager()
                .getModuleProvider().getModuleStructures().stream()
                .filter(module -> module.isState() && module.getKey() != -1)
                .toList();


        for (ModuleStructure module : activeModules) {
            KeyModule km = new KeyModule(module);
            if (!keyModules.contains(km)) {
                keyModules.add(km);
            }
        }


        keyModules.removeIf(km -> (!km.module.isState() || km.module.getKey() == -1) && km.isDelete());


        showExample = activeModules.isEmpty() && isChat(mc.currentScreen);


        boolean hasVisibleModules = keyModules.stream().anyMatch(km ->
            km.animation.getDirection() == Direction.FORWARDS ||
            (km.animation.getOutput().floatValue() > 0.01f && km.module.isState() && km.module.getKey() != -1)
        );
        boolean hasContent = hasVisibleModules || showExample;

        if (hasContent) {
            startAnimation();
        } else {
            stopAnimation();
        }
    }

    @Override
    public void drawDraggable(DrawContext context, int alpha) {
        if (alpha <= 0) return;

        float x = getX();
        float y = getY();

        updateDimensions();

        float width = this.width;
        float height = this.height;

        float scale = scaleAnimation.getOutput().floatValue();
        if (scale < 0.01f) {
            scale = 1.0f;
        }
        float alphaFactor = (float)alpha / 255.0f;

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x + width / 2f, y + height / 2f);
        context.getMatrices().scale(scale, scale);
        context.getMatrices().translate(-(x + width / 2f), -(y + height / 2f));

        drawBackground(x, y, width, height, alphaFactor);
        drawHeader(x, y, width, alphaFactor);
        drawKeyModules(context, x, y, width, height, alphaFactor);

        context.getMatrices().popMatrix();
    }

    private void updateDimensions() {
        long currentTime = System.currentTimeMillis();
        float deltaTime = Math.min((currentTime - lastUpdateTime) / 1000f, 0.1f) * ANIMATION_SPEED;
        lastUpdateTime = currentTime;

        float baseWidth = Fonts.BOLD.getWidth(HEADER_TITLE, 6.5f) + PANEL_PADDING_X * 2f;
        float maxRowWidth = baseWidth;

        if (showExample) {
            String exampleName = "Example Module";
            String exampleBind = "R";
            float exampleWidth = PANEL_PADDING_X
                    + Fonts.BOLD.getWidth(exampleName, 7f)
                    + COLUMN_GAP
                    + Fonts.BOLD.getWidth(exampleBind, 7f)
                    + PANEL_PADDING_X;
            maxRowWidth = Math.max(maxRowWidth, exampleWidth);
        }

        for (KeyModule km : keyModules) {
            ModuleStructure module = km.module;
            if (module.getKey() == -1) continue;

            String bindText = "[" + KeyHelper.getKeyName(module.getKey()) + "]";

            float rowWidth = PANEL_PADDING_X
                    + Fonts.BOLD.getWidth(module.getName(), 7f)
                    + COLUMN_GAP
                    + Fonts.BOLD.getWidth(bindText, 7f)
                    + PANEL_PADDING_X;

            maxRowWidth = Math.max(maxRowWidth, rowWidth);
        }

        float targetWidth = Math.max(MIN_WIDTH, maxRowWidth);
        animatedWidth = lerp(animatedWidth, targetWidth, deltaTime);

        float rowsHeight = 0f;
        if (showExample) {
            rowsHeight += ROW_HEIGHT;
        }
        for (KeyModule km : keyModules) {
            rowsHeight += km.getHeight();
        }

        int moduleCount = keyModules.size() + (showExample ? 1 : 0);
        float spacing = moduleCount > 1 ? ROW_SPACING * (moduleCount - 1) : 0f;
        float bodyGap = moduleCount > 0 ? BODY_TOP_GAP : 0f;
        float targetHeight = PANEL_PADDING_TOP + HEADER_HEIGHT + bodyGap + rowsHeight + spacing + PANEL_PADDING_BOTTOM;

        animatedHeight = lerp(animatedHeight, targetHeight, deltaTime);

        setWidth((int) Math.ceil(animatedWidth));
        setHeight((int) Math.ceil(animatedHeight));
    }

    private float lerp(float current, float target, float delta) {
        float diff = target - current;
        if (Math.abs(diff) < 0.3f) {
            return target;
        }
        return current + diff * delta;
    }

    private void drawBackground(float x, float y, float width, float height, float alphaFactor) {
        int panelAlpha = (int)(255 * alphaFactor);
        HudStyle.panel(x, y, width, height, HudStyle.DEFAULT_RADIUS, panelAlpha);
    }

    private void drawHeader(float x, float y, float width, float alphaFactor) {
        int bgAlpha = (int) (255 * alphaFactor);
        int textColor = HudStyle.text(bgAlpha);

        float textBase = y + PANEL_PADDING_TOP + (HEADER_HEIGHT - Fonts.BOLD.getHeight(6.5f)) / 2f;
        float iconWidth = Fonts.ICON_DESHUX.getWidth(HEADER_ICON, 10f);

        Fonts.BOLD.draw(HEADER_TITLE, x + PANEL_PADDING_X, textBase, 6.5f, textColor);
        Fonts.ICON_DESHUX.draw(HEADER_ICON, x + width - PANEL_PADDING_X - iconWidth, textBase - 1f, 10f, textColor);
    }

    private void drawKeyModules(DrawContext context, float x, float y, float width, float height, float alphaFactor) {
        float startY = y + PANEL_PADDING_TOP + HEADER_HEIGHT + ((keyModules.isEmpty() && !showExample) ? 0f : BODY_TOP_GAP);

        Scissor.enable(x, y, width, height, 2);

        int index = 0;
        float currentY = startY;
        int total = keyModules.size() + (showExample ? 1 : 0);

        if (showExample) {
            String exampleName = "Example Module";
            String exampleBind = "R";

            float textY = currentY + (ROW_HEIGHT - Fonts.BOLD.getHeight(7f)) / 2f - 1f;
            int textAlpha = (int) (190 * alphaFactor);
            int accentAlpha = (int) (255 * alphaFactor);

            Fonts.BOLD.draw(exampleName, x + PANEL_PADDING_X, textY, 7f, HudStyle.text(textAlpha));
            float bindWidth = Fonts.BOLD.getWidth(exampleBind, 7f);
            Fonts.BOLD.draw(exampleBind, x + width - PANEL_PADDING_X - bindWidth, textY, 7f, HudStyle.text(accentAlpha));

            currentY += ROW_HEIGHT;
            if (ROW_SPACING > 0f && total > 1) currentY += ROW_SPACING;
            index++;
        }

        for (KeyModule km : keyModules) {
            float used = km.render(x, currentY, width, index, total, alphaFactor);
            currentY += used;
            if (ROW_SPACING > 0f && index < total - 1) currentY += ROW_SPACING;
            index++;
        }

        Scissor.disable();
    }

    private String getCategoryIcon(ModuleStructure module) {
        ModuleCategory category = module.getCategory();
        return "a";
    }

    class KeyModule implements Comparable<KeyModule> {
        private final Animation animation = new Decelerate().setMs(150).setValue(1);
        private final ModuleStructure module;

        public KeyModule(ModuleStructure module) {
            this.module = module;
            animation.setDirection(Direction.FORWARDS);
        }

        public float getHeight() {
            animation.update();
            return ROW_HEIGHT * animation.getOutput().floatValue();
        }

        public float render(float x, float y, float width, int index, int total, float globalAlpha) {
            animation.setDirection((!module.isState() || module.getKey() == -1) ? Direction.BACKWARDS : Direction.FORWARDS);
            animation.update();

            float alpha = Math.min(1f, Math.max(0f, animation.getOutput().floatValue())) * globalAlpha;
            if (module.isState() && module.getKey() != -1) alpha = Math.max(alpha, 0.1f * globalAlpha);
            if (alpha <= 0f) return 0f;

            float rowHeight = ROW_HEIGHT * Math.max(animation.getOutput().floatValue(), 0.1f);
            String nameText = module.getName();
            String bindText = "[" + KeyHelper.getKeyName(module.getKey()) + "]";
            float textY = y + (rowHeight - Fonts.BOLD.getHeight(7f)) / 2f - 1f;

            Fonts.BOLD.draw(nameText, x + PANEL_PADDING_X, textY, 7f, HudStyle.text((int)(190 * alpha)));
            float bindWidth = Fonts.BOLD.getWidth(bindText, 7f);
            Fonts.BOLD.draw(bindText, x + width - PANEL_PADDING_X - bindWidth, textY, 7f, HudStyle.text((int)(255 * alpha)));

            return rowHeight;
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) return true;
            if (obj == null || getClass() != obj.getClass()) return false;
            KeyModule keyModule = (KeyModule) obj;
            return Objects.equals(module.getName(), keyModule.module.getName());
        }

        public boolean isDelete() {
            return animation.getOutput().floatValue() == 0 && animation.getDirection() == Direction.BACKWARDS;
        }

        @Override
        public int hashCode() {
            return Objects.hash(module);
        }

        @Override
        public int compareTo(KeyModule o) {
            return module.getName().compareTo(o.module.getName());
        }
    }
}
