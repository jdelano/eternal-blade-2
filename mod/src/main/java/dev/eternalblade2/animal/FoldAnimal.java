package dev.eternalblade2.animal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.tags.FluidTags;
import org.jspecify.annotations.Nullable;

/**
 * What the Fold's eternal animals share (DESIGN.md, "Eternal animals"): creatures the unmaking couldn't finish, each
 * feeding a resource loop. They breed as any animal does, on their own food, and spawn in their own biome
 * ({@link EternalAnimals} sets that up). A shed animal (a Glassback's shards, a Lanternmoth's dust) drops what it sheds
 * now and then, as a chicken lays.
 */
public abstract class FoldAnimal extends Animal {
    /** Ticks to its next shedding; unused by those that shed nothing. */
    protected int shedTime;

    protected FoldAnimal(EntityType<? extends FoldAnimal> type, Level level) {
        super(type, level);
        shedTime = nextShed();
    }

    /** How long until it sheds again: five to ten minutes, as a chicken lays. */
    protected int nextShed() {
        return random.nextInt(6000) + 6000;
    }

    /** What it sheds, dropped where it stands; nothing for most. */
    protected void shed(ServerLevel level) {}

    /** Whether it sheds anything at all. */
    protected boolean sheds() {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (sheds() && level() instanceof ServerLevel level && isAlive() && !isBaby() && --shedTime <= 0) {
            shed(level);
            shedTime = nextShed();
        }
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return getType().create(level, EntitySpawnReason.BREEDING) instanceof AgeableMob child ? child : null;
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (sheds()) output.putInt("ShedTime", shedTime);
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getInt("ShedTime").ifPresent(time -> shedTime = time);
    }

    /** On solid ground, in daylight or lamplight (as any animal), on the Fold's own ground rather than grass. */
    public static boolean checkGroundSpawn(EntityType<? extends Animal> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos,
            RandomSource random) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                && (EntitySpawnReason.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > 8);
    }

    /** On solid ground in the dark: the Lightless's own, where no light ever comes. */
    public static boolean checkDarkSpawn(EntityType<? extends Animal> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos,
            RandomSource random) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) && level.getBlockState(pos).isAir();
    }

    /** In open water with more water over it. */
    public static boolean checkWaterSpawn(EntityType<? extends Animal> type, LevelAccessor level, EntitySpawnReason reason, BlockPos pos,
            RandomSource random) {
        FluidState here = level.getFluidState(pos), above = level.getFluidState(pos.above());
        return here.is(FluidTags.WATER) && above.is(FluidTags.WATER) && pos.getY() < level.getSeaLevel() + 2;
    }
}
