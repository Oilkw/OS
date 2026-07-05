

package pryaniki.command.impl;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import pryaniki.IMinecraft;
import pryaniki.command.Command;
import pryaniki.command.CommandManager;
import pryaniki.command.helpers.Paginator;
import pryaniki.command.helpers.TabCompleteHelper;
import pryaniki.command.impl.HelpCommand;
import pryaniki.util.config.impl.way.WayConfig;
import pryaniki.util.repository.way.Way;
import pryaniki.util.repository.way.WayRepository;

public class WayCommand
extends Command
implements IMinecraft {
    public WayCommand() {
        super("way", "Управление точками на карте", "waypoint", "wp");
    }

    @Override
    public void execute(String label, String[] args) {
        String action;
        CommandManager manager = CommandManager.getInstance();
        WayRepository repository = WayRepository.getInstance();
        if (WayCommand.mc.player == null) {
            this.logDirect("Вы должны быть в игре!", Formatting.RED);
            return;
        }
        switch (action = args.length > 0 ? args[0].toLowerCase(Locale.US) : "list") {
            case "add": {
                BlockPos pos;
                if (args.length < 2) {
                    this.logDirect("Использование: way add <name> [x] [y] [z]", Formatting.RED);
                    return;
                }
                String name = args[1];
                if (args.length >= 5) {
                    try {
                        int x = Integer.parseInt(args[2]);
                        int y = Integer.parseInt(args[3]);
                        int z = Integer.parseInt(args[4]);
                        pos = new BlockPos(x, y, z);
                    }
                    catch (NumberFormatException e) {
                        this.logDirect("Неверные координаты!", Formatting.RED);
                        return;
                    }
                } else {
                    pos = WayCommand.mc.player.getBlockPos();
                }
                String server = repository.getCurrentServer();
                if (server.isEmpty()) {
                    this.logDirect("Не удалось определить сервер!", Formatting.RED);
                    return;
                }
                if (repository.hasWay(name)) {
                    this.logDirect(String.format("Точка с именем %s уже существует!", name), Formatting.RED);
                    return;
                }
                repository.addWayAndSave(name, pos, server);
                this.logDirect(String.format("§aТочка §f%s §aдобавлена на координатах §f%d %d %d", name, pos.getX(), pos.getY(), pos.getZ()), Formatting.GREEN);
                break;
            }
            case "remove": 
            case "del": 
            case "delete": {
                if (args.length < 2) {
                    this.logDirect("Использование: way remove <name>", Formatting.RED);
                    return;
                }
                String name = args[1];
                if (!repository.hasWay(name)) {
                    this.logDirect(String.format("Точка %s не найдена!", name), Formatting.RED);
                    return;
                }
                repository.deleteWayAndSave(name);
                this.logDirect(String.format("Точка %s удалена!", name), Formatting.GREEN);
                break;
            }
            case "clear": {
                String server = repository.getCurrentServer();
                int count = 0;
                List<Way> toRemove = repository.getWayList().stream().filter(way -> way.server().equalsIgnoreCase(server)).toList();
                for (Way way2 : toRemove) {
                    repository.deleteWay(way2.name());
                    ++count;
                }
                if (count > 0) {
                    WayConfig.getInstance().save();
                }
                this.logDirect(String.format("Удалено точек для этого сервера: %d", count), Formatting.GREEN);
                break;
            }
            case "clearall": {
                int count = repository.size();
                repository.clearListAndSave();
                this.logDirect(String.format("Все точки удалены! Удалено: %d", count), Formatting.GREEN);
                break;
            }
            case "list": {
                int page = 1;
                if (args.length > 1) {
                    try {
                        page = Integer.parseInt(args[1]);
                    }
                    catch (NumberFormatException count) {
                        
                    }
                }
                String server = repository.getCurrentServer();
                List<Way> serverWays = repository.getWayList().stream().filter(way -> way.server().equalsIgnoreCase(server)).toList();
                if (serverWays.isEmpty()) {
                    this.logDirect("Нет точек для этого сервера!", Formatting.RED);
                    return;
                }
                Paginator<Way> paginator = new Paginator<Way>(serverWays);
                paginator.setPage(page);
                paginator.display(() -> {
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                    this.logDirect("§f§lТОЧКИ §7(" + serverWays.size() + ")");
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                }, way -> {
                    String wayName = way.name();
                    BlockPos pos = way.pos();
                    double distance = WayCommand.mc.player.getEntityPos().distanceTo(pos.toCenterPos());
                    MutableText component = Text.literal((String)("  §d● §f" + wayName)).append((Text)Text.literal((String)String.format(" §8[§7%d %d %d§8]", pos.getX(), pos.getY(), pos.getZ()))).append((Text)Text.literal((String)String.format(" §8(§7%.1fm§8)", distance)));
                    MutableText hoverText = Text.literal((String)"§7Нажмите чтобы удалить точку");
                    String removeCommand = manager.getPrefix() + "way remove " + wayName;
                    component.setStyle(component.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)hoverText)).withClickEvent((ClickEvent)new ClickEvent.RunCommand(removeCommand)));
                    return component;
                }, manager.getPrefix() + label + " list");
                break;
            }
            default: {
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§f§lУПРАВЛЕНИЕ ТОЧКАМИ");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§7> way add <name> [x y z] §8- §fДобавить точку");
                this.logDirect("§7> way remove <name> §8- §fУдалить точку");
                this.logDirect("§7> way list §8- §fПоказать список точек");
                this.logDirect("§7> way clear §8- §fУдалить точки для этого сервера");
                this.logDirect("§7> way clearall §8- §fУдалить все точки");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
            }
        }
    }

    @Override
    public Stream<String> tabComplete(String label, String[] args) {
        String action;
        WayRepository repository = WayRepository.getInstance();
        if (args.length == 1) {
            return new TabCompleteHelper().append("add", "remove", "list", "clear", "clearall").sortAlphabetically().filterPrefix(args[0]).stream();
        }
        if (args.length == 2 && ((action = args[0].toLowerCase()).equals("remove") || action.equals("del") || action.equals("delete"))) {
            String server = repository.getCurrentServer();
            return new TabCompleteHelper().append(repository.getWayNamesForServer(server).toArray(new String[0])).filterPrefix(args[1]).stream();
        }
        return Stream.empty();
    }

    @Override
    public String getShortDesc() {
        return "Управление точками на карте";
    }

    @Override
    public List<String> getLongDesc() {
        return Arrays.asList("Команда для управления waypoints (точками на карте)", "Точки отображаются на экране с расстоянием до них", "Использование:", "> way add <name> [x y z] - Добавить точку (без координат - текущая позиция)", "> way remove <name> - Удалить точку", "> way list - Показать список точек для текущего сервера", "> way clear - Удалить все точки для текущего сервера", "> way clearall - Удалить все точки");
    }
}


