

package pryaniki.util.network;

import java.util.Objects;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.scoreboard.AbstractTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.apache.commons.lang3.StringUtils;
import pryaniki.IMinecraft;
import pryaniki.events.impl.PacketEvent;
import pryaniki.util.string.PlayerInteractionHelper;
import pryaniki.util.timer.StopWatch;

public final class Network
implements IMinecraft {
    private static final StopWatch pvpWatch = new StopWatch();
    public static String server = "Vanilla";
    public static float TPS = 20.0f;
    public static long timestamp;
    public static int anarchy;
    public static boolean pvpEnd;

    public static void tick() {
        anarchy = Network.getAnarchyMode();
        server = Network.getServer();
        pvpEnd = Network.inPvpEnd();
        if (Network.inPvp()) {
            pvpWatch.reset();
        }
    }

    public static void packet(PacketEvent e) {
        Packet<?> packet = e.getPacket();
        Objects.requireNonNull(packet);
        if (packet instanceof WorldTimeUpdateS2CPacket time) {
            long nanoTime = System.nanoTime();
            float maxTPS = 20.0f;
            float rawTPS = maxTPS * (1.0E9f / (float)(nanoTime - timestamp));
            TPS = MathHelper.clamp((float)rawTPS, (float)0.0f, (float)maxTPS);
            timestamp = nanoTime;
        }
    }

    public static String getServer() {
        String brand;
        if (PlayerInteractionHelper.nullCheck() || mc.getNetworkHandler() == null || mc.getNetworkHandler().getServerInfo() == null) {
            return "Vanilla";
        }
        String serverIp = Network.mc.getNetworkHandler().getServerInfo().address.toLowerCase();
        String string = brand = mc.getNetworkHandler().getBrand() != null ? mc.getNetworkHandler().getBrand().toLowerCase() : "";
        if (brand.contains("botfilter")) {
            return "FunTime";
        }
        if (brand.contains("§6spooky§ccore")) {
            return "SpookyTime";
        }
        if (serverIp.contains("funtime") || serverIp.contains("skytime") || serverIp.contains("space-times") || serverIp.contains("funsky")) {
            return "CopyTime";
        }
        if (brand.contains("holyworld") || brand.contains("vk.com/idwok")) {
            return "HolyWorld";
        }
        if (serverIp.contains("reallyworld")) {
            return "ReallyWorld";
        }
        if (serverIp.contains("gulpvp")) {
            return "GulPvP";
        }
        if (serverIp.contains("aresmine") || serverIp.contains("craftyou")) {
            return "AresMine";
        }
        return "Vanilla";
    }

    private static int getAnarchyMode() {
        Scoreboard scoreboard = Network.mc.world.getScoreboard();
        ScoreboardObjective objective = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
        switch (server) {
            case "FunTime": {
                String[] string;
                if (objective == null || (string = objective.getDisplayName().getString().split("-")).length <= 1) break;
                return Integer.parseInt(string[1]);
            }
            case "HolyWorld": {
                for (ScoreboardEntry scoreboardEntry : scoreboard.getScoreboardEntries(objective)) {
                    String string;
                    String text = Team.decorateName((AbstractTeam)scoreboard.getScoreHolderTeam(scoreboardEntry.owner()), (Text)scoreboardEntry.name()).getString();
                    if (text.isEmpty() || (string = StringUtils.substringBetween((String)text, (String)"#", (String)" -◆-")) == null || string.isEmpty()) continue;
                    return Integer.parseInt(string.replace(" (1.20)", ""));
                }
                break;
            }
        }
        return -1;
    }

    public static boolean isPvp() {
        return !pvpWatch.finished(500.0);
    }

    private static boolean inPvp() {
        return Network.mc.inGameHud.getBossBarHud().bossBars.values().stream().map(c -> c.getName().getString().toLowerCase()).anyMatch(s -> s.contains("pvp") || s.contains("пвп"));
    }

    private static boolean inPvpEnd() {
        return Network.mc.inGameHud.getBossBarHud().bossBars.values().stream().map(c -> c.getName().getString().toLowerCase()).anyMatch(s -> !(!s.contains("pvp") && !s.contains("пвп") || !s.contains("0") && !s.contains("1")));
    }

    public static String getWorldType() {
        return Network.mc.world.getRegistryKey().getValue().getPath();
    }

    public static boolean isCopyTime() {
        return Network.getServer().equals("CopyTime") || Network.getServer().equals("SpookyTime") || Network.getServer().equals("FunTime");
    }

    public static boolean isFunTime() {
        return Network.getServer().equals("FunTime");
    }

    public static boolean isReallyWorld() {
        return Network.getServer().equals("ReallyWorld");
    }

    public static boolean isGulPvP() {
        return Network.getServer().equals("GulPvP");
    }

    public static boolean isHolyWorld() {
        return Network.getServer().equals("HolyWorld");
    }

    public static boolean isSpookyTime() {
        return Network.getServer().equals("SpookyTime");
    }

    public static boolean isAresMine() {
        return Network.getServer().equals("AresMine");
    }

    public static boolean isVanilla() {
        return Network.getServer().equals("Vanilla");
    }

    private Network() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }

    public static int getAnarchy() {
        return anarchy;
    }

    public static boolean isPvpEnd() {
        return pvpEnd;
    }
}


