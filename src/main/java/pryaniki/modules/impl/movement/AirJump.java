
package pryaniki.modules.impl.movement;

import net.minecraft.util.math.Box;
import net.minecraft.util.math.BlockPos;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.JumpEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.Instance;
import pryaniki.util.timer.StopWatch;

public class AirJump extends ModuleStructure {
    private final StopWatch stopWatch = new StopWatch();

    public static AirJump getInstance() {
        return Instance.get(AirJump.class);
    }

    public AirJump() {
        super("AirJump", "Прыжки в воздухе", ModuleCategory.MOVEMENT);
    }

    @EventHandler
    public void onJump(JumpEvent e) {
        this.stopWatch.reset();
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (mc.player == null || mc.world == null) return;

        Box playerBox = mc.player.getBoundingBox().offset(mc.player.getEntityPos()).contract(1e-3);
        Box checkBox = playerBox.withMinY((playerBox.minY + playerBox.maxY) / 2.0 - 0.2).withMaxY(playerBox.minY + 0.4);

        if (this.stopWatch.finished(400) && this.hasCollisionBelow(checkBox)) {
            mc.player.setOnGround(true);
            mc.player.setVelocity(mc.player.getVelocity().x, 0.6, mc.player.getVelocity().z);
        }
    }

    private boolean hasCollisionBelow(Box box) {
        int minX = (int)Math.floor(box.minX);
        int minY = (int)Math.floor(box.minY);
        int minZ = (int)Math.floor(box.minZ);
        int maxX = (int)Math.floor(box.maxX);
        int maxY = (int)Math.floor(box.maxY);
        int maxZ = (int)Math.floor(box.maxZ);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!mc.world.getBlockState(pos).isAir()) {
                        var shape = mc.world.getBlockState(pos).getCollisionShape(mc.world, pos);
                        if (!shape.isEmpty()) {
                            for (var bb : shape.getBoundingBoxes()) {
                                if (bb.getLengthY() > 0.1) {
                                    return true;
                                }
                            }
                        }
                    }
                }
            }
        }
        return false;
    }
}
