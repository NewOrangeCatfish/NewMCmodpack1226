package io.github.neworangecatfish.btcf.torch;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * BTW finite (crude) torch rules. A burning crude torch lasts one day (24000 ticks), sputters during the last 600 ticks and
 * then goes out and becomes the unlit torch; rain puts it out too. Instead of BTW's block entity counter this uses
 * scheduled ticks (they are saved with the world): one at 23400 ticks that starts the sputtering, one 600 ticks later that
 * puts it out. (read) FiniteBurningTorchBlock, FiniteTorchTileEntity. The counter is a block entity holding the game time at
 * which the torch goes out (round 5); the torch item carries it as "outTime" like BTW. Differences: rain uses random ticks (about 50 percent per
 * random tick instead of 1 percent per tick), fire spread from the torch is not ported.
 */
public final class FiniteTorch {
    public static final int BURN_TICKS = 24000;
    public static final int SPUTTER_TICKS = 600;
    public static final BooleanProperty SPUTTERING = BooleanProperty.create("sputtering");

    private FiniteTorch() {}

    /** Item tag of a torch that has burnt for a while: the overworld game time at which it goes out (BTW "outTime"). */
    public static final String OUT_TIME = "outTime";

    /** The clock all torches share (BTW WorldUtils.getOverworldTimeServerOnly). */
    public static long clock(Level level) {
        return level.getServer() != null ? level.getServer().overworld().getGameTime() : level.getGameTime();
    }

    private static FiniteTorchBlockEntity entity(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof FiniteTorchBlockEntity be) {
            return be;
        }
        BlockState st = level.getBlockState(pos);
        if (st.getBlock() instanceof net.minecraft.world.level.block.EntityBlock eb) {
            BlockEntity made = eb.newBlockEntity(pos, st);
            if (made instanceof FiniteTorchBlockEntity be) {
                level.setBlockEntity(be);
                return be;
            }
        }
        return null;
    }

    /** Ticks of burning left, or -1 if the torch has no counter yet. */
    public static int remaining(Level level, BlockPos pos) {
        FiniteTorchBlockEntity be = entity(level, pos);
        if (be == null || be.expiry == FiniteTorchBlockEntity.UNSET) return -1;
        return (int) Math.max(0L, Math.min((long) BURN_TICKS, be.expiry - clock(level)));
    }

    /** Sets the burn time left (the torch item and tests use this). */
    public static void setRemaining(Level level, BlockPos pos, int ticks) {
        FiniteTorchBlockEntity be = entity(level, pos);
        if (be != null) {
            be.expiry = clock(level) + ticks;
            be.setChanged();
        }
    }

    public static void onPlace(Level level, BlockPos pos, BlockState state, BlockState old) {
        if (old.is(state.getBlock())) return;
        entity(level, pos);
        // the first tick starts the counter (setPlacedBy may still hand it the time of a torch item); later ticks follow the counter
        level.scheduleTick(pos, state.getBlock(), 1);
    }

    /** BTW onBlockPlacedBy: a torch item that carries "outTime" keeps its remaining time, an invalid one gets a full day. */
    public static void placedBy(Level level, BlockPos pos, ItemStack stack) {
        if (level.isClientSide || !stack.hasTag() || !stack.getTag().contains(OUT_TIME)) return;
        long left = stack.getTag().getLong(OUT_TIME) - clock(level);
        if (left < 0 || left > BURN_TICKS) left = BURN_TICKS;
        setRemaining(level, pos, (int) left);
    }

    /** The torch as an item with the burn time left on it, or empty if it is spent (BTW getTorchStack). */
    public static ItemStack stackFor(Level level, BlockPos pos, BlockState state) {
        Item item = state.getBlock().asItem();
        if (item == Items.AIR) {
            item = BtcfBlocks.get("finite_burning_torch").asItem();
        }
        FiniteTorchBlockEntity be = entity(level, pos);
        if (be == null || be.expiry == FiniteTorchBlockEntity.UNSET) return new ItemStack(item);
        if (be.expiry - clock(level) <= 0) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putLong(OUT_TIME, be.expiry);
        return stack;
    }

    /** Block drops: the loot table's torch, carrying the remaining time (nothing if the torch is spent). */
    public static List<ItemStack> drops(List<ItemStack> fromLootTable, LootParams.Builder builder) {
        BlockEntity be = builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (!(be instanceof FiniteTorchBlockEntity torch) || torch.expiry == FiniteTorchBlockEntity.UNSET || fromLootTable.isEmpty()) {
            return fromLootTable;
        }
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : fromLootTable) {
            if (s.is(BtcfBlocks.get("finite_burning_torch").asItem())) {
                if (torch.expiry - (torch.getLevel() == null ? 0 : clock(torch.getLevel())) <= 0) continue;
                s = s.copy();
                s.getOrCreateTag().putLong(OUT_TIME, torch.expiry);
            }
            out.add(s);
        }
        return out;
    }

    /** One step of the counter: sputter in the last 600 ticks, go out at zero, else wait for the next step. */
    public static void tick(BlockState state, ServerLevel level, BlockPos pos) {
        FiniteTorchBlockEntity be = entity(level, pos);
        if (be == null) return;
        if (be.expiry == FiniteTorchBlockEntity.UNSET) {
            be.expiry = clock(level) + BURN_TICKS;
            be.setChanged();
        }
        long left = be.expiry - clock(level);
        if (left <= 0) {
            extinguish(level, pos, state);
        } else if (left <= SPUTTER_TICKS) {
            if (!state.getValue(SPUTTERING)) level.setBlock(pos, state.setValue(SPUTTERING, true), 2);
            level.scheduleTick(pos, state.getBlock(), (int) left);
        } else {
            if (state.getValue(SPUTTERING)) level.setBlock(pos, state.setValue(SPUTTERING, false), 2);
            level.scheduleTick(pos, state.getBlock(), (int) (left - SPUTTER_TICKS));
        }
    }

    public static void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.isRainingAt(pos) && random.nextBoolean()) extinguish(level, pos, state);
    }

    /** Burning to unlit, same direction. */
    public static void extinguish(Level level, BlockPos pos, BlockState burning) {
        BlockState out;
        if (burning.hasProperty(WallTorchBlock.FACING)) {
            out = BtcfBlocks.wallTorch("finite_unlit_torch").defaultBlockState().setValue(WallTorchBlock.FACING, burning.getValue(WallTorchBlock.FACING));
        } else {
            out = BtcfBlocks.get("finite_unlit_torch").defaultBlockState();
        }
        level.setBlockAndUpdate(pos, out);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F + (level.random.nextFloat() - level.random.nextFloat()) * 0.8F);
    }

    /** Light an unlit finite torch (full burn time). Returns whether it changed. */
    public static boolean light(Level level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        BlockState lit;
        if (st.is(BtcfBlocks.get("finite_unlit_torch"))) {
            lit = BtcfBlocks.get("finite_burning_torch").defaultBlockState();
        } else if (st.is(BtcfBlocks.wallTorch("finite_unlit_torch"))) {
            lit = BtcfBlocks.wallTorch("finite_burning_torch").defaultBlockState().setValue(WallTorchBlock.FACING, st.getValue(WallTorchBlock.FACING));
        } else {
            return false;
        }
        level.setBlockAndUpdate(pos, lit);
        return true;
    }

    public static void animate(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.7, z = pos.getZ() + 0.5;
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
        level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.0, 0.0);
        if (state.getValue(SPUTTERING) && random.nextInt(3) == 0) level.addParticle(ParticleTypes.LARGE_SMOKE, x, y + 0.1, z, 0.0, 0.02, 0.0);
    }
}
