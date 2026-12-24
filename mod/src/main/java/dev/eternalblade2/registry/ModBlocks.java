package dev.eternalblade2.registry;

import dev.eternalblade2.EternalBlade2;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(EternalBlade2.MODID);

    /** The Ashen Reach's ground: grey ash that falls like sand. */
    public static final DeferredBlock<ColoredFallingBlock> ASH = BLOCKS.registerBlock("ash",
            props -> new ColoredFallingBlock(new ColorRGBA(0xFFA8A39C), props),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.SNARE)
                    .strength(0.5F).sound(SoundType.SAND));
    /** Ash pressed into rock: the Fold's stone, under the Ashen Reach's ash. */
    public static final DeferredBlock<Block> ASHSTONE = BLOCKS.registerSimpleBlock("ashstone", () -> stone(MapColor.COLOR_GRAY, 1.5F));
    /** What the Meridian built their towns of, in The Eternal Blade; their ruins stand in the Ashen Reach. */
    public static final DeferredBlock<Block> MERIDIAN_STONE = BLOCKS.registerSimpleBlock("meridian_stone", () -> stone(MapColor.COLOR_BLUE, 2.0F));
    public static final DeferredBlock<Block> MERIDIAN_BRICKS = BLOCKS.registerSimpleBlock("meridian_bricks", () -> stone(MapColor.COLOR_BLUE, 2.0F));

    private ModBlocks() {}

    private static BlockBehaviour.Properties stone(MapColor color, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(hardness, 6.0F).sound(SoundType.TUFF);
    }
}
