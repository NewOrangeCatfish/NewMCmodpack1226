package io.github.neworangecatfish.btcf.placedtool;

import io.github.neworangecatfish.btcf.misc.BuildPermission;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.item.ChiselItem;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Sneak + right click on the face of a block with a tool in hand sticks the tool to that face (BTW: Ctrl + right
 * click; Ctrl is sprint in 1.20.1, so sneak stands in). Fires the {@code tool_placed} advancement event.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PlacedToolPlacement {
    private PlacedToolPlacement() {}

    /** Axes, picks, shovels, hoes, swords (every tiered item) and the chisels, like BTW PlaceableAsItem. */
    public static boolean isPlaceable(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof TieredItem || stack.getItem() instanceof ChiselItem);
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!player.isShiftKeyDown() || !isPlaceable(stack) || event.getFace() == null) return;
        if (!BuildPermission.mayUse(player, event.getPos(), event.getFace(), stack)) return;
        InteractionResult r = place(player, stack, event.getLevel(), event.getPos(), event.getFace());
        if (r.consumesAction()) {
            event.setCancellationResult(r);
            event.setCanceled(true);
        }
    }

    /**
     * Stick one tool from {@code stack} to {@code face} of the block at {@code clicked}. The tool needs air (or a
     * replaceable block without fluid) in front of that face and a sturdy centre on the face.
     */
    public static InteractionResult place(Player player, ItemStack stack, Level level, BlockPos clicked, Direction face) {
        BlockPos target = clicked.relative(face);
        BlockState at = level.getBlockState(target);
        if (!at.canBeReplaced() || !at.getFluidState().isEmpty()) return InteractionResult.PASS;
        Direction attached = face.getOpposite();
        if (!PlacedToolBlock.supported(level, target, attached)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            level.setBlock(target, BtcfBlocks.get("placed_tool").defaultBlockState(), 3);
            if (level.getBlockEntity(target) instanceof PlacedToolBlockEntity be) {
                be.setup(stack.copyWithCount(1), attached, player.getDirection().get2DDataValue());
            }
            level.playSound(null, target, net.minecraft.sounds.SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            if (player instanceof ServerPlayer sp) {
                var id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
                BtcfAdvancementApi.fire(sp, "tool_placed", BtcfAdvancementApi.facts("item", id == null ? "" : id.toString()), stack);
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
