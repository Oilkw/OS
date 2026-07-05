package pryaniki.modules.impl.combat;

import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import net.minecraft.block.Blocks;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.AttackEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.util.Instance;
import pryaniki.util.string.PlayerInteractionHelper;

@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PacketCriticals extends ModuleStructure {

    public static PacketCriticals getInstance() {
        return Instance.get(PacketCriticals.class);
    }

    public PacketCriticals() {
        super("PacketCriticals", "Бьет критами под эффект плавного падения / в паутине", ModuleCategory.COMBAT);
    }

    @EventHandler
    public void onAttack(AttackEvent event) {
        if (mc.player == null || mc.world == null) return;

        boolean inWeb = PlayerInteractionHelper.isPlayerInBlock(Blocks.COBWEB);

        double x = mc.player.getX();
        double y = mc.player.getY();
        double z = mc.player.getZ();

        if (inWeb) {
            mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.00300, z, false, false));
            mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false, false));
        }
    }
}
