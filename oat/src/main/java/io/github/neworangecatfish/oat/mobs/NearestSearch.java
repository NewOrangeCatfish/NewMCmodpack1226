package io.github.neworangecatfish.oat.mobs;

import java.util.List;
import java.util.function.Predicate;

import io.github.neworangecatfish.oat.mixin.mobs.search.TargetingConditionsAccessor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

/**
 * The nearest entity a mob accepts, the same one vanilla's {@code getNearestEntity} picks, but asking the cheap questions
 * first. Vanilla runs the whole test (alive, the goal's own filter, team, range, line of sight) on every candidate and only
 * then compares distances. Here a candidate that is not nearer than the best so far is skipped, and the goal's own filter is
 * asked before the rest: it usually says no, and "is it alive" takes a lock. Only used with the mobs.search mixins.
 */
public final class NearestSearch {
    private NearestSearch() {}

    public static <T extends LivingEntity> T find(List<? extends T> candidates, TargetingConditions conditions, LivingEntity attacker,
                                                  double x, double y, double z) {
        Predicate<LivingEntity> filter = ((TargetingConditionsAccessor) conditions).oat$selector();
        T best = null;
        double bestDistance = -1.0D;
        for (T candidate : candidates) {
            double distance = candidate.distanceToSqr(x, y, z);
            // Vanilla takes a later candidate only when it is strictly nearer.
            if (bestDistance != -1.0D && !(distance < bestDistance)) {
                continue;
            }
            if (candidate == attacker || filter != null && !filter.test(candidate) || !conditions.test(attacker, candidate)) {
                continue;
            }
            best = candidate;
            bestDistance = distance;
        }
        return best;
    }
}
