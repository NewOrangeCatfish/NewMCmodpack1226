package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.MobScaling;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.mob.JungleSpider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode spider rules (numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code): from the Nether on one new
 * spider in six is a jungle spider, bites poison (and starve after the Wither), and a bite on a player calls spiders within
 * 16 blocks.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class SpiderRules {
    private SpiderRules() {}

    public static boolean shouldBeJungleSpider(RandomSource random, int p) {
        return (p >= 1 || NightmareState.evolvedMobs()) && random.nextInt(6) == 0;
    }

    public static JungleSpider replaceWithJungleSpider(Spider spider, ServerLevel level) {
        JungleSpider jungle = BtcfMobs.JUNGLE_SPIDER.get().create(level);
        jungle.moveTo(spider.getX(), spider.getY(), spider.getZ(), spider.getYRot(), spider.getXRot());
        jungle.finalizeSpawn(level, level.getCurrentDifficultyAt(spider.blockPosition()), MobSpawnType.NATURAL, null, null);
        level.addFreshEntity(jungle);
        spider.discard();
        return jungle;
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent e) {
        if (e.getEntity().level().isClientSide || !NightmareState.enabled() || !(e.getSource().getDirectEntity() instanceof Spider spider)
                || e.getSource().getDirectEntity() != e.getSource().getEntity()
                || spider instanceof io.github.neworangecatfish.btcf.mob.FireSpider) { // a fire spider's bite has no venom
            return;
        }
        int p = NightmareState.stage().progress();
        if (spider.getRandom().nextDouble() < MobScaling.spiderVenomChance(p)) {
            venom(spider, e.getEntity(), p, true);
        }
    }

    /** Applies the venom of a bite; with {@code alert} a bitten player also wakes spiders nearby. */
    public static void venom(Mob spider, LivingEntity target, int p, boolean alert) {
        if (target instanceof Player player && (player.getAbilities().instabuild || player.isSpectator())) {
            return;
        }
        if (alert && target instanceof Player player) {
            for (Spider other : spider.level().getEntitiesOfClass(Spider.class, spider.getBoundingBox().inflate(16, 8, 16))) {
                if (other.getTarget() == null) {
                    other.setTarget(player);
                }
            }
        }
        if (p <= 1) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, MobScaling.VENOM_EARLY_TICKS, 0));
        } else {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, MobScaling.VENOM_LATE_TICKS, 1));
            target.addEffect(new MobEffectInstance(MobEffects.HUNGER, MobScaling.VENOM_HUNGER_TICKS, 0));
        }
    }
}
