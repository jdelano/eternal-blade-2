package dev.eternalblade2.relic;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The Ember Core's lava swimming (John's call): a player wearing it, or the Crown, moves through lava as through water
 * with Depth Strider III, at their walking or sprinting pace, and rises and sinks as in water, where lava otherwise
 * halves their speed every tick. The Tidewalker's Astrolabe's swim speed counts here too, so under the Crown it's twice
 * as fast again. {@code mixin.entity.LivingEntityLavaMixin} calls it in place of Minecraft's lava movement; a player's
 * movement runs on their own game, which knows what they wear, as {@code client.LavaVision} does.
 */
public final class LavaSwimming {
    /** What water's drag becomes with Depth Strider III: what's left of the speed each tick. */
    private static final float DRAG = 0.546F;

    private LavaSwimming() {}

    /** Whether {@code entity} swims lava with the Ember Core. */
    public static boolean swims(LivingEntity entity) {
        return entity instanceof Player && Relics.isWearing(entity, Relic.EMBER_CORE);
    }

    /** One tick of movement in lava, as {@code LivingEntity.travelInWater} with full water movement efficiency. */
    public static void travel(LivingEntity entity, Vec3 input, double baseGravity, boolean isFalling, double oldY) {
        float speed = entity.getSpeed() * (float) entity.getAttributeValue(net.neoforged.neoforge.common.NeoForgeMod.SWIM_SPEED);
        entity.moveRelative(speed, input);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        Vec3 movement = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.onClimbable()) movement = new Vec3(movement.x, 0.2, movement.z);
        movement = movement.multiply(DRAG, 0.8F, DRAG);
        entity.setDeltaMovement(entity.getFluidFallingAdjustedMovement(baseGravity, isFalling, movement));
        // Out over the edge, as from water: a little hop when swimming into a ledge with room above it.
        Vec3 now = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.isFree(now.x, now.y + 0.6F - entity.getY() + oldY, now.z)) {
            entity.setDeltaMovement(now.x, 0.3F, now.z);
        }
    }
}
