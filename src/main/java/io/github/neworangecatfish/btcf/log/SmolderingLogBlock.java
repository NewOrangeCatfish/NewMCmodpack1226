package io.github.neworangecatfish.btcf.log;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * BTW smouldering log: what a burnt log becomes. Burn level 0 to 3; it smoulders, lights flammable neighbours, rains out or
 * dissolves in water into cinders, and turns into cinders after level 3. It falls once it burns (level above 0) unless it is a
 * stump. Harvest level 1000: breaking it explodes it, except a stump, which a tool turns into a charred stump (see
 * {@link LogChewing}). A burning one that lands hard blows up ({@link Smoulder#landingExplodes}). (read from BTW SmolderingLogBlock)
 */
public class SmolderingLogBlock extends FallingBlock {
    public static final IntegerProperty BURN = IntegerProperty.create("burn", 0, 3);
    public static final BooleanProperty STUMP = BooleanProperty.create("stump");

    public SmolderingLogBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(BURN, 0).setValue(STUMP, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(BURN, STUMP);
    }

    @Override
    public float getDestroyProgress(BlockState s, net.minecraft.world.entity.player.Player player, net.minecraft.world.level.BlockGetter g, BlockPos pos) {
        return super.getDestroyProgress(s, player, g, pos) / ChewedLogRules.hardnessFactor(s.getValue(STUMP));
    }

    @Override
    public boolean isRandomlyTicking(BlockState s) {
        return true;
    }

    @Override
    public void tick(BlockState s, ServerLevel level, BlockPos pos, RandomSource random) {
        if (Smoulder.hasWaterToSidesOrTop(level, pos)) {
            Smoulder.toCinders(level, pos, s.getValue(STUMP));
            return;
        }
        if (!s.getValue(STUMP) && s.getValue(BURN) > 0) super.tick(s, level, pos, random);
    }

    @Override
    public void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOFIRETICK)) return;
        if (random.nextInt(Smoulder.RAIN_OUT_CHANCE) == 0 && level.isRainingAt(pos.above())) {
            Smoulder.toCinders(level, pos, s.getValue(STUMP));
            return;
        }
        Smoulder.spreadFrom(level, pos, random);
        int burn = s.getValue(BURN);
        if (burn == 0) {
            if (!Smoulder.hasFlammableNeighborsInRange(level, pos)) level.setBlock(pos, s.setValue(BURN, 1), 3);
        } else if (random.nextInt(Smoulder.DECAY_CHANCE) == 0) {
            if (burn < 3) level.setBlock(pos, s.setValue(BURN, burn + 1), 3);
            else Smoulder.toCinders(level, pos, s.getValue(STUMP));
        }
    }

    /** BTW {@code onFinishedFalling}: a hard landing (not into water) can explode the log, which then is not placed. */
    @Override
    public void onLand(Level level, BlockPos pos, BlockState landed, BlockState replaced, FallingBlockEntity entity) {
        if (level.isClientSide) return;
        int fell = entity.getStartPos().getY() - pos.getY();
        if (Smoulder.landingExplodes(fell, level.random.nextInt(5), replaced.getFluidState().is(FluidTags.WATER))) {
            level.setBlock(pos, replaced, 3);
            level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.0F, true, Level.ExplosionInteraction.BLOCK);
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.SMOLDERING_LOG_EXPLOSION, pos, 0); // BTW effect 2277: cinders
        }
    }
}
