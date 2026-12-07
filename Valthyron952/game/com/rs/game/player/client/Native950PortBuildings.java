package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * Port buildings, totems, icons and portals (RS3 wiki "Player-owned port/Buildings", fetched 27 Sep 2026): names,
 * costs, effects and the upgrade order. Each building's saved value is the row of its wiki table; rows are grouped in
 * tiers - an upgrade buys any row of the next tier (or another row of the current tier, paying again). Totem, icon
 * and portal hotspots hold the chosen type (0 = empty / standard); replacing one costs the full price again (wiki).
 */
public final class Native950PortBuildings {
    private Native950PortBuildings() { }

    public static final class Row {
        public final String name, effect; public final int type1, cost1, type2, cost2;
        Row(String name, String effect, int type1, int cost1, int type2, int cost2) { this.name = name; this.effect = effect; this.type1 = type1; this.cost1 = cost1; this.type2 = type2; this.cost2 = cost2; }
    }
    private static Row r(String name, String effect, int t1, int c1, int t2, int c2) { return new Row(name, effect, t1, c1, t2, c2); }
    private static Row r(String name, String effect, int t1, int c1) { return new Row(name, effect, t1, c1, 0, 0); }
    // Resource indices: 1 chimes, 2 bamboo, 3 gunpowder, 4 slate, 5 cherrywood, 6 jade, 7 steel, 8 terracotta, 9 azure.
    static final Row[] BAR = {
        r("Dilapidated bar", "No bonus", 0, 0),
        r("Refitted bar", "Boosts port attractiveness for higher quality captains by 2%", 2, 120),
        r("Renovated bar", "Boosts port attractiveness for higher quality captains by 3%<br>Boosts port attractiveness for adventurers by 2%", 2, 600, 4, 1000),
        r("Refurbished bar", "Boosts port attractiveness for higher quality captains by 5%<br>Boosts port attractiveness for adventurers by 3%", 4, 1000, 5, 2000),
        r("Sinister bar", "Captains +5%, adventurers +3%, combat and morale captains +2%", 5, 3000, 6, 5000),
        r("Nautical bar", "Captains +5%, adventurers +3%, seafaring and speed captains +2%", 5, 3000, 6, 5000),
        r("Luxurious bar", "Captains +5%, adventurers +5%", 5, 3000, 6, 5000),
        r("Opulent bar", "7% chance to attract higher quality captains<br>5% bonus chance to attract adventurers", 8, 5000, 7, 5000),
        r("Malevolent bar", "10% combat or morale captains, 7% higher quality captains, 6% adventurers", 9, 5000),
        r("Maritime bar", "10% seafaring or speed captains, 7% higher quality captains, 6% adventurers", 9, 5000),
        r("Ostentatious bar", "8% higher quality captains, 8% adventurers", 9, 5000)};
    static final int[] BAR_TIER = {0, 1, 2, 3, 4, 4, 4, 5, 6, 6, 6};
    static final Row[] OFFICE = {
        r("Dilapidated office", "No bonus", 0, 0),
        r("Refitted office", "Unlocks an additional ship slot.", 2, 150),
        r("Renovated office", "Unlocks an additional ship slot.", 2, 3000, 4, 4000),
        r("Refurbished office", "Unlocks an additional ship slot.", 5, 8000, 6, 10000)};
    static final Row[] WORKSHOP = {
        r("Dilapidated workshop", "No bonus (building is nonfunctional)", 0, 0),
        r("Refitted workshop", "Bank chest access. Allows you to make reward items in your workshop. +5% workshop XP.", 2, 2000, 4, 500),
        r("Renovated workshop", "Increases XP earned from workshop skill locations by 10%.", 5, 3000, 6, 6000),
        r("Refurbished workshop", "Increases XP earned from workshop skill locations by 15%.", 5, 5000, 7, 10000),
        r("Revamped workshop", "Increases XP earned from workshop skill locations by 20%.", 9, 20000)};
    static final Row[] LODGINGS = {
        r("Dilapidated lodgings", "No bonus", 0, 0),
        r("Refitted lodgings", "Boosts port attractiveness for higher quality crew by 2%", 3, 1500),
        r("Renovated lodgings", "Boosts port attractiveness for higher quality crew by 4%", 2, 1000, 4, 3000),
        r("Daredevil lodgings", "Crew quality +5%, superior speed crew +2%", 2, 2000, 5, 3000),
        r("Cutthroat lodgings", "Crew quality +5%, superior combat crew +2%", 7, 6000, 4, 3000),
        r("Nautical lodgings", "Crew quality +5%, superior seafaring crew +2%", 7, 6000, 4, 3000),
        r("Luxurious lodgings", "Crew quality +5%, superior morale crew +3%", 7, 6000, 4, 3000),
        r("Fearless lodgings", "Crew quality +7%, superior morale crew +3%", 9, 10000),
        r("Swashbuckler lodgings", "Crew quality +7%, superior combat crew +3%", 9, 10000),
        r("Mariner lodgings", "Crew quality +7%, superior seafaring crew +3%", 9, 10000)};
    static final int[] LODGINGS_TIER = {0, 1, 2, 3, 4, 4, 4, 5, 5, 5};
    static final Row[] SHIPWRIGHT = {
        r("Dilapidated shipwright", "No bonus", 0, 0),
        r("Refitted shipwright", "Boosts ship stats by 2%", 2, 100),
        r("Renovated shipwright", "Boosts ship stats by 3%", 3, 2000),
        r("Nautical shipwright", "Boost ship stats by 3% and Seafaring by an additional 2%.", 5, 5000),
        r("Warship shipwright", "Boost ship stats by 3% and Combat by an additional 2%.", 7, 6000, 6, 3000),
        r("Luxurious shipwright", "Boost ship stats by 3% and Morale by an additional 2%.", 7, 6000, 6, 3000),
        r("Sleek shipwright", "Boost ship stats by 3% and Speed by an additional 2%.", 7, 6000, 6, 3000),
        r("Ostentatious shipwright", "Boost ship stats by 5% and Morale by an additional 3%.", 9, 10000),
        r("Battleship shipwright", "Boost ship stats by 5% and Combat by an additional 3%.", 9, 10000),
        r("Maritime shipwright", "Boost ship stats by 5% and Seafaring by an additional 3%.", 9, 10000)};
    static final int[] SHIPWRIGHT_TIER = {0, 1, 2, 3, 3, 3, 3, 4, 4, 4};
    static final Row[] WAREHOUSE = {
        r("Dilapidated warehouse", "Boosts chime rewards by 2%", 0, 0),
        r("Refitted warehouse", "Chimes +3%, bamboo +5%", 1, 200, 2, 80),
        r("Renovated warehouse", "Chimes +4%, bamboo +10%, gunpowder +5%", 1, 1200, 3, 500),
        r("Refurbished warehouse", "Chimes +5%, bamboo and gunpowder +10%, slate +5%", 1, 2000, 4, 1000),
        r("Spacious warehouse", "Chimes +6%, bamboo, gunpowder and slate +10%, cherrywood +5%", 1, 3000, 5, 2000),
        r("Pristine warehouse", "Chimes +7%, bamboo to cherrywood +10%, jade +5%", 1, 8000, 6, 4000),
        r("Imperial warehouse", "Chimes +8%, bamboo to jade +10%, stainless steel +5%", 7, 10000, 1, 15000),
        r("Dynastic warehouse", "Chimes +9%, bamboo to steel +10%, terracotta +5%", 8, 15000, 1, 25000),
        r("Sovereign warehouse", "Chimes +10%, bamboo to terracotta +10%, azure +5%", 9, 20000, 1, 50000)};
    /** Totem types 1..6 (hotspots 1..4): 3,000 jade and 2,000 cherrywood each. */
    static final String[] TOTEMS = {"Empty hotspot", "Telescope", "Parrot", "Cherry tree", "Pandora's Box", "Jade statue", "Map table"};
    static final String[] TOTEM_EFFECTS = {"", "Increases the chance of receiving scroll voyages.", "Increases the chance of receiving XP voyages.",
            "Increases the amount of resources rewarded from a voyage.", "Increases the chance of receiving a random event in the port.",
            "Increases the chance of receiving trade good voyages.", "Increases the chance of receiving clue voyages and gives clue hints."};
    /** Icon types 1..12 = adventurers (enum 1626 order); 1,000 chimes each; need the adventurer's skill at 90. */
    static final String[] ICONS = {"Empty hotspot", "Whale skull trophy", "Mammoth head", "Occult artefact", "Human skull", "Stocks",
            "Saradominist symbol", "Trap", "Cooking pot", "Ornate arch", "Torn bag", "Butterfly", "Tengu mask"};
    static final Row[] PORTALS = {
        r("Standard portal", "Cosmetic", 0, 0), r("Ornate portal", "Cosmetic", 2, 250), r("Nautical portal", "Cosmetic", 3, 1000),
        r("Mystical portal", "Cosmetic", 4, 2000), r("Skeletal portal", "Cosmetic", 5, 5000), r("Jade portal", "Cosmetic", 6, 15000),
        r("Terracotta portal", "Cosmetic", 8, 20000), r("Legendary portal", "Cosmetic", 9, 25000)};

    public static Row[] rows(int building) {
        switch (building) {
            case Native950PortState.B_BAR: return BAR;
            case Native950PortState.B_OFFICE: return OFFICE;
            case Native950PortState.B_WORKSHOP: return WORKSHOP;
            case Native950PortState.B_LODGINGS: return LODGINGS;
            case Native950PortState.B_SHIPWRIGHT: return SHIPWRIGHT;
            case Native950PortState.B_WAREHOUSE: return WAREHOUSE;
            case Native950PortState.B_PORTAL: return PORTALS;
            default: return null;
        }
    }
    /** Upgrade tier of a building row (the number of upgrades bought to reach it). */
    public static int tier(int building, int row) {
        if (row <= 0) return 0;
        switch (building) {
            case Native950PortState.B_BAR: return row < BAR_TIER.length ? BAR_TIER[row] : 0;
            case Native950PortState.B_LODGINGS: return row < LODGINGS_TIER.length ? LODGINGS_TIER[row] : 0;
            case Native950PortState.B_SHIPWRIGHT: return row < SHIPWRIGHT_TIER.length ? SHIPWRIGHT_TIER[row] : 0;
            default: return row;
        }
    }
    public static String name(int building, int row) {
        Row[] rows = rows(building);
        if (rows != null) return row >= 0 && row < rows.length ? rows[row].name : "?";
        if (building >= Native950PortState.B_TOTEM1 && building <= Native950PortState.B_TOTEM4) return row >= 0 && row < TOTEMS.length ? TOTEMS[row] : "?";
        if (building >= Native950PortState.B_ICON1 && building <= Native950PortState.B_ICON3) return row >= 0 && row < ICONS.length ? ICONS[row] : "?";
        return "?";
    }

    /** Why {@code row} cannot be bought for {@code building} now (null = it can). */
    public static String cannotBuild(Player p, Native950PortState s, int building, int row) {
        String tutorial = Native950PortTutorial.buildRefusal(s, building); // pass 2: only the tutorial's lesson building
        if (tutorial != null) return tutorial;
        int current = s.buildings[building];
        if (building >= Native950PortState.B_TOTEM1 && building <= Native950PortState.B_TOTEM4) {
            if (row < 1 || row >= TOTEMS.length) return "There is no such totem.";
            if (current == row) return "That totem is already built there.";
            return Native950Port.canPay(s, 6, 3000, 5, 2000) ? null : "You need 3000 jade and 2000 cherrywood to build a totem.";
        }
        if (building >= Native950PortState.B_ICON1 && building <= Native950PortState.B_ICON3) {
            if (row < 1 || row >= ICONS.length) return "There is no such icon.";
            if (current == row) return "That icon is already built there.";
            if (p != null && p.getSkills().getLevelForXp(Native950PortData.ADVENTURER_SKILL[row]) < 90) return "You need level 90 " + com.rs.game.player.Skills.SKILL_NAME[Native950PortData.ADVENTURER_SKILL[row]] + " to attract that adventurer.";
            if ((s.metAdventurers & 1 << row) == 0) return "You have not met that adventurer yet.";
            return Native950Port.canPay(s, 1, 1000, 0, 0) ? null : "You need 1000 chimes to build an icon.";
        }
        Row[] rows = rows(building);
        if (rows == null || row < 0 || row >= rows.length) return "There is no such upgrade.";
        if (row == current) return "You have already built that.";
        if (building == Native950PortState.B_PORTAL) return Native950Port.canPay(s, rows[row].type1, rows[row].cost1, rows[row].type2, rows[row].cost2) ? null : "You cannot afford that portal.";
        int have = tier(building, current), want = tier(building, row);
        if (want != have + 1 && want != have) return "You must build the earlier upgrades first.";
        if (building == Native950PortState.B_WORKSHOP && Native950Port.unlockedRegion(s) < 3) return "The workshop can only be built once your ships have reached the Hook.";
        Row r = rows[row];
        if (!Native950Port.canPay(s, r.type1, r.cost1, r.type2, r.cost2)) return "You need " + Native950Port.costText(r.type1, r.cost1, r.type2, r.cost2) + " to build the " + r.name.toLowerCase() + ".";
        return null;
    }

    public static String build(Player p, int building, int row) {
        Native950PortState s = Native950Port.port(p);
        if (building < 0 || building > Native950PortState.B_PORTAL) return "There is no such building.";
        String why = cannotBuild(p, s, building, row);
        if (why != null) return why;
        if (building >= Native950PortState.B_TOTEM1 && building <= Native950PortState.B_TOTEM4) Native950Port.pay(s, 6, 3000, 5, 2000);
        else if (building >= Native950PortState.B_ICON1 && building <= Native950PortState.B_ICON3) Native950Port.pay(s, 1, 1000, 0, 0);
        else { Row r = rows(building)[row]; Native950Port.pay(s, r.type1, r.cost1, r.type2, r.cost2); }
        s.buildings[building] = row;
        Native950Port.save(p);
        if (p != null) Native950PortTutorial.built(p, s, building); // pass 2
        return null;
    }
}
