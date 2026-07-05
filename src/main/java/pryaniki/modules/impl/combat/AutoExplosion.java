package pryaniki.modules.impl.combat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import pryaniki.events.impl.AttackEvent;
import pryaniki.events.impl.PacketEvent;
import pryaniki.events.impl.TickEvent;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BindSetting;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class AutoExplosion extends ModuleStructure {

    private final BooleanSetting correction = new BooleanSetting("Motion Correction", "Corrects player movement towards crystal").setValue(true);
    private final SliderSettings delay = new SliderSettings("Delay", "Delay between placing obsidian and crystal in ms").range(50, 300).setValue(150);
    private final BooleanSetting bindPlace = new BooleanSetting("Place on Bind", "Place only when bind key is pressed").setValue(false);
    private final BindSetting bind = new BindSetting("Bind Key", "Key to trigger placement").setKey(-1);

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private BlockPos crystalPos;
    private Entity crystalEntity;
    private int previousSlot = -1;
    private float serverYaw;
    private float serverPitch;

    public AutoExplosion() {
        super("AutoExplosion", "Automatically places crystal on obsidian placement", ModuleCategory.COMBAT);
        this.settings(this.correction, this.delay, this.bindPlace, this.bind);
    }

    @Override
    public void deactivate() {
        reset();
        scheduler.shutdownNow();
    }

    @Override
    public void activate() {

    }

    private void reset() {
        crystalEntity = null;
        crystalPos = null;
        serverYaw = 0;
        serverPitch = 0;
        previousSlot = -1;
    }

    private void placeBlock(BlockPos pos) {
        if (mc.player == null || mc.interactionManager == null || mc.world == null) return;

        BlockHitResult bhr = new BlockHitResult(
                Vec3d.ofCenter(pos),
                Direction.UP,
                pos,
                false
        );

        ActionResult result = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, bhr);
        if (result.isAccepted()) mc.player.swingHand(Hand.MAIN_HAND);
    }

    private void placeCrystal(BlockPos pos) {
        if (mc.player == null || mc.interactionManager == null || mc.world == null) return;

        int crystalSlot = findCrystalSlot();
        if (crystalSlot == -1 || !canPlaceCrystal(pos)) return;

        previousSlot = mc.player.getInventory().getSelectedSlot();
        mc.player.getInventory().setSelectedSlot(crystalSlot);

        BlockHitResult hit = new BlockHitResult(
                Vec3d.ofCenter(pos),
                Direction.UP,
                pos,
                false
        );

        ActionResult result = mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        if (result.isAccepted()) {
            mc.player.swingHand(Hand.MAIN_HAND);
            crystalPos = pos;
        }

        mc.player.getInventory().setSelectedSlot(previousSlot);
    }

    private void scheduleCrystalPlace(BlockPos pos) {
        scheduler.schedule(() -> mc.execute(() -> placeCrystal(pos)),
                (long) this.delay.getValue(), TimeUnit.MILLISECONDS);
    }

    private void schedulePlaceSequence() {
        BlockPos pos = getLookingBlockPos();
        if (pos == null) return;

        int obsidianSlot = findObsidianSlot();
        if (obsidianSlot == -1) return;

        previousSlot = mc.player.getInventory().getSelectedSlot();
        mc.player.getInventory().setSelectedSlot(obsidianSlot);

        scheduler.schedule(() -> mc.execute(() -> {
            placeBlock(pos);
            mc.player.getInventory().setSelectedSlot(previousSlot);
            scheduleCrystalPlace(pos);
        }), 50, TimeUnit.MILLISECONDS);
    }

    private boolean canPlaceCrystal(BlockPos pos) {
        BlockPos above = pos.up();
        return mc.world != null && mc.world.isAir(above);
    }

    private void tryAttackCrystal() {
        if (crystalEntity == null || mc.player == null || mc.interactionManager == null) return;
        if (mc.player.getAttackCooldownProgress(0) < 1) return;

        mc.interactionManager.attackEntity(mc.player, crystalEntity);
        mc.player.swingHand(Hand.MAIN_HAND);
        reset();
    }

    private void updateCrystalLogic() {
        if (crystalPos == null || mc.world == null || mc.player == null) {
            return;
        }

        if (mc.player.getEntityPos().distanceTo(Vec3d.ofCenter(crystalPos)) > 6.0) {
            reset();
            return;
        }

        List<Entity> crystals = mc.world.getOtherEntities(null, new Box(crystalPos).expand(1.0))
                .stream()
                .filter(e -> e instanceof EndCrystalEntity)
                .toList();

        if (!crystals.isEmpty()) {
            crystalEntity = crystals.get(0);
            tryAttackCrystal();
        }
    }

    private void handleRotation(WorldRenderEvent event) {
        if (crystalEntity == null || mc.player == null) return;

        Vec3d diff = crystalEntity.getEntityPos().subtract(mc.player.getEntityPos());
        double distXZ = Math.sqrt(diff.x * diff.x + diff.z * diff.z);

        float targetYaw = (float) Math.toDegrees(Math.atan2(diff.z, diff.x)) - 90f;
        float targetPitch = (float) -Math.toDegrees(Math.atan2(diff.y, distXZ));

        if (serverYaw == 0 && serverPitch == 0) {
            serverYaw = mc.player.getYaw();
            serverPitch = mc.player.getPitch();
        }

        serverYaw += clampRotation(targetYaw - serverYaw, 10);
        serverPitch += clampRotation(targetPitch - serverPitch, 10);


    }

    private float clampRotation(float value, float maxStep) {
        if (value > maxStep) return maxStep;
        if (value < -maxStep) return -maxStep;
        return value;
    }

    private BlockPos getLookingBlockPos() {
        if (mc.player == null || mc.world == null) return null;

        Vec3d eyes = mc.player.getCameraPosVec(1f);
        Vec3d look = mc.player.getRotationVec(1f).multiply(4);

        BlockHitResult bhr = mc.world.raycast(new net.minecraft.world.RaycastContext(
                eyes,
                eyes.add(look),
                net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                net.minecraft.world.RaycastContext.FluidHandling.NONE,
                mc.player
        ));

        if (bhr == null) return null;
        return bhr.getBlockPos();
    }

    private int findCrystalSlot() {
        if (mc.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).isOf(Items.END_CRYSTAL)) return i;
        }
        return -1;
    }

    private int findObsidianSlot() {
        if (mc.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).isOf(Items.OBSIDIAN)) return i;
        }
        return -1;
    }

    public void onObsidianPlace(BlockPos pos) {
        if (!isState()) return;
        scheduleCrystalPlace(pos);
    }

    public void onBindPress() {
        if (!isState() || !bindPlace.isValue()) return;
        schedulePlaceSequence();
    }
}
