package io.github.neworangecatfish.btcf.mob;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;

/** Nightmare Mode Nitro Creeper: 15 tick fuse and a blast of 2.8 times the stage radius. Numbers from Nightmare Mode (MIT). */
public class NitroCreeper extends NightmareCreeper {
    public NitroCreeper(EntityType<? extends Creeper> type, Level level) {
        super(type, level, NITRO_FUSE);
    }

    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes();
    }

    public static boolean checkSpawnRules(EntityType<? extends net.minecraft.world.entity.monster.Monster> type, net.minecraft.world.level.ServerLevelAccessor level,
                                          net.minecraft.world.entity.MobSpawnType reason, net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        return io.github.neworangecatfish.btcf.nightmare.NightmareState.moreVariants() && nightmareSpawn(type, level, reason, pos, random);
    }

    @Override
    protected float blastMultiplier() {
        return (float) io.github.neworangecatfish.btcf.core.nightmare.NightmareRules.NITRO_BLAST_FACTOR;
    }
}
