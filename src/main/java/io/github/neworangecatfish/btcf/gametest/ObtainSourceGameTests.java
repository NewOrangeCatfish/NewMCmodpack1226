package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.AnimalEvents;
import io.github.neworangecatfish.btcf.registry.BtcfBlocks;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownEgg;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressPieces;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Sources the obtainability check found missing: the fortress soulforge, the raw egg and dung. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class ObtainSourceGameTests {
    private static final String BATCH = "obtainSources";

    @GameTest(template = "empty", batch = BATCH)
    public static void aFortressEntranceHoldsADormantSoulforge(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // the hall is 13 x 14 x 13: build it high above the test area and clear it again in the same tick
        BlockPos at = h.absolutePos(new BlockPos(0, 100, 0));
        BoundingBox box = new BoundingBox(at.getX(), at.getY(), at.getZ(), at.getX() + 12, at.getY() + 13, at.getZ() + 12);
        NetherFortressPieces.CastleEntrance hall =
                new NetherFortressPieces.CastleEntrance(0, level.random, box, Direction.SOUTH);
        hall.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.random, box,
                new ChunkPos(at), at);
        boolean forge = level.getBlockState(at.offset(5, 6, 6)).is(BtcfBlocks.get("dormand_soulforge"));
        boolean lava = level.getBlockState(at.offset(6, 5, 6)).is(Blocks.LAVA);
        for (BlockPos p : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        h.assertTrue(lava, "the lava well is where BTW's layout expects it");
        h.assertTrue(forge, "no dormant soulforge beside the lava well");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aBrokenThrownEggLeavesARawEgg(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos floor = new BlockPos(1, 0, 1);
        h.setBlock(floor, Blocks.STONE);
        Vec3 above = Vec3.atBottomCenterOf(h.absolutePos(floor.above(2)));
        // one in eight hatches, so all thirty hatching is practically impossible
        for (int i = 0; i < 30; i++) {
            level.addFreshEntity(new ThrownEgg(level, above.x, above.y, above.z));
        }
        AABB near = new AABB(h.absolutePos(floor)).inflate(3);
        h.succeedWhen(() -> {
            h.assertTrue(level.getEntitiesOfClass(ThrownEgg.class, near).isEmpty(), "eggs still falling");
            boolean raw = level.getEntitiesOfClass(ItemEntity.class, near).stream()
                    .anyMatch(e -> e.getItem().is(BtcfItems.get("raw_egg")));
            h.assertTrue(raw, "no raw egg was left");
            level.getEntitiesOfClass(Chicken.class, near).forEach(Entity::discard);
            level.getEntitiesOfClass(ItemEntity.class, near).forEach(Entity::discard);
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aWolfLeavesDungBehindIt(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 0, 1), Blocks.STONE);
        Wolf wolf = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(1, 1, 1));
        wolf.yBodyRot = 0.0F;
        h.assertTrue(AnimalEvents.dropDung(wolf), "nothing was in the way");
        h.assertItemEntityPresent(BtcfItems.get("dung"), new BlockPos(1, 1, 0), 1.5D);
        h.killAllEntitiesOfClass(ItemEntity.class);
        wolf.discard();
        h.succeed();
    }
}
