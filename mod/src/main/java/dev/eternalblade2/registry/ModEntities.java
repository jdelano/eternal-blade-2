package dev.eternalblade2.registry;

import dev.eternalblade2.fold.Slag;
import dev.eternalblade2.fold.CrucibleLord;
import dev.eternalblade2.fold.DrownedSmith;
import dev.eternalblade2.fold.Gardener;
import dev.eternalblade2.fold.Beastmaster;
import dev.eternalblade2.fold.Siegebreaker;
import dev.eternalblade2.fold.Wayfinder;
import dev.eternalblade2.fold.Herald;
import dev.eternalblade2.fold.Glyph;
import dev.eternalblade2.fold.WayfinderEcho;
import dev.eternalblade2.fold.SiegeShell;
import dev.eternalblade2.fold.SentryBolt;
import dev.eternalblade2.fold.SeedPod;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.entity.ArcBlade;
import dev.eternalblade2.fold.Crate;
import dev.eternalblade2.fold.Quartermaster;
import dev.eternalblade2.fold.Stoker;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(EternalBlade2.MODID);

    /** The Eternal Blade's Arc Blade, thrown by its Arc Blade Units (item/ArcBladeUnit). */
    public static final DeferredHolder<EntityType<?>, EntityType<ArcBlade>> ARC_BLADE = ENTITIES.registerEntityType("arc_blade",
            ArcBlade::new, MobCategory.MISC, builder -> builder.sized(0.5F, 0.5F).noSave().noSummon().noLootTable().fireImmune()
                    .clientTrackingRange(8).updateInterval(10));

    /** The Stokehold's general (fold/Stoker). */
    public static final DeferredHolder<EntityType<?>, EntityType<Stoker>> STOKER = ENTITIES.registerEntityType("stoker",
            Stoker::new, MobCategory.MONSTER, builder -> builder.sized(1.9F, 3.9F).fireImmune().clientTrackingRange(6));

    /** The Hoard's general (fold/Quartermaster), and the crates it throws (fold/Crate). */
    public static final DeferredHolder<EntityType<?>, EntityType<Quartermaster>> QUARTERMASTER = ENTITIES.registerEntityType("quartermaster",
            Quartermaster::new, MobCategory.MONSTER, builder -> builder.sized(1.6F, 3.4F).clientTrackingRange(6));
    public static final DeferredHolder<EntityType<?>, EntityType<Crate>> CRATE = ENTITIES.registerEntityType("crate",
            Crate::new, MobCategory.MISC, builder -> builder.sized(0.6F, 0.6F).noLootTable().clientTrackingRange(6).updateInterval(5));

    /** The Drowned Foundry's general (fold/DrownedSmith), and the slag it flings (fold/Slag). */
    public static final DeferredHolder<EntityType<?>, EntityType<DrownedSmith>> DROWNED_SMITH = ENTITIES.registerEntityType("drowned_smith",
            DrownedSmith::new, MobCategory.MONSTER, builder -> builder.sized(1.8F, 3.4F).clientTrackingRange(6));
    public static final DeferredHolder<EntityType<?>, EntityType<Slag>> SLAG = ENTITIES.registerEntityType("slag",
            Slag::new, MobCategory.MISC, builder -> builder.sized(0.5F, 0.5F).noLootTable().clientTrackingRange(6).updateInterval(5));

    /** The Quartermaster's clerks (fold/Clerk), the hiders of its trial. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.fold.Clerk>> CLERK = ENTITIES.registerEntityType("clerk",
            dev.eternalblade2.fold.Clerk::new, MobCategory.MONSTER, builder -> builder.sized(0.7F, 0.95F).clientTrackingRange(8));

    /** The Crucible's general (fold/CrucibleLord); it casts the Smith's slag. */
    public static final DeferredHolder<EntityType<?>, EntityType<CrucibleLord>> CRUCIBLE_LORD = ENTITIES.registerEntityType("crucible_lord",
            CrucibleLord::new, MobCategory.MONSTER, builder -> builder.sized(1.9F, 3.6F).fireImmune().clientTrackingRange(6));

    /** The Sealed Garden's general (fold/Gardener), and the seed pods it lobs (fold/SeedPod). */
    public static final DeferredHolder<EntityType<?>, EntityType<Gardener>> GARDENER = ENTITIES.registerEntityType("gardener",
            Gardener::new, MobCategory.MONSTER, builder -> builder.sized(1.2F, 3.3F).clientTrackingRange(6));
    public static final DeferredHolder<EntityType<?>, EntityType<SeedPod>> SEED_POD = ENTITIES.registerEntityType("seed_pod",
            SeedPod::new, MobCategory.MISC, builder -> builder.sized(0.4F, 0.4F).noLootTable().clientTrackingRange(6).updateInterval(5));

    /** The Menagerie's general (fold/Beastmaster). */
    public static final DeferredHolder<EntityType<?>, EntityType<Beastmaster>> BEASTMASTER = ENTITIES.registerEntityType("beastmaster",
            Beastmaster::new, MobCategory.MONSTER, builder -> builder.sized(1.8F, 3.2F).clientTrackingRange(6));

    /** The Bastion's general (fold/Siegebreaker), its mortar's shells (fold/SiegeShell), and the sentries' bolts (fold/SentryBolt). */
    public static final DeferredHolder<EntityType<?>, EntityType<Siegebreaker>> SIEGEBREAKER = ENTITIES.registerEntityType("siegebreaker",
            Siegebreaker::new, MobCategory.MONSTER, builder -> builder.sized(2.0F, 3.6F).clientTrackingRange(6));
    public static final DeferredHolder<EntityType<?>, EntityType<SiegeShell>> SIEGE_SHELL = ENTITIES.registerEntityType("siege_shell",
            SiegeShell::new, MobCategory.MISC, builder -> builder.sized(0.5F, 0.5F).noLootTable().clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<SentryBolt>> SENTRY_BOLT = ENTITIES.registerEntityType("sentry_bolt",
            SentryBolt::new, MobCategory.MISC, builder -> builder.sized(0.5F, 0.5F).noLootTable().clientTrackingRange(6).updateInterval(20));

    /** The Signal Spire's general (fold/Herald) and its glyphs (fold/Glyph). */
    public static final DeferredHolder<EntityType<?>, EntityType<Herald>> HERALD = ENTITIES.registerEntityType("herald",
            Herald::new, MobCategory.MONSTER, builder -> builder.sized(1.2F, 3.4F).fireImmune().clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<Glyph>> GLYPH = ENTITIES.registerEntityType("glyph",
            Glyph::new, MobCategory.MISC, builder -> builder.sized(0.6F, 0.6F).noLootTable().clientTrackingRange(8).updateInterval(2));

    /** The Waystation's general (fold/Wayfinder) and its echoes (fold/WayfinderEcho). */
    public static final DeferredHolder<EntityType<?>, EntityType<Wayfinder>> WAYFINDER = ENTITIES.registerEntityType("wayfinder",
            Wayfinder::new, MobCategory.MONSTER, builder -> builder.sized(1.0F, 3.1F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<WayfinderEcho>> WAYFINDER_ECHO = ENTITIES.registerEntityType("wayfinder_echo",
            WayfinderEcho::new, MobCategory.MONSTER, builder -> builder.sized(1.0F, 3.1F).noLootTable().clientTrackingRange(8));

    /** The trials' pieces (trial/): charges on the ground, the bearers that drop them and their bolts, the stray, and a set-down burden. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.trial.ChargeMote>> CHARGE_MOTE = ENTITIES.registerEntityType("charge_mote",
            dev.eternalblade2.trial.ChargeMote::new, MobCategory.MISC, builder -> builder.sized(0.4F, 0.4F).noSave().noLootTable()
                    .clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.trial.Bearer>> BEARER = ENTITIES.registerEntityType("bearer",
            dev.eternalblade2.trial.Bearer::new, MobCategory.MONSTER, builder -> builder.sized(0.6F, 1.95F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.trial.UnmakingBolt>> UNMAKING_BOLT = ENTITIES.registerEntityType("unmaking_bolt",
            dev.eternalblade2.trial.UnmakingBolt::new, MobCategory.MISC, builder -> builder.sized(0.4F, 0.4F).noLootTable()
                    .clientTrackingRange(6).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.trial.Stray>> STRAY = ENTITIES.registerEntityType("stray",
            dev.eternalblade2.trial.Stray::new, MobCategory.CREATURE, builder -> builder.sized(0.9F, 1.4F).clientTrackingRange(8));
    /** The Remnant (gate/Remnant), the last stand's foe. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.gate.Remnant>> REMNANT = ENTITIES.registerEntityType("remnant",
            dev.eternalblade2.gate.Remnant::new, MobCategory.MONSTER, builder -> builder.sized(1.8F, 4.2F).fireImmune().clientTrackingRange(10));
    /** The Beastmaster's branded stags (fold/BrandedStag), the wanderers of its trial. */
    /** Ada Vane at home, at her desk (home/AdaAtHome). */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.home.AdaAtHome>> ADA = ENTITIES.registerEntityType("ada",
            dev.eternalblade2.home.AdaAtHome::new, MobCategory.MISC, builder -> builder.sized(0.6F, 1.8F).eyeHeight(1.62F).noLootTable()
                    .fireImmune().clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.fold.BrandedStag>> BRANDED_STAG = ENTITIES.registerEntityType("branded_stag",
            dev.eternalblade2.fold.BrandedStag::new, MobCategory.CREATURE, builder -> builder.sized(0.9F, 1.4F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.trial.SetBurden>> SET_BURDEN = ENTITIES.registerEntityType("set_burden",
            dev.eternalblade2.trial.SetBurden::new, MobCategory.MISC, builder -> builder.sized(0.6F, 0.8F).noLootTable()
                    .clientTrackingRange(8).updateInterval(4));

    /** The Fold's eternal animals (animal/), DESIGN.md "Eternal animals". */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.animal.Ashgrazer>> ASHGRAZER = ENTITIES.registerEntityType("ashgrazer",
            dev.eternalblade2.animal.Ashgrazer::new, MobCategory.CREATURE, builder -> builder.sized(0.9F, 1.3F).eyeHeight(1.0F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.animal.Glassback>> GLASSBACK = ENTITIES.registerEntityType("glassback",
            dev.eternalblade2.animal.Glassback::new, MobCategory.CREATURE, builder -> builder.sized(0.8F, 0.65F).eyeHeight(0.4F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.animal.Lanternmoth>> LANTERNMOTH = ENTITIES.registerEntityType("lanternmoth",
            dev.eternalblade2.animal.Lanternmoth::new, MobCategory.CREATURE, builder -> builder.sized(0.6F, 0.5F).eyeHeight(0.3F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.animal.Tideskate>> TIDESKATE = ENTITIES.registerEntityType("tideskate",
            dev.eternalblade2.animal.Tideskate::new, MobCategory.CREATURE, builder -> builder.sized(1.4F, 0.5F).eyeHeight(0.3F)
                    .passengerAttachments(0.45F).clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.animal.CinderGoat>> CINDER_GOAT = ENTITIES.registerEntityType("cinder_goat",
            dev.eternalblade2.animal.CinderGoat::new, MobCategory.CREATURE, builder -> builder.sized(0.9F, 1.3F).eyeHeight(1.1F).fireImmune()
                    .clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.animal.Stormfinch>> STORMFINCH = ENTITIES.registerEntityType("stormfinch",
            dev.eternalblade2.animal.Stormfinch::new, MobCategory.CREATURE, builder -> builder.sized(0.4F, 0.45F).eyeHeight(0.35F).clientTrackingRange(10));

    /** Entropy's constructs (construct/), DESIGN.md "Entropy's constructs", and what they throw. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.construct.EntropyZombie>> ENTROPY_ZOMBIE = ENTITIES.registerEntityType(
            "entropy_zombie", dev.eternalblade2.construct.EntropyZombie::new, MobCategory.MONSTER, builder -> builder.sized(0.6F, 1.95F)
                    .eyeHeight(1.74F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.construct.EntropySkeleton>> ENTROPY_SKELETON = ENTITIES.registerEntityType(
            "entropy_skeleton", dev.eternalblade2.construct.EntropySkeleton::new, MobCategory.MONSTER, builder -> builder.sized(0.6F, 1.99F)
                    .eyeHeight(1.74F).clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.construct.EntropyBlaze>> ENTROPY_BLAZE = ENTITIES.registerEntityType(
            "entropy_blaze", dev.eternalblade2.construct.EntropyBlaze::new, MobCategory.MONSTER, builder -> builder.sized(0.6F, 1.8F).fireImmune()
                    .clientTrackingRange(8));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.construct.Resonator>> RESONATOR = ENTITIES.registerEntityType(
            "resonator", dev.eternalblade2.construct.Resonator::new, MobCategory.MONSTER, builder -> builder.sized(0.9F, 2.7F).eyeHeight(2.25F)
                    .fireImmune().clientTrackingRange(10));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.construct.EntropyBolt>> ENTROPY_BOLT = ENTITIES.registerEntityType(
            "entropy_bolt", dev.eternalblade2.construct.EntropyBolt::new, MobCategory.MISC, builder -> builder.sized(0.3125F, 0.3125F).noLootTable()
                    .clientTrackingRange(4).updateInterval(10));
    public static final DeferredHolder<EntityType<?>, EntityType<dev.eternalblade2.construct.ResonantArc>> RESONANT_ARC = ENTITIES.registerEntityType(
            "resonant_arc", dev.eternalblade2.construct.ResonantArc::new, MobCategory.MISC, builder -> builder.sized(0.75F, 0.75F).noLootTable()
                    .fireImmune().clientTrackingRange(8).updateInterval(10));

    private ModEntities() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(STOKER.get(), Stoker.createAttributes().build());
            event.put(QUARTERMASTER.get(), Quartermaster.createAttributes().build());
            event.put(DROWNED_SMITH.get(), DrownedSmith.createAttributes().build());
            event.put(CRUCIBLE_LORD.get(), CrucibleLord.createAttributes().build());
            event.put(GARDENER.get(), Gardener.createAttributes().build());
            event.put(BEASTMASTER.get(), Beastmaster.createAttributes().build());
            event.put(SIEGEBREAKER.get(), Siegebreaker.createAttributes().build());
            event.put(WAYFINDER.get(), Wayfinder.createAttributes().build());
            event.put(WAYFINDER_ECHO.get(), WayfinderEcho.createAttributes().build());
            event.put(HERALD.get(), Herald.createAttributes().build());
            event.put(BEARER.get(), dev.eternalblade2.trial.Bearer.createAttributes().build());
            event.put(STRAY.get(), dev.eternalblade2.trial.Stray.createAttributes().build());
            event.put(CLERK.get(), dev.eternalblade2.fold.Clerk.createAttributes().build());
            event.put(BRANDED_STAG.get(), dev.eternalblade2.trial.Stray.createAttributes().build());
            event.put(REMNANT.get(), dev.eternalblade2.gate.Remnant.createAttributes().build());
            event.put(ADA.get(), dev.eternalblade2.home.AdaAtHome.createAttributes().build());
            event.put(ASHGRAZER.get(), dev.eternalblade2.animal.Ashgrazer.createAttributes().build());
            event.put(GLASSBACK.get(), dev.eternalblade2.animal.Glassback.createAttributes().build());
            event.put(LANTERNMOTH.get(), dev.eternalblade2.animal.Lanternmoth.createAttributes().build());
            event.put(TIDESKATE.get(), dev.eternalblade2.animal.Tideskate.createAttributes().build());
            event.put(CINDER_GOAT.get(), dev.eternalblade2.animal.CinderGoat.createAttributes().build());
            event.put(STORMFINCH.get(), dev.eternalblade2.animal.Stormfinch.createAttributes().build());
            event.put(ENTROPY_ZOMBIE.get(), dev.eternalblade2.construct.EntropyZombie.createAttributes().build());
            event.put(ENTROPY_SKELETON.get(), dev.eternalblade2.construct.EntropySkeleton.createAttributes().build());
            event.put(ENTROPY_BLAZE.get(), dev.eternalblade2.construct.EntropyBlaze.createAttributes().build());
            event.put(RESONATOR.get(), dev.eternalblade2.construct.Resonator.createAttributes().build());
        });
    }
}
