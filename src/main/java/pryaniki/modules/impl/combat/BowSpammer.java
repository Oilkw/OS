

package pryaniki.modules.impl.combat;

import net.minecraft.item.BowItem;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;

public class BowSpammer
extends ModuleStructure {
    private final SliderSettings delay = new SliderSettings("Задержка", "Задержка между выстрелами").range(2.2f, 5.0f).setValue(2.5f);

    public BowSpammer() {
        super("BowSpammer", "Bow Spammer", ModuleCategory.COMBAT);
        this.settings(this.delay);
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (BowSpammer.mc.player == null || BowSpammer.mc.world == null) {
            return;
        }
        if (mc.getNetworkHandler() == null) {
            return;
        }
        if (!this.canShoot()) {
            return;
        }
        this.sendShootPackets();
        BowSpammer.mc.player.stopUsingItem();
    }

    private boolean canShoot() {
        if (!(BowSpammer.mc.player.getMainHandStack().getItem() instanceof BowItem)) {
            return false;
        }
        if (!BowSpammer.mc.player.isUsingItem()) {
            return false;
        }
        return (float)BowSpammer.mc.player.getItemUseTime() >= this.delay.getValue();
    }

    private void sendShootPackets() {
        mc.getNetworkHandler().sendPacket((Packet)new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.RELEASE_USE_ITEM, BlockPos.ORIGIN, Direction.DOWN));
        mc.getNetworkHandler().sendPacket((Packet)new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, 0, BowSpammer.mc.player.getYaw(), BowSpammer.mc.player.getPitch()));
    }

    public SliderSettings getDelay() {
        return this.delay;
    }
}


