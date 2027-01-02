package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.squid.SquidEvents;
import io.github.neworangecatfish.btcf.nightmare.NightmareSquids;
import io.github.neworangecatfish.btcf.nightmare.NightmareState;
import io.github.neworangecatfish.btcf.player.WeightedSwimming;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Headless tests of squids on heads (BTW head crab): players, animals and villagers, and what a squid on the head changes. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SquidHeadGameTests {
    private SquidHeadGameTests() {}

    private static final BlockPos POS = new BlockPos(2, 1, 1);

    private static ServerPlayer realPlayer(GameTestHelper h) {
        var level = h.getLevel();
        var server = level.getServer();
        var p = new ServerPlayer(server, level, new com.mojang.authlib.GameProfile(UUID.randomUUID(), "btcf-squid"));
        var conn = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        var ch = new io.netty.channel.embedded.EmbeddedChannel();
        ch.pipeline().addLast("packet_handler", conn);
        ch.pipeline().fireChannelActive();
        ch.attr(io.netty.util.AttributeKey.<String>valueOf("fml:netversion")).set("NONE");
        server.getPlayerList().placeNewPlayer(conn, p);
        p.setGameMode(GameType.SURVIVAL);
        Vec3 at = h.absoluteVec(new Vec3(2.5, 1.0, 1.5));
        p.teleportTo(level, at.x, at.y, at.z, 0f, 0f);
        return p;
    }

    private static void floor(GameTestHelper h) {
        for (int x = 0; x <= 7; x++) {
            for (int z = 0; z <= 2; z++) {
                h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
            }
        }
    }

    private static Entity pick(LivingEntity from, Vec3 reach) {
        Vec3 eye = from.getEyePosition();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(from, eye, eye.add(reach),
                from.getBoundingBox().expandTowards(reach).inflate(1.0), EntitySelector.NO_SPECTATORS.and(Entity::isPickable), 9.0);
        return hit == null ? null : hit.getEntity();
    }

    @GameTest(template = "empty", batch = "squidHeadPlayer", timeoutTicks = 300)
    public static void squidSitsOnAPlayersHeadAndBitesUntilASoulforgedHelm(GameTestHelper h) {
        floor(h);
        ServerPlayer p = realPlayer(h);
        Squid squid = h.spawn(EntityType.SQUID, POS);
        float[] health = new float[1];
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(squid.getVehicle() == p, "the squid is on the player"))
                .thenIdle(5)
                .thenExecute(() -> {
                    double above = squid.getY() - p.getY();
                    h.assertTrue(Math.abs(above - (p.getEyeHeight() + 0.045)) < 0.01, "it sits at eye level, " + above);
                    h.assertTrue(squid.canRiderInteract(), "the wearer can hit it");
                    h.assertTrue(pick(p, new Vec3(0, 3, 0)) == squid, "looking up picks the squid");
                    h.assertTrue(pick(p, new Vec3(3, 0, 0)) != squid, "looking ahead does not");
                    h.assertTrue(!squid.hurt(squid.damageSources().inWall(), 2.0F), "no suffocating on a head");
                    h.assertTrue(WeightedSwimming.apply(p, true), "cannot swim with a squid on the head");
                    health[0] = p.getHealth();
                })
                // past the 60 ticks of spawn protection
                .thenWaitUntil(() -> h.assertTrue(p.getHealth() < health[0], "bitten, health " + p.getHealth()))
                .thenExecute(() -> {
                    p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(BtcfInfo.MOD_ID, "plate_helmet"))));
                    h.assertTrue(SquidEvents.immuneToBite(p), "the soulforged helm keeps the beak out");
                    p.setHealth(p.getMaxHealth());
                    health[0] = p.getHealth();
                })
                .thenIdle(100)
                .thenExecute(() -> {
                    h.assertTrue(squid.getVehicle() == p, "still on the head");
                    h.assertTrue(p.getHealth() == health[0], "no bite through the helm, health " + p.getHealth());
                    p.setGameMode(GameType.CREATIVE);
                    squid.stopRiding();
                    h.assertTrue(!SquidEvents.canBeHeadCrabbed(p, false), "not a creative player");
                    h.getLevel().getServer().getPlayerList().remove(p);
                    squid.discard();
                })
                .thenSucceed();
    }

    /** With the sword raised the bite still lands, and another squid's tentacle knocks the sword away from a crabbed player. */
    @GameTest(template = "empty", batch = "squidHeadSword", timeoutTicks = 300)
    public static void aRaisedSwordDoesNotStopTheBiteAndCanStillBeKnockedAway(GameTestHelper h) {
        floor(h);
        ServerPlayer p = realPlayer(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Squid onHead = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(6, 1, 1));
        Squid other = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(5, 1, 1));
        h.startSequence()
                .thenIdle(65)
                .thenExecute(() -> {
                    h.assertTrue(onHead.startRiding(p), "on the head");
                    p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
                    h.assertTrue(io.github.neworangecatfish.btcf.item.ToolBlocking.isBlocking(p), "the sword is up");
                    p.invulnerableTime = 0;
                    float before = p.getHealth();
                    p.hurt(SquidEvents.headCrabSource(onHead), 1.0F);
                    h.assertTrue(Math.abs(before - p.getHealth() - GameTestSupport.mobDamageOnPlayer(h, 1.0F)) < 0.01F,
                            "the bite is not blocked, " + before + " -> " + p.getHealth());
                    Vec3 aim = p.position().add(0, p.getBbHeight() / 2.0, 0).subtract(other.position().add(0, other.getBbHeight() / 2.0, 0));
                    SquidEvents.launchTentacle(other, SquidEvents.state(other), aim.normalize());
                })
                .thenWaitUntil(() -> h.assertTrue(p.getMainHandItem().isEmpty(), "the sword is gone from the hand"))
                .thenExecute(() -> {
                    h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p.blockPosition()).inflate(6),
                            i -> i.getItem().is(Items.IRON_SWORD)).isEmpty(), "and lies near");
                    h.assertTrue(onHead.getVehicle() == p, "the other squid stays on");
                    h.getLevel().getServer().getPlayerList().remove(p);
                    onHead.discard();
                    other.discard();
                })
                .thenSucceed();
    }

    /** Nightmare Mode's squid: it takes a head too, blinds its wearer and the others leave them alone. */
    @GameTest(template = "empty", batch = "squidHeadNightmare", timeoutTicks = 600)
    public static void nightmareSquidOnAPlayerBlindsAndIsLeftAlone(GameTestHelper h) {
        floor(h);
        NightmareState.forceEnabled(true);
        ServerPlayer p = realPlayer(h);
        Squid squid = h.spawn(EntityType.SQUID, POS);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(squid.getVehicle() == p, "the squid is on the player"))
                .thenExecute(() -> h.assertTrue(NightmareSquids.skipHeadCrabbed(p), "other squids leave them be"))
                .thenWaitUntil(() -> h.assertTrue(p.hasEffect(MobEffects.BLINDNESS), "blinded after a while"))
                .thenExecute(() -> {
                    h.getLevel().getServer().getPlayerList().remove(p);
                    squid.discard();
                    NightmareState.forceEnabled(null);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = "squidHeadWho", timeoutTicks = 100)
    public static void animalsAndVillagersTakeASquidAndTamedKindsDoNot(GameTestHelper h) {
        floor(h);
        var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 1));
        var calf = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 1, 1));
        calf.setBaby(true);
        var villager = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(3, 1, 1));
        var pig = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 1, 1));
        h.assertTrue(SquidEvents.canBeHeadCrabbed(cow, true), "a cow, also from a squid in water");
        h.assertTrue(SquidEvents.canBeHeadCrabbed(calf, false), "a calf (BTW has no age check)");
        h.assertTrue(SquidEvents.canBeHeadCrabbed(villager, false), "a villager");
        h.assertTrue(!SquidEvents.canBeHeadCrabbed(h.spawnWithNoFreeWill(EntityType.CAT, new BlockPos(5, 1, 1)), false), "not a cat");
        h.assertTrue(!SquidEvents.canBeHeadCrabbed(h.spawnWithNoFreeWill(EntityType.OCELOT, new BlockPos(6, 1, 1)), false), "not an ocelot");
        h.assertTrue(pig.dismountsUnderwater(), "vanilla pigs drop riders under water");
        Squid squid = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(4, 3, 1));
        h.assertTrue(squid.startRiding(pig), "on the pig");
        h.assertTrue(!pig.dismountsUnderwater(), "but not a squid");
        h.assertTrue(!SquidEvents.canBeHeadCrabbed(pig, false), "one squid to a head");
        squid.discard();
        cow.discard();
        h.succeed();
    }

    /** A carrier with a squid on its head gives no meat (BTW); the rest of its drops stay. */
    @GameTest(template = "empty", batch = "squidHeadMeat", timeoutTicks = 100)
    public static void aSquidOnTheHeadSpoilsTheMeat(GameTestHelper h) {
        floor(h);
        var horse = h.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(1, 1, 1));
        var villager = h.spawnWithNoFreeWill(io.github.neworangecatfish.btcf.villager.BtcfVillagers.VILLAGER.get(), new BlockPos(3, 1, 1));
        var plain = h.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 1, 1));
        Squid a = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(1, 4, 1));
        Squid b = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(3, 4, 1));
        h.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    h.assertTrue(a.startRiding(horse) && b.startRiding(villager), "squids on");
                    for (LivingEntity e : new LivingEntity[] {horse, villager, plain}) {
                        e.hurt(h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
                    }
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    var items = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(new BlockPos(3, 1, 1))).inflate(8));
                    var ids = items.stream().map(i -> ForgeRegistries.ITEMS.getKey(i.getItem().getItem()).toString()).toList();
                    h.assertTrue(ids.contains("minecraft:porkchop"), "a free pig gives meat: " + ids);
                    h.assertTrue(!ids.contains("btcf:raw_cheval"), "no horse meat: " + ids);
                    h.assertTrue(!ids.contains("btcf:raw_mystery_meat"), "no villager meat: " + ids);
                })
                .thenSucceed();
    }

    /** Vanilla would give a mob's legs to whatever mob rides it; a squid is only a hat. */
    @GameTest(template = "empty", batch = "squidHeadWalk", timeoutTicks = 200)
    public static void aMobWithASquidOnItsHeadStillWalks(GameTestHelper h) {
        floor(h);
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        var cow = h.spawn(EntityType.COW, new BlockPos(1, 1, 2));
        Squid a = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(1, 4, 1));
        Squid b = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(1, 4, 2));
        Vec3[] from = new Vec3[2];
        h.startSequence()
                .thenIdle(3)
                .thenExecute(() -> {
                    h.assertTrue(a.startRiding(zombie) && b.startRiding(cow), "squids on");
                    from[0] = zombie.position();
                    from[1] = cow.position();
                })
                .thenIdle(3)
                .thenExecute(() -> {
                    h.assertTrue(zombie.getControllingPassenger() == null && cow.getControllingPassenger() == null, "no squid at the wheel");
                    Vec3 to = h.absoluteVec(new Vec3(6.5, 1.0, 1.5));
                    zombie.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
                    cow.getNavigation().moveTo(to.x, to.y, to.z + 1.0, 1.0);
                })
                .thenWaitUntil(() -> h.assertTrue(zombie.position().distanceTo(from[0]) > 2.0 && cow.position().distanceTo(from[1]) > 2.0,
                        "both walked, " + zombie.position().distanceTo(from[0]) + " and " + cow.position().distanceTo(from[1])))
                .thenExecute(() -> {
                    a.discard();
                    b.discard();
                    zombie.discard();
                    cow.discard();
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = "squidHeadSun", timeoutTicks = 400)
    public static void aZombieWithASquidForAHatDoesNotBurn(GameTestHelper h) {
        floor(h);
        h.getLevel().setDayTime(6000);
        h.getLevel().setWeatherParameters(6000, 0, false, false);
        var shaded = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        var bare = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(6, 1, 1));
        Squid squid = h.spawnWithNoFreeWill(EntityType.SQUID, new BlockPos(1, 4, 1));
        h.assertTrue(squid.startRiding(shaded), "on the zombie");
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(bare.isOnFire(), "the bare zombie burns"))
                .thenIdle(60)
                .thenExecute(() -> {
                    h.assertTrue(squid.getVehicle() == shaded, "still wearing it");
                    h.assertTrue(!shaded.isOnFire(), "the shaded one does not burn");
                    squid.discard();
                    shaded.discard();
                    bare.discard();
                })
                .thenSucceed();
    }
}
