package io.github.neworangecatfish.btcf.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The item of a mill. Use it on a plain axle: wind mill and water wheel need a horizontal one, the vertical mill a column of 7. */
public class MillItem extends Item {
    public enum Kind { WIND, VERTICAL_WIND, WATER }

    private final Kind kind;

    public MillItem(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ServerLevel sl = (ServerLevel) level;
        BlockPos clicked = ctx.getClickedPos();
        BlockState state = level.getBlockState(clicked);
        Player player = ctx.getPlayer();
        if (!(state.getBlock() instanceof AxleBlock axle) || axle.isSource()) return InteractionResult.PASS;
        Direction.Axis axis = state.getValue(AxleBlock.AXIS);

        MillEntity mill;
        BlockPos centre = clicked;
        switch (kind) {
            case WIND -> {
                if (axis == Direction.Axis.Y || !WindMillEntity.canStandAt(sl, clicked, axis)) return fail(player, "not_enough_room");
                mill = PowerRegistry.WINDMILL_ENTITY.get().create(level);
            }
            case WATER -> {
                if (axis == Direction.Axis.Y || !WaterWheelEntity.canStandAt(sl, clicked, axis)) return fail(player, "not_enough_room");
                mill = PowerRegistry.WATER_WHEEL_ENTITY.get().create(level);
            }
            default -> {
                if (axis != Direction.Axis.Y) return fail(player, "needs_vertical_axle");
                int sign = player != null && player.getXRot() > 0 ? -1 : 1; // looking down: the column hangs below
                centre = clicked.above(3 * sign);
                if (!VerticalWindMillEntity.canStandAt(sl, centre)) return fail(player, "not_enough_room");
                mill = PowerRegistry.VERTICAL_WINDMILL_ENTITY.get().create(level);
            }
        }
        if (mill == null) return InteractionResult.FAIL;
        // one mill per axle
        if (!level.getEntitiesOfClass(MillEntity.class, new net.minecraft.world.phys.AABB(centre).inflate(0.4)).isEmpty()) {
            return fail(player, "already_there");
        }
        mill.setPos(centre.getX() + 0.5, centre.getY() + 0.5, centre.getZ() + 0.5);
        mill.setMillAxis(axis);
        // BTW: nothing solid may be in the space the mill takes. The player who places it is let off, or a vertical mill on
        // the ground could not be reached to be placed (it is wider than a player's reach).
        MillEntity placed = mill;
        if (!level.getEntities(mill, mill.getBoundingBox(), e -> e.blocksBuilding && e != player && !e.isRemoved() && e != placed).isEmpty()) {
            return fail(player, "already_there");
        }
        level.addFreshEntity(mill);
        mill.fullUpdate();
        if (player == null || !player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    /** The message is per mill kind (BTW has its own text for the windmill and the water wheel). */
    private InteractionResult fail(Player player, String key) {
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.btcf.mill." + kind.name().toLowerCase() + "." + key), true);
        }
        return InteractionResult.FAIL;
    }
}
