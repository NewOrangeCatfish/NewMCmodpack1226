package io.github.neworangecatfish.btcf.extras;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.block.Block;

/**
 * BTW StumpRemoverItem: right click a stump and it is gone, no drops, one remover used. What counts as a stump is the block
 * tag {@code btcf:stump_removable} (work stump and charred stump now; chewed logs and wood cinders that are stumps
 * are for the thread that ports them to add). (BTW CE 3.1.1, CC BY 4.0)
 */
public class StumpRemoverItem extends Item {
    public static final TagKey<Block> REMOVABLE = TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "stump_removable"));

    public StumpRemoverItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!state.is(REMOVABLE) && !(state.getBlock() instanceof io.github.neworangecatfish.btcf.log.ChewedLogBlock
                && state.getValue(io.github.neworangecatfish.btcf.log.ChewedLogBlock.STUMP))
                && !(state.getBlock() instanceof io.github.neworangecatfish.btcf.log.WoodCindersBlock
                && state.getValue(io.github.neworangecatfish.btcf.log.WoodCindersBlock.STUMP))) return InteractionResult.PASS;
        var player = ctx.getPlayer();
        if (player != null && !player.mayInteract(level, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.levelEvent(2001, pos, Block.getId(state));
            level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
            if (player == null || !player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
