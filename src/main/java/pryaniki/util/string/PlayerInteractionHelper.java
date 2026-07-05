

package pryaniki.util.string;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.SequencedPacketCreator;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerInteractItemC2SPacket;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import pryaniki.IMinecraft;
import pryaniki.modules.impl.combat.aura.utils.MathAngle;
import pryaniki.modules.impl.combat.aura.warp.Turns;
import pryaniki.modules.module.setting.implement.BindSetting;

public final class PlayerInteractionHelper
implements IMinecraft {
    public static void sendSequencedPacket(SequencedPacketCreator packetCreator) {
        PlayerInteractionHelper.mc.interactionManager.sendSequencedPacket(PlayerInteractionHelper.mc.world, packetCreator);
    }

    public static void interactItem(Hand hand) {
        PlayerInteractionHelper.interactItem(hand, MathAngle.cameraAngle());
    }

    public static void interactItem(Hand hand, Turns angle) {
        PlayerInteractionHelper.sendSequencedPacket(i -> new PlayerInteractItemC2SPacket(hand, i, angle.getYaw(), angle.getPitch()));
    }

    public static void interactEntity(Entity entity) {
        PlayerInteractionHelper.mc.player.networkHandler.sendPacket((Packet)PlayerInteractEntityC2SPacket.interactAt((Entity)entity, (boolean)false, (Hand)Hand.MAIN_HAND, (Vec3d)entity.getBoundingBox().getCenter()));
        PlayerInteractionHelper.mc.player.networkHandler.sendPacket((Packet)PlayerInteractEntityC2SPacket.interact((Entity)entity, (boolean)false, (Hand)Hand.MAIN_HAND));
    }

    public static void startFallFlying() {
        PlayerInteractionHelper.mc.player.networkHandler.sendPacket((Packet)new ClientCommandC2SPacket((Entity)PlayerInteractionHelper.mc.player, ClientCommandC2SPacket.Mode.START_FALL_FLYING));
        PlayerInteractionHelper.mc.player.startGliding();
    }

    public static void sendPacketWithOutEvent(Packet<?> packet) {
        mc.getNetworkHandler().getConnection().send(packet, null);
    }

    public static void grimSuperBypass$$$(double y, Turns angle) {
        PlayerInteractionHelper.mc.player.networkHandler.sendPacket((Packet)new PlayerMoveC2SPacket.Full(PlayerInteractionHelper.mc.player.getX(), PlayerInteractionHelper.mc.player.getY() + y, PlayerInteractionHelper.mc.player.getZ(), angle.getYaw(), angle.getPitch(), PlayerInteractionHelper.mc.player.isOnGround(), PlayerInteractionHelper.mc.player.horizontalCollision));
    }

    public static String getHealthString(float hp) {
        return String.format("%.1f", Float.valueOf(hp)).replace(",", ".").replace(".0", "");
    }

    public static void jump() {
        if (PlayerInteractionHelper.mc.player.isSprinting()) {
            float g = PlayerInteractionHelper.mc.player.getYaw() * ((float)Math.PI / 180);
            PlayerInteractionHelper.mc.player.addVelocityInternal(new Vec3d((double)(-MathHelper.sin((double)g) * 0.2f), 0.0, (double)(MathHelper.cos((double)g) * 0.2f)));
        }
        PlayerInteractionHelper.mc.player.velocityDirty = true;
    }

    public static List<BlockPos> getCube(BlockPos center, float radius) {
        return PlayerInteractionHelper.getCube(center, radius, radius, true);
    }

    public static List<BlockPos> getCube(BlockPos center, float radiusXZ, float radiusY) {
        return PlayerInteractionHelper.getCube(center, radiusXZ, radiusY, true);
    }

    public static List<BlockPos> getCube(BlockPos center, float radiusXZ, float radiusY, boolean down) {
        ArrayList<BlockPos> positions = new ArrayList<BlockPos>();
        int centerX = center.getX();
        int centerY = center.getY();
        int centerZ = center.getZ();
        int posY = down ? centerY - (int)radiusY : centerY;
        int x = centerX - (int)radiusXZ;
        while ((float)x <= (float)centerX + radiusXZ) {
            int z = centerZ - (int)radiusXZ;
            while ((float)z <= (float)centerZ + radiusXZ) {
                int y = posY;
                while ((float)y <= (float)centerY + radiusY) {
                    positions.add(new BlockPos(x, y, z));
                    ++y;
                }
                ++z;
            }
            ++x;
        }
        return positions;
    }

    public static List<BlockPos> getCube(BlockPos start, BlockPos end) {
        ArrayList<BlockPos> positions = new ArrayList<BlockPos>();
        for (int x = start.getX(); x <= end.getX(); ++x) {
            for (int z = start.getZ(); z <= end.getZ(); ++z) {
                for (int y = start.getY(); y <= end.getY(); ++y) {
                    positions.add(new BlockPos(x, y, z));
                }
            }
        }
        return positions;
    }

    public static InputUtil.Type getKeyType(int key) {
        return key < 8 ? InputUtil.Type.MOUSE : InputUtil.Type.KEYSYM;
    }

    public static Stream<Entity> streamEntities() {
        return StreamSupport.stream(PlayerInteractionHelper.mc.world.getEntities().spliterator(), false);
    }

    public static boolean canChangeIntoPose(EntityPose pose, Vec3d pos) {
        return PlayerInteractionHelper.mc.player.getEntityWorld().isSpaceEmpty((Entity)PlayerInteractionHelper.mc.player, PlayerInteractionHelper.mc.player.getDimensions(pose).getBoxAt(pos).contract(1.0E-7));
    }

    public static boolean isPotionActive(RegistryEntry<StatusEffect> statusEffect) {
        return PlayerInteractionHelper.mc.player.getActiveStatusEffects().containsKey(statusEffect);
    }

    public static boolean isPlayerInBlock(Block block) {
        return PlayerInteractionHelper.isBoxInBlock(PlayerInteractionHelper.mc.player.getBoundingBox().expand(-0.001), block);
    }

    public static boolean isBoxInBlock(Box box, Block block) {
        return PlayerInteractionHelper.isBox(box, pos -> PlayerInteractionHelper.mc.world.getBlockState(pos).getBlock().equals(block));
    }

    public static boolean isBoxInBlocks(Box box, List<Block> blocks) {
        return PlayerInteractionHelper.isBox(box, pos -> blocks.contains(PlayerInteractionHelper.mc.world.getBlockState(pos).getBlock()));
    }

    public static boolean isBox(Box box, Predicate<BlockPos> pos) {
        return BlockPos.stream((Box)box).anyMatch(pos);
    }

    public static boolean isKey(BindSetting setting) {
        int key = setting.getKey();
        return PlayerInteractionHelper.mc.currentScreen == null && setting.isVisible() && PlayerInteractionHelper.isKey(PlayerInteractionHelper.getKeyType(key), key);
    }

    public static boolean isKey(KeyBinding key) {
        return PlayerInteractionHelper.isKey(key.getDefaultKey().getCategory(), key.getDefaultKey().getCode());
    }

    public static boolean isKey(InputUtil.Type type, int keyCode) {
        if (keyCode != -1) {
            switch (type) {
                case KEYSYM: {
                    return GLFW.glfwGetKey((long)mc.getWindow().getHandle(), (int)keyCode) == 1;
                }
                case MOUSE: {
                    return GLFW.glfwGetMouseButton((long)mc.getWindow().getHandle(), (int)keyCode) == 1;
                }
            }
        }
        return false;
    }

    public static boolean isAir(BlockPos blockPos) {
        return PlayerInteractionHelper.isAir(PlayerInteractionHelper.mc.world.getBlockState(blockPos));
    }

    public static boolean isAir(BlockState state) {
        return state.isAir() || state.getBlock().equals(Blocks.CAVE_AIR) || state.getBlock().equals(Blocks.VOID_AIR);
    }

    public static boolean isChat(Screen screen) {
        return screen instanceof ChatScreen;
    }

    public static boolean nullCheck() {
        return PlayerInteractionHelper.mc.player == null || PlayerInteractionHelper.mc.world == null;
    }

    private PlayerInteractionHelper() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}


