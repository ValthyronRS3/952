package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * BOSSAUTH telos: Soothsayer Sybil (22890) outside Telos's door, verbatim from Transcript:Soothsayer Sybil (revision 26404387,
 * post-release sections; fetched 4 Oct 2026): Talk to (before / after fighting Telos), Reset enrage, Claim loot.
 *
 * <ul>
 *   <li>"Collect unclaimed loot." / Claim loot: "The following is always displayed regardless if there is loot to claim or not:
 *       You have no items to claim." - Sybil's collector "has been bugged since release" (wiki Soothsayer Sybil); the lobby font
 *       is the working route ("The font beside Telos' chamber should be used instead if loot needs to be collected").</li>
 *   <li>Reset enrage: at 0% "The great elemental slumbers. Its rage has yet to grow."; otherwise her question, the two options and
 *       their answers; resetting "causes the player to lose all of their accumulated rewards in the Trove of Telos".</li>
 *   <li>INFERRED / APPROXIMATED: after a topic the menu returns (each menu offers "Goodbye."); the 950 chat option box draws at
 *       most five rows, so the seven post-fight topics take two pages joined by "More..." (wording local).</li>
 * </ul>
 */
final class Native950BTelosSybil extends Dialogue {
    static final int SYBIL = 22890, CALM = 9827;
    static final String MORE = "More...";

    /** One page: a line (speaker S = Sybil, P = player, B = plain box) or a menu. */
    private static final class Page {
        final char who; final String text; final String[] options; final Runnable[] actions;
        Page(char who, String text) { this.who = who; this.text = text; this.options = null; this.actions = null; }
        Page(String[] options, Runnable[] actions) { this.who = 'O'; this.text = null; this.options = options; this.actions = actions; }
    }
    private final Deque<Page> pages = new ArrayDeque<>();
    private Page shown;
    private boolean menuAfterLines;

    enum Mode { TALK, RESET, CLAIM }

    static void open(Player p, Mode mode) { p.getDialogueManager().startDialogue(new Native950BTelosSybil(), mode); }

    @Override public void start() {
        Mode mode = parameters != null && parameters.length > 0 && parameters[0] instanceof Mode ? (Mode) parameters[0] : Mode.TALK;
        if (mode == Mode.CLAIM) { add('B', "You have no items to claim."); next(); return; }
        if (mode == Mode.RESET) { reset(false); next(); return; }
        menuAfterLines = true;
        if (fought()) add('S', "You return, world guardian."); else add('S', "Ah, you are the one I have seen. The one who must save us.");
        pages.add(menu());
        next();
    }

    @Override public void run(int interfaceId, int componentId) {
        if (shown != null && shown.options != null) {
            int row = componentId == OPTION_1 ? 0 : componentId == OPTION_2 ? 1 : componentId == OPTION_3 ? 2 : componentId == OPTION_4 ? 3 : componentId == OPTION_5 ? 4 : -1;
            pages.clear();
            if (row < 0 || row >= shown.actions.length) { end(); return; }
            Runnable chosen = shown.actions[row];
            if (chosen != null) chosen.run();
        }
        next();
    }

    @Override public void finish() { }

    private void next() {
        Page page = pages.poll();
        shown = page;
        if (page == null) { end(); return; }
        String text = page.text == null ? null : page.text.replace("{name}", name());
        switch (page.who) {
            case 'S': sendNPCDialogue(SYBIL, CALM, text); break;
            case 'P': sendPlayerDialogue(CALM, text); break;
            case 'B': sendDialogue(text); break;
            default: sendOptionsDialogue(SEND_DEFAULT_OPTIONS_TITLE, page.options); break;
        }
    }

    private String name() { String n = player.getDisplayName(); return n == null ? "" : n; }
    private boolean fought() { return Native950BossKillCount.kills(player, Native950BTelos.KEY) > 0; }
    private void add(char who, String text) { pages.add(new Page(who, text)); }
    private void lines(String... spec) { for (String s : spec) add(s.charAt(0), s.substring(2)); if (menuAfterLines) pages.add(menu()); }

    private Page menu() {
        if (!fought()) {
            boolean locked = Native950BTelos.state(player, 0) == 0;
            return locked
                ? new Page(new String[]{"Who are you?", "What is this tree-like structure?", "How do I unlock this door?", "Goodbye."}, new Runnable[]{this::whoAreYou, this::tree, this::unlock, this::goodbyeBefore})
                : new Page(new String[]{"Who are you?", "What is this tree-like structure?", "Goodbye."}, new Runnable[]{this::whoAreYou, this::tree, this::goodbyeBefore});
        }
        return new Page(new String[]{"What is Telos?", "Who are you?", "What is this tree-like structure?", "Reset your enrage.", MORE},
            new Runnable[]{this::whatIsTelos, this::whoAreYou, this::tree, () -> reset(true), () -> pages.add(more())});
    }
    private Page more() {
        return new Page(new String[]{"What are streaks and enrage?", "Collect unclaimed loot.", "Goodbye."}, new Runnable[]{this::streaks, this::claim, this::goodbyeAfter});
    }

    // ---- the transcript, verbatim ("{name}" = the player's name, the transcript's "Player")
    private void whoAreYou() {
        List<String> l = Arrays.asList(
            "S You may not know me, but I know you. It is you I have seen in the waters, {name}.",
            "P How do you know my name?",
            "S I have come to know many things, world guardian. I alone know what you must do.",
            "P Who are you?",
            "S I have been called many things. 'Seer', 'clairvoyant', 'soothsayer'... Common folk do not understand my gift.",
            "S I listen to the earth, commune with the anima. I know what lies ahead.",
            "S And also what lies beneath. What stirs below... You are the one who must defeat it.");
        if (fought()) {
            l = new java.util.ArrayList<>(l);
            l.add("P Is there anything else you can tell me?");
            l.add("S Hmm, I can help you in a small way. I can sense the ancient warden from above. I will be able to soothe it, when its rage becomes too great.");
            l.add("S Being able to connect with the anima has its uses. You need only ask.");
        }
        lines(l.toArray(new String[0]));
    }
    private void tree() {
        lines("S Oh yes, the great tree of crystal and bark and anima. Risen from the depths beneath.",
            "S The war raging on here has triggered a reaction. The rumbling, the clanging...the screams.",
            "S I feel it on the winds. I sense it in the stone. The earth has woken.",
            "S The tree has risen from the depths, world guardian, and with it comes a threat which you alone can defeat. You must strike first.",
            "P Me? How do I defeat it?",
            "S You must step into the Heart through this threshold. Steel yourself against what lies within, you may be Gielinor's only hope.");
    }
    private void unlock() {
        lines("S Access to the Heart has proved elusive indeed. It is what the generals here have been fighting for all this time.",
            "S Each of them have come so close, yet they are further than they can realise while they still stand against each other.",
            "P What makes them close but still so far from what they want?",
            "S A sigil is needed to step through the threshold. A sigil that was broken into four pieces long ago.",
            "S Now those pieces lie in the hands of each general. Still together in this place, yet separated by four clashing armies.",
            "S It is you who must reunite them, {name}. Slay the generals and take back the sigil pieces from their lifeless bodies.");
    }
    private void whatIsTelos() {
        lines("S So, you've been inside. You've lain eyes upon it. Let me see what you have seen...",
            "S The Heart...deep beneath these caverns...the lifeblood of the planet flows...",
            "S And there is its defender...The Warden... Telos.",
            "P What is it?",
            "S An ancient protector. Born of the anima, composed of the earth. It is Gielinor, breathing life into the inanimate to defend its own heart.",
            "S It is an elemental knight like the great stone giant Vorago. The life source that gives them sentience is one and the same.",
            "S The mind it possesses is very different though, oh yes. Telos has slumbered. It has always slumbered, the Heart is all it knows.",
            "P So it wants to protect it...",
            "S Yes, you are starting to see. It is in its very constitution to protect the anima that birthed it, that still feeds it.",
            "S I fear it may stop at nothing to secure its safety, even if that means the eradication of sentient life...");
    }
    private void streaks() {
        lines("S The more times you and Telos clash, the more enraged the elemental will become. This will cause it to focus more of its efforts towards destroying you, quickly becoming a most devastating adversary.",
            "S The range can climb to a maximum of 4000 before he becomes unable to gain any more strength, though if the battle around does not calm, I fear he will one day wake at his capacity.",
            "S Though one day I see a hero named Sadden battle the rage within and be the one true triumphant warden.",
            "S Should its might become overwhelming, I am able to commune with the sentinel to calm it once more. If you wish it though, I may also rile Telos up before you have even entered.",
            "B When you defeat Telos, you will be able to choose between collecting your rewards immediately or risking them. If you choose to risk you rewards, Telos's enrage will increase making the fight more difficult.",
            "B If you choose to risk your rewards and fail to defeat Telos, you will lose all of your uncollected loot. You will have a chance to bank between kills however.",
            "B Defeating Telos at higher levels of enrage will significantly increase your chance at receiving high value rewards.",
            "B Should Telos become too difficult to defeat, choosing to collect your rewards will reset its enrage and allow you to start again at a lower difficulty.",
            "B Defeating Telos consecutive times and allowing its enrage to increase will add to your current streak. A higher streak increases the quantity of items you receive and also increases your chances at higher value rewards.");
    }
    private void claim() { lines("B You have no items to claim."); }
    private void goodbyeBefore() { menuAfterLines = false; lines("S Return to me once you have faced the threat that lies within. I shall be waiting."); }
    private void goodbyeAfter() { menuAfterLines = false; lines("S Farewell, world guardian."); }

    /** Reset enrage (op 3 "Reset enrage" or the Talk-to topic). */
    private void reset(boolean fromMenu) {
        boolean back = menuAfterLines;
        if (Native950BossEnrage.get(player, Native950BTelos.KEY) <= 0) { lines("S The great elemental slumbers. Its rage has yet to grow."); return; }
        add('S', "Are you truly sure you want me to soothe the great elemental?");
        pages.add(new Page(new String[]{"Yes, reset my enrage.", "No, don't reset."}, new Runnable[]{() -> {
            menuAfterLines = back;
            Native950BTelosEncounter e = Native950BTelos.of(player);
            if (e != null && !e.complete) { lines("S Very well, I will leave the ancient warden in its state of anger for now."); return; }
            Native950BTelosRewards.reset(player);
            lines("S As you wish...");
        }, () -> { menuAfterLines = back; lines("S Very well, I will leave the ancient warden in its state of anger for now."); }}));
    }
}
