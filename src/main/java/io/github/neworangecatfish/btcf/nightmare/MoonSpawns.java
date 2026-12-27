package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.MoonSpawnRules;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode spawning on a Blood Moon, in Hell and in an eclipse (nm015, nm018; numbers in {@link MoonSpawnRules}): light
 * stops nothing on a Blood Moon or in Hell, an eclipse lets monsters appear in daylight, and monsters far above or below the
 * player are cleared away so that new ones can come.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class MoonSpawns {
    private MoonSpawns() {}

    /**
     * On a Blood Moon or in an eclipse a monster may also appear on glass, leaves and other blocks that usually refuse it.
     * The game asks about the block twice (the position, then the monster's own rules), and both ask here.
     */
    public static boolean anySurface(BlockState state, EntityType<?> type) {
        return type.getCategory() == MobCategory.MONSTER && NightmareState.enabled()
                && (NightmareState.bloodMoon() || NightmareState.eclipse()) && !state.isAir() && state.getFluidState().isEmpty();
    }

    /**
     * The game's last check refuses a monster where the light is above 12, after the darkness rule already allowed it. On a
     * Blood Moon, in Hell and, under an open sky, in an eclipse, {@link #darkEnough} is the only light rule.
     */
    public static boolean lastLightCheckOff(LevelAccessor level) {
        return NightmareState.enabled() && (NightmareState.bloodMoon() || NightmareState.hell()
                || NightmareState.eclipse() && level.dimensionType().hasSkyLight());
    }

    /** True or false where Nightmare Mode decides whether it is dark enough for a monster, null to leave it to the game. */
    public static Boolean darkEnough(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        if (!NightmareState.enabled()) {
            return null;
        }
        if (NightmareState.bloodMoon() || NightmareState.hell()) {
            return true;
        }
        if (NightmareState.eclipse() && level.getLevel().dimensionType().hasSkyLight()) {
            return MoonSpawnRules.eclipseLightAllows(level.getBrightness(LightLayer.SKY, pos), level.getBrightness(LightLayer.BLOCK, pos),
                    level.getLevel().getSkyDarken(), random.nextInt(8));
        }
        return null;
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Mob mob) || mob.level().isClientSide || !(mob instanceof Enemy)
                || !MoonSpawnRules.despawnCheckDue(mob.tickCount) || !NightmareState.enabled()
                || !NightmareState.bloodMoon() && !NightmareState.hell()) {
            return;
        }
        despawnStep(mob, mob.getRandom().nextInt(3));
    }

    /** One removal check; true when the monster was removed. */
    public static boolean despawnStep(Mob mob, int roll3) {
        if (mob instanceof WitherBoss || mob instanceof EnderDragon || mob.isPersistenceRequired() || mob.requiresCustomPersistence()) {
            return false;
        }
        Player near = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), MoonSpawnRules.DESPAWN_PLAYER_RANGE, true);
        boolean onWood = mob.level().getBlockState(mob.blockPosition().below()).is(BlockTags.MINEABLE_WITH_AXE);
        // shulkers, wardens and the like never despawn on their own, and this must not be the thing that removes them
        if (!mob.removeWhenFarAway(near == null ? Double.MAX_VALUE : near.distanceToSqr(mob))) {
            return false;
        }
        if (!MoonSpawnRules.despawns(near != null, near == null ? 0 : Math.abs(near.getY() - mob.getY()), onWood, roll3)) {
            return false;
        }
        mob.discard();
        return true;
    }
}
