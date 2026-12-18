package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.ai.BreakBarricadeGoal;
import io.github.neworangecatfish.btcf.mob.ai.GrazeGoal;
import io.github.neworangecatfish.btcf.mob.ai.MoveToGrazeGoal;
import io.github.neworangecatfish.btcf.mob.ai.SkeletonMountGoal;
import net.minecraft.world.entity.animal.Animal;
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
        } else if (e instanceof AbstractSkeleton s) {
            s.goalSelector.addGoal(4, new SkeletonMountGoal(s, 1.0D));
        } else if (e instanceof Animal a && AnimalEvents.hasHunger(a)) {
            AnimalSpecies species = AnimalSpecies.of(a);
            if (species != null && species != AnimalSpecies.WOLF && species != AnimalSpecies.OCELOT) {
                a.goalSelector.addGoal(4, new GrazeGoal(a, species));
                a.goalSelector.addGoal(5, new MoveToGrazeGoal(a, species));
            }
        }
    }
}
