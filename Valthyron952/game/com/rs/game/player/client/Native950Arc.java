package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Actions;

import java.util.LinkedHashSet;
import java.util.Set;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The Arc (big8 arc pass): one dispatcher over the Arc's NPCs, objects and items, reached through the boss seam
 * module {@code sys:the-arc} ({@link Native950BSysTheArc}), which gives it the router's NPC/object/item/button hooks,
 * region population, login and ticks without touching the shared router.
 *
 * <p>Parts: {@link Native950ArcTravel} (Sarim's Revenge, the travel map, journal and teletabs),
 * {@link Native950ArcPopulation} (the wiki-pinned standing NPCs), {@link Native950ArcChimes} (the currencies),
 * {@link Native950ArcMerchants} (commodity trade for chimes), {@link Native950ArcRewards} (Rosie, Boni),
 * {@link Native950ArcGathering} (the Arc's skilling nodes), {@link Native950ArcContracts} (Sojobo, Hubbub, Ling) and
 * {@link Native950ArcUncharted} (voyages).
 */
final class Native950Arc {
    static final int SHARKBORNE = 22959, AZALEA = 23529;

    private Native950Arc() { }

    // ------------------------------------------------------------------ indexes

    static int[] npcIds() {
        Set<Integer> ids = new LinkedHashSet<>();
        for (int id : Native950ArcPopulation.ids()) ids.add(id);
        ids.addAll(Native950ArcMerchants.table().keySet());
        for (int id : Native950ArcGathering.npcIds()) ids.add(id);
        for (int id : Native950ArcKami.npcIds()) ids.add(id);
        for (int id : Native950ArcCastaways.npcIds()) ids.add(id); // PASS 2: the castaways
        for (int id : Native950ArcInhabitants.npcIds()) ids.add(id); // PASS 2: the uncharted isles' inhabitants (contract kills)
        return toArray(ids);
    }

    static int[] objectIds() {
        Set<Integer> ids = new LinkedHashSet<>();
        ids.add(Native950ArcRewards.ROSIE_CRATE);
        for (int id : Native950ArcPortals.BASES) ids.add(id);
        ids.add(Native950ArcBerries.SPOT_A); ids.add(Native950ArcBerries.SPOT_B);
        for (int id : Native950ArcGathering.objectIds()) ids.add(id);
        for (int id : Native950ArcContracts.objectIds()) ids.add(id);
        for (int id : Native950ArcCastaways.objectIds()) ids.add(id); // PASS 2: the ten message-in-a-bottle multilocs
        for (int id : Native950ArcIsleFeatures.FEATURES) ids.add(id); // PASS 2: contract-only features
        for (int id : Native950ArcIsland.objectIds()) ids.add(id); // PASS 2: claimed-island customisations and the flag
        return toArray(ids);
    }

    static int[] itemIds() {
        Set<Integer> ids = new LinkedHashSet<>();
        ids.add(Native950ArcChimes.CHIMES); ids.add(Native950ArcChimes.TAIJITU); ids.add(Native950ArcTravel.JOURNAL);
        for (Native950ArcTravel.Island i : Native950ArcTravel.Island.values()) if (i.teletab > 0) ids.add(i.teletab);
        for (int id : Native950ArcGathering.itemIds()) ids.add(id);
        for (int id : Native950ArcContracts.itemIds()) ids.add(id);
        // PASS 2: contract contacts, banky crablets, the Arc XP lamps
        ids.add(Native950ArcJournal.CONTRACT_CONTACT); ids.add(Native950ArcJournal.BANKY_CRABLET);
        for (int id = Native950ArcLamps.SMALL; id <= Native950ArcLamps.HUGE; id++) ids.add(id);
        ids.add(Native950ArcLamps.HUNTER_LAMP); ids.add(Native950ArcLamps.FARMING_LAMP);
        for (int id = Native950ArcKamiLoot.FIRST_JAR; id <= Native950ArcKamiLoot.LAST_JAR; id++) ids.add(id);
        for (int id : Native950ArcCastaways.itemIds()) ids.add(id);
        for (int id : Native950ArcIsland.itemIds()) ids.add(id); // PASS 2: customisations ("Place")
        return toArray(ids);
    }

    private static int[] toArray(Set<Integer> set) { int[] out = new int[set.size()]; int i = 0; for (int v : set) out[i++] = v; return out; }

    // ------------------------------------------------------------------ NPCs

    static String label(NPC n, int option) {
        try { return n == null ? null : n.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return null; }
    }

    static boolean handlesNpc(Player p, NPC n, int option) {
        String label = label(n, option);
        if (label == null || "Attack".equalsIgnoreCase(label) || "Examine".equalsIgnoreCase(label)) return false;
        int id = n.getId();
        if (id == Native950ArcTravel.QUARTERMASTER) return true;
        if (id == Native950ArcRewards.ROSIE || id == Native950ArcRewards.BONI) return true;
        if (Native950ArcMerchants.isMerchant(id)) return "Trade".equalsIgnoreCase(label) || "Talk to".equalsIgnoreCase(label);
        if (Native950ArcContracts.isGiver(id)) return true;
        if (id == SHARKBORNE) return "Talk to".equalsIgnoreCase(label);
        if (id == Native950ArcBirds.ODD_BILLY) return "Talk to".equalsIgnoreCase(label); // PASS 2: Birds of the Arc, Iago
        if (Native950ArcCastaways.handlesNpc(n, label)) return true; // PASS 2
        if (Native950ArcKami.isKami(id)) return "Catch".equalsIgnoreCase(label);
        if (id == Native950ArcKami.SEAWORTH) return "Talk to".equalsIgnoreCase(label) || "Trade".equalsIgnoreCase(label);
        if (Native950ArcGathering.handlesNpc(n, label)) return true;
        return false;
    }

    static void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        String label = label(n, option);
        int id = n.getId();
        Native950FaceLock.lock(p, n);
        if (id == Native950ArcTravel.QUARTERMASTER) { Native950ArcTravel.quartermaster(p, n, option); return; }
        if (id == Native950ArcRewards.ROSIE) { Native950ArcRewards.rosie(p, n, option); return; }
        if (id == Native950ArcRewards.BONI) { Native950ArcRewards.boni(p, n, option); return; }
        if (id == Native950ArcBerries.ANI && "Talk to".equalsIgnoreCase(label) && Native950ArcBerries.aniReward(p)) return;
        if (id == Native950ArcKami.SEAWORTH && "Talk to".equalsIgnoreCase(label)) { Native950ArcKami.interact(p, n, label); return; } // PASS 2: kami reward before his shop
        if (Native950ArcMerchants.isMerchant(id)) {
            // PASS 2: "Trade" opens the retail shop screen (1265, chimes); "Talk to" is the merchant's conversation.

            if ("Trade".equalsIgnoreCase(label) && Native950ArcShop.trade(p, n)) return;
            Native950ArcMerchants.talk(p, n); return;
        }
        if (Native950ArcContracts.isGiver(id)) { Native950ArcContracts.interact(p, n, label); return; }
        if (id == SHARKBORNE) { sharkborne(p, n); return; }
        if (id == Native950ArcBirds.ODD_BILLY) { Native950ArcBirds.billy(p, n); return; }
        if (Native950ArcCastaways.isCastaway(id)) { Native950ArcCastaways.interact(p, n, label); return; } // PASS 2
        if (id == Native950ArcKami.SEAWORTH && "Trade".equalsIgnoreCase(label)) { Native950ArcShop.trade(p, n); return; } // PASS 2: Spirited Away
        if (Native950ArcKami.isKami(id) || id == Native950ArcKami.SEAWORTH) { Native950ArcKami.interact(p, n, label); return; }
        Native950ArcGathering.interactNpc(p, n, label);
    }

    /** Sharkborne hands out the Arc journal ("a book given to the player by Sharkborne on Waiko"). */
    private static void sharkborne(Player p, NPC n) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            boolean has = p.getInventory().containsItem(Native950ArcTravel.JOURNAL, 1) || p.getBank().getItem(Native950ArcTravel.JOURNAL) != null;
            if (has) return steps(say(SHARKBORNE, "Keep that journal close, Captain. It'll tell you what the Arc still has in store."));
            return steps(say(SHARKBORNE, "Welcome to Waiko! Take this journal - it keeps track of everything you do in the Arc."),
                    act(() -> {
                        if (!Native950Skilling.giveItem(p, Native950ArcTravel.JOURNAL, 1)) return steps(box("You need a free backpack space for the journal."));
                        return steps(item(Native950ArcTravel.JOURNAL, "Sharkborne hands you an Arc journal."));
                    }));
        }, () -> p.withinDistance(n, 4) && !n.hasFinished()));
    }

    // ------------------------------------------------------------------ objects

    static boolean acceptsObject(Player p, WorldObject o, int option) {
        if (o == null) return false;
        if (o.getId() == Native950ArcRewards.ROSIE_CRATE) return option == 1;
        if (Native950ArcPortals.isPortal(o)) return option == 1;
        if (Native950ArcCastaways.isBottleLoc(o)) return option == 1; // PASS 2: "Pick up"
        if (Native950ArcIsleFeatures.acceptsObject(o, option)) return true; // PASS 2
        if (Native950ArcIsland.isLoc(o.getId())) return Native950ArcIsland.acceptsObject(o, option); // PASS 2
        if (Native950ArcBerries.isSpot(o)) return Native950ArcBerries.acceptsObject(p, o, option);
        if (Native950ArcContracts.acceptsObject(o, option)) return true;
        return Native950ArcGathering.acceptsObject(p, o, option);
    }

    static void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (o.getId() == Native950ArcRewards.ROSIE_CRATE) { Native950ArcRewards.freeSupplies(p); return; }
        if (Native950ArcPortals.isPortal(o)) { Native950ArcPortals.use(p, o); return; }
        if (Native950ArcCastaways.isBottleLoc(o)) { Native950ArcCastaways.pickUp(p, o); return; }
        if (Native950ArcIsleFeatures.acceptsObject(o, option)) { Native950ArcIsleFeatures.use(p, o); return; }
        if (Native950ArcIsland.isLoc(o.getId())) { Native950ArcIsland.use(p, o, option); return; }
        if (Native950ArcBerries.isSpot(o)) { Native950ArcBerries.useObject(p, o, option); return; }
        if (Native950ArcContracts.acceptsObject(o, option)) { Native950ArcContracts.useObject(p, o, option); return; }
        Native950ArcGathering.useObject(p, o, option);
    }

    // ------------------------------------------------------------------ items

    static boolean handlesItem(Player p, int id, String option) {
        if (option == null) return false;
        if ((id == Native950ArcChimes.CHIMES || id == Native950ArcChimes.TAIJITU) && "Convert".equalsIgnoreCase(option)) return true;
        if (Native950ArcJournal.handlesItem(id, option)) return true; // PASS 2: journal, contract contacts, banky crablets, lamps
        if (Native950ArcCastaways.handlesItem(id, option)) return true; // PASS 2: messages in bottles, treasure maps
        if (Native950ArcIsland.handlesItem(id, option)) return true; // PASS 2: claimed-island customisations
        if (Native950ArcTravel.Island.byTeletab(id) != null) return "Break".equalsIgnoreCase(option);
        if (Native950ArcContracts.handlesItem(id, option)) return true;
        return Native950ArcGathering.handlesItem(id, option);
    }

    static void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option)) return;
        if (id == Native950ArcChimes.CHIMES || id == Native950ArcChimes.TAIJITU) { Native950ArcChimes.convert(p, slot, id); return; }
        if (Native950ArcJournal.handlesItem(id, option)) { Native950ArcJournal.use(p, slot, id, option); return; }
        if (Native950ArcCastaways.handlesItem(id, option)) { Native950ArcCastaways.useItem(p, slot, id, option); return; }
        if (Native950ArcIsland.handlesItem(id, option)) { Native950ArcIsland.place(p, slot, id); return; }


        if (Native950ArcTravel.Island.byTeletab(id) != null) { Native950ArcTravel.breakTab(p, slot, id); return; }
        if (Native950ArcContracts.handlesItem(id, option)) { Native950ArcContracts.useItem(p, slot, id, option); return; }
        Native950ArcGathering.useInventory(p, slot, id, option);
    }

    /** The journal's "Check": the Arc progress the wiki's journal tracks that this port models. */
    static void journal(Player p) {
        Native950ArcState s = Native950ArcState.get(p);
        int islands = Integer.bitCount(s.islandsVisited & 0x7F);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(
                box("Currency pouch: " + Native950ArcChimes.format(s.chimes) + " chimes, " + s.taijitu + " taijitu, " + s.supplies + "/" + s.suppliesCap() + " supplies."),
                box("Traded today: " + Native950ArcChimes.format(s.tradedToday) + " of " + Native950ArcChimes.format(s.dailyCap()) + " chimes. Contracts today: "
                        + s.contractsToday + " of " + s.contractsPerDay() + "."),
                box(Native950ArcContracts.describe(s) + " Named islands visited: " + islands + " of 7. Birds spotted: " + Native950ArcBirds.spotted(s) + " of 16. Kami caught: "
                        + Integer.bitCount(s.kamiCaught & 0xFFFF) + " of 16. Berries grown: " + Integer.bitCount(s.berriesFound & 0xFFFF) + " of 16."),
                // PASS 2: mushrooms, castaways, the journal's charges and (on an uncharted isle) its stored contract contacts
                box("Mushrooms discovered: " + Integer.bitCount(s.mushroomsFound & 0xFFFF) + " of " + Native950ArcDiscoveries.MUSHROOMS.length
                        + ". Castaways found: " + Integer.bitCount(s.castaways & 0x3FF) + " of 10. " + Native950ArcJournal.charges(s)),
                act(() -> Native950ArcUncharted.visit(p) != null && s.contractGiver != 0 && s.contractContacts > 0
                        ? steps(menu("Summon your contract giver? (" + s.contractContacts + " contacts)", labels("Yes.", "No."),
                                steps(perform(() -> Native950ArcJournal.summon(p, -1, true))), steps(END)))
                        : null)),
                () -> true));
    }

    // ------------------------------------------------------------------ lifecycle

    static boolean handleButton(Player p, Native950Actions.InterfaceAction a) {
        return Native950ArcTravel.button(p, a) || Native950ArcShop.button(p, a) || Native950ArcCurrencyPouch.button(p, a);
    }


    static void playerTick(Player p) {
        Native950ArcTravel.playerTick(p);
        Native950ArcCurrencyPouch.tick(p);
        Native950ArcCastaways.tick(p);
        Native950ArcBirds.playerTick(p); // PASS 2: bamboo chopped by the native Woodcutting action calls the Great Pecker



        if (Native950ArcTravel.inArc(p) || Native950ArcUncharted.visit(p) != null) Native950ArcContracts.tick(p);
        Native950ArcUncharted.playerTick(p);
        if (Native950ArcTravel.inArc(p)) Native950ArcBerries.tick(p);
    }

    static void verifyCacheBindings() {
        Native950ArcPopulation.verifyCacheBindings();
        Native950ArcMerchants.table();
        Native950ArcGathering.verifyCacheBindings();
    }

    static WorldTile devTile() { return Native950ArcTravel.arrival(Native950ArcTravel.Island.WAIKO); }
}
