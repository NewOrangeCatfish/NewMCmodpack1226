package io.github.neworangecatfish.btcf.nightmare;

import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.core.nightmare.ZombieVariantRules;
import io.github.neworangecatfish.btcf.core.nightmare.ZombieVariantRules.Loadout;
import io.github.neworangecatfish.btcf.core.nightmare.ZombieVariantRules.Rolls;
import io.github.neworangecatfish.btcf.core.nightmare.ZombieVariantRules.Special;
import io.github.neworangecatfish.btcf.mob.BtcfMobs;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Nightmare Mode zombie variants (Nightmare Mode 1.1.6 by elmi2305, MIT; new code, odds and numbers in
 * {@link ZombieVariantRules}). A new plain zombie rolls once when it joins the level: it may be swapped for a crystalhead (a black
 * zombie with an End crystal on its head) or a Shadow Zombie, or it may be given a loadout (bone club, wooden sword, cave raider,
 * piglin, tank, steel sword, diamond armour, pumpkin head). The kind is kept in the persistent data tag {@code btcf_nm_zvariant}.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class ZombieVariants {
    public static final String TAG = "btcf_nm_zvariant";
    /** Colour of the crystalhead's wool (source value 1052688, 0x101010). */
    public static final int BLACK = 0x101010;

    private ZombieVariants() {}

    public static String kind(net.minecraft.world.entity.Entity zombie) {
        return zombie.getPersistentData().getString(TAG);
    }

    public static boolean isCrystalHead(net.minecraft.world.entity.Entity zombie) {
        return "crystalhead".equals(kind(zombie));
    }

    private static Rolls rolls(RandomSource random) {
        return new Rolls() {
            @Override
            public int nextInt(int bound) {
                return random.nextInt(bound);
            }

            @Override
            public float nextFloat() {
                return random.nextFloat();
            }
        };
    }

    /**
     * Rolls the variant of a zombie that is just joining the level. Returns true when the zombie was swapped for a Shadow Zombie
     * (the caller cancels the join); otherwise the zombie was changed in place.
     */
    public static boolean onSpawn(Zombie zombie, ServerLevel level) {
        return onSpawn(zombie, level, rolls(zombie.getRandom()));
    }

    public static boolean onSpawn(Zombie zombie, ServerLevel level, Rolls r) {
        if (zombie.getType() != EntityType.ZOMBIE || !kind(zombie).isEmpty()) {
            return false;
        }
        int p = NightmareState.stage().progress();
        boolean bm = NightmareState.bloodMoon();
        boolean eclipse = NightmareMobs.isEclipsed(zombie);
        boolean evolved = NightmareState.evolvedMobs();
        double nite = NiteMode.mobMultiplier(zombie);
        Special special = ZombieVariantRules.special(p, bm, eclipse, evolved, nite, r);
        if (special == Special.SHADOW && !io.github.neworangecatfish.btcf.underworld.PortalCoreBlockEntity.isWaveMob(zombie)) {
            var shadow = BtcfMobs.SHADOW_ZOMBIE.get().create(level);
            if (shadow != null) {
                shadow.moveTo(zombie.getX(), zombie.getY(), zombie.getZ(), zombie.getYRot(), zombie.getXRot());
                shadow.getPersistentData().putString(TAG, "shadow");
                level.addFreshEntity(shadow);
                return true;
            }
            return false;
        }
        if (special == Special.CRYSTAL_HEAD) {
            makeCrystalHead(zombie, level);
            return false;
        }
        boolean[] free = new boolean[4];
        EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (int i = 0; i < 4; i++) {
            free[i] = zombie.getItemBySlot(slots[i]).isEmpty();
        }
        Loadout l = ZombieVariantRules.loadout(p, bm, eclipse, evolved, nite, zombie.getY(), free, r);
        applyLoadout(zombie, l, slots, p, bm, nite);
        zombie.getPersistentData().putString(TAG, l.kind());
        return false;
    }

    private static ItemStack weapon(ZombieVariantRules.Weapon w) {
        return switch (w) {
            case BONE_CLUB -> new ItemStack(BtcfItems.get("bone_club"));
            case WOOD_SWORD -> new ItemStack(Items.WOODEN_SWORD);
            case STONE_PICKAXE -> new ItemStack(Items.STONE_PICKAXE);
            case STONE_SWORD -> new ItemStack(Items.STONE_SWORD);
            case GOLD_AXE -> new ItemStack(Items.GOLDEN_AXE);
            case DIAMOND_SWORD -> new ItemStack(Items.DIAMOND_SWORD);
            case STEEL_SWORD -> new ItemStack(BtcfItems.get("steel_sword"));
            default -> ItemStack.EMPTY;
        };
    }

    private static void applyLoadout(Zombie z, Loadout l, EquipmentSlot[] slots, int p, boolean bm, double nite) {
        if (l.weapon != ZombieVariantRules.Weapon.NONE) {
            z.setItemSlot(EquipmentSlot.MAINHAND, weapon(l.weapon));
            z.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        } else if (z.getMainHandItem().is(Items.IRON_SWORD)) {
            NightmareMobs.setBase(z, Attributes.ATTACK_DAMAGE, ZombieVariantRules.ironSwordDamage(p, bm, nite));
        }
        if (l.leatherArmour) {
            ItemStack[] leather = {new ItemStack(Items.LEATHER_BOOTS), new ItemStack(Items.LEATHER_LEGGINGS),
                    new ItemStack(Items.LEATHER_CHESTPLATE), new ItemStack(Items.LEATHER_HELMET)};
            for (int i = 0; i < 4; i++) {
                if (z.getItemBySlot(slots[i]).isEmpty()) {
                    leather[i].setDamageValue(z.getRandom().nextInt(Math.max(1, leather[i].getMaxDamage())));
                    z.setItemSlot(slots[i], leather[i]);
                    z.setDropChance(slots[i], 0.0F);
                }
            }
        }
        if (l.goldHelmet) {
            z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
            z.setDropChance(EquipmentSlot.HEAD, 0.0F);
        }
        if (l.pumpkin) {
            z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(BtcfItems.get("carved_pumpkin")));
            z.setDropChance(EquipmentSlot.HEAD, 0.0F);
        }
        net.minecraft.world.item.Item[] diamond = {Items.DIAMOND_BOOTS, Items.DIAMOND_LEGGINGS, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_HELMET};
        for (int i = 0; i < 4; i++) {
            if (l.diamond[i]) {
                z.setItemSlot(slots[i], new ItemStack(diamond[i]));
                z.setDropChance(slots[i], 0.0F);
            }
        }
        if (!Double.isNaN(l.damage)) {
            NightmareMobs.setBase(z, Attributes.ATTACK_DAMAGE, l.damage);
        }
        if (!Double.isNaN(l.health)) {
            NightmareMobs.setBase(z, Attributes.MAX_HEALTH, l.health);
            z.setHealth(z.getMaxHealth());
        }
        if (!Double.isNaN(l.speed)) {
            NightmareMobs.setBase(z, Attributes.MOVEMENT_SPEED, l.speed);
        }
        if (!Double.isNaN(l.follow)) {
            NightmareMobs.setBase(z, Attributes.FOLLOW_RANGE, l.follow);
        }
        if (!Double.isNaN(l.armor)) {
            NightmareMobs.setBase(z, Attributes.ARMOR, l.armor);
        }
    }

    /** A black zombie with a skull and wool armour that carries an End crystal on its head and runs at the nearest player. */
    private static void makeCrystalHead(Zombie z, ServerLevel level) {
        z.getPersistentData().putString(TAG, "crystalhead");
        z.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.WITHER_SKELETON_SKULL));
        z.setItemSlot(EquipmentSlot.FEET, black(new ItemStack(BtcfItems.get("wool_boots"))));
        z.setItemSlot(EquipmentSlot.LEGS, black(new ItemStack(BtcfItems.get("wool_leggings"))));
        z.setItemSlot(EquipmentSlot.CHEST, black(new ItemStack(BtcfItems.get("wool_chest"))));
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            z.setDropChance(slot, 0.0F);
        }
        NightmareMobs.setBase(z, Attributes.MOVEMENT_SPEED, ZombieVariantRules.CRYSTAL_HEAD_SPEED);
        Player nearest = level.getNearestPlayer(z, ZombieVariantRules.CRYSTAL_HEAD_TARGET_RANGE);
        if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
            z.setTarget(nearest);
        }
        // the zombie is not in the level yet while its join event runs
        level.getServer().execute(() -> {
            if (z.isAlive() && z.level() == level && z.getPassengers().isEmpty()) {
                EndRules.mountCrystal(level, z);
            }
        });
    }

    private static ItemStack black(ItemStack stack) {
        CompoundTag display = stack.getOrCreateTagElement("display");
        display.putInt("color", BLACK);
        return stack;
    }

    /** Persistent flag on a crystal that rides a zombie's head. */
    public static final String CRYSTAL_TAG = "btcf_nm_head_crystal";
    private static final java.util.Set<EndCrystal> HEAD_CRYSTALS = java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

    /** Forgets the crystals of a server that has stopped. */
    public static void clearTracked() {
        HEAD_CRYSTALS.clear();
    }

    /** Marks a crystal that was mounted on a zombie so a tick check can remove it once its zombie is gone. */
    public static void trackCrystal(EndCrystal crystal) {
        crystal.getPersistentData().putBoolean(CRYSTAL_TAG, true);
        HEAD_CRYSTALS.add(crystal);
    }

    @SubscribeEvent
    public static void crystalJoins(EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getEntity() instanceof EndCrystal c && c.getPersistentData().getBoolean(CRYSTAL_TAG)) {
            HEAD_CRYSTALS.add(c);
        }
    }

    /**
     * The crystal does not outlive its zombie, however the zombie goes (killed, despawned): the game drops a passenger before any
     * event can see it, so a check every 10 ticks removes a head crystal that rides nothing. Chunk unloads keep both.
     */
    @SubscribeEvent
    public static void crystalCheck(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.getServer().getTickCount() % 10 != 0) {
            return;
        }
        for (EndCrystal c : List.copyOf(HEAD_CRYSTALS)) {
            if (c.isRemoved()) {
                HEAD_CRYSTALS.remove(c);
            } else if (c.getVehicle() == null && c.tickCount > 5) {
                HEAD_CRYSTALS.remove(c);
                c.discard();
            }
        }
    }

    /** True if this zombie wears at least one piece of diamond armour (it then drops one diamond). */
    public static boolean wearsDiamond(net.minecraft.world.entity.LivingEntity mob) {
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
            ItemStack s = mob.getItemBySlot(slot);
            if (s.getItem() instanceof ArmorItem a && a.getMaterial() == net.minecraft.world.item.ArmorMaterials.DIAMOND) {
                return true;
            }
        }
        return false;
    }
}
