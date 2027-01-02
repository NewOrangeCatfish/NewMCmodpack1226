package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.SpiderWebProjectile;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.EnumSet;

/**
 * BTW spider web spitting: a spider holds a web ready once its timer is 0 (24000 ticks after it spawns, 0 for a cave spider).
 * With a target 6 to 10 blocks away that is not already in a web and not a spider, it spits with 1 in 10 per check, then the timer
 * restarts at 24000. The timer is saved as {@code btcf_time_to_web}.
 */
public class SpiderWebGoal extends Goal {
    public static final int WEB_DELAY = 24000;
    public static final String TAG = "btcf_time_to_web";

    private final Spider spider;

    public SpiderWebGoal(Spider spider) {
        this.spider = spider;
        setFlags(EnumSet.noneOf(Flag.class));
    }

    public static int timer(Spider s) {
        return s.getPersistentData().getInt(TAG);
    }

    public static boolean hasWeb(Spider s) {
        return s.getPersistentData().contains(TAG) && timer(s) <= 0;
    }

    /** Distance rule of BTW: 6 up to but not including 10 blocks. */
    public static boolean inSpitRange(double distance) {
        return distance >= 6.0 && distance < 10.0;
    }

    @Override
    public boolean canUse() {
        LivingEntity t = spider.getTarget();
        if (t == null || !hasWeb(spider) || t instanceof Spider || !inSpitRange(spider.distanceTo(t))) {
            return false;
        }
        if (t.level().getBlockState(t.blockPosition()).is(Blocks.COBWEB)) {
            return false;
        }
        return spider.getRandom().nextInt(reducedTickDelay(10)) == 0;
    }

    @Override
    public void start() {
        LivingEntity t = spider.getTarget();
        if (t != null && !spider.level().isClientSide()) {
            int delay = io.github.neworangecatfish.btcf.nightmare.SpiderShots.onSpit(spider, t);
            if (delay < 0) {
                spider.level().addFreshEntity(SpiderWebProjectile.spit(spider, t));
                spider.level().playSound(null, spider.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.5F, 0.4F);
                delay = delayAfterSpit(spider);
            }
            spider.getPersistentData().putInt(TAG, delay);
        }
    }

    /** 24000 ticks as in BTW; under Nightmare Mode 10 ticks one time in ten, otherwise 16000 minus 3000 per world stage. */
    public static int delayAfterSpit(Spider spider) {
        return io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()
                ? io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.spiderWebDelay(
                        io.github.neworangecatfish.btcf.nightmare.NightmareState.stage().progress(), spider.getRandom().nextDouble())
                : WEB_DELAY;
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        @SubscribeEvent
        public static void join(EntityJoinLevelEvent event) {
            if (!event.getLevel().isClientSide() && event.getEntity() instanceof Spider s) {
                if (!s.getPersistentData().contains(TAG)) {
                    // Nightmare Mode: a black widow has its first web after 50 to 150 seconds
                    int first = s instanceof net.minecraft.world.entity.monster.CaveSpider ? 0
                            : s instanceof io.github.neworangecatfish.btcf.mob.BlackWidow
                                    && io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled()
                                    ? 1000 + s.getRandom().nextInt(2000) : delayAfterSpit(s);
                    s.getPersistentData().putInt(TAG, first);
                }
                s.goalSelector.addGoal(3, new SpiderWebGoal(s));
            }
        }

        @SubscribeEvent
        public static void tick(LivingEvent.LivingTickEvent event) {
            if (event.getEntity() instanceof Spider s && !s.level().isClientSide()) {
                int t = timer(s);
                if (t > 0) {
                    s.getPersistentData().putInt(TAG, t - 1);
                }
            }
        }
    }
}
