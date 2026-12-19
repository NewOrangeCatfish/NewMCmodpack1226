package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Spiders stay hostile in daylight (owner, playtest 1, 2026-12-19). Vanilla spiders drop their target in bright light:
 * {@code Spider.SpiderTargetGoal} refuses to start when the light level dependent value is 0.5 or more, and
 * {@code Spider.SpiderAttackGoal} gives up on a 1 in 100 roll per tick. On join the two vanilla goals are swapped for the
 * plain target and melee goals, so a spider that sees a player attacks day and night.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DaylightHostility {
    private DaylightHostility() {}

    private static final String VANILLA_SPIDER_GOAL_PREFIX = "net.minecraft.world.entity.monster.Spider$";

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Spider spider) {
            apply(spider);
        }
    }

    /** Swaps the light-shy vanilla goals of one spider. Returns true when something was replaced. */
    public static boolean apply(Spider spider) {
        boolean attack = removeVanilla(spider.goalSelector);
        boolean target = removeVanilla(spider.targetSelector);
        if (attack) {
            spider.goalSelector.addGoal(4, new MeleeAttackGoal(spider, 1.0D, true));
        }
        if (target) {
            spider.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(spider, Player.class, true));
            spider.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(spider, net.minecraft.world.entity.animal.IronGolem.class, true));
        }
        return attack || target;
    }

    private static boolean removeVanilla(GoalSelector selector) {
        boolean[] found = {false};
        selector.removeAllGoals(g -> {
            boolean vanilla = g.getClass().getName().startsWith(VANILLA_SPIDER_GOAL_PREFIX);
            found[0] |= vanilla;
            return vanilla;
        });
        return found[0];
    }
}
