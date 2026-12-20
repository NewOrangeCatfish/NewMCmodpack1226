package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Spider;

/**
 * Nightmare Mode: a spider with no player to hunt goes after the nearest chicken within 16 blocks (NM EntityRainSpider
 * findPlayerToAttack, MIT, new code; NM only does it for the rain spider, the owner wants it for every spider). It sits after the
 * player target goals in the target selector, so a player in range is still preferred. The web goal spits at a chicken like at a player.
 */
public class SpiderChickenGoal extends NearestAttackableTargetGoal<Chicken> {
    public SpiderChickenGoal(Spider spider) {
        super(spider, Chicken.class, 10, true, false, null);
    }

    @Override
    public boolean canUse() {
        return NightmareState.enabled() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return NightmareState.enabled() && super.canContinueToUse();
    }
}
