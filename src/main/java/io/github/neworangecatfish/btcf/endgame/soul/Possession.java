package io.github.neworangecatfish.btcf.endgame.soul;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Base possession: a soul urn that hits a creature possesses it. A possessed creature is marked
 * ({@code btcf_possessed}), gets more speed and attack damage, and when it dies its soul looks for a new host within
 * 8 blocks. The per species behaviours of BTW (chickens that explode, sheep dive bombs, mutant cows) are NOT done here.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class Possession {
    private Possession() {}

    public static final String TAG = "btcf_possessed";
    private static final UUID SPEED_ID = UUID.fromString("7a1d54c2-6c0e-4b57-8d0e-3c8d1f5a9e01");
    private static final UUID ATTACK_ID = UUID.fromString("7a1d54c2-6c0e-4b57-8d0e-3c8d1f5a9e02");
    public static final double SPEED_BONUS = 0.3;
    public static final double HOST_RANGE = 8.0;

    public static boolean isPossessed(Mob m) {
        return m.getPersistentData().getBoolean(TAG);
    }

    /** Players, bosses and already possessed creatures cannot be possessed. */
    public static boolean canSoulAffect(Mob m) {
        return m instanceof PathfinderMob && !(m instanceof WitherBoss) && !(m instanceof EnderDragon) && !isPossessed(m) && m.isAlive();
    }

    public static boolean possess(Mob m, ServerPlayer cause, String source) {
        if (!canSoulAffect(m)) return false;
        m.getPersistentData().putBoolean(TAG, true);
        var speed = m.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.getModifier(SPEED_ID) == null) {
            speed.addPermanentModifier(new AttributeModifier(SPEED_ID, "btcf possession", SPEED_BONUS, AttributeModifier.Operation.MULTIPLY_BASE));
        }
        var attack = m.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack != null && attack.getModifier(ATTACK_ID) == null) {
            attack.addPermanentModifier(new AttributeModifier(ATTACK_ID, "btcf possession", 0.5, AttributeModifier.Operation.MULTIPLY_BASE));
        }
        if (m.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 12, 0.3, 0.3, 0.3, 0.02);
        }
        if (cause != null) {
            var id = ForgeRegistries.ENTITY_TYPES.getKey(m.getType());
            BtcfAdvancementApi.fire(cause, "possession", BtcfAdvancementApi.facts("entity", String.valueOf(id), "source", source));
        }
        return true;
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof Mob dead) || !isPossessed(dead) || !(dead.level() instanceof ServerLevel level)) return;
        AABB box = dead.getBoundingBox().inflate(HOST_RANGE);
        List<Mob> hosts = level.getEntitiesOfClass(Mob.class, box, Possession::canSoulAffect);
        if (hosts.isEmpty()) return;
        Mob host = hosts.get(level.random.nextInt(hosts.size()));
        DamageSource src = e.getSource();
        ServerPlayer cause = src.getEntity() instanceof ServerPlayer p ? p : null;
        possess(host, cause, "death");
    }

    public static boolean isPlayer(LivingEntity e) {
        return e instanceof net.minecraft.world.entity.player.Player;
    }
}
