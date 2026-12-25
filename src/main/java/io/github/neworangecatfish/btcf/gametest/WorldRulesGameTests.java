package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.spawn.WorldProgressData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Playtest 2 world rules: leaves have no collision (arrows and mobs pass, the jungle spider walks on them), and lighting a
 * portal starts the hardmode. Each test has its own batch.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class WorldRulesGameTests {
    @GameTest(template = "empty", batch = "worldRulesLeaves")
    public static void leavesHaveNoCollisionExceptForTheJungleSpider(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState());
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(pos);
        BlockState leaves = level.getBlockState(abs);
        helper.assertTrue(leaves.getCollisionShape(level, abs, CollisionContext.empty()).isEmpty(), "no collision for no entity");
        helper.assertTrue(leaves.getCollisionShape(level, abs).isEmpty(), "no collision in the cached overload either");
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 4, 2));
        zombie.setNoAi(true);
        helper.assertTrue(leaves.getCollisionShape(level, abs, CollisionContext.of(zombie)).isEmpty(), "a zombie falls through");
        var spider = helper.spawn(BtcfMobs.JUNGLE_SPIDER.get(), new BlockPos(5, 4, 5));
        spider.setNoAi(true);
        helper.assertTrue(!leaves.getCollisionShape(level, abs, CollisionContext.of(spider)).isEmpty(), "the jungle spider stands on leaves");
        // an arrow's ray (block collider) goes through the leaves
        Vec3 from = Vec3.atCenterOf(abs.above(2));
        Vec3 to = Vec3.atCenterOf(abs.below());
        var hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, zombie));
        helper.assertTrue(hit.getType() == HitResult.Type.MISS || !hit.getBlockPos().equals(abs), "the ray did not stop at the leaves, hit " + hit.getType() + " " + hit.getBlockPos());
        // stone still collides
        helper.setBlock(pos, Blocks.STONE.defaultBlockState());
        helper.assertTrue(!level.getBlockState(abs).getCollisionShape(level, abs, CollisionContext.empty()).isEmpty(), "stone is unchanged");
        zombie.discard();
        spider.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "worldRulesPortal")
    public static void lightingAPortalStartsTheHardmode(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WorldProgressData w = WorldProgressData.get(level.getServer());
        boolean before = w.netherReached;
        long beforeAt = w.hardmodeAt;
        int beforeWarned = w.hardmodeWarned;
        w.netherReached = false;
        w.hardmodeAt = -1;
        try {
            // obsidian frame, 4 wide and 5 tall, opening 2 by 3 at x 1..2, y 2..4, z 2
            for (int x = 0; x <= 3; x++) {
                for (int y = 1; y <= 5; y++) {
                    boolean edge = x == 0 || x == 3 || y == 1 || y == 5;
                    helper.setBlock(new BlockPos(x, y, 2), edge ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
            helper.assertTrue(!w.netherReached, "not yet");
            level.setBlock(helper.absolutePos(new BlockPos(1, 2, 2)), Blocks.FIRE.defaultBlockState(), 3);
            // owner 2026-12-20: the lit portal starts a 3 day countdown, the hardmode itself comes later (HardmodeCountdown)
            int days = io.github.neworangecatfish.btcf.config.BtcfConfig.hardmodeWarningDays();
            helper.assertTrue(days == 0 ? w.netherReached : (!w.netherReached && w.hardmodeAt >= 0), "the portal fire started the hardmode countdown, days " + days);
            helper.assertTrue(level.getBlockState(helper.absolutePos(new BlockPos(1, 3, 2))).is(Blocks.NETHER_PORTAL), "the portal exists");
            for (int x = 0; x <= 3; x++) {
                for (int y = 1; y <= 5; y++) {
                    helper.setBlock(new BlockPos(x, y, 2), Blocks.AIR.defaultBlockState());
                }
            }
            helper.succeed();
        } finally {
            w.netherReached = before;
            w.hardmodeAt = beforeAt;
            w.hardmodeWarned = beforeWarned;
            w.setDirty();
        }
    }
}
