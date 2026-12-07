package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;
import com.rs.network.protocol.modern950.Native950Packets;
import io.netty.channel.Channel;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * SKILLS15 firemaking: the All Fired Up beacon network (wiki <i>All Fired Up (minigame)</i>, <i>Beacon</i>,
 * <i>Template:Beacon Network</i>, <i>Transcript:Beacon</i>).
 *
 * <h2>Map and client state (CACHE-PROVEN)</h2>
 * The fourteen beacons are placed in the 2721 map as 3x3 multilocs 38448..38461, each driven by its own player varbit
 * 13531..13544 (varps 2720 / 2725, three bits each). The varbit value picks the transform: 0 "Unlit beacon" (Add-logs),
 * 1 "Unlit beacon" (Light), 2 "Beacon" (lit, no option, loc animation 10237), 3 "Beacon" (Add-logs - the dying flame),
 * 4 / 5 the quest's warning / emergency beacons, 6 none. The network order, coordinates and Firemaking levels are the
 * template's: River Salve 43 (3392,3464) ... Frozen Waste Plateau 92 (2964,3931).
 *
 * <h2>Rules</h2>
 * <ul>
 *   <li>"To light a beacon, the brazier must first be filled with 20 unnoted logs of the same type"; Transcript:Beacon -
 *   noted logs: "Banknotes may be paper, but you can't burn them on the beacon."; otherwise "You must have 20 of the same
 *   type of log which you have the Firemaking level to burn."; coloured (firelighter) logs and eternal magic logs cannot be
 *   used. Loaded logs "will not disappear until they are lit" - they are saved (feature tag 340, one byte per beacon).</li>
 *   <li>Burn times by log (total / time to dying): the minigame's table, e.g. logs 12:42 / 5:36, magic 17:18 / 10:15, elder
 *   17:57 / 10:54, acadia 0:21 with no dying stage (published as is).</li>
 *   <li>"a player may add the 5 logs to the weakened beacon themselves to restore a beacon to its full strength" - five logs
 *   of the type already in the beacon restart its burn.</li>
 *   <li>Experience (#Experience): every beacon has its own lighting XP and lighting also pays the network bonus for the
 *   number of beacons lit at once ("Extra XP per beacon", 1..14). Both tables are published with the ring of fire and flame
 *   gloves worn ("With gloves and ring equipped, the total ... increases to 41,579.5", 39,599.9 without = x1.05), so the base
 *   values are the published / 1.05 and the normal Firemaking bonuses apply on top. The XP does not depend on the log
 *   ("it may be possible to earn more experience per log if using willow or oak logs").</li>
 *   <li>Jingle: lighting the sixth beacon plays "Ring of Fire (All Fired Up)" ({@code {{Non-free music track|type=jingle|
 *   id=12223}}}, archive pinned in index 40).</li>
 *   <li>Gates: the All Fired Up quest (module 142 not landed), the access repairs (ladders, wind blocker) and the quests
 *   that gate individual beacons are not native - one ungated predicate, {@link #networkUnlocked}.</li>
 * </ul>
 *
 * <h2>Not modelled (LIMIT)</h2>
 * Beacon keepers (NPC dialogues and their requirements), the keeper status chart, log chests, the reward hand-out by King
 * Roald III (his talk belongs to the native Shield of Arrav / Priest in Peril dialogues - REQUESTED;
 * {@link #rewardsDue} names what he would give), the "no additional bonus when beacons are still on fire when logs are
 * added" refinement, and lit beacons across logout (they go out; loaded logs are kept). // APPROX (wiki silent): the
 * Add-logs / Light level refusal wording and which log type is taken when several qualify (backpack order).
 */
public final class Native950FiremakingBeacons {
    public static final int TAG = 340;
    public static final int EMPTY = 0, LOADED = 1, LIT = 2, DYING = 3;
    public static final int LOGS_TO_LOAD = 20, LOGS_TO_RESTORE = 5, RING_JINGLE = 12223;
    /** {multiloc, varbit, x, y, Firemaking level} in network order (Template:Beacon Network / Map:All Fired Up). */
    static final int[][] BEACONS = {
            {38448, 13531, 3392, 3464, 43}, {38449, 13532, 3343, 3510, 43}, {38450, 13533, 3311, 3514, 48},
            {38451, 13534, 3236, 3527, 53}, {38452, 13535, 3170, 3536, 59}, {38453, 13536, 3087, 3516, 62},
            {38454, 13537, 3034, 3518, 68}, {38455, 13538, 2968, 3516, 72}, {38456, 13539, 2940, 3565, 76},
            {38457, 13540, 2944, 3618, 79}, {38458, 13541, 2940, 3683, 83}, {38459, 13542, 2937, 3773, 87},
            {38460, 13543, 2946, 3836, 89}, {38461, 13544, 2964, 3931, 92}};
    static final String[] NAMES = {"Near the River Salve", "Near the Rag and Bone Man", "North of the Jolly Boar Inn",
            "North of Varrock Palace", "Near the Grand Exchange", "Near Edgeville", "Near the Monastery", "Near Goblin Village",
            "Near Burthorpe", "East of Death Plateau", "By the Trollheim shortcut", "Near the entrance to the God Wars Dungeon",
            "Near the small temple in the Wilderness", "On the Frozen Waste Plateau"};
    /** "XP for lighting" per beacon, published with ring + gloves (x1.05). */
    static final double[] LIGHT_XP_PUBLISHED = {216.2, 235.8, 193.8, 178.5, 194.3, 86.7, 224.4, 194.8, 195.3, 249.9, 201, 255, 198.9, 147.9};
    /** "Extra XP per beacon" for 1..14 beacons lit at once, published with ring + gloves. */
    static final double[] NETWORK_XP_PUBLISHED = {608.4, 1622.4, 1987.4, 2149.6, 2149.6, 2514.6, 2555.2, 2758, 2839.1, 3041.9, 3123, 3244.7, 3366.4, 4867.1};
    public static final double PUBLISHED_BONUS = 1.05;
    /** {log, total burn seconds, seconds to dying (-1 none)} from the minigame's burn table. Order = saved log code - 1. */
    static final int[][] BURN = {{1511, 762, 336}, {2862, 786, 360}, {1521, 825, 399}, {1519, 846, 423}, {6333, 867, 444},
            {10810, 888, 465}, {1517, 930, 507}, {40285, 21, -1}, {6332, 957, 534}, {12581, 957, 534}, {1515, 996, 570},
            {1513, 1038, 615}, {29556, 1077, 654}};

    private Native950FiremakingBeacons() { }

    /** All Fired Up (quest) unlocks the network; the quest is not native, so this is ungated. */
    public static boolean networkUnlocked(Player p) { return true; }

    // ------------------------------------------------------------------ state

    static final class State {
        final int[] log = new int[BEACONS.length];      // saved: BURN row + 1, 0 empty
        final int[] stage = new int[BEACONS.length];    // EMPTY / LOADED / LIT / DYING
        final int[] ticksToDying = new int[BEACONS.length], ticksToOut = new int[BEACONS.length];
        int earned; // bit 0 ring of fire, 1 flame gloves, 2 inferno adze (saved: reclaimable from King Roald III)
        WorldTask task;
    }
    private static final Map<Player, State> STATES = Collections.synchronizedMap(new WeakHashMap<Player, State>());
    static State state(Player p) {
        State s = STATES.get(p);
        if (s == null) {
            s = new State();
            byte[] saved = Native950FeatureState.stored(p).get(TAG);
            if (saved != null && saved.length == BEACONS.length + 2 && saved[0] == 1) {
                for (int i = 0; i < BEACONS.length; i++) {
                    int code = saved[i + 1] & 255;
                    if (code >= 1 && code <= BURN.length) { s.log[i] = code; s.stage[i] = LOADED; }
                }
                s.earned = saved[BEACONS.length + 1] & 7;
            }
            STATES.put(p, s);
        }
        return s;
    }
    private static void save(Player p, State s) {
        byte[] out = new byte[BEACONS.length + 2];
        out[0] = 1;
        boolean any = s.earned != 0;
        for (int i = 0; i < BEACONS.length; i++) if (s.stage[i] == LOADED) { out[i + 1] = (byte) s.log[i]; any = true; }
        out[BEACONS.length + 1] = (byte) s.earned;
        Native950FeatureState.put(p, TAG, any ? out : null);
    }
    public static int stage(Player p, int beacon) { return state(p).stage[beacon]; }
    public static int litCount(Player p) {
        int n = 0;
        for (int st : state(p).stage) if (st == LIT || st == DYING) n++;
        return n;
    }
    /** The rewards King Roald III would hand over for the beacons lit right now (6 ring, 10 gloves, 14 adze; levels apply). */
    public static int[] rewardsDue(Player p) {
        int lit = litCount(p), level = p.getSkills().getLevel(Skills.FIREMAKING);
        java.util.List<Integer> out = new java.util.ArrayList<Integer>();
        if (lit >= 6 && level >= 62) out.add(13659);
        if (lit >= 10 && level >= 79) out.add(13660);
        if (lit >= 14 && level >= 92) out.add(13661);
        int[] r = new int[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    static final int[] REWARDS = {13659, 13660, 13661};
    /**
     * King Roald III's hand-out ("will reward players with items according to the number of beacons simultaneously lit";
     * "All items can be reclaimed from King Roald III if lost"; "Lighting the beacons again while already having the ring
     * does not give any reward"): every reward due now or earned before that the player does not own goes to the backpack,
     * else the bank. Returns the item ids handed over. For the King Roald dialogue (REQUESTED: the NPC belongs to the native
     * Shield of Arrav module).
     */
    public static int[] claim(Player p) {
        State s = state(p);
        int due = 0;
        for (int id : rewardsDue(p)) for (int r = 0; r < REWARDS.length; r++) if (REWARDS[r] == id) due |= 1 << r;
        int want = due | s.earned;
        java.util.List<Integer> given = new java.util.ArrayList<Integer>();
        for (int r = 0; r < REWARDS.length; r++) {
            if ((want & (1 << r)) == 0 || owns(p, REWARDS[r])) continue;
            if (Native950Skilling.giveItem(p, REWARDS[r], 1)) given.add(REWARDS[r]);
            else if (p.getBank() != null && p.getBank().hasBankSpace()) { p.getBank().addItem(new Item(REWARDS[r], 1), false); given.add(REWARDS[r]); }
        }
        s.earned |= due;
        save(p, s);
        int[] out = new int[given.size()];
        for (int i = 0; i < out.length; i++) out[i] = given.get(i);
        return out;
    }
    static boolean owns(Player p, int id) {
        return p.getInventory().containsItem(id, 1) || p.getEquipment().getItems().containsOne(new Item(id, 1))
                || (p.getBank() != null && p.getBank().getItem(id) != null);
    }

    // ------------------------------------------------------------------ objects

    static int index(WorldObject o) {
        if (o == null) return -1;
        for (int i = 0; i < BEACONS.length; i++)
            if (BEACONS[i][0] == o.getId() && BEACONS[i][2] == o.getX() && BEACONS[i][3] == o.getY() && o.getPlane() == 0) return i;
        return -1;
    }
    /** The client draws (and clicks) the transform of the player's own stage; the router resolves it to the multiloc. */
    public static boolean matches(WorldObject o, int clickedId, Player p) {
        int i = index(o);
        if (i < 0 || p == null || !verified()) return false;
        int[] transforms = ObjectDefinitions.getObjectDefinitions(o.getId()).transforms;
        int st = state(p).stage[i];
        return transforms != null && st < transforms.length && transforms[st] == clickedId;
    }
    /** Option 1 is "Add-logs" (empty, dying) or "Light" (loaded); the lit beacon has none (its cache transforms). */
    public static boolean accepts(Player p, WorldObject o, int option) {
        int i = index(o);
        if (i < 0 || option != 1 || p == null || !p.isNative950() || !verified()) return false;
        int st = state(p).stage[i];
        return st == EMPTY || st == LOADED || st == DYING;
    }
    public static void option(Player p, WorldObject o, int option) {
        int i = index(o);
        if (i < 0 || !accepts(p, o, option) || !networkUnlocked(p)) return;
        State s = state(p);
        if (s.stage[i] == LOADED) { light(p, s, i); return; }
        if (p.getSkills().getLevel(Skills.FIREMAKING) < BEACONS[i][4]) {
            // APPROX (wiki silent): the beacon level refusal is not transcribed.
            p.getPackets().sendGameMessage("You need a Firemaking level of " + BEACONS[i][4] + " to use this beacon.");
            return;
        }
        if (s.stage[i] == EMPTY) load(p, s, i);
        else restore(p, s, i);
    }

    private static void load(Player p, State s, int i) {
        int row = choose(p, LOGS_TO_LOAD, -1);
        if (row < 0) {
            boolean noted = false;
            for (int[] b : BURN) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(b[0]);
                if (d != null && d.certId > 0 && p.getInventory().getAmountOf(d.certId) >= LOGS_TO_LOAD) noted = true;
            }
            p.getPackets().sendGameMessage(noted ? "Banknotes may be paper, but you can't burn them on the beacon."
                    : "You must have 20 of the same type of log which you have the Firemaking level to burn.");
            return;
        }
        if (!Native950Skilling.consumeItem(p, BURN[row][0], LOGS_TO_LOAD)) return;
        s.log[i] = row + 1; s.stage[i] = LOADED;
        publish(p, i, LOADED);
        save(p, s);
    }
    private static void restore(Player p, State s, int i) {
        int row = s.log[i] - 1;
        if (row < 0 || p.getInventory().getAmountOf(BURN[row][0]) < LOGS_TO_RESTORE) {
            // APPROX (wiki silent): the dying beacon's refusal is not transcribed; the rule is "the 5 logs" of its type.
            p.getPackets().sendGameMessage("You need 5 " + ItemDefinitions.getItemDefinitions(row < 0 ? 1511 : BURN[row][0]).getName().toLowerCase()
                    + " to restore this beacon.");
            return;
        }
        if (!Native950Skilling.consumeItem(p, BURN[row][0], LOGS_TO_RESTORE)) return;
        start(s, i, row);
        publish(p, i, LIT);
    }
    private static void light(Player p, State s, int i) {
        if (!p.getInventory().containsItem(590, 1) && !Native950Toolbelt.has(p, 590) && !Native950InventionSkillDevices.tinderbox(p)) {
            p.getPackets().sendGameMessage("You need a tinderbox to light logs.");
            return;
        }
        if (p.getSkills().getLevel(Skills.FIREMAKING) < BEACONS[i][4]) {
            p.getPackets().sendGameMessage("You need a Firemaking level of " + BEACONS[i][4] + " to use this beacon.");
            return;
        }
        int row = s.log[i] - 1;
        start(s, i, row);
        p.setNextAnimation(new Animation(Native950FiremakingSkills15.lightingSequence(p)));
        publish(p, i, LIT);
        save(p, s);
        int lit = litCount(p);
        double xp = (LIGHT_XP_PUBLISHED[i] + NETWORK_XP_PUBLISHED[lit - 1]) / PUBLISHED_BONUS;
        p.getSkills().addXp(Skills.FIREMAKING, com.rs.game.player.actions.firemaking.Firemaking.increasedExperience(p, xp, 1));
        if (lit == 6 && Native950FiremakingSkills15.pinned() && p.getPackets() instanceof Native950PacketDispatcher)
            ((Native950PacketDispatcher) p.getPackets()).sendNative950Jingle(RING_JINGLE);
        startTicking(p, s);
    }
    private static void start(State s, int i, int row) {
        s.stage[i] = LIT;
        s.ticksToOut[i] = (int) Math.round(BURN[row][1] / 0.6);
        s.ticksToDying[i] = BURN[row][2] < 0 ? -1 : (int) Math.round(BURN[row][2] / 0.6);
    }
    /** First usable log type in backpack order with {@code amount} unnoted, at the player's level; -1 when none. */
    static int choose(Player p, int amount, int only) {
        for (Item item : p.getInventory().getItems().getItems()) {
            if (item == null) continue;
            for (int r = 0; r < BURN.length; r++) {
                if (BURN[r][0] != item.getId() || (only >= 0 && r != only)) continue;
                com.rs.game.player.actions.firemaking.defs.Log log = com.rs.game.player.actions.firemaking.defs.Log.forId(item.getId());
                if (log != null && p.getSkills().getLevel(Skills.FIREMAKING) >= log.getLevel() && p.getInventory().getAmountOf(item.getId()) >= amount) return r;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------ timeline and client state

    private static void startTicking(final Player p, final State s) {
        if (s.task != null && !s.task.isCancelled()) return;
        s.task = new WorldTask() {
            @Override public void run() {
                if (STATES.get(p) != s || !p.isActive() || p.hasFinished()) { stop(); return; }
                boolean burning = false;
                for (int i = 0; i < BEACONS.length; i++) {
                    if (s.stage[i] != LIT && s.stage[i] != DYING) continue;
                    if (--s.ticksToOut[i] <= 0) { s.stage[i] = EMPTY; s.log[i] = 0; publish(p, i, EMPTY); continue; }
                    burning = true;
                    if (s.stage[i] == LIT && s.ticksToDying[i] >= 0 && --s.ticksToDying[i] <= 0) { s.stage[i] = DYING; publish(p, i, DYING); }
                }
                if (!burning) { s.task = null; stop(); }
            }
        };
        WorldTasksManager.schedule(s.task, 0, 0);
    }
    private static void publish(Player p, int i, int value) {
        try { p.getVarsManager().setVarBit(BEACONS[i][1], value); } catch (RuntimeException absent) { return; }
        Channel c = p.getRealChannel();
        if (c != null && c.isActive()) c.write(Native950Packets.varbitSmall(BEACONS[i][1], value));
    }
    /** Login / death: loaded beacons back on the client (lit ones went out with the session). */
    public static void pushRestored(Player p) {
        if (p == null || !p.isNative950() || !verified()) return;
        State s = state(p);
        for (int i = 0; i < BEACONS.length; i++) publish(p, i, s.stage[i]);
    }
    /** Test seam. */
    static void forget(Player p) { State s = STATES.remove(p); if (s != null && s.task != null) s.task.stop(); }

    // ------------------------------------------------------------------ cache identity

    private static Boolean verified;
    /** Every multiloc names its varbit and the transforms carry the expected names and options (Add-logs / Light). */
    public static synchronized boolean verified() {
        if (com.rs.cache.Cache.STORE == null || !com.rs.cache.Cache.isFlatReadOnly()) return false;
        if (verified != null) return verified;
        boolean ok = true;
        try {
            for (int[] b : BEACONS) {
                ObjectDefinitions parent = ObjectDefinitions.getObjectDefinitions(b[0]);
                if (parent == null || parent.configFileId != b[1] || parent.transforms == null || parent.transforms.length < 4) { ok = false; break; }
                ObjectDefinitions empty = ObjectDefinitions.getObjectDefinitions(parent.transforms[EMPTY]),
                        loaded = ObjectDefinitions.getObjectDefinitions(parent.transforms[LOADED]),
                        lit = ObjectDefinitions.getObjectDefinitions(parent.transforms[LIT]),
                        dying = ObjectDefinitions.getObjectDefinitions(parent.transforms[DYING]);
                ok &= "Unlit beacon".equals(empty.name) && "Add-logs".equals(empty.options[0])
                        && "Unlit beacon".equals(loaded.name) && "Light".equals(loaded.options[0])
                        && "Beacon".equals(lit.name) && lit.options[0] == null
                        && "Beacon".equals(dying.name) && "Add-logs".equals(dying.options[0]);
            }
        } catch (RuntimeException unavailable) { ok = false; }
        verified = ok;
        return ok;
    }
}
