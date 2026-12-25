package io.github.neworangecatfish.btcf.nightmare.glitch;

import io.github.neworangecatfish.btcf.mob.NightmareCreeper;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import java.util.function.BiConsumer;

/**
 * Nightmare Mode Glitch Creeper, the safe version (idea and numbers from Nightmare Mode 1.1.6 by elmi2305, MIT; new code).
 * Original: fuse 80, no blast, and when it goes off it kicks its target from the server with garbage text and sets their health
 * to a random value. Here it keeps the fuse, the no-blast rule, the health and the spawn odds, but it never disconnects a player
 * and never touches their health: it only sends the player a packet that starts a client-side scare (garbled screen, fake
 * "Connection Lost" panel that fades by itself, buzzing sound). Needs the config More Variants.
 */
public class GlitchCreeper extends NightmareCreeper {
    /** Where the scare goes; tests replace it because a mock player has no connection. */
    public BiConsumer<ServerPlayer, Integer> sink = GlitchNetwork::send;

    public GlitchCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level, GlitchEffect.FUSE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes();
    }

    @Override
    protected float blastMultiplier() {
        return 0.0F;
    }

    @Override
    public int chargeMode() {
        return -1;
    }

    @Override
    public void applyNightmareStats(int p, boolean bloodMoon) {
        NightmareMobs.setBase(this, Attributes.MAX_HEALTH, GlitchEffect.health(p));
        setHealth(getMaxHealth());
    }

    @Override
    protected void onBlast() {
        ServerPlayer victim = getTarget() instanceof ServerPlayer target ? target
                : level().getNearestPlayer(this, 16.0) instanceof ServerPlayer near ? near : null;
        if (victim != null) {
            sink.accept(victim, random.nextInt());
        }
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.moreVariants() && random.nextInt(GlitchEffect.SPAWN_ODDS) == 0 && nightmareSpawn(type, level, reason, pos, random);
    }
}
