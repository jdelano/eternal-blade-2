package dev.eternalblade2.mixin.compat.ironvault;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Iron Vault 0.8.0 works out a network's lists afresh every time it wants one. Its storages: every time anything counts,
 * stores or takes from the network, every block on it is asked for its disks, the duplicates removed, the rest sorted.
 * On Eternal Hall's network (360 drives, 7,200 disks; home/ServerRoom) each gathering costs a few milliseconds, and the
 * ore works' Interfaces count the network for every entry every few ticks, which held the server near half speed. Its
 * autocrafters: every idle autocrafter, every tick, looks over all the others for a queued job to take, each time
 * walking every block on the network; with the server room's 360 autocrafters and 1,400 blocks that's half a million
 * block lookups a tick. This keeps the storage lists (items, fluids, chemicals) for {@link #eternalblade2$STORAGE_TICKS}
 * ticks (a disk put in or taken out shows within half a second) and the list of the network's blocks and of its
 * autocrafters for the tick, handing out copies (one caller trims its copy). A stopgap until Iron Vault keeps them.
 */
@Pseudo
@Mixin(targets = "dev.ironvault.network.StorageNetwork", remap = false)
public abstract class StorageNetworkMixin {
    @Unique
    private static final int eternalblade2$STORAGE_TICKS = 10;
    @Unique
    private static final int eternalblade2$ITEMS = 0, eternalblade2$FLUIDS = 1, eternalblade2$CHEMICALS = 2, eternalblade2$BLOCKS = 3,
            eternalblade2$AUTOCRAFTERS = 4;
    /** How long each list is kept, in ticks. */
    @Unique
    private static final int[] eternalblade2$KEPT_FOR = {eternalblade2$STORAGE_TICKS, eternalblade2$STORAGE_TICKS, eternalblade2$STORAGE_TICKS, 1, 1};

    @Shadow
    @Final
    private ServerLevel level;

    @Unique
    private final List<?>[] eternalblade2$lists = new List<?>[eternalblade2$KEPT_FOR.length];
    @Unique
    private final long[] eternalblade2$gathered = new long[eternalblade2$KEPT_FOR.length];

    @Unique
    @SuppressWarnings("unchecked")
    private <T> void eternalblade2$kept(int kind, CallbackInfoReturnable<List<T>> cir) {
        List<?> kept = eternalblade2$lists[kind];
        if (kept != null && level.getGameTime() - eternalblade2$gathered[kind] < eternalblade2$KEPT_FOR[kind]) {
            cir.setReturnValue(new ArrayList<>((List<T>) kept));
        }
    }

    @Unique
    private <T> void eternalblade2$keep(int kind, CallbackInfoReturnable<List<T>> cir) {
        eternalblade2$lists[kind] = new ArrayList<>(cir.getReturnValue());
        eternalblade2$gathered[kind] = level.getGameTime();
    }

    @Inject(method = "storages", at = @At("HEAD"), cancellable = true)
    private void eternalblade2$items(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$kept(eternalblade2$ITEMS, cir);
    }

    @Inject(method = "storages", at = @At("RETURN"))
    private void eternalblade2$itemsGathered(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$keep(eternalblade2$ITEMS, cir);
    }

    @Inject(method = "fluidStorages", at = @At("HEAD"), cancellable = true)
    private void eternalblade2$fluids(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$kept(eternalblade2$FLUIDS, cir);
    }

    @Inject(method = "fluidStorages", at = @At("RETURN"))
    private void eternalblade2$fluidsGathered(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$keep(eternalblade2$FLUIDS, cir);
    }

    @Inject(method = "chemicalStorages", at = @At("HEAD"), cancellable = true)
    private void eternalblade2$chemicals(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$kept(eternalblade2$CHEMICALS, cir);
    }

    @Inject(method = "chemicalStorages", at = @At("RETURN"))
    private void eternalblade2$chemicalsGathered(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$keep(eternalblade2$CHEMICALS, cir);
    }

    @Inject(method = "blockEntities", at = @At("HEAD"), cancellable = true)
    private void eternalblade2$blocks(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$kept(eternalblade2$BLOCKS, cir);
    }

    @Inject(method = "blockEntities", at = @At("RETURN"))
    private void eternalblade2$blocksWalked(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$keep(eternalblade2$BLOCKS, cir);
    }

    @Inject(method = "autocrafters", at = @At("HEAD"), cancellable = true)
    private void eternalblade2$autocrafters(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$kept(eternalblade2$AUTOCRAFTERS, cir);
    }

    @Inject(method = "autocrafters", at = @At("RETURN"))
    private void eternalblade2$autocraftersFound(CallbackInfoReturnable<List<Object>> cir) {
        eternalblade2$keep(eternalblade2$AUTOCRAFTERS, cir);
    }
}
