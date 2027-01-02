package io.github.neworangecatfish.btcf.item;

import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.heat.block.CampfireBlock;
import io.github.neworangecatfish.btcf.heat.block.OvenBlock;
import io.github.neworangecatfish.btcf.heat.entity.CampfireBlockEntity;
import io.github.neworangecatfish.btcf.heat.entity.OvenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * BTW primitive fire starter (fire plough, bow drill). Used on a block it costs hunger and one durability and, by
 * chance, lights a block that can be lit by hand: the BTW campfire and the brick oven. The chance builds up with use
 * (see {@link FireStarterChance}). Not ported: scaring nearby animals (BTW calls onNearbyFireStartAttempt).
 */
public class FireStarterItem extends Item {
    private static final String TAG_CHANCE = "BtcfFireChance";
    private static final String TAG_LAST = "BtcfFireLastUse";

    private final FireStarterChance chance;
    private final float exhaustion;

    public FireStarterItem(Properties properties, FireStarterChance chance, float exhaustion) {
        super(properties);
        this.chance = chance;
        this.exhaustion = exhaustion;
    }

    public FireStarterChance chance() {
        return chance;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!lightable(state)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            ItemStack stack = ctx.getItemInHand();
            level.playSound(null, player.blockPosition(), SoundEvents.GRASS_BREAK, SoundSource.PLAYERS, 0.5F,
                    1.75F + level.random.nextFloat() * 0.25F);
            if (attempt(stack, (ServerLevel) level)) light(level, pos, state);
            double mult = DifficultyData.current(level.getServer()).getDouble(DifficultyMode.HUNGER_INTENSIVE_ACTION_COST_MULTIPLIER);
            player.causeFoodExhaustion((float) (exhaustion * mult));
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(ctx.getHand()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Roll the chance stored on the stack and update it. Public for the tests. */
    public boolean attempt(ItemStack stack, ServerLevel level) {
        CompoundTag tag = stack.getOrCreateTag();
        float acc = tag.contains(TAG_CHANCE) ? tag.getFloat(TAG_CHANCE) : chance.baseChance;
        long last = tag.getLong(TAG_LAST);
        long now = level.getServer().overworld().getGameTime();
        FireStarterChance.Attempt a = chance.attempt(acc, last, now, level.random::nextDouble);
        tag.putFloat(TAG_CHANCE, a.success() ? chance.baseChance : a.accumulated());
        tag.putLong(TAG_LAST, a.lastUse());
        return a.success();
    }

    public static boolean lightable(BlockState state) {
        return state.getBlock() instanceof CampfireBlock || state.getBlock() instanceof OvenBlock;
    }

    /** Light the block. Returns whether something was lit (a campfire that burns, or an oven with no fuel, is not). */
    public static boolean light(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof CampfireBlock && level.getBlockEntity(pos) instanceof CampfireBlockEntity be) {
            if (state.getValue(CampfireBlock.LEVEL) > 0 || be.rainedOn()) return false;
            be.ignite();
            return true;
        }
        if (state.getBlock() instanceof OvenBlock && level.getBlockEntity(pos) instanceof OvenBlockEntity be) {
            return be.ignite();
        }
        return false;
    }
}
