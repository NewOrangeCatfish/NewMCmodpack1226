package io.github.neworangecatfish.btcf.mite;

import io.github.neworangecatfish.btcf.core.mite.MiteRules;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.pathfinder.BlockPathTypes;

/** A burning shape risen from deep lava. Only enchanted weapons, magic and water hurt it. */
public class FireElemental extends MiteMonster {
    public static final float BUCKET_DAMAGE = 10.0F;

    public FireElemental(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        setPathfindingMalus(BlockPathTypes.LAVA, 0.0F);
        setPathfindingMalus(BlockPathTypes.DAMAGE_FIRE, 0.0F);
        setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 0.0F);
        setPathfindingMalus(BlockPathTypes.WATER, -1.0F);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30.0D).add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D).add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected MiteRules.Ward ward() {
        return MiteRules.Ward.FIRE_ELEMENTAL;
    }

    @Override
    public boolean isSensitiveToWater() {
        return true;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            target.setSecondsOnFire(5);
        }
        return hit;
    }

    /** Throwing a bucket of water over it. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.WATER_BUCKET)) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide && hurt(damageSources().drown(), BUCKET_DAMAGE)) {
            playSound(SoundEvents.GENERIC_EXTINGUISH_FIRE, 1.0F, 1.0F);
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.BUCKET)));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** It is born in lava, which the default rule would call an obstruction. */
    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this);
    }

    /**
     * Lava first. A monster's own rule is "the darker the better" and a natural spawn needs a value of 0 or more, so by that
     * rule no elemental could ever rise out of lava, which is as light as it gets.
     */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getFluidState(pos).is(FluidTags.LAVA) ? 10.0F : 0.0F;
    }

    @Override
    public float getLightLevelDependentMagicValue() {
        return 1.0F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLAZE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BLAZE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLAZE_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6F;
    }
}
