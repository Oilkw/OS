

package pryaniki.screens.hud;

import com.mojang.authlib.GameProfile;
import java.awt.Color;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.Team;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.GameMode;
import pryaniki.client.draggables.AbstractHudElement;
import pryaniki.util.ColorUtil;
import pryaniki.util.animations.Direction;
import pryaniki.util.modules.esp.RwPrefix;
import pryaniki.util.network.Network;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.render.shader.Scissor;

public class Staff
extends AbstractHudElement {
    private static final Pattern NAME_PATTERN = Pattern.compile("^\\w{3,16}$");
    private static final Pattern DIGIT_ONLY_PATTERN = Pattern.compile("^\\d{1,4}$");
    private static final Identifier STEVE_SKIN = Identifier.of((String)"pryaniki", (String)"textures/entity/player/wide/steve.png");
    private static final Set<String> STAFF_PRIVILEGES = Set.of("admin", "moder", "smoder", "helper", "shelper", "youtuber");
    private static final Set<String> STAFF_LABELS = Set.of(
            "D.HELPER", "HELPER", "ML.MODER", "MODER", "MODER+",
            "ST.MODER", "GL.MODER", "ML.ADMIN", "ADMIN");
    private Map<String, StaffInfo> staffMap = new LinkedHashMap<String, StaffInfo>();
    private Map<String, Float> staffAnimations = new LinkedHashMap<String, Float>();
    private Set<String> activeStaffIds = new HashSet<String>();
    private Map<String, StaffStatus> staffStatuses = new HashMap<String, StaffStatus>();
    private Identifier cachedRandomSkin = null;
    private boolean skinCached = false;
    private float animatedWidth = 80.0f;
    private float animatedHeight = 23.0f;
    private long lastUpdateTime = System.currentTimeMillis();
    private static final float ANIMATION_SPEED = 8.0f;
    private static final float FACE_SIZE = 8.0f;
    private static final float CIRCLE_SIZE = 5.0f;

    public Staff() {
        super("Staff", 300, 150, 80, 23, true);
        this.stopAnimation();
    }

    @Override
    public boolean visible() {
        return !this.scaleAnimation.isFinished(Direction.BACKWARDS);
    }

    private Identifier getSkinFromEntry(PlayerListEntry entry) {
        try {
            Identifier texturePath;
            SkinTextures skinTextures = entry.getSkinTextures();
            if (skinTextures != null && skinTextures.body() != null && (texturePath = skinTextures.body().texturePath()) != null) {
                return texturePath;
            }
        }
        catch (Exception exception) {
            
        }
        return null;
    }

    private Identifier findRandomOnlineSkin() {
        if (this.mc.player == null || this.mc.player.networkHandler == null) {
            return STEVE_SKIN;
        }
        ArrayList<PlayerListEntry> players = new ArrayList<PlayerListEntry>(this.mc.player.networkHandler.getPlayerList());
        Collections.shuffle(players);
        for (PlayerListEntry entry : players) {
            Identifier skin = this.getSkinFromEntry(entry);
            if (skin == null) continue;
            return skin;
        }
        return STEVE_SKIN;
    }

    private Identifier getCachedSkin() {
        if (!this.skinCached || this.cachedRandomSkin == null) {
            if (this.mc.player != null && this.mc.player.networkHandler != null) {
                Identifier found = this.findRandomOnlineSkin();
                if (found != null && !found.equals((Object)STEVE_SKIN)) {
                    this.cachedRandomSkin = found;
                    this.skinCached = true;
                } else if (this.cachedRandomSkin == null) {
                    this.cachedRandomSkin = STEVE_SKIN;
                }
            } else {
                this.cachedRandomSkin = STEVE_SKIN;
            }
        }
        return this.cachedRandomSkin;
    }

    @Override
    public void tick() {
        boolean isOnline;
        if (this.mc.player == null || this.mc.world == null) {
            this.staffMap.clear();
            this.activeStaffIds.clear();
            this.cachedRandomSkin = null;
            this.skinCached = false;
            this.stopAnimation();
            return;
        }
        String myName = this.mc.player.getName().getString();
        this.activeStaffIds.clear();
        this.staffStatuses.clear();
        Collection<PlayerListEntry> online = this.mc.player.networkHandler.getPlayerList();

        if (Network.isAresMine()) {
            Scoreboard scoreboard = this.mc.world.getScoreboard();
            ArrayList<Team> teams = new ArrayList<Team>(scoreboard.getTeams());
            teams.sort(Comparator.comparing(Team::getName));
            HashMap<String, PlayerListEntry> onlineEntries = new HashMap<String, PlayerListEntry>();
            HashSet<String> onlineNames = new HashSet<String>();
            for (PlayerListEntry entry : online) {
                GameProfile profile = entry.getProfile();
                if (profile == null || profile.name() == null) continue;
                String name = profile.name();
                onlineNames.add(name);
                onlineEntries.put(name, entry);
            }
            HashSet<String> vanishedCandidates = new HashSet<String>();
            for (Team team : teams) {
                String name;
                Collection members = team.getPlayerList();
                if (members.size() != 1 || !NAME_PATTERN.matcher(name = (String)members.iterator().next()).matches() || name.equals(myName) || DIGIT_ONLY_PATTERN.matcher(name).matches()) continue;
                isOnline = onlineNames.contains(name);
                String privilege = this.parsePrivilegeFromTeam(team);
                if (isOnline || privilege == null) continue;
                vanishedCandidates.add(name);
            }
            for (PlayerListEntry entry : online) {
                boolean isVanished;
                String privilege;
                String name;
                GameProfile profile = entry.getProfile();
                if (profile == null || profile.name() == null || (name = profile.name()) == null || !NAME_PATTERN.matcher(name).matches() || name.equals(myName) || DIGIT_ONLY_PATTERN.matcher(name).matches() || (privilege = this.parsePrivilegeFromEntry(entry)) == null) continue;
                isOnline = onlineEntries.containsKey(name);
                boolean bl = isVanished = entry.getGameMode() == GameMode.SPECTATOR || vanishedCandidates.contains(name);
                if (!isOnline && !isVanished) continue;
                this.activeStaffIds.add(name);
                this.staffStatuses.put(name, isOnline ? StaffStatus.ONLINE : StaffStatus.VANISHED);
                StaffInfo info = this.staffMap.get(name);
                if (info == null) {
                    GameProfile entryProfile = isOnline ? onlineEntries.get(name).getProfile() : new GameProfile(UUID.randomUUID(), name);
                    Identifier skin = isOnline ? this.getSkinFromEntry(onlineEntries.get(name)) : this.findRandomOnlineSkin();
                    this.staffMap.put(name, new StaffInfo(name, entryProfile, skin));
                } else if (isOnline) {
                    Identifier skin = this.getSkinFromEntry(onlineEntries.get(name));
                    if (skin != null) {
                        info.skin = skin;
                    }
                    info.profile = onlineEntries.get(name).getProfile();
                }
                if (this.staffAnimations.containsKey(name)) continue;
                this.staffAnimations.put(name, Float.valueOf(0.0f));
            }
            for (Team team : teams) {
                String privilege = this.parsePrivilegeFromTeam(team);
                if (privilege == null) continue;
                for (String name : team.getPlayerList()) {
                    if (!NAME_PATTERN.matcher(name).matches() || name.equals(myName) || DIGIT_ONLY_PATTERN.matcher(name).matches() || this.activeStaffIds.contains(name)) continue;
                    this.activeStaffIds.add(name);
                    this.staffStatuses.put(name, StaffStatus.VANISHED);
                    StaffInfo info = this.staffMap.get(name);
                    if (info == null) {
                        this.staffMap.put(name, new StaffInfo(name, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name), this.findRandomOnlineSkin()));
                    }
                    if (this.staffAnimations.containsKey(name)) continue;
                    this.staffAnimations.put(name, Float.valueOf(0.0f));
                }
            }
        } else {
            for (PlayerListEntry entry : online) {
                GameProfile profile = entry.getProfile();
                if (profile == null || profile.name() == null) continue;
                String name = profile.name();
                if (name.equals(myName) || !NAME_PATTERN.matcher(name).matches() || DIGIT_ONLY_PATTERN.matcher(name).matches()) continue;
                Text displayName = entry.getDisplayName();
                if (displayName == null) continue;
                RwPrefix.ParsedName parsed = RwPrefix.parseDisplayName(displayName.getString());
                boolean isStaff = false;
                for (String label : STAFF_LABELS) {
                    if (parsed.prefix.contains(label)) {
                        isStaff = true;
                        break;
                    }
                }
                if (!isStaff) {
                    Team team = entry.getScoreboardTeam();
                    if (team != null && team.getPrefix() != null) {
                        String lower = team.getPrefix().getString().toLowerCase(Locale.ROOT);
                        for (String key : STAFF_PRIVILEGES) {
                            if (lower.contains(key)) {
                                isStaff = true;
                                break;
                            }
                        }
                    }
                }
                if (!isStaff) continue;
                this.activeStaffIds.add(name);
                this.staffStatuses.put(name, StaffStatus.ONLINE);
                StaffInfo info = this.staffMap.get(name);
                if (info == null) {
                    Identifier skin = this.getSkinFromEntry(entry);
                    this.staffMap.put(name, new StaffInfo(name, profile, skin));
                } else {
                    Identifier skin = this.getSkinFromEntry(entry);
                    if (skin != null) {
                        info.skin = skin;
                    }
                    info.profile = profile;
                }
                if (!this.staffAnimations.containsKey(name)) {
                    this.staffAnimations.put(name, Float.valueOf(0.0f));
                }
            }
        }
        boolean hasActiveStaff = !this.activeStaffIds.isEmpty() || !this.staffAnimations.isEmpty();
        boolean inChat = this.isChat(this.mc.currentScreen);
        if (hasActiveStaff || inChat) {
            this.startAnimation();
        } else {
            this.stopAnimation();
        }
    }

    private float lerp(float current, float target, float deltaTime) {
        float factor = (float)(1.0 - Math.pow(0.001, deltaTime * 8.0f));
        return current + (target - current) * factor;
    }

    @Override
    public void drawDraggable(DrawContext context, int alpha) {
        float f;
        if (alpha <= 0) {
            return;
        }
        float alphaFactor = (float)alpha / 255.0f;
        long currentTime = System.currentTimeMillis();
        float deltaTime = (float)(currentTime - this.lastUpdateTime) / 1000.0f;
        this.lastUpdateTime = currentTime;
        deltaTime = Math.min(deltaTime, 0.1f);
        ArrayList<String> toRemove = new ArrayList<String>();
        for (Map.Entry<String, Float> entry : this.staffAnimations.entrySet()) {
            float targetAnim;
            String id = entry.getKey();
            float currentAnim = entry.getValue().floatValue();
            float newAnim = this.lerp(currentAnim, targetAnim = this.activeStaffIds.contains(id) ? 1.0f : 0.0f, deltaTime);
            if (Math.abs(newAnim - targetAnim) < 0.01f) {
                newAnim = targetAnim;
            }
            if (newAnim <= 0.01f && targetAnim == 0.0f) {
                toRemove.add(id);
                continue;
            }
            this.staffAnimations.put(id, Float.valueOf(newAnim));
        }
        for (String id : toRemove) {
            this.staffAnimations.remove(id);
            this.staffMap.remove(id);
            this.staffStatuses.remove(id);
        }
        float x = this.getX();
        float y = this.getY();
        boolean hasAnimatingStaff = !this.staffAnimations.isEmpty();
        boolean showExample = !hasAnimatingStaff && this.isChat(this.mc.currentScreen);
        int offset = 23;
        float targetWidth = 80.0f;
        if (showExample) {
            offset += 11;
            String name = "ExampleStaff";
            f = Fonts.BOLD.getWidth(name, 6.0f);
            targetWidth = Math.max(f + 30.0f, targetWidth);
        } else if (hasAnimatingStaff) {
            for (Map.Entry entry : this.staffAnimations.entrySet()) {
                StaffInfo info;
                String id = (String)entry.getKey();
                float animation = ((Float)entry.getValue()).floatValue();
                if (animation <= 0.0f || (info = this.staffMap.get(id)) == null) continue;
                offset += (int)(animation * 11.0f);
                float nameWidth = Fonts.BOLD.getWidth(info.name, 6.0f);
                targetWidth = Math.max(nameWidth + 30.0f, targetWidth);
            }
        }
        float targetHeight = offset + 2;
        this.animatedWidth = this.lerp(this.animatedWidth, targetWidth, deltaTime);
        this.animatedHeight = this.lerp(this.animatedHeight, targetHeight, deltaTime);
        if (Math.abs(this.animatedWidth - targetWidth) < 0.3f) {
            this.animatedWidth = targetWidth;
        }
        if (Math.abs(this.animatedHeight - targetHeight) < 0.3f) {
            this.animatedHeight = targetHeight;
        }
        this.setWidth((int)Math.ceil(this.animatedWidth));
        this.setHeight((int)Math.ceil(this.animatedHeight));
        f = this.animatedHeight;
        int bgAlpha = (int)(255.0f * alphaFactor);
        if (f > 0.0f) {
            HudStyle.panel(x, y, this.getWidth(), f, HudStyle.DEFAULT_RADIUS, bgAlpha);
        }
        Scissor.enable(x, y, this.getWidth(), f, 2.0f);
        Fonts.ICON_DESHUX.draw("f", x + (float)this.getWidth() - 15.5f, y + 7.5f, 8.0f, HudStyle.accent(bgAlpha));
        Fonts.BOLD.draw("Staff", x + 8.0f, y + 6.5f, 6.0f, HudStyle.text(bgAlpha));
        int moduleOffset = 23;
        Identifier exampleSkin = this.getCachedSkin();
        if (showExample) {
            String name = "ExampleStaff";
            float nameX = x + 8.0f;
            Fonts.BOLD.draw(name, nameX, y + (float)moduleOffset - 1.5f, 6.0f, HudStyle.text(bgAlpha));
            float circleX = x + (float)this.getWidth() - 14.0f;
            float circleY = y + (float)moduleOffset - 0.5f;
            this.drawStatusCircle(circleX, circleY, bgAlpha, StaffStatus.VANISHED);
        } else if (hasAnimatingStaff) {
            for (Map.Entry<String, Float> entry : this.staffAnimations.entrySet()) {
                StaffInfo info;
                String id = entry.getKey();
                float animation = entry.getValue().floatValue();
                if (animation <= 0.0f || (info = this.staffMap.get(id)) == null) continue;
                int textAlpha = (int)(255.0f * animation * alphaFactor);
                float nameX = x + 8.0f;
                HudStyle.drawWithUnderscore(Fonts.BOLD, info.name, nameX, y + (float)moduleOffset - 1.5f, 6.0f, HudStyle.text(textAlpha));
                float circleX = x + (float)this.getWidth() - 14.0f;
                float circleY = y + (float)moduleOffset - 0.5f;
                this.drawStatusCircle(circleX, circleY, textAlpha, this.staffStatuses.getOrDefault(id, StaffStatus.VANISHED));
                moduleOffset += (int)(animation * 11.0f);
            }
        }
        Scissor.disable();
    }

    private void drawFace(Identifier skin, float faceX, float faceY, int alpha) {
        int color = new Color(255, 255, 255, alpha).getRGB();
        Render2D.texture(skin, faceX, faceY, 8.0f, 8.0f, 0.125f, 0.125f, 0.25f, 0.25f, color, 0.0f, 2.0f);
        float hatScale = 1.15f;
        float hatSize = 8.0f * hatScale;
        float hatOffset = (hatSize - 8.0f) / 2.0f;
        Render2D.texture(skin, faceX - hatOffset, faceY - hatOffset, hatSize, hatSize, 0.625f, 0.125f, 0.75f, 0.25f, color, 0.0f, 2.0f);
        Render2D.blur(faceX, faceY, 1.0f, 1.0f, 0.0f, 0.0f, ColorUtil.rgba(0, 0, 0, 0));
    }

    private void drawStatusCircle(float circleX, float circleY, int alpha, StaffStatus status) {
        HudStyle.panel(circleX - 3.0f, circleY - 2.0f, 11.0f, 9.0f, 3.0f, alpha);
        Color statusColor = status == StaffStatus.ONLINE ? new Color(80, 255, 80, alpha) : new Color(255, 80, 80, alpha);
        Render2D.rect(circleX, circleY, 5.0f, 5.0f, statusColor.getRGB(), 2.5f);
    }

    private String parsePrivilegeFromEntry(PlayerListEntry entry) {
        if (entry == null) {
            return null;
        }
        Text displayName = entry.getDisplayName();
        String fromDisplay = this.parsePrivilegeFromText(displayName);
        if (fromDisplay != null) {
            return fromDisplay;
        }
        Team team = entry.getScoreboardTeam();
        if (team != null) {
            return this.parsePrivilegeFromTeam(team);
        }
        return null;
    }

    private String parsePrivilegeFromTeam(Team team) {
        if (team == null) {
            return null;
        }
        Text prefix = team.getPrefix();
        if (prefix == null) {
            return null;
        }
        String fromPrefix = this.parsePrivilegeFromText(prefix);
        if (fromPrefix != null) {
            return fromPrefix;
        }
        String text = prefix.getString();
        if (text == null || text.isEmpty()) {
            return null;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String key : STAFF_PRIVILEGES) {
            if (!lower.contains(key)) continue;
            return key;
        }
        return null;
    }

    private String parsePrivilegeFromText(Text text) {
        String plain;
        String fontId;
        int groupsIdx;
        if (text == null) {
            return null;
        }
        Style style = text.getStyle();
        if (style != null && style.getFont() != null && (groupsIdx = (fontId = style.getFont().toString().toLowerCase(Locale.ROOT)).indexOf("groups/")) >= 0) {
            String key;
            String suffix = fontId.substring(groupsIdx + "groups/".length());
            int end = suffix.length();
            for (int i = 0; i < suffix.length(); ++i) {
                char ch = suffix.charAt(i);
                if (ch >= 'a' && ch <= 'z') continue;
                end = i;
                break;
            }
            if (end > 0 && STAFF_PRIVILEGES.contains(key = suffix.substring(0, end))) {
                return key;
            }
        }
        if ((plain = text.getString()) != null && !plain.isEmpty()) {
            String lower = plain.toLowerCase(Locale.ROOT);
            for (String key : STAFF_PRIVILEGES) {
                if (!lower.contains(key)) continue;
                return key;
            }
        }
        for (Text sibling : text.getSiblings()) {
            String found = this.parsePrivilegeFromText(sibling);
            if (found == null) continue;
            return found;
        }
        return null;
    }

    private static enum StaffStatus {
        ONLINE,
        VANISHED;

    }

    private static class StaffInfo {
        String name;
        GameProfile profile;
        Identifier skin;

        StaffInfo(String name, GameProfile profile, Identifier skin) {
            this.name = name;
            this.profile = profile;
            this.skin = skin;
        }
    }
}


