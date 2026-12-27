package dev.eternalblade2.trial;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A hider's way of fighting ({@link Trial}): it keeps cover (pillars, racks, statues, walls) between itself and the
 * nearest player, steps out only to throw, and ducks back. It has to be flanked. Close up (within {@link #CLOSE}) it
 * stops hiding, and whatever melee goal the mob has takes over.
 */
public class HideGoal extends Goal {
    /** What a hider throws when it steps out. */
    public interface Hider {
        void throwAt(LivingEntity target);
    }

    private static final double CLOSE = 3.5, SIGHT = 28.0;
    private static final int SEARCH = 32;
    private final PathfinderMob mob;
    private final Hider hider;
    private final double speed;
    private final int peekEvery;
    private @Nullable Player threat;
    private @Nullable Vec3 spot;
    private int recheck, peek;
    private boolean peeking;

    public HideGoal(PathfinderMob mob, Hider hider, double speed, int peekEvery) {
        this.mob = mob;
        this.hider = hider;
        this.speed = speed;
        this.peekEvery = peekEvery;
        this.peek = peekEvery / 2 + mob.getRandom().nextInt(peekEvery / 2 + 1);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private @Nullable Player nearest() {
        return mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), SIGHT,
                entity -> entity instanceof Player player && !player.isSpectator() && !player.isCreative() && player.isAlive());
    }

    @Override
    public boolean canUse() {
        threat = nearest();
        return threat != null && mob.distanceTo(threat) > CLOSE;
    }

    @Override
    public boolean canContinueToUse() {
        return threat != null && threat.isAlive() && mob.distanceTo(threat) > CLOSE && mob.distanceTo(threat) < SIGHT;
    }

    @Override
    public void start() {
        recheck = 0;
        peeking = false;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        spot = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Player nearest = nearest();
        if (nearest != null) threat = nearest;
        if (threat == null) return;
        mob.getLookControl().setLookAt(threat, 30.0F, 30.0F);
        if (peeking) {
            if (mob.hasLineOfSight(threat)) {
                hider.throwAt(threat);
                peeking = false;
                peek = peekEvery;
                recheck = 0;
            } else if (--recheck <= 0) {
                Vec3 out = find(false);
                if (out != null) mob.getNavigation().moveTo(out.x, out.y, out.z, speed);
                recheck = 20;
            }
            return;
        }
        if (--peek <= 0) {
            peeking = true;
            recheck = 0;
            return;
        }
        if (--recheck > 0) return;
        recheck = 10;
        if (!seen(mob.position())) {
            if (spot == null) mob.getNavigation().stop();
            return;
        }
        spot = find(true);
        if (spot != null) mob.getNavigation().moveTo(spot.x, spot.y, spot.z, speed);
    }

    /** Whether the threat can see a mob standing at {@code at}. */
    private boolean seen(Vec3 at) {
        Vec3 eye = threat.getEyePosition();
        Vec3 head = at.add(0.0, mob.getEyeHeight(), 0.0);
        return mob.level().clip(new ClipContext(eye, head, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, threat)).getType() == HitResult.Type.MISS;
    }

    /** The nearest place to stand, round about, out of the threat's sight ({@code hidden}) or in it. */
    private @Nullable Vec3 find(boolean hidden) {
        Vec3 best = null;
        double bestDistance = Double.MAX_VALUE;
        BlockPos at = mob.blockPosition();
        for (int i = 0; i < SEARCH; i++) {
            BlockPos pos = at.offset(mob.getRandom().nextInt(17) - 8, mob.getRandom().nextInt(5) - 2, mob.getRandom().nextInt(17) - 8);
            if (!standable(pos)) continue;
            Vec3 feet = Vec3.atBottomCenterOf(pos);
            if (feet.distanceTo(threat.position()) < CLOSE + 1.5) continue;
            if (seen(feet) == hidden) continue;
            double distance = feet.distanceToSqr(mob.position());
            if (distance < bestDistance) {
                bestDistance = distance;
                best = feet;
            }
        }
        return best;
    }

    private boolean standable(BlockPos pos) {
        var level = mob.level();
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP);
    }
}
