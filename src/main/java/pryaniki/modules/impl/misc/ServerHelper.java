

package pryaniki.modules.impl.misc;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import org.lwjgl.glfw.GLFW;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.RotationUpdateEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.ColorSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.ColorUtil;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.inventory.MovementController;
import pryaniki.util.inventory.SwapSettings;
import pryaniki.util.math.MathUtils;
import pryaniki.util.render.Render3D;
import pryaniki.util.repository.friend.FriendUtils;
import pryaniki.util.string.PlayerInteractionHelper;
import pryaniki.util.timer.StopWatch;

public class ServerHelper
extends ModuleStructure {
    private final SelectSetting mode = new SelectSetting("Тип сервера", "Позволяет выбрать тип сервера").value("ReallyWorld", "HolyWorld", "FunTime").selected("FunTime");
    private final SelectSetting swapMode = new SelectSetting("Режим свапа", "Способ свапа предметов").value("Instant", "Legit").selected("Legit");
    private final ColorSetting boxFillColor = new ColorSetting("Цвет заливки", "Цвет заливки бокса").value(ColorUtil.getColor(130, 32, 16, 40)).visible(() -> this.mode.isSelected("FunTime"));
    private final ColorSetting boxLineColor = new ColorSetting("Цвет линий", "Цвет линий бокса").value(ColorUtil.getColor(130, 32, 16, 255)).visible(() -> this.mode.isSelected("FunTime"));
    private final List<KeyBind> keyBindings = new ArrayList<KeyBind>();
    private final List<String> potionQueue = new ArrayList<String>();
    private final StopWatch potionTimer = new StopWatch();
    private final Map<String, ItemInfo> itemConfig = new HashMap<String, ItemInfo>();
    private final Map<String, Boolean> lastKeyStates = new HashMap<String, Boolean>();
    private final Map<String, Boolean> keyPressedThisTick = new HashMap<String, Boolean>();
    private int originalSlot = -1;
    private int targetSlot = -1;
    private ActionState actionState = ActionState.IDLE;
    private long actionTimer = 0L;
    private String pendingItemKey = null;
    private long stopMovementUntil = 0L;
    private boolean keysOverridden = false;
    private boolean wasForwardPressed;
    private boolean wasBackPressed;
    private boolean wasLeftPressed;
    private boolean wasRightPressed;
    private int originalSourceSlot = -1;
    private final MovementController movement = new MovementController();

    public ServerHelper() {
        super("Server Assist", "Помощник для серверов", ModuleCategory.MISC);
        this.initialize();
    }

    public void initialize() {
        this.settings(this.mode, this.swapMode, this.boxFillColor, this.boxLineColor);
        this.keyBindings.add(new KeyBind(Items.FIREWORK_STAR, new BindSetting("Анти полет", "Клавиша анти полета").visible(() -> this.mode.isSelected("ReallyWorld")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.FLOWER_BANNER_PATTERN, new BindSetting("Свиток опыта", "Клавиша свитка опыта").visible(() -> this.mode.isSelected("ReallyWorld")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.PRISMARINE_SHARD, new BindSetting("Взрывная трапка", "Клавиша взрывной трапки").visible(() -> this.mode.isSelected("HolyWorld")), 5.0f));
        this.keyBindings.add(new KeyBind(Items.POPPED_CHORUS_FRUIT, new BindSetting("Обычная трапка", "Клавиша обычной трапки").visible(() -> this.mode.isSelected("HolyWorld")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.NETHER_STAR, new BindSetting("Стан", "Клавиша стана").visible(() -> this.mode.isSelected("HolyWorld")), 30.0f));
        this.keyBindings.add(new KeyBind(Items.FIRE_CHARGE, new BindSetting("Взрывная штучка", "Клавиша взрывной штучки").visible(() -> this.mode.isSelected("HolyWorld")), 5.0f));
        this.keyBindings.add(new KeyBind(Items.SNOWBALL, new BindSetting("Снежок заморозка", "Клавиша снежка").visible(() -> this.mode.isSelected("HolyWorld") || this.mode.isSelected("FunTime")), 7.0f));
        this.keyBindings.add(new KeyBind(Items.PHANTOM_MEMBRANE, new BindSetting("Божья аура", "Клавиша божьей ауры").visible(() -> this.mode.isSelected("FunTime")), 2.0f));
        this.keyBindings.add(new KeyBind(Items.NETHERITE_SCRAP, new BindSetting("Трапка", "Клавиша трапки").visible(() -> this.mode.isSelected("FunTime")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.DRIED_KELP, new BindSetting("Пласт", "Клавиша пласта").visible(() -> this.mode.isSelected("FunTime")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.SUGAR, new BindSetting("Явная пыль", "Клавиша явной пыли").visible(() -> this.mode.isSelected("FunTime")), 10.0f));
        this.keyBindings.add(new KeyBind(Items.FIRE_CHARGE, new BindSetting("Огненный смерч", "Клавиша огненного смерча").visible(() -> this.mode.isSelected("FunTime")), 10.0f));
        this.keyBindings.add(new KeyBind(Items.ENDER_EYE, new BindSetting("Дезориентация", "Клавиша дезориентации").visible(() -> this.mode.isSelected("FunTime")), 10.0f));
        this.keyBindings.add(new KeyBind(Items.JACK_O_LANTERN, new BindSetting("Светильник Джека", "Клавиша светильника Джека").visible(() -> this.mode.isSelected("HolyWorld")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.EXPERIENCE_BOTTLE, new BindSetting("Пузырь опыта", "Клавиша пузыря опыта").visible(() -> this.mode.isSelected("HolyWorld")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.PINK_SHULKER_BOX, new BindSetting("Рюкзак 1 уровня", "Клавиша рюкзака 1 уровня").visible(() -> this.mode.isSelected("HolyWorld")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.BLUE_SHULKER_BOX, new BindSetting("Рюкзак 2 уровня", "Клавиша рюкзака 2 уровня").visible(() -> this.mode.isSelected("HolyWorld")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.RED_SHULKER_BOX, new BindSetting("Рюкзак 3 уровня", "Клавиша рюкзака 3 уровня").visible(() -> this.mode.isSelected("HolyWorld")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.PINK_SHULKER_BOX, new BindSetting("Рюкзак 4 уровня", "Клавиша рюкзака 4 уровня").visible(() -> this.mode.isSelected("HolyWorld")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.SPLASH_POTION, new BindSetting("Хлопушка", "Клавиша хлопушки").visible(() -> this.mode.isSelected("FunTime")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.SPLASH_POTION, new BindSetting("Святая вода", "Клавиша святой воды").visible(() -> this.mode.isSelected("FunTime")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.SPLASH_POTION, new BindSetting("Зелье Гнева", "Клавиша зелья гнева").visible(() -> this.mode.isSelected("FunTime")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.SPLASH_POTION, new BindSetting("Зелье Палладина", "Клавиша зелья палладина").visible(() -> this.mode.isSelected("FunTime")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.SPLASH_POTION, new BindSetting("Зелье Ассасина", "Клавиша зелья ассасина").visible(() -> this.mode.isSelected("FunTime")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.SPLASH_POTION, new BindSetting("Зелье Радиации", "Клавиша зелья радиации").visible(() -> this.mode.isSelected("FunTime")), 0.0f));
        this.keyBindings.add(new KeyBind(Items.SPLASH_POTION, new BindSetting("Снотворное", "Клавиша снотворного").visible(() -> this.mode.isSelected("FunTime")), 0.0f));
        this.keyBindings.forEach(bind -> this.settings(bind.setting));
        this.itemConfig.put("sugar", new ItemInfo(List.of("световая вспышка", "радиус: 10 блоков", "свечение", "слепота"), "явная пыль", Items.SUGAR, "Явная пыль", true));
        this.itemConfig.put("disorientation", new ItemInfo(List.of("чем ближе цель, тем дольше длительность эффектов"), "дезориентация", Items.ENDER_EYE, "Дезориентация", true));
        this.itemConfig.put("trap", new ItemInfo(List.of("нерушимая клетка", "длительность: 15 секунд"), "трапка", Items.NETHERITE_SCRAP, "Трапка", true));
        this.itemConfig.put("plast", new ItemInfo(List.of("нерушимая стена", "вертикальный:", "горизонтальный:"), "пласт", Items.DRIED_KELP, "Пласт", true));
        this.itemConfig.put("fireSwirl", new ItemInfo(List.of("огненная волна", "радиус: 10 блоков", "поджог"), "огненный смерч", Items.FIRE_CHARGE, "Огненный смерч", true));
        this.itemConfig.put("snow", new ItemInfo(List.of("ледяная сфера", "радиус: 7 блоков", "заморозка", "слабость"), "снежок заморозка", Items.SNOWBALL, "Снежок заморозка", true));
        this.itemConfig.put("bojaura", new ItemInfo(List.of("божественная аура", "радиус: 2 блока", "снятие всех эффектов", "невидимость"), "божья аура", Items.PHANTOM_MEMBRANE, "Божья аура", true));
        this.itemConfig.put("hlopushka", new ItemInfo(null, "хлопушка", Items.SPLASH_POTION, "Хлопушка", true, List.of(new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.SLOWNESS, 9), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.SPEED, 4), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.BLINDNESS, 9), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.GLOWING, 0))));
        this.itemConfig.put("holywater", new ItemInfo(null, "святая вода", Items.SPLASH_POTION, "Святая вода", true, List.of(new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.REGENERATION, 2), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.INVISIBILITY, 1), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.INSTANT_HEALTH, 1))));
        this.itemConfig.put("gnev", new ItemInfo(null, "зелье гнева", Items.SPLASH_POTION, "Зелье Гнева", true, List.of(new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.STRENGTH, 4), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.SLOWNESS, 3))));
        this.itemConfig.put("paladin", new ItemInfo(null, "зелье палладина", Items.SPLASH_POTION, "Зелье Палладина", true, List.of(new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.RESISTANCE, 0), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.FIRE_RESISTANCE, 0), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.INVISIBILITY, 0), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.HEALTH_BOOST, 2))));
        this.itemConfig.put("assassin", new ItemInfo(null, "зелье ассасина", Items.SPLASH_POTION, "Зелье Ассасина", true, List.of(new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.STRENGTH, 3), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.SPEED, 2), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.HASTE, 0), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.INSTANT_DAMAGE, 1))));
        this.itemConfig.put("radiation", new ItemInfo(null, "зелье радиации", Items.SPLASH_POTION, "Зелье Радиации", true, List.of(new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.POISON, 1), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.WITHER, 1), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.SLOWNESS, 2), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.HUNGER, 4), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.GLOWING, 0))));
        this.itemConfig.put("snotvornoe", new ItemInfo(null, "снотворное", Items.SPLASH_POTION, "Снотворное", true, List.of(new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.WEAKNESS, 1), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.MINING_FATIGUE, 1), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.WITHER, 2), new EffectRequirement((RegistryEntry<StatusEffect>)StatusEffects.BLINDNESS, 0))));
        this.itemConfig.put("antiflight", new ItemInfo("анти полет", Items.FIREWORK_STAR, "Анти полет"));
        this.itemConfig.put("expscroll", new ItemInfo("свиток опыта", Items.FLOWER_BANNER_PATTERN, "Свиток опыта"));
        this.itemConfig.put("dtrap", new ItemInfo("взрывная трапка", Items.PRISMARINE_SHARD, "Взрывная трапка"));
        this.itemConfig.put("trap_holy", new ItemInfo("трапка", Items.POPPED_CHORUS_FRUIT, "Обычная трапка"));
        this.itemConfig.put("stan", new ItemInfo("стан", Items.NETHER_STAR, "Стан"));
        this.itemConfig.put("ditem", new ItemInfo("взрывная", Items.FIRE_CHARGE, "Взрывная штучка"));
        this.itemConfig.put("tikva", new ItemInfo("светильник джека", Items.JACK_O_LANTERN, "Светильник Джека"));
        this.itemConfig.put("exp", new ItemInfo("пузырь опыта", Items.EXPERIENCE_BOTTLE, "Пузырь опыта"));
        this.itemConfig.put("shulker1", new ItemInfo("рюкзак (i уровень)", Items.PINK_SHULKER_BOX, "Рюкзак 1 уровня"));
        this.itemConfig.put("shulker2", new ItemInfo("рюкзак (ii уровень)", Items.BLUE_SHULKER_BOX, "Рюкзак 2 уровня"));
        this.itemConfig.put("shulker3", new ItemInfo("рюкзак (iii уровень)", Items.RED_SHULKER_BOX, "Рюкзак 3 уровня"));
        this.itemConfig.put("shulker4", new ItemInfo("рюкзак (iv уровень)", Items.PINK_SHULKER_BOX, "Рюкзак 4 уровня"));
        this.itemConfig.keySet().forEach(key -> {
            this.lastKeyStates.put((String)key, false);
            this.keyPressedThisTick.put((String)key, false);
        });
    }

    @Override
    public void activate() {
        this.potionQueue.clear();
        this.potionTimer.reset();
        this.lastKeyStates.replaceAll((k, v) -> false);
        this.keyPressedThisTick.replaceAll((k, v) -> false);
        this.actionState = ActionState.IDLE;
        this.originalSlot = -1;
        this.targetSlot = -1;
        this.originalSourceSlot = -1;
        this.pendingItemKey = null;
        this.stopMovementUntil = 0L;
        this.keysOverridden = false;
    }

    @Override
    public void deactivate() {
        this.lastKeyStates.replaceAll((k, v) -> false);
        this.keyPressedThisTick.replaceAll((k, v) -> false);
        this.potionQueue.clear();
        this.potionTimer.reset();
        this.actionState = ActionState.IDLE;
        this.originalSlot = -1;
        this.targetSlot = -1;
        this.originalSourceSlot = -1;
        this.pendingItemKey = null;
        this.stopMovementUntil = 0L;
        if (this.keysOverridden) {
            ServerHelper.mc.options.forwardKey.setPressed(false);
            ServerHelper.mc.options.backKey.setPressed(false);
            ServerHelper.mc.options.leftKey.setPressed(false);
            ServerHelper.mc.options.rightKey.setPressed(false);
        }
        this.keysOverridden = false;
        this.movement.reset();
    }

    private SwapSettings buildSettings() {
        return switch (this.swapMode.getSelected()) {
            case "Instant" -> SwapSettings.instant();
            default -> SwapSettings.legit();
        };
    }

    private boolean isKeyPressed(int keyCode) {
        if (keyCode == -1) {
            return false;
        }
        long handle = mc.getWindow().getHandle();
        if (keyCode >= 0 && keyCode <= 7) {
            return GLFW.glfwGetMouseButton((long)handle, (int)keyCode) == 1;
        }
        return GLFW.glfwGetKey((long)handle, (int)keyCode) == 1;
    }

    private void blockMovement() {
        ServerHelper.mc.options.forwardKey.setPressed(false);
        ServerHelper.mc.options.backKey.setPressed(false);
        ServerHelper.mc.options.leftKey.setPressed(false);
        ServerHelper.mc.options.rightKey.setPressed(false);
        if (ServerHelper.mc.player != null && ServerHelper.mc.player.isSprinting()) {
            ServerHelper.mc.player.setSprinting(false);
        }
    }

    @EventHandler
    public void onRotationUpdate(RotationUpdateEvent e) {
        boolean noMoveOrAction;
        if (ServerHelper.mc.currentScreen != null) {
            return;
        }
        boolean bl = noMoveOrAction = System.currentTimeMillis() < this.stopMovementUntil || this.actionState != ActionState.IDLE && this.actionState != ActionState.SPEEDING_UP;
        if (noMoveOrAction) {
            this.blockMovement();
        }
        this.processKeyBindings();
        if (this.actionState != ActionState.IDLE) {
            this.processItemAction();
        }
        this.processItemQueue();
    }

    private void processKeyBindings() {
        for (KeyBind bind : this.keyBindings) {
            Slot slot;
            ItemInfo info;
            String key = this.getKeyFromBinding(bind.setting.getName());
            if (key == null || !bind.setting.getVisible().get().booleanValue()) continue;
            boolean currentKey = this.isKeyPressed(bind.setting.getKey());
            boolean wasPressedLastTick = this.lastKeyStates.getOrDefault(key, false);
            if (!currentKey && wasPressedLastTick && (info = this.itemConfig.get(key)) != null && (slot = this.findSlotByItem(info)) != null) {
                ItemStack stack = slot.getStack();
                if (!ServerHelper.mc.player.getItemCooldownManager().isCoolingDown(stack) && !this.potionQueue.contains(key)) {
                    this.potionQueue.add(key);
                }
            }
            this.lastKeyStates.put(key, currentKey);
            this.keyPressedThisTick.put(key, currentKey);
        }
    }

    private void processItemQueue() {
        String potionKey;
        ItemInfo info;
        if (this.actionState == ActionState.IDLE && !this.potionQueue.isEmpty() && this.potionTimer.finished(150.0) && (info = this.itemConfig.get(potionKey = this.potionQueue.remove(0))) != null) {
            Slot slot = this.findSlotByItem(info);
            if (slot != null) {
                ItemStack stack = slot.getStack();
                if (!ServerHelper.mc.player.getItemCooldownManager().isCoolingDown(stack)) {
                    this.startItemUse(slot, info);
                }
            }
            this.potionTimer.reset();
        }
    }

    private void startItemUse(Slot slot, ItemInfo info) {
        this.originalSlot = ServerHelper.mc.player.getInventory().getSelectedSlot();
        this.originalSourceSlot = slot.id;
        this.targetSlot = slot.id;
        this.pendingItemKey = info.displayName;
        boolean needsSwap = !(slot.id >= 0 && slot.id < 9 || slot.id >= 36 && slot.id < 45);
        long handle = mc.getWindow().getHandle();
        this.wasForwardPressed = GLFW.glfwGetKey((long)handle, (int)ServerHelper.mc.options.forwardKey.getDefaultKey().getCode()) == 1;
        this.wasBackPressed = GLFW.glfwGetKey((long)handle, (int)ServerHelper.mc.options.backKey.getDefaultKey().getCode()) == 1;
        this.wasLeftPressed = GLFW.glfwGetKey((long)handle, (int)ServerHelper.mc.options.leftKey.getDefaultKey().getCode()) == 1;
        this.wasRightPressed = GLFW.glfwGetKey((long)handle, (int)ServerHelper.mc.options.rightKey.getDefaultKey().getCode()) == 1;
        SwapSettings settings = this.buildSettings();
        if (needsSwap && settings.shouldStopMovement()) {
            this.actionState = ActionState.SLOWING_DOWN;
            this.actionTimer = System.currentTimeMillis();
            this.stopMovementUntil = System.currentTimeMillis() + (long)settings.randomWaitStopDelay();
            this.keysOverridden = true;
            this.movement.saveState();
            this.movement.block();
        } else {
            this.actionState = ActionState.SWAP_TO_ITEM;
            this.actionTimer = System.currentTimeMillis();
            this.stopMovementUntil = System.currentTimeMillis() + 95L;
            this.keysOverridden = true;
            this.blockMovement();
        }
    }

    private void processItemAction() {
        long currentTime = System.currentTimeMillis();
        long elapsed = currentTime - this.actionTimer;
        SwapSettings settings = this.buildSettings();
        switch (this.actionState.ordinal()) {
            case 1: {
                this.blockMovement();
                if (elapsed <= (long)settings.randomPreStopDelay()) break;
                this.actionState = ActionState.WAITING_STOP;
                break;
            }
            case 2: {
                this.blockMovement();
                double velocityX = Math.abs(ServerHelper.mc.player.getVelocity().x);
                double velocityZ = Math.abs(ServerHelper.mc.player.getVelocity().z);
                if (!(velocityX < settings.getVelocityThreshold() && velocityZ < settings.getVelocityThreshold()) && elapsed <= (long)settings.randomWaitStopDelay()) break;
                this.actionState = ActionState.SWAP_TO_ITEM;
                this.actionTimer = currentTime;
                break;
            }
            case 3: {
                if (elapsed <= (long)settings.randomPreSwapDelay()) break;
                this.performSwapToItem();
                this.actionState = ActionState.USE_ITEM;
                this.actionTimer = currentTime;
                break;
            }
            case 4: {
                if (elapsed <= 40L) break;
                this.performUseItem();
                this.actionState = ActionState.SWAP_BACK;
                this.actionTimer = currentTime;
                break;
            }
            case 5: {
                if (elapsed <= (long)settings.randomPostSwapDelay()) break;
                this.performSwapBack();
                this.restoreKeyStates();
                this.actionState = ActionState.SPEEDING_UP;
                this.actionTimer = currentTime;
                break;
            }
            case 6: {
                if (elapsed <= (long)settings.randomResumeDelay()) break;
                this.actionState = ActionState.IDLE;
                this.originalSlot = -1;
                this.targetSlot = -1;
                this.originalSourceSlot = -1;
                this.pendingItemKey = null;
            }
        }
    }

    private void performSwapToItem() {
        if (this.targetSlot >= 0 && this.targetSlot < 9) {
            ServerHelper.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(this.targetSlot));
            ServerHelper.mc.player.getInventory().setSelectedSlot(this.targetSlot);
        } else if (this.targetSlot >= 36 && this.targetSlot < 45) {
            int hotbarSlot = this.targetSlot - 36;
            ServerHelper.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(hotbarSlot));
            ServerHelper.mc.player.getInventory().setSelectedSlot(hotbarSlot);
            this.targetSlot = hotbarSlot;
        } else {
            int swapSlot = 8;
            InventoryUtils.click(this.targetSlot, swapSlot, SlotActionType.SWAP);
            this.targetSlot = swapSlot;
            ServerHelper.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(swapSlot));
            ServerHelper.mc.player.getInventory().setSelectedSlot(swapSlot);
        }
    }

    private void performUseItem() {
        Turns angle = MathAngle.cameraAngle();
        ServerHelper.mc.player.networkHandler.sendPacket((Packet)new PlayerInteractItemC2SPacket(Hand.MAIN_HAND, 0, angle.getYaw(), angle.getPitch()));
        ServerHelper.mc.player.swingHand(Hand.MAIN_HAND);
    }

    private void performSwapBack() {
        boolean wasFromInventory;
        boolean bl = wasFromInventory = !(this.originalSourceSlot >= 0 && this.originalSourceSlot < 9 || this.originalSourceSlot >= 36 && this.originalSourceSlot < 45);
        if (wasFromInventory) {
            if (this.targetSlot >= 0 && this.targetSlot < 9) {
                InventoryUtils.click(this.originalSourceSlot, this.targetSlot, SlotActionType.SWAP);
            }
        } else if (this.originalSourceSlot >= 36 && this.originalSourceSlot < 45) {
            int hotbarSlot = this.originalSourceSlot - 36;
            if (this.targetSlot != hotbarSlot) {
                ServerHelper.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(hotbarSlot));
                ServerHelper.mc.player.getInventory().setSelectedSlot(hotbarSlot);
            }
        } else if (this.originalSourceSlot >= 0 && this.originalSourceSlot < 9 && this.targetSlot != this.originalSourceSlot) {
            ServerHelper.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(this.originalSourceSlot));
            ServerHelper.mc.player.getInventory().setSelectedSlot(this.originalSourceSlot);
        }
        if (ServerHelper.mc.player.getInventory().getSelectedSlot() != this.originalSlot) {
            ServerHelper.mc.player.networkHandler.sendPacket((Packet)new UpdateSelectedSlotC2SPacket(this.originalSlot));
            ServerHelper.mc.player.getInventory().setSelectedSlot(this.originalSlot);
        }
    }

    private void restoreKeyStates() {
        if (!this.keysOverridden) {
            return;
        }
        ServerHelper.mc.options.forwardKey.setPressed(this.wasForwardPressed);
        ServerHelper.mc.options.backKey.setPressed(this.wasBackPressed);
        ServerHelper.mc.options.leftKey.setPressed(this.wasLeftPressed);
        ServerHelper.mc.options.rightKey.setPressed(this.wasRightPressed);
        this.keysOverridden = false;
        this.movement.reset();
    }

    @EventHandler
    public void onWorldRender(WorldRenderEvent e) {
        this.keyBindings.stream().filter(bind -> PlayerInteractionHelper.isKey(bind.setting) && this.findSlotByBinding((KeyBind)bind) != null).forEach(bind -> {
            BlockPos playerPos = ServerHelper.mc.player.getBlockPos();
            Vec3d smooth = MathUtils.interpolate(Vec3d.of((Vec3i)BlockPos.ofFloored((double)ServerHelper.mc.player.lastX, (double)ServerHelper.mc.player.lastY, (double)ServerHelper.mc.player.lastZ)), Vec3d.of((Vec3i)playerPos)).subtract(Vec3d.of((Vec3i)playerPos));
            int lineColor = this.mode.isSelected("FunTime") ? this.boxLineColor.getColor() : this.getDefaultLineColor();
            int fillColor = this.mode.isSelected("FunTime") ? this.boxFillColor.getColor() : this.getDefaultFillColor();
            switch (bind.setting.getName()) {
                case "Трапка": 
                case "Обычная трапка": {
                    this.drawItemCube(playerPos, smooth, 1.99f, lineColor, fillColor);
                    break;
                }
                case "Дезориентация": 
                case "Огненный смерч": 
                case "Явная пыль": {
                    Render3D.drawRadiusCircle(MathUtils.interpolate((Entity)ServerHelper.mc.player), bind.distance, this.validDistance(bind.distance) ? ColorUtil.getFriendColor() : lineColor);
                    break;
                }
                case "Взрывная штучка": {
                    Render3D.drawRadiusCircle(MathUtils.interpolate((Entity)ServerHelper.mc.player), 5.0f, this.validDistance(5.0f) ? ColorUtil.getFriendColor() : lineColor);
                    break;
                }
                case "Пласт": {
                    Render3D.drawPlastShape(playerPos, smooth, lineColor, fillColor);
                    break;
                }
                case "Взрывная трапка": {
                    this.drawItemCube(playerPos, smooth, 3.99f, lineColor, fillColor);
                    break;
                }
                case "Стан": {
                    this.drawItemCube(playerPos, smooth, 15.01f, lineColor, fillColor);
                    break;
                }
                case "Снежок заморозка": {
                    Render3D.drawRadiusCircle(MathUtils.interpolate((Entity)ServerHelper.mc.player), 7.0f, this.validDistance(7.0f) ? ColorUtil.getFriendColor() : lineColor);
                    break;
                }
                case "Божья аура": {
                    Render3D.drawRadiusCircle(MathUtils.interpolate((Entity)ServerHelper.mc.player), 2.0f, this.validDistance(2.0f) ? ColorUtil.getFriendColor() : lineColor);
                }
            }
        });
    }

    private int getDefaultLineColor() {
        return -8249328;
    }

    private int getDefaultFillColor() {
        return 679616528;
    }

    private void drawItemCube(BlockPos playerPos, Vec3d smooth, float size, int lineColor, int fillColor) {
        Box box = new Box(playerPos.up()).offset(smooth).expand((double)size);
        boolean inBox = ServerHelper.mc.world.getPlayers().stream().anyMatch(player -> player != ServerHelper.mc.player && box.intersects(player.getBoundingBox()) && !FriendUtils.isFriend((Entity)player));
        if (inBox) {
            Render3D.drawBoxWithCrossFull(box, ColorUtil.getFriendColor(), ColorUtil.multAlpha(ColorUtil.getFriendColor(), 0.15f), 2.0f);
        } else {
            Render3D.drawBoxWithCrossFull(box, lineColor, fillColor, 2.0f);
        }
    }

    private List<String> getLore(ItemStack stack) {
        ArrayList<String> lore = new ArrayList<String>();
        if (stack == null || stack.isEmpty()) {
            return lore;
        }
        try {
            LoreComponent loreComponent = (LoreComponent)stack.get(DataComponentTypes.LORE);
            if (loreComponent != null) {
                for (Text text : loreComponent.lines()) {
                    String line = this.getCleanName(text);
                    if (line.isEmpty()) continue;
                    lore.add(line);
                }
            }
        }
        catch (Exception exception) {
            
        }
        return lore;
    }

    private boolean matchesLore(ItemStack stack, List<String> keywords) {
        if (keywords == null || keywords.isEmpty()) {
            return false;
        }
        List<String> lore = this.getLore(stack);
        if (lore.isEmpty()) {
            return false;
        }
        String fullLore = String.join((CharSequence)" ", lore).toLowerCase();
        int matchCount = 0;
        for (String keyword : keywords) {
            if (!fullLore.contains(keyword.toLowerCase())) continue;
            ++matchCount;
        }
        return matchCount >= Math.min(2, keywords.size());
    }

    private Map<RegistryEntry<StatusEffect>, Integer> getPotionEffects(ItemStack stack) {
        HashMap<RegistryEntry<StatusEffect>, Integer> effects = new HashMap<RegistryEntry<StatusEffect>, Integer>();
        if (stack == null || stack.isEmpty()) {
            return effects;
        }
        PotionContentsComponent potionContents = (PotionContentsComponent)stack.get(DataComponentTypes.POTION_CONTENTS);
        if (potionContents == null) {
            return effects;
        }
        for (StatusEffectInstance effect : potionContents.customEffects()) {
            effects.put((RegistryEntry<StatusEffect>)effect.getEffectType(), effect.getAmplifier());
        }
        return effects;
    }

    private boolean matchesPotionEffects(ItemStack stack, List<EffectRequirement> requirements) {
        if (requirements == null || requirements.isEmpty()) {
            return false;
        }
        if (stack.getItem() != Items.SPLASH_POTION && stack.getItem() != Items.LINGERING_POTION) {
            return false;
        }
        Map<RegistryEntry<StatusEffect>, Integer> effects = this.getPotionEffects(stack);
        if (effects.isEmpty()) {
            return false;
        }
        int matchCount = 0;
        for (EffectRequirement req : requirements) {
            Integer amplifier = effects.get(req.effect);
            if (amplifier == null || amplifier < req.minAmplifier) continue;
            ++matchCount;
        }
        return matchCount >= Math.min(2, requirements.size());
    }

    private Slot findSlotByItem(ItemInfo info) {
        if (this.mode.isSelected("FunTime") && info.funTimeOnly) {
            Slot loreMatch;
            Slot effectMatch;
            if (info.effectRequirements != null && !info.effectRequirements.isEmpty() && (effectMatch = InventoryUtils.findSlot(s -> {
                ItemStack stack = s.getStack();
                if (stack.isEmpty() || !stack.getItem().equals(info.item)) {
                    return false;
                }
                return this.matchesPotionEffects(stack, info.effectRequirements);
            })) != null) {
                return effectMatch;
            }
            if (info.loreKeywords != null && !info.loreKeywords.isEmpty() && (loreMatch = InventoryUtils.findSlot(s -> {
                ItemStack stack = s.getStack();
                if (stack.isEmpty() || !stack.getItem().equals(info.item)) {
                    return false;
                }
                return this.matchesLore(stack, info.loreKeywords);
            })) != null) {
                return loreMatch;
            }
            if (info.nameFallback != null && !info.nameFallback.isEmpty()) {
                return InventoryUtils.findSlot(s -> {
                    ItemStack stack = s.getStack();
                    if (stack.isEmpty() || !stack.getItem().equals(info.item)) {
                        return false;
                    }
                    List<String> lore = this.getLore(stack);
                    if (!lore.isEmpty()) {
                        String fullLore = String.join((CharSequence)" ", lore).toLowerCase();
                        return fullLore.contains(info.nameFallback.toLowerCase());
                    }
                    return this.getCleanName(stack.getName()).contains(info.nameFallback.toLowerCase());
                });
            }
            return null;
        }
        if (info.nameFallback != null && !info.nameFallback.isEmpty()) {
            return InventoryUtils.findSlot(s -> {
                ItemStack stack = s.getStack();
                if (stack.isEmpty() || !stack.getItem().equals(info.item)) {
                    return false;
                }
                return this.getCleanName(stack.getName()).contains(info.nameFallback.toLowerCase());
            });
        }
        return null;
    }

    private Slot findSlotByBinding(KeyBind bind) {
        ItemInfo info;
        String key = this.getKeyFromBinding(bind.setting.getName());
        if (key != null && (info = this.itemConfig.get(key)) != null) {
            return this.findSlotByItem(info);
        }
        return InventoryUtils.findSlot(s -> s.getStack().getItem().equals(bind.item));
    }

    private String getCleanName(Text name) {
        return name.getString().toLowerCase().replaceAll("§[0-9a-fk-or]", "");
    }

    private String getKeyFromBinding(String bindingName) {
        return switch (bindingName) {
            case "Анти полет" -> "antiflight";
            case "Свиток опыта" -> "expscroll";
            case "Взрывная трапка" -> "dtrap";
            case "Обычная трапка" -> "trap_holy";
            case "Стан" -> "stan";
            case "Взрывная штучка" -> "ditem";
            case "Снежок заморозка" -> "snow";
            case "Божья аура" -> "bojaura";
            case "Трапка" -> "trap";
            case "Пласт" -> "plast";
            case "Явная пыль" -> "sugar";
            case "Огненный смерч" -> "fireSwirl";
            case "Дезориентация" -> "disorientation";
            case "Светильник Джека" -> "tikva";
            case "Пузырь опыта" -> "exp";
            case "Рюкзак 1 уровня" -> "shulker1";
            case "Рюкзак 2 уровня" -> "shulker2";
            case "Рюкзак 3 уровня" -> "shulker3";
            case "Рюкзак 4 уровня" -> "shulker4";
            case "Хлопушка" -> "hlopushka";
            case "Святая вода" -> "holywater";
            case "Зелье Гнева" -> "gnev";
            case "Зелье Палладина" -> "paladin";
            case "Зелье Ассасина" -> "assassin";
            case "Зелье Радиации" -> "radiation";
            case "Снотворное" -> "snotvornoe";
            default -> null;
        };
    }

    private boolean validDistance(float dist) {
        return dist == 0.0f || ServerHelper.mc.world.getPlayers().stream().anyMatch(p -> p != ServerHelper.mc.player && !FriendUtils.isFriend((Entity)p) && ServerHelper.mc.player.distanceTo((Entity)p) <= dist);
    }

    public BindSetting getSetting(String name) {
        return this.keyBindings.stream().filter(bind -> bind.setting().getName().equals(name)).map(KeyBind::setting).findFirst().orElse(null);
    }

    public SelectSetting getMode() {
        return this.mode;
    }

    public SelectSetting getSwapMode() {
        return this.swapMode;
    }

    public ColorSetting getBoxFillColor() {
        return this.boxFillColor;
    }

    public ColorSetting getBoxLineColor() {
        return this.boxLineColor;
    }

    public List<KeyBind> getKeyBindings() {
        return this.keyBindings;
    }

    public List<String> getPotionQueue() {
        return this.potionQueue;
    }

    public StopWatch getPotionTimer() {
        return this.potionTimer;
    }

    public Map<String, ItemInfo> getItemConfig() {
        return this.itemConfig;
    }

    public Map<String, Boolean> getLastKeyStates() {
        return this.lastKeyStates;
    }

    public Map<String, Boolean> getKeyPressedThisTick() {
        return this.keyPressedThisTick;
    }

    public int getOriginalSlot() {
        return this.originalSlot;
    }

    public int getTargetSlot() {
        return this.targetSlot;
    }

    public ActionState getActionState() {
        return this.actionState;
    }

    public long getActionTimer() {
        return this.actionTimer;
    }

    public String getPendingItemKey() {
        return this.pendingItemKey;
    }

    public long getStopMovementUntil() {
        return this.stopMovementUntil;
    }

    public boolean isKeysOverridden() {
        return this.keysOverridden;
    }

    public boolean isWasForwardPressed() {
        return this.wasForwardPressed;
    }

    public boolean isWasBackPressed() {
        return this.wasBackPressed;
    }

    public boolean isWasLeftPressed() {
        return this.wasLeftPressed;
    }

    public boolean isWasRightPressed() {
        return this.wasRightPressed;
    }

    public int getOriginalSourceSlot() {
        return this.originalSourceSlot;
    }

    public MovementController getMovement() {
        return this.movement;
    }

    private static enum ActionState {
        IDLE,
        SLOWING_DOWN,
        WAITING_STOP,
        SWAP_TO_ITEM,
        USE_ITEM,
        SWAP_BACK,
        SPEEDING_UP;

    }

    public record KeyBind(Item item, BindSetting setting, float distance) {
    }

    private static class ItemInfo {
        List<String> loreKeywords;
        String nameFallback;
        Item item;
        String displayName;
        boolean funTimeOnly;
        List<EffectRequirement> effectRequirements;

        ItemInfo(List<String> loreKeywords, String nameFallback, Item item, String displayName, boolean funTimeOnly) {
            this.loreKeywords = loreKeywords;
            this.nameFallback = nameFallback;
            this.item = item;
            this.displayName = displayName;
            this.funTimeOnly = funTimeOnly;
            this.effectRequirements = null;
        }

        ItemInfo(List<String> loreKeywords, String nameFallback, Item item, String displayName, boolean funTimeOnly, List<EffectRequirement> effectRequirements) {
            this.loreKeywords = loreKeywords;
            this.nameFallback = nameFallback;
            this.item = item;
            this.displayName = displayName;
            this.funTimeOnly = funTimeOnly;
            this.effectRequirements = effectRequirements;
        }

        ItemInfo(String nameFallback, Item item, String displayName) {
            this.loreKeywords = null;
            this.nameFallback = nameFallback;
            this.item = item;
            this.displayName = displayName;
            this.funTimeOnly = false;
            this.effectRequirements = null;
        }
    }

    private static class EffectRequirement {
        RegistryEntry<StatusEffect> effect;
        int minAmplifier;

        EffectRequirement(RegistryEntry<StatusEffect> effect, int minAmplifier) {
            this.effect = effect;
            this.minAmplifier = minAmplifier;
        }
    }
}


