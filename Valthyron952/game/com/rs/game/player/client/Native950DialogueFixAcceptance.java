package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.player.dialogue.impl.Native950TranscriptD;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.util.ReferenceCountUtil;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * Round 7 (stream {@code dialogfix}): the live defect "Hans had three dialogue options, only the first
 * was populated and the second and third were empty; none of the options did anything", driven
 * through real encrypted NPC clicks, Continue and option frames and real engine ticks on the paired
 * 950 cache.
 *
 * <p>Sections ({@code -Ddialogfix.sections=0,1,2,3,4} picks some; all by default):
 * <ol start="0">
 * <li>the client contract, read from the cache itself: script 3882's switch has cases 2, 3 and 4
 *     only (every other count, 1 included, is the five-row default), and 5589 hands it the rows
 *     1188:8/13/18/23/28 and their labels 6/33/35/37/39 in that order;</li>
 * <li>Hans, placed exactly where the live server places him (the clue step's anchor, 3223,3225):
 *     Talk-to walks up and opens "Hello. What are you doing here?" with no one-row menu; Continue
 *     gives the wiki's five-option menu; every option leads to its own reply (the castle question's
 *     current answer and its own two-option menu included); a hidden row and a replayed click are
 *     refused and the page survives;</li>
 * <li>every option count 1..5 through a real dialogue: the 5589 frame, the component a click on
 *     each visible row reports is accepted and reaches the dialogue as that option, each hidden row
 *     is refused; a one-option page is the player's line whose Continue reaches the dialogue as
 *     option 1, and no count below 2 is ever sent;</li>
 * <li>the input log: every dialogue input the server receives logs exactly one line naming what it
 *     did or why it was refused, including inputs refused before any page is read;</li>
 * <li>a transcript page whose one option is words the NPC answers (Donie, Lumbridge) is said as the
 *     player's line, never a one-row menu.</li>
 * </ol>
 *
 * <p>No account is loaded or written and no listener is opened; the cache is the read-only flat
 * store. Every round-7 API is reached through behaviour (frames, dialogue state, the server log),
 * so this same program compiles and runs on {@code 1d5f4a1}, where sections 1-4 fail.
 */
public final class Native950DialogueFixAcceptance {
    private static final int[] CLICK_OPCODES = { 60, 92, 27, 107, 13 };
    private static final int[] ROWS = { 8, 13, 18, 23, 28 };
    private static final int[] LABELS = { 6, 33, 35, 37, 39 };
    /** Hans's clue-step anchor (Native950Clues step 2681): the live server's only Hans. */
    private static final WorldTile HANS_TILE = new WorldTile(3223, 3225, 0);
    private static int checks, inputs, frames;
    private static final List<String> texts = new ArrayList<String>();
    /** Every RUNCLIENTSCRIPT 5589 count the server sent during the whole program. */
    private static final List<Integer> optionCounts = new ArrayList<Integer>();
    private static final List<String> logged = Collections.synchronizedList(new ArrayList<String>());
    private static Native950NpcView view;

    private Native950DialogueFixAcceptance() { }

    public static void main(String[] args) throws Exception {
        require(args.length == 1, "Usage: Native950DialogueFixAcceptance <950-flat-cache>");
        require(NativeCacheVerification.isEnforced(), "Cache verification is required");
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        final PrintStream console = System.out;
        System.setOut(new PrintStream(console, true) {
            @Override public void println(String line) {
                super.println(line);
                if (line != null && line.contains("Dialogue input ")) logged.add(line);
            }
        });
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Dialogues.verify();
        Native950Transcripts.verifyCacheBindings();
        Native950World.getInstance().execute(() -> { run(); return null; }).get(300, TimeUnit.SECONDS);
        console.println("PASS: dialogue fix (sections " + (System.getProperty("dialogfix.sections", "").isEmpty() ? "0-4"
                : System.getProperty("dialogfix.sections")) + ") - " + checks + " checks over " + inputs
                + " encrypted inputs and " + frames + " decoded frames; 0: script 3882 has cases 2/3/4 only and 5589 passes"
                + " rows 8/13/18/23/28 with labels 6/33/35/37/39; 1: Talk-to on Hans at the live clue anchor opens 'Hello."
                + " What are you doing here?' with no one-row menu, the five-option menu follows and every option (the castle"
                + " question's two-option menu included) answers, a hidden row and a replay are refused; 2: counts 2-5 accept"
                + " exactly the row a click reports and map it to that option, hidden rows are refused, one option is the"
                + " player's line whose Continue is option 1, and no RUNCLIENTSCRIPT 5589 count below 2 was ever sent ("
                + optionCounts.size() + " option pages); 3: every dialogue input logs exactly one line with its outcome; 4: Donie's"
                + " one option is said as the player's line and answered.");
        console.println("LIMIT: verifies server state, the encrypted transport and the cache's own scripts, not the client's rendering.");
    }

    private static void run() throws Exception {
        require(World.getPlayers().isEmpty() && World.getNPCs().isEmpty(), "Fresh disposable JVM required");
        if (section(0)) contract();
        Native950ProductionThirdPassAcceptance.Fixture f = null;
        NPC hans = null;
        try {
            f = create();
            if (section(1) || section(3)) hans = placeHans(f);
            if (section(1)) hans(f, hans);
            if (section(2)) counts(f);
            if (section(3)) inputLog(f, hans);
            if (section(4)) said(f);
            for (int count : optionCounts)
                require(count >= 2 && count <= 5, "RUNCLIENTSCRIPT 5589 was sent with count " + count
                        + " (script 3882 has no one-row layout): " + optionCounts);
        } finally {
            if (hans != null) try { despawn(hans); } catch (RuntimeException ignored) { }
            try { if (f != null) close(f); } catch (RuntimeException ignored) { }
        }
        require(World.getPlayers().isEmpty(), "The disposable character was not released");
    }

    // ------------------------------------------------------------------ 0. the client contract

    /** Reads the two scripts the option page is made of, from the pinned 950 cache itself. */
    private static void contract() {
        byte[] layout = Cache.STORE.getIndexes()[12].getFile(3882, 0);
        require(layout != null && layout.length > 20, "script 3882 is missing");
        int switchLength = ((layout[layout.length - 2] & 255) << 8) | (layout[layout.length - 1] & 255);
        int p = layout.length - switchLength - 2;
        int tables = layout[p++] & 255;
        require(tables == 1, "script 3882 has " + tables + " switch tables, expected 1");
        int cases = ((layout[p] & 255) << 8) | (layout[p + 1] & 255);
        p += 2;
        TreeSet<Integer> keys = new TreeSet<Integer>();
        for (int i = 0; i < cases; i++, p += 8)
            keys.add(((layout[p] & 255) << 24) | ((layout[p + 1] & 255) << 16) | ((layout[p + 2] & 255) << 8) | (layout[p + 3] & 255));
        require(p == layout.length - 2, "script 3882's switch footer did not end where its length says");
        require(keys.equals(new TreeSet<Integer>(Arrays.asList(2, 3, 4))), "script 3882's option-count cases are " + keys
                + "; the contract (count 1 and 5 take the five-row default) no longer holds");
        byte[] entry = Cache.STORE.getIndexes()[12].getFile(5589, 0);
        require(entry != null, "script 5589 is missing");
        int at = -1;
        for (int component : concat(ROWS, LABELS)) {
            int found = indexOf(entry, (1188 << 16) | component, at + 1);
            require(found > at, "script 5589 does not pass 1188:" + component + " in contract order");
            at = found;
        }
    }

    // ------------------------------------------------------------------ 1. Hans

    private static NPC placeHans(Native950ProductionThirdPassAcceptance.Fixture f) {
        int added = Native950Clues.populateRegion(HANS_TILE.getRegionId());
        NPC hans = null;
        for (NPC npc : World.getNPCs())
            if (npc != null && !npc.hasFinished() && npc.getId() == 0 && npc.getX() == HANS_TILE.getX()
                    && npc.getY() == HANS_TILE.getY() && npc.getPlane() == HANS_TILE.getPlane()) hans = npc;
        require(added == 1 && hans != null, "The clue step did not place Hans at " + HANS_TILE);
        require("Hans".equals(hans.getName()) && "Talk to".equals(hans.getNative950MenuOption(1)), "npc 0 is not Hans with Talk to");
        tick(f);
        return hans;
    }

    private static void hans(Native950ProductionThirdPassAcceptance.Fixture f, NPC hans) {
        Player p = f.player;
        String[] labels = { "I'm looking for whoever is in charge of this place.", "I have come to kill everyone in this castle!",
                "I don't know. I'm lost. Where am I?", "I wondered what happened to the castle?", "Have you been here as long as me?" };
        String[] replies = { "Who, the Duke? He's in his study, on the first floor.", "Help! Help!", "You are in Lumbridge Castle.",
                "It did take a battering recently. Saradomin and Zamorak themselves had a battle just to the west of here!"
                        + " The battle is over now, though. Zamorak was defeated by Saradomin and forced into retreat, severely damaged.",
                "I've been patrolling this castle for years, I remember you..." };
        for (int k = 0; k < labels.length; k++) {
            int before = optionCounts.size();
            walkUpAndTalk(f, hans);
            require(optionCounts.size() == before, "Talk-to on Hans sent a one-row option menu (RUNCLIENTSCRIPT 5589 count "
                    + (optionCounts.size() > before ? optionCounts.get(before) : -1) + "): " + texts);
            require(page(p) == 1184 && text("1184:10").equals("Hello. What are you doing here?") && text("1184:4").equals("Hans"),
                    "Hans's opening should be his line 'Hello. What are you doing here?', not a menu: page " + page(p) + " " + texts);
            respond(f, 1184, 15);
            require(page(p) == 1188 && text("script5589:0").equals("5"), "Hans's menu after the opening: " + texts);
            for (int i = 0; i < labels.length; i++) require(label(i).equals(labels[i]), "Hans's option " + (i + 1) + ": " + texts);
            if (k == 3) {
                // A row this five-option page does not have cannot exist; the castle sub-menu below has two.
                respond(f, 1188, ROWS[k]);
                require(page(p) == 1184 && text("1184:10").equals(replies[k]), "Hans's castle answer: " + texts);
                respond(f, 1184, 15);
                require(page(p) == 1184 && text("1184:10").equals("Still, never in all my years did I expect to see this happen to the castle!"),
                        "Hans's castle answer, second page: " + texts);
                respond(f, 1184, 15);
                require(page(p) == 1188 && text("script5589:0").equals("2") && label(0).equals("Have you been here as long as me?")
                        && label(1).equals("I'll go and have a look then!"), "The castle answer's own menu: " + texts);
                respond(f, 1188, ROWS[2]);               // row 3: hidden on a two-option page
                require(page(p) == 1188 && transcript(p) != null && transcript(p).choosing(), "A hidden-row click closed or advanced the menu");
                respond(f, 1188, ROWS[0]);
                require(page(p) == 1184 && text("1184:10").equals(replies[4]), "'Have you been here as long as me?' from the castle menu: " + texts);
                respond(f, 1188, ROWS[0]);               // a replayed click while Hans's line is on screen
                require(page(p) == 1184 && text("1184:10").isEmpty(), "A replayed option click was answered: " + texts);
                closeAll(f);
                // ... and its second option ends the conversation.
                walkUpAndTalk(f, hans); respond(f, 1184, 15); respond(f, 1188, ROWS[3]); respond(f, 1184, 15); respond(f, 1184, 15);
                respond(f, 1188, ROWS[1]);
                require(transcript(p) == null && page(p) == -1, "'I'll go and have a look then!' did not end the conversation");
                continue;
            }
            respond(f, 1188, ROWS[k]);
            require(page(p) == 1184 && text("1184:10").equals(replies[k]), "Hans's reply to option " + (k + 1) + ": " + texts);
            closeAll(f);
        }
    }

    /** Stands four to seven tiles from Hans, sends the encrypted Talk-to and lets the approach walk. */
    private static void walkUpAndTalk(Native950ProductionThirdPassAcceptance.Fixture f, NPC npc) {
        closeAll(f);
        WorldTile from = reachableFrom(npc);
        move(f, from.getX(), from.getY(), from.getPlane());
        click(f, npc.getIndex(), 1);
        for (int i = 0; i < 12 && transcript(f.player) == null; i++) tick(f);
        require(transcript(f.player) != null, npc.getName() + " did not start a conversation");
        require(f.player.withinDistance(npc, 1), "The Talk-to approach did not end beside " + npc.getName());
    }

    // ------------------------------------------------------------------ 2. every option count

    /** A dialogue that shows N options and records the one click it is answered with. */
    public static final class CountProbe extends Dialogue {
        int answeredInterface = -1, answeredComponent = -1;
        @Override public void start() { sendOptionsDialogue("Count probe", (String[]) parameters[0]); }
        @Override public void run(int interfaceId, int componentId) { answeredInterface = interfaceId; answeredComponent = componentId; end(); }
        @Override public void finish() { }
    }

    private static CountProbe startProbe(Native950ProductionThirdPassAcceptance.Fixture f, int count) {
        closeAll(f);
        texts.clear();
        String[] labels = new String[count];
        for (int i = 0; i < count; i++) labels[i] = "Probe option " + (i + 1);
        CountProbe probe = new CountProbe();
        f.player.getDialogueManager().startDialogue(probe, (Object) labels);
        capture(f);
        require(f.player.getDialogueManager().getDialogue() == probe, "The count probe did not start");
        return probe;
    }

    private static void counts(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        // One option: never a 5589 frame; the player's line, whose Continue is option 1.
        int before = optionCounts.size();
        CountProbe one = startProbe(f, 1);
        require(optionCounts.size() == before, "A one-option page sent RUNCLIENTSCRIPT 5589 count " + (optionCounts.size() > before
                ? optionCounts.get(before) : -1) + "; script 3882 draws that as five rows, four of them blank");
        require(page(p) == 1191 && text("1191:10").equals("Probe option 1"), "A one-option page is not the player's line: " + texts);
        respond(f, 1188, ROWS[0]);
        require(one.answeredInterface == -1 && page(p) == 1191, "A 1188 click was answered while the player's line was on screen");
        respond(f, 1191, 15);
        require(one.answeredInterface == 1188 && one.answeredComponent == ROWS[0], "The one-choice Continue did not reach the dialogue as"
                + " option 1 (1188:8): " + one.answeredInterface + ":" + one.answeredComponent);
        for (int count = 2; count <= 5; count++) {
            for (int row = 0; row < ROWS.length; row++) {
                CountProbe probe = startProbe(f, count);
                require(page(p) == 1188 && text("script5589:0").equals(String.valueOf(count)), count + " options on the wire: " + texts);
                for (int i = 0; i < 5; i++)
                    require(label(i).equals(i < count ? "Probe option " + (i + 1) : ""), count + " options, label " + (i + 1) + ": " + texts);
                respond(f, 1188, ROWS[row]);
                if (row < count) {
                    require(probe.answeredInterface == 1188 && probe.answeredComponent == ROWS[row]
                            && (probe.answeredComponent - 8) / 5 == row, count + " options: row " + (row + 1) + " (1188:" + ROWS[row]
                            + ") did not reach the dialogue as option " + (row + 1));
                } else {
                    require(probe.answeredInterface == -1 && page(p) == 1188, count + " options: hidden row " + (row + 1) + " was answered");
                    respond(f, 1188, ROWS[count - 1]);   // the page is still live: its last real row still answers
                    require(probe.answeredComponent == ROWS[count - 1], count + " options: the page did not survive a hidden-row click");
                }
            }
        }
        CountProbe slot = startProbe(f, 2);
        respondSlot(f, 1188, ROWS[0], 0);
        require(slot.answeredInterface == -1, "A dynamic slot was answered on a static option row");
        closeAll(f);
    }

    // ------------------------------------------------------------------ 4. a one-option page that is said

    /**
     * Donie (2238, placed at 3219,3247 by world-6-6-npcs-950.tsv; a safe id, so Talk-to runs the 910 chain
     * and its transcript tail): "Hello there, can I help you?" is
     * followed on the wiki by ONE carried option, "Do you have anything of value which I can have?",
     * which Donie answers ("Are you asking for free stuff?"). It is no menu topic and the wiki writes no
     * Player line for it, so the player says it: the one-choice line, whose Continue is option 1.
     */
    private static void said(Native950ProductionThirdPassAcceptance.Fixture f) {
        Player p = f.player;
        closeAll(f);
        move(f, 3219, 3244, 0);
        NPC donie = NPC.createNative950Diagnostic(2238, new WorldTile(3219, 3247, 0));
        Native950World.getInstance().addAuthoredNpc(donie, null, 0);
        try {
            // 2238 is a safe id, so its Talk-to runs the 910 chain, whose tail (Native950Transcripts.fallback)
            // plays the transcript: the route every placed safe-id NPC without a 910 branch takes live.
            require("Donie".equals(donie.getName()) && Native950Transcripts.has(donie), "npc 2238 is not Donie with a transcript");
            int before = optionCounts.size();
            walkUpAndTalk(f, donie);
            require(page(p) == 1184 && text("1184:10").equals("Hello there, can I help you?"), "Donie's opening: " + texts);
            respond(f, 1184, 15);
            require(optionCounts.size() == before, "Donie's one option was sent as a one-row 5589 menu: " + texts);
            require(page(p) == 1191 && text("1191:10").equals("Do you have anything of value which I can have?"),
                    "Donie's one option should be the player's own line: page " + page(p) + " " + texts);
            respond(f, 1191, 15);
            require(page(p) == 1184 && text("1184:10").equals("Are you asking for free stuff?"), "Donie's answer: " + texts);
            respond(f, 1184, 15);
            require(page(p) == 1191 && text("1191:10").equals("Well... er... yes."), "The player's reply: " + texts);
        } finally {
            closeAll(f);
            despawn(donie);
        }
    }

    // ------------------------------------------------------------------ 3. the input log

    private static void inputLog(Native950ProductionThirdPassAcceptance.Fixture f, NPC hans) {
        Player p = f.player;
        closeAll(f);
        logged.clear();
        respond(f, 1188, ROWS[0]);                      // nothing open at all
        requireLog("refused: ", "no dialogue page is on screen", "no conversation is open");
        walkUpAndTalk(f, hans);
        logged.clear();
        respond(f, 1184, 15);
        requireLog("Dialogue input 1184:15 slot=-1 -> Continue", "node 1)");
        respond(f, 1188, ROWS[1]);
        requireLog("Dialogue input 1188:13 slot=-1 -> option 2 of 5", "node 1)");
        respond(f, 1188, ROWS[1]);                     // Hans is speaking now
        requireLog("Dialogue input 1188:13 slot=-1 refused: ", "the page on screen is 1184");
        closeAll(f);
        CountProbe probe = startProbe(f, 3);
        logged.clear();
        respond(f, 1188, ROWS[4]);
        requireLog("Dialogue input 1188:28 slot=-1 refused: ", "option row 5 is not shown (this page has 3 options)");
        respondSlot(f, 1188, ROWS[0], 2);
        requireLog("Dialogue input 1188:8 slot=2 refused: ", "slot 2");
        respond(f, 1188, ROWS[2]);
        requireLog("Dialogue input 1188:18 slot=-1 -> option 3 of 3", "(CountProbe)");
        require(probe.answeredComponent == ROWS[2], "The logged option did not reach the dialogue");
        CountProbe one = startProbe(f, 1);
        logged.clear();
        respond(f, 1191, 15);
        requireLog("Dialogue input 1191:15 slot=-1 -> Continue on the one-choice line = option 1 of 1");
        require(one.answeredComponent == ROWS[0], "The logged one-choice Continue did not reach the dialogue");
        // A conversation whose NPC has gone: refused, logged, and closed.
        walkUpAndTalk(f, hans);
        respond(f, 1184, 15);
        hans.setCantInteract(true);
        logged.clear();
        respond(f, 1188, ROWS[0]);
        hans.setCantInteract(false);
        requireLog("refused: the conversation's NPC is gone or out of reach; the conversation is closed");
        require(page(p) == -1 && transcript(p) == null, "The conversation outlived its NPC");
    }

    /** Exactly one log line since the last clear, containing every part. */
    private static void requireLog(String... parts) {
        List<String> lines = new ArrayList<String>(logged);
        logged.clear();
        require(lines.size() == 1, "Expected exactly one 'Dialogue input' log line, got " + lines);
        boolean either = parts.length == 3 && parts[0].equals("refused: ");
        String line = lines.get(0);
        if (either) {
            require(line.contains(parts[0]) && (line.contains(parts[1]) || line.contains(parts[2])), "Log line: " + line);
            return;
        }
        for (String part : parts) require(line.toLowerCase(java.util.Locale.ROOT).contains(part.toLowerCase(java.util.Locale.ROOT)),
                "Log line '" + line + "' lacks '" + part + "'");
    }

    // ------------------------------------------------------------------ helpers

    private static boolean section(int number) {
        String only = System.getProperty("dialogfix.sections", "");
        if (only.isEmpty()) return true;
        for (String part : only.split(",")) if (part.trim().equals(String.valueOf(number))) return true;
        return false;
    }

    private static int[] concat(int[] a, int[] b) {
        int[] out = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }

    private static int indexOf(byte[] data, int value, int from) {
        for (int i = Math.max(0, from); i + 4 <= data.length; i++)
            if (((data[i] & 255) << 24 | (data[i + 1] & 255) << 16 | (data[i + 2] & 255) << 8 | (data[i + 3] & 255)) == value) return i;
        return -1;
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

    private static Native950TranscriptD transcript(Player p) {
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

    /** The last IF_SETTEXT for {@code interface:component} (or 5589 argument) captured since the last input. */
    private static String text(String key) {
        String found = null;
        for (String entry : texts) if (entry.startsWith(key + "=")) found = entry.substring(key.length() + 1);
        if (found == null) return "";
        return found.startsWith("<p=") && found.indexOf('>') > 0 ? found.substring(found.indexOf('>') + 1) : found;
    }

    private static String label(int index) { return text("script5589:" + (index + 2)); }

    private static void click(Native950ProductionThirdPassAcceptance.Fixture f, int index, int slot) {
        texts.clear();
        ByteBuf b = Unpooled.buffer(4);
        b.writeByte((CLICK_OPCODES[slot - 1] + f.clientCipher.getAsInt()) & 255);
        b.writeByte(0); b.writeByte(index >>> 8); b.writeByte(index + 128);
        f.send(b); inputs++;
        capture(f);
    }

    /** Dialogue opcode 101 exactly as the 950 client sends it for a static row (slot 65535). */
    private static void respond(Native950ProductionThirdPassAcceptance.Fixture f, int face, int component) {
        texts.clear();
        f.response(face, component); inputs++;
        capture(f);
    }

    /** The same frame with a dynamic slot, which no dialogue row sends. */
    private static void respondSlot(Native950ProductionThirdPassAcceptance.Fixture f, int face, int component, int slot) {
        texts.clear();
        ByteBuf b = Unpooled.buffer(7);
        b.writeByte((101 + f.clientCipher.getAsInt()) & 255);
        b.writeInt((face << 16) | component);
        b.writeByte(slot >>> 8); b.writeByte((slot & 255) + 128);
        f.send(b); inputs++;
        capture(f);
    }

    private static void tick(Native950ProductionThirdPassAcceptance.Fixture f) {
        try {
            f.input.beginTick(); f.player.processEntity(); f.player.processEntityUpdate(); f.input.afterMovement();
        } finally {
            f.channel.write(Native950Packets.tickEnd());
            capture(f);
            f.player.resetMasks();
        }
    }

    /** Decodes every outbound frame, keeping IF_SETTEXT text and 5589 arguments. */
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
                }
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
        if (id == 5589 && values.length > 0) optionCounts.add(Integer.valueOf(values[0]));
        for (int index = 0; index < values.length; index++) texts.add("script" + id + ":" + index + "=" + values[index]);
    }

    private static Native950ProductionThirdPassAcceptance.Fixture create() throws Exception {
        Native950ProductionThirdPassAcceptance.Fixture f = new Native950ProductionThirdPassAcceptance.Fixture();
        view = new Native950NpcView(null, null);
        Field field = Native950Interactions.class.getDeclaredField("npcView");
        field.setAccessible(true);
        field.set(f.input, view);
        move(f, 3219, 3222, 0);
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

    private static void despawn(NPC npc) {
        Native950World.getInstance().removeAuthoredNpc(npc);
        if (World.containsNPC(npc)) World.removeNative950Npc(npc);
    }

    static void require(boolean ok, String why) {
        if (!ok) throw new AssertionError(why);
        checks++;
    }
}
