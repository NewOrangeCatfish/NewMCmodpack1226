package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.machine.MachineTags;
import io.github.neworangecatfish.btcf.machine.MechanicalConsumer;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipe;
import io.github.neworangecatfish.btcf.machine.recipe.MachineRecipes;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Saw: while it gets mechanical power (from any side but its blade side) it saws the block in front of the blade every
 * 20 to 23 ticks, and hurts living things that touch the blade (4 damage). Numbers from BTW CE (data/machines.json).
 */
public class SawBlock extends Block implements MechanicalConsumer {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final int SAW_TICKS_BASE = 20;
    public static final int SAW_TICKS_RANDOM = 4;
    public static final float BLADE_DAMAGE = 4.0F;

    public SawBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MECH_ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, MECH_ON);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public boolean canInputAxlePowerFrom(BlockState state, Direction face) {
        return face != state.getValue(FACING);
    }

    /** Base takes the back three quarters, the blade zone is the front quarter (BTW: base height 0.75). */
    @SuppressWarnings("deprecation")
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> Block.box(0, 4, 0, 16, 16, 16);
            case UP -> Block.box(0, 0, 0, 16, 12, 16);
            case NORTH -> Block.box(0, 0, 4, 16, 16, 16);
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 12);
            case WEST -> Block.box(4, 0, 0, 16, 16, 16);
            case EAST -> Block.box(0, 0, 0, 12, 16, 16);
        };
    }

    /** The blade: 0.625 long, thin, 0.25 deep, on the front face (sizes from BTW CE). */
    public static AABB bladeBox(BlockPos pos, Direction facing) {
        double halfLength = 0.3125;
        double halfWidth = 0.0078125;
        double depth = 0.25;
        AABB box = switch (facing) {
            case DOWN -> new AABB(0.5 - halfLength, 0.0, 0.5 - halfWidth, 0.5 + halfLength, depth, 0.5 + halfWidth);
            case UP -> new AABB(0.5 - halfLength, 1.0 - depth, 0.5 - halfWidth, 0.5 + halfLength, 1.0, 0.5 + halfWidth);
            case NORTH -> new AABB(0.5 - halfLength, 0.5 - halfWidth, 0.0, 0.5 + halfLength, 0.5 + halfWidth, depth);
            case SOUTH -> new AABB(0.5 - halfLength, 0.5 - halfWidth, 1.0 - depth, 0.5 + halfLength, 0.5 + halfWidth, 1.0);
            case WEST -> new AABB(0.0, 0.5 - halfWidth, 0.5 - halfLength, depth, 0.5 + halfWidth, 0.5 + halfLength);
            case EAST -> new AABB(1.0 - depth, 0.5 - halfWidth, 0.5 - halfLength, 1.0, 0.5 + halfWidth, 0.5 + halfLength);
        };
        return box.move(pos);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !MechanicalConsumer.isMechOn(state) || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (living.getBoundingBox().intersects(bladeBox(pos, state.getValue(FACING)))) {
            DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(MachineTags.SAW_DAMAGE));
            living.hurt(source, BLADE_DAMAGE);
        }
    }

    @Override
    public void onMechChanged(Level level, BlockPos pos, BlockState newState) {
        scheduleIfNeeded(level, pos, newState);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        scheduleIfNeeded(level, pos, state);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        scheduleIfNeeded(level, pos, state);
    }

    private void scheduleIfNeeded(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide || !MechanicalConsumer.isMechOn(state) || level.getBlockTicks().hasScheduledTick(pos, this)) {
            return;
        }
        if (isSawable(level, pos.relative(state.getValue(FACING)))) {
            level.scheduleTick(pos, this, SAW_TICKS_BASE + level.random.nextInt(SAW_TICKS_RANDOM));
        }
    }

    private static boolean isSawable(Level level, BlockPos target) {
        BlockState ts = level.getBlockState(target);
        return !ts.isAir() && (ts.is(MachineTags.BREAKS_SAW) || ts.is(MachineTags.SAW_DROPS_AS_ITEM)
                || MachineRecipes.saw(level, ts).isPresent());
    }

    @SuppressWarnings("deprecation")
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!MechanicalConsumer.isMechOn(state)) {
            return;
        }
        sawBlockToFront(level, pos, state);
        if (level.getBlockState(pos).is(this)) {
            scheduleIfNeeded(level, pos, state);
        }
    }

    /** One sawing step. Public for tests. */
    public void sawBlockToFront(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos target = pos.relative(state.getValue(FACING));
        BlockState ts = level.getBlockState(target);
        if (ts.isAir()) {
            return;
        }
        if (ts.is(MachineTags.BREAKS_SAW)) {
            breakSaw(level, pos);
            return;
        }
        Optional<MachineRecipe> recipe = MachineRecipes.saw(level, ts);
        if (recipe.isPresent()) {
            level.setBlock(target, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            for (ItemStack out : recipe.get().results) {
                spawn(level, target, out.copy());
            }
            level.playSound(null, target, SoundEvents.UI_STONECUTTER_TAKE_RESULT, SoundSource.BLOCKS, 0.8F, 1.6F);
        } else if (ts.is(MachineTags.SAW_DROPS_AS_ITEM)) {
            level.destroyBlock(target, true);
        }
    }

    private static void spawn(ServerLevel level, BlockPos at, ItemStack stack) {
        Vec3 c = Vec3.atCenterOf(at);
        ItemEntity e = new ItemEntity(level, c.x, c.y, c.z, stack);
        e.setDeltaMovement(level.random.nextGaussian() * 0.02, 0.1, level.random.nextGaussian() * 0.02);
        e.setPickUpDelay(10);
        level.addFreshEntity(e);
    }

    /** The saw breaks and drops placeholder parts (the BTW parts, gear and strap, are not ported yet). */
    public void breakSaw(Level level, BlockPos pos) {
        level.removeBlock(pos, false);
        Block.popResource(level, pos, new ItemStack(Items.STICK, 2));
        Block.popResource(level, pos, new ItemStack(Items.IRON_NUGGET, 4));
        Block.popResource(level, pos, new ItemStack(Items.LEATHER, 1));
        level.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    @Override
    public void overpower(Level level, BlockPos pos, BlockState state) {
        breakSaw(level, pos);
    }
}
