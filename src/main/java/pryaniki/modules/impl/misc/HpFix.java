

package pryaniki.modules.impl.misc;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.scoreboard.ReadableScoreboardScore;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.number.StyledNumberFormat;
import net.minecraft.text.MutableText;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.repository.friend.FriendUtils;

public class HpFix extends ModuleStructure {
    
    private final SelectSetting mode = new SelectSetting("Режим", "Выберите режим работы модуля")
            .value("Really World", "Fun Time")
            .selected("Fun Time");

    public HpFix() {
        super("HpFix", "Исправляет отображение здоровья игроков", ModuleCategory.MISC);
        this.settings(mode);
    }

    private boolean isRW() {
        return mode.getSelected().equals("Really World") && isState();
    }

    private boolean isFT() {
        return mode.getSelected().equals("Fun Time") && isState();
    }

    @EventHandler
    public void onTick(TickEvent event) {
        if (!isFT()) return;
        if (mc.getNetworkHandler() == null || mc.getNetworkHandler().getServerInfo() == null) return;
        if (mc.world == null || mc.world.getScoreboard() == null) return;

        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player) continue;
            if (!isValidName(player.getName().getString())) continue;

            ScoreboardObjective scoreboard = null;
            String parsedHealth = "";
            
            if (mc.world.getScoreboard().getObjectiveForSlot(ScoreboardDisplaySlot.BELOW_NAME) != null) {
                scoreboard = mc.world.getScoreboard().getObjectiveForSlot(ScoreboardDisplaySlot.BELOW_NAME);
                if (scoreboard != null) {
                    ReadableScoreboardScore readableScoreboardScore = mc.world.getScoreboard().getScore(player, scoreboard);
                    MutableText mutableText = ReadableScoreboardScore.getFormattedScore(
                            readableScoreboardScore, 
                            scoreboard.getNumberFormatOr(StyledNumberFormat.EMPTY)
                    );
                    parsedHealth = mutableText.getString();
                }
            }
            
            float resolvedHealth = 0f;
            try {
                resolvedHealth = Float.parseFloat(parsedHealth);
            } catch (NumberFormatException ignored) {}

            if (!parsedHealth.isEmpty() && !parsedHealth.equals("0")) {
                player.setHealth(resolvedHealth);
            }
        }
    }

    private boolean isValidName(String name) {
        if (name == null || name.isEmpty()) return false;

        return name.matches("^[a-zA-Z0-9_]{3,16}$");
    }
}
