package io.github.neworangecatfish.btcf.gametest;

import static io.github.neworangecatfish.btcf.gametest.PathPlayers.expect;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.join;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.succeed;
import static io.github.neworangecatfish.btcf.gametest.PathPlayers.unlock;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.soul.Possession;
import io.github.neworangecatfish.btcf.endgame.soul.PossessionBehaviours;
import io.github.neworangecatfish.btcf.endgame.soul.UrnEntity;
import io.github.neworangecatfish.btcf.machine.MachineRegistry;
import io.github.neworangecatfish.btcf.machine.block.BlockDispenserBlock;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The possession achievements, earned through the game: soul urns on animals, a possessed animal dying, bursting,
 * breeding, falling, being leashed or eaten by a block dispenser. Every test has its own batch.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class PossessionPathGameTests {
    private static final BlockPos STAND = new BlockPos(1, 2, 1);

    private static void urn(GameTestHelper h, ServerPlayer p, Mob target) {
        new UrnEntity(h.getLevel(), p).onHit(new EntityHitResult(target));
    }

    private static void fully(Mob m) {
        m.getPersistentData().putBoolean(Possession.TAG, true);
        m.getPersistentData().putInt(Possession.LEVEL_TAG, 2);
    }

    /** Removes without a death, so no soul moves on and nothing is left for a later test. */
    private static void gone(GameTestHelper h) {
        AABB box = new AABB(h.absolutePos(new BlockPos(3, 2, 3))).inflate(24, 40, 24);
        h.getLevel().getEntitiesOfClass(Entity.class, box, e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
    }

    @GameTest(template = "arena", batch = "possess_species")
    public static void achievementPossessingEachAnimalWithAnUrn(GameTestHelper h) {
        ServerPlayer p = join(h, STAND);
        String any = "btcf:extras/possess_entity";
        unlock(h, p, any);
        record Case(EntityType<? extends Mob> type, String advancement) {}
        for (Case c : new Case[]{new Case(EntityType.CHICKEN, "possess_chicken"), new Case(EntityType.COW, "possess_cow"),
                new Case(EntityType.HORSE, "possess_horse"), new Case(EntityType.PIG, "possess_pig"),
                new Case(EntityType.SHEEP, "possess_sheep"), new Case(BtcfVillagers.VILLAGER.get(), "possess_villager"),
                new Case(EntityType.WOLF, "possess_wolf")}) {
            Mob m = h.spawnWithNoFreeWill(c.type(), new BlockPos(3, 2, 3));
            String id = "btcf:extras/" + c.advancement();
            urn(h, p, m);
            h.assertTrue(Possession.isPossessed(m), c.advancement() + ": the urn possessed " + m);
            expect(h, p, any);
            expect(h, p, id);
            m.discard();
        }
        succeed(h, p);
    }

    /** The host dies and the soul moves on: "Host Hopping". */
    @GameTest(template = "arena", batch = "possess_death")
    public static void achievementSoulMovesOnWhenTheHostDies(GameTestHelper h) {
        gone(h);
        ServerPlayer p = join(h, STAND);
        String id = "btcf:extras/possess_entity_with_death";
        unlock(h, p, id);
        Cow host = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 3));
        Cow next = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 2, 3));
        fully(host);
        host.hurt(h.getLevel().damageSources().generic(), 1000.0F);
        h.assertTrue(Possession.isPossessed(next), "the soul moved to the other cow");
        expect(h, p, id);
        gone(h);
        succeed(h, p);
    }

    @GameTest(template = "arena", batch = "possess_chicken_burst", timeoutTicks = 100)
    public static void achievementPossessedChickenBursts(GameTestHelper h) {
        gone(h);
        ServerPlayer p = join(h, STAND);
        String id = "btcf:extras/possessed_chicken_explodes";
        Mob chicken = h.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(3, 2, 3));
        PathPlayers.award(p, "btcf:extras/possess_entity");
        urn(h, p, chicken);
        chicken.getPersistentData().putInt(Possession.TIMER_TAG, 2);
        h.runAfterDelay(20, () -> {
            h.assertTrue(chicken.isRemoved(), "the chicken burst");
            expect(h, p, id);
            gone(h);
            succeed(h, p);
        });
    }

    @GameTest(template = "arena", batch = "possess_cow_birth")
    public static void achievementPossessedCowGivesAMutantBirth(GameTestHelper h) {
        gone(h);
        ServerPlayer p = join(h, STAND);
        String id = "btcf:extras/cow_mutant_birth";
        PathPlayers.award(p, "btcf:extras/possess_entity");
        PathPlayers.award(p, "btcf:extras/possess_cow");
        // 7 births in 8 are stillborn or mutant, half of those mutant: 64 tries miss with odds below one in a billion
        for (int i = 0; i < 64 && !PathPlayers.done(p, id); i++) {
            Cow mother = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 3));
            Cow father = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 4));
            fully(mother);
            mother.spawnChildFromBreeding(h.getLevel(), father); // what the breeding goal calls
            mother.discard();
            father.discard();
        }
        expect(h, p, id);
        gone(h);
        succeed(h, p);
    }

    /** The wolf bomb: a floating possessed sheep high above a free wolf shears itself and falls. */
    @GameTest(template = "arena", batch = "possess_dive", timeoutTicks = 600)
    public static void achievementSheepDiveBomb(GameTestHelper h) {
        gone(h);
        ServerPlayer p = join(h, STAND);
        String id = "btcf:extras/sheep_dive_bomb";
        PathPlayers.award(p, "btcf:extras/possess_entity");
        PathPlayers.award(p, "btcf:extras/possess_sheep");
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        Mob wolf = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(5, 2, 5));
        Sheep sheep = h.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(3, 2, 3));
        sheep.setPos(sheep.getX(), 120.0, sheep.getZ()); // BTW only drops the bomb above y 100
        fully(sheep);
        h.succeedWhen(() -> {
            h.assertTrue(sheep.isDeadOrDying() || sheep.isRemoved(), "the sheep has not hit the ground, at " + sheep.position()
                    + " sheared " + sheep.isSheared());
            expect(h, p, id);
            wolf.discard();
            gone(h);
            PathPlayers.leave(p);
        });
    }

    @GameTest(template = "arena", batch = "possess_lead")
    public static void achievementLeashingAFloatingSheep(GameTestHelper h) {
        gone(h);
        ServerPlayer p = join(h, STAND);
        String id = "btcf:extras/lead_possessed_sheep";
        PathPlayers.award(p, "btcf:extras/possess_entity");
        unlock(h, p, id);
        Sheep sheep = h.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(2, 2, 2));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
        p.interactOn(sheep, InteractionHand.MAIN_HAND);
        h.assertTrue(!PathPlayers.done(p, id), "an ordinary sheep does not count");
        sheep.dropLeash(true, false);
        fully(sheep);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
        p.interactOn(sheep, InteractionHand.MAIN_HAND);
        h.assertTrue(sheep.getLeashHolder() == p, "the sheep is on the lead");
        expect(h, p, id);
        gone(h);
        succeed(h, p);
    }

    /** A block dispenser facing the animal, pulsed by redstone, then the check. */
    private static void dispenserEats(GameTestHelper h, ServerPlayer p, Mob meal, Runnable check) {
        BlockPos dispenser = new BlockPos(2, 2, 3);
        BlockPos power = new BlockPos(2, 2, 2);
        h.setBlock(dispenser, MachineRegistry.BLOCK_DISPENSER.get().defaultBlockState().setValue(BlockDispenserBlock.FACING, Direction.EAST));
        Vec3 at = h.absoluteVec(new Vec3(3.5, 2.3, 3.5)); // a little above the floor of the cell: floating
        meal.moveTo(at.x, at.y, at.z, 0, 0);
        meal.setNoAi(true);
        h.setBlock(power, Blocks.REDSTONE_BLOCK);
        h.startSequence()
                .thenWaitUntil(() -> h.assertBlockProperty(dispenser, BlockDispenserBlock.TRIGGERED, true))
                .thenExecute(() -> h.setBlock(power, Blocks.AIR))
                .thenWaitUntil(() -> h.assertBlockProperty(dispenser, BlockDispenserBlock.TRIGGERED, false))
                .thenExecute(() -> {
                    check.run();
                    gone(h);
                    PathPlayers.leave(p);
                })
                .thenSucceed();
    }

    @GameTest(template = "arena", batch = "possess_shear_dispenser", timeoutTicks = 200)
    public static void achievementDispenserShearsAFloatingSheep(GameTestHelper h) {
        gone(h);
        ServerPlayer p = join(h, STAND);
        String id = "btcf:extras/shear_possessed_sheep_with_block_dispenser";
        PathPlayers.award(p, "btcf:extras/possess_entity");
        unlock(h, p, id);
        Sheep sheep = h.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(3, 2, 3));
        fully(sheep);
        dispenserEats(h, p, sheep, () -> {
            h.assertTrue(sheep.isSheared(), "the sheep was sheared");
            expect(h, p, id);
        });
    }

    @GameTest(template = "arena", batch = "possess_companion", timeoutTicks = 200)
    public static void achievementDispenserMakesACompanionCube(GameTestHelper h) {
        gone(h);
        ServerPlayer p = join(h, STAND);
        String id = "btcf:automation/make_companion_cube";
        unlock(h, p, id);
        Mob wolf = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(3, 2, 3));
        dispenserEats(h, p, wolf, () -> {
            h.assertTrue(wolf.isRemoved(), "the wolf is gone");
            expect(h, p, id);
        });
    }

    /** A fully possessed wolf passes a soul to a squid: "Lovecraft Would Be Proud" / squid possession. */
    @GameTest(template = "arena", batch = "possess_squid", timeoutTicks = 100)
    public static void achievementWolfPossessesASquid(GameTestHelper h) {
        gone(h);
        ServerPlayer p = join(h, STAND);
        String id = "btcf:extras/possess_squid_with_wolf";
        PathPlayers.award(p, "btcf:extras/possess_entity");
        unlock(h, p, id);
        Mob wolf = h.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(2, 2, 2));
        Mob squid = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(4, 2, 4));
        fully(wolf);
        wolf.getPersistentData().putInt(PossessionBehaviours.ATTEMPT_TAG, 2);
        h.runAfterDelay(10, () -> {
            expect(h, p, id);
            h.assertTrue(squid.isAlive(), "the squid is still there");
            gone(h);
            succeed(h, p);
        });
    }
}
