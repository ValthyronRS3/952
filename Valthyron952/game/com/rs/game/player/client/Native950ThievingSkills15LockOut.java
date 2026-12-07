package com.rs.game.player.client;

import com.rs.game.ForceTalk;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.LongSupplier;

/**
 * SKILLS15 thieving: the pickpocketing lock-out periods (wiki "Thieving" #Lock-out period, "Elven clan worker",
 * "Waiko islander", "Cyclops (Cyclosis)", "Rogue", "Rogue Enforcer", "Elf thieving reset token"; fetched 4 Oct 2026).
 *
 * <ul>
 *   <li><b>Rogues' Castle</b>: "After the player has been caught once, they will not be able to pickpocket any more rogues on
 *       that castle floor for 2 minutes" ("two minutes of logged-in time"); then "The rogues on the [ground/first/second/third]
 *       floor have forgotten about your actions."</li>
 *   <li><b>The Arc</b> (Waiko, Cyclosis): strike 1 "You have raised this islander's suspicions. 1 out of 3 strikes." (the NPC:
 *       "What was that?"), strike 2 "The islanders here are starting to notice your sneaky ways. 2 out of 3 strikes. They'll
 *       catch you next time." ("What are you doing?"), strike 3 "The islanders here are wise to your thieving ways!" and five
 *       minutes; "Waiko's villagers have forgotten about your pickpocketing." The islander who caught you is closed "for 30
 *       seconds"; being caught by a second islander lifts the first one's ban.</li>
 *   <li><b>Prifddinas</b>: strikes per clan with the clan-named lines, 20 minutes after the third, "Clan (name) has forgotten
 *       about your pickpocketing."; "the timer will continue to decrease when lobbied or logged off"; the elf thieving reset
 *       token resets one chosen clan.</li>
 * </ul>
 * The debuff bar shows the cache's own cooldown entries (structs 35818-35825 per clan, 35827 Cyclosis, 35828 Waiko: param
 * 8109 = 1 debuff side, 8112 timer; client scripts 4252/11073 write and read the same varc for each - CACHE-PROVEN, the
 * "Prifddinas thieving clan cooldown timers were added to the buff bar" patch note).
 *
 * <p>LIMIT: retail removes the Pickpocket option and draws a red circle over locked NPCs through per-player NPC multilocs
 * (23145/23148/23151/23154 on varbits 33449-33452, 20128.. on 25212.., 23463/23464 on 33912). The engine refuses
 * variable-form NPC spawns, so the option stays and a click is refused with the debuff's own description instead.
 * APPROX (wiki silent): a single NPC's "brief" alert in Prifddinas (30 seconds, the Arc's published value), strikes cooling
 * down (a strike is forgotten one lock-out length after the last catch), and the Arc timer running in real time.
 */
final class Native950ThievingSkills15LockOut {
    private Native950ThievingSkills15LockOut() { }

    static LongSupplier clock = System::currentTimeMillis;

    /** State order: Iorwerth, Ithell, Cadarn, Amlodd, Trahaearn, Hefin, Crwys, Meilyr. */
    static final String[] CLANS = {"Iorwerth", "Ithell", "Cadarn", "Amlodd", "Trahaearn", "Hefin", "Crwys", "Meilyr"};
    static final int[] CLAN_STRUCTS = {35822, 35823, 35819, 35818, 35825, 35821, 35820, 35824};
    static final String[] ISLANDS = {"Waiko", "Cyclosis"};
    static final int[] ISLAND_STRUCTS = {35828, 35827};
    static final long CLAN_LOCK_MS = 20 * 60_000L, ISLAND_LOCK_MS = 5 * 60_000L, ALERT_MS = 30_000L;
    static final int FLOOR_LOCK_TICKS = 200; // 2 minutes of logged-in time
    static final String[] FLOORS = {"ground", "first", "second", "third"};
    static final int RESET_TOKEN = 42616;

    static int clan(Native950ThievingTables.Target t) {
        if (t == null) return -1;
        for (int i = 0; i < CLANS.length; i++) if (t.key.equals(CLANS[i].toUpperCase(java.util.Locale.ROOT) + "_WORKER")) return i;
        return -1;
    }
    static int island(Native950ThievingTables.Target t) {
        if (t == null) return -1;
        return "WAIKO_ISLANDER".equals(t.key) ? 0 : "CYCLOPS_CYCLOSIS".equals(t.key) ? 1 : -1;
    }
    /** Rogues' Castle (levels 50-54 Wilderness): the castle footprint on all four floors. */
    static boolean inCastle(WorldTile t) { return t != null && t.getX() >= 3268 && t.getX() <= 3300 && t.getY() >= 3918 && t.getY() <= 3950; }
    static int floor(NPC n, Native950ThievingTables.Target t) {
        if (t == null || n == null || !inCastle(n)) return -1;
        return "ROGUE".equals(t.key) || "ROGUE_ENFORCER".equals(t.key) || "ROGUE_CAPTAIN".equals(t.key) ? Math.min(3, n.getPlane()) : -1;
    }

    // ------------------------------------------------------------------ per-NPC brief alerts (session only)
    private static final Map<Player, Map<NPC, Long>> ALERT = new IdentityHashMap<>();
    private static synchronized boolean alert(Player p, NPC n) {
        Map<NPC, Long> m = ALERT.get(p); Long until = m == null ? null : m.get(n);
        return until != null && until > clock.getAsLong();
    }
    private static synchronized void setAlert(Player p, NPC n, boolean replaceOthers) {
        Map<NPC, Long> m = ALERT.computeIfAbsent(p, k -> new IdentityHashMap<>());
        if (replaceOthers) m.clear(); // "If you are caught by a second islander before the 30-second ban on the first expires, the ban on the first would be lifted immediately."
        m.put(n, clock.getAsLong() + ALERT_MS);
    }

    // ------------------------------------------------------------------ refusal before an attempt
    /** Null when this pickpocket may go ahead; otherwise the line shown for the refused attempt. */
    static String refusal(Player p, NPC n, Native950ThievingTables.Target t) {
        int c = clan(t), i = island(t), f = floor(n, t);
        if (c < 0 && i < 0 && f < 0) return null;
        Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
        long now = clock.getAsLong();
        if (c >= 0 && s.clanUnlock[c] > now) return "The " + CLANS[c] + " clan has been warned about you, you'll have to wait before you can pickpocket them again."; // struct text
        if (i >= 0 && s.islandUnlock[i] > now) return "The " + ISLANDS[i] + " islanders are alert to your thieving ways, you'll have to wait 5 minutes before you can pickpocket them again."; // struct text
        if (f >= 0 && s.floorTicks[f] > 0) return "The rogues on the " + FLOORS[f] + " floor are watching you too closely."; // APPROX wording (the option is gone in retail)
        if ((c >= 0 || i >= 0) && alert(p, n)) return c >= 0 ? "This worker is too alert to be pickpocketed right now." : "This islander is too alert to be pickpocketed right now."; // APPROX wording
        return null;
    }

    // ------------------------------------------------------------------ being caught
    /** A failed pickpocket that was not dodged. Returns true when the target belongs to a lock-out group. */
    static boolean caught(Player p, NPC n, Native950ThievingTables.Target t) {
        int c = clan(t), i = island(t), f = floor(n, t);
        if (c < 0 && i < 0 && f < 0) return false;
        Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
        if (s.foreign) return true;
        long now = clock.getAsLong();
        if (f >= 0) { s.floorTicks[f] = FLOOR_LOCK_TICKS; Native950ThievingSkills15State.write(p, s); return true; }
        boolean arc = c < 0;
        int idx = arc ? i : c;
        int[] strikes = arc ? s.islandCatches : s.clanStrikes;
        long[] unlock = arc ? s.islandUnlock : s.clanUnlock;
        long lock = arc ? ISLAND_LOCK_MS : CLAN_LOCK_MS;
        long[] decay = arc ? s.islandDecay : s.clanDecay;
        // APPROX cool-down: a strike is forgotten one lock-out length after the last catch.
        if (decay[idx] > 0 && now - decay[idx] >= lock) strikes[idx] = 0;
        int strike = Math.min(3, strikes[idx] + 1);
        String name = p.getDisplayName();
        if (strike >= 3) {
            strikes[idx] = 0; unlock[idx] = now + lock; decay[idx] = 0;
            if (arc) {
                n.setNextForceTalk(new ForceTalk(i == 0 ? "You think the islanders of Waiko are so easily fooled? We will be watchful of you, " + name + "."
                        : "You think cyclopes stupid? I got my eye on you, " + name + "."));
                p.sendMessage("The islanders here are wise to your thieving ways!");
            } else {
                n.setNextForceTalk(new ForceTalk("You think clan " + CLANS[c] + " is easily fooled? We will be watching you " + name + "."));
                p.sendMessage("<col=ff0000>Oh dear, they've caught you and they've warned the rest of clan " + CLANS[c] + ".</col>");
            }
        } else {
            strikes[idx] = strike; decay[idx] = now;
            setAlert(p, n, arc);
            n.setNextForceTalk(new ForceTalk(strike == 1 ? "What was that?" : "What are you doing?"));
            if (arc) p.sendMessage(strike == 1 ? "You have raised this islander's suspicions. 1 out of 3 strikes."
                    : "The islanders here are starting to notice your sneaky ways. 2 out of 3 strikes. They'll catch you next time.");
            else p.sendMessage(strike == 1 ? "<col=ff0000>You have raised Clan " + CLANS[c] + " suspicions. 1 out of 3 strikes.</col>"
                    : "<col=ff0000>Clan " + CLANS[c] + " is starting to notice your sneaky ways. 2 out of 3 strikes. They'll catch you the next time.</col>");
        }
        Native950ThievingSkills15State.write(p, s);
        publish(p, s);
        if (c >= 0) {
            int watching = 0;
            long watched = clock.getAsLong();
            for (int clan = 0; clan < CLANS.length; clan++) if (s.clanUnlock[clan] > watched) watching++;
            if (watching >= 4) Native950LeaguesGlobal.elvenSuspicion(p);
        }
        return true;
    }

    // ------------------------------------------------------------------ ticking: expiry messages and the debuff bar
    private static final Map<Player, Boolean> DRIVEN = new IdentityHashMap<>();
    static void tick(Player p) {
        Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
        if (s.foreign) return;
        long now = clock.getAsLong();
        boolean changed = false;
        for (int f = 0; f < 4; f++) if (s.floorTicks[f] > 0 && --s.floorTicks[f] == 0) {
            changed = true; p.sendMessage("The rogues on the " + FLOORS[f] + " floor have forgotten about your actions.");
        }
        if (changed || anyFloor(s)) Native950ThievingSkills15State.write(p, s);
        for (int c = 0; c < 8; c++) if (s.clanUnlock[c] > 0 && s.clanUnlock[c] <= now) {
            s.clanUnlock[c] = 0; Native950ThievingSkills15State.write(p, s);
            p.sendMessage("<col=ffcc00>Clan " + CLANS[c] + " has forgotten about your pickpocketing.</col>");
        }
        for (int i = 0; i < 2; i++) if (s.islandUnlock[i] > 0 && s.islandUnlock[i] <= now) {
            s.islandUnlock[i] = 0; Native950ThievingSkills15State.write(p, s);
            p.sendMessage(ISLANDS[i] + "'s villagers have forgotten about your pickpocketing.");
        }
        publish(p, s);
    }
    private static boolean anyFloor(Native950ThievingSkills15State.State s) { for (int t : s.floorTicks) if (t > 0) return true; return false; }

    /** The cache's own cooldown debuffs: shown with the remaining time while locked, cleared otherwise. */
    static void publish(Player p, Native950ThievingSkills15State.State s) {
        if (!Native950BuffBar.mounted(p)) return;
        drive();
        long now = clock.getAsLong(), tick = Native950Abilities.clock(p);
        for (int c = 0; c < 8; c++) show(p, CLAN_STRUCTS[c], s.clanUnlock[c] > now ? s.clanUnlock[c] - now : 0, tick);
        for (int i = 0; i < 2; i++) show(p, ISLAND_STRUCTS[i], s.islandUnlock[i] > now ? s.islandUnlock[i] - now : 0, tick);
    }
    private static void show(Player p, int struct, long remainingMs, long tick) {
        if (remainingMs <= 0) { Native950BuffBar.clear(p, struct); return; }
        // Re-expressed on the player's tick clock from the real-time deadline (rounded up to a whole tick).
        Native950BuffBar.until(p, struct, tick + (remainingMs + 599) / 600);
    }
    private static boolean driven;
    static synchronized void drive() {
        if (driven) return;
        for (int s : CLAN_STRUCTS) Native950BuffBar.driveBoss(s);
        for (int s : ISLAND_STRUCTS) Native950BuffBar.driveBoss(s);
        driven = true;
    }

    // ------------------------------------------------------------------ elf thieving reset token
    static boolean handlesItem(int id, String option) { return id == RESET_TOKEN && "Activate".equalsIgnoreCase(option); }
    /** "Using the token will allow the player to choose which clan to reset from the list of all 8 clans. One token is used to
     *  reset only one clan at a time." The retail "Select an option" window (720) lists the clans. */
    static void activate(Player p) {
        List<Native950OptionSelector.Row> rows = new ArrayList<>();
        for (int c = 0; c < 8; c++) { final int clan = c; rows.add(Native950OptionSelector.Row.of(CLANS[c], () -> reset(p, clan))); }
        if (!Native950OptionSelector.open(p, "Which clan should forget your light-fingered ways?", rows, Native950OptionSelector.stationary(p))) // APPROX subtitle
            p.sendMessage("You can't do that right now.");
    }
    static void reset(Player p, int clan) {
        if (!p.getInventory().containsItem(RESET_TOKEN, 1)) return;
        Native950ThievingSkills15State.State s = Native950ThievingSkills15State.read(p);
        if (s.foreign) return;
        if (s.clanUnlock[clan] <= clock.getAsLong() && s.clanStrikes[clan] == 0) { p.sendMessage("Clan " + CLANS[clan] + " isn't wary of you."); return; } // APPROX wording
        p.getInventory().deleteItem(RESET_TOKEN, 1);
        s.clanUnlock[clan] = 0; s.clanStrikes[clan] = 0; s.clanDecay[clan] = 0;
        Native950ThievingSkills15State.write(p, s);
        publish(p, s);
        p.sendMessage("<col=ffcc00>Clan " + CLANS[clan] + " has forgotten about your pickpocketing.</col>");
    }

    /** Cache identities: each cooldown struct names its group in param 2794 and sits on the debuff side (8109 = 1) with a
     *  timer (8112 = 1); the reset token keeps its name. */
    static void verifyCacheBindings() {
        for (int c = 0; c < 8; c++) struct(CLAN_STRUCTS[c], "The " + CLANS[c] + " clan has been warned about you");
        for (int i = 0; i < 2; i++) struct(ISLAND_STRUCTS[i], "The " + ISLANDS[i] + " islanders are alert to your thieving ways");
        com.rs.cache.loaders.ItemDefinitions token = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(RESET_TOKEN);
        if (token == null || !"Elf thieving reset token".equals(token.name)) throw new IllegalStateException("Changed elf thieving reset token");
        for (int id : new int[]{23465, 23466, 23467, 23468}) npc(id, "Waiko islander");
        for (int id : new int[]{23469, 23470, 23471, 23472}) npc(id, "Cyclops");
        npc(187, "Rogue"); npc(23140, "Rogue Enforcer"); npc(23141, "Rogue Captain");
    }
    private static void struct(int id, String prefix) {
        com.rs.cache.loaders.rs3.RS3GeneralRequirementMap s = com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap(id);
        Object text = s == null ? null : s.getValue(2794);
        if (!(text instanceof String) || !((String) text).startsWith(prefix) || !Integer.valueOf(1).equals(s.getValue(8109)) || !Integer.valueOf(1).equals(s.getValue(8112)))
            throw new IllegalStateException("Changed thieving cooldown debuff struct " + id);
    }
    private static void npc(int id, String name) {
        com.rs.cache.loaders.NPCDefinitions d = com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id);
        if (d == null || !name.equals(d.name)) throw new IllegalStateException("Changed lock-out NPC " + id);
    }

    // ------------------------------------------------------------------ module plumbing kept for the module's interface
    static boolean visible(Player viewer, NPC n) { return true; }
    static int populate(int region) { return 0; }
    static boolean authoredRow(int id, int x, int y, int plane) { return false; }
    static synchronized void worldCleared() { ALERT.clear(); }
}
