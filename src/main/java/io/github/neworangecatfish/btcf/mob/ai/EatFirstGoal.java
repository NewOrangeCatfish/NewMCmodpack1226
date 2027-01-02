package io.github.neworangecatfish.btcf.mob.ai;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * BTW: eating comes before following the mother, or a calf that cannot reach her starves next to its food. Vanilla's follow
 * goal takes no movement flag, so it would keep pulling the baby away; this wraps it and holds it back while a graze goal runs.
 */
public class EatFirstGoal extends Goal {
    private final Mob mob;
    private final Goal follow;

    public EatFirstGoal(Mob mob, Goal follow) {
        this.mob = mob;
        this.follow = follow;
        setFlags(follow.getFlags());
    }

    private boolean eating() {
        return mob.goalSelector.getRunningGoals()
                .anyMatch(g -> g.getGoal() instanceof GrazeGoal || g.getGoal() instanceof MoveToGrazeGoal);
    }

    @Override
    public boolean canUse() {
        return !eating() && follow.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return !eating() && follow.canContinueToUse();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return follow.requiresUpdateEveryTick();
    }

    @Override
    public void start() {
        follow.start();
    }

    @Override
    public void tick() {
        if (!eating()) follow.tick(); // a graze goal that started this tick must not have its path overwritten
    }

    @Override
    public void stop() {
        follow.stop();
    }
}
