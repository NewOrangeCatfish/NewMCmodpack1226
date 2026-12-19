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
 * BTW RoughStoneBlock (read): the rock an ore turns into. {@code damage} 0..15 is BTW's metadata. A chisel used on it takes
 * one step per use: up to step 8, every second step throws a stone piece, and an odd step (up to 5) with an iron chisel
 * or better skips three steps and throws a stone brick piece instead; step 12 throws a gravel pile; the block at 15 is
 * used up. Broken, it drops 8 - damage/2 pieces below 8, otherwise 2 (below 12) or 1 gravel pile. A chisel must be at
 * least the strata's efficient level (upper 0, deep 3, BTW strata level + 1). The wear of the chisel (1 use) and removing the block
 * at step 15 are inferred.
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

    private boolean deep() {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath().startsWith("deep_strata");
    }

    private ItemStack piece(boolean brick, int n) {
        String name = (deep() ? "deep_strata_" : "") + (brick ? "stone_brick_piece" : "stone_piece");
        return new ItemStack(BtcfItems.get(name), n);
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
        if (chisel.harvestLevel() < (deep() ? 3 : 0)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ServerLevel sl = (ServerLevel) level;
        int d = state.getValue(DAMAGE);
        List<ItemStack> out = new ArrayList<>();
        if (d >= 15) {
            out.add(gravel(1));
            sl.removeBlock(pos, false);
        } else {
            d++;
            if (d <= 8) {
                if ((d & 1) == 0) out.add(piece(false, 1));
                else if (d <= 5 && chisel.harvestLevel() >= 2) {
                    d += 3;
                    out.add(piece(true, 1));
                }
            } else if (d == 12) out.add(gravel(1));
            sl.setBlock(pos, state.setValue(DAMAGE, d), 3);
        }
        eject(sl, pos, hit.getDirection(), out);
        sl.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F + sl.random.nextFloat() * 0.3F);
        tool.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        return InteractionResult.CONSUME;
    }

    private static void eject(ServerLevel level, BlockPos pos, Direction side, List<ItemStack> drops) {
        Vec3 at = Vec3.atCenterOf(pos).add(side.getStepX() * 0.6, side.getStepY() * 0.6, side.getStepZ() * 0.6);
        for (ItemStack s : drops) {
            ItemEntity ie = new ItemEntity(level, at.x, at.y - 0.2, at.z, s);
            ie.setDeltaMovement(side.getStepX() * 0.1, side.getStepY() * 0.1 + 0.05, side.getStepZ() * 0.1);
            ie.setPickUpDelay(10);
            level.addFreshEntity(ie);
        }
    }
}
