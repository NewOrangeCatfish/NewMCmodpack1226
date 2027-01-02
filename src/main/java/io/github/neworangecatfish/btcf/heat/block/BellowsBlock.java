package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.power.BtwPlacement;
import io.github.neworangecatfish.btcf.power.PowerBreaks;
import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.power.MechanicalConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bellows: needs mechanical power. When power turns on it contracts and blows: along 3 blocks in front (and on both
 * sides of that line) it stokes plain or stoked fire over a hibachi, blows out other fire, and pushes light items.
 * (data/machines.json "bellows")
 */
public class BellowsBlock extends HorizontalDirectionalBlock implements MechanicalConsumer {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty CONTRACTED = BooleanProperty.create("contracted");
    /** BTW: it moves only after the power has been different for a whole tick period, so flickers are ignored. */
    public static final BooleanProperty CHANGING = BooleanProperty.create("changing");
    public static final int BLOW_RANGE = 3;
    public static final double ITEM_PUSH = 0.2;
    private static final TagKey<Item> SHORT_BLOW = blowTag("short_blow_distance");
    private static final TagKey<Item> MEDIUM_BLOW = blowTag("medium_blow_distance");
    private static final TagKey<Item> LONG_BLOW = blowTag("long_blow_distance");

    private static TagKey<Item> blowTag(String name) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("btcf", name));
    }

    private static final VoxelShape FULL = Block.box(0, 0, 0, 16, 16, 16);
    private static final VoxelShape SHORT = Block.box(0, 0, 0, 16, 11, 16); // contracted height 0.6875

    public BellowsBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CONTRACTED, false)
                .setValue(CHANGING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, CONTRACTED, CHANGING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, BtwPlacement.towardPlayerFlat(ctx));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(CONTRACTED) ? SHORT : FULL;
    }

    /** Axle from any side except its own front and the top (data/power.json "bellows"); a hand crank works too. */
    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction side) {
        return side != Direction.UP && side != state.getValue(FACING);
    }

    @Override
    public boolean acceptsHandCrankFrom(BlockState state, Direction side) {
        return side != Direction.UP && side != state.getValue(FACING);
    }

    @Override
    public int powerTickRate(BlockState state) {
        return 35;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel sl && !old.is(this)) check(sl, pos, state);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level instanceof ServerLevel sl) check(sl, pos, state);
    }

    /** BTW onNeighborUpdate: a change starts a 35 tick wait; power going back during the wait cancels it. */
    private void check(ServerLevel level, BlockPos pos, BlockState state) {
        boolean valid = state.getValue(CONTRACTED) == MechPower.isPowered(level, pos);
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
            if (!valid) startChange(level, pos, state);
        } else if (valid && state.getValue(CHANGING)) {
            level.setBlock(pos, state.setValue(CHANGING, false), 2);
        }
    }

    private void startChange(ServerLevel level, BlockPos pos, BlockState state) {
        level.scheduleTick(pos, this, powerTickRate(state));
        level.setBlock(pos, state.setValue(CHANGING, true), 2);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource rand) {
        boolean powered = MechPower.isPowered(level, pos);
        if (state.getValue(CONTRACTED) != powered) {
            if (state.getValue(CHANGING)) setMechanicalPower(level, pos, powered);
            else startChange(level, pos, state);
        } else if (state.getValue(CHANGING)) {
            level.setBlock(pos, state.setValue(CHANGING, false), 2);
        }
    }

    /** Asks the power network and applies the result at once, without the wait. For tests. */
    public static void refresh(ServerLevel level, BlockPos pos) {
        setMechanicalPower(level, pos, MechPower.isPowered(level, pos));
    }

    /** Power on: contract and blow. Power off: relax and throw up what lay on top. */
    public static void setMechanicalPower(ServerLevel level, BlockPos pos, boolean powered) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BellowsBlock) || state.getValue(CONTRACTED) == powered) return;
        level.setBlock(pos, state.setValue(CONTRACTED, powered).setValue(CHANGING, false), 3);
        if (powered) blow(level, pos, state.getValue(FACING));
        else lift(level, pos);
    }

    private static void lift(ServerLevel level, BlockPos pos) {
        AABB gap = new AABB(pos.getX(), pos.getY() + 0.6875, pos.getZ(), pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1);
        for (Entity e : level.getEntities((Entity) null, gap, e -> e.isPushable() || e instanceof ItemEntity)) {
            double up = pos.getY() + 1 - e.getBoundingBox().minY;
            if (up > 0) e.setPos(e.getX(), e.getY() + up, e.getZ());
        }
    }

    /**
     * One blow (BTW CE, CC BY 4.0, rules only): stoke fire along up to 3 blocks in front and on both sides of that line,
     * blow out fire that has no hibachi under it, and push light items, each as far as its weight allows.
     */
    public static void blow(ServerLevel level, BlockPos pos, Direction facing) {
        Direction left = facing.getCounterClockWise();
        Direction right = facing.getClockWise();
        for (int i = 1; i <= BLOW_RANGE; i++) {
            BlockPos line = pos.relative(facing, i);
            if (isFire(level.getBlockState(line))) blowFire(level, line);
            else if (!level.getBlockState(line).isAir()) break;
            blowFire(level, line.relative(left));
            blowFire(level, line.relative(right));
        }
        blowItems(level, pos, facing);
    }

    private static void blowFire(ServerLevel level, BlockPos firePos) {
        if (!isFire(level.getBlockState(firePos))) return;
        if (level.getBlockState(firePos.below()).is(HeatRegistry.HIBACHI.get())) stoke(level, firePos);
        else level.removeBlock(firePos, false);
    }

    private static void blowItems(ServerLevel level, BlockPos pos, Direction facing) {
        int range = 0;
        while (range < BLOW_RANGE) {
            BlockPos p = pos.relative(facing, range + 1);
            BlockState s = level.getBlockState(p);
            if (!isFire(s) && !(s.getBlock() instanceof TrapDoorBlock) && !s.getCollisionShape(level, p).isEmpty()) break;
            range++;
        }
        if (range == 0) return;
        AABB all = new AABB(pos.relative(facing)).minmax(new AABB(pos.relative(facing, range)));
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, all)) {
            int distance = blowDistance(item.getItem());
            if (distance == 0) continue;
            if (distance < range && !new AABB(pos.relative(facing)).minmax(new AABB(pos.relative(facing, distance)))
                    .intersects(item.getBoundingBox())) continue;
            item.setDeltaMovement(item.getDeltaMovement().add(facing.getStepX() * ITEM_PUSH, 0, facing.getStepZ() * ITEM_PUSH));
            item.hasImpulse = true;
        }
    }

    /** How many blocks away a bellows can still move this item; 0 if it is too heavy. */
    public static int blowDistance(ItemStack stack) {
        if (stack.is(LONG_BLOW)) return 3;
        if (stack.is(MEDIUM_BLOW)) return 2;
        return stack.is(SHORT_BLOW) ? 1 : 0;
    }

    private static boolean isFire(BlockState s) {
        return s.is(Blocks.FIRE) || s.is(HeatRegistry.STOKED_FIRE.get());
    }

    /** Fire (or stoked fire) with a lit hibachi right below becomes stoked fire with the counter at 0. */
    public static boolean stoke(ServerLevel level, BlockPos firePos) {
        if (!isFire(level.getBlockState(firePos))) return false;
        BlockState below = level.getBlockState(firePos.below());
        if (!below.is(HeatRegistry.HIBACHI.get()) || !below.getValue(HibachiBlock.LIT)) return false;
        boolean alreadyStoked = level.getBlockState(firePos).is(HeatRegistry.STOKED_FIRE.get());
        level.setBlock(firePos, HeatRegistry.STOKED_FIRE.get().defaultBlockState(), 3);
        if (!alreadyStoked) {
            // achievement hook (docs/advancement-events.md): credit the players around the fire
            io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fireNear(level, firePos, 16.0, "stoke_fire", java.util.Map.of());
        }
        return true;
    }

    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) {
        PowerBreaks.explodeDevice(level, pos);
        PowerBreaks.drop(level, pos, net.minecraft.world.item.Items.STICK, 2);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("saw_dust"), 3);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("cut_tanned_leather"), 2);
        PowerBreaks.drop(level, pos, PowerBreaks.modItem("leather_strap"), 2);
    }
}
