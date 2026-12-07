package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/**
 * Recheck probe: does Native950QuestScene.begin stop a player whose NPC approach was already pending (clicked before the
 * scene began)? The scene doc says it "stops the player where they stand" and the router "refuses world clicks".
 */
public final class ScenePendingApproachProbe {
    static final class Claim implements Native950QuestModule {
        int talks;
        public int key() { return 29; }
        public int status(Player p) { return 0; }
        public boolean start(Player p) { return false; }
        public int[] npcIds() { return new int[]{284, 15946}; }
        public boolean handlesNpc(Player p, NPC n, int option) { return option == 1; }
        public void interactNpc(Player p, NPC n, int option) { talks++; p.sendMessage("CLAIM TALK"); }
    }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
    static void run() throws Exception {
        Native950Clues.Step step = Native950Clues.STEPS[1];
        World.getRegion(step.tile().getRegionId(), true);
        Native950Clues.populateRegion(step.tile().getRegionId());
        NPC doric = null;
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == 284 && n.withinDistance(step.tile(), 8)) doric = n;
        System.out.println("doric at " + doric);
        Claim claim = new Claim();
        Native950QuestRegistry.registerTestModule(claim);
        Native950QuestTestFixture f = new Native950QuestTestFixture("scenepend", new WorldTile(doric.getX(), doric.getY() - 3, 0));
        try {
            Player p = f.player;
            // find a free tile 6-9 tiles away with a route
            WorldTile start = null;
            for (int d = 6; d <= 9 && start == null; d++) for (int[] v : new int[][]{{0,-1},{0,1},{1,0},{-1,0}}) {
                int x = doric.getX() + v[0] * d, y = doric.getY() + v[1] * d;
                if (World.isFloorFree(0, x, y, 1)) { start = new WorldTile(x, y, 0); break; }
            }
            f.move(start.getX(), start.getY(), 0); f.sync();
            System.out.println("start " + p.getX() + "," + p.getY() + " distance " + Math.max(Math.abs(p.getX() - doric.getX()), Math.abs(p.getY() - doric.getY())));
            f.npcClick(doric, 1); f.run(1);
            WorldTile atBegin = new WorldTile(p);
            Native950QuestScene.begin(p, 30);
            System.out.println("scene begun at " + atBegin.getX() + "," + atBegin.getY() + " active=" + Native950QuestScene.active(p));
            f.run(10);
            System.out.println("RESULT after 10 ticks in the scene: at " + p.getX() + "," + p.getY() + " moved=" + !atBegin.matches(p)
                    + " module talks=" + claim.talks + " dialogue=" + p.getDialogueManager().hasDialogue() + " sceneActive=" + Native950QuestScene.active(p));
        } finally { f.close(); Native950QuestRegistry.unregisterTestModule(claim); }
    }
}
