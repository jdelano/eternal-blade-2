package dev.eternalblade2;

import dev.eternalblade2.fold.Cinderfields;
import dev.eternalblade2.fold.Glow;
import dev.eternalblade2.fold.Gale;
import dev.eternalblade2.fold.Lightless;
import dev.eternalblade2.fold.Heights;
import dev.eternalblade2.fold.Seam;
import dev.eternalblade2.registry.ModMenus;
import com.mojang.logging.LogUtils;
import dev.eternalblade2.armor.ArmorStats;
import dev.eternalblade2.armor.EternalMekaSuit;
import dev.eternalblade2.item.ArcBladeUnit;
import dev.eternalblade2.item.Durability;
import dev.eternalblade2.item.EternalMekaTool;
import dev.eternalblade2.item.SwordStats;
import dev.eternalblade2.power.GearPower;
import dev.eternalblade2.fold.Blight;
import dev.eternalblade2.fold.StaticSea;
import dev.eternalblade2.fold.EnergyProbe;
import dev.eternalblade2.fold.Fold;
import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModBlockEntities;
import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.registry.ModComponents;
import dev.eternalblade2.registry.ModEffects;
import dev.eternalblade2.registry.ModEntities;
import dev.eternalblade2.registry.ModFeatures;
import dev.eternalblade2.registry.ModItems;
import dev.eternalblade2.registry.ModSounds;
import dev.eternalblade2.registry.ModTabs;
import dev.eternalblade2.relic.CrownCore;
import dev.eternalblade2.relic.RelicEvents;
import dev.eternalblade2.relic.RelicNet;
import dev.eternalblade2.story.Ada;
import dev.eternalblade2.story.KeptGear;
import dev.eternalblade2.story.StartingKit;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * The Eternal Blade 2: the companion mod for the modpack of the same name. See DESIGN.md at the repo's root.
 */
@Mod(EternalBlade2.MODID)
public final class EternalBlade2 {
    public static final String MODID = "eternalblade2";
    public static final Logger LOGGER = LogUtils.getLogger();

    public EternalBlade2(IEventBus modBus, ModContainer container) {
        // Registers the Arc Blade Unit's item too, so it has to come before the items are registered.
        ArcBladeUnit.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModBlockEntities.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModFeatures.FEATURES.register(modBus);
        ModFeatures.BIOME_SOURCES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModEntities.register(modBus);
        ModComponents.COMPONENTS.register(modBus);
        ModAttachments.ATTACHMENTS.register(modBus);
        ModTabs.TABS.register(modBus);
        ArmorStats.register(modBus);
        SwordStats.register(modBus, NeoForge.EVENT_BUS);
        Durability.register(modBus);
        EternalMekaSuit.register(modBus);
        EternalMekaTool.register(modBus);
        RelicEvents.register(NeoForge.EVENT_BUS);
        RelicNet.register(modBus);
        dev.eternalblade2.gate.SteppingOut.register(modBus);
        GearPower.register(modBus);
        CrownCore.register(NeoForge.EVENT_BUS);
        StartingKit.register(NeoForge.EVENT_BUS);
        dev.eternalblade2.story.Telling.register(modBus, NeoForge.EVENT_BUS);
        KeptGear.register(NeoForge.EVENT_BUS);
        Fold.register(NeoForge.EVENT_BUS);
        Blight.register(NeoForge.EVENT_BUS);
        StaticSea.register(NeoForge.EVENT_BUS);
        dev.eternalblade2.animal.EternalAnimals.register(modBus, NeoForge.EVENT_BUS);
        dev.eternalblade2.construct.Constructs.register(modBus);
        dev.eternalblade2.fold.Waves.register(NeoForge.EVENT_BUS);
        dev.eternalblade2.story.Milestones.register(NeoForge.EVENT_BUS);
        Cinderfields.register(NeoForge.EVENT_BUS);
        Glow.register(NeoForge.EVENT_BUS);
        Gale.register(NeoForge.EVENT_BUS);
        Lightless.register(NeoForge.EVENT_BUS);
        Heights.register(NeoForge.EVENT_BUS);
        Seam.register(NeoForge.EVENT_BUS);
        FortressSites.register(NeoForge.EVENT_BUS);
        EnergyProbe.register(NeoForge.EVENT_BUS);
        Ada.register(NeoForge.EVENT_BUS);
        dev.eternalblade2.trial.Trials.register(NeoForge.EVENT_BUS);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
