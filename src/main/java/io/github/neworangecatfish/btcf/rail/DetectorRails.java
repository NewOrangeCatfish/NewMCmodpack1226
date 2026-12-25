package io.github.neworangecatfish.btcf.rail;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DetectorRailBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * BTW's three detector rails (read from BTW CE 3.1.1 {@code DetectorRailBlock}, CC BY 4.0): wood is set off by any
 * minecart, the vanilla one by a cart that carries something (cargo or a rider), soulforged steel only by a cart with
 * a player in it.
 */
public final class DetectorRails {
    public static Block create(BlockBehaviour.Properties properties) {
        return new DetectorRailBlock(properties.noCollission().noOcclusion());
    }

    public static boolean setsOff(Block rail, Entity entity) {
        if (!(entity instanceof AbstractMinecart cart)) return false;
        if (rail == BtcfBlocks.get("wooden_detector_rail")) return true;
        if (rail == BtcfBlocks.get("steel_detector_rail")) return cart.getFirstPassenger() instanceof Player;
        return cart.getMinecartType() != AbstractMinecart.Type.RIDEABLE || cart.isVehicle();
    }

    private DetectorRails() {}
}
