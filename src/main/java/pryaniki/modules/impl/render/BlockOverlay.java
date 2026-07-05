

package pryaniki.modules.impl.render;

import java.awt.Color;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.Instance;
import pryaniki.util.render.Render3D;

public class BlockOverlay
extends ModuleStructure {
    public static BlockOverlay getInstance() {
        return Instance.get(BlockOverlay.class);
    }

    public BlockOverlay() {
        super("BlockOverlay", "Block Overlay", ModuleCategory.RENDER);
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {
        BlockHitResult result;
        HitResult hitResult = BlockOverlay.mc.crosshairTarget;
        if (hitResult instanceof BlockHitResult && (result = (BlockHitResult)hitResult).getType().equals((Object)HitResult.Type.BLOCK)) {
            BlockPos pos = result.getBlockPos();
            Render3D.drawShapeAlternative(pos, BlockOverlay.mc.world.getBlockState(pos).getOutlineShape((BlockView)BlockOverlay.mc.world, pos), new Color(109, 252, 255, 230).getRGB(), 1.5f, true, true);
        }
    }
}


