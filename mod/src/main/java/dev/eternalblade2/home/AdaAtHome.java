package dev.eternalblade2.home;

import dev.eternalblade2.story.Ada;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Ada Vane, home at last (DESIGN.md, "Home"): at her desk in the study (home/Study), in the first pack's likeness
 * (client/AdaModel). She sits, turned to her desk; her head follows whoever comes near. Nothing moves her or hurts her.
 * Spoken to, she has a word (her lines are drafts in the lang file, {@code ada.eternalblade2.home.chat.<n>}).
 */
public class AdaAtHome extends PathfinderMob {
    /** How many things she might say when spoken to. */
    private static final int CHAT_LINES = 4;
    /** The way her desk is, which her body stays turned to. */
    private float desk;

    public AdaAtHome(EntityType<? extends AdaAtHome> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setInvulnerable(true);
        setNoGravity(true);
        noPhysics = true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    /** Sat facing her desk, this way. */
    public void seat(float yaw) {
        desk = yaw;
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    @Override
    public void tick() {
        super.tick();
        // Her chair doesn't turn: only her head does.
        setYRot(desk);
        yBodyRot = desk;
        yBodyRotO = desk;
        setDeltaMovement(0.0, 0.0, 0.0);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) {
            Ada.say(server, "ada.eternalblade2.home.chat." + (1 + getRandom().nextInt(CHAT_LINES)), false);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Desk", desk);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        seat(input.getFloatOr("Desk", getYRot()));
    }
}
