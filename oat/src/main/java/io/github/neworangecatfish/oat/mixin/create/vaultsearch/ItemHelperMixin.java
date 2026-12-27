package io.github.neworangecatfish.oat.mixin.create.vaultsearch;

import java.util.function.Predicate;

import io.github.neworangecatfish.oat.create.PeekableStorage;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Create's search of a storage for something to take (funnels, chutes and the rest) makes a copy of every filled slot and
 * only then asks the filter about it. A copy of an item is not cheap: Forge asks every mod what to hang on it. Here the
 * filter first looks at the item where it lies, and only a match is copied. The search itself, its order and what it takes
 * are unchanged. Needs Create; without it there is no class to change.
 */
@Pseudo
@Mixin(targets = "com.simibubi.create.foundation.item.ItemHelper", remap = false)
public abstract class ItemHelperMixin {
    @Redirect(method = "extract(Lnet/minecraftforge/items/IItemHandler;Ljava/util/function/Predicate;"
            + "Lcom/simibubi/create/foundation/item/ItemHelper$ExtractionCountMode;IZ)Lnet/minecraft/world/item/ItemStack;",
            at = @At(value = "INVOKE", target = "Lnet/minecraftforge/items/IItemHandler;extractItem(IIZ)Lnet/minecraft/world/item/ItemStack;",
                    ordinal = 0))
    private static ItemStack oat$lookBeforeCopying(IItemHandler handler, int slot, int amount, boolean simulate,
            IItemHandler searched, Predicate<ItemStack> wanted) {
        if (PeekableStorage.is(handler)) {
            ItemStack lying = handler.getStackInSlot(slot);
            if (lying.isEmpty() || !wanted.test(lying)) {
                return ItemStack.EMPTY; // the search passes this slot by, as it does a copy the filter turns down
            }
        }
        return handler.extractItem(slot, amount, simulate);
    }
}
