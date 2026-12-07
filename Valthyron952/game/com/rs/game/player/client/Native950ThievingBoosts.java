package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Equipment;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntUnaryOperator;

/**
 * Thieving modifiers from the current RS3 wiki ("Thieving" #Useful items, #Boost types and stacking, #Stunning,
 * #Camouflage outfits and the item pages; fetched 26 Sep 2026 into temp/thieving/wiki):
 *
 * <ul>
 *   <li>Global boosts, every Thieving action: Ring of Vitur +5%, Magpie familiar +3%.</li>
 *   <li>Pickpocketing only: gloves of silence or exoskeleton bracers +5% (one or the other).</li>
 *   <li>Stun dodges, rolled in the wiki's table order after a failed pickpocket: 4+ Trahaearn exoskeleton pieces
 *       (0-99, &lt;10), full master camouflage (0-92, &lt;7), a full Desert/Keldagrim/Prifddinas camouflage outfit
 *       (0-94, &lt;5), featherfingered necklace (0-99, &le;9, one of its 10 charges; not on Zanaris fairies), shock
 *       absorber (0-99, &le;9, one absorber used). After Plague's End, a full camouflage set also rolls
 *       its inherited exoskeleton dodge before its own roll (&lt;10 of93 for master, &lt;10 of95 for a base set).</li>
 *   <li>Camouflage outfits: 5% (master 7%) "chance to double pickpocket (gives additional loot but no additional
 *       experience)".</li>
 *   <li>Black ibis outfit: 1% Thieving experience per piece, 5% for all four. The camouflage outfits' "if owned
 *       and worn once" inheritance uses the persisted record of actual base-outfit wear.</li>
 * </ul>
 * Every item id is checked against its 950 cache name before it counts.
 */
public final class Native950ThievingBoosts {
    private Native950ThievingBoosts() { }

    static final int RING_OF_VITUR = 59954, GLOVES_OF_SILENCE = 10075, MAGPIE = 6824;
    static final int FEATHERFINGERED_NEW = 39358, FEATHERFINGERED = 39360, FEATHERFINGERED_CHARGES = 10, SHOCK_ABSORBER = 42615;
    /** Exoskeleton headband, torso, legs, bracers - each has an inventory and a worn id (wiki "Exoskeleton headband"). */
    static final int[][] EXOSKELETON = {{31814, 31815}, {31816, 31817}, {31818, 31819}, {31820, 31821}};
    static final String[] EXOSKELETON_NAME = {"Exoskeleton headband", "Exoskeleton torso", "Exoskeleton legs", "Exoskeleton bracers"};
    /** head, body, legs, hands, feet for Keldagrim, Prifddinas, Desert, master. */
    static final int[][] CAMOUFLAGE = {{37343, 37344, 37345, 37346, 37347}, {37348, 37349, 37350, 37351, 37352},
            {37353, 37354, 37355, 37356, 37357}, {37358, 37359, 37360, 37361, 37362}};
    static final String[] CAMOUFLAGE_NAME = {"Keldagrim", "Prifddinas", "Desert", "Master"};
    static final String[] CAMOUFLAGE_PART = {"head", "body", "legs", "hands", "feet"};
    /** Black ibis mask, body, legs, boots (two id sets). */
    static final int[][] BLACK_IBIS = {{21482, 21534}, {21480, 21532}, {21481, 21533}, {21483, 21535}};
    static final String[] BLACK_IBIS_NAME = {"Black ibis mask", "Black ibis body", "Black ibis legs", "Black ibis boots"};

    private static final Map<Integer, String> NAMES = new HashMap<>();
    static {
        NAMES.put(RING_OF_VITUR, "Ring of Vitur"); NAMES.put(GLOVES_OF_SILENCE, "Gloves of silence");
        NAMES.put(FEATHERFINGERED_NEW, "Featherfingered necklace (new)"); NAMES.put(FEATHERFINGERED, "Featherfingered necklace");
        NAMES.put(SHOCK_ABSORBER, "Shock absorber");
        for (int i = 0; i < 4; i++) for (int id : EXOSKELETON[i]) NAMES.put(id, EXOSKELETON_NAME[i]);
        for (int v = 0; v < 4; v++) for (int p = 0; p < 5; p++) NAMES.put(CAMOUFLAGE[v][p], CAMOUFLAGE_NAME[v] + " camouflage " + CAMOUFLAGE_PART[p]);
        for (int i = 0; i < 4; i++) for (int id : BLACK_IBIS[i]) NAMES.put(id, BLACK_IBIS_NAME[i]);
    }
    private static final Map<Integer, Boolean> CHECKED = new HashMap<>();

    static synchronized boolean named(int id) {
        Boolean known = CHECKED.get(id);
        if (known != null) return known;
        boolean ok = false;
        try {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            ok = d != null && NAMES.get(id) != null && NAMES.get(id).equals(d.getName());
        } catch (RuntimeException unavailable) { ok = false; }
        CHECKED.put(id, ok);
        return ok;
    }

    static java.util.List<Integer> drifted() {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int id : new java.util.TreeSet<>(NAMES.keySet())) if (!named(id)) out.add(id);
        return out;
    }

    static boolean wearing(Player p, int... ids) {
        if (p == null || p.getEquipment() == null) return false;
        for (Item item : p.getEquipment().getItems().getItems())
            if (item != null) for (int id : ids) if (item.getId() == id && named(id)) return true;
        return false;
    }

    static boolean magpie(Player p) {
        NPC npc = Native950Familiars.activeNpc(p);
        return npc != null && !npc.hasFinished() && npc.getId() == MAGPIE;
    }

    /** Percent added to every Thieving action: Ring of Vitur 5, Magpie familiar 3. */
    public static double globalBonus(Player p) {
        return (wearing(p, RING_OF_VITUR) ? 5.0 : 0.0) + (magpie(p) ? 3.0 : 0.0) + Native950SafecrackingShop.successBonus(p);
    }

    /** Paired quest204/definition222 uses varbit23198 completion400. Full camouflage inherits without owned exoskeleton. */
    static boolean inheritsExoskeleton(Player p) { return camouflageSet(p)>0 && Native950QuestRegistry.status(p,204)==2; }

    /** Pickpocketing only: gloves, level75 bracers or quest-earned camouflage, one shared +5% bonus. */
    public static double pickpocketBonus(Player p) {
        return Native950ThievingGloves.effective(p) || inheritsExoskeleton(p)
                || wearing(p, EXOSKELETON[3]) && p.getSkills().getLevelForXp(Skills.HUNTER)>=75
                    && p.getSkills().getLevelForXp(Skills.THIEVING)>=75 ? 5.0 : 0.0;
    }

    static int exoskeletonPieces(Player p) {
        int n = 0;
        for (int[] part : EXOSKELETON) if (wearing(p, part)) n++;
        return n;
    }

    /** 0 none, 1 a full Keldagrim, Prifddinas or Desert outfit (one outfit, all five pieces), 2 full master camouflage. */
    static int camouflageSet(Player p) {
        for (int v = 3; v >= 0; v--) {
            boolean all = true;
            for (int part = 0; part < 5 && all; part++) all = wearing(p, CAMOUFLAGE[v][part]) || (v < 3 && wearing(p, CAMOUFLAGE[3][part]));
            if (all) return v == 3 ? 2 : 1;
        }
        return 0;
    }

    /** Camouflage outfit "chance to double pickpocket": 5, master 7. */
    public static int doublePickpocketPercent(Player p) {
        int set = camouflageSet(p);
        return set == 2 ? 7 : set == 1 ? 5 : 0;
    }

    /**
     * The wiki's stun-dodge steps in order; each rolls only when its source is worn or carried. Returns the source
     * that saved the player, or null. A featherfingered necklace charge or a shock absorber is spent when it
     * is the one that saves the player.
     */
    public static String dodgeStun(Player p, IntUnaryOperator rolls, boolean zanarisFairy) {
        if (p == null) return null;
        if (exoskeletonPieces(p) >= 4 && rolls.applyAsInt(100) < 10) return "exoskeleton";
        int camo = camouflageSet(p);
        if (camo > 0 && Native950QuestRegistry.status(p,204)==2 && rolls.applyAsInt(camo==2?93:95)<10) return "exoskeleton";
        if (camo == 2 && rolls.applyAsInt(93) < 7) return "camouflage";
        if (camo == 1 && rolls.applyAsInt(95) < 5) return "camouflage";
        if (!zanarisFairy && wearing(p, FEATHERFINGERED_NEW, FEATHERFINGERED) && rolls.applyAsInt(100) <= 9) {
            spendNecklaceCharge(p);
            return "necklace";
        }
        if (p.getInventory() != null && p.getInventory().containsItem(SHOCK_ABSORBER, 1) && named(SHOCK_ABSORBER)
                && rolls.applyAsInt(100) <= 9) {
            p.getInventory().deleteItem(SHOCK_ABSORBER, 1);
            return "shock absorber";
        }
        return null;
    }

    /** Charges left on the worn necklace: a "(new)" necklace has all 10; a used one records what is left. */
    static int necklaceCharges(Item necklace) {
        if (necklace == null) return 0;
        if (necklace.getId() == FEATHERFINGERED_NEW) return FEATHERFINGERED_CHARGES;
        int left = necklace.getCharges();
        return left <= 0 || left > FEATHERFINGERED_CHARGES ? FEATHERFINGERED_CHARGES : left;
    }

    static void spendNecklaceCharge(Player p) {
        Item worn = p.getEquipment().getItem(Equipment.SLOT_AMULET);
        if (worn == null || (worn.getId() != FEATHERFINGERED_NEW && worn.getId() != FEATHERFINGERED)) return;
        int left = necklaceCharges(worn) - 1;
        if (left <= 0) {
            p.getEquipment().getItems().set(Equipment.SLOT_AMULET, null);
            p.sendMessage("Your featherfingered necklace crumbles to dust.");
        } else {
            Item used = new Item(FEATHERFINGERED, 1);
            used.setCharges(left);
            used.generateUUID();
            p.getEquipment().getItems().set(Equipment.SLOT_AMULET, used);
        }
        p.getEquipment().refresh(Equipment.SLOT_AMULET);
        if (p.getAppearence() != null) p.getAppearence().generateAppearenceData();
    }

    /** Black ibis outfit experience in whole percent (0-5). */
    public static int experiencePercent(Player p) {
        Native950SkillingOutfitHistory.recordWorn(p);
        boolean inherit = camouflageSet(p) > 0, exoskeleton = exoskeletonPieces(p)>=4;
        int pieces = 0;
        for (int[] part : BLACK_IBIS) if (wearing(p, part) || (inherit && Native950SkillingOutfitHistory.wasWorn(p, part[0]))
                || (exoskeleton && Native950SkillingOutfitHistory.wasOwned(p, part[0]))) pieces++;
        return pieces + (pieces == 4 ? 1 : 0);
    }

    public static double experience(Player p, double base) { return base * (1.0 + experiencePercent(p) / 100.0); }

    /** Thieving cape perk: "automatically notes all Thieving loot from pickpocketing". Items with no noted form stay as they are. */
    public static Item[] noteForCape(Player p, Item[] loot) {
        if (loot == null || !Native950SkillcapePerks.thieving(p)) return loot;
        Item[] out = new Item[loot.length];
        for (int i = 0; i < loot.length; i++) {
            Item it = loot[i];
            out[i] = it;
            if (it == null) continue;
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(it.getId());
            if (d == null || d.isNoted() || d.isStackable()) continue;
            int note = d.getCertId();
            ItemDefinitions n = note > 0 ? ItemDefinitions.getItemDefinitions(note) : null;
            if (n != null && n.isNoted() && n.getCertId() == it.getId()) out[i] = new Item(note, it.getAmount());
        }
        return out;
    }
}
