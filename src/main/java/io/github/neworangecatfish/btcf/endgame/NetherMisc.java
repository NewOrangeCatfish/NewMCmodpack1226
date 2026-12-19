package io.github.neworangecatfish.btcf.endgame;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Small BTW changes to vanilla blocks and items in the Nether and the End:
 * <ul>
 * <li>flint and steel (BTW FlintAndSteelItem): only 1 use in 4 starts anything, every use costs 0.01 exhaustion and 1 durability;</li>
 * <li>netherrack (NetherrackBlockItem): outside the Nether a placed netherrack is the falling kind;</li>
 * <li>sugar cane (SugarCaneBlockBase): does not grow in the End, slows a walker to 0.8.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NetherMisc {
    private NetherMisc() {}

    public static final int FLINT_CHANCE = 4;
    public static final float FLINT_EXHAUSTION = 0.01F;
    public static final float CANE_SLOWDOWN = 0.8F;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void flintAndSteel(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide || !e.getItemStack().is(Items.FLINT_AND_STEEL) || !(e.getEntity() instanceof ServerPlayer p)) return;
        double mult = DifficultyData.current(p.server).getDouble(DifficultyMode.HUNGER_INTENSIVE_ACTION_COST_MULTIPLIER);
        p.causeFoodExhaustion((float) (FLINT_EXHAUSTION * mult));
        if (e.getLevel().random.nextInt(FLINT_CHANCE) == 0) return; // this use starts: vanilla lights and takes its durability
        e.getLevel().playSound(null, e.getPos(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1.0F, e.getLevel().random.nextFloat() * 0.4F + 0.8F);
        e.getItemStack().hurtAndBreak(1, p, x -> x.broadcastBreakEvent(e.getHand()));
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** BTW NetherrackBlockItem.getBlockIDToPlace: the falling netherrack unless the dimension vaporizes water (the Nether). */
    public static boolean convertNetherrack(Level level, BlockPos pos) {
        if (!level.getBlockState(pos).is(Blocks.NETHERRACK) || level.dimensionType().ultraWarm()) return false;
        level.setBlock(pos, BtcfBlocks.get("falling_netherrack").defaultBlockState(), 3);
        return true;
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getLevel() instanceof Level level && !level.isClientSide && e.getPlacedBlock().is(Blocks.NETHERRACK)) convertNetherrack(level, e.getPos());
    }

    /** BTW: sugar cane does not grow in the End (dimension 1). */
    public static boolean caneMayGrow(ResourceKey<Level> dimension) {
        return dimension != Level.END;
    }

    @SubscribeEvent
    public static void caneGrowth(BlockEvent.CropGrowEvent.Pre e) {
        if (e.getState().is(Blocks.SUGAR_CANE) && e.getLevel() instanceof Level l && !caneMayGrow(l.dimension())) e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    @SubscribeEvent
    public static void caneSlowsWalkers(LivingEvent.LivingTickEvent e) {
        LivingEntity l = e.getEntity();
        if (!l.onGround()) return;
        BlockState s = l.level().getBlockState(l.blockPosition());
        if (s.is(Blocks.SUGAR_CANE)) {
            var v = l.getDeltaMovement();
            l.setDeltaMovement(v.x * CANE_SLOWDOWN, v.y, v.z * CANE_SLOWDOWN);
        }
    }
}
