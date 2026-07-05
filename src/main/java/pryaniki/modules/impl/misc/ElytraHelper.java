package pryaniki.modules.impl.misc;

import pryaniki.events.api.types.Priority;
import pryaniki.events.impl.KeyEvent;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.impl.combat.Aura;
import pryaniki.modules.impl.movement.AutoSprint;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.string.chat.ChatMessage;
import pryaniki.events.api.EventHandler;
import pryaniki.util.string.PlayerInteractionHelper;
import pryaniki.util.inventory.InventoryUtils;
import pryaniki.util.inventory.MovementController;
import pryaniki.util.inventory.script.Script;
import pryaniki.util.network.NetworkUtility;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.PlayerInput;

import java.util.List;
import java.util.Objects;

@FieldDefaults(level = AccessLevel.PRIVATE)
public class ElytraHelper extends ModuleStructure {

    final SelectSetting modeSetting = new SelectSetting("Режим", "Режим свапа и использования фейрверков").value("Default", "Legit")
            .selected("Default");
    final BindSetting elytraSetting = new BindSetting("Бинд свапа", "Клавиша свапа элитры");
    final  BindSetting fireworkSetting = new BindSetting("Бинд фейрверка", "Клавиша использования фейрверка");
    final BooleanSetting startSetting = new BooleanSetting("Быстрый старт",
            "После надевание элитры использует фейрверк").setValue(false);
    final BooleanSetting recast = new BooleanSetting("Авто взлёт", "Автоматически глайдит на элитре")
            .setValue(false);
    final BooleanSetting autoFireworkSetting = new BooleanSetting("Авто фейрверк",
            "Автоматом использует фейрверк каждые N секунд").setValue(false);
    final SliderSettings fireworkDelay = new SliderSettings("Задержка авто фейрверка", "Задержка между автоматическим использованием фейрверкае")
            .setValue(500F).range(10F, 1500F)
            .visible(() -> autoFireworkSetting.isValue());

    final Script script = new Script();

    enum ElytraPhase {
        READY, SLOWING_DOWN, SWAP, SPEEDING_UP, FINISHED
    }

    ElytraPhase elytraPhase = ElytraPhase.READY;
    long actionStartTime = 0L;
    Slot targetSlot = null;
    boolean wasForwardPressed, wasBackPressed, wasLeftPressed, wasRightPressed, wasJumpPressed;
    boolean keysOverridden = false;

    enum FireworkPhase {
        READY, START, SWAP_TO_HOTBAR, USE_FIREWORK, SWAP_BACK_TO_INV, FINISH
    }

    enum RecastPhase {
        READY, ARMED
    }

    final MovementController fireworkMovement = new MovementController();
    final MovementController swapMovement = new MovementController();
    FireworkPhase fireworkPhase = FireworkPhase.READY;
    RecastPhase recastPhase = RecastPhase.READY;
    int fireworkSlot = -1;
    int savedHotbarSlot = -1;
    int originalHotbarSlot = -1;
    boolean fireworkWasSprinting = false;
    boolean fireworkControlApplied = false;
    boolean swapControlApplied = false;
    long lastAutoFireworkTime = 0L;

    public ElytraHelper() {
        super("ElytraHelper", "Elytra Helper", ModuleCategory.MISC);
        settings(modeSetting, elytraSetting, fireworkSetting, startSetting, recast, autoFireworkSetting, fireworkDelay);
    }

    @EventHandler(Priority.HIGH)
    public void onInput(InputEvent e) {
        if (mc.player == null)
            return;

        if (fireworkControlApplied && fireworkPhase != FireworkPhase.READY) {
            e.inputNone();
            mc.player.setSprinting(false);
            return;
        }

        if (mc.player.getEquippedStack(EquipmentSlot.CHEST).getItem().equals(Items.ELYTRA) && recast.isValue()) {
            if (mc.player.isOnGround()) {
                e.setJumping(true);
                recastPhase = RecastPhase.ARMED;
            } else if (!mc.player.isGliding()) {
                if (recastPhase == RecastPhase.ARMED) {
                    boolean forward = e.getInput().forward();
                    boolean backward = e.getInput().backward();
                    boolean left = e.getInput().left();
                    boolean right = e.getInput().right();
                    boolean sneak = e.getInput().sneak();
                    boolean sprint = e.getInput().sprint();

                    NetworkUtility.sendInputPacket(forward, backward, left, right, false, sneak, sprint);
                    PlayerInteractionHelper.startFallFlying();
                    NetworkUtility.sendInputPacket(forward, backward, left, right, true, sneak, sprint);

                    e.setJumping(true);
                    recastPhase = RecastPhase.READY;
                } else {
                    boolean forward = e.getInput().forward();
                    boolean backward = e.getInput().backward();
                    boolean left = e.getInput().left();
                    boolean right = e.getInput().right();
                    boolean sneak = e.getInput().sneak();
                    boolean sprint = e.getInput().sprint();

                    NetworkUtility.sendInputPacket(forward, backward, left, right, false, sneak, sprint);
                    e.setJumping(true);
                    PlayerInteractionHelper.startFallFlying();
                    NetworkUtility.sendInputPacket(forward, backward, left, right, true, sneak, sprint);
                }
            } else {
                recastPhase = RecastPhase.READY;
            }
        } else {
            recastPhase = RecastPhase.READY;
        }
    }

    @EventHandler
    public void onKey(KeyEvent e) {
        if (e.isKeyDown(elytraSetting.getKey())) {
            if (modeSetting.getSelected().equals("Default")) {
                if (script.isFinished()) {
                    executeDefaultSwap();
                }
            } else if (modeSetting.getSelected().equals("Legit") && elytraPhase == ElytraPhase.READY) {
                startLegitSwap();
            }
        } else if (e.isKeyDown(fireworkSetting.getKey()) && mc.player != null && mc.player.isGliding()
                && fireworkPhase == FireworkPhase.READY && elytraPhase == ElytraPhase.READY) {
            fireworkPhase = FireworkPhase.START;
        }
    }

    @EventHandler
    public void onTick(TickEvent e) {
        script.update();

        if (elytraPhase != ElytraPhase.READY) {
            processLegitSwap();
        }

        if (fireworkPhase != FireworkPhase.READY) {
            if (modeSetting.getSelected().equals("Default")) {
                processDefaultFireworkUsage();
            } else {
                processLegitFireworkUsage();
            }
        }

        if (autoFireworkSetting.isValue() && mc.player != null && mc.player.isGliding()) {
            long now = System.currentTimeMillis();
            if (now - lastAutoFireworkTime >= (long) fireworkDelay.getValue()) {
                if (fireworkPhase == FireworkPhase.READY && elytraPhase == ElytraPhase.READY) {
                    if (modeSetting.getSelected().equals("Default")) {
                        int hotbarSlot = InventoryUtils.findItemInHotbar(Items.FIREWORK_ROCKET);
                        if (hotbarSlot != -1) {
                            InventoryUtils.silentUseItem(Items.FIREWORK_ROCKET);
                            lastAutoFireworkTime = now;
                        } else {
                            int invSlot = InventoryUtils.findItemInInventory(Items.FIREWORK_ROCKET);
                            if (invSlot != -1) {
                                int screenSlot = InventoryUtils.wrapSlot(invSlot);
                                int currentHotbarSlot = mc.player.getInventory().getSelectedSlot();
                                swapUseSwapFirework(screenSlot, currentHotbarSlot);
                                lastAutoFireworkTime = now;
                            }
                        }
                    } else {
                        fireworkPhase = FireworkPhase.START;
                        lastAutoFireworkTime = now;
                    }
                }
            }
        }
    }

    private void processDefaultFireworkUsage() {
        if (mc.player == null) {
            resetFireworkState();
            return;
        }

        int hotbarSlot = InventoryUtils.findItemInHotbar(Items.FIREWORK_ROCKET);
        if (hotbarSlot != -1) {
            InventoryUtils.silentUseItem(Items.FIREWORK_ROCKET);
        } else {
            int invSlot = InventoryUtils.findItemInInventory(Items.FIREWORK_ROCKET);
            if (invSlot != -1) {
                int screenSlot = InventoryUtils.wrapSlot(invSlot);
                int currentHotbarSlot = mc.player.getInventory().getSelectedSlot();
                script.cleanup().addTickStep(1, () -> {
                    sendFireworkSwapPreamble();
                    InventoryUtils.click(screenSlot, currentHotbarSlot, SlotActionType.SWAP);
                    sendFireworkSwapPostamble();
                    PlayerInteractionHelper.interactItem(Hand.MAIN_HAND);
                    sendFireworkSwapPreamble();
                    InventoryUtils.click(screenSlot, currentHotbarSlot, SlotActionType.SWAP);
                    sendFireworkSwapPostamble();
                });
            } else {
                ChatMessage.brandmessage("No firework rockets found");
            }
        }
        resetFireworkState();
    }

    private void swapUseSwapFirework(int inventorySlot, int hotbarSlot) {
        sendFireworkSwapPreamble();
        InventoryUtils.click(inventorySlot, hotbarSlot, SlotActionType.SWAP);
        sendFireworkSwapPostamble();

        PlayerInteractionHelper.interactItem(Hand.MAIN_HAND);

        sendFireworkSwapPreamble();
        InventoryUtils.click(inventorySlot, hotbarSlot, SlotActionType.SWAP);
        sendFireworkSwapPostamble();
    }

    private void processLegitFireworkUsage() {
        if (mc.player == null || mc.currentScreen != null) {
            resetFireworkState();
            return;
        }

        if (fireworkControlApplied) {
            fireworkMovement.block();
            fireworkMovement.stopSprint();
            AutoSprint.tickStop = 1;
        }

        processLegitFireworkStep();
    }

    private boolean processLegitFireworkStep() {
        switch (fireworkPhase) {
            case START -> {
                applyFireworkControl();
                originalHotbarSlot = mc.player.getInventory().getSelectedSlot();
                int hotbarSlot = InventoryUtils.findItemInHotbar(Items.FIREWORK_ROCKET);
                if (hotbarSlot != -1) {
                    savedHotbarSlot = hotbarSlot;
                    InventoryUtils.selectSlotSilent(savedHotbarSlot);
                    fireworkPhase = FireworkPhase.USE_FIREWORK;
                    return true;
                }

                int invSlot = InventoryUtils.findItemInInventory(Items.FIREWORK_ROCKET);
                if (invSlot != -1) {
                    fireworkSlot = InventoryUtils.wrapSlot(invSlot);
                    savedHotbarSlot = originalHotbarSlot;
                    fireworkPhase = FireworkPhase.SWAP_TO_HOTBAR;
                    return true;
                }

                ChatMessage.brandmessage("No firework rockets found");
                resetFireworkState();
                return false;
            }
            case SWAP_TO_HOTBAR -> {
                sendFireworkSwapPreamble();
                InventoryUtils.click(fireworkSlot, savedHotbarSlot, SlotActionType.SWAP);
                sendFireworkSwapPostamble();
                fireworkPhase = FireworkPhase.USE_FIREWORK;
                return true;
            }
            case USE_FIREWORK -> {
                PlayerInteractionHelper.interactItem(Hand.MAIN_HAND);
                fireworkPhase = (fireworkSlot != -1) ? FireworkPhase.SWAP_BACK_TO_INV : FireworkPhase.FINISH;
                return true;
            }
            case SWAP_BACK_TO_INV -> {
                sendFireworkSwapPreamble();
                InventoryUtils.click(fireworkSlot, savedHotbarSlot, SlotActionType.SWAP);
                sendFireworkSwapPostamble();
                fireworkPhase = FireworkPhase.FINISH;
                return true;
            }
            case FINISH -> {
                resetFireworkState();
                return false;
            }
        }
        return false;
    }

    private void applyFireworkControl() {
        if (fireworkControlApplied || mc.player == null)
            return;

        fireworkMovement.saveState();
        fireworkMovement.block();
        fireworkMovement.stopSprint();
        AutoSprint.tickStop = 1;
        fireworkControlApplied = true;
    }

    private void applySwapControl() {
        if (swapControlApplied || mc.player == null)
            return;

        swapMovement.saveState();
        swapMovement.block();
        swapMovement.stopSprint();
        AutoSprint.tickStop = 1;
        swapControlApplied = true;
    }

    private void restoreSwapControl() {
        if (swapMovement.isBlocked()) {
            swapMovement.restoreFromCurrent();
        }
        swapMovement.reset();
        swapControlApplied = false;
    }

    private void sendFireworkSwapPreamble() {
        if (mc.player == null || mc.getNetworkHandler() == null)
            return;

        fireworkWasSprinting = AutoSprint.isServerSprinting() || mc.player.isSprinting();
        mc.player.setSprinting(false);
        AutoSprint.tickStop = 1;
        if (fireworkWasSprinting) {
            mc.getNetworkHandler().sendPacket(
                    new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.STOP_SPRINTING));
        }
        NetworkUtility.sendInputPacket(false, false, false, false, false, mc.player.isSneaking(), false);
    }

    private void sendFireworkSwapPostamble() {
        if (mc.player == null || mc.getNetworkHandler() == null)
            return;

        if (mc.player.input != null && mc.player.input.playerInput != null) {
            PlayerInput input = mc.player.input.playerInput;
            NetworkUtility.sendInputPacket(input.forward(), input.backward(), input.left(), input.right(), input.jump(),
                    input.sneak(), input.sprint());
        }

        if (fireworkWasSprinting) {
            mc.getNetworkHandler().sendPacket(
                    new ClientCommandC2SPacket(mc.player, ClientCommandC2SPacket.Mode.START_SPRINTING));
        }
        fireworkWasSprinting = false;
    }

    private void resetFireworkState() {
        if (originalHotbarSlot != -1 && mc.player != null) {
            InventoryUtils.selectSlotSilent(originalHotbarSlot);
        }
        if (fireworkMovement.isBlocked()) {
            fireworkMovement.restoreFromCurrent();
        }
        fireworkMovement.reset();
        fireworkWasSprinting = false;
        fireworkControlApplied = false;
        fireworkPhase = FireworkPhase.READY;
        fireworkSlot = -1;
        savedHotbarSlot = -1;
        originalHotbarSlot = -1;
    }

    private void executeDefaultSwap() {
        Slot slot = chestPlate();

        if (slot != null) {
            Slot fireWork = InventoryUtils.findSlot(Items.FIREWORK_ROCKET);
            boolean elytra = slot.getStack().getItem().equals(Items.ELYTRA);
            InventoryUtils.moveToSlot(slot.id, 6);

            if (startSetting.isValue() && fireWork != null && elytra) {
                script.cleanup().addTickStep(1, () -> {
                    if (mc.player.isOnGround())
                        mc.player.jump();
                    PlayerInteractionHelper.startFallFlying();
                    InventoryUtils.silentUseItem(Items.FIREWORK_ROCKET);
                });
            }
        }
    }

    private void startLegitSwap() {
        targetSlot = chestPlate();
        if (targetSlot == null)
            return;

        wasForwardPressed = InputUtil.isKeyPressed(mc.getWindow(), mc.options.forwardKey.getDefaultKey().getCode());
        wasBackPressed = InputUtil.isKeyPressed(mc.getWindow(), mc.options.backKey.getDefaultKey().getCode());
        wasLeftPressed = InputUtil.isKeyPressed(mc.getWindow(), mc.options.leftKey.getDefaultKey().getCode());
        wasRightPressed = InputUtil.isKeyPressed(mc.getWindow(), mc.options.rightKey.getDefaultKey().getCode());
        wasJumpPressed = InputUtil.isKeyPressed(mc.getWindow(), mc.options.jumpKey.getDefaultKey().getCode());

        elytraPhase = ElytraPhase.SLOWING_DOWN;
        keysOverridden = false;
    }

    private void processLegitSwap() {
        if (mc.player == null || mc.currentScreen != null) {
            resetLegitState();
            return;
        }

        switch (elytraPhase) {
            case SLOWING_DOWN -> {
                applySwapControl();
                mc.player.input.playerInput = new PlayerInput(false, false, false, false,
                        mc.player.input.playerInput.jump(), mc.player.input.playerInput.sneak(),
                        mc.player.input.playerInput.sprint());
                if (mc.player.isSprinting()) {
                    mc.player.setSprinting(false);
                    AutoSprint.tickStop = 1;
                }
                if (!keysOverridden) {
                    mc.options.forwardKey.setPressed(false);
                    mc.options.backKey.setPressed(false);
                    mc.options.leftKey.setPressed(false);
                    mc.options.rightKey.setPressed(false);
                    mc.options.jumpKey.setPressed(false);
                    keysOverridden = true;
                }
                elytraPhase = ElytraPhase.SWAP;
            }
            case SWAP -> {
                if (targetSlot != null) {
                    boolean elytra = targetSlot.getStack().getItem().equals(Items.ELYTRA);
                    InventoryUtils.moveToSlot(targetSlot.id, 6);

                    if (startSetting.isValue() && elytra) {
                        Slot fireWork = InventoryUtils.findSlot(Items.FIREWORK_ROCKET);
                        if (fireWork != null) {
                            script.cleanup().addTickStep(1, () -> {
                                restoreSwapControl();
                                if (mc.player.isOnGround())
                                    mc.player.jump();
                                PlayerInteractionHelper.startFallFlying();
                                InventoryUtils.silentUseItem(Items.FIREWORK_ROCKET);
                            });
                        } else {
                            script.cleanup().addTickStep(1, () -> {
                                restoreSwapControl();
                            });
                        }
                    } else {
                        script.cleanup().addTickStep(1, () -> {
                            restoreSwapControl();
                        });
                    }
                }
                elytraPhase = ElytraPhase.SPEEDING_UP;
                actionStartTime = System.currentTimeMillis();

                if (keysOverridden) {
                    restoreKeyStates();
                }
            }
            case SPEEDING_UP -> {
                long speedupElapsed = System.currentTimeMillis() - actionStartTime;
                if (mc.player.input != null) {
                    boolean forward = InputUtil.isKeyPressed(mc.getWindow(),
                            mc.options.forwardKey.getDefaultKey().getCode());
                    boolean backward = InputUtil.isKeyPressed(mc.getWindow(),
                            mc.options.backKey.getDefaultKey().getCode());
                    boolean left = InputUtil.isKeyPressed(mc.getWindow(), mc.options.leftKey.getDefaultKey().getCode());
                    boolean right = InputUtil.isKeyPressed(mc.getWindow(),
                            mc.options.rightKey.getDefaultKey().getCode());
                    mc.player.input.playerInput = new PlayerInput(forward, backward, left, right,
                            mc.player.input.playerInput.jump(), mc.player.input.playerInput.sneak(),
                            mc.player.input.playerInput.sprint());
                    if (forward && !mc.player.isSprinting()) {
                        mc.player.setSprinting(true);
                    }
                }
                if (speedupElapsed >= 50) {
                    elytraPhase = ElytraPhase.FINISHED;
                }
            }
            case FINISHED -> resetLegitState();
        }
    }

    private void restoreKeyStates() {
        boolean currentForward = InputUtil.isKeyPressed(mc.getWindow(),
                mc.options.forwardKey.getDefaultKey().getCode());
        boolean currentBack = InputUtil.isKeyPressed(mc.getWindow(), mc.options.backKey.getDefaultKey().getCode());
        boolean currentLeft = InputUtil.isKeyPressed(mc.getWindow(), mc.options.leftKey.getDefaultKey().getCode());
        boolean currentRight = InputUtil.isKeyPressed(mc.getWindow(), mc.options.rightKey.getDefaultKey().getCode());
        boolean currentJump = InputUtil.isKeyPressed(mc.getWindow(), mc.options.jumpKey.getDefaultKey().getCode());

        mc.options.forwardKey.setPressed(wasForwardPressed && currentForward);
        mc.options.backKey.setPressed(wasBackPressed && currentBack);
        mc.options.leftKey.setPressed(wasLeftPressed && currentLeft);
        mc.options.rightKey.setPressed(wasRightPressed && currentRight);
        mc.options.jumpKey.setPressed(wasJumpPressed && currentJump);
        keysOverridden = false;
    }

    private float lerp(float start, float end, float delta) {
        return start + (end - start) * delta;
    }

    private void resetLegitState() {
        if (keysOverridden) {
            restoreKeyStates();
        }
        restoreSwapControl();
        elytraPhase = ElytraPhase.READY;
        targetSlot = null;
    }

    @Override
    public void deactivate() {
        resetLegitState();
        resetFireworkState();
        restoreSwapControl();
    }

    public boolean isActionActive() {
        return elytraPhase != ElytraPhase.READY
                || fireworkPhase != FireworkPhase.READY
                || !script.isFinished();
    }

    private Slot chestPlate() {
        if (Objects.requireNonNull(mc.player).getEquippedStack(EquipmentSlot.CHEST).getItem().equals(Items.ELYTRA)) {
            List<Item> chestplates = List.of(
                    Items.NETHERITE_CHESTPLATE,
                    Items.DIAMOND_CHESTPLATE,
                    Items.IRON_CHESTPLATE,
                    Items.GOLDEN_CHESTPLATE,
                    Items.CHAINMAIL_CHESTPLATE,
                    Items.LEATHER_CHESTPLATE);
            return InventoryUtils.findSlot(
                    slot -> !slot.getStack().isEmpty() && chestplates.contains(slot.getStack().getItem()), null);
        } else {
            return InventoryUtils.findSlot(Items.ELYTRA);
        }
    }
}

