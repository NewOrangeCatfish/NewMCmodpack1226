package btcf.nmrecorder;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.src.*;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Writes what Nightmare Mode does to a log folder. Everything here is wrapped in try/catch:
 * a recorder bug must never crash the game. All numbers are read after the game (and Nightmare Mode)
 * have set them; nothing is changed.
 *
 * Files in {gameDir}/nm-recorder/{start time}/ :
 *   events.jsonl  one JSON object per line, field "kind" says what it is
 *   mobs.csv      one row per mob snapshot (same data as kind=mob, flat, for spreadsheets)
 *   entities.json catalog of every registered entity name and class (to find boss names)
 */
public final class Recorder {
    private static final Object LOCK = new Object();
    private static BufferedWriter events;
    private static BufferedWriter csv;
    private static File dir;
    private static boolean failed;

    /** per entity id: signature of the last logged snapshot, and the tick it was logged. */
    private static final Map<Integer, String> seenSig = new HashMap<>();
    private static final Map<Integer, Integer> seenTick = new HashMap<>();
    private static final Set<Integer> seenOther = new HashSet<>();
    private static final Map<String, Object> lastState = new LinkedHashMap<>();
    private static final Map<String, int[]> healCount = new TreeMap<>();
    private static int healLines;
    private static int dmgLines;
    private static boolean allDamage;
    private static boolean catalogDone;
    private static int lastBossTick = -1000;
    /** how often each hook ran; shown in heartbeats and /nmrec status so a hook that never fires is visible. */
    private static final Map<String, Integer> hooks = new TreeMap<>();

    private static void hook(String name) {
        synchronized (hooks) {
            hooks.merge(name, 1, Integer::sum);
        }
    }

    public static Map<String, Integer> hooks() {
        synchronized (hooks) {
            return new TreeMap<>(hooks);
        }
    }

    private static final String CSV_HEAD = "tick,day,world_state,blood_moon,eclipse,dim,type,class,id,x,y,z,health,max_health,"
            + "attack_damage,speed,armor,follow_range,knockback_res,effects,held,helmet,chest,legs,boots,target,boss_like,reason";

    private Recorder() {}

    // ---------------------------------------------------------------- files

    public static void open() {
        synchronized (LOCK) {
            if (events != null || failed) return;
            try {
                File base;
                try {
                    base = FabricLoader.getInstance().getGameDir().toFile();
                } catch (Throwable t) {
                    base = new File(".");
                }
                dir = new File(base, "nm-recorder/" + new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date()));
                if (!dir.mkdirs() && !dir.isDirectory()) throw new IllegalStateException("cannot create " + dir);
                events = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "events.jsonl")), StandardCharsets.UTF_8));
                csv = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "mobs.csv")), StandardCharsets.UTF_8));
                csv.write(CSV_HEAD);
                csv.newLine();
                csv.flush();
                log(Js.o().put("kind", "start").put("nm_present", NmState.present()).put("dir", dir.getAbsolutePath())
                        .put("java", System.getProperty("java.version")));
                System.out.println("[nm-recorder] logging to " + dir.getAbsolutePath());
            } catch (Throwable t) {
                failed = true;
                System.out.println("[nm-recorder] cannot open log: " + t);
            }
        }
    }

    public static File dir() {
        return dir;
    }

    public static void log(Js o) {
        synchronized (LOCK) {
            if (events == null) return;
            try {
                if (!o.has("t")) {
                    // wall clock first so every line can be ordered even across client and server threads
                    o = Js.o().put("t", System.currentTimeMillis()).put("thread", Thread.currentThread().getName()).putAll(o);
                }
                events.write(o.toString());
                events.newLine();
                events.flush();
            } catch (Throwable t) {
                // never throw into the game
            }
        }
    }

    private static void csvRow(String row) {
        synchronized (LOCK) {
            if (csv == null) return;
            try {
                csv.write(row);
                csv.newLine();
                csv.flush();
            } catch (Throwable t) {
                // ignore
            }
        }
    }

    // ---------------------------------------------------------------- helpers

    private static String typeOf(Entity e) {
        try {
            String s = EntityList.getEntityString(e);
            return s != null ? s : e.getClass().getSimpleName();
        } catch (Throwable t) {
            return e.getClass().getSimpleName();
        }
    }

    public static boolean bossLike(Entity e) {
        try {
            String n = (typeOf(e) + " " + e.getClass().getName()).toLowerCase(java.util.Locale.ROOT);
            if (n.contains("wither") && !n.contains("skeleton")) return true;
            if (n.contains("dragon") || n.contains("twin") || n.contains("boss")) return true;
            if (e instanceof EntityLivingBase && !(e instanceof EntityPlayer)) {
                return ((EntityLivingBase) e).getMaxHealth() >= 100f;
            }
        } catch (Throwable t) {
            // ignore
        }
        return false;
    }

    private static double attr(EntityLivingBase e, Attribute a) {
        try {
            AttributeInstance i = e.getEntityAttribute(a);
            return i == null ? Double.NaN : i.getAttributeValue();
        } catch (Throwable t) {
            return Double.NaN;
        }
    }

    private static Js stack(ItemStack s) {
        if (s == null) return null;
        Js o = Js.o().put("id", s.itemID).put("n", s.stackSize).put("dmg", s.getItemDamage());
        try {
            o.put("name", s.getUnlocalizedName());
        } catch (Throwable t) {
            // ignore
        }
        try {
            NBTTagList l = s.getEnchantmentTagList();
            if (l != null && l.tagCount() > 0) o.put("enchants", l.tagCount());
        } catch (Throwable t) {
            // ignore
        }
        return o;
    }

    private static String stackShort(ItemStack s) {
        if (s == null) return "";
        try {
            return s.getUnlocalizedName() + (s.getEnchantmentTagList() != null ? "" : "");
        } catch (Throwable t) {
            return "item" + s.itemID;
        }
    }

    private static List<Js> effects(EntityLivingBase e) {
        List<Js> out = new ArrayList<>();
        try {
            Collection<?> c = e.getActivePotionEffects();
            if (c == null) return out;
            for (Object o : c) {
                PotionEffect pe = (PotionEffect) o;
                String name;
                try {
                    Potion p = Potion.potionTypes[pe.getPotionID()];
                    name = p == null ? "?" : p.getName();
                } catch (Throwable t) {
                    name = "?";
                }
                out.add(Js.o().put("id", pe.getPotionID()).put("name", name).put("amp", pe.getAmplifier()).put("ticks", pe.getDuration()));
            }
        } catch (Throwable t) {
            // ignore
        }
        return out;
    }

    private static String effectsShort(EntityLivingBase e) {
        StringBuilder sb = new StringBuilder();
        for (Js j : effects(e)) {
            String s = j.toString();
            if (sb.length() > 0) sb.append('|');
            // name:amp
            int a = s.indexOf("\"name\":\"") + 8;
            int b = s.indexOf('"', a);
            int c = s.indexOf("\"amp\":") + 6;
            int d = s.indexOf(',', c);
            sb.append(s, a, b).append(':').append(s, c, d);
        }
        return sb.toString();
    }

    /** Day number as Nightmare Mode counts it (NMUtils.getDayCountFromWorld); own formula when NM is absent. */
    public static int day(World w) {
        Object d = NmState.util("getDayCountFromWorld", World.class, w);
        if (d instanceof Integer) return (Integer) d;
        long time = w.getWorldTime();
        return ((int) Math.ceil(time / 24000.0)) + (time % 24000 >= 23459 ? 1 : 0);
    }

    private static Js ctx(World w) {
        Js o = Js.o();
        try {
            Map<String, Object> st = NmState.read();
            o.put("day", day(w));
            o.put("time", w.getWorldTime());
            o.put("state", st.get("worldState"));
            o.put("blood", st.get("isBloodMoon"));
            o.put("eclipse", st.get("isEclipse"));
        } catch (Throwable t) {
            // ignore
        }
        return o;
    }

    private static String csvEsc(String s) {
        if (s == null) return "";
        if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0) return '"' + s.replace("\"", "\"\"") + '"';
        return s;
    }

    private static String num(double d) {
        return Double.isNaN(d) ? "" : String.valueOf(Math.round(d * 1000.0) / 1000.0);
    }

    // ---------------------------------------------------------------- mob snapshot

    private static Js mob(EntityLivingBase e, String reason, boolean csvToo) {
        World w = e.worldObj;
        Map<String, Object> st = NmState.read();
        Js o = Js.o().put("kind", "mob").put("reason", reason);
        o.put("tick", e.ticksExisted).put("dim", e.dimension);
        o.put("day", day(w)).put("time", w.getWorldTime()).put("nm_state", st.get("worldState"))
                .put("blood_moon", st.get("isBloodMoon")).put("eclipse", st.get("isEclipse"));
        o.put("type", typeOf(e)).put("class", e.getClass().getName()).put("id", e.entityId);
        o.put("x", e.posX).put("y", e.posY).put("z", e.posZ);
        o.put("health", e.getHealth()).put("max_health", e.getMaxHealth());
        double dmg = attr(e, SharedMonsterAttributes.attackDamage);
        double spd = attr(e, SharedMonsterAttributes.movementSpeed);
        double fol = attr(e, SharedMonsterAttributes.followRange);
        double kb = attr(e, SharedMonsterAttributes.knockbackResistance);
        o.put("attack_damage", dmg).put("speed", spd).put("follow_range", fol).put("knockback_res", kb);
        o.put("armor", e.getTotalArmorValue());
        try {
            o.put("ai_move_speed", e.getAIMoveSpeed());
        } catch (Throwable t) {
            // ignore
        }
        // every attribute the entity has, with base value and modifiers (Nightmare Mode may set base or add modifiers)
        List<Js> attrs = new ArrayList<>();
        try {
            for (Object a : e.getAttributeMap().getAllAttributes()) {
                AttributeInstance ai = (AttributeInstance) a;
                Js j = Js.o().put("name", ai.func_111123_a().getAttributeUnlocalizedName())
                        .put("base", ai.getBaseValue()).put("value", ai.getAttributeValue());
                Collection<?> mods = ai.func_111122_c();
                if (mods != null && !mods.isEmpty()) {
                    List<Js> ml = new ArrayList<>();
                    for (Object m : mods) {
                        AttributeModifier am = (AttributeModifier) m;
                        ml.add(Js.o().put("name", am.getName()).put("amount", am.getAmount()).put("op", am.getOperation()));
                    }
                    j.put("mods", ml);
                }
                attrs.add(j);
            }
        } catch (Throwable t) {
            // ignore
        }
        o.put("attributes", attrs);
        o.put("effects", effects(e));
        List<Object> eq = new ArrayList<>();
        ItemStack[] slots = new ItemStack[5];
        for (int i = 0; i < 5; i++) {
            try {
                slots[i] = e.getEquipmentInSlot(i);
            } catch (Throwable t) {
                slots[i] = null;
            }
            eq.add(stack(slots[i]));
        }
        o.put("equipment", eq);
        String target = "";
        try {
            if (e instanceof EntityLiving) {
                EntityLivingBase t = ((EntityLiving) e).getAttackTarget();
                if (t != null) target = typeOf(t);
            }
        } catch (Throwable t) {
            // ignore
        }
        o.put("target", target);
        try {
            o.put("child", e.isChild());
        } catch (Throwable t) {
            // ignore
        }
        Object eclipsed = NmState.util("getIsMobEclipsed", EntityLivingBase.class, e);
        if (eclipsed != null) o.put("nm_mob_eclipsed", eclipsed);
        Object nite = NmState.util("getNiteMultiplier", null, null);
        if (nite != null) o.put("nm_nite_multiplier", nite);
        boolean boss = bossLike(e);
        o.put("boss_like", boss);
        if (csvToo) {
            csvRow(String.join(",", String.valueOf(e.ticksExisted), String.valueOf(day(w)), String.valueOf(st.get("worldState")),
                    String.valueOf(st.get("isBloodMoon")), String.valueOf(st.get("isEclipse")), String.valueOf(e.dimension),
                    csvEsc(typeOf(e)), csvEsc(e.getClass().getName()), String.valueOf(e.entityId),
                    num(e.posX), num(e.posY), num(e.posZ), num(e.getHealth()), num(e.getMaxHealth()),
                    num(dmg), num(spd), String.valueOf(e.getTotalArmorValue()), num(fol), num(kb),
                    csvEsc(effectsShort(e)), csvEsc(stackShort(slots[0])), csvEsc(stackShort(slots[4])),
                    csvEsc(stackShort(slots[3])), csvEsc(stackShort(slots[2])), csvEsc(stackShort(slots[1])),
                    csvEsc(target), String.valueOf(boss), reason));
        }
        return o;
    }

    /** What counts as "the same stats": a change of any of these logs a new snapshot. */
    private static String signature(EntityLivingBase e) {
        return num(e.getMaxHealth()) + "|" + num(attr(e, SharedMonsterAttributes.attackDamage)) + "|"
                + num(attr(e, SharedMonsterAttributes.movementSpeed)) + "|" + e.getTotalArmorValue() + "|"
                + num(attr(e, SharedMonsterAttributes.followRange)) + "|" + effectsShort(e) + "|" + typeOf(e);
    }

    /** Log a snapshot of one mob right now (used by /nmrec snap). */
    public static void snapshot(EntityLivingBase e, String reason) {
        try {
            log(mob(e, reason, true));
        } catch (Throwable t) {
            // ignore
        }
    }

    // ---------------------------------------------------------------- server tick

    public static void serverTick(MinecraftServer server) {
        if (events == null) return;
        hook("server_tick");
        try {
            int tick = server.getTickCounter();
            WorldServer[] worlds = server.worldServers;
            if (worlds == null || worlds.length == 0 || worlds[0] == null) return;
            if (!catalogDone) {
                catalogDone = true;
                writeCatalog();
            }
            if (tick % 20 == 0) stateCheck(worlds[0], tick);
            if (tick % 5 == 0) scan(worlds, tick);
            if (tick % 600 == 0) regenSummary(tick);
        } catch (Throwable t) {
            log(Js.o().put("kind", "error").put("where", "serverTick").put("msg", String.valueOf(t)));
        }
    }

    private static void stateCheck(WorldServer w, int tick) {
        Map<String, Object> st = NmState.read();
        st.put("_day", day(w));
        st.put("_timeOfDay", w.getWorldTime() % 24000);
        st.put("_difficulty", w.difficultySetting);
        try {
            st.put("_moonPhase", w.provider.getMoonPhase(w.getWorldTime()));
        } catch (Throwable t) {
            // ignore
        }
        st.put("_raining", w.isRaining());
        st.put("_thundering", w.isThundering());
        Js changed = Js.o();
        boolean any = false;
        for (Map.Entry<String, Object> en : st.entrySet()) {
            String k = en.getKey();
            if (k.equals("_timeOfDay")) continue;
            Object old = lastState.get(k);
            if (!Objects.equals(old, en.getValue())) {
                changed.put(k, old + " -> " + en.getValue());
                any = true;
            }
        }
        boolean beat = tick % 1200 == 0;
        if (any || beat) {
            Js o = Js.o().put("kind", "state").put("server_tick", tick).put("reason", any ? "changed" : "heartbeat")
                    .put("world_time", w.getWorldTime()).put("total_time", w.getTotalWorldTime());
            if (any) o.put("changed", changed);
            o.put("hooks", hooks());
            o.put("values", st);
            int players = w.playerEntities == null ? 0 : w.playerEntities.size();
            o.put("players", players);
            log(o);
            lastState.clear();
            lastState.putAll(st);
        }
    }

    private static void scan(WorldServer[] worlds, int tick) {
        Set<Integer> live = new HashSet<>();
        int budget = 60; // snapshots per scan, keeps a big mob farm from stalling the tick
        for (WorldServer w : worlds) {
            if (w == null) continue;
            List<?> list;
            try {
                list = new ArrayList<Object>(w.loadedEntityList);
            } catch (Throwable t) {
                continue;
            }
            // boss-like mobs in this world, for the near-boss filter and the periodic boss sample
            List<EntityLivingBase> bosses = new ArrayList<>();
            for (Object o : list) {
                if (o instanceof EntityLivingBase && !(o instanceof EntityPlayer) && bossLike((Entity) o)) bosses.add((EntityLivingBase) o);
            }
            boolean bossSample = !bosses.isEmpty() && tick - lastBossTick >= 100;
            if (bossSample) lastBossTick = tick;
            for (Object o : list) {
                Entity e = (Entity) o;
                if (e.isDead) continue;
                live.add(e.entityId);
                if (e instanceof EntityPlayer) continue;
                if (e instanceof EntityLivingBase) {
                    EntityLivingBase m = (EntityLivingBase) e;
                    if (e.ticksExisted < 20) continue; // let Nightmare Mode finish setting stats
                    String sig = signature(m);
                    String old = seenSig.get(e.entityId);
                    boolean isNew = old == null;
                    boolean changed = !isNew && !old.equals(sig) && tick - seenTick.getOrDefault(e.entityId, 0) >= 40;
                    boolean boss = bosses.contains(m);
                    if ((isNew || changed) && budget > 0) {
                        budget--;
                        Js j = mob(m, isNew ? "spawn" : "changed", true);
                        if (!boss && !bosses.isEmpty()) j.put("near_boss", nearAny(e, bosses, 48));
                        log(j);
                        seenSig.put(e.entityId, sig);
                        seenTick.put(e.entityId, tick);
                    } else if (boss && bossSample) {
                        log(mob(m, "boss_sample", false));
                    }
                } else if (!bosses.isEmpty() && !seenOther.contains(e.entityId) && interesting(e) && nearAny(e, bosses, 48)) {
                    seenOther.add(e.entityId);
                    Js j = Js.o().put("kind", "boss_entity").put("type", typeOf(e)).put("class", e.getClass().getName())
                            .put("id", e.entityId).put("x", e.posX).put("y", e.posY).put("z", e.posZ)
                            .put("motion", Arrays.asList(e.motionX, e.motionY, e.motionZ)).put("age", e.ticksExisted);
                    j.put("owner", ownerOf(e));
                    j.put("ctx", ctx(w));
                    log(j);
                }
            }
        }
        // forget entities that are gone, so ids can be reused and maps stay small
        seenSig.keySet().retainAll(live);
        seenTick.keySet().retainAll(live);
        seenOther.retainAll(live);
    }

    private static boolean interesting(Entity e) {
        return !(e instanceof EntityItem) && !(e instanceof EntityXPOrb) && !(e instanceof EntityPainting)
                && !(e instanceof EntityItemFrame) && !(e instanceof EntityFallingSand) && !(e instanceof EntityBoat)
                && !(e instanceof EntityMinecart);
    }

    private static boolean nearAny(Entity e, List<EntityLivingBase> bosses, double r) {
        for (EntityLivingBase b : bosses) {
            if (b == e) continue;
            if (e.getDistanceSqToEntity(b) <= r * r) return true;
        }
        return false;
    }

    /** Best-effort owner of a projectile: looks for a field holding an Entity (shooter, thrower, shootingEntity, owner). */
    private static String ownerOf(Entity e) {
        try {
            for (Class<?> c = e.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                    if (Entity.class.isAssignableFrom(f.getType()) && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                        f.setAccessible(true);
                        Object v = f.get(e);
                        if (v instanceof Entity && v != e && !(v instanceof EntityPlayer) && !f.getName().toLowerCase(java.util.Locale.ROOT).contains("riding")) {
                            return typeOf((Entity) v) + "#" + ((Entity) v).entityId + " via " + f.getName();
                        }
                    }
                }
            }
        } catch (Throwable t) {
            // ignore
        }
        return "";
    }

    private static void writeCatalog() {
        try {
            List<Js> list = new ArrayList<>();
            for (int id = 0; id < 4096; id++) {
                String n = EntityList.getStringFromID(id);
                Class<?> c = EntityList.getClassFromID(id);
                if (n != null || c != null) {
                    list.add(Js.o().put("id", id).put("name", n).put("class", c == null ? null : c.getName()));
                }
            }
            File f = new File(dir, "entities.json");
            try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                Js.write(sb, list);
                w.write(sb.toString());
            }
            log(Js.o().put("kind", "catalog").put("entities", list.size()).put("file", f.getName()));
        } catch (Throwable t) {
            log(Js.o().put("kind", "error").put("where", "catalog").put("msg", String.valueOf(t)));
        }
    }

    // ---------------------------------------------------------------- damage

    public static void setAllDamage(boolean on) {
        allDamage = on;
    }

    public static boolean allDamage() {
        return allDamage;
    }

    /** Called after EntityLivingBase.damageEntity: raw amount, health before and after. */
    public static void onDamage(EntityLivingBase victim, DamageSource src, float amount, float before) {
        try {
            if (events == null || src == null) return;
            hook("damage");
            Entity attacker = src.getEntity();
            Entity direct = src.getSourceOfDamage();
            boolean victimPlayer = victim instanceof EntityPlayer;
            boolean victimBoss = bossLike(victim);
            boolean attackerBoss = attacker != null && bossLike(attacker);
            boolean directBoss = direct != null && bossLike(direct);
            boolean mobAttacker = attacker instanceof EntityLivingBase && !(attacker instanceof EntityPlayer);
            boolean want = allDamage || victimBoss || attackerBoss || directBoss || (victimPlayer && (mobAttacker || attacker == null || direct != null));
            if (!want) return;
            if (dmgLines++ > 50000) return;
            float after = victim.getHealth();
            Js o = Js.o().put("kind", "damage").put("server", !victim.worldObj.isRemote)
                    .put("victim", typeOf(victim)).put("victim_id", victim.entityId)
                    .put("victim_class", victim.getClass().getName());
            if (victimPlayer) o.put("victim_name", victim.getEntityName());
            o.put("raw_amount", amount).put("health_before", before).put("health_after", after)
                    .put("lost", before - after).put("victim_armor", victim.getTotalArmorValue())
                    .put("victim_max_health", victim.getMaxHealth());
            o.put("damage_type", src.getDamageType()).put("projectile", src.isProjectile()).put("explosion", src.isExplosion())
                    .put("magic", src.isMagicDamage()).put("fire", src.isFireDamage()).put("unblockable", src.isUnblockable())
                    .put("difficulty_scaled", src.isDifficultyScaled());
            if (attacker != null) {
                o.put("attacker", typeOf(attacker)).put("attacker_class", attacker.getClass().getName()).put("attacker_id", attacker.entityId);
                if (attacker instanceof EntityLivingBase) {
                    EntityLivingBase a = (EntityLivingBase) attacker;
                    o.put("attacker_attack_damage", attr(a, SharedMonsterAttributes.attackDamage))
                            .put("attacker_max_health", a.getMaxHealth()).put("attacker_health", a.getHealth())
                            .put("attacker_effects", effectsShort(a));
                    ItemStack held = a.getHeldItem();
                    if (held != null) o.put("attacker_held", stackShort(held));
                }
            }
            if (direct != null && direct != attacker) {
                o.put("direct", typeOf(direct)).put("direct_class", direct.getClass().getName()).put("direct_id", direct.entityId);
            }
            o.put("tick", victim.ticksExisted).put("ctx", ctx(victim.worldObj));
            log(o);
        } catch (Throwable t) {
            // ignore
        }
    }

    // ---------------------------------------------------------------- heal (mob health regen)

    /** Called at the start of EntityLivingBase.heal. Side is told by World.isRemote. */
    public static void onHeal(EntityLivingBase e, float amount) {
        try {
            if (events == null || e instanceof EntityPlayer || e.worldObj == null) return;
            hook("heal");
            boolean client = e.worldObj.isRemote;
            String key = (client ? "client:" : "server:") + typeOf(e);
            synchronized (healCount) {
                int[] c = healCount.computeIfAbsent(key, k -> new int[2]);
                c[0]++;
                c[1] += Math.round(amount * 100);
            }
            if (healLines++ > 3000) return;
            // caller chain (skipping our own frames) shows which code asked for the heal, e.g. a Nightmare Mode mixin handler
            StackTraceElement[] st = new Throwable().getStackTrace();
            List<String> frames = new ArrayList<>();
            for (int i = 0; i < st.length && frames.size() < 4; i++) {
                String cn = st[i].getClassName();
                if (cn.startsWith("btcf.nmrecorder")) continue;
                if (cn.endsWith("EntityLivingBase") && st[i].getMethodName().equals("heal")) continue;
                frames.add(cn + "." + st[i].getMethodName() + ":" + st[i].getLineNumber());
            }
            Js o = Js.o().put("kind", "regen").put("side", client ? "client" : "server")
                    .put("type", typeOf(e)).put("id", e.entityId).put("amount", amount)
                    .put("health", e.getHealth()).put("max_health", e.getMaxHealth()).put("age", e.ticksExisted)
                    .put("ticks_since_attacked", e.ticksExisted - e.getLastAttackerTime()).put("callers", frames);
            log(o);
        } catch (Throwable t) {
            // ignore
        }
    }

    private static void regenSummary(int tick) {
        Js sum = Js.o();
        synchronized (healCount) {
            if (healCount.isEmpty()) return;
            for (Map.Entry<String, int[]> en : healCount.entrySet()) {
                sum.put(en.getKey(), Js.o().put("calls", en.getValue()[0]).put("hp_total", en.getValue()[1] / 100.0));
            }
        }
        log(Js.o().put("kind", "regen_summary").put("server_tick", tick).put("by_side_and_type", sum));
    }

    // ---------------------------------------------------------------- achievements

    private static String curEventType;
    private static String curEventData;

    public static void achievementEventStart(Object type, Object data) {
        hook("achievement_event");
        try {
            curEventType = type == null ? null : type.getClass().getName();
            curEventData = data == null ? "null" : data.getClass().getName() + " " + String.valueOf(data);
        } catch (Throwable t) {
            curEventData = "?";
        }
    }

    public static void achievementEventEnd() {
        curEventType = null;
        curEventData = null;
    }

    public static void onAchievement(EntityPlayer p, Achievement a) {
        try {
            if (events == null) return;
            hook("achievement");
            Js o = Js.o().put("kind", "achievement").put("player", p.getEntityName());
            o.put("achievement", String.valueOf(a)).put("class", a.getClass().getName());
            try {
                o.put("description", a.getDescription());
            } catch (Throwable t) {
                // ignore
            }
            o.put("trigger_event", curEventType).put("trigger_data", curEventData);
            o.put("ctx", ctx(p.worldObj));
            log(o);
        } catch (Throwable t) {
            // ignore
        }
    }
}
