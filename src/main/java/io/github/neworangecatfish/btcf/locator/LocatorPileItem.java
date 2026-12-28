package io.github.neworangecatfish.btcf.locator;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Pile of emerald dust (villages) and pile of diamond dust (temples and witch huts), BTW LocatorPileItem. Throwing one
 * in the overworld fires the achievement event, finds the nearest structures within 128 chunks and sends a drifting
 * dust trail towards each. Nothing found: a pale trail that stays. The pile is used up (not in creative) and the
 * item has a 120 tick cooldown. Other dimensions: the trail only. (read: BTW CE LocatorPileItem)
 */
public class LocatorPileItem extends Item {
    public static final int COOLDOWN = 120;
    public static final int NOTHING_FOUND_COLOR = 15132390;

    private final int color;
    private final BiFunction<ServerLevel, BlockPos, List<BlockPos>> finder;

    public LocatorPileItem(Properties properties, int color, BiFunction<ServerLevel, BlockPos, List<BlockPos>> finder) {
        super(properties);
        this.color = color;
        this.finder = finder;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(level instanceof ServerLevel sl)) return InteractionResultHolder.consume(stack);
        double px = player.getX(), py = player.getEyeY(), pz = player.getZ();
        boolean found = false;
        if (level.dimension() == Level.OVERWORLD) {
            if (player instanceof ServerPlayer sp) BtcfAdvancementApi.fire(sp, "use_locator_pile", java.util.Map.of(), stack.copy());
            for (BlockPos target : finder.apply(sl, player.blockPosition())) {
                found = true;
                PileTracers.add(sl, PileFlight.locator(px, py, pz, target.getX(), target.getZ()), color, false, null);
            }
        }
        if (!found) PileTracers.add(sl, PileFlight.locator(px, py, pz, px, pz), NOTHING_FOUND_COLOR, false, null);
        level.playSound(null, player.blockPosition(), found ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
        // Nightmare Mode cuts these waits to a sixth (NMInitializer.miscInit)
        player.getCooldowns().addCooldown(this, io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() ? COOLDOWN / 6 : COOLDOWN);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.consume(stack);
    }
}
