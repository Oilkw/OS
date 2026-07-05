

package pryaniki.modules.impl.player;

import java.util.Objects;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.GameJoinS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerRespawnS2CPacket;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.CameraPositionEvent;
import pryaniki.events.impl.ChunkOcclusionEvent;
import pryaniki.events.impl.GameLeftEvent;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.MoveEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.ColorSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.ColorUtil;
import pryaniki.util.Instance;
import pryaniki.util.math.MathUtils;
import pryaniki.util.move.MoveUtil;

public class FreeCam
extends ModuleStructure {
    private final SliderSettings speedSetting = new SliderSettings("Скорость", "Выберите скорость камеры отладки").setValue(2.0f).range(0.5f, 5.0f);
    private final BooleanSetting freezeSetting = new BooleanSetting("Заморозка", "Вы замораживаетесь на месте").setValue(false);
    private final BooleanSetting reloadChunksSetting = new BooleanSetting("Reload Chunks", "Отключает cave culling").setValue(true);
    private final BooleanSetting toggleOnLogSetting = new BooleanSetting("Toggle On Log", "Выключает при дисконнекте").setValue(true);
    public final ColorSetting fakeplayer = new ColorSetting("Color 1", "First gradient color").value(ColorUtil.getColor(255, 50, 100, 255));
    public Vec3d pos;
    public Vec3d prevPos;

    public static FreeCam getInstance() {
        return Instance.get(FreeCam.class);
    }

    public FreeCam() {
        super("FreeCam", "Free Cam", ModuleCategory.PLAYER);
        this.settings(this.speedSetting, this.freezeSetting, this.reloadChunksSetting, this.toggleOnLogSetting);
    }

    @Override
    public void activate() {
        this.prevPos = this.pos = FreeCam.mc.getEntityRenderDispatcher().camera.getCameraPos();
        if (this.reloadChunksSetting.isValue()) {
            FreeCam.mc.worldRenderer.reload();
        }
        super.activate();
    }

    @Override
    public void deactivate() {
        if (this.reloadChunksSetting.isValue()) {
            mc.execute(() -> ((WorldRenderer)FreeCam.mc.worldRenderer).reload());
        }
        super.deactivate();
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        Packet<?> packet = e.getPacket();
        Objects.requireNonNull(packet);
        if (packet instanceof PlayerMoveC2SPacket && this.freezeSetting.isValue()) {
            e.cancel();
        } else if (packet instanceof PlayerRespawnS2CPacket || packet instanceof GameJoinS2CPacket) {
            this.setState(false);
        }
    }

    @EventHandler
    public void onMove(MoveEvent e) {
        if (this.freezeSetting.isValue()) {
            e.setMovement(Vec3d.ZERO);
        }
    }

    @EventHandler
    public void onInput(InputEvent e) {
        float speed = this.speedSetting.getValue();
        double[] motion = MoveUtil.calculateDirection(e.forward(), e.sideways(), speed);
        this.prevPos = this.pos;
        this.pos = this.pos.add(motion[0], e.getInput().jump() ? (double)speed : (e.getInput().sneak() ? (double)(-speed) : 0.0), motion[1]);
        e.inputNone();
    }

    @EventHandler
    public void onCameraPosition(CameraPositionEvent e) {
        e.setPos(MathUtils.interpolate(this.prevPos, this.pos));
        FreeCam.mc.options.setPerspective(Perspective.FIRST_PERSON);
    }

    @EventHandler
    public void onChunkOcclusion(ChunkOcclusionEvent event) {
        event.setCancelled(true);
    }

    @EventHandler
    public void onGameLeft(GameLeftEvent event) {
        if (this.toggleOnLogSetting.isValue()) {
            this.setState(false);
        }
    }
}


