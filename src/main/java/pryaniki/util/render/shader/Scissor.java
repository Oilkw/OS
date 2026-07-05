

package pryaniki.util.render.shader;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.opengl.GL11;

public class Scissor {
    private static final MinecraftClient mc = MinecraftClient.getInstance();
    private static int[][] scissorStack = new int[64][4];
    private static int scissorStackSize = 0;

    public static void enable(float x, float y, float width, float height, float guiScale) {
        int windowHeight = mc.getWindow().getHeight();
        int scissorX = (int)(x * guiScale);
        int scissorY = (int)((float)windowHeight - (y + height) * guiScale);
        int scissorWidth = (int)(width * guiScale);
        int scissorHeight = (int)(height * guiScale);
        scissorX = Math.max(0, scissorX);
        scissorY = Math.max(0, scissorY);
        scissorWidth = Math.max(0, scissorWidth);
        scissorHeight = Math.max(0, scissorHeight);
        if (scissorStackSize > 0) {
            int[] parent = scissorStack[scissorStackSize - 1];
            int parentX = parent[0];
            int parentY = parent[1];
            int parentX2 = parentX + parent[2];
            int parentY2 = parentY + parent[3];
            int newX2 = scissorX + scissorWidth;
            int newY2 = scissorY + scissorHeight;
            scissorX = Math.max(scissorX, parentX);
            scissorY = Math.max(scissorY, parentY);
            newX2 = Math.min(newX2, parentX2);
            newY2 = Math.min(newY2, parentY2);
            scissorWidth = Math.max(0, newX2 - scissorX);
            scissorHeight = Math.max(0, newY2 - scissorY);
        }
        ensureStackCapacity();
        int[] current = scissorStack[scissorStackSize++];
        current[0] = scissorX;
        current[1] = scissorY;
        current[2] = scissorWidth;
        current[3] = scissorHeight;
        GL11.glEnable((int)3089);
        GL11.glScissor((int)scissorX, (int)scissorY, (int)scissorWidth, (int)scissorHeight);
    }

    public static void enable(float x, float y, float width, float height) {
        int currentGuiScale = mc.getWindow().calculateScaleFactor(((Integer)Scissor.mc.options.getGuiScale().getValue()).intValue(), mc.forcesUnicodeFont());
        Scissor.enable(x, y, width, height, currentGuiScale);
    }

    public static void disable() {
        if (scissorStackSize > 0) {
            --scissorStackSize;
        }
        if (scissorStackSize == 0) {
            GL11.glDisable((int)3089);
        } else {
            int[] parent = scissorStack[scissorStackSize - 1];
            GL11.glScissor((int)parent[0], (int)parent[1], (int)parent[2], (int)parent[3]);
        }
    }

    public static void reset() {
        scissorStackSize = 0;
        GL11.glDisable((int)3089);
    }

    private static void ensureStackCapacity() {
        if (scissorStackSize < scissorStack.length) {
            return;
        }
        int[][] larger = new int[scissorStack.length * 2][4];
        System.arraycopy(scissorStack, 0, larger, 0, scissorStack.length);
        scissorStack = larger;
    }
}


