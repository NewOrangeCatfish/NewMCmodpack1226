package io.github.neworangecatfish.btcf.mob;

import io.github.neworangecatfish.btcf.core.nightmare.NightmareRules;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Nightmare Mode Lightning Creeper (numbers from Nightmare Mode, MIT): always charged, spawns only in thunderstorms above
 * y 50, follow range 32, fuse 90 minus 10 per stage, and it goes for the nearest player within 70 blocks.
 */
public class LightningCreeper extends NightmareCreeper {
    public LightningCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level, NightmareRules.lightningCreeperFuse(0));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes().add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    public int chargeMode() {
        return 1;
    }

    @Override
    public void applyNightmareStats(int p, boolean bloodMoon) {
        ((io.github.neworangecatfish.btcf.mixin.CreeperAccessor) this).btcf$setMaxSwell(NightmareRules.lightningCreeperFuse(p));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && getTarget() == null && tickCount % 10 == 0) {
            Player player = level().getNearestPlayer(this, 70.0D);
            if (player != null && !player.getAbilities().instabuild && !player.isSpectator()) {
                setTarget(player);
            }
        }
    }

    public static boolean checkSpawnRules(EntityType<? extends Monster> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return NightmareState.enabled() && level.getLevelData().isThundering() && pos.getY() > 50
                && Monster.checkMonsterSpawnRules(type, level, reason, pos, random);
    }
}
