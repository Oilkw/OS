

package pryaniki.command.helpers;

import java.util.List;
import java.util.function.Function;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import pryaniki.command.CommandManager;
import pryaniki.command.impl.HelpCommand;

public class Paginator<T> {
    private final List<T> items;
    private final int itemsPerPage;
    private int currentPage;

    public Paginator(List<T> items) {
        this(items, 8);
    }

    public Paginator(List<T> items, int itemsPerPage) {
        this.items = items;
        this.itemsPerPage = itemsPerPage;
        this.currentPage = 1;
    }

    public int getTotalPages() {
        return Math.max(1, (int)Math.ceil((double)this.items.size() / (double)this.itemsPerPage));
    }

    public List<T> getCurrentPageItems() {
        int start = (this.currentPage - 1) * this.itemsPerPage;
        int end = Math.min(start + this.itemsPerPage, this.items.size());
        return this.items.subList(start, end);
    }

    public void setPage(int page) {
        this.currentPage = Math.max(1, Math.min(page, this.getTotalPages()));
    }

    public void display(Runnable header, Function<T, MutableText> itemFormatter, String commandPrefix) {
        CommandManager manager = CommandManager.getInstance();
        if (header != null) {
            header.run();
        }
        for (T item : this.getCurrentPageItems()) {
            MutableText formatted = itemFormatter.apply(item);
            manager.sendRaw((Text)formatted);
        }
        if (this.getTotalPages() > 1) {
            this.displayNavigation(manager, commandPrefix);
        } else {
            manager.sendRaw((Text)Text.literal((String)HelpCommand.getLine()));
        }
    }

    private void displayNavigation(CommandManager manager, String commandPrefix) {
        manager.sendRaw((Text)Text.literal((String)HelpCommand.getLine()));
        MutableText navigation = Text.literal((String)"");
        if (this.currentPage > 1) {
            MutableText prevButton = Text.literal((String)"§8[§b◄ Назад§8]");
            String prevCommand = commandPrefix + " " + (this.currentPage - 1);
            prevButton.setStyle(prevButton.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)Text.literal((String)("§7Страница " + (this.currentPage - 1))))).withClickEvent((ClickEvent)new ClickEvent.RunCommand(prevCommand)));
            navigation.append((Text)prevButton);
        } else {
            navigation.append((Text)Text.literal((String)"§8[§7◄ Назад§8]"));
        }
        navigation.append((Text)Text.literal((String)(" §7Страница §b" + this.currentPage + "§7/§b" + this.getTotalPages() + " ")));
        if (this.currentPage < this.getTotalPages()) {
            MutableText nextButton = Text.literal((String)"§8[§bВперёд ►§8]");
            String nextCommand = commandPrefix + " " + (this.currentPage + 1);
            nextButton.setStyle(nextButton.getStyle().withHoverEvent((HoverEvent)new HoverEvent.ShowText((Text)Text.literal((String)("§7Страница " + (this.currentPage + 1))))).withClickEvent((ClickEvent)new ClickEvent.RunCommand(nextCommand)));
            navigation.append((Text)nextButton);
        } else {
            navigation.append((Text)Text.literal((String)"§8[§7Вперёд ►§8]"));
        }
        manager.sendRaw((Text)navigation);
    }

    public static <T> void paginate(String[] args, Paginator<T> paginator, Runnable header, Function<T, MutableText> itemFormatter, String commandPrefix) {
        if (args.length > 0) {
            try {
                int page = Integer.parseInt(args[0]);
                paginator.setPage(page);
            }
            catch (NumberFormatException numberFormatException) {
                
            }
        }
        paginator.display(header, itemFormatter, commandPrefix);
    }
}


