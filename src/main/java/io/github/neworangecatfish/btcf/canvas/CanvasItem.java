package io.github.neworangecatfish.btcf.canvas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/** BTW CanvasItem: right click the side of a block (not the top or bottom) to hang a canvas on it. */
public class CanvasItem extends Item {
    public CanvasItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Direction face = ctx.getClickedFace();
        if (face.getAxis().isVertical()) return InteractionResult.FAIL;
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos target = ctx.getClickedPos().relative(face);
        ItemStack stack = ctx.getItemInHand();
        if (player != null && !player.mayUseItemAt(target, face, stack)) return InteractionResult.FAIL;
        var canvas = CanvasEntity.createCanvas(level, target, face);
        if (canvas.isEmpty()) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            canvas.get().playPlacementSound();
            level.gameEvent(player, GameEvent.ENTITY_PLACE, canvas.get().position());
            level.addFreshEntity(canvas.get());
        }
        if (player == null || !player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
