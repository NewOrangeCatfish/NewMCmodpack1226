package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.mob.BloodZombie;
import io.github.neworangecatfish.btcf.mob.ObsidianCreeper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Nightmare Mode drops (numbers from Nightmare Mode 1.1.6 by elmi2305, MIT): blood orbs from mobs a player kills on a Blood
 * Moon, obsidian shards from the Obsidian Creeper.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareDrops {
    private NightmareDrops() {}

    /** Blood orbs one kill gives on a Blood Moon (0 for mobs that give none). Looting adds 0 to looting more. */
    public static int bloodOrbCount(Entity mob, RandomSource random, int looting) {
        int n;
        if (mob instanceof BloodZombie) {
            n = random.nextInt(3) + 2;
        } else if (mob instanceof ZombifiedPiglin) {
            n = random.nextInt(6) == 0 ? 1 : 0;
            n += zombieBonus(mob);
        } else if (mob instanceof Zombie) {
            n = random.nextInt(2) + zombieBonus(mob);
        } else if (mob instanceof Skeleton || mob instanceof Creeper || mob instanceof Spider) {
            n = random.nextInt(3);
        } else if (mob instanceof EnderMan) {
            n = random.nextInt(4) + 1;
        } else {
            return 0;
        }
        return looting > 0 ? n + random.nextInt(looting + 1) : n;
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

    /** A zombie in diamond armour drops one diamond whoever kills it (Nightmare Mode). */
    @SubscribeEvent
    public static void diamondArmourDrop(LivingDropsEvent e) {
        if (!e.getEntity().level().isClientSide && NightmareState.enabled() && e.getEntity() instanceof Zombie z && ZombieVariants.wearsDiamond(z)) {
            e.getDrops().add(new ItemEntity(z.level(), z.getX(), z.getY(), z.getZ(), new ItemStack(net.minecraft.world.item.Items.DIAMOND)));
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
        if (mob instanceof ObsidianCreeper) {
            e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(),
                    new ItemStack(NightmareItems.OBSIDIAN_SHARD.get(), mob.level().random.nextInt(4) + 2)));
        }
    }
}
