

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
import pryaniki.command.Command;
import pryaniki.command.CommandManager;
import pryaniki.command.helpers.Paginator;
import pryaniki.command.helpers.TabCompleteHelper;
import pryaniki.command.impl.HelpCommand;
import pryaniki.util.repository.macro.Macro;
import pryaniki.util.repository.macro.MacroRepository;
import pryaniki.util.string.KeyHelper;

public class MacroCommand
extends Command {
    public MacroCommand() {
        super("macro", "Управление макросами", "macros");
    }

    @Override
    public void execute(String label, String[] args) {
        String action;
        CommandManager manager = CommandManager.getInstance();
        MacroRepository macroRepository = MacroRepository.getInstance();
        switch (action = args.length > 0 ? args[0].toLowerCase(Locale.US) : "list") {
            case "add": {
                if (args.length < 4) {
                    this.logDirect("Использование: macro add <key> <name> <message>", Formatting.RED);
                    return;
                }
                String keyName = args[1];
                int key = KeyHelper.getKeyCode(keyName);
                if (key == -1) {
                    this.logDirect(String.format("Неизвестная клавиша: %s", keyName), Formatting.RED);
                    return;
                }
                String name = args[2];
                StringBuilder messageBuilder = new StringBuilder();
                for (int i = 3; i < args.length; ++i) {
                    if (i > 3) {
                        messageBuilder.append(" ");
                    }
                    messageBuilder.append(args[i]);
                }
                String message = messageBuilder.toString();
                if (macroRepository.hasMacro(name)) {
                    this.logDirect(String.format("Макрос с именем %s уже существует!", name), Formatting.RED);
                    return;
                }
                macroRepository.addMacroAndSave(name, message, key);
                this.logDirect(String.format("§aДобавлен макрос §f%s §aна клавишу §f%s §aс командой §f%s", name, KeyHelper.getKeyName(key).toLowerCase(), message), Formatting.GREEN);
                break;
            }
            case "remove": 
            case "del": 
            case "delete": {
                if (args.length < 2) {
                    this.logDirect("Использование: macro remove <name>", Formatting.RED);
                    return;
                }
                String name = args[1];
                if (!macroRepository.hasMacro(name)) {
                    this.logDirect(String.format("Макрос %s не найден!", name), Formatting.RED);
                    return;
                }
                macroRepository.deleteMacroAndSave(name);
                this.logDirect(String.format("Макрос %s удален!", name), Formatting.GREEN);
                break;
            }
            case "clear": {
                int count = macroRepository.size();
                macroRepository.clearListAndSave();
                this.logDirect(String.format("Все макросы удалены! Удалено: %d", count), Formatting.GREEN);
                break;
            }
            case "list": {
                List<Macro> macros;
                int page = 1;
                if (args.length > 1) {
                    try {
                        page = Integer.parseInt(args[1]);
                    }
                    catch (NumberFormatException key) {
                        
                    }
                }
                if ((macros = macroRepository.getMacroList()).isEmpty()) {
                    this.logDirect("Список макросов пуст!", Formatting.RED);
                    return;
                }
                Paginator<Macro> paginator = new Paginator<Macro>(macros);
                paginator.setPage(page);
                paginator.display(() -> {
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                    this.logDirect("§f§lСПИСОК МАКРОСОВ §7(" + macros.size() + ")");
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                }, macro -> {
                    String macroName = macro.name();
                    String keyName = KeyHelper.getKeyName(macro.key()).toLowerCase();
                    String message = macro.message();
                    MutableText component = Text.literal((String)("  §e● §f" + macroName)).append((Text)Text.literal((String)(" §8[§7" + keyName + "§8]"))).append((Text)Text.literal((String)(" §8-> §7" + message)));
                    MutableText hoverText = Text.literal((String)("§7Нажмите чтобы удалить макрос §f" + macroName));
                    String removeCommand = manager.getPrefix() + "macro remove " + macroName;
                    component.setStyle(component.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)hoverText)).withClickEvent((ClickEvent)new ClickEvent.RunCommand(removeCommand)));
                    return component;
                }, manager.getPrefix() + label + " list");
                break;
            }
            default: {
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§f§lУПРАВЛЕНИЕ МАКРОСАМИ");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§7> macro add <key> <name> <message> §8- §fДобавить макрос");
                this.logDirect("§7> macro remove <name> §8- §fУдалить макрос");
                this.logDirect("§7> macro list §8- §fПоказать список макросов");
                this.logDirect("§7> macro clear §8- §fУдалить все макросы");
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
                return new TabCompleteHelper().append(KeyHelper.getAllKeyNames()).filterPrefix(args[1]).stream();
            }
            if (action.equals("remove") || action.equals("del") || action.equals("delete")) {
                return new TabCompleteHelper().append(MacroRepository.getInstance().getMacroNames().toArray(new String[0])).filterPrefix(args[1]).stream();
            }
        }
        return Stream.empty();
    }

    @Override
    public String getShortDesc() {
        return "Управление макросами";
    }

    @Override
    public List<String> getLongDesc() {
        return Arrays.asList("Команда для управления макросами", "Использование:", "> macro add <key> <name> <message> - Добавить макрос", "> macro remove <name> - Удалить макрос", "> macro list - Показать список макросов", "> macro clear - Удалить все макросы");
    }
}


