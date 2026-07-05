

package pryaniki.modules.impl.render;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;
import pryaniki.events.api.EventHandler;
import pryaniki.events.impl.WorldRenderEvent;
import pryaniki.modules.module.ModuleStructure;
import pryaniki.modules.module.category.ModuleCategory;
import pryaniki.modules.module.setting.implement.BooleanSetting;
import pryaniki.modules.module.setting.implement.ColorSetting;
import pryaniki.modules.module.setting.implement.SliderSettings;
import pryaniki.util.ColorUtil;
import pryaniki.util.config.impl.blockesp.BlockESPConfig;
import pryaniki.util.render.Render3D;
import pryaniki.util.string.chat.ChatMessage;

public class BlockESP
extends ModuleStructure {
    private static final long FULL_SCAN_INTERVAL_MS = 2000L;
    private static final long NEAR_SCAN_INTERVAL_MS = 250L;
    private static final long SCAN_BUDGET_NANOS_PER_FRAME = 2_000_000L;

    ColorSetting color = new ColorSetting("Цвет", "Цвет подсветки блоков").value(ColorUtil.getColor(255, 0, 0, 255));
    SliderSettings range = new SliderSettings("Радиус", "Радиус поиска блоков").range(1, 128).setValue(32.0f);
    BooleanSetting notifyInChat = new BooleanSetting("Уведомления", "Показывать координаты найденных блоков в чате").setValue(false);
    Set<String> blocksToHighlight = new CopyOnWriteArraySet<String>();
    private final Set<Block> resolvedBlocksToHighlight = new CopyOnWriteArraySet<Block>();
    private int resolvedSignature = 0;
    Map<BlockPos, BlockState> renderBlocks = new HashMap<BlockPos, BlockState>();
    Set<BlockPos> notifiedBlocks = new CopyOnWriteArraySet<BlockPos>();
    long lastScanTime = 0L;
    long lastNearScanTime = 0L;
    int checkCounter = 0;
    private ScanTask fullScanTask;
    private ScanTask nearScanTask;

    public BlockESP() {
        super("BlockESP", "Block ESP", ModuleCategory.RENDER);
        this.settings(this.color, this.range, this.notifyInChat);
    }

    public Set<String> getBlocksToHighlight() {
        return this.blocksToHighlight;
    }

    @Override
    public void activate() {
        this.blocksToHighlight.clear();
        this.blocksToHighlight.addAll(BlockESPConfig.getInstance().getBlocks());
        this.resolvedBlocksToHighlight.clear();
        this.resolvedSignature = 0;
        this.notifiedBlocks.clear();
        this.renderBlocks.clear();
        this.fullScanTask = null;
        this.nearScanTask = null;
        this.lastScanTime = 0L;
        this.lastNearScanTime = 0L;
    }

    @Override
    public void deactivate() {
        this.renderBlocks.clear();
        this.notifiedBlocks.clear();
        this.fullScanTask = null;
        this.nearScanTask = null;
    }

    @EventHandler
    public void onRender3D(WorldRenderEvent event) {
        if (!this.state || BlockESP.mc.world == null || BlockESP.mc.player == null) {
            this.renderBlocks.clear();
            this.fullScanTask = null;
            this.nearScanTask = null;
            return;
        }
        if (this.blocksToHighlight.isEmpty()) {
            this.renderBlocks.clear();
            this.fullScanTask = null;
            this.nearScanTask = null;
            return;
        }
        this.ensureResolvedBlocksUpToDate();

        BlockPos playerPos = BlockESP.mc.player.getBlockPos();

        long nowMs = System.currentTimeMillis();
        double fullScanDistSq = (double)(this.range.getValue() * this.range.getValue());
        if (this.fullScanTask == null && nowMs - this.lastScanTime >= FULL_SCAN_INTERVAL_MS) {
            this.renderBlocks.clear();
            this.fullScanTask = new ScanTask(playerPos, 2, 48, fullScanDistSq);
            this.lastScanTime = nowMs;
            this.checkCounter = 0;
        }
        if (this.nearScanTask == null && nowMs - this.lastNearScanTime >= NEAR_SCAN_INTERVAL_MS) {
            this.nearScanTask = new ScanTask(playerPos, 1, 24, 16.0);
            this.lastNearScanTime = nowMs;
        }

        long deadline = System.nanoTime() + SCAN_BUDGET_NANOS_PER_FRAME;
        while (System.nanoTime() < deadline) {
            boolean progressed = false;
            if (this.nearScanTask != null) {
                progressed = this.nearScanTask.step(this, playerPos);
                if (!progressed) {
                    this.nearScanTask = null;
                }
            }
            if (!progressed && this.fullScanTask != null) {
                progressed = this.fullScanTask.step(this, playerPos);
                if (!progressed) {
                    this.fullScanTask = null;
                }
            }
            if (!progressed) {
                break;
            }
        }

        if (this.checkCounter % 60 == 0) {
            this.renderBlocks.entrySet().removeIf(entry -> {
                boolean shouldRemove;
                BlockPos pos = (BlockPos)entry.getKey();
                Block block = BlockESP.mc.world.getBlockState(pos).getBlock();
                boolean bl = shouldRemove = !this.resolvedBlocksToHighlight.contains(block);
                if (shouldRemove) {
                    this.notifiedBlocks.remove(pos);
                }
                return shouldRemove;
            });
        }
        ++this.checkCounter;
        this.renderBlocks.forEach((pos, blockState) -> Render3D.drawBox(new Box(pos), this.color.getColor(), 1.0f));
    }

    private void ensureResolvedBlocksUpToDate() {
        int signature = this.blocksToHighlight.hashCode();
        if (signature == this.resolvedSignature) {
            return;
        }
        this.resolvedSignature = signature;
        this.resolvedBlocksToHighlight.clear();
        for (String id : this.blocksToHighlight) {
            Identifier parsed = Identifier.tryParse(id);
            if (parsed == null) {
                continue;
            }
            Block b = Registries.BLOCK.get(parsed);
            if (b != null) {
                this.resolvedBlocksToHighlight.add(b);
            }
        }
    }

    private void notifyBlockFound(BlockPos pos, String blockName) {
        if (BlockESP.mc.player != null) {
            ChatMessage.brandmessage("Найден блок " + blockName + " -> " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
        }
    }

    private static final class ScanTask {
        private final int basePlayerX;
        private final int basePlayerY;
        private final int basePlayerZ;
        private final int chunkRange;
        private final int yRange;
        private final double maxDistSq;

        private int offX;
        private int offZ;
        private int bx;
        private int bz;
        private int by;
        private int minY;
        private int maxY;
        private boolean columnReady = false;

        private WorldChunk currentChunk;
        private int chunkBaseX;
        private int chunkBaseZ;
        private boolean chunkReady = false;

        private final BlockPos.Mutable mutablePos = new BlockPos.Mutable();

        private ScanTask(BlockPos playerPos, int chunkRange, int yRange, double maxDistSq) {
            this.basePlayerX = playerPos.getX();
            this.basePlayerY = playerPos.getY();
            this.basePlayerZ = playerPos.getZ();
            this.chunkRange = chunkRange;
            this.yRange = yRange;
            this.maxDistSq = maxDistSq;
            this.offX = -chunkRange;
            this.offZ = -chunkRange;
        }

        private boolean step(BlockESP owner, BlockPos playerPos) {
            if (BlockESP.mc.world == null || BlockESP.mc.player == null) {
                return false;
            }
            while (true) {
                if (!this.chunkReady) {
                    int chunkX = (this.basePlayerX >> 4) + this.offX;
                    int chunkZ = (this.basePlayerZ >> 4) + this.offZ;
                    if (!BlockESP.mc.world.getChunkManager().isChunkLoaded(chunkX, chunkZ)) {
                        if (!this.advanceChunk()) {
                            return false;
                        }
                        continue;
                    }
                    WorldChunk chunk = BlockESP.mc.world.getChunkManager().getWorldChunk(chunkX, chunkZ);
                    if (chunk == null) {
                        if (!this.advanceChunk()) {
                            return false;
                        }
                        continue;
                    }
                    this.currentChunk = chunk;
                    this.chunkBaseX = chunk.getPos().x << 4;
                    this.chunkBaseZ = chunk.getPos().z << 4;
                    this.chunkReady = true;
                    this.bx = 0;
                    this.bz = 0;
                    this.columnReady = false;
                }

                if (!this.columnReady) {
                    int worldX = this.chunkBaseX + this.bx;
                    int worldZ = this.chunkBaseZ + this.bz;
                    this.minY = Math.max(BlockESP.mc.world.getBottomY(), this.basePlayerY - this.yRange);
                    this.maxY = Math.min(BlockESP.mc.world.getTopY(Heightmap.Type.WORLD_SURFACE, worldX, worldZ), this.basePlayerY + this.yRange);
                    this.by = this.minY;
                    this.columnReady = true;
                }

                if (this.by > this.maxY) {
                    this.columnReady = false;
                    if (!this.advanceColumn()) {
                        this.chunkReady = false;
                        this.currentChunk = null;
                        if (!this.advanceChunk()) {
                            return false;
                        }
                    }
                    continue;
                }

                int x = this.chunkBaseX + this.bx;
                int y = this.by++;
                int z = this.chunkBaseZ + this.bz;

                this.mutablePos.set(x, y, z);
                double dist = BlockESP.mc.player.squaredDistanceTo((double)x + 0.5, (double)y + 0.5, (double)z + 0.5);
                if (dist > this.maxDistSq) {
                    return true;
                }
                BlockState state = BlockESP.mc.world.getBlockState(this.mutablePos);
                Block block = state.getBlock();
                if (!owner.resolvedBlocksToHighlight.contains(block)) {
                    return true;
                }

                BlockPos immutable = this.mutablePos.toImmutable();
                if (!owner.renderBlocks.containsKey(immutable)) {
                    owner.renderBlocks.put(immutable, state);
                }
                if (owner.notifyInChat.isValue() && !owner.notifiedBlocks.contains(immutable)) {
                    String blockName = Registries.BLOCK.getId(block).toString();
                    owner.notifyBlockFound(immutable, blockName);
                    owner.notifiedBlocks.add(immutable);
                }
                return true;
            }
        }

        private boolean advanceColumn() {
            ++this.bz;
            if (this.bz < 16) {
                return true;
            }
            this.bz = 0;
            ++this.bx;
            return this.bx < 16;
        }

        private boolean advanceChunk() {
            ++this.offZ;
            if (this.offZ <= this.chunkRange) {
                return true;
            }
            this.offZ = -this.chunkRange;
            ++this.offX;
            return this.offX <= this.chunkRange;
        }
    }
}


