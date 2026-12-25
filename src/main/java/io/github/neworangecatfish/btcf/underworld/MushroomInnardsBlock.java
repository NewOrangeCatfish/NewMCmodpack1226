package io.github.neworangecatfish.btcf.underworld;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.server.level.ServerLevel;

/**
 * Unstable innards of a giant mushroom. They look like the ordinary ones: digging one sets off a burning blast, and a
 * blast that takes one lets a silverfish out.
 */
public class MushroomInnardsBlock extends Block {
    private static final float POWER = 2.75F;

    public MushroomInnardsBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest,
            FluidState fluid) {
        boolean removed = super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        if (removed && !level.isClientSide) {
            level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, POWER, true,
                    Level.ExplosionInteraction.BLOCK);
        }
        return removed;
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (level instanceof ServerLevel server) {
            EntityType.SILVERFISH.spawn(server, pos, MobSpawnType.TRIGGERED);
        }
    }
}
