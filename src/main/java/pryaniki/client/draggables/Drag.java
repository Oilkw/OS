package pryaniki.client.draggables;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import pryaniki.Initialization;
import pryaniki.client.draggables.AbstractHudElement;
import pryaniki.client.draggables.HudElement;
import pryaniki.client.draggables.HudManager;
import pryaniki.modules.impl.render.Hud;
import pryaniki.util.ColorUtil;
import pryaniki.util.animations.SweepAnim;
import pryaniki.util.config.impl.drag.DragConfig;
import pryaniki.util.render.Render2D;

public class Drag {
    private static final float OUTLINE_OFFSET    = 3.0f;
    private static final int   OUTLINE_COLOR     = ColorUtil.rgba(255, 255, 255, 255);
    private static final Set<String> EXCLUDED_ELEMENTS = Set.of("Notifications", "Watermark");

    private static final int   SNAP_RADIUS       = 3;
    private static final float SNAP_LERP_SPEED   = 18f;
    private static final int   GUIDE_COLOR       = ColorUtil.rgba(255, 255, 255, 60);

    private static HudElement draggingElement;
    private static int startX;
    private static int startY;

    private static float snapX = 0f;
    private static float snapY = 0f;
    private static long  lastSnapTime = System.currentTimeMillis();

    private static final List<Integer> activeGuideX = new ArrayList<>();
    private static final List<Integer> activeGuideY = new ArrayList<>();

    private static final Map<HudElement, SweepAnim> sweepAnimations = new HashMap<>();
    private static final Map<HudElement, Boolean>   wasHovered      = new HashMap<>();

    public static void onDraw(DrawContext context, int mouseX, int mouseY, float delta, boolean isChatScreen) {
        HudManager hudManager = getHudManager();
        if (hudManager == null) return;

        Hud hud = Hud.getInstance();
        if (hud == null || !hud.isState()) return;

        if (!isChatScreen) {
            if (draggingElement != null) {
                DragConfig.getInstance().save();
                draggingElement = null;
            }
            sweepAnimations.clear();
            wasHovered.clear();
            activeGuideX.clear();
            activeGuideY.clear();
        }

        MinecraftClient mc = MinecraftClient.getInstance();
        int screenW = mc.getWindow().getScaledWidth();
        int screenH = mc.getWindow().getScaledHeight();

        if (isChatScreen && draggingElement != null) {
            long now = System.currentTimeMillis();
            float dt = Math.min((now - lastSnapTime) / 1000f, 0.1f);
            lastSnapTime = now;

            int rawX = Math.max(0, Math.min(mouseX - startX, screenW - draggingElement.getWidth()));
            int rawY = Math.max(0, Math.min(mouseY - startY, screenH - draggingElement.getHeight()));

            activeGuideX.clear();
            activeGuideY.clear();

            int snappedX = rawX;
            int snappedY = rawY;
            int bestDX = SNAP_RADIUS + 1;
            int bestDY = SNAP_RADIUS + 1;

            for (HudElement el : hudManager.getEnabledElements()) {
                if (el == draggingElement || !el.visible()) continue;

                int ex = el.getX();
                int ey = el.getY();
                int ew = el.getWidth();
                int eh = el.getHeight();

                int[] xCandidates = { ex, ex + ew, ex + ew / 2,
                                      ex - draggingElement.getWidth(),
                                      ex + ew - draggingElement.getWidth() };
                for (int cx : xCandidates) {
                    int d = Math.abs(rawX - cx);
                    if (d < bestDX) { bestDX = d; snappedX = cx; }
                }

                int[] yCandidates = { ey, ey + eh, ey + eh / 2,
                                      ey - draggingElement.getHeight(),
                                      ey + eh - draggingElement.getHeight() };
                for (int cy : yCandidates) {
                    int d = Math.abs(rawY - cy);
                    if (d < bestDY) { bestDY = d; snappedY = cy; }
                }
            }

            int[] screenXCandidates = { 0, screenW / 2 - draggingElement.getWidth() / 2, screenW - draggingElement.getWidth() };
            int[] screenYCandidates = { 0, screenH / 2 - draggingElement.getHeight() / 2, screenH - draggingElement.getHeight() };
            for (int cx : screenXCandidates) {
                int d = Math.abs(rawX - cx);
                if (d < bestDX) { bestDX = d; snappedX = cx; }
            }
            for (int cy : screenYCandidates) {
                int d = Math.abs(rawY - cy);
                if (d < bestDY) { bestDY = d; snappedY = cy; }
            }

            if (bestDX <= SNAP_RADIUS) {
                for (HudElement el : hudManager.getEnabledElements()) {
                    if (el == draggingElement || !el.visible()) continue;
                    int ex = el.getX(); int ew = el.getWidth();
                    if (snappedX == ex || snappedX == ex + ew || snappedX + draggingElement.getWidth() == ex || snappedX + draggingElement.getWidth() == ex + ew) {
                        if (!activeGuideX.contains(snappedX)) activeGuideX.add(snappedX);
                        if (!activeGuideX.contains(snappedX + draggingElement.getWidth())) activeGuideX.add(snappedX + draggingElement.getWidth());
                    }
                }
                if (snappedX == 0 || snappedX == screenW - draggingElement.getWidth()) {
                    if (!activeGuideX.contains(snappedX)) activeGuideX.add(snappedX);
                }
                if (snappedX == screenW / 2 - draggingElement.getWidth() / 2) {
                    int cx = screenW / 2;
                    if (!activeGuideX.contains(cx)) activeGuideX.add(cx);
                }
            }
            if (bestDY <= SNAP_RADIUS) {
                for (HudElement el : hudManager.getEnabledElements()) {
                    if (el == draggingElement || !el.visible()) continue;
                    int ey = el.getY(); int eh = el.getHeight();
                    if (snappedY == ey || snappedY == ey + eh || snappedY + draggingElement.getHeight() == ey || snappedY + draggingElement.getHeight() == ey + eh) {
                        if (!activeGuideY.contains(snappedY)) activeGuideY.add(snappedY);
                        if (!activeGuideY.contains(snappedY + draggingElement.getHeight())) activeGuideY.add(snappedY + draggingElement.getHeight());
                    }
                }
                if (snappedY == 0 || snappedY == screenH - draggingElement.getHeight()) {
                    if (!activeGuideY.contains(snappedY)) activeGuideY.add(snappedY);
                }
                if (snappedY == screenH / 2 - draggingElement.getHeight() / 2) {
                    int cy = screenH / 2;
                    if (!activeGuideY.contains(cy)) activeGuideY.add(cy);
                }
            }

            snapX = lerp(snapX, snappedX, dt * SNAP_LERP_SPEED);
            snapY = lerp(snapY, snappedY, dt * SNAP_LERP_SPEED);
            snapX = Math.max(0, Math.min(snapX, screenW - draggingElement.getWidth()));
            snapY = Math.max(0, Math.min(snapY, screenH - draggingElement.getHeight()));

            draggingElement.setX(Math.round(snapX));
            draggingElement.setY(Math.round(snapY));
        }

        if (isChatScreen) {
            for (int gx : activeGuideX) {
                context.fill(gx, 0, gx + 1, screenH, GUIDE_COLOR);
            }
            for (int gy : activeGuideY) {
                context.fill(0, gy, screenW, gy + 1, GUIDE_COLOR);
            }
        }

        hudManager.render(context, delta, mouseX, mouseY);

        if (isChatScreen) {
            for (HudElement element : hudManager.getEnabledElements()) {
                if (!element.visible()) {
                    sweepAnimations.remove(element);
                    wasHovered.remove(element);
                    continue;
                }
                if (EXCLUDED_ELEMENTS.contains(element.getName())) continue;

                boolean isHovered = isHovered(element, mouseX, mouseY);
                boolean previouslyHovered = wasHovered.getOrDefault(element, false);

                float rounding = element.getRoundingRadius();
                float offset = 3.0f;
                SweepAnim anim = sweepAnimations.computeIfAbsent(element, e -> new SweepAnim(0.05f));
                if (isHovered && !previouslyHovered) anim.start();
                else if (!isHovered && previouslyHovered) anim.reset();
                wasHovered.put(element, isHovered);
                anim.update();

                if (isHovered || anim.isActive()) {
                    Render2D.glowOutline(
                        element.getX() - offset, element.getY() - offset,
                        element.getWidth() + offset * 2f, element.getHeight() + offset * 2f,
                        1.0f, OUTLINE_COLOR, Math.max(0f, rounding + offset),
                        anim.getProgress(), 0.3f
                    );
                }
                if (!isHovered && anim.isCompleted()) {
                    sweepAnimations.remove(element);
                    wasHovered.remove(element);
                }
            }
        }
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * Math.min(1f, t);
    }

    public static void onMouseClick(Click click) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(mc.currentScreen instanceof ChatScreen)) return;
        if (click.button() != 0) return;

        HudManager hudManager = getHudManager();
        if (hudManager == null) return;

        double mouseX = click.x(), mouseY = click.y();
        HudElement element = hudManager.getElementAt(mouseX, mouseY);
        if (element instanceof AbstractHudElement ae && ae.isDraggable()) {
            draggingElement = element;
            startX = (int) mouseX - element.getX();
            startY = (int) mouseY - element.getY();
            snapX = element.getX();
            snapY = element.getY();
            lastSnapTime = System.currentTimeMillis();
        }
    }

    public static void onMouseRelease(Click click) {
        if (click.button() == 0 && draggingElement != null) {
            DragConfig.getInstance().save();
            draggingElement = null;
            activeGuideX.clear();
            activeGuideY.clear();
        }
    }

    public static void resetDragging() {
        if (draggingElement != null) {
            DragConfig.getInstance().save();
            draggingElement = null;
        }
        sweepAnimations.clear();
        wasHovered.clear();
        activeGuideX.clear();
        activeGuideY.clear();
    }

    public static boolean isDragging() {
        return draggingElement != null;
    }

    private static boolean isHovered(HudElement element, double mouseX, double mouseY) {
        int x = element.getX(), y = element.getY();
        return mouseX >= x && mouseX <= x + element.getWidth()
            && mouseY >= y && mouseY <= y + element.getHeight();
    }

    private static HudManager getHudManager() {
        if (Initialization.getInstance() == null) return null;
        if (Initialization.getInstance().getManager() == null) return null;
        return Initialization.getInstance().getManager().getHudManager();
    }

    public static void tick() {
        HudManager hudManager = getHudManager();
        if (hudManager != null) hudManager.tick();
    }
}
