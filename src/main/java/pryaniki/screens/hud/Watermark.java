package pryaniki.screens.hud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;
import pryaniki.client.draggables.AbstractHudElement;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Fonts;

public class Watermark extends AbstractHudElement {

    private static final String CLIENT_NAME = "Pryaniki";
    private static final String ICON_PING = "a";
    private static final String ICON_FPS = "m";

    private static final float HEIGHT = 19.0f;
    private static final float LINE_WIDTH = 1.0f;
    private static final float RADIUS = 6.0f;
    private static final float PADDING = 6.0f;
    private static final float GAP = 4.0f;
    private static final float ICON_GAP = 3.0f;

    private static final float NAME_SIZE = 7.5f;
    private static final float VALUE_SIZE = 6.5f;
    private static final float ICON_SIZE = 9.0f;

    public Watermark() {
        super("Watermark", 10, 10, 200, 16, true);
        startAnimation();
    }

    @Override
    public void tick() {
    }

    @Override
    public void drawDraggable(DrawContext context, int alpha) {
        if (alpha <= 0) return;
        if (mc.player == null || mc.world == null) return;

        float x = getX();
        float y = getY();

        String pingValue = String.valueOf(resolveLatencyMs());
        String pingLabel = " ms";

        String fpsValue = String.valueOf(MinecraftClient.getInstance().getCurrentFps());
        String fpsLabel = " fps";

        float clientWidth = Fonts.BOLD.getWidth(CLIENT_NAME, NAME_SIZE);

        float pingIconWidth = Fonts.CATEGORY_ICONS.getWidth(ICON_PING, ICON_SIZE);
        float fpsIconWidth = Fonts.ICOES.getWidth(ICON_FPS, ICON_SIZE);

        float pingValueWidth = Fonts.BOLD.getWidth(pingValue, VALUE_SIZE);
        float pingLabelWidth = Fonts.BOLD.getWidth(pingLabel, VALUE_SIZE);
        float fpsValueWidth = Fonts.BOLD.getWidth(fpsValue, VALUE_SIZE);
        float fpsLabelWidth = Fonts.BOLD.getWidth(fpsLabel, VALUE_SIZE);

        float totalWidth = PADDING + clientWidth + GAP + LINE_WIDTH + GAP +
                pingIconWidth + ICON_GAP + pingValueWidth + pingLabelWidth + GAP + LINE_WIDTH + GAP +
                fpsIconWidth + ICON_GAP + fpsValueWidth + fpsLabelWidth + PADDING;

        setWidth((int) totalWidth);
        setHeight((int) HEIGHT);

        int accent = HudStyle.accent(alpha);
        int text = HudStyle.text(alpha);
        int mutedText = HudStyle.text((int) (alpha * 0.75f));
        int separatorColor = HudStyle.text((int) (alpha * 0.28f));

        HudStyle.panel(x, y, totalWidth, HEIGHT, RADIUS, alpha);

        float nameY = y + (HEIGHT - Fonts.BOLD.getHeight(NAME_SIZE)) / 2.0f;
        float valueY = y + (HEIGHT - Fonts.BOLD.getHeight(VALUE_SIZE)) / 2.0f;
        float iconY = y + (HEIGHT - Fonts.CATEGORY_ICONS.getHeight(ICON_SIZE)) / 2.0f;

        float currentX = x + PADDING;

        Fonts.BOLD.draw(CLIENT_NAME, currentX, nameY, NAME_SIZE, accent);
        currentX += clientWidth + GAP;

        drawSeparator(currentX, y, HEIGHT, LINE_WIDTH, separatorColor);
        currentX += LINE_WIDTH + GAP;

        Fonts.CATEGORY_ICONS.draw(ICON_PING, currentX, iconY, ICON_SIZE, accent);
        currentX += pingIconWidth + ICON_GAP;

        Fonts.BOLD.draw(pingValue, currentX, valueY, VALUE_SIZE, text);
        currentX += pingValueWidth;
        Fonts.BOLD.draw(pingLabel, currentX, valueY, VALUE_SIZE, mutedText);
        currentX += pingLabelWidth + GAP;

        drawSeparator(currentX, y, HEIGHT, LINE_WIDTH, separatorColor);
        currentX += LINE_WIDTH + GAP;

        Fonts.ICOES.draw(ICON_FPS, currentX, iconY, ICON_SIZE, accent);
        currentX += fpsIconWidth + ICON_GAP;

        Fonts.BOLD.draw(fpsValue, currentX, valueY, VALUE_SIZE, text);
        currentX += fpsValueWidth;
        Fonts.BOLD.draw(fpsLabel, currentX, valueY, VALUE_SIZE, mutedText);
    }

    private int resolveLatencyMs() {
        if (mc.isInSingleplayer()) return 0;

        ClientPlayNetworkHandler handler = mc.getNetworkHandler();
        if (handler == null || mc.player == null) return 0;

        PlayerListEntry entry = handler.getPlayerListEntry(mc.player.getUuid());
        return entry != null ? entry.getLatency() : 0;
    }

    private static void drawSeparator(float x, float y, float height, float width, int color) {
        float padding = 3.0f;
        float innerHeight = height - padding * 2.0f;
        if (innerHeight <= 0.0f) return;
        Render2D.rect(x, y + padding, width, innerHeight, color);
    }
}
