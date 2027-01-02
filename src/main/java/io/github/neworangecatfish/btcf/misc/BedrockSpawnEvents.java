package io.github.neworangecatfish.btcf.misc;

import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;

/**
 * BTW canMobsSpawnOn: nothing spawns naturally on bedrock (vanilla bedrock stands in for BTW's), and no monster spawns on
 * pumpkins, melons, hay bales, thatch, mushroom caps or mycelium (tag {@code btcf:no_monster_spawns}).
 */
public final class BedrockSpawnEvents {
    public static final TagKey<Block> NO_MONSTER_SPAWNS =
            TagKey.create(Registries.BLOCK, new ResourceLocation(BtcfInfo.MOD_ID, "no_monster_spawns"));

    @SubscribeEvent
    public void onCheck(MobSpawnEvent.PositionCheck event) {
        var pos = net.minecraft.core.BlockPos.containing(event.getX(), event.getY() - 1.0E-3, event.getZ());
        var below = event.getLevel().getBlockState(pos);
        if (below.is(Blocks.BEDROCK)) event.setResult(Event.Result.DENY);
        // spawners and commands still work; animals are left alone, or mooshrooms would lose their mycelium
        if (below.is(NO_MONSTER_SPAWNS) && event.getEntity().getType().getCategory() == MobCategory.MONSTER
                && event.getSpawnType() != MobSpawnType.SPAWNER) {
            event.setResult(Event.Result.DENY);
        }
    }
}
