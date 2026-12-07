package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import static com.rs.game.player.client.Native950VampyreSlayer.*;

/**
 * Proves the acceptance kit's own machinery on real inputs, so a quest acceptance can trust it: prerequisites (implemented
 * and stand-in; the saved-reward quests staged at rows that owe nothing) and the requirement helpers, the live-world
 * population, a private quest NPC seen per viewer, kills through the native combat owner (quest credit and ordinary loot
 * picked up; an NPC the world never registered is refused), Wear/Wield and worn-item Remove, NPC and object option 6,
 * typed number and typed text answering real prompts, close-modal cancelling a prompt, an XP lamp, bank/owned assertions,
 * a real walk, and negative controls showing every core expectation fails when the thing it checks did not happen
 * (including a reward dropped on the floor and a module whose verifyCacheBindings() pins nothing).
 */
public final class Native950QuestKitSelfTestAcceptance {
    static final int CHICKEN = 41, BONES = 526, AMULET = 552, BRONZE_SWORD = 1277, SMALL_LAMP = 23713, DUKE = 741, HANS = 0, COFFIN = 158, COINS = 995;
    /** Mirrors the foundation module interface: {@code verifyCacheBindings()} with a no-op default. */
    interface DefaultVerify extends Native950QuestRegistry.Native950Quest { default void verifyCacheBindings() { } }

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "quest kit self-test", QUEST_KEY, Native950VampyreSlayer::verifyCacheBindings, new WorldTile(3081, 9782, 0), k -> {
            // ---- prerequisites: an implemented quest and a stand-in for one this build does not implement ----------------
            int qp0 = k.questPoints();
            Native950QuestCatalog.Quest cooks = Native950QuestCatalog.get(Native950CooksAssistant.QUEST_KEY), absent = null;
            for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all())
                if (!Native950QuestRegistry.reportsState(q.key) && q.points > 0 && !q.miniquest()) { absent = q; break; }
            k.check(absent != null, "the catalogue has an unimplemented quest to stand in for");
            k.setPrerequisitesComplete(cooks.key, absent.key);
            k.check(k.stoodIn().contains(absent.key) && !k.stoodIn().contains(cooks.key), "only the unimplemented key needed a stand-in: " + k.stoodIn());
            k.check(k.questPoints() == qp0 + cooks.points + absent.points, "both count their cache quest points, got " + k.questPoints()).expectVar(1297, k.questPoints());
            k.relog().check(Native950QuestRegistry.status(k.p(), absent.key) == 2, "the stand-in's row survives the save codec");
            // finished prerequisites owe nothing: the saved-reward quests are staged at their rewarded rows, not {completed, 0}
            final int gd = Native950GoblinDiplomacy.QUEST_KEY, rg = Native950RestlessGhost.QUEST_KEY, ernest = Native950ErnestTheChicken.QUEST_KEY, sheep = Native950SheepShearer.QUEST_KEY;
            k.setPrerequisitesComplete(gd, rg, ernest, sheep).mark();
            k.check(!Native950GoblinDiplomacy.claimRewards(k.p(), null) && !Native950RestlessGhost.claimRewards(k.p(), null) && !Native950ErnestTheChicken.claimRewards(k.p(), null),
                    "no saved reward is paid for a finished prerequisite (generals, Father Aereck, Ernest)");
            k.check(Native950QuestProgress.flags(k.p(), sheep) == Native950SheepShearer.BONUS_CLAIMED, "Fred's once-only 1,940 coins read collected");
            k.tick(2).expectNoReward();
            k.questRow(gd, Native950GoblinDiplomacy.COMPLETE, 0).check(Native950QuestAcceptanceKit.rewardsOwed(k.p(), gd), "at {completed, 0} the generals still owe their reward");
            k.check(Native950GoblinDiplomacy.claimRewards(k.p(), null), "at {completed, 0} the saved gold bar and lamp are paid").tick(2);
            k.expectFails("a saved reward paid for a {completed, 0} prerequisite counts as no reward", k::expectNoReward);
            k.clearBackpack().setPrerequisitesComplete(gd).mark();
            // meetRequirements: temporarily give the host quest a skill and a prerequisite requirement
            Native950QuestCatalog.Quest host = Native950QuestCatalog.get(QUEST_KEY); Native950QuestCatalog.Quest other = null;
            for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) if (!Native950QuestRegistry.reportsState(q.key) && q.points > 0 && !q.miniquest() && q != absent) { other = q; break; }
            host.skills.add(new int[]{Skills.AGILITY, 30}); host.prerequisites.add(other.id);
            try {
                k.check(!Native950QuestRequirements.met(k.p(), host) && k.requirements().size() >= 2, "the added requirements are unmet: " + k.requirements());
                k.meetRequirements().check(k.p().getSkills().getLevelForXp(Skills.AGILITY) == 30, "meetRequirements raised Agility to 30");
            } finally { host.skills.clear(); host.prerequisites.remove((Integer) other.id); }
            // verifyRegistered (main() without a verifyCache argument): calls the registered entry's verifyCacheBindings()
            Native950QuestCatalog.Quest spare = null;
            for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) if (!Native950QuestRegistry.reportsState(q.key) && q != absent && q != other) { spare = q; break; }
            final int spareKey = spare.key; final int[] verified = {0};
            Native950QuestRegistry.register(new Native950QuestRegistry.Native950Quest() {
                public int key() { return spareKey; }
                public int status(Player p) { return 0; }
                public boolean start(Player p) { return false; }
                public void publish(Player p) { }
                public void verifyCacheBindings() { verified[0]++; }
            });
            Native950QuestAcceptanceKit.verifyRegistered(spareKey);
            k.check(verified[0] == 1, "verifyRegistered ran the registered entry's verifyCacheBindings()");
            boolean declares = true;
            try { Native950QuestRegistry.implementation(QUEST_KEY).getClass().getMethod("verifyCacheBindings"); } catch (NoSuchMethodException none) { declares = false; }
            if (declares) Native950QuestAcceptanceKit.verifyRegistered(QUEST_KEY);
            else k.expectFails("verifyRegistered on an entry without verifyCacheBindings()", () -> Native950QuestAcceptanceKit.verifyRegistered(QUEST_KEY));
            Native950QuestCatalog.Quest noPins = null;
            for (Native950QuestCatalog.Quest q : Native950QuestCatalog.all()) if (!Native950QuestRegistry.reportsState(q.key) && q != absent && q != other && q != spare) { noPins = q; break; }
            final int noPinsKey = noPins.key;
            Native950QuestRegistry.register(new DefaultVerify() {                  // only the interface's no-op default, like a module that forgot its pins
                public int key() { return noPinsKey; }
                public int status(Player p) { return 0; }
                public boolean start(Player p) { return false; }
                public void publish(Player p) { }
            });
            k.expectFails("verifyRegistered on a module whose verifyCacheBindings() is only an interface's no-op default", () -> Native950QuestAcceptanceKit.verifyRegistered(noPinsKey));
            k.giveSkills(Skills.ATTACK, 99, Skills.STRENGTH, 99, Skills.DEFENCE, 99, Skills.HITPOINTS, 99);
            k.check(k.p().getSkills().getLevelForXp(Skills.STRENGTH) == 99, "giveSkills sets levels");
            k.p().setHitpoints(k.p().getMaxHitpoints());

            // ---- live world: the regions populated exactly as the live server does --------------------------------------------
            WorldTile duke = new WorldTile(3212, 3220, 1), hans = new WorldTile(3223, 3225, 0);
            k.liveWorld(duke, hans);
            k.expectPlacedOnce(DUKE, duke);                                          // Duke Horacio stands once where spawns.json puts him
            k.expectPlacedOnce(HANS, hans);                                          // Hans stands once (authored by the live clues populator)
            k.at(3213, 3220, 1).expectVisible(k.npc(DUKE, duke), true);

            // ---- combat: a private quest NPC, per-viewer visibility, quest kill credit -------------------------------------------
            WorldObject coffin = k.object(COFFIN, 3080, 9785, 0);
            k.stage(TAUGHT, 0).expectStage(TAUGHT).give(STAKE, 1).give(HAMMER, 1);
            k.object(coffin, "Open");
            NPC count = Native950VampyreSlayer.count(k.p());
            k.check(count != null && count.getId() == COUNT, "the coffin raises this player's private Count Draynor");
            Native950QuestTestFixture other1 = k.viewer("kitwitness", 3081, 9783, 0);
            k.expectVisible(count, true).expectNpcVisible(other1, count, false);     // private: drawn for its owner only
            k.expectFails("a private NPC claimed visible to another player", () -> k.expectNpcVisible(other1, count, true));
            k.npc(count, "Examine").expectAccepted().expectMessage("Count Draynor (NPC " + COUNT + ").");  // NPC option 6 = client opcode 36
            k.kill(count).check(Native950VampyreSlayer.slain(k.p()), "the staked kill marks the Count slain").expectItem(STAKE, 0).expectItem(HAMMER, 1);
            k.expectStage(TAUGHT, SLAIN).relog().expectStage(TAUGHT, SLAIN);

            // ---- an ordinary kill and its loot, picked up through ground-item Take ----------------------------------------------
            WorldTile free = k.reachableTile(2, 3);
            NPC chicken = k.spawn(CHICKEN, free.getX(), free.getY(), free.getPlane());
            k.at(3081, 9782, 0).kill(chicken).check(k.groundItemPresent(BONES), "the chicken dropped bones");
            k.pickup(BONES).expectItem(BONES, 1);
            // the kit never registers combat itself: an NPC placed without the world's own registration is refused, as live
            WorldTile rawTile = k.reachableTile(2, 3);
            NPC unregistered = NPC.createNative950(CHICKEN, rawTile, 1); World.addNative950Npc(unregistered); World.updateEntityRegion(unregistered);
            try { k.expectFails("kill() on an NPC the combat owner never registered", () -> k.kill(unregistered)); }
            finally { World.removeNative950Npc(unregistered); }
            k.check(!Native950World.getInstance().nativeCombat().supports(unregistered), "kill() did not register it");

            // ---- Wear / Wield and worn options ---------------------------------------------------------------------------------
            k.equip(AMULET).expectItem(AMULET, 0).expectMessage("Equipped");
            k.worn(AMULET, "Remove").expectNotWorn(AMULET).expectItem(AMULET, 1);
            k.equip(BRONZE_SWORD).expectWorn(BRONZE_SWORD).relog().expectWorn(BRONZE_SWORD);
            k.object(coffin, "Examine");  // object option 6 = client opcode 79, checked against the real decoder (the router has no object Examine yet)

            // ---- typed number and typed text answering real prompts --------------------------------------------------------------
            k.give(Native950MoneyPouch.COINS, 900).item(Native950MoneyPouch.COINS, "Add X to pouch").expectOpened(1477, 750, 1418);
            long pouch = k.p().getMoneyPouchValue();
            k.amount(250).check(k.p().getMoneyPouchValue() == pouch + 250, "typed 250 (opcode 120) moved 250 coins into the pouch").expectItem(Native950MoneyPouch.COINS, 650);
            k.item(COINS, "Add X to pouch").expectOpened(1477, 750, 1418).closeModal();   // close-modal (opcode 5) cancels the prompt
            long kept = k.p().getMoneyPouchValue();
            k.amount(100).expectRejected().check(k.p().getMoneyPouchValue() == kept, "a typed amount after close-modal moves nothing").expectItem(COINS, 650);
            k.button(34, 16, 1, 1, -1).expectOpened(1477, 750, 1418);             // Notes: Add note opens the text prompt
            k.text("Meet at the bank");
            byte[] notes = Native950FeatureState.stored(k.p()).get(Native950NotesUi.TAG);
            k.check(notes != null && "Meet at the bank".equals(Native950NotesUi.decode(notes).get(0).text), "typed text (opcode 17) became note 1");

            // ---- an XP lamp, bank and owned-anywhere assertions ----------------------------------------------------------------
            k.level(Skills.MINING, 1); k.f.give(SMALL_LAMP, 1); k.f.run(1);         // the client has not been shown the new slot yet
            k.item(SMALL_LAMP, "Rub").expectRejected().expectMessage("That item has changed").check(!Native950XpLamps.isOpen(k.p()), "a stale-slot Rub opens nothing");
            k.mark().lamp(SMALL_LAMP, Skills.MINING).expectAccepted().expectItem(SMALL_LAMP, 0).expectXp(Skills.MINING, Native950XpLamps.reward(Skills.MINING, 1, 0));
            k.expectFails("an XP lamp counts as no reward", k::expectNoReward);
            k.bank(BONES, 3).expectBanked(BONES, 3).expectOwned(BONES, 4).relog().expectOwned(BONES, 4);

            // ---- a real walk ---------------------------------------------------------------------------------------------------
            WorldTile away = k.reachableTile(3, 5);
            k.walkTo(away.getX(), away.getY()).walkAway();

            // ---- negative controls: each expectation fails when its subject did not happen ---------------------------------------
            Native950QuestProgress.set(k.p(), QUEST_KEY, COMPLETE, 0);              // saved but never published
            k.expectFails("a stage the client never received", () -> k.expectStage(COMPLETE));
            k.expectFails("a quest that did not complete", () -> k.expectCompleted(k.questPoints(), "anything"));
            k.stage(COMPLETE, 0).expectStage(COMPLETE);
            k.expectFails("a dialogue line nobody said", () -> k.expectTranscript("npc: this line was never said"));
            k.expectFails("a chat line from an earlier step", () -> k.expectMessage("Equipped"));
            k.mark().expectNoReward().level(Skills.COOKING, 10);
            k.expectFails("XP granted since the mark", k::expectNoReward);
            k.expectFails("a wrong backpack count", () -> k.expectItem(BONES, 2));
            k.expectFails("a varbit value the client does not hold", () -> k.expectVarbit(QUEST_VARBIT, STARTED));
            k.mark(); World.addGroundItem(new Item(COINS, 1000), new WorldTile(k.p()), k.p(), true, 60); k.tick(1);
            k.expectFails("1,000 coins dropped at the player's feet count as no reward", k::expectNoReward);
            k.check(World.removeGroundItem(k.floorItem(COINS)), "the dropped coins are removed again").expectNoReward();
            k.summary("stand-in prerequisites, finished prerequisites owe nothing (GD/RG/Ernest/Sheep), meetRequirements, live-world Duke/Hans, NPC+object option 6, "
                    + "private Count per viewer, quest kill + loot pickup, unregistered NPC refused, Wear/Wield/Remove, typed amount + text, close-modal, stale-slot refusal, "
                    + "lamp, bank/owned, walk, ground-item reward caught");
        });
    }
}
