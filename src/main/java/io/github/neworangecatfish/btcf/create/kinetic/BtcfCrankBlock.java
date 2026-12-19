package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.crank.HandCrankBlock;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Create hand crank with its own speed and (for the stone one) BTW's hunger cost. Everything else, the shape, the
 * facing, waterlogging and the rotation logic, is Create's {@link HandCrankBlock}. Stress capacity is registered
 * with Create's public stress registry in {@link CreateBootstrap}.
 */
public class BtcfCrankBlock extends HandCrankBlock {
    private final int rpm;
    private final float exhaustion;
    private final Supplier<BlockEntityType<? extends HandCrankBlockEntity>> type;

    /** @param exhaustion food exhaustion per use, or a negative number to keep Create's value (speed times the crank hunger config) */
    public BtcfCrankBlock(Properties properties, int rpm, float exhaustion, Supplier<BlockEntityType<? extends HandCrankBlockEntity>> type) {
        super(properties);
        this.rpm = rpm;
        this.exhaustion = exhaustion;
        this.type = type;
    }

    @Override
    public int getRotationSpeed() {
        return rpm;
    }

    @Override
    public BlockEntityType<? extends HandCrankBlockEntity> getBlockEntityType() {
        return type.get();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (exhaustion < 0) {
            return super.use(state, level, pos, player, hand, hit);
        }
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        withBlockEntityDo(level, pos, be -> be.turn(player.isShiftKeyDown()));
        player.causeFoodExhaustion(exhaustion);
        return InteractionResult.SUCCESS;
    }

}
