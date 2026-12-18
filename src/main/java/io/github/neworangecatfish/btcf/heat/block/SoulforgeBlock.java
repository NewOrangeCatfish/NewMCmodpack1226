package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.menu.SoulforgeMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Soulforge: a 4x4 crafting grid. No block entity: items left in the grid are given back when the screen closes. */
public class SoulforgeBlock extends Block {
    public SoulforgeBlock(Properties props) { super(props); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new SoulforgeMenu(id, inv, ContainerLevelAccess.create(level, pos)),
                Component.translatable("container.btcf.soulforge")));
        return InteractionResult.CONSUME;
    }
}
