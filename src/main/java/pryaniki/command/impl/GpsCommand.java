package pryaniki.command.impl;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Formatting;
import pryaniki.command.Command;
import pryaniki.util.repository.gps.GpsRenderer;

public class GpsCommand extends Command {

    public GpsCommand() {
        super("gps", "Навигация к точке на карте");
    }

    @Override
    public void execute(String label, String[] args) {
        GpsRenderer.getInstance();

        if (args.length == 0) {
            logDirect("Использование: .gps <x> <z> | .gps off", Formatting.GRAY);
            return;
        }

        if (args[0].equalsIgnoreCase("off")) {
            GpsRenderer.target = null;
            logDirect("[GPS] Навигация отключена", Formatting.RED);
            return;
        }

        if (args.length < 2) {
            logDirect("Использование: .gps <x> <z> | .gps off", Formatting.GRAY);
            return;
        }

        try {
            int x = Integer.parseInt(args[0]);
            int z = Integer.parseInt(args[1]);
            GpsRenderer.target = new BlockPos(x, 0, z);
            logDirect("[GPS] Цель: X: " + x + " Z: " + z, Formatting.GREEN);
        } catch (NumberFormatException e) {
            logDirect("Неверные координаты. Используй целые числа.", Formatting.RED);
        }
    }
}
