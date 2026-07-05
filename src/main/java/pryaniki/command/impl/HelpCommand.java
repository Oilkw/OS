

package pryaniki.command.impl;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pryaniki.command.Command;
import pryaniki.command.CommandManager;
import pryaniki.command.helpers.Paginator;
import pryaniki.command.helpers.TabCompleteHelper;

public class HelpCommand
extends Command {
    public HelpCommand() {
        super("help", "Показывает список всех доступных команд", new String[0]);
    }

    @Override
    public void execute(String label, String[] args) {
        CommandManager manager = CommandManager.getInstance();
        if (args.length == 0 || this.isInteger(args[0])) {
            int page = 1;
            if (args.length > 0 && this.isInteger(args[0])) {
                page = Integer.parseInt(args[0]);
            }
            List commands = manager.getCommands().stream().filter(cmd -> !cmd.hiddenFromHelp()).collect(Collectors.toList());
            Paginator<Command> paginator = new Paginator<Command>(commands);
            paginator.setPage(page);
            paginator.display(() -> {
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§f§lДОСТУПНЫЕ КОМАНДЫ");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
            }, command -> {
                String name = command.getName();
                String fullName = manager.getPrefix() + name;
                MutableText shortDescComponent = Text.literal((String)(" §8- §7" + command.getShortDesc()));
                MutableText hoverComponent = Text.literal((String)"");
                hoverComponent.setStyle(hoverComponent.getStyle().withColor(Formatting.GRAY));
                hoverComponent.append((Text)Text.literal((String)fullName).formatted(Formatting.WHITE));
                hoverComponent.append("\n§7" + command.getShortDesc());
                hoverComponent.append("\n\n§8Нажмите, чтобы просмотреть полную справку о команде");
                String clickCommand = manager.getPrefix() + String.format("%s %s", label, name);
                MutableText component = Text.literal((String)("§f" + fullName));
                component.append((Text)shortDescComponent);
                component.setStyle(component.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)hoverComponent)).withClickEvent((ClickEvent)new ClickEvent.RunCommand(clickCommand)));
                return component;
            }, manager.getPrefix() + label);
        } else {
            String commandName = args[0].toLowerCase();
            Command command2 = manager.getCommand(commandName);
            if (command2 == null) {
                this.logDirect("Команда '" + commandName + "' не найдена!", Formatting.RED);
                return;
            }
            this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
            this.logDirect("§f§l" + command2.getName().toUpperCase());
            this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
            List<String> desc = command2.getLongDesc();
            boolean firstLine = true;
            for (String line : desc) {
                if (line.isEmpty()) continue;
                this.logDirect("§7" + line);
                if (!firstLine) continue;
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                firstLine = false;
            }
            this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
        }
    }

    @Override
    public Stream<String> tabComplete(String label, String[] args) {
        if (args.length == 1) {
            return new TabCompleteHelper().filterPrefix(args[0]).addCommands(CommandManager.getInstance()).stream();
        }
        return Stream.empty();
    }

    @Override
    public String getShortDesc() {
        return "Просмотр всех доступных команд";
    }

    @Override
    public List<String> getLongDesc() {
        return Arrays.asList("С помощью этой команды можно просмотреть подробную справочную информацию о том, как использовать определенные команды", "Использование:", "> help - Перечисляет все команды и их краткие описания.", "> help <command> - Отображение справочной информации по конкретной команде.");
    }

    private boolean isInteger(String s) {
        try {
            Integer.parseInt(s);
            return true;
        }
        catch (NumberFormatException e) {
            return false;
        }
    }

    public static String getLine() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.textRenderer == null) {
            return "§8§m                    ";
        }
        int chatWidth = ((Double)mc.options.getChatWidth().getValue()).intValue();
        int scaledWidth = chatWidth * 280 + 40;
        int dashWidth = mc.textRenderer.getWidth("-");
        if (dashWidth <= 0) {
            dashWidth = 4;
        }
        int dashCount = scaledWidth / dashWidth - 2;
        dashCount = Math.max(10, Math.min(dashCount, 80));
        StringBuilder sb = new StringBuilder("§8§m");
        for (int i = 0; i < dashCount; ++i) {
            sb.append("-");
        }
        return sb.toString();
    }
}


