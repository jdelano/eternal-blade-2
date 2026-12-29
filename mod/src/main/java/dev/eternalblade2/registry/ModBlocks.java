package dev.eternalblade2.registry;

import dev.eternalblade2.fold.TideVeilBlock;
import dev.eternalblade2.fold.FeedValveBlock;
import dev.eternalblade2.fold.SentryBlock;
import dev.eternalblade2.fold.TransmitterBlock;
import dev.eternalblade2.fold.GlowShardBlock;
import dev.eternalblade2.fold.ThornbriarBlock;
import dev.eternalblade2.fold.RemakerBlock;
import net.minecraft.world.level.block.HalfTransparentBlock;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.RelayBlock;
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
    /** The Cinderfields' ground: dark, still-warm cinders that fall like gravel. */
    public static final DeferredBlock<ColoredFallingBlock> CINDERS = BLOCKS.registerBlock("cinders",
            props -> new ColoredFallingBlock(new ColorRGBA(0xFF3A2C28), props),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.SNARE)
                    .strength(0.6F).sound(SoundType.GRAVEL));
    /** Ash pressed into rock: the Fold's stone, under the Ashen Reach's ash. */
    public static final DeferredBlock<Block> ASHSTONE = BLOCKS.registerSimpleBlock("ashstone", () -> stone(MapColor.COLOR_GRAY, 1.5F));
    /** What the Meridian built their towns of, in The Eternal Blade; their ruins stand in the Ashen Reach. */
    public static final DeferredBlock<Block> MERIDIAN_STONE = BLOCKS.registerSimpleBlock("meridian_stone", () -> stone(MapColor.COLOR_BLUE, 2.0F));
    public static final DeferredBlock<Block> MERIDIAN_BRICKS = BLOCKS.registerSimpleBlock("meridian_bricks", () -> stone(MapColor.COLOR_BLUE, 2.0F));

    /**
     * Entropy's own stone, its seams glowing violet: the fortresses its generals hold are built of it, and the unmaking
     * can't touch it, so it can't be broken.
     */
    public static final DeferredBlock<Block> FOLD_STONE = BLOCKS.registerSimpleBlock("fold_stone", () -> fold(MapColor.COLOR_BLACK).sound(SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> FOLD_BRICKS = BLOCKS.registerSimpleBlock("fold_bricks", () -> fold(MapColor.COLOR_BLACK));
    /** Gold tiles with glowing studs: the fortresses' floors where it matters, easy to tell from their dark walls. */
    public static final DeferredBlock<Block> FOLD_TILES = BLOCKS.registerSimpleBlock("fold_tiles", () -> fold(MapColor.SAND).lightLevel(state -> 7));
    /**
     * The Static Sea's waves, frozen mid-break: water stilled into a clear, glassy solid, and the white of their crests.
     * Like ice, they show no faces against each other and drop only to Silk Touch, but they don't melt.
     */
    public static final DeferredBlock<HalfTransparentBlock> STILLED_WATER = BLOCKS.registerBlock("stilled_water", HalfTransparentBlock::new,
            () -> stilled(MapColor.ICE));
    public static final DeferredBlock<HalfTransparentBlock> STILLED_FOAM = BLOCKS.registerBlock("stilled_foam", HalfTransparentBlock::new,
            () -> stilled(MapColor.SNOW));
    /** The Drowned Foundry's gate (fold/TideVeilBlock): players pass, the sea doesn't. Like the Fold's stone, it can't be broken. */
    public static final DeferredBlock<TideVeilBlock> TIDE_VEIL = BLOCKS.registerBlock("tide_veil", TideVeilBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).noCollision().noOcclusion().strength(-1.0F, 3600000.0F)
                    .noLootTable().sound(SoundType.GLASS).lightLevel(state -> 6).isValidSpawn((state, level, pos, type) -> false)
                    .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false));
    /** The Glow's ground: ash fused to a pale glass by its light. */
    public static final DeferredBlock<Block> FUSED_ASH = BLOCKS.registerBlock("fused_ash", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).requiresCorrectToolForDrops().strength(1.2F, 4.0F)
                    .sound(SoundType.GLASS));
    /** The Seam's ground: the Fold's wall itself, black glassy stone veined with faint light. */
    public static final DeferredBlock<Block> SEAMSTONE = BLOCKS.registerBlock("seamstone", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(3.0F, 9.0F)
                    .sound(SoundType.DEEPSLATE));
    /**
     * A rift in the Fold's wall, in the Seam (fold/SeamFeature): home glimpsed through it, a bright window onto blue sky
     * and green hills. It can't be broken or passed through.
     */
    public static final DeferredBlock<Block> RIFT = BLOCKS.registerBlock("rift", Block::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.AMETHYST).lightLevel(state -> 15).emissiveRendering((state, level, pos) -> true)
                    .isValidSpawn((state, level, pos, type) -> false));
    /** The Glow's crystal (fold/GlowFeature): it glows, and light shows through it. */
    public static final DeferredBlock<HalfTransparentBlock> GLOW_CRYSTAL = BLOCKS.registerBlock("glow_crystal", HalfTransparentBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).requiresCorrectToolForDrops().strength(1.5F)
                    .sound(SoundType.AMETHYST).lightLevel(state -> 12).noOcclusion().isValidSpawn((state, level, pos, type) -> false)
                    .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                    .isViewBlocking((state, level, pos) -> false));
    /** A sliver of the Glow's crystal standing up out of its ground (fold/GlowShardBlock). */
    public static final DeferredBlock<GlowShardBlock> GLOW_SHARD = BLOCKS.registerBlock("glow_shard", GlowShardBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).noCollision().instabreak()
                    .sound(SoundType.SMALL_AMETHYST_BUD).lightLevel(state -> 7).offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    /** Thornbriar, sprouted where the Gardener's seed pods land (fold/ThornbriarBlock); it withers by itself. */
    public static final DeferredBlock<ThornbriarBlock> THORNBRIAR = BLOCKS.registerBlock("thornbriar", ThornbriarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollision().instabreak().noLootTable()
                    .sound(SoundType.SWEET_BERRY_BUSH).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    /** The Crucible's feed valves (fold/FeedValveBlock): open, they feed the Crucible Lord. Like the Fold's stone, they can't be broken. */
    public static final DeferredBlock<FeedValveBlock> FEED_VALVE = BLOCKS.registerBlock("feed_valve", FeedValveBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.METAL).lightLevel(state -> state.getValue(FeedValveBlock.CALL) > 0 ? 15 : state.getValue(FeedValveBlock.OPEN) ? 12 : 2));
    /** The Bastion's sentries (fold/SentryBlock): bolt-throwers on its walls, Entropy's or turned. They can't be broken. */
    public static final DeferredBlock<SentryBlock> SENTRY = BLOCKS.registerBlock("sentry", SentryBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.METAL).lightLevel(state -> 7));
    /** The Drowned Foundry's Remaker (fold/RemakerBlock): ash and power in, materials out. */
    public static final DeferredBlock<RemakerBlock> REMAKER = BLOCKS.registerBlock("remaker", RemakerBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops().strength(3.5F)
                    .sound(SoundType.METAL).lightLevel(state -> state.getValue(RemakerBlock.LIT) ? 9 : 0));
    /** The Signal Spire's transmitter (fold/TransmitterBlock): fed power once the Herald falls, it sends the plans for the way out. */
    public static final DeferredBlock<TransmitterBlock> TRANSMITTER = BLOCKS.registerBlock("transmitter", TransmitterBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.METAL).lightLevel(state -> state.getValue(TransmitterBlock.LIT) ? 15 : 4));
    /** Ada's relay, in the Stokehold (fold/RelayBlock): fed power, it lets her through clearly. */
    public static final DeferredBlock<RelayBlock> RELAY = BLOCKS.registerBlock("relay", RelayBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.METAL).lightLevel(state -> state.getValue(RelayBlock.LIT) ? 10 : 0));

    /** The trials' pieces (trial/): wards and vent grates, the bank, and the sun lamp's pedestal. Like the Fold's stone, they can't be broken. */
    /** The gate's pylon sockets (gate/PylonSocketBlock), round the Signal Spire's ring: can't be broken. */
    public static final DeferredBlock<dev.eternalblade2.gate.PylonSocketBlock> PYLON_SOCKET = BLOCKS.registerBlock("pylon_socket", dev.eternalblade2.gate.PylonSocketBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                    .sound(SoundType.AMETHYST).isValidSpawn((state, level, pos, type) -> false)
                    .lightLevel(state -> switch (state.getValue(dev.eternalblade2.gate.PylonSocketBlock.STAGE)) { case LIT -> 15; case BUILT -> 6; default -> 3; }));
    /** The gate's arch's battery (gate/GateBatteryBlock): takes power; can't be broken. */
    public static final DeferredBlock<dev.eternalblade2.gate.GateBatteryBlock> GATE_BATTERY = BLOCKS.registerBlock("gate_battery", dev.eternalblade2.gate.GateBatteryBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.NETHERITE_BLOCK).lightLevel(state -> 9).isValidSpawn((state, level, pos, type) -> false));
    /** The gate's light (gate/GateLightBlock), filling the arch once it has opened wide. */
    public static final DeferredBlock<dev.eternalblade2.gate.GateLightBlock> GATE_LIGHT = BLOCKS.registerBlock("gate_light", dev.eternalblade2.gate.GateLightBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                    .lightLevel(state -> 15).sound(SoundType.AMETHYST).isValidSpawn((state, level, pos, type) -> false));
    /** A vault's door (vault/CoreLockBlock): keyed to one general's Core; can't be broken. */
    public static final DeferredBlock<dev.eternalblade2.vault.CoreLockBlock> CORE_LOCK = BLOCKS.registerBlock("core_lock", dev.eternalblade2.vault.CoreLockBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.NETHERITE_BLOCK).lightLevel(state -> 6).isValidSpawn((state, level, pos, type) -> false));
    public static final DeferredBlock<dev.eternalblade2.trial.WardBlock> WARD = BLOCKS.registerBlock("ward", dev.eternalblade2.trial.WardBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.DEEPSLATE).lightLevel(state -> state.getValue(dev.eternalblade2.trial.WardBlock.LIT) ? 12 : 4)
                    .isValidSpawn((state, level, pos, type) -> false));
    public static final DeferredBlock<dev.eternalblade2.trial.BankBlock> BANK = BLOCKS.registerBlock("bank", dev.eternalblade2.trial.BankBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.DEEPSLATE).lightLevel(state -> state.getValue(dev.eternalblade2.trial.BankBlock.LIT) ? 13 : 3));
    /** The Hoard's ledger stands: banks too, taking the tallies its clerks drop (fold/Quartermaster's trial). */
    public static final DeferredBlock<dev.eternalblade2.trial.BankBlock> LEDGER = BLOCKS.registerBlock("ledger", dev.eternalblade2.trial.BankBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.WOOD).lightLevel(state -> state.getValue(dev.eternalblade2.trial.BankBlock.LIT) ? 10 : 0));
    /** The Drowned Smith's rivets (fold/RivetBlock), driven into the floor by its slam; they can't be broken. */
    public static final DeferredBlock<dev.eternalblade2.fold.RivetBlock> RIVET = BLOCKS.registerBlock("rivet", dev.eternalblade2.fold.RivetBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                    .sound(SoundType.METAL).lightLevel(state -> 4 + 3 * state.getValue(dev.eternalblade2.fold.RivetBlock.STAGE))
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
    public static final DeferredBlock<dev.eternalblade2.trial.PedestalBlock> PEDESTAL = BLOCKS.registerBlock("pedestal", dev.eternalblade2.trial.PedestalBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable()
                    .sound(SoundType.DEEPSLATE).lightLevel(state -> state.getValue(dev.eternalblade2.trial.PedestalBlock.FULL) ? 15 : 2));

    private ModBlocks() {}

    private static BlockBehaviour.Properties fold(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASEDRUM)
                .strength(-1.0F, 3600000.0F).noLootTable().isValidSpawn((state, level, pos, type) -> false);
    }

    private static BlockBehaviour.Properties stilled(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.5F).sound(SoundType.GLASS).noOcclusion()
                .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false);
    }

    private static BlockBehaviour.Properties stone(MapColor color, float hardness) {
        return BlockBehaviour.Properties.of().mapColor(color).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(hardness, 6.0F).sound(SoundType.TUFF);
    }
}
