package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.player.Player;

/**
 * SKILLS11 construction: the Fort Forinthry system module (module id 165, the construction agent's reserved id; save budget
 * 0 - the fort's state lives in feature tag 135, not tag 40). It only routes: the blueprints table (125059 "Check plans"),
 * the Construction hotspot multilocs ("Build" on 125060 / 125061 forms), the Workshop sawmill multiloc (125240 -> 125052),
 * login varbit publication and the optimal-hotspot timer. All logic is in {@link Native950ConstructionFort}.
 */
final class Native950BSysFortForinthry implements Native950BossModule {
    static final String KEY = "sys:fort-forinthry";
    /** The Workshop's sawmill is a multiloc (varbit 52502, both forms 125052 "Sawmill"). */
    static final int SAWMILL_MULTILOC = 125240;

    @Override public String key() { return KEY; }

    @Override public int[] objectIds() {
        int[] base = Native950ConstructionFort.objectIds(), spots = Native950ConstructionContracts.objectIds();
        int[] ids = java.util.Arrays.copyOf(base, base.length + 3 + spots.length);
        ids[base.length] = SAWMILL_MULTILOC;
        ids[base.length + 1] = Native950ConstructionPortableSawmill.OBJECT;
        ids[base.length + 2] = Native950ConstructionFortBenefits.LOG_PILE_MULTILOC; // SKILLS11P2: Grove log pile
        System.arraycopy(spots, 0, ids, base.length + 3, spots.length);
        return ids;
    }
    @Override public int[] npcIds() {
        int[] agents = Native950ConstructionContracts.AGENTS, fort = Native950ConstructionFortBenefits.NPC_IDS;
        int[] ids = java.util.Arrays.copyOf(agents, agents.length + fort.length);
        System.arraycopy(fort, 0, ids, agents.length, fort.length);
        return ids;
    }

    // ---- SKILLS11P2: fort NPCs (placed once, shown with their building), Aster's rested experience
    @Override public int populateRegion(int region) { return Native950ConstructionFortBenefits.populateRegion(region); }
    @Override public boolean isAuthoredRow(int npcId, int x, int y, int plane) { return Native950ConstructionFortBenefits.isAuthoredRow(npcId, x, y, plane); }
    @Override public void worldCleared() { Native950ConstructionFortBenefits.worldCleared(); }
    @Override public boolean visible(Player viewer, com.rs.game.npc.NPC n) { return Native950ConstructionFortBenefits.visible(viewer, n); }
    private static boolean aster(Player p, com.rs.game.npc.NPC n, int option) {
        if (n == null || n.getId() != Native950ConstructionFortBenefits.ASTER || !Native950ConstructionFortBenefits.visible(p, n)) return false;
        String op = n.getNative950MenuOption(option);
        return "Bonus".equalsIgnoreCase(op) || "Talk to".equalsIgnoreCase(op);
    }
    @Override public int[] itemIds() { return new int[] { Native950ConstructionContracts.CONTRACT_ITEM, Native950ConstructionPlankBox.ITEM, Native950ConstructionPortableSawmill.ITEM }; }

    // ---- Construction Contracts: estate agents' "Contracts" and "Shop", the contract item, the plank box
    @Override public boolean handlesNpc(Player p, com.rs.game.npc.NPC n, int option) {
        if (aster(p, n, option)) return true;
        if (n == null || !Native950ConstructionContracts.isAgent(n.getId())) return false;
        String op = n.getNative950MenuOption(option);
        return "Contracts".equalsIgnoreCase(op) || "Shop".equalsIgnoreCase(op);
    }
    @Override public void interactNpc(Player p, com.rs.game.npc.NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        if (aster(p, n, option)) { if ("Bonus".equalsIgnoreCase(n.getNative950MenuOption(option))) Native950ConstructionFortBenefits.openAster(p); else Native950ConstructionFortBenefits.talkAster(p); return; }
        if ("Shop".equalsIgnoreCase(n.getNative950MenuOption(option))) Native950ConstructionContracts.openShop(p, n);
        else Native950ConstructionContracts.assign(p);
    }
    @Override public boolean handlesItem(Player p, int id, String option) {
        return (id == Native950ConstructionContracts.CONTRACT_ITEM && "Read".equalsIgnoreCase(option)) || Native950ConstructionPlankBox.handlesItem(id, option)
                || (id == Native950ConstructionPortableSawmill.ITEM && "Deploy".equalsIgnoreCase(option));
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id == Native950ConstructionContracts.CONTRACT_ITEM) Native950ConstructionContracts.read(p);
        else if (Native950ConstructionPlankBox.handlesItem(id, option)) Native950ConstructionPlankBox.use(p, option);
        else if (id == Native950ConstructionPortableSawmill.ITEM) Native950ConstructionPortableSawmill.deploy(p, slot);
    }

    @Override public boolean matches(WorldObject o, int clickedId, Player p) {
        if (o == null) return false;
        if (o.getId() == SAWMILL_MULTILOC) return clickedId == Native950Sawmill.FORT_SAWMILL;
        if (o.getId() == Native950ConstructionFortBenefits.LOG_PILE_MULTILOC) return clickedId == Native950ConstructionFortBenefits.LOG_PILE && Native950ConstructionFortAmenities.drawn(p, o) == clickedId;
        if (Native950ConstructionContracts.spot(o.getId()) != null)
            return Native950ConstructionContracts.pending(p, o) && clickedId == Native950ConstructionContracts.spaceForm(o.getId());
        return Native950ConstructionFort.isHotspot(o.getId()) && clickedId == Native950ConstructionFort.shownForm(p, o);
    }

    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null || option != 1) return false;
        if (o.getId() == Native950ConstructionFort.BLUEPRINTS || o.getId() == Native950ConstructionPortableSawmill.OBJECT) return true;
        if (o.getId() == Native950ConstructionFortBenefits.LOG_PILE_MULTILOC) return Native950ConstructionFortAmenities.drawn(p, o) == Native950ConstructionFortBenefits.LOG_PILE;
        if (Native950ConstructionContracts.spot(o.getId()) != null) return Native950ConstructionContracts.pending(p, o);
        return Native950ConstructionFort.isHotspot(o.getId()) && Native950ConstructionFort.hotspotShown(p, o);
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (o.getId() == Native950ConstructionFort.BLUEPRINTS) Native950ConstructionFort.openTable(p, o);
        else if (o.getId() == Native950ConstructionPortableSawmill.OBJECT) Native950ConstructionPortableSawmill.open(p, o);
        else if (o.getId() == Native950ConstructionFortBenefits.LOG_PILE_MULTILOC) Native950ConstructionFortBenefits.depositLogs(p);
        else if (Native950ConstructionContracts.spot(o.getId()) != null) Native950ConstructionContracts.openRepair(p, o);
        else Native950ConstructionFort.build(p, o);
    }

    @Override public void onLogin(Player p) { Native950ConstructionFort.publish(p); Native950ConstructionContracts.publish(p); Native950ConstructionPlankBox.publish(p); Native950ConstructionFortAmenities.publish(p); Native950ConstructionFortBenefits.login(p, Native950ConstructionFortBenefits.now()); }
    @Override public void onLogout(Player p) { Native950ConstructionFort.forget(p); Native950ConstructionContracts.forget(p); Native950ConstructionPlankBox.forget(p); Native950ConstructionFortAmenities.forget(p); Native950ConstructionFortBenefits.logout(p, Native950ConstructionFortBenefits.now()); }
    @Override public void playerTick(Player p) { Native950ConstructionFort.tick(p); Native950ConstructionFortBenefits.tick(p); }
    @Override public String describe(Player p) {
        Native950ConstructionFort.State s = Native950ConstructionFort.state(p);
        return "fort active=" + s.active() + " progress=" + s.progress() + " perfect=" + s.perfect();
    }
}
