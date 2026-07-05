

package pryaniki.modules.impl.movement;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.consume.UseAction;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.TickEvent;
import pryaniki.events.impl.UsingItemEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.SelectSetting;
import pryaniki.util.Instance;
import pryaniki.util.inventory.script.Script;
import pryaniki.util.string.PlayerInteractionHelper;
import pryaniki.util.timer.StopWatch;

public class NoSlow
extends ModuleStructure {
    private final StopWatch notifWatch = new StopWatch();
    private final Script script = new Script();
    private boolean finish;
    public final SelectSetting itemMode = new SelectSetting("Режим предмета", "Выберите режим обхода").value("Grim Old", "ReallyWorld", "SpookyTime", "Funtime");
    private int ticks = 0;
    private int cycleCounter = 0;

    public static NoSlow getInstance() {
        return Instance.get(NoSlow.class);
    }

    public NoSlow() {
        super("NoSlow", "No Slow", ModuleCategory.MOVEMENT);
        this.settings(this.itemMode);
    }

    private boolean isOnSnowOrCarpet() {
        if (NoSlow.mc.player == null || NoSlow.mc.world == null) {
            return false;
        }
        BlockPos playerPos = NoSlow.mc.player.getBlockPos();
        Block block = NoSlow.mc.world.getBlockState(playerPos).getBlock();
        return block == Blocks.SNOW || block == Blocks.WHITE_CARPET || block == Blocks.ORANGE_CARPET || block == Blocks.MAGENTA_CARPET || block == Blocks.LIGHT_BLUE_CARPET || block == Blocks.YELLOW_CARPET || block == Blocks.LIME_CARPET || block == Blocks.PINK_CARPET || block == Blocks.GRAY_CARPET || block == Blocks.LIGHT_GRAY_CARPET || block == Blocks.CYAN_CARPET || block == Blocks.PURPLE_CARPET || block == Blocks.BLUE_CARPET || block == Blocks.BROWN_CARPET || block == Blocks.GREEN_CARPET || block == Blocks.RED_CARPET || block == Blocks.BLACK_CARPET;
    }

    @EventHandler
    public void onUpdate(TickEvent event) {
        if (NoSlow.mc.player == null) {
            return;
        }
        if (this.itemMode.isSelected("ReallyWorld") || this.itemMode.isSelected("SpookyTime")) {
            if (!NoSlow.mc.player.isUsingRiptide()) {
                if (NoSlow.mc.player.isUsingItem()) {
                    ++this.ticks;
                } else {
                    this.ticks = 0;
                    this.cycleCounter = 0;
                }
            }
        } else {
            this.ticks = NoSlow.mc.player.getActiveHand() == Hand.MAIN_HAND || NoSlow.mc.player.getActiveHand() == Hand.OFF_HAND ? ++this.ticks : 0;
        }
    }

    @EventHandler
    public void onUsingItem(UsingItemEvent e) {
        if (NoSlow.mc.player == null) {
            return;
        }
        Hand first = NoSlow.mc.player.getActiveHand();
        Hand second = first.equals((Object)Hand.MAIN_HAND) ? Hand.OFF_HAND : Hand.MAIN_HAND;
        switch (e.getType()) {
            case 1: {
                this.handleItemUse(e, first, second);
                break;
            }
            case 2: {
                while (!this.script.isFinished()) {
                    this.script.update();
                }
                break;
            }
        }
    }

    private void handleItemUse(UsingItemEvent e, Hand first, Hand second) {
        switch (this.itemMode.getSelected()) {
            case "Grim Old": {
                if (!NoSlow.mc.player.getOffHandStack().getUseAction().equals((Object)UseAction.NONE) && !NoSlow.mc.player.getMainHandStack().getUseAction().equals((Object)UseAction.NONE)) break;
                PlayerInteractionHelper.interactItem(first);
                PlayerInteractionHelper.interactItem(second);
                e.cancel();
                break;
            }
            case "ReallyWorld": {
                int[] thresholds = NoSlow.mc.player.isJumping() ? new int[]{2, 2, 2} : new int[]{2, 3, 3};
                int threshold = thresholds[this.cycleCounter % thresholds.length];
                if (this.ticks < threshold) break;
                e.cancel();
                this.ticks = 0;
                ++this.cycleCounter;
                break;
            }
            case "SpookyTime": {
                int[] thresholds = new int[]{2, 2, 2};
                int threshold = thresholds[this.cycleCounter % 2];
                if (this.ticks < threshold) break;
                e.cancel();
                this.ticks = 0;
                ++this.cycleCounter;
                break;
            }
            case "Funtime": {
                if (!((float)this.ticks > 0.0f) || !((float)NoSlow.mc.player.getItemUseTime() > 1.0f)) break;
                boolean mainHandCrossbow = NoSlow.mc.player.getMainHandStack().getItem() instanceof CrossbowItem;
                boolean offHandCrossbow = NoSlow.mc.player.getOffHandStack().getItem() instanceof CrossbowItem;
                if (mainHandCrossbow || offHandCrossbow) {
                    if (!((float)this.ticks > 0.0f) || NoSlow.mc.player.getItemUseTime() <= 1) break;
                    e.cancel();
                    this.ticks = 0;
                    break;
                }
                if (!NoSlow.mc.player.isOnGround() || !this.isOnSnowOrCarpet()) break;
                NoSlow.mc.player.networkHandler.sendPacket((Packet)new PlayerActionC2SPacket(PlayerActionC2SPacket.Action.ABORT_DESTROY_BLOCK, NoSlow.mc.player.getBlockPos().up(), Direction.DOWN));
                NoSlow.mc.player.setVelocity(NoSlow.mc.player.getVelocity().x, NoSlow.mc.player.getVelocity().y, NoSlow.mc.player.getVelocity().z);
                e.cancel();
                this.ticks = 0;
            }
        }
    }
}


