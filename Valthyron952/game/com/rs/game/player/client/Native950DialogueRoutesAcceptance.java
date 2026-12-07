package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.content.RouteEvent;
import com.rs.game.player.dialogue.impl.Native950TranscriptD;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.util.ReferenceCountUtil;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Round 6 (stream {@code dialogue}): the Grand Exchange clerk disconnect and the conversations a new
 * player meets first, driven through real encrypted NPC clicks, Continue and option frames and real
 * engine ticks on the paired 950 cache.
 *
 * <p>The tick is the one {@code Native950Session.tickMove} runs - {@code processEntity},
 * {@code processEntityUpdate}, {@code Native950Interactions.afterMovement} - and a {@link Throwable}
 * escaping it is reported exactly as {@code Native950World.phase} treats it: the world would close
 * that player's session. That is the census reproduction
 * ({@code temp/top50/r6/survey/census-work/legacy-npc-route-probe.log}), and section 1 of this program
 * fails on {@code 029136b} at the first distant clerk click.
 *
 * <p>No account is loaded or written and no listener is opened; the cache is the read-only flat store.
 */
public final class Native950DialogueRoutesAcceptance {
    /** Varrock Grand Exchange clerk (spawns.json) and the Grand Exchange Tutor. */
    static final int CLERK = 24853, TUTOR = 6521;
    private static final int[] CLICK_OPCODES = { 60, 92, 27, 107, 13 };
    private static int checks, inputs, frames;
    private static final List<String> texts = new ArrayList<String>();
    private static final List<String> messages = new ArrayList<String>();
    private static final List<NPC> spawned = new ArrayList<NPC>();
    private static Native950NpcView view;

    private Native950DialogueRoutesAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950DialogueRoutesAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification is required");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Transcripts.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS: dialogue routes (sections " + (System.getProperty("dialogue.sections", "").isEmpty()
                ? "1-6" : System.getProperty("dialogue.sections")) + ") - " + checks + " checks over " + inputs
                + " encrypted inputs and " + frames + " decoded frames; 1: distant Exchange/History clicks on a clerk keep"
                + " the session; 6: a deferred legacy RouteEvent failure is contained (the session survives, that one"
                + " action is refused and counted, a later click still works); 2: Exchange opens item"
                + " sets, Talk to plays the transcript, History/Favourites answer - on distant Varrock, Prifddinas and"
                + " 910-era clerks - and the Tutor talks, with no legacy handler failure; 3: Talk to on Horvik, Lowe,"
                + " Zaff, Thessalia, Aubury, Wydin, Scavvo, Ellis, the Wise Old Man and Pikkupstix plays the wiki"
                + " transcript while Trade keeps its native shop, and the Druid's donator gate is gone; 4: Duke"
                + " Horacio's current menu, Hans's line and five-option menu, a Lumbridge Man's Random Interactions"
                + " (Lumbridge) pool and the Non-Lumbridge pool; 5: 'What are you selling?' opens the Lumbridge"
                + " General Store, Karim sells one kebab for one coin (backpack or pouch) and refuses with the wiki's"
                + " branches for no coin / no space, atomically when the coin vanishes mid-conversation.");
        System.out.println("LIMIT: verifies server state and the encrypted transport, not the client's rendering.");
    }

    private static void run() throws Exception {
        require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh disposable JVM required");
        com.rs.utils.data.parsers.misc.ShopsDataParser.init();
        Native950ProductionThirdPassAcceptance.Fixture f = null;
        try {
            f = create();
            if (section(1)) containment(f);
            if (section(6)) syntheticContainment(f);
            if (section(2)) clerks(f);
            if (section(3)) denyList(f);
            if (section(4)) content(f);
            if (section(5)) actions(f);
        } finally {
            for (NPC npc : new ArrayList<NPC>(spawned)) try { despawn(npc); } catch (RuntimeException ignored) { }
            try { if (f != null) close(f); } catch (RuntimeException ignored) { }
        }
        require(World.getPlayers().isEmpty(), "The disposable character was not released");
    }

    // ------------------------------------------------------------------ 1. the disconnect

    /**
     * A distant Exchange / History click on a placed clerk, then a synthetic failing RouteEvent: each
     * must be refused for that one action while the session (channel, player, later inputs) survives.
     */
    private static void containment(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        NPC clerk = spawnData(f, CLERK, 5);
        require("Exchange".equals(clerk.getNative950MenuOption(1)) && "Talk to".equals(clerk.getNative950MenuOption(3))
                && "History".equals(clerk.getNative950MenuOption(4)) && "Favourites".equals(clerk.getNative950MenuOption(5)),
                "Clerk " + CLERK + " menu drifted");
        require(!p.withinDistance(clerk, 2), "The clerk must start out of reach, so the click installs a deferred walk");
        for (int slot : new int[] { 1, 4 }) {
            approachAndClick(f, clerk, slot);
            Throwable escaped = null;
            for (int i = 0; i < 25 && escaped == null; i++) escaped = tickCatching(f);
            require(escaped == null, "Slot " + slot + " on a distant clerk escaped the tick (Native950World.phase would close"
                    + " the session): " + escaped);
            require(f.channel.isActive() && f.transport.terminalFailure() == null && World.getPlayers().contains(p),
                    "The session did not survive slot " + slot);
            require(p.getRouteEvent() == null, "Slot " + slot + " left a RouteEvent behind");
            closeAll(f);
        }
        despawn(clerk);
        tick(f);
    }

    /**
     * Section 6, the containment itself, independent of any claimant: a legacy RouteEvent whose body
     * throws is refused for that one action; the event is cleared; the next input still works.
     */
    private static void syntheticContainment(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        NPC target = spawnData(f, CLERK, 5);
        NPC clerk = target;
        WorldTile from = reachableFrom(target);
        move(f, from.getX(), from.getY(), from.getPlane());
        long failuresBefore = f.input.snapshot().handlerFailures;
        p.setRouteEvent(new RouteEvent(target, () -> { throw new NullPointerException("synthetic legacy RouteEvent failure"); }));
        int count = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(),
                1, new com.rs.game.route.strategy.EntityStrategy(target), false);
        require(count > 0, "The synthetic RouteEvent needs a walk first");
        int[] xs = com.rs.game.route.RouteFinder.getLastPathBufferX(), ys = com.rs.game.route.RouteFinder.getLastPathBufferY();
        for (int step = count - 1; step >= 0; step--) if (!p.addWalkSteps(xs[step], ys[step], 25, true)) break;
        Throwable escaped = null;
        messages.clear();
        for (int i = 0; i < 12 && escaped == null && p.getRouteEvent() != null; i++) escaped = tickCatching(f);
        require(escaped == null, "A throwing RouteEvent escaped the tick: " + escaped);
        require(p.getRouteEvent() == null, "The failed RouteEvent was not cleared");
        require(f.input.snapshot().handlerFailures == failuresBefore + 1, "The failure was not counted as one handler failure");
        require(messaged("routeEvent handler failed"), "The refused action told the player nothing: " + messages);
        require(f.channel.isActive() && World.getPlayers().contains(p), "The session did not survive the synthetic failure");
        // the session still answers: a later Talk-to click on the same clerk starts its conversation
        approachAndClick(f, target, 3);
        for (int i = 0; i < 25 && dialogue(p) == null; i++) require(tickCatching(f) == null, "A later click escaped the tick");
        require(f.channel.isActive() && dialogue(p) != null, "The session did not answer a later input");
        closeAll(f);
        despawn(clerk);
        tick(f);
    }

    // ------------------------------------------------------------------ 2. the Grand Exchange clerks and Tutor

    /**
     * Every option of a placed clerk, clicked from five tiles away through the encrypted NPC opcodes:
     * Exchange opens the item-sets page, Talk to plays the wiki transcript, History and Favourites
     * answer - and none of them reaches the legacy chain (no handler failure is counted).
     */
    private static void clerks(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        long failures = f.input.snapshot().handlerFailures;

        NPC clerk = spawnData(f, CLERK, 5);
        for (int slot : new int[] { 1, 3, 4, 5 }) require(routerClaims(f, clerk, slot), "No native claimant for clerk slot " + slot);
        require(!routerClaims(f, clerk, 2), "The clerk's empty slot 2 must not be claimed");

        // Exchange: the walk, then the Sets page (Native950ItemSets), exactly as the 910-era clerk ids.
        approachAndClick(f, clerk, 1);
        int walked = 0;
        while (p.getInterfaceManager().getInterfaceParentId(1719) != (1448 << 16 | 3) && walked++ < 25) tick(f);
        require(p.getInterfaceManager().getInterfaceParentId(1719) == (1448 << 16 | 3),
                "A distant Exchange did not open the item-sets page after the walk");
        require(p.getRouteEvent() == null && dialogue(p) == null, "Exchange left a walk or a conversation behind");
        closeAll(f);

        // Talk to: the transcript, from its first line.
        Native950Transcripts.Conversation talk = Native950Transcripts.conversation(clerk);
        require(talk != null && !talk.node(0).lines.isEmpty(), "No transcript for the Grand Exchange clerk");
        long started = Native950Transcripts.started();
        approachAndClick(f, clerk, 3);
        walked = 0;
        while (dialogue(p) == null && walked++ < 25) tick(f);
        require(dialogue(p) != null && Native950Transcripts.started() == started + 1, "Talk to did not start the clerk's transcript");
        require(dialogue(p).view().conversation == talk, "Talk to played another conversation");
        Native950Transcripts.Line first = talk.node(0).lines.get(0);
        require(first.speaker.equals(Native950Transcripts.PLAYER) && text("1191:10").equals("Hi there."),
                "The clerk's transcript opens with the wiki's 'Hi there.': " + texts);
        respond(f, 1191, 15);
        // The wiki writes the clerk as "Clerk:"; that is the clerk's own line, with its own head and title.
        String sir = p.getAppearence().isMale() ? "sir" : "madam";
        require(page(p) == 1184 && text("1184:4").equals("Grand Exchange clerk")
                && text("1184:10").equals("Good day to you, " + sir + ". How can I help?"), "The clerk's greeting: " + texts);
        respond(f, 1184, 15);
        require(page(p) == 1188 && text("script5589:0").equals("5") && label(0).equals("I want to access the Grand Exchange please.")
                && label(3).equals("Can you help me with item sets?") && label(4).equals("I'm fine, actually."),
                "The clerk's five wiki options (written as player lines over the clerk's replies): " + texts);
        respond(f, 1188, 8 + 5 * 4);
        require(page(p) == 1191 && text("1191:10").equals("I'm fine, actually."), "The chosen option's line: " + texts);
        respond(f, 1191, 15);
        require(page(p) == 1184 && text("1184:10").equals("If you say so, " + sir + "."), "The clerk's answer: " + texts);
        closeAll(f);

        // History and Favourites: an honest answer, no screen, no conversation.
        approachAndClick(f, clerk, 4);
        for (int i = 0; i < 25 && !messaged("offer history"); i++) tick(f);
        require(messaged("no offer history"), "History gave no answer: " + messages);
        require(dialogue(p) == null && !p.getInterfaceManager().containsScreenInter(), "History opened something");
        approachAndClick(f, clerk, 5);
        for (int i = 0; i < 25 && !messaged("favourite"); i++) tick(f);
        require(messaged("no favourite items"), "Favourites gave no answer: " + messages);
        closeAll(f);
        despawn(clerk);
        tick(f);

        // The Prifddinas and Menaphos clerks (overlay identities) and a 910-era Varrock clerk id.
        NPC prif = spawnDiagnostic(f, 19911, 1);
        publish(f);
        click(f, prif.getIndex(), 4);
        for (int i = 0; i < 4 && !messaged("offer history"); i++) tick(f);
        require(messaged("no offer history"), "Prifddinas clerk History gave no answer");
        despawn(prif);
        tick(f);
        NPC old = spawnDiagnostic(f, 2240, 5);
        require(routerClaims(f, old, 1) && routerClaims(f, old, 4), "Clerk 2240 Exchange/History unclaimed");
        // Talk to on a 910-era id plays the same transcript (it used to open the sets page).
        long startedOld = Native950Transcripts.started();
        approachAndClick(f, old, 3);
        for (int i = 0; i < 25 && dialogue(p) == null; i++) tick(f);
        require(dialogue(p) != null && Native950Transcripts.started() == startedOld + 1
                && p.getInterfaceManager().getInterfaceParentId(1719) != (1448 << 16 | 3),
                "Clerk 2240 Talk to did not play the transcript");
        closeAll(f);
        approachAndClick(f, old, 4);
        for (int i = 0; i < 25 && !messaged("offer history"); i++) tick(f);
        require(messaged("no offer history"), "910-era clerk 2240 History gave no answer");
        despawn(old);
        tick(f);

        // The Tutor: Talk to plays Transcript:Grand Exchange Tutor.
        NPC tutor = spawnData(f, TUTOR, 5);
        require(routerClaims(f, tutor, 1), "The Tutor's Talk to is unclaimed");
        started = Native950Transcripts.started();
        approachAndClick(f, tutor, 1);
        walked = 0;
        while (dialogue(p) == null && walked++ < 25) tick(f);
        require(dialogue(p) != null && Native950Transcripts.started() == started + 1
                        && dialogue(p).view().conversation == Native950Transcripts.conversation("Grand Exchange Tutor"),
                "The Tutor did not play its transcript");
        require(text("1191:10").equals("Can you teach me about the grand exchange?"), "Tutor opening: " + texts);
        closeAll(f);
        despawn(tutor);
        tick(f);
        require(f.input.snapshot().handlerFailures == failures, "A clerk or Tutor click still reached a failing legacy handler");
        require(((Number) reflect("Native950DialogueClaims", "pinnedCount")).intValue() == claimIds().size(),
                "Every claimed identity must be pinned: " + reflect("Native950DialogueClaims", "pinnedCount") + "/" + claimIds().size());
        for (int id : new int[] { CLERK, 24854, 19911, 24539, TUTOR, 549, 2253, 17170 })
            require(claimIds().contains(id), "Claim set lost " + id);
    }

    // ------------------------------------------------------------------ 3. the legacy Talk-to deny-list

    /**
     * Talk to on a deny-listed NPC plays its wiki transcript instead of the 910 / private-server
     * branch, and the NPC's real service keeps its native owner.
     */
    private static void denyList(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        int[][] talkers = { { 549, 1 }, { 550, 1 }, { 546, 1 }, { 548, 1 }, { 5913, 1 }, { 557, 1 }, { 537, 1 },
                { 2824, 3 }, { 2253, 1 }, { 6988, 1 } };
        for (int[] row : talkers) {
            NPC npc = spawnData(f, row[0], 1);
            require(Native950Transcripts.talkSlot(npc) == row[1], npc.getName() + " Talk slot drifted");
            require(routerClaims(f, npc, row[1]), npc.getName() + " Talk to is not claimed natively");
            require(Native950Transcripts.has(npc), npc.getName() + " has no transcript to play");
            long started = Native950Transcripts.started();
            publish(f);
            click(f, npc.getIndex(), row[1]);
            for (int i = 0; i < 4 && dialogue(p) == null; i++) tick(f);
            require(dialogue(p) != null && Native950Transcripts.started() == started + 1,
                    npc.getName() + " Talk to did not play the transcript; dialogue is "
                            + (p.getDialogueManager().getDialogue() == null ? "none" : p.getDialogueManager().getDialogue().getClass().getSimpleName()));
            closeAll(f);
            despawn(npc);
            tick(f);
        }
        // A real service keeps its owner: Horvik's Trade opens his native shop, not a conversation.
        NPC horvik = spawnData(f, 549, 1);
        require(Native950Shops.handles(horvik, 3) && !Boolean.TRUE.equals(reflect("Native950DialogueClaims", "handles", horvik, 3)),
                "Horvik's Trade owner changed");
        publish(f);
        click(f, horvik.getIndex(), 3);
        for (int i = 0; i < 6 && Native950ShopUi.viewing(p) == null; i++) tick(f);
        require(Native950ShopUi.viewing(p) != null && dialogue(p) == null, "Horvik's Trade did not open his native shop");
        closeAll(f);
        despawn(horvik);
        tick(f);
        // The Druid's donator gate: no Transcript: page exists, so the claim says so instead.
        NPC druid = spawnData(f, 17170, 1);
        publish(f);
        click(f, druid.getIndex(), 1);
        for (int i = 0; i < 3 && messages.isEmpty(); i++) tick(f);
        require(!messaged("donator") && messaged("has no conversation yet"), "The Druid still answers with the legacy gate: " + messages);
        closeAll(f);
        despawn(druid);
        tick(f);
    }

    // ------------------------------------------------------------------ 4. the conversations a new player meets first

    /**
     * The Duke's current menu, Hans's plain-bullet menu, and the Lumbridge men and women's random
     * pools, each clicked through the encrypted Talk-to opcode and read back from the frames.
     */
    private static void content(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        // Duke Horacio (spawns.json 741): "Have you any quests for me?" -> "No, all is well."
        NPC duke = spawnData(f, 741, 1);
        talkTo(f, duke, 1);
        require(page(p) == 1184 && text("1184:10").equals("Greetings. Welcome to my castle."), "Duke opening: " + texts);
        respond(f, 1184, 15);
        require(page(p) == 1188 && text("script5589:0").equals("2") && label(0).equals("Have you any quests for me?")
                && label(1).equals("Where can I find money?"), "Duke's current menu on the wire: " + texts);
        respond(f, 1188, 8);
        require(page(p) == 1184 && text("1184:10").equals("No, all is well."), "Duke's quest answer: " + texts);
        respond(f, 1184, 15);
        require(dialogue(p) == null, "The Duke's branch did not end");
        despawn(duke);
        tick(f);

        // Hans (spawns.json id 0, which the validity table refuses: the unported-id route).
        NPC hans = spawnDiagnostic(f, 0, 1);
        talkTo(f, hans, 1);
        // Round 7 (dialogfix): the opening's one option ("Talk about something else.") is no longer a
        // one-row menu the client cannot draw; the conversation goes straight on to Hans's line, and
        // the menu after it carries the wiki's fifth option (the castle question's current answer).
        require(page(p) == 1184 && text("1184:10").equals("Hello. What are you doing here?"), "Hans's line: " + texts);
        respond(f, 1184, 15);
        require(page(p) == 1188 && text("script5589:0").equals("5")
                && label(0).equals("I'm looking for whoever is in charge of this place.")
                && label(1).equals("I have come to kill everyone in this castle!")
                && label(2).equals("I don't know. I'm lost. Where am I?")
                && label(3).equals("I wondered what happened to the castle?")
                && label(4).equals("Have you been here as long as me?"), "Hans's five-option menu: " + texts);
        respond(f, 1188, 8);
        require(page(p) == 1184 && text("1184:10").equals("Who, the Duke? He's in his study, on the first floor."), "Hans's answer: " + texts);
        respond(f, 1184, 15);
        require(dialogue(p) == null, "Hans's branch did not end");
        despawn(hans);
        tick(f);

        // Lumbridge Man 7873 (spawns.json, inside the Lumbridge overlay): its identity plays the wiki's
        // "Random Interactions (Lumbridge)" pool; a Man placed everywhere (id 1) plays "(Non-Lumbridge)".
        java.util.Set<String> lumbridgePool = new java.util.HashSet<String>();
        Native950Transcripts.Conversation lumbridgeMan = Native950Transcripts.conversation("id:7873");
        require(lumbridgeMan != null, "Man 7873 (Lumbridge) has no identity conversation of its own");
        for (Native950Transcripts.Line line : lumbridgeMan.node(0).lines) lumbridgePool.add(line.text);
        require(lumbridgePool.contains("Welcome to Lumbridge.") && lumbridgePool.size() >= 10, "Lumbridge pool: " + lumbridgePool);
        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (int round = 0; round < 6; round++) {
            NPC man = spawnData(f, 7873, 1);
            talkTo(f, man, 1);
            require(page(p) == 1184 && text("1184:4").equals("Man"), "A Lumbridge Man did not answer: " + texts);
            String line = text("1184:10");
            require(lumbridgePool.contains(line) && !line.contains("THING"), "A Lumbridge Man said '" + line + "'");
            seen.add(line);
            respond(f, 1184, 15);
            require(dialogue(p) == null, "A Lumbridge Man's one line did not end");
            despawn(man);
            tick(f);
        }
        NPC other = spawnData(f, 1, 1);
        talkTo(f, other, 1);
        require(page(p) == 1191 && text("1191:10").equals("Hello, how's it going?"), "The Non-Lumbridge pool opens with the greeting: " + texts);
        respond(f, 1191, 15);
        require(page(p) == 1184 && !text("1184:10").contains("THING"), "The Non-Lumbridge Man: " + texts);
        closeAll(f);
        despawn(other);
        tick(f);
        System.out.println("[r6-dialogue] Lumbridge Man lines drawn over six conversations: " + seen);
    }

    // ------------------------------------------------------------------ 5. {{Tact}} actions

    /**
     * "Yes please. What are you selling?" opens the Lumbridge General Store; Karim's "Yes please."
     * sells one kebab for one coin from the backpack or the pouch, and refuses with the wiki's own
     * branches when the player has no coin or no space - atomically, exactly once per choice.
     */
    private static void actions(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        NPC shopkeeper = spawnData(f, 520, 1);
        require(Native950Shops.shopId(520) == 2100, "Shopkeeper 520 must be routed to the Lumbridge General Store (2100)");
        talkTo(f, shopkeeper, 1);
        require(page(p) == 1184 && text("1184:10").equals("Can I help you at all?"), "Shopkeeper opening: " + texts);
        respond(f, 1184, 15);
        require(page(p) == 1188 && label(0).equals("Yes please. What are you selling?"), "Shopkeeper menu: " + texts);
        respond(f, 1188, 8);
        for (int i = 0; i < 3 && Native950ShopUi.viewing(p) == null; i++) tick(f);
        require(dialogue(p) == null && Native950ShopUi.viewing(p) != null,
                "'What are you selling?' did not open the store in place of the conversation");
        closeAll(f);
        despawn(shopkeeper);
        tick(f);

        NPC karim = spawnDiagnostic(f, 543, 1);
        clearBackpack(f);
        p.setMoneyPouchValue(0);
        // 1. five coins in the backpack: one is spent, one kebab arrives.
        p.getInventory().addItem(995, 5);
        long bought = performed();
        buyKebab(f, karim);
        require(page(p) == 1186 && text("1186:3").equals("You buy a kebab."), "The purchase narration: " + texts);
        require(p.getInventory().getAmountOf(995) == 4 && p.getInventory().getAmountOf(1971) == 1
                && performed() == bought + 1, "One coin for one kebab");
        respond(f, 1186, 8);
        require(dialogue(p) == null, "The purchase branch did not end");
        // 2. the coin from the money pouch only.
        clearBackpack(f);
        p.setMoneyPouchValue(3);
        buyKebab(f, karim);
        require(p.getMoneyPouchValue() == 2 && p.getInventory().getAmountOf(1971) == 1 && p.getInventory().getAmountOf(995) == 0,
                "A pouch coin buys the kebab: pouch " + p.getMoneyPouchValue());
        closeAll(f);
        // 3. no coins anywhere: the wiki's "Oops, I forgot to bring any money with me." and nothing moves.
        clearBackpack(f);
        p.setMoneyPouchValue(0);
        talkTo(f, karim, 1);
        respond(f, 1184, 15);
        respond(f, 1188, 8 + 5);
        respond(f, 1191, 15);
        require(page(p) == 1191 && text("1191:10").equals("Oops, I forgot to bring any money with me."), "Karim without coins: " + texts);
        closeAll(f);
        require(p.getInventory().getAmountOf(1971) == 0, "A kebab without a coin");
        // 4. a full backpack: "I don't have enough room, sorry." and the pouch is untouched.
        clearBackpack(f);
        for (int slot = 0; slot < 28; slot++) p.getInventory().items.set(slot, new com.rs.game.item.Item(1511, 1));
        p.getInventory().refresh();
        p.setMoneyPouchValue(10);
        talkTo(f, karim, 1);
        respond(f, 1184, 15);
        respond(f, 1188, 8 + 5);
        respond(f, 1191, 15);
        require(page(p) == 1191 && text("1191:10").equals("I don't have enough room, sorry."), "Karim with a full backpack: " + texts);
        closeAll(f);
        require(p.getMoneyPouchValue() == 10 && p.getInventory().getAmountOf(1971) == 0, "A full backpack spent a coin");
        // 5. the coin leaves between the start and the choice: the resolved branch is the paying one,
        //    but the purchase itself refuses atomically and ends the conversation.
        clearBackpack(f);
        p.setMoneyPouchValue(0);
        p.getInventory().addItem(995, 1);
        bought = performed();
        talkTo(f, karim, 1);
        respond(f, 1184, 15);
        p.getInventory().deleteItem(995, 1);
        respond(f, 1188, 8 + 5);
        respond(f, 1191, 15);
        require(dialogue(p) == null && messaged("enough coins") && p.getInventory().getAmountOf(1971) == 0
                && performed() == bought, "A purchase whose coin vanished went through: " + messages);
        closeAll(f);
        clearBackpack(f);
        despawn(karim);
        tick(f);
    }

    private static void buyKebab(Native950ProductionThirdPassAcceptance.Fixture f, NPC karim) {
        talkTo(f, karim, 1);
        require(page(f.player) == 1184 && text("1184:10").equals("Would you like to buy a nice kebab? Only one gold."), "Karim: " + texts);
        respond(f, 1184, 15);
        require(page(f.player) == 1188 && label(1).equals("Yes please."), "Karim's menu: " + texts);
        respond(f, 1188, 8 + 5);
        require(page(f.player) == 1191 && text("1191:10").equals("Yes please."), "Player's 'Yes please.': " + texts);
        respond(f, 1191, 15);
    }

    private static void clearBackpack(Native950ProductionThirdPassAcceptance.Fixture f) {
        for (int slot = 0; slot < 28; slot++) f.player.getInventory().items.set(slot, null);
        f.player.getInventory().refresh();
        tick(f);
    }

    /** Stands beside the NPC, publishes it, clicks Talk-to and lets the approach finish. */
    private static void talkTo(Native950ProductionThirdPassAcceptance.Fixture f, NPC npc, int slot) {
        closeAll(f);
        publish(f);
        click(f, npc.getIndex(), slot);
        for (int i = 0; i < 6 && dialogue(f.player) == null; i++) tick(f);
        require(dialogue(f.player) != null, npc.getName() + " did not start a conversation");
    }

    // ------------------------------------------------------------------ helpers

    /*
     * The round-6 APIs are reached by reflection so this SAME program compiles and runs on the
     * 029136b baseline, where each section fails for the defect it covers (see the report).
     */
    static Object reflect(String type, String method, Object... args) {
        try {
            Class<?> owner = Class.forName("com.rs.game.player.client." + type);
            for (java.lang.reflect.Method m : owner.getDeclaredMethods())
                if (m.getName().equals(method) && m.getParameterTypes().length == args.length) {
                    m.setAccessible(true);
                    return m.invoke(null, args);
                }
            throw new AssertionError(type + "." + method + " is missing (the round-6 change is absent)");
        } catch (ClassNotFoundException absent) {
            throw new AssertionError(type + " is missing (the round-6 change is absent)");
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError(failure);
        }
    }

    @SuppressWarnings("unchecked")
    private static java.util.Set<Integer> claimIds() { return (java.util.Set<Integer>) reflect("Native950DialogueClaims", "ids"); }

    private static long performed() { return ((Number) reflect("Native950Transcripts", "performed")).longValue(); }

    private static boolean section(int number) {
        String only = System.getProperty("dialogue.sections", "");
        if (only.isEmpty()) return true;
        for (String part : only.split(",")) if (part.trim().equals(String.valueOf(number))) return true;
        return false;
    }

    /** Stands five tiles east of the NPC, publishes it and sends the encrypted click. */
    private static void approachAndClick(Native950ProductionThirdPassAcceptance.Fixture f, NPC npc, int slot) {
        closeAll(f);
        WorldTile from = reachableFrom(npc);
        move(f, from.getX(), from.getY(), from.getPlane());
        require(!f.player.withinDistance(npc, 2), "The approach test must start out of reach");
        publish(f);
        click(f, npc.getIndex(), slot);
    }

    /** A free tile four to seven tiles from the NPC with a real walking route to it. */
    private static WorldTile reachableFrom(NPC npc) {
        WorldTile from = null;
        for (int radius = 4; radius <= 7 && from == null; radius++)
            for (int dx = -radius; dx <= radius && from == null; dx++)
                for (int dy = -radius; dy <= radius && from == null; dy++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
                    int x = npc.getX() + dx, y = npc.getY() + dy;
                    if (!World.isFloorFree(npc.getPlane(), x, y, 1)) continue;
                    int route = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, x, y,
                            npc.getPlane(), 1, new com.rs.game.route.strategy.EntityStrategy(npc), false);
                    if (route > 0 && !com.rs.game.route.RouteFinder.lastIsAlternative()) from = new WorldTile(x, y, npc.getPlane());
                }
        require(from != null, "No reachable tile four to seven tiles from " + npc.getName());
        return from;
    }

    /** Proves the shared router's claimant chain, not just one class, answers for the NPC. */
    private static boolean routerClaims(Native950ProductionThirdPassAcceptance.Fixture f, NPC npc, int slot) {
        try {
            java.lang.reflect.Method m = Native950Interactions.class.getDeclaredMethod("npcSkill", NPC.class, int.class);
            m.setAccessible(true);
            return Boolean.TRUE.equals(m.invoke(f.input, npc, slot));
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }

    private static Native950TranscriptD dialogue(Player p) {
        return p.getDialogueManager().getDialogue() instanceof Native950TranscriptD
                ? (Native950TranscriptD) p.getDialogueManager().getDialogue() : null;
    }

    private static int page(Player p) { return p.getNative950Dialogues().interfaceId(); }

    private static void closeAll(Native950ProductionThirdPassAcceptance.Fixture f) {
        f.input.walking();
        f.player.getDialogueManager().finishDialogue();
        f.player.closeInterfaces();
        tick(f);
    }

    /** The last IF_SETTEXT for {@code interface:component} in the frames captured since the last input. */
    private static String text(String key) {
        String found = null;
        for (String entry : texts) if (entry.startsWith(key + "=")) found = entry.substring(key.length() + 1);
        if (found == null) return "";
        return found.startsWith("<p=") && found.indexOf('>') > 0 ? found.substring(found.indexOf('>') + 1) : found;
    }

    private static String label(int index) { return text("script5589:" + (index + 2)); }

    private static boolean messaged(String part) {
        for (String m : messages) if (m.contains(part)) return true;
        return false;
    }

    private static void click(Native950ProductionThirdPassAcceptance.Fixture f, int index, int slot) {
        texts.clear(); messages.clear();
        ByteBuf b = Unpooled.buffer(4);
        b.writeByte((CLICK_OPCODES[slot - 1] + f.clientCipher.getAsInt()) & 255);
        b.writeByte(0); b.writeByte(index >>> 8); b.writeByte(index + 128);
        f.send(b); inputs++;
        capture(f);
    }

    private static void respond(Native950ProductionThirdPassAcceptance.Fixture f, int face, int component) {
        texts.clear(); messages.clear();
        f.response(face, component); inputs++;
        capture(f);
    }

    private static void tick(Native950ProductionThirdPassAcceptance.Fixture f) {
        Throwable escaped = tickCatching(f);
        if (escaped != null) throw new AssertionError("The tick failed: " + escaped, escaped);
    }

    /**
     * One engine tick in {@code Native950Session.tickMove} order; returns what escaped it, which is
     * what {@code Native950World.phase} would answer by closing the session.
     */
    private static Throwable tickCatching(Native950ProductionThirdPassAcceptance.Fixture f) {
        try {
            f.input.beginTick(); f.player.processEntity(); f.player.processEntityUpdate(); f.input.afterMovement();
        } catch (Throwable escaped) {
            return escaped;
        } finally {
            f.channel.write(Native950Packets.tickEnd());
            capture(f);
            f.player.resetMasks();
        }
        return null;
    }

    /** Decodes every outbound frame, keeping IF_SETTEXT text, 5589 arguments, game messages and closes. */
    private static void capture(Native950ProductionThirdPassAcceptance.Fixture f) {
        f.channel.flush(); f.channel.runPendingTasks();
        Object message;
        while ((message = f.channel.readOutbound()) != null) try {
            require(message instanceof ByteBuf, "Transport emitted non-bytes");
            ByteBuf bytes = (ByteBuf) message;
            while (bytes.isReadable()) {
                int opcode = (bytes.readUnsignedByte() - f.cipher.getAsInt()) & 255;
                if (opcode >= 128) opcode = ((opcode - 128) << 8) | ((bytes.readUnsignedByte() - f.cipher.getAsInt()) & 255);
                ServerPacket kind = null;
                for (ServerPacket row : ServerPacket.values()) if (row.opcode() == opcode) { kind = row; break; }
                require(kind != null, "Unrecognised 950 opcode " + opcode);
                int length = kind.size();
                if (length == -1) length = bytes.readUnsignedByte(); else if (length == -2) length = bytes.readUnsignedShort();
                require(length >= 0 && length <= bytes.readableBytes(), "Bad 950 frame length " + kind);
                int at = bytes.readerIndex();
                if (kind == ServerPacket.IF_SETTEXT && length >= 5) {
                    int hash = bytes.getInt(at);
                    texts.add((hash >>> 16) + ":" + (hash & 0xffff) + "=" + string(bytes, at + 4, at + length));
                } else if (kind == ServerPacket.RUNCLIENTSCRIPT) {
                    script(bytes, at, length);
                } else if (kind == ServerPacket.MESSAGE_GAME && length >= 7) {
                    int type = bytes.getUnsignedByte(at);
                    int start = at + (type < 128 ? 1 : 2) + 4 + 1;
                    messages.add(string(bytes, start, at + length));
                } else if (kind == ServerPacket.IF_CLOSESUB) texts.add("#" + kind.name());
                else if (kind == ServerPacket.IF_OPENSUB) texts.add("#" + kind.name());
                bytes.skipBytes(length);
                frames++;
            }
        } finally { ReferenceCountUtil.release(message); }
        f.channel.checkException();
        require(f.channel.isActive() && f.transport.terminalFailure() == null, "Transport failed: " + f.transport.terminalFailure());
    }

    private static String string(ByteBuf bytes, int from, int to) {
        int end = from;
        while (end < to && bytes.getByte(end) != 0) end++;
        byte[] raw = new byte[end - from];
        bytes.getBytes(from, raw);
        return new String(raw, java.nio.charset.Charset.forName("windows-1252"));
    }

    /** RUNCLIENTSCRIPT: type string, arguments in reverse order, then the script id. */
    private static void script(ByteBuf bytes, int at, int length) {
        int end = at + length, cursor = at;
        StringBuilder types = new StringBuilder();
        while (cursor < end) {
            int type = bytes.getUnsignedByte(cursor++);
            if (type == 0) break;
            types.append((char) type);
        }
        String[] values = new String[types.length()];
        for (int index = types.length() - 1; index >= 0; index--) {
            if (types.charAt(index) == 's') {
                int stop = cursor;
                while (stop < end && bytes.getByte(stop) != 0) stop++;
                values[index] = string(bytes, cursor, stop);
                cursor = stop + 1;
            } else {
                values[index] = Integer.toString(bytes.getInt(cursor));
                cursor += 4;
            }
        }
        if (cursor + 4 > end) return;
        int id = bytes.getInt(cursor);
        for (int index = 0; index < values.length; index++) texts.add("script" + id + ":" + index + "=" + values[index]);
    }

    private static Native950ProductionThirdPassAcceptance.Fixture create() throws Exception {
        Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture();
        view = new Native950NpcView(null, null);
        Field field = Native950Interactions.class.getDeclaredField("npcView");
        field.setAccessible(true);
        field.set(f.input, view);
        move(f, 3217, 3258, 0);
        return f;
    }

    private static void close(Native950ProductionThirdPassAcceptance.Fixture f) {
        if (view != null) { view.close(); view = null; }
        f.close();
    }

    private static void publish(Native950ProductionThirdPassAcceptance.Fixture f) {
        view.synchronize(f.player, f.channel, 15, true);
        capture(f);
    }

    private static void move(Native950ProductionThirdPassAcceptance.Fixture f, int x, int y, int plane) {
        f.input.walking(); f.player.resetWalkSteps(); f.player.unlock(); f.player.setNextWorldTile(null);
        f.player.setLocation(new WorldTile(x, y, plane)); World.updateEntityRegion(f.player);
        f.player.loadMapRegions(); f.player.setClientHasLoadedMapRegion(); f.player.resetMasks();
        tick(f); tick(f);
        publish(f);
    }

    /** A free, reachable tile {@code distance} tiles east of the character (the placement a click walks to). */
    private static WorldTile freeTile(Player p, int distance) {
        for (int radius = distance; radius <= distance + 3; radius++)
            for (int dx = -radius; dx <= radius; dx++)
                for (int dy = -radius; dy <= radius; dy++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
                    WorldTile at = new WorldTile(p.getX() + dx, p.getY() + dy, p.getPlane());
                    if (!World.isFloorFree(at.getPlane(), at.getX(), at.getY(), 1) || !World.canMoveNPC(at, 1)) continue;
                    int route = com.rs.game.route.RouteFinder.findRoute(com.rs.game.route.RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(),
                            p.getPlane(), 1, new com.rs.game.route.strategy.FixedTileStrategy(at.getX(), at.getY()), false);
                    if (route >= 0 && !com.rs.game.route.RouteFinder.lastIsAlternative()) return at;
                }
        throw new AssertionError("No free reachable tile " + distance + " from the character");
    }

    /** A spawns.json-style NPC: the ordinary native entity the data channel creates. */
    private static NPC spawnData(Native950ProductionThirdPassAcceptance.Fixture f, int id, int distance) {
        NPC npc = NPC.createNative950(id, freeTile(f.player, distance), 1);
        World.addNative950Npc(npc); World.updateEntityRegion(npc);
        spawned.add(npc);
        tick(f);
        return npc;
    }

    /** A city-overlay / modern-area NPC: the diagnostic entity the authored channel creates. */
    private static NPC spawnDiagnostic(Native950ProductionThirdPassAcceptance.Fixture f, int id, int distance) {
        NPC npc = NPC.createNative950Diagnostic(id, freeTile(f.player, distance));
        Native950World.getInstance().addAuthoredNpc(npc, null, 0);
        spawned.add(npc);
        tick(f);
        return npc;
    }

    private static void despawn(NPC npc) {
        spawned.remove(npc);
        Native950World.getInstance().removeAuthoredNpc(npc);
        if (World.containsNPC(npc)) World.removeNative950Npc(npc);
    }

    static void require(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
        checks++;
    }
}
