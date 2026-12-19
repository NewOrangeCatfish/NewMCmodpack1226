package io.github.neworangecatfish.btcf.mob.ai;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Wolf;

import java.util.EnumSet;

/** BTW WolfHowlBehavior (standing) and SittingWolfHowlBehavior (sitting): see {@link WolfHowl} for the odds. */
public class WolfHowlGoal extends Goal {
    private final Wolf wolf;
    private final boolean sittingVariant;

    public WolfHowlGoal(Wolf wolf, boolean sittingVariant) {
        this.wolf = wolf;
        this.sittingVariant = sittingVariant;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private boolean wild() {
        return !wolf.isTame();
    }

    private boolean fullMoon() {
        return wolf.level().getDayTime() >= 24000L && wolf.level().getMoonPhase() == 0;
    }

    @Override
    public boolean canUse() {
        if (wolf.isInSittingPose() != sittingVariant || wolf.getTarget() != null) {
            return false;
        }
        boolean night = DireWolfHowlGoal.isHowlTime(wolf.level().getDayTime());
        int odds = WolfHowl.odds(night, wolf.isBaby(), wild(), fullMoon(), WolfHowl.heard(wolf), sittingVariant);
        return odds > 0 && wolf.getRandom().nextInt(odds) == 0;
    }

    @Override
    public void start() {
        wolf.getNavigation().stop();
        WolfHowl.setHowling(wolf, WolfHowl.HOWL_TICKS);
        if (!sittingVariant && WolfHowl.initiates(fullMoon(), wild(), WolfHowl.heard(wolf))) {
            WolfHowl.notifyOthers(wolf);
        }
        io.github.neworangecatfish.btcf.fx.BtcfFx.play(wolf.level(), io.github.neworangecatfish.btcf.fx.BtcfFx.WOLF_HOWL, wolf.getX(), wolf.getY(), wolf.getZ(), 0);
    }

    @Override
    public boolean canContinueToUse() {
        return WolfHowl.howling(wolf) > 0 && wolf.getTarget() == null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!sittingVariant) {
            wolf.getNavigation().stop();
        }
        WolfHowl.setHowling(wolf, WolfHowl.howling(wolf) - 1);
    }

    @Override
    public void stop() {
        WolfHowl.setHowling(wolf, 0);
    }
}
