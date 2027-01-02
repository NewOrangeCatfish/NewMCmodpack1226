package io.github.neworangecatfish.btcf.ladderhint.client.jade;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import io.github.neworangecatfish.btcf.ladderhint.LadderLook;
import net.minecraft.client.gui.GuiGraphics;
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
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;

/**
 * Jade's box for the block being looked at: the head of the tool that digs it at the top right and one "Harvest Level" line,
 * in place of Jade's own harvest tool icons and ticks. Jade is optional: only Jade finds and loads this class (by the
 * annotation), so btcf runs without it.
 */
@WailaPlugin
public final class LadderJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Line.INSTANCE, Block.class);
    }

    /** One of our 16x16 tool head pictures, tinted. */
    private static final class HeadPicture extends Element {
        private final ResourceLocation picture;
        private final int colour;

        HeadPicture(ResourceLocation picture, int colour) {
            this.picture = picture;
            this.colour = colour;
        }

        @Override
        public Vec2 getSize() {
            return new Vec2(18, 11);
        }

        @Override
        public void render(GuiGraphics graphics, float x, float y, float maxX, float maxY) {
            graphics.setColor((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f, 1f);
            graphics.blit(picture, (int) x + 1, (int) y - 4, 0, 0, 16, 16, 16, 16);
            graphics.setColor(1f, 1f, 1f, 1f);
        }
    }

    /** Runs after Jade's harvest tool provider (its priority is -8000, ours the default 0), so it can take that one out. */
    private enum Line implements IBlockComponentProvider {
        INSTANCE;

        private static final ResourceLocation UID = new ResourceLocation(BtcfInfo.MOD_ID, "ladder_pickaxe");

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            LadderLook look = LadderLook.of(accessor.getBlockState(), LadderRules.active());
            if (look == null) {
                return;
            }
            tooltip.remove(Identifiers.MC_HARVEST_TOOL);
            if (look.tool() == LadderLook.Tool.NONE) {
                return;
            }
            IElement icon = null;
            if (look.tool() == LadderLook.Tool.PICKAXE) {
                ItemStack head = head(look);
                if (!head.isEmpty()) {
                    icon = IElementHelper.get().item(head, 1f).translate(new Vec2(1, -4));
                }
            } else {
                icon = new HeadPicture(new ResourceLocation(look.icon()), COLOURS[look.rung()]);
            }
            if (icon != null) {
                icon.size(new Vec2(18, 11)).align(IElement.Align.RIGHT).message(null);
                tooltip.append(0, icon);
            }
            if (look.rung() > 0) {
                tooltip.add(Component.translatable("btcf.jade.harvest_level",
                        Component.translatable("btcf.jade.level." + look.rung())));
            }
        }

        /** Tint of the shovel and axe head: plain stone for a block without a level, then rung 1 to 12. */
        private static final int[] COLOURS = {0xB4B4B4, 0x8C8C8C, 0xE0805A, 0xD8A460, 0xE8E8E8, 0x9098C8, 0x8A929C, 0x4878E8,
                0x70D0C8, 0xA868E0, 0x6C5F66, 0xB060C0, 0xD06070};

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
