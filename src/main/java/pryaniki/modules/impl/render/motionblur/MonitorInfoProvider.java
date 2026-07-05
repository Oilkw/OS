

package pryaniki.modules.impl.render.motionblur;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;

public final class MonitorInfoProvider {
    private static long lastMonitorHandle = 0L;
    private static int lastRefreshRate = 60;
    private static long lastCheckTime = 0L;
    private static final long CHECK_INTERVAL_NS = 1000000000L;

    private MonitorInfoProvider() {
    }

    public static void updateDisplayInfo() {
        long now = System.nanoTime();
        if (now - lastCheckTime < 1000000000L) {
            return;
        }
        lastCheckTime = now;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.getWindow() == null) {
            return;
        }
        long window = client.getWindow().getHandle();
        long monitor = GLFW.glfwGetWindowMonitor((long)window);
        if (monitor == 0L) {
            monitor = MonitorInfoProvider.getMonitorFromWindowPosition(window, client.getWindow().getWidth(), client.getWindow().getHeight());
        }
        if (monitor != lastMonitorHandle) {
            lastRefreshRate = MonitorInfoProvider.detectRefreshRateFromMonitor(monitor);
            lastMonitorHandle = monitor;
        }
    }

    public static int getRefreshRate() {
        return lastRefreshRate;
    }

    private static long getMonitorFromWindowPosition(long window, int windowWidth, int windowHeight) {
        int[] winX = new int[1];
        int[] winY = new int[1];
        GLFW.glfwGetWindowPos((long)window, (int[])winX, (int[])winY);
        int windowCenterX = winX[0] + windowWidth / 2;
        int windowCenterY = winY[0] + windowHeight / 2;
        long monitorResult = GLFW.glfwGetPrimaryMonitor();
        PointerBuffer monitors = GLFW.glfwGetMonitors();
        if (monitors != null) {
            for (int i = 0; i < monitors.limit(); ++i) {
                long monitor = monitors.get(i);
                int[] mx = new int[1];
                int[] my = new int[1];
                GLFW.glfwGetMonitorPos((long)monitor, (int[])mx, (int[])my);
                GLFWVidMode mode = GLFW.glfwGetVideoMode((long)monitor);
                if (mode == null) continue;
                int mw = mode.width();
                int mh = mode.height();
                if (windowCenterX < mx[0] || windowCenterX >= mx[0] + mw || windowCenterY < my[0] || windowCenterY >= my[0] + mh) continue;
                monitorResult = monitor;
                break;
            }
        }
        return monitorResult;
    }

    private static int detectRefreshRateFromMonitor(long monitor) {
        GLFWVidMode vidMode = GLFW.glfwGetVideoMode((long)monitor);
        return vidMode != null ? vidMode.refreshRate() : 60;
    }
}


