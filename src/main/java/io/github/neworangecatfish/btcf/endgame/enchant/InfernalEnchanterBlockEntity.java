package io.github.neworangecatfish.btcf.endgame.enchant;

import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW InfernalEnchanterTileEntity, client looks only: when a player comes within 4.5 blocks the four candles light with a
 * ghast fireball whoosh, and they keep flickering while the player stays. Holds no saved data. (read: specification)
 */
public class InfernalEnchanterBlockEntity extends BlockEntity {
    public static final double RANGE = 4.5;
    private final int[] sinceFlame = new int[4];
    private boolean playerNear;

    public InfernalEnchanterBlockEntity(BlockPos pos, BlockState state) {
        super(EndgameRegistry.ENCHANTER_BE.get(), pos, state);
    }

    public boolean candlesLit() {
        return playerNear;
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, InfernalEnchanterBlockEntity be) {
        if (level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, RANGE, false) == null) {
            be.playerNear = false;
            return;
        }
        RandomSource random = level.random;
        for (int i = 0; i < 4; i++) {
            if (!be.playerNear || ++be.sinceFlame[i] > 10 || random.nextInt(5) == 0) {
                double x = pos.getX() + (i == 1 || i == 3 ? 0.875 : 0.125);
                double y = pos.getY() + 0.925;
                double z = pos.getZ() + (i >= 2 ? 0.875 : 0.125);
                level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
                level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
                be.sinceFlame[i] = 0;
            }
        }
        if (!be.playerNear) {
            be.playerNear = true;
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.GHAST_SHOOT,
                    SoundSource.BLOCKS, 1.0F, random.nextFloat() * 0.4F + 0.8F, false);
        }
    }
}
