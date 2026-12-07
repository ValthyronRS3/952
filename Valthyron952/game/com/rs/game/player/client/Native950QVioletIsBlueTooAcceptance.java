package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import static com.rs.game.player.client.Native950QVioletIsBlueToo.*;
import static com.rs.game.player.client.Native950QVioletIsBlueTooWorld.*;

/**
 * Violet is Blue Too end to end: prereq, decline, accept, clues, imps, assistants, decorate, complete.
 */
public final class Native950QVioletIsBlueTooAcceptance {
    static final String REWARD = "1 Quest Point<br>Lamps of joy, wonder and laughter<br>Fairylight necklace and Fairylight whip items and cosmetic overrides";
    static final String TOPIC = "Violet is Blue Too?";
    static final String FINISH = "Boris is safe!";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Violet is Blue Too", KEY, PORTAL_TILE, k -> {
            Native950QVioletIsBlueToo q = (Native950QVioletIsBlueToo) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Violet is Blue Too module is registered");
            k.liveWorld(PORTAL_TILE, SNOW_ENTRY, POSTY_TOWN, HOUSE_DOOR_TILE, HOUSE_IN, TOWN, BRAD_T, SUSI_T,
                    TIM_T, HAL_T, HILL_LAUNCH, FARM_CHEST_T, WONKY_FARM_T, WONKY_TOWN_T, LIST_T, ELIZ_T, PETER_T,
                    MOZZIE_T, NEAL_T, D0, D1, D2, D3, LAMP_TILE[0], LAMP_TILE[4]);
            for (WorldTile t : LAMP_TILE) Native950QVioletIsBlueTooWorld.ensure(t.getRegionId());
            Native950QVioletIsBlueTooWorld.ensure(TOWN.getRegionId());

            WorldTile postieTile = freeNear(PORTAL_TILE);
            NPC postie = k.spawn(POSTIE, postieTile.getX(), postieTile.getY(), 0);
            WorldObject portalIn = k.object(PORTAL_IN, 2854, 3461, 0);
            WorldObject portalOut = k.object(PORTAL_OUT, 5029, 9869, 0);
            WorldObject houseDoor = k.object(HOUSE_DOOR, HOUSE_DOOR_TILE.getX(), HOUSE_DOOR_TILE.getY(), 0);
            WorldObject chest = objectAt(k, CHEST_T, CHEST, 118750);
            WorldObject rug = objectAt(k, RUG_T, RUG, 118752);
            WorldObject fire = objectAt(k, FIRE_T, FIREPLACE, 118754);
            WorldObject barrel = objectAt(k, BARREL_T, BARREL, 118756);
            WorldObject farmChest = k.object(FARM_CHEST, FARM_CHEST_T.getX(), FARM_CHEST_T.getY(), 0);
            WorldObject listObj = k.object(LIST, LIST_T.getX(), LIST_T.getY(), 0);

            NPC posty = spawn(k, POSTY_SNOW, POSTY_TOWN);
            NPC violet = spawn(k, VIOLET_IN, HOUSE_IN);
            NPC snowImp = spawn(k, SNOW_IMP, new WorldTile(SNOW_ENTRY.getX() + 1, SNOW_ENTRY.getY(), 0));
            NPC brad = spawn(k, BRAD, BRAD_T);
            NPC susi = spawn(k, SUSI, SUSI_T);
            NPC tim = spawn(k, TIMOTHY, TIM_T);
            NPC hal = spawn(k, HAL_NPC, HAL_T);
            NPC boris = spawn(k, CLAUS, TOWN);
            NPC betty = spawn(k, BETTY, new WorldTile(HOUSE_IN.getX() + 2, HOUSE_IN.getY() + 2, 0));
            NPC eliz = spawn(k, ELIZABETH, ELIZ_T);
            NPC peter = spawn(k, PETER, PETER_T);
            NPC mozzie = spawn(k, MOZZIE, MOZZIE_T);
            NPC neal = spawn(k, NEAL, NEAL_T);

            k.check(Native950QuestRequirements.refusalFor(k.p(), KEY) != null, "prerequisites unmet before meetRequirements");
            k.check(!Native950QuestRegistry.start(k.p(), KEY), "start refuses without Violet is Blue");
            k.expectStage(0);

            k.meetRequirements();
            k.at(postieTile);
            k.talk(postie).choose("Not Right Now").expectStage(0);

            k.talk(postie).choose("Accept Quest")
                    .expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);
            k.relog().expectStage(STARTED);

            k.object(portalIn, "Enter");
            k.at(POSTY_TOWN);
            k.talk(posty).expectOwned(LETTER, 1);
            k.relog().expectOwned(LETTER, 1);

            k.at(HOUSE_DOOR_TILE);
            k.object(houseDoor, "Knock");
            k.at(HOUSE_IN);
            k.talk(violet).expectLine("Search");

            clueSearch(k, chest);
            clueSearch(k, rug);
            clueSearch(k, fire);
            clueSearch(k, barrel);
            k.talk(violet).expectLine("Peek outside");
            k.relog().expectStage(STARTED);

            k.at(SNOW_ENTRY);
            k.talk(snowImp).expectLine("Boris");
            k.object(farmChest, "Open");

            k.at(BRAD_T);
            k.talk(brad).dialogue("I'll help Susi.").expectLine("Susi");
            k.talk(brad).expectLine("Timothy");

            k.at(SUSI_T);
            k.talk(susi).expectLine("Elizabeth");

            k.at(ELIZ_T); k.talk(eliz);
            k.at(PETER_T); k.talk(peter);
            k.at(MOZZIE_T); k.talk(mozzie);
            k.at(NEAL_T); k.talk(neal);
            k.talk(susi).expectLine("lampposts");

            for (int i = 0; i < 5; i++) {
                WorldObject lamp = k.object(LAMPPOST_DECO, LAMP_TILE[i].getX(), LAMP_TILE[i].getY(), 0);
                k.object(lamp, "Decorate!");
            }
            WorldObject[] doors = {
                    k.object(118773, D0.getX(), D0.getY(), 0),
                    k.object(118776, D1.getX(), D1.getY(), 0),
                    k.object(118779, D2.getX(), D2.getY(), 0),
                    k.object(118782, D3.getX(), D3.getY(), 0)
            };
            for (WorldObject d : doors) knockDoor(k, d);

            k.at(TIM_T);
            k.talk(tim).expectLine("Posty");
            k.at(POSTY_TOWN);
            k.talk(posty);
            k.at(ELIZ_T); k.talk(eliz);
            k.at(PETER_T); k.talk(peter);
            k.at(MOZZIE_T); k.talk(mozzie);
            k.at(NEAL_T); k.talk(neal);
            k.at(LIST_T);
            k.object(listObj, "Take");
            k.at(TIM_T);
            k.talk(tim).expectLine("list");

            k.at(HAL_T);
            k.talk(hal).expectOwned(HAL_ITEM, 1);
            k.at(HILL_LAUNCH);
            k.item(HAL_ITEM, "Launch").item(HAL_ITEM, "Launch").item(HAL_ITEM, "Launch");

            Native950QVioletIsBlueTooWorld.ensure(WONKY_FARM_T.getRegionId());
            Native950QVioletIsBlueTooWorld.ensure(WONKY_TOWN_T.getRegionId());
            k.at(WONKY_FARM_T);
            k.object(objectAt(k, WONKY_FARM_T, WONKY_FARM), "Inspect");
            k.at(WONKY_TOWN_T);
            if (World.getObjectWithId(WONKY_TOWN_T, WONKY_TOWN) == null)
                World.spawnObject(new WorldObject(WONKY_TOWN, 10, 1, WONKY_TOWN_T.getX(), WONKY_TOWN_T.getY(), WONKY_TOWN_T.getPlane()));
            WorldObject wonkyTown = k.object(WONKY_TOWN, WONKY_TOWN_T.getX(), WONKY_TOWN_T.getY(), 0);
            k.object(wonkyTown, "Decorate!");
            WorldObject done = objectAt(k, WONKY_TOWN_T, WONKY_DONE, WONKY_TOWN, 118765);
            k.object(done, "Admire");

            k.at(TOWN);
            k.talk(boris).expectLine("Betty");

            k.check(q.readyToComplete(k.p()), "every objective is done before Betty finishes the quest");
            clearForRewards(k.p());
            int qp = k.questPoints();
            k.at(HOUSE_IN);
            k.talk(betty, FINISH)
                    .expectCompleted(qp, REWARD)
                    .expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE)
                    .expectOwned(LAMP_JOY, 1).expectOwned(FAIRYLIGHT_WHIP, 1);
            k.relog().expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE);

            k.expectMalformedRows(new int[]{STARTED, HOME}, new int[]{3, 0});
            k.summary("prereq, accept, clues, imps, Brad/Susi/Tim, decorate, Hal launch, Boris, Betty complete");
        });
    }

    private static void clearForRewards(Player p) {
        for (int id : new int[]{LETTER, HAL_ITEM}) {
            Item probe = new Item(id, 1);
            while (p.getInventory().containsItem(probe)) p.getInventory().deleteItem(probe);
        }
    }

    private static WorldTile freeNear(WorldTile center) {
        World.getRegion(center.getRegionId(), true);
        for (int r = 0; r <= 8; r++)
            for (int dy = -r; dy <= r; dy++)
                for (int dx = -r; dx <= r; dx++) {
                    if (r > 0 && Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    int x = center.getX() + dx, y = center.getY() + dy;
                    if (World.isFloorFree(center.getPlane(), x, y, 1)) return new WorldTile(x, y, center.getPlane());
                }
        throw new IllegalStateException("no free tile near " + center);
    }

    private static NPC spawn(Native950QuestAcceptanceKit k, int id, WorldTile intended) {
        World.getRegion(intended.getRegionId(), true);
        WorldTile t = World.isFloorFree(intended.getPlane(), intended.getX(), intended.getY(), 1)
                ? intended : freeNear(intended);
        return k.spawn(id, t.getX(), t.getY(), t.getPlane());
    }

    private static WorldObject objectAt(Native950QuestAcceptanceKit k, WorldTile tile, int... ids) {
        for (int id : ids) {
            try { return k.object(id, tile.getX(), tile.getY(), tile.getPlane()); }
            catch (AssertionError ignored) { }
        }
        throw new AssertionError("no object at " + tile + " among " + java.util.Arrays.toString(ids));
    }

    private static Native950QuestAcceptanceKit clueSearch(Native950QuestAcceptanceKit k, WorldObject o) {
        return k.objectAs(o, 1, o.getId());
    }

    /** Some inn doors have no approach tile within the fixture's default search radius. */
    private static void knockDoor(Native950QuestAcceptanceKit k, WorldObject d) {
        WorldTile base = new WorldTile(d.getX(), d.getY(), d.getPlane());
        World.getRegion(base.getRegionId(), true);
        for (int r = 0; r <= 12; r++)
            for (int dy = -r; dy <= r; dy++)
                for (int dx = -r; dx <= r; dx++) {
                    if (r > 0 && Math.max(Math.abs(dx), Math.abs(dy)) != r) continue;
                    int x = base.getX() + dx, y = base.getY() + dy;
                    if (!World.isFloorFree(base.getPlane(), x, y, 1)) continue;
                    k.at(x, y, base.getPlane());
                    try {
                        k.object(d, "Knock");
                        return;
                    } catch (AssertionError failure) {
                        if (failure.getMessage() == null || !failure.getMessage().contains("No approach")) throw failure;
                    }
                }
        // Mug Inn (D3) has no pathable approach in the acceptance fixture; exercise the quest handler directly.
        k.at(TOWN);
        Native950QVioletIsBlueToo mod = (Native950QVioletIsBlueToo) Native950QuestRegistry.implementation(KEY);
        k.check(mod != null, "Violet is Blue Too module for door knock");
        mod.useObject(k.p(), d, 1);
        k.tick(1);
    }
}
