

package pryaniki.mixin;

import net.minecraft.client.render.chunk.ChunkBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pryaniki.util.interfaces.IBuiltChunkAnimator;

@Mixin(value={ChunkBuilder.BuiltChunk.class})
public class MixinBuiltChunk
implements IBuiltChunkAnimator {
    @Unique
    private float animation = 100.0f;

    @Override
    public float getAnimation() {
        return this.animation;
    }

    @Override
    public void setAnimation(float value) {
        this.animation = value;
    }
}


