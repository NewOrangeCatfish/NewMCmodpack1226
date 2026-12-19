package io.github.neworangecatfish.btcf.endgame.pile;

import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;

/**
 * Soul sand pile (BTW SoulSandPileItem). Used in the overworld it points to the nearest hardcore spawn point of the world; in the
 * Nether it points to the nearest fortress within 128 chunks of search. Cooldown 120 ticks (BTW right click cooldown).
 */
public class SoulSandPileItem extends Item {
    public static final int COOLDOWN = 120;
    public static final int FORTRESS_SEARCH_CHUNKS = 128;

    public SoulSandPileItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(level instanceof ServerLevel sl)) return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        double tx = player.getX(), tz = player.getZ();
        boolean target = false;
        if (level.dimension() == Level.OVERWORLD) {
            BlockPos p = SpawnLocations.get(sl.getServer()).closest(player.getX(), player.getZ());
            if (p != null) {
                tx = p.getX();
                tz = p.getZ();
                target = true;
            }
        } else if (level.dimension() == Level.NETHER) {
            BlockPos f = findFortress(sl, player.blockPosition());
            if (f != null) {
                tx = f.getX();
                tz = f.getZ();
                target = true;
                if (player instanceof ServerPlayer sp) BtcfAdvancementApi.fire(sp, "locate_fortress_with_pile");
            }
        }
        SoulSandPileEntity e = new SoulSandPileEntity(level, player.getX(), player.getY() + 2.0 - 1.62, player.getZ());
        e.moveTowards(tx, tz);
        level.addFreshEntity(e);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }

    public static BlockPos findFortress(ServerLevel level, BlockPos from) {
        var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var holder = reg.getHolder(BuiltinStructures.FORTRESS);
        if (holder.isEmpty()) return null;
        var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder.get()), from, FORTRESS_SEARCH_CHUNKS, false);
        return found == null ? null : found.getFirst();
    }
}
