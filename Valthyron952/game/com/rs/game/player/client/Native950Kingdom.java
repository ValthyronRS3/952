package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Bank;
import com.rs.game.player.Player;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.LongSupplier;

/**
 * NPCSPAWNS3 kingdom: <b>Managing Miscellania</b> (the kingdom of Miscellania), the repeatable reward of Throne of Miscellania.
 * Rules from the current RS3 wiki (<i>Managing Miscellania</i>, <i>Calculator:Other/Miscellania</i> and its dynamic template,
 * <i>Advisor Ghrim</i>, <i>Throne of Miscellania</i>; read 29 Sep 2026):
 * <ul>
 * <li><b>Approval</b> is "a point system from 0 to 127, shown to the player as a percentage rounded down". It "falls by 3
 *     points per day (or 1 point per day if Royal Trouble has been completed), to a minimum of 31/127 points (25%)";</li>
 * <li><b>Coffers</b>: at most 5,000,000 coins (7,500,000 after Royal Trouble). Each day "10% of the balance ... up to a maximum
 *     of 50,000 coins, or 75,000 coins after Royal Trouble" is withdrawn; when the maximum cannot be taken it is 10% "and then an
 *     additional 5 coins". "Upon completing Throne of Miscellania, 10,000 coins are already in the coffers";</li>
 * <li>The day's resources are "approval rating multiplied by the amount of money withdrawn". Days reset at midnight game time
 *     (Update history, 3 April 2018). When the storerooms are full (228 days of maximum gathering) "subsequent days will not
 *     deduct any coins from the coffers nor will the approval rating go down";</li>
 * <li><b>Subjects</b>: 10 (15 after Royal Trouble), at most 10 on one resource; the six categories are Mining, Wood, Herbs
 *     (or flax), Fishing (raw or cooked), Hardwood (mahogany, teak or both) and Farm, the last two needing Royal Trouble.
 *     "The game only records the histories of the coffers and the approval rating", so the split that is active at collection
 *     time applies to the whole period;</li>
 * <li><b>Yields</b>: the wiki's maximum-day table (10 subjects, 100% approval, full salary) - 546 coal, 892 maple logs, 61 herbs
 *     or 1,250 flax, 440 tuna + 131 swordfish, 223 mahogany / 301 teak / 121 + 121, and the farm seed mix - is per ten
 *     subjects working a full 5,000-coin share each. Royal Trouble gives "50% increase in resources gained by workers per gp
 *     spent" (the wiki's 594 vs 892 maple logs), so one subject-day yields a tenth of the table at 5,000 coins after Royal
 *     Trouble and two thirds of that before it; idle subjects' share is wasted;</li>
 * <li><b>Extras</b>: one bird's nest per 100 maple logs and per 350 hardwood logs (at most 1,000 nests per collection), one gem
 *     per 150 coal, one herb seed per 100 herbs (61 herbs give "one seed") or 600 flax, and per 110 fish (four a day at the
 *     maximum) a casket and a gem plus "assorted extras";</li>
 * <li>Rewards "go directly to the bank"; "players need to have enough room in their bank in order to collect".</li>
 * </ul>
 * Quest gates follow the server's standing rule (Native950HousingPortals.questRefusal): enforced once a quest is native,
 * waived (counted complete) until then. Neither Throne of Miscellania nor Royal Trouble is native, so every player is regent
 * with the Royal Trouble benefits. State: feature tag {@link #TAG}.
 */
public final class Native950Kingdom {
    private Native950Kingdom() { }

    /** FeatureState tag 170 (NPCSPAWNS3 kingdom; 170-174 reserved for kingdom state). */
    public static final int TAG = 170;
    static final int VERSION = 1, BYTES = 30;
    public static final String THRONE = "Throne of Miscellania", ROYAL = "Royal Trouble";

    public static final int MINING = 0, WOOD = 1, HERBS = 2, FISHING = 3, HARDWOOD = 4, FARM = 5, CATEGORIES = 6;
    public static final String[] NAMES = {"Mining", "Wood", "Herbs", "Fishing", "Hardwood", "Farm"};
    public static final int MAHOGANY = 0, TEAK = 1, BOTH = 2;
    public static final int APPROVAL_MAX = 127, APPROVAL_FLOOR = 31, APPROVAL_START = 96, PER_RESOURCE = 10;
    /** Throne of Miscellania needs "at least 75 percent" support; 96/127 is the first point that shows 75%. */
    public static final int START_COFFERS = 10_000, SHARE = 5_000, STORE_DAYS = 228;
    static final long DAY_MS = 86_400_000L;

    static LongSupplier clock = System::currentTimeMillis;

    // ------------------------------------------------------------------ items (950 cache ids, resolved by name in dumps/items.txt)
    static final int COAL = 453, SAPPHIRE = 1623, EMERALD = 1621, RUBY = 1619, DIAMOND = 1617, MAPLE = 1517, FLAX = 1779,
            RAW_TUNA = 359, TUNA = 361, RAW_SWORDFISH = 371, SWORDFISH = 373, CASKET = 405, MAHOGANY_LOGS = 6332, TEAK_LOGS = 6333,
            NEST_RED = 5070, NEST_GREEN = 5071, NEST_BLUE = 5072, NEST_SEEDS = 5073, NEST_RING = 5074, NEST_RAVEN = 11966,
            FREMENNIK_GLOVES = 3799, FREMENNIK_BOOTS = 3791, TOOTH_HALF = 985, LOOP_HALF = 987, EASY_CLUE = 42006;
    /** Gem split used by the wiki calculator: sapphire 8, emerald 4, ruby 2, diamond 1 in 15. */
    static final int[][] GEMS = {{SAPPHIRE, 8}, {EMERALD, 4}, {RUBY, 2}, {DIAMOND, 1}};
    /** Herb mix: midpoints of the wiki's 10-17 tarromin, 8-20 harralander, 1-6 ranarr, 5-13 irit, 7-12 avantoe, 1-9 kwuarm,
     *  2-5 cadantine, 1-5 lantadyme, 1-6 dwarf weed (doubled to integers). */
    static final int[][] HERB_MIX = {{203, 27}, {205, 28}, {207, 7}, {209, 18}, {211, 19}, {213, 10}, {215, 7}, {2485, 6}, {217, 7}};
    /** Herb seeds (the wiki's Herbs/Flax drop tables: guam..cadantine common, lantadyme/dwarf weed/torstol uncommon). */
    static final int[][] HERB_SEEDS = {{5291, 4}, {5292, 4}, {5293, 4}, {5294, 4}, {5295, 4}, {5296, 4}, {5297, 4}, {5298, 4},
            {5299, 4}, {5300, 4}, {5301, 4}, {5302, 1}, {5303, 1}, {5304, 1}};
    /** Fishing "assorted extras": easy clue, green Fremennik gloves and boots, the two key halves. */
    static final int[] FISH_EXTRAS = {EASY_CLUE, FREMENNIK_GLOVES, FREMENNIK_BOOTS, TOOTH_HALF, LOOP_HALF};
    /** Chance of one assorted extra per 110 fish. The wiki gives no rate; APPROX. */
    static final double FISH_EXTRA_CHANCE = 0.1;
    /** Farm seeds per ten subject-days, the midpoints of the wiki's table (allotment, hops, flower, herb, bush, special). */
    static final double[][] FARM_SEEDS = {
        {5318, 93.5}, {5319, 69}, {5324, 34.5}, {5322, 35}, {5320, 13}, {5323, 2.5}, {5321, 1.5},
        {5305, 17.5}, {5307, 28.5}, {5308, 16.5}, {60670, 1}, {5306, 20.5}, {5309, 11}, {5310, 6.5}, {5311, 4.5},
        {5096, 27}, {5097, 9.5}, {5098, 12}, {5099, 4.5}, {5100, 7}, {58976, 2.5},
        {5291, 6.5}, {5292, 7}, {5293, 3}, {5297, 2}, {5295, 1}, {5298, 1}, {5300, 0.5}, {5304, 0.5},
        {5101, 19.5}, {5102, 11.5}, {5103, 5}, {5104, 2.5}, {5106, 0.5},
        {5282, 1.5}, {5280, 0.5}, {5281, 1.5},
    };
    /** "1 tree seed: acorn, willow, maple, yew or magic", "1 fruit tree seed: apple or orange", "1 spirit tree seed". */
    static final int[] TREE_SEEDS = {5312, 5313, 5314, 5315, 5316}, FRUIT_SEEDS = {5283, 5285};
    static final int SPIRIT_SEED = 5317;

    // ------------------------------------------------------------------ state
    public static final class State {
        public int approval = APPROVAL_START, coffers = START_COFFERS, hardwood = MAHOGANY;
        public boolean cooked, flax;
        public final int[] workers = new int[CATEGORIES];
        /** Sum of (coins withdrawn x approval points) since the last collection. */
        public long points;
        /** Epoch day (UTC) up to which the daily drain has run. */
        public int day;
        /** Minutes since the Unix epoch of the last collection, -1 = never. */
        public int lastCollect = -1;

        public int assigned() { int n = 0; for (int w : workers) n += w; return n; }
        public int percent() { return approval * 100 / APPROVAL_MAX; }
    }

    public static boolean throne(Player p) { return Native950HousingPortals.questRefusal(p, THRONE) == null; }
    public static boolean royal(Player p) { return Native950HousingPortals.questRefusal(p, ROYAL) == null; }
    public static int subjects(boolean royal) { return royal ? 15 : 10; }
    public static int cofferMax(boolean royal) { return royal ? 7_500_000 : 5_000_000; }
    public static int salaryMax(boolean royal) { return royal ? 75_000 : 50_000; }
    static long pointCap(boolean royal) { return (long) STORE_DAYS * salaryMax(royal) * APPROVAL_MAX; }
    static int today() { return (int) Math.floorDiv(clock.getAsLong(), DAY_MS); }
    static int nowMinutes() { return (int) Math.floorDiv(clock.getAsLong(), 60_000L); }

    /** The player's kingdom brought up to today, or null when they are not regent. Does not save. */
    public static State state(Player p) {
        if (p == null || !throne(p)) return null;
        byte[] raw = Native950FeatureState.stored(p).get(TAG);
        State s = raw == null ? null : decode(raw);
        if (s == null) { s = new State(); s.day = today(); }
        normalise(s, royal(p));
        advance(s, royal(p), today());
        return s;
    }
    public static void save(Player p, State s) { Native950FeatureState.put(p, TAG, encode(s)); }

    /** A subject split this player may not use (Royal Trouble categories after a quest becomes enforceable) returns to idle. */
    static void normalise(State s, boolean royal) {
        if (!royal) { s.workers[HARDWOOD] = 0; s.workers[FARM] = 0; }
        for (int i = CATEGORIES - 1; i >= 0 && s.assigned() > subjects(royal); i--)
            s.workers[i] = Math.max(0, s.workers[i] - (s.assigned() - subjects(royal)));
        if (s.coffers > cofferMax(royal)) s.coffers = cofferMax(royal); // APPROX: a lost quest benefit cannot occur while quests are waived
    }

    /** One day's salary: 10% up to the maximum, or 10% plus 5 coins when the maximum cannot be taken (wiki footnote). */
    public static int salary(int coffers, boolean royal) {
        if (coffers <= 0) return 0;
        int max = salaryMax(royal);
        if (coffers / 10 >= max) return max;
        return Math.min(coffers, coffers / 10 + 5);
    }

    /** Runs the midnight drain for every day since {@code s.day}. */
    public static void advance(State s, boolean royal, int today) {
        long cap = pointCap(royal);
        for (int d = s.day + 1; d <= today; d++) {
            if (s.points >= cap) continue; // storerooms full: no salary, no decay
            int pay = salary(s.coffers, royal);
            s.coffers -= pay;
            s.points = Math.min(cap, s.points + (long) pay * s.approval);
            if (s.approval > APPROVAL_FLOOR) s.approval = Math.max(APPROVAL_FLOOR, s.approval - (royal ? 1 : 3));
        }
        if (today > s.day) s.day = today;
    }

    public static boolean storeroomsFull(State s, boolean royal) { return s.points >= pointCap(royal); }

    /** Tasks on the islands (and killing subjects / stealing) move approval; exported for the skilling and combat seams. */
    public static void adjustApproval(Player p, int delta) {
        State s = state(p);
        if (s == null || delta == 0) return;
        s.approval = Math.max(0, Math.min(APPROVAL_MAX, s.approval + delta));
        save(p, s);
    }

    /** Island boxes (NPCSPAWNS2 rellekka-miscellania boxes): Miscellania x 2490-2589, Etceteria x 2590-2630, y 3835-3905. */
    static boolean onMiscellania(int x, int y) { return x >= 2490 && x <= 2589 && y >= 3835 && y <= 3905; }
    static boolean onEtceteria(int x, int y) { return x >= 2590 && x <= 2630 && y >= 3835 && y <= 3905; }
    static final int RAW_LOBSTER = 377;
    static Random taskRandom = new Random();

    /**
     * The wiki's approval table for gathering on the islands: coal +1 each; maple logs and tuna/lobster/swordfish a 50% chance
     * of +1 each (Miscellania); teak and mahogany logs +1 each (Etceteria, Royal Trouble). Called by the Mining, Woodcutting
     * and Fishing reward paths with the item just gathered. Returns the approval change (0 when nothing applies).
     */
    public static int gathered(Player p, int itemId) {
        if (p == null || p.getPlane() != 0 && p.getPlane() != 1) return 0;
        int x = p.getX(), y = p.getY();
        int gain = 0;
        if (onMiscellania(x, y)) {
            if (itemId == COAL) gain = 1;
            else if (itemId == MAPLE || itemId == RAW_TUNA || itemId == RAW_LOBSTER || itemId == RAW_SWORDFISH) gain = taskRandom.nextBoolean() ? 1 : 0;
        } else if (onEtceteria(x, y) && (itemId == TEAK_LOGS || itemId == MAHOGANY_LOGS)) gain = royal(p) ? 1 : 0;
        if (gain == 0) return 0;
        State s = state(p);
        if (s == null || s.approval >= APPROVAL_MAX) return 0;
        s.approval = Math.min(APPROVAL_MAX, s.approval + gain);
        save(p, s);
        return gain;
    }

    // ------------------------------------------------------------------ management
    /** Moves one subject onto (+1) or off (-1) a resource; null when accepted, else the refusal. */
    public static String assign(State s, boolean royal, int category, int delta) {
        if (category < 0 || category >= CATEGORIES) return "That is not a resource.";
        if ((category == HARDWOOD || category == FARM) && !royal) return "To access this resource you must complete the Royal Trouble quest.";
        int next = s.workers[category] + delta;
        if (next < 0) return null;
        if (next > PER_RESOURCE) return "No more than " + PER_RESOURCE + " subjects can work on one resource.";
        if (delta > 0 && s.assigned() >= subjects(royal)) return "All of your subjects are already working.";
        s.workers[category] = next;
        return null;
    }

    public static long coinsHeld(Player p) { return (long) p.getInventory().getAmountOf(Native950Coins.COINS) + p.getMoneyPouchValue(); }

    /** Pays up to {@code amount} coins (backpack first, then the money pouch) into the coffers; returns the amount taken. */
    public static int deposit(Player p, State s, long amount) {
        boolean royal = royal(p);
        long room = cofferMax(royal) - (long) s.coffers;
        long take = Math.min(Math.min(amount, room), coinsHeld(p));
        if (take <= 0) return 0;
        int carried = p.getInventory().getAmountOf(Native950Coins.COINS);
        int fromBackpack = (int) Math.min(carried, take);
        if (fromBackpack > 0 && !Native950Skilling.exchange(p, new Item[]{new Item(Native950Coins.COINS, fromBackpack)}, new Item[0])) return 0;
        long rest = take - fromBackpack;
        if (rest > 0) p.setMoneyPouchValue(p.getMoneyPouchValue() - rest);
        s.coffers += (int) take;
        return (int) take;
    }

    /** Takes up to {@code amount} coins out of the coffers into the money pouch; returns the amount moved. */
    public static int withdraw(Player p, State s, long amount) {
        long move = Math.min(amount, s.coffers);
        move = Math.min(move, Native950MoneyPouch.room(p));
        if (move <= 0) return 0;
        p.setMoneyPouchValue(p.getMoneyPouchValue() + move);
        s.coffers -= (int) move;
        return (int) move;
    }

    // ------------------------------------------------------------------ collection
    /** Subject-days of full work bought for one category (Royal Trouble's 1.5x per coin folded in). */
    static double subjectDays(State s, boolean royal, int category) {
        int workers = s.workers[category];
        if (workers <= 0) return 0;
        double gp = s.points / (double) APPROVAL_MAX * workers / subjects(royal);
        return gp / SHARE * (royal ? 1.0 : 2.0 / 3.0);
    }

    /** The rewards the current split produces from the stored work (does not change the state). */
    public static List<Item> rewards(State s, boolean royal, Random r) {
        Map<Integer, Long> out = new LinkedHashMap<Integer, Long>();
        int nests = 0;
        double d = subjectDays(s, royal, MINING);
        if (d > 0) {
            long coal = (long) (54.6 * d);
            add(out, COAL, coal);
            for (long i = coal / 150; i > 0; i--) add(out, pick(GEMS, r), 1);
        }
        d = subjectDays(s, royal, WOOD);
        if (d > 0) {
            long logs = (long) (89.2 * d);
            add(out, MAPLE, logs);
            nests += (int) Math.min(1000, logs / 100);
        }
        d = subjectDays(s, royal, HERBS);
        if (d > 0) {
            if (s.flax) {
                long flax = (long) (125.0 * d);
                add(out, FLAX, flax);
                for (long i = flax / 600; i > 0; i--) add(out, pick(HERB_SEEDS, r), 1);
            } else {
                long herbs = (long) (6.1 * d);
                for (long i = 0; i < herbs; i++) add(out, pick(HERB_MIX, r), 1);
                for (long i = Math.round(herbs / 100.0); i > 0; i--) add(out, pick(HERB_SEEDS, r), 1);
            }
        }
        d = subjectDays(s, royal, FISHING);
        if (d > 0) {
            long tuna = (long) (44.0 * d), sword = (long) (13.1 * d);
            add(out, s.cooked ? TUNA : RAW_TUNA, tuna);
            add(out, s.cooked ? SWORDFISH : RAW_SWORDFISH, sword);
            for (long i = tuna / 110; i > 0; i--) {
                add(out, CASKET, 1);
                add(out, pick(GEMS, r), 1);
                if (r.nextDouble() < FISH_EXTRA_CHANCE) add(out, FISH_EXTRAS[r.nextInt(FISH_EXTRAS.length)], 1);
            }
        }
        d = subjectDays(s, royal, HARDWOOD);
        if (d > 0) {
            long logs;
            if (s.hardwood == BOTH) { long each = (long) (12.1 * d); add(out, MAHOGANY_LOGS, each); add(out, TEAK_LOGS, each); logs = each * 2; }
            else if (s.hardwood == TEAK) { logs = (long) (30.1 * d); add(out, TEAK_LOGS, logs); }
            else { logs = (long) (22.3 * d); add(out, MAHOGANY_LOGS, logs); }
            nests += (int) Math.min(1000, logs / 350);
        }
        nests = Math.min(1000, nests);
        for (int i = 0; i < nests; i++) add(out, nest(r), 1);
        d = subjectDays(s, royal, FARM);
        if (d > 0) {
            for (double[] row : FARM_SEEDS) add(out, (int) row[0], draw(row[1] / 10.0 * d, r));
            for (long i = draw(d / 10.0, r); i > 0; i--) add(out, TREE_SEEDS[r.nextInt(TREE_SEEDS.length)], 1);
            for (long i = draw(d / 10.0, r); i > 0; i--) add(out, FRUIT_SEEDS[r.nextInt(FRUIT_SEEDS.length)], 1);
            add(out, SPIRIT_SEED, draw(d / 10.0, r));
        }
        List<Item> items = new ArrayList<Item>();
        for (Map.Entry<Integer, Long> e : out.entrySet())
            if (e.getValue() > 0) items.add(new Item(e.getKey(), (int) Math.min(Integer.MAX_VALUE, e.getValue())));
        return items;
    }
    private static void add(Map<Integer, Long> out, int id, long n) { if (n > 0) out.put(id, out.getOrDefault(id, 0L) + n); }
    /** Whole part plus a Bernoulli draw for the fraction, so the long-run average is the wiki's mean. */
    static long draw(double expected, Random r) { long whole = (long) expected; return whole + (r.nextDouble() < expected - whole ? 1 : 0); }
    static int pick(int[][] weights, Random r) {
        int total = 0; for (int[] w : weights) total += w[1];
        int roll = r.nextInt(total);
        for (int[] w : weights) { if (roll < w[1]) return w[0]; roll -= w[1]; }
        return weights[0][0];
    }
    /** Nest contents per the wiki calculator's weights: seeds 65.8%, ring 31.2%, egg 3.1% (red/green/blue; raven eggs rarer). */
    static int nest(Random r) {
        double roll = r.nextDouble() * 100.1;
        if (roll < 65.8) return NEST_SEEDS;
        if (roll < 97.0) return NEST_RING;
        int[] eggs = {NEST_RED, NEST_GREEN, NEST_BLUE, NEST_RED, NEST_GREEN, NEST_BLUE, NEST_RAVEN};
        return eggs[r.nextInt(eggs.length)];
    }

    /** Null when every reward fits the bank (a slot for each new item, no stack past 2,147,483,647). */
    static String bankRefusal(Player p, List<Item> items) {
        Bank bank = p.getBank();
        if (bank == null) return "Your bank is not available.";
        int fresh = 0;
        for (Item it : items) {
            Item held = bank.getItem(it.getId());
            if (held == null) fresh++;
            else if ((long) held.getAmount() + it.getAmount() > Integer.MAX_VALUE) return "Your bank cannot hold any more " + name(it.getId()) + ".";
        }
        if (bank.getBankSize(false) + fresh > Bank.MAX_BANK_SIZE) return "You need " + fresh + " free bank spaces to collect the resources.";
        return null;
    }
    static String name(int id) { try { return Native950Production.name(id); } catch (RuntimeException e) { return "items"; } }

    /** Collects: rewards straight to the bank, the stored work cleared. Returns the message for the player. */
    public static String collect(Player p, Random r) {
        State s = state(p);
        if (s == null) return "You need to complete " + THRONE + " first.";
        boolean royal = royal(p);
        if (s.points <= 0) return "Your subjects have not gathered anything since your last visit, your Highness.";
        List<Item> items = rewards(s, royal, r);
        if (items.isEmpty()) return "Your subjects are all idle, your Highness; there is nothing to collect. Put them to work first.";
        String refusal = bankRefusal(p, items);
        if (refusal != null) return refusal;
        for (Item it : items) p.getBank().addItem(new Item(it.getId(), it.getAmount()), false);
        s.points = 0;
        s.lastCollect = nowMinutes();
        save(p, s);
        long total = 0; for (Item it : items) total += it.getAmount();
        return "Your subjects' gatherings have been sent to your bank: " + total + " items (" + items.size() + " kinds).";
    }

    // ------------------------------------------------------------------ persistence
    public static byte[] encode(State s) {
        ByteBuffer b = ByteBuffer.allocate(BYTES);
        b.put((byte) VERSION).put((byte) ((s.cooked ? 1 : 0) | (s.flax ? 2 : 0))).put((byte) s.hardwood).put((byte) s.approval);
        for (int w : s.workers) b.put((byte) w);
        b.putInt(s.coffers).putLong(s.points).putInt(s.day).putInt(s.lastCollect);
        return b.array();
    }
    public static State decode(byte[] raw) {
        if (!validSaved(raw)) return null;
        ByteBuffer b = ByteBuffer.wrap(raw);
        State s = new State();
        b.get(); int flags = b.get(); s.cooked = (flags & 1) != 0; s.flax = (flags & 2) != 0;
        s.hardwood = b.get(); s.approval = b.get();
        for (int i = 0; i < CATEGORIES; i++) s.workers[i] = b.get();
        s.coffers = b.getInt(); s.points = b.getLong(); s.day = b.getInt(); s.lastCollect = b.getInt();
        return s;
    }
    public static boolean validSaved(byte[] raw) {
        if (raw == null || raw.length != BYTES || raw[0] != VERSION || (raw[1] & ~3) != 0 || raw[2] < 0 || raw[2] > 2 || raw[3] < 0) return false;
        int total = 0;
        for (int i = 0; i < CATEGORIES; i++) { int w = raw[4 + i]; if (w < 0 || w > PER_RESOURCE) return false; total += w; }
        if (total > 15) return false;
        ByteBuffer b = ByteBuffer.wrap(raw, 10, 20);
        int coffers = b.getInt(); long points = b.getLong(); int day = b.getInt(); int last = b.getInt();
        return coffers >= 0 && coffers <= cofferMax(true) && points >= 0 && points <= pointCap(true) && day >= 0 && last >= -1;
    }
}
