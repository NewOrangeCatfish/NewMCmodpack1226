package io.github.neworangecatfish.btcf.endgame.vessel;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dragon experience: orbs a dying ender dragon drops are "not player owned" in BTW. Players cannot pick them up and
 * the orbs do not fly toward players; only a Vessel of the Dragon (or another machine) can take them. Here the
 * orb carries the tag {@code btcf_dragon_xp} in its persistent data.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class DragonXp {
    private DragonXp() {}

    public static final String TAG = "btcf_dragon_xp";

    public static boolean isDragonOrb(ExperienceOrb orb) {
        return orb.getPersistentData().getBoolean(TAG);
    }

    public static void mark(ExperienceOrb orb) {
        orb.getPersistentData().putBoolean(TAG, true);
    }

    /** Orbs that appear while a dragon is dying close to it are dragon orbs. */
    @SubscribeEvent
    public static void orbJoins(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !(e.getEntity() instanceof ExperienceOrb orb) || isDragonOrb(orb)) return;
        if (!(e.getLevel() instanceof ServerLevel level)) return;
        AABB box = orb.getBoundingBox().inflate(96);
        for (EnderDragon d : level.getEntitiesOfClass(EnderDragon.class, box)) {
            if (d.dragonDeathTime > 0) {
                mark(orb);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void tracked(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ExperienceOrb orb && e.getEntity() instanceof ServerPlayer p && isDragonOrb(orb)) {
            io.github.neworangecatfish.btcf.endgame.net.EndgameNetwork.dragonOrb(p, orb);
        }
    }

    /** Players cannot take dragon orbs. */
    @SubscribeEvent
    public static void pickup(PlayerXpEvent.PickupXp e) {
        if (isDragonOrb(e.getOrb())) e.setCanceled(true);
    }

}
