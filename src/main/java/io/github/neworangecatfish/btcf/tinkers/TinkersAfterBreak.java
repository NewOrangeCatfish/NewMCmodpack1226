package io.github.neworangecatfish.btcf.tinkers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.tools.context.ToolHarvestContext;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** TEST BRANCH ONLY. Loaded only when Tinkers' Construct is. */
final class TinkersAfterBreak {
    private TinkersAfterBreak() {}

    static void run(ServerLevel level, ServerPlayer player, ItemStack stack, BlockState state, BlockPos pos) {
        ToolStack tool = ToolStack.from(stack);
        if (tool.isBroken()) return;
        ToolHarvestContext context = new ToolHarvestContext(level, player, state, pos, Direction.UP, true, true);
        for (ModifierEntry entry : tool.getModifierList()) {
            entry.getHook(ModifierHooks.BLOCK_BREAK).afterBlockBreak(tool, entry, context);
        }
    }
}
