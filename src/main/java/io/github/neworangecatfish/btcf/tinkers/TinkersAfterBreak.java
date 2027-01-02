package io.github.neworangecatfish.btcf.tinkers;

import io.github.neworangecatfish.btcf.automation.NaturalStone;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.tools.context.ToolHarvestContext;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.aoe.AreaOfEffectIterator;
import slimeknights.tconstruct.library.tools.definition.module.mining.IsEffectiveToolHook;
import slimeknights.tconstruct.library.tools.helper.ToolHarvestLogic;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.utils.BlockSideHitListener;
import slimeknights.tconstruct.library.utils.Util;

/**
 * What a Tinkers tool does after a break btcf handled itself (BTW stone and ores): its after-break traits, and for a
 * hammer the rest of its area. Tinkers would do both only after a break that was not cancelled. Loaded only with Tinkers.
 */
final class TinkersAfterBreak {
    /** The block each player last started to mine: the area spreads from that block only, never from an area block. */
    private static final Map<UUID, BlockPos> AIMED = new ConcurrentHashMap<>();

    private TinkersAfterBreak() {}

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((PlayerInteractEvent.LeftClickBlock e) -> {
            if (e.getEntity() instanceof ServerPlayer p && e.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) {
                AIMED.put(p.getUUID(), e.getPos().immutable());
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> AIMED.remove(e.getEntity().getUUID()));
    }

    static void run(ServerLevel level, ServerPlayer player, ItemStack stack, BlockState state, BlockPos pos) {
        ToolStack tool = ToolStack.from(stack);
        if (tool.isBroken()) return;
        Direction side = BlockSideHitListener.getSideHit(player);
        ToolHarvestContext context = new ToolHarvestContext(level, player, state, pos, side, true, true);
        for (ModifierEntry entry : tool.getModifierList()) {
            entry.getHook(ModifierHooks.BLOCK_BREAK).afterBlockBreak(tool, entry, context);
        }
        if (!pos.equals(AIMED.get(player.getUUID()))) return;
        UseOnContext use = new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, Util.createTraceResult(pos, side, false));
        List<BlockPos> extra = new ArrayList<>();
        // TRANSFORM gives every block in the box; Tinkers' own BREAKING filter would drop BTW stone for a bronze hammer
        float hardness = state.getDestroySpeed(level, pos);
        tool.getHook(ToolHooks.AOE_ITERATOR).getBlocks(tool, use, state, AreaOfEffectIterator.AOEMatchType.TRANSFORM)
                .forEach(at -> {
                    if (inArea(level, tool, stack, at, hardness)) extra.add(at.immutable());
                });
        for (BlockPos at : extra) {
            if (tool.isBroken()) break;
            BlockState there = level.getBlockState(at);
            if (!there.isAir()) ToolHarvestLogic.breakExtraBlock(tool, stack, context.forPosition(at, there));
        }
    }

    /** Tinkers' rule for an extra block (breakable, at most 3 times as hard, right tool), with BTW stone added. */
    private static boolean inArea(ServerLevel level, ToolStack tool, ItemStack stack, BlockPos at, float reference) {
        BlockState there = level.getBlockState(at);
        float hardness = there.getDestroySpeed(level, at);
        if (there.isAir() || hardness < 0 || hardness > reference * 3) return false;
        return IsEffectiveToolHook.isEffective(tool, there) || NaturalStone.takes(stack, there);
    }
}
