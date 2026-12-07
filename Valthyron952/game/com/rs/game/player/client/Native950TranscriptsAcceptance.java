package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.controllers.Controller;
import com.rs.game.player.dialogue.impl.Native950TranscriptD;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.utils.data.parsers.misc.ShopsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.util.ReferenceCountUtil;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * TOP50 #6: the wiki-transcript Talk-to fallback, driven through real encrypted NPC clicks and
 * Continue / option frames on the paired 950 cache, with the emitted chatbox text decoded from the
 * IF_SETTEXT frames the transport actually wrote.
 *
 * <p>Proves: the legacy-tail route (Duke Horacio from spawns.json, Doric as a city-overlay
 * diagnostic NPC, Monk of Entrana with Talk to in slot 3 behind an empty slot), the unported-id
 * route (Dr Harlow, whose id the validity table refuses), the identity-keyed route (Bartender 732,
 * one of eighteen ids the cache all calls "Bartender"), the exact lines in order, branching,
 * ending cleanly, forged / cross-modal / stale Continue refusals, walking away, NPC replacement,
 * logout and re-login, a controller veto on both routes, walking approach before the conversation,
 * exactly one start per click, that the Cook's own dialogue and Bob's shop are untouched, that a
 * registry-named NPC (Doric, standing in for the bootstrap scan) still talks, and that a legacy
 * claimant which opens a screen without returning (Hazelmere's shop) keeps its click.</p>
 *
 * <p>Round 2 also proves, from the wire rather than from server state: the option page's LABELS,
 * decoded out of the RUNCLIENTSCRIPT 5589 body the transport wrote ({@link #script}); conditional
 * variants, with the coins read from the real backpack and the quest state from
 * {@link Native950QuestRegistry}, including a quest-starting option that is on the wire before the
 * quest and gone after it; an opening whose every alternative is refused opening no page at all;
 * and a third-party speaker rendered with her own NPC head when the shipped speaker table resolves
 * her, and with the plain message box when it does not.</p>
 *
 * <p>No account is loaded or written and no listener is opened; the cache is the read-only flat store.</p>
 */
public final class Native950TranscriptsAcceptance {
    private static final int DUKE = 741, DORIC = 284, HARLOW = 756, MONK = 657, COOK = 278, BOB = 519, HAZELMERE = 669;
    /** The Dancing Donkey Inn's bartender: one of the eighteen ids the 950 cache calls "Bartender". */
    private static final int BARTENDER = 732;
    /** A third-party speaker the shipped speaker table resolves to her own placed identity. */
    private static final int ANJA = 2684;
    /** Quest catalogue key 1; this program only READS its state, it never starts a quest. */
    private static final int COOKS_ASSISTANT = 1;

    /**
     * Stands in for what {@code Scanner.scan} does at bootstrap: it registers every Dialogue
     * subclass by simple class name, so a 950 NPC whose name is also a class name (Man, Musician,
     * Daffyd, ...) looks "hand-built" to {@code DialogueHandler} whether or not anything starts
     * that class for it. Registered here under Doric's name to prove the registry never mutes him.
     */
    public static final class Doric extends com.rs.game.player.dialogue.Dialogue {
        @Override public void start() { end(); }
        @Override public void run(int interfaceId, int componentId) { end(); }
        @Override public void finish() { }
    }
    private static final int[] CLICK_OPCODES = { 60, 92, 27, 107, 13 };
    private static int checks, inputs, frames;
    private static final List<String> texts = new ArrayList<String>();
    private static final List<NPC> spawned = new ArrayList<NPC>();
    private static Native950NpcView view;

    private Native950TranscriptsAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950TranscriptsAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification is required");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Transcripts.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        System.out.println("PASS: NPC transcript fallback - " + checks + " checks over " + inputs
                + " encrypted inputs and " + frames + " decoded frames; legacy-tail route (ordinals 1 and 2),"
                + " unported-id route, identity-keyed route (Bartender 732), exact lines in order, branching,"
                + " option labels decoded out of RUNCLIENTSCRIPT 5589, conditional variants (coins from the real"
                + " backpack, coins from the real MONEY POUCH against a price the harvest read off the page,"
                + " quest state from Native950QuestRegistry) and a guarded option appearing and"
                + " disappearing, every guarded item id pinned and still named by the 950 cache,"
                + " a silent resolution opening nothing, a third speaker's own head, clean ending,"
                + " forged/cross-modal/stale Continue refusals, walking away, NPC replacement, logout, controller"
                + " veto, walking approach, one start per click, Cook dialogue and Bob's shop untouched, a"
                + " registry-named NPC (Doric) still talks, a non-returning legacy claimant (Hazelmere's shop)"
                + " keeps its click.");
        System.out.println("LIMIT: verifies server state and the encrypted transport, not the client's rendering."
                + " Option labels are now read back out of the 5589 body, but whether the client draws a"
                + " 250-character page without a scrollbar is still unproven.");
    }

    private static void run() throws Exception {
        require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh disposable JVM required");
        require(Native950Transcripts.pinnedCount() == 9, "Dialogue pin count changed");
        for (int id : new int[] { DUKE, DORIC, HARLOW, MONK, COOK, BOB, HAZELMERE, BARTENDER, ANJA })
            require(Native950Transcripts.pinnedNpc(id), "NPC " + id + " no longer hashes to its pin");
        require(!Native950Transcripts.pinnedNpc(999999), "An unpinned id must never verify");
        require(Native950Transcripts.npcCount() > 1800 && Native950Transcripts.branchingCount() > 650,
                "The shipped table shrank: " + Native950Transcripts.npcCount() + "/" + Native950Transcripts.branchingCount());
        require(Native950Transcripts.identityCount() > 150 && Native950Transcripts.guardedCount() > 250,
                "Identity-keyed or guarded conversations shrank: " + Native950Transcripts.identityCount()
                        + "/" + Native950Transcripts.guardedCount());
        require(Native950Transcripts.speakerCount() > 40 && Native950Transcripts.muteMapSize() > 150,
                "The speaker or mute-map resource shrank");
        // Every item a shipped carry/lack/equip/unequip guard names is declared with its cache name
        // and pinned by the SHA-256 of its raw 950 definition.
        require(Native950Transcripts.itemCount() > 0
                        && Native950Transcripts.itemCount() == Native950Transcripts.pinnedItemCount(),
                "The guarded item table and its pins disagree: " + Native950Transcripts.itemCount()
                        + "/" + Native950Transcripts.pinnedItemCount());
        for (int id : Native950Transcripts.itemIds()) {
            require(Native950Transcripts.pinnedItem(id), "Item " + id + " no longer hashes to its pin");
            require(Native950Transcripts.itemCacheName(id).equals(Native950Transcripts.itemCacheName950(id)),
                    "Item " + id + " is no longer '" + Native950Transcripts.itemCacheName(id) + "' in the 950 cache");
        }
        require(!Native950Transcripts.pinnedItem(999999), "An unpinned item must never verify");
        ShopsDataParser.init();

        Native950ProductionThirdPassAcceptance.Fixture f = null;
        try {
            f = create();
            Player p = f.player;
            Native950IdValidity validity = Native950IdValidity.get();

            // ------------------------------------------------------------ 1. the legacy-tail route
            NPC duke = spawnData(f, DUKE);
            require(validity.isSafe(Native950IdValidity.Kind.NPC, DUKE) && !duke.isNative950DiagnosticDefinition(),
                    "Duke Horacio must be a safe, non-diagnostic NPC for the legacy-tail route");
            require(Native950Transcripts.talkSlot(duke) == 1 && Native950ActionRouter.legacyNpcOption(duke, 1) == 1, "Duke Talk to is slot 1 / ordinal 1");
            require(!routerClaims(f, duke, 1), "An explicit claimant took the Duke; the fallback would never be reached");
            Native950Transcripts.Conversation dukeTalk = Native950Transcripts.conversation("Duke Horacio");
            // Round 6: Transcript:Duke_Horacio, section "In Lumbridge Castle" (the CURRENT one). Round 3
            // shipped - and this check pinned - its "Historical dialogue" child (the Battle of Lumbridge
            // menu: "What happened to the castle?", "[World Event] Discuss the castle"). The current
            // opening offers the dragonfire shield only after Dragon Slayer (a quest guard), then
            // "Have you any quests for me?" and "Where can I find money?"; "What can you tell me about
            // Uri?" is behind a You Are It condition this engine cannot evaluate and is not shipped.
            require(dukeTalk != null && dukeTalk.branching() && dukeTalk.node(0).options.size() == 3
                    && dukeTalk.node(0).options.get(0).guard != null
                    && dukeTalk.node(0).options.get(0).guard.condition.kind == Native950Transcripts.Condition.Kind.QUEST
                    && dukeTalk.node(0).options.get(1).label.equals("Have you any quests for me?")
                    && dukeTalk.node(0).options.get(2).label.equals("Where can I find money?"), "Duke transcript shape changed");
            Native950Transcripts.Page dukeOpening = dukeTalk.resolve(new Native950Transcripts.PlayerState(p)).node(0);
            require(dukeOpening.options.size() == 2 && dukeOpening.lines.get(0).text.equals("Greetings. Welcome to my castle."),
                    "A character without Dragon Slayer must see the two current options");

            long before = Native950Transcripts.started();
            talk(f, duke, 1);
            require(dialogue(p) != null && dialogue(p).node() == 0, "Encrypted Talk to did not open the transcript");
            require(Native950Transcripts.started() == before + 1, "One click must start exactly one conversation");
            require(page(p) == 1184, "The opening line is an NPC speech page");
            require(text("1184:4").equals("Duke Horacio"), "Wrong speaker title: " + texts);
            require(text("1184:10").equals(dukeTalk.node(0).lines.get(0).text), "Wrong opening line: " + texts);
            require(f.player.getDialogueManager().getDialogue() instanceof Native950TranscriptD, "Wrong dialogue class");

            // a Continue from another modal, a forged option, and an option before the option page: all refused
            respond(f, 1191, 15);
            require(dialogue(p) != null && page(p) == 1184 && texts.isEmpty(), "A player-page Continue advanced an NPC page");
            respond(f, 1188, 8);
            require(dialogue(p) != null && page(p) == 1184 && texts.isEmpty(), "An option click advanced a speech page");
            respond(f, 1186, 8);
            require(dialogue(p) != null && page(p) == 1184 && texts.isEmpty(), "A message-box Continue advanced a speech page");
            respond(f, 1184, 11);
            require(dialogue(p) != null && page(p) == 1184 && texts.isEmpty(), "A Continue on the wrong component advanced the page");

            // the real Continue reaches the option page; a forged third option is refused; option 2 branches
            respond(f, 1184, 15);
            require(page(p) == 1188 && dialogue(p).choosing(), "The opening did not reach its option page");
            // The labels are read back out of the RUNCLIENTSCRIPT 5589 the transport wrote, not
            // out of the dialogue's own state.
            require(text("script5589:0").equals("2"), "5589 option count: " + texts);
            require(text("script5589:1").equals(dukeOpening.prompt), "5589 page title: " + texts);
            require(label(0).equals("Have you any quests for me?") && label(1).equals("Where can I find money?"),
                    "5589 option labels (the current wiki section): " + texts);
            require(keys("script5589:") == 7 && text("script5589:4").isEmpty() && text("script5589:6").isEmpty(),
                    "5589 carries one count, one title and five label slots, the unused ones empty: " + texts);
            respond(f, 1188, 8 + 5 * 2);
            require(page(p) == 1188 && dialogue(p).choosing() && dialogue(p).node() == 0, "A forged third option was accepted");
            respond(f, 1188, 8 + 5 * 1);
            int moneyNode = dukeOpening.options.get(1).target;
            require(dialogue(p).node() == moneyNode && dialogue(p).depth() == 1, "Option 2 did not enter its node");
            Native950Transcripts.Node node2 = dukeTalk.node(moneyNode);
            require(page(p) == 1184 && text("1184:10").equals(node2.lines.get(0).text)
                    && node2.lines.get(0).text.startsWith("I hear many of the local people earn money by learning a skill."),
                    "'Where can I find money?' line wrong: " + texts);
            respond(f, 1184, 15);
            require(dialogue(p) == null && !p.getDialogueManager().hasDialogue() && !f.player.getNative950Dialogues().isOpen(),
                    "The branch did not end cleanly");
            require(count(ServerPacket.IF_CLOSESUB) >= 1, "Ending did not close the chatbox host");
            respond(f, 1184, 15);
            require(dialogue(p) == null, "A Continue after the end reopened something");
            require(Native950Transcripts.started() == before + 1, "Continues started another conversation");

            // stale and unpublished indexes
            before = Native950Transcripts.started();
            click(f, duke.getIndex() + 1000, 1);
            tick(f);
            require(dialogue(p) == null && Native950Transcripts.started() == before, "An unpublished NPC index reached the fallback");

            // controller veto through the DialogueManager gate (useDialogueScript)
            p.getControlerManager().startControler(new Controller() {
                public void start() { }
                @Override public boolean useDialogueScript(Object key) { return false; }
            });
            talk(f, duke, 1);
            require(dialogue(p) == null && Native950Transcripts.started() == before, "A controller that refuses dialogues was overridden");
            p.getControlerManager().forceStop();
            // controller veto through the click gate (processNPCClick1)
            p.getControlerManager().startControler(new Controller() {
                public void start() { }
                @Override public boolean processNPCClick1(NPC n) { return false; }
            });
            talk(f, duke, 1);
            require(dialogue(p) == null && Native950Transcripts.started() == before, "A controller that refuses the click was overridden");
            p.getControlerManager().forceStop();

            // walking away cancels; a Continue afterwards is refused
            talk(f, duke, 1);
            require(dialogue(p) != null, "Reopen for the walk-away check");
            WorldTile beside = new WorldTile(p);
            move(f, beside.getX() + 12, beside.getY() + 12, 0);
            require(dialogue(p) == null && !p.getDialogueManager().hasDialogue(), "Walking away kept the conversation");
            respond(f, 1184, 15);
            require(dialogue(p) == null && texts.isEmpty(), "A stale page survived walking away");
            move(f, beside.getX(), beside.getY(), 0);

            // the approach: clicked from five tiles away, the conversation starts once the walk ends, once
            before = Native950Transcripts.started();
            move(f, duke.getX() + 5, duke.getY(), 0);
            click(f, duke.getIndex(), 1);
            require(dialogue(p) == null && p.getRouteEvent() != null, "An out-of-reach click opened the conversation before the walk");
            int walked = 0;
            while (dialogue(p) == null && walked++ < 12) tick(f);
            require(dialogue(p) != null && page(p) == 1184, "The walk never reached the Duke");
            require(Native950Transcripts.started() == before + 1, "The approach started the conversation " + (Native950Transcripts.started() - before) + " times");
            for (int i = 0; i < 3; i++) tick(f);
            require(Native950Transcripts.started() == before + 1 && dialogue(p) != null, "Later ticks replayed the click");
            f.input.walking();
            require(dialogue(p) == null, "A walk packet did not cancel the conversation");
            move(f, beside.getX(), beside.getY(), 0);

            // ------------------------------------------------------------ 2. a diagnostic city NPC, deep branch
            NPC doric = spawnDiagnostic(f, DORIC);
            require(validity.isSafe(Native950IdValidity.Kind.NPC, DORIC) && doric.isNative950DiagnosticDefinition(),
                    "Doric must be a safe diagnostic NPC");
            require(!Native950Transcripts.handles(doric, 1), "A safe id must not take the unported route");
            // The fixture never runs the bootstrap scan, so the registry is empty here; production's
            // holds every Dialogue class name. Register a class named like the NPC, as the scan would.
            com.rs.game.player.dialogue.DialogueHandler.add(Doric.class);
            require(Native950Transcripts.handBuilt("Doric"), "The registry does not see the Doric-named class");
            Native950Transcripts.Conversation doricTalk = Native950Transcripts.conversation("Doric");
            require(doricTalk != null && doricTalk.node(0).options.size() == 3, "Doric transcript shape changed");
            before = Native950Transcripts.started();
            talk(f, doric, 1);
            require(dialogue(p) != null && Native950Transcripts.started() == before + 1, "Doric did not talk");
            Native950Transcripts.Node root = doricTalk.node(0);
            for (int line = 0; line < root.lines.size(); line++) {
                Native950Transcripts.Line expected = root.lines.get(line);
                int face = Native950Transcripts.MESSAGE.equals(expected.speaker) ? 1186
                        : Native950Transcripts.PLAYER.equalsIgnoreCase(expected.speaker) ? 1191 : 1184;
                require(page(p) == face, "Doric opening line " + line + " on page " + page(p) + " not " + face);
                require(text(face + ":" + (face == 1186 ? 3 : 10)).equals(expected.text), "Doric line " + line + " text: " + texts);
                if (face == 1191) require(text("1191:4").equals(p.getDisplayName()), "Player page title");
                respond(f, face, face == 1186 ? 8 : 15);
            }
            require(page(p) == 1188 && dialogue(p).choosing(), "Doric's option page missing");
            respond(f, 1188, 8 + 5 * 2);                                   // "Do you have any advice..."
            Native950Transcripts.Node advice = doricTalk.node(root.options.get(2).target);
            require(dialogue(p).node() == root.options.get(2).target && advice.lines.size() == 11, "Doric advice branch shape");
            for (int line = 0; line < advice.lines.size(); line++) {
                Native950Transcripts.Line expected = advice.lines.get(line);
                int face = Native950Transcripts.PLAYER.equalsIgnoreCase(expected.speaker) ? 1191 : 1184;
                require(page(p) == face && text(face + ":10").equals(expected.text), "Doric advice line " + line + ": " + texts);
                respond(f, face, 15);
            }
            require(dialogue(p) == null, "Doric's advice branch did not end");

            // NPC replacement: the same index with a different entity refuses the old page
            talk(f, doric, 1);
            require(dialogue(p) != null, "Reopen Doric");
            int index = doric.getIndex();
            despawn(doric);
            tick(f);
            require(dialogue(p) == null, "A removed NPC kept its conversation");
            NPC doric2 = spawnDiagnostic(f, DORIC);
            require(doric2.getIndex() == index || doric2.getIndex() > 0, "Replacement spawned");
            respond(f, 1184, 15);
            require(dialogue(p) == null && texts.isEmpty(), "A Continue after replacement advanced anything");
            before = Native950Transcripts.started();
            talk(f, doric2, 1);
            require(dialogue(p) != null && dialogue(p).node() == 0 && Native950Transcripts.started() == before + 1,
                    "The replacement did not start a fresh conversation");
            despawn(doric2);
            tick(f);

            // ------------------------------------------------------------ 3. the unported-id route
            NPC harlow = spawnDiagnostic(f, HARLOW);
            require(!validity.isSafe(Native950IdValidity.Kind.NPC, HARLOW) && harlow.isNative950DiagnosticDefinition(),
                    "Dr Harlow must be a refused-id diagnostic NPC");
            require(Native950Transcripts.handles(harlow, 1) && !Native950Transcripts.handles(harlow, 2), "Dr Harlow Talk to claim");
            require(routerClaims(f, harlow, 1), "npcSkill does not claim the unported Talk to");
            before = Native950Transcripts.started();
            click(f, harlow.getIndex(), 1);
            require(dialogue(p) == null, "The unported route must approach first, not talk on the click tick");
            tick(f);
            require(dialogue(p) != null && page(p) == 1184 && Native950Transcripts.started() == before + 1, "Dr Harlow did not talk after the approach");
            require(text("1184:10").equals("Buy me a drrink pleassh.") && text("1184:4").equals("Dr Harlow"), "Dr Harlow line: " + texts);
            for (int i = 0; i < 3; i++) tick(f);
            require(Native950Transcripts.started() == before + 1, "The approach tick replayed the click");
            respond(f, 1184, 15);
            // Round 6: Transcript:Dr Harlow writes its menu as "'''Select an option'''" over {{Topt}}s,
            // which round 3 dropped. "Okay, here you go." hands over a beer (an item action this
            // engine cannot perform, behind conditions it cannot read), so only "No, you've had
            // enough." is offered, and it plays its two wiki lines. Round 7 (dialogfix): one option is
            // never a one-row 5589 menu (script 3882 has no one-row layout); its branch opens with the
            // wiki's own Player line, so the page goes straight on to it.
            require(page(p) == 1191 && text("1191:10").equals("No, you've had enough.") && !text("script5589:0").equals("1"),
                    "Dr Harlow's one option should go straight on to the player's line, not a one-row menu: " + texts);
            respond(f, 1191, 15);
            require(page(p) == 1184 && text("1184:10").equals("Pssssh, I never have enough!"), "Dr Harlow reply: " + texts);
            respond(f, 1184, 15);
            require(dialogue(p) == null, "Dr Harlow's branch did not end");
            // controller veto on this route (the approach dispatch's processNPCClick1 gate)
            p.getControlerManager().startControler(new Controller() {
                public void start() { }
                @Override public boolean processNPCClick1(NPC n) { return false; }
            });
            click(f, harlow.getIndex(), 1);
            tick(f); tick(f);
            require(dialogue(p) == null && Native950Transcripts.started() == before + 1, "A vetoing controller was bypassed on the unported route");
            p.getControlerManager().forceStop();
            // walking approach on this route
            move(f, harlow.getX() + 5, harlow.getY(), 0);
            click(f, harlow.getIndex(), 1);
            walked = 0;
            while (dialogue(p) == null && walked++ < 12) tick(f);
            require(dialogue(p) != null && Native950Transcripts.started() == before + 2, "The unported approach did not arrive");
            respond(f, 1184, 15);
            move(f, beside.getX(), beside.getY(), 0);
            despawn(harlow);
            tick(f);

            // ------------------------------------------------------------ 4. Talk to in slot 3 (legacy ordinal 2)
            NPC monk = spawnDiagnostic(f, MONK);
            require(Native950Transcripts.talkSlot(monk) == 3 && Native950ActionRouter.legacyNpcOption(monk, 3) == 2, "Monk menu drifted");
            before = Native950Transcripts.started();
            talk(f, monk, 3);
            require(dialogue(p) != null && Native950Transcripts.started() == before + 1, "Slot-3 Talk to did not reach the option-2 tail");
            require(text("1184:10").equals("Do you wish to leave holy Entrana?"), "Monk line: " + texts);
            respond(f, 1184, 15);
            require(page(p) == 1188, "Monk option page");
            respond(f, 1188, 8 + 5 * 1);                                   // "No, I'll stay here."
            require(page(p) == 1191 && text("1191:10").equals("No, I'll stay here."), "Monk player line: " + texts);
            respond(f, 1191, 15);
            require(page(p) == 1184 && text("1184:10").equals("Stay here in peace as long as you wish, my friend."), "Monk reply: " + texts);
            respond(f, 1184, 15);
            require(dialogue(p) == null, "Monk branch did not end");
            before = Native950Transcripts.started();
            talk(f, monk, 1);                                              // "Travel" is not Talk to
            require(dialogue(p) == null && Native950Transcripts.started() == before, "A non-Talk option reached the fallback");
            despawn(monk);
            tick(f);

            // ------------------------------------------------------------ 5. hand-built content still wins
            NPC cook = spawnData(f, COOK);
            // "Transcript:Cook" is a disambiguation title, so the table has no row for him; the claimant
            // order (npcSkill before router.npcOption) is what keeps his own conversation either way.
            require(routerClaims(f, cook, 1), "Cook's Assistant no longer claims the Cook's Talk to");
            before = Native950Transcripts.started();
            talk(f, cook, 1);
            require(p.getDialogueManager().getDialogue() instanceof Native950CookDialogue, "The Cook lost his own dialogue");
            require(Native950Transcripts.started() == before, "The transcript ran for the Cook");
            f.input.walking();
            despawn(cook);
            tick(f);

            NPC bob = spawnDiagnostic(f, BOB);
            require(Native950Shops.option(BOB) == 3 && Native950Transcripts.talkSlot(bob) == 1, "Bob menu drifted");
            before = Native950Transcripts.started();
            talk(f, bob, 1);
            require(dialogue(p) != null && Native950Transcripts.started() == before + 1 && page(p) == 1188,
                    "Bob's Talk to must reach his supplied RS3 transcript");
            require(label(0).equals("I'd like to trade.") && label(1).equals("Can you repair my items for me?"),
                    "Bob's transcript options were replaced by the legacy skilling-supplies menu: " + texts);
            require(!Native950DialogueClaims.handles(bob, 3) && !Native950DialogueClaims.handles(bob, 4),
                    "The Talk claim must preserve Bob's Trade and Repair-all owners");
            respond(f, 1188, 8);
            require(page(p) == 1191, "Bob's trade request must be spoken before the shop opens");
            respond(f, 1191, 15);
            require(page(p) == 1184 && text("1184:10").contains("pickaxes and hatchet"), "Bob's trade reply: " + texts);
            respond(f, 1184, 15);
            require(dialogue(p) == null && Native950ShopUi.viewing(p) != null,
                    "Bob's transcript shop action did not open his native store");
            p.closeInterfaces();
            tick(f);
            before = Native950Transcripts.started();
            click(f, bob.getIndex(), 3);
            tick(f);
            require(Native950ShopUi.viewing(p) != null && Native950Transcripts.started() == before, "Bob's Trade did not open his shop");
            p.closeInterfaces();
            tick(f);
            despawn(bob);
            tick(f);

            // ------------------------------------------------------------ 6. personalisation of the wiki text
            Map<String, Native950Transcripts.Conversation> synthetic = Native950Transcripts.parse(Arrays.asList(
                    "Duke Horacio\t0\tDuke Horacio\tWelcome, [sir/madam] Player. Player is a fine [man/woman].",
                    "Duke Horacio\t0\tSomeone Else\tPlayer, hello.",
                    "Duke Horacio\t0\t~\tA note for Player."));
            String honorific = p.getAppearence().isMale() ? "sir" : "madam", noun = p.getAppearence().isMale() ? "man" : "woman";
            p.getDialogueManager().startDialogue(new Native950TranscriptD(), duke, synthetic.get("duke horacio"));
            capture(f);
            require(page(p) == 1184 && text("1184:10").equals("Welcome, " + honorific + " " + p.getDisplayName() + ". "
                    + p.getDisplayName() + " is a fine " + noun + "."), "Personalised line: " + texts);
            respond(f, 1184, 15);
            require(page(p) == 1186 && text("1186:3").equals("Someone Else: " + p.getDisplayName() + ", hello."),
                    "A third speaker must use the plain box: " + texts);
            respond(f, 1186, 8);
            require(page(p) == 1186 && text("1186:3").equals("A note for " + p.getDisplayName() + "."), "Message line: " + texts);
            respond(f, 1186, 8);
            require(dialogue(p) == null, "Synthetic conversation did not end");

            // Wiki variants are not uniformly male/female; cape/quest alternatives are not gender.
            boolean originallyMale = p.getAppearence().isMale();
            Map<String, Native950Transcripts.Conversation> variants = Native950Transcripts.parse(Arrays.asList(
                    "Duke Horacio\t0\tDuke Horacio\t[ma'am/sir] Player, choose [older/newer].",
                    "Duke Horacio\t0\t?\tPlayer, [madam/sir]",
                    "Duke Horacio\t0\t*\t[lass/lad] Player\t1",
                    "Duke Horacio\t0\t*\t[old/new]\t2"));
            for (boolean male : new boolean[] { true, false }) {
                if (male) p.getAppearence().male(); else p.getAppearence().female();
                p.getDialogueManager().startDialogue(new Native950TranscriptD(), duke, variants.get("duke horacio"));
                capture(f);
                require(text("1184:10").equals((male ? "sir" : "ma'am") + " " + p.getDisplayName() + ", choose [older/newer]."),
                        "Reversed gender and non-gender alternatives on wire: " + texts);
                respond(f, 1184, 15);
                require(text("script5589:1").equals(p.getDisplayName() + ", " + (male ? "sir" : "madam"))
                                && label(0).equals((male ? "lad" : "lass") + " " + p.getDisplayName()) && label(1).equals("[old/new]"),
                        "Menu labels and title must personalise consistently: " + texts);
                respond(f, 1188, 8);
                require(dialogue(p) == null, "The selected ending did not close the personalised menu");
            }
            if (originallyMale) p.getAppearence().male(); else p.getAppearence().female();

            // A legacy branch that acts without returning: handleOption1 opens shop 1337 for id 669
            // and runs on to the chain's tail. The shop is the claim; the transcript must not open on top.
            // (After the personalisation block, not before: this legacy path does not run through an
            // npcSkill claimant, so it has no self-clean for Native950Interactions' own dialogueNpc once
            // the shop closes and Hazelmere despawns; a real subsequent click always resets that field
            // via prepareNpcInteraction, which the logout section's talk(f, duke, 1) below does too.)
            NPC hazelmere = spawnDiagnostic(f, HAZELMERE);
            require(validity.isSafe(Native950IdValidity.Kind.NPC, HAZELMERE) && Native950Transcripts.has("Hazelmere")
                    && Native950Transcripts.talkSlot(hazelmere) == 1 && !routerClaims(f, hazelmere, 1),
                    "Hazelmere must be a safe id with a transcript, Talk to in slot 1 and no explicit claimant");
            before = Native950Transcripts.started();
            talk(f, hazelmere, 1);
            require(Native950ShopUi.viewing(p) != null, "The legacy chain no longer opens Hazelmere's shop; pick another non-returning branch");
            require(dialogue(p) == null && Native950Transcripts.started() == before,
                    "The transcript opened on top of the shop a legacy branch had already opened");
            p.closeInterfaces();
            tick(f);
            despawn(hazelmere);
            tick(f);

            // ------------------------------------------------------------ 6b. the identity-keyed route
            // The 950 cache names eighteen NPCs "Bartender" (eight of them placed) and the wiki has one page per
            // tavern, so the resolution is keyed by npc id, not by name.
            require(!Native950Transcripts.has("Bartender"), "A name-keyed 'Bartender' would make this test meaningless");
            require("Bartender".equals(Native950Transcripts.cacheName(BARTENDER)), "Cache name of " + BARTENDER);
            require("Bartender".equals(Native950Transcripts.muteCacheName(BARTENDER))
                    && "Bartender (Dancing Donkey Inn)".equals(Native950Transcripts.muteName(BARTENDER)),
                    "The mute map lost id " + BARTENDER);
            Native950Transcripts.Conversation inn = Native950Transcripts.conversation("id:" + BARTENDER);
            require(inn != null && !inn.node(0).lines.isEmpty(), "The id-keyed Bartender conversation is missing");
            NPC bartender = spawnDiagnostic(f, BARTENDER);
            require(Native950Transcripts.conversation(bartender) == inn, "conversation(NPC) did not prefer the id key");
            require(Native950Transcripts.talkSlot(bartender) == 1 && !routerClaims(f, bartender, 1),
                    "Bartender must have Talk to in slot 1 and no explicit claimant");
            before = Native950Transcripts.started();
            talk(f, bartender, 1);
            require(dialogue(p) != null && Native950Transcripts.started() == before + 1, "The Bartender did not talk");
            Native950Transcripts.Line innLine = inn.node(0).lines.get(0);
            int innFace = Native950Transcripts.MESSAGE.equals(innLine.speaker) ? 1186
                    : Native950Transcripts.PLAYER.equalsIgnoreCase(innLine.speaker) ? 1191 : 1184;
            require(page(p) == innFace
                    && text(innFace + ":" + (innFace == 1186 ? 3 : 10)).equals(innLine.text),
                    "Bartender opening: " + texts);
            require(innFace != 1184 || text("1184:4").equals("Bartender"), "Bartender title: " + texts);
            f.input.walking();
            despawn(bartender);
            tick(f);

            // ------------------------------------------------------------ 6c. conditions ({{Tcond}} guards)
            // A quest giver's opening with the quest-starting option behind the quest state, and a
            // price branch behind the coins the player is carrying. Both are re-read from the wire.
            Map<String, Native950Transcripts.Conversation> guarded = Native950Transcripts.parse(Arrays.asList(
                    "Duke Horacio\t0\tDuke Horacio\tGood day.",
                    "Duke Horacio\t0\tDuke Horacio\tYou look like you could afford it.\t\t0.0:carry=995=100",
                    "Duke Horacio\t0\tDuke Horacio\tYou look a little short.\t\t0.1:else",
                    "Duke Horacio\t0\t?\tWhat would you like to say?",
                    "Duke Horacio\t0\t*\tI'll start your quest.\t1\t1.0:quest=" + COOKS_ASSISTANT + "=01",
                    "Duke Horacio\t0\t*\tNothing, thanks.\t2",
                    "Duke Horacio\t1\tDuke Horacio\tExcellent."));
            Native950Transcripts.Conversation tree = guarded.get("duke horacio");
            require(tree != null && tree.guardCount() == 3 && tree.node(0).guarded(), "The guarded conversation did not parse");
            require(Native950QuestRegistry.status(p, COOKS_ASSISTANT) == 0,
                    "This fixture's character must not have started Cook's Assistant");
            p.getInventory().deleteItem(995, Integer.MAX_VALUE);
            p.getInventory().refresh();
            require(new Native950Transcripts.PlayerState(p).carrying(995) == 0, "The backpack still holds coins");

            p.getDialogueManager().startDialogue(new Native950TranscriptD(), duke, tree, tree.resolve(new Native950Transcripts.PlayerState(p)));
            capture(f);
            require(page(p) == 1184 && text("1184:10").equals("Good day."), "Guarded opening line: " + texts);
            respond(f, 1184, 15);
            require(text("1184:10").equals("You look a little short."),
                    "Without the coins the 'else' variant must play: " + texts);
            respond(f, 1184, 15);
            require(page(p) == 1188 && keys("script5589:") == 7, "Guarded option page: " + texts);
            require(text("script5589:0").equals("2") && label(0).equals("I'll start your quest.")
                    && label(1).equals("Nothing, thanks."),
                    "Before the quest, the quest-starting option must be on the wire: " + texts);
            respond(f, 1188, 8 + 5 * 1);
            require(dialogue(p) == null, "The second option ends the conversation");

            // The same conversation for a player who IS carrying the coins (read from the real
            // backpack) and whose quest is complete (forced, because this stream starts no quests).
            p.getInventory().addItem(995, 150);
            p.getInventory().refresh();
            require(new Native950Transcripts.PlayerState(p).carrying(995) >= 100, "The coins did not reach the backpack");
            final Native950Transcripts.State live = new Native950Transcripts.PlayerState(p);
            Native950Transcripts.State done = new Native950Transcripts.State() {
                @Override public int questStatus(int key) { return key == COOKS_ASSISTANT ? 2 : live.questStatus(key); }
                @Override public int level(int skill) { return live.level(skill); }
                @Override public int carrying(int itemId) { return live.carrying(itemId); }
                @Override public int freeSlots() { return live.freeSlots(); }
                @Override public int money() { return live.money(); }
                @Override public int equipped(int itemId) { return live.equipped(itemId); }
            };
            p.getDialogueManager().startDialogue(new Native950TranscriptD(), duke, tree, tree.resolve(done));
            capture(f);
            respond(f, 1184, 15);
            require(text("1184:10").equals("You look like you could afford it."),
                    "With the coins the first variant must play: " + texts);
            respond(f, 1184, 15);
            // Round 7 (dialogfix): the one option left is never a one-row 5589 menu (script 3882 has
            // no one-row layout); "Nothing, thanks." ends the conversation, so it is said as the
            // player's line, whose Continue is that option. With the quest option still present this
            // would be a two-row 1188 page, so the check is as strict as before.
            require(page(p) == 1191 && text("1191:10").equals("Nothing, thanks.") && keys("script5589:") == 0,
                    "After the quest, the quest-starting option must be gone from the wire: " + texts);
            respond(f, 1191, 15);
            require(dialogue(p) == null, "The guarded branch did not end");
            p.getInventory().deleteItem(995, Integer.MAX_VALUE);
            p.getInventory().refresh();

            // ---------------------------------------------- 6c-bis. money counts the money pouch
            // "If the player has enough money" names no number; the harvest reads the price off the
            // page and ships money=/poor=, which count the backpack AND the pouch - the engine's own
            // definition of having money (Player.hasMoney, what ShopViewer.buy spends). Round 2's
            // carry=995 guard read the backpack alone, so a player whose coins were in the pouch was
            // told they could not afford it. Both branches are driven here with the REAL player.
            Native950Transcripts.Conversation shopkeeper = Native950Transcripts.parse(Arrays.asList(
                    "Duke Horacio\t0\tDuke Horacio\tThat will be 30 coins.",
                    "Duke Horacio\t0\tDuke Horacio\tThank you, here you are.\t\t0.0:money=30",
                    "Duke Horacio\t0\tDuke Horacio\tYou do not have enough coins for that.\t\t0.1:poor=30"))
                    .get("duke horacio");
            final long pouchBefore = p.getMoneyPouch().getTotal();
            p.getMoneyPouch().setTotal(0);
            require(new Native950Transcripts.PlayerState(p).money() == 0,
                    "The fixture must start with no coins anywhere");
            p.getDialogueManager().startDialogue(new Native950TranscriptD(), duke, shopkeeper,
                    shopkeeper.resolve(new Native950Transcripts.PlayerState(p)));
            capture(f);
            respond(f, 1184, 15);
            require(text("1184:10").equals("You do not have enough coins for that."),
                    "With no coins anywhere the poor branch must play: " + texts);
            respond(f, 1184, 15);
            require(dialogue(p) == null, "The poor branch did not end");
            // the coins go into the POUCH, never into the backpack
            p.getMoneyPouch().setTotal(30);
            require(p.getInventory().getAmountOf(995) == 0
                            && new Native950Transcripts.PlayerState(p).money() == 30,
                    "The coins must be in the pouch only, not the backpack");
            require(!Native950Transcripts.Condition.parse("carry=995=30")
                            .matches(new Native950Transcripts.PlayerState(p)),
                    "The round-2 backpack-only guard cannot see the pouch, which is why it was replaced");
            p.getDialogueManager().startDialogue(new Native950TranscriptD(), duke, shopkeeper,
                    shopkeeper.resolve(new Native950Transcripts.PlayerState(p)));
            capture(f);
            respond(f, 1184, 15);
            require(text("1184:10").equals("Thank you, here you are."),
                    "With 30 coins in the money pouch the paying branch must play: " + texts);
            respond(f, 1184, 15);
            require(dialogue(p) == null, "The paying branch did not end");
            p.getMoneyPouch().setTotal(pouchBefore);

            // an opening whose every alternative is refused says nothing at all
            Native950Transcripts.Conversation onlyAfter = Native950Transcripts.parse(Arrays.asList(
                    "Duke Horacio\t0\tDuke Horacio\tOnly after the quest.\t\t0.0:quest=" + COOKS_ASSISTANT + "=2")).get("duke horacio");
            Native950Transcripts.View silent = onlyAfter.resolve(new Native950Transcripts.PlayerState(p));
            require(silent.silent(), "The opening should have resolved to nothing");
            p.getDialogueManager().startDialogue(new Native950TranscriptD(), duke, onlyAfter, silent);
            capture(f);
            require(dialogue(p) == null && !p.getDialogueManager().hasDialogue(),
                    "A silent resolution must not open a page");

            // ------------------------------------------------------------ 6d. a third speaker's own head
            Native950Transcripts.Conversation interjection = Native950Transcripts.parse(Arrays.asList(
                    "Duke Horacio\t0\tDuke Horacio\tHave you met her?",
                    "Duke Horacio\t0\tAnja\tHello there.",
                    "Duke Horacio\t0\tNobody In The Cache\tAnd me.")).get("duke horacio");
            require(Native950Transcripts.speakerNpc("Anja") == ANJA && Native950Transcripts.speakerNpc("anja") == ANJA,
                    "Anja is the speaker table's own entry");
            require(Native950Transcripts.speakerNpc("Nobody In The Cache") == -1, "An unknown speaker must not resolve");
            p.getDialogueManager().startDialogue(new Native950TranscriptD(), duke, interjection,
                    interjection.resolve(new Native950Transcripts.PlayerState(p)));
            capture(f);
            respond(f, 1184, 15);
            require(page(p) == 1184 && text("1184:4").equals(Native950Transcripts.cacheName(ANJA))
                    && text("1184:10").equals("Hello there."),
                    "A resolved third speaker gets her own head and title: " + texts);
            respond(f, 1184, 15);
            require(page(p) == 1186 && text("1186:3").equals("Nobody In The Cache: And me."),
                    "An unresolved third speaker keeps the plain box: " + texts);
            respond(f, 1186, 8);
            require(dialogue(p) == null, "The interjection conversation did not end");

            // ------------------------------------------------------------ 7. logout: nothing survives, nothing replays
            talk(f, duke, 1);
            require(dialogue(p) != null, "Reopen for logout");
            long startedBeforeLogout = Native950Transcripts.started();
            close(f);
            f = create();
            require(!f.player.getDialogueManager().hasDialogue() && !f.player.getNative950Dialogues().isOpen(), "A fresh session inherited a conversation");
            tick(f);
            require(Native950Transcripts.started() == startedBeforeLogout, "Re-login replayed the conversation");
            respond(f, 1184, 15);
            require(dialogue(f.player) == null && texts.isEmpty(), "A Continue after re-login advanced anything");
            talk(f, duke, 1);
            require(dialogue(f.player) != null && dialogue(f.player).node() == 0
                    && Native950Transcripts.started() == startedBeforeLogout + 1, "The new session cannot start a fresh conversation");
            respond(f, 1184, 15); respond(f, 1188, 8);
            // Round 6: the current section's first visible option, "Have you any quests for me?".
            require(dialogue(f.player) != null && page(f.player) == 1184 && text("1184:10").equals("No, all is well."),
                    "Duke's 'Have you any quests for me?' branch: " + texts);
            f.input.walking();
        } finally {
            for (NPC npc : new ArrayList<NPC>(spawned)) try { despawn(npc); } catch (RuntimeException ignored) { }
            try { if (f != null) close(f); } catch (RuntimeException ignored) { }
        }
        require(World.getPlayers().isEmpty(), "The disposable character was not released");
    }

    // ------------------------------------------------------------------ helpers

    private static Native950TranscriptD dialogue(Player p) {
        return p.getDialogueManager().getDialogue() instanceof Native950TranscriptD
                ? (Native950TranscriptD) p.getDialogueManager().getDialogue() : null;
    }

    private static int page(Player p) { return p.getNative950Dialogues().interfaceId(); }

    /** The last IF_SETTEXT for {@code interface:component} in the frames captured since the last input. */
    private static String text(String key) {
        String found = null;
        for (String entry : texts) if (entry.startsWith(key + "=")) found = entry.substring(key.length() + 1);
        if (found == null) return "";
        // The shared message box (Dialogue.sendDialogue) prefixes its first line with <p=N>.
        return found.startsWith("<p=") && found.indexOf('>') > 0 ? found.substring(found.indexOf('>') + 1) : found;
    }

    /** How many distinct keys with this prefix the captured frames carried. */
    private static int keys(String prefix) {
        List<String> seen = new ArrayList<String>();
        for (String entry : texts) {
            int split = entry.indexOf('=');
            if (split > 0 && entry.startsWith(prefix) && !seen.contains(entry.substring(0, split)))
                seen.add(entry.substring(0, split));
        }
        return seen.size();
    }

    private static int count(ServerPacket kind) {
        int count = 0;
        for (String entry : texts) if (entry.equals("#" + kind.name())) count++;
        return count;
    }

    private static void click(Native950ProductionThirdPassAcceptance.Fixture f, int index, int slot) {
        texts.clear();
        ByteBuf b = Unpooled.buffer(4);
        b.writeByte((CLICK_OPCODES[slot - 1] + f.clientCipher.getAsInt()) & 255);
        b.writeByte(0); b.writeByte(index >>> 8); b.writeByte(index + 128);
        f.send(b); inputs++;
        capture(f);
    }

    /** Publishes the NPC to this viewer, clicks the slot and lets one tick run. */
    private static void talk(Native950ProductionThirdPassAcceptance.Fixture f, NPC npc, int slot) {
        publish(f);
        click(f, npc.getIndex(), slot);
        tick(f);
    }

    private static void respond(Native950ProductionThirdPassAcceptance.Fixture f, int face, int component) {
        texts.clear();
        f.response(face, component); inputs++;
        capture(f);
    }

    private static void tick(Native950ProductionThirdPassAcceptance.Fixture f) {
        f.input.beginTick(); f.player.processEntity(); f.player.processEntityUpdate(); f.input.afterMovement();
        f.channel.write(Native950Packets.tickEnd());
        capture(f);
        f.player.resetMasks();
    }

    /** Decodes every outbound frame like the fixture does, keeping IF_SETTEXT text and close markers. */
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
                if (kind == ServerPacket.IF_SETTEXT && length >= 5) {
                    int at = bytes.readerIndex(), hash = bytes.getInt(at);
                    byte[] raw = new byte[length - 4];
                    bytes.getBytes(at + 4, raw);
                    int end = 0;
                    while (end < raw.length && raw[end] != 0) end++;
                    texts.add((hash >>> 16) + ":" + (hash & 0xffff) + "=" + new String(raw, 0, end, java.nio.charset.Charset.forName("windows-1252")));
                } else if (kind == ServerPacket.RUNCLIENTSCRIPT) {
                    script(bytes, bytes.readerIndex(), length);
                } else if (kind == ServerPacket.IF_CLOSESUB) texts.add("#" + kind.name());
                bytes.skipBytes(length);
                frames++;
            }
        } finally { ReferenceCountUtil.release(message); }
        f.channel.checkException();
        require(f.channel.isActive() && f.transport.terminalFailure() == null, "Transport failed: " + f.transport.terminalFailure());
    }

    /**
     * Decodes a RUNCLIENTSCRIPT body the way the client reads it, so the OPTION LABELS are
     * asserted from the wire instead of from the dialogue's own state: a type string ('i' / 's')
     * terminated by a zero byte, then the arguments in REVERSE order (an {@code int} or a
     * NUL-terminated CP1252 string), then the script id. Script 5589 is the chatbox option page:
     * argument 0 is the option count, 1 the page title and 2..6 the five labels, which is exactly
     * what the decoded 950 script loads (reports/r2-dialogue2-option-script-950.txt).
     */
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
                byte[] raw = new byte[stop - cursor];
                bytes.getBytes(cursor, raw);
                values[index] = new String(raw, java.nio.charset.Charset.forName("windows-1252"));
                cursor = stop + 1;
            } else {
                values[index] = Integer.toString(bytes.getInt(cursor));
                cursor += 4;
            }
        }
        if (cursor + 4 > end) return;
        int id = bytes.getInt(cursor);
        for (int index = 0; index < values.length; index++)
            texts.add("script" + id + ":" + index + "=" + values[index]);
    }

    /** The label the option page's RUNCLIENTSCRIPT 5589 actually carried for this option index. */
    private static String label(int index) { return text("script5589:" + (index + 2)); }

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

    private static WorldTile freeTileBeside(Player p) {
        for (int[] d : new int[][] { {1, 0}, {-1, 0}, {0, 1}, {0, -1} }) {
            WorldTile at = new WorldTile(p.getX() + d[0], p.getY() + d[1], p.getPlane());
            if (World.isFloorFree(at.getPlane(), at.getX(), at.getY(), 1) && World.canMoveNPC(at, 1)) return at;
        }
        throw new AssertionError("No free tile beside the character");
    }

    /** A spawns.json-style NPC: the ordinary native entity the data channel creates. */
    private static NPC spawnData(Native950ProductionThirdPassAcceptance.Fixture f, int id) {
        NPC npc = NPC.createNative950(id, freeTileBeside(f.player), 1);
        World.addNative950Npc(npc); World.updateEntityRegion(npc);
        spawned.add(npc);
        tick(f);
        return npc;
    }

    /** A city-overlay / modern-area NPC: the diagnostic entity the authored channel creates. */
    private static NPC spawnDiagnostic(Native950ProductionThirdPassAcceptance.Fixture f, int id) {
        NPC npc = NPC.createNative950Diagnostic(id, freeTileBeside(f.player));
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

    /** Proves the shared router's claimant chain, not just this class, answers for the NPC. */
    private static boolean routerClaims(Native950ProductionThirdPassAcceptance.Fixture f, NPC npc, int slot) {
        try {
            java.lang.reflect.Method m = Native950Interactions.class.getDeclaredMethod("npcSkill", NPC.class, int.class);
            m.setAccessible(true);
            return Boolean.TRUE.equals(m.invoke(f.input, npc, slot));
        } catch (ReflectiveOperationException failure) { throw new AssertionError(failure); }
    }

    private static void require(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
        checks++;
    }
}
