package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950QNecromancy.*;

/**
 * Necromancy! start to finish through {@link Native950QuestAcceptanceKit}: every Quick-guide step as an encrypted client
 * input in wiki order (the white portal north of Draynor's lodestone, Death in his office, Death at the City of Um ritual
 * site, the four mounds of dust, the bones on the pedestal, the four candles, two Commune I glyphs, the depleted Elemental
 * I repaired, the skull platform's makeshift communion, the Well of Souls, Sostratus's death guard, both ghost trolls
 * killed through native combat with the guard wielded, Conjure Skeleton Warrior learned through the talent owner, the
 * skull lantern and the 25 ectoplasm, and the completion), varbit 53549 on the wire after each, relogs, stale and forged
 * inputs, the full-backpack and vetoed hand-overs, the owed reward, post-quest behaviour, and the veteran rule: a
 * character who already trains Necromancy keeps the ritual site and Sostratus's kit without the quest.
 */
public final class Native950QNecromancyAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>" + REWARD_TEXT;

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, NAME, QUEST_KEY, new WorldTile(DRAYNOR_ARRIVAL), k -> {
            Native950QNecromancy m = Native950QNecromancy.module();
            k.check(m != null, "Necromancy! is the registered module for key 332");

            // ---- A/B: Angurvadal and the four site characters placed once; Ted and Um's Malignius stand in the city table ----
            k.populate(r -> Native950QuestSpawns.ensure(m, r), 5, ANGURVADAL_TILE, DEATH_TILE);
            k.liveWorld(PORTAL_TILE, DEATH_TILE, TED_TILE);
            k.expectPlacedOnce(DEATH, DEATH_TILE).expectPlacedOnce(LUPE, LUPE_TILE).expectPlacedOnce(SOSTRATUS, SOSTRATUS_TILE)
                    .expectPlacedOnce(MALIGNIUS, MALIGNIUS_TILE).expectPlacedOnce(ANGURVADAL, ANGURVADAL_TILE);
            NPC death = k.npc(DEATH, DEATH_TILE), lupe = k.npc(LUPE, LUPE_TILE), sostratus = k.npc(SOSTRATUS, SOSTRATUS_TILE),
                    malignius = k.npc(MALIGNIUS, MALIGNIUS_TILE), ted = k.npc(TED, TED_TILE.getX(), TED_TILE.getY(), 1);
            WorldObject portal = k.object(PORTAL, PORTAL_TILE.getX(), PORTAL_TILE.getY(), 0),
                    pedestal = k.object(PEDESTAL, PEDESTAL_TILE.getX(), PEDESTAL_TILE.getY(), 1),
                    platform = k.object(PLATFORM, PLATFORM_TILE.getX(), PLATFORM_TILE.getY(), 1),
                    well = k.object(WELL_OF_SOULS, WELL_TILE.getX(), WELL_TILE.getY(), 1);
            int qp = k.questPoints();

            // ---- C: nothing before the start; the site's characters are not drawn; a newcomer gets no free kit -------------
            k.at(SITE_ARRIVAL).expectVisible(death, false).expectVisible(lupe, false).expectVisible(sostratus, false).expectVisible(malignius, false);
            k.check(Native950QNecromancy.kitRefusal(k.p()) != null, "a newcomer gets Sostratus's free kit only after the quest");
            k.check(m.acceptsObject(k.p(), pedestal, 1) && m.acceptsObject(k.p(), well, 1), "before the quest the ritual site is the tutorial's for a newcomer");
            k.mark().object(pedestal, "Place focus").expectLine("I shouldn't mess with this right now.").expectStage(0).expectNoReward();
            k.expectFails("Death drawn before the quest", () -> k.expectVisible(death, true));

            // ---- D: the portal's offer: decline, the requirement gate, a walked-away answer, then Accept ------------------------
            k.at(DRAYNOR_ARRIVAL).object(portal, "Enter").expectLine("Wait, was this portal always here?");
            drive(k).expectMenu("Accept Quest", "Not Right Now");
            drive(k.choose("Not Right Now")).expectLine("I'm not sure I want to mess with this just yet...").expectStage(0).expectStatus(0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(QUEST_KEY); int[] fake = {Skills.COOKING, 99}; def.skills.add(fake);
            try { k.object(portal, "Enter"); drive(k, "Accept Quest").expectRequirementRefusal(); } finally { def.skills.remove(fake); }
            k.object(portal, "Enter"); drive(k).expectMenu("Accept Quest", "Not Right Now");
            k.walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 5 before Accept", () -> k.expectStage(STARTED));

            // ---- 1. Accept: the sword strikes the player down; Death's office ------------------------------------------------
            k.object(portal, "Enter"); drive(k, "Accept Quest").expectLine("Here goes nothing...").expectLine("A runed sword, Angurvadal, pops out from the portal.")
                    .expectLine("The sword instantly kills you. Everything goes black...");
            k.tick(3).expectStage(OFFICE).expectStatus(1).expectVarbit(QUEST_VARBIT, OFFICE);
            Native950Instances.Instance office = Native950DeathsOffice.officeOf(k.p());
            k.check(office != null && office.containsTile(k.p()), "the player wakes in their own copy of Death's office, at " + k.p());
            NPC officeDeath = null;
            for (NPC n : office.npcs()) if (n.getId() == DEATH_OFFICE) officeDeath = n;
            k.check(officeDeath != null, "Death sits in the office");
            k.replay().expectRejected().expectStage(OFFICE);

            // ---- 2. Death: the sword, Rasial's voice, the Underworld -----------------------------------------------------------
            k.expectFails("stage 20 before Death", () -> k.expectStage(ARRIVED));
            k.talk(officeDeath).expectLine("The manner of mortal deaths are normally plain to me");
            drive(k).expectLine("They say 'Anguish.'").expectLine("I am the First Necromancer!");
            settle(k).expectStage(ARRIVED).expectVarbit(QUEST_VARBIT, ARRIVED);
            k.check(inSite(k.p()), "Death brought the player to the Um ritual site, at " + k.p());
            k.check(Native950DeathsOffice.officeOf(k.p()) == null || !Native950DeathsOffice.officeOf(k.p()).containsTile(k.p()), "the office is left behind");
            k.expectVisible(death, true).expectVisible(lupe, true).expectVisible(sostratus, true).expectVisible(malignius, true);
            k.relog();
            k.expectStage(ARRIVED);

            // ---- 3. Death again: Rasial's visit, Lupe and Sostratus, Malignius summoned ----------------------------------------
            k.talk(death).expectLine("Good, I hoped you would be prompt.");
            drive(k).expectLine("Rasial and Hermod leave.").expectLine("Death summons Malignius Mortifer.").expectLine("You need to sweep away all the dust before we can start.");
            k.expectStage(DUST, 0).expectVarbit(QUEST_VARBIT, DUST);
            k.talk(malignius).expectLine("Ritual sites vary in size and shape.");
            drive(k);

            // ---- 4. the four mounds of dust ------------------------------------------------------------------------------------
            k.tick(2);
            NPC[] glyphs = new NPC[5], lights = new NPC[4];
            refresh(k, m, glyphs, lights);
            k.check(glyphs[1].getId() == MOUND_SQUARE && glyphs[2].getId() == MOUND_SQUARE && lights[0].getId() == MOUND_PENTAGON && lights[3].getId() == MOUND_PENTAGON,
                    "four mounds of dust cover two glyph spots and two light source spots");
            k.check(glyphs[4].getId() == ELEMENTAL_DEPLETED, "the depleted Elemental I waits on its spot");
            k.npc(glyphs[4], "Repair").expectLine("I should be clearing the dust off this ritual site's component spots.").expectStage(DUST, 0);
            drive(k);
            int cleared = 0;
            for (int mi = 0; mi < 4; mi++) {
                refresh(k, m, glyphs, lights);
                NPC mound = mi == 0 ? glyphs[1] : mi == 1 ? glyphs[2] : mi == 2 ? lights[0] : lights[3];
                k.npc(mound, "Clear").expectMessage("You sweep away the mound of dust, freeing up the component spot for use.");
                cleared++;
                if (cleared < 4) { k.expectStage(DUST, (1 << cleared) - 1 == 0 ? 0 : k.flags()); k.check(Integer.bitCount(k.flags()) == cleared, cleared + " mounds cleared"); }
                if (cleared == 2) { k.relog(); k.expectStage(DUST); k.tick(2); refresh(k, m, glyphs, lights); }
            }
            k.expectMessage("Task complete - Clear mounds of dust.").expectStage(FOCUS, 0).expectVarbit(QUEST_VARBIT, FOCUS);

            // ---- 5. the bones on the pedestal -------------------------------------------------------------------------------------
            drive(k).expectLine("communion rituals require bones").expectLine("Place the bones onto the pedestal.");
            k.expectItem(GRUBBY_BONES, 1);
            k.give(INK, 1).use(INK, GRUBBY_BONES).expectMessage(NOTHING).expectItem(GRUBBY_BONES, 1).take(INK);
            k.talk(malignius).expectLine("Place the bones onto the pedestal.").expectItem(GRUBBY_BONES, 1);   // no second set
            drive(k);
            k.relog();
            k.expectFails("stage 35 before the focus", () -> k.expectStage(LIGHTS));
            k.vetoDeletes(() -> k.object(pedestal, "Place focus"));
            k.expectStage(FOCUS).expectItem(GRUBBY_BONES, 1);                                          // H: a vetoed placement moves nothing
            k.object(pedestal, "Place focus").expectMessage("Task complete - Place focus object.").expectItem(GRUBBY_BONES, 0)
                    .expectStage(LIGHTS, 0).expectVarbit(QUEST_VARBIT, LIGHTS).expectVarbit(PEDESTAL_VARBIT, 1);
            drive(k).expectLine("I suppose you'd better place the...candles next.").expectItem(CANDLE_ITEM, 4);

            // ---- 6. the four candles on the light source spots ---------------------------------------------------------------------
            k.tick(2); refresh(k, m, glyphs, lights);
            k.npc(glyphs[0], "Draw glyph").expectLine("I need to place the light sources needed for this ritual.").expectStage(LIGHTS, 0);
            drive(k);
            k.mark();
            for (int j = 0; j < 4; j++) {
                refresh(k, m, glyphs, lights);
                k.check(lights[j].getId() == LIGHT_SPOT, "light source spot " + j + " is free");
                k.npc(lights[j], "Place light source");
                if (j < 3) k.expectStage(LIGHTS, CANDLES & ((1 << (5 + j)) - 1) & ~0xF).expectItem(CANDLE_ITEM, 3 - j);
                if (j == 1) { k.relog(); k.expectStage(LIGHTS); k.tick(2); }
            }
            k.expectMessage("Task complete - Place light sources.").expectStage(GLYPHS, 0).expectVarbit(QUEST_VARBIT, GLYPHS).expectItem(CANDLE_ITEM, 0);
            drive(k).expectLine("Oh, I have ink!").expectLine("As I was saying, we now need to draw the required glyphs.").expectItem(INK, 2 * COMMUNE_INK);

            // ---- 7. two Commune I glyphs -----------------------------------------------------------------------------------------------
            k.tick(2); refresh(k, m, glyphs, lights);
            k.npc(glyphs[0], "Draw glyph").expectStage(GLYPHS, 1 << 8).expectItem(INK, COMMUNE_INK);
            k.tick(2); refresh(k, m, glyphs, lights);
            k.check(glyphs[0].getId() == COMMUNE, "the first spot now shows Commune I");
            k.npc(glyphs[0], "Draw glyph").expectLine("I don't need to mess with this glyph right now.").expectItem(INK, COMMUNE_INK);
            drive(k);
            k.relog(); k.expectStage(GLYPHS, 1 << 8); k.tick(2); refresh(k, m, glyphs, lights);
            k.expectFails("stage 45 after one glyph", () -> k.expectStage(REPAIR));
            k.npc(glyphs[3], "Draw glyph").expectMessage("Task complete - Draw glyphs.").expectStage(REPAIR, (1 << 8) | (1 << 11)).expectVarbit(QUEST_VARBIT, REPAIR).expectItem(INK, 0);
            drive(k).expectLine("I see a depleted glyph there already.").expectItem(INK, ELEMENTAL_INK);

            // ---- 8. the depleted Elemental I repaired -----------------------------------------------------------------------------------
            k.tick(2); refresh(k, m, glyphs, lights);
            k.npc(glyphs[4], "Clear").expectMessage("You cannot do that in the tutorial.").expectStage(REPAIR);
            k.npc(glyphs[3], "Repair").expectLine("that's not the broken glyph").expectStage(REPAIR);
            drive(k);
            k.npc(glyphs[4], "Repair").expectMessage("Task complete - Repair depleted glyph.").expectStage(RITUAL).expectVarbit(QUEST_VARBIT, RITUAL).expectItem(INK, 0);
            drive(k).expectLine("Now everything's prepared, go and stand on the skull platform over there.");
            k.relog();
            k.expectStage(RITUAL);

            // ---- 9. the makeshift communion on the skull platform ------------------------------------------------------------------------
            k.mark();
            k.expectFails("stage 55 before the ritual", () -> k.expectStage(WELL));
            k.object(platform, "Start ritual");
            for (int i = 0; i < 120 && k.stage() == RITUAL; i++) k.tick(1);
            k.expectStage(WELL).expectVarbit(QUEST_VARBIT, WELL).expectMessage("You complete the ritual.").expectXp(Skills.NECROMANCY, 100)
                    .expectVarbit(PEDESTAL_VARBIT, 0);
            k.check(Native950NecromancyStorage.chestAmount(k.p(), ECTOPLASM) == RITUAL_ECTOPLASM, "the ritual's 3 ectoplasm went to the ritual chest (Rituals: output to the chest)");
            k.check(Native950Rituals.state(k.p()).souls >= 1, "the ritual's soul went into the Well of Souls");
            for (int i = 0; i < 10 && !k.conversing(); i++) k.tick(1);
            drive(k).expectLine("Oh, hey there, buds!").expectLine("Take a closer look at the Well of Souls.");
            k.relog(); k.expectStage(WELL);

            // ---- 10. the Well of Souls; Sostratus's death guard ----------------------------------------------------------------------------
            k.object(well, "Manage").expectLine("Conjure Skeleton Warrior");                       // the talent tree's one row, drawn as the player's line
            drive(k).expectLine("Conjure Skeleton Warrior - Cost: 1 Talent Point")
                    .expectLine("you'll need to earn a talent point").expectLine("I do. Take this. Use it with great caution.")
                    .expectLine("Equip that death guard and attack them!");
            k.expectStage(TROLLS).expectVarbit(QUEST_VARBIT, TROLLS).expectItem(DEATH_GUARD, 1);
            k.tick(2);
            NPC brute = Native950QuestKills.find(k.p(), m, TAG_BRUTE), lout = Native950QuestKills.find(k.p(), m, TAG_LOUT);
            k.check(brute != null && brute.getId() == BRUTE && lout != null && lout.getId() == LOUT, "the two ghost trolls rose for this player");
            k.relog(); k.expectStage(TROLLS); k.tick(2);
            brute = Native950QuestKills.find(k.p(), m, TAG_BRUTE); lout = Native950QuestKills.find(k.p(), m, TAG_LOUT);
            k.check(brute != null && lout != null, "the trolls return after a relog");

            // ---- 11. the trolls, with the death guard wielded ----------------------------------------------------------------------------------
            k.check(m.attackRefusal(k.p(), brute) != null, "without a necromancy weapon the trolls refuse the fight");
            k.item(DEATH_GUARD, "Wield").expectWorn(DEATH_GUARD);
            k.check(m.attackRefusal(k.p(), brute) == null, "the wielded death guard is a necromancy weapon");
            k.expectFails("stage 65 before the trolls", () -> k.expectStage(TALENT));
            k.kill(brute).expectStage(TROLLS, (1 << 8) | (1 << 11) | BRUTE_KILLED);
            k.kill(lout);
            for (int i = 0; i < 20 && !k.conversing(); i++) k.tick(1);
            k.expectStage(TALENT).expectVarbit(QUEST_VARBIT, TALENT);
            drive(k).expectLine("And that's how it's done!").expectLine("You have earned a talent point.");
            k.relog(); k.expectStage(TALENT);

            // ---- 12. Conjure Skeleton Warrior; the skull lantern --------------------------------------------------------------------------------
            k.object(well, "Manage").expectLine("Conjure Skeleton Warrior");
            drive(k).expectMenu("CONFIRM", "CANCEL");
            drive(k.choose("CANCEL")).expectStage(TALENT);
            k.object(well, "Manage"); drive(k).expectMenu("CONFIRM", "CANCEL");
            k.fill(2);                                                                                // the lantern fits; Death's word needs three free slots
            k.choose("CONFIRM").expectMessage("You unlock the talent: Conjure Skeleton Warrior");
            k.check(Native950NecromancyAbilityExpansion.unlocked(k.p(), "skeleton"), "the talent owner knows Conjure Skeleton Warrior");
            drive(k).expectLine("Did ya learn anything?").expectLine("All of you, a word please...");
            k.expectItem(SKULL_LANTERN, 1);
            k.expectMessage("You need at least 3 free spaces in your Backpack.");
            k.check(k.stage() == LANTERN, "the lantern was handed over; the ending waits for room");

            // ---- 13. Death's word: 3 free slots, the ectoplasm, completion -------------------------------------------------------------------------
            {
                k.expectStage(LANTERN, (1 << 8) | (1 << 11) | LANTERN_GIVEN);
                k.relog();
                k.check(k.p().getInventory().getFreeSlots() == 1, "one free slot after the lantern");
                k.talk(death).expectMessage("You need at least 3 free spaces in your Backpack.").expectLine("free up some room").expectStage(LANTERN);
                drive(k);
                k.unfill();
                k.mark();
                k.talk(death).expectLine("Conjuring spirits, like your skeleton warrior, requires a material known as ectoplasm.");
                drive(k);
            }
            k.expectCompleted(qp, REWARD_LINES);
            k.expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectVarbit(QUEST_VARBIT, COMPLETE).expectItem(ECTOPLASM, REWARD_ECTOPLASM);
            k.relog().expectVar(1297, qp + def.points);

            // ---- J: post-quest: the site characters gone, Ted's own menu, Sostratus's robes, the portal to Um ------------------------------------------
            k.expectVisible(death, false).expectVisible(lupe, false).expectVisible(sostratus, false);
            k.check(Native950QNecromancy.kitRefusal(k.p()) == null && Native950QNecromancy.robesOnly(k.p()), "after the quest Sostratus hands over the robes alone");
            k.check(!m.acceptsObject(k.p(), pedestal, 1) && !m.acceptsObject(k.p(), well, 1), "after the quest the ritual site belongs to the ritual owner");
            k.mark().talk(ted).expectLine("Hey there, bud! Can I help you with anything?");
            drive(k.choose("Nothing right now.")).expectLine("Ya doin' great, bud!").expectNoReward();
            k.at(DRAYNOR_ARRIVAL).object(portal, "Enter"); settle(k);
            k.check(inSite(k.p()) || k.p().withinDistance(UM_ARRIVAL, 6), "the portal leads to Um after the quest, at " + k.p());

            // ---- H: XP locked at completion: the 200 XP owed and claimed once at Malignius --------------------------------------------------------
            k.stage(LANTERN, (1 << 8) | (1 << 11) | LANTERN_GIVEN | ECTO_GIVEN);
            k.at(SITE_ARRIVAL);
            k.p().setXpLocked(true);
            drive(k.mark().talk(death));
            k.expectStage(COMPLETE, 0).expectXp(Skills.NECROMANCY, 0);
            k.check(Native950QuestRewards.owed(k.p(), m), "the reward is owed while XP is locked");
            k.relog(); k.p().setXpLocked(false);
            NPC cityMalignius = k.npc(MALIGNIUS_CITY, MALIGNIUS_TILE);
            k.mark().talk(cityMalignius).expectLine("I will be here when you are ready to learn more.");
            drive(k).expectStage(COMPLETE, Native950QuestRewards.DELIVERED).expectXp(Skills.NECROMANCY, (int) REWARD_XP);
            k.check(!m.handlesNpc(k.p(), cityMalignius, 1), "Um's own Malignius is the city's again once nothing is owed");

            // ---- the veteran rule: Necromancy trained before the quest keeps the site and the kit ------------------------------------------------------
            Native950QuestTestFixture vet = k.viewer("vet", SITE_ARRIVAL.getX(), SITE_ARRIVAL.getY(), 1);
            vet.player.getSkills().addXp(Skills.NECROMANCY, 5000);
            k.check(m.veteran(vet.player) && Native950QNecromancy.kitRefusal(vet.player) == null && !Native950QNecromancy.robesOnly(vet.player),
                    "a veteran (Necromancy XP, quest not started) gets Sostratus's full kit");
            k.check(!m.acceptsObject(vet.player, pedestal, 1) && !m.acceptsObject(vet.player, well, 1) && !m.acceptsObject(vet.player, platform, 1),
                    "a veteran's ritual site stays with the ritual owner");

            // ---- K: malformed rows -------------------------------------------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{DUST, 1 << 4}, new int[]{GLYPHS, 0x700}, new int[]{REPAIR, 1 << 8}, new int[]{COMPLETE, 1}, new int[]{COMPLETE + 1, 0},
                    new int[]{LANTERN, (1 << 8) | (1 << 11) | ECTO_GIVEN});

            k.summary("every Quick-guide step of Necromancy! through real inputs: the white portal's offer and the sword, Death's office, Rasial's visit,"
                    + " four mounds, the bones, four candles, two Commune I glyphs, the Elemental I repair, the makeshift communion, the Well of Souls,"
                    + " the death guard, both ghost trolls through native combat, Conjure Skeleton Warrior, the skull lantern, the ectoplasm and the"
                    + " completion; vetoed and full-backpack hand-overs, the owed reward, post-quest Ted and Sostratus, and the veteran rule");
        });
    }

    /** The kit's dialogue() plus the item box (1189, Continue 1189:20) it stops at. */
    static Native950QuestAcceptanceKit drive(Native950QuestAcceptanceKit k, Object... choices) {
        int used = 0;
        for (int guard = 0; guard < 300 && k.conversing(); guard++) {
            int face = k.f.dialogue();
            if (face == 1189) { k.respond(1189, 20, -1); continue; }
            if (face == 1188 && used == choices.length) break;
            if (face == 1188) { k.choose(choices[used++]); continue; }
            k.cont();
        }
        return k.check(used == choices.length, "all " + choices.length + " choices were offered, used " + used);
    }

    /** This player's private site actors (glyph spots 0-4, light spots 0-3) as they stand now. */
    static void refresh(Native950QuestAcceptanceKit k, Native950QNecromancy m, NPC[] glyphs, NPC[] lights) {
        for (int i = 0; i < glyphs.length; i++) glyphs[i] = Native950QuestKills.find(k.p(), m, TAG_GLYPH + i);
        for (int j = 0; j < lights.length; j++) lights[j] = Native950QuestKills.find(k.p(), m, TAG_LIGHT + j);
        for (NPC n : glyphs) k.check(n != null, "every glyph spot is drawn for the player");
        for (NPC n : lights) k.check(n != null, "every light source spot is drawn for the player");
    }

    /** Ticks until a move (portal, office exit, teleport) has landed and no lock remains, at most ~8 s. */
    static Native950QuestAcceptanceKit settle(Native950QuestAcceptanceKit k) {
        k.tick(3);
        for (int i = 0, quiet = 0; i < 80 && quiet < 2; i++) {
            boolean busy = k.p().isLocked() || k.p().hasWalkSteps() || k.p().getNextWorldTile() != null;
            quiet = busy ? 0 : quiet + 1;
            if (k.p().isLocked()) try { Thread.sleep(100); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            k.tick(1);
        }
        return k;
    }
}
