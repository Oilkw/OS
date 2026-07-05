

package pryaniki.command.impl;

import java.io.IOException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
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
import pryaniki.util.config.ConfigSystem;
import pryaniki.util.config.impl.ConfigPath;

public class ConfigCommand
extends Command {
    public ConfigCommand() {
        super("config", "Управление конфигурациями", "cfg");
    }

    @Override
    public void execute(String label, String[] args) {
        String arg;
        CommandManager manager = CommandManager.getInstance();
        switch (arg = args.length > 0 ? args[0].toLowerCase(Locale.US) : "list") {
            case "load": {
                if (args.length < 2) {
                    this.logDirect("Использование: config load <name>", Formatting.RED);
                    return;
                }
                String name = args[1];
                Path configDir = ConfigPath.getConfigDirectory();
                Path configFile = configDir.resolve(name + ".json");
                if (Files.exists(configFile, new LinkOption[0])) {
                    try {
                        ConfigSystem.getInstance().loadSpecificFile(configFile);
                        this.logDirect(String.format("Конфигурация %s загружена!", name));
                    }
                    catch (Exception e) {
                        this.logDirect(String.format("Ошибка при загрузке конфига! Детали: %s", e.getMessage()), Formatting.RED);
                    }
                    break;
                }
                this.logDirect(String.format("Конфигурация %s не найдена!", name), Formatting.RED);
                break;
            }
            case "save": {
                if (args.length < 2) {
                    ConfigSystem.getInstance().save();
                    this.logDirect("Конфигурация сохранена!");
                    return;
                }
                String name = args[1];
                try {
                    Path configDir = ConfigPath.getConfigDirectory();
                    Path newConfig = configDir.resolve(name + ".json");
                    ConfigSystem.getInstance().save();
                    Path currentConfig = ConfigPath.getConfigFile();
                    Files.copy(currentConfig, newConfig, new CopyOption[0]);
                    this.logDirect(String.format("Конфигурация %s сохранена!", name));
                }
                catch (Exception e) {
                    this.logDirect(String.format("Ошибка при сохранении конфига! Детали: %s", e.getMessage()), Formatting.RED);
                }
                break;
            }
            case "list": {
                List<String> configs;
                int page = 1;
                if (args.length > 1) {
                    try {
                        page = Integer.parseInt(args[1]);
                    }
                    catch (NumberFormatException e) {
                        
                    }
                }
                if ((configs = this.getConfigs()).isEmpty()) {
                    this.logDirect("Конфигурации не найдены!", Formatting.RED);
                    return;
                }
                Paginator<String> paginator = new Paginator<String>(configs);
                paginator.setPage(page);
                paginator.display(() -> {
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                    this.logDirect("§f§lСПИСОК КОНФИГОВ");
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                }, config -> {
                    MutableText namesComponent = Text.literal((String)("  §b● §f" + config));
                    MutableText hoverText = Text.literal((String)("§7Нажмите чтобы загрузить конфиг §f" + config));
                    String loadCommand = manager.getPrefix() + "config load " + config;
                    namesComponent.setStyle(namesComponent.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)hoverText)).withClickEvent((ClickEvent)new ClickEvent.RunCommand(loadCommand)));
                    return namesComponent;
                }, manager.getPrefix() + label + " list");
                break;
            }
            case "dir": {
                try {
                    Path configDir = ConfigPath.getConfigDirectory();
                    String os = System.getProperty("os.name").toLowerCase();
                    ProcessBuilder pb = os.contains("win") ? new ProcessBuilder("explorer", configDir.toAbsolutePath().toString()) : (os.contains("mac") ? new ProcessBuilder("open", configDir.toAbsolutePath().toString()) : new ProcessBuilder("xdg-open", configDir.toAbsolutePath().toString()));
                    pb.start();
                    this.logDirect("Папка с конфигурациями открыта!");
                }
                catch (IOException e) {
                    this.logDirect("Папка с конфигурациями не найдена! " + e.getMessage(), Formatting.RED);
                }
                break;
            }
            default: {
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§f§lИСПОЛЬЗОВАНИЕ");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§7> config load <name> §8- §fЗагружает конфиг.");
                this.logDirect("§7> config save <name> §8- §fСохраняет конфиг.");
                this.logDirect("§7> config list §8- §fВозвращает список конфигов");
                this.logDirect("§7> config dir §8- §fОткрывает папку с конфигами.");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
            }
        }
    }

    @Override
    public Stream<String> tabComplete(String label, String[] args) {
        String action;
        if (args.length == 1) {
            return new TabCompleteHelper().append("load", "save", "list", "dir").sortAlphabetically().filterPrefix(args[0]).stream();
        }
        if (args.length == 2 && ((action = args[0].toLowerCase()).equals("load") || action.equals("save"))) {
            return new TabCompleteHelper().append(this.getConfigs().toArray(new String[0])).filterPrefix(args[1]).stream();
        }
        return Stream.empty();
    }

    @Override
    public String getShortDesc() {
        return "Позволяет взаимодействовать с конфигами в чите";
    }

    @Override
    public List<String> getLongDesc() {
        return Arrays.asList("С помощью этой команды можно загружать/сохранять конфиги", "Использование:", "> config load <name> - Загружает конфиг.", "> config save <name> - Сохраняет конфиг.", "> config list - Возвращает список конфигов", "> config dir - Открывает папку с конфигами.");
    }

    public List<String> getConfigs() {
        ArrayList<String> configs = new ArrayList<String>();
        try {
            Path configDir = ConfigPath.getConfigDirectory();
            if (Files.exists(configDir, new LinkOption[0])) {
                Files.list(configDir).filter(path -> path.toString().endsWith(".json")).forEach(path -> {
                    String name = path.getFileName().toString();
                    configs.add(name.substring(0, name.length() - 5));
                });
            }
        }
        catch (IOException iOException) {
            
        }
        return configs;
    }
}


