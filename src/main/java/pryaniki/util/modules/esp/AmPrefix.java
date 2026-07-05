

package pryaniki.util.modules.esp;

import java.awt.Color;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import pryaniki.IMinecraft;

public class AmPrefix
implements IMinecraft {
    private static final Map<String, String> PRIVILEGE_MAPPING = new LinkedHashMap<String, String>();
    private static final Map<String, Integer> PRIVILEGE_COLORS = new LinkedHashMap<String, Integer>();
    private static final Set<String> VALID_KEYS;

    public static PrivilegeInfo getPlayerPrivilege(PlayerEntity player) {
        String parsed;
        Text displayName;
        if (AmPrefix.mc.player == null || AmPrefix.mc.player.networkHandler == null) {
            return AmPrefix.defaultInfo();
        }
        PlayerListEntry entry = AmPrefix.mc.player.networkHandler.getPlayerListEntry(player.getUuid());
        if (entry != null && (displayName = entry.getDisplayName()) != null && (parsed = AmPrefix.parsePrivilegeFromText(displayName)) != null) {
            return AmPrefix.infoFor(parsed);
        }
        String teamResult = AmPrefix.parsePrivilegeFromTeam(player);
        if (teamResult != null) {
            return AmPrefix.infoFor(teamResult);
        }
        return AmPrefix.defaultInfo();
    }

    public static PrivilegeInfo getItemPrivilege(ItemStack stack) {
        String parsed;
        if (stack == null || stack.isEmpty()) {
            return AmPrefix.defaultInfo();
        }
        Text itemName = stack.getName();
        if (itemName != null && (parsed = AmPrefix.parsePrivilegeFromText(itemName)) != null) {
            return AmPrefix.infoFor(parsed);
        }
        return AmPrefix.defaultInfo();
    }

    public static String cleanItemName(String rawName, String privilegeKey) {
        if (privilegeKey == null || privilegeKey.equals("default")) {
            return rawName;
        }
        return rawName.replace(privilegeKey, "").replace(privilegeKey.toUpperCase(), "").replaceAll("\\s+[a-zA-Z]$", "").trim();
    }

    public static String getDisplayText(String key) {
        return PRIVILEGE_MAPPING.getOrDefault(key.toLowerCase(), "");
    }

    public static int getColor(String key) {
        return PRIVILEGE_COLORS.getOrDefault(key.toLowerCase(), -1);
    }

    private static String parsePrivilegeFromText(Text text) {
        String fontPrivilege;
        if (text == null) {
            return null;
        }
        Style style = text.getStyle();
        if (style != null && style.getFont() != null && (fontPrivilege = AmPrefix.parsePrivilegeFromFontId(style.getFont().toString())) != null) {
            return fontPrivilege;
        }
        String textString = text.getString();
        if (textString != null && !textString.isEmpty()) {
            String lower = textString.toLowerCase();
            for (String key : VALID_KEYS) {
                if (!lower.contains(key)) continue;
                return key;
            }
        }
        for (Text sibling : text.getSiblings()) {
            String result = AmPrefix.parsePrivilegeFromText(sibling);
            if (result == null) continue;
            return result;
        }
        return null;
    }

    private static String parsePrivilegeFromFontId(String fontIdRaw) {
        if (fontIdRaw == null || fontIdRaw.isEmpty()) {
            return null;
        }
        String fontId = fontIdRaw.toLowerCase(Locale.ROOT);
        int groupsIdx = fontId.indexOf("groups/");
        if (groupsIdx >= 0) {
            String key;
            String suffix = fontId.substring(groupsIdx + "groups/".length());
            int end = suffix.length();
            for (int i = 0; i < suffix.length(); ++i) {
                char ch = suffix.charAt(i);
                if (ch >= 'a' && ch <= 'z') continue;
                end = i;
                break;
            }
            if (end > 0 && VALID_KEYS.contains(key = suffix.substring(0, end))) {
                return key;
            }
        }
        for (String key : VALID_KEYS) {
            if (!fontId.contains("/" + key) && !fontId.endsWith(key)) continue;
            return key;
        }
        return null;
    }

    private static String parsePrivilegeFromTeam(PlayerEntity player) {
        Team team = player.getScoreboardTeam();
        if (team == null) {
            return null;
        }
        Text prefix = team.getPrefix();
        if (prefix == null) {
            return null;
        }
        String prefixString = prefix.getString();
        if (prefixString != null) {
            String lower = prefixString.toLowerCase();
            for (String key : VALID_KEYS) {
                if (!lower.contains(key)) continue;
                return key;
            }
        }
        return AmPrefix.parsePrivilegeFromText(prefix);
    }

    private static PrivilegeInfo defaultInfo() {
        return new PrivilegeInfo("default", "", -1);
    }

    private static PrivilegeInfo infoFor(String key) {
        String display = PRIVILEGE_MAPPING.getOrDefault(key, "");
        int color = PRIVILEGE_COLORS.getOrDefault(key, -1);
        return new PrivilegeInfo(key, display, color);
    }

    static {
        PRIVILEGE_MAPPING.put("hydra", "Гидра");
        PRIVILEGE_MAPPING.put("cerberus", "Цербер");
        PRIVILEGE_MAPPING.put("triton", "Тритон");
        PRIVILEGE_MAPPING.put("phoenix", "Феникс");
        PRIVILEGE_MAPPING.put("pandar", "Пандар");
        PRIVILEGE_MAPPING.put("heat", "Жара");
        PRIVILEGE_MAPPING.put("cold", "Холод");
        PRIVILEGE_MAPPING.put("kronos", "Кронос");
        PRIVILEGE_MAPPING.put("summer", "Лето");
        PRIVILEGE_MAPPING.put("winter", "Зима");
        PRIVILEGE_MAPPING.put("phobos", "Фобос");
        PRIVILEGE_MAPPING.put("ares", "Арес");
        PRIVILEGE_MAPPING.put("aristocrat", "Аристократ");
        PRIVILEGE_MAPPING.put("youtuber", "Ютубер");
        PRIVILEGE_MAPPING.put("helper", "Хелпер");
        PRIVILEGE_MAPPING.put("shelper", "Ст. Хелпер");
        PRIVILEGE_MAPPING.put("moder", "Модер");
        PRIVILEGE_MAPPING.put("smoder", "Ст. Модер");
        PRIVILEGE_MAPPING.put("admin", "Админ");
        PRIVILEGE_COLORS.put("hydra", new Color(39780245).getRGB());
        PRIVILEGE_COLORS.put("cerberus", new Color(37914502).getRGB());
        PRIVILEGE_COLORS.put("triton", new Color(37841393).getRGB());
        PRIVILEGE_COLORS.put("phoenix", new Color(50283792).getRGB());
        PRIVILEGE_COLORS.put("pandar", new Color(47977516).getRGB());
        PRIVILEGE_COLORS.put("heat", new Color(50291543).getRGB());
        PRIVILEGE_COLORS.put("cold", new Color(42454779).getRGB());
        PRIVILEGE_COLORS.put("kronos", new Color(40133103).getRGB());
        PRIVILEGE_COLORS.put("summer", new Color(50308368).getRGB());
        PRIVILEGE_COLORS.put("winter", new Color(44947702).getRGB());
        PRIVILEGE_COLORS.put("phobos", new Color(49638455).getRGB());
        PRIVILEGE_COLORS.put("ares", new Color(42464567).getRGB());
        PRIVILEGE_COLORS.put("aristocrat", new Color(43843823).getRGB());
        PRIVILEGE_COLORS.put("youtuber", new Color(50293156).getRGB());
        PRIVILEGE_COLORS.put("helper", new Color(33619728).getRGB());
        PRIVILEGE_COLORS.put("shelper", new Color(50331408).getRGB());
        PRIVILEGE_COLORS.put("moder", new Color(41943184).getRGB());
        PRIVILEGE_COLORS.put("smoder", new Color(199).getRGB());
        PRIVILEGE_COLORS.put("admin", new Color(50266128).getRGB());
        VALID_KEYS = Collections.unmodifiableSet(PRIVILEGE_MAPPING.keySet());
    }

    public static class PrivilegeInfo {
        public final String key;
        public final String displayText;
        public final int color;

        public PrivilegeInfo(String key, String displayText, int color) {
            this.key = key;
            this.displayText = displayText;
            this.color = color;
        }

        public boolean hasPrivilege() {
            return !this.key.equals("default") && !this.displayText.isEmpty();
        }
    }
}


