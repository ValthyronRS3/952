package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Round-6 quests: one regression per player-facing defect, each driven through encrypted client inputs and
 * engine ticks and read back from decrypted frames. Written against APIs that already existed at baseline
 * 029136b, so the same source compiles there and reports FAIL for each defect; every case runs even when an
 * earlier one fails, and the program exits non-zero when any does.
 * <ol>
 * <li>A3-A5: finishing Cook's Assistant publishes varp 2492 and quest points (varp 1297), plays Quest Complete 3
 *     and prints the achievement chat line;</li>
 * <li>Gertrude's Cat can be accepted from Gertrude (varp 2175 = 1);</li>
 * <li>Ernest the Chicken can be accepted from Veronica (varp 2183 = 1);</li>
 * <li>A7: Fluffs at Gertrude's house is not drawn for a player who has not finished the quest (multi-NPC 7744);</li>
 * <li>A8: the grimy-key door stays locked from the corridor without the key.</li>
 * </ol>
 */
public final class Native950QuestR6Regressions {
    private static final List<String> results = new ArrayList<>();
    private static int failures;
    private interface Case { void run() throws Exception; }

    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> {
            run("R1 Cook's Assistant completion reaches the client (varps 2492/1297, jingle 21096, achievement line)", Native950QuestR6Regressions::cookPipeline);
            run("R2 Gertrude's Cat is startable from Gertrude (varp 2175 = 1)", () -> accept(780, new WorldTile(3151, 3410, 0), 52, 2175));
            run("R3 Ernest the Chicken is startable from Veronica (varp 2183 = 1)", () -> accept(285, new WorldTile(3110, 3330, 0), 5, 2183));
            run("R4 Fluffs at Gertrude's house is hidden before the quest", Native950QuestR6Regressions::fluffsHidden);
            run("R5 the grimy-key door stays locked without the key", Native950QuestR6Regressions::keyDoorLocked);
            return null;
        }).get(300, TimeUnit.SECONDS);
        for (String r : results) System.out.println(r);
        System.out.println(failures == 0 ? "PASS round-6 quest regressions: 5/5" : "FAIL round-6 quest regressions: " + failures + " of 5 failed");
        System.exit(failures == 0 ? 0 : 1);
    }
    private static void run(String name, Case c) {
        try { c.run(); results.add("PASS " + name); }
        catch (Throwable t) { failures++; results.add("FAIL " + name + ": " + t); }
    }
    private static void require(boolean ok, String why) { if (!ok) throw new AssertionError(why); }
    private static NPC place(int id, WorldTile t) {
        World.getRegion(t.getRegionId(), true);
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getPlane() == t.getPlane() && n.withinDistance(t, 3)) return n;
        NPC n = NPC.createNative950(id, t, 1); World.addNative950Npc(n); World.updateEntityRegion(n); return n;
    }
    private static void remove(NPC n) { if (n != null && World.containsNPC(n)) World.removeNative950Npc(n); }
    private static int through(Native950QuestTestFixture f, int max) {
        int pages = 0;
        while (f.player.getDialogueManager().hasDialogue() && f.dialogue() != 1188 && pages < max) { f.cont(); pages++; }
        return pages;
    }

    private static void cookPipeline() throws Exception {
        NPC cook = null;
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("r6-cook", new WorldTile(3209, 3214, 0))) {
            cook = place(Native950CooksAssistant.COOK_NPC, new WorldTile(3209, 3215, 0));
            Player p = f.player;
            Native950QuestProgress.set(p, Native950CooksAssistant.QUEST_KEY, Native950CooksAssistant.STARTED, Native950CooksAssistant.FLAG_ALL);
            f.move(3209, 3214, 0); f.frames.clear(); f.varps.clear();
            f.talk(cook);
            for (int i = 0; i < 12 && p.getDialogueManager().hasDialogue(); i++) { if (f.dialogue() == 1188) f.choose(1); else f.cont(); }
            require(Native950QuestProgress.stage(p, Native950CooksAssistant.QUEST_KEY) == Native950CooksAssistant.COMPLETE, "the cook's hand-in completes the quest");
            require(Native950QuestCompletion.isOpen(p), "completion screen open");
            require(f.varps.get(2492) != null && f.varps.get(2492) == 2, "varp 2492 = 2 on the wire, got " + f.varps.get(2492));
            require(f.varps.get(1297) != null && f.varps.get(1297) == 1, "varp 1297 (quest points) = 1 on the wire, got " + f.varps.get(1297));
            require(f.audio().contains(21096), "Quest Complete 3 (index-40 archive 21096) plays, audio sent: " + f.audio());
            require(f.said("Congratulations! You have completed: 'Cook's Assistant' - Complete this quest."), "the achievement chat line, got " + f.messages());
        } finally { remove(cook); }
    }

    private static void accept(int npcId, WorldTile tile, int key, int varp) throws Exception {
        NPC n = null;
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("r6-accept-" + key, new WorldTile(tile.getX() + 1, tile.getY(), tile.getPlane()))) {
            n = place(npcId, tile);
            Player p = f.player; f.frames.clear(); f.varps.clear();
            f.talk(n);
            require(p.getDialogueManager().hasDialogue(), "encrypted Talk-to opens a conversation");
            through(f, 20);
            require(f.dialogue() == 1188, "the conversation reaches a choice, got interface " + f.dialogue());
            f.choose(1); f.run(1);
            require(Native950QuestProgress.stage(p, key) == 1, "choosing Accept Quest starts quest " + key + ", stage " + Native950QuestProgress.stage(p, key));
            require(f.varps.get(varp) != null && f.varps.get(varp) == 1, "varp " + varp + " = 1 on the wire, got " + f.varps.get(varp));
        } finally { remove(n); }
    }

    private static void fluffsHidden() throws Exception {
        NPC fluffs = null;
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("r6-fluffs", new WorldTile(3149, 3409, 0))) {
            fluffs = place(7742, new WorldTile(3148, 3411, 0));
            f.move(3149, 3409, 0);
            require(Native950QuestProgress.stage(f.player, 52) == 0, "a new character");
            require(!f.view.canInteract(f.player, fluffs.getIndex()), "Fluffs at Gertrude's house must not be drawn before Gertrude's Cat stage 5 (cache multi-NPC 7744)");
        } finally { remove(fluffs); }
    }

    private static void keyDoorLocked() throws Exception {
        try (Native950QuestTestFixture f = new Native950QuestTestFixture("r6-door", new WorldTile(3107, 3369, 0))) {
            WorldTile t = new WorldTile(3107, 3368, 0); World.getRegion(t.getRegionId(), true);
            WorldObject door = World.getObjectWithSlot(t, 0);
            require(door != null && door.getId() == 131, "door 131 on the map");
            f.move(3107, 3369, 0);
            f.objectClick(door, 1, 131); f.run(4);
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, 3107, 3369, 0, 1, new FixedTileStrategy(3110, 3366), false);
            require(steps < 0 || RouteFinder.lastIsAlternative(), "without the grimy key the tube room must stay closed (route found: " + steps + ")");
            require(f.said("The door is locked."), "the transcript's 'The door is locked.', got " + f.messages());
        }
    }
}
