package io.github.neworangecatfish.btcf.cement;

import io.github.neworangecatfish.btcf.bucket.PlacedBucketBlock;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * BTW cement bucket (BucketItemCement, read): placed as a bucket block (BTW BucketItem extends PlaceAsBlockItem).
 * Upright it keeps the cement; tilted on a wall it spills a cement source in front of it.
 */
public class CementBucketItem extends Item {
    public CementBucketItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!PlacedBucketBlock.placeFromItem(ctx, PlacedBucketBlock.Content.CEMENT)) return InteractionResult.PASS;
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }
}
