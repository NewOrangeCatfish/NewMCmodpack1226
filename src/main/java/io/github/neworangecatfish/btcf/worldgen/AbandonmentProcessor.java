package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraftforge.common.Tags;

/**
 * What BTW leaves out of a village near the spawn (CE 3.1.1, the village pieces). Partly abandoned: no glass, no loot chest,
 * wheat instead of the second crop. Abandoned: no doors, torches or water either, bare loose dirt fields, and one piece in
 * twenty keeps its villager. Whoever is left is a zombie villager. BTW's pieces are built in code and 1.20's from templates,
 * so this runs over every template block and entity instead. It is added only while such a village is being placed.
 */
public final class AbandonmentProcessor extends StructureProcessor {
    /** BTW: {@code world.rand.nextInt(20) != 0} skips a piece's villagers in an abandoned village. */
    public static final int VILLAGER_SURVIVAL = 20;

    private final int level;
    private final boolean farm;

    public AbandonmentProcessor(int level, boolean farm) {
        this.level = level;
        this.farm = farm;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader world, BlockPos offset, BlockPos pos,
            StructureTemplate.StructureBlockInfo raw, StructureTemplate.StructureBlockInfo info, StructurePlaceSettings settings) {
        BlockState state = info.state();
        BlockState now = change(state);
        return now == state ? info : new StructureTemplate.StructureBlockInfo(info.pos(), now, null);
    }

    public BlockState change(BlockState state) {
        Block block = state.getBlock();
        boolean abandoned = level >= Abandonment.ABANDONED;
        if (state.is(Tags.Blocks.GLASS_PANES) || state.is(Tags.Blocks.GLASS)
                || block instanceof ChestBlock || block instanceof BarrelBlock) {
            return Blocks.AIR.defaultBlockState();
        }
        if (abandoned) {
            if (block instanceof DoorBlock || block instanceof TorchBlock || block instanceof LanternBlock
                    || block instanceof CropBlock || block instanceof StemBlock || farm && state.is(Blocks.WATER)) {
                return Blocks.AIR.defaultBlockState();
            }
            if (block instanceof FarmBlock) {
                return BtcfBlocks.get("loose_dirt").defaultBlockState();
            }
        } else if (block instanceof CropBlock crop && (block == Blocks.CARROTS || block == Blocks.POTATOES || block == Blocks.BEETROOTS)) {
            return ((CropBlock) Blocks.WHEAT).getStateForAge(crop.getAge(state) * 7 / crop.getMaxAge());
        }
        return state;
    }

    @Override
    public StructureTemplate.StructureEntityInfo processEntity(LevelReader world, BlockPos seedPos,
            StructureTemplate.StructureEntityInfo raw, StructureTemplate.StructureEntityInfo info,
            StructurePlaceSettings settings, StructureTemplate template) {
        String id = info.nbt.getString("id");
        if (id.equals(key(EntityType.IRON_GOLEM))) return null;
        if (!id.equals(key(EntityType.VILLAGER))) return info;
        if (level >= Abandonment.ABANDONED
                && RandomSource.create(Mth.getSeed(info.blockPos)).nextInt(VILLAGER_SURVIVAL) != 0) {
            return null;
        }
        CompoundTag nbt = info.nbt.copy();
        nbt.putString("id", key(EntityType.ZOMBIE_VILLAGER));
        nbt.putBoolean("PersistenceRequired", true);
        return new StructureTemplate.StructureEntityInfo(info.pos, info.blockPos, nbt);
    }

    private static String key(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return StructureProcessorType.NOP; // never saved: the processor is added to a placement, not to a pool
    }
}
