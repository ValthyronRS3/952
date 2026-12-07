package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SKILLS11 herblore: NPC decanting ("NPC assistance").
 *
 * <p>RS3 wiki (read 28 Sep 2026):</p>
 * <ul>
 * <li><b>Decanting</b>, "Decanting NPCs" table: Bob Barter (herbs) (Grand Exchange), Rhobert Dail (herbs) (Tower of Voices),
 * Rhodri Dail (Max Guild) and Granny Rowan (Fort Forinthry) decant vials, juju vials, potion/crystal flasks, flasks to vials
 * and vials to flasks; Zahur (Nardah) "only offers decant options for 1-, 2-, and 3-dose vials, juju vials, and powerbursts";
 * Teplin Macagan (Oo'glog) decants flasks only (flasks, flasks to vials, vials to flasks). "Vials, juju vials, and powerburst
 * vials will be returned to players if emptied during the decanting process. If a player doesn't carry enough empty
 * containers, all of the NPCs listed will also provide an infinite supply ... for a price. Potion flasks, crystal flasks, and
 * ogre flasks will be taken if emptied ... When decanting from flasks to vials, the vials will be provided at the cost of
 * emptied flasks taken." "All NPCs accept both noted and unnoted potions, however they can only decant noted and unnoted
 * variants with themselves." "It is not possible to automatically decant perfect juju potions".</li>
 * <li><b>Transcript:Bob Barter (herbs)</b>: "Decanting Options" -&gt; "Decant vials" -&gt; "How many doses do you want to
 * decant into?" One/Two/Three/Four doses; answers "There you go, chum.", "Sorry, I can't do anything with those potions.",
 * "Sorry, you don't have enough money to pay for enough empty vials.", "Your inventory's a bit too full for me to do anything
 * for you."; "Decant flasks" with nothing usable: "Sorry, you don't seem to have anything I can use. Make sure you have 2 flasks
 * that aren't completely full!"; fee "2 coins for each normal vial, 2 coins for each juju vial".</li>
 * <li><b>Transcript:Zahur</b>: right-click 1dose/2dose/3dose-potions; "There you go, enjoy.", "Sorry, I don't know how to
 * decant any of that stuff you've got with you.", "I'm afraid that you don't have enough money to pay for enough empty
 * vials.", "Are you trying to waste my time? You haven't got anything on you!"</li>
 * </ul>
 * No experience is awarded. Potion flask / crystal flask use requires As a First Resort (not native): ungated through
 * {@link #asAFirstResort(Player)} until that quest exists.
 *
 * <p>SKILLS11P2 herblore (Decanting, read 29 Sep 2026): the table's other columns - <b>barbarian mixes</b> (vials, cap 2),
 * <b>powerbursts</b> (powerburst vials are returned and supplied like vials), <b>ogre flasks</b> (combined like potion flasks
 * to six doses, emptied ogre flasks taken; not Zahur) and <b>calquat kegs</b> ("can be decanted with the vials option, however
 * one can only decant calquat kegs by choosing the 4-dose option"; kegs "will have to be provided by the player, but will not
 * be taken if emptied"). Fee: "The fees charged per vial supplied will be 2 coins or its current median Grand Exchange price,
 * whichever costs more" (Native950GrandExchangeCatalog guide price).</p>
 */
public final class Native950HerbloreDecanting {
    private Native950HerbloreDecanting() { }

    public static final int BOB_BARTER = 6524, RHOBERT_DAIL = 19919, RHODRI_DAIL = 21506, ZAHUR = 3037, TEPLIN = 3404, GRANNY_ROWAN = 26135;
    public static final int VIAL = 229, JUJU_VIAL = 19996, POTION_FLASK = 23191, COINS = 995;
    /** SKILLS11P2: powerburst vial, calquat keg, empty ogre flask. */
    public static final int POWERBURST_VIAL = 48960, CALQUAT_KEG = 5769, OGRE_FLASK = 38399;
    /** Transcript:Bob Barter (herbs) / Transcript:Zahur: 2 coins for each vial or juju vial the NPC supplies. */
    public static final int VIAL_FEE = 2;

    /** Canonical ordinary juju names independently verified below: family, (4)-dose id; (3),(2),(1) follow at +1,+2,+3. */
    private static final Object[][] JUJU = {{"Juju mining potion", 20003}, {"Juju cooking potion", 20007}, {"Juju farming potion", 20011},
            {"Juju woodcutting potion", 20015}, {"Juju fishing potion", 20019}, {"Juju hunter potion", 20023}};
    /** The four god/scentless juju names whose container is the juju vial (Juju vial). */
    private static final String[] JUJU_TABLE_FAMILIES = {"Scentless", "Saradomin's blessing", "Guthix's gift", "Zamorak's favour"};

    /** A decantable ladder: ids[n-1] holds n doses; empty = the returned container (0 = taken). */
    static final class Ladder {
        final String family; final int[] ids; final int empty; final boolean flask;
        /** SKILLS11P2: a calquat keg ladder (only decanted by the 4-dose option; kegs are never supplied). */
        boolean keg;
        Ladder(String family, int[] ids, int empty, boolean flask) { this.family = family; this.ids = ids; this.empty = empty; this.flask = flask; }
        int cap() { return ids.length; }
        int dose(int id) { for (int i = 0; i < ids.length; i++) if (ids[i] == id) return i + 1; return 0; }
    }

    private static List<Ladder> vials, flasks;
    private static Map<String, Ladder> vialToFlask, flaskToVial;

    static synchronized void build() {
        if (vials != null) return;
        List<Ladder> v = new ArrayList<Ladder>(), f = new ArrayList<Ladder>();
        Map<String, Ladder> v2f = new LinkedHashMap<String, Ladder>(), f2v = new LinkedHashMap<String, Ladder>();
        for (Native950HerbloreDoses.Chain c : Native950HerbloreDoses.chains()) {
            if(c.family.startsWith("Perfect juju "))continue; // Wiki: no automatic decanting of any perfect juju form.
            if (c.vial()) {
                boolean juju = false;
                for (String j : JUJU_TABLE_FAMILIES) if (j.equals(c.family)) juju = true;
                Ladder l = new Ladder(c.family, c.ids, juju ? JUJU_VIAL : c.empty, false);
                v.add(l);
                Native950HerbloreDoses.Chain flask = Native950HerbloreDoses.flask(c);
                if (flask != null && "flask".equals(flask.container)) {
                    Ladder fl = new Ladder(flask.family, flask.ids, 0, true);
                    v2f.put(c.family, fl); f2v.put(flask.family, l);
                }
            } else f.add(new Ladder(c.family, c.ids, 0, true));
        }
        Native950HerbloreSkills11P2Decanting.extraLadders(v, f); // SKILLS11P2 herblore: mixes, powerbursts, kegs, ogre flasks
        vials = v; flasks = f; vialToFlask = v2f; flaskToVial = f2v;
    }

    /** Independent ordinary juju name verification; the shared dose table pins every definition. */
    public static void verifyCacheBindings() {
        build();
        for (Object[] j : JUJU) {
            int four = (Integer) j[1];
            for (int d = 1; d <= 4; d++) {
                ItemDefinitions def = Native950CacheItems.definition(four + 4 - d);
                if (def == null || !(j[0] + " (" + d + ")").equals(def.name)) throw new IllegalStateException("Changed 950 juju ladder " + j[0] + " (" + d + ")");
            }
        }
        ItemDefinitions juju = Native950CacheItems.definition(JUJU_VIAL);
        if (juju == null || !"Juju vial".equals(juju.name)) throw new IllegalStateException("Changed 950 juju vial");
    }

    /** As a First Resort gates flask decanting (Decanting table note); the quest is not native, so this is open. */
    static boolean asAFirstResort(Player p) { return true; }

    // ------------------------------------------------------------------ NPC routing

    public static boolean handlesNpc(NPC npc, int option) {
        if (npc == null || option < 1 || option > 5) return false;
        String op = npc.getNative950MenuOption(option);
        if (op == null) return false;
        int id = npc.getId();
        if (id == ZAHUR) return op.endsWith("dose-potions");
        if (id == BOB_BARTER || id == RHOBERT_DAIL || id == RHODRI_DAIL || id == TEPLIN || id == GRANNY_ROWAN
                || Native950HerbloreRowan.granny(id)
                || id == Native950WarsRetreat.CLAN_NPC) return "Decant".equalsIgnoreCase(op); // SKILLS15 herblore + War's Retreat Clan representative
        return false;
    }

    /** The "Decant" option: the retail "Decanting Options" choices, or Zahur's one-click dose options. */
    public static void interact(final Player p, NPC npc, int option, Native950ProductionMenu menu) {
        if (p == null || !handlesNpc(npc, option)) return;
        final int id = npc.getId();
        String op = npc.getNative950MenuOption(option);
        if (id == ZAHUR) { say(p, id, zahur(p, op.charAt(0) - '0')); return; }
        decantingOptions(p, npc, menu);
    }

    /** SKILLS15 herblore: the "Decanting Options" menu on its own, so Granny Rowan's Talk-to choice opens it too. */
    static void decantingOptions(final Player p, NPC npc, Native950ProductionMenu menu) {
        if (p == null || npc == null || menu == null) return;
        final int id = npc.getId();
        // Transcript:Bob Barter (herbs): "Decanting Options" -> Decant vials (-> "How many doses do you want to decant
        // into?"), Decant flasks, Convert vials to flasks, Convert flasks to vials. Teplin Macagan decants flasks only.
        final Native950ProductionMenu m = menu;
        List<Native950ProductionMenu.Choice> choices = new ArrayList<Native950ProductionMenu.Choice>();
        if (id != TEPLIN) choices.add(new Native950ProductionMenu.Choice("Decant vials", (Runnable) () -> doses(p, npc, m)));
        choices.add(new Native950ProductionMenu.Choice("Decant flasks", (Runnable) () -> say(p, id, flasks(p))));
        choices.add(new Native950ProductionMenu.Choice("Convert vials to flasks", (Runnable) () -> say(p, id, vialsToFlasks(p))));
        choices.add(new Native950ProductionMenu.Choice("Convert flasks to vials", (Runnable) () -> say(p, id, flasksToVials(p))));
        if (Native950HerbloreRowan.granny(id)) choices.add(new Native950ProductionMenu.Choice("Combine jellyfish", (Runnable) () -> say(p, id, Native950HerbloreRowan.combineJellyfish(p)))); // SKILLS15 herblore: Transcript:Granny Rowan
        // SKILLS15 herblore: Transcript:Bob Barter (herbs) "(The following is shown in an interface titled "Decanting Options":)"
        // and Transcript:Granny Rowan "(... shown in an interface titled "SELECT AN OPTION":)": the retail 720 window, ending Cancel.
        List<Native950OptionSelector.Row> rows = new ArrayList<Native950OptionSelector.Row>();
        for (Native950ProductionMenu.Choice c : choices) rows.add(Native950OptionSelector.Row.of(c.label, () -> c.start(1)));
        rows.add(Native950OptionSelector.Row.of("Cancel", null));
        if (Native950OptionSelector.open(p, "Decanting Options", rows, () -> !npc.hasFinished() && p.withinDistance(npc, 4))) return;
        menu.openChoices("Decanting Options", choices);
    }

    /** SKILLS15 herblore: "How many doses do you want to decant into?" One/Two/Three/Four dose(s) as one chatbox menu, the reply as the NPC's chathead. */
    static void doses(Player p, NPC npc, Native950ProductionMenu menu) {
        final int id = npc.getId();
        List<List<Native950QuestScript.Step>> branches = new ArrayList<List<Native950QuestScript.Step>>();
        for (int d = 1; d <= 4; d++) {
            final int dose = d;
            branches.add(Native950QuestScript.steps(Native950QuestScript.act(() -> Native950QuestScript.steps(Native950QuestScript.say(id, vials(p, dose))))));
        }
        Native950HerbloreRowan.start(p, npc, Native950QuestScript.steps(Native950QuestScript.menu("How many doses do you want to decant into?",
                Native950QuestScript.labels("One dose", "Two doses", "Three doses", "Four doses"), branches.get(0), branches.get(1), branches.get(2), branches.get(3))));
    }
    private static final String[] WORDS = {"", "One", "Two", "Three", "Four"};

    private static void say(Player p, int npc, String line) {
        if (line == null || line.isEmpty()) return;
        // SKILLS15 herblore: the transcripts give these as the NPC's chathead lines ("Bob Barter: There you go, chum."),
        // not chat-box game messages; the conversation is a one-page Native950QuestScript.
        if (Native950HerbloreSkills15.npcLine(p, npc, line)) return;
        String name = npc == ZAHUR ? "Zahur" : npc == BOB_BARTER ? "Bob Barter" : npc == RHOBERT_DAIL ? "Rhobert Dail" : npc == RHODRI_DAIL ? "Rhodri Dail"
                : npc == TEPLIN ? "Teplin Macagan" : npc == Native950WarsRetreat.CLAN_NPC ? "Clan representative" : "Granny Rowan";
        p.sendMessage(name + ": " + line);
    }

    // ------------------------------------------------------------------ outcomes

    static final int OK = 0, NOTHING = 1, MONEY = 2, SPACE = 3, EMPTY_PACK = 4;

    static String zahur(Player p, int dose) {
        if (dose < 1 || dose > 3) return null;
        if (p.getInventory().getItems().getFreeSlots() == 28) return "Are you trying to waste my time? You haven't got anything on you!";
        switch (decantVials(p, dose)) {
            case OK: return "There you go, enjoy.";
            case MONEY: return "I'm afraid that you don't have enough money to pay for enough empty vials.";
            case SPACE: return "Your inventory's a bit too full for me to do anything for you.";
            default: return "Sorry, I don't know how to decant any of that stuff you've got with you.";
        }
    }

    public static String vials(Player p, int dose) {
        switch (decantVials(p, dose)) {
            case OK: return "There you go, chum.";
            case MONEY: return "Sorry, you don't have enough money to pay for enough empty vials.";
            case SPACE: return "Your inventory's a bit too full for me to do anything for you.";
            default: return "Sorry, I can't do anything with those potions.";
        }
    }

    public static String flasks(Player p) {
        if (!asAFirstResort(p)) return "Sorry, you don't seem to have anything I can use.";
        int r = combineFlasks(p);
        if (r == OK) return "Here you go. That's the best I can do!";
        if (r == SPACE) return "Your inventory's a bit too full for me to do anything for you.";
        return "Sorry, you don't seem to have anything I can use. Make sure you have 2 flasks that aren't completely full!";
    }

    public static String vialsToFlasks(Player p) {
        if (!asAFirstResort(p)) return "Sorry, you don't seem to have anything I can use.";
        if (count(p, POTION_FLASK) + count(p, POTION_FLASK + 1) == 0)
            return "You'll need to supply the empty flasks yourself; they're not cheap. You can bring them to me noted or unnoted.";
        int r = convert(p, true);
        return r == OK ? "Here you go. That's the best I can do!"
                : "Sorry you don't seem to have anything I can help you with! Make sure you have the correct potions and some free space in your inventory and I can try again.";
    }

    public static String flasksToVials(Player p) {
        if (!asAFirstResort(p)) return "Sorry, you don't seem to have anything I can use.";
        int r = convert(p, false);
        return r == OK ? "There you go, that's the best I can do!" : r == SPACE ? "Your inventory's a bit too full for me to do anything for you."
                : "Sorry, you don't seem to have anything I can use. Make sure you have at least 1 flask!";
    }

    // ------------------------------------------------------------------ the arithmetic

    private static int count(Player p, int id) { return id <= 0 ? 0 : p.getInventory().getItems().getNumberOf(id); }
    private static int note(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        return d == null || d.certId <= 0 || d.certId == id ? -1 : d.certId;
    }

    /** Doses held of one ladder as unnoted (noted=false) or noted items; {@code items} collects what is consumed. */
    private static int doses(Player p, Ladder l, boolean noted, List<Item> consumed, int[] containers) {
        int total = 0;
        for (int i = 0; i < l.ids.length; i++) {
            int id = noted ? note(l.ids[i]) : l.ids[i];
            int n = count(p, id);
            if (n <= 0) continue;
            total += n * (i + 1); containers[0] += n;
            consumed.add(new Item(id, n));
        }
        return total;
    }

    /** Adds {@code doses} to {@code produced} as full {@code target}-dose items plus one remainder; returns the items made. */
    private static int split(Ladder l, int doses, int target, boolean noted, List<Item> produced) {
        int full = doses / target, rem = doses % target, made = 0;
        if (full > 0) { produced.add(new Item(noted ? note(l.ids[target - 1]) : l.ids[target - 1], full)); made += full; }
        if (rem > 0) { produced.add(new Item(noted ? note(l.ids[rem - 1]) : l.ids[rem - 1], 1)); made++; }
        return made;
    }

    /** Whole-backpack vial decant into {@code target}-dose vials (the capped ladder size where lower). */
    static int decantVials(Player p, int target) {
        build();
        if (target < 1 || target > 4) return NOTHING;
        List<Item> consumed = new ArrayList<Item>(), produced = new ArrayList<Item>();
        Map<Integer, Integer> vialBalance = new LinkedHashMap<Integer, Integer>(); // container id -> containers freed (+) or needed (-)
        boolean any = false;
        for (Ladder l : vials) {
            for (boolean noted : new boolean[]{false, true}) {
                List<Item> in = new ArrayList<Item>(); int[] containers = {0};
                if (l.keg && target != l.cap()) continue; // SKILLS11P2: kegs only by the 4-dose option
                int total = doses(p, l, noted, in, containers);
                if (total == 0) continue;
                int dose = Math.min(target, l.cap());
                List<Item> out = new ArrayList<Item>();
                int made = split(l, total, dose, noted, out);
                if (same(in, out)) continue;
                any = true;
                consumed.addAll(in); produced.addAll(out);
                if (l.empty > 0) {
                    int container = noted ? note(l.empty) : l.empty;
                    Integer was = vialBalance.get(container);
                    vialBalance.put(container, (was == null ? 0 : was) + containers[0] - made);
                }
            }
        }
        if (!any) return NOTHING;
        int fee = 0;
        for (Map.Entry<Integer, Integer> e : vialBalance.entrySet()) {
            int balance = e.getValue();
            if (balance > 0) produced.add(new Item(e.getKey(), balance));
            else if (balance < 0) {
                int have = count(p, e.getKey()), use = Math.min(have, -balance);
                if (use > 0) consumed.add(new Item(e.getKey(), use));
                if (-balance - use > 0 && !Native950HerbloreSkills11P2Decanting.supplied(e.getKey())) return NOTHING; // SKILLS11P2: kegs are never supplied
                fee += (-balance - use) * Native950HerbloreSkills11P2Decanting.fee(e.getKey()); // SKILLS11P2: 2 coins or the GE price, whichever is more
            }
        }
        if (fee > 0) {
            if (count(p, COINS) < fee) return MONEY;
            consumed.add(new Item(COINS, fee));
        }
        return exchange(p, consumed, produced) ? OK : SPACE;
    }

    private static boolean same(List<Item> in, List<Item> out) {
        if (in.size() != out.size()) return false;
        for (Item o : out) {
            boolean found = false;
            for (Item i : in) if (i.getId() == o.getId() && i.getAmount() == o.getAmount()) found = true;
            if (!found) return false;
        }
        return true;
    }

    /** Potion and crystal flasks of one kind combined to six doses; emptied flasks are taken (unnoted flasks). */
    static int combineFlasks(Player p) {
        build();
        List<Item> consumed = new ArrayList<Item>(), produced = new ArrayList<Item>();
        boolean any = false;
        for (Ladder l : flasks) {
            List<Item> in = new ArrayList<Item>(); int[] containers = {0};
            int total = doses(p, l, false, in, containers);
            if (total == 0 || containers[0] < 2) continue;
            List<Item> out = new ArrayList<Item>();
            split(l, total, l.cap(), false, out);
            if (same(in, out)) continue;
            any = true; consumed.addAll(in); produced.addAll(out);
        }
        if (!any) return NOTHING;
        return exchange(p, consumed, produced) ? OK : SPACE;
    }

    /**
     * Vials to flasks (needs empty potion flasks; emptied vials are handed back) or flasks to vials (4-dose vials, the vials
     * "provided at the cost of emptied flasks taken"). Unnoted items only.
     */
    static int convert(Player p, boolean toFlasks) {
        build();
        List<Item> consumed = new ArrayList<Item>(), produced = new ArrayList<Item>();
        int unnotedFlasks = toFlasks ? count(p, POTION_FLASK) : 0, notedFlasks = toFlasks ? count(p, POTION_FLASK + 1) : 0;
        int flasksLeft = unnotedFlasks + notedFlasks, flasksUsed = 0;
        Map<Integer,Integer> vialsBack = new LinkedHashMap<>();
        boolean any = false;
        for (Map.Entry<String, Ladder> e : (toFlasks ? vialToFlask : flaskToVial).entrySet()) {
            Ladder from = null;
            if (toFlasks) { for (Ladder l : vials) if (l.family.equals(e.getKey())) from = l; }
            else for (Ladder l : flasks) if (l.family.equals(e.getKey())) from = l;
            Ladder to = e.getValue();
            if (from == null) continue;
            List<Item> in = new ArrayList<Item>(); int[] containers = {0};
            int total = doses(p, from, false, in, containers);
            if (total == 0) continue;
            if (toFlasks) {
                int into = Math.min(total, flasksLeft * to.cap());
                if (into == 0) continue;
                any = true; consumed.addAll(in);
                int made = split(to, into, to.cap(), false, produced);
                flasksLeft -= made; flasksUsed += made;
                int kept = split(from, total - into, from.cap(), false, produced);
                vialsBack.put(from.empty,vialsBack.getOrDefault(from.empty,0)+containers[0]-kept);
            } else {
                // Transcript: "Bob decants as many potions as he can to noted vials".
                any = true; consumed.addAll(in);
                split(to, total, to.cap(), true, produced);
            }
        }
        if (!any) return NOTHING;
        if (flasksUsed > 0) {
            int plain = Math.min(unnotedFlasks, flasksUsed);
            if (plain > 0) consumed.add(new Item(POTION_FLASK, plain));
            if (flasksUsed > plain) consumed.add(new Item(POTION_FLASK + 1, flasksUsed - plain)); // noted potion flasks (23192)
        }
        for(Map.Entry<Integer,Integer> empty:vialsBack.entrySet())if(empty.getKey()>0&&empty.getValue()>0)produced.add(new Item(empty.getKey(),empty.getValue()));
        return exchange(p, consumed, produced) ? OK : SPACE;
    }

    private static boolean exchange(Player p, List<Item> consumed, List<Item> produced) {
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return false;
        // Destroy only newly emptied ordinary vials; containers consumed for splitting are still charged.
        produced.removeIf(item->Native950DropSocialSettings.discard(p,41565,item.getId()));
        // Stack duplicates so the staged exchange sees each id once.
        return c.exchangeItems(merge(consumed), merge(produced));
    }
    private static Item[] merge(List<Item> items) {
        Map<Integer, Integer> totals = new LinkedHashMap<Integer, Integer>();
        for (Item i : items) { Integer was = totals.get(i.getId()); totals.put(i.getId(), (was == null ? 0 : was) + i.getAmount()); }
        Item[] out = new Item[totals.size()]; int n = 0;
        for (Map.Entry<Integer, Integer> e : totals.entrySet()) out[n++] = new Item(e.getKey(), e.getValue());
        return out;
    }
}
