package io.github.neworangecatfish.btcf.ladderhint.jade;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.ladder.LadderRules;
import io.github.neworangecatfish.btcf.ladderhint.LadderHints;
import io.github.neworangecatfish.btcf.ladderhint.LadderLook;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.Identifiers;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * "Needs a bronze pickaxe" in Jade's box for the block being looked at, in place of Jade's own harvest tool icons.
 * Jade is optional: only Jade finds and loads this class (by the annotation), so btcf runs without it.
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
            LadderLook look = LadderLook.of(accessor.getPlayer(), accessor.getBlockState(), LadderRules.active());
            if (look == null) {
                return;
            }
            tooltip.remove(Identifiers.MC_HARVEST_TOOL);
            if (look.rung() == 0) {
                return;
            }
            MutableComponent line = LadderHints.message(look.rung()).copy();
            if (look.marked()) {
                line.append(Component.literal(look.canTake() ? " ✔" : " ✘")
                        .withStyle(look.canTake() ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
            tooltip.add(line);
        }

        @Override
        public ResourceLocation getUid() {
            return UID;
        }
    }
}
