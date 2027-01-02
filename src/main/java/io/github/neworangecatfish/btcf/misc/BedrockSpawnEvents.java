package io.github.neworangecatfish.btcf.misc;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.nightmare.MoonSpawns;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;

/**
 * BTW canMobsSpawnOn: nothing spawns naturally on bedrock (vanilla bedrock stands in for BTW's), and no monster spawns on
 * wood, wool or wicker, nor on pumpkins, melons, hay bales, thatch, mushroom caps or mycelium. Anything that sounds like
 * wood or wool under a note block counts (BTW's wood and wool materials), plus the tag {@code btcf:no_monster_spawns}.
 * A Blood Moon or eclipse still lets monsters appear anywhere (Nightmare Mode).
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
        if (refusesMonsters(below) && event.getEntity().getType().getCategory() == MobCategory.MONSTER
                && event.getSpawnType() != MobSpawnType.SPAWNER
                && !MoonSpawns.anySurface(below, event.getEntity().getType())) {
            event.setResult(Event.Result.DENY);
        }
    }

    public static boolean refusesMonsters(BlockState state) {
        NoteBlockInstrument sound = state.instrument();
        return sound == NoteBlockInstrument.BASS || sound == NoteBlockInstrument.GUITAR || state.is(NO_MONSTER_SPAWNS);
    }
}
