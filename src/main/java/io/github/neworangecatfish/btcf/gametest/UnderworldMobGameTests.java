package io.github.neworangecatfish.btcf.gametest;

import com.mojang.authlib.GameProfile;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.underworld.UnderworldBlocks;
import io.github.neworangecatfish.btcf.underworld.UnderworldTravel;
import io.github.neworangecatfish.btcf.underworld.mob.BlightGrub;
import io.github.neworangecatfish.btcf.underworld.mob.FlowerCreeper;
import io.github.neworangecatfish.btcf.underworld.mob.FlowerSkeleton;
import io.github.neworangecatfish.btcf.underworld.mob.FlowerZombie;
import io.github.neworangecatfish.btcf.underworld.mob.PollenCloud;
import io.github.neworangecatfish.btcf.underworld.mob.UnderworldMobs;
import io.github.neworangecatfish.btcf.underworld.mob.VoidSquid;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/** The Underworld's creatures: the flower mobs, their pollen, the blight grub and where they spawn. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class UnderworldMobGameTests {
    private static final BlockPos MIDDLE = new BlockPos(1, 2, 1);

    @GameTest(template = "empty", batch = "underworldMobStats")
    public static void theFlowerZombieIsToughAndItsHitsWeaken(GameTestHelper h) {
        FlowerZombie zombie = h.spawnWithNoFreeWill(UnderworldMobs.FLOWER_ZOMBIE.get(), MIDDLE);
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, MIDDLE.east());
        h.assertTrue(zombie.getMaxHealth() == 32.0F && zombie.getArmorValue() == 4, "32 health and 4 armour");
        zombie.doHurtTarget(cow);
        h.assertTrue(cow.hasEffect(MobEffects.WEAKNESS) && cow.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "weak and slow");
        h.assertTrue(!zombie.hurt(zombie.damageSources().inWall(), 5.0F), "earth over its head does not hurt it");
        zombie.discard();
        cow.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldMobArmour")
    public static void halfOfAFlowerHitGoesThroughArmour(GameTestHelper h) {
        Player player = h.makeMockPlayer();
        FlowerZombie flower = h.spawnWithNoFreeWill(UnderworldMobs.FLOWER_ZOMBIE.get(), MIDDLE);
        Zombie plain = h.spawnWithNoFreeWill(EntityType.ZOMBIE, MIDDLE);
        // what armour made of a hit of 6 is 2 here
        var source = player.damageSources().mobAttack(flower);
        ForgeHooks.onLivingHurt(player, source, 6.0F);
        float taken = ForgeHooks.onLivingDamage(player, source, 2.0F);
        h.assertTrue(taken == 5.0F, "2 past the armour and half of 6, was " + taken);
        var other = player.damageSources().mobAttack(plain);
        ForgeHooks.onLivingHurt(player, other, 6.0F);
        h.assertTrue(ForgeHooks.onLivingDamage(player, other, 2.0F) == 2.0F, "a plain zombie gets nothing extra");
        flower.discard();
        plain.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldPollen", timeoutTicks = 260)
    public static void pollenPoisonsAndDriftsAway(GameTestHelper h) {
        // apart, or they push each other out of the cloud's middle
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, MIDDLE.east(2));
        FlowerCreeper creeper = h.spawnWithNoFreeWill(UnderworldMobs.FLOWER_CREEPER.get(), MIDDLE);
        PollenCloud[] cloud = new PollenCloud[1];
        // once they have landed
        h.runAfterDelay(20, () -> {
            Vec3 at = creeper.position();
            cloud[0] = PollenCloud.at(h.getLevel(), at.x, at.y + 0.3, at.z, 3.0F);
            h.getLevel().addFreshEntity(cloud[0]);
        });
        h.runAfterDelay(25, () -> {
            var poison = cow.getEffect(MobEffects.POISON);
            h.assertTrue(poison != null && poison.getAmplifier() == 1, "Poison II");
            h.assertTrue(!creeper.hasEffect(MobEffects.POISON), "the flower creeper is not caught by its own cloud");
            cow.discard();
            creeper.discard();
        });
        h.runAfterDelay(235, () -> {
            h.assertTrue(cloud[0].isRemoved(), "the cloud is gone after ten seconds");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "underworldSporeArrow", timeoutTicks = 100)
    public static void aSporeArrowBurstsIntoPollen(GameTestHelper h) {
        FlowerSkeleton skeleton = h.spawnWithNoFreeWill(UnderworldMobs.FLOWER_SKELETON.get(), MIDDLE);
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, MIDDLE.east(3));
        skeleton.performRangedAttack(cow, 1.0F);
        h.succeedWhen(() -> {
            h.assertTrue(cow.hasEffect(MobEffects.POISON), "poisoned");
            h.assertTrue(!h.getLevel().getEntitiesOfClass(PollenCloud.class, cow.getBoundingBox().inflate(8.0)).isEmpty(), "a cloud");
            h.getLevel().getEntitiesOfClass(PollenCloud.class, cow.getBoundingBox().inflate(8.0)).forEach(PollenCloud::discard);
            skeleton.discard();
            cow.discard();
        });
    }

    @GameTest(template = "empty", batch = "underworldMobDeaths", timeoutTicks = 100)
    public static void whatTheyLeaveWhenTheyDie(GameTestHelper h) {
        FlowerCreeper creeper = h.spawnWithNoFreeWill(UnderworldMobs.FLOWER_CREEPER.get(), MIDDLE);
        BlightGrub grub = h.spawnWithNoFreeWill(UnderworldMobs.BLIGHT_GRUB.get(), MIDDLE);
        var area = creeper.getBoundingBox().inflate(4.0);
        creeper.kill();
        grub.kill();
        var clouds = h.getLevel().getEntitiesOfClass(PollenCloud.class, area);
        h.assertTrue(clouds.size() == 1 && clouds.get(0).radius() == 5.0F, "one wide cloud, got " + clouds.size());
        clouds.forEach(PollenCloud::discard);
        h.succeedWhen(() -> {
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, area,
                    e -> e.getItem().is(UnderworldMobs.RAW_GRUB_MEAT.get()));
            h.assertTrue(!drops.isEmpty(), "grub meat");
            drops.forEach(ItemEntity::discard);
        });
    }

    @GameTest(template = "empty", batch = "underworldGrubCooking")
    public static void grubMeatCanBeCooked(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        for (String kind : new String[] {"furnace", "campfire"}) {
            var recipe = recipes.byKey(new ResourceLocation(BtcfInfo.MOD_ID, "underworld_cooked_grub_meat_" + kind));
            h.assertTrue(recipe.isPresent()
                    && recipe.get().getResultItem(h.getLevel().registryAccess()).is(UnderworldMobs.COOKED_GRUB_MEAT.get())
                    && recipe.get().getIngredients().get(0).test(new ItemStack(UnderworldMobs.RAW_GRUB_MEAT.get())), kind);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "underworldSpawnLists")
    public static void eachBiomeHasTheSourcesSpawnList(GameTestHelper h) {
        expect(h, "underworld_blightlands", MobCategory.MONSTER, UnderworldMobs.BLIGHT_GRUB.get(), 10);
        expect(h, "underworld_blightlands", MobCategory.CREATURE, EntityType.HORSE, 5);
        expect(h, "underworld_flower_fields", MobCategory.MONSTER, UnderworldMobs.FLOWER_ZOMBIE.get(), 12);
        expect(h, "underworld_flower_fields", MobCategory.MONSTER, UnderworldMobs.FLOWER_SKELETON.get(), 10);
        expect(h, "underworld_flower_fields", MobCategory.MONSTER, UnderworldMobs.FLOWER_CREEPER.get(), 8);
        expect(h, "underworld_highlands", MobCategory.MONSTER, EntityType.CAVE_SPIDER, 6);
        expect(h, "underworld_shadow_realm", MobCategory.MONSTER, EntityType.WITHER_SKELETON, 4);
        expect(h, "underworld_shadow_realm", MobCategory.MONSTER, UnderworldMobs.VOID_SQUID.get(), 5);
        expect(h, "underworld_underhell", MobCategory.MONSTER, EntityType.ENDERMAN, 5);
        h.succeed();
    }

    private static void expect(GameTestHelper h, String biome, MobCategory category, EntityType<?> type, int weight) {
        var found = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME)
                .getOrThrow(ResourceKey.create(Registries.BIOME, new ResourceLocation(BtcfInfo.MOD_ID, biome)))
                .getMobSettings().getMobs(category).unwrap().stream().filter(s -> s.type == type).findFirst();
        h.assertTrue(found.isPresent() && found.get().getWeight().asInt() == weight,
                biome + " should hold " + EntityType.getKey(type) + " at " + weight);
    }

    @GameTest(template = "empty", batch = "underworldGrubSpawn")
    public static void aBlightGrubOnlySpawnsOnTheBlightlandsGround(GameTestHelper h) {
        ServerLevel under = h.getLevel().getServer().getLevel(UnderworldTravel.UNDERWORLD);
        var blight = under.findClosestBiome3d(b -> b.is(new ResourceLocation(BtcfInfo.MOD_ID, "underworld_blightlands")),
                new BlockPos(0, 100, 0), 6400, 32, 64);
        h.assertTrue(blight != null, "there are blightlands");
        BlockPos pos = new BlockPos(blight.getFirst().getX(), 220, blight.getFirst().getZ());
        under.setBlock(pos.below(), UnderworldBlocks.UNDER_GRASS.get().defaultBlockState(), 2);
        var type = UnderworldMobs.BLIGHT_GRUB.get();
        h.assertTrue(BlightGrub.checkSpawnRules(type, under, MobSpawnType.NATURAL, pos, under.random), "on under grass");
        under.setBlock(pos.below(), Blocks.STONE.defaultBlockState(), 2);
        h.assertTrue(!BlightGrub.checkSpawnRules(type, under, MobSpawnType.NATURAL, pos, under.random), "not on stone");
        under.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), 2);
        h.assertTrue(!BlightGrub.checkSpawnRules(type, h.getLevel(), MobSpawnType.NATURAL, h.absolutePos(MIDDLE),
                h.getLevel().random), "not in the overworld");
        h.succeed();
    }

    private static ServerPlayer join(GameTestHelper h, String name, BlockPos at) {
        var server = h.getLevel().getServer();
        ServerPlayer player = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var channel = new io.netty.channel.embedded.EmbeddedChannel();
        channel.pipeline().addLast("packet_handler", conn);
        channel.pipeline().fireChannelActive();
        channel.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, player);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 spot = Vec3.atBottomCenterOf(h.absolutePos(at));
        player.teleportTo(spot.x, spot.y, spot.z);
        return player;
    }

    private static void leave(ServerPlayer player) {
        player.server.getPlayerList().remove(player);
    }

    @GameTest(template = "empty", batch = "underworldBurrow", timeoutTicks = 300)
    public static void theFlowerZombieDigsUpBesideItsPrey(GameTestHelper h) {
        ServerPlayer player = join(h, "btcf_burrow", MIDDLE.offset(9, 0, 0));
        FlowerZombie zombie = h.spawn(UnderworldMobs.FLOWER_ZOMBIE.get(), MIDDLE);
        boolean[] dug = new boolean[1];
        h.onEachTick(() -> dug[0] |= zombie.isInvisible());
        h.succeedWhen(() -> {
            h.assertTrue(dug[0], "it went under");
            h.assertTrue(!zombie.isInvisible() && !zombie.noPhysics && zombie.distanceTo(player) < 4.0F,
                    "and came up beside the player, " + zombie.distanceTo(player) + " away");
            zombie.discard();
            leave(player);
        });
    }

    @GameTest(template = "empty", batch = "underworldBabies", timeoutTicks = 200)
    public static void theFlowerZombieCallsUpBabies(GameTestHelper h) {
        ServerPlayer player = join(h, "btcf_babies", MIDDLE.offset(4, 0, 0));
        FlowerZombie zombie = h.spawn(UnderworldMobs.FLOWER_ZOMBIE.get(), MIDDLE);
        var area = zombie.getBoundingBox().inflate(10.0);
        h.succeedWhen(() -> {
            var babies = h.getLevel().getEntitiesOfClass(Zombie.class, area, z -> z.isBaby() && !z.noPhysics);
            h.assertTrue(babies.size() >= 2, "babies out of the ground, got " + babies.size());
            h.getLevel().getEntitiesOfClass(Zombie.class, area.inflate(6.0)).forEach(LivingEntity::discard);
            zombie.discard();
            leave(player);
        });
    }

    @GameTest(template = "empty", batch = "underworldVoidSquidAir", timeoutTicks = 200)
    public static void theVoidSquidSwimsInTheAir(GameTestHelper h) {
        VoidSquid squid = h.spawn(UnderworldMobs.VOID_SQUID.get(), MIDDLE.above(4));
        h.assertTrue(squid.getMaxHealth() == 25.0F && squid.getHealth() == 25.0F, "25 health before hardmode, was " + squid.getHealth());
        h.assertTrue(squid.isInWater() && squid.canRiderInteract(), "the air holds it, and a ridden player can hit it");
        h.runAfterDelay(120, () -> {
            h.assertTrue(squid.getHealth() == 25.0F, "it does not dry out, was " + squid.getHealth());
            squid.kill();
        });
        h.runAfterDelay(125, () -> {
            var ink = h.getLevel().getEntitiesOfClass(ItemEntity.class, squid.getBoundingBox().inflate(4.0),
                    e -> e.getItem().is(Items.INK_SAC));
            h.assertTrue(!ink.isEmpty(), "it drops ink as squids do");
            ink.forEach(ItemEntity::discard);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "underworldVoidSquidHead", timeoutTicks = 200)
    public static void theVoidSquidClimbsOnAHead(GameTestHelper h) {
        ServerPlayer player = join(h, "btcf_voidhead", MIDDLE);
        VoidSquid squid = h.spawn(UnderworldMobs.VOID_SQUID.get(), MIDDLE.above(2));
        squid.moveTo(player.getX(), player.getY() + 1.0, player.getZ(), 0.0F, 0.0F);
        h.succeedWhen(() -> {
            h.assertTrue(squid.getVehicle() == player, "on the player's head");
            squid.discard();
            leave(player);
        });
    }

    @GameTest(template = "empty", batch = "underworldVoidSquidArm", timeoutTicks = 100)
    public static void theVoidSquidsTentacleStrikesWhatItCannotPullIn(GameTestHelper h) {
        VoidSquid squid = h.spawnWithNoFreeWill(UnderworldMobs.VOID_SQUID.get(), MIDDLE);
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, MIDDLE.east(3));
        Vec3[] held = new Vec3[1];
        // it swims where it likes otherwise, and the arm is aimed from where it is
        h.onEachTick(() -> {
            if (held[0] != null && !squid.isRemoved()) {
                squid.moveTo(held[0].x, held[0].y, held[0].z, 0.0F, 0.0F);
                squid.setDeltaMovement(Vec3.ZERO);
            }
        });
        // once the cow has landed
        h.runAfterDelay(30, () -> {
            var state = SquidEvents.state(squid);
            h.assertTrue(state != null, "the squid's hunting runs");
            Vec3 hold = new Vec3(cow.getX() - 3.0, cow.getY() + 0.2, cow.getZ());
            squid.moveTo(hold.x, hold.y, hold.z, 0.0F, 0.0F);
            held[0] = hold;
            Vec3 to = cow.position().add(0, cow.getBbHeight() / 2.0, 0)
                    .subtract(squid.position().add(0, squid.getBbHeight() / 2.0, 0));
            SquidEvents.launchTentacle(squid, state, to.normalize());
            h.assertTrue(state.tentacleCooldown == 60, "sixty ticks between strikes before hardmode");
        });
        h.succeedWhen(() -> {
            h.assertTrue(cow.getHealth() == cow.getMaxHealth() - 5.0F, "five damage, has " + cow.getHealth());
            squid.discard();
            cow.discard();
        });
    }
}
