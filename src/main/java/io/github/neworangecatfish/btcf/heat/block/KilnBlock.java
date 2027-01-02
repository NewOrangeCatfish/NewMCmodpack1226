package io.github.neworangecatfish.btcf.heat.block;

import io.github.neworangecatfish.btcf.heat.HeatRegistry;
import io.github.neworangecatfish.btcf.heat.HeatTags;
import io.github.neworangecatfish.btcf.heat.logic.HeatMath;
import io.github.neworangecatfish.btcf.heat.recipe.HeatRecipes;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Kiln block: a loose brick block that stoked fire below has turned into a kiln. It cooks the block above it in 16
 * steps (the step counter is the COOK property). Step wait is the base tick rate (160 down to 40, from the stoked
 * fire ring below) times the recipe multiplier. The cooked block needs at least 3 loose brick or kiln blocks around
 * its 5 other faces, and stoked fire must stay below the kiln or it reverts to a loose brick block.
 * (data/machines.json "kiln")
 */
public class KilnBlock extends Block {
    public static final IntegerProperty COOK = IntegerProperty.create("cook", 0, HeatMath.KILN_STEPS - 1);

    public KilnBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(COOK, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(COOK);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        // only a new kiln: a cooking step changes this block's own state, and a tick booked here would win over the
        // longer one tick() books next, so every recipe cooked at multiplier 1
        if (level instanceof ServerLevel sl && !old.is(this)) schedule(sl, pos, state);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!(level instanceof ServerLevel sl)) return;
        if (from.equals(pos.below()) && !StokedFireBlock.isStokedFire(level, from)) {
            // BTW: the moment the stoked fire is gone it is a loose brick block again
            level.setBlock(pos, HeatRegistry.LOOSE_BRICK.get().defaultBlockState(), 3);
        } else if (from.equals(pos.above())) {
            if (state.getValue(COOK) != 0 && HeatRecipes.findKiln(sl, level.getBlockState(from)).isEmpty()) {
                state = state.setValue(COOK, 0); // what was cooking is gone, and its progress with it
                level.setBlock(pos, state, 3);
            }
            schedule(sl, pos, state);
        }
    }

    private static void schedule(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.getBlockTicks().hasScheduledTick(pos, state.getBlock())) {
            int multiplier = HeatRecipes.findKiln(level, level.getBlockState(pos.above())).map(HeatRecipes.KilnMatch::multiplier).orElse(1);
            level.scheduleTick(pos, state.getBlock(), stepTicks(level, pos, multiplier));
        }
    }

    /** Number of stoked fire blocks in the 8 block ring one level below (not counting the one right below). */
    public static int stokedRing(Level level, BlockPos kilnPos) {
        int n = 0;
        BlockPos center = kilnPos.below();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                if (StokedFireBlock.isStokedFire(level, center.offset(dx, 0, dz))) n++;
            }
        }
        return n;
    }

    public static int stepTicks(Level level, BlockPos kilnPos, int multiplier) {
        return HeatMath.kilnStepTicks(stokedRing(level, kilnPos)) * Math.max(1, multiplier);
    }

    /** True when at least 3 of the 5 faces (all but the one toward the kiln) hold loose brick or kiln blocks. */
    public static boolean hasIntegrity(Level level, BlockPos cooked) {
        int n = 0;
        for (Direction d : Direction.values()) {
            if (d == Direction.DOWN) continue;
            if (level.getBlockState(cooked.relative(d)).is(HeatTags.KILN_WALLS)) n++;
        }
        return n >= 3;
    }

    /** BTW KilnBlock.spawnParticles: white smoke around a block that is cooking above the kiln. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        BlockPos above = pos.above();
        if (!StokedFireBlock.isStokedFire(level, pos.below()) || HeatRecipes.findKiln(level, level.getBlockState(above)).isEmpty()
                || !hasIntegrity(level, above)) {
            return;
        }
        var smoke = io.github.neworangecatfish.btcf.fx.BtcfParticles.WHITE_SMOKE.get();
        if (!level.getBlockState(above).isCollisionShapeFullBlock(level, above)) {
            for (int i = 0; i < 2; i++) {
                level.addParticle(smoke, pos.getX() + rand.nextDouble(), pos.getY() + 1.0 + rand.nextDouble() * 0.75, pos.getZ() + rand.nextDouble(), 0, 0, 0);
            }
        } else {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                double off = -0.75 + rand.nextDouble() * 1.5;
                double x = pos.getX() + 0.5 + d.getStepX() * 0.75 + (d.getAxis() == Direction.Axis.Z ? off : 0);
                double z = pos.getZ() + 0.5 + d.getStepZ() * 0.75 + (d.getAxis() == Direction.Axis.X ? off : 0);
                level.addParticle(smoke, x, pos.getY() + 1.0 + rand.nextDouble() * 0.75, z, 0, 0, 0);
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rand) {
        if (!StokedFireBlock.isStokedFire(level, pos.below())) {
            level.setBlock(pos, HeatRegistry.LOOSE_BRICK.get().defaultBlockState(), 3); // fire is gone: back to loose brick
            return;
        }
        BlockPos cookedPos = pos.above();
        Optional<HeatRecipes.KilnMatch> recipe = HeatRecipes.findKiln(level, level.getBlockState(cookedPos));
        int cook = state.getValue(COOK);
        if (recipe.isEmpty()) {
            if (cook != 0) level.setBlock(pos, state.setValue(COOK, 0), 3);
            return; // nothing to cook; a block change above wakes the kiln again
        }
        if (!hasIntegrity(level, cookedPos)) {
            if (cook != 0) level.setBlock(pos, state.setValue(COOK, 0), 3);
            level.scheduleTick(pos, this, stepTicks(level, pos, 1));
            return;
        }
        if (cook >= HeatMath.KILN_STEPS - 1) {
            finish(level, pos, cookedPos, recipe.get());
            level.setBlock(pos, state.setValue(COOK, 0), 3);
        } else {
            level.setBlock(pos, state.setValue(COOK, cook + 1), 3);
        }
        level.scheduleTick(pos, this, stepTicks(level, pos, recipe.get().multiplier()));
    }

    private static void finish(ServerLevel level, BlockPos pos, BlockPos cookedPos, HeatRecipes.KilnMatch recipe) {
        level.removeBlock(cookedPos, false);
        for (ItemStack out : recipe.outputs()) {
            ItemEntity e = new ItemEntity(level, cookedPos.getX() + 0.5, cookedPos.getY() + 0.5, cookedPos.getZ() + 0.5, out);
            level.addFreshEntity(e);
        }
    }
}
