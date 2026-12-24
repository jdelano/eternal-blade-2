package dev.eternalblade2.mixin.entity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A totem only counts as having saved someone if they're alive. When {@code LivingUseTotemEvent} is cancelled, as it is
 * for Entropy's Verdict ({@link dev.eternalblade2.entropy.WeaponEvents}), NeoForge doesn't use the totem, but with one in
 * the off hand (the last hand it looks in) the check still answers that it did. The game then skips the death: the
 * player is left at no health, the Last Breath Locket is never asked, nothing drops, no grave is made, and respawning
 * throws away everything they had.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityTotemMixin {
    @ModifyReturnValue(method = "checkTotemDeathProtection", at = @At("RETURN"))
    private boolean eternalblade$onlyIfItSaved(boolean saved) {
        return saved && !((LivingEntity) (Object) this).isDeadOrDying();
    }
}
