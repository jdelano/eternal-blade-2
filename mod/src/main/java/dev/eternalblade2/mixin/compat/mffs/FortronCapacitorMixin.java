package dev.eternalblade2.mixin.compat.mffs;

import dev.su5ed.mffs.blockentity.FortronCapacitorBlockEntity;
import dev.su5ed.mffs.setup.ModItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A fortron capacitor running on MFFS's infinite power card (a creative item) refills itself to the brim, but still
 * passes its fortron on at a capacitor's usual rate: 250 to each machine every half second, 50 more for each speed
 * module. Eternal Hall's wards (home/Wards) are a field round the whole house and grounds, whose 400-odd modules cost
 * its projector about 570 fortron a tick, over twenty times what the capacitor can pass on. On an infinite card it
 * passes on as much as its machines want.
 */
@Mixin(value = FortronCapacitorBlockEntity.class, remap = false)
public abstract class FortronCapacitorMixin {
    @Unique
    private static final int eternalblade2$UNLIMITED = Integer.MAX_VALUE / 4;

    @Inject(method = "getTransmissionRate", at = @At("HEAD"), cancellable = true)
    private void eternalblade2$unlimitedOnInfinitePower(CallbackInfoReturnable<Integer> cir) {
        for (ItemStack card : ((FortronCapacitorBlockEntity) (Object) this).getCards()) {
            if (card.is(ModItems.INFINITE_POWER_CARD.get())) {
                cir.setReturnValue(eternalblade2$UNLIMITED);
                return;
            }
        }
    }
}
