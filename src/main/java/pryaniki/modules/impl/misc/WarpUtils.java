package pryaniki.modules.impl.misc;

import net.minecraft.item.ItemStack;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.modules.module.setting.implement.TextSetting;
import pryaniki.util.repository.gps.GpsRenderer;

public class WarpUtils extends ModuleStructure {

    private final TextSetting targetCoords = new TextSetting("Координаты", "Целевые координаты X Z").setText("0 0");
    private final SliderSettings maxDistance = new SliderSettings("Дистанция поиска", "Макс. расстояние до варпа").setValue(5000f).range(100f, 50000f);
    private final BooleanSetting setGPS = new BooleanSetting("Ставить метку", "Поставить GPS метку на координаты").setValue(true);

    private static final int SLOT = 47;
    private static final int GUI_DELAY = 48;

    private volatile boolean awaitingWarpChest = false;
    private volatile boolean stopThread = false;
    private volatile Thread searchThread = null;

    public WarpUtils() {
        super("WarpUtils", "Автопоиск ближайшего варпа", ModuleCategory.MISC);
        this.settings(this.targetCoords, this.maxDistance, this.setGPS);
    }

    @Override
    public void activate() {
        if (mc.player == null || mc.player.networkHandler == null) {
            this.setState(false);
            return;
        }

        stopThread = true;
        if (searchThread != null && searchThread.isAlive()) {
            searchThread.interrupt();
        }
        stopThread = false;

        mc.player.networkHandler.sendChatCommand("warp");
        awaitingWarpChest = true;

        if (setGPS.isValue()) {
            try {
                String[] parts = targetCoords.getText().trim().split("\\s+");
                if (parts.length >= 2) {
                    int x = Integer.parseInt(parts[0]);
                    int z = Integer.parseInt(parts[1]);
                    GpsRenderer.getInstance();
                    GpsRenderer.target = new BlockPos(x, 0, z);
                }
            } catch (Exception ignored) {}
        }
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        if (!awaitingWarpChest) return;
        if (e.getType() != PacketEvent.Type.RECEIVE) return;
        if (!(e.getPacket() instanceof OpenScreenS2CPacket)) return;

        awaitingWarpChest = false;

        if (searchThread != null && searchThread.isAlive()) {
            stopThread = true;
            searchThread.interrupt();
        }
        stopThread = false;

        searchThread = new Thread(() -> {
            try {
                Thread.sleep(GUI_DELAY);
                if (mc.player == null || mc.player.currentScreenHandler == null || stopThread) return;
                searchAndClickNearestWarp(SLOT);
            } catch (InterruptedException ignored) {
            } catch (Exception ex) {

            } finally {
                setState(false);
            }
        }, "WarpUtils-Search");
        searchThread.setDaemon(true);
        searchThread.start();
    }

    private void searchAndClickNearestWarp(int pageSlot) throws InterruptedException {
        if (mc.player == null || mc.interactionManager == null) return;

        ScreenHandler handler = mc.player.currentScreenHandler;
        if (handler == null) return;

        TooltipType tooltipType = TooltipType.Default.BASIC;
        TooltipContext tooltipContext = TooltipContext.create(mc.world);

        String[] parts = targetCoords.getText().trim().split("\\s+");
        if (parts.length < 2) return;

        double inputX = Double.parseDouble(parts[0]);
        double inputZ = Double.parseDouble(parts[1]);
        double bestDistance = Double.MAX_VALUE;
        int bestSlot = -1;
        int bestPage = 1;

        int totalPages = getTotalPages(handler, tooltipContext, tooltipType, pageSlot);
        if (totalPages <= 0) totalPages = 1;

        int startPage = getCurrentPage(handler, tooltipContext, tooltipType, pageSlot);
        if (startPage == 0) startPage = 1;

        int pagesScanned = 0;

        while (pagesScanned < totalPages && !stopThread) {
            handler = mc.player.currentScreenHandler;
            if (handler == null) break;

            int actualPage = getCurrentPage(handler, tooltipContext, tooltipType, pageSlot);

            for (int i = 9; i <= 44 && i < handler.slots.size(); i++) {
                ItemStack stack = handler.getSlot(i).getStack();
                if (stack.isEmpty()) continue;

                for (Text line : stack.getTooltip(tooltipContext, mc.player, tooltipType)) {
                    String s = line.getString();
                    if (s.contains("Координаты:")) {
                        String coords = s.replace("Координаты:", "").trim();
                        String[] xyz = coords.split(",");
                        if (xyz.length >= 3) {
                            try {
                                double x = Double.parseDouble(xyz[0].trim());
                                double z = Double.parseDouble(xyz[2].trim());
                                double dist = Math.sqrt(Math.pow(x - inputX, 2.0) + Math.pow(z - inputZ, 2.0));
                                if (dist <= maxDistance.getValue() && dist < bestDistance) {
                                    bestDistance = dist;
                                    bestSlot = i;
                                    bestPage = actualPage;
                                }
                            } catch (Exception ignored) {}
                        }
                    }
                }
            }

            if (++pagesScanned < totalPages && !stopThread) {
                clickSlot(handler.syncId, pageSlot);
                Thread.sleep(248L);
                handler = mc.player.currentScreenHandler;
                if (handler == null) break;

                int newPage = getCurrentPage(handler, tooltipContext, tooltipType, pageSlot);
                if (newPage == actualPage) {
                    Thread.sleep(148L);
                    clickSlot(handler.syncId, pageSlot);
                    Thread.sleep(248L);
                    handler = mc.player.currentScreenHandler;
                    if (handler != null) newPage = getCurrentPage(handler, tooltipContext, tooltipType, pageSlot);
                    if (newPage == actualPage) break;
                }
            }
        }

        if (bestSlot == -1) return;

        handler = mc.player.currentScreenHandler;
        if (handler == null) return;

        int currentPage = getCurrentPage(handler, tooltipContext, tooltipType, pageSlot);
        for (int nav = 0; currentPage != bestPage && nav < totalPages + 3 && !stopThread; nav++) {
            clickSlot(handler.syncId, pageSlot);
            Thread.sleep(248L);
            handler = mc.player.currentScreenHandler;
            if (handler == null) return;
            int newPage = getCurrentPage(handler, tooltipContext, tooltipType, pageSlot);
            if (newPage == currentPage) {
                Thread.sleep(148L);
                clickSlot(handler.syncId, pageSlot);
                Thread.sleep(248L);
                handler = mc.player.currentScreenHandler;
                if (handler != null) newPage = getCurrentPage(handler, tooltipContext, tooltipType, pageSlot);
            }
            currentPage = newPage;
        }

        Thread.sleep(500L);
        handler = mc.player.currentScreenHandler;
        if (handler != null && handler.syncId > 0) {
            clickSlot(handler.syncId, bestSlot);
        }
    }

    private void clickSlot(int syncId, int slotId) {
        if (mc.interactionManager != null && mc.player != null) {
            mc.interactionManager.clickSlot(syncId, slotId, 0, SlotActionType.PICKUP, mc.player);
        }
    }

    private int getCurrentPage(ScreenHandler handler, TooltipContext ctx, TooltipType type, int slotId) {
        if (slotId < 0 || slotId >= handler.slots.size()) return 0;
        ItemStack item = handler.getSlot(slotId).getStack();
        if (item.isEmpty()) return 0;
        for (Text line : item.getTooltip(ctx, mc.player, type)) {
            String s = line.getString();
            if (s.contains("Страница") && s.contains("из")) {
                try {
                    String pageStr = s.split("из")[0].replaceAll("[^0-9]", "").trim();
                    if (!pageStr.isEmpty()) return Integer.parseInt(pageStr);
                } catch (Exception ignored) {}
            }
        }
        return 0;
    }

    private int getTotalPages(ScreenHandler handler, TooltipContext ctx, TooltipType type, int slotId) {
        if (slotId < 0 || slotId >= handler.slots.size()) return 0;
        ItemStack item = handler.getSlot(slotId).getStack();
        if (item.isEmpty()) return 0;
        for (Text line : item.getTooltip(ctx, mc.player, type)) {
            String s = line.getString();
            if (s.contains("Страница") && s.contains("из")) {
                try {
                    String[] p = s.split("из");
                    if (p.length > 1) {
                        String totalStr = p[1].trim().replaceAll("[^0-9]", "");
                        if (!totalStr.isEmpty()) return Integer.parseInt(totalStr);
                    }
                } catch (Exception ignored) {}
            }
        }
        return 0;
    }

    @Override
    public void deactivate() {
        stopThread = true;
        awaitingWarpChest = false;
        if (searchThread != null && searchThread.isAlive()) {
            searchThread.interrupt();
        }
    }
}
