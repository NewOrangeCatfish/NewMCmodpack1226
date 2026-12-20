package io.github.neworangecatfish.btcf.guide;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** A book item that opens one of our guide books (JSON in {@code assets/btcf/guide/<id>.json}) on a right click. */
public class GuideBookItem extends Item {
    private final String bookId;

    public GuideBookItem(String bookId, Properties props) {
        super(props);
        this.bookId = bookId;
    }

    public String bookId() {
        return bookId;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> io.github.neworangecatfish.btcf.guide.client.GuideClient.open(stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
