

package pryaniki.mixin;

import net.minecraft.block.spawner.MobSpawnerLogic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value={MobSpawnerLogic.class})
public interface MobSpawnerLogicAccessor {
    @Accessor(value="spawnDelay")
    public int getSpawnDelay();
}



