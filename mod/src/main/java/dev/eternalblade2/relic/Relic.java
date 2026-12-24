package dev.eternalblade2.relic;

import dev.eternalblade2.EternalBlade2;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;

/**
 * The nine Relics, in The Eternal Blade's chapter order. In The Eternal Blade 2 their perks come through the Eternal
 * Crown's Relic Core.
 *
 * <p>What a Relic protects against is partly data, so the pack can tune it without a new build of the mod:
 * <ul>
 *   <li>{@link #immuneTo()}: damage types its wearer takes no damage from
 *       ({@code data/eternalblade/tags/damage_type/relic_immune/<relic>.json}).
 *   <li>{@link #blocks()}: effects that can't be applied to its wearer
 *       ({@code data/eternalblade/tags/mob_effect/relic_blocks/<relic>.json}).
 * </ul>
 * The rest of each perk is code, in {@link RelicItem} and {@link RelicEvents}.
 */
public enum Relic {
    TIDEWALKERS_ASTROLABE(1, "tidewalkers_astrolabe"),
    PURITY_CENSER(2, "purity_censer"),
    LAST_BREATH_LOCKET(3, "last_breath_locket"),
    EMBER_CORE(4, "ember_core"),
    SKYWARD_GYROSCOPE(5, "skyward_gyroscope"),
    LEADHEART_FILTER(6, "leadheart_filter"),
    STORMEYE_ANCHOR(7, "stormeye_anchor"),
    DYNAMO_HEART(8, "dynamo_heart"),
    LUMEN_LENS(9, "lumen_lens");

    private final int chapter;
    private final String id;
    private final TagKey<DamageType> immuneTo;
    private final TagKey<MobEffect> blocks;
    private Supplier<? extends Item> item = () -> null;

    Relic(int chapter, String id) {
        this.chapter = chapter;
        this.id = id;
        this.immuneTo = TagKey.create(Registries.DAMAGE_TYPE, EternalBlade2.id("relic_immune/" + id));
        this.blocks = TagKey.create(Registries.MOB_EFFECT, EternalBlade2.id("relic_blocks/" + id));
    }

    public int chapter() {
        return chapter;
    }

    public String id() {
        return id;
    }

    public TagKey<DamageType> immuneTo() {
        return immuneTo;
    }

    public TagKey<MobEffect> blocks() {
        return blocks;
    }

    public Item item() {
        return item.get();
    }

    /** Called once by the item registry, which creates the Relic items. */
    public void bind(Supplier<? extends Item> item) {
        this.item = item;
    }

    public static Relic byChapter(int chapter) {
        return values()[chapter - 1];
    }
}
