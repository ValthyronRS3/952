package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950QHeartstealer.*;

/**
 * Heartstealer end to end: decline, accept, three prep tasks (any order here: masks, bombs, plans),
 * gala tokens, basement levers, complete, Thieving lamp claim, relogs.
 */
public final class Native950QHeartstealerAcceptance {
    static final String REWARD = "1 Quest Point<br>Scarlet Thief's mask cosmetic override<br>Scarlet Thief's outfit cosmetic override<br>Heartstealer title<br>2,500 Thieving XP lamp by talking to Caelyn post-quest (requires 20 Thieving)";
    static final String START_TOPIC = "Can you tell me about the Heartstealer job?";
    static final String THESSALIA_TOPIC = "Buy masquerade masks for Caelyn.";

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Heartstealer", KEY, CAELYN_TILE, k -> {
            Native950QHeartstealer q = (Native950QHeartstealer) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Heartstealer module is registered");
            k.liveWorld(CAELYN_TILE, THESSALIA_TILE, CURATOR_TILE, MUSEUM_OUTSIDE,
                    WORKBENCH_TILE, PARTS_TILE, FISH_TILE, POWDER_TILE,
                    GALA_HUB, GALA_UPPER, BASEMENT_HUB, DISPLAY_TILE);
            q.populateRegion(PARTS_TILE.getRegionId());
            q.populateRegion(GALA_HUB.getRegionId());
            q.populateRegion(BASEMENT_HUB.getRegionId());

            NPC caelyn = k.npc(CAELYN, CAELYN_TILE);
            NPC annette = k.npc(ANNETTE, new WorldTile(CAELYN_TILE.getX() + 1, CAELYN_TILE.getY(), 1));
            NPC thessalia = k.npc(THESSALIA, THESSALIA_TILE);
            NPC curator = k.npc(CURATOR, CURATOR_TILE);

            // ---- decline -----------------------------------------------------------------------------------
            k.talk(caelyn, START_TOPIC, "No, not right now.")
                    .expectLine("Come back when you're ready")
                    .expectStage(0);

            // ---- accept ------------------------------------------------------------------------------------
            k.talk(caelyn, START_TOPIC, "Yes, I'll help.", "Accept Quest")
                    .expectLine("three things")
                    .expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);
            k.relog().expectStage(STARTED).expectVarbit(QUEST_VARBIT, STARTED);
            q.populateRegion(PARTS_TILE.getRegionId());

            // ---- masks (Thessalia) -------------------------------------------------------------------------
            k.at(THESSALIA_TILE);
            k.npc(thessalia, "Talk to").dialogue().expectOwned(MASKS_ITEM, 1);
            k.check(q.flag(k.p(), MASKS), "masquerade masks flag");

            // ---- bombs (10-step sequence) ------------------------------------------------------------------
            k.at(WORKBENCH_TILE);
            WorldTile[] bombTiles = {POWDER_TILE, PARTS_TILE, WORKBENCH_TILE, FISH_TILE,
                    POWDER_TILE, PARTS_TILE, WORKBENCH_TILE, FISH_TILE, POWDER_TILE, PARTS_TILE};
            for (WorldTile tile : bombTiles) {
                k.at(tile);
                WorldObject o = workshopAt(tile);
                k.objectAs(o, 1, o.getId());
            }
            k.expectOwned(BOMBS_ITEM, 1);
            k.check(q.flag(k.p(), BOMBS), "smoke bombs ready");

            // ---- plans -------------------------------------------------------------------------------------
            k.at(CAELYN_TILE);
            caelyn = k.npc(CAELYN, CAELYN_TILE);
            k.npc(caelyn, "Talk to").dialogue().expectLine("pickpocket").expectOwned(PAPER, 1);
            k.at(CURATOR_TILE);
            k.npc(curator, "Pickpocket").dialogue().expectOwned(PLANS_ITEM, 1);
            k.at(CAELYN_TILE);
            caelyn = k.npc(CAELYN, CAELYN_TILE);
            k.npc(caelyn, "Talk to").dialogue().expectItem(PLANS_ITEM, 0);
            k.check(q.flag(k.p(), PLANS), "gala plans handed in");
            k.relog().expectStage(STARTED).expectOwned(BOMBS_ITEM, 1);

            // ---- museum gala -------------------------------------------------------------------------------
            q.populateRegion(MUSEUM_OUTSIDE.getRegionId());
            k.at(MUSEUM_OUTSIDE);
            NPC caelynGala = k.npc(CAELYN_GALA, MUSEUM_OUTSIDE);
            k.npc(caelynGala, "Talk to").dialogue().expectOwned(SCARLET_MASK, 1);
            k.check(q.flag(k.p(), HEIST), "scarlet mask issued");
            k.npc(caelynGala, "Talk to").dialogue().expectLine("Good luck");
            k.check(q.flag(k.p(), ENTERED), "entered gala instance");
            q.populateRegion(GALA_HUB.getRegionId());

            // ---- tokens (cast spawned beside the player on gala entry) -------------------------------------
            k.at(GALA_HUB);
            ensureGalaNpc(k, q, BARTENDER);
            ensureGalaNpc(k, q, ATTENDEE);
            ensureGalaNpc(k, q, MASKED);
            ensureGalaNpc(k, q, MORDAUT);
            NPC bartender = nearest(k, BARTENDER);
            k.npc(bartender, "Talk to").dialogue();
            k.check(q.flag(k.p(), TOK_BAR), "drink token");
            NPC attendee = nearest(k, ATTENDEE);
            k.npc(attendee, "Talk to").dialogue();
            k.check(q.flag(k.p(), TOK_PICK), "pickpocket token");
            NPC masked = nearest(k, MASKED);
            k.npc(masked, "Talk to").dialogue().expectLine("win");
            k.check(q.flag(k.p(), TOK_DANCE), "dance token");
            q.populateRegion(GALA_HUB.getRegionId());
            k.p().setNextWorldTile(GALA_HUB);
            WorldObject cheese = k.object(CHEESE_CRATE, GALA_HUB.getX() - 1, GALA_HUB.getY() - 1, 0);
            q.useObject(k.p(), cheese, 1);
            k.check(q.flag(k.p(), CHEESE), "cheese found");
            NPC mordaut = nearest(k, MORDAUT);
            k.npc(mordaut, "Talk to").dialogue().expectLine("token");
            k.check(q.flag(k.p(), TOK_MORD), "cheese token");

            // ---- dwarf / basement --------------------------------------------------------------------------
            k.at(GALA_UPPER);
            q.placeGalaNpcPublic(k.p(), DWARF, k.p().getX(), k.p().getY());
            ensureGalaNpc(k, q, DWARF);
            NPC dwarf = nearest(k, DWARF);
            k.npc(dwarf, "Talk to").dialogue().expectLine("downstairs");
            k.check(q.flag(k.p(), DISTRACT), "distracted guards");

            k.at(BASEMENT_HUB);
            WorldObject levN = k.object(LEVER_N, BASEMENT_HUB.getX() - 2, BASEMENT_HUB.getY(), 0);
            pullLever(k, q, levN);
            WorldObject levE = k.object(LEVER_E, BASEMENT_HUB.getX(), BASEMENT_HUB.getY(), 0);
            pullLever(k, q, levE);
            WorldObject levW = k.object(LEVER_W, BASEMENT_HUB.getX() + 2, BASEMENT_HUB.getY(), 0);
            pullLever(k, q, levW);
            k.check(q.leversDone(k.p()), "all levers pulled");
            k.p().setNextWorldTile(DISPLAY_TILE);
            WorldObject display = k.object(DISPLAY_OPEN, DISPLAY_TILE.getX(), DISPLAY_TILE.getY(), 0);
            q.useObject(k.p(), display, 1);
            display = k.object(DISPLAY_TAKE, DISPLAY_TILE.getX(), DISPLAY_TILE.getY(), 0);
            q.useObject(k.p(), display, 1);
            k.dialogue().expectLine("Heartstealer");
            k.check(q.flag(k.p(), RUBY), "ruby stolen");

            // ---- complete ----------------------------------------------------------------------------------
            int qp = k.questPoints();
            k.at(CAELYN_TILE);
            caelyn = k.npc(CAELYN, CAELYN_TILE);
            k.npc(caelyn, "Talk to").dialogue()
                    .expectCompleted(qp, REWARD)
                    .expectStage(COMPLETE)
                    .expectVarbit(QUEST_VARBIT, COMPLETE)
                    .expectOwned(SCARLET_MASK_BANK, 1);
            k.check(q.flag(k.p(), RUBY), "ruby flag kept at complete");
            k.relog().expectStage(COMPLETE).expectVarbit(QUEST_VARBIT, COMPLETE);

            // ---- post lamp (members + 20 Thieving) ---------------------------------------------------------
            k.p().setDonator(true);
            k.giveSkills(Skills.THIEVING, 20);
            k.talk(caelyn, "Do you have a reward for me?").expectOwned(LAMP, 1);
            k.check(q.flag(k.p(), LAMP_CLAIMED), "Thieving lamp claimed");

            k.summary("decline, accept, masks/bombs/plans, gala tokens, levers, complete, lamp, relogs");
        });
    }

    private static void pullLever(Native950QuestAcceptanceKit k, Native950QHeartstealer q, WorldObject o) {
        k.p().setNextWorldTile(new WorldTile(o.getX(), o.getY(), o.getPlane()));
        q.world.pullLever(k.p(), o);
    }

    private static void ensureGalaNpc(Native950QuestAcceptanceKit k, Native950QHeartstealer q, int id) {
        try { nearest(k, id); return; } catch (AssertionError ignored) { }
        q.placeGalaNpcPublic(k.p(), id, k.p().getX(), k.p().getY());
    }

    private static NPC nearest(Native950QuestAcceptanceKit k, int id) {
        NPC best = null;
        int bestD = Integer.MAX_VALUE;
        for (NPC n : com.rs.game.World.getNPCs()) {
            if (n == null || n.getId() != id || n.getPlane() != k.p().getPlane()) continue;
            int d = Math.max(Math.abs(k.p().getX() - n.getX()), Math.abs(k.p().getY() - n.getY()));
            if (d > 15 || d >= bestD) continue;
            bestD = d;
            best = n;
        }
        if (best == null) throw new AssertionError("no NPC " + id + " near " + k.p());
        return best;
    }

    private static WorldObject workshopAt(WorldTile t) {
        World.getRegion(t.getRegionId(), true);
        for (int slot = 0; slot <= 3; slot++) {
            WorldObject o = World.getObjectWithSlot(t, slot);
            if (o == null) continue;
            int id = o.getId();
            if (id == POWDER || id == POWDER_A || id == PARTS || id == PARTS_A
                    || id == WORKBENCH || id == WORKBENCH_A || id == FISH || id == FISH_A) return o;
        }
        throw new AssertionError("no workshop object at " + t);
    }
}
