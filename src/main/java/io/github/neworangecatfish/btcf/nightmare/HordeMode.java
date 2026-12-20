package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.HordeRules;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode challenge Horde Mode: every hostile mob has perfect awareness of the nearest player and chases from anywhere, also
 * through walls (the add-on's tooltip; its 1.1.6 source has no code for the config, so this is new code from the tooltip). A mob gets
 * a follow range of 128 blocks when it joins the world and picks the nearest player as its target every 10 ticks while it has none.
 * Switched by the server config {@code nightmare.horde-mode}; numbers in {@link HordeRules}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class HordeMode {
    private HordeMode() {}

    /** Hostile mobs that fight on their own: monsters, not the neutral ones (zombified piglins, endermen, bees) that wait to be angered. */
    public static boolean isHordeMob(Mob mob) {
        return mob instanceof Enemy && !(mob instanceof NeutralMob);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide || !(e.getEntity() instanceof Mob mob) || !isHordeMob(mob) || !NightmareToggles.horde()) {
            return;
        }
        widenFollowRange(mob);
    }

    /** Raises the follow range of a mob to 128 blocks (never lowers it). */
    public static void widenFollowRange(Mob mob) {
        AttributeInstance range = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (range != null) {
            range.setBaseValue(HordeRules.followRange(range.getBaseValue()));
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Mob mob) || mob.level().isClientSide || !HordeRules.retargetDue(mob.tickCount, mob.getId())
                || !isHordeMob(mob) || !NightmareToggles.horde()) {
            return;
        }
        Player nearest = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), HordeRules.SEARCH_RANGE, true);
        if (nearest != null) {
            retarget(mob, nearest);
        }
    }

    /** Takes the player as the target if the mob has none (or its target is dead); returns true if it did. */
    public static boolean retarget(Mob mob, Player player) {
        var current = mob.getTarget();
        if (!HordeRules.needsTarget(current != null, current != null && current.isAlive())) {
            return false;
        }
        if (mob.getTarget() != player) {
            mob.setTarget(player);
        }
        widenFollowRange(mob);
        return true;
    }
}
