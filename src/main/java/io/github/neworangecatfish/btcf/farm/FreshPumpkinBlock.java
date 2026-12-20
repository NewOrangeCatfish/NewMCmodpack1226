package io.github.neworangecatfish.btcf.farm;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The BTW fresh pumpkin. Owner rule (playtest 2): it is harvested with an axe only, and the only way to carve it is shears, which
 * give pumpkin seeds (like vanilla). There is no hand or crafting grid carving.
 */
public class FreshPumpkinBlock extends GourdBlock {
    public FreshPumpkinBlock(Properties props, Supplier<Item> burstItem, int burstCount) {
        super(props, burstItem, burstCount);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.SHEARS)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            Direction face = hit.getDirection().getAxis() == Direction.Axis.Y ? player.getDirection().getOpposite() : hit.getDirection();
            level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.setBlock(pos, io.github.neworangecatfish.btcf.registry.BtcfBlocks.get("carved_pumpkin").defaultBlockState()
                    .setValue(CarvedPumpkinBlock.FACING, face), Block.UPDATE_ALL_IMMEDIATE);
            Block.popResource(level, pos.relative(face), new ItemStack(Items.PUMPKIN_SEEDS, 4));
            held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
