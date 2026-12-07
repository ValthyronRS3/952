package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QBarCrawl.*;
import static com.rs.game.player.client.Native950QBarCrawlBars.*;

/**
 * Bar Crawl (miniquest) end to end through real encrypted client inputs: the barbarian guard's start (decline, a forced
 * requirement refusal, Accept), the barcrawl card's Read, all ten bars in the Quick guide's order (Blurberry, Forester's
 * Arms, Flying Horse Inn, Dragon Inn, Dead Man's Chest, Rusty Anchor, Zembo, Blue Moon Inn, Jolly Boar Inn, Rising Sun)
 * paid from the backpack and the money pouch with each drink's effects, the lost and banked card, the completion at the
 * guard, the outpost gate (refused inward before, passed after, always outward), the shared bartenders' own
 * conversations before, during and after, a relog after every signature, stale/replayed inputs and malformed rows.
 */
public final class Native950QBarCrawlAcceptance {
    static final String CRAWL = "I'm doing Alfred Grimhand's Barcrawl.", ELSE = Native950QuestHooks.ORDINARY_TOPIC;
    static final String REWARD_LINES = "Access to the Barbarian Outpost agility course<br>No Quest Points";
    private static final Charset CP1252 = Charset.forName("windows-1252");
    private static final List<String> ITEMS = new ArrayList<>();
    private static int itemMark;

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Bar Crawl (miniquest)", KEY, new WorldTile(2543, 3569, 0), k -> {
            Native950QBarCrawl q = (Native950QBarCrawl) Native950QuestRegistry.implementation(KEY);
            k.check(q != null, "the real Bar Crawl module is registered");
            WorldTile[][] homes = HOMES;
            List<WorldTile> sites = new ArrayList<>();
            sites.add(GUARD_SOUTH); sites.add(GUARD_NORTH);
            for (WorldTile[] row : homes) for (WorldTile t : row) sites.add(t);
            sites.add(GRAND_TREE_BARMEN[0]);
            sites.add(new WorldTile(2552, 3561, 0));
            k.liveWorld(sites.toArray(new WorldTile[0]));

            // ---- B. every NPC of the miniquest already stands in the live world: used, never authored -----------------------
            k.check(q.spawns().isEmpty(), "the module authors no NPC (every one is a standing world NPC)");
            k.expectPlacedOnce(GUARD, GUARD_SOUTH).expectPlacedOnce(GUARD, GUARD_NORTH);
            NPC guard = k.npc(GUARD, GUARD_SOUTH);
            NPC[] bartender = new NPC[COUNT];
            for (int bar = 0; bar < COUNT; bar++) {
                int id = SERVERS[bar][bar == RISING_SUN ? 1 : 0];      // the Rising Sun: Kaylee (Quick guide: Emily or Kaylee)
                WorldTile home = HOMES[bar][bar == RISING_SUN ? 1 : 0];
                k.expectPlacedOnce(id, home);
                bartender[bar] = k.npc(id, home);
                k.check(bar(bartender[bar]) == bar, "the standing " + BAR_NAMES[bar] + " server is recognised");
            }
            NPC emily = k.npc(EMILY, HOMES[RISING_SUN][0]), barman = k.npc(GRAND_TREE_BARMAN, GRAND_TREE_BARMEN[0]);
            k.check(bar(emily) == RISING_SUN && grandTreeBarman(barman), "Emily and the Grand Tree barman are recognised");
            WorldObject gateSouth = k.object(GATE_SOUTH, GATE_X, GATE_SOUTH_Y, 0), gateNorth = k.object(GATE_NORTH, GATE_X, GATE_NORTH_Y, 0);
            for (int s = 0; s < Skills.SKILL_COUNT; s++) if (s != Skills.HITPOINTS) k.level(s, 50);
            k.p().setMoneyPouchValue(0);

            // ---- C. nothing before the start: the bartenders keep their own conversation, the gate is shut --------------------
            k.give(CARD, 1);                                           // even a stray card does not make a bartender sign
            k.talk(bartender[DRAGON_INN]).expectStage(0).expectTranscript("npc: What can I get you?");
            k.check(!k.menu().contains(CRAWL) && !k.menu().contains(ELSE), "no barcrawl option before the start: " + k.menu());
            if (k.conversing()) k.dialogue("I'll give it a miss I think.");
            k.take(CARD);
            gate(k, gateSouth, true).expectStage(0).check(k.p().matches(new WorldTile(GATE_X, GATE_SOUTH_Y, 0)), "the gate keeps a newcomer outside");
            k.expectLine("Oi, whaddya want?");
            k.dialogue("I want some money.").expectLine("Do I look like a bank to you?");

            // ---- D. the guard: the money joke, "you've got me there", Not Right Now, an unmet requirement, Accept ---------------
            k.talk(guard, "I want some money.").expectTranscript("npc: Oi, whaddya want?", "me: I want some money.", "npc: Do I look like a bank to you?").expectStage(0);
            k.talk(guard, "I want to come through this gate.", "Hmm, yep you've got me there.")
                    .expectTranscript("npc: Barbarians only. Are you a barbarian? You don't look like one.", "me: Hmm, yep you've got me there.").expectStage(0);
            k.talk(guard, "I want to come through this gate.", "Looks can be deceiving, I am in fact a barbarian.").expectMenu("Accept Quest", "Not Right Now");
            k.expectLine("If you're a barbarian you need to be able to drink like one.");
            k.choose("Not Right Now").dialogue().expectStage(0).expectItem(CARD, 0);
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY);
            int[] forced = {Skills.COOKING, 99};
            def.skills.add(forced);
            try { k.talk(guard, "I want to come through this gate.", "Looks can be deceiving, I am in fact a barbarian.", "Accept Quest").expectRequirementRefusal().expectItem(CARD, 0); }
            finally { def.skills.remove(forced); }
            k.talk(guard, "I want to come through this gate.", "Looks can be deceiving, I am in fact a barbarian.").walkAway().rawChoose(1).expectRejected().expectStage(0);
            int qp = k.questPoints();
            k.talk(guard, "I want to come through this gate.", "Looks can be deceiving, I am in fact a barbarian.", "Accept Quest")
                    .expectStage(STARTED, 0).expectStatus(1).expectVarbit(VARBIT, STARTED).expectItem(CARD, 1)
                    .expectTranscript("box: <p=1>The guard hands you a bar crawl card.", "npc: Take that card to each of the bars named on it.");
            k.replay().expectRejected().expectStage(STARTED, 0).expectItem(CARD, 1);
            k.relog().expectStage(STARTED, 0).expectVarbit(VARBIT, STARTED);
            k.talk(guard).expectTranscript("npc: So, how's the Barcrawl coming along?", "me: I haven't finished it yet.", "npc: Well come back when you have, you lightweight.")
                    .expectItem(CARD, 1).expectStage(STARTED, 0);

            // ---- the card: Read shows the ten bars, none signed -------------------------------------------------------------
            read(k);
            expectItemBox(k, "Blue Moon Inn (Varrock): Uncle Humphrey's Gutrot - not signed");
            expectItemBox(k, "Karamja Spirits Bar (Musa Point): Ape Bite Liqueur - not signed");

            // ---- E. the bars, in the Quick guide's order ----------------------------------------------------------------------
            k.give(COINS, 10);
            // the Grand Tree barman sends the player on to Blurberry (and keeps his own conversation as the other entry)
            k.open(barman).expectMenuIncludes("I'm trying to do Alfred Grimhand's barcrawl.", ELSE);
            k.dialogue("I'm trying to do Alfred Grimhand's barcrawl.").expectLine("You should take that barcrawl card to Blurberry").expectLine("Um... thanks?!");
            int flags = 0;
            k.expectFails("Blurberry's signature before Blurberry is visited", () -> k.expectStage(STARTED, 1 << BLURBERRY));
            flags = drinkAt(k, q, bartender[BLURBERRY], BLURBERRY, flags, "npc: Ah, you've come to the best stop on your list!", "box: <p=1>Blurberry signs your card.");
            k.check(k.p().getHitpoints() == k.p().getMaxHitpoints() - fireToadDamage(10), "Fire Toad Blast: 5 x Constitution level (10) = 50 LP, got " + k.p().getHitpoints());
            k.check(!q.handlesNpc(k.p(), barman, 1), "the barman has nothing more to say once Blurberry has signed");

            // the lost card: the guard hands a new one and the crawl starts over; a banked card is not lost
            k.take(CARD).talk(guard).expectTranscript("me: I've lost my barcrawl card...", "npc: What are you like? You're gonna have to start all over now.", "box: <p=1>The guard hands you a Barcrawl card")
                    .expectStage(STARTED, 0).expectItem(CARD, 1);
            k.take(CARD).bank(CARD, 1);
            k.talk(guard).expectLine("I haven't finished it yet.").expectStage(STARTED, 0).expectItem(CARD, 0);
            k.check(!q.handlesNpc(k.p(), bartender[BLURBERRY], 1), "a bartender signs only a card the player carries");
            k.p().getBank().removeItem(new com.rs.game.item.Item(CARD, 1)); k.check(k.banked(CARD) == 0, "the banked card is withdrawn (setup)"); k.give(CARD, 1).expectOwned(CARD, 1);
            k.give(COINS, 10);
            flags = drinkAt(k, q, bartender[BLURBERRY], BLURBERRY, 0, "npc: Ah, you've come to the best stop on your list!", "box: <p=1>Blurberry signs your card.");

            k.give(COINS, 18);
            flags = drinkAt(k, q, bartender[FORESTERS_ARMS], FORESTERS_ARMS, flags, "npc: Oh you're a barbarian then.", "box: <p=1>The bartender scrawls his signature on your card.");
            k.check(level(k, Skills.FLETCHING) == 41 && level(k, Skills.WOODCUTTING) == 41 && level(k, Skills.ATTACK) == 41, "Liverbane Ale lowers Fletching, Woodcutting and Attack by 9");

            k.give(COINS, 8);
            flags = drinkAt(k, q, bartender[FLYING_HORSE], FLYING_HORSE, flags, "npc: Fancy a bit of Heart Stopper then do you?", "box: <p=1>signing your barcrawl card");
            k.check(k.p().getHitpoints() == k.p().getMaxHitpoints() - heartStopperDamage(k.p().getMaxHitpoints()), "Heart Stopper takes a quarter of the maximum, got " + k.p().getHitpoints());

            // too poor first: the player says so, nothing is taken or signed; then the backpack and the pouch pay together
            k.give(COINS, 11);
            open(k, bartender[DRAGON_INN]).dialogue().expectLine("I don't have that much money on me.").expectStage(STARTED, flags).expectItem(COINS, 11);
            k.p().setMoneyPouchValue(1);
            k.vetoDeletes(() -> open(k, bartender[DRAGON_INN]).dialogue());
            k.expectStage(STARTED, flags).expectItem(COINS, 11).check(k.p().getMoneyPouchValue() == 1, "a vetoed payment takes nothing");
            flags = drinkAt(k, q, bartender[DRAGON_INN], DRAGON_INN, flags, "npc: I suppose you'll be wanting some Fire Brandy.", "box: <p=1>You can just about make out the bartender signing your barcrawl card.");
            k.check(k.p().getMoneyPouchValue() == 0 && level(k, Skills.DEFENCE) == 40, "Fire Brandy: 11 coins from the backpack, 1 from the pouch; Defence lowered by 10");
            // the bartender's own conversation is still the chooser's other entry, and after signing it is his only one
            k.give(COINS, 15);
            k.talk(bartender[DRAGON_INN]).expectTranscript("npc: What can I get you?").check(!k.menu().contains(CRAWL), "a signed bar offers no barcrawl option");
            if (k.conversing()) k.dialogue("I'll give it a miss I think.");
            open(k, bartender[DEAD_MANS_CHEST], false).expectMenu(CRAWL, ELSE).dialogue(ELSE).expectLine("Yohoho me hearty what would you like to drink?");
            if (k.conversing()) k.dialogue("Nothing, thank you.");
            k.expectStage(STARTED, flags).expectItem(COINS, 15);
            flags = drinkAt(k, q, bartender[DEAD_MANS_CHEST], DEAD_MANS_CHEST, flags, "npc: Haha time to be breaking out the old Supergrog.", "box: <p=1>You think you see 2 bartenders signing 2 barcrawl cards.");
            k.check(level(k, Skills.PRAYER) == 43 && level(k, Skills.HERBLORE) == 43, "Supergrog lowers Prayer and Herblore");

            // stale answers: walked away mid-conversation, nothing paid
            k.give(COINS, 8);
            k.open(bartender[RUSTY_ANCHOR]).expectLine("Good day to you!").walkAway().rawChoose(1).expectRejected().expectStage(STARTED, flags).expectItem(COINS, 8);
            flags = drinkAt(k, q, bartender[RUSTY_ANCHOR], RUSTY_ANCHOR, flags, "npc: Okay, one Black Skull Ale coming up. Eight coins, please.", "box: <p=1>The bartender signs your card.");

            // Zembo is shared with Pirate's Treasure: while that quest wants the rum, all three entries are offered
            k.give(COINS, 7);
            k.questRow(Native950QPiratesTreasure.KEY, Native950QPiratesTreasure.STARTED, 0);
            k.open(bartender[KARAMJA_SPIRITS]).expectMenu("Pirate's Treasure", CRAWL, ELSE);
            k.dialogue(CRAWL).expectLine("Ape Bite Liqueur").expectLine("Mmmmm, dat was luverly...");
            flags |= 1 << KARAMJA_SPIRITS;
            k.expectStage(STARTED, flags).expectItem(COINS, 0);
            k.questRow(Native950QPiratesTreasure.KEY, 0, 0);
            k.relog().expectStage(STARTED, flags);

            // the Blue Moon Inn: paid from the pouch alone, and the drink never kills
            k.p().setMoneyPouchValue(50);
            k.p().setHitpoints(10);
            // the Blue Moon Inn bartender is shared with the pre-foundation Vampyre Slayer adapter: both entries are offered
            k.open(bartender[BLUE_MOON]).expectMenu(CRAWL, "Vampyre Slayer");
            k.p().getDialogueManager().finishDialogue();
            flags = drinkAt(k, q, bartender[BLUE_MOON], BLUE_MOON, flags, "npc: What can I do yer for?", "box: <p=1>The bartender signs your card.");
            k.check(k.p().getHitpoints() == 1 && k.p().getMoneyPouchValue() == 0 && level(k, Skills.SMITHING) == 43, "Gutrot: pouch paid, 260 LP but never lethal, Smithing lowered");
            k.p().setHitpoints(k.p().getMaxHitpoints());

            k.give(COINS, 10);
            flags = drinkAt(k, q, bartender[JOLLY_BOAR], JOLLY_BOAR, flags, "npc: Ah, there seems to be a fair few doing that one these days.", "me: Thanksh very mush...");
            k.check(level(k, Skills.MINING) == 41 && level(k, Skills.MAGIC) == 41, "Olde Suspiciouse lowers Mining and Magic by 9");

            read(k);
            expectItemBox(k, "Blue Moon Inn (Varrock): Uncle Humphrey's Gutrot - signed");
            expectItemBox(k, "Rising Sun Inn (Falador): Hand of Death Cocktail - not signed");

            // negative control: nine signatures do not complete the miniquest
            k.talk(guard).expectLine("I haven't finished it yet.");
            k.expectFails("completion with one bar unsigned", () -> k.expectStatus(2));
            k.expectFails("the outpost gate before completion", () -> gate(k, gateSouth, true).check(k.p().getX() == GATE_X + 1, "inside"));
            k.expectLine("So, how's the Barcrawl coming along?").check(k.p().getX() == GATE_X, "the unfinished crawl keeps the player outside");
            if (k.conversing()) k.dialogue();

            k.give(COINS, 70);
            flags = drinkAt(k, q, bartender[RISING_SUN], RISING_SUN, flags, "npc: Heehee, this'll be fun!", "box: <p=1>The barmaid signs your card.");
            k.check(flags == ALL && level(k, Skills.FISHING) == 43 && level(k, Skills.RANGE) == 43, "all ten bars signed; Hand of Death lowers Fishing and Ranged by 7");
            k.check(!q.handlesNpc(k.p(), emily, 1), "Emily has no barcrawl option once the Rising Sun has signed");
            k.item(CARD, "Read").expectMessage("You are too drunk to be able to read the barcrawl card.");

            // ---- the way out is always open; the way in only after the miniquest ------------------------------------------------
            k.at(GATE_X + 1, GATE_NORTH_Y, 0);
            gate(k, gateNorth, false).check(k.p().matches(new WorldTile(GATE_X, GATE_NORTH_Y, 0)), "anyone inside may leave through the gate, at " + k.p());

            // ---- H + I. completion at the guard with a full backpack: the card goes, access is the whole reward ----------------
            k.fill(0).mark();
            k.talk(guard).expectTranscript("me: I tink I jusht 'bout done dem all... but I losht count...", "box: <p=1>You give the card to the barbarian.",
                    "npc: Yep that seems fine, you can come in now. I never learned to read, but you look like you've drunk plenty.");
            k.expectCompleted(qp, REWARD_LINES).expectStage(COMPLETE, ALL | Native950QuestRewards.DELIVERED).expectItem(CARD, 0);
            k.check(completed(k.p()) && Native950QuestRegistry.status(k.p(), KEY) == 2, "later quests read the completion through the registry");
            k.unfill().relog().expectStage(COMPLETE, ALL | Native950QuestRewards.DELIVERED).expectVar(1297, qp).expectVarbit(VARBIT, COMPLETE);

            // ---- J. post-quest: the gate lets the player in, the course pipe is reachable, nobody signs, no second reward -------
            gate(k, gateSouth, true).check(k.p().matches(new WorldTile(GATE_X + 1, GATE_SOUTH_Y, 0)), "after the miniquest the gate lets the player in, at " + k.p());
            k.walkTo(2552, 3561).check(k.p().matches(new WorldTile(2552, 3561, 0)), "the agility course's entrance pipe is reached through the outpost");
            k.at(2543, 3568, 0).mark();
            k.talk(guard, "I want to come through this gate.").expectLine("Yep that seems fine, you can come in now.").expectNoReward().expectItem(CARD, 0);
            k.check(!q.handlesNpc(k.p(), bartender[BLUE_MOON], 1) && !q.handlesNpc(k.p(), emily, 1), "no bartender offers the barcrawl after completion");
            k.talk(bartender[FORESTERS_ARMS]).expectTranscript("npc: Good morning, what would you like?").check(!k.menu().contains(CRAWL), "the Forester's Arms is back to its own menu");
            if (k.conversing()) k.dialogue("I don't really want anything thanks.");

            // ---- the start with a full backpack: the stage is taken, the card waits at the guard ---------------------------------
            k.stage(0, 0).fill(0);
            k.talk(guard, "I want to come through this gate.", "Looks can be deceiving, I am in fact a barbarian.", "Accept Quest")
                    .expectStage(STARTED, 0).expectItem(CARD, 0).expectMessage("You need a free backpack space for the barcrawl card.");
            k.unfill().talk(guard).expectLine("I've lost my barcrawl card...").expectItem(CARD, 1).expectStage(STARTED, 0);
            k.take(CARD);

            // ---- K. malformed rows ----------------------------------------------------------------------------------------
            k.expectMalformedRows(new int[]{COMPLETE, 0}, new int[]{COMPLETE, 1}, new int[]{0, 1}, new int[]{STARTED, 1 << COUNT}, new int[]{3, ALL});
            k.stage(COMPLETE, 5);
            k.check(!completed(k.p()), "a malformed completed row never opens the outpost");
            k.at(2543, 3569, 0);
            gate(k, gateSouth, true).check(k.p().getX() == GATE_X, "a malformed row stays outside");
            if (k.conversing()) k.dialogue();

            k.summary("guard start (money, decline, forced requirement refusal, Accept), card Read, all ten bars in Quick-guide order with"
                    + " backpack/pouch/mixed payments and every drink's effect, too-poor and vetoed payments, lost and banked card, Zembo"
                    + " shared with Pirate's Treasure, the bartenders' own conversations before/during/after, outpost gate refused before and"
                    + " passed after completion (outward always), completion with a full backpack, relog after every signature");
        });
    }

    static int level(Native950QuestAcceptanceKit k, int skill) { return k.p().getSkills().getLevel(skill); }

    /** Talk to; answers the shared chooser with the barcrawl entry when it is offered (when not, the module owns the talk). */
    static Native950QuestAcceptanceKit open(Native950QuestAcceptanceKit k, NPC n) { return open(k, n, true); }
    static Native950QuestAcceptanceKit open(Native950QuestAcceptanceKit k, NPC n, boolean pick) {
        k.open(n);
        if (pick && k.f.dialogue() == 1188 && k.menu().contains(CRAWL)) k.choose(CRAWL);
        return k;
    }

    /** One bar through real input: its lines, the price gone, the signature on the wire-backed row, effects, then a relog. */
    static int drinkAt(Native950QuestAcceptanceKit k, Native950QBarCrawl q, NPC n, int bar, int flags, String... lines) throws Exception {
        for (int s = 0; s < Skills.SKILL_COUNT; s++) if (s != Skills.HITPOINTS) k.p().getSkills().set(s, 50);
        if (bar != BLUE_MOON) k.p().setHitpoints(k.p().getMaxHitpoints());
        k.check(q.handlesNpc(k.p(), n, 1), BAR_NAMES[bar] + " offers the barcrawl");
        long before = (long) k.p().getInventory().getNumberOf(COINS) + k.p().getMoneyPouchValue();
        k.open(n);
        if (Native950Transcripts.has(n)) k.expectMenu(CRAWL, ELSE);
        if (k.f.dialogue() == 1188 && k.menu().contains(CRAWL)) k.choose(CRAWL);
        k.dialogue().expectTranscript(lines);
        int next = flags | (1 << bar);
        long after = (long) k.p().getInventory().getNumberOf(COINS) + k.p().getMoneyPouchValue();
        k.expectStage(STARTED, next).expectVarbit(VARBIT, STARTED).check(before - after == PRICES[bar], BAR_NAMES[bar] + " costs " + PRICES[bar] + ", paid " + (before - after));
        k.replay().expectStage(STARTED, next);
        k.relog().expectStage(STARTED, next).expectItem(CARD, 1);
        return next;
    }

    /** The gate's Open from a side of it: the router walks to the module's stand tile and the module answers. */
    static Native950QuestAcceptanceKit gate(Native950QuestAcceptanceKit k, WorldObject gate, boolean fromOutside) throws Exception {
        int x = fromOutside ? GATE_X - 1 : GATE_X + 1;
        if (!k.p().matches(new WorldTile(x, gate.getY(), 0))) k.at(x, gate.getY(), 0);
        k.walkTo(fromOutside ? GATE_X : GATE_X + 1, gate.getY());
        k.f.objectClick(gate, 1, gate.getId());
        k.tick(4);
        for (int i = 0; i < 60 && k.p().isLocked(); i++) Thread.sleep(50);
        return k.tick(2);
    }

    // ---- the card's item boxes (1189) ---------------------------------------------------------------------------------------
    static void read(Native950QuestAcceptanceKit k) {
        itemMark = ITEMS.size();
        k.item(CARD, "Read");
        for (int guard = 0; guard < 20 && k.conversing() && k.f.dialogue() == 1189; guard++) { ITEMS.add(itemText(k)); k.respond(1189, 20, -1); }
        k.check(ITEMS.size() - itemMark == 4 && !k.conversing(), "the card reads as four item-box pages, got " + (ITEMS.size() - itemMark));
    }
    private static String itemText(Native950QuestAcceptanceKit k) {
        List<Native950QuestTestFixture.Frame> frames = k.f.frames;
        for (int i = frames.size() - 1; i >= 0; i--) {
            Native950QuestTestFixture.Frame fr = frames.get(i);
            if (fr.kind == ServerPacket.IF_SETTEXT && fr.body.length >= 5 && Native950QuestTestFixture.be(fr.body, 0) == (1189 << 16 | 3))
                return new String(fr.body, 4, fr.body.length - 5, CP1252);
        }
        return "";
    }
    static void expectItemBox(Native950QuestAcceptanceKit k, String text) {
        for (int i = itemMark; i < ITEMS.size(); i++) if (ITEMS.get(i).contains(text)) { k.check(true, ""); return; }
        k.check(false, "item box with '" + text + "', got " + ITEMS.subList(itemMark, ITEMS.size()));
    }
}
