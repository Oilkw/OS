

package pryaniki.util.repository.way;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.client.render.Camera;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import pryaniki.IMinecraft;
import pryaniki.events.api.EventHandler;
import pryaniki.events.api.EventManager;
import pryaniki.events.impl.DrawEvent;
import pryaniki.util.config.impl.way.WayConfig;
import pryaniki.util.math.Projection;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Font;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.repository.way.Way;

public class WayRepository
implements IMinecraft {
    private static WayRepository instance;
    private final List<Way> wayList = new ArrayList<Way>();

    public WayRepository() {
        instance = this;
    }

    public static WayRepository getInstance() {
        if (instance == null) {
            instance = new WayRepository();
        }
        return instance;
    }

    public void init() {
        EventManager.register(this);
        WayConfig.getInstance().load();
    }

    public boolean isEmpty() {
        return this.wayList.isEmpty();
    }

    public void addWay(String name, BlockPos pos, String server) {
        this.wayList.add(new Way(name, pos, server));
    }

    public void addWayAndSave(String name, BlockPos pos, String server) {
        this.addWay(name, pos, server);
        WayConfig.getInstance().save();
    }

    public boolean hasWay(String name) {
        return this.wayList.stream().anyMatch(way -> way.name().equalsIgnoreCase(name));
    }

    public Optional<Way> getWay(String name) {
        return this.wayList.stream().filter(way -> way.name().equalsIgnoreCase(name)).findFirst();
    }

    public void deleteWay(String name) {
        this.wayList.removeIf(way -> way.name().equalsIgnoreCase(name));
    }

    public void deleteWayAndSave(String name) {
        this.deleteWay(name);
        WayConfig.getInstance().save();
    }

    public void clearList() {
        this.wayList.clear();
    }

    public void clearListAndSave() {
        this.clearList();
        WayConfig.getInstance().save();
    }

    public int size() {
        return this.wayList.size();
    }

    public List<String> getWayNames() {
        return this.wayList.stream().map(Way::name).collect(Collectors.toList());
    }

    public List<String> getWayNamesForServer(String server) {
        return this.wayList.stream().filter(way -> way.server().equalsIgnoreCase(server)).map(Way::name).collect(Collectors.toList());
    }

    public void setWays(List<Way> ways) {
        this.wayList.clear();
        this.wayList.addAll(ways);
    }

    public String getCurrentServer() {
        if (mc.getNetworkHandler() == null || mc.getNetworkHandler().getServerInfo() == null) {
            return "";
        }
        return WayRepository.mc.getNetworkHandler().getServerInfo().address;
    }

    private boolean isInFrontOfCamera(Vec3d worldPos) {
        double lookZ;
        double lookY;
        Camera camera = WayRepository.mc.gameRenderer.getCamera();
        if (camera == null || !camera.isReady()) {
            return false;
        }
        Vec3d cameraPos = camera.getCameraPos();
        Vec3d toPoint = worldPos.subtract(cameraPos);
        float yaw = camera.getYaw();
        float pitch = camera.getPitch();
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);
        double lookX = -Math.sin(yawRad) * Math.cos(pitchRad);
        Vec3d lookDir = new Vec3d(lookX, lookY = -Math.sin(pitchRad), lookZ = Math.cos(yawRad) * Math.cos(pitchRad));
        return lookDir.dotProduct(toPoint) > 0.0;
    }

    @EventHandler
    public void onRender2D(DrawEvent event) {
        if (this.isEmpty() || WayRepository.mc.player == null || WayRepository.mc.world == null) {
            return;
        }
        if (mc.getNetworkHandler() == null || mc.getNetworkHandler().getServerInfo() == null) {
            return;
        }
        String currentServer = this.getCurrentServer();
        for (Way way : this.wayList) {
            Vec3d wayVec;
            if (!way.server().equalsIgnoreCase(currentServer) || !this.isInFrontOfCamera(wayVec = way.pos().toCenterPos())) continue;
            Vec3d screenPos = Projection.worldSpaceToScreenSpace(wayVec);
            if (screenPos.z <= 0.0 || screenPos.z >= 1.0) continue;
            double distance = WayRepository.mc.player.getEntityPos().distanceTo(wayVec);
            String text = way.name() + " - " + String.format("%.1f", distance) + "m";
            Font font = Fonts.BOLD;
            float fontSize = 6.0f;
            float textWidth = font.getWidth(text, fontSize);
            float textHeight = font.getHeight(fontSize);
            float padding = 3.0f;
            float x = (float)screenPos.x - textWidth / 2.0f;
            float y = (float)screenPos.y - textHeight / 2.0f;
            Render2D.rect(x - padding, y - padding + 0.5f, textWidth + padding * 2.0f, textHeight + padding * 2.0f, -535620843, 2.0f);
            font.drawCentered(text, (float)screenPos.x, y + 1.0f, fontSize, -1);
        }
    }

    public List<Way> getWayList() {
        return this.wayList;
    }
}


