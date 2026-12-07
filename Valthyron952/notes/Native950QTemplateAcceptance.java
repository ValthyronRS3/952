package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

// import static com.rs.game.player.client.Native950QMyQuest.*;   // TODO: your module's constants

/**
 * TEMPLATE (notes/Native950QTemplateAcceptance.java - compile-checked, never run). Copy it to
 * {@code game/com/rs/game/player/client/<ModuleClass>Acceptance.java}, rename the class, replace every TODO, and delete
 * the placeholder block once your module's constants are static-imported. The sections are the proof obligations A-L
 * of notes/QUEST-TESTING-950.md, in wiki order. Keep every step a real input; server-side calls only stage
 * preconditions. Run: {@code q_compile <wt> && q_run <wt> com.rs.game.player.client.<ModuleClass>Acceptance}.
 */
public final class Native950QTemplateAcceptance {
    // ---- TODO placeholders (delete when your module's constants are imported) ------------------------------------------
    static final int QUEST_KEY = 52;                                  // catalogue key from your dossier
    static final int STARTED = 1, STEP_2 = 2, COMPLETE = 6;           // cache stage values (dossier: started/completed + your mapping)
    static final int PENDING = 8;                                     // a flags bit for a pending reward, if you have one
    static final int START_NPC = 780, STEP_NPC = 781;                 // NPC ids (verified by name in the dumps, pinned)
    static final WorldTile START_TILE = new WorldTile(3151, 3410, 0), STEP_TILE = new WorldTile(3221, 3434, 0);
    static final int STEP_OBJECT = 31155, STEP_OBJECT_X = 3154, STEP_OBJECT_Y = 3398;
    static final int QUEST_ITEM = 1927, REWARD_ITEM = 1897, PREREQUISITE = 1;
    static final String REWARD_LINES = "1 Quest Point<br>TODO the wiki reward lines";

    public static void main(String[] args) {
        // No verifyCache argument: main() calls your registered module's verifyCacheBindings() (obligation A).
        Native950QuestAcceptanceKit.main(args, "<Quest name>", QUEST_KEY, new WorldTile(3152, 3410, 0), k -> {
            // ---- B. population: standing NPCs are used, missing ones are placed once ----------------------------------------
            k.populate(region -> 0 /* TODO: YourModule's own populator, not the global hook */, 0, START_TILE, STEP_TILE);
            k.liveWorld(START_TILE, STEP_TILE);                       // the live server's population of these regions
            k.expectPlacedOnce(START_NPC, START_TILE).expectPlacedOnce(STEP_NPC, STEP_TILE);
            NPC start = k.npc(START_NPC, START_TILE), step = k.npc(STEP_NPC, STEP_TILE);
            WorldObject object = k.object(STEP_OBJECT, STEP_OBJECT_X, STEP_OBJECT_Y, 0);
            k.setPrerequisitesComplete(PREREQUISITE);                 // prerequisite quests (stand-ins if not implemented here)
            int qp = k.questPoints();

            // ---- C. nothing before the start ------------------------------------------------------------------------------
            k.mark().talk(step).expectTranscript("TODO a pre-quest line").expectStage(0).expectNoReward();
            k.at(STEP_TILE).expectVisible(step, true);                // TODO: stage-gated NPCs expectVisible(npc, false)

            // ---- D. start: decline, unmet requirement, accept through the real menu ------------------------------------------
            k.talk(start).expectMenu("TODO Yes label", "TODO No label").choose("TODO No label").dialogue().expectStage(0);
            Native950QuestCatalog.Quest q = Native950QuestCatalog.get(QUEST_KEY); q.skills.add(new int[]{Skills.COOKING, 99});
            try { k.talk(start, "TODO Yes label").expectRequirementRefusal(); } finally { q.skills.clear(); }
            k.talk(start).walkAway().rawChoose(1).expectRejected().expectStage(0);  // G: an answer after walking off
            k.talk(start, "TODO Yes label").expectStage(STARTED).expectStatus(1);
            k.replay().expectRejected().expectStage(STARTED);         // G: a replayed Accept
            k.relog();                                                // F: relog after every stage

            // ---- E. every quick-guide step through real input (repeat per step, in wiki order) ------------------------------
            k.expectFails("stage " + STEP_2 + " before its step", () -> k.expectStage(STEP_2));   // negative control
            k.give(QUEST_ITEM, 1).vetoDeletes(() -> k.use(QUEST_ITEM, step).dialogue());      // H: veto keeps item and stage
            k.expectStage(STARTED).expectItem(QUEST_ITEM, 1);
            k.use(QUEST_ITEM, step).dialogue().expectStage(STEP_2).expectItem(QUEST_ITEM, 0);
            // G: a stale/forged multiloc form, sent from beside the object (objectAs approaches), refused with nothing changed ...
            k.objectAs(object, 1, STEP_OBJECT + 1 /* TODO: a form this client does not draw now */).expectRejected().expectStage(STEP_2).expectItem(QUEST_ITEM, 0);
            // ... and the in-reach positive control: the drawn form from the same place is answered
            k.object(object, "TODO option label").expectMessage("TODO the step's chat line");
            k.relog();

            // ---- H. full backpack at the reward: pending, then paid exactly once --------------------------------------------
            k.fill(0).mark().talk(start).expectStage(STEP_2, PENDING).expectNoReward();
            k.relog().unfill().mark();

            // ---- I. completion pipeline, rewards, relog ---------------------------------------------------------------------
            k.talk(start).expectTranscript("TODO the completion lines");
            k.expectStage(COMPLETE).expectItem(REWARD_ITEM, 1);
            k.expectCompleted(qp, REWARD_LINES);
            k.relog().expectVar(1297, qp + Native950QuestCatalog.get(QUEST_KEY).points);

            // ---- J. post-quest: the NPC's post-quest lines, no second reward -------------------------------------------------
            k.mark().talk(start).expectLine("TODO a post-quest line").expectNoReward();

            // ---- K. malformed saved rows ------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{COMPLETE + 1, 0}, new int[]{STARTED, 255});

            k.summary("TODO: one plain sentence of what this acceptance proved");
        });
    }
}
