package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.actions.Action;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * SKILLS11 construction: Construction Contracts (RS3 wiki "Construction Contracts", "Construction contract", "Contract
 * credits", "Estate Agents Shop", "Estate agent").
 *
 * <p>An estate agent (4247, Prifddinas 20105; option "Contracts") assigns a contract for one of the eleven Misthalin
 * contractees; the chosen furniture hotspots are the 950 map's own "... space" multilocs (one varbit each: 0 = the
 * furniture, 1 = the "space" with a Repair option). Repairing picks one of five level-based plank options (40 plank,
 * 50 oak, 60 teak, 70 mahogany, 100 eternal), takes the wiki's planks/nails/extras, fills the progress bar
 * (99/49/33/24/24 ticks, 49/33/24/19/19 with the full master constructor's outfit) and then 2 ticks per nail, and pays
 * the materials' experience. Repairing the last piece pays 15,000 experience plus 0/200/500/1,000/5,000 per piece by
 * plank and the contract credits (0.2/0.4/0.6/1/1 per piece, rounded down, capped at 60,000). Credits buy the plank
 * box, its two upgrades and the master constructor's outfit from the Estate Agents Shop (option "Shop").
 */
public final class Native950ConstructionContracts {
    private Native950ConstructionContracts() { }

    public static final int TAG = 136, VERSION = 2;
    public static final int CONTRACT_ITEM = 50916, MIN_LEVEL = 40, BASE_REWARD = 15000, CREDIT_CAP = 60000;
    /** Five pieces per contract: paired950 DB table116 column6 and the five native736 slots. */
    public static final int PIECES = 5;
    static final int[] AGENTS = { 4247, 20105 };
    static final int ANIMATION = 3683;
    static final int HAMMER = 2347, SAW = 8794, CRYSTAL_SAW = 9625;
    static final int WHITE_CANDLE = 36, BOLT_OF_CLOTH = 8790, STEEL_BAR = 2353;
    static final int[] NAILS = { 4824, 4823, 4822, 4821, 1539, 4820, 4819 }; // best grade first (rune .. bronze)
    /** Master constructor's hat, jacket, trousers, gloves, boots (items 51017-51021). */
    static final int[] MASTER_OUTFIT = { 51017, 51018, 51019, 51020, 51021 };

    /** The five plank options (wiki "Material and plank types"). */
    public static final class Tier {
        public final int level, plank, ticks, outfitTicks, creditFifths, bonus, bar; public final double plankXp, barXp; public final String name;
        Tier(String name, int level, int plank, int ticks, int outfitTicks, int creditFifths, double plankXp, int bonus, int bar, double barXp) {
            this.name = name; this.level = level; this.plank = plank; this.ticks = ticks; this.outfitTicks = outfitTicks;
            this.creditFifths = creditFifths; this.plankXp = plankXp; this.bonus = bonus; this.bar = bar; this.barXp = barXp;
        }
    }
    public static final Tier[] TIERS = {
        new Tier("Plank", 40, 960, 99, 49, 1, 28, 0, 2351, 10),
        new Tier("Oak plank", 50, 8778, 49, 33, 2, 60, 200, 2353, 20),
        new Tier("Teak plank", 60, 8780, 33, 24, 3, 90, 500, 2359, 7.5),
        new Tier("Mahogany plank", 70, 8782, 24, 19, 5, 140, 1000, 2361, 9),
        // APPROX (wiki silent): the rune bar's experience cell is empty; the adamant bar's 9 is used.
        new Tier("Eternal plank", 100, 63190, 24, 19, 5, 520, 5000, 2363, 9),
    };

    /** The wiki's Furniture table: planks, nails, extra items. {@code -1} as an extra id = the tier's metal bar (stove). */
    public static final class Furniture {
        public final String name; public final int planks, nails; public final int[][] extras;
        Furniture(String name, int planks, int nails, int[]... extras) { this.name = name; this.planks = planks; this.nails = nails; this.extras = extras; }
    }
    static final Map<String, Furniture> FURNITURE = new LinkedHashMap<>();
    private static void f(String name, int planks, int nails, int[]... extras) { FURNITURE.put(name, new Furniture(name, planks, nails, extras)); }
    static {
        f("Altar", 10, 4, new int[] { WHITE_CANDLE, 2 }, new int[] { BOLT_OF_CLOTH, 1 });
        f("Bed (large)", 10, 4, new int[] { BOLT_OF_CLOTH, 2 });
        f("Bed (small)", 8, 2, new int[] { BOLT_OF_CLOTH, 1 });
        f("Bench", 5, 4); f("Bookcase", 8, 4); f("Chair", 5, 4); f("Chest", 4, 2); f("Counter", 6, 4); f("Desk", 8, 2);
        f("Drawers", 4, 2); f("Ladder", 5, 4); f("Lighting", 2, 4, new int[] { WHITE_CANDLE, 1 });
        f("Organ", 12, 4, new int[] { STEEL_BAR, 4 }); f("Pew", 5, 4); f("Portrait", 2, 2);
        // DB116 distinguishes Shelf from Shelves despite their identical "Shelf space" object names.
        f("Shelf", 4, 2); f("Shelves", 6, 4);
        f("Sink", 4, 4, new int[] { STEEL_BAR, 2 }); f("Stand", 3, 4, new int[] { WHITE_CANDLE, 1 }); f("Stool", 4, 4);
        f("Stove", 2, 4, new int[] { -1, 2 }); f("Table", 6, 4); f("Votary", 3, 4, new int[] { WHITE_CANDLE, 1 });
        f("Wardrobe", 8, 4); f("Wheel", 2, 2);
    }

    public static final class Contractee { public final String key, name, town, directions; Contractee(String[] f) { key = f[1]; name = f[2]; town = f[3]; directions = f[4]; } }
    public static final class Spot {
        public final String owner; public final int object, x, y, plane; public final String furniture;
        Spot(String[] f) { owner = f[1]; object = Integer.parseInt(f[2]); x = Integer.parseInt(f[3]); y = Integer.parseInt(f[4]); plane = Integer.parseInt(f[5]); furniture = f[6];
            if (!FURNITURE.containsKey(furniture)) throw new IllegalArgumentException("Unknown contract furniture " + furniture); }
    }
    private static final Map<String, Contractee> CONTRACTEES = new LinkedHashMap<>();
    private static final Map<Integer, Spot> SPOTS = new LinkedHashMap<>();
    static {
        for (String[] f : Native950ConstructionAssets.rows("construction-contracts-950.tsv")) {
            if (f[0].equals("contractee")) CONTRACTEES.put(f[1], new Contractee(f));
            else if (f[0].equals("spot")) { Spot s = new Spot(f); SPOTS.put(s.object, s); }
        }
    }
    public static List<Spot> spots(String owner) { List<Spot> out = new ArrayList<>(); for (Spot s : SPOTS.values()) if (s.owner.equals(owner)) out.add(s); return out; }
    public static Spot spot(int object) { return SPOTS.get(object); }
    public static List<Contractee> contractees() { return Collections.unmodifiableList(new ArrayList<>(CONTRACTEES.values())); }
    static int[] objectIds() { int[] ids = new int[SPOTS.size()]; int i = 0; for (int id : SPOTS.keySet()) ids[i++] = id; return ids; }
    static int varbit(int object) { return ObjectDefinitions.getObjectDefinitions(object).configFileId; }
    /** The space form (transforms[1]) the client draws while a piece is on the contract. */
    static int spaceForm(int object) { int[] t = ObjectDefinitions.getObjectDefinitions(object).transforms; return t == null || t.length < 2 ? -1 : t[1]; }

    public static List<String> verifyCacheBindings() {
        List<String> problems = new ArrayList<>();
        for (Spot s : SPOTS.values()) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(s.object);
            int space = spaceForm(s.object);
            String name = space > 0 ? ObjectDefinitions.getObjectDefinitions(space).name : null;
            String want = (s.object == 118336 || s.object == 118337) ? "Counter space" : s.furniture.startsWith("Bed") ? "Bed space" : (s.furniture.equals("Shelves") ? "Shelf" : s.furniture) + " space";
            if (d.transforms == null || name == null || !name.equals(want)) problems.add("spot " + s.object + " space " + name);
            else if (!"Repair".equals(ObjectDefinitions.getObjectDefinitions(space).options[0])) problems.add("spot " + s.object + " option");
        }
        if (!"Construction contract".equals(ItemDefinitions.getItemDefinitions(CONTRACT_ITEM).getName())) problems.add("contract item");
        for (Tier t : TIERS) if (ItemDefinitions.getItemDefinitions(t.plank).getName() == null || !ItemDefinitions.getItemDefinitions(t.plank).getName().equals(t.name)) problems.add("plank " + t.plank);
        String[] outfit = { "Master constructor's hat", "Master constructor's jacket", "Master constructor's trousers", "Master constructor's gloves", "Master constructor's boots" };
        for (int i = 0; i < 5; i++) if (!outfit[i].equals(ItemDefinitions.getItemDefinitions(MASTER_OUTFIT[i]).getName())) problems.add("outfit " + MASTER_OUTFIT[i]);
        return problems;
    }

    // ------------------------------------------------------------------ state (feature tag 136)

    public static final class State {
        int credits, completed, ownedRewards;
        String contractee; final int[] spots = new int[PIECES]; final int[] done = new int[PIECES]; // done = tier index + 1
        public int credits() { return credits; }
        public int completed() { return completed; }
        public String contractee() { return contractee; }
        public int[] spots() { return spots.clone(); }
        public int[] done() { return done.clone(); }
        byte[] encode() {
            try {
                ByteArrayOutputStream b = new ByteArrayOutputStream(); DataOutputStream out = new DataOutputStream(b);
                out.writeByte(VERSION); out.writeInt(credits); out.writeInt(completed); out.writeUTF(contractee == null ? "" : contractee);
                for (int i = 0; i < PIECES; i++) { out.writeInt(spots[i]); out.writeByte(done[i]); }
                out.writeByte(ownedRewards);
                return b.toByteArray();
            } catch (IOException impossible) { throw new IllegalStateException(impossible); }
        }
        static State decode(byte[] data) throws IOException {
            State s = new State();
            if (data == null) return s;
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
            int version = in.readUnsignedByte(); if (version != 1 && version != VERSION) throw new IOException("contract version");
            s.credits = in.readInt(); s.completed = in.readInt(); String c = in.readUTF(); s.contractee = c.isEmpty() ? null : c;
            for (int i = 0; i < PIECES; i++) { s.spots[i] = in.readInt(); s.done[i] = in.readUnsignedByte(); }
            if (version >= 2) s.ownedRewards = in.readUnsignedByte();
            if ((s.ownedRewards & ~63) != 0 || s.credits < 0 || s.credits > CREDIT_CAP || s.completed < 0 || in.available() != 0) throw new IOException("contract state");
            if (s.contractee != null) {
                if (!CONTRACTEES.containsKey(s.contractee)) throw new IOException("contractee");
                for (int i = 0; i < PIECES; i++) { Spot sp = SPOTS.get(s.spots[i]); if (sp == null || !sp.owner.equals(s.contractee) || s.done[i] > TIERS.length) throw new IOException("contract spot"); }
            }
            return s;
        }
    }
    public static boolean validSaved(byte[] data) { try { State.decode(data); return true; } catch (IOException | RuntimeException bad) { return false; } }
    private static final Object KEY = new Object();
    public static State state(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof State) return (State) o;
        State s;
        try { s = State.decode(Native950FeatureState.stored(p).get(TAG)); } catch (IOException | RuntimeException corrupt) { s = new State(); }
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }
    static void save(Player p, State s) { Native950FeatureState.put(p, TAG, s.credits == 0 && s.completed == 0 && s.ownedRewards == 0 && s.contractee == null ? null : s.encode()); }
    static void forget(Player p) { p.getTemporaryAttributtes().remove(KEY); }

    /** Login: shows the pending pieces of the active contract. */
    public static void publish(Player p) {
        State s = state(p);
        if (s.contractee == null) return;
        for (int i = 0; i < PIECES; i++) Native950ConstructionFort.varbit(p, varbit(s.spots[i]), s.done[i] == 0 ? 1 : 0);
        Native950ConstructionContractUi.publish(p);
    }

    // ------------------------------------------------------------------ estate agent

    static boolean isAgent(int npc) { for (int a : AGENTS) if (a == npc) return true; return false; }

    /** "Contracts": assigns a contract (level 40, "Construction level cannot be boosted" - base level). */
    public static boolean assign(Player p) { return assign(p, null); }
    static boolean assign(Player p, String forced) {
        State s = state(p);
        if (p.getSkills().getLevelForXp(Skills.CONSTRUCTION) < MIN_LEVEL) { p.sendMessage("You need a Construction level of " + MIN_LEVEL + " to take on contracts."); return false; }
        if (s.contractee != null) { p.sendMessage("You already have a contract: " + describe(s) + "."); return false; }
        List<Contractee> all = contractees();
        Contractee c = forced != null ? CONTRACTEES.get(forced) : all.get(ThreadLocalRandom.current().nextInt(all.size()));
        List<Spot> pool = spots(c.key);
        Collections.shuffle(pool, ThreadLocalRandom.current());
        if (pool.size() < PIECES) return false;
        s.contractee = c.key;
        for (int i = 0; i < PIECES; i++) { s.spots[i] = pool.get(i).object; s.done[i] = 0; }
        save(p, s);
        publish(p);
        if (!p.getInventory().containsItem(CONTRACT_ITEM, 1)) Native950Skilling.giveItem(p, CONTRACT_ITEM, 1);
        p.sendMessage("You have been given a contract: " + describe(s) + ".");
        Native950ConstructionContractUi.open(p);
        return true;
    }
    static String describe(State s) {
        Contractee c = CONTRACTEES.get(s.contractee);
        StringBuilder sb = new StringBuilder(c.name + " in " + c.town + " needs ");
        List<String> left = new ArrayList<>();
        for (int i = 0; i < PIECES; i++) if (s.done[i] == 0) left.add(SPOTS.get(s.spots[i]).furniture.toLowerCase());
        sb.append(String.join(", ", left)).append(" repaired. ").append(c.directions);
        return sb.toString();
    }
    /** The contract item's "Read". */
    public static void read(Player p) {
        Native950ConstructionContractUi.open(p);
    }

    // ------------------------------------------------------------------ repair

    static int index(State s, int object) { if (s.contractee == null) return -1; for (int i = 0; i < PIECES; i++) if (s.spots[i] == object && s.done[i] == 0) return i; return -1; }
    public static boolean pending(Player p, WorldObject o) { return o != null && index(state(p), o.getId()) >= 0; }

    /** Tiers the player's (unboosted) level allows. */
    public static List<Tier> tiers(Player p) {
        List<Tier> out = new ArrayList<>();
        for (Tier t : TIERS) if (p.getSkills().getLevelForXp(Skills.CONSTRUCTION) >= t.level) out.add(t);
        return out;
    }

    /** "Repair": the paired client's furniture picker, with all five original contract proxies. */
    public static void openRepair(Player p, WorldObject o) {
        Native950ConstructionRepairUi.open(p, o);
    }

    static int nailGrade(Player p, int needed) {
        for (int id : NAILS) if (p.getInventory().items.getNumberOf(id) >= needed) return id;
        return -1;
    }
    static boolean hasTools(Player p) {
        boolean hammer = p.getInventory().containsItem(HAMMER, 1) || Native950Toolbelt.has(p, HAMMER);
        boolean saw = p.getInventory().containsItem(SAW, 1) || p.getInventory().containsItem(CRYSTAL_SAW, 1) || Native950Toolbelt.has(p, SAW) || Native950Toolbelt.has(p, CRYSTAL_SAW);
        return hammer && saw;
    }
    static int planksHeld(Player p, Tier t) { return p.getInventory().items.getNumberOf(t.plank) + Native950ConstructionPlankBox.held(p, t.plank); }

    /** Refusal line for repairing with {@code t}, or null. */
    public static String refusal(Player p, WorldObject o, Tier t) {
        if (indexOf(t) < 0 || !Native950ConstructionRewardShop.known(p) || !pending(p, o)) return "Nothing interesting happens.";
        if (p.getSkills().getLevelForXp(Skills.CONSTRUCTION) < t.level) return "You need a Construction level of " + t.level + " to use " + t.name.toLowerCase() + "s.";
        if (!hasTools(p)) return "You need a hammer and a saw to repair this.";
        Furniture f = FURNITURE.get(SPOTS.get(o.getId()).furniture);
        if (planksHeld(p, t) < f.planks) return "You need " + f.planks + " " + t.name.toLowerCase() + "s to repair this.";
        if (nailGrade(p, f.nails) < 0) return "You need " + f.nails + " nails of one kind to repair this.";
        for (int[] e : f.extras) { int id = e[0] < 0 ? t.bar : e[0];
            if (p.getInventory().items.getNumberOf(id) < e[1]) return "You need " + e[1] + " x " + ItemDefinitions.getItemDefinitions(id).getName() + " to repair this."; }
        return null;
    }

    public static boolean masterOutfit(Player p) {
        if (p.getEquipment() == null || p.getEquipment().getItems() == null) return false;
        for (int id : MASTER_OUTFIT) if (!p.getEquipment().getItems().containsOne(new Item(id, 1))) return false;
        return true;
    }

    public static boolean repair(Player p, WorldObject o, Tier t) {
        String why = refusal(p, o, t);
        if (why != null) { p.sendMessage(why); return false; }
        p.setNextFaceWorldTile(o);
        return p.getActionManager().setAction(new RepairAction(o, t));
    }

    /** Bends while fitting {@code needed} nails (the shared Construction stat_random curve). */
    static int bends(Player p, int grade, int needed) {
        int success = Native950ConstructionTables.nailSuccess(p.getSkills().getLevel(Skills.CONSTRUCTION), grade);
        int bends = 0, run = 0;
        for (int fitted = 0; fitted < needed; ) {
            if (run >= Native950ConstructionTables.MAX_CONSECUTIVE_BENDS || ThreadLocalRandom.current().nextInt(256) < success) { run = 0; fitted++; }
            else { run++; bends++; }
        }
        return bends;
    }

    /** Experience for one piece's materials (wiki "The experience gained from repairing a piece of furniture"). */
    public static double pieceXp(Furniture f, Tier t) {
        double xp = f.planks * t.plankXp + f.nails * 0.75; // 1.5 per set of two nails
        for (int[] e : f.extras) {
            int id = e[0] < 0 ? t.bar : e[0];
            if (id == WHITE_CANDLE) xp += e[1] >= 2 ? 5 + 2.5 * (e[1] - 1) : 5; // 5 for the first candle, 2.5 for the second
            else if (id == BOLT_OF_CLOTH) xp += 15 * e[1];
            else if (id == STEEL_BAR && e[0] >= 0) xp += 20 * e[1];
            else xp += t.barXp * e[1];
        }
        return xp;
    }

    /** One prepared transaction for loose/boxed materials, restored furniture and the final contract reward. */
    static boolean complete(Player p, WorldObject o, Tier t, int grade, int nailsUsed) {
        return complete(p, o, t, grade, nailsUsed, () -> true);
    }
    /** An active repair keeps authority through every material-policy callback. */
    private static boolean complete(Player p, WorldObject o, Tier t, int grade, int nailsUsed, java.util.function.BooleanSupplier current) {
        if (!current.getAsBoolean()) return false;
        State s = state(p); int i = index(s, o.getId());
        if (i < 0 || refusal(p, o, t) != null) return false;
        Furniture f = FURNITURE.get(SPOTS.get(o.getId()).furniture);
        if (p.getInventory().items.getNumberOf(grade) < nailsUsed) nailsUsed = p.getInventory().items.getNumberOf(grade);
        boolean capeSaved = Native950ConstructionCape.savesPlank(p);
        int proficient = Native950ConstructionProficiency.saved(p, t.plank, f.planks,
                Native950CraftingPerks.savingChance(p, Native950ConstructionProficiency.probability(t.plank)));
        int planks = f.planks - (capeSaved ? 1 : 0) - proficient;
        int loose = Math.min(planks, p.getInventory().items.getNumberOf(t.plank)), boxed = planks - loose;
        List<Item> take = new ArrayList<>();
        if (loose > 0) take.add(new Item(t.plank, loose));
        take.add(new Item(grade, Math.max(f.nails, nailsUsed)));
        for (int[] e : f.extras) take.add(new Item(e[0] < 0 ? t.bar : e[0], e[1]));
        Native950ConstructionPlankBox.State box = Native950ConstructionPlankBox.state(p);
        if (boxed > 0 && Native950ConstructionPlankBox.held(p, t.plank) < boxed) return false;
        double baseXp = pieceXp(f, t), multiplier = Native950ConstructionOutfit.multiplier(p);
        double pieceXp = baseXp * multiplier + Native950CraftingPerks.experienceBonus(p, baseXp);
        byte[] saved = s.encode(), savedBox = box.encode(); State next; Native950ConstructionPlankBox.State nextBox;
        try { next = State.decode(saved); nextBox = Native950ConstructionPlankBox.State.decode(savedBox); }
        catch (IOException invalid) { return false; }
        next.done[i] = indexOf(t) + 1; boolean all = true; for (int done : next.done) all &= done > 0;
        final boolean finished = all; final int credits = all ? rewardCredits(next.done) : 0;
        final double reward = all ? rewardXp(next.done) * multiplier : 0;
        if (all) {
            next.credits = Math.min(CREDIT_CAP, next.credits + credits); next.completed++;
            next.contractee = null; java.util.Arrays.fill(next.spots, 0); java.util.Arrays.fill(next.done, 0);
            if (p.getInventory().containsItem(CONTRACT_ITEM, 1)) take.add(new Item(CONTRACT_ITEM, 1));
        }
        if (boxed > 0) nextBox.held[Native950ConstructionPlankBox.slot(t.plank)] -= boxed;
        Native950FeatureState before = Native950FeatureState.stored(p), after;
        try { after = before.with(TAG, next.encode()); if (boxed > 0) after = after.with(Native950ConstructionPlankBox.TAG, nextBox.encode()); }
        catch (IllegalArgumentException full) { p.sendMessage("Your saved contract data has no room for this repair."); return false; }
        final Native950FeatureState committed = after;
        return Native950QuestExchange.exchange(p, take.toArray(new Item[0]), new Item[0], () -> java.util.Arrays.hashCode(s.encode()),
            () -> current.getAsBoolean() && state(p) == s && Native950ConstructionPlankBox.state(p) == box && Native950FeatureState.stored(p) == before
                && java.util.Arrays.equals(saved, s.encode()) && java.util.Arrays.equals(savedBox, box.encode()) && refusal(p, o, t) == null,
            () -> {
                s.credits = next.credits; s.completed = next.completed; s.contractee = next.contractee;
                System.arraycopy(next.spots, 0, s.spots, 0, PIECES); System.arraycopy(next.done, 0, s.done, 0, PIECES);
                if (boxed > 0) System.arraycopy(nextBox.held, 0, box.held, 0, box.held.length);
                committed.commit(p); Native950ConstructionPlankBox.publish(p);
                p.getSkills().addXp(Skills.CONSTRUCTION, pieceXp); Native950SkillingPets.experience(p, Skills.CONSTRUCTION, pieceXp);
                Native950ConstructionFort.varbit(p, varbit(o.getId()), 0); Native950ConstructionContractUi.publish(p);
                p.sendMessage("You repair the " + f.name.toLowerCase() + ".");
                if (finished) {
                    if(credits==5)Native950AchievementEvents.mark(p,2940,0);
                    if(credits==1)Native950AchievementEvents.mark(p,2941,0);
                    p.getSkills().addXp(Skills.CONSTRUCTION, reward); Native950SkillingPets.experience(p, Skills.CONSTRUCTION, reward);
                    p.sendMessage("You have completed your contract and earned " + credits + " contract credit" + (credits == 1 ? "" : "s")
                            + ". You now have " + s.credits + ". Speak to an estate agent for another contract.");
                }
                if (capeSaved) p.sendMessage(Native950ConstructionCape.SAVE_MESSAGE);
                if (proficient > 0) { Native950ConstructionProficiency.retained(p, t.plank, proficient); Native950CraftingPerks.savedMaterial(p); }
            });
    }
    static int indexOf(Tier t) { for (int i = 0; i < TIERS.length; i++) if (TIERS[i] == t) return i; return -1; }

    /** Contract reward: 15,000 + per-piece plank bonus (boosted like any experience), credits rounded down. */
    public static double rewardXp(int[] done) { double xp = BASE_REWARD; for (int d : done) xp += TIERS[d - 1].bonus; return xp; }
    public static int rewardCredits(int[] done) { int fifths = 0; for (int d : done) fifths += TIERS[d - 1].creditFifths; return fifths / 5; }
    static final class RepairAction extends Action {
        private final WorldObject spot; private final Tier tier; private int grade, nails; private Native950ConstructionRepairUi.View anchor;
        RepairAction(WorldObject spot, Tier tier) { this.spot = spot; this.tier = tier; }
        @Override public boolean start(Player p) {
            if (!Native950ConstructionRepairUi.station(p, spot) || refusal(p, spot, tier) != null) return false;
            anchor = new Native950ConstructionRepairUi.View(p, spot);
            Furniture f = FURNITURE.get(SPOTS.get(spot.getId()).furniture);
            grade = nailGrade(p, f.nails);
            nails = f.nails + bends(p, grade, f.nails);
            if (nails > f.nails) p.sendMessage("You accidentally bend " + (nails - f.nails == 1 ? "a nail." : (nails - f.nails) + " nails."));
            p.setNextAnimation(new Animation(ANIMATION));
            // Progress bar (plank tier, faster with the full master outfit) then 2 ticks per nail used (wiki).
            // SKILLS11P2: the full master outfit's chance to fill the bar at once (Master constructor's outfit, set effects).
            int bar = Native950ConstructionMasterOutfit.instantFinish(p) ? 0 : masterOutfit(p) ? tier.outfitTicks : tier.ticks;
            int total = bar + 2 * nails;
            // ActionManager spends delay ticks before the completion tick itself.
            setActionDelay(p, total - 1);
            return true;
        }
        @Override public boolean process(Player p) { return anchor != null && anchor.anchor(p) && refusal(p, spot, tier) == null; }
        @Override public int processWithDelay(Player p) {
            if (process(p)) complete(p, spot, tier, grade, nails, () -> p.getActionManager().getAction() == this && process(p));
            // A policy callback may have installed its own action; -1 would stop that replacement.
            return p.getActionManager().getAction() != null && p.getActionManager().getAction() != this ? 0 : -1;
        }
        @Override public void stop(Player p) { p.setNextAnimation(new Animation(-1)); setActionDelay(p, 1); }
    }

    // ------------------------------------------------------------------ Estate Agents Shop

    public static final int PLANK_BOX = 51022;
    /** Estate Agents Shop stock (wiki): plank box 50, upgrade 1 150, upgrade 2 300, master constructor's pieces 250 each. */
    public static void openShop(Player p) { Native950ConstructionRewardShop.openNearby(p); }
    public static void openShop(Player p, com.rs.game.npc.NPC npc) { Native950ConstructionRewardShop.open(p, npc); }
    public static boolean buy(Player p, String what) { return Native950ConstructionRewardShop.buy(p, what, () -> true); }
}
