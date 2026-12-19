package io.github.neworangecatfish.btcf.automation;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.PistonEvent;

/**
 * Piston shovel digging. BTW patches the piston so that a shovel in the pushed row removes the shovelable block in front of
 * it instead of pushing it, and throws the drops out of the shovel's eject side. The patched source is not part of the BTW
 * CE sources we read, so the behaviour is rebuilt from the block side of the code ({@code canBePistonShoveled},
 * {@code getPistonShovelEjectDirection}); where it differs is (inferred) and marked needs-playtest.
 *
 * <p>Here the check runs on {@link PistonEvent.Pre} of an extend, before vanilla resolves the row: our own resolver finds
 * the shovels in the row, each shovel that is pushed in a digging direction removes the shovelable block in front of it,
 * and the row then moves as if that cell were empty.
 */
public final class PistonShovel {
    /** Blocks a piston shovel digs up (BTW canBePistonShoveled). */
    public static final TagKey<Block> SHOVELABLE = TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "piston_shovelable"));
    /** Players this close to the piston get the advancement (BTW credits the players nearby). */
    public static final double CREDIT_RADIUS = 16.0;

    private PistonShovel() {}

    /** Registered on the Forge event bus by {@link AutomationRegistry#register}. */
    public static void onPistonPre(PistonEvent.Pre event) {
        if (event.getPistonMoveType() == PistonEvent.PistonMoveType.EXTEND && event.getLevel() instanceof ServerLevel level) {
            dig(level, event.getPos(), event.getDirection());
        }
    }

    /** Digs for every shovel in the row the piston at {@code piston} pushes toward {@code dir}. Returns the blocks dug. */
    public static int dig(ServerLevel level, BlockPos piston, Direction dir) {
        PistonStructureResolver resolver = new PistonStructureResolver(level, piston, dir, true);
        if (!resolver.resolve()) {
            return 0;
        }
        int dug = 0;
        for (BlockPos shovelPos : List.copyOf(resolver.getToPush())) {
            BlockState shovel = level.getBlockState(shovelPos);
            if (!(shovel.getBlock() instanceof PistonShovelBlock block)) {
                continue;
            }
            Direction eject = block.ejectDirection(shovel, dir);
            BlockPos front = shovelPos.relative(dir);
            BlockState target = level.getBlockState(front);
            if (eject == null || !target.is(SHOVELABLE)) {
                continue;
            }
            List<ItemStack> drops = Block.getDrops(target, level, front, level.getBlockEntity(front));
            level.destroyBlock(front, false);
            throwOut(level, shovelPos, eject, drops);
            dug++;
        }
        if (dug > 0) {
            BtcfAdvancementApi.fireNear(level, piston, CREDIT_RADIUS, "piston_shovel", BtcfAdvancementApi.facts());
        }
        return dug;
    }

    private static void throwOut(ServerLevel level, BlockPos shovelPos, Direction eject, List<ItemStack> drops) {
        double x = shovelPos.getX() + 0.5 + eject.getStepX() * 0.7;
        double y = shovelPos.getY() + 0.5 + eject.getStepY() * 0.7;
        double z = shovelPos.getZ() + 0.5 + eject.getStepZ() * 0.7;
        for (ItemStack stack : drops) {
            ItemEntity item = new ItemEntity(level, x, y, z, stack.copy());
            item.setDeltaMovement(eject.getStepX() * 0.2, eject.getStepY() * 0.2 + 0.05, eject.getStepZ() * 0.2);
            item.setDefaultPickUpDelay();
            level.addFreshEntity(item);
        }
    }
}
