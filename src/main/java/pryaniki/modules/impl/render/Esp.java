

package pryaniki.modules.impl.render;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector4d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.DrawEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.events.impl.WorldLoadEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.impl.combat.AntiBot;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.ColorSetting;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.ColorUtil;
import pryaniki.util.Instance;
import pryaniki.util.math.Projection;
import pryaniki.util.modules.esp.AmPrefix;
import pryaniki.util.modules.esp.RwPrefix;
import pryaniki.util.network.Network;
import pryaniki.util.render.Render2D;
import pryaniki.util.render.Render3D;
import pryaniki.util.render.font.Fonts;
import pryaniki.util.render.item.ItemRender;
import pryaniki.util.repository.friend.FriendUtils;
import pryaniki.util.string.PlayerInteractionHelper;

public class Esp
        extends ModuleStructure {
    private final Identifier TEXTURE = Identifier.of((String)"pryaniki", (String)"textures/features/esp/container.png");
    private final List<PlayerEntity> players = new ArrayList<PlayerEntity>();
    public final MultiSelectSetting entityType = new MultiSelectSetting("Типы сущностей", "Сущности, которые будут отображаться").value("Player", "Item").selected("Player", "Item");
    private final MultiSelectSetting playerSetting = new MultiSelectSetting("Настройки игрока", "Настройки для игроков").value("Box", "Armor", "NameTags", "Hand Items").selected("Box", "Armor", "NameTags", "Hand Items").visible(() -> this.entityType.isSelected("Player"));
    public final SelectSetting boxType = new SelectSetting("Тип", "Тип").value("Corner", "3D Box").selected("Corner").visible(() -> this.playerSetting.isSelected("Box"));
    public final ColorSetting boxColor = new ColorSetting("Цвет бокса", "Цвет для отображения бокса").value(-22016).visible(() -> this.playerSetting.isSelected("Box"));
    public final ColorSetting friendColor = new ColorSetting("Цвет друга", "Цвет для отображения друзей").value(-16711936).visible(() -> this.playerSetting.isSelected("Box"));
    public final BooleanSetting flatBoxOutline = new BooleanSetting("Контур", "Контур для плоских боксов").visible(() -> this.playerSetting.isSelected("Box") && this.boxType.isSelected("Corner"));
    public final SliderSettings boxAlpha = new SliderSettings("Прозрачность", "Прозрачность бокса").setValue(1.0f).range(0.1f, 1.0f).visible(() -> this.boxType.isSelected("3D Box"));
    private static final float DISTANCE = 128.0f;
    private static final int GRAY_COLOR = -7829368;
    private static final int WHITE_COLOR = -1;
    private static final int HEALTH_LOW_COLOR = -43691;
    private static final int HEALTH_MEDIUM_COLOR = -171;
    private static final int HEALTH_HIGH_COLOR = -11141291;
    private static final int ABSORPTION_COLOR = -10496;
    private static final int IMPORTANT_ITEM_COLOR = -10496;
    private static final String IMPORTANT_ITEM_STAR = " ★";
    private static final double GROUND_ITEM_GROUP_DISTANCE_SQ = 1.0;
    private static final float ITEM_NAME_TAG_TEXT_OFFSET_X = 2.0f;
    private static final float ITEM_NAME_TAG_TEXT_OFFSET_Y = 1.0f;

    public static Esp getInstance() {
        return Instance.get(Esp.class);
    }

    public Esp() {
        super("Esp", "Esp", ModuleCategory.RENDER);
        this.settings(this.entityType, this.playerSetting, this.boxType, this.boxColor, this.friendColor, this.flatBoxOutline, this.boxAlpha);
    }

    @EventHandler
    public void onWorldLoad(WorldLoadEvent e) {
        this.players.clear();
    }

    @EventHandler
    public void onTick(TickEvent e) {
        this.players.clear();
        if (Esp.mc.world != null) {
            Esp.mc.world.getPlayers().stream().filter(player -> player != Esp.mc.player).filter(player -> player.getCustomName() == null || !player.getCustomName().getString().startsWith("Ghost_")).forEach(this.players::add);
        }
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {
        if (!this.entityType.isSelected("Player")) {
            return;
        }
        float tickDelta = e.getPartialTicks();
        for (PlayerEntity player : this.players) {
            if (player == null || player == Esp.mc.player || player.getCustomName() != null && player.getCustomName().getString().startsWith("Ghost_")) continue;
            double interpX = MathHelper.lerp((double)tickDelta, (double)player.lastX, (double)player.getX());
            double interpY = MathHelper.lerp((double)tickDelta, (double)player.lastY, (double)player.getY());
            double interpZ = MathHelper.lerp((double)tickDelta, (double)player.lastZ, (double)player.getZ());
            Vec3d interpCenter = new Vec3d(interpX, interpY, interpZ);
            float distance = (float)Esp.mc.gameRenderer.getCamera().getCameraPos().distanceTo(interpCenter);
            if (distance < 1.0f) continue;
            boolean friend = FriendUtils.isFriend((Entity)player);
            int baseColor = friend ? this.getFriendColor() : this.getClientColor();
            int alpha = (int)(this.boxAlpha.getValue() * 255.0f);
            int fillColor = baseColor & 0xFFFFFF | alpha << 24;
            int outlineColor = baseColor | 0xFF000000;
            if (!this.boxType.isSelected("3D Box") || !this.playerSetting.isSelected("Box")) continue;
            Box interpBox = player.getDimensions(player.getPose()).getBoxAt(interpX, interpY, interpZ);
            Render3D.drawBox(interpBox, fillColor, 2.0f, true, true, false);
            Render3D.drawBox(interpBox, outlineColor, 2.0f, true, false, false);
        }
    }

    @EventHandler
    public void onDraw(DrawEvent e) {
        DrawContext context = e.getDrawContext();
        float tickDelta = e.getPartialTicks();
        float size = 5.5f;
        if (this.entityType.isSelected("Player")) {
            for (PlayerEntity player : this.players) {
                if (player == null || player == Esp.mc.player || player.getCustomName() != null && player.getCustomName().getString().startsWith("Ghost_")) continue;
                Vector4d vec4d = Projection.getVector4D((Entity)player);
                float distance = (float)Esp.mc.gameRenderer.getCamera().getCameraPos().distanceTo(player.getBoundingBox().getCenter());
                boolean friend = FriendUtils.isFriend((Entity)player);
                if (distance < 1.0f || Projection.cantSee(vec4d)) continue;
                if (this.playerSetting.isSelected("Box") && !this.boxType.isSelected("3D Box")) {
                    this.drawBox(friend, vec4d, player);
                }
                if (this.playerSetting.isSelected("Armor")) {
                    this.drawArmor(context, player, vec4d);
                }
                if (this.playerSetting.isSelected("Hand Items")) {
                    this.drawHands(context, player, vec4d, size);
                }
                this.drawPlayerName(context, player, friend, Projection.centerX(vec4d), vec4d.y - 2.0, size);
            }
        }
        if (this.entityType.isSelected("Item")) {
            this.drawGroupedGroundItems(context, tickDelta, size);
        }
    }

    private void drawGroupedGroundItems(DrawContext context, float tickDelta, float size) {
        ArrayList<ItemEntityRenderData> renderData = new ArrayList<ItemEntityRenderData>();
        List<ItemEntity> items = PlayerInteractionHelper.streamEntities().filter(ItemEntity.class::isInstance).map(ItemEntity.class::cast).sorted(Comparator.comparing(item -> item.getStack().getName().getString())).toList();
        for (ItemEntity item2 : items) {
            Vector4d vec4d = Projection.getVector4D((Entity)item2, tickDelta);
            if (Projection.cantSee(vec4d)) continue;
            renderData.add(new ItemEntityRenderData(item2, vec4d));
        }
        HashSet<ItemEntity> processed = new HashSet<ItemEntity>();
        for (ItemEntityRenderData entry : renderData) {
            if (processed.contains(entry.item)) continue;
            ArrayList<ItemEntityRenderData> group = new ArrayList<ItemEntityRenderData>();
            for (ItemEntityRenderData candidate : renderData) {
                if (processed.contains(candidate.item) || !(entry.item.squaredDistanceTo((Entity)candidate.item) < 1.0)) continue;
                group.add(candidate);
                processed.add(candidate.item);
            }
            if (group.isEmpty()) continue;
            this.drawGroundItemGroup(context, group, size);
        }
    }

    private void drawGroundItemGroup(DrawContext context, List<ItemEntityRenderData> group, float size) {
        if (group.isEmpty()) {
            return;
        }
        ItemEntityRenderData anchor = group.get(0);
        ItemStack anchorStack = anchor.item.getStack();
        ContainerComponent container = (ContainerComponent)anchorStack.get(DataComponentTypes.CONTAINER);
        List<ItemStack> containerItems = container != null ? container.stream().toList() : List.of();
        if (group.size() == 1 && !containerItems.isEmpty()) {
            this.drawShulkerBox(context, anchorStack, containerItems, anchor.vec);
            return;
        }
        ArrayList<ItemEntityRenderData> sortedGroup = new ArrayList<ItemEntityRenderData>(group);
        sortedGroup.sort(Comparator.comparing((ItemEntityRenderData data) -> !this.isImportantGroundItem(data.item.getStack())).thenComparing((ItemEntityRenderData data) -> RwPrefix.stripFormatting(data.item.getStack().getName().getString())));
        ArrayList<GroundItemLine> lines = new ArrayList<GroundItemLine>();
        float maxWidth = 0.0f;
        for (ItemEntityRenderData data2 : sortedGroup) {
            boolean important;
            ItemStack stack = data2.item.getStack();
            String rawName = stack.getName().getString();
            String prefix = "";
            String cleanName;
            if (Network.isAresMine()) {
                AmPrefix.PrivilegeInfo itemPriv = AmPrefix.getItemPrivilege(stack);
                cleanName = itemPriv.hasPrivilege() ? AmPrefix.cleanItemName(rawName, itemPriv.key) : RwPrefix.stripFormatting(rawName);
                if (itemPriv.hasPrivilege()) prefix = "[" + itemPriv.displayText + "] ";
            } else {
                RwPrefix.ParsedName parsed = RwPrefix.parseDisplayName(rawName);
                cleanName = parsed.name.isEmpty() ? RwPrefix.stripFormatting(rawName) : parsed.name;
                if (!parsed.prefix.isEmpty()) prefix = "[" + parsed.prefix + "] ";
            }
            String name = prefix + cleanName;
            if (stack.getCount() > 1) {
                name = name + " [ X" + stack.getCount() + " ]";
            }
            String text = (important = this.isImportantGroundItem(stack)) ? name + IMPORTANT_ITEM_STAR : name;
            int color = important ? -10496 : -1;
            float width = Fonts.TEST.getWidth(text, size);
            maxWidth = Math.max(maxWidth, width);
            lines.add(new GroundItemLine(text, color, width));
        }
        float lineHeight = Fonts.TEST.getHeight(size);
        float spacing = 1.0f;
        float paddingX = 1.0f;
        float paddingY = 1.0f;
        float totalHeight = (float)lines.size() * lineHeight + (float)Math.max(0, lines.size() - 1) * spacing + paddingY * 2.0f;
        float totalWidth = maxWidth + paddingX * 2.0f;
        float posX = (float)Projection.centerX(anchor.vec) - totalWidth / 2.0f;
        float posY = (float)anchor.vec.y - totalHeight - 2.0f;
        float drawY = posY + paddingY;
        for (GroundItemLine line : lines) {
            float drawX = posX + paddingX + (maxWidth - line.width()) / 2.0f + 2.0f;
            Render2D.rect(drawX - 2.5f, drawY - 0.25f, line.width() + 5.0f, lineHeight + 2.5f, -939524096, 0.0f);
            Fonts.TEST.draw(line.text(), drawX, drawY + 1.0f, size, line.color());
            drawY += lineHeight + spacing;
        }
    }

    private void drawPlayerName(DrawContext context, PlayerEntity player, boolean friend, double centerX, double startY, float size) {
        StringBuilder extraInfo = new StringBuilder();
        if (friend) {
            extraInfo.append("[Friend] ");
        }
        if (AntiBot.getInstance() != null && AntiBot.getInstance().isState() && AntiBot.getInstance().isBot(player)) {
            extraInfo.append("[BOT] ");
        }
        String prefixPart = "";
        int prefixColor = -7829368;
        String namePart = player.getName().getString();
        String clanPart = "";
        String spherePart = "";
        if (Network.isAresMine()) {
            AmPrefix.PrivilegeInfo priv = AmPrefix.getPlayerPrivilege(player);
            if (priv.hasPrivilege()) {
                prefixPart = priv.displayText + " ";
                prefixColor = priv.color;
            }
            ItemStack offHand = player.getStackInHand(Hand.OFF_HAND);
            if (offHand.getItem().equals(Items.PLAYER_HEAD) || offHand.getItem().equals(Items.TOTEM_OF_UNDYING)) {
                spherePart = this.getSphere(offHand);
            }
        } else {
            String displayName = player.getDisplayName().getString();
            RwPrefix.ParsedName parsed = RwPrefix.parseDisplayName(displayName);
            if (!parsed.prefix.isEmpty()) {
                prefixPart = parsed.prefix + " ";
            }
            if (!parsed.name.isEmpty()) {
                namePart = parsed.name;
            }
            if (!parsed.clan.isEmpty()) {
                clanPart = " " + parsed.clan;
            }
        }
        String extraPart = extraInfo.toString();
        float health = Math.max(0.0f, player.getHealth());
        float absorption = Math.max(0.0f, player.getAbsorptionAmount());
        String hpPart = " HP " + this.formatHpText(health);
        String absorptionPart = absorption > 0.0f ? " + " + Math.round(absorption) : "";
        float extraWidth = extraPart.isEmpty() ? 0.0f : Fonts.TEST.getWidth(extraPart, size);
        float prefixWidth = prefixPart.isEmpty() ? 0.0f : Fonts.TEST.getWidth(prefixPart, size);
        float nameWidth = Fonts.TEST.getWidth(namePart, size);
        float clanWidth = clanPart.isEmpty() ? 0.0f : Fonts.TEST.getWidth(clanPart, size);
        float sphereWidth = spherePart.isEmpty() ? 0.0f : Fonts.TEST.getWidth(spherePart, size);
        float hpWidth = Fonts.TEST.getWidth(hpPart, size);
        float absorptionWidth = absorptionPart.isEmpty() ? 0.0f : Fonts.TEST.getWidth(absorptionPart, size);
        float totalWidth = extraWidth + prefixWidth + nameWidth + clanWidth + sphereWidth + hpWidth + absorptionWidth;
        float height = Fonts.TEST.getHeight(size);
        float posX = (float)centerX - totalWidth / 2.0f - 3.0f;
        float posY = (float)startY - height;
        Render2D.rect(posX - 2.5f, posY - 1.25f, totalWidth + 5.0f, height + 2.5f, -939524096, 0.0f);
        float drawX = posX;
        if (!extraPart.isEmpty()) {
            Fonts.TEST.draw(extraPart, drawX, posY, size, friend ? this.getFriendColor() : -43691);
            drawX += extraWidth;
        }
        if (!prefixPart.isEmpty()) {
            Fonts.TEST.draw(prefixPart, drawX, posY, size, prefixColor);
            drawX += prefixWidth;
        }
        Fonts.TEST.draw(namePart, drawX, posY, size, -1);
        drawX += nameWidth;
        if (!clanPart.isEmpty()) {
            Fonts.TEST.draw(clanPart, drawX, posY, size, -7829368);
            drawX += clanWidth;
        }
        if (!spherePart.isEmpty()) {
            Fonts.TEST.draw(spherePart, drawX, posY, size, -7829368);
            drawX += sphereWidth;
        }
        Fonts.TEST.draw(hpPart, drawX, posY, size, this.getHealthColor(health));
        drawX += hpWidth;
        if (!absorptionPart.isEmpty()) {
            Fonts.TEST.draw(absorptionPart, drawX, posY, size, -10496);
        }
    }

    private void drawBox(boolean friend, Vector4d vec, PlayerEntity player) {
        int client = friend ? this.getFriendColor() : this.getClientColor();
        int black = Integer.MIN_VALUE;
        float posX = (float)vec.x;
        float posY = (float)vec.y;
        float endPosX = (float)vec.z;
        float endPosY = (float)vec.w;
        float size = (endPosX - posX) / 3.0f;
        if (this.boxType.isSelected("Corner")) {
            Render2D.rect(posX - 0.5f, posY - 0.5f, size, 0.5f, client);
            Render2D.rect(posX - 0.5f, posY, 0.5f, size + 0.5f, client);
            Render2D.rect(posX - 0.5f, endPosY - size - 0.5f, 0.5f, size, client);
            Render2D.rect(posX - 0.5f, endPosY - 0.5f, size, 0.5f, client);
            Render2D.rect(endPosX - size + 1.0f, posY - 0.5f, size, 0.5f, client);
            Render2D.rect(endPosX + 0.5f, posY, 0.5f, size + 0.5f, client);
            Render2D.rect(endPosX + 0.5f, endPosY - size - 0.5f, 0.5f, size, client);
            Render2D.rect(endPosX - size + 1.0f, endPosY - 0.5f, size, 0.5f, client);
            if (this.flatBoxOutline.isValue()) {
                Render2D.rect(posX - 1.0f, posY - 1.0f, size + 1.0f, 1.5f, black);
                Render2D.rect(posX - 1.0f, posY + 0.5f, 1.5f, size + 0.5f, black);
                Render2D.rect(posX - 1.0f, endPosY - size - 1.0f, 1.5f, size, black);
                Render2D.rect(posX - 1.0f, endPosY - 1.0f, size + 1.0f, 1.5f, black);
                Render2D.rect(endPosX - size + 0.5f, posY - 1.0f, size + 1.0f, 1.5f, black);
                Render2D.rect(endPosX, posY + 0.5f, 1.5f, size + 0.5f, black);
                Render2D.rect(endPosX, endPosY - size - 1.0f, 1.5f, size, black);
                Render2D.rect(endPosX - size + 0.5f, endPosY - 1.0f, size + 1.0f, 1.5f, black);
            }
        }
    }

    private void drawArmor(DrawContext context, PlayerEntity player, Vector4d vec) {
        ArrayList<ItemStack> items = new ArrayList<ItemStack>();
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            ItemStack stack = player.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            items.add(stack);
        }
        float posX = (float)(Projection.centerX(vec) - (double)((float)items.size() * 4.5f));
        float posY = (float)(vec.y - 20.0);
        float offset = 0.0f;
        for (ItemStack stack : items) {
            float itemX = posX + offset;
            float itemY = posY;
            float itemScale = 0.5f;
            ItemRender.drawItemWithContext(context, stack, itemX, itemY, itemScale, 1.0f);
            this.drawItemDurabilityBar(stack, itemX, itemY, itemScale);
            this.drawEnchantmentsOverItem(context, stack, itemX, itemY, itemScale);
            offset += 11.0f;
        }
    }

    private void drawHands(DrawContext context, PlayerEntity player, Vector4d vec, float size) {
        double posY = vec.w;
        ItemStack mainHand = player.getStackInHand(Hand.MAIN_HAND);
        ItemStack offHand = player.getStackInHand(Hand.OFF_HAND);
        for (ItemStack stack : new ItemStack[]{mainHand, offHand}) {
            String countPart;
            if (stack.isEmpty()) continue;
            String string = countPart = stack.getCount() > 1 ? " [x" + stack.getCount() + "]" : "";
            if (Network.isAresMine()) {
                AmPrefix.PrivilegeInfo itemPriv = AmPrefix.getItemPrivilege(stack);
                String rawName = stack.getName().getString();
                String cleanName = itemPriv.hasPrivilege() ? AmPrefix.cleanItemName(rawName, itemPriv.key) : RwPrefix.stripFormatting(rawName);
                cleanName = cleanName + countPart;
                String privText = itemPriv.hasPrivilege() ? itemPriv.displayText : "";
                float nameWidth = Fonts.TEST.getWidth(cleanName, size);
                float privWidth = privText.isEmpty() ? 0.0f : Fonts.TEST.getWidth(privText, size);
                float spacing = !privText.isEmpty() && !cleanName.isEmpty() ? 3.0f : 0.0f;
                float totalWidth = nameWidth + spacing + privWidth;
                float height = Fonts.TEST.getHeight(size);
                float drawX = (float)Projection.centerX(vec) - totalWidth / 2.0f - 3.0f;
                float drawY = (float)(posY += (double)height / 2.0 + 6.0) - height;
                Render2D.rect(drawX - 2.5f, drawY - 1.25f, totalWidth + 5.0f, height + 2.5f, -939524096, 0.0f);
                Fonts.TEST.draw(cleanName, drawX, drawY, size, -1);
                if (privText.isEmpty()) continue;
                Fonts.TEST.draw(privText, drawX + nameWidth + spacing, drawY, size, itemPriv.color);
                continue;
            }

            String rawName = stack.getName().getString();
            RwPrefix.ParsedName parsed = RwPrefix.parseDisplayName(rawName);
            String cleanName = (parsed.name.isEmpty() ? RwPrefix.stripFormatting(rawName) : parsed.name) + countPart;
            String privText = parsed.prefix.isEmpty() ? "" : parsed.prefix;
            float nameWidth = Fonts.TEST.getWidth(cleanName, size);
            float privWidth = privText.isEmpty() ? 0.0f : Fonts.TEST.getWidth(privText, size);
            float spacing = !privText.isEmpty() ? 3.0f : 0.0f;
            float totalWidth = nameWidth + spacing + privWidth;
            float height = Fonts.TEST.getHeight(size);
            float drawX = (float)Projection.centerX(vec) - totalWidth / 2.0f - 3.0f;
            float drawY = (float)(posY += (double)height / 2.0 + 6.0) - height;
            Render2D.rect(drawX - 2.5f, drawY - 1.25f, totalWidth + 5.0f, height + 2.5f, -939524096, 0.0f);
            Fonts.TEST.draw(cleanName, drawX, drawY, size, -1);
            if (!privText.isEmpty()) {
                Fonts.TEST.draw(privText, drawX + nameWidth + spacing, drawY, size, -7829368);
            }
        }
    }

    private void drawShulkerBox(DrawContext context, ItemStack itemStack, List<ItemStack> stacks, Vector4d vec) {
        int width = 176;
        int height = 67;
        int color = ((BlockItem)itemStack.getItem()).getBlock().getDefaultMapColor().color | 0xFF000000;
        float scale = 0.5f;
        float scaledWidth = (float)width * scale;
        float scaledHeight = (float)height * scale;
        float drawX = (float)Projection.centerX(vec) - scaledWidth / 2.0f;
        float drawY = (float)vec.y - scaledHeight - 2.0f;
        Render2D.texture(this.TEXTURE, drawX, drawY, scaledWidth, scaledHeight, color);
        Render2D.blur(drawX, drawY, 1.0f, 1.0f, 0.0f, 0.0f, ColorUtil.rgba(0, 0, 0, 0));
        float itemScale = scale;
        float itemStartX = drawX + 7.0f * scale;
        float itemStartY = drawY + 6.0f * scale;
        float itemSize = 18.0f * scale;
        int col = 0;
        int row = 0;
        for (ItemStack stack : stacks) {
            float itemX = itemStartX + (float)col * itemSize;
            float itemY = itemStartY + (float)row * itemSize;
            ItemRender.drawItemWithContext(context, stack, itemX, itemY, itemScale, 1.0f);
            if (++col < 9) continue;
            ++row;
            col = 0;
        }
    }

    private void drawText(DrawContext context, String text, double startX, double startY, float size) {
        String cleanText = RwPrefix.stripFormatting(text);
        float width = Fonts.TEST.getWidth(cleanText, size);
        float height = Fonts.TEST.getHeight(size);
        float posX = (float)(startX - (double)(width / 2.0f)) - 3.0f;
        float posY = (float)startY - height / 2.0f;
        Fonts.TEST.draw(cleanText, posX, posY, size, -1);
    }

    private String getSphere(ItemStack stack) {
        NbtCompound compound;
        int tslevel;
        NbtComponent component = (NbtComponent)stack.get(DataComponentTypes.CUSTOM_DATA);
        if (Network.isAresMine() && component != null && (tslevel = (compound = component.copyNbt()).getInt("tslevel").orElse(0).intValue()) != 0) {
            String donItem = compound.getString("don-item").orElse("");
            return " [" + donItem.replace("sphere-", "").toUpperCase() + "]";
        }
        return "";
    }

    private float getHealth(PlayerEntity player) {
        return player.getHealth() + player.getAbsorptionAmount();
    }

    private String formatHpText(float hp) {
        return String.valueOf(Math.round(hp));
    }

    private int getHealthColor(float health) {
        if (health <= 7.0f) {
            return -43691;
        }
        if (health <= 15.0f) {
            return -171;
        }
        return -11141291;
    }

    private String getHealthString(float hp) {
        return String.format("%.1f", Float.valueOf(hp)).replace(",", ".").replace(".0", "");
    }

    private boolean isImportantGroundItem(ItemStack stack) {
        Item item = stack.getItem();
        return item == Items.MACE || item == Items.ENCHANTED_GOLDEN_APPLE || item == Items.NETHERITE_SWORD || item == Items.NETHERITE_AXE || item == Items.NETHERITE_PICKAXE || item == Items.NETHERITE_HELMET || item == Items.NETHERITE_CHESTPLATE || item == Items.NETHERITE_LEGGINGS || item == Items.NETHERITE_BOOTS;
    }

    private void drawEnchantmentsOverItem(DrawContext context, ItemStack stack, float itemX, float itemY, float itemScale) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        ItemEnchantmentsComponent enchants = (ItemEnchantmentsComponent)stack.get(DataComponentTypes.ENCHANTMENTS);
        if (enchants == null || enchants.isEmpty()) {
            return;
        }
        float textSize = 4.85f;
        float lineHeight = Fonts.TEST.getHeight(textSize);
        float iconSize = 16.0f * itemScale;
        float iconCenterX = itemX + iconSize / 2.0f;
        float baseY = itemY - 1.0f;
        int lineIndex = 0;
        for (RegistryEntry entry : enchants.getEnchantments()) {
            String shortName;
            int level = 0;
            try {
                level = enchants.getLevel(entry);
            }
            catch (Throwable throwable) {

            }
            if ((shortName = this.getShortEnchantName((RegistryEntry<Enchantment>)entry)).isEmpty()) continue;
            String label = level > 0 ? shortName + level : shortName;
            float width = Fonts.TEST.getWidth(label, textSize);
            float x = iconCenterX - width / 2.0f;
            float y = baseY - (float)(lineIndex + 1) * (lineHeight + 1.0f);
            Render2D.rect(x - 2.5f, y - 1.25f, width + 5.0f, lineHeight + 2.5f, -939524096, 0.0f);
            Fonts.TEST.draw(label, x, y, textSize, -1);
            if (++lineIndex < 5) continue;
            break;
        }
    }

    private void drawItemDurabilityBar(ItemStack stack, float itemX, float itemY, float itemScale) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (!stack.isItemBarVisible()) {
            return;
        }
        float barX = itemX + 2.0f * itemScale;
        float barY = itemY + 13.0f * itemScale;
        float barWidth = 13.0f * itemScale;
        float barHeight = 2.0f * itemScale;
        float fillHeight = Math.max(1.0f, itemScale);
        int step = stack.getItemBarStep();
        float fillWidth = (float)step / 13.0f * barWidth;
        int barColor = 0xFF000000 | stack.getItemBarColor();
        Render2D.rect(barX, barY, barWidth, barHeight, -16777216);
        if (fillWidth > 0.0f) {
            Render2D.rect(barX, barY, fillWidth, fillHeight, barColor);
        }
    }

    private String getShortEnchantName(RegistryEntry<Enchantment> entry) {
        if (entry == null) {
            return "";
        }
        if (entry.matchesKey(Enchantments.BLAST_PROTECTION)) {
            return "B";
        }
        if (entry.matchesKey(Enchantments.PROTECTION)) {
            return "P";
        }
        if (entry.matchesKey(Enchantments.SHARPNESS)) {
            return "S";
        }
        if (entry.matchesKey(Enchantments.EFFICIENCY)) {
            return "E";
        }
        if (entry.matchesKey(Enchantments.UNBREAKING)) {
            return "U";
        }
        if (entry.matchesKey(Enchantments.POWER)) {
            return "PO";
        }
        if (entry.matchesKey(Enchantments.THORNS)) {
            return "T";
        }
        return "";
    }

    private int getFriendColor() {
        return this.friendColor.getColorNoAlpha();
    }

    private int getClientColor() {
        return this.boxColor.getColorNoAlpha();
    }

    private static final class ItemEntityRenderData {
        public final ItemEntity item;
        public final Vector4d vec;

        private ItemEntityRenderData(ItemEntity item, Vector4d vec) {
            this.item = item;
            this.vec = vec;
        }

        public ItemEntity item() {
            return this.item;
        }

        public Vector4d vec() {
            return this.vec;
        }
    }

    private record GroundItemLine(String text, int color, float width) {
    }
}


