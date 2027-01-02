package io.github.neworangecatfish.btcf.ladderhint.client.jade;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import io.github.neworangecatfish.btcf.ladderhint.LadderLook;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec2;
import net.minecraftforge.registries.ForgeRegistries;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.Identifiers;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;

/**
 * Jade's box for the block being looked at: on a block that needs a pickaxe, that pickaxe's head at the top right and one
 * "Harvest Level" line. Jade's own harvest tool icons and ticks are taken out of every box. Jade is optional: only Jade finds and loads this class (by the
 * annotation), so btcf runs without it.
 */
@WailaPlugin
public final class LadderJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Line.INSTANCE, Block.class);
    }

    /** Runs after Jade's harvest tool provider (its priority is -8000, ours the default 0), so it can take that one out. */
    private enum Line implements IBlockComponentProvider {
        INSTANCE;

        private static final ResourceLocation UID = new ResourceLocation(BtcfInfo.MOD_ID, "ladder_pickaxe");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            tooltip.remove(Identifiers.MC_HARVEST_TOOL);
            LadderLook look = LadderLook.of(accessor.getBlockState(), LadderRules.active());
            if (look == null) {
                return;
            }
            ItemStack head = head(look);
            if (!head.isEmpty()) {
                IElement icon = IElementHelper.get().item(head, 1f).translate(new Vec2(1, -4));
                icon.size(new Vec2(18, 11)).align(IElement.Align.RIGHT).message(null);
                tooltip.append(0, icon);
            }
            tooltip.add(Component.translatable("btcf.jade.harvest_level",
                    Component.translatable("btcf.jade.level." + look.rung())));
        }

        private static ItemStack head(LadderLook look) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(look.icon()));
            if (item == null || item == Items.AIR) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = new ItemStack(item);
            if (!look.material().isEmpty()) {
                stack.getOrCreateTag().putString("Material", look.material());
            }
            return stack;
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
