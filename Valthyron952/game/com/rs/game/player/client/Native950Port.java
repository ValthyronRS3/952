package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950PortData.Crew;
import com.rs.game.player.client.Native950PortData.Part;
import com.rs.game.player.client.Native950PortData.Trait;
import com.rs.game.player.client.Native950PortData.Voyage;
import com.rs.game.player.client.Native950PortState.Captain;
import com.rs.game.player.client.Native950PortState.Member;
import com.rs.game.player.client.Native950PortState.Ship;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.LongSupplier;

/**
 * Player-owned port rules (RS3 wiki "Player-owned port", "Player-owned port/Standard voyages", "/Special voyages",
 * "/Captains and crew", "/Ship parts", "/Buildings", "Port resources", fetched 27 Sep 2026). Everything here works on
 * {@link Native950PortState}; the interfaces ({@link Native950PortUi}) and the varbit projection
 * ({@link Native950PortVars}) only read it.
 *
 * <p>Wiki rules implemented exactly: voyage time (effective speed clamped to 0.75..1.25 x the voyage speed,
 * max(15, floor(floor(speed x distance / effective) / 10)) minutes), success = the least filled of the three
 * adversity bars, rewards and adversity from the cache voyage structs, the region distance table, full distance only
 * for the most recently unlocked region (half the standard distance otherwise), 15 voyage and 15 crew rerolls a day
 * with open slots filled at reset, office ships (1 + upgrades, max 4), daily office salary (20/50/150 chimes), chime
 * soft cap 200,000 at reset, resource hard cap 999,999 and trade good cap 250, warehouse/cherry tree/merchant reward
 * boosts, shipwright stat boosts, level boost +10% of base per crew level (client script 7304), personal bonus x10
 * (crew) / x20 (captains), the failure outcomes and their repair costs / dry dock hours, the trait effects
 * (loyal/mutinous/tough as nails/feeble/opportunist/pilferer/fast learner/slow-witted/solidarity/merchant/staunch/
 * resurrects), lifeboats, and the voyage effects (bag of winds +10% speed, ration pack/powder keg/bottled cry +10%,
 * spectacles +10% crew XP (pass 2: the wiki's measured value, not the in-game "+50%"), fortune of the sea +10%
 * rewards/penalties), crew experience per region and voyage kind (pass 2, wiki table; see {@link #crewExperience}).
 *
 * <p>APPROXIMATIONS (the wiki does not publish these numbers): each adversity bar fills as ship stat / adversity;
 * which failure outcome happens is weighted by how low the chance was (partial success more likely at high chances,
 * deaths more likely at low ones); the voyage mix is 80%
 * from the focused region (any length) and 20% standard-length voyages from other unlocked regions, with trade good
 * (5% + the jade statue totems) and trait (3%) voyages from the Hook on, island discovery (8%) and the rare kaseki/tsuba
 * finds (1%); personal bonuses roll 0-3 per stat; the tutorial is skipped - a new port starts in the tutorial's end state (refitted bar and office, the free parts, a free
 * captain and four free crew, the first 90-skill adventurer met). Special voyages: {@link Native950PortStories}.
 */
public final class Native950Port {
    private Native950Port() { }

    private static final Object KEY = new Object();
    public static final long DAY = 86_400_000L, MINUTE = 60_000L, HOUR = 60 * MINUTE;
    public static final int CHIME_SOFT_CAP = 200_000, RESOURCE_CAP = 999_999, GOODS_CAP = 250;
    public static final int DAILY_REROLLS = 15, MAX_CAPTAINS = 5, MAX_CREW = 25;

    /** Wall clock (UTC millis); tests swap it. */
    static LongSupplier clock = System::currentTimeMillis;
    static long now() { return clock.getAsLong(); }
    static Random random = new Random();

    // ------------------------------------------------------------------ persistence

    public static Native950PortState port(Player p) {
        Object o = p.getTemporaryAttributtes().get(KEY);
        if (o instanceof Native950PortState) return (Native950PortState) o;
        Native950PortState s = Native950PortState.decode(Native950FeatureState.stored(p).get(Native950PortState.TAG));
        if (s == null) s = fresh();
        p.getTemporaryAttributtes().put(KEY, s);
        return s;
    }
    /** The decoded port if this session already loaded it, else null (allocation-free; the NPC visibility hot path). */
    static Native950PortState cached(Player p) {
        Object o = p == null ? null : p.getTemporaryAttributtes().get(KEY);
        return o instanceof Native950PortState ? (Native950PortState) o : null;
    }
    public static boolean started(Player p) { return Native950FeatureState.stored(p).get(Native950PortState.TAG) != null || p.getTemporaryAttributtes().get(KEY) != null; }
    public static void save(Player p) {
        Native950PortState s = port(p);
        try { Native950FeatureState.put(p, Native950PortState.TAG, s.encode()); }
        catch (IllegalArgumentException full) { p.sendMessage("Your port could not be saved because optional character storage is full."); }
    }
    /** Forgets the decoded copy (tests reload from the saved bytes). */
    static void forget(Player p) { p.getTemporaryAttributtes().remove(KEY); }

    /** A new port as the tutorial finds it (pass 2; pass 1 started in the tutorial's end state): dilapidated buildings,
     *  one seaworthy ship with the free parts, a free captain and the four free crew aboard ("We only have one ship that's
     *  seaworthy, and barely any crew. John kept on one captain"). {@link Native950PortTutorial} plays the rest. */
    static Native950PortState fresh() {
        Native950PortState s = new Native950PortState();
        s.tutorial = 0;
        for (int h = 1; h <= 5; h++) if (h != 3) for (Part part : Native950PortData.parts(h)) if (part.cost1 == 0 && part.cost2 == 0) s.unlocked[h] |= 1 << part.index;
        // Free parts: Barnacled Hull, Weathered Rigging (deck 1), Small Crate of Food (deck 2), Barnacled Rudder, Weathered Ram.
        for (Ship ship : s.ships) { ship.parts[1] = 0; ship.parts[2] = 0; ship.parts[3] = 1; ship.parts[4] = 0; ship.parts[5] = 0; }
        List<Crew> captains = Native950PortData.captainTypes();
        int captainItem = captains.get(random.nextInt(4)).item; // the four free lowest-quality captains
        seatCaptain(s, 0, captainItem, randomCaptain(1), 0);
        int[] free = {26199, 26200, 26201, 26199 + random.nextInt(3)};
        for (int i = 0; i < free.length; i++) { Member m = s.roster[1 + i]; m.item = free[i]; m.word = rollBonus(false); m.assigned = true; }
        return s;
    }

    // ------------------------------------------------------------------ daily reset

    static long day(long millis) { return Math.floorDiv(millis, DAY); }

    /** Applies the 00:00 UTC reset on the first access after it (wiki "Rerolls and reset"). */
    public static boolean reset(Player p) {
        Native950PortState s = port(p);
        long today = day(now());
        if (s.lastResetDay == today) return false;
        boolean first = s.lastResetDay < 0;
        s.lastResetDay = today;
        // Pass 2: no daily voyages, crew or visitors while the tutorial runs ("From this point the Navigator will find 15
        // voyage prospects and 15 recruitable crew for you daily" - the tutorial's last lesson).
        if (!Native950PortTutorial.done(s)) { save(p); return true; }
        if (!first) {
            int office = s.buildings[Native950PortState.B_OFFICE];
            int salary = office == 1 ? 20 : office == 2 ? 50 : office >= 3 ? 150 : 0;
            if (salary > 0) addResource(s, 1, salary);
            if (s.resources[1] > CHIME_SOFT_CAP) s.resources[1] = CHIME_SOFT_CAP;
        }
        if (first && p != null && s.metAdventurers == 0) {
            // The tutorial introduces the first adventurer (wiki: their "Meet the ..." voyage is never offered).
            for (int a = 1; a <= 12 && s.metAdventurers == 0; a++)
                if (p.getSkills().getLevelForXp(Native950PortData.ADVENTURER_SKILL[a]) >= 90) { s.metAdventurers |= 1 << a; s.story[a] = 1; }
        }
        s.voyageRerolls = DAILY_REROLLS; s.crewRerolls = DAILY_REROLLS;
        s.barmaidTipTaken = false;
        for (int i = 0; i < Native950PortState.STANDARD; i++) if (s.standard[i] == 0 && s.voyageRerolls > 0) { s.voyageRerolls--; s.standard[i] = rollStandard(p, s); }
        for (int i = 0; i < 3; i++) if (s.hire[i] == 0 && s.crewRerolls > 0) { s.crewRerolls--; rollHire(s, i); }
        rollCaptainForHire(s);
        rollVisitors(p, s);
        Native950PortTraders.daily(s);
        if (s.enhancerCharges > 0 && p != null) Native950PortEvents.claimEnhancer(p); // pass 2: kept enhancer charges
        save(p);
        return true;
    }

    // ------------------------------------------------------------------ resources

    public static int unlockedRegion(Native950PortState s) { return Native950PortData.unlockedRegion(s.distance); }
    public static int focusRegion(Native950PortState s) { int u = unlockedRegion(s); return s.focusRegion >= 1 && s.focusRegion <= u ? s.focusRegion : u; }

    /** Resource 1 chimes .. 9 azure; hard cap 999,999 (chimes may exceed the soft cap until the next reset). */
    static void addResource(Native950PortState s, int type, long amount) {
        if (type < 1 || type > 9 || amount <= 0) return;
        s.resources[type] = Math.min(RESOURCE_CAP, s.resources[type] + amount);
    }
    static void addGoods(Native950PortState s, int good, int amount) {
        if (good < 1 || good > 7 || amount <= 0) return;
        s.goods[good] = Math.min(GOODS_CAP, s.goods[good] + amount);
    }
    static boolean canPay(Native950PortState s, int type1, int amount1, int type2, int amount2) {
        long[] need = new long[Native950PortState.RESOURCES];
        if (type1 >= 1 && type1 <= 9) need[type1] += amount1;
        if (type2 >= 1 && type2 <= 9) need[type2] += amount2;
        for (int i = 1; i <= 9; i++) if (s.resources[i] < need[i]) return false;
        return true;
    }
    static void pay(Native950PortState s, int type1, int amount1, int type2, int amount2) {
        if (type1 >= 1 && type1 <= 9) s.resources[type1] -= amount1;
        if (type2 >= 1 && type2 <= 9) s.resources[type2] -= amount2;
    }
    static String costText(int type1, int amount1, int type2, int amount2) {
        StringBuilder b = new StringBuilder();
        if (type1 >= 1 && amount1 > 0) b.append(amount1).append(' ').append(Native950PortData.RESOURCE_NAMES[type1].toLowerCase());
        if (type2 >= 1 && amount2 > 0) { if (b.length() > 0) b.append(" and "); b.append(amount2).append(' ').append(Native950PortData.RESOURCE_NAMES[type2].toLowerCase()); }
        return b.length() == 0 ? "nothing" : b.toString();
    }

    // ------------------------------------------------------------------ requirement

    /** Level 90 in one of the twelve adventurer skills, boosts not counted (wiki "Level requirements"). */
    public static boolean meetsRequirement(Player p) {
        for (int a = 1; a <= 12; a++) if (p.getSkills().getLevelForXp(Native950PortData.ADVENTURER_SKILL[a]) >= 90) return true;
        return false;
    }

    // ------------------------------------------------------------------ crew

    /** Roster slot of ship k's captain seat (k = 0..3), or of the shore berth (k = 4). */
    public static int seat(int ship) { return ship * 6; }
    public static int shipOfSlot(int slot) { return slot >= 0 && slot < 24 ? slot / 6 : -1; }
    static boolean isCaptain(int item) { Crew c = Native950PortData.crew(item); return c != null && c.captain; }
    public static Member captainOf(Native950PortState s, int ship) {
        Member m = s.roster[seat(ship)];
        return m.item != 0 && m.assigned && isCaptain(m.item) ? m : null;
    }
    static int captainCount(Native950PortState s) { int n = 0; for (Member m : s.roster) if (m.item != 0 && isCaptain(m.item)) n++; return n; }
    static int crewCount(Native950PortState s) { int n = 0; for (Member m : s.roster) if (m.item != 0 && !isCaptain(m.item)) n++; return n; }

    /** Level 0..10 from the xp thresholds of client script 7317. */
    public static int level(int xp) {
        int[] t = {7, 21, 50, 100, 200, 400, 800, 1500, 2300, 4000};
        for (int i = 0; i < t.length; i++) if (xp < t[i]) return i;
        return 10;
    }
    static int rollBonus(boolean captain) {
        int word = 0;
        for (int stat = 0; stat < 4; stat++) { int b = random.nextInt(4); int shift = stat == 3 ? 13 : 16 + stat * 3; word |= b << shift; }
        return word;
    }
    static Captain randomCaptain(int region) {
        Captain c = new Captain();
        c.female = random.nextBoolean(); c.lookA = 1 + random.nextInt(7); c.lookB = random.nextInt(8); c.lookC = random.nextInt(3);
        c.headA = random.nextInt(8); c.headB = random.nextInt(8);
        c.first = 1 + random.nextInt(Math.max(1, (c.female ? Native950PortData.femaleNameCount() : Native950PortData.maleNameCount()) - 1));
        c.last = 1 + random.nextInt(Math.max(1, Native950PortData.surnameCount() - 1));
        // Captains "have a much higher chance of having traits at recruitment than crew members" (wiki): one trait at 35%.
        if (random.nextInt(100) < 35) {
            List<Trait> ok = new ArrayList<>();
            for (Trait t : Native950PortData.traits().values()) if (t.regionDistance <= Native950PortData.REGION_DISTANCE[region]) ok.add(t);
            if (!ok.isEmpty()) c.traits[0] = ok.get(random.nextInt(ok.size())).id;
        }
        return c;
    }
    /** Puts a captain into roster slot {@code slot} with identity seat 1..5. */
    static void seatCaptain(Native950PortState s, int slot, int item, Captain identity, int word) {
        int idx = 0;
        for (int i = 1; i <= 5; i++) if (!s.captains[i].used() && !identityInUse(s, i)) { idx = i; break; }
        if (idx == 0) return;
        s.captains[idx].copy(identity);
        Member m = s.roster[slot]; m.item = item; m.word = word; m.setTag(idx); m.assigned = shipOfSlot(slot) >= 0 && slot % 6 == 0;
    }
    static boolean identityInUse(Native950PortState s, int idx) {
        for (Member m : s.roster) if (m.item != 0 && isCaptain(m.item) && m.tag() == idx) return true;
        return false;
    }

    /** Stat 0 morale, 1 combat, 2 seafaring, 3 speed of one roster member (client script 7304: base + level boost + personal + traits). */
    public static int memberStat(Native950PortState s, Member m, int stat) {
        Crew c = Native950PortData.crew(m.item);
        if (c == null) return 0;
        int base = c.stat(stat);
        int value = base + base * level(m.xp()) * 10 / 100 + m.bonus(stat) * (c.captain ? 20 : 10);
        for (int t : traitsOf(s, m)) { Trait tr = Native950PortData.trait(t); if (tr != null) value += tr.stat(stat); }
        return value;
    }
    static int[] traitsOf(Native950PortState s, Member m) {
        Crew c = Native950PortData.crew(m.item);
        if (c == null) return new int[0];
        if (c.captain) { int idx = m.tag(); return idx >= 1 && idx <= 6 ? s.captains[idx].traits.clone() : new int[0]; }
        return m.tag() >= 7 ? new int[]{m.tag()} : new int[0];
    }
    static boolean hasTrait(Native950PortState s, Member m, String name) {
        for (int t : traitsOf(s, m)) { Trait tr = Native950PortData.trait(t); if (tr != null && tr.name.equalsIgnoreCase(name)) return true; }
        return false;
    }
    /** Captain and assigned crew of a ship (captain first); empty when the ship has no captain (wiki: crew are not counted without one). */
    public static List<Member> aboard(Native950PortState s, int ship) {
        List<Member> out = new ArrayList<>();
        Member captain = captainOf(s, ship);
        if (captain == null) return out;
        out.add(captain);
        for (int i = 1; i < 6; i++) { Member m = s.roster[seat(ship) + i]; if (m.item != 0 && m.assigned) out.add(m); }
        return out;
    }

    /** Shipwright bonus percent for stat (0 morale, 1 combat, 2 seafaring, 3 speed), wiki Shipwright table. */
    static int shipwrightPercent(int level, int stat) {
        switch (level) {
            case 1: return 2; case 2: return 3;
            case 3: return 3 + (stat == 2 ? 2 : 0); case 4: return 3 + (stat == 1 ? 2 : 0);
            case 5: return 3 + (stat == 0 ? 2 : 0); case 6: return 3 + (stat == 3 ? 2 : 0);
            case 7: return 5 + (stat == 0 ? 3 : 0); case 8: return 5 + (stat == 1 ? 3 : 0); case 9: return 5 + (stat == 2 ? 3 : 0);
            default: return 0;
        }
    }

    /** The ship's total stat as the voyage and shipyard interfaces show it: parts + captain + crew (+ solidarity), then
     *  the shipwright, trait and effect percentages together, clamped to -20..+35% as client script 1124 does for speed. */
    public static int shipStat(Native950PortState s, int ship, int stat, int effects) {
        Ship sh = s.ships[ship];
        long total = 0;
        for (int h = 1; h <= 5; h++) { Part part = Native950PortData.part(h, sh.parts[h]); if (part != null) total += part.stat(stat); }
        List<Member> crew = aboard(s, ship);
        int percent = shipwrightPercent(s.buildings[Native950PortState.B_SHIPWRIGHT], stat), solidarity = 0;
        java.util.Set<Integer> unique = new java.util.HashSet<>();
        for (Member m : crew) {
            total += memberStat(s, m, stat); unique.add(m.item);
            Crew c = Native950PortData.crew(m.item); if (c != null) solidarity = Math.max(solidarity, c.solidarity);
            for (int t : traitsOf(s, m)) { Trait tr = Native950PortData.trait(t); if (tr != null) percent += tr.shipPercent(stat); }
        }
        // Solidarity: "+N to all stats per unique crew member aboard (does not stack)" - the three adversity stats.
        if (stat < 3) total += (long) solidarity * unique.size();
        int boostIndex = stat == 3 ? 0 : stat + 1;
        int effect = stat == 3 ? Native950PortState.E_SPEED : stat == 0 ? Native950PortState.E_MORALE : stat == 1 ? Native950PortState.E_COMBAT : Native950PortState.E_SEAFARING;
        if ((effects & effect) != 0) percent += 10 * Math.max(1, sh.boost[boostIndex]);
        percent = Math.max(-20, Math.min(35, percent));
        total = total * (100 + percent) / 100;
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, total));
    }

    /** Success percent of one adversity bar (APPROXIMATION: ship stat / adversity, capped at 100; no adversity = 100). */
    public static int barChance(int shipStat, int adversity) {
        if (adversity <= 0) return 100;
        return (int) Math.min(100, (long) shipStat * 100 / adversity);
    }
    public static int[] chances(Native950PortState s, int ship, Voyage v, int effects) {
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) out[i] = barChance(shipStat(s, ship, i, effects), v == null ? 0 : v.adversity(i));
        return out;
    }
    public static int overall(int[] chances) { return Math.min(chances[0], Math.min(chances[1], chances[2])); }

    /** Voyage minutes (wiki "Time required", exact formula). */
    public static int minutes(Voyage v, int shipSpeed) {
        int vs = Math.max(1, v.speed), max = vs * 125 / 100, min = vs * 75 / 100;
        int eff = Math.max(Math.min(max, shipSpeed), Math.max(1, min));
        long raw = (long) vs * v.baseDistance() / eff;
        return (int) Math.max(15, raw / 10);
    }
    /** The real length of a voyage (pass 2): the displayed estimate varies by up to 7 minutes in the Arc rising to 14
     *  in the Shield (wiki "Regions" table note: "Actual times may vary (by +-7 minutes in The Arc, to +-14 minutes in
     *  The Shield)"), one minute per region in between; never below the 15-minute minimum. */
    static int actualMinutes(Voyage v, int shipSpeed) {
        int base = minutes(v, shipSpeed), spread = 6 + Math.max(1, Math.min(8, v.region()));
        return Math.max(15, base - spread + random.nextInt(2 * spread + 1));
    }
    /** Wiki difficulty estimate 0..5 (interface only). */
    public static int difficulty(Voyage v, int[] stats) {
        int av = (v.morale + v.combat + v.seafaring) / 3;
        if (av == 0) return 0;
        int d = ((v.morale - stats[0]) + (v.combat - stats[1]) + (v.seafaring - stats[2])) / 3;
        if (d > av * 3 / 4) return 5; if (d > av / 4) return 4; if (d > -av / 4) return 3; if (d > -av * 3 / 4) return 2; return 1;
    }

    // ------------------------------------------------------------------ voyages

    /** Draws a standard voyage (APPROXIMATION of the unpublished mix, see class doc). */
    static int rollStandard(Player p, Native950PortState s) {
        int unlocked = unlockedRegion(s), focus = focusRegion(s);
        List<Voyage> pool = new ArrayList<>();
        boolean other = unlocked > 1 && random.nextInt(100) < 20;
        int trade = unlocked >= 3 ? 5 + totemPercent(s, TOTEM_JADE) : 0, trait = unlocked >= 2 ? 3 : 0, roll = random.nextInt(100);
        for (Voyage v : Native950PortData.voyages().values()) {
            if (v.hasAdventurer() || v.id >= 415 && v.id <= 417) continue; // tutorial voyages
            int r = v.region();
            if (roll < trade) { if (v.type == Native950PortData.T_TRADE && r <= unlocked && r == focus) pool.add(v); continue; }
            if (roll < trade + trait) { if (v.type == Native950PortData.T_TRAIT && r <= unlocked) pool.add(v); continue; }
            if (v.type != Native950PortData.T_STANDARD) continue;
            if (other) { if (r < unlocked && r != focus && v.lengthPercent >= 100) pool.add(v); }
            else if (r == focus) pool.add(v);
        }
        // Island discovery ("Unlocks" in the wiki's standard voyage tables): the focused region's island until it is found.
        if (random.nextInt(100) < 8) for (Voyage v : Native950PortData.voyages().values())
            if (v.type == Native950PortData.T_ISLAND && v.region() == focus && (s.islandsFound & 1 << Math.min(30, v.rewardAmount[0])) == 0) return v.id;
        // "You have a rare chance to find and recover a gemstone kaseki / Tengu tsuba" (type 12 without an adventurer).
        if (random.nextInt(100) < 1) for (Voyage v : Native950PortData.voyages().values())
            if (v.type == Native950PortData.T_UNIQUE && !v.hasAdventurer() && v.region() <= unlocked && random.nextBoolean()) return v.id;
        if (pool.isEmpty()) for (Voyage v : Native950PortData.voyages().values()) if (v.type == Native950PortData.T_STANDARD && !v.hasAdventurer() && v.region() == focus && (v.id < 415 || v.id > 417)) pool.add(v);
        return pool.isEmpty() ? 1 : pool.get(random.nextInt(pool.size())).id;
    }

    /** Visiting adventurers and their special voyages for the day ({@link Native950PortStories}). */
    static void rollVisitors(Player p, Native950PortState s) { Native950PortStories.roll(p, s); }

    /** Uses a voyage reroll on standard slot 0..2 (wiki: the replaced voyage is lost). */
    public static String rerollStandard(Player p, int slot) {
        Native950PortState s = port(p);
        if (slot < 0 || slot >= Native950PortState.STANDARD) return "There is no voyage there.";
        if (s.voyageRerolls <= 0) return "You have no voyage rerolls left today.";
        s.voyageRerolls--; s.standard[slot] = rollStandard(p, s); save(p);
        return null;
    }
    /** Five extra voyage rerolls from a random-event reward (wiki "Rerolls and reset"). */
    public static String useVoyageRerollItem(Player p) {
        Native950PortState s = port(p);
        if (s.voyageRerollItems <= 0) return "You have no voyage rerolls to add.";
        s.voyageRerollItems--; s.voyageRerolls = Math.min(127, s.voyageRerolls + 5);
        for (int i = 0; i < Native950PortState.STANDARD; i++) if (s.standard[i] == 0 && s.voyageRerolls > 0) { s.voyageRerolls--; s.standard[i] = rollStandard(p, s); }
        save(p); return null;
    }

    public static Voyage slotVoyage(Native950PortState s, boolean special, int slot) {
        int[] a = special ? s.special : s.standard;
        return slot >= 0 && slot < a.length ? Native950PortData.voyage(a[slot]) : null;
    }

    /** Why this ship cannot sail now (null = it can). */
    public static String cannotSail(Native950PortState s, int ship) {
        if (ship < 0 || ship >= s.officeShips()) return "You do not have a ship in this port bay.";
        Ship sh = s.ships[ship];
        if (sh.drydock != 0) return "This ship is in dry dock for repairs.";
        if (sh.returned) return "This ship needs to be welcomed home.";
        if (sh.atSea()) return "This ship is currently on a mission.";
        if (captainOf(s, ship) == null) return "This ship currently has no captain assigned.";
        return null;
    }

    /** Sends {@code ship} on the voyage in the given list slot with the effects applied to it in port; the outcome
     *  is fixed now (success chances and a seed) and revealed when the ship is welcomed home. */
    public static String send(Player p, int ship, boolean special, int slot) {
        Native950PortState s = port(p);
        if (!meetsRequirement(p)) return "You need level 90 in Agility, Construction, Cooking, Divination, Dungeoneering, Fishing, Herblore, Hunter, Prayer, Runecrafting, Slayer or Thieving to send ships on voyages.";
        String why = cannotSail(s, ship);
        if (why != null) return why;
        Voyage v = slotVoyage(s, special, slot);
        if (v == null) return "You have no voyage selected.";
        // Tutorial callbacks can save intermediate stages. Only already-finished ports track daily dispatches.
        boolean trackDispatch = Native950PortTutorial.done(s);
        byte[] beforeDispatch = trackDispatch ? s.encode() : null;
        if (trackDispatch) try { Native950FeatureState.stored(p).with(Native950PortState.TAG, beforeDispatch); }
        catch (IllegalArgumentException full) { return "Your voyage could not be saved because optional character storage is full."; }
        Ship sh = s.ships[ship];
        int effects = sh.effectMask();
        int[] c = chances(s, ship, v, effects);
        if (p != null) c = Native950ConstructionFortBenefits.voyageChances(p, c); // SKILLS11P2 construction: Command Centre +3/6/10%
        int speed = shipStat(s, ship, 3, effects);
        long duration = actualMinutes(v, speed) * MINUTE;
        sh.voyage = v.id; sh.departed = now(); sh.returns = sh.departed + duration; sh.chance = c; sh.seed = random.nextLong();
        sh.effects = effects; sh.returned = false;
        // Wiki Rewards: a scroll voyage targets the selection when dispatched, not when collected.
        sh.scrollFocus = s.focusScroll > 0 && s.focusScroll < Native950PortState.SCROLLS
                && Native950PortVars.SCROLL_VARBITS[s.focusScroll] != 0 ? s.focusScroll : 0;
        if (p != null) Native950PortTutorial.sailed(p, s, sh, v.id); // pass 2: the tutorial voyages
        sh.distance = v.type == Native950PortData.T_STORY ? 0 : v.region() == unlockedRegion(s) ? v.travelled() : v.baseDistance() / 2; // story voyages: no distance (wiki)
        java.util.Arrays.fill(sh.boost, 0); sh.pending = 0; // one-voyage effects are used up
        if (special) {
            // An adventurer goes on one voyage a day: every other offer involving them is withdrawn (wiki).
            for (int i = 0; i < s.special.length; i++) {
                Voyage o = Native950PortData.voyage(s.special[i]);
                if (o == null) continue;
                for (int a : v.adventurers) if (a > 0 && o.involves(a)) { s.special[i] = 0; break; }
            }
            s.special[slot] = 0;
            compactSpecial(s);
        } else {
            s.standard[slot] = s.voyageRerolls > 0 ? rollStandard(p, s) : 0;
            if (s.standard[slot] != 0) s.voyageRerolls--;
        }
        if (trackDispatch) {
            Native950AchievementPortProgress.dispatched(s, day(sh.departed));
            try { Native950FeatureState.put(p, Native950PortState.TAG, s.encode()); }
            catch (IllegalArgumentException full) {
                p.getTemporaryAttributtes().put(KEY, Native950PortState.decode(beforeDispatch));
                return "Your voyage could not be saved because optional character storage is full.";
            }
        } else save(p);
        return null;
    }
    static void compactSpecial(Native950PortState s) {
        int[] out = new int[Native950PortState.SPECIAL]; int n = 0;
        for (int v : s.special) if (v != 0) out[n++] = v;
        System.arraycopy(out, 0, s.special, 0, out.length);
    }

    /** Effect stores (wiki "Player-owned port/Random events" rewards): 0 bag of winds, 1 ration pack, 2 powder keg,
     *  3 seasinger's bottled cry, 4 lifeboat, 5 lotus-tint spectacles, 6 fortune of the sea. */
    public static final String[] EFFECT_NAMES = {"Bag of Winds", "Ration Pack", "Powder Keg", "Seasinger's Bottled Cry", "Lifeboat", "Lotus-Tint Spectacles", "Fortune of the Sea"};
    /** Applies one stored effect to a docked ship for its next voyage (stat effects stack to +30%; a lifeboat stays fitted). */
    public static String useEffect(Player p, int ship, int effect) {
        Native950PortState s = port(p);
        if (effect < 0 || effect > 6) return "There is no such effect.";
        if (ship < 0 || ship >= s.officeShips()) return "Select a ship first.";
        Ship sh = s.ships[ship];
        if (sh.atSea() || sh.drydock != 0) return "That ship is not in port.";
        if (s.effectStore[effect] <= 0) return "You have no " + EFFECT_NAMES[effect] + " to use.";
        if (effect <= 3) {
            int idx = effect; // boost index: 0 speed, 1 morale, 2 combat, 3 seafaring
            if (sh.boost[idx] >= 3) return "That ship already has as much of that effect as it can take.";
            sh.boost[idx]++;
        } else if (effect == 4) {
            if (sh.lifeboat) return "That ship already carries a lifeboat.";
            sh.lifeboat = true;
        } else {
            int bit = effect == 5 ? Native950PortState.E_SPECTACLES : Native950PortState.E_FORTUNE;
            if ((sh.pending & bit) != 0) return "That effect is already active on this ship.";
            sh.pending |= bit;
        }
        s.effectStore[effect]--;
        save(p); return null;
    }

    /** Ships whose voyages have ended become "returned" (bell and chat notice); returns how many just came home. */
    public static int arrivals(Player p) {
        Native950PortState s = port(p); int n = 0; long t = now();
        for (int i = 0; i < Native950PortState.SHIPS; i++) {
            Ship sh = s.ships[i];
            if (sh.drydock != 0 && t >= sh.drydockUntil) { sh.drydock = 0; sh.drydockUntil = 0; n++; }
            if (sh.atSea() && !sh.returned && t >= sh.returns) { sh.returned = true; n++;
                Voyage v = Native950PortData.voyage(sh.voyage); // pass 2: the transcript's line ("Completing a mission")
                if (p != null) p.sendMessage(Native950PortNotices.missionComplete(v == null ? "a voyage" : v.name)); }
        }
        if (n > 0) save(p);
        return n;
    }

    /** One line about a ship for the Captain's Log outside the port. */
    public static String shipStatus(Player p, int ship) {
        Native950PortState s = port(p);
        if (ship < 0 || ship >= s.officeShips()) return "You do not have a ship in that port bay.";
        Ship sh = s.ships[ship];
        if (sh.drydock != 0) return "Ship " + (ship + 1) + " is being repaired in dry dock.";
        if (sh.returned || sh.atSea() && now() >= sh.returns) return "Ship " + (ship + 1) + " has returned and needs to be welcomed home.";
        if (sh.atSea()) { long m = Math.max(0, (sh.returns - now()) / MINUTE); return "Ship " + (ship + 1) + " is under way: about " + (m / 60) + "h " + (m % 60) + "m to go."; }
        return "Ship " + (ship + 1) + " is docked and ready.";
    }

    /** The result of welcoming a ship home. */
    public static final class Result {
        public boolean success, partial; public final List<String> lines = new ArrayList<>();
        public final int[] resources = new int[10], goods = new int[8]; public int distance, xp, regionUnlocked;
    }

    /** Collects a returned ship: outcome from the departure seed, rewards, penalties, crew experience, distance. */
    public static Result collect(Player p, int ship) {
        Native950PortState s = port(p);
        arrivals(p);
        if (ship < 0 || ship >= Native950PortState.SHIPS) return null;
        Ship sh = s.ships[ship];
        if (!sh.returned) return null;
        Voyage v = Native950PortData.voyage(sh.voyage);
        Result r = new Result();
        Random roll = new Random(sh.seed);
        int chance = overall(sh.chance);
        r.success = v != null && roll.nextInt(100) < chance;
        double fortune = (sh.effects & Native950PortState.E_FORTUNE) != 0 ? 1.10 : 1.0;
        List<Member> crew = aboard(s, ship);
        if (v != null && r.success && !Native950PortStories.progress(p, s, v, r)) { r.success = false; r.lines.add(0, "Mission Failed..."); }
        else if (v != null && r.success) reward(p, s, ship, v, crew, 1.0 * fortune, r, roll);
        else if (v != null) fail(p, s, ship, v, crew, chance, fortune, r, roll);
        if (v != null) Native950PortEvents.afterVoyage(p, s, crew, r);
        // Distance counts "regardless of the success or failure of a voyage" (wiki).
        int before = unlockedRegion(s);
        s.distance += sh.distance; r.distance = sh.distance;
        int after = unlockedRegion(s);
        if (after > before) { r.regionUnlocked = after; r.lines.add("Your ships have charted the way to " + Native950PortData.REGION_NAMES[after] + "!");
            if (p != null) for (int g = before + 1; g <= after; g++) p.sendMessage(Native950PortNotices.discovered(g)); } // pass 2: "Discovered the ..." 
        if (v != null) r.xp = crewExperience(s, sh, v, crew, r);
        int sailed = sh.voyage;
        sh.voyage = 0; sh.returned = false; sh.effects = 0; sh.departed = sh.returns = 0; sh.chance = new int[3]; sh.distance = 0;
        sh.scrollFocus = -1;
        s.lastResult = String.join(" ", r.lines);
        if (p != null) Native950PortTutorial.collected(p, s, sailed); // pass 2: the tutorial moves on
        save(p);
        return r;
    }

    /** Crew experience per voyage by region (wiki "Player-owned port/Captains and crew#Experience"): resource, story, trait,
     *  clue and hidden voyages 7/11/17/29/53/65/73/85 (the Arc .. the Shield); trade good and scroll voyages 40/77/95/104/108
     *  from the Scythe on (the Skull and Hook values are unpublished - APPROXIMATION 15/24, the same ~1.4x). */
    static final int[] XP_RESOURCE = {0, 7, 11, 17, 29, 53, 65, 73, 85}, XP_TRADE = {0, 7, 15, 24, 40, 77, 95, 104, 108};
    /** Awards the crew their experience (wiki): full for a success or a partial success, 1 for a failure (0 for captains);
     *  captains earn half (rounded down); Rallying Cry and Lotus-Tint Spectacles each add 10%, additively ("Its in-game
     *  description of '+50% XP' is wildly inaccurate"); resurrected ghosts and zombies gain none. Returns the crew award. */
    static int crewExperience(Native950PortState s, Ship sh, Voyage v, List<Member> crew, Result r) {
        int region = Math.max(1, Math.min(8, v.region()));
        boolean richer = v.type == Native950PortData.T_TRADE || v.type == Native950PortData.T_SCROLL;
        int base = (r.success || r.partial) ? (richer ? XP_TRADE : XP_RESOURCE)[region] : 1;
        double bonus = 1.0;
        boolean rally = false; for (Member m : crew) { Crew c = Native950PortData.crew(m.item); if (c != null && c.rallying > 0) rally = true; }
        if (rally) bonus += 0.10;
        if ((sh.effects & Native950PortState.E_SPECTACLES) != 0) bonus += 0.10;
        for (Member m : crew) {
            if (m.item == 26265 || m.item == 26266) continue; // "Ghost crew members do not gain experience."
            boolean captain = isCaptain(m.item);
            if (captain && !(r.success || r.partial)) continue;
            double own = hasTrait(s, m, "Fast Learner") ? 1.10 : hasTrait(s, m, "Slow-Witted") ? 0.90 : 1.0;
            int award = (int) Math.floor(base * bonus * own);
            if (captain) award /= 2;
            int before = level(m.xp()); m.setXp(m.xp() + award); int after = level(m.xp());
            if (after > before) r.lines.add(nameOf(s, m) + " has reached level " + after + ".");
        }
        return (int) Math.floor(base * bonus);
    }

    static String nameOf(Native950PortState s, Member m) {
        Crew c = Native950PortData.crew(m.item);
        if (c == null) return "A crewman";
        if (c.captain) { int idx = m.tag(); if (idx >= 1 && idx <= 6) return "Captain " + Native950PortData.captainName(s.captains[idx].female, s.captains[idx].first, s.captains[idx].last); }
        return "Your " + c.name;
    }

    static int warehouseChimes(int level) { return 2 + Math.max(0, Math.min(level, 8)); }
    /** Warehouse percent for resource 2..9 (wiki Warehouse table: 5% the tier it is introduced, 10% after). */
    static int warehouseResource(int level, int type) {
        int introduced = type - 1; // bamboo at Refitted (1), gunpowder at Renovated (2) ... azure at Sovereign (8)
        if (level < introduced) return 0;
        return level == introduced ? 5 : 10;
    }
    static int cherryPercent(Native950PortState s) { return totemPercent(s, TOTEM_CHERRY); }
    static final int TOTEM_TELESCOPE = 1, TOTEM_PARROT = 2, TOTEM_CHERRY = 3, TOTEM_PANDORA = 4, TOTEM_JADE = 5, TOTEM_MAP = 6;
    static int totemPercent(Native950PortState s, int type) {
        int n = 0; for (int i = Native950PortState.B_TOTEM1; i <= Native950PortState.B_TOTEM4; i++) if (s.buildings[i] == type) n++;
        return n == 0 ? 0 : n == 1 ? 4 : n == 2 ? 7 : n == 3 ? 9 : 10;
    }

    static void reward(Player p, Native950PortState s, int ship, Voyage v, List<Member> crew, double scale, Result r, Random roll) {
        int merchant = 0; for (Member m : crew) { Crew c = Native950PortData.crew(m.item); if (c != null) merchant = Math.max(merchant, c.merchant); }
        for (int i = 0; i < 3; i++) {
            int type = v.rewardType[i], amount = v.rewardAmount[i];
            if (type <= 0) continue;
            if (type == Native950PortData.R_RANDOM_RESOURCE) type = 1 + unlockedRegion(s);
            if (type == Native950PortData.R_RANDOM_GOODS) type = Native950PortData.R_BONES + roll.nextInt(7);
            if (type >= 1 && type <= 9) {
                // Port resources wiki: merchant, then warehouse, then cherry trees, rounding down after each.
                int w = type == 1 ? warehouseChimes(s.buildings[Native950PortState.B_WAREHOUSE]) : warehouseResource(s.buildings[Native950PortState.B_WAREHOUSE], type);
                long got = (long) Math.floor(amount * scale);
                got = got * (100 + merchant) / 100;
                got = got * (100 + w) / 100;
                got = got * (100 + cherryPercent(s)) / 100;
                addResource(s, type, got); r.resources[type] += (int) got;
                r.lines.add(got + " " + Native950PortData.RESOURCE_NAMES[type].toLowerCase());
            } else if (type >= Native950PortData.R_BONES && type <= Native950PortData.R_KOI) {
                int good = type - 10;
                // Merchants "guarantee at least 1 bonus trade good" (wiki guide) and round down.
                int got = (int) Math.floor(amount * scale * (100 + merchant) / 100.0);
                if (merchant > 0 && got <= amount) got = amount + 1;
                addGoods(s, good, got); r.goods[good] += got;
                r.lines.add(got + " " + Native950PortData.GOODS_NAMES[good].toLowerCase());
            } else if (type == Native950PortData.R_XP) {
                int adv = v.adventurers[0], skill = adv > 0 ? Native950PortData.ADVENTURER_SKILL[adv] : -1;
                int xp = Native950PortData.XP_BY_REGION[v.region()];
                if (skill >= 0 && xp > 0 && p != null) { p.getSkills().addXp(skill, xp); r.lines.add(xp + " " + Skills.SKILL_NAME[skill] + " experience"); }
                if (v.adventurers[1] > 0 && p != null) { int s2 = Native950PortData.ADVENTURER_SKILL[v.adventurers[1]]; p.getSkills().addXp(s2, xp); r.lines.add(xp + " " + Skills.SKILL_NAME[s2] + " experience"); }
            } else if (type == Native950PortData.R_SCROLL) {
                // A voyage already at sea in an older save has no captured selection; preserve its old behavior.
                int scroll = s.ships[ship].scrollFocus < 0 ? s.focusScroll : s.ships[ship].scrollFocus;
                if (scroll > 0 && scroll < Native950PortState.SCROLLS && Native950PortVars.SCROLL_VARBITS[scroll] != 0 && s.scrollPieces[scroll] < 4) { s.scrollPieces[scroll]++; s.scrollsFound++; r.lines.add("a piece of the " + Native950PortWorkshop.scrollName(scroll) + " scroll"); }
                else r.lines.add("nothing - the scroll you are focusing on is already complete");
            } else if (type == Native950PortData.R_TRAIT) {
                Member cap = crew.isEmpty() ? null : crew.get(0);
                if (cap != null && isCaptain(cap.item)) {
                    int idx = cap.tag(); Captain c = idx >= 1 && idx <= 6 ? s.captains[idx] : null;
                    if (c != null) {
                        boolean added = false;
                        for (int k = 0; k < 4 && !added; k++) if (c.traits[k] == 0) { c.traits[k] = amount; added = true; }
                        Trait t = Native950PortData.trait(amount);
                        r.lines.add(added ? "your captain has gained the " + (t == null ? "new" : t.name) + " trait" : "your captain already has four traits");
                    }
                }
            } else if (type == Native950PortData.R_ISLAND) {
                s.islandsFound |= 1 << Math.min(30, amount); r.lines.add("the discovery of a new island");
            } else if (type == Native950PortData.R_WORLDBEARER || type == Native950PortData.R_GIFT_OF_GU || type == Native950PortData.R_KASEKI || type == Native950PortData.R_TSUBA) {
                int item = type == Native950PortData.R_WORLDBEARER ? 33915 : type == Native950PortData.R_GIFT_OF_GU ? 33916 : type == Native950PortData.R_KASEKI ? 33885 : 33878;
                if (type == Native950PortData.R_GIFT_OF_GU) Native950PortVisitors.giftReceived(s); // pass 2: the Gu donation travels with the gift
                give(p, item, Math.max(1, amount));
                r.lines.add(com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item).getName());
            } else if (type == Native950PortData.R_TRAIT_REMOVAL) {
                Member cap = crew.isEmpty() ? null : crew.get(0);
                if (cap != null && isCaptain(cap.item)) {
                    int idx = cap.tag(); Captain c = idx >= 1 && idx <= 6 ? s.captains[idx] : null;
                    // "Each voyage will remove the first trait listed under the captain's name" (wiki).
                    if (c != null && c.traits[0] != 0) { System.arraycopy(c.traits, 1, c.traits, 0, 3); c.traits[3] = 0; r.lines.add("your captain's first trait has been removed"); }
                }
            } else if (type == Native950PortData.R_RATION || type == Native950PortData.R_KEG || type == Native950PortData.R_CRY) {
                int idx = type == Native950PortData.R_RATION ? 1 : type == Native950PortData.R_KEG ? 2 : 3;
                s.effectStore[idx] = Math.min(10, s.effectStore[idx] + amount);
                r.lines.add(amount + " " + Native950PortData.rewardName(type).toLowerCase());
            }
        }
        r.lines.add(0, "Mission Successful!");
    }

    /** Backpack, else bank, else the floor. */
    static void give(Player p, int item, int amount) {
        if (p == null) return;
        com.rs.game.item.Item it = new com.rs.game.item.Item(item, amount);
        boolean stack = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(item).isStackable();
        if (p.getInventory().getFreeSlots() >= (stack ? 1 : amount) || stack && p.getInventory().containsItem(item, 1)) { p.getInventory().addItem(it); return; }
        try { if (p.getBank() != null && (p.getBank().containsItem(item, 1) || p.getBank().hasBankSpace())) { p.getBank().addItem(it, false); p.sendMessage("Your reward has been sent to your bank."); return; } }
        catch (RuntimeException unavailable) { }
        com.rs.game.World.addGroundItem(it, new com.rs.game.WorldTile(p), p, true, 60);
    }

    static void fail(Player p, Native950PortState s, int ship, Voyage v, List<Member> crew, int chance, double fortune, Result r, Random roll) {
        Ship sh = s.ships[ship];
        r.lines.add("Mission Failed...");
        boolean opportunist = false, pilferer = false, mutinous = false, loyal = false;
        for (Member m : crew) {
            opportunist |= hasTrait(s, m, "Opportunist"); pilferer |= hasTrait(s, m, "Pilferer");
            mutinous |= hasTrait(s, m, "Mutinous"); loyal |= hasTrait(s, m, "Loyal");
        }
        int miss = 100 - chance;
        int[] weight = {Math.max(0, chance - 30), 30, 20 + miss / 4, 10 + miss / 4, 5 + miss / 3, miss / 5};
        int total = 0; for (int w : weight) total += w;
        int pick = roll.nextInt(Math.max(1, total)), outcome = 0;
        for (int i = 0, acc = 0; i < weight.length; i++) { acc += weight[i]; if (pick < acc) { outcome = i; break; } }
        int region = v.region();
        switch (outcome) {
            case 0: { // partial completion
                double share = 0.20;
                if (opportunist && roll.nextInt(2) == 0) { share = 0.35; r.lines.add("Your crew returned safe; an opportunist crewmember reveals a small stash they concealed en route."); }
                else if (pilferer && roll.nextInt(10) == 0) { share = 0; r.lines.add("Your crew managed to struggle home, but what little they found has been pilfered en route."); }
                else r.lines.add("Your crew managed to struggle home with their mission partly complete.");
                if (share > 0) { Result part = new Result(); reward(p, s, ship, v, crew, share * fortune, part, roll); }
                r.partial = true; break;
            }
            case 1: repair(s, sh, region, 1, fortune, r); break;
            case 2: repair(s, sh, region, 2, fortune, r); break;
            case 3: crewDeath(s, ship, crew, roll, r); break;
            case 4:
                if (mutinous && roll.nextInt(100) < (loyal ? 30 : 50)) { captainDeath(s, ship, crew, loyal, roll, r); }
                else repair(s, sh, region, 3, fortune, r);
                break;
            default: captainDeath(s, ship, crew, loyal, roll, r);
        }
    }

    /** Repairs (wiki failed-voyage table): the ship's region resource is taken, or the ship goes to dry dock for 1/2/5 hours. */
    static void repair(Native950PortState s, Ship sh, int region, int severity, double fortune, Result r) {
        int type = Math.max(2, Math.min(9, region + 1));
        int[] mild = {0, 0, 40, 50, 40, 50, 60, 60, 60, 60}, heavy = {0, 0, 150, 300, 200, 450, 600, 600, 600, 600};
        int cost = severity == 1 ? mild[type] : severity == 3 ? heavy[type] : 300 + random.nextInt(100);
        cost = (int) Math.round(cost * fortune);
        String what = severity == 1 ? "mildly damaged" : severity == 3 ? "heavily damaged" : "damaged";
        if (s.resources[type] >= cost) {
            s.resources[type] -= cost;
            r.lines.add("Your ship was " + what + ". " + cost + " " + Native950PortData.RESOURCE_NAMES[type].toLowerCase() + " was taken for basic repairs.");
        } else {
            int hours = severity == 1 ? 1 : severity == 2 ? 2 : 5;
            sh.drydock = severity == 1 ? 32723 : severity == 2 ? 32724 : 32722; sh.drydockUntil = now() + hours * HOUR;
            r.lines.add("Your ship was " + what + " and requires " + (hours == 1 ? "one hour" : hours == 2 ? "two hours" : "five hours") + " in dry dock for repair.");
        }
    }
    static void crewDeath(Native950PortState s, int ship, List<Member> crew, Random roll, Result r) {
        List<Member> sailors = new ArrayList<>(); for (Member m : crew) if (!isCaptain(m.item)) sailors.add(m);
        if (sailors.isEmpty()) { r.lines.add("Your crew returned shaken but unharmed."); return; }
        Member victim = sailors.get(roll.nextInt(sailors.size()));
        if (s.ships[ship].lifeboat) { r.lines.add("Your crew recovered a missing crewman, found drifting in one of your lifeboats."); return; }
        boolean feeble = hasTrait(s, victim, "Feeble"), tough = hasTrait(s, victim, "Tough as Nails");
        Member golem = staunch(crew, victim);
        if (!feeble && golem != null) { remove(s, golem); r.lines.add("A crew member was lost overboard, but was saved by your faithful golem at the cost of its life."); return; }
        if (feeble) { remove(s, victim); r.lines.add("A crew member was lost overboard, was too weak to swim and sank without trace."); return; }
        if (roll.nextInt(100) < (tough ? 10 : 5)) { r.lines.add(tough ? "A crew member was lost overboard, but - showing remarkable endurance - has swum back to port alone." : "A crew member was lost overboard, but was rescued by the valiant efforts of the rest of your crew."); return; }
        int resurrect = 0; for (Member m : crew) { Crew c = Native950PortData.crew(m.item); if (c != null && m != victim) resurrect = Math.max(resurrect, c.resurrects); }
        if (resurrect > 0 && roll.nextInt(2) == 0) {
            victim.item = resurrect == 2 ? 26266 : 26265; victim.word &= 0x1ffffff;
            r.lines.add(resurrect == 2 ? "A crewman was killed, but has been raised by Ox Head and Horse Face to continue working." : "The sea witch has bound the soul of a dying crew member to your service.");
            return;
        }
        remove(s, victim); r.lines.add("A crew member was lost overboard and has drowned.");
    }
    static Member staunch(List<Member> crew, Member not) {
        Member last = null; for (Member m : crew) { Crew c = Native950PortData.crew(m.item); if (m != not && c != null && c.staunch > 0) last = m; }
        return last;
    }
    static void captainDeath(Native950PortState s, int ship, List<Member> crew, boolean loyal, Random roll, Result r) {
        Member captain = crew.isEmpty() ? null : crew.get(0);
        if (captain == null) return;
        if (s.ships[ship].lifeboat) { r.lines.add("Your captain narrowly escaped death, boarding a lifeboat in the nick of time."); return; }
        Member golem = staunch(crew, captain);
        if (golem != null) { remove(s, golem); r.lines.add("Your captain was lost overboard, but was saved by your faithful golem at the cost of its life."); return; }
        if (loyal && roll.nextInt(100) < 20) { r.lines.add("With the help of loyal crew members, your captain has quelled a serious mutiny."); return; }
        if (roll.nextInt(100) < 5) { r.lines.add("Your captain has been wounded in action, but managed to survive through determination and good fortune."); return; }
        remove(s, captain); r.lines.add("Your captain has been killed in action!");
    }
    static void remove(Native950PortState s, Member m) {
        if (m.item != 0 && isCaptain(m.item)) { int idx = m.tag(); if (idx >= 1 && idx <= 5) s.captains[idx].clear(); }
        m.item = 0; m.word = 0; m.assigned = false;
    }

    // ------------------------------------------------------------------ hiring

    /** Crew for hire slot 0..2: a unit of an unlocked region (special island units only once their island is found). */
    static void rollHire(Native950PortState s, int slot) {
        int region = unlockedRegion(s);
        List<Crew> pool = new ArrayList<>();
        for (Crew c : Native950PortData.crewTypes()) {
            if (c.region() > region || c.item == 26265 || c.item == 26266) continue;
            int island = islandOf(c.item);
            if (island >= 0 && (s.islandsFound & 1 << island) == 0) continue; // island units need their island discovered first
            pool.add(c);
        }
        // Lodgings "boost port attractiveness for higher quality crew" (wiki): APPROXIMATION - a 40% base chance that the
        // recruit comes from the newest region, plus the lodgings' percentage; otherwise any unlocked region.
        List<Crew> best = new ArrayList<>();
        int top = 0; for (Crew c : pool) top = Math.max(top, c.region());
        for (Crew c : pool) if (c.region() == top) best.add(c);
        int q = LODGINGS_QUALITY[Math.min(LODGINGS_QUALITY.length - 1, s.buildings[Native950PortState.B_LODGINGS])];
        List<Crew> from = !best.isEmpty() && random.nextInt(100) < 40 + q ? best : pool;
        Crew pick = from.isEmpty() ? Native950PortData.crew(26199) : from.get(random.nextInt(from.size()));
        s.hire[slot] = pick.item; s.hireWord[slot] = rollBonus(false);
    }
    /** Quality percentages of the lodgings and bar rows (wiki "Player-owned port/Buildings"). */
    static final int[] LODGINGS_QUALITY = {0, 2, 4, 5, 5, 5, 5, 7, 7, 7}, BAR_QUALITY = {0, 2, 3, 5, 5, 5, 5, 7, 7, 7, 8};
    /** Island discovery voyages (type 2, reward 26 amount = island) unlock one crew type each (client script 6184). */
    static int islandOf(int crewItem) {
        switch (crewItem) {
            case 26209: return 0; case 26217: return 2; case 26225: return 3; case 26233: return 4;
            case 26241: return 5; case 26245: return 6; case 30555: return 13; case 30561: return 14;
            default: return -1;
        }
    }
    static void rollCaptainForHire(Native950PortState s) {
        int region = unlockedRegion(s);
        List<Crew> pool = new ArrayList<>();
        List<Crew> all = Native950PortData.captainTypes();
        for (int i = 0; i < all.size(); i++) {
            int tierRegion = i < 8 ? 1 : i < 12 ? 2 : i < 16 ? 3 : 8; // wiki captain table: Arc, Arc, Skull, Hook, Shield
            if (tierRegion <= region) pool.add(all.get(i));
        }
        // Bar: "higher quality captains" - APPROXIMATION: 30% + the bar's percentage for the best unlocked tier.
        List<Crew> best = new ArrayList<>(pool.subList(Math.max(0, pool.size() - 4), pool.size()));
        int q = BAR_QUALITY[Math.min(BAR_QUALITY.length - 1, s.buildings[Native950PortState.B_BAR])];
        List<Crew> from = random.nextInt(100) < 30 + q ? best : pool;
        Crew pick = from.get(random.nextInt(from.size()));
        s.hire[3] = pick.item; s.hireWord[3] = rollBonus(true);
        s.captains[6].copy(randomCaptain(region));
    }
    public static String rerollHire(Player p, int slot) {
        Native950PortState s = port(p);
        if (slot < 0 || slot > 2) return "You cannot reroll that.";
        if (s.crewRerolls <= 0) return "You have no crew rerolls left today.";
        s.crewRerolls--; rollHire(s, slot); save(p); return null;
    }
    public static String rerollCaptain(Player p) {
        Native950PortState s = port(p);
        if (s.captainRerollItems <= 0) return "You have no captain rerolls. They are earned from random events in your port.";
        s.captainRerollItems--; rollCaptainForHire(s); save(p); return null;
    }
    public static String useCrewRerollItem(Player p) {
        Native950PortState s = port(p);
        if (s.crewRerollItems <= 0) return "You have no crew rerolls to add.";
        s.crewRerollItems--; s.crewRerolls = Math.min(15, s.crewRerolls + 5); save(p); return null;
    }

    /** Recruits hire slot 0..3 into the first free roster berth (captains: an empty captain seat or the shore berth). */
    public static String recruit(Player p, int slot) {
        Native950PortState s = port(p);
        if (slot < 0 || slot >= Native950PortState.HIRE || s.hire[slot] == 0) return "There is nobody to recruit there.";
        Crew c = Native950PortData.crew(s.hire[slot]);
        if (c == null) return "There is nobody to recruit there.";
        if (c.captain ? captainCount(s) >= MAX_CAPTAINS : crewCount(s) >= MAX_CREW)
            return c.captain ? "You cannot have more than five captains." : "You cannot have more than twenty-five crew members.";
        if (!canPay(s, c.cost1Type, c.cost1, c.cost2Type, c.cost2)) return "You cannot afford this crewman.";
        int berth = -1;
        if (c.captain) { for (int k = 0; k < Native950PortState.SHIPS && berth < 0; k++) if (s.roster[seat(k)].item == 0) berth = seat(k); if (berth < 0 && s.roster[24].item == 0) berth = 24; }
        if (berth < 0) for (int i = 0; i < Native950PortState.ROSTER && berth < 0; i++) if (i % 6 != 0 && s.roster[i].item == 0) berth = i;
        if (berth < 0) return "There is no room for another crewman.";
        pay(s, c.cost1Type, c.cost1, c.cost2Type, c.cost2);
        if (c.captain) { seatCaptain(s, berth, c.item, s.captains[6], s.hireWord[slot]); s.captains[6].clear(); s.hire[3] = 0; }
        else {
            Member m = s.roster[berth]; m.item = c.item; m.word = s.hireWord[slot] & 0x1ffffff; m.assigned = false;
            s.hire[slot] = 0;
            if (s.crewRerolls > 0) { s.crewRerolls--; rollHire(s, slot); }
        }
        save(p); return null;
    }

    public static String dismiss(Player p, int slot) {
        Native950PortState s = port(p);
        if (slot < 0 || slot >= Native950PortState.ROSTER || s.roster[slot].item == 0) return "There is nobody there.";
        int ship = shipOfSlot(slot);
        if (ship >= 0 && s.roster[slot].assigned && s.ships[ship].atSea()) return "You cannot dismiss a crewman who is away at sea.";
        remove(s, s.roster[slot]); save(p); return null;
    }

    /** Moves roster slot {@code from} onto ship {@code ship} (0..3), seat 0 captain or 1..5 crew; ship -1 unassigns them.
     *  Whoever held the target seat moves to the vacated slot, unassigned (inventory 677 layout: slot = ship berth). */
    public static String assign(Player p, int from, int ship, int seat) {
        Native950PortState s = port(p);
        if (from < 0 || from >= Native950PortState.ROSTER || s.roster[from].item == 0) return "There is nobody there.";
        Member m = s.roster[from];
        int oldShip = shipOfSlot(from);
        if (oldShip >= 0 && m.assigned && s.ships[oldShip].atSea()) return "That crewman is away at sea.";
        if (ship < 0) { m.assigned = false; save(p); return null; }
        boolean captain = isCaptain(m.item);
        if (ship >= s.officeShips()) return "You do not have a ship in this port bay.";
        if (seat < 0 || seat > 5) return "There is no such seat.";
        if (s.ships[ship].atSea() || s.ships[ship].returned) return "That ship is not in port.";
        if (captain != (seat == 0)) return captain ? "Captains can only take the captain's seat." : "Only a captain can take that seat.";
        if (!captain && captainOf(s, ship) == null) return "Assign a captain to this ship first.";
        int target = seat(ship) + seat;
        if (target != from) {
            swap(s, from, target);
            Member displaced = s.roster[from];
            if (displaced.item != 0) displaced.assigned = false;
        }
        s.roster[target].assigned = true;
        save(p); return null;
    }
    static void swap(Native950PortState s, int a, int b) {
        Member x = s.roster[a], y = s.roster[b];
        int item = x.item, word = x.word; boolean as = x.assigned;
        x.item = y.item; x.word = y.word; x.assigned = y.assigned;
        y.item = item; y.word = word; y.assigned = as;
    }

    // ------------------------------------------------------------------ ship parts

    public static boolean partUnlocked(Native950PortState s, int hotspot, int index) {
        int h = hotspot == 3 ? 2 : hotspot;
        return h >= 1 && h <= 5 && (s.unlocked[h] & 1 << index) != 0;
    }
    public static String unlockPart(Player p, int hotspot, int index) {
        Native950PortState s = port(p);
        Part part = Native950PortData.part(hotspot, index);
        if (part == null) return "That part does not exist.";
        if (partUnlocked(s, hotspot, index)) return "You have already unlocked that part.";
        if (!canPay(s, part.cost1Type, part.cost1, part.cost2Type, part.cost2)) return "You need " + costText(part.cost1Type, part.cost1, part.cost2Type, part.cost2) + " to unlock the " + part.name + ".";
        pay(s, part.cost1Type, part.cost1, part.cost2Type, part.cost2);
        int h = hotspot == 3 ? 2 : hotspot;
        s.unlocked[h] |= 1 << index; s.partsUnlockedCount++;
        save(p); return null;
    }
    public static String equipPart(Player p, int ship, int hotspot, int index) {
        Native950PortState s = port(p);
        if (ship < 0 || ship >= s.officeShips()) return "You do not have a ship in this port bay.";
        if (Native950PortData.part(hotspot, index) == null) return "That part does not exist.";
        if (!partUnlocked(s, hotspot, index)) return "You have not unlocked that part.";
        if (s.ships[ship].atSea()) return "You cannot refit a ship that is at sea.";
        s.ships[ship].parts[hotspot] = index; save(p); return null;
    }

    // ------------------------------------------------------------------ port score (wiki "Player-owned port/Rewards")

    public static int portScore(Native950PortState s) {
        long score = Math.min(6_000_000L, s.distance) / 5000;
        score += 3L * s.scrollsFound;
        for (int b = Native950PortState.B_BAR; b <= Native950PortState.B_WAREHOUSE; b++) score += 10L * Native950PortBuildings.tier(b, s.buildings[b]);
        score += 5L * s.partsUnlockedCount;
        score += 50L * Integer.bitCount(s.metAdventurers);
        score += 20L * s.storiesDone + 10L * Math.min(18, s.cluesFound);
        return (int) Math.min(Integer.MAX_VALUE, score);
    }
}
