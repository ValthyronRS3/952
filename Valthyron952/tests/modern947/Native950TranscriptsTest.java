package modern947;

import com.rs.game.player.client.Native950Transcripts;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** The harvested NPC transcript table, the format-3 parser, its branch validation and its guards. */
public final class Native950TranscriptsTest {

    // ------------------------------------------------------------------ the shipped table

    @Test
    public void harvestedTranscriptsAreLoaded() {
        assertTrue("expected several hundred NPC transcripts", Native950Transcripts.npcCount() > 1200);
        assertTrue("expected branching conversations", Native950Transcripts.branchingCount() > 400);
        assertTrue("expected identity-keyed conversations", Native950Transcripts.identityCount() > 50);
        assertTrue("expected guarded conversations", Native950Transcripts.guardedCount() > 20);
        List<String[]> lines = Native950Transcripts.lines("Aubury");
        assertNotNull(lines);
        assertFalse(lines.isEmpty());
        assertEquals("Aubury", lines.get(0)[0]);
        assertTrue(lines.get(0)[1].toLowerCase().contains("runes"));
    }

    @Test
    public void lookupIsCaseInsensitiveAndUnknownNamesAreAbsent() {
        assertTrue(Native950Transcripts.has("aubury"));
        assertFalse(Native950Transcripts.has("Definitely Not An Npc"));
        assertNull(Native950Transcripts.lines(null));
        assertNull(Native950Transcripts.conversation((String) null));
    }

    @Test
    public void everyShippedConversationRespectsTheBounds() {
        // The loader would have refused the resource otherwise; this spells the contract out.
        int checked = 0;
        for (String name : new String[] { "Aubury", "Gillie Groats", "Hans", "Doric", "Duke Horacio" }) {
            Native950Transcripts.Conversation conversation = Native950Transcripts.conversation(name);
            if (conversation == null) continue;
            assertTrue(name, conversation.depth() <= Native950Transcripts.MAX_DEPTH);
            assertTrue(name, conversation.nodeCount() <= Native950Transcripts.MAX_NODES);
            assertFalse(name + " has an empty opening", conversation.node(0).isEnd());
            for (int index = 0; index < Native950Transcripts.MAX_NODES; index++) {
                Native950Transcripts.Node node = conversation.node(index);
                assertTrue(node.lines.size() <= Native950Transcripts.MAX_LINES);
                assertTrue(node.options.size() <= Native950Transcripts.MAX_OPTION_ROWS);
                if (!node.options.isEmpty()) assertNotNull(node.prompt());
                for (Native950Transcripts.Line line : node.lines) {
                    assertFalse(line.speaker.trim().isEmpty());
                    assertFalse(line.text.trim().isEmpty());
                    assertTrue(line.text.length() <= Native950Transcripts.MAX_TEXT);
                }
                for (Native950Transcripts.Option option : node.options) {
                    assertTrue(option.target > index);
                    assertTrue(option.label.length() <= Native950Transcripts.MAX_LABEL);
                }
            }
            checked++;
        }
        assertTrue(checked >= 3);
    }

    @Test
    public void gillieGroatsBranchesTheWayTheWikiDoes() {
        // Transcript:Gillie Groats, "Talking to her": one greeting, four options, the last ends.
        Native950Transcripts.Conversation gillie = Native950Transcripts.conversation("Gillie Groats");
        assertNotNull(gillie);
        assertTrue(gillie.branching());
        Native950Transcripts.Node root = gillie.node(0);
        assertEquals(1, root.lines.size());
        assertEquals("Gillie Groats", root.lines.get(0).speaker);
        assertEquals(4, root.options.size());
        assertEquals("Who are you?", root.options.get(0).label);
        assertEquals("I'm fine, thanks.", root.options.get(3).label);
        assertTrue("the fourth option ends the conversation", gillie.node(root.options.get(3).target).isEnd());
        Native950Transcripts.Node who = gillie.node(root.options.get(0).target);
        assertEquals(4, who.lines.size());
        assertEquals("Player", who.lines.get(1).speaker);
        assertTrue(who.options.isEmpty());
    }

    /**
     * A speaker is matched against the conversation's own name, the NPC's name, {@link
     * Native950Transcripts#PLAYER} and the speaker table; a speaker that still carries the wiki's
     * colon ("Player:", "Daffyd:") matches none of them, so the line rendered as a plain
     * "Daffyd:: ..." message box with nobody's head. The wiki writes
     * {@code '''Player:&#123;&#123;anchor|wdym&#125;&#125;'''}, so the bold run does not end with
     * the colon and only the template strip exposes it.
     */
    @Test
    public void noShippedSpeakerCarriesATrailingColon() {
        List<String> bad = new ArrayList<String>();
        for (String key : Native950Transcripts.keys()) {
            Native950Transcripts.Conversation conversation = Native950Transcripts.conversation(key);
            for (int index = 0; index < Native950Transcripts.MAX_NODES; index++)
                for (Native950Transcripts.Line line : conversation.node(index).lines)
                    if (line.speaker.endsWith(":") && !bad.contains(line.speaker)) bad.add(line.speaker);
        }
        assertTrue("speakers that would render as 'Name:: line': " + bad, bad.isEmpty());
    }

    /**
     * The mute-name resolution ships as id-keyed conversations because the wiki has one page per
     * tavern: the seven Bartender identities this resolution covers (of the eight the placement
     * tables place, out of eighteen the 950 cache names "Bartender") are seven different
     * conversations, and a name-keyed table cannot say that.
     */
    @Test
    public void resolvedMuteIdentitiesAreKeyedByNpcId() {
        int found = 0, distinct = 0;
        List<String> openings = new ArrayList<String>();
        for (int id : new int[] { 731, 732, 735, 737, 738, 739 }) {
            Native950Transcripts.Conversation bartender = Native950Transcripts.conversation("id:" + id);
            if (bartender == null) continue;
            found++;
            assertNotNull("id " + id + " needs a mute-map row", Native950Transcripts.muteName(id));
            assertEquals("Bartender", Native950Transcripts.muteCacheName(id));
            String opening = bartender.node(0).lines.get(0).text;
            if (!openings.contains(opening)) { openings.add(opening); distinct++; }
        }
        assertTrue("expected several id-keyed Bartenders, found " + found, found >= 4);
        assertTrue("the Bartenders must not all share one conversation", distinct >= 3);
        assertNull("an unresolved id has no mute-map row", Native950Transcripts.muteName(999999));
    }

    @Test
    public void thirdPartySpeakersResolveOnlyWhenTheTableNamesThem() {
        assertTrue("expected a speaker table", Native950Transcripts.speakerCount() > 10);
        assertEquals(-1, Native950Transcripts.speakerNpc("Definitely Not An Npc"));
        assertEquals(-1, Native950Transcripts.speakerNpc(null));
    }

    @Test
    public void anNpcWithoutARegisteredDialogueIsNotTreatedAsHandBuilt() {
        // The registry is populated by the bootstrap scan, which a unit test does not run; the
        // contract here is only that an unknown name is not claimed as hand-built content.
        assertFalse(Native950Transcripts.handBuilt("Definitely Not An Npc"));
        assertTrue("null names are never safe to override", Native950Transcripts.handBuilt(null));
    }

    @Test
    public void talkLabelsAreRecognisedExactly() {
        assertTrue(Native950Transcripts.isTalkOption("Talk to"));
        assertTrue(Native950Transcripts.isTalkOption("Talk-to"));
        assertTrue(Native950Transcripts.isTalkOption("talk"));
        assertFalse(Native950Transcripts.isTalkOption("Trade"));
        assertFalse(Native950Transcripts.isTalkOption("Talk-to-later"));
        assertFalse(Native950Transcripts.isTalkOption(null));
    }

    // ------------------------------------------------------------------ the parser

    private static Map<String, Native950Transcripts.Conversation> parse(String... rows) {
        return Native950Transcripts.parse(Arrays.asList(rows));
    }

    @Test
    public void formatOneRowsStillLoadAsTheOpening() {
        Map<String, Native950Transcripts.Conversation> table = parse(
                "# comment", "", "Old Npc\tOld Npc\tHello there.", "Old Npc\tPlayer\tHi.");
        Native950Transcripts.Conversation c = table.get("old npc");
        assertNotNull(c);
        assertEquals(2, c.node(0).lines.size());
        assertEquals("Player", c.node(0).lines.get(1).speaker);
        assertFalse(c.branching());
        assertEquals(0, c.depth());
    }

    @Test
    public void formatTwoBuildsATreeWithDefaultsAndEndings() {
        Map<String, Native950Transcripts.Conversation> table = parse(
                "#format=2",
                "Npc\t0\tNpc\tHello.",
                "Npc\t0\t*\tWho are you?\t1",
                "Npc\t0\t*\tBye.\t2",
                "Npc\t1\tNpc\tI am Npc.",
                "Npc\t1\t?\tAnd?",
                "Npc\t1\t*\tWhere are we?\t3",
                "Npc\t3\tNpc\tHere.\r");
        Native950Transcripts.Conversation c = table.get("npc");
        assertNotNull(c);
        assertEquals("a node with options but no prompt row uses the default title",
                Native950Transcripts.DEFAULT_PROMPT, c.node(0).prompt());
        assertEquals("And?", c.node(1).prompt());
        assertTrue("an undeclared target is an ending", c.node(2).isEnd());
        assertEquals("Here.", c.node(3).lines.get(0).text);
        assertEquals(2, c.depth());
        assertEquals(3, c.optionCount());
        assertEquals(3, c.lineCount());
        assertTrue(c.node(199).isEnd());
        assertTrue(c.node(-1).isEnd());
    }

    private static void refused(String why, String... rows) {
        try { parse(rows); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage(), expected.getMessage().startsWith("row ")); return; }
        fail("accepted " + why);
    }

    @Test
    public void invalidRowsRefuseTheWholeTable() {
        refused("a two-column row", "Npc\tHello.");
        refused("a seven-column row", "Npc\t0\tNpc\tHello.\t1\t0.0:else\tx");
        refused("an empty name", "\t0\tNpc\tHello.");
        refused("an empty speaker", "Npc\t0\t\tHello.");
        refused("an empty text", "Npc\t0\tNpc\t ");
        refused("a non-numeric node", "Npc\tzero\tNpc\tHello.");
        refused("a node past the cap", "Npc\t" + Native950Transcripts.MAX_NODES + "\tNpc\tHello.");
        refused("a line row with a target", "Npc\t0\tNpc\tHello.\t1");
        refused("a prompt row with a target", "Npc\t0\tNpc\tHello.", "Npc\t0\t?\tPick\t1");
        refused("a control character", "Npc\t0\tNpc\tHel" + (char) 1 + "lo.");
        refused("a character outside Latin-1", "Npc\t0\tNpc\tHello " + (char) 0x2014 + " there.");
        refused("a non-numeric identity key", "id:x\t0\tNpc\tHello.");
        refused("an identity key outside the id range", "id:70000\t0\tNpc\tHello.");
        char[] longText = new char[Native950Transcripts.MAX_TEXT + 1];
        Arrays.fill(longText, 'a');
        refused("text past the length cap", "Npc\t0\tNpc\t" + new String(longText));
    }

    @Test
    public void branchValidationIsStrict() {
        refused("a backward target", "Npc\t0\tNpc\tHello.", "Npc\t1\t*\tBack\t0");
        refused("a self target", "Npc\t0\tNpc\tHello.", "Npc\t0\t*\tLoop\t0");
        refused("a target of zero", "Npc\t0\tNpc\tHello.", "Npc\t0\t*\tHome\t0");
        refused("a target past the cap", "Npc\t0\tNpc\tHello.", "Npc\t0\t*\tFar\t" + Native950Transcripts.MAX_NODES);
        refused("an option without a target", "Npc\t0\tNpc\tHello.", "Npc\t0\t*\tNo target");
        refused("two options into one node", "Npc\t0\tNpc\tHello.", "Npc\t0\t*\tA\t1", "Npc\t0\t*\tB\t1");
        refused("a prompt with no options", "Npc\t0\tNpc\tHello.", "Npc\t0\t?\tPick");
        refused("two prompts", "Npc\t0\tNpc\tHello.", "Npc\t0\t?\tPick", "Npc\t0\t?\tAgain", "Npc\t0\t*\tA\t1");
        refused("an unreachable node", "Npc\t0\tNpc\tHello.", "Npc\t5\tNpc\tOrphan.");
        refused("a missing opening", "Npc\t1\tNpc\tNo root.");
        char[] longLabel = new char[Native950Transcripts.MAX_LABEL + 1];
        Arrays.fill(longLabel, 'b');
        refused("a label past the cap", "Npc\t0\tNpc\tHello.", "Npc\t0\t*\t" + new String(longLabel) + "\t1");
        List<String> six = new ArrayList<String>();
        six.add("Npc\t0\tNpc\tHello.");
        for (int i = 1; i <= Native950Transcripts.MAX_OPTIONS + 1; i++) six.add("Npc\t0\t*\tOption " + i + "\t" + i);
        refused("six options on one page - interface 1188 has five option rows", six.toArray(new String[0]));
        List<String> deep = new ArrayList<String>();
        deep.add("Npc\t0\tNpc\tHello.");
        for (int level = 0; level <= Native950Transcripts.MAX_DEPTH; level++) {
            deep.add("Npc\t" + level + "\t*\tDeeper\t" + (level + 1));
            deep.add("Npc\t" + (level + 1) + "\tNpc\tLevel " + (level + 1) + ".");
        }
        refused("an option page past the depth cap", deep.toArray(new String[0]));
        List<String> many = new ArrayList<String>();
        for (int i = 0; i <= Native950Transcripts.MAX_LINES; i++) many.add("Npc\t0\tNpc\tLine " + i + ".");
        refused("too many lines on one node", many.toArray(new String[0]));
    }

    @Test
    public void namesDifferingOnlyByCaseAreRefused() {
        // Lookup is case-insensitive, so a second spelling would merge into one doubled conversation;
        // the cache names both a "Pillory guard" and a "Pillory Guard".
        refused("two spellings of one name", "Pillory Guard\t0\tPillory guard\tHi.", "Pillory guard\t0\tPillory guard\tHi.");
        assertEquals("the speaker's case is free", 1, parse("Npc\t0\tNpc\tHello.", "Npc\t0\tnpc\tAgain.").size());
        Native950Transcripts.Conversation guard = Native950Transcripts.conversation("Pillory guard");
        assertNotNull(guard);
        assertEquals("the shipped opening plays once, not twice", 7, guard.node(0).lines.size());
    }

    @Test
    public void depthUpToTheCapIsAccepted() {
        List<String> deep = new ArrayList<String>();
        deep.add("Npc\t0\tNpc\tHello.");
        for (int level = 0; level < Native950Transcripts.MAX_DEPTH; level++) {
            deep.add("Npc\t" + level + "\t*\tDeeper\t" + (level + 1));
            deep.add("Npc\t" + (level + 1) + "\tNpc\tLevel " + (level + 1) + ".");
        }
        Native950Transcripts.Conversation c = Native950Transcripts.parse(deep).get("npc");
        assertNotNull(c);
        assertEquals(Native950Transcripts.MAX_DEPTH, c.depth());
        assertEquals(Native950Transcripts.MAX_DEPTH + 1, c.nodeCount());
    }

    @Test
    public void tableSizeIsHardCapped() {
        List<String> rows = new ArrayList<String>();
        for (int i = 0; i <= Native950Transcripts.MAX_NPCS; i++) rows.add("Npc " + i + "\t0\tNpc " + i + "\tHi.");
        refused("too many NPCs", rows.toArray(new String[0]));
        rows.clear();
        for (int i = 0; i <= Native950Transcripts.MAX_ROWS; i++) rows.add("Npc " + (i % 100) + "\t0\tNpc\tHi " + i + ".");
        refused("too many rows", rows.toArray(new String[0]));
        assertTrue(Native950Transcripts.parse(Collections.<String>emptyList()).isEmpty());
    }

    // ------------------------------------------------------------------ conditions and guards

    /** A {@link Native950Transcripts.State} a test can dictate. */
    private static final class Fake implements Native950Transcripts.State {
        int quest, level, coins, free, pouch, wearing;
        Fake(int quest, int level, int coins, int free) { this.quest = quest; this.level = level; this.coins = coins; this.free = free; }
        Fake pouch(int amount) { this.pouch = amount; return this; }
        /** The one item id this character is wearing, or 0 for none. */
        Fake wearing(int itemId) { this.wearing = itemId; return this; }
        @Override public int questStatus(int key) { return quest; }
        @Override public int level(int skill) { return level; }
        @Override public int carrying(int itemId) { return itemId == 995 ? coins : 0; }
        @Override public int freeSlots() { return free; }
        @Override public int money() { return coins + pouch; }
        @Override public int equipped(int itemId) { return wearing != 0 && wearing == itemId ? 1 : 0; }
    }

    @Test
    public void conditionsEvaluateEngineStateOnly() {
        assertTrue(Native950Transcripts.Condition.parse("quest=1=2").matches(new Fake(2, 1, 0, 0)));
        assertFalse(Native950Transcripts.Condition.parse("quest=1=2").matches(new Fake(1, 1, 0, 0)));
        assertTrue(Native950Transcripts.Condition.parse("quest=1=01").matches(new Fake(0, 1, 0, 0)));
        assertTrue(Native950Transcripts.Condition.parse("quest=1=01").matches(new Fake(1, 1, 0, 0)));
        assertFalse(Native950Transcripts.Condition.parse("quest=1=01").matches(new Fake(2, 1, 0, 0)));
        assertTrue(Native950Transcripts.Condition.parse("level=15=ge=31").matches(new Fake(0, 31, 0, 0)));
        assertFalse(Native950Transcripts.Condition.parse("level=15=ge=31").matches(new Fake(0, 30, 0, 0)));
        assertTrue(Native950Transcripts.Condition.parse("level=15=lt=31").matches(new Fake(0, 30, 0, 0)));
        assertTrue(Native950Transcripts.Condition.parse("carry=995=120000").matches(new Fake(0, 1, 120000, 0)));
        assertFalse(Native950Transcripts.Condition.parse("carry=995=120000").matches(new Fake(0, 1, 119999, 0)));
        assertTrue(Native950Transcripts.Condition.parse("lack=995=120000").matches(new Fake(0, 1, 119999, 0)));
        assertTrue(Native950Transcripts.Condition.parse("space=2").matches(new Fake(0, 1, 0, 2)));
        assertFalse(Native950Transcripts.Condition.parse("space=2").matches(new Fake(0, 1, 0, 1)));
        assertTrue(Native950Transcripts.Condition.parse("full=2").matches(new Fake(0, 1, 0, 1)));
        assertFalse("else never wins a direct test",
                Native950Transcripts.Condition.parse("else").matches(new Fake(2, 99, 99, 28)));
    }

    private static void badCondition(String text) {
        try { Native950Transcripts.Condition.parse(text); }
        catch (IllegalArgumentException expected) { return; }
        fail("accepted condition '" + text + "'");
    }

    @Test
    public void malformedConditionsAreRefused() {
        badCondition("");
        badCondition("quest=1");
        badCondition("quest=1=3");
        badCondition("quest=1=012");           // always true, so it is not a condition at all
        badCondition("quest=1=11");
        badCondition("quest=0=2");
        badCondition("level=99=ge=5");
        badCondition("level=15=eq=5");
        badCondition("level=15=ge=121");
        badCondition("space=0");
        badCondition("space=29");
        badCondition("carry=995");
        badCondition("carry=995=0");
        badCondition("money=0");
        badCondition("money=");
        badCondition("money=100=2");
        badCondition("poor=-1");
        badCondition("equip=");
        badCondition("equip=6465=1");
        badCondition("unequip=nope");
        badCondition("hungry=1");
        refused("a malformed guard", "Npc\t0\tNpc\tHi.\t\tnot-a-guard");
        refused("a guard with an unknown condition", "Npc\t0\tNpc\tHi.\t\t0.0:hungry=1");
        refused("a guard group past the cap", "Npc\t0\tNpc\tHi.\t\t" + Native950Transcripts.MAX_GROUPS + ".0:else");
        refused("a guard variant past the cap", "Npc\t0\tNpc\tHi.\t\t0." + Native950Transcripts.MAX_VARIANTS + ":else");
        refused("two conditions on one variant",
                "Npc\t0\tNpc\tA.\t\t0.0:space=1", "Npc\t0\tNpc\tB.\t\t0.0:space=2");
        refused("a group that skips a variant",
                "Npc\t0\tNpc\tA.\t\t0.0:space=1", "Npc\t0\tNpc\tB.\t\t0.2:space=2");
        refused("an else that is not the last variant",
                "Npc\t0\tNpc\tA.\t\t0.0:else", "Npc\t0\tNpc\tB.\t\t0.1:space=1");
    }

    @Test
    public void theFirstMatchingVariantIsTheOneThatPlays() {
        Native950Transcripts.Conversation c = parse(
                "Npc\t0\tNpc\tAlways.",
                "Npc\t0\tNpc\tRich.\t\t0.0:carry=995=100",
                "Npc\t0\tNpc\tPoor.\t\t0.1:else").get("npc");
        assertNotNull(c);
        assertEquals("the raw node keeps every alternative", 3, c.node(0).lines.size());
        assertTrue(c.node(0).guarded());
        assertEquals(2, c.guardCount());
        List<Native950Transcripts.Line> rich = c.resolve(new Fake(0, 1, 100, 28)).node(0).lines;
        assertEquals(2, rich.size());
        assertEquals("Always.", rich.get(0).text);
        assertEquals("Rich.", rich.get(1).text);
        List<Native950Transcripts.Line> poor = c.resolve(new Fake(0, 1, 99, 28)).node(0).lines;
        assertEquals(2, poor.size());
        assertEquals("Poor.", poor.get(1).text);
    }

    @Test
    public void aGroupWithNoMatchAndNoElsePlaysNothing() {
        Native950Transcripts.Conversation c = parse(
                "Npc\t0\tNpc\tAlways.",
                "Npc\t0\tNpc\tDone.\t\t0.0:quest=1=2",
                "Npc\t0\tNpc\tStarted.\t\t0.1:quest=1=1").get("npc");
        assertNotNull(c);
        assertEquals(1, c.resolve(new Fake(0, 1, 0, 28)).node(0).lines.size());
        assertEquals(2, c.resolve(new Fake(1, 1, 0, 28)).node(0).lines.size());
        assertEquals("Done.", c.resolve(new Fake(2, 1, 0, 28)).node(0).lines.get(1).text);
    }

    /** A conversation whose whole opening is conditional says nothing rather than the wrong thing. */
    @Test
    public void anOpeningThatResolvesToNothingIsSilent() {
        Native950Transcripts.Conversation c = parse(
                "Npc\t0\tNpc\tOnly after the quest.\t\t0.0:quest=1=2").get("npc");
        assertNotNull(c);
        assertTrue(c.resolve(new Fake(0, 1, 0, 28)).silent());
        assertFalse(c.resolve(new Fake(2, 1, 0, 28)).silent());
    }

    /**
     * The quest-starting option round 1 had to drop: a guarded option appears only while its own
     * condition holds, so a quest giver offers it before the quest and not after.
     */
    @Test
    public void aGuardedOptionAppearsOnlyWhileItsConditionHolds() {
        Native950Transcripts.Conversation c = parse(
                "Npc\t0\tNpc\tHello.",
                "Npc\t0\t?\tWhat do you want?",
                "Npc\t0\t*\tI'll help you.\t1\t1.0:quest=1=01",
                "Npc\t0\t*\tNothing, thanks.\t2",
                "Npc\t1\tNpc\tThank you!").get("npc");
        assertNotNull(c);
        assertEquals(2, c.node(0).options.size());
        Native950Transcripts.Page before = c.resolve(new Fake(0, 1, 0, 28)).node(0);
        assertEquals(2, before.options.size());
        assertEquals("What do you want?", before.prompt);
        Native950Transcripts.Page after = c.resolve(new Fake(2, 1, 0, 28)).node(0);
        assertEquals(1, after.options.size());
        assertEquals("Nothing, thanks.", after.options.get(0).label);
    }

    /** Guarded alternatives never show together, so the five-row client limit is per resolution. */
    @Test
    public void optionWidthIsCheckedAgainstTheWidestResolution() {
        List<String> rows = new ArrayList<String>();
        rows.add("Npc\t0\tNpc\tHello.");
        for (int i = 1; i <= 5; i++) rows.add("Npc\t0\t*\tA" + i + "\t" + i + "\t0.0:space=1");
        for (int i = 6; i <= 10; i++) rows.add("Npc\t0\t*\tB" + i + "\t" + i + "\t0.1:full=1");
        Native950Transcripts.Conversation c = Native950Transcripts.parse(rows).get("npc");
        assertNotNull("ten option rows in two five-option variants fit", c);
        assertEquals(10, c.node(0).options.size());
        assertEquals(5, c.resolve(new Fake(0, 1, 0, 28)).node(0).options.size());
        assertEquals(5, c.resolve(new Fake(0, 1, 0, 0)).node(0).options.size());
        rows.add("Npc\t0\t*\tC\t11");
        refused("a sixth option that can show beside a five-option variant", rows.toArray(new String[0]));
    }

    /**
     * The wiki's "one of the following is chosen randomly" lists are carried as an {@code any}
     * group and DRAWN at resolution, which is what the game does - not filtered, and not reduced
     * to their first line.
     */
    @Test
    public void randomVariantsAreDrawnOnePerResolution() {
        Native950Transcripts.Conversation c = parse(
                "Npc\t0\tNpc\tAlways.",
                "Npc\t0\tNpc\tA.\t\t0.0:any",
                "Npc\t0\tNpc\tB.\t\t0.1:any",
                "Npc\t0\tNpc\tC.\t\t0.2:any").get("npc");
        assertNotNull(c);
        assertEquals(4, c.node(0).lines.size());
        List<String> drawn = new ArrayList<String>();
        for (int draw = 0; draw < 200; draw++) {
            List<Native950Transcripts.Line> lines = c.resolve(new Fake(0, 1, 0, 28)).node(0).lines;
            assertEquals("exactly one of the alternatives plays", 2, lines.size());
            assertEquals("Always.", lines.get(0).text);
            assertTrue(Arrays.asList("A.", "B.", "C.").contains(lines.get(1).text));
            if (!drawn.contains(lines.get(1).text)) drawn.add(lines.get(1).text);
        }
        assertEquals("200 draws over three alternatives must hit all three", 3, drawn.size());
    }

    @Test
    public void randomGroupsHaveTheirOwnRules() {
        refused("a random group mixed with a condition",
                "Npc\t0\tNpc\tA.\t\t0.0:any", "Npc\t0\tNpc\tB.\t\t0.1:space=1");
        List<String> many = new ArrayList<String>();
        for (int i = 0; i < Native950Transcripts.MAX_ANY_VARIANTS; i++)
            many.add("Npc\t0\tNpc\tLine " + i + ".\t\t0." + i + ":any");
        assertNotNull("a full-width random group loads", Native950Transcripts.parse(many).get("npc"));
        many.add("Npc\t0\tNpc\tOne too many.\t\t0." + Native950Transcripts.MAX_ANY_VARIANTS + ":any");
        refused("a random group past its bound", many.toArray(new String[0]));
        List<String> nine = new ArrayList<String>();
        for (int i = 0; i <= Native950Transcripts.MAX_VARIANTS; i++)
            nine.add("Npc\t0\tNpc\tLine " + i + ".\t\t0." + i + ":space=" + (i + 1));
        refused("more conditional variants than a group may carry", nine.toArray(new String[0]));
    }

    @Test
    public void theShippedTableCarriesTheWikisRandomGreetings() {
        // Transcript:Menaphite citizen, "With low reputation, or before completing Jack of Spades":
        // twelve greetings the game picks between. Round 1 shipped none of them (the page held no
        // unconditional bullet at all, so the whole name was mute).
        Native950Transcripts.Conversation citizen = Native950Transcripts.conversation("Menaphite citizen");
        assertNotNull(citizen);
        assertEquals(12, citizen.node(0).lines.size());
        assertTrue(citizen.node(0).guarded());
        List<String> drawn = new ArrayList<String>();
        for (int draw = 0; draw < 200; draw++) {
            List<Native950Transcripts.Line> lines = citizen.resolve(new Fake(0, 1, 0, 28)).node(0).lines;
            assertEquals(1, lines.size());
            if (!drawn.contains(lines.get(0).text)) drawn.add(lines.get(0).text);
        }
        assertTrue("the draw must range over the greetings, saw " + drawn.size(), drawn.size() >= 8);
    }

    /**
     * Guards decide what plays, so they could in principle decide that NOTHING plays. The shipped
     * table is generated so that they do not: a merged section group always has either an
     * exhaustive set of conditions or an unconditional {@code else} default.
     */
    @Test
    public void noShippedConversationFallsSilentForTheseCharacters() {
        Native950Transcripts.State[] characters = {
                new Fake(0, 1, 0, 28),          // a brand new character
                new Fake(1, 50, 1000, 14),      // mid-game, half a backpack, some coins
                new Fake(2, 99, 10000000, 0),   // every quest done, maxed, rich, full backpack
                new Fake(0, 1, 0, 28).pouch(10000000),   // broke backpack, rich pouch
                new Fake(1, 50, 0, 14).wearing(6465),    // wearing the item a guard asks about
        };
        List<String> silent = new ArrayList<String>();
        for (String key : Native950Transcripts.keys())
            for (Native950Transcripts.State state : characters)
                if (Native950Transcripts.conversation(key).resolve(state).silent() && !silent.contains(key))
                    silent.add(key);
        assertTrue("conversations that resolve to nothing: " + silent, silent.isEmpty());
    }

    // ------------------------------------------------------------------ round 3

    /**
     * The money guard counts the backpack AND the money pouch, which is what
     * {@code Player.hasMoney} means and what {@code ShopViewer.buy} spends. Round 2's coin guard
     * was {@code carry=995}, i.e. the backpack alone, so a player carrying 10,000 coins in the
     * pouch was shown the "you haven't got enough" branch. This test fails on that guard.
     */
    @Test
    public void moneyCountsTheBackpackAndThePouch() {
        Fake pouchOnly = new Fake(0, 1, 0, 28).pouch(150);
        assertTrue(Native950Transcripts.Condition.parse("money=100").matches(pouchOnly));
        assertFalse(Native950Transcripts.Condition.parse("poor=100").matches(pouchOnly));
        assertFalse("the round-2 guard could not see the pouch, which is why it was replaced",
                Native950Transcripts.Condition.parse("carry=995=100").matches(pouchOnly));
        Fake split = new Fake(0, 1, 60, 28).pouch(60);
        assertTrue("60 in the backpack and 60 in the pouch buys a 100-coin service",
                Native950Transcripts.Condition.parse("money=100").matches(split));
        Fake broke = new Fake(0, 1, 30, 28).pouch(30);
        assertTrue(Native950Transcripts.Condition.parse("poor=100").matches(broke));
        assertFalse(Native950Transcripts.Condition.parse("money=100").matches(broke));
        assertFalse("no coins anywhere", Native950Transcripts.Condition.parse("money=1").matches(new Fake(0, 1, 0, 28)));
    }

    @Test
    public void equipmentGuardsReadTheEquipmentNotTheBackpack() {
        Fake wearing = new Fake(0, 1, 0, 28).wearing(6465);
        assertTrue(Native950Transcripts.Condition.parse("equip=6465").matches(wearing));
        assertFalse(Native950Transcripts.Condition.parse("unequip=6465").matches(wearing));
        assertTrue("a different item is not this one",
                Native950Transcripts.Condition.parse("unequip=4202").matches(wearing));
        Fake bare = new Fake(0, 1, 0, 28);
        assertTrue(Native950Transcripts.Condition.parse("unequip=6465").matches(bare));
        assertFalse(Native950Transcripts.Condition.parse("equip=6465").matches(bare));
    }

    /**
     * Every item id a shipped guard names is declared in {@code dialogue-items-950.tsv} with the
     * cache name the resolution depended on; the loader refuses the table otherwise, and
     * {@code verifyCacheBindings()} re-checks each name against the running cache at startup.
     */
    @Test
    public void everyShippedItemGuardIsBackedByTheItemTable() {
        int guards = 0;
        for (String key : Native950Transcripts.keys()) {
            Native950Transcripts.Conversation conversation = Native950Transcripts.conversation(key);
            for (int node = 0; node < Native950Transcripts.MAX_NODES; node++)
                for (Native950Transcripts.Line line : conversation.node(node).lines) {
                    if (line.guard == null) continue;
                    Native950Transcripts.Condition.Kind kind = line.guard.condition.kind;
                    if (kind != Native950Transcripts.Condition.Kind.CARRY
                            && kind != Native950Transcripts.Condition.Kind.LACK
                            && kind != Native950Transcripts.Condition.Kind.EQUIP
                            && kind != Native950Transcripts.Condition.Kind.UNEQUIP) continue;
                    guards++;
                    assertNotNull(key + " guard " + line.guard + " has no dialogue-items-950.tsv row",
                            Native950Transcripts.itemCacheName(line.guard.condition.subject));
                }
        }
        assertTrue("expected shipped item guards, found " + guards, guards > 0);
        assertTrue("expected a small pinned item table", Native950Transcripts.itemCount() > 0);
        assertEquals("every declared item is pinned",
                Native950Transcripts.itemCount(), Native950Transcripts.pinnedItemCount());
    }

    /**
     * {@code MAX_LINES} bounds what one player is SHOWN, not the row count: a thirty-alternative
     * random greeting list is thirty rows of which exactly one ever plays.
     */
    @Test
    public void theLineBoundIsCheckedAgainstTheWidestResolution() {
        List<String> wide = new ArrayList<String>();
        for (int variant = 0; variant < 20; variant++)
            for (int line = 0; line < 5; line++)
                wide.add("Npc\t0\tNpc\tLine " + variant + "." + line + "\t\t0." + variant + ":any");
        Native950Transcripts.Conversation conversation =
                Native950Transcripts.parse(wide).get("npc");
        assertEquals(100, conversation.node(0).lines.size());
        assertEquals("one variant of the group plays", 5,
                conversation.resolve(new Fake(0, 1, 0, 28)).node(0).lines.size());
        List<String> tall = new ArrayList<String>();
        for (int line = 0; line <= Native950Transcripts.MAX_LINES; line++)
            tall.add("Npc\t0\tNpc\tLine " + line);
        refused("more unguarded lines than one player may be shown",
                tall.toArray(new String[0]));
    }

    /**
     * The wiki announces most random greeting lists with a line that is NOT a bullet
     * ({@code ''One of the following dialogues plays at random:''}), which round 2's harvester
     * dropped along with the whole page: the twenty-one Canifis townsfolk were counted mute
     * although {@code Transcript:Zoja} and its siblings exist. This test fails on the round-2 table.
     */
    @Test
    public void theWikisItalicRandomListsAreShipped() {
        String[] canifis = { "Zoja", "Yuri", "Nikolai", "Vera", "Milla", "Lev", "Ksenia", "Liliya",
                "Sofiya", "Svetlana", "Yadviga", "Nikita", "Alexis", "Boris", "Eduard", "Galina",
                "Georgy", "Imre", "Irina", "Jeroen", "Joseph" };
        for (String name : canifis) {
            Native950Transcripts.Conversation conversation = Native950Transcripts.conversation(name);
            assertNotNull(name + " should speak", conversation);
            int alternatives = 0;
            for (Native950Transcripts.Line line : conversation.node(0).lines)
                if (line.guard != null && line.guard.condition.kind == Native950Transcripts.Condition.Kind.ANY)
                    alternatives = Math.max(alternatives, line.guard.variant + 1);
            assertTrue(name + " should draw one of several greetings, saw " + alternatives, alternatives >= 8);
        }
        // and the draw really varies
        Native950Transcripts.Conversation zoja = Native950Transcripts.conversation("Zoja");
        List<String> drawn = new ArrayList<String>();
        for (int i = 0; i < 400; i++) {
            List<Native950Transcripts.Line> lines = zoja.resolve(new Fake(0, 1, 0, 28)).node(0).lines;
            assertFalse("a drawn greeting is never empty", lines.isEmpty());
            if (!drawn.contains(lines.get(0).text)) drawn.add(lines.get(0).text);
        }
        assertTrue("the draw must range over the greetings, saw " + drawn.size(), drawn.size() >= 8);
    }

    /**
     * The wiki also writes an option page as PLAIN bullets - "* Select an option" over
     * "** Yes, I'll sell you all my cabbages." and "** No, I will keep my cabbbages." - instead of
     * {@code {{Tselect}}}/{@code {{Topt}}}. Round 3's editorial-label rule lifted every branch of
     * such a menu into the node, so the shipped Lunderwin, Jukat and Bow and Arrow salesman
     * conversations made the player accept AND refuse the same offer in one run, which is a
     * conversation the wiki never describes. Sibling labels that each carry speech are dropped
     * again instead, so this test fails on the table that lifted them.
     *
     * <p>Round 6 reads such a menu as the option page it is (the "Select an option" line settles
     * it), so both branches now exist - in DIFFERENT nodes, one per option. The invariant this test
     * protects is unchanged and is now checked per node: no single run (one node's lines) plays both
     * branches. It still fails on the round-3 verification table that lifted them into one node.
     */
    @Test
    public void aPlainBulletOptionMenuIsNeverFlattenedIntoOneRun() {
        String[][] exclusive = {
                { "Lunderwin", "Yes, I'll sell you all my cabbages.", "No, I will keep my cabbbages." },
                { "Jukat", "Yes, please!", "No thanks, I'm just browsing." },
                { "Bow and Arrow salesman", "Yes please.", "No thanks." },
        };
        for (String[] row : exclusive) {
            Native950Transcripts.Conversation conversation = Native950Transcripts.conversation(row[0]);
            assertNotNull(row[0] + " should still speak the opening the wiki gives it", conversation);
            for (int node = 0; node < Native950Transcripts.MAX_NODES; node++) {
                List<String> spoken = new ArrayList<String>();
                for (Native950Transcripts.Line line : conversation.node(node).lines) spoken.add(line.text);
                assertFalse(row[0] + " node " + node + " plays both branches of one menu: " + spoken,
                        spoken.contains(row[1]) && spoken.contains(row[2]));
            }
        }
        // ... and the menu itself is now offered: Lunderwin's two answers are two options.
        List<String> labels = new ArrayList<String>();
        for (Native950Transcripts.Option option : Native950Transcripts.conversation("Lunderwin").node(0).options) labels.add(option.label);
        assertTrue("Lunderwin's plain-bullet menu: " + labels,
                labels.contains("Yes, I'll sell you all my cabbages.") && labels.contains("No, I will keep my cabbbages."));
    }

    // ------------------------------------------------------------------ round 6

    /** The section a player meets first (TOP50 r6 dialogue): the Duke's current menu, not 2013's. */
    @Test
    public void theDukeSpeaksHisCurrentSection() {
        Native950Transcripts.Conversation duke = Native950Transcripts.conversation("Duke Horacio");
        List<String> labels = new ArrayList<String>(), spoken = new ArrayList<String>();
        for (Native950Transcripts.Option option : duke.node(0).options) labels.add(option.label);
        for (int node = 0; node < Native950Transcripts.MAX_NODES; node++)
            for (Native950Transcripts.Line line : duke.node(node).lines) spoken.add(line.text);
        assertTrue(labels.toString(), labels.contains("Have you any quests for me?") && labels.contains("Where can I find money?"));
        assertFalse("the Battle-of-Lumbridge menu is historical: " + labels,
                labels.contains("What happened to the castle?") || labels.contains("[World Event] Discuss the castle"));
        assertTrue(spoken.contains("No, all is well."));
    }

    /**
     * Transcript:Hans, "Talk about something else": the plain-bullet menu is an option page. Round 7
     * (dialogfix): it carries the wiki's fifth option, "I wondered what happened to the castle?", whose
     * era variants are the Battle of Lumbridge / Rebuildathon: a new character hears the "After the
     * Lumbridge Rebuildathon" answer and its own menu, whose {{Tact|below}} option is the same-labelled
     * option of the enclosing page.
     */
    @Test
    public void hansTalkAboutSomethingElseIsTheWikisFiveOptionMenu() {
        Native950Transcripts.Conversation hans = Native950Transcripts.conversation("Hans");
        Native950Transcripts.Option talk = null;
        for (Native950Transcripts.Option option : hans.node(0).options) if (option.label.equals("Talk about something else.")) talk = option;
        assertNotNull(talk);
        Native950Transcripts.Node branch = hans.node(talk.target);
        assertEquals("Hello. What are you doing here?", branch.lines.get(0).text);
        List<String> labels = new ArrayList<String>();
        for (Native950Transcripts.Option option : branch.options) labels.add(option.label);
        assertEquals(Arrays.asList("I'm looking for whoever is in charge of this place.",
                "I have come to kill everyone in this castle!", "I don't know. I'm lost. Where am I?",
                "I wondered what happened to the castle?", "Have you been here as long as me?"), labels);
        Native950Transcripts.View view = hans.resolve(new Fake(0, 1, 0, 28));
        Native950Transcripts.Page castle = view.node(branch.options.get(3).target);
        assertEquals(2, castle.lines.size());
        assertTrue(castle.lines.get(0).text.startsWith("It did take a battering recently. Saradomin and Zamorak themselves"));
        assertEquals("Still, never in all my years did I expect to see this happen to the castle!", castle.lines.get(1).text);
        assertEquals(2, castle.options.size());
        assertEquals("Have you been here as long as me?", castle.options.get(0).label);
        assertEquals("I'll go and have a look then!", castle.options.get(1).label);
        assertTrue("the castle menu's second option is an ending", view.node(castle.options.get(1).target).isEnd());
        Native950Transcripts.Page again = view.node(castle.options.get(0).target);
        Native950Transcripts.Page original = view.node(branch.options.get(4).target);
        assertEquals(original.lines.size(), again.lines.size());
        for (int i = 0; i < again.lines.size(); i++) assertEquals(original.lines.get(i).text, again.lines.get(i).text);
        for (Native950Transcripts.Line line : castle.lines)
            assertFalse(line.text, line.text.contains("battle going on just outside") || line.text.contains("Foreman George"));
    }

    /**
     * Round 7 (dialogfix): no page of Hans's conversation offers a new character a ONE-row menu except
     * the opening, which the runtime passes straight through (Native950TranscriptD); the client has no
     * one-row layout (script 3882).
     */
    @Test
    public void hansOpeningIsTheOnlyOneOptionPageAndItIsPassedThrough() {
        Native950Transcripts.View view = Native950Transcripts.conversation("Hans").resolve(new Fake(0, 1, 0, 28));
        assertEquals(1, view.node(0).options.size());
        assertTrue(com.rs.game.player.dialogue.impl.Native950TranscriptD.advancesWithoutAsking(view, view.node(0).options.get(0)));
        for (int node = 1; node < Native950Transcripts.MAX_NODES; node++)
            assertTrue("node " + node, view.node(node).options.size() != 1);
    }

    /** Men and women: the wiki's random-interaction pools, never the THING scene or the drunk. */
    @Test
    public void menAndWomenDrawFromTheirRandomPools() {
        Native950Transcripts.Conversation man = Native950Transcripts.conversation("Man");
        Native950Transcripts.Conversation lumbridgeMan = Native950Transcripts.conversation("id:7873");
        Native950Transcripts.Conversation woman = Native950Transcripts.conversation("Woman");
        for (Native950Transcripts.Conversation c : Arrays.asList(man, lumbridgeMan, woman)) {
            assertNotNull(c);
            boolean random = false;
            for (Native950Transcripts.Line line : c.node(0).lines) {
                assertFalse(line.text, line.text.contains("THING") || line.text.contains("giant hairy cabbages"));
                if (line.guard != null && line.guard.condition.kind == Native950Transcripts.Condition.Kind.ANY) random = true;
            }
            assertTrue(c.name + " opening is a random pool", random);
        }
        List<String> said = new ArrayList<String>();
        for (Native950Transcripts.Line line : lumbridgeMan.node(0).lines) said.add(line.text);
        assertTrue("the Lumbridge pool: " + said, said.contains("Welcome to Lumbridge."));
        assertEquals("Man", Native950Transcripts.muteCacheName(7873));
    }

    /** A nested {{Tcond}} becomes a conjunction; each part must hold. */
    @Test
    public void conjunctionsNeedEveryPart() {
        Native950Transcripts.Condition both = Native950Transcripts.Condition.parse("space=1&money=1");
        assertEquals(Native950Transcripts.Condition.Kind.ALL, both.kind);
        assertTrue(both.matches(new Fake(0, 1, 1, 1)));
        assertTrue("the coin may be in the pouch", both.matches(new Fake(0, 1, 0, 1).pouch(1)));
        assertFalse("no coin", both.matches(new Fake(0, 1, 0, 1)));
        assertFalse("no space", both.matches(new Fake(0, 1, 1, 0)));
        for (String bad : new String[] { "space=1&", "&money=1", "space=1&else", "any&money=1", "a&b&c&d&e", "space=1&money=0" }) {
            try { Native950Transcripts.Condition.parse(bad); fail("accepted " + bad); }
            catch (IllegalArgumentException expected) { }
        }
    }

    /** Action rows parse strictly and never carry a target. */
    @Test
    public void actionRowsAreValidated() {
        Map<String, Native950Transcripts.Conversation> table = parse(
                "Karim\t0\tKarim\tKebab?",
                "Karim\t0\t!\tbuy:1:1971x1\t\t0.0:space=1&money=1",
                "Karim\t0\t~\tYou buy a kebab.\t\t0.0:space=1&money=1",
                "Shopkeeper\t0\tShopkeeper\tCan I help you?",
                "Shopkeeper\t0\t!\tshop",
                "Ned\t0\tNed\tRope?",
                "Ned\t0\t!\ttrade:1759x4:954x1\t\t0.0:carry=1759=4");
        Native950Transcripts.Action buy = table.get("karim").node(0).lines.get(1).action;
        assertEquals(Native950Transcripts.Action.Kind.BUY, buy.kind);
        assertEquals(1, buy.price);
        assertEquals(1971, buy.item);
        assertEquals(1, buy.amount);
        assertEquals(Native950Transcripts.Action.Kind.SHOP, table.get("shopkeeper").node(0).lines.get(1).action.kind);
        Native950Transcripts.Action trade = table.get("ned").node(0).lines.get(1).action;
        assertEquals(Native950Transcripts.Action.Kind.TRADE, trade.kind);
        assertEquals(1759, trade.costItem);
        assertEquals(4, trade.costAmount);
        assertEquals(954, trade.item);
        assertEquals(1, trade.amount);
        assertNull("speech carries no action", table.get("karim").node(0).lines.get(0).action);
        refused("an unknown action", "Karim\t0\t!\tteleport");
        refused("a free item", "Karim\t0\t!\tbuy:0:1971x1");
        refused("coins for coins", "Karim\t0\t!\tbuy:5:995x1");
        refused("29 items", "Karim\t0\t!\tbuy:5:1971x29");
        refused("an action with a target", "Karim\t0\t!\tshop\t1");
        refused("a coin trade", "Ned\t0\t!\ttrade:995x15:954x1");
        refused("same item trade", "Ned\t0\t!\ttrade:954x1:954x1");
    }

    /** Every shipped purchase is behind the wiki's own money condition for exactly its price. */
    @Test
    public void shippedPurchasesAreGuardedByTheirPriceAndTheirItemsArePinned() {
        int purchases = 0, shops = 0, trades = 0;
        for (String key : Native950Transcripts.keys()) {
            Native950Transcripts.Conversation conversation = Native950Transcripts.conversation(key);
            for (int node = 0; node < Native950Transcripts.MAX_NODES; node++)
                for (Native950Transcripts.Line line : conversation.node(node).lines) {
                    if (line.action == null) continue;
                    if (line.action.kind == Native950Transcripts.Action.Kind.SHOP) { shops++; continue; }
                    if (line.action.kind == Native950Transcripts.Action.Kind.TRADE) {
                        trades++;
                        assertNotNull(key + " trades without a guard", line.guard);
                        List<String> parts = new ArrayList<String>();
                        Native950Transcripts.Condition c = line.guard.condition;
                        if (c.kind == Native950Transcripts.Condition.Kind.ALL) for (Native950Transcripts.Condition part : c.parts) parts.add(part.toString());
                        else parts.add(c.toString());
                        assertTrue(key + " trade missing carry=" + line.action.costItem + "=" + line.action.costAmount + " behind " + parts,
                                parts.contains("carry=" + line.action.costItem + "=" + line.action.costAmount));
                        assertNotNull(key + " hands over an item with no item-table row", Native950Transcripts.itemCacheName(line.action.item));
                        assertNotNull(key + " takes an item with no item-table row", Native950Transcripts.itemCacheName(line.action.costItem));
                        continue;
                    }
                    purchases++;
                    assertNotNull(key + " sells without a guard", line.guard);
                    List<String> parts = new ArrayList<String>();
                    Native950Transcripts.Condition c = line.guard.condition;
                    if (c.kind == Native950Transcripts.Condition.Kind.ALL) for (Native950Transcripts.Condition part : c.parts) parts.add(part.toString());
                    else parts.add(c.toString());
                    assertTrue(key + " sells for " + line.action.price + " behind " + parts, parts.contains("money=" + line.action.price));
                    assertNotNull(key + " hands over an item with no item-table row", Native950Transcripts.itemCacheName(line.action.item));
                }
        }
        assertTrue("purchases: " + purchases, purchases >= 5);
        assertTrue("store openings: " + shops, shops >= 50);
        assertTrue("item trades: " + trades, trades >= 1);
        // Karim's kebab: the wiki's "If the player has at least one free backpack space" AND "If the
        // player has at least one coin".
        Native950Transcripts.Line kebab = null;
        Native950Transcripts.Conversation karim = Native950Transcripts.conversation("Karim");
        for (int node = 0; node < Native950Transcripts.MAX_NODES; node++)
            for (Native950Transcripts.Line line : karim.node(node).lines) if (line.action != null) kebab = line;
        assertNotNull(kebab);
        assertEquals("space=1&money=1", kebab.guard.condition.toString());
        assertEquals(1971, kebab.action.item);
        assertEquals("Kebab", Native950Transcripts.itemCacheName(1971));
    }

    /**
     * Verify-fix (round 6): "Could I buy a spare of the reward?" on Transcript:Kili / Transcript:Crunchy
     * sells a DUPLICATE of the Underworld achievement-set reward (Underworld Grimoire 1/2), which
     * presumes an entitlement this engine cannot check; the branch ends instead of selling it to any
     * character. A story that merely says "replacement" in speech (Smith's Harry's cutlass) still sells.
     */
    @Test
    public void aSpareOfAnEarnedRewardIsNeverSold() {
        for (String key : Arrays.asList("Kili", "Crunchy")) {
            Native950Transcripts.Conversation conversation = Native950Transcripts.conversation(key);
            assertNotNull(key, conversation);
            for (int node = 0; node < Native950Transcripts.MAX_NODES; node++)
                for (Native950Transcripts.Line line : conversation.node(node).lines)
                    assertTrue(key + " sells a spare of an earned reward: " + line.text,
                            line.action == null || line.action.kind != Native950Transcripts.Action.Kind.BUY);
        }
        boolean cutlass = false;
        Native950Transcripts.Conversation smith = Native950Transcripts.conversation("Smith");
        for (int node = 0; node < Native950Transcripts.MAX_NODES; node++)
            for (Native950Transcripts.Line line : smith.node(node).lines)
                if (line.action != null && line.action.kind == Native950Transcripts.Action.Kind.BUY && line.action.item == 7141) cutlass = true;
        assertTrue("Smith's Harry's cutlass (1,040 coins) is an ordinary sale", cutlass);
    }

    /**
     * "If the player has enough money" names no number; the number is elsewhere on the page. The
     * harvest reads it and ships {@code money=}/{@code poor=} guards. Round 2 dropped all 318
     * occurrences, so this test fails on the round-2 table.
     */
    @Test
    public void theEnoughMoneyBranchesAreShippedWithThePagesOwnPrice() {
        Native950Transcripts.Conversation emily = Native950Transcripts.conversation("Emily");
        assertNotNull(emily);
        Native950Transcripts.Condition poor = null;
        for (Native950Transcripts.Line line : emily.node(2).lines)
            if (line.guard != null && line.guard.condition.kind == Native950Transcripts.Condition.Kind.POOR) poor = line.guard.condition;
        assertNotNull("Emily's ale branch should be guarded on the ale's own price", poor);
        assertEquals(Native950Transcripts.Condition.Kind.POOR, poor.kind);
        assertEquals("Emily says '3 coins' two pages earlier", 3, poor.value);
        assertTrue("a player with nothing sees it", poor.matches(new Fake(0, 1, 0, 28)));
        assertFalse("a player with three coins in the POUCH does not",
                poor.matches(new Fake(0, 1, 0, 28).pouch(3)));
        int money = 0;
        for (String key : Native950Transcripts.keys()) {
            Native950Transcripts.Conversation conversation = Native950Transcripts.conversation(key);
            for (int node = 0; node < Native950Transcripts.MAX_NODES; node++)
                for (Native950Transcripts.Line line : conversation.node(node).lines)
                    if (line.guard != null
                            && (line.guard.condition.kind == Native950Transcripts.Condition.Kind.MONEY
                             || line.guard.condition.kind == Native950Transcripts.Condition.Kind.POOR)) money++;
        }
        assertTrue("expected money guards across the table, found " + money, money >= 40);
    }

    @Test
    public void anIdentityKeyWinsOverTheName() {
        Map<String, Native950Transcripts.Conversation> table = parse(
                "Bartender\t0\tBartender\tGeneric.",
                "id:731\t0\tBartender\tJolly Boar.");
        assertEquals("Generic.", table.get("bartender").node(0).lines.get(0).text);
        assertEquals("Jolly Boar.", table.get("id:731").node(0).lines.get(0).text);
        assertNotNull("a padded id normalises to the same key",
                parse("id:0731\t0\tBartender\tJolly Boar.").get("id:731"));
        refused("a name that would collide with an identity key", "ID:731\t0\tBartender\tHi.");
    }
}
