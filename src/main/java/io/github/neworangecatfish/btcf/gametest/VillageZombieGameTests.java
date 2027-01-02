package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.endgame.soul.UrnEntity;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import io.github.neworangecatfish.btcf.villager.BtcfVillagers;
import io.github.neworangecatfish.btcf.villager.VillageZombies;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Method;
import java.util.List;

/** A village's zombie villagers: they stay home, do not burn, and a soul urn turns one into a trader that keeps its job. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class VillageZombieGameTests {
    private static final String BATCH = "villagezombies";

    /** Loads a zombie villager from the same data the village processor writes. */
    private static ZombieVillager villageZombie(GameTestHelper h, BlockPos rel, String profession) {
        BlockPos at = h.absolutePos(rel);
        CompoundTag nbt = new CompoundTag();
        nbt.putString("id", "minecraft:zombie_villager");
        nbt.putBoolean("PersistenceRequired", true);
        nbt.putBoolean("IsBaby", true); // the village spawn's finishing can roll one; BTW's are grown
        CompoundTag job = new CompoundTag();
        job.putString("profession", profession);
        job.putString("type", "minecraft:plains");
        job.putInt("level", 1);
        nbt.put("VillagerData", job);
        VillageZombies.markAtHome(nbt, at);
        ZombieVillager zombie = (ZombieVillager) EntityType.loadEntityRecursive(nbt, h.getLevel(), e -> {
            e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            return e;
        });
        h.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    @GameTest(batch = BATCH, template = "power_arena", timeoutTicks = 100)
    public static void aVillageZombieVillagerStaysHomeAndDoesNotBurn(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ZombieVillager home = villageZombie(h, new BlockPos(2, 1, 2), "btcf:farmer");
        ZombieVillager stray = EntityType.ZOMBIE_VILLAGER.create(level);
        BlockPos at = h.absolutePos(new BlockPos(5, 1, 5));
        stray.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        level.addFreshEntity(stray);
        h.assertTrue(!home.isBaby(), "a village's zombie villager is grown");
        h.assertTrue(home.hasRestriction() && home.getRestrictRadius() == VillageZombies.HOME_RANGE
                && home.getRestrictCenter().equals(h.absolutePos(new BlockPos(2, 1, 2))), "and stays near home");
        Method burns = ObfuscationReflectionHelper.findMethod(Mob.class, "m_21527_");
        long time = level.getDayTime();
        float rain = level.getRainLevel(1.0F);
        try {
            level.setDayTime(6000);
            level.setRainLevel(0);
            level.updateSkyBrightness();
            boolean strayBurns = false;
            for (int i = 0; i < 600; i++) {
                strayBurns |= (boolean) burns.invoke(stray);
                h.assertTrue(!(boolean) burns.invoke(home), "the village's own never catches the sun");
            }
            h.assertTrue(strayBurns, "another zombie villager in the same sun does");
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        } finally {
            level.setDayTime(time);
            level.setRainLevel(rain);
            level.updateSkyBrightness();
            home.discard();
            stray.discard();
        }
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "power_arena", timeoutTicks = 200)
    public static void aSoulUrnGivesBackALibrarianWhoSellsEyesOfEnder(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ZombieVillager zombie = villageZombie(h, new BlockPos(3, 1, 3), "btcf:librarian");
        // the villager wanders off in the ticks after its cure, so look well past the arena
        AABB area = new AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(24);
        // a name the villager keeps: other tests' villagers can stand inside the search box
        var name = net.minecraft.network.chat.Component.literal("cured-" + zombie.getId());
        zombie.setCustomName(name);
        new UrnEntity(level, zombie.getX(), zombie.getY() + 1, zombie.getZ()).onHit(new EntityHitResult(zombie));
        h.assertTrue(zombie.isConverting(), "the urn starts the cure");
        CompoundTag tag = new CompoundTag();
        zombie.addAdditionalSaveData(tag);
        tag.putInt("ConversionTime", 20); // BTW's 3 to 5 minutes, cut short
        zombie.readAdditionalSaveData(tag);
        h.runAfterDelay(80, () -> {
            List<BtcfVillager> cured = level.getEntitiesOfClass(BtcfVillager.class, area, x -> name.equals(x.getCustomName()));
            try {
                h.assertTrue(cured.size() == 1, "one villager comes back: " + cured.size() + ", zombie " + zombie.getRemovalReason() + " after " + zombie.tickCount + " ticks; villagers anywhere " + level.getEntities((net.minecraft.world.entity.Entity) null, area.inflate(300), e -> e instanceof net.minecraft.world.entity.npc.Villager));
                BtcfVillager v = cured.get(0);
                h.assertTrue("librarian".equals(v.btcfProfessionName()), "still a librarian: " + v.btcfProfessionName());
                h.assertTrue(!v.getOffers().isEmpty(), "with trades");
                v.setVillagerData(v.getVillagerData().setLevel(5));
                v.resetTrades();
                h.assertTrue(v.getOffers().stream().anyMatch(o -> o.getResult().is(Items.ENDER_EYE)),
                        "at the top level it sells Eyes of Ender");
            } finally {
                cured.forEach(e -> e.discard());
                zombie.discard();
            }
            h.succeed();
        });
    }

    // vanilla gives a naturally spawned zombie villager any profession, and only BTW's have trades
    @GameTest(batch = "villagezombies_vanilla", template = "power_arena", timeoutTicks = 200)
    public static void aCuredVanillaProfessionBecomesABtwOne(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        // the job is mapped as the villager loads, before vanilla's brain can wipe a job with no job site
        CompoundTag job = new CompoundTag();
        job.putString("profession", "minecraft:armorer");
        job.putString("type", "minecraft:plains");
        job.putInt("level", 1);
        CompoundTag data = new CompoundTag();
        data.put("VillagerData", job);
        BtcfVillager loaded = BtcfVillagers.VILLAGER.get().create(level);
        loaded.readAdditionalSaveData(data);
        h.assertTrue("blacksmith".equals(loaded.btcfProfessionName()), "an armorer loads as a blacksmith: " + loaded.btcfProfessionName());
        ZombieVillager zombie = villageZombie(h, new BlockPos(3, 1, 3), "minecraft:cartographer");
        AABB area = new AABB(h.absolutePos(new BlockPos(3, 1, 3))).inflate(24);
        // a name the villager keeps: other tests' villagers can stand inside the search box
        var name = net.minecraft.network.chat.Component.literal("cured-" + zombie.getId());
        zombie.setCustomName(name);
        new UrnEntity(level, zombie.getX(), zombie.getY() + 1, zombie.getZ()).onHit(new EntityHitResult(zombie));
        CompoundTag tag = new CompoundTag();
        zombie.addAdditionalSaveData(tag);
        tag.putInt("ConversionTime", 20);
        zombie.readAdditionalSaveData(tag);
        h.runAfterDelay(80, () -> {
            List<BtcfVillager> cured = level.getEntitiesOfClass(BtcfVillager.class, area, x -> name.equals(x.getCustomName()));
            try {
                h.assertTrue(cured.size() == 1, "one villager comes back: " + cured.size());
                BtcfVillager v = cured.get(0);
                h.assertTrue("librarian".equals(v.btcfProfessionName()), "a map maker is BTW's librarian: " + v.btcfProfessionName());
                h.assertTrue(!v.getOffers().isEmpty(), "with trades");
            } finally {
                cured.forEach(e -> e.discard());
                zombie.discard();
            }
            h.succeed();
        });
    }
}
