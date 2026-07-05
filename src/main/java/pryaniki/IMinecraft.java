

package pryaniki;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.util.Window;
import pryaniki.util.render.draw.DrawEngine;
import pryaniki.util.render.draw.DrawEngineImpl;

public interface IMinecraft {
    public static final MinecraftClient mc = MinecraftClient.getInstance();
    public static final Window window = MinecraftClient.getInstance().getWindow();
    public static final Tessellator tessellator = Tessellator.getInstance();
    public static final RenderTickCounter tickCounter = mc.getRenderTickCounter();
    public static final DrawEngine drawEngine = new DrawEngineImpl();
}


