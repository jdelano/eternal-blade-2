package dev.eternalblade2.mixin.entity;

import dev.eternalblade2.relic.LavaSwimming;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player wearing the Ember Core swims lava as fast as water: see {@link LavaSwimming}. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityLavaMixin {
    @Inject(method = "travelInLava(Lnet/minecraft/world/phys/Vec3;DZD)V", at = @At("HEAD"), cancellable = true)
    private void eternalblade$swimLava(Vec3 input, double baseGravity, boolean isFalling, double oldY, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!LavaSwimming.swims(self)) return;
        LavaSwimming.travel(self, input, baseGravity, isFalling, oldY);
        ci.cancel();
    }
}
