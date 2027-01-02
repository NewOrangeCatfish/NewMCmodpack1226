package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.SkeletonTacticRules;
import io.github.neworangecatfish.btcf.core.nightmare.SkeletonVariant;
import io.github.neworangecatfish.btcf.mixin.RangedBowAttackGoalAccessor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode skeletons with a bow (ideas and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): they jump to
 * shoot over one block of cover, hit a player who stands right next to them, and on a Blood Moon shoot up to three arrows.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class SkeletonTactics {
    private static final String JUMP = "btcf_nm_jump_timer";
    private static boolean shootingExtra;

    private SkeletonTactics() {}

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (e.getEntity() instanceof AbstractSkeleton s && !s.level().isClientSide && NightmareState.enabled()
                && s.getMainHandItem().getItem() instanceof BowItem && s.getTarget() instanceof Player player) {
            step(s, player);
        }
    }

    /** One tick against a player. Returns true if the skeleton jumped. */
    public static boolean step(AbstractSkeleton s, Player player) {
        if (s.tickCount % SkeletonTacticRules.SLAP_PERIOD == 0 && s.distanceToSqr(player) <= SkeletonTacticRules.SLAP_DISTANCE_SQ
                && s.hasLineOfSight(player)) {
            s.doHurtTarget(player);
            s.swing(InteractionHand.MAIN_HAND);
        }
        var data = s.getPersistentData();
        int timer = data.getInt(JUMP) + 1;
        boolean jumped = false;
        if (timer >= SkeletonTacticRules.JUMP_COOLDOWN && timer % 4 == 0 && s.onGround() && coverOnly(s, player)) {
            Vec3 v = s.getDeltaMovement();
            s.setDeltaMovement(v.x, SkeletonTacticRules.JUMP_SPEED, v.z);
            s.hasImpulse = true;
            timer = 0;
            jumped = true;
        }
        data.putInt(JUMP, timer);
        return jumped;
    }

    /** The player is hidden from the skeleton's eyes but not from one block above them. */
    public static boolean coverOnly(AbstractSkeleton s, Player player) {
        Vec3 eyes = s.getEyePosition();
        Vec3 target = player.getEyePosition();
        return blocked(s, eyes, target) && !blocked(s, eyes.add(0, 1, 0), target);
    }

    private static boolean blocked(AbstractSkeleton s, Vec3 from, Vec3 to) {
        return s.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s)).getType() != HitResult.Type.MISS;
    }

    /** Fire rate and bow range of this skeleton. Called whenever the game (re)builds its weapon goals. */
    public static void tune(AbstractSkeleton s, RangedBowAttackGoal<AbstractSkeleton> bow) {
        if (s.level() == null || s.level().isClientSide) {
            return;
        }
        if (!NightmareState.enabled()) {
            // M.E.A. alone: its own rate and range. With Nightmare on, Nightmare's numbers win.
            if (io.github.neworangecatfish.btcf.mea.MeaState.enabled() && s instanceof Skeleton) {
                float range = io.github.neworangecatfish.btcf.core.mea.MeaRules.SKELETON_SHOT_RANGE;
                bow.setMinAttackInterval(io.github.neworangecatfish.btcf.core.mea.MeaRules.SKELETON_SHOT_CYCLE - SkeletonTacticRules.DRAW_TICKS);
                ((RangedBowAttackGoalAccessor) bow).btcf$setAttackRadiusSqr(range * range);
            }
            return;
        }
        boolean lightning = s instanceof Skeleton && SkeletonVariants.of(s) == SkeletonVariant.LIGHTNING;
        int p = NightmareState.stage().progress();
        int cycle = lightning ? SkeletonTacticRules.LIGHTNING_CYCLE : SkeletonTacticRules.shotCycle(p, s.getRandom().nextInt(5));
        float range = lightning ? SkeletonTacticRules.LIGHTNING_RANGE : SkeletonTacticRules.shotRange(p);
        bow.setMinAttackInterval(cycle - SkeletonTacticRules.DRAW_TICKS);
        ((RangedBowAttackGoalAccessor) bow).btcf$setAttackRadiusSqr(range * range);
    }

    /** True while a Blood Moon follow-up arrow is being shot. */
    public static boolean shootingExtra() {
        return shootingExtra;
    }

    /** Called after a skeleton shot an arrow. */
    public static void volley(AbstractSkeleton s, LivingEntity target, float power) {
        if (shootingExtra || s.level().isClientSide || !NightmareState.enabled() || !NightmareState.bloodMoon()) {
            return;
        }
        int extra = SkeletonTacticRules.extraArrows(s.getRandom().nextBoolean(), s.getRandom().nextBoolean());
        shootingExtra = true;
        try {
            for (int i = 0; i < extra; i++) {
                s.performRangedAttack(target, power);
            }
        } finally {
            shootingExtra = false;
        }
    }
}
