package io.github.neworangecatfish.btcf.mob.ai;

import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.mob.AnimalSpecies;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What an animal can graze on, from BTW CE: grass (turns to dirt), flowers (any animal), gourds (pumpkins, melons: pigs only) and
 * mycelium (cows and mooshrooms: a cow that eats it becomes a mooshroom). Grass and mycelium slabs are eaten like the full
 * blocks; sparse loose grass and sparse mycelium only by a starving animal. BTW's dense and sparse grass stages have no 1.20.1
 * block, so grass goes straight to dirt.
 */
public final class Grazing {
    private Grazing() {}

    /** The block an animal standing at {@code feet} would eat, or null. */
    public static BlockPos target(Animal animal, AnimalSpecies species, BlockPos feet) {
        Level level = animal.level();
        BlockState at = level.getBlockState(feet);
        if (at.is(BlockTags.FLOWERS) || (species == AnimalSpecies.PIG && isGourd(at)) || isGrazableCrop(at)
                || grazedInto(animal, at) != null) { // an animal standing on a bottom slab has its feet inside it
            return feet;
        }
        BlockPos below = feet.below();
        BlockState b = level.getBlockState(below);
        if (b.is(Blocks.GRASS_BLOCK)) {
            return below;
        }
        if (b.is(Blocks.MYCELIUM) && animal instanceof net.minecraft.world.entity.animal.Cow) {
            return below;
        }
        if (grazedInto(animal, b) != null) {
            return below;
        }
        return null;
    }

    /** What a bite leaves of BTW's grass slabs and sparse soils, or null when this animal does not eat the block. */
    private static Block grazedInto(Animal animal, BlockState s) {
        boolean cow = animal instanceof net.minecraft.world.entity.animal.Cow;
        boolean starving = AnimalEvents.cap(animal).map(c -> c.hunger.isStarving()).orElse(false);
        if (s.is(BtcfBlocks.get("grass_slab"))) return BtcfBlocks.get("dirt_slab");
        if (cow && s.is(BtcfBlocks.get("mycelium_slab"))) return BtcfBlocks.get("dirt_slab");
        if (starving && s.is(BtcfBlocks.get("loose_sparse_grass"))) return BtcfBlocks.get("loose_dirt");
        if (starving && s.is(BtcfBlocks.get("loose_sparse_grass_slab"))) return BtcfBlocks.get("loose_dirt_slab");
        if (starving && cow && s.is(BtcfBlocks.get("sparse_mycelium"))) return Blocks.DIRT;
        return null;
    }

    private static boolean isMycelium(BlockState s) {
        return s.is(Blocks.MYCELIUM) || s.is(BtcfBlocks.get("mycelium_slab")) || s.is(BtcfBlocks.get("sparse_mycelium"));
    }

    /** BTW CropsBlock.canBeGrazedOn: animals eat crops and weeds (not the wheat top block, it goes with the wheat below). */
    public static boolean isGrazableCrop(BlockState s) {
        return s.getBlock() instanceof io.github.neworangecatfish.btcf.farm.BtcfCropBlock c
                && c.kind() != io.github.neworangecatfish.btcf.farm.BtcfCropBlock.Kind.WHEAT_TOP;
    }

    public static boolean isGourd(BlockState s) {
        return s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON) || s.is(Blocks.CARVED_PUMPKIN) || s.is(Blocks.JACK_O_LANTERN);
    }

    /** Eats the block: grass and mycelium become dirt, flowers and gourds are removed. */
    public static void consume(Animal animal, BlockPos pos) {
        Level level = animal.level();
        BlockState s = level.getBlockState(pos);
        level.levelEvent(2001, pos, Block.getId(s));
        if (isGrazableCrop(s)) {
            level.destroyBlock(pos, true); // drops as when broken (only a grown crop gives anything), re-tilling rule applies
        } else if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MYCELIUM) || grazedInto(animal, s) != null) {
            Block into = grazedInto(animal, s);
            level.setBlock(pos, (into == null ? Blocks.DIRT : into).withPropertiesOf(s), 2);
            if (isMycelium(s) && animal instanceof net.minecraft.world.entity.animal.Cow cow
                    && !(animal instanceof net.minecraft.world.entity.animal.MushroomCow)) {
                convertToMooshroom(cow);
            }
        } else {
            level.removeBlock(pos, false);
        }
    }

    /** BTW CowEntity.convertToMooshroom: a cow that grazes mycelium turns into a mooshroom (health, age and name kept). */
    public static void convertToMooshroom(net.minecraft.world.entity.animal.Cow cow) {
        if (cow.level() instanceof net.minecraft.server.level.ServerLevel level && cow.isAlive()) {
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.COW_TO_MOOSHROOM, cow.getX(), cow.getY() + 1.0, cow.getZ(), cow.isBaby() ? 1 : 0);
            cow.convertTo(net.minecraft.world.entity.EntityType.MOOSHROOM, true);
        }
    }
}
