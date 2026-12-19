package io.github.neworangecatfish.btcf.brick;

import io.github.neworangecatfish.btcf.misc.BuildPermission;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW BrickItem places the brick as a block (BTW: {@code BrickItem.getBlockIDToPlace}). The vanilla brick item cannot
 * change class, so a right click handler does it. It leaves blocks that react to a right click alone unless the
 * player sneaks (a hand-made list: block entities, doors, trap doors, gates, buttons, levers, beds, crafting tables,
 * anvils, note blocks, cakes).
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BrickPlacement {
    private BrickPlacement() {}

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.BRICK)) return;
        Player player = event.getEntity();
        if (!BuildPermission.mayUse(player, event.getPos(), event.getFace(), stack)) return;
        Level level = event.getLevel();
        BlockState clicked = level.getBlockState(event.getPos());
        if (!player.isShiftKeyDown() && reactsToUse(clicked)) return;
        BlockPlaceContext ctx = new BlockPlaceContext(player, event.getHand(), stack, event.getHitVec());
        if (!ctx.canPlace()) return;
        InteractionResult result = place(ctx, stack, player);
        if (result.consumesAction()) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    /** Place one brick as {@code btcf:placed_brick} for the context. Public for the tests. */
    public static InteractionResult place(BlockPlaceContext ctx, ItemStack stack, Player player) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = BrickRegistry.PLACED_BRICK.get().getStateForPlacement(ctx);
        if (state == null || !state.canSurvive(level, pos) || !level.isUnobstructed(state, pos, net.minecraft.world.phys.shapes.CollisionContext.empty())) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state, 11);
            level.playSound(null, pos, state.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean reactsToUse(BlockState s) {
        var b = s.getBlock();
        return s.hasBlockEntity() || b instanceof DoorBlock || b instanceof TrapDoorBlock || b instanceof FenceGateBlock
                || b instanceof ButtonBlock || b instanceof LeverBlock || b instanceof BedBlock || b instanceof CraftingTableBlock
                || b instanceof AnvilBlock || b instanceof NoteBlock || b instanceof CakeBlock;
    }
}
