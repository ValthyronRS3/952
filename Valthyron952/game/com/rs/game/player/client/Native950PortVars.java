package com.rs.game.player.client;

import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950PortData.Voyage;
import com.rs.game.player.client.Native950PortState.Member;
import com.rs.game.player.client.Native950PortState.Ship;
import java.util.Map;
import java.util.TreeMap;

/**
 * Projects {@link Native950PortState} onto the client variables the 950 port interfaces read (decoded from the
 * client scripts of interfaces 905, 950, 916, 1276, 1373, 1379 and 944; script ids in each constant's comment).
 * The server owns every one of these values - no client script writes them - so the projection recomputes whole
 * varps from the model and sends only those that changed ({@code VarsManager.sendVar} skips unchanged values).
 *
 * <p>Layout (varbit -> meaning, decoding script):
 * <ul>
 *   <li>varps 3441..3447, 4038, 4039: chimes, bamboo, gunpowder, slate, cherrywood, jade, steel, terracotta, azure (7331).</li>
 *   <li>17415..17419, 21334, 21335: ancient bones, plate, spices, lacquer, chi, pearls, koi scales (7331).</li>
 *   <li>17458: distance travelled (7337, 7359); 17495: tutorial stage, 63 = done (7325, 4186); 17457 first ship.</li>
 *   <li>17115..17117 standard voyage slots, 17118..17120 special slots (1708/1711); 17121 voyage rerolls left;
 *       varp 3415 special voyage count, 3416 more-special flag; 17129 tab, 17130 selected slot, 17132 selected ship.</li>
 *   <li>Ship k (1..4): 17071/17082/17093/17104 voyage (or dry dock 32722..32724), 17072/17083/17094/17105 returned,
 *       17081/17092/17103/17114 timer slot 1..8 (2059, 7329); timer slot t: 16962,16966,... = return minute - 22,000,000
 *       (7632); effects 17073..17079 per ship (+10% steps x10 for speed/morale/combat/seafaring, lifeboat, spectacles,
 *       fortune; 2025); varp 3404: 30 "assigned" bits, one per roster slot (7295, 7298).</li>
 *   <li>17126..17128: bar percentages; varps 3408..3410 voyage adversity, 3411..3413 ship stats (2022).</li>
 *   <li>Effect stores 17424..17430; reroll stores 17420 crew, 17421 voyage, 17422 captain, 17423 adventurer (1709, 2025).</li>
 *   <li>Buildings: 26825 bar, 17398 office, 17399 workshop, 26830 lodgings, 26828 shipwright, 26829 warehouse,
 *       17405..17408 totems, 21336..21338 icons, 17401 portal (7337, 4186); 17436 bar scenery (object 81216).</li>
 *   <li>Parts: varp 3378 hulls, 3379 deck items, 17033 rudders, 17034 rams unlocked; ship parts 17035 hull, 17036
 *       rudder, 17037 deck 1, 17038 deck 2, 17039 ram (ship 1; +8 per ship: 17043.., 17051.., 17059..) (7249, 1161).</li>
 *   <li>Scroll pieces 17465.. (enum 603 rows, 7372); crew rerolls 17461 (7298).</li>
 *   <li>Adventurers met (story stage > 0): 16995, 16999, 17003, 17008, 17012, 17016, 21307, 21311, 21315, 26836, 26840, 26844 (7337).</li>
 *   <li>Captains 1..5 and the captain for hire: varps 3427..3432 (look, gender, names; 7304/7308/7318);
 *       captain traits: varps 3421..3426 (4 x 8 bits, 1121/7318).</li>
 * </ul>
 */
public final class Native950PortVars {
    private Native950PortVars() { }

    static final int[] RESOURCE_VARPS = {0, 3441, 3442, 3443, 3444, 3445, 3446, 3447, 4038, 4039};
    static final int[] GOODS_VARBITS = {0, 17415, 17416, 17417, 17418, 17419, 21334, 21335};
    static final int DISTANCE = 17458, TUTORIAL = 17495, FIRST_SHIP = 17457;
    static final int[] STANDARD = {17115, 17116, 17117}, SPECIAL = {17118, 17119, 17120};
    static final int REROLLS = 17121, TAB = 17129, SELECTED_VOYAGE = 17130, SPECIAL_PAGE = 17131, SELECTED_SHIP = 17132;
    static final int SPECIAL_COUNT_VARP = 3415, SPECIAL_MORE_VARP = 3416;
    static final int[] SHIP_VOYAGE = {17071, 17082, 17093, 17104}, SHIP_RETURNED = {17072, 17083, 17094, 17105},
            SHIP_TIMER = {17081, 17092, 17103, 17114};
    static final int[] TIMERS = {0, 16962, 16966, 16970, 16974, 16978, 16982, 16986, 16990};
    static final int TIMER_EPOCH_MINUTES = 22_000_000;
    static final int[][] SHIP_EFFECTS = {{17073, 17074, 17075, 17076, 17077, 17078, 17079}, {17084, 17085, 17086, 17087, 17088, 17089, 17090},
            {17095, 17096, 17097, 17098, 17099, 17100, 17101}, {17106, 17107, 17108, 17109, 17110, 17111, 17112}};
    static final int ASSIGNED_VARP = 3404;
    static final int[] BARS = {17126, 17127, 17128};
    static final int[] ADVERSITY_VARPS = {3408, 3409, 3410}, SHIP_STAT_VARPS = {3411, 3412, 3413};
    static final int[] EFFECT_STORES = {17424, 17425, 17426, 17427, 17428, 17429, 17430};
    static final int CREW_REROLL_ITEMS = 17420, VOYAGE_REROLL_ITEMS = 17421, CAPTAIN_REROLL_ITEMS = 17422, ADVENTURER_REROLL_ITEMS = 17423;
    static final int CREW_REROLLS = 17461, FOCUS_REGION = 17496, FOCUS_SCROLL = 17497, HIDE_OBSOLETE = 23248;
    /** Building varbits by Native950PortState building slot (B_BAR .. B_PORTAL). */
    static final int[] BUILDING_VARBITS = {26825, 17398, 17399, 26830, 26828, 26829, 17405, 17406, 17407, 17408, 21336, 21337, 21338, 17401};
    static final int BAR_SCENERY = 17436;
    /** Ship names (enums 1014 prefix, 1015 first part, 1018 second part; script 2020/7386). */
    static final int[][] SHIP_NAMES = {{17040, 17041, 17042}, {17048, 17049, 17050}, {17056, 17057, 17058}, {17064, 17065, 17066}};
    static final int HULLS_VARP = 3378, DECKS_VARP = 3379, RUDDERS = 17033, RAMS = 17034;
    /** Per ship: hull, deck 1, deck 2, rudder, ram varbits (index = hotspot). */
    static final int[][] SHIP_PARTS = {{0, 17035, 17037, 17038, 17036, 17039}, {0, 17043, 17045, 17046, 17044, 17047},
            {0, 17051, 17053, 17054, 17052, 17055}, {0, 17059, 17061, 17062, 17060, 17063}};
    /** Scroll piece varbits by enum 603 row. */
    static final int[] SCROLL_VARBITS = new int[35];
    static {
        for (int i = 1; i <= 10; i++) SCROLL_VARBITS[i] = 17464 + i;
        SCROLL_VARBITS[12] = 17478; SCROLL_VARBITS[13] = 17479; SCROLL_VARBITS[14] = 17480; SCROLL_VARBITS[15] = 17481;
        SCROLL_VARBITS[18] = 17484; SCROLL_VARBITS[19] = 17485; SCROLL_VARBITS[20] = 17486;
        SCROLL_VARBITS[23] = 17490; SCROLL_VARBITS[24] = 17491; SCROLL_VARBITS[25] = 17492;
        SCROLL_VARBITS[28] = 21319; SCROLL_VARBITS[29] = 21320; SCROLL_VARBITS[30] = 21321;
        SCROLL_VARBITS[31] = 26782; SCROLL_VARBITS[32] = 26783; SCROLL_VARBITS[33] = 26784; SCROLL_VARBITS[34] = 26785;
    }
    static final int[] ADVENTURER_MET = {0, 16995, 16999, 17003, 17008, 17012, 17016, 21307, 21311, 21315, 26836, 26840, 26844};
    static final int[] CAPTAIN_VARPS = {0, 3427, 3428, 3429, 3430, 3431, 3432};
    static final int[] CAPTAIN_TRAIT_VARPS = {0, 3421, 3422, 3423, 3424, 3425, 3426};
    // Captain identity bits inside varps 3427..3432 (7304/7308/7318): look A 0-3, look B 4-7, look C 8-9, gender 10,
    // head 11-15 and 16-19 (2269), first name 21-25, surname 26-30.

    /** The interface selections the projection also reads (kept by Native950PortUi). */
    public static final class Selection {
        public int tab, voyageSlot, ship = 1, specialPage;
        /** Shipyard: ship 1..4 (varp 3390), selected part (3391), hotspot 1..5 (3392), selected seat / roster slot (3393). */
        public int yardShip = 1, part = -1, hotspot, seat = -1;
        /** Crew roster: selected roster slot (17147), selected hire slot (varp 3420). */
        public int crewSlot = -1, hireSlot = -1;
        /** Buildings interface option (17432). */
        public int buildingOption;
        /** Results being shown in the shipyard: ship 0..3, its voyage, varc 2611 mode (1 success, 2 failure). */
        public int resultShip = -1, resultVoyage, resultMode;
    }
    static final int YARD_SHIP_VARP = 3390, YARD_PART_VARP = 3391, YARD_HOTSPOT_VARP = 3392, YARD_SEAT_VARP = 3393;
    static final int CREW_SLOT = 17147, HIRE_SLOT_VARP = 3420, BUILDING_OPTION = 17432;

    /** Every port varp value for this state; varbits are folded into their base varps. */
    public static Map<Integer, Integer> varps(Native950PortState s, Selection sel, long nowMillis) {
        Map<Integer, Integer> v = new TreeMap<>();
        for (int i = 1; i <= 9; i++) v.put(RESOURCE_VARPS[i], (int) Math.min(Integer.MAX_VALUE, s.resources[i]));
        for (int i = 1; i <= 7; i++) bit(v, GOODS_VARBITS[i], s.goods[i]);
        bit(v, DISTANCE, (int) Math.min(0x3ffffff, s.distance));
        bit(v, TUTORIAL, s.tutorial); bit(v, FIRST_SHIP, Native950Port.portScore(s) > 0 ? 1 : 0);
        for (int i = 0; i < 3; i++) bit(v, STANDARD[i], s.standard[i]);
        int specials = 0; for (int x : s.special) if (x != 0) specials++;
        int page = sel == null ? 0 : Math.max(0, Math.min(1, sel.specialPage));
        for (int i = 0; i < 3; i++) bit(v, SPECIAL[i], s.special[page * 3 + i]);
        v.put(SPECIAL_COUNT_VARP, specials); v.put(SPECIAL_MORE_VARP, specials > 3 ? 1 : 0);
        bit(v, SPECIAL_PAGE, page);
        bit(v, REROLLS, Math.min(127, s.voyageRerolls));
        if (sel != null) {
            bit(v, TAB, sel.tab); bit(v, SELECTED_VOYAGE, sel.voyageSlot); bit(v, SELECTED_SHIP, sel.ship);
            v.put(YARD_SHIP_VARP, sel.yardShip); v.put(YARD_PART_VARP, sel.part); v.put(YARD_HOTSPOT_VARP, sel.hotspot); v.put(YARD_SEAT_VARP, sel.seat);
            bit(v, CREW_SLOT, sel.crewSlot < 0 ? 0 : sel.crewSlot); v.put(HIRE_SLOT_VARP, sel.hireSlot);
            bit(v, BUILDING_OPTION, Math.max(0, sel.buildingOption));
        }
        int assigned = 0;
        for (int i = 0; i < Native950PortState.ROSTER; i++) if (s.roster[i].item != 0 && s.roster[i].assigned) assigned |= 1 << i;
        v.put(ASSIGNED_VARP, assigned);
        for (int k = 0; k < Native950PortState.SHIPS; k++) {
            Ship sh = s.ships[k];
            bit(v, SHIP_VOYAGE[k], 0); bit(v, SHIP_RETURNED[k], 0); bit(v, SHIP_TIMER[k], 0); bit(v, TIMERS[k + 1], 0);
            if (sel != null && sel.resultShip == k) bit(v, SHIP_VOYAGE[k], sel.resultVoyage); // results on show (6184)
            else if (sh.drydock != 0) { bit(v, SHIP_VOYAGE[k], sh.drydock); bit(v, SHIP_TIMER[k], k + 1); timer(v, k + 1, sh.drydockUntil); }
            else if (sh.atSea()) {
                bit(v, SHIP_VOYAGE[k], sh.voyage);
                if (sh.returned) bit(v, SHIP_RETURNED[k], 1);
                else { bit(v, SHIP_TIMER[k], k + 1); timer(v, k + 1, sh.returns); }
            }
            int[] e = SHIP_EFFECTS[k];
            for (int i = 0; i < 4; i++) bit(v, e[i], Math.min(127, sh.boost[i] * 10));
            bit(v, e[4], sh.lifeboat ? 1 : 0);
            bit(v, e[5], (sh.pending & Native950PortState.E_SPECTACLES) != 0 ? 1 : 0);
            bit(v, e[6], (sh.pending & Native950PortState.E_FORTUNE) != 0 ? 1 : 0);
            for (int h = 1; h <= 5; h++) bit(v, SHIP_PARTS[k][h], sh.parts[h]);
            bit(v, SHIP_NAMES[k][0], sh.namePrefix); bit(v, SHIP_NAMES[k][1], sh.name1); bit(v, SHIP_NAMES[k][2], sh.name2);
        }
        for (int i = 0; i < 7; i++) bit(v, EFFECT_STORES[i], s.effectStore[i]);
        bit(v, CREW_REROLL_ITEMS, s.crewRerollItems); bit(v, VOYAGE_REROLL_ITEMS, s.voyageRerollItems);
        bit(v, CAPTAIN_REROLL_ITEMS, s.captainRerollItems); bit(v, ADVENTURER_REROLL_ITEMS, s.adventurerRerollItems);
        bit(v, CREW_REROLLS, Math.min(15, s.crewRerolls));
        bit(v, FOCUS_REGION, Native950Port.focusRegion(s)); bit(v, FOCUS_SCROLL, s.focusScroll);
        bit(v, HIDE_OBSOLETE, s.hideObsolete ? 1 : 0); // pass 2: shipyard toggle 916:35 (script 10208)
        // HUD visitors (7333): black market 17462 resource / 17463 units; the Trader 21322 good (11..17) / 21323 stock / 21324 resource.
        bit(v, 17462, s.blackStock > 0 ? s.blackResource : 0); bit(v, 17463, Math.min(16383, s.blackStock));
        bit(v, 21322, s.traderStock > 0 ? 10 + s.traderGood : 0); bit(v, 21323, Math.min(8191, s.traderStock)); bit(v, 21324, s.traderStock > 0 ? s.traderResource : 0);
        for (int b = 0; b < BUILDING_VARBITS.length; b++) bit(v, BUILDING_VARBITS[b], s.buildings[b]);
        // Pass 2 fix: 17436 is the random event being played (client script 3006: 1 Felix, 2 Surula, 3 Umi); at 2 the bar
        // counter multiloc 81216 becomes 81218 "Bar" [Get beer]. Pass 1 wrote the bar's upgrade level here, so a renovated
        // bar served beer to everyone.
        bit(v, BAR_SCENERY, s.activeEvent);
        for (int i = 0; i < 3; i++) bit(v, 26779 + i, (s.eventHelpHidden >> i) & 1); // the event help panel's "Never show" toggles
        v.put(HULLS_VARP, s.unlocked[1]); v.put(DECKS_VARP, s.unlocked[2]);
        bit(v, RUDDERS, s.unlocked[4] & 0xffff); bit(v, RAMS, s.unlocked[5] & 0xffff);
        for (int i = 1; i < SCROLL_VARBITS.length; i++) if (SCROLL_VARBITS[i] != 0) bit(v, SCROLL_VARBITS[i], Math.min(4, s.scrollPieces[i]));
        // Adventurer state (7334/7337): 0 unknown, 1 met, 2 visiting the bar, 3 under way on a voyage.
        java.util.Set<Integer> atSea = new java.util.HashSet<>();
        for (Ship sh : s.ships) { Voyage vo = Native950PortData.voyage(sh.voyage); if (vo != null && sh.atSea()) for (int a : vo.adventurers) if (a > 0) atSea.add(a); }
        for (int a = 1; a <= 12; a++) {
            int state = (s.metAdventurers & 1 << a) != 0 ? 1 : 0;
            if (s.visitors[0] == a || s.visitors[1] == a) state = 2;
            if (atSea.contains(a)) state = 3;
            bit(v, ADVENTURER_MET[a], state);
        }
        for (int c = 1; c <= 6; c++) {
            Native950PortState.Captain id = s.captains[c];
            int word = (id.lookA & 15) | (id.lookB & 15) << 4 | (id.lookC & 3) << 8 | (id.female ? 1 : 0) << 10
                    | (id.headA & 31) << 11 | (id.headB & 15) << 16 | (id.first & 31) << 21 | (id.last & 31) << 26;
            v.put(CAPTAIN_VARPS[c], id.used() ? word : 0);
            v.put(CAPTAIN_TRAIT_VARPS[c], (id.traits[0] & 0xff) | (id.traits[1] & 0xff) << 8 | (id.traits[2] & 0xff) << 16 | (id.traits[3] & 0xff) << 24);
        }
        if (sel != null) adversity(v, s, sel);
        return v;
    }

    /** Adversity panel (2022): the selected voyage's adversity, the selected ship's stats and the three bars. */
    static void adversity(Map<Integer, Integer> v, Native950PortState s, Selection sel) {
        Voyage voyage = sel.voyageSlot >= 1 && sel.voyageSlot <= 3 ? Native950Port.slotVoyage(s, sel.tab == 1, (sel.tab == 1 ? sel.specialPage * 3 : 0) + sel.voyageSlot - 1) : null;
        int ship = sel.ship - 1;
        boolean haveShip = ship >= 0 && ship < s.officeShips() && Native950Port.captainOf(s, ship) != null;
        for (int i = 0; i < 3; i++) {
            v.put(ADVERSITY_VARPS[i], voyage == null ? 0 : voyage.adversity(i));
            int stat = haveShip ? Native950Port.shipStat(s, ship, i, s.ships[ship].effectMask()) : 0;
            v.put(SHIP_STAT_VARPS[i], stat);
            bit(v, BARS[i], voyage == null || !haveShip ? 0 : Native950Port.barChance(stat, voyage.adversity(i)));
        }
    }

    static void timer(Map<Integer, Integer> v, int slot, long millis) {
        long minute = Math.max(0, millis / Native950Port.MINUTE - TIMER_EPOCH_MINUTES);
        bit(v, TIMERS[slot], (int) Math.min(0x7fffff, minute));
    }

    /** Folds a varbit into its base varp inside {@code v}. */
    static void bit(Map<Integer, Integer> v, int varbit, int value) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(varbit);
        if (d == null || d.baseVar < 0) return;
        int width = d.endBit - d.startBit + 1;
        long mask = width >= 32 ? 0xffffffffL : (1L << width) - 1;
        int cur = v.containsKey(d.baseVar) ? v.get(d.baseVar) : 0;
        long field = (value & mask) << d.startBit;
        int next = (int) ((cur & ~(mask << d.startBit)) | field);
        v.put(d.baseVar, next);
    }
    static int read(Map<Integer, Integer> v, int varbit) {
        VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(varbit);
        int width = d.endBit - d.startBit + 1;
        long mask = width >= 32 ? 0xffffffffL : (1L << width) - 1;
        Integer cur = v.get(d.baseVar);
        return cur == null ? 0 : (int) ((cur >>> d.startBit) & mask);
    }

    /** Sends every port varp that changed. */
    public static void sync(Player p, Selection sel) {
        Native950PortState s = Native950Port.port(p);
        for (Map.Entry<Integer, Integer> e : varps(s, sel, Native950Port.now()).entrySet()) send(p, e.getKey(), e.getValue());
        // Optional storage can refuse a save. Achievement inputs must then remain at the saved checkpoint,
        // even though the screen above reads a mutable port whose attempted action was not persisted.
        Native950AchievementPortProgress.publish(p);
    }
    /**
     * One port varp straight to the 950 wire (BIG8 pass 2 fix). Pass 1 sent these through {@code VarsManager.sendVar},
     * whose native sink resolves ids through the router's ALLOW_LIST binding table ({@code ui-bindings-950.json}) -
     * which declares none of the port variables, so every one was a counted drop ("Dropped sendConfig(3439, ...): id is
     * not bound") and the live client never saw the port's resources, voyages or ships. The ids here are the 950
     * client's own (decoded from its scripts), so they are written with the verified varp writers directly, as the
     * other native screens do; the server copy in VarsManager is kept for reads and change detection.
     */
    public static void send(Player p, int varp, int value) {
        if (p == null) return;
        if (p.getVarsManager().getValue(varp) == value && published(p, varp)) return;
        p.getVarsManager().setVar(varp, value);
        markPublished(p, varp);
        if (p.getRealChannel() != null)
            p.getRealChannel().write(value >= -128 && value <= 127 ? com.rs.network.protocol.modern950.Native950Packets.varpSmall(varp, value)
                    : com.rs.network.protocol.modern950.Native950Packets.varp(varp, value));
    }
    private static final Object SENT = new Object();
    @SuppressWarnings("unchecked")
    static java.util.Set<Integer> sent(Player p) {
        Object o = p.getTemporaryAttributtes().get(SENT);
        if (o instanceof java.util.Set) return (java.util.Set<Integer>) o;
        java.util.Set<Integer> set = new java.util.HashSet<>(); p.getTemporaryAttributtes().put(SENT, set); return set;
    }
    static boolean published(Player p, int varp) { return sent(p).contains(varp); }
    static void markPublished(Player p, int varp) { sent(p).add(varp); }

    /** Client-variable word for a roster slot (varcs 2655..2684, script 7319). */
    public static int crewWord(Member m) { return m.item == 0 ? 0 : m.word; }
}
