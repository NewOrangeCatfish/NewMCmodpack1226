package io.github.neworangecatfish.btcf.endgame.soul;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Possession after BTW CE (PathAwareEntity): only species in the entity type tag {@code btcf:possessable} (chicken, pig,
 * cow, mooshroom, sheep, wolf, villager, horse family; the squid has its own rules in {@code SquidEvents}) can be
 * possessed. Level 1 starts the possession, after 2400 + rand(2400) ticks it becomes level 2 (fully possessed) and the
 * species behaviour starts ({@link PossessionBehaviours}). A possessed creature that dies passes the soul to another
 * creature within 16 blocks. In the Nether every unpossessed creature of those species has a 1 in 1000 chance per tick.
 * Sources (advancement fact {@code source}): {@code btcf:death}, {@code btcf:soul_urn}, {@code btcf:hopper_filtering},
 * {@code btcf:hopper_explosion}, {@code btcf:nether_exposure}, {@code btcf:nether_portal}, {@code minecraft:wolf}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class Possession {
    private Possession() {}

    /** Kept for the squid code of the mobs port, which reads the same flag. True from level 1. */
    public static final String TAG = "btcf_possessed";
    public static final String LEVEL_TAG = "btcf_possession_level";
    public static final String TIMER_TAG = "btcf_possession_timer";
    public static final TagKey<EntityType<?>> POSSESSABLE = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(BtcfInfo.MOD_ID, "possessable"));

    public static final double SOUL_RANGE = 16.0;
    public static final int NETHER_EXPOSURE_CHANCE = 1000;
    /** A nether portal block: 1 in 10 per random tick, overworld only. */
    public static final int PORTAL_CHANCE = 10;
    public static final int BASE_TIME = 2400;
    public static final int TIME_SPREAD = 2400;

    public static final String SRC_DEATH = "btcf:death";
    public static final String SRC_URN = "btcf:soul_urn";
    public static final String SRC_HOPPER_FILTERING = "btcf:hopper_filtering";
    public static final String SRC_HOPPER_EXPLOSION = "btcf:hopper_explosion";
    public static final String SRC_NETHER_EXPOSURE = "btcf:nether_exposure";
    public static final String SRC_NETHER_PORTAL = "btcf:nether_portal";
    public static final String SRC_WOLF = "minecraft:wolf";

    public static int level(Mob m) {
        return m.getPersistentData().getInt(LEVEL_TAG);
    }

    public static boolean isPossessed(Mob m) {
        return level(m) > 0 || m.getPersistentData().getBoolean(TAG);
    }

    public static boolean isFullyPossessed(Mob m) {
        return level(m) > 1;
    }

    public static boolean canTypeBePossessed(Mob m) {
        return m.getType().is(POSSESSABLE) || m instanceof Squid;
    }

    /** BTW getCanCreatureBePossessedFromDistance: a possessable species, alive, not yet possessed. */
    public static boolean canSoulAffect(Mob m) {
        return canTypeBePossessed(m) && m.isAlive() && !isPossessed(m);
    }

    /** Backwards compatible entry (urn): possesses with the soul urn as source. {@code cause} is not needed any more, players nearby are credited. */
    public static boolean possess(Mob m, ServerPlayer cause, String source) {
        return initiate(m, source);
    }

    /** BTW initiatePossession: level 1, timer, sound, credit to players within 33 blocks. Returns false when the creature cannot be possessed. */
    public static boolean initiate(Mob m, String source) {
        if (!canSoulAffect(m) || !(m.level() instanceof ServerLevel level)) return false;
        var tag = m.getPersistentData();
        if (m instanceof Squid squid) {
            if (!SquidEvents.possess(squid)) return false;
            tag.putInt(LEVEL_TAG, 2);
        } else {
            tag.putBoolean(TAG, true);
            tag.putInt(LEVEL_TAG, 1);
            tag.putInt(TIMER_TAG, BASE_TIME + level.random.nextInt(TIME_SPREAD));
            m.setPersistenceRequired();
        }
        level.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, m.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.NEUTRAL, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
        // BTW villagers are our own entity type; the achievement and the soul rules mean any villager
        var id = ForgeRegistries.ENTITY_TYPES.getKey(m instanceof net.minecraft.world.entity.npc.Villager ? EntityType.VILLAGER : m.getType());
        BtcfAdvancementApi.fireNear(level, m.blockPosition(), 33, "possession", BtcfAdvancementApi.facts("entity", String.valueOf(id), "source", source));
        return true;
    }

    /** BTW attemptToPossessNearbyCreature: the first possessable creature in range takes the soul. */
    public static boolean attemptNearby(Mob from, double range, String source) {
        if (!(from.level() instanceof ServerLevel level)) return false;
        for (Mob other : level.getEntitiesOfClass(Mob.class, from.getBoundingBox().inflate(range), Possession::canSoulAffect)) {
            if (other != from && initiate(other, source)) return true;
        }
        return false;
    }

    /** BTW attemptToPossessCreaturesAroundBlock (hoppers, nether portals). Returns how many of {@code count} souls were left over. */
    public static int attemptAroundBlock(ServerLevel level, BlockPos pos, int count, int cubicRange, String source) {
        AABB box = new AABB(pos.getX() - cubicRange, pos.getY() - cubicRange, pos.getZ() - cubicRange,
                pos.getX() + 1 + cubicRange, pos.getY() + 1 + cubicRange, pos.getZ() + 1 + cubicRange);
        for (Mob m : level.getEntitiesOfClass(Mob.class, box, Possession::canSoulAffect)) {
            if (count <= 0) break;
            if (initiate(m, source)) count--;
        }
        return count;
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent e) {
        if (!(e.getEntity() instanceof Mob m) || !(m.level() instanceof ServerLevel level) || !m.isAlive()) return;
        if (!canTypeBePossessed(m) || m instanceof Squid) return;
        int lvl = level(m);
        if (lvl == 0) {
            if (level.dimension() == Level.NETHER && level.random.nextInt(NETHER_EXPOSURE_CHANCE) == 0) initiate(m, SRC_NETHER_EXPOSURE);
            return;
        }
        if (lvl == 1) {
            if (m.isBaby()) return; // BTW: the soul takes a young animal over only once it has grown
            var tag = m.getPersistentData();
            int t = Math.max(0, tag.getInt(TIMER_TAG) - 1);
            tag.putInt(TIMER_TAG, t);
            if (t == 0) {
                tag.putInt(LEVEL_TAG, 2);
                level.playSound(null, m.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.NEUTRAL, 1.5F, 0.5F);
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 20, 0.4, 0.4, 0.4, 0.03);
                PossessionBehaviours.onFullPossession(m, level);
            }
            return;
        }
        PossessionBehaviours.tickFull(m, level);
    }

    /** A possessed creature dies: the soul looks for a new host within 16 blocks (BTW attemptToPossessNearbyCreatureOnDeath). */
    @SubscribeEvent
    public static void died(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Mob dead) || !isPossessed(dead) || dead.level().isClientSide) return;
        attemptNearby(dead, SOUL_RANGE, SRC_DEATH);
    }
}
