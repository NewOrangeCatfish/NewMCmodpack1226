package io.github.neworangecatfish.btcf.placedtool;

import io.github.neworangecatfish.btcf.item.ChiselItem;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;

/**
 * Where a stuck tool is drawn, after BTW CE's PlaceableAsItem numbers and PlacedToolRenderer (CC BY 4.0, facts only).
 * The point (x, y, z) is in block coordinates; {@code yaw} turns the icon's local +x onto the direction the tool works
 * in, {@code roll} tips it, and the one block wide icon is centred {@link #ICON_CENTRE} above that point before the roll.
 */
public record ToolPose(double x, double y, double z, float yaw, float roll) {
    public static final double ICON_CENTRE = 0.45;

    /** Per tool numbers: distance from the support, offset along it, and the extra tip of the icon in degrees. */
    public enum Kind {
        TOOL(0.75, 0.5, 0.0F),
        PICKAXE(0.72, 0.35, 20.0F),
        SHOVEL(0.7, 0.5, -15.0F),
        SWORD(0.4, 0.85, -45.0F),
        CHISEL(-0.065, 0.175, 90.0F);

        final double out;
        final double along;
        final float tip;

        Kind(double out, double along, float tip) {
            this.out = out;
            this.along = along;
            this.tip = tip;
        }
    }

    public static Kind kind(ItemStack stack) {
        if (stack.getItem() instanceof PickaxeItem) return Kind.PICKAXE;
        if (stack.getItem() instanceof ShovelItem) return Kind.SHOVEL;
        if (stack.getItem() instanceof SwordItem) return Kind.SWORD;
        if (stack.getItem() instanceof ChiselItem) return Kind.CHISEL;
        return Kind.TOOL;
    }

    /**
     * @param attached the direction from the tool's block to its support
     * @param turn the placing player's horizontal direction (2D data value), which is where a floor or ceiling tool points
     */
    public static ToolPose of(Kind kind, Direction attached, int turn) {
        boolean wall = attached.getAxis().isHorizontal();
        Direction dir = wall ? attached : Direction.from2DDataValue(turn);
        float yaw = switch (dir) {
            case NORTH -> 90.0F;
            case SOUTH -> 270.0F;
            case WEST -> 180.0F;
            default -> 0.0F;
        };
        // how far the point sits from the block centre along dir: a wall tool keeps "out" from the wall
        double slide = wall ? 0.5 - kind.out : attached == Direction.DOWN ? kind.along - 0.5 : 0.5 - kind.along;
        double y = wall ? kind.along : attached == Direction.DOWN ? kind.out : 1.0 - kind.out;
        float roll = (wall ? 270.0F : attached == Direction.DOWN ? 180.0F : 0.0F) + kind.tip;
        return new ToolPose(0.5 + dir.getStepX() * slide, y, 0.5 + dir.getStepZ() * slide, yaw, roll);
    }

    /** The centre of the drawn icon, in block coordinates. */
    public double[] iconCentre() {
        double r = Math.toRadians(roll);
        double a = Math.toRadians(yaw);
        double lx = -ICON_CENTRE * Math.sin(r);
        double ly = ICON_CENTRE * Math.cos(r);
        return new double[] {x + lx * Math.cos(a), y + ly, z - lx * Math.sin(a)};
    }
}
