package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.BloodZombie;
import io.github.neworangecatfish.btcf.mob.ObsidianCreeper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.level.Level;
import io.github.neworangecatfish.btcf.core.nightmare.EclipseLootRules;
import io.github.neworangecatfish.btcf.mob.CreeperGhast;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode drops (numbers from Nightmare Mode 1.1.6 by elmi2305, MIT): blood orbs from mobs a player kills on a Blood
 * Moon, obsidian shards from the Obsidian Creeper, a soul from the Wither.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareDrops {
    private NightmareDrops() {}

    /** Blood orbs one kill gives on a Blood Moon (0 for mobs that give none). Looting adds 0 to looting more. */
    public static int bloodOrbCount(Entity mob, RandomSource random, int looting) {
        int n;
        if (mob instanceof io.github.neworangecatfish.btcf.mite.MiteMob) {
            return 0; // the mobs after MITE drop experience only
        }
        if (mob instanceof BloodZombie) {
            n = random.nextInt(3) + 2;
        } else if (mob instanceof ZombifiedPiglin) {
            n = random.nextInt(6) == 0 ? 1 : 0;
            n += zombieBonus(mob);
        } else if (mob instanceof Zombie) {
            n = random.nextInt(2) + zombieBonus(mob);
        } else if (mob instanceof AbstractSkeleton) {
            n = random.nextInt(3) + skeletonBonus(mob);
        } else if (mob instanceof Creeper || mob instanceof Spider) {
            n = random.nextInt(3);
        } else if (mob instanceof Ghast) {
            n = random.nextInt(3) + 1;
        } else if (mob instanceof EnderMan) {
            n = random.nextInt(4) + 1;
        } else if (mob instanceof net.minecraft.world.entity.animal.Squid) {
            n = random.nextInt(4) + 2;
        } else if (mob instanceof net.minecraft.world.entity.monster.Witch) {
            return io.github.neworangecatfish.btcf.core.nightmare.WitchNightmareRules.bloodOrbs(random.nextInt(9), looting, looting > 0 ? random.nextInt(looting + 1) : 0);
        } else {
            return 0;
        }
        return looting > 0 ? n + random.nextInt(looting + 1) : n;
    }

    /** Extra blood orbs a skeleton carries: 2 for a wither or ender skeleton, 1 for an ice or fire skeleton. */
    public static int skeletonBonus(Entity mob) {
        if (mob instanceof WitherSkeleton) {
            return 2;
        }
        return switch (SkeletonVariants.of(mob)) {
            case ENDER -> 2;
            case ICE, FIRE -> 1;
            default -> 0;
        };
    }

    /** Extra blood orbs a variant zombie carries: 3 for a crystalhead, 1 for a gold axe or steel sword. */
    public static int zombieBonus(Entity mob) {
        if (mob instanceof Zombie z) {
            if (ZombieVariants.isCrystalHead(z) || z.getPassengers().stream().anyMatch(p -> p instanceof net.minecraft.world.entity.boss.enderdragon.EndCrystal)) {
                return 3;
            }
            ItemStack held = z.getMainHandItem();
            if (held.is(net.minecraft.world.item.Items.GOLDEN_AXE)
                    || held.getItem() == io.github.neworangecatfish.btcf.registry.BtcfItems.get("steel_sword")) {
                return 1;
            }
        }
        return 0;
    }

    /** Ender Flesh one eclipsed Shadow Zombie gives: up to 2 rolls (plus looting), each kept two times in three. */
    public static int enderFleshCount(RandomSource random, int looting) {
        int rolls = random.nextInt(3);
        if (looting > 0) {
            rolls += random.nextInt(looting + 1);
        }
        int n = 0;
        for (int i = 0; i < rolls; i++) {
            if (random.nextInt(3) != 0) {
                n++;
            }
        }
        return n;
    }

    /** Darksun fragments one eclipsed Shadow Zombie gives: 1 in 8 per looting roll, and a coin flip stops after a hit. */
    public static int darksunCount(RandomSource random, int looting) {
        int n = 0;
        for (int i = 0; i < looting * 2 + 1; i++) {
            if (random.nextInt(8) == 0) {
                n++;
                if (random.nextBoolean()) {
                    break;
                }
            }
        }
        return n;
    }

    /** Calamari from a squid a player kills: {@code 2 * looting + 1} rolls, each one in {@code 4 + progress}. */
    public static int calamariCount(RandomSource random, int progress, int looting) {
        int n = 0;
        for (int i = 0; i < looting * 2 + 1; i++) {
            if (random.nextInt(4 + progress) == 0) {
                n++;
            }
        }
        return n;
    }

    /** The meals an eclipsed slime may have swallowed. */
    public static final String[] SLIME_FOODS = {"minecraft:cake", "minecraft:pumpkin_pie", "minecraft:cookie", "minecraft:cooked_porkchop",
            "minecraft:cooked_beef", "minecraft:cooked_chicken", "minecraft:cooked_cod", "btcf:cooked_cheval", "btcf:cooked_kebab",
            "btcf:cooked_mutton", "btcf:cooked_mystery_meat", "btcf:cooked_scrambled_eggs", "btcf:cooked_wolf_chop", "btcf:donut",
            "btcf:cooked_carrot", "btcf:chocolate", "minecraft:baked_potato", "btcf:pork_dinner", "btcf:steak_dinner", "btcf:wolf_dinner",
            "btcf:ham_and_eggs", "btcf:chowder", "btcf:hearty_stew", "btcf:chicken_soup", "minecraft:golden_carrot", "minecraft:bread",
            "btcf:tasty_sandwich", "btcf:steak_and_potatoes"};

    /** Two rolls per size, each one in 12, for one of {@link #SLIME_FOODS}. */
    public static java.util.List<ItemStack> slimeFoods(RandomSource random, int size) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        for (int i = 0; i < size * 2; i++) {
            if (random.nextInt(12) == 0) {
                var item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                        new net.minecraft.resources.ResourceLocation(SLIME_FOODS[random.nextInt(SLIME_FOODS.length)]));
                if (item != null && item != net.minecraft.world.item.Items.AIR) {
                    out.add(new ItemStack(item));
                }
            }
        }
        return out;
    }

    /** A zombie in diamond armour drops one diamond whoever kills it (Nightmare Mode). */
    @SubscribeEvent
    public static void diamondArmourDrop(LivingDropsEvent e) {
        if (!e.getEntity().level().isClientSide && NightmareState.enabled() && e.getEntity() instanceof Zombie z && ZombieVariants.wearsDiamond(z)) {
            e.getDrops().add(new ItemEntity(z.level(), z.getX(), z.getY(), z.getZ(), new ItemStack(net.minecraft.world.item.Items.DIAMOND)));
        }
    }

    /** The Wither drops one Wither Soul however it dies (Nightmare Mode). */
    @SubscribeEvent
    public static void witherSoulDrop(LivingDropsEvent e) {
        Entity mob = e.getEntity();
        if (!mob.level().isClientSide && NightmareState.enabled() && mob.getType() == net.minecraft.world.entity.EntityType.WITHER) {
            e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(NightmareItems.WITHER_SOUL.get())));
        }
    }

    /**
     * What comes however the mob died. A silverfish that is not eclipsed gives 1 to 3 clay. A squid's Mysterious Gland comes
     * one time in two (BTW's one in eight is already among its drops, so this adds three in seven); an eclipsed squid gives none,
     * its Void Sack takes that place. Runs after BTW's own drops.
     */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOW)
    public static void anyDeathDrops(LivingDropsEvent e) {
        Entity mob = e.getEntity();
        if (mob.level().isClientSide || !NightmareState.enabled()) {
            return;
        }
        if (mob instanceof Silverfish fish && fish.getType() == net.minecraft.world.entity.EntityType.SILVERFISH && !NightmareMobs.isEclipsed(fish)) {
            e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(),
                    new ItemStack(net.minecraft.world.item.Items.CLAY_BALL, 1 + fish.getRandom().nextInt(3))));
        } else if (mob instanceof net.minecraft.world.entity.animal.Squid squid) {
            net.minecraft.world.item.Item gland = io.github.neworangecatfish.btcf.registry.BtcfItems.get("mysterious_gland");
            if (NightmareMobs.isEclipsed(squid)) {
                e.getDrops().removeIf(drop -> drop.getItem().is(gland));
            } else if (e.getDrops().stream().noneMatch(drop -> drop.getItem().is(gland)) && squid.getRandom().nextInt(7) < 3) {
                e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(gland)));
            }
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        Entity mob = e.getEntity();
        if (mob.level().isClientSide || !NightmareState.enabled() || !(e.getSource().getEntity() instanceof Player)) {
            return;
        }
        if (NightmareState.bloodMoon()) {
            int n = bloodOrbCount(mob, mob.level().random, e.getLootingLevel());
            if (n > 0) {
                e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(NightmareItems.BLOOD_ORB.get(), n)));
            }
        }
        if (mob instanceof io.github.neworangecatfish.btcf.mob.ShadowZombie sz && NightmareMobs.isEclipsed(sz)) {
            int flesh = enderFleshCount(mob.level().random, e.getLootingLevel());
            int sun = darksunCount(mob.level().random, e.getLootingLevel());
            if (flesh > 0) {
                e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(NightmareItems.CHARRED_FLESH.get(), flesh)));
            }
            if (sun > 0) {
                e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(NightmareItems.DARKSUN_FRAGMENT.get(), sun)));
            }
        }
        eclipseDrops(mob, e.getLootingLevel()).forEach(stack ->
                e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), stack)));
        if (mob instanceof net.minecraft.world.entity.animal.Squid) {
            int n = calamariCount(mob.level().random, NightmareState.stage().progress(), e.getLootingLevel());
            if (n > 0) {
                e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), new ItemStack(NightmareItems.CALAMARI.get(), n)));
            }
        }
        if (mob instanceof net.minecraft.world.entity.monster.Slime slime && slime.getType() == net.minecraft.world.entity.EntityType.SLIME
                && NightmareMobs.isEclipsed(slime)) {
            slimeFoods(slime.getRandom(), slime.getSize()).forEach(stack ->
                    e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(), stack)));
        }
        if (mob instanceof ObsidianCreeper) {
            e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(),
                    new ItemStack(NightmareItems.OBSIDIAN_SHARD.get(), mob.level().random.nextInt(4) + 2)));
        }
    }

    /**
     * Extra loot of a mob a player kills: the eclipse fragments and material of an eclipsed mob (animals count while the eclipse
     * lasts), and the Creeper Tears of a Creeper Ghast. The eclipsed Shadow Zombie has its own drops above.
     */
    public static java.util.List<ItemStack> eclipseDrops(Entity mob, int looting) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        if (!(mob instanceof LivingEntity living)) {
            return out;
        }
        RandomSource r = living.getRandom();
        if (mob instanceof CreeperGhast) {
            add(out, NightmareItems.CREEPER_TEAR.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
            return out;
        }
        if (mob instanceof io.github.neworangecatfish.btcf.mob.ShadowZombie
                || !EclipseLootRules.lootOpen(NightmareState.totalEclipse(), NightmareState.stage().progress())) {
            return out;
        }
        boolean animal = NightmareState.eclipse() && EclipseEvents.animalHealthFactor(living) > 0;
        // the source asks the sky, not the mob: a Shadow Blaze, which never spawns eclipsed, drops its rod during an eclipse
        boolean blazeUnderEclipse = mob instanceof Blaze && EclipseBeasts.eclipsed(living);
        if (!animal && !blazeUnderEclipse && !NightmareMobs.isEclipsed(living)) {
            return out;
        }
        add(out, NightmareItems.DARKSUN_FRAGMENT.get(), darksunCount(r, looting));
        int nether = mob.level().dimension() == Level.NETHER ? 4 : 0;
        if (mob instanceof net.minecraft.world.entity.animal.Pig) {
            add(out, NightmareItems.CREEPER_CHOP.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        } else if (mob instanceof net.minecraft.world.entity.animal.Chicken) {
            add(out, NightmareItems.MAGIC_FEATHER.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        } else if (mob instanceof Witch) {
            add(out, NightmareItems.VOID_MEMBRANE.get(), EclipseLootRules.materials(r::nextInt, 5, 1, looting, 3));
        } else if (mob instanceof Zombie) {
            add(out, NightmareItems.DECAYED_FLESH.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        } else if (mob instanceof AbstractSkeleton) {
            add(out, NightmareItems.WITHERED_BONE.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        } else if (mob instanceof Creeper) {
            add(out, NightmareItems.SULFUR.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        } else if (mob instanceof Spider) {
            add(out, NightmareItems.SPIDER_FANGS.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        } else if (mob instanceof Silverfish) {
            add(out, NightmareItems.SILVER_LUMP.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        } else if (mob instanceof Blaze) {
            net.minecraft.world.item.Item rod = switch (NightmareBlazes.variant(mob)) {
                case NightmareBlazes.WATER -> NightmareItems.WATER_ROD.get();
                case NightmareBlazes.SHADOW -> NightmareItems.SHADOW_ROD.get();
                default -> NightmareItems.HELL_FIRE_ROD.get();
            };
            add(out, rod, EclipseLootRules.materials(r::nextInt, 3, nether, looting, 3));
        } else if (mob instanceof Ghast) {
            add(out, NightmareItems.GHAST_TENTACLE.get(), EclipseLootRules.materials(r::nextInt, 6, nether, looting, 2));
        } else if (mob instanceof Squid) {
            add(out, NightmareItems.VOID_SACK.get(), r.nextInt(4) == 0 ? 1 : 0);
        } else if (mob instanceof Chicken) {
            add(out, NightmareItems.MAGIC_FEATHER.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        } else if (mob instanceof AbstractHorse) {
            add(out, NightmareItems.SPEED_COIL.get(), EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        } else if (mob instanceof EnderMan && NightmareState.stage().progress() >= 3) { // eyes only after the dragon
            add(out, net.minecraft.world.item.Items.ENDER_EYE, EclipseLootRules.materials(r::nextInt, 3, 0, looting, 3));
        }
        return out;
    }

    private static void add(java.util.List<ItemStack> out, net.minecraft.world.item.Item item, int count) {
        if (count > 0) {
            out.add(new ItemStack(item, count));
        }
    }
}
