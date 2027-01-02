package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.item.ChiselItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * BTW RoughStoneBlock (read): the rock that natural stone and ores turn into. {@code damage} 0..15 is BTW's metadata. A
 * chisel used on it, or mined with one (or an iron pickaxe or better), takes one step per use: up to step 8, every second
 * step throws a stone piece, and an odd step (up to 5) with an iron tool or better skips three steps and throws a stone
 * brick piece instead; step 12 throws a gravel pile; the block at 15 is used up. Broken any other way it drops
 * 8 - damage/2 pieces below 8, otherwise 2 (below 12) or 1 gravel pile. The tool must be at least the strata's efficient
 * level (upper 0, mid 2, deep 3). The mid strata one is vanilla deepslate's rough form.
 */
public class RoughStoneBlock extends Block {
    public static final IntegerProperty DAMAGE = IntegerProperty.create("damage", 0, 15);

    public RoughStoneBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(DAMAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DAMAGE);
    }

    /** 0 upper (stone), 1 mid (deepslate), 2 deep. */
    public int strata() {
        String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath();
        return path.startsWith("deep_strata") ? 2 : path.startsWith("mid_strata") ? 1 : 0;
    }

    private ItemStack piece(boolean brick, int n) {
        return new ItemStack(BtcfItems.get(brick ? NaturalStone.brickPieceName(strata()) : NaturalStone.pieceName(strata())), n);
    }

    private static ItemStack gravel(int n) {
        return new ItemStack(BtcfItems.get("gravel_pile"), n);
    }

    /** What breaking the block at this damage gives (BTW method_410). */
    public List<ItemStack> componentDrops(int damage) {
        List<ItemStack> out = new ArrayList<>();
        if (damage < 8) out.add(piece(false, 8 - damage / 2));
        else out.add(gravel(damage < 12 ? 2 : 1));
        return out;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder b) {
        return componentDrops(state.getValue(DAMAGE));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack tool = player.getItemInHand(hand);
        if (!(tool.getItem() instanceof ChiselItem chisel)) return InteractionResult.PASS;
        if (chisel.harvestLevel() < NaturalStone.efficientLevel(strata())) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ServerLevel sl = (ServerLevel) level;
        if (state.getValue(DAMAGE) >= 15) {
            eject(sl, pos, hit.getDirection(), List.of(gravel(1)));
            sl.removeBlock(pos, false);
        } else {
            chip(sl, pos, state, hit.getDirection(), chisel.harvestLevel());
        }
        sl.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F + sl.random.nextFloat() * 0.3F);
        tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        return InteractionResult.CONSUME;
    }

    /** One chipping step for a tool of BTW level {@code toolLevel}; only for a block below step 15. */
    void chip(ServerLevel level, BlockPos pos, BlockState state, Direction side, int toolLevel) {
        List<ItemStack> out = new ArrayList<>();
        int d = step(state.getValue(DAMAGE), toolLevel, out);
        level.setBlock(pos, state.setValue(DAMAGE, d), 3);
        eject(level, pos, side, out);
    }

    /**
     * All the chipping steps left, in one hit, with the pieces an iron pickaxe would get on the way. The next hit breaks
     * the block. Used by pickaxes while the pickaxe ladder is on, so a block of stone takes 3 hits.
     */
    void finish(ServerLevel level, BlockPos pos, BlockState state, Direction side) {
        List<ItemStack> out = new ArrayList<>();
        for (int d = state.getValue(DAMAGE); d < 15;) d = step(d, 2, out);
        level.setBlock(pos, state.setValue(DAMAGE, 15), 3);
        eject(level, pos, side, out);
    }

    /** The damage after one step from {@code damage}; adds what that step throws to {@code out}. */
    private int step(int damage, int toolLevel, List<ItemStack> out) {
        int d = damage + 1;
        if (d <= 8) {
            if ((d & 1) == 0) out.add(piece(false, 1));
            else if (d <= 5 && toolLevel >= 2) {
                d += 3;
                out.add(piece(true, 1));
            }
        } else if (d == 12) out.add(gravel(1));
        return d;
    }

    static void eject(ServerLevel level, BlockPos pos, Direction side, List<ItemStack> drops) {
        Vec3 at = Vec3.atCenterOf(pos).add(side.getStepX() * 0.6, side.getStepY() * 0.6, side.getStepZ() * 0.6);
        for (ItemStack s : drops) {
            ItemEntity ie = new ItemEntity(level, at.x, at.y - 0.2, at.z, s);
            ie.setDeltaMovement(side.getStepX() * 0.1, side.getStepY() * 0.1 + 0.05, side.getStepZ() * 0.1);
            ie.setPickUpDelay(10);
            level.addFreshEntity(ie);
        }
    }
}
