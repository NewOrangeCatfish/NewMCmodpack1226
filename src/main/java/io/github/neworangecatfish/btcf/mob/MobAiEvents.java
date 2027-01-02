package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.mob.ai.EatFirstGoal;
import io.github.neworangecatfish.btcf.mob.ai.FetchSquidGoal;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.ai.BreakBarricadeGoal;
import io.github.neworangecatfish.btcf.mob.ai.GrazeGoal;
import io.github.neworangecatfish.btcf.mob.ai.MoveToGrazeGoal;
import io.github.neworangecatfish.btcf.mob.ai.PanicOnHeadCrabGoal;
import io.github.neworangecatfish.btcf.mob.ai.SkeletonMountGoal;
import io.github.neworangecatfish.btcf.mob.ai.WildWolfRules;
import io.github.neworangecatfish.btcf.mob.ai.WolfHowlGoal;
import io.github.neworangecatfish.btcf.mob.ai.WildWolfTargetGoal;
import io.github.neworangecatfish.btcf.mob.ai.ZombieSecondaryTargetGoal;
import java.util.List;
import net.minecraft.world.entity.ai.goal.target.NonTameRandomTargetGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Adds the BTW AI goals to vanilla mobs when they join a level: zombies break barricades (priority 1), skeletons mount spiders
 * (priority 4), grazing animals graze and walk to graze. Goals are not saved, so this runs on every load.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class MobAiEvents {
    private MobAiEvents() {}

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        var e = event.getEntity();
        if (e instanceof Zombie z) {
            z.goalSelector.addGoal(1, new BreakBarricadeGoal(z));
            z.targetSelector.addGoal(3, new ZombieSecondaryTargetGoal(z));
            if (FetchSquidGoal.fetches(z)) {
                z.goalSelector.addGoal(3, new FetchSquidGoal(z));
            }
        } else if (e instanceof AbstractSkeleton s) {
            s.goalSelector.addGoal(4, new SkeletonMountGoal(s, 1.0D));
        } else if (e instanceof Wolf w) {
            wildWolfTargets(w);
        } else if (e instanceof Animal a && AnimalEvents.hasHunger(a)) {
            AnimalSpecies species = AnimalSpecies.of(a);
            if (species != null && species != AnimalSpecies.WOLF && species != AnimalSpecies.OCELOT) {
                a.goalSelector.addGoal(4, new GrazeGoal(a, species));
                a.goalSelector.addGoal(5, new MoveToGrazeGoal(a, species));
                eatBeforeFollowing(a);
            }
        }
    }

    private static void eatBeforeFollowing(Animal a) {
        for (var wrapped : List.copyOf(a.goalSelector.getAvailableGoals())) {
            if (wrapped.getGoal() instanceof FollowParentGoal follow) {
                a.goalSelector.removeGoal(follow);
                a.goalSelector.addGoal(wrapped.getPriority(), new EatFirstGoal(a, follow));
            }
        }
    }

    /** BTW wild wolf targeting: vanilla's prey goals are replaced by mood based ones (hungry, starving, hostile). */
    private static void wildWolfTargets(Wolf w) {
        w.goalSelector.addGoal(2, new PanicOnHeadCrabGoal(w, 1.0D));
        w.goalSelector.addGoal(8, new WolfHowlGoal(w, false));
        w.goalSelector.addGoal(8, new WolfHowlGoal(w, true));
        w.targetSelector.removeAllGoals(g -> g instanceof NonTameRandomTargetGoal);
        w.targetSelector.addGoal(4, new WildWolfTargetGoal<>(w, Villager.class, WildWolfRules::isWildAndHostile));
        w.targetSelector.addGoal(4, new WildWolfTargetGoal<>(w, Player.class, WildWolfRules::isWildAndHostile));
        w.targetSelector.addGoal(4, new WildWolfTargetGoal<>(w, Chicken.class, WildWolfRules::isWildAndHungry));
        w.targetSelector.addGoal(4, new WildWolfTargetGoal<>(w, Sheep.class, WildWolfRules::isWildAndHungry));
        w.targetSelector.addGoal(4, new WildWolfTargetGoal<>(w, Pig.class, WildWolfRules::isWildAndHungry));
        w.targetSelector.addGoal(4, new WildWolfTargetGoal<>(w, Cow.class, WildWolfRules::isWildAndStarving));
    }
}
