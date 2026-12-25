package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** The leftovers in a looted temple's chests (CE 3.1.1, the desert and jungle pyramid pieces). */
public final class LootedTemple {
    public static final ResourceLocation DESERT = new ResourceLocation(BtcfInfo.MOD_ID, "chests/looted_desert_temple");
    public static final ResourceLocation JUNGLE = new ResourceLocation(BtcfInfo.MOD_ID, "chests/looted_jungle_temple");

    private LootedTemple() {}

    /** BTW: {@code (2 + rand(5)) / 2} picks, so one to three. */
    public static int picks(RandomSource random) {
        return (2 + random.nextInt(5)) / 2;
    }

    /** Swaps the chest's own loot table for BTW's few picks from the looted list. */
    public static void refill(WorldGenLevel level, BlockPos pos, ResourceLocation table, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest)) return;
        chest.setLootTable(null, 0L);
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            chest.setItem(slot, ItemStack.EMPTY);
        }
        ServerLevel server = level.getLevel();
        LootTable loot = server.getServer().getLootData().getLootTable(table);
        LootParams params = new LootParams.Builder(server)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST);
        for (int i = picks(random); i > 0; i--) {
            for (ItemStack stack : loot.getRandomItems(params, random.nextLong())) {
                chest.setItem(random.nextInt(chest.getContainerSize()), stack);
            }
        }
    }
}
