package io.github.neworangecatfish.btcf.gametest;

import com.mojang.logging.LogUtils;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Spike for docs/END_FIGHT.md: do the Ice and Fire dragons spawn by registry id and NBT in the End, keep an attribute
 * modifier, and fire a Forge death event? Only runs when the mod {@code iceandfire} is loaded (put the jars in run/mods,
 * they are not part of the normal build); otherwise each test passes at once. Facts go to the log with the prefix
 * {@code IAFSPIKE}, assertions are kept to what the design relies on.
 */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class IceAndFireSpikeGameTests {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String[] IDS = {"fire_dragon", "ice_dragon", "lightning_dragon"};
    private static final UUID MOD_ID = UUID.fromString("5b3f7f64-0b0e-4a43-9d6e-3a9a0e1c1001");

    private static boolean iafLoaded() {
        return ModList.get().isLoaded("iceandfire");
    }

    private static EntityType<?> type(String id) {
        return net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("iceandfire", id));
    }

    @GameTest(template = "empty", batch = "iafSpike1")
    public static void iafDragonTypesAreRegistered(GameTestHelper helper) {
        if (!iafLoaded()) {
            helper.succeed();
            return;
        }
        for (String id : IDS) {
            EntityType<?> t = type(id);
            LOG.info("IAFSPIKE registry iceandfire:{} -> {}", id, t);
            helper.assertTrue(t != null && !t.toString().contains("air"), "iceandfire:" + id + " is registered");
        }
        helper.succeed();
    }

    /** Spawn one dragon of each kind in the End, stage 5, with a health modifier; kill it; log what happens. */
    @GameTest(template = "empty", batch = "iafSpike2", timeoutTicks = 1200)
    public static void iafDragonsSpawnInTheEndAndDie(GameTestHelper helper) {
        if (!iafLoaded()) {
            helper.succeed();
            return;
        }
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end != null, "End level exists");
        end.setChunkForced(0, 0, true);
        end.getChunk(0, 0);

        List<Entity> dragons = new ArrayList<>();
        List<String> deaths = new ArrayList<>();
        Consumer<LivingDeathEvent> onDeath = e -> deaths.add(e.getEntity().getType() + "@" + e.getEntity().tickCount);
        net.minecraftforge.eventbus.api.IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener(onDeath);

        int i = 0;
        for (String id : IDS) {
            EntityType<?> t = type(id);
            Entity d = t.create(end);
            helper.assertTrue(d != null, "created " + id);
            CompoundTag tag = d.saveWithoutId(new CompoundTag());
            tag.putInt("Stage", 5);
            tag.putInt("AgeTicks", 125 * 24000);
            tag.putBoolean("AgingDisabled", true);
            d.load(tag);
            d.moveTo(40 * Math.cos(i * 2.094), 100, 40 * Math.sin(i * 2.094), 0, 0);
            if (d instanceof Mob m) {
                m.setPersistenceRequired();
            }
            LOG.info("IAFSPIKE {} before join: stage nbt={} maxHealth={} health={}", id, tag.getInt("Stage"),
                    ((LivingEntity) d).getMaxHealth(), ((LivingEntity) d).getHealth());
            end.addFreshEntity(d);
            AttributeInstance hp = ((LivingEntity) d).getAttribute(Attributes.MAX_HEALTH);
            double base = hp.getValue();
            hp.addPermanentModifier(new AttributeModifier(MOD_ID, "btcf_trial", 0.5, AttributeModifier.Operation.MULTIPLY_TOTAL));
            ((LivingEntity) d).setHealth(((LivingEntity) d).getMaxHealth());
            LOG.info("IAFSPIKE {} after join: base value {} -> with +50% modifier {}", id, base, hp.getValue());
            dragons.add(d);
            i++;
        }

        helper.runAfterDelay(100, () -> {
            for (Entity d : dragons) {
                LivingEntity l = (LivingEntity) d;
                CompoundTag tag = d.saveWithoutId(new CompoundTag());
                LOG.info("IAFSPIKE {} after 100 ticks: alive={} removed={} y={} maxHealth={} (modifier kept: {}) stageNbt={} flying={} dim={}",
                        d.getType(), l.isAlive(), d.isRemoved(), d.getY(), l.getMaxHealth(),
                        l.getAttribute(Attributes.MAX_HEALTH).getModifier(MOD_ID) != null, tag.getInt("Stage"),
                        tag.getBoolean("Flying"), d.level().dimension().location());
            }
            for (Entity d : dragons) {
                boolean hurt = d.hurt(end.damageSources().genericKill(), Float.MAX_VALUE);
                LOG.info("IAFSPIKE {} hurt(genericKill) returned {}, health now {}", d.getType(), hurt, ((LivingEntity) d).getHealth());
            }
        });
        helper.runAfterDelay(160, () -> {
            for (Entity d : dragons) {
                LivingEntity l = (LivingEntity) d;
                LOG.info("IAFSPIKE {} 60 ticks after the kill: alive={} removed={} deadOrDying={} health={} deathTime={} modelDead={}", d.getType(),
                        l.isAlive(), d.isRemoved(), l.isDeadOrDying(), l.getHealth(), l.deathTime,
                        d.saveWithoutId(new CompoundTag()).getBoolean("ModelDead"));
            }
            LOG.info("IAFSPIKE LivingDeathEvent seen: {}", deaths);
        });
        helper.runAfterDelay(1000, () -> {
            for (Entity d : dragons) {
                LOG.info("IAFSPIKE {} 900 ticks after the kill: removed={} alive={}", d.getType(), d.isRemoved(), d.isAlive());
            }
            bus.unregister(onDeath);
            end.setChunkForced(0, 0, false);
            for (Entity d : dragons) {
                d.discard();
            }
            helper.assertTrue(deaths.size() >= 3, "a Forge LivingDeathEvent fired for each dragon, got " + deaths);
            helper.succeed();
        });
    }

    /** Do three stage 5 dragons hunt a player (test level, not the End: mock players cannot change dimension) with nothing else set up (no target set by us)? Logs every 40 ticks. */
    @GameTest(template = "empty", batch = "iafSpike3", timeoutTicks = 900)
    public static void iafDragonsHuntAPlayer(GameTestHelper helper) {
        if (!iafLoaded()) {
            helper.succeed();
            return;
        }
        // A mock server player has no network channel (NPE), a plain mock player is enough as a target. Test level, not the End.
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer();
        player.getAbilities().instabuild = false;
        ServerLevel arena = helper.getLevel();
        LOG.info("IAFSPIKE hunt: player dimension {} at {} dayTime={} isDay={}", player.level().dimension().location(), player.blockPosition(), arena.getDayTime(), arena.isDay());
        BlockPos base = player.blockPosition().above(8);
        List<LivingEntity> dragons = new ArrayList<>();
        int i = 0;
        for (String id : IDS) {
            Entity d = type(id).create(arena);
            CompoundTag tag = d.saveWithoutId(new CompoundTag());
            tag.putInt("AgeTicks", 125 * 24000);
            tag.putBoolean("AgingDisabled", true);
            d.load(tag);
            d.moveTo(base.getX() + 45 * Math.cos(i * 2.094), base.getY(), base.getZ() + 45 * Math.sin(i * 2.094), 0, 0);
            ((Mob) d).setPersistenceRequired();
            arena.addFreshEntity(d);
            ((LivingEntity) d).setHealth(((LivingEntity) d).getMaxHealth());
            dragons.add((LivingEntity) d);
            i++;
        }
        float startHp = player.getHealth();
        // Our controller will set the target itself: do that every 20 ticks and watch what the dragons do.
        for (int t = 1; t <= 800; t += 20) {
            helper.runAfterDelay(t, () -> {
                for (LivingEntity d : dragons) {
                    if (d instanceof Mob m && m.isAlive()) {
                        m.setTarget(player);
                    }
                }
            });
        }
        for (int t = 40; t <= 800; t += 40) {
            final int tick = t;
            helper.runAfterDelay(t, () -> {
                StringBuilder sb = new StringBuilder("IAFSPIKE hunt2 t=" + tick + " player hp=" + player.getHealth() + "/" + startHp + " alive=" + player.isAlive());
                for (LivingEntity d : dragons) {
                    CompoundTag n = d.saveWithoutId(new CompoundTag());
                    sb.append(String.format(" | %s dist=%.0f y=%.0f tgt=%s sleep=%b fly=%b fire=%b hp=%.0f",
                            d.getType().toString().replace("entity.iceandfire.", ""), d.distanceTo(player), d.getY(),
                            d instanceof Mob m && m.getTarget() != null ? m.getTarget().getType().toString().replace("entity.minecraft.", "") : "none",
                            n.getBoolean("Sleeping"), n.getBoolean("Flying"), n.getBoolean("FireBreathing"), d.getHealth()));
                }
                LOG.info(sb.toString());
            });
        }
        helper.runAfterDelay(850, () -> {
            for (LivingEntity d : dragons) {
                d.discard();
            }
            helper.getLevel().players().remove(player);
            helper.succeed();
        });
    }

    /** The real controller with the real dragons in the End; the target is a mock player standing at 0,70,0 (it is not in the End level, only its position counts). */
    @GameTest(template = "empty", batch = "iafTrial", timeoutTicks = 1500)
    public static void iafTrialControllerDrivesRealDragons(GameTestHelper helper) {
        if (!iafLoaded()) {
            helper.succeed();
            return;
        }
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                end.setChunkForced(x, z, true);
                end.getChunk(x, z);
            }
        }
        io.github.neworangecatfish.btcf.endfight.EndFightData data = io.github.neworangecatfish.btcf.endfight.EndFightData.get(end.getServer());
        io.github.neworangecatfish.btcf.core.endfight.EndFightMachine before = data.machine();
        data.setMachine(new io.github.neworangecatfish.btcf.core.endfight.EndFightMachine());
        data.setCheckedLegacy(true);
        io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(true);
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer();
        player.moveTo(0.5, 70, 0.5);
        List<net.minecraft.world.entity.player.Player> players = List.of(player);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(end.isPositionEntityTicking(new BlockPos(8, 90, 8)) && end.isPositionEntityTicking(new BlockPos(-40, 90, 8)), "arena chunks tick")).thenExecute(() -> {
            io.github.neworangecatfish.btcf.endfight.EndFightController.step(end, players);
            LOG.info("IAFSPIKE trial: phase {} tracked {}", data.machine().phase(), data.dragons());
            for (int t = 20; t <= 1200; t += 20) {
                final int tick = t;
                helper.runAfterDelay(t, () -> {
                    io.github.neworangecatfish.btcf.endfight.EndFightController.step(end, players);
                    if (tick % 100 == 0) {
                        StringBuilder sb = new StringBuilder("IAFSPIKE trial t=" + tick + " player hp=" + player.getHealth());
                        data.dragons().forEach((el, id) -> {
                            Entity d = end.getEntity(id);
                            if (d instanceof LivingEntity l) {
                                CompoundTag n = d.saveWithoutId(new CompoundTag());
                                helper.assertTrue(n.getString("Variant").equals(el.variant()), el + " dragon colour is " + el.variant() + ", got " + n.getString("Variant"));
                                sb.append(String.format(" | %s dist=%.0f y=%.0f tgt=%s sleep=%b fly=%b fire=%b hp=%.0f/%.0f", el, d.distanceTo(player), d.getY(),
                                        d instanceof Mob m && m.getTarget() != null, n.getBoolean("Sleeping"), n.getBoolean("Flying"), n.getBoolean("FireBreathing"), l.getHealth(), l.getMaxHealth()));
                            } else {
                                sb.append(" | " + el + " missing");
                            }
                        });
                        LOG.info(sb.toString());
                    }
                });
            }
        }).thenIdle(1250).thenExecute(() -> {
            for (Entity e : new ArrayList<>(data.dragons().values().stream().map(end::getEntity).filter(java.util.Objects::nonNull).toList())) {
                e.discard();
            }
            data.dragons().clear();
            data.setMachine(before);
            io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(null);
            helper.getLevel().players().remove(player);
        }).thenSucceed();
    }

    /**
     * A real dragon that fell off the sky ends up under the island, where Ice and Fire leaves it for good (ran in the real
     * client). It must come back to the players by itself.
     */
    @GameTest(template = "empty", batch = "iafTrial3", timeoutTicks = 900)
    public static void iafDragonUnderTheIslandComesBack(GameTestHelper helper) {
        if (!iafLoaded()) {
            helper.succeed();
            return;
        }
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                end.setChunkForced(x, z, true);
                end.getChunk(x, z);
            }
        }
        io.github.neworangecatfish.btcf.endfight.EndFightData data = io.github.neworangecatfish.btcf.endfight.EndFightData.get(end.getServer());
        io.github.neworangecatfish.btcf.core.endfight.EndFightMachine before = data.machine();
        data.setMachine(new io.github.neworangecatfish.btcf.core.endfight.EndFightMachine());
        data.setCheckedLegacy(true);
        data.dragons().clear();
        io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(true);
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer();
        player.moveTo(0.5, 70, 0.5);
        List<net.minecraft.world.entity.player.Player> players = List.of(player);
        Entity[] fire = new Entity[1];
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(end.isPositionEntityTicking(new BlockPos(8, 90, 8)) && end.isPositionEntityTicking(new BlockPos(-40, 90, 8)), "arena chunks tick")).thenExecute(() -> {
            io.github.neworangecatfish.btcf.endfight.EndFightController.step(end, players);
            fire[0] = end.getEntity(data.dragons().get(io.github.neworangecatfish.btcf.core.endfight.Element.FIRE));
            helper.assertTrue(fire[0] != null, "fire dragon is in the world");
            fire[0].teleportTo(0.5, 5, 0.5);
            fire[0].setDeltaMovement(0, -1, 0);
            for (int t = 20; t <= 600; t += 20) {
                helper.runAfterDelay(t, () -> io.github.neworangecatfish.btcf.endfight.EndFightController.step(end, players));
            }
        }).thenIdle(620).thenExecute(() -> {
            double y = fire[0].getY();
            LOG.info("IAFSPIKE return: fire dragon at {}", fire[0].position());
            for (Entity e : new ArrayList<>(data.dragons().values().stream().map(end::getEntity).filter(java.util.Objects::nonNull).toList())) {
                e.discard();
            }
            data.dragons().clear();
            data.setMachine(before);
            io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(null);
            helper.getLevel().players().remove(player);
            helper.assertTrue(y > 40, "the dragon is back over the island, y=" + y);
        }).thenSucceed();
    }

    /**
     * A real dragon that stopped flying over the void "wants to land" and pushes itself down for ever; the catch must
     * send it flying again above the floor of the world.
     */
    @GameTest(template = "empty", batch = "iafTrial4", timeoutTicks = 900)
    public static void iafDragonThatWantsToLandOverTheVoidFliesOn(GameTestHelper helper) {
        if (!iafLoaded()) {
            helper.succeed();
            return;
        }
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        for (int x = -5; x <= 9; x++) {
            for (int z = -5; z <= 5; z++) {
                end.setChunkForced(x, z, true);
                end.getChunk(x, z);
            }
        }
        io.github.neworangecatfish.btcf.endfight.EndFightData data = io.github.neworangecatfish.btcf.endfight.EndFightData.get(end.getServer());
        io.github.neworangecatfish.btcf.core.endfight.EndFightMachine before = data.machine();
        data.setMachine(new io.github.neworangecatfish.btcf.core.endfight.EndFightMachine());
        data.setCheckedLegacy(true);
        data.dragons().clear();
        io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(true);
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer();
        player.moveTo(100.5, 49, 0.5); // the End's arrival platform, over the void
        List<net.minecraft.world.entity.player.Player> players = List.of(player);
        Entity[] fire = new Entity[1];
        double[] lowest = {1000};
        // the caught dragon flies on as it likes and dips under the players at times, so one instant says nothing
        double[] highestLate = {-1000};
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(end.isPositionEntityTicking(new BlockPos(8, 90, 8)) && end.isPositionEntityTicking(new BlockPos(120, 90, 8)), "arena chunks tick")).thenExecute(() -> {
            io.github.neworangecatfish.btcf.endfight.EndFightController.step(end, players);
            fire[0] = end.getEntity(data.dragons().get(io.github.neworangecatfish.btcf.core.endfight.Element.FIRE));
            helper.assertTrue(fire[0] != null, "fire dragon is in the world");
            // the state the real client got stuck in: flight time counted, hovering, nothing below
            fire[0].teleportTo(130.5, 60, 0.5);
            try {
                fire[0].getClass().getField("flyTicks").setInt(fire[0], 100);
                fire[0].getClass().getMethod("setFlying", boolean.class).invoke(fire[0], false);
                fire[0].getClass().getMethod("setHovering", boolean.class).invoke(fire[0], true);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            for (int t = 1; t <= 600; t++) {
                final int tick = t;
                helper.runAfterDelay(t, () -> {
                    lowest[0] = Math.min(lowest[0], fire[0].getY());
                    if (tick > 300) {
                        highestLate[0] = Math.max(highestLate[0], fire[0].getY());
                    }
                    if (tick % 20 == 0) {
                        io.github.neworangecatfish.btcf.endfight.EndFightController.step(end, players);
                    }
                });
            }
        }).thenIdle(620).thenExecute(() -> {
            LOG.info("IAFSPIKE land: fire dragon at {} lowest {} highest late {}", fire[0].position(), lowest[0], highestLate[0]);
            for (Entity e : new ArrayList<>(data.dragons().values().stream().map(end::getEntity).filter(java.util.Objects::nonNull).toList())) {
                e.discard();
            }
            data.dragons().clear();
            data.setMachine(before);
            io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(null);
            helper.getLevel().players().remove(player);
            for (int x = -5; x <= 9; x++) {
                for (int z = -5; z <= 5; z++) {
                    end.setChunkForced(x, z, false);
                }
            }
            // Lost means down where the void hurts. Its own flight AI sometimes sinks a flying dragon to around y=0 over the
            // void (ran: -7), which the rescue allows (DragonReturn.VOID_Y). With the rescue off it falls past -1000 (ran).
            helper.assertTrue(lowest[0] > end.getMinBuildHeight() - 64, "the dragon never fell out of the world, lowest y=" + lowest[0]);
            helper.assertTrue(highestLate[0] > 30, "the dragon is up with the players, highest y=" + highestLate[0]);
        }).thenSucceed();
    }

    /** What the owner did in the playtest: /kill the three real dragons, then wait for the Ender Dragon (ran: see docs/END_FIGHT.md). */
    @GameTest(template = "empty", batch = "iafTrial2", timeoutTicks = 600)
    public static void iafTrialEndsAfterTheRealDragonsAreKilled(GameTestHelper helper) {
        if (!iafLoaded()) {
            helper.succeed();
            return;
        }
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                end.setChunkForced(x, z, true);
                end.getChunk(x, z);
            }
        }
        io.github.neworangecatfish.btcf.endfight.EndFightData data = io.github.neworangecatfish.btcf.endfight.EndFightData.get(end.getServer());
        io.github.neworangecatfish.btcf.core.endfight.EndFightMachine before = data.machine();
        data.setMachine(new io.github.neworangecatfish.btcf.core.endfight.EndFightMachine());
        data.setCheckedLegacy(true);
        io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(true);
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer();
        player.moveTo(0.5, 70, 0.5);
        List<net.minecraft.world.entity.player.Player> players = List.of(player);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(end.isPositionEntityTicking(new BlockPos(8, 90, 8)) && end.isPositionEntityTicking(new BlockPos(-40, 90, 8)), "arena chunks tick")).thenExecute(() -> {
            io.github.neworangecatfish.btcf.endfight.EndFightController.step(end, players);
            helper.assertTrue(data.dragons().size() == 3, "three dragons tracked: " + data.dragons());
        }).thenIdle(40).thenExecute(() -> {
            for (var id : new ArrayList<>(data.dragons().values())) {
                Entity d = end.getEntity(id);
                helper.assertTrue(d != null, "dragon is in the world");
                d.kill();
            }
            LOG.info("IAFSPIKE kill: phase {} mask {}", data.machine().phase(), data.machine().killedMask());
            helper.assertTrue(data.machine().phase() == io.github.neworangecatfish.btcf.core.endfight.EndFightPhase.INTERLUDE,
                    "after /kill of all three the trial is in the interlude, phase=" + data.machine().phase() + " mask=" + data.machine().killedMask());
            for (int i = 0; i < 12; i++) {
                io.github.neworangecatfish.btcf.endfight.EndFightController.step(end, players);
            }
            helper.assertTrue(data.machine().phase() == io.github.neworangecatfish.btcf.core.endfight.EndFightPhase.EMPEROR,
                    "the Ender Dragon is released, phase=" + data.machine().phase());
            data.dragons().clear();
            data.setMachine(before);
            io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(null);
            helper.getLevel().players().remove(player);
        }).thenSucceed();
    }

    /** The real dragons take each player's share of a hit too: with three in the fight, a quarter. */
    @GameTest(template = "empty", batch = "iafTrial5", timeoutTicks = 600)
    public static void iafDragonsAreTougherWithMorePlayers(GameTestHelper helper) {
        if (!iafLoaded()) {
            helper.succeed();
            return;
        }
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                end.setChunkForced(x, z, true);
                end.getChunk(x, z);
            }
        }
        io.github.neworangecatfish.btcf.endfight.EndFightData data = io.github.neworangecatfish.btcf.endfight.EndFightData.get(end.getServer());
        io.github.neworangecatfish.btcf.core.endfight.EndFightMachine before = data.machine();
        data.setMachine(new io.github.neworangecatfish.btcf.core.endfight.EndFightMachine());
        data.setCheckedLegacy(true);
        io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(true);
        net.minecraft.world.entity.player.Player player = helper.makeMockPlayer();
        player.moveTo(0.5, 70, 0.5);
        List<net.minecraft.world.entity.player.Player> players = List.of(player);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(end.isPositionEntityTicking(new BlockPos(8, 90, 8)) && end.isPositionEntityTicking(new BlockPos(-40, 90, 8)), "arena chunks tick")).thenExecute(() -> {
            io.github.neworangecatfish.btcf.endfight.EndFightController.step(end, players);
            helper.assertTrue(data.dragons().size() == 3, "three dragons tracked: " + data.dragons());
        }).thenIdle(40).thenExecute(() -> {
            for (var id : new ArrayList<>(data.dragons().values())) {
                LivingEntity d = (LivingEntity) end.getEntity(id);
                helper.assertTrue(d != null, "dragon is in the world");
                data.clearFighters();
                data.join(UUID.randomUUID());
                float alone = hit(end, d);
                data.join(UUID.randomUUID());
                data.join(UUID.randomUUID());
                float three = hit(end, d);
                LOG.info("IAFSPIKE toughness {}: max {} a hit of 40 takes {} alone, {} with three", d.getType(), d.getMaxHealth(), alone, three);
                helper.assertTrue(alone > 0 && Math.abs(three * 4 - alone) < 0.01f, d.getType() + ": alone " + alone + ", three " + three);
            }
        }).thenExecute(() -> {
            for (Entity e : new ArrayList<>(data.dragons().values().stream().map(end::getEntity).filter(java.util.Objects::nonNull).toList())) {
                e.discard();
            }
            data.dragons().clear();
            data.setMachine(before);
            io.github.neworangecatfish.btcf.endfight.EndFightController.forceEnabled(null);
            helper.getLevel().players().remove(player);
        }).thenSucceed();
    }

    private static float hit(ServerLevel end, LivingEntity dragon) {
        dragon.setHealth(dragon.getMaxHealth());
        dragon.invulnerableTime = 0;
        dragon.hurt(end.damageSources().generic(), 40);
        return dragon.getMaxHealth() - dragon.getHealth();
    }
}
