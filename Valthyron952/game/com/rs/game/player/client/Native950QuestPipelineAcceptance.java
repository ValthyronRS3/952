package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * The shared completion pipeline ({@link Native950QuestRegistry#complete}) for EVERY registered quest, read back
 * from the decrypted server frames: the quest's own varps and varp 1297 on the wire, the completion screen's
 * cache title and reward lines, Quest Complete 3 for a novice quest (and no jingle otherwise), and the retail
 * achievement chat line; a quest that is not complete sends nothing. The quests' own acceptances drive each
 * final step through encrypted inputs.
 *
 * <p>QUESTS100 foundation: the nine pre-foundation quests keep their exact screen text below; every other
 * registered quest (the housing tutorial, and every module that lands from {@link Native950QuestModuleTable}) is
 * covered automatically: it is staged with {@link Native950QuestModule#devComplete} (its
 * {@link Native950QuestModule#completedState}) and its screen text must equal
 * {@link Native950QuestRegistry#completionRewards}. A table module that failed to load fails this program.
 */
public final class Native950QuestPipelineAcceptance {
    private static int checks, covered;
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    /** {key, completed stage, completed flags} with the exact screen lines each pre-foundation quest shows. */
    private static final Object[][] QUESTS = {
            {1, 2, 0, "1 Quest Point<br>300 Cooking XP<br>500 coins<br>3 noted sardines<br>Access to the cook's range", "Cook's Assistant", "Complete this quest."},
            {33, 8, 0, "4 Quest Points<br>250 Herblore XP<br>15 noted grimy guams<br>15 noted eye of newt", "Druidic Ritual", "Complete this quest."},
            {263, 21, 0, "300 Crafting XP<br>60 coins<br>No Quest Points", "Sheep Shearer (miniquest)", "Complete this miniquest."},
            {264, 3, 0, "325 Magic XP<br>No Quest Points", "Witch's Potion (miniquest)", "Complete this miniquest."},
            {11, 5, 1, "1 Quest Point<br>125 Prayer XP lamp<br>Five ancient bones (200 Prayer XP each)", "The Restless Ghost", "Complete this quest."},
            {6, 6, 8, "5 Quest Points<br>Gold bar<br>200 Crafting XP lamp", "Goblin Diplomacy", "Complete this quest."},
            {16, 3, 1, "3 Quest Points<br>4,825 combat XP lamp", "Vampyre Slayer", "Complete this quest."},
            {5, 3, 2, "4 Quest Points<br>3,000 coins<br>10 eggs<br>300 feathers", "Ernest the Chicken", "Complete this quest."},
            {52, 6, 0, "1 Quest Point<br>1,525 Cooking XP lamp<br>Chocolate cake<br>Bowl of stew<br>Kitten(!)<br>Ability to raise cats", "Gertrude's Cat", "Complete this quest."}};

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950QuestR6Pins.verify(); Native950QuestCompletion.verify();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS quest completion pipeline: " + checks + " checks over " + covered + " registered quests (" + QUESTS.length
                + " pre-foundation rows with exact screen text + " + (covered - QUESTS.length) + " staged by devComplete: the housing tutorial and "
                + (Native950QuestRegistry.modules().size() - 10) + " landed table modules; " + Native950QuestRegistry.absentModules().size()
                + " table rows not landed yet): state + varp 1297 on the wire, cache title, reward lines, Quest Complete 3 for novice quests only, achievement line; incomplete quests send nothing;"
                + " the worst-case profile (every registered quest complete plus every table quest's completed row with DELIVERED, layout 7) survives the real save codec and the login publish");
        System.exit(0);
    }

    private static void run() throws Exception {
        check(Native950QuestRegistry.moduleFailures().isEmpty(), "every landed table module loads: " + Native950QuestRegistry.moduleFailures());
        Set<Integer> expected = new LinkedHashSet<>(Native950QuestRegistry.implementedKeys());
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("pipeline-probe", new WorldTile(3222, 3218, 0))) {
            Player p = f.player;
            for (Object[] row : QUESTS) {
                int key = (Integer) row[0];
                pipeline(f, key, () -> { Native950QuestProgress.set(p, key, (Integer) row[1], (Integer) row[2]); return true; }, (String) row[3], (String) row[4], (String) row[5]);
                expected.remove(key);
            }
            for (Native950QuestModule m : Native950QuestRegistry.modules()) {
                if (!expected.remove(m.key())) continue; // a pre-foundation row above
                Native950QuestCatalog.Quest def = Native950QuestCatalog.get(m.key());
                check(def != null, "module " + m.getClass().getName() + " key " + m.key() + " is a catalogue quest");
                String screen = null;
                pipeline(f, m.key(), () -> m.devComplete(p), screen, def.name, def.miniquest() ? "Complete this miniquest." : "Complete this quest.");
            }
            check(expected.isEmpty(), "every registered quest is covered (a registered quest that is neither a pre-foundation row nor a module): " + expected);
        }
        worstCase();
    }

    /**
     * The worst-case quest profile (QUESTS100 verification fix: Native950SessionAdmissionAcceptance measures the same
     * profile's admission load but stops at its baseline failure first): every registered quest completed at once (the
     * pre-foundation rows, every module through devComplete), plus every table quest that has not landed yet as a saved
     * row at its cache completed value with the framework's DELIVERED bit - more than 64 rows and 31-bit flags, so
     * layout 7 - saved and reloaded through the real save codec, then the login publish.
     */
    private static void worstCase() throws Exception {
        Native950QuestTestFixture f = new Native950QuestTestFixture("pipe-worst", new WorldTile(3222, 3218, 0));
        try {
            Player p = f.player;
            Set<Integer> staged = new LinkedHashSet<>();
            for (Object[] row : QUESTS) { Native950QuestProgress.set(p, (Integer) row[0], (Integer) row[1], (Integer) row[2]); staged.add((Integer) row[0]); }
            for (Native950QuestModule m : Native950QuestRegistry.modules())
                if (staged.add(m.key())) check(m.devComplete(p), "worst case: " + m.getClass().getSimpleName() + " stages its completed state");
            for (Object[] row : Native950QuestModuleTable.ROWS) {
                int key = (Integer) row[0];
                if (Native950QuestRegistry.implemented(key) || !staged.add(key)) continue;
                Native950QuestCatalog.Quest def = Native950QuestCatalog.get(key);
                int completed = Integer.MAX_VALUE;
                for (int[] v : def.varps) completed = Math.min(completed, v[2]);
                for (int[] v : def.varbits) completed = Math.min(completed, v[2]);
                check(completed != Integer.MAX_VALUE, def.name + ": the cache names a completed value");
                Native950QuestProgress.set(p, key, completed, Native950QuestRewards.DELIVERED);
            }
            int[] rows = Native950QuestProgress.snapshot(p);
            int qp = Native950QuestRegistry.questPoints(p);
            for (int key : staged) check(Native950QuestRegistry.status(p, key) == 2, "worst case: quest " + key + " is complete before the save");
            check(Native950QuestProgress.needsWideRows(rows) && rows.length / Native950QuestProgress.ROW == staged.size(),
                    "the worst-case profile carries " + staged.size() + " rows with the DELIVERED bit, so it is saved in layout 7");
            f = f.relog("pipe-worst");
            p = f.player;
            check(java.util.Arrays.equals(rows, Native950QuestProgress.snapshot(p)), "every one of the " + staged.size() + " quest rows survives the real save codec (layout 7) exactly");
            check(Native950QuestRegistry.questPoints(p) == qp && p.getVarsManager().getValue(1297) == qp, "quest points survive and are published at login (" + qp + ")");
            for (int key : Native950QuestRegistry.implementedKeys()) {
                Native950QuestCatalog.Quest def = Native950QuestCatalog.get(key);
                check(Native950QuestRegistry.status(p, key) == 2, def.name + ": complete after the relog");
                for (int[] v : def.varps) check(p.getVarsManager().getValue(v[0]) >= v[2], def.name + ": varp " + v[0] + " restored and published at its completed value");
                for (int[] v : def.varbits) check(p.getVarsManager().getBitValue(v[0]) >= v[2], def.name + ": varbit " + v[0] + " restored at its completed value");
            }
            for (int key : staged) check(Native950QuestRegistry.status(p, key) == 2, "worst case: quest " + key + " is complete after the relog");
        } finally { f.close(); }
    }

    interface Stage { boolean stage() throws Exception; }

    /** {@code screen} null = the pipeline's own text for this quest ({@link Native950QuestRegistry#completionRewards}). */
    private static void pipeline(Native950QuestTestFixture f, int key, Stage stage, String screen, String name, String achievement) throws Exception {
        Player p = f.player;
        Native950QuestCatalog.Quest def = Native950QuestCatalog.get(key);
        for (int k : Native950QuestRegistry.implementedKeys()) { Native950QuestProgress.clear(p, k); Native950QuestAux.clear(p, k); }
        Native950HousingState.get(p).withTutorial(0).commit(p);
        f.frames.clear(); f.varps.clear();
        check(!Native950QuestRegistry.complete(p, key) && f.frames.isEmpty(), def.name + ": not complete, so nothing is sent");
        check(stage.stage(), def.name + ": the completed state can be staged");
        check(Native950QuestRegistry.status(p, key) == 2, def.name + ": the staged state is complete");
        String expected = screen != null ? screen : Native950QuestRegistry.completionRewards(p, Native950QuestRegistry.implementation(key), def);
        f.frames.clear(); f.varps.clear();
        check(Native950QuestRegistry.complete(p, key), def.name + ": pipeline runs");
        f.drain();
        check(f.varps.get(1297) != null && f.varps.get(1297) == def.points, def.name + ": varp 1297 = " + def.points + " on the wire, got " + f.varps.get(1297));
        for (int[] v : def.varps) check(f.varps.get(v[0]) != null && f.varps.get(v[0]) >= v[2], def.name + ": varp " + v[0] + " at its completed value on the wire, got " + f.varps.get(v[0]));
        for (int[] v : def.varbits) {
            int base = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(v[0]).baseVar;
            check(f.varps.get(base) != null && p.getVarsManager().getBitValue(v[0]) >= v[2], def.name + ": varbit " + v[0] + " (varp " + base + ") on the wire at its completed value");
        }
        check(Native950QuestCompletion.isOpen(p) && f.opened(1477, 736, 859), def.name + ": completion screen mounted");
        check(def.name.equals(name) && def.name.equals(f.text(859, 11)), def.name + ": cache title on the wire, got " + f.text(859, 11));
        check(expected.equals(f.text(859, 20)), def.name + ": reward lines, expected " + expected + ", got " + f.text(859, 20));
        boolean novice = def.difficulty == Native950QuestR6Pins.NOVICE;
        check(f.audio().contains(Native950QuestR6Pins.QUEST_COMPLETE_3) == novice, def.name + ": Quest Complete 3 plays " + (novice ? "(novice)" : "never (difficulty " + def.difficulty + ")"));
        String line = "Congratulations! You have completed: '" + name + "' - " + achievement;
        check(f.messages().contains(line), def.name + ": chat line '" + line + "', got " + f.messages());
        f.button(859, 44, 1, -1, -1);
        check(!Native950QuestCompletion.isOpen(p), def.name + ": Continue closes the screen");
        covered++;
    }
}
