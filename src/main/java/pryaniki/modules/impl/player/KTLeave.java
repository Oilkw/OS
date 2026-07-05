
package pryaniki.modules.impl.player;

import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.GameLeftEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SliderSettings;

public class KTLeave
extends ModuleStructure {
    private final SliderSettings packets = new SliderSettings("Кол-во пакетов", "Количество отправляемых пакетов").range(1.0f, 7.0f).setValue(5.0f);
    private int ticks = 0;

    public KTLeave() {
        super("KTLeave", "KT Leave", ModuleCategory.PLAYER);
        this.settings(this.packets);
    }

    @Override
    public void activate() {
        this.ticks = 0;
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (KTLeave.mc.player == null || KTLeave.mc.world == null || KTLeave.mc.getNetworkHandler() == null) {
            this.setState(false);
            return;
        }
        ++this.ticks;
        if (this.ticks >= 1) {
            this.ticks = 0;
            int count = (int)this.packets.getValue();
            for (int i = 0; i < count; ++i) {
                KTLeave.mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.STOP_DESTROY_BLOCK, BlockPos.ORIGIN, Direction.DOWN));
            }
        }
    }

    @EventHandler
    public void onGameLeft(GameLeftEvent event) {
        this.setState(false);
    }
}
