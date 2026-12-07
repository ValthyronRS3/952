package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.controllers.Controller;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.rs.game.player.client.Native950GertrudesCat.*;

/**
 * Gertrude's Cat end to end on the paired 950 cache and map: every step is an encrypted client input
 * (NPC option, object option with the form the client draws, item on NPC, item on item, dialogue
 * Continue/option, interface button) through the real router and engine ticks; every stage is saved and
 * restored through the real save codec in memory; varp 2175/2176, chat lines, the completion screen and the
 * Quest Complete 3 jingle are read back from the decrypted server frames. No listener, account or file.
 */
public final class Native950GertrudesCatAcceptance {
    private static int checks, relogs;
    private static final List<NPC> placed = new ArrayList<>();
    private static void check(boolean ok, String why) { checks++; if (!ok) throw new AssertionError(why); }
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950GertrudesCat.verifyCacheBindings();
        int[] totals = new int[2];
        Native950World.getInstance().execute(() -> { totals[0] = run(); return null; }).get(600, TimeUnit.SECONDS);
        System.out.println("PASS Gertrude's Cat: " + checks + " checks, " + totals[0] + " encrypted inputs, " + relogs
                + " in-memory save/relog rounds; accept, the boys' 100 coins, milk, doogle sardine, the jiggling crate (varbit 9677), kittens, Gertrude's four presents, 14 -> 15 QP, Quest Complete 3, the achievement line, post-quest kittens");
    }

    private static NPC find(int id, WorldTile near) {
        for (NPC n : World.getNPCs()) if (n != null && !n.hasFinished() && n.getId() == id && n.getPlane() == near.getPlane() && n.withinDistance(near, 3)) return n;
        throw new AssertionError("NPC " + id + " not placed near " + near);
    }
    private static WorldObject object(int id, int x, int y, int plane) {
        WorldTile t = new WorldTile(x, y, plane); World.getRegion(t.getRegionId(), true);
        WorldObject o = World.getObjectWithSlot(t, 2); check(o != null && o.getId() == id, "map object " + id + " at " + t); return o;
    }
    /** Continue until an option menu shows or the conversation ends; returns the number of pages. */
    private static int through(Native950QuestTestFixture f, int max) {
        int pages = 0;
        while (f.player.getDialogueManager().hasDialogue() && f.dialogue() != 1188 && pages < max) { f.cont(); pages++; }
        return pages;
    }
    private static void finish(Native950QuestTestFixture f) { through(f, 40); check(!f.player.getDialogueManager().hasDialogue(), "conversation ends"); }
    private static void stage14(Player p) {
        Native950QuestProgress.set(p, Native950CooksAssistant.QUEST_KEY, Native950CooksAssistant.COMPLETE, 0);
        Native950QuestProgress.set(p, Native950DruidicRitual.QUEST_KEY, Native950DruidicRitual.COMPLETE, 0);
        Native950QuestProgress.set(p, Native950RestlessGhost.QUEST_KEY, Native950RestlessGhost.COMPLETE, 1);
        Native950QuestProgress.set(p, Native950GoblinDiplomacy.QUEST_KEY, Native950GoblinDiplomacy.COMPLETE, Native950GoblinDiplomacy.REWARDED);
        Native950QuestProgress.set(p, Native950VampyreSlayer.QUEST_KEY, Native950VampyreSlayer.COMPLETE, Native950VampyreSlayer.REWARDED);
    }

    private static int run() throws Exception {
        Native950QuestTestFixture f = null; int inputs = 0;
        try {
            // ---- population: the five authored rows, idempotent -------------------------------------------
            int count = 0;
            for (WorldTile t : new WorldTile[]{GERTRUDE_TILE, SHILOP_TILE, HIDEOUT_TILE}) World.getRegion(t.getRegionId(), true);
            java.util.Set<Integer> regions = new java.util.TreeSet<>();
            for (WorldTile t : new WorldTile[]{GERTRUDE_TILE, SHILOP_TILE, WILOUGH_TILE, HIDEOUT_TILE, HOME_TILE}) regions.add(t.getRegionId());
            for (int r : regions) count += Native950GertrudesCat.populateRegion(r);
            check(count == 5, "Gertrude, Shilop, Wilough and both Fluffs placed: " + count);
            int again = 0; for (int r : regions) again += Native950GertrudesCat.populateRegion(r);
            check(again == 0, "population is idempotent");
            NPC gertrude = find(GERTRUDE, GERTRUDE_TILE), shilop = find(SHILOP, SHILOP_TILE), wilough = find(WILOUGH, WILOUGH_TILE),
                    hideout = find(FLUFFS, HIDEOUT_TILE), home = find(FLUFFS, HOME_TILE);
            for (NPC n : new NPC[]{gertrude, shilop, wilough, hideout, home}) placed.add(n);
            WorldObject[] crates = new WorldObject[CRATES.length];
            for (int i = 0; i < CRATES.length; i++) crates[i] = object(CRATES[i][0], CRATES[i][1], CRATES[i][2], 0);

            f = new Native950QuestTestFixture("cat-probe", new WorldTile(3152, 3410, 0));
            Player p = f.player;
            check(Native950QuestRegistry.implemented(QUEST_KEY) && Native950QuestCatalog.get(QUEST_KEY).points == 1, "registry owns catalogue key 52, 1 QP");
            stage14(p); Native950QuestRegistry.publish(p);
            check(Native950QuestRegistry.questPoints(p) == 14, "staged 14 quest points (the five implemented quests)");

            // ---- stage 0 --------------------------------------------------------------------------------------
            f.move(3148, 3409, 0);
            check(!f.view.canInteract(p, home.getIndex()), "home Fluffs (multi-NPC 7744) is not drawn before stage 5");
            f.move(3187, 3414, 1);
            check(!f.view.canInteract(p, hideout.getIndex()), "hideout Fluffs (multi-NPC 759) is not drawn before stage 2");
            f.talk(shilop);
            check(f.dialogue() == 1191, "Shilop's pre-quest exchange starts with the player: " + f.dialogue()); finish(f);
            check(stage(p) == 0, "talking to the boys does not start anything");
            // Not Right Now, then an unmet shared requirement, then Accept.
            f.talk(gertrude); through(f, 20); check(f.dialogue() == 1188, "accept menu after Gertrude's thirteen pages");
            f.choose(2); finish(f); check(stage(p) == 0 && (f.varps.get(QUEST_VARP) == null || f.varps.get(QUEST_VARP) == 0), "Not Right Now keeps the quest unstarted");
            Native950QuestCatalog.Quest q = Native950QuestCatalog.get(QUEST_KEY); q.skills.add(new int[]{Skills.COOKING, 99});
            try { f.talk(gertrude); through(f, 20); f.choose(1); check(stage(p) == 0 && !p.getDialogueManager().hasDialogue(), "the shared requirement gate refuses the start"); }
            finally { q.skills.clear(); }
            f.talk(gertrude); through(f, 20); f.choose(1);
            check(stage(p) == STARTED && f.varps.get(QUEST_VARP) == 1, "Accept Quest starts at the cache's started value on the wire");
            finish(f);
            f = relog(f, STARTED); p = f.player;

            // ---- stage 1: the boys ----------------------------------------------------------------------------
            f.talk(gertrude); check(f.dialogue() == 1191, "stage-1 greeting"); finish(f);
            f.talk(shilop); through(f, 20); check(f.dialogue() == 1188, "the boys' three-way menu");
            f.choose(3); finish(f); check(stage(p) == STARTED, "'never mind' pays nothing");
            f.talk(wilough); through(f, 20); f.choose(2); through(f, 20); check(f.dialogue() == 1188, "pay or refuse menu");
            f.choose(2); through(f, 20); check(stage(p) == STARTED && f.said("You can not afford that."), "no coins: the red refusal");
            finish(f);
            f.give(COINS, 150);
            f.talk(shilop); through(f, 20); f.choose(2); through(f, 20);
            p.getControlerManager().startControler(new Controller() { public void start() { } public boolean canDeleteInventoryItem(int id, int n) { return false; } });
            f.choose(2); through(f, 20); p.getControlerManager().forceStop();
            check(stage(p) == STARTED && f.amount(COINS) == 150, "a controller veto keeps both the coins and the stage");
            finish(f);
            f.talk(shilop); through(f, 20); f.choose(2); through(f, 20); f.choose(2); through(f, 4);
            check(f.dialogue() == 1186 && f.text(1186, 3) != null && f.text(1186, 3).endsWith("You give the lad 100 coins."), "the transcript's coin box: " + f.text(1186, 3));
            check(stage(p) == PAID && f.amount(COINS) == 50 && f.varps.get(QUEST_VARP) == PAID, "100 coins buy the hideout; varp 2175 = 2 on the wire");
            finish(f);
            f = relog(f, PAID); p = f.player;
            p.getInventory().items.set(f.slot(COINS), null); p.setMoneyPouchValue(0);

            // ---- stage 2: Fluffs ------------------------------------------------------------------------------
            f.move(3148, 3409, 0);
            check(!f.view.canInteract(p, home.getIndex()), "home Fluffs still hidden at stage 2");
            f.talk(gertrude); through(f, 20); finish(f);
            f.give(MILK, 1); f.give(DOOGLE_SARDINE, 1);
            f.move(3187, 3413, 1);
            check(f.view.canInteract(p, hideout.getIndex()), "hideout Fluffs is drawn at stage 2");
            f.npcClick(hideout, 1); f.run(3);
            check((Native950QuestProgress.flags(p, QUEST_KEY) & SEEN) != 0 && f.said("Fluffs hisses but clearly wants something - maybe she is thirsty?"), "Pick-up: the thirsty line");
            f.npcClick(hideout, 3); f.run(3); check(f.said("Perhaps Fluffs wants something - food or drink, maybe?"), "Stroke line");
            f.approachNpc(hideout); f.useItemOnNpc(DOOGLE_SARDINE, hideout); f.run(2);
            check(f.said("Fluffs doesn't seem to be hungry right now.") && f.amount(DOOGLE_SARDINE) == 1, "not hungry yet: the sardine is kept"); finish(f);
            f.give(1511, 1); f.useItemOnNpc(1511, hideout); f.run(1);
            check(f.said("Fluffs regards you with disdain.") && f.amount(1511) == 1, "any other item: disdain"); finish(f); Native950Skilling.consumeItem(p, 1511, 1);
            f.useItemOnNpc(MILK, hideout); f.run(1);
            check(stage(p) == MILKED && f.amount(MILK) == 0 && f.amount(BUCKET) == 1, "the milk leaves, the bucket comes back, stage 3");
            finish(f);
            f = relog(f, MILKED); p = f.player;

            // ---- stage 3: the doogle sardine -------------------------------------------------------------------
            f.move(3148, 3409, 0);
            f.talk(gertrude); check(f.dialogue() == 1191, "'Fluffs needs to eat' conversation"); finish(f);
            WorldObject bush = object(DOOGLE_BUSH, 3154, 3398, 0);
            f.approach(bush); f.objectClick(bush, 1, DOOGLE_BUSH); f.run(3);
            check(f.amount(DOOGLE_LEAVES) == 1 && f.said("You pick some doogle leaves."), "the doogle bush gives a leaf (Transcript:Doogle bush)");
            f.give(RAW_SARDINE, 1); f.run(2);
            f.useItemOnItem(DOOGLE_LEAVES, RAW_SARDINE);
            check(f.amount(DOOGLE_SARDINE) == 2 && f.amount(DOOGLE_LEAVES) == 0 && f.amount(RAW_SARDINE) == 0 && f.said("You rub the doogle leaves over the sardine."), "leaves on sardine make a doogle sardine");
            f.give(RAW_SARDINE, 1);
            f.move(3187, 3413, 1); f.approachNpc(hideout);
            f.useItemOnNpc(RAW_SARDINE, hideout); through(f, 5);
            check(f.amount(RAW_SARDINE) == 1 && stage(p) == MILKED, "a raw sardine is refused ('very fussy cat')"); finish(f);
            f.useItemOnNpc(DOOGLE_SARDINE, hideout); f.run(1);
            int crate = Native950QuestProgress.flags(p, QUEST_KEY) & CRATE_MASK;
            check(stage(p) == FED && crate >= 1 && crate <= 3 && f.amount(DOOGLE_SARDINE) == 1, "the doogle sardine is eaten and a crate is chosen: " + crate);
            Integer crateVarp = f.varps.get(2176);
            check(crateVarp != null && (crateVarp & 7) == crate, "varbit 9677 (varp 2176 bits 0-2) on the wire = " + crate + ", got " + crateVarp);
            finish(f);
            f.npcClick(hideout, 1); f.run(2); check(f.said("Fluffs seems afraid to leave."), "afraid to leave while the kittens are missing");
            f = relog(f, FED); p = f.player;
            check((Native950QuestProgress.flags(p, QUEST_KEY) & CRATE_MASK) == crate, "the chosen crate survives the relog");

            // ---- stage 4: the jiggling crate --------------------------------------------------------------------
            WorldObject jiggling = crates[crate - 1], other = crates[crate % 3];
            f.approach(other); f.objectClick(other, 1, JIGGLING_CRATE); f.run(3);
            check(f.amount(KITTENS) == 0, "a crate this player does not see jiggling is rejected");
            f.give(1511, p.getInventory().getFreeSlots());
            f.approach(jiggling); f.objectClick(jiggling, 1, JIGGLING_CRATE); f.run(3);
            check(f.amount(KITTENS) == 0 && f.said("You find three little kittens but you have no space for them in your backpack."), "full backpack: the kittens stay hidden");
            finish(f);
            while (Native950Skilling.consumeItem(p, 1511, 1)) { }
            f.objectClick(jiggling, 1, CRATE); f.run(3); check(f.amount(KITTENS) == 0, "the plain-crate form is not searchable");
            f.objectClick(jiggling, 1, JIGGLING_CRATE); f.run(3);
            check(f.amount(KITTENS) == 1 && (Native950QuestProgress.flags(p, QUEST_KEY) & CRATE_MASK) == 0, "Search gives the kittens and stops the jiggling");
            check(f.said("You search the crate."), "search line"); finish(f);
            // Lost kittens go back into a crate.
            p.getInventory().items.set(f.slot(KITTENS), null);
            f.move(3187, 3413, 1); f.npcClick(hideout, 1); f.run(2);
            check((Native950QuestProgress.flags(p, QUEST_KEY) & CRATE_MASK) >= 1, "lost kittens run back to a crate");
            crate = Native950QuestProgress.flags(p, QUEST_KEY) & CRATE_MASK; jiggling = crates[crate - 1];
            f.approach(jiggling); f.objectClick(jiggling, 1, JIGGLING_CRATE); f.run(3); finish(f);
            check(f.amount(KITTENS) == 1, "the kittens are found again");
            f.move(3187, 3413, 1); f.npcClick(hideout, 1); f.run(2); check(f.said("Fluffs looks pitifully towards your backpack."), "pitiful look with kittens carried");
            f.approachNpc(hideout); f.useItemOnNpc(KITTENS, hideout); f.run(1);
            check(stage(p) == REUNITED && f.amount(KITTENS) == 0 && f.varps.get(QUEST_VARP) == REUNITED, "the kittens reunite with Fluffs; varp 2175 = 5");
            through(f, 5); check(f.dialogue() == 1186 || !p.getDialogueManager().hasDialogue(), "narrated run home"); finish(f);
            f.sync(); check(!f.view.canInteract(p, hideout.getIndex()), "hideout Fluffs gone at stage 5");
            f = relog(f, REUNITED); p = f.player;
            f.move(3148, 3409, 0); check(f.view.canInteract(p, home.getIndex()), "home Fluffs drawn at stage 5");

            // ---- stage 5: Gertrude's presents ---------------------------------------------------------------------
            f.give(1511, p.getInventory().getFreeSlots() - 3);
            f.talk(gertrude); through(f, 10);
            check(stage(p) == REUNITED && (Native950QuestProgress.flags(p, QUEST_KEY) & PRESENTS_OWED) != 0, "three free spaces: Gertrude keeps the presents");
            finish(f);
            f = relog(f, REUNITED); p = f.player;
            while (Native950Skilling.consumeItem(p, 1511, 1)) { }
            double cooking = f.xp(Skills.COOKING);
            f.move(3148, 3409, 0); f.frames.clear();
            f.talk(gertrude); check(f.dialogue() == 1191, "'You said something about presents...'"); through(f, 20);
            check(status(p) == 2 && stage(p) == COMPLETE, "the presents complete the quest");
            check(f.amount(LAMP) == 1 && f.amount(CAKE) == 1 && f.amount(STEW) == 1, "lamp, chocolate cake and stew");
            int kittens = 0; for (int id : PET_KITTENS) kittens += f.amount(id);
            check(kittens == 1, "exactly one pet kitten of a random colour");
            check(Native950QuestRegistry.questPoints(p) == 15 && f.varps.get(1297) != null && f.varps.get(1297) == 15, "quest points 14 -> 15 on the wire (varp 1297)");
            check(f.varps.get(QUEST_VARP) == COMPLETE, "varp 2175 = 6 on the wire");
            check(Native950QuestCompletion.isOpen(p) && "Gertrude's Cat".equals(f.text(859, 11)), "completion screen titled from the cache");
            check("1 Quest Point<br>1,525 Cooking XP lamp<br>Chocolate cake<br>Bowl of stew<br>Kitten(!)<br>Ability to raise cats".equals(f.text(859, 20)), "reward lines from the quest definition: " + f.text(859, 20));
            check(f.audio().contains(Native950QuestR6Pins.QUEST_COMPLETE_3), "Quest Complete 3 (21096) plays: " + f.audio());
            check(f.said("Congratulations! You have completed: 'Gertrude's Cat' - Complete this quest."), "the achievement chat line");
            f.button(859, 44, 1, -1, -1); check(!Native950QuestCompletion.isOpen(p), "Continue closes the screen");
            f.itemOption(f.slot(LAMP), 1);
            check(f.amount(LAMP) == 0 && f.xp(Skills.COOKING) - cooking == COOKING_XP, "Rub: exactly 1,525 Cooking XP: " + (f.xp(Skills.COOKING) - cooking));
            f = relog(f, COMPLETE); p = f.player;
            check(Native950QuestRegistry.questPoints(p) == 15 && f.varps.get(1297) != null, "15 QP after relog");

            // ---- post-quest ---------------------------------------------------------------------------------------
            f.move(3148, 3409, 0);
            f.talk(gertrude); check(f.dialogue() == 1188, "post-quest menu"); f.choose(1); f.cont();
            check(f.dialogue() == 1184 && f.text(1184, 10) != null && f.text(1184, 10).contains("Aren't you still raising that other kitten?"), "a kitten owner is told to finish raising it: " + f.text(1184, 10));
            finish(f);
            for (int id : PET_KITTENS) while (Native950Skilling.consumeItem(p, id, 1)) { }
            f.give(COINS, 100);
            f.talk(gertrude); f.choose(1); f.cont(); check(f.dialogue() == 1184 && f.text(1184, 10).contains("Indeed I have."), "kittens are 100 coins each");
            f.cont(); f.choose(1);
            int bought = 0; for (int id : PET_KITTENS) bought += f.amount(id);
            check(bought == 1 && f.amount(COINS) == 0, "a second kitten costs exactly 100 coins"); finish(f);
            // Malformed rows never complete, start or publish complete.
            for (int[] row : new int[][]{{7, 0}, {6, 1}, {2, 8}, {4, 4}, {5, 4}}) {
                Native950QuestProgress.set(p, QUEST_KEY, row[0], row[1]); Native950GertrudesCat.publish(p); f.drain();
                check(status(p) != 2 && !Native950QuestRegistry.start(p, QUEST_KEY) && f.varps.get(QUEST_VARP) != COMPLETE, "malformed row " + row[0] + "/" + row[1] + " is never complete");
            }
        } finally {
            if (f != null) { inputs = totalInputs + f.inputs; f.close(); }
            for (NPC n : placed) { Native950World.getInstance().removeAuthoredNpc(n); if (World.containsNPC(n)) World.removeNative950Npc(n); }
            placed.clear();
        }
        return inputs;
    }

    private static int totalInputs;
    private static Native950QuestTestFixture relog(Native950QuestTestFixture old, int expected) throws Exception {
        int stage = stage(old.player), flags = Native950QuestProgress.flags(old.player, QUEST_KEY); totalInputs += old.inputs;
        Native950QuestTestFixture next = old.relog("cat-probe");
        check(stage(next.player) == stage && stage == expected && Native950QuestProgress.flags(next.player, QUEST_KEY) == flags, "relog keeps stage " + expected + " and flags " + flags);
        check(next.varps.get(QUEST_VARP) != null && next.varps.get(QUEST_VARP) == expected, "relog publishes varp 2175 = " + expected + " on the wire");
        relogs++; return next;
    }
}
