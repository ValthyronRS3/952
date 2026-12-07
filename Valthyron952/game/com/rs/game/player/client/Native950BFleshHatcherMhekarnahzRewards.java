package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loot of Flesh-hatcher Mhekarnahz (wiki "Drops", revid 37152422): "Seven rolls on the tables below are awarded for each kill
 * in addition to a guaranteed drop from the charm table" - each roll tries the pre-roll table (dragon harpoon, stalker's
 * charm, seeker's charm) and falls back to the main table; the tertiaries (hexhunter bow, trophy eye) are rolled once; the
 * pet token (Mhekarnahz's eye) is rolled by the pets owner. Everything goes to the corpse container (tag 41): "Loot is
 * awarded from the corpse ... with 'Bank All', 'Take All', and 'Abandon All' options"; "A new fight cannot be started
 * without banking, taking, or abandoning rewards from the previous kill."
 *
 * <p>LIMIT: the reward interface ("FLESH-HATCHER MHEKARNAHZ' CORPSE") is not derived (BOSS-AUTHORING 12, DECISIONS
 * addendum #8); its three actions are offered through a native options dialogue.
 */
final class Native950BFleshHatcherMhekarnahzRewards {
    static final String TITLE = "Flesh-hatcher Mhekarnahz' corpse";
    static final String EMPTY = "The corpse is empty.";

    private Native950BFleshHatcherMhekarnahzRewards() { }

    /** The battle's custom loot policy: the fight owner's own kill. */
    static void allocate(Native950BossBattle b, NPC killed, Native950BossLoot.Kit kit) {
        Native950BFleshHatcherMhekarnahzEncounter e = b.state(Native950BFleshHatcherMhekarnahzEncounter.class);
        if (e == null || !kit.ranking().containsKey(e.player)) return;
        kit.award(e.player, roll(kit, Native950BFleshHatcherMhekarnahzEncounter.attacks().constant("lootRolls")), Native950BossLoot.Destination.CONTAINER);
    }

    static List<Item> roll(Native950BossLoot.Kit kit, int rolls) {
        List<Item> items = new ArrayList<Item>();
        for (int i = 0; i < rolls; i++) {
            List<Item> pre = kit.roll("pre");
            items.addAll(pre.isEmpty() ? kit.roll("main") : pre);
        }
        items.addAll(kit.roll("tertiary"));
        items.addAll(kit.roll("charms"));
        return merge(items);
    }

    /** "Some items may be rolled repeatedly": identical rows stack into one container entry. */
    static List<Item> merge(List<Item> items) {
        Map<Integer, Integer> amounts = new LinkedHashMap<Integer, Integer>();
        for (Item item : items) if (item != null && item.getAmount() > 0) amounts.merge(item.getId(), item.getAmount(), Integer::sum);
        List<Item> out = new ArrayList<Item>();
        for (Map.Entry<Integer, Integer> e : amounts.entrySet()) out.add(new Item(e.getKey(), e.getValue()));
        return out;
    }

    static boolean hasLoot(Player p) { return !Native950BossRewardContainers.contents(p, Native950BFleshHatcherMhekarnahz.KEY).isEmpty(); }

    /** The corpse's "Loot" (and the ledge while loot is unclaimed). */
    static void menu(final Player p) {
        if (!hasLoot(p)) { p.sendMessage(EMPTY); return; }
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue(TITLE, "Take All", "Bank All", "Abandon All", "Cancel"); }
            public void run(int interfaceId, int componentId) {
                end();
                if (componentId == OPTION_1) take(p);
                else if (componentId == OPTION_2) bank(p);
                else if (componentId == OPTION_3) abandon(p);
            }
            public void finish() { }
        });
    }

    static boolean take(Player p) {
        if (!hasLoot(p)) { p.sendMessage(EMPTY); return false; }
        return Native950BossRewardContainers.claimAvailable(p, Native950BFleshHatcherMhekarnahz.KEY, Native950BossLoot.Destination.BACKPACK);
    }

    static boolean bank(Player p) {
        if (!hasLoot(p)) { p.sendMessage(EMPTY); return false; }
        return Native950BossRewardContainers.claimAvailable(p, Native950BFleshHatcherMhekarnahz.KEY, Native950BossLoot.Destination.BANK);
    }

    static boolean abandon(Player p) {
        if (!hasLoot(p)) { p.sendMessage(EMPTY); return false; }
        return Native950BossRewardContainers.discard(p, Native950BFleshHatcherMhekarnahz.KEY);
    }

    /**
     * The reward platform's portal "used to leave the reward chamber and return back to the platform where the fight takes
     * place. If the player hasn't looted its body, there is a confirmation for leaving and the player can claim the loot from
     * the ledge." (Portal page, revid 36894219). The confirmation wording is not published (APX-mhek-portal-text).
     */
    static void leavePortal(final Native950BFleshHatcherMhekarnahz module, final Player p) {
        if (!hasLoot(p)) { leave(module, p); return; }
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Leave without looting the corpse?", "Yes", "No"); }
            public void run(int interfaceId, int componentId) { end(); if (componentId == OPTION_1) leave(module, p); }
            public void finish() { }
        });
    }

    static void leave(Native950BFleshHatcherMhekarnahz module, Player p) {
        Native950BFleshHatcherMhekarnahzEncounter e = module.fights.get(p);
        Native950BossInstances.Session s = Native950BFleshHatcherMhekarnahz.session(p);
        com.rs.game.WorldTile top = s == null ? new com.rs.game.WorldTile(Native950BFleshHatcherMhekarnahz.LEDGE_TOP) : s.instance().tileOf(Native950BFleshHatcherMhekarnahz.LEDGE_TOP);
        if (e != null) e.close();
        p.setNextWorldTile(top);
    }
}
