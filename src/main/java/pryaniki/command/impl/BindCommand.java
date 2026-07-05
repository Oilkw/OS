

package pryaniki.command.impl;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pryaniki.Initialization;
import pryaniki.command.Command;
import pryaniki.command.CommandManager;
import pryaniki.command.helpers.Paginator;
import pryaniki.command.helpers.TabCompleteHelper;
import pryaniki.command.impl.HelpCommand;
import pryaniki.modules.module.ModuleRepository;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.util.config.ConfigSystem;
import pryaniki.util.config.impl.bind.BindConfig;
import pryaniki.util.string.KeyHelper;

public class BindCommand
extends Command {
    public BindCommand() {
        super("bind", "Управление биндами модулей", "b");
    }

    @Override
    public void execute(String label, String[] args) {
        String action;
        CommandManager manager = CommandManager.getInstance();
        ModuleRepository repository = this.getModuleRepository();
        if (repository == null) {
            this.logDirect("Репозиторий модулей не найден!", Formatting.RED);
            return;
        }
        switch (action = args.length > 0 ? args[0].toLowerCase(Locale.US) : "list") {
            case "add": {
                if (args.length < 3) {
                    this.logDirect("Использование: bind add <module> <key>", Formatting.RED);
                    return;
                }
                String moduleName = args[1];
                String keyName = args[2];
                ModuleStructure module2 = this.findModule(repository, moduleName);
                if (module2 == null) {
                    this.logDirect(String.format("Модуль %s не найден!", moduleName), Formatting.RED);
                    return;
                }
                int key = KeyHelper.getKeyCode(keyName);
                if (key == -1) {
                    this.logDirect(String.format("Неизвестная клавиша: %s", keyName), Formatting.RED);
                    return;
                }
                module2.setKey(key);
                ConfigSystem.getInstance().save();
                this.logDirect(String.format("§aМодуль §f%s §aпривязан к клавише §f%s", module2.getName(), KeyHelper.getKeyName(key).toLowerCase()), Formatting.GREEN);
                break;
            }
            case "remove": 
            case "del": 
            case "delete": {
                if (args.length < 2) {
                    this.logDirect("Использование: bind remove <module>", Formatting.RED);
                    return;
                }
                String moduleName = args[1];
                ModuleStructure module3 = this.findModule(repository, moduleName);
                if (module3 == null) {
                    this.logDirect(String.format("Модуль %s не найден!", moduleName), Formatting.RED);
                    return;
                }
                module3.setKey(-1);
                ConfigSystem.getInstance().save();
                this.logDirect(String.format("Бинд для модуля %s удален!", module3.getName()), Formatting.GREEN);
                break;
            }
            case "clear": {
                int count = 0;
                for (ModuleStructure module4 : repository.modules()) {
                    if (module4.getKey() == -1) continue;
                    module4.setKey(-1);
                    ++count;
                }
                ConfigSystem.getInstance().save();
                this.logDirect(String.format("Все бинды модулей удалены! Удалено: %d", count), Formatting.GREEN);
                break;
            }
            case "set": {
                if (args.length < 3) {
                    this.logDirect("Использование: bind set <target> <key>", Formatting.RED);
                    this.logDirect("Доступные цели: Bind", Formatting.RED);
                    return;
                }
                String target = args[1].toLowerCase(Locale.US);
                String keyName = args[2];
                int key = KeyHelper.getKeyCode(keyName);
                if (key == -1) {
                    this.logDirect(String.format("Неизвестная клавиша: %s", keyName), Formatting.RED);
                    return;
                }
                if (target.equals("Bind")) {
                    BindConfig.getInstance().setKeyAndSave(key);
                    this.logDirect(String.format("§aКлавиша для Bind изменена на: §f%s", KeyHelper.getKeyName(key).toLowerCase()), Formatting.GREEN);
                    break;
                }
                this.logDirect(String.format("Неизвестная цель: %s", target), Formatting.RED);
                break;
            }
            case "list": {
                List boundModules;
                int page = 1;
                if (args.length > 1) {
                    try {
                        page = Integer.parseInt(args[1]);
                    }
                    catch (NumberFormatException keyName) {
                        
                    }
                }
                if ((boundModules = repository.modules().stream().filter(m -> m.getKey() != -1 && m.getKey() != -1).collect(Collectors.toList())).isEmpty()) {
                    this.logDirect("Нет модулей с биндами!", Formatting.RED);
                    return;
                }
                Paginator<ModuleStructure> paginator = new Paginator<ModuleStructure>(boundModules);
                paginator.setPage(page);
                paginator.display(() -> {
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                    this.logDirect("§f§lСПИСОК БИНДОВ §7(" + boundModules.size() + ")");
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                }, module -> {
                    String name = module.getName();
                    String keyName = KeyHelper.getKeyName(module.getKey()).toLowerCase();
                    MutableText component = Text.literal((String)("  §b● §f" + name)).append((Text)Text.literal((String)(" §8[§7" + keyName + "§8]")));
                    MutableText hoverText = Text.literal((String)("§7Нажмите чтобы удалить бинд для §f" + name));
                    String removeCommand = manager.getPrefix() + "bind remove " + name;
                    component.setStyle(component.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)hoverText)).withClickEvent((ClickEvent)new ClickEvent.RunCommand(removeCommand)));
                    return component;
                }, manager.getPrefix() + label + " list");
                break;
            }
            default: {
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§f§lУПРАВЛЕНИЕ БИНДАМИ");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§7> bind add <module> <key> §8- §fПривязать модуль к клавише");
                this.logDirect("§7> bind remove <module> §8- §fУдалить бинд модуля");
                this.logDirect("§7> bind list §8- §fПоказать список биндов");
                this.logDirect("§7> bind clear §8- §fУдалить все бинды");
                this.logDirect("§7> bind set Bind <key> §8- §fИзменить клавишу Bind");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
            }
        }
    }

    @Override
    public Stream<String> tabComplete(String label, String[] args) {
        String action;
        ModuleRepository repository = this.getModuleRepository();
        if (args.length == 1) {
            return new TabCompleteHelper().append("add", "remove", "list", "clear", "set").sortAlphabetically().filterPrefix(args[0]).stream();
        }
        if (args.length == 2) {
            action = args[0].toLowerCase();
            if (action.equals("add")) {
                return new TabCompleteHelper().append(this.getModuleNames(repository)).filterPrefix(args[1]).stream();
            }
            if (action.equals("remove") || action.equals("del") || action.equals("delete")) {
                return new TabCompleteHelper().append(this.getBoundModuleNames(repository)).filterPrefix(args[1]).stream();
            }
            if (action.equals("set")) {
                return new TabCompleteHelper().append("Bind").filterPrefix(args[1]).stream();
            }
        }
        if (args.length == 3 && ((action = args[0].toLowerCase()).equals("add") || action.equals("set"))) {
            return new TabCompleteHelper().append(KeyHelper.getAllKeyNames()).filterPrefix(args[2]).stream();
        }
        return Stream.empty();
    }

    @Override
    public String getShortDesc() {
        return "Управление биндами модулей";
    }

    @Override
    public List<String> getLongDesc() {
        return Arrays.asList("Команда для управления биндами модулей и GUI", "Использование:", "> bind add <module> <key> - Привязать модуль к клавише", "> bind remove <module> - Удалить бинд модуля", "> bind list - Показать список биндов", "> bind clear - Удалить все бинды", "> bind set Bind <key> - Изменить клавишу Bind");
    }

    private ModuleRepository getModuleRepository() {
        Initialization instance = Initialization.getInstance();
        if (instance != null && instance.getManager() != null) {
            return instance.getManager().getModuleRepository();
        }
        return null;
    }

    private ModuleStructure findModule(ModuleRepository repository, String name) {
        return repository.modules().stream().filter(m -> m.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    private String[] getModuleNames(ModuleRepository repository) {
        if (repository == null) {
            return new String[0];
        }
        return (String[])repository.modules().stream().map(ModuleStructure::getName).toArray(String[]::new);
    }

    private String[] getBoundModuleNames(ModuleRepository repository) {
        if (repository == null) {
            return new String[0];
        }
        return (String[])repository.modules().stream().filter(m -> m.getKey() != -1 && m.getKey() != -1).map(ModuleStructure::getName).toArray(String[]::new);
    }
}


