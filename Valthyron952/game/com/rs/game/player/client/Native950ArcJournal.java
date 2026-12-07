package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * big8 PASS 2 (arc): the Arc journal's teleports and charges, contract contacts and banky crablets (RS3 wiki
 * <i>Arc journal</i>, <i>Contract contact</i>, <i>Banky crablet</i>, <i>Waiko Reward Shop</i>).
 *
 * <ul>
 *   <li><b>Teleport</b>: "The journal has a right-click teleport option, which gives free access to the dock at Port
 *       Sarim" (teleport map pin 3052,3247; "An unlimited teleport to the quartermaster in Port Sarim"). Pass 1 sent it to
 *       Waiko. With the "Arc journal teletabs" unlock the journal "can also be used to remotely access any of the seven
 *       Arc teletabs if stored in the Arc journal ... up to 1000 stored by using the teletab on the Arc journal". Stored
 *       teleports are saved (tag 65) and "not lost if the journal is destroyed".</li>
 *   <li><b>Charges</b>: what the journal stores.</li>
 *   <li><b>Contract contact</b> (39002 [Summon, Put in pocket, Store, -, Destroy]): "Consumable that summons your contract
 *       giver. You must be in the uncharted isles. Can be stored in the Arc journal" - up to 25; the journal's Check
 *       offers the stored ones while a contract is active.</li>
 *   <li><b>Banky crablet</b> (38822 [Drop]): "An adorable living bank chest you can add to one uncharted isle until you
 *       leave" - the banker NPC 23407 appears beside the player on the islet.</li>
 * </ul>
 */
final class Native950ArcJournal {
    static final int JOURNAL = 37729, CONTRACT_CONTACT = 39002, BANKY_CRABLET = 38822, BANKY_NPC = 23407;
    static final int MAX_TABS = 1000, MAX_CONTACTS = 25;
    static final WorldTile PORT_SARIM_DOCK = new WorldTile(3052, 3247, 0);
    static final Native950ArcTravel.Island[] ARC = {Native950ArcTravel.Island.WAIKO, Native950ArcTravel.Island.WHALES_MAW,
            Native950ArcTravel.Island.AMINISHI, Native950ArcTravel.Island.CYCLOSIS, Native950ArcTravel.Island.TURTLES,
            Native950ArcTravel.Island.GOSHIMA, Native950ArcTravel.Island.TUAI_LEIT};

    private Native950ArcJournal() { }

    static boolean handlesItem(int id, String option) {
        if (option == null) return false;
        if (id == JOURNAL) return "Check".equalsIgnoreCase(option) || "Teleport".equalsIgnoreCase(option) || "Charges".equalsIgnoreCase(option);
        if (id == CONTRACT_CONTACT) return "Summon".equalsIgnoreCase(option) || "Store".equalsIgnoreCase(option);
        if (id == BANKY_CRABLET) return "Drop".equalsIgnoreCase(option);
        if (Native950ArcLamps.isLamp(id) || Native950ArcLamps.isFixed(id)) return "Rub".equalsIgnoreCase(option);
        if (Native950ArcKamiLoot.isJar(id)) return "Loot".equalsIgnoreCase(option);
        return false;
    }

    static void use(Player p, int slot, int id, String option) {
        if (id == JOURNAL) {
            if ("Teleport".equalsIgnoreCase(option)) teleport(p);
            else if ("Charges".equalsIgnoreCase(option)) p.sendMessage(charges(Native950ArcState.get(p)));
            else Native950Arc.journal(p);
            return;
        }
        if (id == CONTRACT_CONTACT) { if ("Store".equalsIgnoreCase(option)) storeContacts(p, slot); else summon(p, slot, false); return; }
        if (id == BANKY_CRABLET) { dropBanky(p, slot); return; }
        if (Native950ArcLamps.isLamp(id)) { Native950ArcLamps.rub(p, slot, id); return; }
        if (Native950ArcLamps.isFixed(id)) { Native950ArcLamps.rubFixed(p, slot, id); return; }
        if (Native950ArcKamiLoot.isJar(id)) Native950ArcKamiLoot.loot(p, slot, id);

    }

    // ------------------------------------------------------------------ teleports

    static int tabIndex(int teletab) { for (int i = 0; i < ARC.length; i++) if (ARC[i].teletab == teletab) return i; return -1; }

    static void teleport(Player p) {
        Native950ArcState s = Native950ArcState.get(p);
        if (!s.unlocked(Native950ArcState.UNLOCK_JOURNAL_TELETABS)) { portSarim(p); return; }
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> {
            Native950ArcState now = Native950ArcState.get(p);
            List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
            labels.add("Port Sarim"); branches.add(steps(perform(() -> portSarim(p))));
            for (int i = 0; i < ARC.length; i++) if (now.storedTabs[i] > 0) {
                int k = i; labels.add(ARC[i].label + " (" + now.storedTabs[i] + ")"); branches.add(steps(perform(() -> stored(p, k))));
            }
            return pages(labels, branches, 0, "Teleport where?");
        }, () -> true));
    }

    /** A menu of any length: four per page plus "More..." (five on the last page). */
    static List<Step> pages(List<String> labels, List<List<Step>> branches, int from, String title) {
        int remaining = labels.size() - from;
        boolean more = remaining > 5;
        int shown = more ? 4 : remaining;
        String[] l = new String[shown + (more ? 1 : 0)];
        @SuppressWarnings("unchecked") List<Step>[] b = new List[l.length];
        for (int i = 0; i < shown; i++) { l[i] = labels.get(from + i); b[i] = branches.get(from + i); }
        if (more) { l[shown] = "More..."; b[shown] = steps(act(() -> pages(labels, branches, from + 4, title))); }
        return steps(menu(title, l, b));
    }

    static boolean portSarim(Player p) { return Native950ArcTravel.teleportTo(p, PORT_SARIM_DOCK, null, -1, -1); }

    /** One stored teletab charge of island {@code index}. */
    static boolean stored(Player p, int index) {
        Native950ArcState s = Native950ArcState.get(p);
        if (s.storedTabs[index] <= 0) { p.sendMessage("Your journal holds no " + ARC[index].label + " teleports."); return false; }
        if (!Native950ArcTravel.teleportTo(p, ARC[index].teleport, ARC[index], -1, -1)) return false;
        s = Native950ArcState.get(p); s.storedTabs[index]--; s.save(p);
        return true;
    }

    static String charges(Native950ArcState s) {
        StringBuilder out = new StringBuilder("Your journal holds ");
        int n = 0;
        for (int i = 0; i < ARC.length; i++) if (s.storedTabs[i] > 0) { if (n++ > 0) out.append(", "); out.append(s.storedTabs[i]).append(' ').append(ARC[i].label); }
        if (n == 0) out.append("no teleports");
        else out.append(" teleport").append(n == 1 && s.storedTabs[firstStored(s)] == 1 ? "" : "s");
        out.append(" and ").append(s.contractContacts).append(" contract contact").append(s.contractContacts == 1 ? "" : "s").append('.');
        if (!s.unlocked(Native950ArcState.UNLOCK_JOURNAL_TELETABS)) out.append(" Boni sells the unlock that lets the journal use its teletabs.");
        return out.toString();
    }

    private static int firstStored(Native950ArcState s) { for (int i = 0; i < 7; i++) if (s.storedTabs[i] > 0) return i; return 0; }

    // ------------------------------------------------------------------ storing (use on the journal)

    static boolean handlesPair(int a, int b) {
        int other = a == JOURNAL ? b : b == JOURNAL ? a : -1;
        return other > 0 && (tabIndex(other) >= 0 || other == CONTRACT_CONTACT);
    }

    static boolean combine(Player p, int a, int b) {
        int other = a == JOURNAL ? b : a;
        if (other == CONTRACT_CONTACT) return storeContacts(p, p.getInventory().getItems().getThisItemSlot(CONTRACT_CONTACT));
        int index = tabIndex(other);
        if (index < 0) return false;
        Native950ArcState s = Native950ArcState.get(p);
        int room = MAX_TABS - s.storedTabs[index], have = p.getInventory().getAmountOf(other), n = Math.min(room, have);
        if (room <= 0) { p.sendMessage("Your journal already holds " + MAX_TABS + " " + ARC[index].label + " teleports."); return true; }
        if (n <= 0 || !Native950Skilling.consumeItem(p, other, n)) return false;
        s = Native950ArcState.get(p); s.storedTabs[index] += n; s.save(p);
        p.sendMessage("You store " + n + " " + ARC[index].label + " teleport" + (n == 1 ? "" : "s") + " in your journal (" + s.storedTabs[index] + ").");
        return true;
    }

    static boolean storeContacts(Player p, int slot) {
        Item item = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (item == null || item.getId() != CONTRACT_CONTACT) return false;
        Native950ArcState s = Native950ArcState.get(p);
        int n = Math.min(MAX_CONTACTS - s.contractContacts, item.getAmount());
        if (n <= 0) { p.sendMessage("Your journal cannot hold any more contract contacts (" + MAX_CONTACTS + ")."); return true; }
        if (!Native950Skilling.exchangeSlot(p, slot, CONTRACT_CONTACT, n, new Item[0])) return false;
        s = Native950ArcState.get(p); s.contractContacts += n; s.save(p);
        p.sendMessage("You store " + n + " contract contact" + (n == 1 ? "" : "s") + " in your journal (" + s.contractContacts + ").");
        return true;
    }

    // ------------------------------------------------------------------ uncharted-isle consumables

    /** A free tile beside the player on the islet, as instance-local coordinates, or null. */
    static int[] besideLocal(Player p, Native950Instances.Instance instance) {
        WorldTile base = instance.localTile(0, 0, 0);
        for (int[] d : new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}, {2, 0}, {0, 2}}) {
            int x = p.getX() + d[0], y = p.getY() + d[1];
            if (World.isFloorFree(p.getPlane(), x, y, 1)) return new int[]{x - base.getX(), y - base.getY()};
        }
        return null;
    }

    /** "Summon" (or the journal's stored contact): the active contract's giver appears on the uncharted isle. */
    static boolean summon(Player p, int slot, boolean fromJournal) {
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(p);
        if (v == null) { p.sendMessage("You can only summon your contract giver while on an uncharted isle."); return false; }
        Native950ArcState s = Native950ArcState.get(p);
        int giver = s.contractGiver == 0 ? Native950ArcContracts.GIVER_SOJOBO : s.contractGiver;
        int[] at = besideLocal(p, v.instance);
        if (at == null) { p.sendMessage("There is no room for your contract giver here."); return false; }
        if (fromJournal) {
            if (s.contractContacts <= 0) { p.sendMessage("Your journal holds no contract contacts."); return false; }
            s.contractContacts--; s.save(p);
        } else if (!Native950Skilling.exchangeSlot(p, slot, CONTRACT_CONTACT, 1, new Item[0])) return false;
        NPC npc = v.instance.spawnLocal(Native950ArcContracts.giverNpc(giver), at[0], at[1], p.getPlane());
        v.summoned.add(npc);
        p.sendMessage(Native950ArcContracts.npcName(Native950ArcContracts.giverNpc(giver)) + " answers your call.");
        return true;
    }

    /** "Drop" on a banky crablet: a living bank chest on this uncharted isle until the player leaves. */
    static boolean dropBanky(Player p, int slot) {
        Native950ArcUncharted.Visit v = Native950ArcUncharted.visit(p);
        if (v == null) { p.sendMessage("The banky crablet only settles on an uncharted isle."); return false; }
        for (NPC n : v.instance.npcs()) if (n.getId() == BANKY_NPC) { p.sendMessage("A banky crablet is already on this island."); return false; }
        int[] at = besideLocal(p, v.instance);
        if (at == null) { p.sendMessage("There is no room for the crablet here."); return false; }
        if (!Native950Skilling.exchangeSlot(p, slot, BANKY_CRABLET, 1, new Item[0])) return false;
        v.instance.spawnLocal(BANKY_NPC, at[0], at[1], p.getPlane());
        p.sendMessage("The banky crablet scuttles out and settles on the sand.");
        return true;
    }
}
