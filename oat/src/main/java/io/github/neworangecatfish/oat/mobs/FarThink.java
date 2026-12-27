package io.github.neworangecatfish.oat.mobs;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.github.neworangecatfish.oat.Oat;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * A calm mob far from every player looks for something to hunt or to run from four times less often: every 8 ticks instead
 * of every 2. What it is already doing goes on as before, and so does everything else it decides (wandering, grazing,
 * breeding, looking around).
 *
 * <p>"Far" means more than 48 blocks, and also more than the mob's own follow range, so a mob that can see a player from
 * 120 blocks still notices them at once. Bosses, hunting, hurt, burning, leashed or ridden mobs, raiders in a raid and other
 * mods' mobs always think at full speed.
 */
@Mod.EventBusSubscriber(modid = Oat.MOD_ID)
public final class FarThink {
    public static final double NEAR = 48.0D;
    /** Extra room on top of the follow range. */
    private static final double MARGIN = 4.0D;
    /** Mobs with this much health are treated as bosses, whoever added them. */
    private static final float BOSS_HEALTH = 100.0F;
    /** A new mob gets two seconds at full speed to find its feet. */
    private static final int NEW_MOB_TICKS = 40;
    /** A far mob starts a search on one of every four of vanilla's full goal ticks. */
    private static final int SLOW_PERIOD = 8;

    public static final TagKey<EntityType<?>> FULL_BRAIN = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(Oat.MOD_ID, "full_brain"));

    /** Concurrent: in single player the client thread clears it too, when tags arrive. */
    private static final Map<EntityType<?>, Boolean> SLOWABLE = new ConcurrentHashMap<>();

    private FarThink() {}

    @SubscribeEvent
    public static void onTags(TagsUpdatedEvent event) {
        SLOWABLE.clear();
    }

    /** Whether this kind of mob may ever think slowly: the game's own and btcf's, without the bosses in the tag. */
    public static boolean slowable(EntityType<?> type) {
        Boolean known = SLOWABLE.get(type);
        if (known == null) {
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(type);
            known = id != null && (id.getNamespace().equals("minecraft") || id.getNamespace().equals("btcf")) && !type.is(FULL_BRAIN);
            SLOWABLE.put(type, known);
        }
        return known;
    }

    /** Whether this mob may think slowly now, with these players in its world. */
    public static boolean far(Mob mob, List<? extends Player> players) {
        if (mob.tickCount < NEW_MOB_TICKS || mob.getTarget() != null || mob.getLastHurtByMob() != null || mob.hurtTime > 0
                || mob.isOnFire() || mob.isLeashed() || mob.isVehicle() || mob.isPassenger() || mob.getMaxHealth() >= BOSS_HEALTH
                || !slowable(mob.getType()) || mob instanceof Raider raider && raider.hasActiveRaid()) {
            return false;
        }
        double range = NEAR;
        var follow = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (follow != null) {
            range = Math.max(range, follow.getValue() + MARGIN);
        }
        double rangeSquared = range * range;
        for (Player player : players) {
            if (!player.isSpectator() && player.distanceToSqr(mob) < rangeSquared) {
                return false;
            }
        }
        return true;
    }

    /** Whether a far mob may start a search on this tick. Mobs take turns, by their id. */
    public static boolean turn(int serverTick, int mobId) {
        return Math.floorMod(serverTick + mobId, SLOW_PERIOD) < 2;
    }
}
