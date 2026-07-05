

package pryaniki.modules.impl.misc;

import java.util.Arrays;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.util.network.Network;
import pryaniki.util.repository.friend.FriendUtils;

public class AutoTpAccept
extends ModuleStructure {
    private final String[] teleportMessages = new String[]{"Запрос на телепортацию от", "Принять - /tpyes", "Отклонить - /tpno", "в течение 15 секунд"};
    private boolean canAccept;
    private final BooleanSetting friendSetting = new BooleanSetting("Только друзья", "Будет принимать запросы только от друзей").setValue(true);

    public AutoTpAccept() {
        super("AutoTpAccept", "Auto Tp Accept", ModuleCategory.MISC);
        this.settings(this.friendSetting);
    }

    @EventHandler
    public void onPacket(PacketEvent e) {
        Packet<?> packet = e.getPacket();
        if (packet instanceof GameMessageS2CPacket) {
            boolean validPlayer;
            GameMessageS2CPacket m = (GameMessageS2CPacket)packet;
            String message = m.content().getString();
            boolean bl = validPlayer = !this.friendSetting.isValue() || FriendUtils.getFriends().stream().anyMatch(s -> message.contains(s.getName()));
            if (this.isTeleportMessage(message)) {
                this.canAccept = validPlayer;
            }
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (!Network.isPvp() && this.canAccept) {
            AutoTpAccept.mc.player.networkHandler.sendChatCommand("tpyes");
            this.canAccept = false;
        }
    }

    private boolean isTeleportMessage(String message) {
        return Arrays.stream(this.teleportMessages).map(String::toLowerCase).anyMatch(message::contains);
    }
}


