package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** BTW sugar cane: roots at the bottom, cane planted only on roots or cane, natural cane has roots. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ParityCaneGameTests {
    private static final BlockPos SAND = new BlockPos(3, 2, 3);

    /** Sand with one water source diagonal to it, everything around in stone so the water stays put. */
    private static void bed(GameTestHelper h) {
        for (int x = 1; x <= 5; x++) for (int z = 1; z <= 5; z++) {
            h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            h.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
        }
        h.setBlock(SAND, Blocks.SAND);
        h.setBlock(SAND.offset(1, 0, 1), Blocks.WATER);
    }

    private static void tick(GameTestHelper h, BlockPos rel, int times) {
        ServerLevel level = h.getLevel();
        BlockPos at = h.absolutePos(rel);
        RandomSource random = RandomSource.create(1);
        for (int i = 0; i < times; i++) level.getBlockState(at).randomTick(level, at, random);
    }

    @GameTest(template = "arena", batch = "paritycane")
    public static void rootsGrowTwoCaneAndNoMore(GameTestHelper h) {
        bed(h);
        BlockPos roots = SAND.above();
        h.setBlock(roots, BtcfBlocks.get("sugar_cane_roots_block"));
        tick(h, roots, 16);
        h.assertBlockPresent(Blocks.SUGAR_CANE, roots.above());
        tick(h, roots.above(), 40);
        h.assertBlockPresent(Blocks.SUGAR_CANE, roots.above(2));
        tick(h, roots.above(2), 40);
        h.assertBlockNotPresent(Blocks.SUGAR_CANE, roots.above(3));
        h.assertBlockPresent(BtcfBlocks.get("sugar_cane_roots_block"), roots);
        h.succeed();
    }

    @GameTest(template = "arena", batch = "paritycaneplace")
    public static void caneIsPlantedOnRootsOnly(GameTestHelper h) {
        bed(h);
        h.setBlock(SAND.offset(1, 0, 0), Blocks.WATER); // orthogonal too, so vanilla itself would allow the cane
        ServerPlayer p = ParityWorldGameTests.survivalPlayer(h);
        use(h, p, new ItemStack(Items.SUGAR_CANE, 4), SAND);
        h.assertBlockNotPresent(Blocks.SUGAR_CANE, SAND.above());
        h.assertTrue(p.getMainHandItem().getCount() == 4, "the refused cane stays in hand: " + p.getMainHandItem());
        use(h, p, new ItemStack(BtcfItems.get("sugar_cane_roots")), SAND);
        h.assertBlockPresent(BtcfBlocks.get("sugar_cane_roots_block"), SAND.above());
        use(h, p, new ItemStack(Items.SUGAR_CANE, 4), SAND.above());
        h.assertBlockPresent(Blocks.SUGAR_CANE, SAND.above(2));
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static void use(GameTestHelper h, ServerPlayer p, ItemStack stack, BlockPos onTopOf) {
        BlockPos abs = h.absolutePos(onTopOf);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
        p.gameMode.useItemOn(p, h.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    @GameTest(template = "arena", batch = "paritycanedrops")
    public static void theBaseOfWildCaneWithoutRootsGivesRoots(GameTestHelper h) {
        bed(h);
        h.setBlock(SAND.offset(1, 0, 0), Blocks.WATER);
        h.setBlock(SAND.above(), Blocks.SUGAR_CANE);
        h.setBlock(SAND.above(2), Blocks.SUGAR_CANE);
        ServerLevel level = h.getLevel();
        List<ItemStack> base = Block.getDrops(h.getBlockState(SAND.above()), level, h.absolutePos(SAND.above()), null);
        h.assertTrue(base.size() == 1 && base.get(0).is(BtcfItems.get("sugar_cane_roots")), "base on sand: " + base);
        List<ItemStack> upper = Block.getDrops(h.getBlockState(SAND.above(2)), level, h.absolutePos(SAND.above(2)), null);
        h.assertTrue(upper.size() == 1 && upper.get(0).is(Items.SUGAR_CANE), "upper cane: " + upper);
        h.succeed();
    }

    @GameTest(template = "arena", batch = "paritycanegen")
    public static void naturalCaneGrowsFromRoots(GameTestHelper h) {
        for (int x = 0; x <= 8; x++) for (int z = 0; z <= 8; z++) {
            h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            h.setBlock(new BlockPos(x, 2, z), (x + z) % 2 == 0 ? Blocks.WATER : Blocks.SAND);
        }
        ServerLevel level = h.getLevel();
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(
                ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation("minecraft", "patch_sugar_cane")));
        RandomSource random = RandomSource.create(7);
        for (int i = 0; i < 40; i++) {
            feature.place(level, level.getChunkSource().getGenerator(), random, h.absolutePos(new BlockPos(4, 3, 4)));
        }
        int plants = 0;
        for (int x = 0; x <= 8; x++) for (int z = 0; z <= 8; z++) {
            BlockPos base = new BlockPos(x, 3, z);
            if (h.getBlockState(base).isAir()) continue;
            h.assertTrue(h.getBlockState(base).is(BtcfBlocks.get("sugar_cane_roots_block")), "bottom is " + h.getBlockState(base));
            h.assertTrue(!h.getBlockState(base.above(4)).is(Blocks.SUGAR_CANE), "at most three cane on the roots");
            h.assertTrue(h.getBlockState(base.above()).is(Blocks.SUGAR_CANE), "cane on the roots");
            plants++;
        }
        h.assertTrue(plants > 0, "nothing generated");
        h.succeed();
    }

    private static boolean generates(GameTestHelper h, String biome, String placed) {
        var b = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME)
                .getOrThrow(ResourceKey.create(Registries.BIOME, new ResourceLocation("minecraft", biome)));
        return b.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                .anyMatch(f -> f.unwrapKey().map(k -> k.location().getPath().equals(placed)).orElse(false));
    }

    @GameTest(template = "arena", batch = "paritycanebiomes")
    public static void caneInSwampsAndJunglesPumpkinsInPlains(GameTestHelper h) {
        h.assertTrue(generates(h, "swamp", "patch_sugar_cane_swamp") && generates(h, "jungle", "patch_sugar_cane"), "swamp and jungle grow cane");
        h.assertTrue(!generates(h, "plains", "patch_sugar_cane") && !generates(h, "desert", "patch_sugar_cane_desert")
                && !generates(h, "river", "patch_sugar_cane"), "no cane elsewhere");
        h.assertTrue(generates(h, "plains", "patch_pumpkin"), "pumpkins in the plains");
        h.assertTrue(!generates(h, "forest", "patch_pumpkin") && !generates(h, "swamp", "patch_pumpkin"), "no pumpkins elsewhere");
        h.succeed();
    }

    @GameTest(template = "arena", batch = "parityfarmland")
    public static void farmlandWithNothingUnderItTurnsToLooseDirt(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 3, 3);
        h.setBlock(at.below(), Blocks.STONE);
        h.setBlock(at, BtcfBlocks.get("farmland"));
        h.assertBlockPresent(BtcfBlocks.get("farmland"), at);
        h.setBlock(at.below(), Blocks.AIR);
        h.assertBlockNotPresent(BtcfBlocks.get("farmland"), at);
        h.succeed();
    }

    @GameTest(template = "arena", batch = "paritytill")
    public static void hoeingBreaksGrassUpFirstAndShakesOutHempSeeds(GameTestHelper h) {
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at.below(), Blocks.STONE);
        ServerPlayer p = ParityWorldGameTests.survivalPlayer(h);
        AABB box = new AABB(h.absolutePos(at)).inflate(4);
        for (int i = 0; i < 100; i++) {
            h.setBlock(at, Blocks.GRASS_BLOCK);
            use(h, p, new ItemStack(Items.IRON_HOE), at);
            h.assertBlockPresent(BtcfBlocks.get("loose_dirt"), at);
        }
        int seeds = h.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream()
                .filter(e -> e.getItem().is(BtcfItems.get("hemp_seeds"))).mapToInt(e -> e.getItem().getCount()).sum()
                + p.getInventory().countItem(BtcfItems.get("hemp_seeds"));
        h.assertTrue(seeds > 0 && seeds < 40, "hemp seeds from 100 grass blocks: " + seeds);
        h.getLevel().getEntitiesOfClass(ItemEntity.class, box).forEach(ItemEntity::discard);
        use(h, p, new ItemStack(Items.IRON_HOE), at);
        h.assertBlockPresent(BtcfBlocks.get("farmland"), at);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
