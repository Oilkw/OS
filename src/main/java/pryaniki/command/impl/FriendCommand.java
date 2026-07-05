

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
import pryaniki.util.repository.friend.FriendUtils;

public class FriendCommand
extends Command {
    public FriendCommand() {
        super("friend", "Управление списком друзей", "f", "friends");
    }

    @Override
    public void execute(String label, String[] args) {
        String arg;
        CommandManager manager = CommandManager.getInstance();
        switch (arg = args.length > 0 ? args[0].toLowerCase(Locale.US) : "list") {
            case "add": {
                if (args.length < 2) {
                    this.logDirect("Использование: friend add <name>", Formatting.RED);
                    return;
                }
                String name = args[1];
                if (FriendUtils.isFriend(name)) {
                    this.logDirect(String.format("Игрок %s уже в списке друзей!", name), Formatting.RED);
                    return;
                }
                FriendUtils.addFriendAndSave(name);
                this.logDirect(String.format("Игрок %s добавлен в друзья!", name), Formatting.GREEN);
                break;
            }
            case "remove": 
            case "del": 
            case "delete": {
                if (args.length < 2) {
                    this.logDirect("Использование: friend remove <name>", Formatting.RED);
                    return;
                }
                String name = args[1];
                if (!FriendUtils.isFriend(name)) {
                    this.logDirect(String.format("Игрок %s не найден в списке друзей!", name), Formatting.RED);
                    return;
                }
                FriendUtils.removeFriendAndSave(name);
                this.logDirect(String.format("Игрок %s удален из друзей!", name), Formatting.GREEN);
                break;
            }
            case "clear": {
                int count = FriendUtils.size();
                FriendUtils.clearAndSave();
                this.logDirect(String.format("Список друзей очищен! Удалено: %d", count), Formatting.GREEN);
                break;
            }
            case "list": {
                List<String> friends;
                int page = 1;
                if (args.length > 1) {
                    try {
                        page = Integer.parseInt(args[1]);
                    }
                    catch (NumberFormatException numberFormatException) {
                        
                    }
                }
                if ((friends = FriendUtils.getFriendNames()).isEmpty()) {
                    this.logDirect("Список друзей пуст!", Formatting.RED);
                    return;
                }
                Paginator<String> paginator = new Paginator<String>(friends);
                paginator.setPage(page);
                paginator.display(() -> {
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                    this.logDirect("§f§lСПИСОК ДРУЗЕЙ §7(" + friends.size() + ")");
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                }, friend -> {
                    MutableText nameComponent = Text.literal((String)("  §a● §f" + friend));
                    MutableText hoverText = Text.literal((String)("§7Нажмите чтобы удалить §f" + friend + " §7из друзей"));
                    String removeCommand = manager.getPrefix() + "friend remove " + friend;
                    nameComponent.setStyle(nameComponent.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)hoverText)).withClickEvent((ClickEvent)new ClickEvent.RunCommand(removeCommand)));
                    return nameComponent;
                }, manager.getPrefix() + label + " list");
                break;
            }
            default: {
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§f§lУПРАВЛЕНИЕ ДРУЗЬЯМИ");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§7> friend add <name> §8- §fДобавить игрока в друзья");
                this.logDirect("§7> friend remove <name> §8- §fУдалить игрока из друзей");
                this.logDirect("§7> friend list §8- §fПоказать список друзей");
                this.logDirect("§7> friend clear §8- §fОчистить список друзей");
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
                return new TabCompleteHelper().append(FriendUtils.getFriendNames().toArray(new String[0])).filterPrefix(args[1]).stream();
            }
        }
        return Stream.empty();
    }

    @Override
    public String getShortDesc() {
        return "Управление списком друзей";
    }

    @Override
    public List<String> getLongDesc() {
        return Arrays.asList("Команда для управления списком друзей", "Использование:", "> friend add <name> - Добавить игрока в друзья", "> friend remove <name> - Удалить игрока из друзей", "> friend list - Показать список друзей", "> friend clear - Очистить список друзей");
    }

    private List<String> getOnlinePlayers() {
        ArrayList<String> players = new ArrayList<String>();
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.getNetworkHandler() != null) {
            for (PlayerListEntry entry : mc.getNetworkHandler().getPlayerList()) {
                String name = entry.getProfile().name();
                if (FriendUtils.isFriend(name)) continue;
                players.add(name);
            }
        }
        return players;
    }
}


