

package pryaniki.modules.impl.combat;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.InputEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.MultiSelectSetting;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.inventory.SwapExecutor;
import pryaniki.util.inventory.SwapSettings;

public class AutoTotem
extends ModuleStructure {
    private final SelectSetting swapMode = new SelectSetting("Режим свапа", "Способ свапа тотема").value("Instant", "Legit").selected("Legit");
    private final SliderSettings healthThreshold = new SliderSettings("Порог здоровья", "Минимальное здоровье для взятия тотема").range(1, 20).setValue(6.0f);
    private final MultiSelectSetting triggers = new MultiSelectSetting("Триггеры", "Условия для взятия тотема").value("Кристалл", "Падение", "Анти ваншот", "Динамит", "Вагонетка", "Элитра", "Булава").selected("Кристалл", "Падение", "Анти ваншот", "Булава");
    private final MultiSelectSetting options = new MultiSelectSetting("Опции", "Дополнительные настройки").value("Не брать если шар", "Возврат предмета", "Сохранять талисманы").selected("Не брать если шар", "Возврат предмета", "Сохранять талисманы");
    private final SliderSettings crystalDistance = new SliderSettings("Дистанция кристалла", "Максимальное расстояние до кристалла").range(1, 12).setValue(6.0f).visible(() -> this.triggers.isSelected("Кристалл"));
    private final SliderSettings fallHeight = new SliderSettings("Высота падения", "Минимальная высота падения").range(5, 50).setValue(15.0f).visible(() -> this.triggers.isSelected("Падение"));
    private final SliderSettings tntDistance = new SliderSettings("Дистанция динамита", "Максимальное расстояние до динамита").range(3, 25).setValue(6.0f).visible(() -> this.triggers.isSelected("Динамит"));
    private final SliderSettings tntMinecartDistance = new SliderSettings("Дистанция вагонетки", "Максимальное расстояние до вагонетки").range(3, 15).setValue(6.0f).visible(() -> this.triggers.isSelected("Вагонетка"));
    private final SliderSettings elytraHealth = new SliderSettings("Здоровье элитры", "Порог здоровья при полёте на элитре").range(1, 20).setValue(10.0f).visible(() -> this.triggers.isSelected("Элитра"));
    private final SliderSettings maceDistance = new SliderSettings("Дистанция булавы", "Максимальное расстояние до игрока с булавой").range(5, 30).setValue(24.0f).visible(() -> this.triggers.isSelected("Булава"));
    private final SwapExecutor executor = new SwapExecutor();
    private final Map<Integer, Double> playerLastY = new HashMap<Integer, Double>();
    private final Map<Integer, Double> playerFallStartY = new HashMap<Integer, Double>();
    private int savedSlotId = -1;
    private float fallStartY = 0.0f;
    private boolean wasFalling = false;
    private PlayerEntity dangerousFallingPlayer = null;
    private PlayerEntity dangerousElytraPlayer = null;

    public AutoTotem() {
        super("AutoTotem", "Auto Totem", ModuleCategory.COMBAT);
        this.settings(this.swapMode, this.healthThreshold, this.triggers, this.options, this.crystalDistance, this.fallHeight, this.tntDistance, this.tntMinecartDistance, this.elytraHealth, this.maceDistance);
    }

    @Override
    public void activate() {
        this.savedSlotId = -1;
        this.fallStartY = 0.0f;
        this.wasFalling = false;
        this.playerLastY.clear();
        this.playerFallStartY.clear();
        this.dangerousFallingPlayer = null;
        this.dangerousElytraPlayer = null;
    }

    @Override
    public void deactivate() {
        this.executor.cancel();
        this.savedSlotId = -1;
        this.playerLastY.clear();
        this.playerFallStartY.clear();
        this.dangerousFallingPlayer = null;
        this.dangerousElytraPlayer = null;
    }

    @EventHandler
    public void onTick(TickEvent e) {
        if (AutoTotem.mc.player == null || AutoTotem.mc.world == null) {
            return;
        }
        this.executor.tick();
        if (this.executor.isRunning()) {
            return;
        }
        this.updateFallTracking();
        this.updatePlayerFallTracking();
        boolean needTotem = this.shouldEquipTotem();
        boolean hasTotemInOffhand = AutoTotem.mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING;
        boolean hasEnchantedTotemInOffhand = hasTotemInOffhand && AutoTotem.mc.player.getOffHandStack().hasEnchantments();
        boolean offhandEmpty = AutoTotem.mc.player.getOffHandStack().isEmpty();
        float currentHealth = AutoTotem.mc.player.getHealth();
        float threshold = this.healthThreshold.getValue();
        if (needTotem) {
            Slot regularTotemSlot;
            if (!hasTotemInOffhand) {
                this.equipTotem();
            } else if (this.options.isSelected("Сохранять талисманы") && hasEnchantedTotemInOffhand && (regularTotemSlot = this.findRegularTotemSlot()) != null) {
                this.swapToRegularTotem(regularTotemSlot);
            }
        } else {
            this.dangerousFallingPlayer = null;
            this.dangerousElytraPlayer = null;
            if (this.savedSlotId != -1 && (hasTotemInOffhand || offhandEmpty) && this.options.isSelected("Возврат предмета") && currentHealth > threshold) {
                this.returnSavedItem();
            } else if (!hasTotemInOffhand && !offhandEmpty) {
                this.savedSlotId = -1;
            }
        }
    }

    @EventHandler(value=0)
    public void onInput(InputEvent e) {
        if (AutoTotem.mc.player == null) {
            return;
        }
        if (this.executor.isBlocking()) {
            e.setDirectionalLow(false, false, false, false);
            e.setJumping(false);
            AutoTotem.mc.player.setSprinting(false);
        }
    }

    private void updateFallTracking() {
        boolean isFalling;
        boolean bl = isFalling = AutoTotem.mc.player.getVelocity().y < -0.1 && !AutoTotem.mc.player.isOnGround() && !AutoTotem.mc.player.isClimbing() && !AutoTotem.mc.player.isTouchingWater() && !AutoTotem.mc.player.isGliding();
        if (isFalling && !this.wasFalling) {
            this.fallStartY = (float)AutoTotem.mc.player.getY();
        }
        if (AutoTotem.mc.player.isOnGround() || AutoTotem.mc.player.isTouchingWater() || AutoTotem.mc.player.isClimbing()) {
            this.fallStartY = (float)AutoTotem.mc.player.getY();
        }
        this.wasFalling = isFalling;
    }

    private void updatePlayerFallTracking() {
        if (AutoTotem.mc.world == null) {
            return;
        }
        for (PlayerEntity player : AutoTotem.mc.world.getPlayers()) {
            boolean isOnGroundOrWater;
            if (player == AutoTotem.mc.player) continue;
            int id = player.getId();
            double currentY = player.getY();
            Double lastY = this.playerLastY.get(id);
            boolean isGoingDown = lastY != null && currentY < lastY - 0.01;
            boolean bl = isOnGroundOrWater = player.isOnGround() || player.isTouchingWater() || player.isClimbing();
            if (isGoingDown && !isOnGroundOrWater && !player.isGliding()) {
                if (!this.playerFallStartY.containsKey(id)) {
                    this.playerFallStartY.put(id, lastY);
                }
            } else if (isOnGroundOrWater) {
                this.playerFallStartY.remove(id);
            }
            this.playerLastY.put(id, currentY);
        }
        this.playerLastY.entrySet().removeIf(entry -> {
            for (PlayerEntity player : AutoTotem.mc.world.getPlayers()) {
                if (player.getId() != ((Integer)entry.getKey()).intValue()) continue;
                return false;
            }
            return true;
        });
        this.playerFallStartY.entrySet().removeIf(entry -> {
            for (PlayerEntity player : AutoTotem.mc.world.getPlayers()) {
                if (player.getId() != ((Integer)entry.getKey()).intValue()) continue;
                return false;
            }
            return true;
        });
    }

    private boolean shouldEquipTotem() {
        float fallDistance;
        float threshold;
        float health = AutoTotem.mc.player.getHealth();
        if (health <= (threshold = this.healthThreshold.getValue())) {
            return true;
        }
        if (this.triggers.isSelected("Элитра") && AutoTotem.mc.player.isGliding() && health <= this.elytraHealth.getValue()) {
            return true;
        }
        if (this.triggers.isSelected("Падение") && (fallDistance = this.fallStartY - (float)AutoTotem.mc.player.getY()) >= this.fallHeight.getValue() && AutoTotem.mc.player.getVelocity().y < -0.1) {
            return true;
        }
        if (this.triggers.isSelected("Анти ваншот") && this.checkOneshotDanger()) {
            return true;
        }
        if (this.triggers.isSelected("Кристалл") && this.checkCrystalDanger()) {
            return true;
        }
        if (this.triggers.isSelected("Динамит") && this.checkTntDanger()) {
            return true;
        }
        if (this.triggers.isSelected("Вагонетка") && this.checkTntMinecartDanger()) {
            return true;
        }
        return this.triggers.isSelected("Булава") && this.checkMaceDanger();
    }

    private boolean hasHeadInOffhand() {
        return AutoTotem.mc.player.getOffHandStack().getItem() == Items.PLAYER_HEAD;
    }

    private boolean checkCrystalDanger() {
        float health;
        if (this.options.isSelected("Не брать если шар") && this.hasHeadInOffhand() && (health = AutoTotem.mc.player.getHealth()) > this.healthThreshold.getValue()) {
            return false;
        }
        double distance = this.crystalDistance.getValue();
        for (Entity entity : AutoTotem.mc.world.getEntities()) {
            if (!(entity instanceof EndCrystalEntity) || !((double)AutoTotem.mc.player.distanceTo(entity) <= distance)) continue;
            return true;
        }
        return false;
    }

    private boolean checkOneshotDanger() {
        this.dangerousFallingPlayer = null;
        this.dangerousElytraPlayer = null;
        for (PlayerEntity player : AutoTotem.mc.world.getPlayers()) {
            if (player == AutoTotem.mc.player) continue;
            if (this.isFallingPlayerDangerous(player)) {
                this.dangerousFallingPlayer = player;
                return true;
            }
            if (!this.checkElytraPlayer(player)) continue;
            this.dangerousElytraPlayer = player;
            return true;
        }
        return false;
    }

    private boolean isFallingPlayerDangerous(PlayerEntity player) {
        if (player == AutoTotem.mc.player) {
            return false;
        }
        if (player.isGliding()) {
            return false;
        }
        Vec3d playerPos = AutoTotem.mc.player.getEntityPos();
        double radius = 7.0;
        double height = 50.0;
        Box checkZone = new Box(playerPos.x - radius, playerPos.y, playerPos.z - radius, playerPos.x + radius, playerPos.y + height, playerPos.z + radius);
        if (!checkZone.intersects(player.getBoundingBox())) {
            return false;
        }
        if (player.getY() < AutoTotem.mc.player.getY()) {
            return false;
        }
        int id = player.getId();
        Double fallStart = this.playerFallStartY.get(id);
        if (fallStart == null) {
            return false;
        }
        double fallDistance = fallStart - player.getY();
        return fallDistance >= 3.0;
    }

    private boolean checkElytraPlayer(PlayerEntity player) {
        if (!player.isGliding()) {
            return false;
        }
        double distance = AutoTotem.mc.player.distanceTo((Entity)player);
        if (distance > 20.0) {
            return false;
        }
        Vec3d velocity = player.getVelocity();
        double speed = velocity.length();
        if (speed < 0.8) {
            return false;
        }
        Vec3d toMe = new Vec3d(AutoTotem.mc.player.getX() - player.getX(), AutoTotem.mc.player.getY() - player.getY(), AutoTotem.mc.player.getZ() - player.getZ()).normalize();
        Vec3d velocityNorm = velocity.normalize();
        double dot = velocityNorm.x * toMe.x + velocityNorm.y * toMe.y + velocityNorm.z * toMe.z;
        if (dot > 0.25) {
            double timeToReach = distance / speed;
            if (timeToReach < 2.5) {
                return true;
            }
            double predictedX = player.getX() + velocity.x * timeToReach;
            double predictedY = player.getY() + velocity.y * timeToReach;
            double predictedZ = player.getZ() + velocity.z * timeToReach;
            double predictedDist = Math.sqrt(Math.pow(predictedX - AutoTotem.mc.player.getX(), 2.0) + Math.pow(predictedY - AutoTotem.mc.player.getY(), 2.0) + Math.pow(predictedZ - AutoTotem.mc.player.getZ(), 2.0));
            return predictedDist < 6.0;
        }
        return false;
    }

    private boolean checkTntDanger() {
        double distance = this.tntDistance.getValue();
        for (Entity entity : AutoTotem.mc.world.getEntities()) {
            if (!(entity instanceof TntEntity) || !((double)AutoTotem.mc.player.distanceTo(entity) <= distance)) continue;
            return true;
        }
        return false;
    }

    private boolean checkTntMinecartDanger() {
        double distance = this.tntMinecartDistance.getValue();
        for (Entity entity : AutoTotem.mc.world.getEntities()) {
            if (!(entity instanceof TntMinecartEntity) || !((double)AutoTotem.mc.player.distanceTo(entity) <= distance)) continue;
            return true;
        }
        return false;
    }

    private void swapSlots(int slot) {
        if (AutoTotem.mc.player == null || AutoTotem.mc.interactionManager == null) {
            return;
        }
        int syncId = AutoTotem.mc.player.playerScreenHandler.syncId;
        AutoTotem.mc.interactionManager.clickSlot(syncId, slot, 40, SlotActionType.SWAP, (PlayerEntity)AutoTotem.mc.player);
    }

    private boolean isScreenOpen() {
        return AutoTotem.mc.currentScreen != null && !(AutoTotem.mc.currentScreen instanceof ChatScreen);
    }

    private void equipTotem() {
        boolean hasItemInOffhand;
        Slot totemSlot = this.findTotemSlot();
        if (totemSlot == null) {
            return;
        }
        boolean bl = hasItemInOffhand = !AutoTotem.mc.player.getOffHandStack().isEmpty() && AutoTotem.mc.player.getOffHandStack().getItem() != Items.TOTEM_OF_UNDYING;
        if (hasItemInOffhand && this.savedSlotId == -1) {
            this.savedSlotId = totemSlot.id;
        }
        int slotId = totemSlot.id;
        if (this.isScreenOpen()) {
            this.swapSlots(slotId);
        } else if (this.swapMode.isSelected("Instant")) {
            this.executor.execute(() -> this.swapSlots(slotId), SwapSettings.instantWithStop());
        } else {
            this.executor.execute(() -> this.swapSlots(slotId), SwapSettings.legit());
        }
    }

    private void swapToRegularTotem(Slot regularTotemSlot) {
        if (regularTotemSlot == null) {
            return;
        }
        int slotId = regularTotemSlot.id;
        if (this.isScreenOpen()) {
            this.swapSlots(slotId);
        } else if (this.swapMode.isSelected("Instant")) {
            this.executor.execute(() -> this.swapSlots(slotId), SwapSettings.instantWithStop());
        } else {
            this.executor.execute(() -> this.swapSlots(slotId), SwapSettings.legit());
        }
    }

    private void returnSavedItem() {
        if (this.savedSlotId == -1) {
            return;
        }
        if (AutoTotem.mc.player == null || AutoTotem.mc.player.playerScreenHandler == null) {
            this.savedSlotId = -1;
            return;
        }
        if (this.savedSlotId < 0 || this.savedSlotId >= AutoTotem.mc.player.playerScreenHandler.slots.size()) {
            this.savedSlotId = -1;
            return;
        }
        int slotId = this.savedSlotId;
        if (this.isScreenOpen()) {
            this.swapSlots(slotId);
            this.savedSlotId = -1;
        } else if (this.swapMode.isSelected("Instant")) {
            this.executor.execute(() -> {
                this.swapSlots(slotId);
                this.savedSlotId = -1;
            }, SwapSettings.instantWithStop());
        } else {
            this.executor.execute(() -> {
                this.swapSlots(slotId);
                this.savedSlotId = -1;
            }, SwapSettings.legit());
        }
    }

    private Slot findTotemSlot() {
        if (AutoTotem.mc.player == null) {
            return null;
        }
        Slot regularTotem = this.findRegularTotemSlot();
        if (regularTotem != null) {
            return regularTotem;
        }
        return this.findAnyTotemSlot();
    }

    private Slot findRegularTotemSlot() {
        Slot slot;
        int i;
        if (AutoTotem.mc.player == null) {
            return null;
        }
        for (i = 36; i <= 44; ++i) {
            slot = AutoTotem.mc.player.playerScreenHandler.getSlot(i);
            if (slot == null || !this.isRegularTotem(slot.getStack())) continue;
            return slot;
        }
        for (i = 9; i <= 35; ++i) {
            slot = AutoTotem.mc.player.playerScreenHandler.getSlot(i);
            if (slot == null || !this.isRegularTotem(slot.getStack())) continue;
            return slot;
        }
        return null;
    }

    private Slot findAnyTotemSlot() {
        Slot slot;
        int i;
        if (AutoTotem.mc.player == null) {
            return null;
        }
        for (i = 36; i <= 44; ++i) {
            slot = AutoTotem.mc.player.playerScreenHandler.getSlot(i);
            if (slot == null || !this.isTotem(slot.getStack())) continue;
            return slot;
        }
        for (i = 9; i <= 35; ++i) {
            slot = AutoTotem.mc.player.playerScreenHandler.getSlot(i);
            if (slot == null || !this.isTotem(slot.getStack())) continue;
            return slot;
        }
        return null;
    }

    private boolean isTotem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == Items.TOTEM_OF_UNDYING;
    }

    private boolean isRegularTotem(ItemStack stack) {
        if (!this.isTotem(stack)) {
            return false;
        }
        if (this.options.isSelected("Сохранять талисманы")) {
            return !stack.hasEnchantments();
        }
        return true;
    }

    public SelectSetting getSwapMode() {
        return this.swapMode;
    }

    public SliderSettings getHealthThreshold() {
        return this.healthThreshold;
    }

    public MultiSelectSetting getTriggers() {
        return this.triggers;
    }

    public MultiSelectSetting getOptions() {
        return this.options;
    }

    public SliderSettings getCrystalDistance() {
        return this.crystalDistance;
    }

    public SliderSettings getFallHeight() {
        return this.fallHeight;
    }

    public SliderSettings getTntDistance() {
        return this.tntDistance;
    }

    public SliderSettings getTntMinecartDistance() {
        return this.tntMinecartDistance;
    }

    public SliderSettings getElytraHealth() {
        return this.elytraHealth;
    }

    public SliderSettings getMaceDistance() {
        return this.maceDistance;
    }

    private boolean checkMaceDanger() {
        double maxDistance = this.maceDistance.getValue();
        for (PlayerEntity player : AutoTotem.mc.world.getPlayers()) {
            if (player == AutoTotem.mc.player) continue;
            boolean hasMace = player.getMainHandStack().getItem() == Items.MACE;
            if (!hasMace) continue;
            double dy = player.getY() - AutoTotem.mc.player.getY();
            double distance = player.distanceTo(AutoTotem.mc.player);
            boolean isAbove = dy > 1.5;
            if (!isAbove || distance > maxDistance) continue;
            boolean isInAir = !player.isOnGround() && !player.isTouchingWater() && !player.isClimbing();
            double yVel = player.getVelocity().y;
            boolean fallingOrInAir = (yVel < -0.1 || yVel > 0.1) && isInAir;
            if (fallingOrInAir) return true;
        }
        return false;
    }

    public SwapExecutor getExecutor() {
        return this.executor;
    }

    public Map<Integer, Double> getPlayerLastY() {
        return this.playerLastY;
    }

    public Map<Integer, Double> getPlayerFallStartY() {
        return this.playerFallStartY;
    }

    public int getSavedSlotId() {
        return this.savedSlotId;
    }

    public float getFallStartY() {
        return this.fallStartY;
    }

    public boolean isWasFalling() {
        return this.wasFalling;
    }

    public PlayerEntity getDangerousFallingPlayer() {
        return this.dangerousFallingPlayer;
    }

    public PlayerEntity getDangerousElytraPlayer() {
        return this.dangerousElytraPlayer;
    }
}


