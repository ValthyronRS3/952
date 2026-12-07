package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11P2 hunter: Anachronia Big Game Hunter (RS3 wiki "Anachronia Big Game Hunter" + "/Strategies", the dinosaur, bait
 * pad, scorpion, pressure plate, tree, jungle vines, wooden spear, poison frog and Hunter mark pages).
 *
 * <p>"a non-combat, single-player activity where players hunt dinosaurs": start an encounter at the arena's bait pad with the
 * dinosaur's bait and its Hunter/Slayer levels; cut jungle logs from the trees and vines from the jungle vines; fletch logs
 * into wooden spears (10 Fletching XP, 4 ticks); tip spears at the three poison frogs; build the pressure plate (1 log, 15
 * ticks, 250 Hunter XP) and scorpions on the rubble (1 log + 1 vine, 10 ticks, 250 XP), arm them with poison-tipped spears
 * (10 ticks, 250 XP), place the bait on the plate (4 ticks, 250 XP). The scorpions fire: the dinosaur's weak poison deals
 * 30,000, the average one 15,000, the resisted one 7,500 ("rerolled every time dinosaurs go into hiding"); every dinosaur has
 * 90,000 life points. The dead dinosaur is skinned for the table's Hunter/Slayer XP, its drops and one Hunter mark (the k-th
 * dinosaur of a double/triple encounter pays k times the XP, loot and marks). "It takes a total of 6 seconds (10 game ticks)
 * within the circle before the dinosaur detects the player" - then it flees, the traps are destroyed and the next encounter
 * has one dinosaur. Double 10/160, triple 1/160. "Each dinosaur species can be hunted 5 to 6 times, after which you have a
 * 1-hour cooldown" ("The herd of creatures is currently in hiding. Come back later."). Leaving the arena removes the Big Game
 * Hunter items ("All ... are removed from the inventory when leaving") and ends the encounter.
 *
 * <p>The arena is the real 2721 overworld scene: its tree/vine/rubble/pressure-plate multilocs are driven by varbits that
 * this class publishes to the hunter only (a private copy of the arena, like retail's instance). The dinosaur and the frogs
 * are private NPCs ({@link Native950QuestNpcs}).
 *
 * <p>Verified task timing: five-tick poison extraction gives Herblore XP equal to the real level (1-120);
 * skinning takes ten ticks. The permanent Quick traps reward shortens building, arming, plate building and baiting.
 *
 * <p>APPROX (wiki silent), each listed in the report: detection radius {@link #DETECT_RADIUS}; the dinosaur's patrol is a
 * circle of radius {@link #PATROL_RADIUS} around the plate (retail: "a set pattern ... often ... a circular shape"), no roars,
 * no jadinkos, no tall grass, no bind when stepped on; two frogs of each colour at fixed offsets; one spear per extraction,
 * frogs replenish after 200 ticks ("two minutes"); a tree/vine cut succeeds with
 * 50% + Woodcutting/4 (max 90%) every 4 ticks and gives Woodcutting XP equal to the Woodcutting level ("1-99 ... varies by the
 * player's level"), no depletion; the bait cutscene is resolved at once (every armed scorpion fires, the first one to fire is
 * destroyed, the others keep their frame); the unpublished secondary drop weights (see the table); Quick start
 * behaves as Start encounter. Not built: base camp bait box, Skeka's hypnowand pieces (need the aged journal),
 * exact enhanced multi-dinosaur maul-piece rates (not published).
 *
 * <p>Persisted in feature tag {@link #TAG} (SKILLS11P2 hunter range 125-129): version byte, Hunter marks (int), dinosaurs
 * skinned (int). Per-species hunt counts, poison order and absolute cooldown expiry are saved separately in tag193
 * by Native950HunterBigGameState; expired cooldowns renew only when that herd is next requested.
 */
public final class Native950HunterBigGame {
    public static final int TAG = 125, VERSION = 1, BYTES = 9;
    static final int JUNGLE_LOGS = 47942, VINE = 47943, SPEAR = 47944, SPEAR_GOLDEN = 47945, SPEAR_PHANTASMAL = 47946, SPEAR_SKY = 47947;
    static final int FROG_GOLDEN = 26439, FROG_PHANTASMAL = 26440, FROG_SKY = 26441, FROG_DEPLETED = 26442;
    /** Poison colour index 0 golden, 1 phantasmal, 2 sky-blue (scorpion options 2/3/4 in the same order). */
    static final int[] POISON_SPEAR = {SPEAR_GOLDEN, SPEAR_PHANTASMAL, SPEAR_SKY}, FROGS = {FROG_GOLDEN, FROG_PHANTASMAL, FROG_SKY};
    static final String[] POISON_NAME = {"golden", "phantasmal", "sky-blue"};
    static final int[] POISON_DAMAGE = {30000, 15000, 7500};
    static final int LIFE_POINTS = 90000, DETECT_TICKS = 10, DETECT_RADIUS = 6, PATROL_RADIUS = 12, ARENA_RADIUS = 40,
            FROG_REPLENISH = 200, BUILD_TICKS = 10, ARM_TICKS = 10, PLATE_TICKS = 15, BAIT_TICKS = 4, CUT_TICKS = 4, FLETCH_TICKS = 4,
            EXTRACT_TICKS = 5, TRAP_XP = 250, FLETCH_XP = 10, COOLDOWN_MS = 60 * 60 * 1000;
    static final int PLATE_EMPTY = 1, PLATE_BUILT = 2, PLATE_BAITED = 3, RUBBLE = 1, BUILT = 2, ARMED = 3;
    static final int TAG_DINO = 0x48424700, TAG_FROG = 0x48424710; // private NPC tags ("HBG")
    static IntUnaryOperator rolls = bound -> ThreadLocalRandom.current().nextInt(bound);
    static java.util.function.LongSupplier clock = System::currentTimeMillis;

    static final class Dino {
        final int tier, npc, corpse, hunter, slayer, bait, meat; final double hunterXp, slayerXp; final String name;
        final List<Spot> spots = new ArrayList<Spot>();
        final List<Loot> hide = new ArrayList<Loot>(), primary = new ArrayList<Loot>(), secondary = new ArrayList<Loot>(), tert = new ArrayList<Loot>();
        int padObject = -1; WorldTile pad;
        Dino(int tier, String name, int npc, int corpse, int hunter, int slayer, double hunterXp, double slayerXp, int bait, int meat) {
            this.tier = tier; this.name = name; this.npc = npc; this.corpse = corpse; this.hunter = hunter; this.slayer = slayer;
            this.hunterXp = hunterXp; this.slayerXp = slayerXp; this.bait = bait; this.meat = meat;
        }
        boolean playable() { return pad != null && plate() != null; }
        Spot plate() { for (Spot s : spots) if (s.kind.equals("PLATE")) return s; return null; }
    }
    static final class Spot { final String kind; final int object, x, y; Spot(String k, int o, int x, int y) { kind = k; object = o; this.x = x; this.y = y; } }
    static final class Loot { final int num, den, item, min, max; final String name; Loot(int n, int d, int i, int mi, int ma, String nm) { num = n; den = d; item = i; min = mi; max = ma; name = nm; } }

    /** A player's hunting session in one arena (retail: the instance plus the species' hunt counter). */
    static final class Encounter {
        final Player player; final Dino dino; final int[] damage = new int[3];
        final Map<Integer, Integer> values = new LinkedHashMap<Integer, Integer>(); // varbit -> published value
        final Map<Integer, Integer> armedWith = new LinkedHashMap<Integer, Integer>(); // rubble varbit -> poison index
        final Map<Integer, Long> depletedUntil = new LinkedHashMap<Integer, Long>(); // frog slot -> replenish tick
        int dinosaurs, killed, hp, alert, waypoint, repelled; boolean active, dead, failedLast; WorldObject corpse; long tick, generation;
        Item[] pendingLoot; // Rolled once per corpse; capacity/controller refusal cannot reroll it.
        Encounter(Player p, Dino d) { player = p; dino = d; }
    }
    static final class Session { int huntsLeft; int[] damage; long hidingUntil; }

    private static final Map<String, Dino> DINOS = new LinkedHashMap<String, Dino>();
    private static final Map<Integer, Dino> BY_PAD = new LinkedHashMap<Integer, Dino>();
    private static final Map<Player, Encounter> ENCOUNTERS = new IdentityHashMap<Player, Encounter>();
    private static final Map<Player, Map<String, Session>> SESSIONS = new IdentityHashMap<Player, Map<String, Session>>();
    static { load(); }

    private Native950HunterBigGame() { }

    static Map<String, Dino> dinos() { return Collections.unmodifiableMap(DINOS); }
    static Encounter encounter(Player p) { return ENCOUNTERS.get(p); }
    static void forget() { for (Encounter e : new ArrayList<Encounter>(ENCOUNTERS.values())) end(e, false); ENCOUNTERS.clear(); SESSIONS.clear(); }

    // ------------------------------------------------------------------ saved marks

    public static boolean validSaved(byte[] data) { return data != null && data.length == BYTES && data[0] == VERSION; }
    static int[] saved(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (!validSaved(raw)) return new int[2];
        ByteBuffer b = ByteBuffer.wrap(raw, 1, 8); return new int[]{b.getInt(), b.getInt()};
    }
    public static int marks(Player p) { return saved(p)[0]; }
    public static int skinned(Player p) { return saved(p)[1]; }
    private static void save(Player p, int marks, int skinned) {
        Native950FeatureState.put(p, TAG, ByteBuffer.allocate(BYTES).put((byte) VERSION).putInt(marks).putInt(skinned).array());
    }

    // ------------------------------------------------------------------ routing

    static Dino arenaOfPad(int objectId) { return BY_PAD.get(objectId); }
    private static Spot spotAt(WorldObject o) {
        for (Dino d : DINOS.values()) for (Spot s : d.spots) if (s.object == o.getId() && s.x == o.getX() && s.y == o.getY()) return s;
        return null;
    }
    private static int varbit(WorldObject o) { try { return o.getDefinitions().configFileId; } catch (RuntimeException e) { return -1; } }

    public static boolean handlesObject(WorldObject o, int option) {
        if (o == null || option < 1 || option > 5) return false;
        Dino pad = arenaOfPad(o.getId());
        if (pad != null && pad.playable() && o.getX() == pad.pad.getX() && o.getY() == pad.pad.getY()) return option <= 2;
        if (spotAt(o) != null) return true;
        for (Dino d : DINOS.values()) if (d.corpse == o.getId()) return option == 1;
        return false;
    }
    /** Native client clicks the currently rendered multiloc child, never its invisible scene parent. */
    public static boolean matches(WorldObject base, int clickedId, Player player) {
        if (base == null || player == null || base.getPlane() != player.getPlane()) return false;
        Encounter e = ENCOUNTERS.get(player); Spot s = spotAt(base);
        if (e == null || s == null || !e.dino.spots.contains(s)) return false;
        com.rs.cache.loaders.ObjectDefinitions d = base.getDefinitions();
        if (d.transforms == null || d.configFileId < 0) return false;
        int value = player.getVarsManager().getBitValue(d.configFileId);
        int child = value >= 0 && value < d.transforms.length - 1 ? d.transforms[value] : d.transforms[d.transforms.length - 1];
        return child >= 0 && child == clickedId;
    }

    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || option != 1) return false;
        for (int f : FROGS) if (npc.getId() == f) return true;
        return npc.getId() == FROG_DEPLETED;
    }
    public static boolean handlesItem(int itemId, String option) {
        return itemId == JUNGLE_LOGS && ("Fletch".equalsIgnoreCase(option) || "Fletch-3".equalsIgnoreCase(option));
    }

    public static boolean object(Player p, WorldObject o, int option) {
        if (!handlesObject(o, option) || !Native950ThievingHunterAssets.ready(p)) return false;
        Dino pad = arenaOfPad(o.getId());
        if (pad != null) return start(p, pad);
        Encounter e = ENCOUNTERS.get(p);
        for (Dino d : DINOS.values()) if (d.corpse == o.getId()) return e != null && same(e.corpse, o) && beginSkin(p, e);
        Spot s = spotAt(o);
        if (e == null || !e.dino.spots.contains(s)) { p.sendMessage("Nothing interesting happens."); return false; }
        int vb = varbit(o), value = e.values.getOrDefault(vb, 0);
        switch (s.kind) {
            case "TREE": return value == 1 && option == 1 && timed(p, new Cut(e, false));
            case "VINE": return value == 2 && option == 1 && timed(p, new Cut(e, true));
            case "RUBBLE":
                if (value == RUBBLE && option == 1) return timed(p, new Build(e, vb));
                if (value == BUILT && option >= 1 && option <= 4) return Native950HunterBigGameUi.arm(p, o, e, vb, option == 1 ? -1 : option - 2);
                if (value == ARMED && option == 2) return retrieve(e, vb);
                return false;
            case "PLATE":
                if (value == PLATE_EMPTY && option == 1) return timed(p, new Plate(e, vb));
                if (value == PLATE_BUILT && option == 1) return bait(p, e, vb);
                return false;
            default: return false;
        }
    }
    private static boolean same(WorldObject a, WorldObject b) { return a != null && b != null && a.getId() == b.getId() && a.getX() == b.getX() && a.getY() == b.getY(); }

    // ------------------------------------------------------------------ encounter lifecycle

    static boolean levels(Player p, int hunter, int slayer) {
        return p.getSkills().getLevel(Skills.HUNTER) >= hunter && p.getSkills().getLevel(Skills.SLAYER) >= slayer;
    }
    static Session session(Player p, Dino d) {
        Native950HunterBigGameState.State stored = Native950HunterBigGameState.state(p);
        if (!stored.valid) return null;
        Map<String, Session> m = SESSIONS.get(p);
        if (m == null) { m = stored.sessions; SESSIONS.put(p, m); }
        Session s = m.get(d.name);
        if (s == null || s.huntsLeft <= 0 && clock.getAsLong() >= s.hidingUntil) {
            s = new Session();
            s.huntsLeft = 5 + rolls.applyAsInt(2);            // "can be hunted 5 to 6 times"
            int weak = rolls.applyAsInt(3), mid = (weak + 1 + rolls.applyAsInt(2)) % 3;
            s.damage = new int[3];
            s.damage[weak] = POISON_DAMAGE[0]; s.damage[mid] = POISON_DAMAGE[1]; s.damage[3 - weak - mid] = POISON_DAMAGE[2];
            m.put(d.name, s);
            Native950HunterBigGameState.save(p, m);
        }
        return s;
    }

    /** Bait pad: Start encounter / Quick start. */
    static boolean start(Player p, Dino d) {
        if (!cacheBound(d)) { p.sendMessage("This hunting area is unavailable because its cache bindings have changed."); return false; }
        if (!levels(p, d.hunter, d.slayer)) { p.sendMessage("You need level " + d.hunter + " Hunter and level " + d.slayer + " Slayer to hunt the " + d.name.toLowerCase(Locale.ROOT) + "."); return false; }
        if (!Native950LeagueRelics.animalWrangler(p) && !p.getInventory().containsItem(d.bait, 1)) { p.sendMessage("You need some bait to lure out the " + d.name.toLowerCase(Locale.ROOT) + "."); return false; }
        Session s = session(p, d);
        if (s == null) { p.sendMessage("Your saved Big Game Hunter herds are unavailable; they have been preserved."); return false; }
        if (s.huntsLeft <= 0) { p.sendMessage("The herd of creatures is currently in hiding. Come back later."); return false; }
        Encounter e = ENCOUNTERS.get(p);
        if (e != null && e.dino != d) { end(e, true); e = null; }
        if (e != null && e.active) { p.sendMessage("You are already hunting."); return false; }
        boolean single = e != null && e.failedLast;
        if (e == null) { e = new Encounter(p, d); ENCOUNTERS.put(p, e); }
        System.arraycopy(s.damage, 0, e.damage, 0, 3);
        // "When starting a new encounter ... the pressure plate and any scorpions built are destroyed"; materials are kept.
        for (Spot sp : d.spots) {
            int vb = objectVarbit(sp);
            int v = sp.kind.equals("TREE") ? 1 : sp.kind.equals("VINE") ? 2 : sp.kind.equals("RUBBLE") ? RUBBLE : PLATE_EMPTY;
            publish(e, vb, v);
        }
        e.armedWith.clear();
        int roll = rolls.applyAsInt(160);                       // double 10/160, triple 1/160
        e.dinosaurs = single ? 1 : roll == 0 ? 3 : roll <= 10 ? 2 : 1;
        e.generation++; e.killed = 0; e.hp = LIFE_POINTS; e.alert = 0; e.active = true; e.dead = false; e.failedLast = false; e.waypoint = 0;
        removeCorpse(e);
        spawnDino(e);
        spawnFrogs(e);
        p.sendMessage(e.dinosaurs == 1 ? ("AEIOUaeiou".indexOf(d.name.charAt(0)) >= 0 ? "An " : "A ") + d.name.toLowerCase(Locale.ROOT) + " is lured out of hiding." : e.dinosaurs + " " + d.name.toLowerCase(Locale.ROOT) + "s are lured out of hiding.");
        return true;
    }

    private static int objectVarbit(Spot s) {
        try { return com.rs.cache.loaders.ObjectDefinitions.getObjectDefinitions(s.object).configFileId; } catch (RuntimeException ex) { return -1; }
    }
    static int value(Encounter e, Spot s) { return e.values.getOrDefault(objectVarbit(s), 0); }

    static void publish(Encounter e, int varbit, int value) {
        if (varbit < 0) return;
        e.values.put(varbit, value);
        Player p = e.player;
        p.getVarsManager().setVarBit(varbit, value);
        if (p.getRealChannel() != null && p.getRealChannel().isActive())
            p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitSmall(varbit, value));
    }

    static WorldTile plateCentre(Dino d) { Spot s = d.plate(); return new WorldTile(s.x + 1, s.y + 1, 0); }
    static WorldTile waypoint(Dino d, int i) {
        WorldTile c = plateCentre(d); double a = Math.PI * 2 * (i % 8) / 8.0;
        return new WorldTile(c.getX() + (int) Math.round(Math.cos(a) * PATROL_RADIUS), c.getY() + (int) Math.round(Math.sin(a) * PATROL_RADIUS), 0);
    }
    static NPC dino(Encounter e) { return Native950QuestNpcs.find(e.player, TAG_DINO); }
    private static void spawnDino(Encounter e) {
        Native950QuestNpcs.remove(e.player, TAG_DINO);
        for (int i = 0; i < 8; i++) {
            NPC n = Native950QuestNpcs.summon(e.player, TAG_DINO, e.dino.npc, waypoint(e.dino, e.waypoint), null, 0, ARENA_RADIUS * 2 + 8);
            if (n != null) return;
            e.waypoint = (e.waypoint + 1) % 8;
        }
    }
    static final int[][] FROG_OFFSETS = {{-9, 2}, {-9, -2}, {9, 2}, {9, -2}, {2, -9}, {-2, -9}}; // APPROX: two of each colour
    private static void spawnFrogs(Encounter e) {
        WorldTile c = plateCentre(e.dino);
        for (int i = 0; i < FROG_OFFSETS.length; i++) {
            if ((e.repelled & 1 << (i / 2)) != 0 || Native950QuestNpcs.find(e.player, TAG_FROG + i) != null) continue;
            WorldTile t = new WorldTile(c.getX() + FROG_OFFSETS[i][0], c.getY() + FROG_OFFSETS[i][1], 0);
            Native950QuestNpcs.summon(e.player, TAG_FROG + i, FROGS[i / 2], t, null, 0, ARENA_RADIUS * 2 + 8);
        }
    }
    static List<NPC> frogs(Player p) {
        List<NPC> out = new ArrayList<NPC>();
        for (int i = 0; i < FROG_OFFSETS.length; i++) { NPC n = Native950QuestNpcs.find(p, TAG_FROG + i); if (n != null) out.add(n); }
        return out;
    }
    private static void removeCorpse(Encounter e) {
        e.pendingLoot = null;
        if (e.corpse != null) { try { com.rs.game.World.removeObject(e.corpse); } catch (RuntimeException ignored) { } e.corpse = null; }
    }

    /** Leaving the arena (walking out, teleporting, logging out): the encounter ends and the Big Game Hunter items go. */
    static void end(Encounter e, boolean message) {
        ENCOUNTERS.remove(e.player);
        if (e.active) { Session s = sessionIfAny(e.player, e.dino); if (s != null) countHunt(e.player, e.dino, s); } // leaving counts towards the cooldown
        for (Map.Entry<Integer, Integer> v : new ArrayList<Map.Entry<Integer, Integer>>(e.values.entrySet())) publish(e, v.getKey(), 0);
        e.values.clear();
        removeCorpse(e);
        Native950QuestNpcs.remove(e.player, TAG_DINO);
        for (int i = 0; i < FROG_OFFSETS.length; i++) Native950QuestNpcs.remove(e.player, TAG_FROG + i);
        Player p = e.player;
        for (int id : new int[]{JUNGLE_LOGS, VINE, SPEAR, SPEAR_GOLDEN, SPEAR_PHANTASMAL, SPEAR_SKY}) {
            int n = p.getInventory().getItems().getNumberOf(id);
            if (n > 0) p.getInventory().deleteItem(id, n);
        }
        if (message && p.isActive()) p.sendMessage("You leave the hunting area.");
    }
    private static Session sessionIfAny(Player p, Dino d) { Map<String, Session> m = SESSIONS.get(p); return m == null ? null : m.get(d.name); }
    private static void countHunt(Player p, Dino d, Session s) {
        if (s == null || s.huntsLeft <= 0) return;
        if (--s.huntsLeft <= 0) {
            s.hidingUntil = clock.getAsLong() + COOLDOWN_MS;
            Encounter e = ENCOUNTERS.get(p); if (e != null && e.dino == d) e.repelled = 0;
            p.sendMessage("The herd of creatures is currently in hiding. Come back later.");
        }
        Map<String, Session> sessions = SESSIONS.get(p);
        if (sessions != null) Native950HunterBigGameState.save(p, sessions);
    }

    /** End before the character checkpoint: departure counts once, and cooldown time runs offline. */
    public static void onLogout(Player p) {
        Encounter e = ENCOUNTERS.get(p); if (e != null) end(e, false);
        SESSIONS.remove(p);
    }

    /** Detected: "the dinosaur will flee and destroy traps, forcing the player to restart the encounter". */
    static void flee(Encounter e) {
        e.active = false; e.failedLast = true; e.alert = 0;
        for (Spot sp : e.dino.spots) {
            if (sp.kind.equals("RUBBLE")) publish(e, objectVarbit(sp), RUBBLE);
            if (sp.kind.equals("PLATE")) publish(e, objectVarbit(sp), PLATE_EMPTY);
        }
        e.armedWith.clear();
        Native950QuestNpcs.remove(e.player, TAG_DINO);
        e.player.sendMessage("The " + e.dino.name.toLowerCase(Locale.ROOT) + " spots you and flees!");
    }

    /** Once per world tick (Native950HunterSkills11.tick). */
    static void tick() {
        for (Encounter e : new ArrayList<Encounter>(ENCOUNTERS.values())) {
            e.tick++;
            Player p = e.player;
            if (!p.isActive() || p.hasFinished() || p.getPlane() != 0 || !p.withinDistance(plateCentre(e.dino), ARENA_RADIUS)) { end(e, true); continue; }
            for (Map.Entry<Integer, Long> f : new ArrayList<Map.Entry<Integer, Long>>(e.depletedUntil.entrySet()))
                if (e.tick >= f.getValue()) { e.depletedUntil.remove(f.getKey()); if ((e.repelled & 1 << (f.getKey() / 2)) == 0) swapFrog(p, f.getKey(), FROGS[f.getKey() / 2]); }
            if (!e.active || e.dead) continue;
            NPC d = dino(e);
            WorldTile target = waypoint(e.dino, e.waypoint);
            if (d == null || d.hasFinished()) {
                if (p.withinDistance(target, 16)) spawnDino(e);
                else e.waypoint = (e.waypoint + 1) % 8;
                d = dino(e);
            } else if (d.withinDistance(target, 1)) {
                e.waypoint = (e.waypoint + 1) % 8;
            } else if (!d.hasWalkSteps()) d.addWalkSteps(target.getX(), target.getY(), 25, false);
            WorldTile at = d != null ? d : target;
            int notice = Native950LeagueRelics.animalWrangler(p) ? DETECT_TICKS * 2 : DETECT_TICKS;
            if (p.withinDistance(at, DETECT_RADIUS)) { if (++e.alert >= notice) flee(e); }
            else if (e.alert > 0) e.alert--;
        }
    }
    static int frogSlot(Player p, NPC frog) {
        for (int i = 0; i < FROG_OFFSETS.length; i++) if (Native950QuestNpcs.find(p, TAG_FROG + i) == frog) return i;
        return -1;
    }
    /** Native 950 NPCs cannot transform: a depleted/replenished frog is the other definition summoned on the same tile. */
    private static void swapFrog(Player p, int slot, int npcId) {
        NPC old = Native950QuestNpcs.find(p, TAG_FROG + slot);
        WorldTile c = plateCentre(ENCOUNTERS.get(p) != null ? ENCOUNTERS.get(p).dino : DINOS.values().iterator().next());
        WorldTile t = old != null ? new WorldTile(old) : new WorldTile(c.getX() + FROG_OFFSETS[slot][0], c.getY() + FROG_OFFSETS[slot][1], 0);
        Native950QuestNpcs.remove(p, TAG_FROG + slot);
        Native950QuestNpcs.summon(p, TAG_FROG + slot, npcId, t, null, 0, ARENA_RADIUS * 2 + 8);
    }

    // ------------------------------------------------------------------ timed activities

    static boolean timed(Player p, Action a) { return p.getActionManager().setAction(a); }

    /** A progress-bar activity: {@code ticks} after it starts, {@link #done} runs once if the inputs are still there. */
    abstract static class Timed extends Action {
        final Encounter e; final int ticks; int left; WorldTile origin;
        Timed(Encounter e, int ticks) { this.e = e; this.ticks = ticks; }
        abstract boolean ready(Player p);
        abstract boolean done(Player p);
        int animation() { return -1; }
        @Override public boolean start(Player p) { origin = new WorldTile(p); if (ENCOUNTERS.get(p) != e || !ready(p)) return false; left = ticks; if (animation() >= 0) p.setNextAnimation(new Animation(animation())); setActionDelay(p, 0); return true; }
        @Override public boolean process(Player p) { return ENCOUNTERS.get(p) == e && p.getX() == origin.getX() && p.getY() == origin.getY() && ready(p); }
        @Override public int processWithDelay(Player p) { if (!process(p)) return -1; if (--left > 0) return 0; return done(p) ? repeat(p) : -1; }
        int repeat(Player p) { return -1; }
        @Override public void stop(Player p) { setActionDelay(p, 1); }
    }
    static boolean minimum(Player p) {
        if (levels(p, 75, 55)) return true;
        p.sendMessage("You need level 75 Hunter and level 55 Slayer to do that."); return false;
    }

    static final class Cut extends Timed {
        final boolean vine;
        Cut(Encounter e, boolean vine) { super(e, CUT_TICKS); this.vine = vine; }
        @Override boolean ready(Player p) {
            if (Native950Woodcutting.bestHatchet(p) == null) { p.sendMessage("You need a hatchet to cut this."); return false; }
            return Native950Skilling.canGiveItems(p, new Item[]{new Item(vine ? VINE : JUNGLE_LOGS, 1)});
        }
        @Override int animation() { return 879; }
        @Override boolean done(Player p) {
            int wc = p.getSkills().getLevel(Skills.WOODCUTTING);
            left = ticks;
            if (rolls.applyAsInt(100) >= Math.min(90, 50 + wc / 4)) return true;
            if (!Native950Skilling.giveItems(p, new Item[]{new Item(vine ? VINE : JUNGLE_LOGS, 1)})) return false;
            p.getSkills().addXp(Skills.WOODCUTTING, Math.min(99, p.getSkills().getLevelForXp(Skills.WOODCUTTING)));
            p.sendMessage(vine ? "You cut a vine." : "You cut some jungle logs.");
            return true;
        }
        @Override int repeat(Player p) { return 0; }
    }

    /** Fletch uses the original Make-X card; Fletch-3 remains the documented immediate shortcut. */
    public static boolean fletch(Player p, int slot, int itemId, String option) {
        return Native950HunterBigGameUi.fletch(p, slot, itemId, option);
    }

    /** Frog: Extract poison - one wooden spear becomes that frog's poison spear; the frog turns green until it replenishes. */
    public static boolean npc(Player p, NPC frog, int option) {
        Encounter e = ENCOUNTERS.get(p);
        if (!handlesNpc(frog, option) || e == null || Native950QuestNpcs.owner(frog) != p) return false;
        final int slot = frogSlot(p, frog);
        if (slot < 0) return false;
        if (frog.getId() == FROG_DEPLETED || e.depletedUntil.containsKey(slot)) { p.sendMessage("This frog appears to have been depleted of poison."); return false; }
        int colour = -1; for (int i = 0; i < 3; i++) if (FROGS[i] == frog.getId()) colour = i;
        final int c = colour;
        return timed(p, new Timed(e, EXTRACT_TICKS) {
            @Override boolean ready(Player p) {
                if (!p.getInventory().containsItem(SPEAR, 1)) { p.sendMessage("You need a wooden spear to extract the poison."); return false; }
                return !frog.hasFinished() && p.withinDistance(frog, 2) && !e.depletedUntil.containsKey(slot);
            }
            @Override boolean done(Player p) {
                if (!Native950Skilling.exchange(p, new Item[]{new Item(SPEAR, 1)}, new Item[]{new Item(POISON_SPEAR[c], 1)})) return false;
                p.getSkills().addXp(Skills.HERBLORE, Math.min(120, p.getSkills().getLevelForXp(Skills.HERBLORE)));
                e.depletedUntil.put(slot, e.tick + FROG_REPLENISH);
                swapFrog(p, slot, FROG_DEPLETED);
                p.sendMessage("You tip the spear with " + POISON_NAME[c] + " poison.");
                return false;
            }
        });
    }

    static final class Build extends Timed {
        final int vb;
        Build(Encounter e, int vb) { super(e, Native950HunterMarkShop.ticks(e.player, BUILD_TICKS)); this.vb = vb; }
        @Override boolean ready(Player p) {
            if (!minimum(p)) return false;
            if (!p.getInventory().containsItem(JUNGLE_LOGS, 1) || !p.getInventory().containsItem(VINE, 1)) { p.sendMessage("You need a jungle log and a vine to build a scorpion."); return false; }
            return e.values.getOrDefault(vb, 0) == RUBBLE;
        }
        @Override boolean done(Player p) {
            if (!Native950Skilling.exchange(p, new Item[]{new Item(JUNGLE_LOGS, 1), new Item(VINE, 1)}, new Item[0])) return false;
            publish(e, vb, BUILT); Native950HunterBoosts.award(p, TRAP_XP);
            p.sendMessage("You build a scorpion."); return false;
        }
    }
    /** Scorpion (armed): Retrieve spear - "The ammunition can be retrieved at any time before baiting". */
    static boolean retrieve(Encounter e, int vb) {
        Integer colour = e.armedWith.get(vb);
        if (colour == null || !Native950Skilling.giveItems(e.player, new Item[]{new Item(POISON_SPEAR[colour], 1)})) return false;
        e.armedWith.remove(vb); publish(e, vb, BUILT); return true;
    }
    static final class Plate extends Timed {
        final int vb;
        Plate(Encounter e, int vb) { super(e, Native950HunterMarkShop.ticks(e.player, PLATE_TICKS)); this.vb = vb; }
        @Override boolean ready(Player p) {
            if (!minimum(p)) return false;
            if (!p.getInventory().containsItem(JUNGLE_LOGS, 1)) { p.sendMessage("You need a jungle log to build the pressure plate."); return false; }
            return e.values.getOrDefault(vb, 0) == PLATE_EMPTY;
        }
        @Override boolean done(Player p) {
            if (!Native950Skilling.exchange(p, new Item[]{new Item(JUNGLE_LOGS, 1)}, new Item[0])) return false;
            publish(e, vb, PLATE_BUILT); Native950HunterBoosts.award(p, TRAP_XP);
            p.sendMessage("You build the pressure plate."); return false;
        }
    }

    /** Pressure plate (built): Bait - at least one armed scorpion; the scorpions fire when the dinosaur takes the bait. */
    static boolean bait(Player p, final Encounter e, final int vb) {
        if (!e.active || e.dead) { p.sendMessage(e.dead ? "Skin the dinosaur first." : "There is nothing to lure right now."); return false; }
        if (e.armedWith.isEmpty()) { p.sendMessage("At least one scorpion must be built and armed before you can bait the pressure plate."); return false; }
        return timed(p, new Timed(e, Native950HunterMarkShop.ticks(p, BAIT_TICKS)) {
            @Override boolean ready(Player p) {
                if (!levels(p, e.dino.hunter, e.dino.slayer)) { p.sendMessage("You need level " + e.dino.hunter + " Hunter and level " + e.dino.slayer + " Slayer to bait this creature."); return false; }
                if (!Native950LeagueRelics.animalWrangler(p) && !p.getInventory().containsItem(e.dino.bait, 1)) { p.sendMessage("You need some bait."); return false; }
                return e.active && !e.dead && e.values.getOrDefault(vb, 0) == PLATE_BUILT && !e.armedWith.isEmpty();
            }
            @Override boolean done(Player p) {
                if (!Native950LeagueRelics.animalWrangler(p) && !Native950Skilling.exchange(p, new Item[]{new Item(e.dino.bait, 1)}, new Item[0])) return false;
                Native950HunterBoosts.award(p, TRAP_XP);
                fire(e, vb);
                return false;
            }
        });
    }
    static void fire(Encounter e, int plateVarbit) {
        publish(e, plateVarbit, PLATE_BAITED);
        e.alert = 0; // "Baiting the pressure plate resets the detection timer"
        boolean first = true;
        for (Map.Entry<Integer, Integer> a : new ArrayList<Map.Entry<Integer, Integer>>(e.armedWith.entrySet())) {
            int dmg = e.damage[a.getValue()];
            e.hp -= dmg;
            e.player.getSkills().addXp(Skills.SLAYER, dmg == 30000 ? 150 : dmg == 15000 ? 100 : 50);
            e.player.sendMessage("The " + POISON_NAME[a.getValue()] + " poison deals " + String.format(Locale.ROOT, "%,d", dmg) + " damage.");
            publish(e, a.getKey(), first ? RUBBLE : BUILT);    // APPROX: the first scorpion to fire is destroyed
            first = false;
        }
        e.armedWith.clear();
        publish(e, plateVarbit, PLATE_BUILT);
        if (e.hp > 0) { e.player.sendMessage("The " + e.dino.name.toLowerCase(Locale.ROOT) + " survives with " + String.format(Locale.ROOT, "%,d", e.hp) + " life points."); return; }
        e.dead = true;
        NPC d = dino(e);
        WorldTile at = d != null ? new WorldTile(d) : plateCentre(e.dino);
        Native950QuestNpcs.remove(e.player, TAG_DINO);
        e.corpse = new WorldObject(e.dino.corpse, 10, 0, at);
        com.rs.game.World.spawnObject(e.corpse); // APPROX: the carcass is ordinary scenery (retail: inside the private instance)
        e.player.sendMessage("The " + e.dino.name.toLowerCase(Locale.ROOT) + " has been slain.");
    }

    /** Wiki task table: skinning takes ten ticks; full-inventory refusal retains the same rolled corpse. */
    static boolean beginSkin(Player p, Encounter e) {
        if (!e.dead || e.corpse == null) return false;
        if (e.pendingLoot == null) { List<Item> out = roll(e.dino, e.killed + 1, rolls); e.pendingLoot = out.toArray(new Item[out.size()]); }
        if (!Native950Skilling.canGiveItems(p, e.pendingLoot)) { p.sendMessage("You need more backpack space to skin the dinosaur."); return false; }
        final WorldObject corpse = e.corpse;
        return timed(p, new Timed(e, 10) {
            @Override boolean ready(Player player) { return e.dead && e.corpse == corpse && player.withinDistance(corpse, 3); }
            @Override boolean done(Player player) { skin(player, e); return false; }
        });
    }
    /** Remove one less-effective colour, keeping the strongest available; reset when the player leaves. */
    static boolean repel(Player p, int slot) {
        Encounter e = ENCOUNTERS.get(p);
        if (e == null || !e.active || e.dead) { p.sendMessage("Frog repellent can only be used during a Big Game Hunter encounter."); return false; }
        List<Integer> removable = new ArrayList<>();
        for (int i = 0; i < 3; i++) if (e.damage[i] < 30000 && (e.repelled & 1 << i) == 0) removable.add(i);
        if (removable.isEmpty()) { p.sendMessage("Only the most effective poison frogs remain."); return false; }
        Item item = p.getInventory().getItem(slot);
        if (!Native950HunterMarkShop.consume(p, slot, item, Native950HunterMarkShop.REPELLENT, () -> ENCOUNTERS.get(p) == e && e.active && !e.dead)) return false;
        int colour = removable.get(rolls.applyAsInt(removable.size())); e.repelled |= 1 << colour;
        for (int i = colour * 2; i < colour * 2 + 2; i++) { Native950QuestNpcs.remove(p, TAG_FROG + i); e.depletedUntil.remove(i); }
        p.sendMessage("The " + POISON_NAME[colour] + " poison frogs flee from your repellent."); return true;
    }
    /** Consume only for an actually hiding selected herd; the renewed herd receives a fresh poison order. */
    static boolean lure(Player p, int slot, Item item, String name) {
        Dino d = DINOS.get(name); if (d == null || ENCOUNTERS.get(p) != null) return false;
        Session s = session(p, d);
        if (s == null || s.huntsLeft > 0 || s.hidingUntil <= clock.getAsLong()) { p.sendMessage("That herd is already available to hunt."); return false; }
        if (!Native950HunterMarkShop.consume(p, slot, item, Native950HunterMarkShop.LURE,
                () -> ENCOUNTERS.get(p) == null && sessionIfAny(p, d) == s && s.huntsLeft == 0 && s.hidingUntil > clock.getAsLong())) return false;
        s.hidingUntil = 0; session(p, d);
        p.sendMessage("The " + d.name.toLowerCase(Locale.ROOT) + " herd emerges from hiding."); return true;
    }

    /** Dead dinosaur: Skin - XP, drops and a Hunter mark, all times k for the k-th dinosaur of the encounter. */
    static boolean skin(Player p, Encounter e) {
        if (p != e.player || ENCOUNTERS.get(p) != e || !e.dead || e.corpse == null) return false;
        int k = e.killed + 1;
        if (e.pendingLoot == null) {
            List<Item> loot = roll(e.dino, k, rolls);
            if (Native950LeagueRelics.animalWrangler(p)) for (int i = 0; i < loot.size(); i++) loot.set(i, new Item(loot.get(i).getId(), loot.get(i).getAmount() * 5));
            e.pendingLoot = loot.toArray(new Item[loot.size()]);
        }
        Item[] out = e.pendingLoot;
        if (Native950LeagueRelics.wranglerBank(p)) {
            for (Item item : out) Native950LeagueRelics.bank(p, item);
            p.sendMessage("The hunter loot is sent to your bank.");
        } else {
            if (!Native950Skilling.canGiveItems(p, out)) { p.sendMessage("You need more backpack space to skin the dinosaur."); return false; }
            if (!Native950Skilling.giveItems(p, out)) return false;
        }
        Native950HunterBoosts.award(p, e.dino.hunterXp * k);
        p.getSkills().addXp(Skills.SLAYER, e.dino.slayerXp * k);
        Native950Urns.fill(p, Skills.HUNTER, e.dino.hunter, e.dino.hunterXp * k);
        int[] s = saved(p); save(p, s[0] + k * (Native950LeagueRelics.animalWrangler(p) ? 5 : 1), s[1] + 1);
        Native950LeagueRelics.wranglerBonus(p, "hunter");
        p.addCreaturesCaught();
        Native950LeaguesGlobal.hunted(p);
        removeCorpse(e);
        e.killed = k; e.dead = false; e.hp = LIFE_POINTS;
        p.sendMessage("You skin the " + e.dino.name.toLowerCase(Locale.ROOT) + ".");
        if (e.killed < e.dinosaurs) { spawnDino(e); return true; }
        e.active = false;
        countHunt(p, e.dino, session(p, e.dino));
        return true;
    }

    static List<Item> roll(Dino d, int k, IntUnaryOperator r) {
        List<Item> out = new ArrayList<Item>();
        Loot hide = pick(d.hide, r); if (hide != null) out.add(new Item(hide.item, hide.min * k));
        for (Loot l : d.primary) out.add(new Item(l.item, amount(l, r) * k));
        Loot sec = pick(d.secondary, r); if (sec != null) out.add(new Item(sec.item, amount(sec, r) * k));
        for (Loot l : d.tert) if (r.applyAsInt(l.den) < l.num) out.add(new Item(l.item, l.min * (l.item == 49566 ? k : 1)));
        return out;
    }
    private static Loot pick(List<Loot> rows, IntUnaryOperator r) {
        int total = 0; for (Loot l : rows) total += l.num;
        if (total == 0) return null;
        int x = r.applyAsInt(total);
        for (Loot l : rows) { if (x < l.num) return l; x -= l.num; }
        return null;
    }
    private static int amount(Loot l, IntUnaryOperator r) { return l.max > l.min ? l.min + r.applyAsInt(l.max - l.min + 1) : l.min; }

    static boolean cacheBound(Dino d) {
        if (d == null || !d.playable() || !Native950ThievingHunterAssets.verified("npc", d.npc)
                || !Native950ThievingHunterAssets.verified("object", d.corpse)
                || !Native950ThievingHunterAssets.verified("object", d.padObject)
                || !Native950ThievingHunterAssets.verified("item", d.bait)) return false;
        for (Spot s : d.spots) if (!Native950ThievingHunterAssets.verified("object", s.object)) return false;
        for (int id : new int[]{JUNGLE_LOGS, VINE, SPEAR, SPEAR_GOLDEN, SPEAR_PHANTASMAL, SPEAR_SKY}) if (!Native950ThievingHunterAssets.verified("item", id)) return false;
        for (int id : new int[]{FROG_GOLDEN, FROG_PHANTASMAL, FROG_SKY, FROG_DEPLETED}) if (!Native950ThievingHunterAssets.verified("npc", id)) return false;
        for (List<Loot> rows : java.util.Arrays.asList(d.hide, d.primary, d.secondary, d.tert)) for (Loot l : rows)
            if (!Native950ThievingHunterAssets.verified("item", l.item)) return false;
        return true;
    }

    /** Every loot/bait/material id still carries its wiki name in the 950 cache (noted rows checked by their base). */
    static List<String> drifted() {
        List<String> bad = new ArrayList<String>();
        for (Dino d : DINOS.values()) for (List<Loot> rows : java.util.Arrays.asList(d.hide, d.primary, d.secondary, d.tert)) for (Loot l : rows) {
            try {
                com.rs.cache.loaders.ItemDefinitions def = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(l.item);
                String name = def.getName();
                if (def.certTemplateId != -1 && def.certId != -1) name = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(def.certId).getName();
                if (!l.name.equals(name)) bad.add(l.item + " " + l.name + " != " + name);
            } catch (RuntimeException ex) { bad.add(l.item + " unreadable"); }
        }
        return bad;
    }

    private static void load() {
        try (InputStream in = Native950HunterBigGame.class.getResourceAsStream("/native950/hunter-biggame-950.tsv")) {
            if (in == null) throw new IllegalStateException("Missing 950 Big Game Hunter table");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "ISO-8859-1"));
            for (String line = r.readLine(); line != null; line = r.readLine()) {
                if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t", -1);
                if (c[0].equals("DINO")) {
                    Dino d = new Dino(Integer.parseInt(c[1]), c[2], Integer.parseInt(c[3]), Integer.parseInt(c[4]), Integer.parseInt(c[5]), Integer.parseInt(c[6]),
                            Double.parseDouble(c[7]), Double.parseDouble(c[8]), Integer.parseInt(c[9]), Integer.parseInt(c[10]));
                    DINOS.put(d.name, d);
                } else if (c[0].equals("ARENA")) {
                    Dino d = DINOS.get(c[1]);
                    d.padObject = Integer.parseInt(c[2]); d.pad = new WorldTile(Integer.parseInt(c[3]), Integer.parseInt(c[4]), 0);
                    BY_PAD.put(d.padObject, d);
                    d.spots.add(new Spot(c[5], Integer.parseInt(c[6]), Integer.parseInt(c[7]), Integer.parseInt(c[8])));
                } else if (c[0].equals("LOOT")) {
                    Dino d = DINOS.get(c[1]);
                    String[] f = c[3].split("/");
                    Loot l = new Loot(Integer.parseInt(f[0]), f.length > 1 ? Integer.parseInt(f[1]) : 1, Integer.parseInt(c[4]), Integer.parseInt(c[5]), Integer.parseInt(c[6]), c[7]);
                    switch (c[2]) {
                        case "HIDE": d.hide.add(l); break;
                        case "PRIMARY": d.primary.add(l); break;
                        case "SECONDARY": d.secondary.add(l); break;
                        case "TERT": d.tert.add(l); break;
                        default: throw new IllegalStateException("Bad Big Game Hunter loot row: " + line);
                    }
                } else throw new IllegalStateException("Bad Big Game Hunter row: " + line);
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
}
