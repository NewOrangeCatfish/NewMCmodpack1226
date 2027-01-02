package io.github.neworangecatfish.btcf.nightmare;

import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.nbt.CompoundTag;
import io.github.neworangecatfish.btcf.BtcfInfo;
import io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi;
import io.github.neworangecatfish.btcf.core.nightmare.SinRules;
import io.github.neworangecatfish.btcf.item.ClubItem;
import io.github.neworangecatfish.btcf.mob.ShadowZombie;
import io.github.neworangecatfish.btcf.villager.BtcfVillager;
import java.util.List;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Nightmare Mode achievements that need more than "got this item" or "killed that mob": each handler fires the
 * {@code nm_<id>} event of one row of docs/nightmare-advancements.md. The advancements check their own parents, so firing is
 * harmless when Nightmare Mode is off or the parents are missing.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID)
public final class NightmareAchievementHooks {
    private NightmareAchievementHooks() {}

    private static final String SNOWBALLED_BY = "btcf_nm_snowballer", SNOWBALLED_AT = "btcf_nm_snowballed";
    private static final String SLEPT = "btcf_nm_slept", UNARMOURED = "btcf_nm_unarmoured", RAW_HIT = "btcf_nm_raw_hit";

    private static final List<String> SINS = List.of("greed", "pride", "lust", "sloth", "gluttony", "wrath", "envy");
    private static final List<String> BEACONS = List.of("beacon_gold", "beacon_hellfire", "beacon_diamond", "beacon_dung", "beacon_emerald",
            "beacon_ender_block", "beacon_glass", "beacon_glowstone", "beacon_lapis", "beacon_iron", "beacon_spider");

    private static void fire(ServerPlayer p, String id) {
        BtcfAdvancementApi.fire(p, "nm_" + id);
    }

    /** The source's eclipsed mob: an eclipse is on, or the mob was made by one; never in the End. */
    static boolean eclipsed(LivingEntity mob) {
        return mob.level().dimension() != Level.END && (NightmareState.eclipse() || NightmareMobs.isEclipsed(mob));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (event.getSource().is(DamageTypes.FALL) && dead.getPersistentData().hasUUID(SNOWBALLED_BY)
                && dead.level().getGameTime() - dead.getPersistentData().getLong(SNOWBALLED_AT) < 60
                && dead.level().getPlayerByUUID(dead.getPersistentData().getUUID(SNOWBALLED_BY)) instanceof ServerPlayer thrower) {
            fire(thrower, "snowball_mob_kill");
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || dead == p) {
            return;
        }
        for (ItemStack worn : dead.getAllSlots()) {
            if (isIronGear(worn)) {
                fire(p, "iron_zombie");
                break;
            }
        }
        if (dead instanceof WitherSkeleton && dead.level().dimension() == Level.OVERWORLD) {
            fire(p, "kill_wither_strata_3");
        }
        if (dead instanceof Animal) {
            if (p.getMainHandItem().getItem() instanceof ClubItem) {
                fire(p, "kill_animal");
            }
            if (eclipsed(dead)) {
                fire(p, "kill_eclipse_animal");
            }
        }
        if (dead instanceof EnderMan && eclipsed(dead)) {
            fire(p, "eclipse_enderman");
        }
        if (dead instanceof Creeper && dead.hasCustomName() && "Terrence".equals(dead.getCustomName().getString())) {
            fire(p, "kill_terrence");
        }
    }

    private static boolean isIronGear(ItemStack s) {
        // the source's list: no iron pickaxe, axe or hoe
        return s.is(Items.IRON_SWORD) || s.is(Items.IRON_SHOVEL) || s.is(Items.IRON_HELMET) || s.is(Items.IRON_CHESTPLATE) || s.is(Items.IRON_LEGGINGS) || s.is(Items.IRON_BOOTS);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity hurt = event.getEntity();
        if (event.getSource().getDirectEntity() instanceof ServerPlayer p && hurt != p) {
            hurt.getPersistentData().putFloat(RAW_HIT, event.getAmount());
        }
        if (!(hurt instanceof ServerPlayer p)) {
            return;
        }
        if (event.getSource().getDirectEntity() instanceof ShadowZombie zombie) {
            Vec3 to = zombie.position().add(0, zombie.getBbHeight() * 0.5, 0).subtract(p.getEyePosition()).normalize();
            if (p.getLookAngle().normalize().dot(to) <= 0.1) {
                fire(p, "shadow_jump_scare");
            }
        }
        if (event.getSource().getDirectEntity() instanceof Cow cow && eclipsed(cow)) {
            fire(p, "eclipse_cow_knockback");
        }
        if (event.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow arrow
                && arrow.isOnFire() && arrow.getOwner() instanceof net.minecraft.world.entity.monster.AbstractSkeleton) {
            fire(p, "hit_burning_skeleton");
        }
    }

    /** Wrath: a melee hit of 40 or more (before armour) that leaves the target under 30 health, as in the source. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamaged(LivingDamageEvent event) {
        LivingEntity hurt = event.getEntity();
        if (event.getSource().getDirectEntity() instanceof ServerPlayer p && hurt != p
                && SinRules.wrath(hurt.getPersistentData().getFloat(RAW_HIT), hurt.getHealth() - event.getAmount())) {
            fire(p, "wrath");
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSnowball(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof Snowball ball && ball.getOwner() instanceof ServerPlayer p
                && event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity mob
                && mob != p) {
            mob.getPersistentData().putUUID(SNOWBALLED_BY, p.getUUID());
            mob.getPersistentData().putLong(SNOWBALLED_AT, mob.level().getGameTime());
            fire(p, "snowball_mob");
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        if (event.getTarget() instanceof Chicken chicken && eclipsed(chicken)) {
            fire(p, "ride_chicken");
        }
        if (event.getTarget() instanceof BtcfVillager v && MerchantEvents.isMerchant(v)) {
            for (int level = 2; level <= Math.min(5, v.getVillagerData().getLevel()); level++) {
                fire(p, "nightmare_merchant_level_" + level);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onEaten(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        var food = event.getItem().getItem().getFoodProperties(event.getItem(), p);
        if (food != null && food.getEffects().stream().anyMatch(e -> e.getFirst().getEffect() == net.minecraft.world.effect.MobEffects.HUNGER)
                && !p.hasEffect(net.minecraft.world.effect.MobEffects.HUNGER)) {
            fire(p, "eat_raw_food");
        }
        if (event.getItem().is(NightmareItems.DUNG_APPLE.get())) {
            fire(p, "dung_apple");
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || p.getAbilities().instabuild) {
            return;
        }
        if ("btcf:lava_pillow".equals(String.valueOf(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(event.getState().getBlock())))) {
            fire(p, "mine_lava_pillow");
        }
        boolean steel = event.getState().getBlock() instanceof NightmareBlocks.SteelOreBlock;
        ItemStack held = p.getMainHandItem();
        boolean chisel = held.getDescriptionId().contains("chisel");
        float speed = held.getItem() instanceof PickaxeItem pick ? pick.getTier().getSpeed() : 0.0F;
        // steel ore before the Wither counts whatever the tool; otherwise diamond or steel ore with a poor one
        if (steel && NightmareState.stage().progress() < 2 || (steel || event.getState().is(BlockTags.DIAMOND_ORES))
                && SinRules.lust(chisel, held.getItem() instanceof PickaxeItem, speed)) {
            fire(p, "lust");
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || !p.isAlive()) {
            return;
        }
        var data = p.getPersistentData();
        int slept = p.isSleeping() ? data.getInt(SLEPT) + 1 : 0;
        data.putInt(SLEPT, slept);
        boolean bare = true;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            bare &= p.getItemBySlot(slot).isEmpty();
        }
        int unarmoured = bare ? data.getInt(UNARMOURED) + 1 : 0;
        data.putInt(UNARMOURED, unarmoured);
        if (p.tickCount % 32 == 0 && NightmareState.enabled() && !p.isCreative() && !p.isSpectator()) {
            check(p, slept, unarmoured);
        }
        if (p.tickCount % 80 == 0 && NightmareState.enabled() && !p.isCreative() && !p.isSpectator()) {
            skybaseStep(p, onSkybase(p));
        }
    }

    private static final String SKYBASE = "btcf_nm_skybase";

    /**
     * The source's test (EntityPlayerMixin.getPlayerOnSkybase): at least 8 blocks above the average top of four columns
     * about 5 blocks away, counting no column lower than sea level (63).
     */
    public static boolean onSkybase(ServerPlayer p) {
        int[][] offsets = {{5, 0}, {-5, 0}, {0, 5}, {0, -5}};
        int total = 0;
        for (int[] o : offsets) {
            int x = p.getBlockX() + o[0] + p.getRandom().nextInt(3) - 1;
            int z = p.getBlockZ() + o[1] + p.getRandom().nextInt(3) - 1;
            // never make the game wait for a chunk: just after a respawn the ones around the player are still being made
            if (p.serverLevel().getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
                return false;
            }
            total += Math.max(p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z), 63);
        }
        return p.getBlockY() >= total / 4 + 8;
    }

    /** One look, every 80 ticks: up by 2 or down by 1; the achievement at 12, so six looks in a row. */
    public static void skybaseStep(ServerPlayer p, boolean up) {
        var data = p.getPersistentData();
        int score = up ? Math.min(data.getInt(SKYBASE) + 2, 12) : Math.max(0, data.getInt(SKYBASE) - 1);
        data.putInt(SKYBASE, score);
        if (score == 12) {
            fire(p, "make_sky_base");
        }
    }

    /** The conditions that are looked at now and then rather than on an event. */
    public static void check(ServerPlayer p, int sleptTicks, int unarmouredTicks) {
        boolean overworld = p.level().dimension() == Level.OVERWORLD;
        if (p.isSleeping() && p.level().dimension() == Level.NETHER) {
            fire(p, "sleep_nether");
        }
        if (sleptTicks >= SinRules.SLOTH_TICKS) {
            fire(p, "sloth");
        }
        if (overworld && SinRules.pride(unarmouredTicks, p.getY())) {
            fire(p, "pride");
        }
        if (overworld && SinRules.greed(p.level().getGameTime(), p.getY())) {
            fire(p, "greed");
        }
        if (p.getFoodData().getSaturationLevel() >= SinRules.GLUTTONY_SATURATION) {
            fire(p, "gluttony");
        }
        if (p.getItemBySlot(EquipmentSlot.HEAD).is(NightmareItems.BLOOD_HELMET.get())
                && p.getItemBySlot(EquipmentSlot.CHEST).is(NightmareItems.BLOOD_CHESTPLATE.get())
                && p.getItemBySlot(EquipmentSlot.LEGS).is(NightmareItems.BLOOD_LEGGINGS.get())
                && p.getItemBySlot(EquipmentSlot.FEET).is(NightmareItems.BLOOD_BOOTS.get())) {
            fire(p, "equip_blood_armor");
        }
        if (p.level().getDayTime() < 24000L && p.getInventory().items.stream()
                .anyMatch(s -> s.is(io.github.neworangecatfish.btcf.heat.HeatRegistry.OVEN.get().asItem()))) {
            fire(p, "craft_oven_fast");
        }
    }

    /** "Commit all 7 Deadly Sins" and "a tier 4 Beacon of every type" follow from the others. */
    @SubscribeEvent
    public static void onEarned(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) {
            return;
        }
        ResourceLocation earned = event.getAdvancement().getId();
        if (!earned.getNamespace().equals("btcf_nightmare") && !earned.getPath().endsWith("max_steel_beacon")) {
            return;
        }
        if (hasAll(p, SINS)) {
            fire(p, "sinner");
        }
        if (hasAll(p, BEACONS)) {
            fire(p, "beacon_all");
        }
    }

    private static boolean hasAll(ServerPlayer p, List<String> names) {
        var all = p.server.getAdvancements().getAllAdvancements();
        for (String name : names) {
            Advancement found = null;
            for (Advancement a : all) {
                if (a.getId().getNamespace().equals("btcf_nightmare") && a.getId().getPath().endsWith("/" + name)) {
                    found = a;
                    break;
                }
            }
            if (found == null || !p.getAdvancements().getOrStartProgress(found).isDone()) {
                return false;
            }
        }
        return true;
    }

    private static final String PIERCED = "btcf_pierced";
    private static final String DEALT = "btcf_dealt";

    /** One magic arrow that hits more than 5 mobs, or deals more than 50 damage in all. */
    @SubscribeEvent
    public static void onArrowHurt(LivingHurtEvent e) {
        if (e.getSource().getDirectEntity() instanceof AbstractArrow arrow && arrow.getTags().contains(MagicArrowItem.TAG)
                && arrow.getOwner() instanceof ServerPlayer player) {
            magicHit(player, arrow, e.getAmount());
        }
    }

    /** Public for the GameTests. */
    public static void magicHit(ServerPlayer player, AbstractArrow arrow, float damage) {
        CompoundTag data = arrow.getPersistentData();
        int pierced = data.getInt(PIERCED) + 1;
        float dealt = data.getFloat(DEALT) + damage;
        data.putInt(PIERCED, pierced);
        data.putFloat(DEALT, dealt);
        if (pierced > 5) {
            BtcfAdvancementApi.fire(player, "nm_high_pierce_arrow");
        }
        if (dealt > 50.0F) {
            BtcfAdvancementApi.fire(player, "nm_high_damage_arrow");
        }
    }
}
