package pryaniki.command.impl;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import net.minecraft.util.Formatting;
import pryaniki.Initialization;
import pryaniki.client.draggables.HudElement;
import pryaniki.client.draggables.HudManager;
import pryaniki.command.Command;
import pryaniki.util.config.impl.drag.DragConfig;

import java.util.List;

public class DragCommand extends Command {
    private static final int COLUMNS = 3;
    private static final int SPREAD = 18;
    private static final int PADDING = 2;

    public DragCommand() {
        super("drag", "Переместить HUD в центр", new String[]{"huddrag"});
    }

    @Override
    public void execute(String label, String[] args) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Window window = mc.getWindow();
        if (window == null) {
            this.logDirect("Окно не найдено.", Formatting.RED);
            return;
        }

        HudManager hudManager = getHudManager();
        if (hudManager == null || !hudManager.isInitialized()) {
            this.logDirect("HUD Manager не инициализирован.", Formatting.RED);
            return;
        }

        int screenWidth = window.getScaledWidth();
        int screenHeight = window.getScaledHeight();
        if (screenWidth <= 0 || screenHeight <= 0) {
            this.logDirect("Некорректный размер экрана.", Formatting.RED);
            return;
        }

        int centerX = screenWidth / 2;
        int centerY = screenHeight / 2;

        List<HudElement> elements = hudManager.getElements();
        int total = elements.size();
        if (total == 0) {
            this.logDirect("Нет HUD-элементов для перемещения.", Formatting.RED);
            return;
        }

        int columns = Math.min(COLUMNS, Math.max(1, total));
        int rows = (total + columns - 1) / columns;
        float colCenter = (columns - 1) / 2.0f;
        float rowCenter = (rows - 1) / 2.0f;

        for (int i = 0; i < total; i++) {
            HudElement element = elements.get(i);
            if (element == null) continue;

            int col = i % columns;
            int row = i / columns;

            int hash = element.getName() != null ? element.getName().hashCode() : i * 31;
            int jitterX = (hash & 7) - 3;
            int jitterY = ((hash >> 4) & 7) - 3;

            float offsetX = (col - colCenter) * SPREAD + jitterX;
            float offsetY = (row - rowCenter) * SPREAD + jitterY;

            int elementWidth = Math.max(1, element.getWidth());
            int elementHeight = Math.max(1, element.getHeight());

            int x = Math.round(centerX - elementWidth / 2.0f + offsetX);
            int y = Math.round(centerY - elementHeight / 2.0f + offsetY);

            x = Math.max(PADDING, Math.min(x, screenWidth - elementWidth - PADDING));
            y = Math.max(PADDING, Math.min(y, screenHeight - elementHeight - PADDING));

            element.setX(x);
            element.setY(y);
        }

        DragConfig.getInstance().save();
        this.logDirect("HUD элементы перемещены в центр.", Formatting.GREEN);
    }

    private static HudManager getHudManager() {
        if (Initialization.getInstance() == null) {
            return null;
        }
        if (Initialization.getInstance().getManager() == null) {
            return null;
        }
        return Initialization.getInstance().getManager().getHudManager();
    }
}

