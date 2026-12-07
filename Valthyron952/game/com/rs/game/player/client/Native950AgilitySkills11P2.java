package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * SKILLS11P2 agility (29 Sep 2026): rules for the shortcut rows added in {@code agility-shortcuts-skills11p2-950.tsv} that the
 * generic course engine cannot express - quest gates (coded, enforced only once the quest is native), the grapple
 * Ranged/Strength levels of the new grapple rows, and the varbit-drawn Observatory plant. (The Exiled Kalphite Hive tunnel and
 * its rubble are already native in Native950BKalphiteKing, the Grotworm Lair shortcut in Native950BQueenBlackDragon.) Every value cites its RS3 wiki page; values the wiki does not publish are marked {@code APPROX (wiki silent)}.
 */
public final class Native950AgilitySkills11P2 {
    private Native950AgilitySkills11P2() { }

    // ---- quest catalogue keys (enum 2252, looked up by name with tools/agility/skills11p2/P2Quests.java) ----------------
    static final int PRISONER_OF_GLOUPHRIE = 12, FISHING_CONTEST = 47, PRIEST_IN_PERIL = 84, TROLL_STRONGHOLD = 113;

    /** Quest gate: enforced only when the quest is native (standing rule); {@code started} accepts a quest in progress. */
    static boolean questDone(Player p, int key, boolean started) {
        if (!Native950QuestRegistry.implemented(key)) return true;
        int status = Native950QuestRegistry.status(p, key);
        return status == 2 || started && status == 1;
    }

    // ---- grapple rows ("Shortcuts" table: Falador wall 11 Agility / 19 Ranged / 37 Strength; Rocks (Catherby) 32 / 35 / 35)
    static final int FALADOR_WALL_NORTH = 213, FALADOR_WALL_SOUTH = 214, CATHERBY_ROCKS = 17042;

    /** {Ranged, Strength} for the pass-2 grapple rows, or null for a row this class does not own. */
    static int[] grappleLevels(int objectId) {
        if (objectId == FALADOR_WALL_NORTH || objectId == FALADOR_WALL_SOUTH) return new int[] { 19, 37 };
        if (objectId == CATHERBY_ROCKS) return new int[] { 35, 35 };
        return null;
    }

    // ---- varbit-drawn shortcuts -------------------------------------------------------------------------------------
    /** Plant (shortcut): parent 615, varbit 9547; value 1 draws 617 [Squeeze-past] (1391 has no option). */
    static final int OBSERVATORY_PLANT = 615, OBSERVATORY_PLANT_VARBIT = 9547, OBSERVATORY_PLANT_OPEN = 1;
    /** Login/course publication: the plant is drawn as its [Squeeze-past] child while the quest is not native. */
    static void publishVariables(Player p) {
        if (p == null || !p.isNative950()) return;
        if (Native950AgilityAssets.pinned("varbit", OBSERVATORY_PLANT_VARBIT) && questDone(p, PRISONER_OF_GLOUPHRIE, true))
            p.getVarsManager().sendVarBit(OBSERVATORY_PLANT_VARBIT, OBSERVATORY_PLANT_OPEN);
    }

    // ---- Collector's insignia ("Collector's insignia" #Effects: "Increases experience from Agility course laps: 5% increase
    // (uncharged), 10% increase (charged)"; "The insignia comes fully charged and loses 0.5% charge when it activates") --------
    static final int COLLECTORS_INSIGNIA = 31924;
    /** Legacy player-wide activations, consumed once by the shared per-item insignia migration. */
    static final int INSIGNIA_SLOT = 21, INSIGNIA_ACTIVATIONS = 200;

    static boolean insigniaCharged(Player p) { return Native950CollectorsInsignia.charged(p); }

    /** The lap bonus with a worn collector's insignia (10% charged, 5% uncharged; one activation spends 0.5% charge). */
    static double lapBonus(Player p, double bonus) {
        return Native950CollectorsInsignia.lapBonus(p,bonus);
    }

    // ---- Agility Pyramid (#Reward, #Update history) -----------------------------------------------------------------
    /** "This increases to 10,000 coins if the elite Desert achievements are completed" - no native achievement diaries yet. */
    static boolean eliteDesertAchievements(Player p) { return false; }
    static int pyramidTopCoins(Player p) { return eliteDesertAchievements(p) ? 10000 : Native950AgilitySkills11.PYRAMID_TOP_COINS; }

    private static final String PYRAMID_WARNED = "P2AgilityPyramidWarned";
    /**
     * "A warning will now appear when attempting to leave the Agility Pyramid without claiming the Pyramid top reward."
     * The first doorway use of an ascent whose top is unclaimed is refused with the warning; the next use leaves.
     */
    static String pyramidLeaveWarning(Player p, boolean ascent, boolean topTaken) {
        if (!ascent || topTaken) { p.getTemporaryAttributtes().remove(PYRAMID_WARNED); return null; }
        if (p.getTemporaryAttributtes().remove(PYRAMID_WARNED) != null) return null;
        p.getTemporaryAttributtes().put(PYRAMID_WARNED, Boolean.TRUE);
        return "You haven't claimed the pyramid top yet. Use the doorway again to leave without it."; // local text
    }

    // ---- refusals ---------------------------------------------------------------------------------------------------
    /** A refusal for a pass-2 shortcut row, or null. Called before the level check (Native950AgilitySkills11.refusal). */
    static String refusal(Player p, Native950AgilityCourses.Obstacle row) {
        if (p == null || row == null || row.course != Native950AgilityCourses.SHORTCUT) return null;
        switch (row.id) {
            case CATHERBY_ROCKS: // Shortcuts: "Players must have completed the Fishing Contest quest to use this shortcut."
                return questDone(p, FISHING_CONTEST, false) ? null : "You need to have completed Fishing Contest to use this shortcut.";
            case 26323: case 26324: case 26327: case 26328: // Shortcuts: rocky handholds "Requires Troll Stronghold quest."
                return questDone(p, TROLL_STRONGHOLD, false) ? null : "You need to have completed Troll Stronghold to use this shortcut.";
            case 34889: case 34878: // Cliffside (Trollheim/Wilderness): "partial completion of Troll Stronghold"
                return questDone(p, TROLL_STRONGHOLD, true) ? null : "You need to have started Troll Stronghold to use this shortcut.";
            case 102085: // Broken Saradomin statue: Morytania access needs Priest in Peril (native, so enforced) - eastbound only.
                return row.end.getX() > row.entry.getX() && !questDone(p, PRIEST_IN_PERIL, false)
                        ? "You need to have completed Priest in Peril to enter Morytania." : null;
            case OBSERVATORY_PLANT: // Plant (shortcut): "Requires starting The Prisoner of Glouphrie quest."
                return questDone(p, PRISONER_OF_GLOUPHRIE, true) ? null : "You need to have started The Prisoner of Glouphrie to use this shortcut.";
            default:
                return null;
        }
    }
}
