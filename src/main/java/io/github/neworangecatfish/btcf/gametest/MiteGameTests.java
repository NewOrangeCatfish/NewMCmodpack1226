package io.github.neworangecatfish.btcf.gametest;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.config.BtcfConfig;
import io.github.neworangecatfish.btcf.core.mite.EarthKind;
import io.github.neworangecatfish.btcf.core.mite.MiteRules;
import io.github.neworangecatfish.btcf.mite.AcidCube;
import io.github.neworangecatfish.btcf.mite.BoneLord;
import io.github.neworangecatfish.btcf.mite.EarthElemental;
import io.github.neworangecatfish.btcf.mite.FireElemental;
import io.github.neworangecatfish.btcf.mite.Ghoul;
import io.github.neworangecatfish.btcf.mite.Hellhound;
import io.github.neworangecatfish.btcf.mite.MiteMobs;
import io.github.neworangecatfish.btcf.mite.PhaseSpider;
import io.github.neworangecatfish.btcf.mite.Shadow;
import io.github.neworangecatfish.btcf.mite.SnuffLightGoal;
import io.github.neworangecatfish.btcf.mite.VampireBat;
import io.github.neworangecatfish.btcf.mite.Wight;
import io.github.neworangecatfish.btcf.mite.WoodSpider;
import io.github.neworangecatfish.btcf.nightmare.NightmareMobs;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The mobs after MITE. Lights and config switches have batches of their own. */
@GameTestHolder(BtcfInfo.MOD_ID)
@PrefixGameTestTemplate(false)
public class MiteGameTests {
    private static final String BATCH = "mite";
    private static final BlockPos AT = new BlockPos(2, 2, 2);

    private static void floor(GameTestHelper h) {
        for (int x = 0; x < 6; x++) {
            for (int z = 0; z < 6; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    private static List<EntityType<? extends Mob>> all() {
        return List.of(MiteMobs.GHOUL.get(), MiteMobs.WIGHT.get(), MiteMobs.REVENANT.get(), MiteMobs.SHADOW.get(),
                MiteMobs.INVISIBLE_STALKER.get(), MiteMobs.HELLHOUND.get(), MiteMobs.WOOD_SPIDER.get(), MiteMobs.PHASE_SPIDER.get(),
                MiteMobs.VAMPIRE_BAT.get(), MiteMobs.GIANT_VAMPIRE_BAT.get(), MiteMobs.NIGHTWING.get(), MiteMobs.FIRE_ELEMENTAL.get(),
                MiteMobs.EARTH_ELEMENTAL.get(), MiteMobs.BONE_LORD.get(), MiteMobs.JELLY.get(), MiteMobs.BLOB.get(),
                MiteMobs.OOZE.get(), MiteMobs.PUDDING.get());
    }

    private static Player playerWith(GameTestHelper h, ItemStack held) {
        Player player = h.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.MAINHAND, held);
        return player;
    }

    private static boolean strikes(GameTestHelper h, Mob mob, ItemStack held) {
        mob.invulnerableTime = 0;
        return mob.hurt(h.getLevel().damageSources().playerAttack(playerWith(h, held)), 2.0F);
    }

    private static ItemStack enchanted() {
        ItemStack sword = new ItemStack(Items.WOODEN_SWORD);
        sword.enchant(Enchantments.SHARPNESS, 1);
        return sword;
    }

    /** All eighteen spawn, run their AI for two seconds and are still there. */
    @GameTest(batch = BATCH, template = "empty")
    public static void everyMiteMobSpawnsAndRuns(GameTestHelper h) {
        floor(h);
        List<Mob> mobs = new ArrayList<>();
        int i = 0;
        for (EntityType<? extends Mob> type : all()) {
            Mob mob = h.spawn(type, new BlockPos(i % 5, 2, i / 5));
            mob.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
            h.assertTrue(mob.getMaxHealth() >= 1.0F, "health of " + type);
            h.assertTrue(type.getCategory() == MobCategory.MONSTER, "a monster: " + type);
            mobs.add(mob);
            i++;
        }
        h.runAfterDelay(40, () -> {
            for (Mob mob : mobs) {
                h.assertTrue(mob.isAlive(), "still alive: " + mob.getType());
                mob.discard();
            }
            h.succeed();
        });
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void wightFallsOnlyToSpecialWeapons(GameTestHelper h) {
        floor(h);
        Wight wight = h.spawnWithNoFreeWill(MiteMobs.WIGHT.get(), AT);
        h.assertFalse(strikes(h, wight, ItemStack.EMPTY), "a bare hand passes through");
        h.assertFalse(strikes(h, wight, new ItemStack(Items.DIAMOND_SWORD)), "a plain diamond sword passes through");
        h.assertTrue(wight.getHealth() == wight.getMaxHealth(), "untouched");
        h.assertTrue(strikes(h, wight, enchanted()), "an enchanted sword bites");
        h.assertTrue(strikes(h, wight, new ItemStack(BtcfItems.get("steel_sword"))), "soulforged steel bites");
        ItemStack tinkers = new ItemStack(Items.IRON_SWORD);
        net.minecraft.nbt.ListTag modifiers = new net.minecraft.nbt.ListTag();
        net.minecraft.nbt.CompoundTag smite = new net.minecraft.nbt.CompoundTag();
        smite.putString("name", "tconstruct:smite");
        modifiers.add(smite);
        tinkers.getOrCreateTag().put("tic_modifiers", modifiers);
        h.assertTrue(strikes(h, wight, tinkers), "a Tinkers' Smite tool bites");
        wight.invulnerableTime = 0;
        h.assertTrue(wight.hurt(h.getLevel().damageSources().onFire(), 1.0F), "fire burns it");
        Player archer = playerWith(h, new ItemStack(Items.BOW));
        Arrow arrow = new Arrow(h.getLevel(), archer);
        wight.invulnerableTime = 0;
        h.assertFalse(wight.hurt(h.getLevel().damageSources().arrow(arrow, archer), 3.0F), "a plain bow's arrow passes through");
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(Enchantments.POWER_ARROWS, 1);
        archer.setItemSlot(EquipmentSlot.MAINHAND, bow);
        h.assertTrue(wight.hurt(h.getLevel().damageSources().arrow(arrow, archer), 3.0F), "an enchanted bow's arrow bites");
        wight.discard();
        h.succeed();
    }

    /** The owner left MITE's experience rules out: a touch weakens, and drains a level only when switched on. */
    @GameTest(batch = BATCH, template = "empty")
    public static void wightWeakensAndDrainsOnlyWhenSwitchedOn(GameTestHelper h) {
        floor(h);
        Wight wight = h.spawnWithNoFreeWill(MiteMobs.WIGHT.get(), AT);
        h.assertFalse(BtcfConfig.miteWightDrainsLevels(), "the drain is off by default");
        Player player = h.makeMockPlayer();
        player.giveExperienceLevels(5);
        wight.touch(player, BtcfConfig.miteWightDrainsLevels());
        h.assertTrue(player.experienceLevel == 5 && player.hasEffect(MobEffects.WEAKNESS), "weakened, levels kept");
        wight.touch(player, true);
        h.assertTrue(player.experienceLevel == 4, "switched on: one level gone");
        wight.discard();
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void earthElementalFallsOnlyToTheRightTool(GameTestHelper h) {
        floor(h);
        EarthElemental rock = h.spawnWithNoFreeWill(MiteMobs.EARTH_ELEMENTAL.get(), AT);
        rock.setKind(EarthKind.STONE);
        h.assertFalse(strikes(h, rock, new ItemStack(Items.DIAMOND_SWORD)), "a sword glances off stone");
        h.assertTrue(strikes(h, rock, new ItemStack(Items.IRON_PICKAXE)), "a pickaxe bites stone");
        rock.setKind(EarthKind.OBSIDIAN);
        h.assertFalse(strikes(h, rock, new ItemStack(Items.IRON_PICKAXE)), "iron does not mine obsidian");
        h.assertTrue(strikes(h, rock, new ItemStack(Items.DIAMOND_PICKAXE)), "diamond does");
        rock.setKind(EarthKind.CLAY);
        h.assertTrue(strikes(h, rock, new ItemStack(Items.IRON_SHOVEL)), "a shovel bites clay");
        h.assertFalse(strikes(h, rock, new ItemStack(Items.DIAMOND_SWORD)), "a sword does not");
        rock.discard();
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void earthElementalDigsThroughRock(GameTestHelper h) {
        floor(h);
        EarthElemental rock = h.spawnWithNoFreeWill(MiteMobs.EARTH_ELEMENTAL.get(), AT);
        h.setBlock(AT.east(), Blocks.STONE);
        h.setBlock(AT.east().above(), Blocks.STONE);
        Cow beyond = h.spawnWithNoFreeWill(EntityType.COW, AT.east(3));
        h.assertTrue(rock.digToward(beyond), "broke something");
        h.assertBlockPresent(Blocks.AIR, AT.east());
        h.assertBlockPresent(Blocks.AIR, AT.east().above());
        rock.discard();
        beyond.discard();
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void fireElementalFearsWaterAndEnchantment(GameTestHelper h) {
        floor(h);
        FireElemental fire = h.spawnWithNoFreeWill(MiteMobs.FIRE_ELEMENTAL.get(), AT);
        h.assertFalse(strikes(h, fire, new ItemStack(Items.DIAMOND_SWORD)), "a plain sword does nothing");
        h.assertTrue(strikes(h, fire, enchanted()), "an enchanted one does");
        fire.invulnerableTime = 0;
        float before = fire.getHealth();
        Player player = playerWith(h, new ItemStack(Items.WATER_BUCKET));
        player.getAbilities().instabuild = false;
        fire.interact(player, InteractionHand.MAIN_HAND);
        h.assertTrue(fire.getHealth() <= before - FireElemental.BUCKET_DAMAGE + 0.01F, "a bucket of water hurts: " + fire.getHealth());
        h.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the bucket is empty now");
        fire.discard();
        h.succeed();
    }

    /** Jelly eats leather, ooze eats iron but not diamond, and acid stops one short of destroying anything. */
    @GameTest(batch = BATCH, template = "empty")
    public static void acidWearsGearButNeverDestroysIt(GameTestHelper h) {
        floor(h);
        AcidCube jelly = h.spawnWithNoFreeWill(MiteMobs.JELLY.get(), AT);
        AcidCube ooze = h.spawnWithNoFreeWill(MiteMobs.OOZE.get(), AT.east(2));
        h.assertTrue(jelly.eats(new ItemStack(Items.LEATHER_BOOTS)) && !jelly.eats(new ItemStack(Items.IRON_BOOTS)),
                "jelly eats leather only");
        h.assertTrue(ooze.eats(new ItemStack(Items.IRON_BOOTS)) && !ooze.eats(new ItemStack(Items.DIAMOND_BOOTS))
                && !ooze.eats(new ItemStack(Items.GOLDEN_BOOTS)) && !ooze.eats(new ItemStack(BtcfItems.get("plate_boots"))),
                "ooze eats iron, not gold, diamond or soulforged");
        Player player = h.makeMockPlayer();
        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        boots.setDamageValue(boots.getMaxDamage() - 3);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        for (int i = 0; i < 5; i++) {
            ooze.corrode(player);
        }
        ItemStack after = player.getItemBySlot(EquipmentSlot.FEET);
        h.assertTrue(!after.isEmpty() && after.getDamageValue() == after.getMaxDamage() - 1, "one point left: " + after);
        jelly.discard();
        ooze.discard();
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void oozeAndPuddingShrugOffMundaneWeapons(GameTestHelper h) {
        floor(h);
        AcidCube ooze = h.spawnWithNoFreeWill(MiteMobs.OOZE.get(), AT);
        AcidCube pudding = h.spawnWithNoFreeWill(MiteMobs.PUDDING.get(), AT.east(2));
        ooze.setSize(4, true);
        pudding.setSize(4, true);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        h.assertFalse(strikes(h, ooze, sword), "ooze: no");
        h.assertFalse(strikes(h, pudding, new ItemStack(Items.STONE_SWORD)), "pudding: no");
        ooze.invulnerableTime = 0;
        h.assertFalse(ooze.hurt(h.getLevel().damageSources().inFire(), 1.0F), "ooze ignores fire");
        h.assertTrue(ooze.hurt(h.getLevel().damageSources().lava(), 1.0F), "but not lava");
        pudding.invulnerableTime = 0;
        h.assertTrue(pudding.hurt(h.getLevel().damageSources().inFire(), 1.0F), "pudding burns");
        h.assertTrue(strikes(h, pudding, enchanted()), "enchantment reaches it");
        ooze.discard();
        pudding.discard();
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void ghoulHoundAndBatDoWhatTheyDo(GameTestHelper h) {
        floor(h);
        Ghoul ghoul = h.spawnWithNoFreeWill(MiteMobs.GHOUL.get(), AT);
        Player player = h.makeMockPlayer();
        ghoul.paralyse(player);
        h.assertTrue(player.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == Ghoul.PARALYSIS_AMPLIFIER, "paralysed");
        Hellhound hound = h.spawnWithNoFreeWill(MiteMobs.HELLHOUND.get(), AT.south(3));
        Cow cow = h.spawnWithNoFreeWill(EntityType.COW, AT.east(3));
        hound.breathe(cow);
        h.assertTrue(cow.getRemainingFireTicks() > 0, "the breath sets alight");
        cow.clearFire();
        cow.invulnerableTime = 0;
        cow.setHealth(cow.getMaxHealth());
        VampireBat bat = h.spawnWithNoFreeWill(MiteMobs.GIANT_VAMPIRE_BAT.get(), AT.south());
        bat.setHealth(5.0F);
        h.assertTrue(bat.doHurtTarget(cow), "the bite lands");
        h.assertTrue(bat.getHealth() > 5.0F, "and heals the bat: " + bat.getHealth());
        for (Entity e : List.of(ghoul, hound, cow, bat)) {
            e.discard();
        }
        h.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void phaseSpiderSteps(GameTestHelper h) {
        floor(h);
        PhaseSpider spider = h.spawnWithNoFreeWill(MiteMobs.PHASE_SPIDER.get(), new BlockPos(0, 2, 0));
        BlockPos center = h.absolutePos(new BlockPos(3, 2, 3));
        h.assertTrue(spider.phaseNear(center, 1, 2), "found room");
        h.assertTrue(spider.blockPosition().distManhattan(center) <= 6, "near the spot asked for: " + spider.blockPosition());
        spider.discard();
        h.succeed();
    }

    @GameTest(batch = "mite_lord", template = "empty")
    public static void boneLordCallsNoMoreThanEight(GameTestHelper h) {
        floor(h);
        BoneLord lord = h.spawnWithNoFreeWill(MiteMobs.BONE_LORD.get(), new BlockPos(2, 2, 2));
        ServerLevel level = h.getLevel();
        int came = 0;
        for (int i = 0; i < 20; i++) {
            came += lord.summon(level);
        }
        h.assertTrue(came == MiteRules.BONE_LORD_SUMMONS, "eight in all, got " + came);
        var skeletons = level.getEntitiesOfClass(net.minecraft.world.entity.monster.AbstractSkeleton.class,
                lord.getBoundingBox().inflate(4.0), s -> s.getPersistentData().getBoolean(BoneLord.SUMMONED));
        lord.rally();
        h.assertTrue(skeletons.stream().allMatch(s -> s.hasEffect(MobEffects.MOVEMENT_SPEED)), "they are rallied");
        skeletons.forEach(Entity::discard);
        lord.discard();
        h.succeed();
    }

    /** Nightmare's stat rules for spiders must not overwrite the small one's health. */
    @GameTest(batch = BATCH, template = "empty")
    public static void nightmareStatsLeaveMiteMobsAlone(GameTestHelper h) {
        floor(h);
        WoodSpider spider = h.spawnWithNoFreeWill(MiteMobs.WOOD_SPIDER.get(), AT);
        NightmareMobs.apply(spider, 3, true);
        NightmareMobs.applyEclipse(spider);
        h.assertTrue(spider.getMaxHealth() == 8.0F, "health " + spider.getMaxHealth());
        spider.discard();
        h.succeed();
    }

    /** A shadow walks to a torch and puts it out; the torch drops. */
    @GameTest(batch = "mite_shadow", template = "empty", timeoutTicks = 900)
    public static void shadowPutsOutTheTorch(GameTestHelper h) {
        floor(h);
        BlockPos torch = new BlockPos(5, 2, 2);
        h.setBlock(torch, Blocks.TORCH);
        Shadow shadow = h.spawn(MiteMobs.SHADOW.get(), new BlockPos(0, 2, 2));
        h.succeedWhen(() -> {
            h.assertBlockPresent(Blocks.AIR, torch);
            h.assertTrue(!shadow.isRemoved(), "the shadow is there");
        });
    }

    @GameTest(batch = "mite_shadow2", template = "empty")
    public static void snuffedPumpkinKeepsItsFace(GameTestHelper h) {
        floor(h);
        h.setBlock(AT, Blocks.JACK_O_LANTERN);
        Shadow shadow = h.spawnWithNoFreeWill(MiteMobs.SHADOW.get(), AT.south(2));
        BlockPos abs = h.absolutePos(AT);
        h.assertTrue(SnuffLightGoal.findLight(h.getLevel(), shadow.blockPosition()) != null, "seen");
        h.assertTrue(SnuffLightGoal.snuff(h.getLevel(), abs, shadow), "put out");
        h.assertBlockPresent(Blocks.CARVED_PUMPKIN, AT);
        shadow.discard();
        h.succeed();
    }

    private static boolean rule(GameTestHelper h, EntityType<? extends Mob> type, BlockPos abs) {
        // chunk generation as the reason: the Bone Lord's look around for another lord would see other tests' lords
        return SpawnPlacements.checkSpawnRules(type, h.getLevel(), MobSpawnType.CHUNK_GENERATION, abs, h.getLevel().getRandom());
    }

    /** In a sealed dark room at the bottom of the world the overworld mobs may spawn, and none may with the switch off. */
    @GameTest(batch = "mite_rules", template = "empty", timeoutTicks = 400)
    public static void spawnRulesFollowDarknessAndTheSwitch(GameTestHelper h) {
        for (int x = 0; x < 5; x++) {
            for (int y = 1; y < 6; y++) {
                for (int z = 0; z < 5; z++) {
                    boolean shell = x == 0 || x == 4 || y == 1 || y == 5 || z == 0 || z == 4;
                    h.setBlock(new BlockPos(x, y, z), shell ? Blocks.STONE : Blocks.AIR);
                }
            }
        }
        BlockPos abs = h.absolutePos(new BlockPos(2, 2, 2));
        List<EntityType<? extends Mob>> dark = List.of(MiteMobs.GHOUL.get(), MiteMobs.WIGHT.get(), MiteMobs.REVENANT.get(),
                MiteMobs.SHADOW.get(), MiteMobs.INVISIBLE_STALKER.get(), MiteMobs.PHASE_SPIDER.get(), MiteMobs.VAMPIRE_BAT.get(),
                MiteMobs.GIANT_VAMPIRE_BAT.get(), MiteMobs.NIGHTWING.get(), MiteMobs.EARTH_ELEMENTAL.get(), MiteMobs.BONE_LORD.get(),
                MiteMobs.JELLY.get(), MiteMobs.BLOB.get(), MiteMobs.OOZE.get(), MiteMobs.PUDDING.get());
        ForgeConfigSpec.BooleanValue enabled = (ForgeConfigSpec.BooleanValue) BtcfConfig.SERVER_SPEC.getValues().get("mite.enabled");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(h.getLevel().getBrightness(LightLayer.SKY, abs) == 0
                && h.getLevel().getBrightness(LightLayer.BLOCK, abs) == 0, "waiting for the dark"))
                .thenExecute(() -> {
                    boolean old = enabled.get();
                    try {
                        h.assertTrue(abs.getY() < -20, "deep enough for all of them: " + abs.getY());
                        for (EntityType<? extends Mob> type : dark) {
                            h.assertTrue(rule(h, type, abs), "may spawn: " + type);
                        }
                        h.assertFalse(rule(h, MiteMobs.WOOD_SPIDER.get(), abs), "no wood spider on bare stone");
                        h.assertFalse(rule(h, MiteMobs.FIRE_ELEMENTAL.get(), abs), "no fire elemental out of lava");
                        enabled.set(false);
                        for (EntityType<? extends Mob> type : dark) {
                            h.assertFalse(rule(h, type, abs), "switched off: " + type);
                        }
                    } finally {
                        enabled.set(old);
                    }
                }).thenSucceed();
    }

    /** The biome modifiers put them into the spawn lists. */
    @GameTest(batch = BATCH, template = "empty")
    public static void biomesListTheMiteMobs(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        for (EntityType<? extends Mob> type : all()) {
            boolean listed = biomes.stream().anyMatch(biome -> biome.getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
                    .anyMatch(spawn -> spawn.type == type));
            h.assertTrue(listed, "no biome lists " + type);
        }
        h.succeed();
    }
}
