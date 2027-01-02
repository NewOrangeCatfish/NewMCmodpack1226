package io.github.neworangecatfish.btcf.villager;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The BTW villager: five fixed professions (no job sites), trade levels 1 to 5 with experience needs 5, 7, 10, 15, 20, a level-up
 * trade per level, mandatory trades, at most 8 offers (see {@link TradeRules}). Extends the vanilla villager so mods that look for
 * {@link Villager} still see it. Vanilla villagers are replaced by this one when they join a level (see VillagerEvents).
 */
public class BtcfVillager extends Villager {
    public static final int MAX_USES = 7; // BTW/1.6.4 value. Raised to 12 in the grind cut, put back to 7 by the owner 2026-12-20 (costs stay halved, 4 restocks a day)
    private static final String TAG_TRADE_IDS = "BtcfTradeIds";
    private static final String TAG_RESTOCK_DAY = "BtcfRestockDay";

    /** Leaf trade ids, parallel to the offers list. */
    private final List<String> tradeIds = new ArrayList<>();
    private int levelUpTimer = -1;
    private long restockDay = -1;

    public BtcfVillager(EntityType<? extends Villager> type, Level level) {
        super(type, level);
    }

    /** Test hook: trade table used instead of the loaded one. */
    private TradeData.Profession dataOverride;

    public void setTradeDataForTest(TradeData.Profession data) {
        this.dataOverride = data;
    }

    private TradeData.Profession tradeData() {
        if (dataOverride != null) {
            return dataOverride;
        }
        String prof = btcfProfessionName();
        return prof == null ? null : TradeManager.INSTANCE.profession(prof);
    }

    public String btcfProfessionName() {
        return BtcfVillagers.nameOf(getVillagerData().getProfession());
    }

    /** Throws the trades away and rolls a fresh list for the current profession and level (Nightmare Merchant conversion). */
    public void resetTrades() {
        overrideOffers(new MerchantOffers());
        tradeIds.clear();
        updateTrades();
    }

    @Override
    protected void updateTrades() {
        TradeData.Profession data = tradeData();
        if (data == null) {
            return;
        }
        MerchantOffers offers = getOffers();
        syncIds(offers);
        int level = getVillagerData().getLevel();
        Set<String> present = new HashSet<>();
        for (String leaf : tradeIds) {
            TradeData.Trade top = data.topOfLeaf(leaf);
            if (top != null) {
                present.add(top.id());
            }
        }
        RandomSource rnd = getRandom();
        boolean nightmare = io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled();
        List<String> add = TradeRules.select(data.playablePool(nightmare), level, present, rnd::nextDouble, rnd::nextInt);
        for (String topId : add) {
            addOffer(offers, data.offered(pickLeaf(data.top(topId), rnd), nightmare));
        }
        if (offers.isEmpty()) {
            TradeData.Trade def = data.defaultTrade(nightmare);
            if (def != null) {
                addOffer(offers, data.offered(pickLeaf(def, rnd), nightmare));
            }
        }
    }

    private static TradeData.Trade pickLeaf(TradeData.Trade top, RandomSource rnd) {
        List<TradeData.Trade> leaves = top.playableLeaves();
        return leaves.get(rnd.nextInt(leaves.size()));
    }

    private void syncIds(MerchantOffers offers) {
        while (tradeIds.size() > offers.size()) {
            tradeIds.remove(tradeIds.size() - 1);
        }
        while (tradeIds.size() < offers.size()) {
            tradeIds.add("");
        }
    }

    private void addOffer(MerchantOffers offers, TradeData.Trade leaf) {
        RandomSource rnd = getRandom();
        ItemStack in1 = roll(leaf.input(), rnd);
        ItemStack in2 = leaf.input2() == null ? ItemStack.EMPTY : roll(leaf.input2(), rnd);
        ItemStack out;
        if (leaf.mode().equals("enchant")) {
            out = new ItemStack(leaf.output().resolve().orElseThrow());
            int[] r = leaf.output().enchantRandom();
            EnchantmentHelper.enchantItem(rnd, out, r[0] + rnd.nextInt(r[1] - r[0] + 1), false);
        } else {
            out = roll(leaf.output(), rnd);
        }
        offers.add(new MerchantOffer(in1, in2, out, MAX_USES, 1, 0.0F));
        syncIds(offers);
        tradeIds.set(offers.size() - 1, leaf.id());
    }

    public static ItemStack roll(TradeData.Stack s, RandomSource rnd) {
        Optional<net.minecraft.world.item.Item> item = s.resolve();
        int n = s.min() + (s.max() > s.min() ? rnd.nextInt(s.max() - s.min() + 1) : 0);
        ItemStack stack = new ItemStack(item.orElseThrow(), Math.min(n, item.get().getMaxStackSize()));
        if (s.enchantment() != null) {
            stack.getOrCreateTag().putString("BtcfEnchantment", s.enchantment()); // contract with the items port: arcane scroll tag
        }
        if (s.potion() != null) {
            PotionUtils.setPotion(stack, Potion.byName(s.potion()));
        }
        return stack;
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (getTradingPlayer() instanceof net.minecraft.server.level.ServerPlayer trader) {
            // achievement hook (docs/advancement-events.md): profession id and the villager's level when the trade happened
            var profession = net.minecraftforge.registries.ForgeRegistries.VILLAGER_PROFESSIONS.getKey(getVillagerData().getProfession());
            io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.fire(trader, "villager_trade",
                    io.github.neworangecatfish.btcf.advancement.BtcfAdvancementApi.facts(
                            "profession", String.valueOf(profession), "level", String.valueOf(getVillagerData().getLevel())));
        }
        TradeData.Profession data = tradeData();
        int idx = getOffers().indexOf(offer);
        TradeData.Trade leaf = null;
        if (data != null && idx >= 0 && idx < tradeIds.size()) {
            leaf = data.leaf(tradeIds.get(idx));
        }
        int level = getVillagerData().getLevel();
        int xp = getVillagerXp();
        boolean full = xp >= TradeRules.xpNeeded(level);
        if (leaf != null && (leaf.id().equals("convert_soulforge") || leaf.id().startsWith("convert_infused_skull"))) {
            // BTW TradeList: these conversions clang like an anvil and ring the priest's chime (effect 2288)
            level().playSound(null, blockPosition(), SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.NEUTRAL, 0.3F, random.nextFloat() * 0.1F + 0.9F);
            io.github.neworangecatfish.btcf.fx.BtcfFx.play(level(), io.github.neworangecatfish.btcf.fx.BtcfFx.INFUSION, blockPosition(), 0);
        }
        if (leaf != null) {
            if (!leaf.mandatory() && leaf.level() >= level) {
                setVillagerXp(Math.min(xp + 1, TradeRules.xpNeeded(level)));
            }
            if (leaf.levelUp() && leaf.level() == level && full && level < TradeRules.MAX_LEVEL) {
                levelUpTimer = 40;
            }
        }
        if (offer.shouldRewardExp()) {
            int orbs = 3 + random.nextInt(4) + (levelUpTimer > 0 ? 5 : 0);
            level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5D, getZ(), orbs));
        }
    }

    // ------------------------------------------------------------------ breeding (BTW VillagerBreedBehavior)

    /** In love: set to 1 by a diamond (or diamond ingot) from a player, cleared by breeding. Saved. */
    private int inLove;

    public int inLove() { return inLove; }

    public void setInLove(int value) { inLove = value; }

    /** Casteless groups a baby can switch inside: farmers alone, blacksmith and butcher, librarian and priest. */
    public static final String[][] CASTES = {{"farmer"}, {"blacksmith", "butcher"}, {"librarian", "priest"}};

    /** Baby profession: the parent's, or the mate's (even chance), and one time in three another of the same caste. */
    public static String babyProfession(String mine, String mates, RandomSource rnd) {
        String p = rnd.nextInt(2) == 0 ? mine : mates;
        if (rnd.nextInt(3) == 0) {
            for (String[] caste : CASTES) {
                if (java.util.Arrays.asList(caste).contains(p) && caste.length > 1) {
                    List<String> others = new ArrayList<>(java.util.Arrays.asList(caste));
                    others.remove(p);
                    p = others.get(rnd.nextInt(others.size()));
                    break;
                }
            }
        }
        return p;
    }

    static boolean isBreedingGift(ItemStack stack) {
        if (stack.is(net.minecraft.world.item.Items.DIAMOND)) {
            return true;
        }
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(stack.getItem());
        return key != null && key.toString().equals("btcf:diamond_ingot");
    }

    /** Same as the vanilla trade screen, but the experience is scaled so the bar fills at BTW's thresholds ({@link TradeRules#clientXp}). */
    @Override
    public void openTradingScreen(Player player, net.minecraft.network.chat.Component title, int level) {
        var menu = player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                (id, inv, p) -> new net.minecraft.world.inventory.MerchantMenu(id, inv, this), title));
        if (menu.isPresent()) {
            var offers = getOffers();
            if (!offers.isEmpty()) {
                player.sendMerchantOffers(menu.getAsInt(), offers, level, TradeRules.clientXp(level, getVillagerXp()), showProgressBar(), canRestock());
            }
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (isBreedingGift(held) && !isBaby() && getAge() == 0 && inLove == 0) {
            if (!level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                playSound(SoundEvents.VILLAGER_HURT, getSoundVolume(), getVoicePitch() * 2.0F);
                inLove = 1;
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new io.github.neworangecatfish.btcf.villager.VillagerBreedGoal(this));
        goalSelector.addGoal(2, new DiamondLure(this));
    }

    /** Nightmare Mode (EntityVillagerMixin.addTemptingItem, MIT): villagers follow a held refined diamond ingot. */
    public static final class DiamondLure extends net.minecraft.world.entity.ai.goal.TemptGoal {
        public DiamondLure(net.minecraft.world.entity.PathfinderMob villager) {
            super(villager, 0.6D, net.minecraft.world.item.crafting.Ingredient.of(
                    net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("btcf", "nm_refined_diamond_ingot"))), false);
        }

        @Override
        public boolean canUse() {
            return io.github.neworangecatfish.btcf.nightmare.NightmareState.enabled() && super.canUse();
        }
    }

    /** The baby of two villagers, with a profession picked by the BTW rule. Not added to the level. */
    public BtcfVillager makeBaby(BtcfVillager mate) {
        BtcfVillager baby = BtcfVillagers.VILLAGER.get().create(level());
        if (baby == null) {
            return null;
        }
        String mine = btcfProfessionName();
        String theirs = mate.btcfProfessionName();
        if (mine != null && theirs != null) {
            String prof = babyProfession(mine, theirs, getRandom());
            baby.setVillagerData(baby.getVillagerData().setProfession(BtcfVillagers.PROFESSION.get(prof).get()).setLevel(1));
        }
        baby.setAge(-24000);
        return baby;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LooseMilk.check(this);
        // a cured zombie villager (vanilla gives a spawned one any profession) can arrive with a job BTW does not have
        if (!isBaby() && BtcfVillagers.nameOf(getVillagerData().getProfession()) == null) {
            assignProfession();
        }
        if (levelUpTimer >= 0 && !isTrading() && --levelUpTimer < 0) {
            levelUp();
        }
        restockAt(level().getDayTime());
    }

    /**
     * BTW villagers have no job site to restock at: they restock once a day at dawn (inferred rule), four times a day with
     * Nightmare's Fast Villagers. Offers come back when {@code dayTime} is in another period than at the last call.
     */
    public void restockAt(long dayTime) {
        long day = dayTime / io.github.neworangecatfish.btcf.core.nightmare.ToggleRules.restockPeriod(
                io.github.neworangecatfish.btcf.nightmare.NightmareToggles.fastVillagers());
        if (restockDay != day) {
            if (restockDay >= 0) {
                getOffers().forEach(MerchantOffer::resetUses);
            }
            restockDay = day;
        }
    }

    /** The BTW profession nearest to a vanilla one, or a random one for no profession or one with no counterpart. */
    private void assignProfession() {
        VillagerProfession old = getVillagerData().getProfession();
        String name = BtcfVillagers.counterpart(old);
        if (name == null) {
            name = BtcfVillagers.PROFESSIONS[getRandom().nextInt(BtcfVillagers.PROFESSIONS.length)];
        }
        setVillagerData(getVillagerData().setProfession(BtcfVillagers.PROFESSION.get(name).get()).setLevel(1));
        setVillagerXp(0);
    }

    private void levelUp() {
        setVillagerData(getVillagerData().setLevel(getVillagerData().getLevel() + 1));
        setVillagerXp(0);
        updateTrades();
        addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
        if ("priest".equals(btcfProfessionName())) {
            level().playSound(null, blockPosition(), io.github.neworangecatfish.btcf.mob.MobSounds.PRIEST_LEVEL, net.minecraft.sounds.SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    @Override
    public void setVillagerData(VillagerData data) {
        // called from the Villager constructor before our fields exist
        if (tradeIds != null && data.getProfession() == VillagerProfession.NONE && !isBaby()
                && BtcfVillagers.nameOf(getVillagerData().getProfession()) != null) {
            // Vanilla's core brain package (ResetProfession) wipes the profession of a villager with no job site, no xp
            // and level 1 on every tick. BTW villagers never have a job site, so ignore that reset and its brain refresh.
            skipBrainRefresh = true;
            return;
        }
        if (tradeIds != null && data.getProfession() != getVillagerData().getProfession()) {
            tradeIds.clear();
        }
        super.setVillagerData(data);
    }

    private boolean skipBrainRefresh;

    @Override
    public void refreshBrain(net.minecraft.server.level.ServerLevel level) {
        if (skipBrainRefresh) {
            skipBrainRefresh = false;
            return;
        }
        super.refreshBrain(level);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (String id : tradeIds) {
            list.add(StringTag.valueOf(id));
        }
        tag.put(TAG_TRADE_IDS, list);
        tag.putLong(TAG_RESTOCK_DAY, restockDay);
        tag.putInt("BtcfInLove", inLove);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        tradeIds.clear();
        for (Tag t : tag.getList(TAG_TRADE_IDS, Tag.TAG_STRING)) {
            tradeIds.add(t.getAsString());
        }
        restockDay = tag.contains(TAG_RESTOCK_DAY) ? tag.getLong(TAG_RESTOCK_DAY) : -1;
        inLove = tag.getInt("BtcfInLove");
        // a vanilla job (cured natural zombie, another mod's villager) becomes BTW's at once: vanilla's brain would wipe it
        // on the first tick and leave a random one
        if (BtcfVillagers.counterpart(getVillagerData().getProfession()) != null) {
            assignProfession();
        }
    }

    /** For tests: the leaf trade id of each offer. */
    public List<String> tradeIds() {
        return List.copyOf(tradeIds);
    }
}
