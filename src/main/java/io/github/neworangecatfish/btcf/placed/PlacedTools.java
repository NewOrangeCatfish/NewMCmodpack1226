package io.github.neworangecatfish.btcf.placed;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sticking a tool into a block (BTW ToolItem.onItemUse, read). Sneak and right click with a pickaxe, axe, shovel, hoe or
 * sword on a block it works well on (BTW uses its "special key"; sneak is our stand-in, inferred). The tool stands on top of
 * the block, hangs from its underside or sticks into its side, in the cell next to the clicked face (or in the clicked cell
 * if that is replaceable, then it stands on the block below). Fires the {@code tool_placed} advancement event.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class PlacedTools {
    private PlacedTools() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        Player player = e.getEntity();
        if (e.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()) {
            return;
        }
        ItemStack stack = player.getItemInHand(e.getHand());
        if (!isPlaceable(stack)) {
            return;
        }
        if (place(player.level(), player, stack, e.getPos(), e.getFace())) {
            e.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide));
            e.setCanceled(true);
        }
    }

    /** An arrow breaks a vase (BTW VaseBlock.onArrowImpact). */
    @SubscribeEvent
    public static void onArrowImpact(net.minecraftforge.event.entity.ProjectileImpactEvent e) {
        if (!(e.getProjectile() instanceof net.minecraft.world.entity.projectile.AbstractArrow) || e.getProjectile().level().isClientSide
                || !(e.getRayTraceResult() instanceof net.minecraft.world.phys.BlockHitResult hit)) {
            return;
        }
        Level level = e.getProjectile().level();
        if (level.getBlockState(hit.getBlockPos()).getBlock() instanceof VaseBlock vase) {
            vase.breakVase(level, hit.getBlockPos());
        }
    }

    public static boolean isPlaceable(ItemStack stack) {
        return stack.getItem() instanceof DiggerItem || stack.getItem() instanceof SwordItem;
    }

    /** Tries to place; true if done (or, on the client, if the server would do it). */
    public static boolean place(Level level, Player player, ItemStack stack, BlockPos clicked, Direction face) {
        if (face == null) {
            return false;
        }
        BlockPos placeAt = clicked;
        BlockPos stuckIn = clicked;
        Direction side = face;
        if (!level.getBlockState(clicked).canBeReplaced()) {
            placeAt = clicked.relative(face);
        } else {
            side = Direction.UP;
            stuckIn = clicked.below();
        }
        BlockState stuck = level.getBlockState(stuckIn);
        if (!stuck.isFaceSturdy(level, stuckIn, side) || !level.getBlockState(placeAt).isAir()) {
            return false;
        }
        // the tool must be good against the block (BTW isEfficientVsBlock)
        if (stack.getDestroySpeed(stuck) <= 1.0F) {
            return false;
        }
        Direction facing;
        PlacedToolBlock.Orient orient;
        if (side.getAxis().isHorizontal()) {
            facing = side.getOpposite();
            orient = PlacedToolBlock.Orient.WALL;
        } else {
            facing = player.getDirection();
            orient = side == Direction.UP ? PlacedToolBlock.Orient.FLOOR : PlacedToolBlock.Orient.CEILING;
        }
        if (level.isClientSide) {
            return true;
        }
        BlockState state = BtcfBlocks.get("placed_tool").defaultBlockState()
                .setValue(PlacedToolBlock.FACING, facing).setValue(PlacedToolBlock.ORIENT, orient);
        level.setBlock(placeAt, state, 3);
        if (level.getBlockEntity(placeAt) instanceof PlacedToolBlockEntity be) {
            be.setTool(stack.split(1));
            level.playSound(null, placeAt, stuck.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 1.0F, 0.8F);
            if (player instanceof ServerPlayer sp) {
                BtcfAdvancementApi.fire(sp, "tool_placed");
            }
            return true;
        }
        level.removeBlock(placeAt, false);
        return false;
    }
}
