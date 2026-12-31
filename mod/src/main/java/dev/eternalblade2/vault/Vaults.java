package dev.eternalblade2.vault;

import com.mojang.serialization.Codec;
import dev.eternalblade2.EternalBlade2;
import dev.eternalblade2.fold.Canvas;
import dev.eternalblade2.fold.FortressSites;
import dev.eternalblade2.registry.ModAttachments;
import dev.eternalblade2.registry.ModBlocks;
import dev.eternalblade2.relic.CrownCore;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;

/**
 * The Cores and the vaults (DESIGN.md): each general's Core given to every player who fought it, and each fortress's
 * vault, a sealed room of Fold brick with a Core lock ({@link CoreLockBlock}) for its door. Brought the general's Core,
 * the lock reads it and gives it back, wakes the fortress's Relic in the player's Crown and gives them a set of its
 * spoils, once a player ({@link ModAttachments#VAULTS}). In the Hoard, the strongbox's place is the vault's.
 */
public final class Vaults {
    private Vaults() {}

    /** Where each fortress's vault was built, so it's built once. */
    public static final class Sites extends SavedData {
        private static final Codec<Sites> CODEC = Codec.unboundedMap(Codec.STRING, BlockPos.CODEC).xmap(Sites::new, sites -> sites.locks);
        private static final SavedDataType<Sites> TYPE = new SavedDataType<>(EternalBlade2.id("vaults"), Sites::new, CODEC);
        private final Map<String, BlockPos> locks = new HashMap<>();

        private Sites() {}

        private Sites(Map<String, BlockPos> map) {
            locks.putAll(map);
        }

        public static Sites get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(TYPE);
        }

        public boolean has(General general) {
            return locks.containsKey(general.id());
        }

        /** Where {@code general}'s vault's lock is, once built. */
        public java.util.Optional<BlockPos> lock(General general) {
            return java.util.Optional.ofNullable(locks.get(general.id()));
        }

        void set(General general, BlockPos lock) {
            locks.put(general.id(), lock);
            setDirty();
        }
    }

    /** When each player last touched a lock empty-handed without its Core, and which: a second touch soon after calls up an echo. */
    private static final Map<UUID, Long> ECHO_ASKED = new HashMap<>();
    private static final Map<UUID, General> ECHO_FOR = new HashMap<>();
    private static final int ECHO_CONFIRM = 200;

    public static boolean opened(ServerPlayer player, General general) {
        return (player.getData(ModAttachments.VAULTS) & general.bit()) != 0;
    }

    /** A player at a Core lock, with {@code stack} in hand. */
    public static void use(ServerLevel level, BlockPos pos, BlockState state, ServerPlayer player, ItemStack stack) {
        General general = state.getValue(CoreLockBlock.GENERAL);
        if (!FortressSites.get(level.getServer()).defeated(general)) {
            tell(player, "vault.eternalblade2.sealed", general.displayName());
            level.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.BLOCKS, 1.0F, 0.8F);
            return;
        }
        boolean core = stack.is(general.core());
        if (opened(player, general)) {
            tell(player, "vault.eternalblade2.opened_before");
            level.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.BLOCKS, 1.0F, 1.0F);
            return;
        }
        if (!core) {
            Component wanted = Component.translatable(general.core().getDescriptionId());
            General other = coreIn(stack);
            if (other != null) {
                tell(player, "vault.eternalblade2.wrong_core", wanted);
            } else if (!stack.isEmpty() || player.getInventory().contains(new ItemStack(general.core()))) {
                tell(player, "vault.eternalblade2.wants", wanted);
            } else {
                // Empty-handed, with none: a second touch soon after calls up an echo of the general.
                long now = level.getGameTime();
                Long asked = ECHO_ASKED.get(player.getUUID());
                if (asked != null && now - asked < ECHO_CONFIRM && ECHO_FOR.get(player.getUUID()) == general) {
                    ECHO_ASKED.remove(player.getUUID());
                    if (FortressSites.get(level.getServer()).wakeEcho(level, general)) {
                        level.playSound(null, pos, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.5F, 0.5F);
                        level.playSound(null, pos, SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 2.0F, 0.6F);
                    } else {
                        tell(player, "vault.eternalblade2.echo_here", general.displayName());
                    }
                } else {
                    ECHO_ASKED.put(player.getUUID(), now);
                    ECHO_FOR.put(player.getUUID(), general);
                    player.sendSystemMessage(Component.translatable("vault.eternalblade2.echo_offer", wanted, general.displayName()).withStyle(ChatFormatting.GRAY));
                }
            }
            level.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM_FAIL, SoundSource.BLOCKS, 1.0F, 0.9F);
            return;
        }
        if (!CrownCore.wake(player, List.of(general.relic()))) {
            tell(player, "vault.eternalblade2.no_crown");
            return;
        }
        player.setData(ModAttachments.VAULTS, player.getData(ModAttachments.VAULTS) | general.bit());
        dev.eternalblade2.story.Milestones.award(player, "vault_" + general.id());
        // The lock takes the Core in, reads it, and gives it back: it never leaves the player's hand.
        level.playSound(null, pos, SoundEvents.VAULT_INSERT_ITEM, SoundSource.BLOCKS, 1.5F, 0.8F);
        level.playSound(null, pos, SoundEvents.VAULT_OPEN_SHUTTER, SoundSource.BLOCKS, 1.5F, 0.7F);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
        Direction facing = state.getValue(CoreLockBlock.FACING);
        double x = pos.getX() + 0.5 + facing.getStepX() * 0.7, y = pos.getY() + 0.4, z = pos.getZ() + 0.5 + facing.getStepZ() * 0.7;
        level.sendParticles(ParticleTypes.END_ROD, x, y + 0.2, z, 30, 0.3, 0.3, 0.3, 0.05);
        for (ItemStack spoil : general.spoils(level)) {
            ItemEntity item = new ItemEntity(level, x, y, z, spoil, facing.getStepX() * 0.15, 0.2, facing.getStepZ() * 0.15);
            item.setPickUpDelay(10);
            // A set for this player alone.
            item.setTarget(player.getUUID());
            level.addFreshEntity(item);
        }
        level.playSound(null, pos, SoundEvents.VAULT_EJECT_ITEM, SoundSource.BLOCKS, 1.5F, 0.9F);
        player.sendSystemMessage(Component.translatable("vault.eternalblade2.opens", Component.translatable(general.core().getDescriptionId()),
                Component.translatable(general.relic().item().getDescriptionId())).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    private static @org.jspecify.annotations.Nullable General coreIn(ItemStack stack) {
        for (General general : General.values()) {
            if (stack.is(general.core())) return general;
        }
        return null;
    }

    private static void tell(ServerPlayer player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable(key, args));
    }

    /** A general has fallen: each player who fought it and is here gets its Core, straight into their inventory. */
    public static void giveCores(ServerLevel level, General general, Collection<UUID> fought) {
        for (UUID id : fought) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
            // Only for those who lack one: not who holds one, or whose vault has opened.
            if (player == null || opened(player, general) || player.getInventory().contains(new ItemStack(general.core()))) continue;
            ItemStack core = new ItemStack(general.core());
            if (!player.getInventory().add(core)) player.drop(core, false);
            player.sendSystemMessage(Component.translatable("vault.eternalblade2.core_taken", Component.translatable(general.core().getDescriptionId()), general.fortress())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.5F, 0.7F);
        }
    }

    /**
     * Builds {@code general}'s vault in its fortress if it hasn't one: in the Hoard, at the strongbox; elsewhere a cube
     * of Fold brick three blocks a side on open floor in the back half, backed against a wall if it can be, its lock
     * facing the gate. False if there's no room for it yet (or someone's in the way).
     */
    public static boolean ensure(ServerLevel level, General general, Canvas c, int halfWidth, int depth, BlockPos strongbox) {
        Sites sites = Sites.get(level.getServer());
        if (sites.has(general)) return true;
        BlockState lock = ModBlocks.CORE_LOCK.get().defaultBlockState().setValue(CoreLockBlock.FACING, c.front).setValue(CoreLockBlock.GENERAL, general);
        if (strongbox != null) {
            level.removeBlockEntity(strongbox);
            level.setBlockAndUpdate(strongbox, lock);
            sites.set(general, strongbox);
            return true;
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int z = depth - 4; z >= depth / 3; z--) {
                for (int d = halfWidth - 2; d >= 0; d--) {
                    for (int x : d == 0 ? new int[] {0} : new int[] {-d, d}) {
                        for (int y = 1; y <= 3; y++) {
                            if (!fits(level, c, x, y, z) || (pass == 0 && !backed(c, x, y, z))) continue;
                            BlockState bricks = ModBlocks.FOLD_BRICKS.get().defaultBlockState();
                            for (int dx = -1; dx <= 1; dx++) {
                                for (int dy = 0; dy <= 2; dy++) {
                                    for (int dz = 0; dz <= 2; dz++) c.set(x + dx, y + dy, z + dz, bricks);
                                }
                            }
                            c.set(x, y, z, lock);
                            if (c.get(x, y + 3, z + 1).canBeReplaced()) c.set(x, y + 3, z + 1, Blocks.SOUL_LANTERN.defaultBlockState());
                            sites.set(general, c.pos(x, y, z));
                            EternalBlade2.LOGGER.info("Built {}'s vault at {}", general.id(), c.pos(x, y, z));
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static boolean open(BlockState state) {
        return state.canBeReplaced() && !state.getFluidState().is(FluidTags.LAVA);
    }

    private static boolean floor(ServerLevel level, Canvas c, int x, int y, int z) {
        BlockPos below = c.pos(x, y - 1, z);
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    /** Room for the cube with its front face at local {@code z}, on firm floor, a clear step in front of its lock. */
    private static boolean fits(ServerLevel level, Canvas c, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                if (!floor(level, c, x + dx, y, z + dz)) return false;
                for (int dy = 0; dy <= 2; dy++) if (!open(c.get(x + dx, y + dy, z + dz))) return false;
            }
        }
        if (!floor(level, c, x, y, z - 1) || !open(c.get(x, y, z - 1)) || !open(c.get(x, y + 1, z - 1))) return false;
        BlockPos a = c.pos(x - 1, y, z), b = c.pos(x + 1, y + 2, z + 2);
        return level.getEntities((net.minecraft.world.entity.Entity) null, new AABB(a.getCenter(), b.getCenter()).inflate(0.6)).isEmpty();
    }

    /** Whether the wall behind the cube is mostly solid. */
    private static boolean backed(Canvas c, int x, int y, int z) {
        int solid = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = 0; dy <= 2; dy++) if (!open(c.get(x + dx, y + dy, z + 3))) solid++;
        }
        return solid >= 7;
    }
}
