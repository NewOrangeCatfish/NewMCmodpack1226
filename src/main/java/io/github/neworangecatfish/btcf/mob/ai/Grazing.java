package io.github.neworangecatfish.btcf.mob.ai;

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
 * mycelium (cows and mooshrooms: a cow that eats it becomes a mooshroom). BTW's dense and sparse grass stages have no 1.20.1 block, so grass goes straight to dirt.
 */
public final class Grazing {
    private Grazing() {}

    /** The block an animal standing at {@code feet} would eat, or null. */
    public static BlockPos target(Animal animal, AnimalSpecies species, BlockPos feet) {
        Level level = animal.level();
        BlockState at = level.getBlockState(feet);
        if (at.is(BlockTags.FLOWERS) || (species == AnimalSpecies.PIG && isGourd(at)) || isGrazableCrop(at)) {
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
        return null;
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
        } else if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.MYCELIUM)) {
            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 2);
            if (s.is(Blocks.MYCELIUM) && animal instanceof net.minecraft.world.entity.animal.Cow cow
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
