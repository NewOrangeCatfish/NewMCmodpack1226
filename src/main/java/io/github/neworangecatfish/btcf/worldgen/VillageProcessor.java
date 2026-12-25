package io.github.neworangecatfish.btcf.worldgen;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import io.github.neworangecatfish.btcf.villager.VillageZombies;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AttachedStemBlock;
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
 * What BTW's village pieces do differently (CE 3.1.1). In every village about one farm plot in four is planted and the rest is
 * loose dirt, the inhabitants are zombie villagers (see {@link VillageZombies}) and there is no iron golem. Near the spawn (see
 * {@link Abandonment}) a partly abandoned one also has no glass or loot chest and only wheat, and an abandoned one no doors,
 * torches, water or crops, and one piece in twenty keeps its inhabitant. BTW's pieces are built in code and 1.20's from
 * templates, so this runs over every template block and entity instead. It is added only while a village is being placed.
 */
public final class VillageProcessor extends StructureProcessor {
    /** BTW: {@code world.rand.nextInt(20) != 0} skips a piece's villagers in an abandoned village. */
    public static final int VILLAGER_SURVIVAL = 20;
    /** BTW: {@code forkedRandom.nextInt(4) == 0} plants a plot. */
    public static final int PLANTED_PLOT = 4;

    private final int level;
    private final boolean farm;
    private final long seed;

    public VillageProcessor(int level, boolean farm, long seed) {
        this.level = level;
        this.farm = farm;
        this.seed = seed;
    }

    @Override
    public StructureTemplate.StructureBlockInfo processBlock(LevelReader world, BlockPos offset, BlockPos pos,
            StructureTemplate.StructureBlockInfo raw, StructureTemplate.StructureBlockInfo info, StructurePlaceSettings settings) {
        BlockState state = info.state();
        BlockState now = change(state, info.pos());
        return now == state ? info : new StructureTemplate.StructureBlockInfo(info.pos(), now, null);
    }

    public BlockState change(BlockState state, BlockPos at) {
        Block block = state.getBlock();
        boolean partly = level >= Abandonment.PARTLY_ABANDONED;
        boolean abandoned = level >= Abandonment.ABANDONED;
        if (partly && (state.is(Tags.Blocks.GLASS_PANES) || state.is(Tags.Blocks.GLASS)
                || block instanceof ChestBlock || block instanceof BarrelBlock)) {
            return Blocks.AIR.defaultBlockState();
        }
        if (abandoned && (block instanceof DoorBlock || block instanceof TorchBlock || block instanceof LanternBlock
                || farm && state.is(Blocks.WATER))) {
            return Blocks.AIR.defaultBlockState();
        }
        boolean crop = block instanceof CropBlock || block instanceof StemBlock || block instanceof AttachedStemBlock;
        if (!crop && !(block instanceof FarmBlock)) return state;
        // The soil and what grows on it share a column, so they get the same draw.
        RandomSource plot = RandomSource.create(Mth.getSeed(at.getX(), 0, at.getZ()) ^ seed);
        if (abandoned || plot.nextInt(PLANTED_PLOT) != 0) {
            return crop ? Blocks.AIR.defaultBlockState() : BtcfBlocks.get("loose_dirt").defaultBlockState();
        }
        if (!(block instanceof CropBlock grown)) return state;
        // BTW: nextInt(2, 5) + 3 into the block data, of which the low three bits are the growth: 5, 6, 7 or 0.
        int growth = (5 + plot.nextInt(4)) & 7;
        if (partly && (block == Blocks.CARROTS || block == Blocks.POTATOES || block == Blocks.BEETROOTS)) {
            grown = (CropBlock) Blocks.WHEAT;
        }
        return grown.getStateForAge(growth * grown.getMaxAge() / 7);
    }

    @Override
    public StructureTemplate.StructureEntityInfo processEntity(LevelReader world, BlockPos seedPos,
            StructureTemplate.StructureEntityInfo raw, StructureTemplate.StructureEntityInfo info,
            StructurePlaceSettings settings, StructureTemplate template) {
        String id = info.nbt.getString("id");
        // golems would kill the inhabitants; BTW's villages are built without one
        if (id.equals(key(EntityType.IRON_GOLEM))) return null;
        boolean villager = id.equals(key(EntityType.VILLAGER));
        if (!villager && !id.equals(key(EntityType.ZOMBIE_VILLAGER))) return info;
        RandomSource draw = RandomSource.create(Mth.getSeed(info.blockPos) ^ seed);
        if (level >= Abandonment.ABANDONED && draw.nextInt(VILLAGER_SURVIVAL) != 0) {
            return null;
        }
        CompoundTag nbt = info.nbt.copy();
        nbt.putString("id", key(EntityType.ZOMBIE_VILLAGER));
        nbt.putBoolean("PersistenceRequired", true);
        // BTW gives each the profession of its building; 1.20's villager pieces do not know theirs, so it is drawn
        CompoundTag job = nbt.getCompound("VillagerData");
        String profession = job.getString("profession");
        if (profession.isEmpty() || profession.equals("minecraft:none")) {
            String[] all = BtcfVillagers.PROFESSIONS;
            job.putString("profession", BtcfInfo.MOD_ID + ":" + all[draw.nextInt(all.length)]);
            job.putInt("level", 1);
            if (!job.contains("type")) job.putString("type", "minecraft:plains");
            nbt.put("VillagerData", job);
        }
        VillageZombies.markAtHome(nbt, info.blockPos);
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
