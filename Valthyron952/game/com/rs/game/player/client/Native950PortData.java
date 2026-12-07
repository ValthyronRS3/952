package com.rs.game.player.client;

import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.game.player.Skills;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Player-owned port definitions read from the 950 cache (RS3 wiki "Player-owned port", "Player-owned port/Standard
 * voyages", "/Ship parts", "/Captains and crew", fetched 27 Sep 2026). Every voyage, ship part, crew member and trait
 * comes from the client's own tables so the server and the port interfaces agree on ids:
 *
 * <ul>
 *   <li>Voyages: enum 1022 (voyage id -> struct). Struct params: 2365 name, 2366 type (1 standard, 2 island discovery,
 *       4 experience, 5 scroll, 6 story, 7 trait, 8 trade goods, 9 barmaid's tip, 10 clue, 11 hidden, 12 unique,
 *       13 dry dock), 2367 distance x10, 2368 voyage speed, 3055 distance that unlocks the voyage's region,
 *       3056/3057/3058 morale/combat/seafaring adversity, 3059 length percent of the region's distance,
 *       3060..3065 up to three (reward type, amount) pairs, 3066..3068 adventurers.</li>
 *   <li>Ship parts: enums 1010 hulls, 1011 deck items, 1012 rudders, 1013 rams/figureheads. Params 662 name,
 *       664 speed, 665 morale, 684 combat, 688 seafaring, 701/702 and 703/704 the unlock cost (resource, amount).</li>
 *   <li>Crew and captains are objects (enum 2171 crew, 2173 captains, 2174 ship supplies): params 3078 index,
 *       3079 captain tier / supply flag, 3080 sprite, 3081 speed, 3082 morale, 3083 combat, 3084 seafaring,
 *       3093/3094 and 3095/3096 hire cost, 3101 solidarity, 3102 golem (staunch), 3103 island unit (rallying cry),
 *       3105 good fortune, 3107 merchant percent, 3108 resurrects.</li>
 *   <li>Traits: enum 2175 (trait id -> struct): 3081..3084 stat change, 3085..3088 ship percent, 3090 name,
 *       3055 distance needed.</li>
 * </ul>
 *
 * Region table (distance to unlock, resource) is the wiki "Regions" table; the eight regions map to resources
 * 2 (bamboo) .. 9 (azure), resource 1 is chimes.
 */
public final class Native950PortData {
    private Native950PortData() { }

    public static final int VOYAGE_ENUM = 1022, HULL_ENUM = 1010, DECK_ENUM = 1011, RUDDER_ENUM = 1012, RAM_ENUM = 1013;
    public static final int CREW_ENUM = 2171, CAPTAIN_ENUM = 2173, SUPPLY_ENUM = 2174, TRAIT_ENUM = 2175;
    public static final int RESOURCE_NAME_ENUM = 1025, REWARD_NAME_ENUM = 2164, ADVENTURER_ENUM = 1626;
    public static final int MALE_NAMES = 2195, FEMALE_NAMES = 5767, SURNAMES = 5768;

    // Voyage types (param 2366).
    public static final int T_STANDARD = 1, T_ISLAND = 2, T_XP = 4, T_SCROLL = 5, T_STORY = 6, T_TRAIT = 7, T_TRADE = 8,
            T_BARMAID = 9, T_CLUE = 10, T_HIDDEN = 11, T_UNIQUE = 12, T_DRYDOCK = 13;
    // Reward types (enum 1025).
    public static final int R_CHIMES = 1, R_RANDOM_RESOURCE = 10, R_BONES = 11, R_KOI = 17, R_RANDOM_GOODS = 18, R_XP = 19,
            R_SCROLL = 20, R_BONUS = 21, R_CREW = 22, R_SPECIAL = 23, R_TRAIT = 24, R_STORY = 25, R_ISLAND = 26, R_CLUE = 27,
            R_RATION = 28, R_KEG = 29, R_CRY = 30, R_WORLDBEARER = 31, R_TRAIT_REMOVAL = 32, R_GIFT_OF_GU = 33, R_KASEKI = 34, R_TSUBA = 35;

    /** Region index 1..8 (Arc..Shield): wiki "Regions" table. */
    public static final String[] REGION_NAMES = {"", "The Arc", "The Skull", "The Hook", "The Scythe", "The Bowl", "The Pincers", "The Loop", "The Shield"};
    public static final int[] REGION_DISTANCE = {0, 0, 5000, 40000, 140000, 450000, 1200000, 2300000, 4100000};
    public static final String[] RESOURCE_NAMES = {"", "Chimes", "Bamboo", "Gunpowder", "Black slate", "Cherrywood", "Jade",
            "Stainless steel", "Terracotta", "Azure"};
    public static final String[] GOODS_NAMES = {"", "Ancient bones", "Plate", "Spices", "Lacquer", "Chi globes", "Eastern pearls", "Koi scales"};
    /** Adventurers 1..12 (enum 1626) and the skill whose level 90 attracts them (wiki "Level requirements"). */
    public static final String[] ADVENTURERS = {"", "Whaler", "Biologist", "Occultist", "Assassin", "Convict", "Missionary",
            "Trapper", "Chef", "Architect", "Exile", "Memory", "Tengu"};
    public static final int[] ADVENTURER_SKILL = {-1, Skills.FISHING, Skills.HERBLORE, Skills.RUNECRAFTING, Skills.SLAYER,
            Skills.THIEVING, Skills.PRAYER, Skills.HUNTER, Skills.COOKING, Skills.CONSTRUCTION, Skills.DUNGEONEERING,
            Skills.DIVINATION, Skills.AGILITY};
    /** Experience voyage rewards by region (wiki "Player-owned port/Special voyages", Experience voyages). */
    public static final int[] XP_BY_REGION = {0, 0, 0, 20000, 25000, 30000, 35000, 40000, 45000};

    public static int regionOf(long distanceUnlock) {
        for (int r = 8; r >= 1; r--) if (distanceUnlock >= REGION_DISTANCE[r]) return r;
        return 1;
    }
    /** Highest region the total distance travelled unlocks. */
    public static int unlockedRegion(long travelled) { return regionOf(travelled); }

    public static final class Voyage {
        public final int id, struct, type, distance10, speed, regionDistance, morale, combat, seafaring, lengthPercent;
        public final int[] rewardType = new int[3], rewardAmount = new int[3], adventurers = new int[3];
        public final String name, description, recap;
        Voyage(int id, int struct, GeneralRequirementMap s) {
            this.id = id; this.struct = struct;
            name = s.getStringValue(2365); description = s.getStringValue(2369); recap = s.getStringValue(2370);
            type = s.getIntValue(2366); distance10 = s.getIntValue(2367); speed = s.getIntValue(2368);
            regionDistance = s.getIntValue(3055); morale = s.getIntValue(3056); combat = s.getIntValue(3057); seafaring = s.getIntValue(3058);
            lengthPercent = s.getValue(3059) == null ? 100 : s.getIntValue(3059);
            for (int i = 0; i < 3; i++) {
                rewardType[i] = s.getIntValue(3060 + i * 2); rewardAmount[i] = s.getIntValue(3061 + i * 2);
                adventurers[i] = s.getIntValue(3066 + i);
            }
        }
        public int region() { return regionOf(regionDistance); }
        public int baseDistance() { return distance10 / 10; }
        /** Distance this voyage adds to the port's total (wiki "Distance travelled"): its length share of the base distance. */
        public int travelled() { return Math.max(0, baseDistance() * lengthPercent / 100); }
        public boolean hasAdventurer() { return adventurers[0] > 0; }
        public boolean involves(int adventurer) { for (int a : adventurers) if (a == adventurer) return true; return false; }
        public int adversity(int stat) { return stat == 0 ? morale : stat == 1 ? combat : seafaring; }
        @Override public String toString() { return id + ":" + name; }
    }

    public static final class Part {
        public final int hotspot, index, speed, morale, combat, seafaring, cost1Type, cost1, cost2Type, cost2;
        public final String name;
        Part(int hotspot, int index, GeneralRequirementMap s) {
            this.hotspot = hotspot; this.index = index; name = s.getStringValue(662);
            speed = s.getIntValue(664); morale = s.getIntValue(665); combat = s.getIntValue(684); seafaring = s.getIntValue(688);
            cost1Type = s.getIntValue(701); cost1 = s.getIntValue(702); cost2Type = s.getIntValue(703); cost2 = s.getIntValue(704);
        }
        public int stat(int i) { return i == 0 ? morale : i == 1 ? combat : i == 2 ? seafaring : speed; }
    }

    public static final class Crew {
        public final int item, index, tier, speed, morale, combat, seafaring, cost1Type, cost1, cost2Type, cost2;
        public final int solidarity, staunch, rallying, goodFortune, merchant, resurrects;
        public final boolean captain, supply;
        public final String name;
        Crew(int item, boolean captain, boolean supply) {
            this.item = item; this.captain = captain; this.supply = supply;
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(item);
            name = d.getName();
            index = param(d, 3078); tier = param(d, 3079); speed = param(d, 3081); morale = param(d, 3082); combat = param(d, 3083);
            seafaring = param(d, 3084); cost1Type = param(d, 3093); cost1 = param(d, 3094); cost2Type = param(d, 3095); cost2 = param(d, 3096);
            solidarity = param(d, 3101); staunch = param(d, 3102); rallying = param(d, 3103); goodFortune = param(d, 3105);
            merchant = param(d, 3107); resurrects = param(d, 3108);
        }
        /** Region the unit is recruited in: its second cost resource (2 bamboo = the Arc ... 9 azure = the Shield). */
        public int region() { return cost2Type >= 2 ? cost2Type - 1 : 1; }
        public int stat(int i) { return i == 0 ? morale : i == 1 ? combat : i == 2 ? seafaring : speed; }
    }

    public static final class Trait {
        public final int id, struct, tier, regionDistance, speed, morale, combat, seafaring, shipSpeed, shipMorale, shipCombat, shipSeafaring;
        public final String name, description;
        Trait(int id, int struct, GeneralRequirementMap s) {
            this.id = id; this.struct = struct; name = s.getStringValue(3090); description = s.getStringValue(3091);
            tier = s.getIntValue(3092); regionDistance = s.getIntValue(3055);
            speed = s.getIntValue(3081); morale = s.getIntValue(3082); combat = s.getIntValue(3083); seafaring = s.getIntValue(3084);
            shipSpeed = s.getIntValue(3085); shipMorale = s.getIntValue(3086); shipCombat = s.getIntValue(3087); shipSeafaring = s.getIntValue(3088);
        }
        public int stat(int i) { return i == 0 ? morale : i == 1 ? combat : i == 2 ? seafaring : speed; }
        public int shipPercent(int i) { return i == 0 ? shipMorale : i == 1 ? shipCombat : i == 2 ? shipSeafaring : shipSpeed; }
    }

    private static int param(ItemDefinitions d, int key) {
        if (d == null || d.clientScriptData == null) return 0;
        Object v = d.clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : 0;
    }

    private static volatile Tables tables;
    static final class Tables {
        final Map<Integer, Voyage> voyages = new LinkedHashMap<>();
        final Part[][] parts = new Part[6][]; // index 1 hull, 2 deck, 3 (unused, deck 2 shares 2), 4 rudder, 5 ram
        final Map<Integer, Crew> crew = new LinkedHashMap<>();
        final List<Crew> crewList = new ArrayList<>(), captains = new ArrayList<>(), supplies = new ArrayList<>();
        final Map<Integer, Trait> traits = new TreeMap<>();
        final String[] maleNames, femaleNames, surnames;
        Tables() {
            for (Map.Entry<Long, Object> e : sorted(VOYAGE_ENUM).entrySet()) {
                int id = e.getKey().intValue(); if (id <= 0 || !(e.getValue() instanceof Integer)) continue;
                int struct = (Integer) e.getValue(); GeneralRequirementMap s = GeneralRequirementMap.getMap(struct);
                if (s == null || s.getValues() == null) continue;
                voyages.put(id, new Voyage(id, struct, s));
            }
            int[] enums = {0, HULL_ENUM, DECK_ENUM, 0, RUDDER_ENUM, RAM_ENUM};
            for (int h = 1; h <= 5; h++) {
                if (enums[h] == 0) continue;
                List<Part> list = new ArrayList<>();
                for (Map.Entry<Long, Object> e : sorted(enums[h]).entrySet()) {
                    if (!(e.getValue() instanceof Integer)) continue;
                    list.add(new Part(h, e.getKey().intValue(), GeneralRequirementMap.getMap((Integer) e.getValue())));
                }
                parts[h] = list.toArray(new Part[0]);
            }
            parts[3] = parts[2];
            for (Object o : sorted(CREW_ENUM).values()) if (o instanceof Integer) { Crew c = new Crew((Integer) o, false, false); crew.put(c.item, c); crewList.add(c); }
            for (Object o : sorted(CAPTAIN_ENUM).values()) if (o instanceof Integer) { Crew c = new Crew((Integer) o, true, false); crew.put(c.item, c); captains.add(c); }
            for (Object o : sorted(SUPPLY_ENUM).values()) if (o instanceof Integer) { Crew c = new Crew((Integer) o, false, true); crew.put(c.item, c); supplies.add(c); }
            for (Map.Entry<Long, Object> e : sorted(TRAIT_ENUM).entrySet()) {
                int id = e.getKey().intValue(); if (id < 7 || !(e.getValue() instanceof Integer)) continue; // 1..6 are the "Captain" marker
                traits.put(id, new Trait(id, (Integer) e.getValue(), GeneralRequirementMap.getMap((Integer) e.getValue())));
            }
            maleNames = strings(MALE_NAMES); femaleNames = strings(FEMALE_NAMES); surnames = strings(SURNAMES);
        }
    }
    private static Map<Long, Object> sorted(int enumId) {
        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(enumId);
        return m == null || m.getValues() == null ? Collections.<Long, Object>emptyMap() : new TreeMap<>(m.getValues());
    }
    private static String[] strings(int enumId) {
        Map<Long, Object> m = sorted(enumId); int max = 0;
        for (Long k : m.keySet()) max = Math.max(max, k.intValue());
        String[] out = new String[max + 1];
        for (Map.Entry<Long, Object> e : m.entrySet()) out[e.getKey().intValue()] = String.valueOf(e.getValue());
        return out;
    }
    static Tables tables() {
        Tables t = tables;
        if (t == null) synchronized (Native950PortData.class) { if ((t = tables) == null) tables = t = new Tables(); }
        return t;
    }

    public static Voyage voyage(int id) { return tables().voyages.get(id); }
    /** Story recap shown when a story voyage succeeds (param 2370). */
    public static String voyageRecap(int id) { Voyage v = voyage(id); return v == null ? null : v.recap; }
    public static Map<Integer, Voyage> voyages() { return Collections.unmodifiableMap(tables().voyages); }
    /** Hotspot 1 hull, 2 deck 1, 3 deck 2 (same list as deck 1), 4 rudder, 5 ram. */
    public static Part[] parts(int hotspot) { return hotspot >= 1 && hotspot <= 5 ? tables().parts[hotspot] : new Part[0]; }
    public static Part part(int hotspot, int index) { Part[] p = parts(hotspot); return index >= 0 && index < p.length ? p[index] : null; }
    public static Crew crew(int item) { return tables().crew.get(item); }
    public static List<Crew> crewTypes() { return Collections.unmodifiableList(tables().crewList); }
    public static List<Crew> captainTypes() { return Collections.unmodifiableList(tables().captains); }
    public static Trait trait(int id) { return tables().traits.get(id); }
    public static Map<Integer, Trait> traits() { return Collections.unmodifiableMap(tables().traits); }
    public static String captainName(boolean female, int first, int last) {
        Tables t = tables(); String[] f = female ? t.femaleNames : t.maleNames;
        String a = first >= 0 && first < f.length && f[first] != null ? f[first] : "Captain";
        String b = last >= 0 && last < t.surnames.length && t.surnames[last] != null ? t.surnames[last] : "";
        return (a + " " + b).trim();
    }
    static int maleNameCount() { return tables().maleNames.length; }
    static int femaleNameCount() { return tables().femaleNames.length; }
    static int surnameCount() { return tables().surnames.length; }

    /** Checks that the cache tables this module is built on still say what the code assumes. */
    public static void verifyCacheBindings() {
        Tables t = tables();
        Voyage basics = t.voyages.get(415);
        if (basics == null || !"The Basics".equals(basics.name) || basics.type != T_STANDARD || basics.speed != 400)
            throw new IllegalStateException("Ports voyage enum 1022 changed (The Basics)");
        if (t.parts[1].length != 15 || !"Barnacled Hull".equals(t.parts[1][0].name) || t.parts[2].length != 23
                || t.parts[4].length != 9 || t.parts[5].length != 15) throw new IllegalStateException("Ports ship part enums changed");
        Crew stowaway = t.crew.get(26199);
        if (stowaway == null || !"Stowaway".equals(stowaway.name) || stowaway.combat != 70)
            throw new IllegalStateException("Ports crew object params changed");
        if (t.captains.size() != 20 || t.crewList.size() != 58) throw new IllegalStateException("Ports crew enums changed");
        Trait eager = t.traits.get(7);
        if (eager == null || !"Eager".equals(eager.name) || eager.morale != 40) throw new IllegalStateException("Ports trait enum 2175 changed");
    }

    /** Names for the reward icons (enum 1025). */
    public static String rewardName(int type) {
        Object v = RS3ClientScriptMap.getMap(RESOURCE_NAME_ENUM).getValue(type);
        return v == null ? "reward" : String.valueOf(v);
    }
}
