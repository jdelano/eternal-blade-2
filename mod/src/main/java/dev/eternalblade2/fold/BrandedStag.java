package dev.eternalblade2.fold;

import dev.eternalblade2.trial.Stray;
import dev.eternalblade2.trial.Trial;
import dev.eternalblade2.trial.Trials;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * One of the Beastmaster's branded stags (DESIGN.md, "The trials": the brands): Gale stock, harmless and skittish, the
 * Beastmaster's brand burning on its flank. A wanderer ({@link Stray}): it shies from players, so it's herded. Once it
 * has bolted out of the pen it was let out of, a pen it's driven into has its gate swing shut behind it; killed in a
 * pen, the Beastmaster reels ({@link Beastmaster#onWandererKilled}).
 */
public class BrandedStag extends Stray {
    private boolean leftPen;

    public BrandedStag(EntityType<? extends BrandedStag> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || tickCount % 5 != 0) return;
        Trial trial = Trials.at(level, position());
        if (trial == null || !(trial.host() instanceof Beastmaster beastmaster)) return;
        Menagerie.Pen pen = beastmaster.penAt(position());
        if (pen == null) {
            leftPen = true;
            return;
        }
        if (!leftPen) return;
        BlockState gate = level.getBlockState(pen.gate());
        if (gate.getBlock() instanceof FenceGateBlock && gate.getValue(FenceGateBlock.OPEN)) {
            level.setBlockAndUpdate(pen.gate(), gate.setValue(FenceGateBlock.OPEN, false));
            level.playSound(null, pen.gate(), SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 2.0F, 0.8F);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("left_pen", leftPen);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        leftPen = input.getBooleanOr("left_pen", false);
    }
}
