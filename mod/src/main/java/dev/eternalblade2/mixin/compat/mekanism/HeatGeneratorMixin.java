package dev.eternalblade2.mixin.compat.mekanism;

import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Mekanism Generators' Heat Generator asks whether water evaporates where it stands without saying where, which
 * Minecraft 26.1 only allows for settings that can't change from place to place. Outside a development run Minecraft
 * lets it through (and answers for the dimension), but in one it stops the game, so the Stokehold's generators crashed
 * every test run. This asks the right way, at the generator's own position.
 */
@Pseudo
@Mixin(targets = "mekanism.generators.common.tile.TileEntityHeatGenerator")
public abstract class HeatGeneratorMixin {
    @Redirect(method = "getBoost", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/attribute/EnvironmentAttributeSystem;getDimensionValue(Lnet/minecraft/world/attribute/EnvironmentAttribute;)Ljava/lang/Object;"))
    private <T> T eternalblade2$valueHere(EnvironmentAttributeSystem system, EnvironmentAttribute<T> attribute) {
        return system.getValue(attribute, ((BlockEntity) (Object) this).getBlockPos());
    }
}
