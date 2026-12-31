package dev.eternalblade2.registry;

import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.armor.EternalArmor;
import dev.eternalblade2.armor.EternalArmorItem;
import dev.eternalblade2.item.EternalBladeItem;
import dev.eternalblade2.item.EterniumPaxelItem;
import dev.eternalblade2.item.LoreItem;
import dev.eternalblade2.relic.Relic;
import dev.eternalblade2.relic.RelicItem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The companion mod's items: the Eternal gear the player starts with, and the Relics its Crown carries. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EternalBlade2.MODID);

    /** The nine Relics, by Relic: their perks reach the player through the Eternal Crown (relic/Relics). */
    public static final Map<Relic, DeferredItem<RelicItem>> RELICS = new EnumMap<>(Relic.class);
    /** How the Eternal Armor looks worn (assets/eternalblade2/equipment/eternium.json). */
    public static final ResourceKey<EquipmentAsset> ETERNIUM_ARMOR = ResourceKey.create(EquipmentAssets.ROOT_ID, EternalBlade2.id("eternium"));
    /** The Eternal Armor's pieces by slot: a full set takes hits on the chestplate's shield first (armor/EternalShield). */
    public static final Map<EquipmentSlot, DeferredItem<EternalArmorItem>> ETERNAL_ARMOR = new EnumMap<>(EquipmentSlot.class);
    /** The Eternal Blade (item/EternalBladeItem). */
    public static final DeferredItem<EternalBladeItem> ETERNAL_BLADE;
    /** The Eternium Paxel (item/EterniumPaxelItem). */
    public static final DeferredItem<EterniumPaxelItem> ETERNIUM_PAXEL;
    /** Entropy's orders to the Stoker, dropped when it falls: they point to the Hoard. */
    public static final DeferredItem<LoreItem> STOKER_ORDERS = ITEMS.registerItem("stoker_orders", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** Entropy's orders to the Quartermaster, dropped when it falls: they point to the Drowned Foundry. */
    public static final DeferredItem<LoreItem> QUARTERMASTER_ORDERS = ITEMS.registerItem("quartermaster_orders", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** Entropy's orders to the Drowned Smith, dropped when it falls: they point to the Crucible. */
    public static final DeferredItem<LoreItem> SMITH_ORDERS = ITEMS.registerItem("smith_orders", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** Entropy's orders to the Crucible Lord, dropped when it falls: they point to the Sealed Garden. */
    public static final DeferredItem<LoreItem> CRUCIBLE_ORDERS = ITEMS.registerItem("crucible_orders", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** Entropy's orders to the Gardener, dropped when it falls: they point to the Menagerie. */
    public static final DeferredItem<LoreItem> GARDENER_ORDERS = ITEMS.registerItem("gardener_orders", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** Entropy's orders to the Beastmaster, dropped when it falls: they point to the Bastion. */
    public static final DeferredItem<LoreItem> BEASTMASTER_ORDERS = ITEMS.registerItem("beastmaster_orders", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** Entropy's orders to the Wayfinder, dropped when it falls: they point to the Signal Spire. */
    public static final DeferredItem<LoreItem> WAYFINDER_ORDERS = ITEMS.registerItem("wayfinder_orders", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** Entropy's orders to the Siegebreaker, dropped when it falls: they point to the Waystation. */
    public static final DeferredItem<LoreItem> SIEGEBREAKER_ORDERS = ITEMS.registerItem("siegebreaker_orders", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** The Quartermaster's key, dropped when it falls: the strongbox in its counting room opens only to it (fold/Hoard). */
    public static final DeferredItem<LoreItem> QUARTERMASTER_KEY = ITEMS.registerItem("quartermaster_key", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());
    /** Each general's Core (vault/General): given to every player who fought it, the key to its fortress's vault. */
    public static final java.util.Map<dev.eternalblade2.vault.General, DeferredItem<LoreItem>> CORES = new java.util.EnumMap<>(dev.eternalblade2.vault.General.class);

    /** The gate's pylons (gate/Gate), one from each fortress's work, set on the Signal Spire's sockets. */
    public static final java.util.Map<dev.eternalblade2.vault.General, DeferredItem<LoreItem>> PYLONS = new java.util.EnumMap<>(dev.eternalblade2.vault.General.class);

    static {
        for (dev.eternalblade2.vault.General general : dev.eternalblade2.vault.General.values()) {
            CORES.put(general, ITEMS.registerItem(general.id() + "_core", LoreItem::new,
                    () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
            PYLONS.put(general, ITEMS.registerItem(general.id() + "_pylon", LoreItem::new,
                    () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));
        }
    }

    /** The gate lattice and its parts (the Crucible's pylon): a recipe hundreds of steps deep. */
    public static final DeferredItem<LoreItem> LATTICE_STRUT = ITEMS.registerItem("lattice_strut", LoreItem::new, () -> new Item.Properties());
    public static final DeferredItem<LoreItem> LATTICE_NODE = ITEMS.registerItem("lattice_node", LoreItem::new, () -> new Item.Properties());
    public static final DeferredItem<LoreItem> LATTICE_FRAME = ITEMS.registerItem("lattice_frame", LoreItem::new, () -> new Item.Properties());
    public static final DeferredItem<LoreItem> GATE_LATTICE = ITEMS.registerItem("gate_lattice", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    /** The Fold's blocks (registry/ModBlocks). */
    public static final DeferredItem<BlockItem> ASH = ITEMS.registerSimpleBlockItem(ModBlocks.ASH);
    public static final DeferredItem<BlockItem> ASHSTONE = ITEMS.registerSimpleBlockItem(ModBlocks.ASHSTONE);
    public static final DeferredItem<BlockItem> CINDERS = ITEMS.registerSimpleBlockItem(ModBlocks.CINDERS);
    public static final DeferredItem<BlockItem> FUSED_ASH = ITEMS.registerSimpleBlockItem(ModBlocks.FUSED_ASH);
    public static final DeferredItem<BlockItem> GLOW_CRYSTAL = ITEMS.registerSimpleBlockItem(ModBlocks.GLOW_CRYSTAL);
    public static final DeferredItem<BlockItem> SEAMSTONE = ITEMS.registerSimpleBlockItem(ModBlocks.SEAMSTONE);
    public static final DeferredItem<BlockItem> RIFT = ITEMS.registerSimpleBlockItem(ModBlocks.RIFT);
    public static final DeferredItem<BlockItem> GLOW_SHARD = ITEMS.registerSimpleBlockItem(ModBlocks.GLOW_SHARD);
    public static final DeferredItem<BlockItem> THORNBRIAR = ITEMS.registerSimpleBlockItem(ModBlocks.THORNBRIAR);
    public static final DeferredItem<BlockItem> MERIDIAN_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.MERIDIAN_STONE);
    public static final DeferredItem<BlockItem> MERIDIAN_BRICKS = ITEMS.registerSimpleBlockItem(ModBlocks.MERIDIAN_BRICKS);
    public static final DeferredItem<BlockItem> FOLD_STONE = ITEMS.registerSimpleBlockItem(ModBlocks.FOLD_STONE);
    public static final DeferredItem<BlockItem> FOLD_BRICKS = ITEMS.registerSimpleBlockItem(ModBlocks.FOLD_BRICKS);
    public static final DeferredItem<BlockItem> FOLD_TILES = ITEMS.registerSimpleBlockItem(ModBlocks.FOLD_TILES);
    public static final DeferredItem<BlockItem> RELAY = ITEMS.registerSimpleBlockItem(ModBlocks.RELAY);
    public static final DeferredItem<BlockItem> TRANSMITTER = ITEMS.registerSimpleBlockItem(ModBlocks.TRANSMITTER);
    /** The Herald's glyph (fold/Glyph): only what it looks like in flight. */
    public static final DeferredItem<Item> GLYPH = ITEMS.registerSimpleItem("glyph");
    /** Entropy's last order, carried by the Herald and dropped when it falls: the failsafe's words. */
    public static final DeferredItem<LoreItem> LAST_ORDER = ITEMS.registerItem("last_order", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    /** The plans for the way out, sent to Ada by the Signal Spire's transmitter and given to every player. */
    public static final DeferredItem<LoreItem> THE_WAY_OUT = ITEMS.registerItem("the_way_out", LoreItem::new,
            () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    public static final DeferredItem<BlockItem> REMAKER = ITEMS.registerSimpleBlockItem(ModBlocks.REMAKER);
    /** The trials' pieces (trial/): blocks to build arenas with, a charge (only what one looks like) and the sun lamp. */
    public static final DeferredItem<BlockItem> WARD = ITEMS.registerSimpleBlockItem(ModBlocks.WARD);
    public static final DeferredItem<BlockItem> BANK = ITEMS.registerSimpleBlockItem(ModBlocks.BANK);
    public static final DeferredItem<BlockItem> PEDESTAL = ITEMS.registerSimpleBlockItem(ModBlocks.PEDESTAL);
    public static final DeferredItem<BlockItem> LEDGER = ITEMS.registerSimpleBlockItem(ModBlocks.LEDGER);
    /** A clerk's quill (fold/Clerk): only what one looks like in flight. */
    public static final DeferredItem<Item> QUILL = ITEMS.registerSimpleItem("quill");
    /** A Wayfinder's rune as it burns over its lantern (fold/Wayfinder's trial): drawn, never held; its custom model data picks the rune. */
    public static final DeferredItem<Item> WAY_RUNE = ITEMS.registerSimpleItem("way_rune");
    /** What the eternal animals give (animal/). */
    public static final DeferredItem<Item> ASHWOOL = ITEMS.registerSimpleItem("ashwool");
    public static final DeferredItem<Item> SHELL_SHARD = ITEMS.registerSimpleItem("shell_shard");
    public static final DeferredItem<Item> CINDER_HIDE = ITEMS.registerItem("cinder_hide", Item::new, () -> new Item.Properties().fireResistant());
    public static final DeferredItem<Item> SILICON = ITEMS.registerSimpleItem("silicon");
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> ASHGRAZER_SPAWN_EGG = spawnEgg("ashgrazer", ModEntities.ASHGRAZER);
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> GLASSBACK_SPAWN_EGG = spawnEgg("glassback", ModEntities.GLASSBACK);
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> LANTERNMOTH_SPAWN_EGG = spawnEgg("lanternmoth", ModEntities.LANTERNMOTH);
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> TIDESKATE_SPAWN_EGG = spawnEgg("tideskate", ModEntities.TIDESKATE);
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> CINDER_GOAT_SPAWN_EGG = spawnEgg("cinder_goat", ModEntities.CINDER_GOAT);
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> STORMFINCH_SPAWN_EGG = spawnEgg("stormfinch", ModEntities.STORMFINCH);
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> ENTROPY_ZOMBIE_SPAWN_EGG = spawnEgg("entropy_zombie", ModEntities.ENTROPY_ZOMBIE);
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> ENTROPY_SKELETON_SPAWN_EGG = spawnEgg("entropy_skeleton", ModEntities.ENTROPY_SKELETON);
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> ENTROPY_BLAZE_SPAWN_EGG = spawnEgg("entropy_blaze", ModEntities.ENTROPY_BLAZE);
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> RESONATOR_SPAWN_EGG = spawnEgg("resonator", ModEntities.RESONATOR);

    public static final DeferredItem<Item> CHARGE = ITEMS.registerSimpleItem("charge");
    public static final DeferredItem<dev.eternalblade2.trial.BurdenItem> SUN_LAMP = ITEMS.registerItem("sun_lamp",
            dev.eternalblade2.trial.BurdenItem::new, () -> new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<BlockItem> TIDE_VEIL = ITEMS.registerSimpleBlockItem(ModBlocks.TIDE_VEIL);
    public static final DeferredItem<BlockItem> FEED_VALVE = ITEMS.registerSimpleBlockItem(ModBlocks.FEED_VALVE);
    public static final DeferredItem<BlockItem> SENTRY = ITEMS.registerSimpleBlockItem(ModBlocks.SENTRY);
    public static final DeferredItem<BlockItem> STILLED_WATER = ITEMS.registerSimpleBlockItem(ModBlocks.STILLED_WATER);
    public static final DeferredItem<BlockItem> STILLED_FOAM = ITEMS.registerSimpleBlockItem(ModBlocks.STILLED_FOAM);

    static {
        for (Relic relic : Relic.values()) {
            var item = ITEMS.registerItem(relic.id(), props -> new RelicItem(relic, props),
                    () -> new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant());
            RELICS.put(relic, item);
            relic.bind(item);
        }
        for (var entry : Map.of("eternal_crown", EquipmentSlot.HEAD, "eternal_chestplate", EquipmentSlot.CHEST,
                "eternal_leggings", EquipmentSlot.LEGS, "eternal_boots", EquipmentSlot.FEET).entrySet()) {
            EquipmentSlot slot = entry.getValue();
            ETERNAL_ARMOR.put(slot, ITEMS.registerItem(entry.getKey(), props -> new EternalArmorItem(slot, props),
                    () -> EternalArmor.properties(slot)));
        }
        ETERNAL_BLADE = ITEMS.registerItem("eternal_blade", EternalBladeItem::new, EternalBladeItem::properties);
        ETERNIUM_PAXEL = ITEMS.registerItem("eternium_paxel", EterniumPaxelItem::new, EterniumPaxelItem::properties);
    }

    private ModItems() {}

    private static DeferredItem<net.minecraft.world.item.SpawnEggItem> spawnEgg(String animal,
            net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, ? extends net.minecraft.world.entity.EntityType<?>> type) {
        return ITEMS.registerItem(animal + "_spawn_egg", net.minecraft.world.item.SpawnEggItem::new, () -> new Item.Properties().spawnEgg(type.get()));
    }
}
