package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Drives Cook's Assistant from "not started" to "complete" on a disposable native character through
 * the real encrypted dialogue path, and asserts every state transition, item movement, reward, gate
 * and journal line against the RS3 wiki and the 950 cache's own quest definition.
 *
 * <p>No account is loaded or written and no listener is opened; the cache is the read-only flat store.</p>
 */
public final class Native950CooksAssistantAcceptance {
    private static final int CA = Native950CooksAssistant.QUEST_KEY;
    private static int checks;

    private Native950CooksAssistantAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950CooksAssistantAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification is required");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(180, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Scheduler failure");
        System.out.println("PASS: Cook's Assistant end to end - " + checks + " assertions over cache pins, the quest"
                + " definition's own reward table, the wiki dialogue, atomic hand-overs, the completion gate,"
                + " the Cook-o-matic 25 unlock, the journal, the Adventures summary and the save round trip.");
        System.out.println("LIMIT: verifies server state, cache identity and the encrypted dialogue path; it does not"
                + " render the client; the cache-pinned quest-completion scroll is asserted on the encrypted transport.");
    }

    private static void run() throws Exception {
        require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh disposable JVM required");

        // ------------------------------------------------------------------ 1. cache identity
        Native950CooksAssistant.verifyCacheBindings();
        require(Native950CooksAssistantAssets.pinnedCount() == 12, "Cook's Assistant pin count changed");
        require(!Native950CooksAssistantAssets.pin("item", 999999), "An unpinned id must never verify");
        require(!Native950CooksAssistantAssets.pin("quest", 999), "An unpinned quest must never verify");
        Native950QuestCatalog.Quest quest = Native950QuestCatalog.get(CA);
        require(quest != null && quest.id == 257 && "Cook's Assistant".equals(quest.name), "Quest 1 identity");
        require(quest.varps.size() == 1 && quest.varbits.isEmpty(), "Quest 1 keeps its state in exactly one varp");
        int[] varp = quest.varps.get(0);
        require(varp[0] == Native950CooksAssistant.QUEST_VARP && varp[1] == 1 && varp[2] == 2,
                "Quest 1 varp is 2492 {1,2}");
        // Every granted value comes from the definition, not from this program.
        require(quest.points == 1, "wiki Rewards qp = 1");
        require(quest.number(6852, -1) == 995 && quest.number(6864, -1) == 500, "wiki Rewards 500 coins");
        require(quest.number(6853, -1) == 326 && quest.number(7705, -1) == 3, "wiki Rewards 3 noted sardines");
        require("300 Cooking XP".equals(quest.text(7818)), "wiki Rewards 300 Cooking XP");
        require(quest.number(887, -1) == 1931 && quest.number(888, -1) == 1925, "wiki Items needed: empty pot, bucket");
        require(!quest.text(7823).isEmpty(), "wiki Rewards: access to the cook's range");
        System.out.println("QUEST 257: varp " + varp[0] + " {" + varp[1] + "," + varp[2] + "}, " + quest.points
                + " qp, " + quest.text(7818) + ", " + quest.number(6864, 0) + " x item " + quest.number(6852, 0)
                + ", " + quest.number(7705, 0) + " x item " + quest.number(6853, 0) + " " + quest.text(7876)
                + ", " + quest.text(7823));

        Native950ProductionUiAcceptance.Fixture f = null;
        NPC cook = null;
        WorldObject range = null;
        try {
            f = new Native950ProductionUiAcceptance.Fixture();
            f.player.getSkills().setXpWithoutRefresh(Skills.COOKING, 0);
            f.player.getSkills().setLevelWithoutRefresh(Skills.COOKING, 1);

            // ------------------------------------------------------------- 2. the cook and the router
            cook = spawnCook(f);
            int talk = talkOption(cook);
            require(talk > 0, "The cache's Cook has no Talk-to option");
            require(Native950CooksAssistant.handlesNpc(cook, talk), "Cook Talk-to is not claimed by the quest");
            require(!Native950CooksAssistant.handlesNpc(cook, talk == 1 ? 2 : 1), "A non-Talk option was claimed");
            require(routerClaims(f, cook, talk), "Native950Interactions.npcSkill does not route the Cook");
            require(Native950CooksAssistant.near(f.player, cook), "Probe cook must be in reach");

            // ------------------------------------------------------------- 3. not started
            require(Native950CooksAssistant.stage(f.player) == 0 && Native950CooksAssistant.status(f.player) == 0,
                    "A fresh character has not started the quest");
            require(!Native950CooksAssistant.started(f.player) && !Native950CooksAssistant.complete(f.player), "Fresh flags");
            require(Native950CooksAssistant.journal(f.player).get(0).startsWith("I have not started"), "Not-started journal");
            require(Native950QuestProgress.snapshot(f.player).length == 0, "A fresh character saves no quest rows");
            // The registry and the requirement gate, on the same fresh character.
            registryAndRequirements(f.player);

            // ------------------------------------------------------------- 4. the Cook-o-matic 25 is locked
            range = placeRange(f);
            require(Native950CooksAssistant.gatesStation(range), "Object 114 must be the gated station");
            require(!Native950CooksAssistant.mayUseStation(f.player, range), "The range is open before the quest");
            int rangeFood = rangeFood(f);
            require(f.amount(rangeFood) == 1, "The probe could not hold a raw food for the range test");
            require(!cookAt(f, range), "The locked Cook-o-matic 25 opened its production menu");

            // ------------------------------------------------------------- 4b. every intro branch
            // All four opening options reach the {{Anchor|mess}} pair, through the exact page counts
            // the transcript lists; none of them starts the quest.
            for (int[] branch : new int[][] {{1, 0}, {2, 1}, {3, 8}, {4, 5}}) {
                start(f, cook, talk);
                cont(f, 1184);                                           // "What am I to do?" -> options
                f.response(1188, option(branch[0]));
                if (branch[0] == 3) {                                    // "You don't look very happy."
                    cont(f, 1184);                                       // the impending-doom line
                    require(f.player.getNative950Dialogues().interfaceId() == 1188, "No day-off option list");
                    f.response(1188, option(2));                         // "I'd take the rest of the day off..."
                    for (int line = 0; line < 7; line++) cont(f, line % 2 == 0 ? 1184 : 1191);
                } else {
                    for (int line = 0; line < branch[1]; line++) cont(f, line % 2 == 0 ? 1184 : 1191);
                }
                require(f.player.getNative950Dialogues().interfaceId() == 1184,
                        "Intro branch " + branch[0] + " did not reach the cook's 'terrible mess' line");
                cont(f, 1184); cont(f, 1184);                            // mess, mess 2 -> Accept / Not Right Now
                require(Native950QuestOffer.isOpen(f.player),
                        "Intro branch " + branch[0] + " did not offer the quest on the Quest Overview");
                require(Native950CooksAssistant.stage(f.player) == 0, "Browsing the intro started the quest");
                offer(f, false); cont(f, 1191); cont(f, 1184);
                require(!f.player.getDialogueManager().hasDialogue(), "Intro branch " + branch[0] + " did not end");
            }

            // ------------------------------------------------------------- 5. refusing the quest
            start(f, cook, talk);
            require(f.player.getNative950Dialogues().interfaceId() == 1184, "The cook did not greet the player");
            require(f.player.getDialogueManager().getDialogue() instanceof Native950CookDialogue, "Wrong dialogue opened");
            f.response(1184, 15);                                        // "What am I to do?" -> options
            require(f.player.getNative950Dialogues().interfaceId() == 1188, "No intro option list");
            f.response(1188, option(1));                                 // "What's wrong?"
            f.response(1184, 15);                                        // mess
            f.response(1184, 15);                                        // mess 2 -> Accept / Not Right Now
            require(Native950QuestOffer.isOpen(f.player), "No quest accept screen");
            offer(f, false);                                             // Not Right Now
            require(Native950CooksAssistant.stage(f.player) == 0, "Refusing the quest started it");
            require(Native950CooksAssistant.refused(f.player), "The refusal was not remembered");
            f.response(1191, 15); f.response(1184, 15);
            require(!f.player.getDialogueManager().hasDialogue(), "The refusal branch did not end");
            require(f.xp(Skills.COOKING) == 0, "Refusing the quest paid experience");

            // ------------------------------------------------------------- 6. accepting the quest
            start(f, cook, talk);
            f.response(1184, 15); f.response(1188, option(1));           // "Help you with what?" -> mess
            f.response(1184, 15); f.response(1184, 15);                  // mess, mess 2 -> Accept / Not Right Now
            offer(f, true);                                              // Accept Quest
            require(Native950CooksAssistant.stage(f.player) == 0, "The player's own line already started the quest");
            f.response(1191, 15);                                        // player line -> the cook accepts
            require(Native950CooksAssistant.stage(f.player) == Native950CooksAssistant.STARTED, "Accept did not start the quest");
            require(Native950CooksAssistant.status(f.player) == 1, "Started status");
            require(f.player.getVarsManager().getValue(Native950CooksAssistant.QUEST_VARP) == 1,
                    "Quest varp 2492 was not set to the cache's started value");
            require(Native950CooksAssistant.delivered(f.player) == 0, "Starting the quest delivered an ingredient");
            require(Native950CooksAssistant.outstanding(f.player).size() == 3, "All three ingredients are outstanding");

            // the "Where can I find those, then?" directions loop
            f.response(1184, 15);                                        // cook's "I need milk, an egg and flour"
            require(f.player.getNative950Dialogues().interfaceId() == 1191, "No 'Where can I find those' line");
            f.response(1191, 15);
            require(f.player.getNative950Dialogues().interfaceId() == 1188, "No directions option list");
            for (int choice = 1; choice <= 3; choice++) {
                f.response(1188, option(choice));
                require(f.player.getNative950Dialogues().interfaceId() == 1184, "Directions answer " + choice + " missing");
                int pages = choice == 2 ? 3 : 2;
                for (int page = 0; page < pages; page++) {
                    require(f.player.getNative950Dialogues().interfaceId() == 1184, "Directions page " + page + " missing for " + choice);
                    f.response(1184, 15);
                }
                require(f.player.getNative950Dialogues().interfaceId() == 1188, "Directions did not return to the list");
            }
            f.response(1188, option(4));                                 // "Actually, I know where to find this stuff."
            require(!f.player.getDialogueManager().hasDialogue(), "The directions list did not close");

            List<String> journal = Native950CooksAssistant.journal(f.player);
            require(contains(journal, "I still need to get:"), "In-progress journal omits the shopping list");
            require(contains(journal, "  A bucket of milk") && contains(journal, "  A pot of flour")
                    && contains(journal, "  An egg"), "In-progress journal omits an ingredient");

            // ------------------------------------------------------------- 7. "I haven't got any of them yet"
            start(f, cook, talk);
            f.response(1184, 15);                                        // "How are you getting on..."
            require(f.player.getNative950Dialogues().interfaceId() == 1191, "No empty-handed player line");
            f.response(1191, 15); f.response(1184, 15);                  // cook's plea -> the list box
            require(f.player.getNative950Dialogues().interfaceId() == 1186, "No 'You still need to get' box");
            f.response(1186, 8);
            require(f.player.getNative950Dialogues().interfaceId() == 1188, "No follow-up options");
            f.response(1188, option(1));                                 // "I'll get right on it."
            require(!f.player.getDialogueManager().hasDialogue(), "The in-progress branch did not end");
            require(Native950CooksAssistant.delivered(f.player) == 0, "An empty-handed visit delivered something");

            // ------------------------------------------------------------- 8. one ingredient at a time
            f.give(Native950CooksAssistant.MILK, 1);
            require(f.amount(Native950CooksAssistant.MILK) == 1, "Fixture could not supply the milk");
            start(f, cook, talk);
            f.response(1184, 15);                                        // greeting -> hand the milk over
            require(f.player.getNative950Dialogues().interfaceId() == 1186, "Hand-over box missing");
            require(f.amount(Native950CooksAssistant.MILK) == 0, "The milk was not taken");
            require(Native950CooksAssistant.delivered(f.player, Native950CooksAssistant.FLAG_MILK), "Milk not recorded");
            require(!Native950CooksAssistant.delivered(f.player, Native950CooksAssistant.FLAG_EGG), "Egg wrongly recorded");
            f.response(1186, 8);                                         // nothing else to hand over
            require(f.player.getNative950Dialogues().interfaceId() == 1184, "No 'thanks for what you have' line");
            f.response(1184, 15);
            require(f.player.getNative950Dialogues().interfaceId() == 1186, "No outstanding list after a part delivery");
            f.response(1186, 8); f.response(1188, option(1));
            require(!f.player.getDialogueManager().hasDialogue(), "Part-delivery branch did not end");
            require(Native950CooksAssistant.outstanding(f.player).size() == 2, "Outstanding list did not shrink");
            require(!Native950CooksAssistant.readyToFinish(f.player), "One ingredient finished the quest");
            require(!Native950CooksAssistant.finish(f.player), "finish() paid out before every ingredient arrived");
            require(f.xp(Skills.COOKING) == 0, "Experience was paid before the quest finished");
            require(f.amount(Native950CooksAssistant.COINS) == 0, "Coins were paid before the quest finished");

            // handing the same ingredient twice must be impossible
            f.give(Native950CooksAssistant.MILK, 1);
            require(!Native950CooksAssistant.handOver(f.player, Native950CooksAssistant.MILK,
                    Native950CooksAssistant.FLAG_MILK), "A second bucket of milk was accepted");
            require(f.amount(Native950CooksAssistant.MILK) == 1, "A refused hand-over still ate the item");
            require(Native950Skilling.consumeItem(f.player, Native950CooksAssistant.MILK, 1), "Probe cleanup");

            // ------------------------------------------------------------- 9. cancellation safety
            start(f, cook, talk);
            WorldTile beside = new WorldTile(f.player);
            f.player.setLocation(new WorldTile(beside.getX() + 12, beside.getY() + 12, 0));
            World.updateEntityRegion(f.player); f.run(1);
            require(!Native950CooksAssistant.near(f.player, cook), "Walking away left the cook in reach");
            f.response(1184, 15);
            require(!f.player.getDialogueManager().hasDialogue(), "A stale page survived walking away");
            require(Native950CooksAssistant.delivered(f.player) == Native950CooksAssistant.FLAG_MILK,
                    "Walking away changed the delivered set");
            f.player.setLocation(beside); World.updateEntityRegion(f.player); f.run(1);

            // ------------------------------------------------------------- 10. the completion gate
            f.give(Native950CooksAssistant.FLOUR, 1);
            f.give(Native950CooksAssistant.EGG, 1);
            start(f, cook, talk);
            f.response(1184, 15);                                        // greeting -> flour
            require(f.amount(Native950CooksAssistant.FLOUR) == 0, "The flour was not taken");
            f.response(1186, 8);                                         // flour box -> egg
            require(f.amount(Native950CooksAssistant.EGG) == 0, "The egg was not taken");
            f.response(1186, 8);                                         // egg box -> the finish sequence
            require(Native950CooksAssistant.readyToFinish(f.player), "The cook does not hold all three");
            require(Native950CooksAssistant.stage(f.player) == Native950CooksAssistant.STARTED,
                    "Handing the last ingredient over completed the quest by itself");
            // fill the backpack: the wiki makes the reward, and therefore the completion, need space
            int filler = 0;
            while (Native950Skilling.giveItem(f.player, Native950CooksAssistant.BUCKET, 1)) filler++;
            require(filler > 0 && !Native950CooksAssistant.canReceiveRewards(f.player), "Backpack is not full");
            farewell(f);
            require(f.player.getNative950Dialogues().interfaceId() == 1184,
                    "A full backpack did not reach the cook's 'your inventory seems to be full' line");
            require(Native950CooksAssistant.stage(f.player) == Native950CooksAssistant.STARTED,
                    "A full backpack still completed the quest");
            require(f.xp(Skills.COOKING) == 0, "A refused reward still paid experience");
            require(f.amount(Native950CooksAssistant.COINS) == 0, "A refused reward still paid coins");
            require(f.amount(Native950CooksAssistant.NOTED_SARDINE) == 0, "A refused reward still paid sardines");
            cont(f, 1184);                                               // ends the conversation, nothing granted
            require(!f.player.getDialogueManager().hasDialogue(), "The refused-reward branch did not end");
            while (Native950Skilling.consumeItem(f.player, Native950CooksAssistant.BUCKET, 1)) { /* empty the filler */ }
            require(Native950CooksAssistant.canReceiveRewards(f.player), "Probe cleanup left the backpack full");

            // ------------------------------------------------------------- 11. completing the quest
            // The account rate and the server's non-combat curve live inside Skills.addXp and are not
            // this quest's to change (see the pass brief). Measure that scaling once with a reference
            // award on another non-combat skill so the assertions below test the BASE experience the
            // quest hands to addXp - the wiki's 300 - rather than this server's multiplier.
            double reference = f.player.getSkills().addXp(Skills.FIREMAKING, 100);
            double scale = reference / 100.0;
            require(scale > 0, "The reference experience award returned nothing");
            System.out.println("XP SCALE: Skills.addXp turns a base 100 into " + reference
                    + " on this account; a base 300 must therefore land as " + (300 * scale));
            double xpBefore = f.xp(Skills.COOKING);
            start(f, cook, talk);
            cont(f, 1184);                                               // greeting -> "You've brought me everything"
            farewell(f);
            require(Native950QuestCompletion.isOpen(f.player), "No native quest-completion scroll");
            require(!f.player.getDialogueManager().hasDialogue(), "Completion kept the dialogue owner");
            require(Native950CooksAssistant.stage(f.player) == Native950CooksAssistant.COMPLETE, "The quest did not complete");
            require(Native950CooksAssistant.status(f.player) == 2, "Completed status");
            require(f.player.getVarsManager().getValue(Native950CooksAssistant.QUEST_VARP) == 2,
                    "Quest varp 2492 was not set to the cache's completed value");
            require(f.xp(Skills.COOKING) - xpBefore == 300 * scale, "Cooking experience is not the wiki's base 300, it is "
                    + ((f.xp(Skills.COOKING) - xpBefore) / scale));
            require(f.amount(Native950CooksAssistant.COINS) == 500, "Coin reward is not 500");
            require(f.amount(Native950CooksAssistant.NOTED_SARDINE) == 3, "Sardine reward is not 3 noted sardines");
            require(f.amount(Native950CooksAssistant.SARDINE) == 0, "The sardines must be handed over noted");
            require(Native950CooksAssistant.delivered(f.player) == 0, "Completing left the ingredient flags set");
            f.nativeButton(859, 44, -1, -1);
            require(!Native950QuestCompletion.isOpen(f.player), "The completion scroll did not close");
            require(!Native950CooksAssistant.finish(f.player), "finish() paid out a second time");
            require(f.amount(Native950CooksAssistant.COINS) == 500, "A repeat finish paid more coins");

            // ------------------------------------------------------------- 12. the rewards the wiki names
            require(Native950CooksAssistant.mayUseStation(f.player, range), "The range is still locked after the quest");
            require(f.amount(rangeFood) == 1, "The locked range consumed the raw food");
            require(cookAt(f, range), "The unlocked Cook-o-matic 25 did not open its production menu");
            f.menu().close(); f.drain();
            journal = Native950CooksAssistant.journal(f.player);
            require(contains(journal, "<col=ffcc66>QUEST COMPLETE!</col>"), "Completed journal");

            Native950Quests ui = new Native950Quests(f.player, f.channel);
            ui.opened(3, 2); f.drain();
            require(f.player.getVarsManager().getValue(1297) == 1, "The Adventures page shows no quest point");
            require(java.util.Arrays.equals(ui.summaryCounts(), new int[] {332, 0, 1}), // 2721 adds Heralds of Crimson
                    "The Adventures summary does not count the completed quest");
            require(ui.state(quest) == 2, "The quest list still calls Cook's Assistant unstarted");
            ui.closed(3, 2); f.drain();

            // the post-quest conversation hands out the manual exactly once
            start(f, cook, talk);
            f.response(1184, 15);
            require(f.player.getNative950Dialogues().interfaceId() == 1188, "No post-quest options");
            f.response(1188, option(1));
            require(f.amount(Native950CooksAssistant.MANUAL) == 1, "The cook did not hand over the manual");
            f.response(1184, 15);
            start(f, cook, talk); f.response(1184, 15); f.response(1188, option(1));
            require(f.amount(Native950CooksAssistant.MANUAL) == 1, "The cook handed out a second manual");
            f.response(1184, 15);

            // ------------------------------------------------------------- 13. save round trip
            int[] saved = Native950QuestProgress.snapshot(f.player);
            require(saved.length == Native950QuestProgress.ROW && saved[0] == CA && saved[1] == 2 && saved[2] == 0,
                    "The saved quest row is wrong: " + java.util.Arrays.toString(saved));
            Native950SkillProgress progress = Native950SkillProgress.capture(f.player);
            byte[] bytes = progress.encode();
            Native950SkillProgress reloaded = Native950SkillProgress.decode(new DataInputStream(new ByteArrayInputStream(bytes)));
            require(java.util.Arrays.equals(reloaded.quests(), saved), "The quest block did not survive encode/decode");
            Native950CooksAssistant.reset(f.player);
            require(Native950CooksAssistant.stage(f.player) == 0, "Reset did not clear the quest");
            reloaded.restore(f.player);
            require(Native950CooksAssistant.stage(f.player) == 2, "Restore did not bring the quest back");
            require(f.player.getVarsManager().getValue(Native950CooksAssistant.QUEST_VARP) == 2,
                    "Restore did not republish the quest varp");

            // a corrupt row is dropped on its own; nothing else in the profile is lost
            require(Native950QuestProgress.validateSnapshot(
                    new int[] {CA, Native950QuestProgress.MAX_STAGE + 1, 0}).length == 0, "An impossible stage was kept");
            // QUESTS100 foundation: flags are 31 non-negative bits now, so only a negative word is impossible for the store.
            require(Native950QuestProgress.validateSnapshot(new int[] {CA, 1, -1}).length == 0,
                    "An impossible flag word was kept");
            // The generic store is quest-agnostic, so a stage no Cook's Assistant definition can produce
            // is caught by the quest's own reader instead: it reads back as "not started", never as a
            // half-finished quest, and the profile keeps everything else.
            Native950QuestProgress.restore(f.player, new int[] {CA, 99, 0});
            require(Native950CooksAssistant.stage(f.player) == 0, "A stage outside 0..2 was trusted");
            require(!Native950CooksAssistant.complete(f.player), "A corrupt stage completed the quest");
            require(Native950QuestProgress.validateSnapshot(new int[] {5, 1, 0, 5, 1, 0}).length
                    == Native950QuestProgress.ROW, "A duplicate key was kept");
            require(Native950QuestProgress.validateSnapshot(new int[] {9, 1, 0, 2, 1, 0}).length
                    == Native950QuestProgress.ROW, "An out-of-order row was kept");
            require(Native950QuestProgress.validateSnapshot(new int[] {1, 1}).length == 0, "A ragged block was kept");

            // ------------------------------------------------------------- 14. a reset character replays it
            Native950CooksAssistant.reset(f.player);
            require(Native950CooksAssistant.stage(f.player) == 0 && !Native950CooksAssistant.refused(f.player),
                    "Reset left state behind");
            require(!Native950CooksAssistant.mayUseStation(f.player, range), "Reset left the range unlocked");
            // the "I already have all those ingredients on me!" easter egg
            f.give(Native950CooksAssistant.MILK, 1);
            f.give(Native950CooksAssistant.FLOUR, 1);
            f.give(Native950CooksAssistant.EGG, 1);
            xpBefore = f.xp(Skills.COOKING);
            int coinsBefore = f.amount(Native950CooksAssistant.COINS);
            start(f, cook, talk);
            f.response(1184, 15); f.response(1188, option(1));
            f.response(1184, 15); f.response(1184, 15);
            offer(f, true); f.response(1191, 15);                         // Accept Quest
            require(f.player.getNative950Dialogues().interfaceId() == 1184, "Accept did not reach the cook's reply");
            f.response(1184, 15);                                         // -> "I already have all those ingredients"
            require(f.player.getNative950Dialogues().interfaceId() == 1191, "The all-ingredients branch was not taken");
            f.response(1191, 15); f.response(1184, 15); f.response(1191, 15); f.response(1184, 15);
            require(f.player.getNative950Dialogues().interfaceId() == 1186, "No 'you hand the cook all' box");
            require(f.amount(Native950CooksAssistant.MILK) == 0 && f.amount(Native950CooksAssistant.FLOUR) == 0
                    && f.amount(Native950CooksAssistant.EGG) == 0, "The one-visit branch did not take every ingredient");
            cont(f, 1186);                                                // the hand-over box -> the farewell
            farewell(f);
            require(Native950QuestCompletion.isOpen(f.player), "The one-visit route reached no quest scroll");
            require(Native950CooksAssistant.stage(f.player) == Native950CooksAssistant.COMPLETE,
                    "The one-visit route did not complete the quest");
            require(f.xp(Skills.COOKING) - xpBefore == 300 * scale, "The one-visit route paid the wrong experience");
            require(f.amount(Native950CooksAssistant.COINS) - coinsBefore == 500, "The one-visit route paid the wrong coins");
            f.nativeButton(859, 44, -1, -1);
            require(!Native950QuestCompletion.isOpen(f.player), "One-visit quest scroll did not close");
            System.out.println("STATE " + Native950CooksAssistant.describe(f.player));
        } finally {
            // Cleanup must never mask the assertion that actually failed.
            try { if (range != null) World.removeObject(range); } catch (RuntimeException ignored) { }
            try { if (cook != null && cook.getIndex() > 0) World.removeNPC(cook); } catch (RuntimeException ignored) { }
            try { if (f != null) f.close(); } catch (RuntimeException ignored) { }
        }
        require(World.getPlayers().isEmpty(), "The disposable character was not released");
    }

    // ------------------------------------------------------------------ helpers

    private static int option(int index) { return 8 + 5 * (index - 1); }
    /** DIALOGUE-UI: the quest accept screen's buttons (Quest Overview 1500:410 Accept Quest / 1500:407 Not Right Now). */
    private static void offer(Native950ProductionUiAcceptance.Fixture f, boolean accept) {
        require(Native950QuestOffer.isOpen(f.player) && Native950QuestOffer.offered(f.player) == Native950CooksAssistant.QUEST_KEY, "The cook's offer is the Quest Overview of Cook's Assistant: offered=" + Native950QuestOffer.offered(f.player) + " face=" + f.player.getNative950Dialogues().interfaceId() + " dialogue=" + f.player.getDialogueManager().getDialogue() + " stage=" + Native950CooksAssistant.stage(f.player));
        f.nativeButton(1500, accept ? 410 : 407, -1, -1);
    }

    /** Presses Continue on the page that must currently be open, through the encrypted input path. */
    private static void cont(Native950ProductionUiAcceptance.Fixture f, int expected) {
        int open = f.player.getNative950Dialogues().interfaceId();
        require(open == expected, "Expected dialogue page " + expected + " but " + open + " is open");
        f.response(expected, expected == 1186 ? 8 : 15);
    }

    /** The five-line farewell the transcript ends every successful hand-over with, then the reward page. */
    private static void farewell(Native950ProductionUiAcceptance.Fixture f) {
        cont(f, 1184);   // "You've brought me everything I need! I am saved! Thank you!"
        cont(f, 1191);   // "So, do I get to go to the Duke's party?"
        cont(f, 1184);   // "I'm afraid not. Only the big cheeses..."
        cont(f, 1191);   // "Well, maybe one day..."
        cont(f, 1184);   // "Maybe, but I won't be holding my breath." -> the reward page
    }

    private static boolean contains(List<String> lines, String needle) {
        for (String line : lines) if (line.equals(needle)) return true;
        return false;
    }

    /** Starts the conversation exactly the way processNpcSkillApproach does once the walk is finished. */
    private static void start(Native950ProductionUiAcceptance.Fixture f, NPC cook, int talk) {
        Native950CooksAssistant.interact(f.player, cook, talk);
        f.drain();
        require(f.player.getDialogueManager().hasDialogue(), "The cook did not open a dialogue");
    }

    private static int talkOption(NPC cook) {
        for (int option = 1; option <= 5; option++) {
            String menu;
            try { menu = cook.getNative950MenuOption(option); } catch (RuntimeException absent) { continue; }
            if (menu != null && menu.trim().equalsIgnoreCase("Talk to")) return option;
        }
        return -1;
    }

    /** Proves the shared router, not just this class, claims the Cook's Talk-to option. */
    private static boolean routerClaims(Native950ProductionUiAcceptance.Fixture f, NPC cook, int talk) {
        try {
            java.lang.reflect.Method m = Native950Interactions.class.getDeclaredMethod("npcSkill", NPC.class, int.class);
            m.setAccessible(true);
            return Boolean.TRUE.equals(m.invoke(f.input, cook, talk));
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }

    private static NPC spawnCook(Native950ProductionUiAcceptance.Fixture f) {
        WorldTile at = new WorldTile(f.player.getX() + 1, f.player.getY(), f.player.getPlane());
        require(World.canMoveNPC(at, 1), "The probe tile beside the character is blocked");
        NPC cook = NPC.createNative950(Native950CooksAssistant.COOK_NPC, at, 1);
        World.addNative950Npc(cook); World.updateEntityRegion(cook);
        f.run(1);
        return cook;
    }

    /** Places the real Cook-o-matic 25 (object 114) on a free tile the character can reach. */
    private static WorldObject placeRange(Native950ProductionUiAcceptance.Fixture f) {
        ObjectDefinitions definition = ObjectDefinitions.getObjectDefinitions(Native950CooksAssistant.LUMBRIDGE_RANGE);
        require(definition != null && definition.loaded, "Object 114 is absent from this cache");
        for (int dy = -3; dy <= 3; dy++) for (int dx = -3; dx <= 3; dx++) {
            if (Math.abs(dx) + Math.abs(dy) != 1) continue;
            int x = f.player.getX() + dx, y = f.player.getY() + dy;
            if (!World.isFloorFree(0, x, y, 1)) continue;
            WorldObject range = new WorldObject(Native950CooksAssistant.LUMBRIDGE_RANGE, 10, 0, x, y, 0);
            World.spawnObject(range);
            f.run(1);
            return range;
        }
        throw new AssertionError("No free tile beside the character for the Cook-o-matic 25");
    }

    /**
     * Gives the character one raw food the Cooking tables accept at level 1 on a range, so the
     * Cook-o-matic 25 has something to offer once the quest unlocks it. The id comes from the
     * fourth-pass Cooking table rather than being written here.
     */
    private static int rangeFood(Native950ProductionUiAcceptance.Fixture f) {
        for (Native950CookingTable.Row row : Native950CookingTable.rows()) {
            if (row.level > 1 || row.station == Native950CookingTable.Station.FIRE) continue;
            if (!Native950Skilling.giveItem(f.player, row.raw, 1)) continue;
            return row.raw;
        }
        throw new AssertionError("The Cooking table offers no level-1 range food");
    }

    /** Sends the object's own Cook-at option through the encrypted router; true when the menu opened. */
    private static boolean cookAt(Native950ProductionUiAcceptance.Fixture f, WorldObject range) {
        ObjectDefinitions definition = range.getDefinitions();
        int option = -1;
        for (int i = 0; definition.options != null && i < definition.options.length && i < 5; i++)
            if (Native950Cooking.isCookOption(definition.options[i])) option = i + 1;
        require(option > 0, "Object 114 has no Cook option in this cache");
        f.object(range, option);
        f.run(6);
        boolean opened = f.menu().isOpen();
        f.drain();
        return opened;
    }

    /**
     * The quest registry and requirement enforcement.
     *
     * <p>Dispatch used to name this class - the journal switched on the quest key, then on three
     * hard-coded legacy keys - and the requirement lines the journal drew were never checked. Both
     * now go through a table, and the SAME evaluation feeds the display and the start gate.
     */
    private static void registryAndRequirements(Player player) {
        // 1. The registry answers for this quest without anyone naming the class.
        require(Native950QuestRegistry.implemented(CA), "Cook's Assistant is not registered");
        require(Native950QuestRegistry.implementation(CA).key() == CA, "Registry entry has the wrong key");
        require(Native950QuestRegistry.status(player, CA) == Native950CooksAssistant.status(player),
                "Registry status disagrees with the quest's own");
        require(Native950QuestRegistry.reportsState(CA), "The journal must report state for an implemented quest");

        // 2. A quest the port does not implement reports not-started rather than throwing, and is
        //    not claimed as implemented.
        int unimplemented = 0;
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
            if (!Native950QuestRegistry.reportsState(q.key)) { unimplemented = q.key; break; }
        require(unimplemented != 0, "Every catalogue quest claims to report state; that cannot be right");
        require(!Native950QuestRegistry.implemented(unimplemented), "An unimplemented key claims an implementation");
        require(Native950QuestRegistry.status(player, unimplemented) == 0,
                "An unimplemented quest must report not-started, got "
                        + Native950QuestRegistry.status(player, unimplemented));

        // 3. Cook's Assistant states no entry requirements in the 950 definition, so the gate is
        //    open for it. This is asserted rather than assumed: if the definition ever gains one,
        //    the quest stops being startable and this says so.
        Native950QuestCatalog.Quest ca = Native950QuestCatalog.get(CA);
        require(ca.skills.isEmpty() && ca.prerequisites.isEmpty() && ca.pointRequirement == 0,
                "Cook's Assistant gained an entry requirement in the cache");
        require(Native950QuestRequirements.evaluate(player, ca).isEmpty(), "Evaluated a requirement that does not exist");
        require(Native950QuestRequirements.met(player, ca), "A quest with no requirements must be startable");
        require(Native950QuestRequirements.refusal(player, ca) == null, "A requirement-free quest produced a refusal");

        // 4. Requirements are actually EVALUATED, not just formatted. A catalogue quest that does
        //    state requirements must report them unmet for this fresh character, and the refusal
        //    must name them.
        Native950QuestCatalog.Quest demanding = null;
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
            if (!q.skills.isEmpty() && q.prerequisites.isEmpty() && q.pointRequirement == 0) { demanding = q; break; }
        require(demanding != null, "No catalogue quest states a skill requirement; the decoder changed");
        java.util.List<Native950QuestRequirements.Requirement> lines =
                Native950QuestRequirements.evaluate(player, demanding);
        require(lines.size() == demanding.skills.size(),
                "Evaluated " + lines.size() + " lines for " + demanding.skills.size() + " skill requirements");
        int[] hardest = demanding.skills.get(0);
        boolean reachable = player.getSkills().getLevelForXp(hardest[0]) >= hardest[1];
        require(!reachable, "Pick a harder sample: this character already meets " + demanding.name);
        require(!Native950QuestRequirements.met(player, demanding),
                demanding.name + " reports met with an unmet skill requirement");
        String refusal = Native950QuestRequirements.refusal(player, demanding);
        require(refusal != null && refusal.contains(demanding.name),
                "Refusal does not name the quest: " + refusal);
        require(!Native950QuestRequirements.unmet(player, demanding).isEmpty(), "unmet() returned nothing");

        // 5. Every prerequisite link in the catalogue resolves to a catalogue quest.
        //    This is the pin behind the fail-closed branch in evaluate(): a prerequisite that
        //    cannot be resolved used to be SKIPPED, and skipping it satisfied it, so a quest with
        //    a dangling link would start with its gate wide open. Measured on this cache the
        //    situation does not arise - 234 of the 363 quests state prerequisites, 399 links in
        //    all (OpenRS2 2721 adds Heralds of Crimson and its one prerequisite; 2691: 233/362, 398),
        //    every one resolving - and asserting that zero is what makes a cache change that
        //    introduces a dangling link fail here rather than quietly open a gate.
        int questsWithPrerequisites = 0, links = 0, unresolved = 0;
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) {
            if (q.prerequisites.isEmpty()) continue;
            questsWithPrerequisites++;
            for (Integer definitionId : q.prerequisites) {
                links++;
                if (Native950QuestCatalog.byDefinition(definitionId) == null) unresolved++;
            }
        }
        require(questsWithPrerequisites == 234 && links == 399,
                "Prerequisite shape changed: " + questsWithPrerequisites + " quests, " + links + " links");
        require(unresolved == 0, unresolved + " prerequisite links do not resolve to a catalogue quest");

        //    And the fail-closed branch itself: an unresolvable prerequisite must report NOT met
        //    and reach the refusal, never be dropped from the list.
        Native950QuestCatalog.Quest dangling = null;
        for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
            if (q.prerequisites.isEmpty() && q.skills.isEmpty() && q.pointRequirement == 0) { dangling = q; break; }
        require(dangling != null, "No requirement-free quest to use as the dangling-link fixture");
        require(Native950QuestRequirements.met(player, dangling), "Fixture quest is not requirement-free");
        dangling.prerequisites.add(Integer.valueOf(-1));
        try {
            java.util.List<Native950QuestRequirements.Requirement> dangled =
                    Native950QuestRequirements.evaluate(player, dangling);
            require(dangled.size() == 1, "An unresolvable prerequisite was dropped from the list");
            require(!dangled.get(0).met, "An unresolvable prerequisite reported met");
            require(!Native950QuestRequirements.met(player, dangling),
                    "An unresolvable prerequisite left the start gate open");
            require(Native950QuestRequirements.refusal(player, dangling) != null,
                    "An unresolvable prerequisite produced no refusal");
        } finally {
            dangling.prerequisites.remove(Integer.valueOf(-1));
        }
        require(Native950QuestRequirements.met(player, dangling), "Fixture quest was not restored");

        // Requirements read earned progress even before opening the journal, never its stale display varp.
        int display=player.getVarsManager().getValue(Native950QuestRequirements.QUEST_POINTS_VARP);
        int actual=Native950QuestRegistry.questPoints(player);
        player.getVarsManager().setVar(Native950QuestRequirements.QUEST_POINTS_VARP,999);
        require(Native950QuestRequirements.questPoints(player)==actual,"A forged display varp supplied quest points");
        player.getVarsManager().setVar(Native950QuestRequirements.QUEST_POINTS_VARP,display);
    }

    private static void require(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
        checks++;
    }
}
