package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.mite.EarthKind;
import io.github.neworangecatfish.btcf.core.mite.MiteRules;
import io.github.neworangecatfish.btcf.mea.MeaMobs;
import io.github.neworangecatfish.btcf.mea.MeaSlimes;
import io.github.neworangecatfish.btcf.mite.AcidCube;
import io.github.neworangecatfish.btcf.mite.BoneLord;
import io.github.neworangecatfish.btcf.mite.EarthElemental;
import io.github.neworangecatfish.btcf.mite.MiteMobs;
import io.github.neworangecatfish.btcf.mite.PhaseSpider;
import io.github.neworangecatfish.btcf.mite.Unliving;
import io.github.neworangecatfish.btcf.mite.VampireBat;
import io.github.neworangecatfish.btcf.mite.WoodSpider;
import io.github.neworangecatfish.btcf.mob.MobRules;
import io.github.neworangecatfish.btcf.mob.ai.SkeletonMountGoal;
import io.github.neworangecatfish.btcf.nightmare.NightmareDrops;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Bugs found in the second look at the mobs after MITE (docs/threads/mite-bug-hunt.md). Each test failed before its fix. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MiteHuntGameTests {
    private static final BlockPos AT = new BlockPos(2, 2, 2);

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 6; x++) {
            for (int z = 0; z < 6; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    private static void darkBox(GameTestHelper h, BlockState floor, BlockState roof) {
        for (int x = 0; x < 7; x++) {
            for (int y = 1; y < 7; y++) {
                for (int z = 0; z < 7; z++) {
                    boolean shell = x == 0 || x == 6 || y == 1 || y == 6 || z == 0 || z == 6;
                    BlockState state = !shell ? Blocks.AIR.defaultBlockState()
                            : y == 1 ? floor : y == 6 ? roof : Blocks.STONE.defaultBlockState();
                    h.setBlock(new BlockPos(x, y, z), state);
                }
            }
        }
    }

    /**
     * Every check the natural spawner makes, not only the placement rule: the mob is also asked, and a monster refuses a
     * lit spot unless it says otherwise. Bone Lords of other tests are kept away by their own batch.
     */
    private static String naturalRefusal(GameTestHelper h, EntityType<? extends Mob> type, BlockPos abs) {
        ServerLevel level = h.getLevel();
        if (!SpawnPlacements.checkSpawnRules(type, level, MobSpawnType.NATURAL, abs, level.getRandom())) {
            return "placement rule (difficulty " + level.getDifficulty() + ", mite " + io.github.neworangecatfish.btcf.config.BtcfConfig.miteEnabled()
                    + ", biome " + level.getBiome(abs).unwrapKey().map(k -> k.location().getPath()).orElse("?") + ", fluid "
                    + level.getFluidState(abs).getType() + ", y " + abs.getY() + ", day time " + level.getDayTime() + ")";
        }
        Mob mob = type.create(level);
        mob.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0.0F, 0.0F);
        if (!level.noCollision(type.getAABB(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5))) {
            return "no room";
        }
        if (!mob.checkSpawnRules(level, MobSpawnType.NATURAL)) {
            return "the mob's own spawn rule";
        }
        if (!mob.checkSpawnObstruction(level)) {
            return "obstructed";
        }
        return null;
    }

    /** All the walking and flying ones pass every natural spawn check in a dark room deep down. */
    @GameTest(batch = "mitehunt_spawn", template = "empty", timeoutTicks = 400)
    public static void darkMobsPassEveryNaturalSpawnCheck(GameTestHelper h) {
        darkBox(h, Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState());
        BlockPos abs = h.absolutePos(new BlockPos(3, 2, 3));
        List<EntityType<? extends Mob>> dark = List.of(MiteMobs.GHOUL.get(), MiteMobs.WIGHT.get(), MiteMobs.REVENANT.get(),
                MiteMobs.SHADOW.get(), MiteMobs.INVISIBLE_STALKER.get(), MiteMobs.PHASE_SPIDER.get(), MiteMobs.VAMPIRE_BAT.get(),
                MiteMobs.GIANT_VAMPIRE_BAT.get(), MiteMobs.NIGHTWING.get(), MiteMobs.EARTH_ELEMENTAL.get(), MiteMobs.BONE_LORD.get(),
                MiteMobs.JELLY.get(), MiteMobs.BLOB.get(), MiteMobs.OOZE.get(), MiteMobs.PUDDING.get(), MiteMobs.HELLHOUND.get());
        h.startSequence().thenWaitUntil(() -> h.assertTrue(h.getLevel().getBrightness(LightLayer.SKY, abs) == 0
                && h.getLevel().getBrightness(LightLayer.BLOCK, abs) == 0, "waiting for the dark"))
                .thenExecute(() -> {
                    List<String> refused = new ArrayList<>();
                    for (EntityType<? extends Mob> type : dark) {
                        String why = naturalRefusal(h, type, abs);
                        if (why != null) {
                            refused.add(type.toShortString() + ": " + why);
                        }
                    }
                    h.assertTrue(refused.isEmpty(), "refused: " + refused);
                }).thenSucceed();
    }

    /** A fire elemental stands in lava, which is as light as it gets. It still has to pass the monster's own light test. */
    @GameTest(batch = "mitehunt_lava", template = "empty", timeoutTicks = 200)
    public static void fireElementalCanRiseFromLava(GameTestHelper h) {
        darkBox(h, Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState());
        for (int x = 1; x < 6; x++) {
            for (int z = 1; z < 6; z++) {
                h.setBlock(new BlockPos(x, 2, z), Blocks.LAVA);
            }
        }
        BlockPos abs = h.absolutePos(new BlockPos(3, 2, 3));
        h.startSequence().thenIdle(20).thenExecute(() -> {
            h.assertTrue(abs.getY() < 0, "below height 0: " + abs.getY());
            String why = naturalRefusal(h, MiteMobs.FIRE_ELEMENTAL.get(), abs);
            ServerLevel level = h.getLevel();
            h.assertTrue(why == null, "refused by " + why + ": difficulty " + level.getDifficulty() + ", mite.enabled "
                    + BtcfConfig.miteEnabled() + ", " + level.getBlockState(abs) + ", " + level.getBiome(abs).unwrapKey().map(
                    k -> k.location().toString()).orElse("?") + ", y " + abs.getY());
        }).thenSucceed();
    }

    /** "About by day in the shade of the trees": one layer of leaves lets a lot of light through and must not stop it. */
    @GameTest(batch = "mitehunt_woods", template = "empty", timeoutTicks = 400)
    public static void woodSpiderComesOutUnderLeaves(GameTestHelper h) {
        // a walled grove under one layer of leaves; the walls keep the light of the test's own beacon out
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                boolean wall = x == 0 || x == 6 || z == 0 || z == 6;
                h.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
                h.setBlock(new BlockPos(x, 2, z), wall ? Blocks.STONE : Blocks.AIR);
                h.setBlock(new BlockPos(x, 3, z), wall ? Blocks.STONE.defaultBlockState() : Blocks.OAK_LEAVES.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
            }
        }
        BlockPos abs = h.absolutePos(new BlockPos(3, 2, 3));
        // a clear noon: rain left over from an earlier test darkens the grove below the 13 where a monster refuses
        h.getLevel().setDayTime(6000L);
        h.getLevel().setWeatherParameters(6000, 0, false, false);
        h.getLevel().setRainLevel(0.0F);
        h.getLevel().setThunderLevel(0.0F);
        h.startSequence().thenIdle(40).thenWaitUntil(() -> h.assertTrue(h.getLevel().getMaxLocalRawBrightness(abs) > 12,
                "a light shade: " + h.getLevel().getMaxLocalRawBrightness(abs))).thenExecute(() -> {
            String why = naturalRefusal(h, MiteMobs.WOOD_SPIDER.get(), abs);
            h.assertTrue(why == null, "refused by " + why);
        }).thenSucceed();
    }

    /** From livestock a vampire bat takes one bite and leaves off. */
    @GameTest(batch = "mitehunt_bat", template = "empty", timeoutTicks = 2000)
    public static void vampireBatLeavesLivestockAfterOneBite(GameTestHelper h) {
        darkBox(h, Blocks.STONE.defaultBlockState(), Blocks.STONE.defaultBlockState());
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 3));
        VampireBat bat = h.spawn(MiteMobs.VAMPIRE_BAT.get(), new BlockPos(2, 3, 2));
        // noticing livestock is a slow random roll that can outlast the test; what is tested is what happens after the bite
        bat.setTarget(cow);
        float[] afterFirst = {-1.0F};
        h.startSequence().thenWaitUntil(() -> h.assertTrue(cow.getHealth() < cow.getMaxHealth(), "not bitten yet (difficulty "
                        + h.getLevel().getDifficulty() + ", bat gone " + bat.isRemoved() + " at " + bat.position() + " after " + bat.getTarget()
                        + ", cow gone " + cow.isRemoved() + ", players " + h.getLevel().players().stream().map(p -> p.position()).toList() + ")"))
                .thenExecute(() -> afterFirst[0] = cow.getHealth())
                .thenIdle(700)
                .thenExecute(() -> {
                    h.assertTrue(cow.getHealth() == afterFirst[0], "bitten again: " + cow.getHealth() + " after " + afterFirst[0]);
                    h.assertTrue(bat.getTarget() == null, "still after " + bat.getTarget());
                    bat.discard();
                    cow.discard();
                }).thenSucceed();
    }

    /** "No skeleton riders": BTW skeletons look for a spider to ride, and must pass these two by. */
    @GameTest(batch = "mitehunt_mount", template = "empty")
    public static void skeletonsDoNotRideMiteSpiders(GameTestHelper h) {
        floor(h);
        Skeleton skeleton = h.spawnWithNoFreeWill(EntityType.SKELETON, AT);
        WoodSpider wood = h.spawnWithNoFreeWill(MiteMobs.WOOD_SPIDER.get(), AT.east());
        PhaseSpider phase = h.spawnWithNoFreeWill(MiteMobs.PHASE_SPIDER.get(), AT.south());
        SkeletonMountGoal goal = new SkeletonMountGoal(skeleton, 1.0D);
        boolean old = MobRules.skeletonsSeekSpiderMounts();
        boolean wants = false;
        try {
            MobRules.setSkeletonsSeekSpiderMounts(true);
            for (int i = 0; i < 40; i++) {
                wants |= goal.canUse();
            }
        } finally {
            MobRules.setSkeletonsSeekSpiderMounts(old);
        }
        h.assertFalse(wants, "a skeleton wants to ride a mite spider");
        skeleton.discard();
        wood.discard();
        phase.discard();
        h.succeed();
    }

    /** The elemental breaks rock for the way through: it is no free quarry, and it cannot tear down obsidian. */
    @GameTest(batch = "mitehunt_dig", template = "empty")
    public static void earthElementalDigsNoLootAndNoObsidian(GameTestHelper h) {
        floor(h);
        EarthElemental rock = h.spawnWithNoFreeWill(MiteMobs.EARTH_ELEMENTAL.get(), AT);
        rock.setKind(EarthKind.OBSIDIAN);
        h.setBlock(AT.east(), Blocks.STONE);
        h.setBlock(AT.east().above(), Blocks.OBSIDIAN);
        Cow beyond = h.spawnWithNoFreeWill(EntityType.COW, AT.east(3));
        h.assertTrue(rock.digToward(beyond), "broke the stone");
        h.assertBlockPresent(Blocks.AIR, AT.east());
        h.assertBlockPresent(Blocks.OBSIDIAN, AT.east().above());
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(h.absolutePos(AT.east())).inflate(1.5));
        h.assertTrue(drops.isEmpty(), "dropped " + drops.stream().map(ItemEntity::getItem).toList());
        rock.discard();
        beyond.discard();
        h.succeed();
    }

    /** M.E.A.'s slime cores merge ordinary slimes into bigger ones. Acid cubes are neither cores nor food for them. */
    @GameTest(batch = "mitehunt_mea", template = "empty")
    public static void meaSlimeMergingLeavesAcidCubesAlone(GameTestHelper h) {
        floor(h);
        AcidCube jelly = h.spawnWithNoFreeWill(MiteMobs.JELLY.get(), AT);
        jelly.setSize(2, true);
        for (int i = 0; i < 100; i++) {
            MeaMobs.apply(jelly, 2);
        }
        h.assertFalse(MeaSlimes.isCore(jelly), "a jelly became a core");
        Slime slime = h.spawnWithNoFreeWill(EntityType.SLIME, AT.east());
        slime.setSize(2, true);
        h.assertTrue(MeaSlimes.callable(slime).isEmpty(), "a slime core calls " + MeaSlimes.callable(slime));
        jelly.discard();
        slime.discard();
        h.succeed();
    }

    /** "Drops: experience only": a mite spider gives no Blood Moon orbs, as the other mite mobs give none. */
    @GameTest(batch = "mitehunt_orbs", template = "empty")
    public static void miteSpidersGiveNoBloodOrbs(GameTestHelper h) {
        floor(h);
        WoodSpider wood = h.spawnWithNoFreeWill(MiteMobs.WOOD_SPIDER.get(), AT);
        PhaseSpider phase = h.spawnWithNoFreeWill(MiteMobs.PHASE_SPIDER.get(), AT.east(2));
        for (int i = 0; i < 40; i++) {
            h.assertTrue(NightmareDrops.bloodOrbCount(wood, h.getLevel().getRandom(), 3) == 0
                    && NightmareDrops.bloodOrbCount(phase, h.getLevel().getRandom(), 3) == 0, "blood orbs");
        }
        wood.discard();
        phase.discard();
        h.succeed();
    }

    /** The soulforged Battle Axe and Mattock count as soulforged steel, against spirits and against acid. */
    @GameTest(batch = "mitehunt_steel", template = "empty")
    public static void everySoulforgedToolHarmsTheUnlivingAndResistsAcid(GameTestHelper h) {
        floor(h);
        AcidCube pudding = h.spawnWithNoFreeWill(MiteMobs.PUDDING.get(), AT);
        List<String> wrong = new ArrayList<>();
        for (String name : List.of("steel_sword", "steel_axe", "steel_pickaxe", "steel_shovel", "steel_hoe", "battleaxe", "mattock")) {
            ItemStack stack = new ItemStack(BtcfItems.get(name));
            if (!Unliving.isBane(stack)) {
                wrong.add(name + " passes through");
            }
            if (pudding.eats(stack)) {
                wrong.add(name + " is eaten");
            }
        }
        h.assertTrue(wrong.isEmpty(), wrong.toString());
        pudding.discard();
        h.succeed();
    }

    /** Creative tools never wear; a survival player's do. */
    @GameTest(batch = "mitehunt_creative", template = "empty")
    public static void acidLeavesACreativeWeaponAlone(GameTestHelper h) {
        floor(h);
        AcidCube ooze = h.spawnWithNoFreeWill(MiteMobs.OOZE.get(), AT);
        ooze.setSize(4, true);
        Player player = h.makeMockPlayer();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        player.getAbilities().instabuild = true;
        ooze.hurt(h.getLevel().damageSources().playerAttack(player), 2.0F);
        h.assertTrue(sword.getDamageValue() == 0, "creative: " + sword.getDamageValue());
        player.getAbilities().instabuild = false;
        ooze.invulnerableTime = 0;
        ooze.hurt(h.getLevel().damageSources().playerAttack(player), 2.0F);
        h.assertTrue(sword.getDamageValue() == MiteRules.ACID_BLOW_WEAR, "survival: " + sword.getDamageValue());
        ooze.discard();
        h.succeed();
    }

    /** What has to survive a save and a load, for all eighteen. */
    @GameTest(batch = "mitehunt_save", template = "empty")
    public static void miteMobsSurviveSaveAndLoad(GameTestHelper h) {
        floor(h);
        ServerLevel level = h.getLevel();
        List<EntityType<?>> types = MiteMobs.ENTITIES.getEntries().stream().<EntityType<?>>map(e -> e.get()).toList();
        h.assertTrue(types.size() == 18, "types " + types.size());
        for (EntityType<?> type : types) {
            Mob mob = (Mob) type.create(level);
            mob.moveTo(h.absolutePos(AT), 0.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
            if (mob instanceof EarthElemental rock) {
                rock.setKind(EarthKind.CLAY);
            }
            if (mob instanceof Slime cube) {
                cube.setSize(4, true);
            }
            if (mob instanceof BoneLord lord) {
                lord.summon(level);
            }
            mob.setHealth(mob.getMaxHealth() - 1.0F);
            CompoundTag tag = new CompoundTag();
            h.assertTrue(mob.save(tag), "saves: " + type.toShortString());
            Entity loaded = EntityType.create(tag, level).orElse(null);
            h.assertTrue(loaded != null && loaded.getType() == type, "loads: " + type.toShortString());
            Mob back = (Mob) loaded;
            h.assertTrue(back.getMaxHealth() == mob.getMaxHealth() && back.getHealth() == mob.getHealth(),
                    "health of " + type.toShortString() + " " + back.getHealth() + "/" + back.getMaxHealth());
            if (back instanceof EarthElemental rock) {
                h.assertTrue(rock.kind() == EarthKind.CLAY, "kind " + rock.kind());
            }
            if (back instanceof BoneLord lord) {
                h.assertTrue(lord.summoned() == ((BoneLord) mob).summoned(), "summons " + lord.summoned());
            }
        }
        level.getEntitiesOfClass(net.minecraft.world.entity.monster.AbstractSkeleton.class, new AABB(h.absolutePos(AT)).inflate(4.0),
                s -> s.getPersistentData().getBoolean(BoneLord.SUMMONED)).forEach(Entity::discard);
        h.succeed();
    }

    /** "Drops: experience only": a player's kill leaves no item on the ground, equipment included. */
    @GameTest(batch = "mitehunt_drops", template = "empty")
    public static void miteMobsDropNothing(GameTestHelper h) {
        floor(h);
        ServerLevel level = h.getLevel();
        Player player = h.makeMockPlayer();
        BlockPos abs = h.absolutePos(AT);
        AABB around = new AABB(abs).inflate(5.0);
        List<String> dropped = new ArrayList<>();
        for (var entry : MiteMobs.ENTITIES.getEntries()) {
            for (int i = 0; i < 20; i++) {
                Mob mob = (Mob) entry.get().create(level);
                mob.moveTo(abs, 0.0F, 0.0F);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(abs), MobSpawnType.SPAWN_EGG, null, null);
                level.addFreshEntity(mob);
                mob.die(level.damageSources().playerAttack(player));
                for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, around)) {
                    dropped.add(mob.getType().toShortString() + " " + item.getItem());
                    item.discard();
                }
                mob.discard();
            }
        }
        h.assertTrue(dropped.isEmpty(), "dropped " + dropped);
        h.succeed();
    }
}
