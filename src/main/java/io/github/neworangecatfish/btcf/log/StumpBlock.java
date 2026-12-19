package io.github.neworangecatfish.btcf.log;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW stump log: the base trunk block of every grown tree (BTW sets the stump flag, metadata | 12, on the trunk's bottom log).
 * It is a log for every purpose (leaf support, tags, drops), but a tool that cannot harvest it chews it instead of breaking it,
 * see {@link LogChewing}. An axe harvests it and gets the plain log.
 */
public class StumpBlock extends Block {
    private final int wood;

    public StumpBlock(Properties p, int wood) {
        super(p);
        this.wood = wood;
    }

    public int wood() {
        return wood;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return new ItemStack(LogChewing.vanillaLog(wood));
    }

    @Override
    public int getFlammability(BlockState s, BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return 5;
    }

    @Override
    public int getFireSpreadSpeed(BlockState s, BlockGetter level, BlockPos pos, net.minecraft.core.Direction face) {
        return 5;
    }

    /** (inferred) A stump log burnt by fire leaves a charred stump instead of vanishing. */
    @Override
    public void onCaughtFire(BlockState s, net.minecraft.world.level.Level level, BlockPos pos,
                             @javax.annotation.Nullable net.minecraft.core.Direction face,
                             @javax.annotation.Nullable net.minecraft.world.entity.LivingEntity igniter) {
        LogChewing.charr(level, pos, 0);
    }
}
