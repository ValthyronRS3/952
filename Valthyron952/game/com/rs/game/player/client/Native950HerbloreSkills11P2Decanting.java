package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;

import java.util.List;

/**
 * SKILLS11P2 herblore: the decanting extras of the RS3 wiki's Decanting table (read 29 Sep 2026) on top of the pass-1
 * NPC decanting ({@link Native950HerbloreDecanting}): barbarian mixes, powerbursts, calquat kegs (4-dose option only) and ogre
 * flasks, plus the fee "2 coins or its current median Grand Exchange price, whichever costs more".
 */
final class Native950HerbloreSkills11P2Decanting {
    private Native950HerbloreSkills11P2Decanting() { }

    /** Powerburst ladders, (4)-dose id first; the (3),(2),(1) doses follow at +2,+4,+6 (cache ids verified by name). */
    static final Object[][] POWERBURSTS = {{"Powerburst of acceleration", 49055}, {"Powerburst of sorcery", 49063}, {"Powerburst of feats", 49071},
            {"Powerburst of masterstroke", 49087}, {"Powerburst of vitality", 49095}, {"Powerburst of opportunity", 50880}};
    /** Calquat keg ladders: family, (1)-dose id of the fresh keg, (m1) id of the mature keg; doses step by 2. */
    static final Object[][] KEGS = {{"Dwarven stout", 5771, 5851}, {"Asgarnian ale", 5779, 5859}, {"Greenman's ale", 5787, 5867},
            {"Mind bomb", 5795, 5875}, {"Dragon bitter", 5803, 5883}, {"Moonlight mead", 5811, 5891}, {"Axeman's folly", 5819, 5899},
            {"Chef's delight", 5827, 5907}, {"Slayer's respite", 5835, 5915}, {"Cider", 5843, 5923}};
    /** Ogre flask ladders: family, (1)..(5) ids (step 2), the (6)-dose id. */
    static final Object[][] OGRE = {{"Ogre flask (Bandos)", 47612, 38400}, {"Ogre flask (sulphur)", 47623, 38401}, {"Ogre flask (salt water)", 47634, 38402},
            {"Ogre flask (thermal)", 47645, 38403}, {"Ogre flask (mud)", 47656, 38404}};

    static void extraLadders(List<Native950HerbloreDecanting.Ladder> vials, List<Native950HerbloreDecanting.Ladder> flasks) {
        for (Native950HerbloreMixes.Mix m : Native950HerbloreMixes.all().values())
            vials.add(new Native950HerbloreDecanting.Ladder(m.name, new int[]{m.one, m.two}, Native950HerbloreDecanting.VIAL, false));
        for (Object[] b : POWERBURSTS) {
            int four = (Integer) b[1];
            vials.add(new Native950HerbloreDecanting.Ladder((String) b[0], new int[]{four + 6, four + 4, four + 2, four}, Native950HerbloreDecanting.POWERBURST_VIAL, false));
        }
        for (Object[] k : KEGS) {
            int fresh = (Integer) k[1], mature = (Integer) k[2];
            Native950HerbloreDecanting.Ladder a = new Native950HerbloreDecanting.Ladder((String) k[0], new int[]{fresh, fresh + 2, fresh + 4, fresh + 6}, Native950HerbloreDecanting.CALQUAT_KEG, false);
            Native950HerbloreDecanting.Ladder b = new Native950HerbloreDecanting.Ladder(k[0] + " (mature)", new int[]{mature, mature + 2, mature + 4, mature + 6}, Native950HerbloreDecanting.CALQUAT_KEG, false);
            a.keg = true; b.keg = true;
            vials.add(a); vials.add(b);
        }
        for (Object[] o : OGRE) {
            int one = (Integer) o[1];
            flasks.add(new Native950HerbloreDecanting.Ladder((String) o[0], new int[]{one, one - 2, one - 4, one - 6, one - 8, (Integer) o[2]}, 0, true));
        }
    }

    /** Calquat kegs "will have to be provided by the player"; every other container can be bought from the NPC. */
    static boolean supplied(int container) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(container);
        int base = d != null && d.certTemplateId != -1 ? d.certId : container;
        return base != Native950HerbloreDecanting.CALQUAT_KEG;
    }

    /** Decanting: "2 coins or its current median Grand Exchange price, whichever costs more" per container supplied. */
    static int fee(int container) {
        long price = Native950GrandExchangeCatalog.guidePrice(container);
        return (int) Math.max(Native950HerbloreDecanting.VIAL_FEE, Math.min(Integer.MAX_VALUE / 1000, price));
    }

    static void verifyCacheBindings() {
        for (Object[] b : POWERBURSTS) {
            int four = (Integer) b[1];
            for (int d = 4; d >= 1; d--) name(four + (4 - d) * 2, b[0] + " (" + d + ")");
        }
        for (Object[] k : KEGS) {
            for (int d = 1; d <= 4; d++) {
                name((Integer) k[1] + (d - 1) * 2, k[0] + " (" + d + ")");
                // The cache spells the mature Slayer's respite keg "Slayer respite (m1)".
                name((Integer) k[2] + (d - 1) * 2, ("Slayer's respite".equals(k[0]) ? "Slayer respite" : k[0]) + " (m" + d + ")");
            }
        }
        for (Object[] o : OGRE) {
            for (int d = 1; d <= 5; d++) name((Integer) o[1] - (d - 1) * 2, o[0] + " (" + d + ")");
            name((Integer) o[2], o[0] + " (6)");
        }
        name(Native950HerbloreDecanting.POWERBURST_VIAL, "Powerburst vial"); name(Native950HerbloreDecanting.CALQUAT_KEG, "Calquat keg");
        name(Native950HerbloreDecanting.OGRE_FLASK, "Ogre flask (empty)");
    }
    private static void name(int id, String name) {
        ItemDefinitions d = Native950CacheItems.definition(id);
        if (d == null || !name.equals(d.name)) throw new IllegalStateException("Changed 950 decanting item " + id + " (" + name + "), got " + (d == null ? null : d.name));
    }
}
