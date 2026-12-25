package io.github.neworangecatfish.btcf.endgame;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.difficulty.DifficultyMode;
import io.github.neworangecatfish.btcf.difficulty.DifficultyData;
import io.github.neworangecatfish.btcf.item.ToolKinds;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Small BTW changes to vanilla blocks and items in the Nether and the End:
 * <ul>
 * <li>flint and steel (BTW FlintAndSteelItem): only 1 use in 4 starts anything, every use costs 0.01 exhaustion and 1 durability and startles animals within 6 blocks;</li>
 * <li>netherrack: a pickaxe below tool level 2 digs it at hand speed;</li>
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
    public static final double STARTLE_RANGE = 6.0;

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void flintAndSteel(PlayerInteractEvent.RightClickBlock e) {
        if (e.getLevel().isClientSide || !e.getItemStack().is(Items.FLINT_AND_STEEL) || !(e.getEntity() instanceof ServerPlayer p)) return;
        double mult = DifficultyData.current(p.server).getDouble(DifficultyMode.HUNGER_INTENSIVE_ACTION_COST_MULTIPLIER);
        p.causeFoodExhaustion((float) (FLINT_EXHAUSTION * mult));
        startleNearbyAnimals(p);
        if (e.getLevel().random.nextInt(FLINT_CHANCE) == 0) return; // this use starts: vanilla lights and takes its durability
        e.getLevel().playSound(null, e.getPos(), SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 1.0F, e.getLevel().random.nextFloat() * 0.4F + 0.8F);
        e.getItemStack().hurtAndBreak(1, p, x -> x.broadcastBreakEvent(e.getHand()));
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
    }

    /**
     * BTW FireStarterItem.notifyNearbyAnimalsOfAttempt: every attempt startles the animals within 6 blocks, they flee the
     * player for 150 ticks (BTW onNearbyPlayerStartles sets the revenge target). Here the player becomes their last
     * attacker, so the vanilla panic goal runs; vanilla forgets it after 100 ticks, not 150.
     */
    public static void startleNearbyAnimals(Player p) {
        for (Animal a : p.level().getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(STARTLE_RANGE))) {
            // the same species as building and digging: a llama or a bee would attack the player instead of fleeing
            if (a.isAlive() && io.github.neworangecatfish.btcf.difficulty.WorldRules.startles(a)) a.setLastHurtByMob(p);
        }
    }

    /**
     * BTW NetherrackBlock.getEfficientToolLevel is 2: a pickaxe only digs it quickly from tool level 2 (iron) up. A softer
     * pickaxe (wood, gold 0, stone 1) digs at hand speed. The tool's own speed is divided out.
     */
    public static final int NETHERRACK_PICK_LEVEL = 2;

    /** A pickaxe below iron digs netherrack like a bare hand. */
    public static boolean tooSoftForNetherrack(ItemStack tool, BlockState state) {
        return (state.is(Blocks.NETHERRACK) || state.is(BtcfBlocks.get("falling_netherrack")))
                && ToolKinds.isPickaxe(tool) && ToolKinds.level(tool) < NETHERRACK_PICK_LEVEL;
    }

    public static float netherrackSpeed(float speed, ItemStack tool, BlockState state) {
        if (!tooSoftForNetherrack(tool, state)) return speed;
        float toolSpeed = tool.getDestroySpeed(state);
        return toolSpeed > 1.0F ? speed / toolSpeed : speed;
    }

    @SubscribeEvent
    public static void netherrackDigSpeed(PlayerEvent.BreakSpeed e) {
        e.setNewSpeed(netherrackSpeed(e.getNewSpeed(), e.getEntity().getMainHandItem(), e.getState()));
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
