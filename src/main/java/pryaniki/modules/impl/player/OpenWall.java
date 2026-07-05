
package pryaniki.modules.impl.player;

import net.minecraft.block.BlockState;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.Instance;
import pryaniki.util.string.PlayerInteractionHelper;

public class OpenWall extends ModuleStructure {
    private final SliderSettings range = new SliderSettings("Range", "Дальность взаимодействия").setValue(6.0f).range(1.0f, 10.0f);

    public static OpenWall getInstance() {
        return Instance.get(OpenWall.class);
    }

    public OpenWall() {
        super("OpenWall", "Позволяет взаимодействовать с интерактивными блоками через стены", ModuleCategory.PLAYER);
        this.settings(this.range);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null || !mc.options.useKey.isPressed()) return;

        ClientPlayerEntity player = mc.player;
        Vec3d eyePos = player.getEyePos();
        Vec3d lookVec = player.getRotationVec(1.0f).normalize();
        double reach = this.range.getValue();
        double step = 0.25;
        int steps = Math.max(1, (int)(reach / step));
        BlockPos lastPos = null;

        for (int i = 0; i <= steps; i++) {
            Vec3d point = eyePos.add(lookVec.multiply(i * step));
            BlockPos pos = BlockPos.ofFloored(point);
            if (!pos.equals(lastPos)) {
                lastPos = pos;
                BlockState state = mc.world.getBlockState(pos);
                if (!state.isAir()) {
                    NamedScreenHandlerFactory factory = state.createScreenHandlerFactory(mc.world, pos);
                    if (factory != null) {
                        Direction side = this.getHitSide(eyePos, pos);
                        Vec3d hitPos = Vec3d.ofCenter(pos).add(Vec3d.of(side.getVector()).multiply(0.5));
                        BlockHitResult hitResult = new BlockHitResult(hitPos, side, pos, false);
                        PlayerInteractionHelper.sendSequencedPacket(seq -> new PlayerInteractBlockC2SPacket(Hand.MAIN_HAND, hitResult, seq));
                        player.swingHand(Hand.MAIN_HAND);
                        return;
                    }
                }
            }
        }
    }

    private Direction getHitSide(Vec3d eyePos, BlockPos pos) {
        double dx = eyePos.x - (pos.getX() + 0.5);
        double dy = eyePos.y - (pos.getY() + 0.5);
        double dz = eyePos.z - (pos.getZ() + 0.5);
        double adx = Math.abs(dx);
        double ady = Math.abs(dy);
        double adz = Math.abs(dz);
        if (adx > ady && adx > adz) {
            return dx > 0.0 ? Direction.EAST : Direction.WEST;
        } else if (ady > adz) {
            return dy > 0.0 ? Direction.UP : Direction.DOWN;
        } else {
            return dz > 0.0 ? Direction.SOUTH : Direction.NORTH;
        }
    }
}
