package dev.eternalblade2.registry;

import com.mojang.serialization.Codec;
import dev.eternalblade2.EternalBlade2;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EternalBlade2.MODID);

    /**
     * The game time from which the Last Breath Locket (or the Crown) can save its wearer again, kept through death.
     * See {@link dev.eternalblade2.relic.RelicEvents#locketLeft}.
     */
    public static final Supplier<AttachmentType<Long>> LOCKET_READY = ATTACHMENTS.register("locket_ready",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG.fieldOf("ready")).copyOnDeath()
                    .sync((holder, to) -> holder == to, ByteBufCodecs.VAR_LONG).build());

    /** Whether a player has been shown the opening telling (story/Telling), kept through death. */
    public static final Supplier<AttachmentType<Boolean>> TELLING_SEEN = ATTACHMENTS.register("telling_seen",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("seen")).copyOnDeath().build());

    /** Whether a player has had the starting kit (story/StartingKit), kept through death. */
    public static final Supplier<AttachmentType<Boolean>> KIT_GIVEN = ATTACHMENTS.register("kit_given",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("given")).copyOnDeath().build());

    /** How far along Ada's messages to a player are (story/Ada), kept through death. */
    public static final Supplier<AttachmentType<Integer>> ADA_STAGE = ATTACHMENTS.register("ada_stage",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("stage")).copyOnDeath().build());
    /** The game time of Ada's next message to a player; 0 before the first is scheduled. */
    public static final Supplier<AttachmentType<Long>> ADA_NEXT = ATTACHMENTS.register("ada_next",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG.fieldOf("next")).copyOnDeath().build());

    /** The Eternal gear a player had on them when they died, given back when they respawn (story/KeptGear). */
    public static final Supplier<AttachmentType<List<ItemStack>>> KEPT_GEAR = ATTACHMENTS.register("kept_gear",
            () -> AttachmentType.<List<ItemStack>>builder(() -> List.of()).serialize(ItemStack.CODEC.listOf().fieldOf("gear")).copyOnDeath().build());

    /** Which generals' falls a player has had their Relic for (fold/FortressSites): bit 0 the Stoker's. */
    public static final Supplier<AttachmentType<Integer>> SPOILS = ATTACHMENTS.register("spoils",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("spoils")).copyOnDeath().build());
    /** Whether a player has stepped out of the Fold and seen the ending (gate/SteppingOut). */
    public static final Supplier<AttachmentType<Boolean>> ENDING_SEEN = ATTACHMENTS.register("ending_seen",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("ending_seen")).copyOnDeath().build());
    /** Which fortresses' vaults have opened for a player (vault/Vaults): a bit for each general, its {@code bit()}. */
    public static final Supplier<AttachmentType<Integer>> VAULTS = ATTACHMENTS.register("vaults",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("vaults")).copyOnDeath().build());

    /** Which of Ada's one-off hints a player has had (fold/Blight): bit 0 her warning off the Blight. */
    public static final Supplier<AttachmentType<Integer>> ADA_HINTS = ATTACHMENTS.register("ada_hints",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("hints")).copyOnDeath().build());
    /** The rooms of Eternal Hall Ada has had her word about to a player (home/Study), by room id. */
    public static final Supplier<AttachmentType<java.util.List<String>>> ADA_ROOMS = ATTACHMENTS.register("ada_rooms",
            () -> AttachmentType.<java.util.List<String>>builder(() -> java.util.List.of()).serialize(Codec.STRING.listOf().fieldOf("rooms"))
                    .copyOnDeath().build());

    /** The charges a player carries in a trial (trial/Charges): when each was picked up. Lost on death; their game is told. */
    public static final Supplier<AttachmentType<List<Long>>> CHARGES = ATTACHMENTS.register("charges",
            () -> AttachmentType.<List<Long>>builder(() -> List.of())
                    .sync((holder, to) -> holder == to, ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list())).build());

    /** What a player had when they died in a trial, given back when they respawn (trial/TrialKeep). */
    public static final Supplier<AttachmentType<dev.eternalblade2.trial.TrialKeep.Kept>> TRIAL_KEPT = ATTACHMENTS.register("trial_kept",
            () -> AttachmentType.builder(() -> dev.eternalblade2.trial.TrialKeep.Kept.NONE)
                    .serialize(dev.eternalblade2.trial.TrialKeep.Kept.CODEC.fieldOf("kept")).copyOnDeath().build());

    private ModAttachments() {}
}
