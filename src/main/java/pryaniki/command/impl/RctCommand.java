package pryaniki.command.impl;

import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import pryaniki.command.Command;

import static pryaniki.IMinecraft.mc;

public class RctCommand extends Command {

    public RctCommand() {
        super("rct", "Автоматический реконнект на выбранный режим");
    }

    @Override
    public void execute(String label, String[] args) {
        if (mc.player == null || mc.world == null) return;

        Scoreboard scoreboard = mc.world.getScoreboard();
        ScoreboardObjective objective = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        if (objective == null) {
            logDirect("§cНе удалось найти scoreboard!");
            return;
        }

        String mode = determineMode(scoreboard, objective);
        if (mode == null) {
            logDirect("§cРежим не найден!");
            return;
        }

        logDirect("§7Обнаружен режим: §e" + getModeDisplayName(mode));
        logDirect("§7Переподключение...");

        String command = getCommandForMode(mode);

        new Thread(() -> {
            try {
                Thread.sleep(500L);
                mc.player.networkHandler.sendChatCommand("hub");
                Thread.sleep(5000L);
                mc.player.networkHandler.sendChatCommand(command);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
    }

    private String determineMode(Scoreboard scoreboard, ScoreboardObjective objective) {
        for (ScoreboardEntry entry : scoreboard.getScoreboardEntries(objective)) {
            String text = Team.decorateName(
                scoreboard.getScoreHolderTeam(entry.owner()),
                entry.name()
            ).getString();

            if (text.contains("Режим: Турбо гриф №1")) return "turbo_grief1";
            if (text.contains("Режим: Гриф №1")) return "grief1";
            if (text.contains("Режим: Гриф №2")) return "grief2";
            if (text.contains("Режим: Гриф №3")) return "grief3";
            if (text.contains("Режим: Дуэли")) return "duels";
            if (text.contains("Режим: Анархия №1")) return "hard";
        }
        return null;
    }

    private String getCommandForMode(String mode) {
        switch (mode) {
            case "turbo_grief1": return "srv fast";
            case "grief1":       return "srv grief";
            case "grief2":       return "srv grief2";
            case "grief3":       return "srv grief3";
            case "duels":        return "srv duels";
            case "hard":         return "srv hard";
            default:             return "srv";
        }
    }

    private String getModeDisplayName(String mode) {
        switch (mode) {
            case "turbo_grief1": return "Турбо гриф №1";
            case "grief1":       return "Гриф №1";
            case "grief2":       return "Гриф №2";
            case "grief3":       return "Гриф №3";
            case "duels":        return "Дуэли";
            case "hard":         return "Анархия №1";
            default:             return mode;
        }
    }
}
