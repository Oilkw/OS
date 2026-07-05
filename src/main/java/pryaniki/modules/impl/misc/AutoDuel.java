

package pryaniki.modules.impl.misc;

import com.google.common.collect.Lists;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.GameMessageS2CPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.modules.module.setting.implement.TextSetting;
import pryaniki.util.timer.TimerUtil;

public class AutoDuel
extends ModuleStructure {
    private final Pattern pattern = Pattern.compile("^\\w{3,16}$");
    private final SelectSetting mode = new SelectSetting("Режим", "Режим дуэли").value("Шары", "Щит", "Шипы 3", "Незеритка", "Читерский рай", "Лук", "Классик", "Тотемы", "Нодебафф").selected("Шары");
    private final SliderSettings slowTime = new SliderSettings("Скорость отправки", "Задержка между запросами").setValue(500.0f).range(300.0f, 1000.0f);
    private final BooleanSetting babki = new BooleanSetting("Играть на деньги", "Ставка монет").setValue(false);
    private final TextSetting money = new TextSetting("Монет", "Количество монет для ставки").setText("10000").visible(() -> this.babki.isValue());
    private double lastPosX;
    private double lastPosY;
    private double lastPosZ;
    private final List<String> sent = Lists.newArrayList();
    private final TimerUtil counter = TimerUtil.create();
    private final TimerUtil counter2 = TimerUtil.create();
    private final TimerUtil counterChoice = TimerUtil.create();
    private final TimerUtil counterTo = TimerUtil.create();

    public AutoDuel() {
        super("AutoDuel", "Auto Duel", ModuleCategory.MISC);
        this.settings(this.mode, this.slowTime, this.babki, this.money);
    }

    @Override
    public void activate() {
        this.counter.resetCounter();
        this.counter2.resetCounter();
        this.counterChoice.resetCounter();
        this.counterTo.resetCounter();
        this.sent.clear();
        super.activate();
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (AutoDuel.mc.player == null || AutoDuel.mc.world == null) {
            return;
        }
        this.handleDuelLogic();
        this.handleScreenInteraction();
    }

    @EventHandler
    public void onPacket(PacketEvent event) {
        GameMessageS2CPacket chat;
        String text;
        Packet<?> packet;
        if (event.getType() == PacketEvent.Type.RECEIVE && (packet = event.getPacket()) instanceof GameMessageS2CPacket && ((text = (chat = (GameMessageS2CPacket)packet).content().getString()).contains("начало") && text.contains("через") && text.contains("секунд!") || text.contains("дуэли » во время поединка запрещено использовать команды"))) {
            this.setState(false);
        }
    }

    private void handleDuelLogic() {
        List<String> players = this.getOnlinePlayers();
        double distance = Math.sqrt(Math.pow(this.lastPosX - AutoDuel.mc.player.getX(), 2.0) + Math.pow(this.lastPosY - AutoDuel.mc.player.getY(), 2.0) + Math.pow(this.lastPosZ - AutoDuel.mc.player.getZ(), 2.0));
        if (distance > 500.0) {
            this.setState(false);
            return;
        }
        this.lastPosX = AutoDuel.mc.player.getX();
        this.lastPosY = AutoDuel.mc.player.getY();
        this.lastPosZ = AutoDuel.mc.player.getZ();
        if (this.counter2.hasTimeElapsed(800L * (long)players.size())) {
            this.sent.clear();
            this.counter2.resetCounter();
        }
        for (String player : players) {
            if (this.sent.contains(player) || player.equals(AutoDuel.mc.player.getGameProfile().name()) || !this.counter.hasTimeElapsed((long)this.slowTime.getValue())) continue;
            this.sendDuelRequest(player);
            this.sent.add(player);
            this.counter.resetCounter();
        }
    }

    private void sendDuelRequest(String player) {
        if (this.babki.isValue()) {
            AutoDuel.mc.player.networkHandler.sendChatCommand("duel " + player + " " + this.money.getText());
        } else {
            AutoDuel.mc.player.networkHandler.sendChatCommand("duel " + player);
        }
    }

    private void handleScreenInteraction() {
        ScreenHandler screenHandler;
        if (AutoDuel.mc.currentScreen != null && (screenHandler = AutoDuel.mc.player.currentScreenHandler) instanceof ScreenHandler) {
            ScreenHandler chest = screenHandler;
            String title = AutoDuel.mc.currentScreen.getTitle().getString();
            if (title.contains("Выбор набора (1/1)")) {
                if (this.counterChoice.hasTimeElapsed(150L)) {
                    int slotID = this.getKitSlot();
                    if (slotID >= 0) {
                        AutoDuel.mc.interactionManager.clickSlot(AutoDuel.mc.player.currentScreenHandler.syncId, slotID, 0, SlotActionType.QUICK_MOVE, (PlayerEntity)AutoDuel.mc.player);
                    }
                    this.counterChoice.resetCounter();
                }
            } else if (title.contains("Настройка поединка") && this.counterTo.hasTimeElapsed(150L)) {
                AutoDuel.mc.interactionManager.clickSlot(chest.syncId, 0, 0, SlotActionType.QUICK_MOVE, (PlayerEntity)AutoDuel.mc.player);
                this.counterTo.resetCounter();
            }
        }
    }

    private int getKitSlot() {
        return switch (this.mode.getSelected()) {
            case "Щит" -> 0;
            case "Шипы 3" -> 1;
            case "Лук" -> 2;
            case "Тотемы" -> 3;
            case "Нодебафф" -> 4;
            case "Шары" -> 5;
            case "Классик" -> 6;
            case "Читерский рай" -> 7;
            case "Незеритка" -> 8;
            default -> -1;
        };
    }

    private List<String> getOnlinePlayers() {
        return AutoDuel.mc.player.networkHandler.getPlayerList().stream().map(PlayerListEntry::getProfile).map(GameProfile::name).filter(profileName -> this.pattern.matcher((CharSequence)profileName).matches()).collect(Collectors.toList());
    }
}


