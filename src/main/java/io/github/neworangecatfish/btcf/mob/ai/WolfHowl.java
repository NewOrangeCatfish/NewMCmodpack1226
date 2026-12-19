package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * BTW WolfHowlBehavior and SittingWolfHowlBehavior (read from the source). At night (13500 to 22500) a grown wolf may howl for 80
 * ticks: wild wolves on a full moon 1 in 240 per tick, a wolf that heard a howl in the last 80 ticks 1 in 240, otherwise a wild
 * wolf 1 in 4800, and that one tells every loaded wolf within 320 blocks (flat) to expect a howl for 95 ticks. A sitting wolf only
 * answers a heard howl. BTW CE ships no howl sound, so the wolf growls.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WolfHowl {
    private WolfHowl() {}

    public static final int HOWL_TICKS = 80;
    public static final int HEARD_TICKS = 95;
    public static final int FOLLOW_ODDS = 240;
    public static final int INITIATE_ODDS = 4800;
    public static final double NOTIFY_RANGE = 320.0;

    private static final Map<Wolf, Integer> HEARD = new WeakHashMap<>();
    private static final Map<Wolf, Integer> HOWLING = new WeakHashMap<>();

    /** Odds denominator for a wolf this tick, 0 for none. */
    public static int odds(boolean night, boolean baby, boolean wild, boolean fullMoon, int heard, boolean sitting) {
        if (!night || baby) {
            return 0;
        }
        boolean followed = heard > 0 && heard <= HOWL_TICKS;
        if (sitting) {
            return followed ? FOLLOW_ODDS : 0;
        }
        if (fullMoon && wild) {
            return FOLLOW_ODDS;
        }
        if (followed) {
            return FOLLOW_ODDS;
        }
        return wild ? INITIATE_ODDS : 0;
    }

    /** True when this wolf starts a group howl itself (the 1 in 4800 case), so it must tell the others. */
    public static boolean initiates(boolean fullMoon, boolean wild, int heard) {
        return !(fullMoon && wild) && !(heard > 0 && heard <= HOWL_TICKS) && wild;
    }

    public static int heard(Wolf w) {
        return HEARD.getOrDefault(w, 0);
    }

    public static void setHeard(Wolf w, int ticks) {
        if (ticks <= 0) {
            HEARD.remove(w);
        } else {
            HEARD.put(w, ticks);
        }
    }

    public static int howling(Wolf w) {
        return HOWLING.getOrDefault(w, 0);
    }

    public static void setHowling(Wolf w, int ticks) {
        if (ticks <= 0) {
            HOWLING.remove(w);
        } else {
            HOWLING.put(w, ticks);
        }
    }

    /** Tells every loaded wolf within 320 blocks (flat distance) that a howl has started. */
    public static int notifyOthers(Wolf source) {
        AABB box = new AABB(source.getX() - NOTIFY_RANGE, source.level().getMinBuildHeight(), source.getZ() - NOTIFY_RANGE,
                source.getX() + NOTIFY_RANGE, source.level().getMaxBuildHeight(), source.getZ() + NOTIFY_RANGE);
        int n = 0;
        for (Wolf w : source.level().getEntitiesOfClass(Wolf.class, box)) {
            if (w == source) {
                continue;
            }
            double dx = w.getX() - source.getX();
            double dz = w.getZ() - source.getZ();
            if (dx * dx + dz * dz < NOTIFY_RANGE * NOTIFY_RANGE) {
                setHeard(w, HEARD_TICKS);
                n++;
            }
        }
        return n;
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity() instanceof Wolf w && !w.level().isClientSide()) {
            Integer h = HEARD.get(w);
            if (h != null) {
                setHeard(w, h - 1);
            }
        }
    }
}
