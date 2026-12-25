package io.github.neworangecatfish.btcf.tool;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.difficulty.ModeSnapshot;
import io.github.neworangecatfish.btcf.core.mining.MiningSpeed;
import io.github.neworangecatfish.btcf.difficulty.Modes;
import io.github.neworangecatfish.btcf.endgame.NetherMisc;
import io.github.neworangecatfish.btcf.item.ToolKinds;
import io.github.neworangecatfish.btcf.item.ChiselItem;
import io.github.neworangecatfish.btcf.registry.BtcfTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * BTW mining: digging without a tool made for the block is very slow, and stone tools are weak (a stone shovel three
 * times weaker still). Server config {@code btw-mining} switches it off.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class BtwMining {
    /** BTW ShovelItemStone divides its speed by 3. */
    public static final float STONE_SHOVEL_FACTOR = 1f / 3f;

    @SubscribeEvent
    public static void breakSpeed(PlayerEvent.BreakSpeed e) {
        if (BtcfConfig.btwMining()) {
            e.setNewSpeed(e.getNewSpeed() * factor(e.getEntity(), e.getState(), Modes.of(e.getEntity())));
        }
    }

    /** The factor BTW's rules put on the vanilla break speed of {@code state} for this player. */
    public static float factor(Player player, BlockState state, ModeSnapshot mode) {
        ItemStack held = player.getMainHandItem();
        // a tool "made for the block" digs it faster than the hand (or slower, as BTW's chisels do) or may harvest it
        boolean rightTool = !held.isEmpty()
                && (held.getDestroySpeed(state) != 1f || held.isCorrectToolForDrops(state)
                        // a Tinkers pickaxe below the block's tier reports hand speed; BTW still counts it as a pickaxe
                        || ToolKinds.isPickaxe(held) && state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                        // BTW's iron chisel is made for wood and stone although its speed is 1, the hand's number
                        || held.getItem() instanceof ChiselItem
                                && (state.is(BtcfTags.MINEABLE_WITH_CHISEL) || state.is(BtcfTags.CHISEL_SPEEDS_UP)))
                && !NetherMisc.tooSoftForNetherrack(held, state);
        float factor = MiningSpeed.factor(rightTool, ForgeHooks.isCorrectToolForDrops(state, player), mode.noToolHardness());
        if (rightTool && held.getItem() instanceof TieredItem tiered && tiered.getTier() == Tiers.STONE) {
            factor *= mode.stoneToolSpeed();
            if (held.is(Items.STONE_SHOVEL)) {
                factor *= STONE_SHOVEL_FACTOR;
            }
        }
        return factor;
    }

    private BtwMining() {}
}
