

package pryaniki.command.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pryaniki.command.Command;
import pryaniki.command.CommandManager;
import pryaniki.command.helpers.Paginator;
import pryaniki.command.helpers.TabCompleteHelper;
import pryaniki.command.impl.HelpCommand;
import pryaniki.util.repository.staff.StaffUtils;

public class StaffCommand
extends Command {
    public StaffCommand() {
        super("staff", "Управление списком персонала", new String[0]);
    }

    @Override
    public void execute(String label, String[] args) {
        String action;
        CommandManager manager = CommandManager.getInstance();
        switch (action = args.length > 0 ? args[0].toLowerCase(Locale.US) : "list") {
            case "add": {
                if (args.length < 2) {
                    this.logDirect("Использование: staff add <name>", Formatting.RED);
                    return;
                }
                String name = args[1];
                if (StaffUtils.isStaff(name)) {
                    this.logDirect(String.format("Игрок %s уже в списке персонала!", name), Formatting.RED);
                    return;
                }
                StaffUtils.addStaffAndSave(name);
                this.logDirect(String.format("Игрок %s добавлен в персонал!", name), Formatting.GREEN);
                break;
            }
            case "remove": 
            case "del": 
            case "delete": {
                if (args.length < 2) {
                    this.logDirect("Использование: staff remove <name>", Formatting.RED);
                    return;
                }
                String name = args[1];
                if (!StaffUtils.isStaff(name)) {
                    this.logDirect(String.format("Игрок %s не найден в списке персонала!", name), Formatting.RED);
                    return;
                }
                StaffUtils.removeStaffAndSave(name);
                this.logDirect(String.format("Игрок %s удален из персонала!", name), Formatting.GREEN);
                break;
            }
            case "clear": {
                int count = StaffUtils.size();
                StaffUtils.clearAndSave();
                this.logDirect(String.format("Список персонала очищен! Удалено: %d", count), Formatting.GREEN);
                break;
            }
            case "list": {
                List<String> staff;
                int page = 1;
                if (args.length > 1) {
                    try {
                        page = Integer.parseInt(args[1]);
                    }
                    catch (NumberFormatException numberFormatException) {
                        
                    }
                }
                if ((staff = StaffUtils.getStaffNames()).isEmpty()) {
                    this.logDirect("Список персонала пуст!", Formatting.RED);
                    return;
                }
                Paginator<String> paginator = new Paginator<String>(staff);
                paginator.setPage(page);
                paginator.display(() -> {
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                    this.logDirect("§f§lСПИСОК ПЕРСОНАЛА §7(" + staff.size() + ")");
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                }, staffName -> {
                    MutableText nameComponent = Text.literal((String)("  §c● §f" + staffName));
                    MutableText hoverText = Text.literal((String)("§7Нажмите чтобы удалить §f" + staffName + " §7из персонала"));
                    String removeCommand = manager.getPrefix() + "staff remove " + staffName;
                    nameComponent.setStyle(nameComponent.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)hoverText)).withClickEvent((ClickEvent)new ClickEvent.RunCommand(removeCommand)));
                    return nameComponent;
                }, manager.getPrefix() + label + " list");
                break;
            }
            default: {
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§f§lУПРАВЛЕНИЕ ПЕРСОНАЛОМ");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§7> staff add <name> §8- §fДобавить игрока в персонал");
                this.logDirect("§7> staff remove <name> §8- §fУдалить игрока из персонала");
                this.logDirect("§7> staff list §8- §fПоказать список персонала");
                this.logDirect("§7> staff clear §8- §fОчистить список персонала");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
            }
        }
    }

    @Override
    public Stream<String> tabComplete(String label, String[] args) {
        if (args.length == 1) {
            return new TabCompleteHelper().append("add", "remove", "list", "clear").sortAlphabetically().filterPrefix(args[0]).stream();
        }
        if (args.length == 2) {
            String action = args[0].toLowerCase();
            if (action.equals("add")) {
                return new TabCompleteHelper().append(this.getOnlinePlayers().toArray(new String[0])).filterPrefix(args[1]).stream();
            }
            if (action.equals("remove") || action.equals("del") || action.equals("delete")) {
                return new TabCompleteHelper().append(StaffUtils.getStaffNames().toArray(new String[0])).filterPrefix(args[1]).stream();
            }
        }
        return Stream.empty();
    }

    @Override
    public String getShortDesc() {
        return "Управление списком персонала";
    }

    @Override
    public List<String> getLongDesc() {
        return Arrays.asList("Команда для управления списком персонала сервера", "Использование:", "> staff add <name> - Добавить игрока в персонал", "> staff remove <name> - Удалить игрока из персонала", "> staff list - Показать список персонала", "> staff clear - Очистить список персонала");
    }

    private List<String> getOnlinePlayers() {
        ArrayList<String> players = new ArrayList<String>();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getNetworkHandler() != null) {
            for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
                String name = entry.getProfile().name();
                if (StaffUtils.isStaff(name)) continue;
                players.add(name);
            }
        }
        return players;
    }
}


