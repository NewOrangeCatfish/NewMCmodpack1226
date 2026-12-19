package io.github.neworangecatfish.btcf.endgame.beacon;

import io.github.neworangecatfish.btcf.endgame.EndgameRegistry;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The BTW beacon (id {@code btcf:beacon}, replaces the vanilla one; its recipe is the vanilla recipe). It has no menu.
 * Right-clicking a working spawn-anchor beacon binds the player's respawn to it.
 */
public class BtcfBeaconBlock extends BaseEntityBlock {
    public BtcfBeaconBlock(Properties props) {
        super(props);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BtcfBeaconBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, EndgameRegistry.BEACON_BE.get(), BtcfBeaconBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BtcfBeaconBlockEntity be)) return InteractionResult.PASS;
        if (be.getKind() != BeaconKind.SPAWN_ANCHOR || be.getLevels() <= 0) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            boolean sound = RespawnBeacons.tryBind(sp, sl, pos, be, player.getItemInHand(hand));
            if (sound) {
                sl.levelEvent(2225, pos, 1);
                sl.playSound(null, pos, net.minecraft.sounds.SoundEvents.WITHER_SPAWN, net.minecraft.sounds.SoundSource.BLOCKS,
                        1.0F + level.random.nextFloat() * 0.1F, 1.0F + level.random.nextFloat() * 0.1F);
            }
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof BtcfBeaconBlockEntity be) {
            be.shutDown(sl);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /** Message text shown when the respawn gets bound. */
    public static Component boundMessage() {
        return Component.translatable("block.btcf.beacon.playerBound");
    }
}
