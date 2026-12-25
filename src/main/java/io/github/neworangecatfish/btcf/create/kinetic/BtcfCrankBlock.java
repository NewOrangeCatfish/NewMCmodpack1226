package io.github.neworangecatfish.btcf.create.kinetic;

import com.simibubi.create.content.kinetics.crank.HandCrankBlock;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import io.github.neworangecatfish.btcf.power.PowerRules;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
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
    private final boolean btwHunger;
    /** Block entity data: the game time until which the turn already paid for lasts. */
    private static final String PAID_UNTIL = "btcfCrankPaidUntil";
    private final Supplier<BlockEntityType<? extends HandCrankBlockEntity>> type;

    /** @param btwHunger the BTW hand crank's hunger cost; false keeps Create's own (speed times the crank hunger config) */
    public BtcfCrankBlock(Properties properties, int rpm, boolean btwHunger, Supplier<BlockEntityType<? extends HandCrankBlockEntity>> type) {
        super(properties);
        this.rpm = rpm;
        this.btwHunger = btwHunger;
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
        if (!btwHunger) {
            return super.use(state, level, pos, player, hand, hit);
        }
        if (player.isSpectator()) {
            return InteractionResult.PASS;
        }
        withBlockEntityDo(level, pos, be -> {
            be.turn(player.isShiftKeyDown());
            if (!level.isClientSide) {
                charge(be, level, player);
            }
        });
        return InteractionResult.SUCCESS;
    }

    /**
     * Create calls {@code use} again every few ticks while the button is held. BTW's crank costs its hunger once per
     * turn of {@link PowerRules#CRANK_ON_TICKS} ticks, so this one does too.
     */
    private static void charge(BlockEntity crank, Level level, Player player) {
        long now = level.getGameTime();
        if (now < crank.getPersistentData().getLong(PAID_UNTIL)) {
            return;
        }
        crank.getPersistentData().putLong(PAID_UNTIL, now + PowerRules.CRANK_ON_TICKS);
        player.causeFoodExhaustion(io.github.neworangecatfish.btcf.power.HandCrankBlock.turnCost(level.getServer()));
    }
}
