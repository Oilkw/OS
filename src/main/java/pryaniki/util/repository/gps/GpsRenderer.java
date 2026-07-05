package pryaniki.util.repository.gps;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import pryaniki.IMinecraft;
import pryaniki.events.api.EventHandler;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.DrawEvent;
import pryaniki.modules.impl.render.Hud;
import pryaniki.util.render.font.Font;
import pryaniki.util.render.font.Fonts;

public class GpsRenderer implements IMinecraft {

    private static final Identifier ARROW_TEXTURE = Identifier.of("pryaniki", "textures/world/arrow.png");
    private static final float SIZE = 1.5f;
    private static final float DISTANCE = 70.0f;

    private static final float FONT_SIZE = 6.0f;
    private static final Font FONT = Fonts.BOLD;

    private static GpsRenderer instance;

    public static BlockPos target = null;

    public static GpsRenderer getInstance() {
        if (instance == null) {
            instance = new GpsRenderer();
            EventManager.register(instance);
        }
        return instance;
    }

    @EventHandler
    public void onDraw(DrawEvent event) {
        if (mc.player == null || mc.world == null || target == null) return;

        DrawContext context = event.getDrawContext();
        int screenWidth = mc.getWindow().getScaledWidth();
        int screenHeight = mc.getWindow().getScaledHeight();
        float centerX = screenWidth / 2.0f;
        float centerY = screenHeight / 2.0f;

        Vec3d playerPos = mc.player.getEntityPos();
        double dx = target.getX() + 0.5 - playerPos.x;
        double dz = target.getZ() + 0.5 - playerPos.z;

        float cameraYaw = mc.gameRenderer.getCamera().getYaw();
        double yawRad = Math.toRadians(cameraYaw);
        double cos = MathHelper.cos((float) yawRad);
        double sin = MathHelper.sin((float) yawRad);
        double rotX = -(dx * cos + dz * sin);
        double rotZ = -(dz * cos - dx * sin);
        float angle = (float) (Math.atan2(rotZ, rotX) * 180.0 / Math.PI);

        float arrowX = centerX + DISTANCE * MathHelper.cos((float) Math.toRadians(angle));
        float arrowY = centerY + DISTANCE * MathHelper.sin((float) Math.toRadians(angle));

        int color = getThemeColor();

        drawArrow(context, arrowX, arrowY, angle, color);

        double distance = Math.sqrt(dx * dx + dz * dz);
        String distText = (int) distance + "m";
        float textWidth = FONT.getWidth(distText, FONT_SIZE);
        FONT.drawCentered(distText, arrowX, arrowY + 14.0f, FONT_SIZE, color);
    }

    private void drawArrow(DrawContext context, float x, float y, float angle, int color) {
        float size = 17.0f * SIZE;
        float halfSize = size / 2.0f;
        int intSize = (int) size;

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        context.getMatrices().rotate((float) Math.toRadians(angle));
        context.getMatrices().rotate((float) Math.toRadians(90.0));
        context.drawTexture(RenderPipelines.GUI_TEXTURED, ARROW_TEXTURE,
                (int)(1.0f - halfSize), -5,
                0.0f, 0.0f, intSize, intSize, intSize, intSize, color);
        context.getMatrices().popMatrix();
    }

    private int getThemeColor() {
        Hud hud = Hud.getInstance();
        return hud != null ? hud.bgColor.getColorNoAlpha() | 0xFF000000 : 0xFF5B3FD4;
    }
}
