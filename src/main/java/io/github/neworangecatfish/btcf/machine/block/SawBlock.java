package io.github.neworangecatfish.btcf.machine.block;

import io.github.neworangecatfish.btcf.power.BtwPlacement;
import io.github.neworangecatfish.btcf.machine.MachineTags;
import io.github.neworangecatfish.btcf.heat.MechPower;
import io.github.neworangecatfish.btcf.power.MechanicalConsumerBlock;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.SawRecipe;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
public class SawBlock extends MechanicalConsumerBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final int SAW_TICKS_BASE = 20;
    public static final int SAW_TICKS_RANDOM = 4;
    public static final float BLADE_DAMAGE = 4.0F;

    public SawBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, BtwPlacement.towardPlayer(context));
    }

    /** Turntables turn this block around the vertical axis (up and down facings stay). */
    @SuppressWarnings("deprecation")
    @Override
    public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public boolean acceptsAxleFrom(BlockState state, Direction face) {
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
        if (level.isClientSide || !state.getValue(POWERED) || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (living.getBoundingBox().intersects(bladeBox(pos, state.getValue(FACING)))) {
            // BTW: a blade facing a chopping block hurts three times as much, with the chopping block damage source
            // (head drops key on it), and a clean chopping block turns dirty.
            BlockPos front = pos.relative(state.getValue(FACING));
            BlockState frontState = level.getBlockState(front);
            boolean clean = frontState.is(MachineTags.CHOPPING_BLOCK_CLEAN);
            boolean chopping = clean || frontState.is(MachineTags.CHOPPING_BLOCK_DIRTY);
            DamageSource source = io.github.neworangecatfish.btcf.nightmare.NightmareDamage.sawSource(level,
                    chopping ? MachineTags.CHOPPING_BLOCK_DAMAGE : MachineTags.SAW_DAMAGE);
            if (chopping && clean) {
                net.minecraft.world.level.block.Block dirty = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                        .get(new net.minecraft.resources.ResourceLocation("btcf", "chopping_block_dirty"));
                if (dirty != Blocks.AIR) {
                    level.setBlock(front, dirty.defaultBlockState(), 3);
                }
            }
            living.hurt(source, chopping ? BLADE_DAMAGE * 3 : BLADE_DAMAGE);
        }
    }

    @Override
    protected void onPoweredChanged(ServerLevel level, BlockPos pos, BlockState state, boolean powered) {
        // BTW: the blade smokes and the gears rattle when the power comes or goes (higher when it starts).
        level.playSound(null, pos, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 1.0F + level.random.nextFloat() * 0.1F,
                (powered ? 1.5F : 0.75F) + level.random.nextFloat() * 0.1F);
        scheduleIfNeeded(level, pos, state);
    }

    /** BTW spawnParticles: a running blade gives off smoke along its edge. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(POWERED)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        double x = pos.getX() + 0.5 + facing.getStepX() * 0.5;
        double y = pos.getY() + 0.5 + facing.getStepY() * 0.5;
        double z = pos.getZ() + 0.5 + facing.getStepZ() * 0.5;
        boolean alongZ = facing.getAxis() == Direction.Axis.X;
        for (int i = 0; i < 5; i++) {
            double along = random.nextFloat() - 0.5F;
            level.addParticle(ParticleTypes.SMOKE, alongZ ? x : x + along, y + random.nextFloat() * 0.1F, alongZ ? z + along : z, 0, 0, 0);
        }
    }

    private void scheduleIfNeeded(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide || !state.getValue(POWERED) || level.getBlockTicks().hasScheduledTick(pos, this)) {
            return;
        }
        if (isSawable(level, pos.relative(state.getValue(FACING)), pos, state.getValue(FACING))) {
            level.scheduleTick(pos, this, SAW_TICKS_BASE + level.random.nextInt(SAW_TICKS_RANDOM));
        }
    }

    private static boolean isSawable(Level level, BlockPos target, BlockPos sawPos, net.minecraft.core.Direction sawFacing) {
        BlockState ts = level.getBlockState(target);
        if (ts.getBlock() instanceof io.github.neworangecatfish.btcf.machine.Sawable sw) {
            return sw.sawedBy(level, target, ts, sawPos, sawFacing, true);
        }
        return !ts.isAir() && (ts.is(MachineTags.BREAKS_SAW) || ts.is(MachineTags.SAW_DROPS_AS_ITEM)
                || BtcfRecipes.findSaw(level, ts).isPresent());
    }

    @SuppressWarnings("deprecation")
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Only the saw cycle is scheduled. The power is re-read in onPlace and neighborChanged, so that the first cut
        // comes exactly one saw interval after the power arrives.
        if (!state.getValue(POWERED)) {
            return;
        }
        sawBlockToFront(level, pos, state);
        if (level.getBlockState(pos).is(this)) {
            scheduleIfNeeded(level, pos, level.getBlockState(pos));
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (level instanceof ServerLevel sl && !refreshPower(sl, pos)) {
            scheduleIfNeeded(level, pos, state);
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level instanceof ServerLevel sl && !refreshPower(sl, pos)) {
            scheduleIfNeeded(level, pos, state);
        }
    }

    /** Re-reads the power. Returns true if it changed. */
    public boolean refreshPower(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean powered = MechPower.isPowered(level, pos);
        if (!state.is(this) || powered == state.getValue(POWERED)) {
            return false;
        }
        BlockState next = state.setValue(POWERED, powered);
        level.setBlock(pos, next, 3);
        onPoweredChanged(level, pos, next, powered);
        return true;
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
        if (ts.getBlock() instanceof io.github.neworangecatfish.btcf.machine.Sawable sw) {
            sw.sawedBy(level, target, ts, pos, state.getValue(FACING), false);
            return;
        }
        Optional<SawRecipe> recipe = BtcfRecipes.findSaw(level, ts);
        if (recipe.isPresent()) {
            level.setBlock(target, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            for (ItemStack out : recipe.get().outputs()) {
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

    /** BTW's saw parts (the same list as the loot table's wrong-tool pools): gear, 2 sticks, 3 saw dust, 2 iron ingots, 4 nuggets, 3 straps. */
    private static final String[][] PARTS = {{"btcf:gear", "1"}, {"minecraft:stick", "2"}, {"btcf:saw_dust", "3"},
            {"minecraft:iron_ingot", "2"}, {"minecraft:iron_nugget", "4"}, {"btcf:leather_strap", "3"}};

    /** The saw breaks into its parts (overpower, or the saw cutting into a block that breaks it). */
    public void breakSaw(Level level, BlockPos pos) {
        io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.MECHANICAL_DEVICE_EXPLODE, pos, 0); // BTW effect 2235
        level.removeBlock(pos, false);
        for (String[] part : PARTS) {
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(new net.minecraft.resources.ResourceLocation(part[0]))
                    .ifPresent(item -> Block.popResource(level, pos, new ItemStack(item, Integer.parseInt(part[1]))));
        }
        level.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    @Override
    public void onOverpower(Level level, BlockPos pos, BlockState state) {
        breakSaw(level, pos);
    }
}
