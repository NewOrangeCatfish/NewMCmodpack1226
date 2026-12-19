package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.mob.DireWolf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** BTW DireWolfHowlBehavior: at night (time of day 13500 to 22500) an idle dire wolf may howl, 1 in 2400 per tick, for 80 ticks standing still. */
public class DireWolfHowlGoal extends Goal {
    public static final int NIGHT_START = 13500;
    public static final int NIGHT_END = 22500;
    public static final int HOWL_TICKS = 80;

    private final DireWolf wolf;

    public DireWolfHowlGoal(DireWolf wolf) {
        this.wolf = wolf;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    public static boolean isHowlTime(long dayTime) {
        long t = dayTime % 24000L;
        return t >= NIGHT_START && t < NIGHT_END;
    }

    @Override
    public boolean canUse() {
        return wolf.getTarget() == null && isHowlTime(wolf.level().getDayTime()) && wolf.getRandom().nextInt(2400) == 0;
    }

    @Override
    public void start() {
        wolf.getNavigation().stop();
        wolf.startHowl();
    }

    @Override
    public boolean canContinueToUse() {
        return wolf.howlTicks() > 0 && wolf.getTarget() == null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        wolf.getNavigation().stop();
        wolf.setHowlTicks(wolf.howlTicks() - 1);
        if (wolf.howlTicks() % 40 == 0) {
            wolf.level().playSound(null, wolf.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.HOSTILE, 2.0F, 0.5F);
        }
    }

    @Override
    public void stop() {
        wolf.setHowlTicks(0);
    }
}
