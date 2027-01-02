package io.github.neworangecatfish.btcf.mob;

import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import io.github.neworangecatfish.btcf.registry.BtcfItems;
import io.github.neworangecatfish.btcf.endgame.soul.Possession;
import io.github.neworangecatfish.btcf.BtcfInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Game-bus handlers of the mob port: animal hunger (hand feeding, eating loose food, grazing, starvation, healing, slow speed,
 * drops that scale with hunger), wolf infection into dire wolves, and the BTW drop rules.
 */
@Mod.EventBusSubscriber(modid = BtcfInfo.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AnimalEvents {
    private AnimalEvents() {}

    private static final UUID FAMISHED_UUID = UUID.fromString("8c2615e8-9835-4dc0-ad82-ca25a1aa4f06");
    private static final UUID STARVING_UUID = UUID.fromString("604bc65f-8b9b-4db2-80b3-5f251952ff62");
    public static final int INFECTION_MIN_TICKS = 12000; // + rand(12000), read from data/mobs.json (WolfEntity)

    /** Species that carry the BTW hunger system (data/mobs.json systems.animal_hunger.applies_to). */
    public static boolean hasHunger(Entity e) {
        return e instanceof Cow || e instanceof Pig || e instanceof Sheep || e instanceof Chicken
                || e instanceof AbstractHorse || e instanceof Wolf || e instanceof Ocelot;
    }

    public static Optional<HungerCap> cap(Entity e) {
        return e.getCapability(HungerCap.CAPABILITY).resolve();
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (hasHunger(event.getObject())) {
            event.addCapability(HungerCap.ID, new HungerCap.Provider());
        }
    }

    @SubscribeEvent
    public static void reloadListeners(AddReloadListenerEvent event) {
        event.addListener(MobDropManager.INSTANCE);
    }

    /**
     * Vanilla sets a wild wolf's max health to 8 (tamed 20) when it is created, which overrides the attribute table. BTW wolves have
     * 20 health, wild or tamed (data/mobs.json, WolfEntity), so it is set again when the wolf joins a level.
     */
    @SubscribeEvent
    public static void wolfHealth(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Wolf wolf)) {
            return;
        }
        AttributeInstance max = wolf.getAttribute(Attributes.MAX_HEALTH);
        if (max != null && max.getBaseValue() != 20.0D) {
            boolean wasFull = wolf.getHealth() >= wolf.getMaxHealth();
            max.setBaseValue(20.0D);
            if (wasFull) {
                wolf.setHealth(20.0F);
            }
        }
    }

    // ------------------------------------------------------------------ per tick

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide() || !(e instanceof Animal animal) || !hasHunger(e)) {
            return;
        }
        HungerCap c = cap(e).orElse(null);
        AnimalSpecies species = AnimalSpecies.of(e);
        if (c == null || species == null) {
            return;
        }
        AnimalHunger h = c.hunger;
        if (!c.initialized) {
            c.initialized = true;
            h.initWithVariance(species.grazeGain(), animal.getRandom()::nextInt);
            if (animal instanceof net.minecraft.world.entity.animal.Cow cow) {
                CowMilk.init(cow);
            }
        }
        // Nightmare Mode: an eclipsed animal does not get hungry
        AnimalHunger.Event ev = io.github.neworangecatfish.btcf.nightmare.EclipseBeasts.eclipsed(animal)
                ? AnimalHunger.Event.NONE : h.tick(animal.isBaby());
        if (MobRules.animalsStarveToDeath()) {
            if (ev == AnimalHunger.Event.STARVE_DAMAGE_ADULT) {
                animal.hurt(animal.damageSources().starve(), AnimalHunger.ADULT_STARVE_DAMAGE);
            } else if (ev == AnimalHunger.Event.STARVE_DAMAGE_BABY) {
                animal.hurt(animal.damageSources().starve(), AnimalHunger.BABY_STARVE_DAMAGE);
            }
        }
        if (!animal.isBaby() && animal.getHealth() < animal.getMaxHealth() && h.tickHealing()) {
            animal.heal(1.0F);
        }
        if (animal instanceof net.minecraft.world.entity.animal.Cow cow) {
            if (c.appliedLevel >= 0 && h.level() > c.appliedLevel) {
                CowMilk.onFamished(cow);
            }
            CowMilk.tick(cow, h);
        }
        if (c.appliedLevel != h.level()) {
            applySpeed(animal, h.level());
            c.appliedLevel = h.level();
        }
        int visual = visualLevel(animal, h.level());
        if (c.visualLevel != visual) {
            c.visualLevel = visual;
            MobNetwork.sendToTrackers(animal, visual);
        }
        if ((animal.tickCount + animal.getId()) % 15 == 0) {
            eatLooseFood(animal, c, species);
        }
        if (animal instanceof Wolf wolf && h.isFullyFed()) {
            dungRoll(wolf);
        }
        if (animal instanceof Wolf wolf && c.infection >= 0 && --c.infection < 0) {
            transformToDire(wolf);
        }
    }

    /** BTW WolfEntity updateShitState: one roll in this many, each tick, for a fully fed wolf. */
    public static final int DUNG_CHANCE = 24000;

    private static void dungRoll(Wolf wolf) {
        int chance = wolf.level().getMaxLocalRawBrightness(wolf.blockPosition()) <= 5 ? 2 : 1;
        if (wolf.getRandom().nextInt(DUNG_CHANCE) < chance && !Possession.isPossessed(wolf)) {
            dropDung(wolf);
        }
    }

    /** Leaves one dung behind the wolf, unless a block is in the way. BTW's only renewable source of dung. */
    public static boolean dropDung(Wolf wolf) {
        Vec3 behind = wolf.position().subtract(Vec3.directionFromRotation(0.0F, wolf.yBodyRot)).add(0.0D, 0.25D, 0.0D);
        BlockPos at = BlockPos.containing(behind);
        if (!wolf.level().getBlockState(at).getCollisionShape(wolf.level(), at).isEmpty()) {
            return false;
        }
        ItemEntity dung = new ItemEntity(wolf.level(), behind.x, behind.y, behind.z, new ItemStack(BtcfItems.get("dung")));
        dung.setDefaultPickUpDelay();
        wolf.level().addFreshEntity(dung);
        wolf.playSound(SoundEvents.WOLF_GROWL, 0.4F, 1.0F);
        return true;
    }

    /** BTW WolfRenderer: a wild wolf that is starving or has a target wears the starving wild skin. */
    public static int visualLevel(Animal animal, int hungerLevel) {
        if (animal instanceof Wolf w && !w.isTame() && w.getTarget() != null) {
            return AnimalHunger.MAX_LEVEL;
        }
        return hungerLevel;
    }

    private static void applySpeed(Animal animal, int level) {
        AttributeInstance speed = animal.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(FAMISHED_UUID);
        speed.removeModifier(STARVING_UUID);
        if (level == 1) {
            speed.addPermanentModifier(new AttributeModifier(FAMISHED_UUID, "btcf famished", AnimalHunger.FAMISHED_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL));
        } else if (level >= 2) {
            speed.addPermanentModifier(new AttributeModifier(STARVING_UUID, "btcf starving", AnimalHunger.STARVING_SPEED, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    /** Whether the animal takes this item from the ground. Wolves skip rotten flesh unless starving. */
    public static boolean looseFoodWanted(Animal animal, HungerCap c, AnimalSpecies species, ItemStack stack) {
        AnimalHunger h = c.hunger;
        if (species == AnimalSpecies.WOLF) {
            return h.isWolfHungryEnoughToEat(animal.isBaby()) && AnimalFoods.isWolfFood(stack)
                    && (!stack.is(Items.ROTTEN_FLESH) || h.isStarving());
        }
        if (AnimalFoods.foodValue(species, stack) <= 0) {
            return false;
        }
        return species == AnimalSpecies.CHICKEN ? h.isHungryEnoughToEatChicken(animal.isBaby(), species.grazeGain()) : h.isHungryEnoughToEat();
    }

    /** The hunger half of {@link #looseFoodWanted}: false means no item on the ground can be wanted right now. */
    static boolean mayEatLooseFood(Animal animal, HungerCap c, AnimalSpecies species) {
        AnimalHunger h = c.hunger;
        if (species == AnimalSpecies.WOLF) {
            return h.isWolfHungryEnoughToEat(animal.isBaby());
        }
        return species == AnimalSpecies.CHICKEN ? h.isHungryEnoughToEatChicken(animal.isBaby(), species.grazeGain()) : h.isHungryEnoughToEat();
    }

    private static void eatLooseFood(Animal animal, HungerCap c, AnimalSpecies species) {
        if (species == AnimalSpecies.OCELOT || !mayEatLooseFood(animal, c, species)) {
            return; // a fed animal wants nothing: skip the entity query (it ran for every animal every 15 ticks)
        }
        List<ItemEntity> items = animal.level().getEntitiesOfClass(ItemEntity.class, animal.getBoundingBox().inflate(1.5D, 1.0D, 1.5D),
                ie -> ie.isAlive() && looseFoodWanted(animal, c, species, ie.getItem()));
        if (items.isEmpty()) {
            return;
        }
        ItemEntity ie = items.get(0);
        eat(animal, c, species, ie.getItem());
        ie.getItem().shrink(1);
        if (ie.getItem().isEmpty()) {
            ie.discard();
        }
    }

    /** Eating one food item: wolves heal, drop one hunger level and may get infected; the others add food value. */
    public static void eat(Animal animal, HungerCap c, AnimalSpecies species, ItemStack food) {
        if (species == AnimalSpecies.WOLF) {
            animal.heal(AnimalFoods.wolfHeal(food));
            c.hunger.wolfEat();
            if (food.is(Items.ROTTEN_FLESH) && c.infection < 0) {
                c.infection = INFECTION_MIN_TICKS + animal.getRandom().nextInt(12000);
            }
        } else {
            c.hunger.addFood(AnimalFoods.foodValue(species, food));
        }
        animal.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
    }

    private static void transformToDire(Wolf wolf) {
        if (!(wolf.level() instanceof ServerLevel level) || !wolf.isAlive()) {
            return;
        }
        DireWolf dire = BtcfMobs.DIRE_WOLF.get().create(level);
        if (dire == null) {
            return;
        }
        dire.moveTo(wolf.getX(), wolf.getY(), wolf.getZ(), wolf.getYRot(), wolf.getXRot());
        wolf.discard();
        level.addFreshEntity(dire);
        io.github.neworangecatfish.btcf.fx.BtcfFx.play(level, io.github.neworangecatfish.btcf.fx.BtcfFx.WOLF_TO_DIRE_WOLF, dire.getX(), dire.getY(), dire.getZ(), 0);
    }

    // ------------------------------------------------------------------ hand feeding

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        if (event.getLevel().isClientSide() || !(target instanceof Animal animal) || !hasHunger(target) || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        ItemStack stack = event.getItemStack();
        HungerCap c = cap(target).orElse(null);
        AnimalSpecies species = AnimalSpecies.of(target);
        if (c == null || species == null || stack.isEmpty() || species == AnimalSpecies.OCELOT) {
            return;
        }
        boolean eat;
        if (species == AnimalSpecies.WOLF) {
            // Accepted when hurt, hungry enough, or rotten flesh (the infection food). Bones and other items stay vanilla.
            eat = AnimalFoods.isWolfFood(stack)
                    && (animal.getHealth() < 20.0F || c.hunger.isWolfHungryEnoughToEat(animal.isBaby()) || stack.is(Items.ROTTEN_FLESH));
        } else {
            boolean breeds = animal.isFood(stack);
            if (breeds && c.hunger.isFullyFed() && !animal.isBaby() && !animal.isInLove()) {
                return; // vanilla breeding: only a fully fed adult
            }
            eat = AnimalFoods.foodValue(species, stack) > 0 && c.hunger.isHungryEnoughToEat();
            if (!eat && breeds) {
                // a hungry animal does not breed: BTW needs it fully fed first
                event.setCancellationResult(InteractionResult.FAIL);
                event.setCanceled(true);
                return;
            }
        }
        if (eat) {
            eat(animal, c, species, stack);
            if (!event.getEntity().getAbilities().instabuild) {
                stack.shrink(1);
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ drops

    /** BTW 3.0.0: a mob that suffocated drops nothing, unless it carries something a player gave it or it picked up. */
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void suffocationDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.Mob mob && !mob.level().isClientSide()
                && event.getSource().is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) && !carriesPlayerItems(mob)) {
            event.setCanceled(true);
        }
    }

    /** Saddles, chests, horse armour, inventories and picked-up gear: losing these would lose a player's items. */
    private static boolean carriesPlayerItems(net.minecraft.world.entity.Mob mob) {
        if (mob instanceof net.minecraft.world.entity.npc.InventoryCarrier
                || mob instanceof net.minecraft.world.entity.Saddleable saddle && saddle.isSaddled()
                || mob instanceof net.minecraft.world.entity.animal.horse.AbstractChestedHorse chested && chested.hasChest()
                || mob instanceof net.minecraft.world.entity.animal.horse.Horse horse && !horse.getArmor().isEmpty()) {
            return true;
        }
        // picking an item up sets that slot's drop chance above 1; vanilla has emptied the slot into the drops by now
        net.minecraft.nbt.CompoundTag tag = mob.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        for (String list : new String[] {"HandDropChances", "ArmorDropChances"}) {
            net.minecraft.nbt.ListTag chances = tag.getList(list, net.minecraft.nbt.Tag.TAG_FLOAT);
            for (int i = 0; i < chances.size(); i++) {
                if (chances.getFloat(i) > 1.0F) return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide()) {
            return;
        }
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        headDrop(event, e, key);
        batWing(event, e);
        MobDropManager.Rule rule = key == null ? null : MobDropManager.INSTANCE.rule(key);
        if (rule == null || (e instanceof AgeableMob m && m.isBaby())) {
            return;
        }
        event.getDrops().removeIf(ie -> rule.removeVanilla().contains(ForgeRegistries.ITEMS.getKey(ie.getItem().getItem())));
        int hunger = cap(e).map(c -> c.hunger.level()).orElse(0);
        MobDropManager.Rule drops = rule;
        if (io.github.neworangecatfish.btcf.mob.squid.SquidEvents.carriesSquid(e)
                && (e instanceof net.minecraft.world.entity.animal.Animal && !(e instanceof net.minecraft.world.entity.animal.Wolf)
                        || e instanceof net.minecraft.world.entity.npc.Villager)) {
            drops = withoutMeat(rule);
        }
        for (ItemStack s : roll(drops, e.getRandom()::nextInt, event.getLootingLevel(), hunger, e.isOnFire(),
                event.getSource().getEntity() instanceof Player,
                e.level().dimension() == net.minecraft.world.level.Level.NETHER)) {
            // Nightmare Mode takes the scroll drop away from bats and creepers
            if (io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() && s.getItem() == itemOrNull("btcf:arcane_scroll")
                    && (e instanceof net.minecraft.world.entity.ambient.Bat || e instanceof net.minecraft.world.entity.monster.Creeper)) {
                continue;
            }
            ItemEntity ie = new ItemEntity(e.level(), e.getX(), e.getY(), e.getZ(), s);
            ie.setDefaultPickUpDelay();
            event.getDrops().add(ie);
        }
    }

    /** BTW: a squid on the head spoils the meat. Only the meat entries of a rule have a cooked form. */
    private static MobDropManager.Rule withoutMeat(MobDropManager.Rule r) {
        return new MobDropManager.Rule(r.entity(), r.removeVanilla(),
                r.drops().stream().filter(d -> d.cooked() == null).toList(), r.scrollOneIn(), r.scrollEnchantment());
    }

    /** True for the {@code btcf:chopping_block} damage type, the source BTW uses when a saw cuts a mob on a chopping block. */
    public static boolean isChoppingBlock(net.minecraft.world.damagesource.DamageSource source) {
        return source.typeHolder().unwrapKey()
                .map(k -> k.location().equals(io.github.neworangecatfish.btcf.death.PlayerDeathDrops.CHOPPING_BLOCK)).orElse(false);
    }

    /** BTW bat: one wing, and a second one when rand(4) - looting is 0 or less (the data rule only holds the first). */
    private static void batWing(LivingDropsEvent event, LivingEntity e) {
        if (e instanceof net.minecraft.world.entity.ambient.Bat && !e.isBaby() && e.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT)
                && BatRules.secondWing(e.getRandom()::nextInt, event.getLootingLevel())) {
            Item wing = itemOrNull("btcf:bat_wing");
            if (wing != null) {
                ItemEntity ie = new ItemEntity(e.level(), e.getX(), e.getY(), e.getZ(), new ItemStack(wing));
                ie.setDefaultPickUpDelay();
                event.getDrops().add(ie);
            }
        }
    }

    private static void headDrop(LivingDropsEvent event, LivingEntity e, ResourceLocation key) {
        String head = key == null ? null : HeadDrop.HEADS.get(key.toString());
        if (head == null || e.isBaby() || !e.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT)
                || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC)) {
            return;
        }
        boolean axe = event.getSource().getEntity() instanceof Player p
                && ForgeRegistries.ITEMS.getKey(p.getMainHandItem().getItem()) != null
                && ForgeRegistries.ITEMS.getKey(p.getMainHandItem().getItem()).toString().equals("btcf:battleaxe");
        boolean chopping = isChoppingBlock(event.getSource());
        if (HeadDrop.roll(e.getRandom()::nextInt, event.getLootingLevel(), axe || chopping)) {
            Item item = itemOrNull(head);
            if (item != null) {
                ItemEntity ie = new ItemEntity(e.level(), e.getX(), e.getY(), e.getZ(), new ItemStack(item));
                ie.setDefaultPickUpDelay();
                event.getDrops().add(ie);
            }
        }
    }

    /** Rolls one rule. Entries whose item is not registered (BTW items not ported yet) are skipped. */
    public static List<ItemStack> roll(MobDropManager.Rule rule, java.util.function.IntUnaryOperator rng, int looting, int hungerLevel,
                                       boolean burning, boolean playerKill) {
        return roll(rule, rng, looting, hungerLevel, burning, playerKill, false);
    }

    public static List<ItemStack> roll(MobDropManager.Rule rule, java.util.function.IntUnaryOperator rng, int looting, int hungerLevel,
                                       boolean burning, boolean playerKill, boolean nether) {
        java.util.ArrayList<ItemStack> out = new java.util.ArrayList<>();
        for (MobDropManager.Entry d : rule.drops()) {
            if (d.playerKillOnly() && !playerKill) {
                continue;
            }
            if (d.chanceBound() > 0 && !(nether && d.alwaysInNether()) && !DropRoll.chance(d.chanceBound(), d.chanceMult(), looting, rng)
                    && !(d.orLootingRoll() && looting > 0 && rng.applyAsInt(1 + looting) > 0)) {
                continue;
            }
            int count = AnimalHunger.scaleDrop(d.hunger(), DropRoll.count(d.base(), d.dice(), looting, rng), hungerLevel);
            if (count <= 0) {
                continue;
            }
            String id = d.item();
            if (burning && d.burned() != null) {
                id = MobRules.burningAnimalsDropCookedMeat() && d.cooked() != null ? d.cooked() : d.burned();
            }
            Item item = itemOrNull(id);
            if (item != null) {
                out.add(new ItemStack(item, Math.min(count, item.getMaxStackSize())));
            }
        }
        if (rule.scrollOneIn() > 0 && rng.applyAsInt(rule.scrollOneIn()) == 0) {
            Item scroll = itemOrNull("btcf:arcane_scroll");
            if (scroll != null) {
                ItemStack s = new ItemStack(scroll);
                s.getOrCreateTag().putString("BtcfEnchantment", rule.scrollEnchantment());
                out.add(s);
            }
        }
        return out;
    }

    private static Item itemOrNull(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        return rl != null && ForgeRegistries.ITEMS.containsKey(rl) ? ForgeRegistries.ITEMS.getValue(rl) : null;
    }

    public static Capability<HungerCap> capability() { return HungerCap.CAPABILITY; }
}
