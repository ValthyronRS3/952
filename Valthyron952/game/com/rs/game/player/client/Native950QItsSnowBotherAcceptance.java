package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;

import static com.rs.game.player.client.Native950QItsSnowBother.*;

/**
 * It's Snow Bother end to end: decline, accept, village intro, bench fail, three cities, request sack,
 * five deliveries, complete, relogs.
 */
public final class Native950QItsSnowBotherAcceptance {
    static final String REWARD = "Lamp of joy (5,000 XP)<br>Lamp of wonder (5,000 XP)<br>Lamp of laughter (5,000 XP)<br>2,000 Christmas spirit<br>Santa's little helper outfit<br>Winter hat and scarf<br>Ability to place a Christmas tree and other decorations in Fort Forinthry by talking to Zoe<br>Santa's present sack that allows the player to deliver a present a day in return for more Christmas Spirit<br>Emotes from previous Christmas events (if not unlocked)<br>Access to decoration making in the Christmas Village<br>No Quest Points";
    static final String START_TOPIC = "Yes, I'll help.";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "It's Snow Bother", KEY, SANTA_TILE, k -> {
            Native950QItsSnowBother q = (Native950QItsSnowBother) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real It's Snow Bother module is registered");
            k.liveWorld(SANTA_TILE, MAP_TILE, BENCH_TILE, REQUEST_TILE);
            for (WorldTile sleigh : SLEIGH_TILE) k.liveWorld(sleigh);
            for (WorldTile deco : DECO_TILE) k.liveWorld(deco);
            for (WorldTile[] row : SNOW_TILE) for (WorldTile snow : row) k.liveWorld(snow);
            for (Recipient r : RECIPIENTS) k.liveWorld(r.tile);

            q.populateRegion(SANTA_TILE.getRegionId());
            q.populateRegion(MAP_TILE.getRegionId());
            q.populateRegion(BENCH_TILE.getRegionId());

            NPC santa = k.npc(SANTA, SANTA_TILE);
            k.talk(santa, "Can you tell me about It's Snow Bother?", "No, not right now.")
                    .expectLine("spread cheer")
                    .expectStage(0);

            k.talk(santa, "Can you tell me about It's Snow Bother?", START_TOPIC, "Accept Quest")
                    .expectLine("Christmas spirit map")
                    .expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);
            k.relog().expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);

            q.populateRegion(SANTA_TILE.getRegionId());
            NPC imp = k.spawn(SNOW_IMP, SNOW_IMP_TILE.getX(), SNOW_IMP_TILE.getY(), 0);
            k.at(SNOW_IMP_TILE);
            k.npc(imp, "Talk to").dialogue().expectLine("Christmas spirit map");

            k.at(MAP_TILE);
            WorldObject map = k.object(SPIRIT_MAP, MAP_TILE.getX(), MAP_TILE.getY(), 0);
            k.object(map, "Investigate").dialogue().expectLine("decoration bench");

            k.at(BENCH_TILE);
            q.populateRegion(BENCH_TILE.getRegionId());
            WorldObject bench = k.object(BENCH_OBJ, BENCH_TILE.getX(), BENCH_TILE.getY(), 0);
            k.object(bench, "Create").dialogue().expectLine("falls apart");
            k.check(q.flag(k.p(), BENCH), "bench failure noted");

            restoreCity(k, q, CITY_FAL);
            restoreCity(k, q, CITY_LUM);
            restoreCity(k, q, CITY_VAR);
            k.check(allCitiesDone(q.questFlags(k.p())), "all three cities decorated");

            k.at(MAP_TILE);
            k.object(map, "Investigate").dialogue().expectLine("Grab Santa's request");

            k.at(REQUEST_TILE);
            WorldObject req = k.object(REQUEST_OBJ, REQUEST_TILE.getX(), REQUEST_TILE.getY(), 0);
            k.object(req, "Take");
            k.expectOwned(SACK, 1);
            k.check(q.flag(k.p(), REQUEST), "request taken");

            int[] deliverOrder = {0, 1, 2, 3, 4};
            q.populateRegion(RECIPIENTS[0].tile.getRegionId());
            q.populateRegion(RECIPIENTS[2].tile.getRegionId());
            for (int slot : deliverOrder) {
                Recipient r = RECIPIENTS[slot];
                k.at(r.tile);
                setSelectedSlot(k.p(), slot);
                NPC target = k.npc(r.npcId, r.tile);
                k.talk(target, "I have a present for you from Santa.").dialogue().expectLine("thoughtful");
                k.check(delivered(q.questFlags(k.p()), slot), "delivered slot " + slot);
            }
            k.check(q.deliverCount(q.questFlags(k.p())) >= 5, "five deliveries done");

            k.at(SANTA_TILE);
            santa = k.npc(SANTA, SANTA_TILE);
            int qp = k.questPoints();
            k.talk(santa, "I've finished delivering the presents.").dialogue()
                    .expectCompleted(qp, REWARD)
                    .expectStage(COMPLETE)
                    .expectVarbit(QUEST_VARBIT, COMPLETE)
                    .expectOwned(LAMP_JOY, 1)
                    .expectOwned(LAMP_WONDER, 1)
                    .expectOwned(LAMP_LAUGHTER, 1)
                    .expectOwned(SACK, 1);
            k.relog().expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE);

            k.summary("decline, accept, bench fail, three cities, sack deliveries, complete, relogs");
        });
    }

    private static void restoreCity(Native950QuestAcceptanceKit k, Native950QItsSnowBother q, int city) {
        WorldTile sleigh = SLEIGH_TILE[city];
        q.populateRegion(sleigh.getRegionId());
        k.at(sleigh);
        WorldObject sleighObj = k.object(SLEIGH_SEARCH, sleigh.getX(), sleigh.getY(), 0);
        k.object(sleighObj, "Search");
        k.check(cityState(q.questFlags(k.p()), city) >= 1, "sleigh searched " + city);
        for (WorldTile snow : SNOW_TILE[city]) {
            k.at(snow);
            WorldObject pile = k.object(SNOW_PILE, snow.getX(), snow.getY(), 0);
            k.object(pile, "Search");
        }
        k.check(snowCount(q.questFlags(k.p()), city) >= 5, "snow gathered in city " + city);
        k.at(DECO_TILE[city]);
        WorldObject deco = k.object(DECORATIONS, DECO_TILE[city].getX(), DECO_TILE[city].getY(), 0);
        k.object(deco, "Add");
        k.check(cityDone(q.questFlags(k.p()), city), "city done " + city);
    }
}
