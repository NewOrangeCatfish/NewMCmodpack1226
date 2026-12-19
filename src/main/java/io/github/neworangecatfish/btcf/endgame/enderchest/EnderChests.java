package io.github.neworangecatfish.btcf.endgame.enderchest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.beacon.BtcfBeaconBlockEntity;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW ender chests (EnderChestBlock). The inventory depends on an antenna: an ender block under the chest and a beacon above it
 * with enough levels. No antenna: this chest alone. Antenna level 1: all chests of the dimension with a level 1 antenna, 2: all
 * chests of the dimension with a level 2 antenna, 3: every chest of the world with a level 3 antenna, 4: the player's own ender chest.
 * A chest with a solid block above it does not open. Breaking a chest drops the contents of its own inventory.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class EnderChests {
    private EnderChests() {}

    public static final int MAX_LEVEL = 4;

    /** BTW computeLevelOfEnderChestsAntenna: ender block below, then the highest level L whose beacon (L above the ender block, within L sideways) has at least L levels. */
    public static int antennaLevel(Level level, BlockPos chest) {
        BlockPos base = chest.below();
        if (!level.getBlockState(base).is(BtcfBlocks.get("ender_block"))) return 0;
        for (int l = MAX_LEVEL; l >= 1; l--) {
            for (int dx = -l; dx <= l; dx++) for (int dz = -l; dz <= l; dz++) {
                if (level.getBlockEntity(base.offset(dx, l, dz)) instanceof BtcfBeaconBlockEntity be && be.getLevels() >= l) return l;
            }
        }
        return 0;
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        Level level = e.getLevel();
        if (!level.getBlockState(e.getPos()).is(Blocks.ENDER_CHEST) || e.getEntity().isShiftKeyDown()) return;
        int antenna = antennaLevel(level, e.getPos());
        if (antenna >= MAX_LEVEL) return; // the player's own ender chest: vanilla handles it
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide || !(e.getEntity() instanceof ServerPlayer p) || level.getBlockState(e.getPos().above()).isRedstoneConductor(level, e.getPos().above())) return;
        SimpleContainer inv = EnderStore.get(p.server).container(EnderStore.keyFor(antenna, level, e.getPos()));
        p.openMenu(new SimpleMenuProvider((id, pinv, pl) -> ChestMenu.threeRows(id, pinv, inv), Component.translatable("container.enderchest")));
        if (antenna >= 1) {
            level.playSound(null, e.getPos(), SoundEvents.ENDERMAN_STARE, SoundSource.BLOCKS, 0.25F * antenna, level.random.nextFloat() * 0.4F + 1.2F);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.getLevel().isClientSide() || !e.getState().is(Blocks.ENDER_CHEST) || !(e.getLevel() instanceof Level level) || level.getServer() == null) return;
        ejectOwn(level, e.getPos());
    }

    /** BTW onBlockRemoved: the chest's own (level 0) inventory spills when it is destroyed. Returns whether anything was stored. */
    public static boolean ejectOwn(Level level, BlockPos pos) {
        if (level.getServer() == null) return false;
        SimpleContainer own = EnderStore.get(level.getServer()).remove(EnderStore.chestKey(level, pos));
        if (own == null) return false;
        Containers.dropContents(level, pos, own);
        return true;
    }

    @SubscribeEvent
    public static void onExplosion(net.minecraftforge.event.level.ExplosionEvent.Detonate e) {
        if (e.getLevel().isClientSide) return;
        for (BlockPos p : e.getAffectedBlocks()) {
            if (e.getLevel().getBlockState(p).is(Blocks.ENDER_CHEST)) ejectOwn(e.getLevel(), p);
        }
    }
}
