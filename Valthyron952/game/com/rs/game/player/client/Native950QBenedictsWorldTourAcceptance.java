package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import static com.rs.game.player.client.Native950QBenedictsWorldTour.*;
import static com.rs.game.player.client.Native950QBenedictsWorldTourSites.*;

/**
 * Benedict's World Tour end to end: decline, Accept, scrapbook, every Take site in order with milestone lamps,
 * completion on the 16th find - with a relog after signature stages.
 */
public final class Native950QBenedictsWorldTourAcceptance {
    static final String REWARD = "Free players can find the first 9 of 16 locations, and earn 2 small XP lamps and 1 large XP lamp<br>No Quest Points";
    static final String TOPIC = "Ask about Benedict's World Tour.";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Benedict's World Tour (miniquest)", KEY, BENEDICT_TILE, k -> {
            Native950QBenedictsWorldTour q = (Native950QBenedictsWorldTour) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Benedict's World Tour module is registered");
            WorldTile[] tiles = new WorldTile[COUNT];
            for (int i = 0; i < COUNT; i++) tiles[i] = TILE[i];
            k.liveWorld(concat(BENEDICT_TILE, tiles));
            for (int i = 0; i < COUNT; i++) Native950QBenedictsWorldTourSites.ensure(TILE[i].getRegionId());
            NPC benedict = k.npc(BENEDICT, BENEDICT_TILE);
            WorldObject[] sites = new WorldObject[COUNT];
            for (int i = 0; i < COUNT; i++) sites[i] = k.object(BASE[i], TILE[i].getX(), TILE[i].getY(), TILE[i].getPlane());

            // ---- decline -----------------------------------------------------------------------------------
            k.talk(benedict, TOPIC, "No, I don't have time for this!")
                    .expectLine("That is a shame")
                    .expectStage(0);

            // ---- accept ------------------------------------------------------------------------------------
            k.talk(benedict, TOPIC, "Yes, I'd be happy to help.", "Accept Quest")
                    .expectLine("scrapbook of my sketches")
                    .expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED)
                    .expectOwned(SCRAPBOOK, 1);
            k.relog().expectStage(STARTED).expectOwned(SCRAPBOOK, 1);

            // ---- every site, with lamp milestones ----------------------------------------------------------
            int qp = k.questPoints();
            int small = 0, large = 0;
            for (int i = 0; i < COUNT; i++) {
                k.at(TILE[i]);
                q.publishShows(k.p());
                k.expectForm(sites[i], TAKE[i]);
                k.object(sites[i], "Take").dialogue().expectLine("missing possessions");
                int found = i + 1;
                if (found == 4 || found == 8 || found == 12) { small++; k.expectOwned(SMALL_LAMP, small); }
                if (found == 9 || found == 16) { large++; k.expectOwned(LARGE_LAMP, large); }
                if (found == 16) {
                    k.expectCompleted(qp, REWARD)
                            .expectStage(COMPLETE, ALL | Native950QuestRewards.DELIVERED)
                            .expectVarbit(QUEST_VARBIT, COMPLETE);
                } else {
                    k.expectStage(STARTED);
                    k.check(collected(q.questFlags(k.p()), i), "site " + i + " flagged collected");
                }
                if (found == 9) k.relog().expectStage(STARTED).expectOwned(LARGE_LAMP, 1);
            }

            k.talk(benedict, TOPIC).expectLine("Let's keep this little mishap between us");
            k.expectMalformedRows(new int[]{STARTED, ALL}, new int[]{3, 0});
            k.summary("decline, Accept, scrapbook, sixteen Takes with lamps, complete on 16th, malformed rows");
        });
    }

    private static WorldTile[] concat(WorldTile first, WorldTile[] rest) {
        WorldTile[] out = new WorldTile[rest.length + 1];
        out[0] = first;
        System.arraycopy(rest, 0, out, 1, rest.length);
        return out;
    }
}
