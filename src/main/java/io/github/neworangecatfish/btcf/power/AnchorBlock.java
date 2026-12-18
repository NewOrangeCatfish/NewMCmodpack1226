package io.github.neworangecatfish.btcf.power;

import net.minecraft.world.level.block.Block;

/** The weight under the rope. It and the platform blocks linked to it become a {@link MovingPlatformEntity} when the pulley moves. */
public class AnchorBlock extends Block {
    public AnchorBlock(Properties props) {
        super(props);
    }

    @Override
    public boolean isLadder(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.LevelReader level,
                            net.minecraft.core.BlockPos pos, net.minecraft.world.entity.LivingEntity entity) {
        return true;
    }
}
