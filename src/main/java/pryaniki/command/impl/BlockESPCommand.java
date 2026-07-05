

package pryaniki.command.impl;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import pryaniki.Initialization;
import pryaniki.command.Command;
import pryaniki.command.CommandManager;
import pryaniki.command.helpers.Paginator;
import pryaniki.command.helpers.TabCompleteHelper;
import pryaniki.command.impl.HelpCommand;
import pryaniki.modules.impl.render.BlockESP;
import pryaniki.util.config.impl.blockesp.BlockESPConfig;

public class BlockESPCommand
extends Command {
    public BlockESPCommand() {
        super("blockesp", "Управление блоками для BlockESP", "besp");
    }

    @Override
    public void execute(String label, String[] args) {
        String action;
        CommandManager manager = CommandManager.getInstance();
        BlockESPConfig config = BlockESPConfig.getInstance();
        switch (action = args.length > 0 ? args[0].toLowerCase(Locale.US) : "help") {
            case "add": {
                Block block;
                if (args.length < 2) {
                    this.logDirect("Использование: blockesp add <block>", Formatting.RED);
                    this.logDirect("Пример: blockesp add minecraft:diamond_ore", Formatting.RED);
                    return;
                }
                Object blockId = args[1].toLowerCase();
                if (!((String)blockId).contains(":")) {
                    blockId = "minecraft:" + (String)blockId;
                }
                block = Registries.BLOCK.get(Identifier.tryParse((String)blockId));
                if (block == Blocks.AIR) {
                    this.logDirect(String.format("Блок %s не найден!", args[1]), Formatting.RED);
                    return;
                }
                String registryName = Registries.BLOCK.getId(block).toString();
                if (config.hasBlock(registryName)) {
                    this.logDirect(String.format("Блок %s уже в списке!", registryName), Formatting.RED);
                    return;
                }
                config.addBlockAndSave(registryName);
                this.syncWithModule();
                this.logDirect(String.format("§aБлок §f%s §aдобавлен в BlockESP!", registryName), Formatting.GREEN);
                break;
            }
            case "remove": 
            case "del": 
            case "delete": {
                Block block;
                Object registryName;
                if (args.length < 2) {
                    this.logDirect("Использование: blockesp remove <block>", Formatting.RED);
                    return;
                }
                Object blockId = args[1].toLowerCase();
                if (!((String)blockId).contains(":")) {
                    blockId = "minecraft:" + (String)blockId;
                }
                block = Registries.BLOCK.get(Identifier.tryParse((String)blockId));
                registryName = block != Blocks.AIR ? Registries.BLOCK.getId(block).toString() : blockId;
                if (!config.hasBlock((String)registryName)) {
                    this.logDirect(String.format("Блок %s не найден в списке!", registryName), Formatting.RED);
                    return;
                }
                config.removeBlockAndSave((String)registryName);
                this.syncWithModule();
                this.logDirect(String.format("Блок %s удален из BlockESP!", registryName), Formatting.GREEN);
                break;
            }
            case "clear": {
                int count = config.size();
                config.clearAndSave();
                this.syncWithModule();
                this.logDirect(String.format("Список BlockESP очищен! Удалено: %d", count), Formatting.GREEN);
                break;
            }
            case "list": {
                List<String> blocks;
                int page = 1;
                if (args.length > 1) {
                    try {
                        page = Integer.parseInt(args[1]);
                    }
                    catch (NumberFormatException block) {
                        
                    }
                }
                if ((blocks = config.getBlockList()).isEmpty()) {
                    this.logDirect("Список BlockESP пуст!", Formatting.RED);
                    return;
                }
                Paginator<String> paginator = new Paginator<String>(blocks);
                paginator.setPage(page);
                paginator.display(() -> {
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                    this.logDirect("§f§lБЛОКИ BLOCKESP §7(" + blocks.size() + ")");
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                }, blockName -> {
                    String shortName = blockName.replace("minecraft:", "");
                    MutableText component = Text.literal((String)("  §6● §f" + shortName)).append((Text)Text.literal((String)(" §8(" + blockName + ")")));
                    MutableText hoverText = Text.literal((String)("§7Нажмите чтобы удалить §f" + shortName));
                    String removeCommand = manager.getPrefix() + "blockesp remove " + blockName;
                    component.setStyle(component.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)hoverText)).withClickEvent((ClickEvent)new ClickEvent.RunCommand(removeCommand)));
                    return component;
                }, manager.getPrefix() + label + " list");
                break;
            }
            case "blocks": 
            case "allblocks": {
                int page = 1;
                if (args.length > 1) {
                    try {
                        page = Integer.parseInt(args[1]);
                    }
                    catch (NumberFormatException blocks) {
                        
                    }
                }
                List<String> allBlocks = Registries.BLOCK.getIds().stream().map(Identifier::toString).sorted().toList();
                Paginator<String> paginator = new Paginator<String>(allBlocks, 15);
                paginator.setPage(page);
                paginator.display(() -> {
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                    this.logDirect("§f§lВСЕ БЛОКИ §7(" + allBlocks.size() + ")");
                    this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                }, blockName -> {
                    boolean inList = config.hasBlock((String)blockName);
                    String prefix = inList ? "§a✓" : "§8○";
                    MutableText component = Text.literal((String)("  " + prefix + " §f" + blockName.replace("minecraft:", "")));
                    String command = inList ? manager.getPrefix() + "blockesp remove " + blockName : manager.getPrefix() + "blockesp add " + blockName;
                    MutableText hoverText = Text.literal((String)(inList ? "§7Нажмите чтобы удалить" : "§7Нажмите чтобы добавить"));
                    component.setStyle(component.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)hoverText)).withClickEvent((ClickEvent)new ClickEvent.RunCommand(command)));
                    return component;
                }, manager.getPrefix() + label + " blocks");
                break;
            }
            default: {
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§f§lBLOCKESP");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§7> blockesp add <block> §8- §fДобавить блок");
                this.logDirect("§7> blockesp remove <block> §8- §fУдалить блок");
                this.logDirect("§7> blockesp list §8- §fПоказать добавленные блоки");
                this.logDirect("§7> blockesp clear §8- §fОчистить список");
                this.logDirect("§7> blockesp blocks §8- §fПоказать все блоки игры");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
                this.logDirect("§7Примеры:");
                this.logDirect("§8> §fblockesp add diamond_ore");
                this.logDirect("§8> §fblockesp add minecraft:ancient_debris");
                this.logDirectRaw(Text.literal((String)HelpCommand.getLine()));
            }
        }
    }

    private void syncWithModule() {
        BlockESP module = this.getBlockESPModule();
        if (module != null) {
            module.getBlocksToHighlight().clear();
            module.getBlocksToHighlight().addAll(BlockESPConfig.getInstance().getBlocks());
        }
    }

    private BlockESP getBlockESPModule() {
        if (Initialization.getInstance() == null || Initialization.getInstance().getManager() == null) {
            return null;
        }
        return Initialization.getInstance().getManager().getModuleRepository().modules().stream().filter(m -> m instanceof BlockESP).map(m -> (BlockESP)m).findFirst().orElse(null);
    }

    @Override
    public Stream<String> tabComplete(String label, String[] args) {
        if (args.length == 1) {
            return new TabCompleteHelper().append("add", "remove", "list", "clear", "blocks").sortAlphabetically().filterPrefix(args[0]).stream();
        }
        if (args.length == 2) {
            String action = args[0].toLowerCase();
            if (action.equals("add")) {
                return Registries.BLOCK.getIds().stream().map(Identifier::toString).filter(name -> name.toLowerCase().contains(args[1].toLowerCase())).limit(50L);
            }
            if (action.equals("remove") || action.equals("del") || action.equals("delete")) {
                return new TabCompleteHelper().append(BlockESPConfig.getInstance().getBlockList().toArray(new String[0])).filterPrefix(args[1]).stream();
            }
        }
        return Stream.empty();
    }

    @Override
    public String getShortDesc() {
        return "Управление блоками для BlockESP";
    }

    @Override
    public List<String> getLongDesc() {
        return Arrays.asList("Команда для управления списком блоков BlockESP", "Использование:", "> blockesp add <block> - Добавить блок в список", "> blockesp remove <block> - Удалить блок из списка", "> blockesp list - Показать добавленные блоки", "> blockesp clear - Очистить список", "> blockesp blocks - Показать все блоки игры");
    }
}


