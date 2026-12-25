package io.github.neworangecatfish.btcf.flora;

import io.github.neworangecatfish.btcf.registry.BtcfBlocks;

/** Plants and ladders: saplings and the flaming ladder get their classes through the override hooks. Call once from the mod constructor. */
public final class FloraSetup {
    private FloraSetup() {}

    public static void init() {
        BtcfBlocks.overrideFactory("oak_sapling", p -> new BtcfSaplingBlock(p, BtcfTreeGrower.oak()));
        BtcfBlocks.overrideFactory("spruce_sapling", p -> new BtcfSaplingBlock(p, BtcfTreeGrower.spruce()));
        BtcfBlocks.overrideFactory("birch_sapling", p -> new BtcfSaplingBlock(p, BtcfTreeGrower.birch()));
        BtcfBlocks.overrideFactory("jungle_sapling", p -> new BtcfSaplingBlock(p, BtcfTreeGrower.jungle()));
        // sand and gravel slabs fall like sand (BTW FallingSlabBlock); two of them join into a double slab
        BtcfBlocks.overrideFactory("sand_slab", io.github.neworangecatfish.btcf.block.FallingSlabBlock::new);
        BtcfBlocks.overrideFactory("gravel_slab", io.github.neworangecatfish.btcf.block.FallingSlabBlock::new);
        BtcfBlocks.overrideFactory("sand_and_gravel_slab", io.github.neworangecatfish.btcf.block.FallingSlabBlock::new);
        BtcfBlocks.overrideFactory("blood_wood_log", BloodWoodLogBlock::new);
        BtcfBlocks.overrideFactory("blood_wood_sapling", BloodWoodSaplingBlock::new);
        BtcfBlocks.overrideFactory("loose_sparse_grass", LooseSparseGrassBlock::new);
        BtcfBlocks.overrideFactory("sparse_mycelium", SparseMyceliumBlock::new);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new io.github.neworangecatfish.btcf.misc.BedrockSpawnEvents());
        io.github.neworangecatfish.btcf.infested.InfestedSetup.init();
        io.github.neworangecatfish.btcf.lava.LavaSetup.init();
        BtcfBlocks.overrideFactory("flaming_ladder", FlamingLadderBlock::new);
        BtcfBlocks.overrideFactory("infinite_burning_torch", io.github.neworangecatfish.btcf.torch.InfiniteTorchBlock.Standing::new);
        BtcfBlocks.overrideWallFactory("infinite_burning_torch", io.github.neworangecatfish.btcf.torch.InfiniteTorchBlock.Wall::new);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new io.github.neworangecatfish.btcf.torch.TorchEvents());
        BtcfBlocks.overrideFactory("finite_burning_torch", io.github.neworangecatfish.btcf.torch.FiniteTorchBlock::new);
        BtcfBlocks.overrideWallFactory("finite_burning_torch", io.github.neworangecatfish.btcf.torch.FiniteWallTorchBlock::new);
    }
}
