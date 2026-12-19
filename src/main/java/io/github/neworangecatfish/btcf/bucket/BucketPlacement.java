package io.github.neworangecatfish.btcf.bucket;

import io.github.neworangecatfish.btcf.misc.BuildPermission;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Vanilla buckets keep scooping and pouring. Sneak + right click on a block with an empty, water or milk bucket places
 * it as a {@link PlacedBucketBlock} instead (the same convention as placed tools; BTW places buckets on a plain
 * click). The cement and chocolate milk buckets are BTW items and place on a plain click already.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BucketPlacement {
    private BucketPlacement() {}

    /** The placed-bucket content of a vanilla bucket stack, or null when it is not one this rule covers. */
    public static PlacedBucketBlock.Content contentOf(ItemStack stack) {
        if (stack.is(Items.BUCKET)) return PlacedBucketBlock.Content.EMPTY;
        if (stack.is(Items.WATER_BUCKET)) return PlacedBucketBlock.Content.WATER;
        if (stack.is(Items.MILK_BUCKET)) return PlacedBucketBlock.Content.MILK;
        return null;
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (contentOf(event.getItemStack()) != null && !BuildPermission.mayUse(event.getEntity(), event.getPos(), event.getFace(), event.getItemStack())) return;
        InteractionResult r = handle(event.getEntity(), event.getHand(), event.getItemStack(), event.getHitVec());
        if (r.consumesAction()) {
            event.setCancellationResult(r);
            event.setCanceled(true);
        }
    }

    /** Sneak + use of a vanilla bucket: place it as a block. PASS when the rule does not apply or the target is not free. */
    public static InteractionResult handle(Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
        PlacedBucketBlock.Content content = contentOf(stack);
        if (content == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        UseOnContext ctx = new UseOnContext(player.level(), player, hand, stack, hit);
        return PlacedBucketBlock.placeFromItem(ctx, content)
                ? InteractionResult.sidedSuccess(player.level().isClientSide) : InteractionResult.PASS;
    }
}
