package dev.eternalblade2.mixin;

import dev.eternalblade2.fold.Waves;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * While the failsafe's wave is at a fortress, its power is cut: nothing in it that works by itself runs (fold/Waves).
 * The chunk asks this before ticking each block entity, and nothing else asks it.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkWaveMixin {
    @Shadow
    @Final
    private Level level;

    @Inject(method = "isTicking", at = @At("HEAD"), cancellable = true)
    private void eternalblade2$cutByWave(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (Waves.isCut(level, pos)) cir.setReturnValue(false);
    }
}
