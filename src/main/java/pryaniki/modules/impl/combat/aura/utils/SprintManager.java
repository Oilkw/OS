package pryaniki.modules.impl.combat.aura.utils;

import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import pryaniki.IMinecraft;
import pryaniki.events.api.types.EventListener;

public class SprintManager implements IMinecraft {

    public SprintType sprintType;

    public SprintManager(SprintType sprintType) {
        this.sprintType = sprintType;
    }

    /**
     * Останавливает спринт легитным способом (только клиентская сторона).
     * Возвращает true если спринт был остановлен.
     */
    public boolean legitStop() {
        if (sprintType == SprintType.LEGIT && mc.player != null && mc.player.isSprinting()) {
            mc.player.setSprinting(false);
            mc.player.sendSprintingPacket();
            return true;
        }
        return false;
    }

    /**
     * Останавливает спринт через пакет (rage-стиль).
     * Возвращает true если спринт был остановлен.
     */
    public boolean rageStop() {
        if (sprintType == SprintType.RAGE && mc.player != null && mc.getNetworkHandler() != null) {
            boolean wasSprinting = EventListener.serverSprint || mc.player.isSprinting();
            if (wasSprinting) {
                sendSprintPacket(ClientCommandC2SPacket.Mode.STOP_SPRINTING);
                mc.player.setSprinting(false);
                return true;
            }
        }
        return false;
    }

    /**
     * Возобновляет спринт через пакет после удара (rage-стиль).
     */
    public void rageResume(boolean canSprint) {
        if (sprintType == SprintType.RAGE && mc.player != null && mc.getNetworkHandler() != null && canSprint) {
            sendSprintPacket(ClientCommandC2SPacket.Mode.START_SPRINTING);
            mc.player.setSprinting(true);
        }
    }

    private void sendSprintPacket(ClientCommandC2SPacket.Mode mode) {
        mc.getNetworkHandler().sendPacket((Packet<?>) new ClientCommandC2SPacket(mc.player, mode));
    }

    public enum SprintType {
        RAGE, LEGIT, NONE
    }
}
