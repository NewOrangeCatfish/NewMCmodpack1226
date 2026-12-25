package io.github.neworangecatfish.btcf.machine;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.recipe.BtcfRecipes;
import io.github.neworangecatfish.btcf.recipe.BulkRecipe;
import io.github.neworangecatfish.btcf.recipe.ItemKey;
import io.github.neworangecatfish.btcf.recipe.PistonPackingRecipe;
import io.github.neworangecatfish.btcf.recipe.logic.BulkMatching;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.level.PistonEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Piston packing (BTW CE). When a piston extends, the cell right in front of its head (the pocket) is checked. If the pocket
 * is an empty cell closed on its other five sides by blocks that can contain packing, the loose items in it are pressed
 * into a block by the recipes of {@code btcf:piston_packing} (recipe thread) (9 ingots become a block, 2 loose dirt become
 * packed earth, ...). Rules read from the patched piston block entity (attemptToPackItems, isLocationSuitableForPacking):
 * the pocket must be air, and each neighbour except the one on the piston side must contain packing toward the pocket.
 * "Can contain packing" is approximated by a sturdy face (inferred, BTW asks each block). The packed block appears in the
 * pocket when the piston starts to extend (BTW does it at a later tick of the moving head, unknown).
 */
public final class PistonPacking {
    private PistonPacking() {
    }

    /** Registered on the Forge event bus by {@link MachineRegistry#register}. */
    public static void onPistonPost(PistonEvent.Post event) {
        if (event.getPistonMoveType() != PistonEvent.PistonMoveType.EXTEND || !(event.getLevel() instanceof Level level) || level.isClientSide) {
            return;
        }
        Direction dir = event.getDirection();
        tryPack(level, event.getFaceOffsetPos().relative(dir), dir);
    }

    /** True if the pocket is empty and closed on five sides (the open side faces the piston). */
    public static boolean isSuitablePocket(Level level, BlockPos pocket, Direction pushDirection) {
        if (!level.getBlockState(pocket).isAir()) {
            return false;
        }
        for (Direction side : Direction.values()) {
            if (side == pushDirection.getOpposite()) {
                continue;
            }
            BlockPos neighbour = pocket.relative(side);
            if (!level.getBlockState(neighbour).isFaceSturdy(level, neighbour, side.getOpposite())) {
                return false;
            }
        }
        return true;
    }

    /** Takes the recipe's inputs out of the loose items (shrinks the stacks, removes emptied entities). */
    private static void consume(PistonPackingRecipe recipe, List<ItemEntity> items) {
        List<ItemStack> stacks = items.stream().map(ItemEntity::getItem).toList();
        List<BulkMatching.Pick<ItemKey>> picks = BulkMatching.assign(recipe.inputs(), BulkRecipe.tally(stacks));
        if (picks == null) {
            return;
        }
        for (BulkMatching.Pick<ItemKey> pick : picks) {
            int left = pick.count();
            for (ItemEntity entity : items) {
                if (left == 0) {
                    break;
                }
                ItemStack s = entity.getItem();
                if (!s.isEmpty() && ItemKey.of(s).equals(pick.kind())) {
                    int take = Math.min(left, s.getCount());
                    s.shrink(take);
                    left -= take;
                }
            }
        }
        for (ItemEntity entity : items) {
            if (entity.getItem().isEmpty()) {
                entity.discard();
            }
        }
    }

    /** Packs the items in {@code pocket} if a recipe matches. Public for tests. */
    public static boolean tryPack(Level level, BlockPos pocket, Direction pushDirection) {
        if (!isSuitablePocket(level, pocket, pushDirection)) {
            return false;
        }
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(pocket));
        if (items.isEmpty()) {
            return false;
        }
        List<ItemStack> stacks = items.stream().map(ItemEntity::getItem).toList();
        Optional<PistonPackingRecipe> found = BtcfRecipes.findPistonPacking(level, stacks);
        if (found.isEmpty()) {
            return false;
        }
        Optional<Block> out = found.get().outputBlock();
        if (out.isEmpty()) {
            return false; // the result block is not registered
        }
        consume(found.get(), items);
        level.setBlock(pocket, out.get().defaultBlockState(), 3);
        Vec3 c = Vec3.atCenterOf(pocket);
        for (ItemStack extra : found.get().secondaryOutputs()) {
            ItemEntity e = new ItemEntity(level, c.x, c.y + 0.6, c.z, extra.copy());
            e.setPickUpDelay(10);
            level.addFreshEntity(e);
        }
        level.playSound(null, pocket, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.5F, 1.5F);
        if (level instanceof ServerLevel server) {
            // BTW credits the players around the piston (no single acting player).
            BtcfAdvancementApi.fireNear(server, pocket, 16.0, "piston_pack",
                    BtcfAdvancementApi.facts("block", String.valueOf(ForgeRegistries.BLOCKS.getKey(out.get()))));
        }
        return true;
    }
}
