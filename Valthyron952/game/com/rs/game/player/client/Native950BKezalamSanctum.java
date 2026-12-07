package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.*;

/**
 * BOSSES10 kezalam: the Sanctum of Rebirth shared state (wiki "Sanctum of Rebirth" rev 37184986) - the saved run word, the
 * hub flags, the one Sanctum of Rebirth Treasure and normal-mode Divine Protection. Shared by both Sanctum modules
 * (kezalam 147 owns the hub, nakatra 148 ends the run; integrated by int-sanctum).
 *
 * <p>Tag-40 slot map of key {@code kezalam} (module 147, budget 128 bytes): slot 0 = {run word, Nakatra kill snapshot},
 * slot 1 = {flags}. Run word: {@code mode = v & 15} (1 normal, 2 hard), {@code stage = (v >> 4) & 15} (1 Kezalam next,
 * 2 Nakatra next); 0 = no run. Slot 15 belongs to the kill-count records. Flag bit 1 is retired (it was the pre-merge
 * hard-mode fallback; the unlock is now only a normal-mode Nakatra kill).
 */
final class Native950BKezalamSanctum {
    static final String KEY = "kezalam";
    static final int MODE_NORMAL = 1, MODE_HARD = 2, STAGE_KEZALAM = 1, STAGE_NAKATRA = 2;
    static final int FLAG_BEAST_BOOK = 2, FLAG_OUTSIDE_PENDING = 4;
    /** "After defeating a boss, their loot is accordingly placed in the Sanctum of Rebirth Treasure chest": each boss keeps
     *  its reward custody under its own key; the chest outside the dungeon shows and pays out all of them. */
    static final String[] TREASURE_KEYS = {KEY, Native950BNakatra.KEY};
    // Wiki transcript "Dying in normal mode without the Divine Protection buff" (Transcript:Sanctum of Rebirth rev 36478182).
    static final String RESCUED = "Icthlarin brings you to safety.";

    /** stacks, recently-resurrected-until tick, resurrection-sickness-until tick; present only inside a normal attempt. */
    private static final Map<Player, long[]> PROTECTION = Collections.synchronizedMap(new WeakHashMap<Player, long[]>());
    private Native950BKezalamSanctum() { }

    // ------------------------------------------------------------------ boss lines in the chatbox
    /**
     * BOSSAUTH sanctum: the transcripts give every boss line twice - overhead (RSChat) and as a chatbox row with the NPC's
     * name in #458391 and the line in #99FF99 (Transcript:Nakatra, Devourer Eternal rev 37033700, Transcript:Kezalam, the
     * Wanderer rev 36477222; the Avatar of Amascut's row names it in #DE3163). The 950 message type of that row is not
     * derived, so it is an ordinary game message carrying the transcript colours (APPROXIMATED route, same text and colours).
     */
    static final String NAME_COLOUR = "458391", AVATAR_COLOUR = "DE3163", LINE_COLOUR = "99FF99";
    static String chatRow(String name, String nameColour, String text) {
        return "<col=" + nameColour + ">" + name + "</col><col=" + LINE_COLOUR + ">: " + text + "</col>";
    }
    static void chatRow(String name, String nameColour, String text, Collection<Player> audience) {
        String row = chatRow(name, nameColour, text);
        for (Player p : audience) if (p != null && !p.hasFinished()) p.sendMessage(row);
    }

    // ------------------------------------------------------------------ area music (BOSSAUTH sanctum)
    /**
     * The music of the Sanctum's areas, by source region (boss instances play the region they were copied from): the
     * location's music is The Sanctum of Rebirth (wiki "Sanctum of Rebirth" rev 37184986 infobox); "Kezalam the Wanderer"
     * (rev 36628172) unlocks "upon entering the archway ... leading to the area where Kezalam ... may be fought"; "The
     * Devourer Eternal" (rev 36628173) "upon entering the stream after defeating Kezalam ... to access the area where Nakatra
     * ... may be fought". The Shadowsands track "Souls of the Shadowsands" is unlisted and has no published id (LIMIT).
     * Rise of the Six answers for its own regions.
     */
    static String areaMusic(int region) {
        switch (region) {
            case 21783: return "Kezalam the Wanderer";              // the platform above Kezalam's arena and the arena
            case 22548: case 22549: return "The Devourer Eternal";  // the platform before Nakatra's arena and the arena
            case 3990: return "The Sanctum of Rebirth";             // the plaza: entrance 130744, chest 130663, the pier
            default: return Native950BRiseOfTheSix.areaMusic(region);
        }
    }

    // ------------------------------------------------------------------ saved run
    static int run(Player p) { return p == null ? 0 : Native950BossState.getInt(p, KEY, 0, 0); }
    static int mode(Player p) { return run(p) & 15; }
    static int stage(Player p) { return (run(p) >> 4) & 15; }
    static int word(int mode, int stage) { if (mode < 0 || mode > 15 || stage < 0 || stage > 15) throw new IllegalArgumentException("run word"); return mode == 0 ? 0 : mode | (stage << 4); }
    static boolean setRun(Player p, int mode, int stage) { return p != null && Native950BossState.setInt(p, KEY, 0, 0, word(mode, stage)); }
    static int snapshot(Player p) { return p == null ? 0 : Native950BossState.getInt(p, KEY, 0, 1); }
    static boolean setSnapshot(Player p, int kills) { return p != null && Native950BossState.setInt(p, KEY, 0, 1, kills); }
    static int flags(Player p) { return p == null ? 0 : Native950BossState.getInt(p, KEY, 1, 0); }
    static boolean flag(Player p, int flag) { return (flags(p) & flag) != 0; }
    static boolean setFlag(Player p, int flag, boolean on) {
        if (p == null) return false;
        int before = flags(p), after = on ? before | flag : before & ~flag;
        return before == after || Native950BossState.setInt(p, KEY, 1, 0, after);
    }

    // ------------------------------------------------------------------ the Nakatra link
    /** The registered Nakatra module (null only if it failed to load; the run then cannot continue past Kezalam). */
    static Native950BNakatra nakatra() { return Native950BNakatra.self(); }
    static int nakatraKills(Player p, boolean normalOnly) {
        if (p == null) return 0;
        int normal = Native950BossKillCount.kills(p, Native950BNakatra.KEY);
        return normalOnly ? normal : normal + Native950BossKillCount.hardModeKills(p, Native950BNakatra.KEY);
    }
    /**
     * Wiki: "hard mode requires a clear in normal mode"; the clear is "Completing the dungeon in normal mode" (Transcript:
     * Sanctum of Rebirth: "You have unlocked access to the hard mode encounter." on the first Nakatra kill). A Kezalam kill
     * alone unlocks nothing.
     */
    static boolean hardModeUnlocked(Player p) { return Native950BNakatra.hardUnlocked(p); }
    /** "Once Nakatra has been defeated, the progress resets." Safety net for a Nakatra kill the explicit reset missed. */
    static void refresh(Player p) {
        if (p == null || run(p) == 0 || stage(p) != STAGE_NAKATRA) return;
        if (nakatraKills(p, false) > snapshot(p)) setRun(p, 0, 0);
    }
    /**
     * Nakatra was defeated: the run is complete and "the progress resets". Her treasure is inside by the gate; if the
     * player does not inspect it, the chest outside must be searched before the next run (same rule as Kezalam's chest).
     */
    static void runCompleted(Player p) {
        if (p == null) return;
        clear(p);
        setRun(p, 0, 0);
        setSnapshot(p, 0);
        setFlag(p, FLAG_OUTSIDE_PENDING, true);
    }

    // ------------------------------------------------------------------ the Sanctum of Rebirth Treasure
    static List<com.rs.game.item.Item> treasure(Player p) {
        List<com.rs.game.item.Item> all = new ArrayList<com.rs.game.item.Item>();
        for (String key : TREASURE_KEYS) all.addAll(Native950BossRewardContainers.contents(p, key));
        return all;
    }
    /** "If a player does not inspect their loot at all, they must interact with the chest outside the dungeon before they
     *  may resume their progress or start a new run." */
    static boolean outsidePending(Player p) { return flag(p, FLAG_OUTSIDE_PENDING) && !treasure(p).isEmpty(); }
    static void claimAll(Player p, Native950BossLoot.Destination destination) {
        for (String key : TREASURE_KEYS) if (!Native950BossRewardContainers.contents(p, key).isEmpty()) Native950BossRewardContainers.claimAvailable(p, key, destination);
    }

    // ------------------------------------------------------------------ Divine Protection (normal mode only)
    static void grant(Player p, int stacks) {
        if (p == null || stacks < 0) return;
        synchronized (PROTECTION) {
            long[] s = PROTECTION.get(p);
            if (s == null) PROTECTION.put(p, s = new long[3]);
            s[0] = stacks;
        }
        Native950BKezalamVisuals.divine(p, stacks);   // BOSSES10-VIS: the Divine Protection buff with its stack count
    }
    static void clear(Player p) { if (p != null && PROTECTION.remove(p) != null) Native950BKezalamVisuals.clearBuffs(p); }
    static boolean active(Player p) { return p != null && PROTECTION.containsKey(p); }
    static int stacks(Player p) { long[] s = p == null ? null : PROTECTION.get(p); return s == null ? 0 : (int) s[0]; }
    /** Recently Resurrected: "Immunity to damage" (rev 36795594). */
    static boolean immune(Player p) { long[] s = p == null ? null : PROTECTION.get(p); return s != null && Native950BossClock.now() < s[1]; }
    /** Resurrection Sickness: "Reduces the player's damage output by 75%" (rev 36795585). */
    static boolean sick(Player p) { long[] s = p == null ? null : PROTECTION.get(p); return s != null && Native950BossClock.now() < s[2]; }

    /**
     * BOSSES10 kezalam: called from the ONE marked line in Native950MeleeCombat.playerDied (every lethal path). A player
     * inside a normal-mode Sanctum attempt is revived on the spot while a stack remains; the fourth death (or an attack
     * that bypasses revives) ends with Icthlarin's rescue outside the dungeon, items kept. Anyone else: false.
     */
    static boolean revive(Player p, boolean bypass) {
        if (p == null || p.hasFinished()) return false;
        long[] s = PROTECTION.get(p);
        if (s == null) return false;
        Native950BossInstances.Session session = Native950BossInstances.of(p);
        if (session == null || !KEY.equals(session.key()) || session.settings().hardMode) { clear(p); return false; }
        Native950BossAttacks a = Native950BossAttacks.load(KEY);
        long now = Native950BossClock.now();
        if (!bypass && s[0] > 0) {
            s[0]--;
            s[1] = now + a.constant("resurrectedTicks");
            s[2] = now + a.constant("sicknessTicks");
            Native950BossStatus.clearAll(p);
            p.setHitpoints(p.getMaxHitpoints());
            p.addHitBars(); p.refreshHitPoints();
            // BOSSES10-VIS: the buff bars show Divine Protection (stacks), Recently Resurrected and Resurrection Sickness.
            Native950BKezalamVisuals.revived(p, (int) s[0], a.constant("resurrectedTicks"), a.constant("sicknessTicks"));
            // BOSSAUTH sanctum: no chat line - the wiki records none (5 Aug 2024 added first-time pop-ups only); the buff bar
            // shows the stack count (Divine Protection 50063, Recently Resurrected 50064, Resurrection Sickness 50065).
            return true;
        }
        rescue(p);
        return true;
    }

    /** "the player appears outside the dungeon in full health and items remaining" (Transcript:Sanctum of Rebirth). */
    static void rescue(Player p) {
        clear(p);
        Native950BossStatus.clearAll(p);
        p.setHitpoints(p.getMaxHitpoints());
        p.addHitBars(); p.refreshHitPoints();
        p.resetWalkSteps();
        p.sendMessage(RESCUED);
        if (!Native950BossInstances.leave(p)) p.setNextWorldTile(new com.rs.game.WorldTile(Native950BKezalam.EXIT));
    }
}
