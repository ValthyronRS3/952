package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QGunnarsGround.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Gunnar's Ground's conversations, played from <a href="https://runescape.wiki/w/Transcript:Gunnar%27s_Ground">Transcript:Gunnar's
 * Ground</a> (read 3 Oct 2026) page by page, plus Transcript:Dororan and Transcript:Gudrun (the Leptoc manor), Transcript:Kjell
 * (after the quest) and Transcript:Gunnar's Ground (item). Menus carry the transcript's own labels and titles; a chosen option is
 * not echoed as a player page unless the transcript writes one.
 *
 * <p>The transcript's stage directions ("Qact": the screen fading, the cutscenes moving to the longhall door, the village
 * centre and the reunion, the hug) are narrated as message boxes (QUEST-PRESENTATION: NARRATE INSTEAD for fades); the
 * recital runs inside {@link Native950QuestScene} with the verified camera calls aimed at the longhall, the village centre
 * and the pair, and the camera is given back on every way out. No cutscene NPC is staged: the speakers are the quest's own
 * chatheads (Dororan 1175, Chieftain Gunthor 2877, Kjell 2873, Haakon 3090 - whose cache name "Haakon the Champion" titles
 * his pages where the transcript writes "Haakon").
 *
 * <p>The poem-writing step is the transcript's own dialogue game: four suggested words and "More words" (Quick guide: "5 More
 * words"); a wrong word gets Dororan's hint for its category (wrong length, wrong rhyme, wrong meaning) and a fresh set.
 * APPROXIMATED: the wiki says only that the offered words vary and that "occasionally, only incorrect responses will appear";
 * here each set holds one word of each wrong category and, three times in four, the right word ({@link #words}).
 */
final class Native950QGunnarsGroundDialogue {
    /** Temporary attributes: the conversation that owns this player's scene; whether the scene moved the camera. */
    private static final Object SCENE = new Object(), CAMERA = new Object();
    /** The poem game's dice (bound -> [0, bound)); acceptances pin it. */
    static IntUnaryOperator roll = com.rs.utils.Utils::random;

    private final Native950QGunnarsGround q;
    Native950QGunnarsGroundDialogue(Native950QGunnarsGround q) { this.q = q; }

    // ================================================================= plumbing
    private static void start(Player p, Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    @SuppressWarnings("unchecked")
    private static Step menuOf(String title, List<String> labels, List<List<Step>> branches) {
        return menu(title, labels.toArray(new String[0]), branches.toArray(new List[0]));
    }
    private static List<Step> none() { return steps(); }
    private static boolean room(Player p) { return p.getInventory().getFreeSlots() > 0; }

    /** One item handed over at exactly {@code stage} while it is owned nowhere (a quest item), in one exchange. */
    private boolean give(Player p, BooleanSupplier guard, int item, int stage) {
        if (!q.at(p, stage) || owns(p, item)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item, 1)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, stage) && !owns(p, item), () -> { });
    }
    /** {@code from} -> {@code to} with nothing moving (every guard and re-check of the exchange still runs). */
    private boolean advance(Player p, BooleanSupplier guard, int from, int to) {
        if (!q.at(p, from) || !q.legalRow(to, 0)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[0], () -> q.word(p), () -> guard.getAsBoolean() && q.at(p, from), () -> q.set(p, to, 0));
    }
    /** {@code from} -> {@code to} handing {@code item} over (consumed) in the same exchange. */
    private boolean handOver(Player p, BooleanSupplier guard, int item, int from, int to) {
        if (!q.at(p, from) || !carries(p, item) || !q.legalRow(to, 0)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(item, 1)}, new Item[0], () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, from), () -> q.set(p, to, 0));
    }
    private static Step noRoom(String what) { return box("You don't have room for the " + what + ". Speak to Dororan again when you have room."); }

    /** A malformed saved row: the quest's own people say so and change nothing. */
    void malformed(Player p, NPC n) {
        start(p, () -> steps(box("This saved quest state is not supported by the current quest implementation.")), () -> Native950QuestReach.nearNpc(p, n));
    }

    // ================================================================= Dororan at the gate (1175)
    void dororan(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.valid(p);
        start(p, () -> dororanScript(p, guard), guard);
    }
    private List<Step> dororanScript(Player p, BooleanSupplier guard) {
        switch (q.stage(p)) {
            case 0: return offer(p, guard);
            case STARTED: return ringFromJeffery(p, guard);
            case RING: return returningRing(p, guard);
            case ENGRAVE: return beforeEngraving(p, guard);
            case ENGRAVED: return afterEngraving(p, guard);
            case DELIVER: return beforeDelivering(p, guard);
            case FATHER: case REFUSED: return steps(say(DORORAN, "Did you give Gudrun the ring? What did she think?"),
                    me("She liked it, but there's a problem. I'm dealing with it."), say(DORORAN, "Oh no!"));
            case ASK_DORORAN: return idea(p, guard);
            case POEM_1: return writing(p, guard);
            case POEM_2: return join(steps(say(DORORAN, "The poem still isn't finished, though. I have another missing word. Give me another one; anything, to get me started.")), wordMenu(p, guard, 1));
            case POEM_3: return join(steps(say(DORORAN, "It's coming together. We're nearly done! One more to go!"),
                    say(DORORAN, "This one is tricky, though. It's a phrase I need. Someone did something.")), wordMenu(p, guard, 2));
            case POEM: case RECITAL: return beforePresenting(p, guard);
            default: return steps(END);
        }
    }

    private List<Step> offer(Player p, BooleanSupplier guard) {
        return steps(say(DORORAN, "'My heart with burdens heavy does it lie.'"), say(DORORAN, "'For never did I...'"), say(DORORAN, "Um..."),
                menu("Select an Option", labels("'...ever learn to fly?'", "'...eat redberry pie?'", "'...get the evil eye?'"), none(), none(), none()),
                say(DORORAN, "You're a poet too?"),
                menu("Select an Option", labels("Yes.", "Maybe a bit.", "No."),
                        steps(say(DORORAN, "Ah! Then I'm sure you can identify with the arduous state of my life.")),
                        steps(say(DORORAN, "Oh. Then maybe you can identify with the arduous state of my life.")),
                        steps(say(DORORAN, "Oh. How can I expect you to identify with the arduous state of my life?"))),
                say(DORORAN, "My heart is stricken with that most audacious of maladies!"),
                menu("Select an Option", labels("Angina?", "Hypertension?", "Coclearabsidosis?"), none(), none(), none()),
                say(DORORAN, "Love!"),
                say(DORORAN, "The walls of my heart are besieged by love's armies, and those walls begin to tumble!"),
                say(DORORAN, "In the barbarian village lives the fairest maiden I have ever witnessed in all my life."),
                menu("Select an Option", labels("What's so special about her?", "Get to the point."),
                        steps(say(DORORAN, "I wouldn't know where to start! Her fiery spirit? Her proud bearing? Her winsome form?"),
                                menu("Select an Option", labels("But why is this making you sad?", "What do you actually need?"), none(), none())),
                        none()),
                say(DORORAN, "The people of this village value strength, stature and riches. I have none of these things."),
                say(DORORAN, "My people are indomitable warriors, dripping with gold and precious gems, but not I."),
                say(DORORAN, "I am not built for combat, and poetry has proven a life of poverty!"),
                menu("Select an Option", labels("There must be something you can do.", "Not to mention low stature."), none(), steps(say(DORORAN, "You see!"))),
                say(DORORAN, "If Gudrun could ever love a dwarf, surely she would need to see my artisanry."),
                say(DORORAN, "Will you help me? I am no crafter of metal."),
                accept(p, QUEST_KEY, NAME, steps(
                        say(DORORAN, "I need a ring of purest gold. Then we can engrave it with the words of my heart."),
                        say(DORORAN, "Oh! I know the perfect place to get a gold ring."),
                        say(DORORAN, "Edgeville's metalsmith, Jeffery, labours like myself under the weight of unrequited love."),
                        say(DORORAN, "Perhaps, if you took one of my love poems to Jeffery, he would trade it for a gold ring."),
                        act(() -> give(p, guard, LOVE_POEM, STARTED) ? steps(item(LOVE_POEM, "Dororan gives you a poem."), questions(p, guard)) : steps(noRoom("poem")))),
                        none()));
    }
    /** "A ring for a poem": the questions menu (and its "By all means." branch, which returns to it). */
    private Step questions(Player p, BooleanSupplier guard) {
        return menu("Select an Option", labels("I have some questions.", "I'll return with a ring from Jeffery."),
                steps(act(() -> byAllMeans(p, guard))), steps(END));
    }
    private List<Step> byAllMeans(Player p, BooleanSupplier guard) {
        Step back = act(() -> steps(questions(p, guard)));
        return steps(say(DORORAN, "By all means."),
                menu("Select an Option", labels("Does it have to be a ring from Jeffery?", "Where is Edgeville?", "Why can't you go yourself?",
                                "Why can't you give a poem directly to Gudrun?", "You want me to trick her into thinking you made the ring?"),
                        steps(say(DORORAN, "Yes! Jeffery's rings are timeless works of incomparable romantic splendour."), back),
                        steps(say(DORORAN, "North of here, beyond a ruined fortress. It used to be a bustling den of cutthroats but it's quite quiet these days."), back),
                        steps(say(DORORAN, "Some time ago, Jeffery asked me for advice in acting on his affections. I gave him the best advice that I could. Things didn't work out very well for him. One thing led to another and now he no longer wishes to speak to me."), back),
                        steps(say(DORORAN, "These love poems are written in the Misthalinian style. A noble barbarian maiden would be insulted, not flattered."), back),
                        steps(say(DORORAN, "Oh no, nothing like that! I have the words, I just need your help with the tools."), back)));
    }
    /** Stage 5, "Talking to Dororan again". */
    private List<Step> ringFromJeffery(Player p, BooleanSupplier guard) {
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        if (carries(p, GOLD_RING) || p.getEquipment().getItems().containsOne(new Item(GOLD_RING, 1))) {
            labels.add("I have this gold ring.");
            branches.add(steps(say(DORORAN, "That's no use! It needs to be a ring from Jeffery, in Edgeville."), me("Oh, yes.")));
        }
        if (!owns(p, LOVE_POEM)) {
            labels.add("I lost the poem I was supposed to take to Jeffery.");
            branches.add(steps(say(DORORAN, "I'll give you another one."), act(() -> give(p, guard, LOVE_POEM, STARTED)
                    ? steps(item(LOVE_POEM, "Dororan gives you another poem."), say(DORORAN, "Try to be more careful with this one.")) : steps(noRoom("poem")))));
        }
        labels.add("Where would I find one?");
        branches.add(steps(say(DORORAN, "Go north to Jeffery in Edgeville and trade the poem I gave you for a gold ring."), questions(p, guard)));
        labels.add("I'll return with a ring from Jeffery.");
        branches.add(steps(END));
        return steps(say(DORORAN, "'I await in eagerness for a loop of lustrous grandeur.' No, that just sounds ridiculous. Have you brought me a ring from Jeffery?"),
                menuOf("Choose an option:", labels, branches));
    }
    /** Stage 10, "Returning the Ring to Dororan". */
    private List<Step> returningRing(Player p, BooleanSupplier guard) {
        List<Step> out = steps(say(DORORAN, "'I await in eagerness for a loop of lustrous grandeur.' No, that just sounds ridiculous. Have you brought me a ring from Jeffery?"));
        if (carries(p, RING_FROM_JEFFERY)) {
            out.addAll(steps(me("I have one right here."), item(RING_FROM_JEFFERY, "You show Dororan the ring from Jeffery."),
                    say(DORORAN, "Thank you! That's exactly what I need!")));
            out.addAll(engravePlan(p, guard));
        } else {
            out.addAll(steps(me("I did get a ring from Jeffery, but I seem to have lost it."), say(DORORAN, "How careless!")));
            // a ring kept in the bank is not lost: Dororan has nothing to hand back
            if (!owns(p, RING_FROM_JEFFERY)) out.addAll(steps(say(DORORAN, "Is it this one? I found it on the ground."),
                    act(() -> give(p, guard, RING_FROM_JEFFERY, RING) ? join(steps(item(RING_FROM_JEFFERY, "Dororan gives you back the ring.")), engravePlan(p, guard))
                            : steps(noRoom("ring")))));
        }
        return out;
    }
    private List<Step> engravePlan(Player p, BooleanSupplier guard) {
        return steps(say(DORORAN, "Now, would you engrave something on it for me?"),
                menu("Select an Option", labels("What do you want me to engrave?", "It had better be something impressive."), none(), none()),
                say(DORORAN, "I've given this some thought."),
                say(DORORAN, "'Gudrun the Fair, Gudrun the Fiery.'"),
                act(() -> advance(p, guard, RING, ENGRAVE) ? null : steps(END)),
                menu("Select an Option", labels("How do I engrave that?", "That sounds simple enough."), none(), none()),
                say(DORORAN, "Just use a chisel on the gold ring."),
                chiselMenu(p, guard, "Okay."));
    }
    /** "Do you have a chisel I can use?" and its siblings; {@code last} is "Okay." (first time) or "Not yet." (later). */
    private Step chiselMenu(Player p, BooleanSupplier guard, String last) {
        Step again = act(() -> steps(chiselMenu(p, guard, last)));
        return menu("Select an Option", labels("Do you have a chisel I can use?", "Isn't a chisel a bit clumsy for that?", last),
                steps(act(() -> {
                    if (carries(p, CHISEL)) return steps(say(DORORAN, "You seem to already have one."), again);
                    List<Step> lines = "Okay.".equals(last) ? steps(say(DORORAN, "Yes, here you go.")) : steps();
                    lines.add(act(() -> giveChisel(p, guard) ? steps(item(CHISEL, "Dororan gives you a chisel."), again)
                            : steps(noRoom("ring"), again))); // the transcript's own wording ("...room for the ring")
                    return lines;
                })),
                steps(say(DORORAN, "I've seen jewelcrafters use them for all sorts of precise work."), again),
                "Okay.".equals(last) ? steps(END) : steps(me("Not yet.")));
    }
    private boolean giveChisel(Player p, BooleanSupplier guard) {
        if (!q.at(p, ENGRAVE) || carries(p, CHISEL)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(CHISEL, 1)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, ENGRAVE) && !carries(p, CHISEL), () -> { });
    }
    /** Stage 15, "Speaking to Dororan before engraving the ring". */
    private List<Step> beforeEngraving(Player p, BooleanSupplier guard) {
        List<Step> out = steps(say(DORORAN, "Is it done? Have you created a work of magnificent beauty?"));
        if (!owns(p, RING_FROM_JEFFERY)) {
            out.addAll(steps(me("I lost the ring I got from Jeffery."), say(DORORAN, "How careless!"), say(DORORAN, "Is it this one? I found it on the ground."),
                    act(() -> give(p, guard, RING_FROM_JEFFERY, ENGRAVE) ? steps(item(RING_FROM_JEFFERY, "Dororan gives you back the ring.")) : steps(noRoom("ring")))));
        } else out.add(chiselMenu(p, guard, "Not yet."));
        return out;
    }
    /** Stage 20, "Speaking to Dororan after engraving the ring". */
    private List<Step> afterEngraving(Player p, BooleanSupplier guard) {
        List<Step> out = steps(say(DORORAN, "Is it done? Have you created a work of magnificent beauty?"));
        if (carries(p, ENGRAVED_RING)) {
            out.add(menu("Select an Option", labels("It's come out perfectly.", "How does this look?", "It's a complete disaster."),
                    steps(item(ENGRAVED_RING, "You show Dororan the engraved ring."), say(DORORAN, "You're right! It's perfect!"), act(() -> oneMoreThing(p, guard))),
                    steps(item(ENGRAVED_RING, "You show Dororan the engraved ring."), say(DORORAN, "Brilliant! That's perfect!"), act(() -> oneMoreThing(p, guard))),
                    steps(item(ENGRAVED_RING, "You show Dororan the engraved ring."), say(DORORAN, "I don't know what you mean: it's perfect!"), act(() -> oneMoreThing(p, guard)))));
        } else if (!owns(p, ENGRAVED_RING)) {
            out.addAll(steps(me("I did engrave it, but I seem to have lost it."), say(DORORAN, "Is this it? I found it on the ground. You've done a great job on it."),
                    act(() -> give(p, guard, ENGRAVED_RING, ENGRAVED) ? join(steps(item(ENGRAVED_RING, "Dororan hands you back the engraved ring."),
                            say(DORORAN, "Please try not to lose it again! Now, will you do one more thing for me?")), oneMoreThing(p, guard)) : steps(noRoom("ring")))));
        }
        return out;
    }
    private List<Step> oneMoreThing(Player p, BooleanSupplier guard) {
        return steps(menu("Select an Option", labels("Of course.", "What now?"), none(), none()),
                say(DORORAN, "I fear she will only judge this poor book by its cover. Would you take the ring to Gudrun for me?"),
                menu("Select an Option", labels("Very well.", "I hope this is going somewhere."), none(), none()),
                act(() -> advance(p, guard, ENGRAVED, DELIVER) ? null : steps(END)),
                say(DORORAN, "Please don't tell her I'm a dwarf just yet."),
                whereIsShe());
    }
    private static Step whereIsShe() {
        return menu("Select an Option", labels("Where is she?", "I'm on it."), steps(say(DORORAN, "Inside the barbarian village.")), steps(END));
    }
    /** Stage 25, "Speaking to Dororan before delivering the ring". */
    private List<Step> beforeDelivering(Player p, BooleanSupplier guard) {
        if (!owns(p, ENGRAVED_RING)) return steps(say(DORORAN, "I know. I found it on the ground."),
                act(() -> give(p, guard, ENGRAVED_RING, DELIVER) ? steps(item(ENGRAVED_RING, "Dororan hands you back the engraved ring."),
                        say(DORORAN, "Please try not to lose it again. It's very precious.")) : steps(noRoom("ring"))));
        return steps(say(DORORAN, "Please take the ring to Gudrun for me."), whereIsShe());
    }
    /** Stage 40, "Returning to Dororan", then the fade and the poem (stage 45). */
    private List<Step> idea(Player p, BooleanSupplier guard) {
        return steps(say(DORORAN, "Did you give Gudrun the ring? What did she think? Did it capture her heart?"), me("There's a problem."),
                say(DORORAN, "It's because I'm a dwarf, isn't it? Or because I'm a poet? I knew it! I'm completely worthless!"),
                menu("Select an Option", labels("No, she liked the ring.", "Would you be quiet for a moment?"),
                        steps(say(DORORAN, "Oh! Then what's the problem?")), steps(say(DORORAN, "Sorry!"))),
                say(DORORAN, "Most cruel is fate! Most cruel! Why not?"),
                me("He's obsessed with the stories of his ancestors. He says his people are still at war."),
                say(DORORAN, "This village has stood for a hundred years!"),
                me("I heard him arguing with one of the others. He says he honours his ancestors this way."),
                say(DORORAN, "Really? Interesting."),
                menu("Select an Option", labels("Do you know a lot about the village's history?", "What are we going to do?"),
                        steps(say(DORORAN, "Not really. I talked with Hunding, who guards this tower here. An idea occurs to me, but it is hubris of the greatest magnitude.")),
                        steps(say(DORORAN, "An idea occurs to me, but it is hubris of the greatest magnitude."))),
                me("What is it?"),
                say(DORORAN, "What if I wrote a poem? Forged a sweeping, historical epic? Crafted a tale to touch the chieftain's soul?"),
                me("Will that work?"),
                say(DORORAN, "To win the heart of my beloved from her father's iron grasp? It is worth it just to try!"),
                act(() -> advance(p, guard, ASK_DORORAN, POEM_1) ? join(steps(box("The screen fades out and in.")), writing(p, guard)) : steps(END)));
    }
    /** Stage 45, "Writing the Poem". */
    private List<Step> writing(Player p, BooleanSupplier guard) {
        return join(steps(say(DORORAN, "'Even the bloodiest rose must settle.' Mixed metaphor. What settles? Detritus. That's hardly flattering."),
                say(DORORAN, "'Even the rolliest boulder...'"), me("How is the poem going?"),
                say(DORORAN, "I'm stuck! I'm a worthless wordsmith! My work is pointless! My life is pointless!"),
                menu("Select an Option", labels("I'm sure that's not true.", "What's the problem?"), none(), none()),
                say(DORORAN, "I'm stuck on a word. By the colossus of King Alvis! I can't find the words!"),
                me("Maybe I can help. What sort of word?"),
                say(DORORAN, "I don't know! I'm not some kind of word scientist. I just feel it out as I go."),
                say(DORORAN, "Maybe you could suggest some words to get me started. Then I can tell you more."),
                me("Alright, how about, uh...")), wordMenu(p, guard, 0));
    }

    // ---- the poem game ----
    static final String MORE = "More words";
    /** The right word for each gap (transcript, Quick guide). */
    static final String[] RIGHT = {"Stray", "Threat", "Swept to war"};
    /** Per gap, the transcript's three wrong categories and Dororan's hint for each. */
    static final String[][][] WRONG = {
            {{"Cucumber", "Barbarian", "Deviate", "Meander", "Astray", "Beret", "Dismay"},
                    {"Saradomin", "Roam", "Veer", "Traipse", "Jaunt", "Ham", "Grass", "Fish"},
                    {"Monkey", "Hay", "May", "Tray", "Fey"}},
            {{"Stockade", "Upset", "Brunette", "Crisis", "Peril", "Regret"},
                    {"Longsword", "Debt", "Sweat", "Wet", "Length", "Set"},
                    {"Dungeoneering", "Grass", "Storm", "Hat", "Axe", "Risk", "Menace", "Hazard"}},
            {{"Threw the ball", "Picked a rose", "Made a raft", "Picked a fight", "Tamed a shrew", "Shut the door", "Marched to battle"},
                    {"Ate a tasty pie", "Schemed intently", "Learned to soar", "Cleaned the floor", "Heard a song", "Went for a walk"},
                    {"Commenced fisticuffs", "Started a war", "Loosed a mighty roar", "Settled the score", "Counted to four"}}};
    static final String[][] HINTS = {
            {"That doesn't really fit. It needs to be one syllable long.", "That doesn't really fit. It needs to rhyme with the word 'day'.",
                    "That doesn't really fit. It needs to mean something like 'wandering aimlessly'."},
            {"That doesn't really fit. It needs to be one syllable long.", "That doesn't really fit. It needs to mean something like 'danger'.",
                    "That doesn't really fit. It needs to rhyme with the word 'yet'."},
            {"That doesn't really fit. It needs to rhyme with the word 'lore'.", "That doesn't really fit. It needs to imply some aggressive action, like 'started a fight'.",
                    "That doesn't really fit. It needs to be three syllables long."}};
    static String label(String word) { return word + "."; }

    /**
     * One set of four suggestions for gap {@code gap}: a word of each wrong category and, three times in four, the right word
     * (otherwise a second wrong word), shuffled. Pure: the dice decide everything (JUnit and the acceptance pin them).
     */
    static String[] words(int gap, IntUnaryOperator dice) {
        String[][] wrong = WRONG[gap];
        List<String> set = new ArrayList<>(4);
        for (String[] category : wrong) set.add(category[Math.floorMod(dice.applyAsInt(category.length), category.length)]);
        if (Math.floorMod(dice.applyAsInt(4), 4) < 3) set.add(RIGHT[gap]);
        else {
            for (int tries = 0; tries < 16 && set.size() < 4; tries++) {
                String[] category = wrong[Math.floorMod(dice.applyAsInt(wrong.length), wrong.length)];
                String w = category[Math.floorMod(dice.applyAsInt(category.length), category.length)];
                if (!set.contains(w)) set.add(w);
            }
            for (String[] category : wrong) for (String w : category) if (set.size() < 4 && !set.contains(w)) set.add(w);
        }
        for (int i = set.size() - 1; i > 0; i--) { int j = Math.floorMod(dice.applyAsInt(i + 1), i + 1); String t = set.get(i); set.set(i, set.get(j)); set.set(j, t); }
        String[] out = new String[set.size()];
        for (int i = 0; i < out.length; i++) out[i] = label(set.get(i));
        return out;
    }
    /** The category (0-2) of a wrong word for this gap, or -1 for the right word. */
    static int category(int gap, String word) {
        if (RIGHT[gap].equals(word)) return -1;
        for (int c = 0; c < WRONG[gap].length; c++) for (String w : WRONG[gap][c]) if (w.equals(word)) return c;
        throw new IllegalArgumentException("Not a word of gap " + gap + ": " + word);
    }
    private static final int[] GAP_STAGE = {POEM_1, POEM_2, POEM_3};

    private List<Step> wordMenu(Player p, BooleanSupplier guard, int gap) {
        String[] set = words(gap, roll);
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        Step again = act(() -> q.at(p, GAP_STAGE[gap]) ? wordMenu(p, guard, gap) : steps(END));
        for (String l : set) {
            String word = l.substring(0, l.length() - 1);
            int c = category(gap, word);
            labels.add(l);
            branches.add(c < 0 ? steps(act(() -> right(p, guard, gap))) : steps(say(DORORAN, HINTS[gap][c]), again));
        }
        labels.add(MORE);
        branches.add(steps(again));
        return steps(menuOf("Select an Option", labels, branches));
    }
    private List<Step> right(Player p, BooleanSupplier guard, int gap) {
        if (!q.at(p, GAP_STAGE[gap])) return steps(END);
        switch (gap) {
            case 0: return steps(say(DORORAN, "'And from his righteous purpose never <col=0000ff>stray</col>.'"),
                    say(DORORAN, "That fits! It fits perfectly. Right meaning, right length, right rhyme. Well done!"),
                    act(() -> advance(p, guard, POEM_1, POEM_2)
                            ? join(steps(say(DORORAN, "The poem still isn't finished, though. I have another missing word. Give me another one; anything, to get me started.")), wordMenu(p, guard, 1))
                            : steps(END)));
            case 1: return steps(say(DORORAN, "'But long is gone the author of that <col=0000ff>threat</col>.'"), say(DORORAN, "Perfect! Yes!"),
                    act(() -> advance(p, guard, POEM_2, POEM_3)
                            ? join(steps(say(DORORAN, "It's coming together. We're nearly done! One more to go!"),
                                    say(DORORAN, "This one is tricky, though. It's a phrase I need. Someone did something.")), wordMenu(p, guard, 2))
                            : steps(END)));
            default: return steps(say(DORORAN, "'Who then, in face of madness, <col=0000ff>swept to war</col>.'"),
                    say(DORORAN, "At last! It's done! It's finished! My finest work! Thank you so much for your help!"),
                    me("Are you ready to present it to the chieftain?"),
                    say(DORORAN, "What? No! I'm a writer, not a performer."),
                    say(DORORAN, "I think the chieftain would respond best to one of his people. Perhaps you could ask Gudrun to recite it to her father?"),
                    act(() -> finishPoem(p, guard)));
        }
    }
    /** 47 -> 50 with the poem handed over in the same exchange; without room the poem waits ("Speak to Dororan again"). */
    private List<Step> finishPoem(Player p, BooleanSupplier guard) {
        if (!q.at(p, POEM_3) || !q.legalRow(POEM, 0)) return steps(END);
        boolean given = !owns(p, POEM_ITEM) && Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(POEM_ITEM, 1)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, POEM_3), () -> q.set(p, POEM, 0));
        if (given) return steps(item(POEM_ITEM, "Dororan gives you the poem."),
                menu("Select an Option", labels("I'll get right on it.", "This had better be the last time."), steps(END), steps(END)));
        return advance(p, guard, POEM_3, POEM) ? steps(noRoom("poem")) : steps(END);
    }
    /** Stages 50/55, "Speaking to Dororan before presenting the poem to Gudrun". */
    private List<Step> beforePresenting(Player p, BooleanSupplier guard) {
        if (q.at(p, POEM) && !owns(p, POEM_ITEM)) return steps(me("Er, I lost the poem."), say(DORORAN, "Luckily for you, I wrote a second draft."),
                act(() -> give(p, guard, POEM_ITEM, POEM) ? steps(item(POEM_ITEM, "Dororan gives you another draft of the poem."), say(DORORAN, "Try not to lose this one."))
                        : steps(noRoom("poem"))));
        return steps(say(DORORAN, "My poem is terrible, isn't it? The chieftain will probably have me killed."),
                menu("Select an Option", labels("Everything will work out.", "I expect so."), steps(END), steps(END)));
    }

    // ================================================================= Jeffery (3323), the quest topic of his chooser
    void jeffery(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.valid(p);
        start(p, () -> {
            if (!q.at(p, STARTED)) return steps(say(JEFFERY, "Keep it quick. What do you want?"), me("Who was that love poem for?"),
                    say(JEFFERY, "I haven't had a chance to do anything with it yet!"));
            return steps(say(JEFFERY, "Keep it quick. What do you want?"), me("I'm here about a gold ring."),
                    say(JEFFERY, "You want to buy a gold ring? You want to sell a gold ring? You want to ask pointless questions about gold rings?"),
                    menu("Select an Option", labels("I was hoping you would trade me a gold ring.", "Actually, forget it."),
                            steps(say(JEFFERY, "Trade you? Trade you for what?"), act(() -> carries(p, LOVE_POEM) ? tradeOffer(p, guard)
                                    : steps(me("Er... I meant to bring a poem as a trade, but I seem to have mislaid it. I'll go and find it.")))),
                            steps(END)));
        }, guard);
    }
    private List<Step> tradeOffer(Player p, BooleanSupplier guard) {
        List<Step> cheeky = steps(say(JEFFERY, "That cheeky little..."),
                say(JEFFERY, "He can't just leave it alone, can he? Fine! I'll trade you for the poem. What is it you want?"),
                menu("Select an Option", labels("Just a plain, gold ring.", "The most valuable diamond ring you have."),
                        steps(act(() -> trade(p, guard))),
                        steps(say(JEFFERY, "Well, all I have is this plain, gold ring. That will have to do."), act(() -> trade(p, guard)))));
        List<Step> poem = steps(say(JEFFERY, "A love poem? What?"), say(JEFFERY, "Wait...that dwarf put you up to this, didn't he?"),
                menu("Select an Option", labels("Yes, he did.", "I don't know any dwarf."), cheeky, join(steps(say(JEFFERY, "I recognise his awful handwriting.")), cheeky)));
        return steps(menu("Select an Option", labels("This splendid love poem.", "Some old love poem or something."), poem, poem));
    }
    /** The love poem for the ring from Jeffery, 5 -> 10 in one exchange. */
    private List<Step> trade(Player p, BooleanSupplier guard) {
        if (!q.at(p, STARTED) || !carries(p, LOVE_POEM) || !q.legalRow(RING, 0)) return steps(END);
        boolean done = Native950QuestExchange.exchange(p, new Item[]{new Item(LOVE_POEM, 1)}, new Item[]{new Item(RING_FROM_JEFFERY, 1)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, STARTED), () -> q.set(p, RING, 0));
        return done ? steps(item(RING_FROM_JEFFERY, "Jeffery trades you a gold ring for the poem."), say(JEFFERY, "Now, leave me in peace!")) : steps(END);
    }

    // ================================================================= Gudrun in the village (2865), stages 25-55
    void gudrun(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.valid(p);
        start(p, () -> gudrunScript(p, n, guard), guard);
    }
    private static final String SEE_SENSE = "If there's anything you can do to make papa see sense, please do it.";
    private static Step whereIsHe() {
        return menu("Select an Option", labels("Where is he?", "I'll see what I can do."),
                steps(say(GUDRUN, "In the longhouse at the north end of the village, drinking and shouting.")), steps(END));
    }
    private List<Step> gudrunScript(Player p, NPC n, BooleanSupplier guard) {
        switch (q.stage(p)) {
            case DELIVER: return giveRing(p, guard);
            case FATHER: return steps(say(GUDRUN, SEE_SENSE), whereIsHe());
            case REFUSED: {
                List<Step> next = steps(say(GUDRUN, "I don't know. Maybe your mystery man has some ideas."),
                        act(() -> advance(p, guard, REFUSED, ASK_DORORAN) ? null : steps(END)), me("I'll ask him."));
                return steps(say(GUDRUN, "What did he say?"), me("He mentioned someone called Gunnar, and that you should think about his feelings."),
                        say(GUDRUN, "By the eyeballs of Guthix! Always Gunnar!"),
                        menu("Select an Option", labels("Who is Gunnar?", "What should we do now?"),
                                steps(say(GUDRUN, "He was my great-great-grandpapa! He founded this village a hundred years ago."),
                                        menu("Select an Option", labels("You don't seem to share your father's attitude towards him.", "What should we do now?"),
                                                join(steps(say(GUDRUN, "I think there's a difference between respecting my ancestors and obsessing over them. Papa thinks whatever stupid war Gunnar fought is still going on."),
                                                        me("What should we do now?")), next), next)),
                                next));
            }
            case ASK_DORORAN: case POEM_1: case POEM_2: case POEM_3: return steps(say(GUDRUN, SEE_SENSE));
            case POEM: {
                if (!carries(p, POEM_ITEM)) return steps(say(GUDRUN, "What is it?"), me("I was meant to bring you a poem, but I seem to have mislaid it."));
                return steps(say(GUDRUN, "What have you got there?"), me("Another gift from your mysterious suitor."), say(GUDRUN, "A scroll?"),
                        me("It's a poem; a story to convince your father to settle down. You could recite it to him."), say(GUDRUN, "Let me see that."),
                        item(POEM_ITEM, "You show Gudrun the poem."), say(GUDRUN, "'Gunnar's Ground.'"),
                        say(GUDRUN, "Yes! I think this could work. I'll go to the longhouse right away!"),
                        act(() -> handOver(p, guard, POEM_ITEM, POEM, RECITAL) ? recital(p, guard) : steps(END)));
            }
            case RECITAL: return steps(say(GUDRUN, "Are you ready for the recital?"),
                    menu("Select an Option", labels("Yes.", "Not right now."), steps(act(() -> q.at(p, RECITAL) ? recital(p, guard) : steps(END))), steps(END)));
            default: return steps(END);
        }
    }
    /** Stage 25, "Giving the ring to Gudrun" (Kjell's argument first, every time). */
    private List<Step> giveRing(Player p, BooleanSupplier guard) {
        List<Step> out = steps(say(KJELL, "Gudrun! You caught enough fish?"), say(GUDRUN, "Yes! I have plenty of fish!"),
                say(KJELL, "Your father needs many fish to feed the freemen!"), say(GUDRUN, "I know!"),
                say(KJELL, "Maybe you should sneak off to the outerlander city again? Buy fish in market, instead of catching them?"),
                say(GUDRUN, "Shut up! I'm much better at fishing than you."), say(KJELL, "You are not!"),
                say(GUDRUN, "Just guard the hut like the chieftain told you to!"), say(KJELL, "Fine!"), say(GUDRUN, "Stupid barbarian."),
                say(GUDRUN, "Sorry about that, stranger. Did you want something?"), me("Are you Gudrun?"), say(GUDRUN, "Yes."));
        if (!carries(p, ENGRAVED_RING)) { out.add(me("I was meant to bring you a ring but I seem to have mislaid it.")); return out; }
        List<Step> oh = steps(say(GUDRUN, "Oh! Who is it from?"),
                menu("Select an Option", labels("A great poet.", "A secret admirer.", "A short suitor."),
                        steps(say(GUDRUN, "A tale-teller? A bard? My people have great respect for poets.")),
                        steps(say(GUDRUN, "Does that really happen? How exciting!")),
                        steps(say(GUDRUN, "What?"), me("A petite paramour."), say(GUDRUN, "What?"), me("A concise courter!"))),
                say(GUDRUN, "This man, he is from outside the village?"), me("Yes."),
                say(GUDRUN, "I would love to leave the village and be romanced by exotic, handsome, outerlander men. There's a problem, though."),
                me("What's that?"), say(GUDRUN, "My papa, the chieftain. He would never let an outerlander pursue me."), me("Why not?"),
                say(GUDRUN, "He thinks all your people are our enemies."),
                menu("Select an Option", labels("So, you want me to talk to your father?", "So, you want me to kill your father?"),
                        steps(say(GUDRUN, "I suppose that might work.")), steps(say(GUDRUN, "What? No! Maybe...you could just try talking to him."))),
                say(GUDRUN, "I've tried to reason with him, but he's impossible! Maybe he'll listen to you. I know some of the others feel the same, but they're loyal to papa."),
                act(() -> handOver(p, guard, ENGRAVED_RING, DELIVER, FATHER) ? null : steps(END)),
                whereIsHe());
        out.addAll(steps(me("This is for you."), item(ENGRAVED_RING, "You show Gudrun the ring."), say(GUDRUN, "It's lovely! There's something written on it:"),
                say(GUDRUN, "'Gudrun the Fair, Gudrun the Fiery.' Is it about me?"),
                menu("Select an Option", labels("Yes.", "Presumably."), none(), none()),
                say(GUDRUN, "This is a beautiful gift, stranger. Thank you."),
                menu("Select an Option", labels("This ring isn't from me!", "It should belong to someone just as beautiful."),
                        oh,
                        join(steps(say(GUDRUN, "That's very flattering! You look like an adventurer, though?"),
                                menu("Select an Option", labels("That's right.", "Some call me that."),
                                        steps(me("That's right."), say(GUDRUN, "I'm sorry, I could never get involved with an adventurer.")),
                                        steps(say(GUDRUN, "I'm sorry, I could never get involved with an adventurer.")))), oh))));
        return out;
    }

    // ================================================================= Chieftain Gunthor (2877), stages 30-35
    void gunthor(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.valid(p);
        start(p, () -> {
            if (q.at(p, REFUSED)) return steps(runBack());
            if (!q.at(p, FATHER)) return steps(END);
            return steps(say(GUNTHOR, "Begone, outerlander! Your kind are not welcome here!"),
                    menu("Select an Option", labels("I need to speak with you, chieftain.", "Be quiet and listen."), none(), none()),
                    say(GUNTHOR, "Make it short."), me("Your daughter seeks permission to court an outerlander."), say(GUNTHOR, "WHAT?"),
                    menu("Select an Option", labels("Your daughter seeks permission to court an outerlander.", "Are you deaf?"), none(), none()),
                    say(GUNTHOR, "Do you have ANY idea who we are?"),
                    menu("Select an Option", labels("You're barbarians.", "You're a tribe of primitives."), none(), none()),
                    say(GUNTHOR, "We are the storm that sweeps from the mountains! We are the scourge of these soft lands!"),
                    menu("Select an Option", labels("Please wait a moment.", "Are you finished?"), none(), none()),
                    say(GUNTHOR, "We are the freemen of the ice. You think this is a settlement, but it is a camp of war!"),
                    say(HAAKON, "Chieftain! May I interrupt?"), say(GUNTHOR, "What is it, Haakon?"),
                    say(HAAKON, "We have lived here since before the time of my father. Perhaps we are no longer a camp."),
                    say(GUNTHOR, "Your father? Do you honour him, Haakon?"), say(HAAKON, "Of course!"),
                    say(GUNTHOR, "And do you honour Warlord Gunnar?"), say(HAAKON, "Of course, Chieftain!"),
                    say(GUNTHOR, "Then why do you dishonour his name by abandoning what he fought for?"),
                    say(GUNTHOR, "We will honour our fathers and we will honour Gunnar!"),
                    say(HAAKON, "Yes, Chieftain. You are wise. I am sorry."),
                    say(GUNTHOR, "You! Outerlander!"), me("What?"), say(GUNTHOR, "We are not friends, you and I! We are not allies!"),
                    act(() -> advance(p, guard, FATHER, REFUSED) ? null : steps(END)),
                    runBack());
        }, guard);
    }
    private static Step runBack() {
        List<Step> challenge = steps(say(HAAKON, "Come here and say that to my face, outerlander!"));
        return act(() -> steps(say(GUNTHOR, "Run back to Gudrun and tell her to remember her forefathers!"),
                say(GUNTHOR, "Tell her to think of Gunnar and what he would think of this insult! Now go, before I have Haakon dismember you."),
                menu("Select an Option", labels("I'm going!", "I'd like to see him try.", "I'm going to challenge him right now!"), steps(END), challenge, challenge)));
    }

    // ================================================================= the recital (stage 55 -> 60)
    static final WorldTile LONGHALL_EYE = new WorldTile(3082, 3433, 0), LONGHALL = new WorldTile(3078, 3444, 0),
            CENTRE_EYE = new WorldTile(3088, 3422, 0), CENTRE = new WorldTile(3081, 3426, 0), PAIR_EYE = new WorldTile(3087, 3413, 0);
    private List<Step> recital(Player p, BooleanSupplier guard) {
        return join(join(steps(beginScene(p), camera(p, LONGHALL_EYE, LONGHALL), box("The screen fades out. You and Dororan listen in at the longhall door.")),
                held(p,
                say(DORORAN, "How long have they been in there?"),
                menu("Select an Option", labels("They're just starting.", "You're late."), none(), none()),
                say(DORORAN, "This isn't going to work."),
                menu("Select an Option", labels("Why's that?", "You're so pessimistic."), none(), none()),
                say(DORORAN, "What was I thinking? You should go in there and stop them before Gudrun makes a fool of herself."),
                menu("Select an Option", labels("Okay, I will.", "Don't be silly."),
                        steps(say(DORORAN, "No! Wait, stay here, it's too late now. We'll just have to see how it turns out.")),
                        steps(say(DORORAN, "You're right, it's too late now. We'll just have to see how it turns out."))),
                say(DORORAN, "I can't hear what's happening. Can you hear what's happening?"),
                me("Gunthor is laughing at something."),
                say(DORORAN, "He's probably considering the various tortures he has planned for me."),
                menu("Select an Option", labels("Why would he do that?", "Now you're just being ridiculous."), none(), none()),
                say(DORORAN, "The poem says you can honour your ancestors by settling peacefully on the land they conquered. He'll probably find it insulting."),
                menu("Select an Option", labels("Now's your chance to find out.", "You're doomed."), none(), none()),
                camera(p, CENTRE_EYE, CENTRE),
                box("The scene moves to the centre of the village."),
                say(DORORAN, "I hope they at least give me a decent burial."),
                say(GUNTHOR, "Freemen! Freemen! I have an announcement!"),
                say(KJELL, "Hear the chieftain speak! Hear him!"),
                say(GUNTHOR, "We have always borne the legacy of our ancestors, and we have borne it with honour!"),
                say(KJELL, "FOR GUNNAR!"),
                say(GUNTHOR, "And though we honour them still, the time of our ancestors is past. This is the time of Gunthor!"),
                say(HAAKON, "FOR GUNTHOR!"),
                say(GUNTHOR, "Gunthor says: This is Gunnar's ground, bought with blood! Let it remain Gunnar's ground forever! Here we settle!"),
                say(GUNTHOR, "GUNNAR'S GROUND!"),
                say(HAAKON, "GUNNAR'S GROUND!"),
                camera(p, PAIR_EYE, PAIR_GUDRUN_TILE),
                box("The scene moves to Gudrun, Dororan and you."),
                say(GUDRUN, "That was brilliant! I must know who wrote that poem."),
                say(DORORAN, "Um, that would be me. Hello."),
                say(GUDRUN, "That line about beauty was for me, wasn't it?"),
                say(DORORAN, "Uh, yes."),
                say(GUDRUN, "You're the mystery poet who sent me the gold ring!"),
                say(DORORAN, "Sorry."),
                say(GUDRUN, "I have no idea dwarves could be so romantic! Come here!"),
                box("Gudrun hugs Dororan."))),
                steps(act(() -> {
                    boolean settled = advance(p, guard, RECITAL, SETTLED);
                    endScene(p);
                    if (settled) Native950QuestPresentation.unlockMusic(p, "Gunnarsgrunn"); // wiki: "unlocked just prior to completing"
                    return steps(END);
                })));
    }
    private Step beginScene(Player p) {
        return perform(() -> {
            Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
            Object owner = p.getDialogueManager().getDialogue();
            if (owner != null) p.getTemporaryAttributtes().put(SCENE, owner);
        });
    }
    private static Step camera(Player p, WorldTile eye, WorldTile target) {
        return perform(() -> {
            if (Native950QuestPresentation.cameraMoveTo(p, eye, 1600, 6, 6) & Native950QuestPresentation.cameraLookAt(p, target, 400, 6, 6))
                p.getTemporaryAttributtes().put(CAMERA, Boolean.TRUE);
        });
    }
    /** Every scene page renews the scene's hold, so a slow reader is never released mid-scene (Wolf Whistle's rule). */
    private static List<Step> held(Player p, Step... pages) {
        List<Step> out = new ArrayList<>(pages.length * 2);
        for (Step page : pages) { out.add(perform(() -> renewScene(p))); out.add(page); }
        return out;
    }
    private static void renewScene(Player p) {
        Object owner = p.getTemporaryAttributtes() == null ? null : p.getTemporaryAttributtes().get(SCENE);
        if (owner != null && owner == p.getDialogueManager().getDialogue()) Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
    }
    void endScene(Player p) {
        if (p == null || p.getTemporaryAttributtes() == null) return;
        if (p.getTemporaryAttributtes().remove(SCENE) != null) Native950QuestScene.end(p);
        if (p.getTemporaryAttributtes().remove(CAMERA) != null) Native950QuestPresentation.cameraReset(p);
    }
    /** Ends this quest's scene (and gives the camera back) once its conversation is gone. */
    void sceneTick(Player p) {
        Object owner = p == null || p.getTemporaryAttributtes() == null ? null : p.getTemporaryAttributtes().get(SCENE);
        if (owner != null && p.getDialogueManager().getDialogue() != owner) endScene(p);
        else if (owner == null && p != null && p.getTemporaryAttributtes() != null && p.getTemporaryAttributtes().get(CAMERA) != null) endScene(p);
    }

    // ================================================================= stage 60: Gudrun (2867) and Dororan (2647) together
    void reunion(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.valid(p);
        start(p, () -> {
            if (!q.at(p, SETTLED)) return steps(END);
            return steps(say(GUDRUN_PAIR, "Papa was so impressed by Dororan's poem, he's made him the village poet!"),
                    say(DORORAN_PAIR, "I'm more than a little surprised! He even gave me a house to live in!"),
                    say(GUDRUN_PAIR, "Our people's tradition is that the tribe provides lodging for the poet."),
                    say(DORORAN_PAIR, "It's huge!"),
                    say(GUDRUN_PAIR, "It's not in the village. It's east of here: across the river and north of the road on the way to Varrock. It's a big house with roses outside."),
                    say(DORORAN_PAIR, "I think Gunthor wants to keep me close, but not too close."),
                    say(DORORAN_PAIR, "Oh, I found something there for you! Whoever lived there before left a dozen pairs of boots in the attic."),
                    say(DORORAN_PAIR, "I picked out a pair for you to thank you for all your help."),
                    say(DORORAN_PAIR, "Underneath them all was this magic lamp. You should have it as well!"),
                    say(GUDRUN_PAIR, "We're going to the new house. You should come and visit!"),
                    say(DORORAN_PAIR, "Yes, we'll see you there!"),
                    menu("Select an Option", labels("I'll see you soon.", "I'll consider dropping in."), none(), none()),
                    say(DORORAN_PAIR, "Goodbye!"), say(GUDRUN_PAIR, "Goodbye!"),
                    act(() -> {
                        if (p.getInventory().getFreeSlots() < REWARD.items.length)
                            return steps(box("You don't have room for the two reward items. Speak to Gudrun or Dororan again when you have room."));
                        q.finish(p, n);
                        return steps(END);
                    }));
        }, guard);
    }

    // ================================================================= after the quest, the Leptoc manor
    void manorDororan(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.valid(p) && q.stage(p) == COMPLETE;
        start(p, () -> {
            if (Native950QuestRewards.owed(p, q)) return owedLines(p, n, DORORAN_MANOR);
            switch (jewel(q.questFlags(p))) {
                case 0: return steps(say(DORORAN_MANOR, "Come in, my friend, come in! There is another matter I could use your assistance with."),
                        menu("Select an Option", labels("What is it?", "I want to talk about something else.", "I don't have time right now."),
                                steps(say(DORORAN_MANOR, "I have some more jewellery for Gudrun and I need your help to engrave them."),
                                        menu("Select an Option", labels("What's the first piece?", "I want to talk about something else.", "I don't have time right now."),
                                                steps(say(DORORAN_MANOR, "A magnificent ruby bracelet."), act(() -> piece(p, guard, 0))),
                                                steps(act(() -> somethingElse(p, guard))), steps(END))),
                                steps(act(() -> somethingElse(p, guard))), steps(END)));
                case BRACELET_DECLINED: return again(p, guard, "Do you want to try engraving the ruby bracelet again?", 0);
                case BRACELET_DONE: return next(p, guard, "I have another piece of jewellery to engrave.", "What's this one?", "A fine dragonstone necklace.", 1);
                case NECKLACE_DECLINED: return again(p, guard, "Do you want to try engraving the dragonstone necklace again?", 1);
                case NECKLACE_DONE: return next(p, guard, "I have one last piece of jewellery to engrave.", "What is it?", "An onyx amulet!", 2);
                case AMULET_DECLINED: return again(p, guard, "Do you want to try engraving the onyx amulet again?", 2);
                default: return join(steps(say(DORORAN_MANOR, "Thanks so much for everything you've done for us!")), somethingElse(p, guard));
            }
        }, guard);
    }
    private List<Step> owedLines(Player p, NPC n, int speaker) {
        return steps(say(speaker, speaker == DORORAN_MANOR ? "Oh, I found something there for you! Whoever lived there before left a dozen pairs of boots in the attic." : "Hello!"),
                act(() -> q.claim(p, n) ? steps(END)
                        : steps(box("You don't have room for the two reward items. Speak to Gudrun or Dororan again when you have room."))));
    }
    private List<Step> again(Player p, BooleanSupplier guard, String line, int piece) {
        return steps(say(DORORAN_MANOR, line),
                menu("Select an Option", labels("What do you want engraved on it?", "I want to talk about something else.", "I don't have time right now."),
                        steps(act(() -> piece(p, guard, piece))), steps(act(() -> somethingElse(p, guard))), steps(END)));
    }
    private List<Step> next(Player p, BooleanSupplier guard, String line, String ask, String answer, int piece) {
        return steps(say(DORORAN_MANOR, line),
                menu("Select an Option", labels(ask, "I want to talk about something else.", "I don't have time right now."),
                        steps(say(DORORAN_MANOR, answer), act(() -> piece(p, guard, piece))), steps(act(() -> somethingElse(p, guard))), steps(END)));
    }
    /** Transcript:Dororan's three pieces: {item, level, XP, the engraving, the box line, Dororan's reply}. */
    static final int[] PIECE_ITEM = {RUBY_BRACELET, DRAGONSTONE_NECKLACE, ONYX_AMULET}, PIECE_LEVEL = {42, 72, 90}, PIECE_XP = {2000, 10000, 20000};
    static final String[] PIECE_NAME = {"ruby bracelet", "dragonstone necklace", "onyx amulet"}, PIECE_SHORT = {"bracelet", "necklace", "amulet"},
            PIECE_TEXT = {"'With beauty blessed.'", "There's not much room...how about just 'Gudrun'?", "'The most beautiful girl in the room.'"},
            PIECE_BOX = {"You carefully engrave 'With beauty blessed' onto the ruby bracelet.", "You skilfully engrave 'Gudrun' onto the dragonstone necklace.",
                    "You expertly engrave 'The most beautiful girl in the room' onto the onyx amulet."},
            PIECE_REPLY = {"Magnificent! Outstanding! I will give this to her immediately. Please, come back when you have time.",
                    "Another astonishing piece of work! Please, come back later to see if I have other crafting tasks.", "That's fantastic! Excellent work."};
    private static final String SHAME = "That's a shame. Maybe you can try again another time.";
    private List<Step> piece(Player p, BooleanSupplier guard, int piece) {
        return steps(say(DORORAN_MANOR, PIECE_TEXT[piece]),
                menu("Select an Option", labels("Engrave the " + PIECE_SHORT[piece] + ".", "Don't engrave the " + PIECE_SHORT[piece] + "."),
                        steps(act(() -> engraveJewel(p, guard, piece))),
                        steps(act(() -> { setJewel(p, guard, piece * 2, piece * 2 + 1); return steps(say(DORORAN_MANOR, SHAME)); }))));
    }
    /** "Temporary skill boosts allowed" (wiki Rewards): the current Crafting level is checked. */
    private List<Step> engraveJewel(Player p, BooleanSupplier guard, int piece) {
        if (p.getSkills().getLevel(Skills.CRAFTING) < PIECE_LEVEL[piece])
            return steps(item(PIECE_ITEM[piece], "You need a Crafting level of at least " + PIECE_LEVEL[piece] + " to engrave the " + PIECE_NAME[piece] + "."), say(DORORAN_MANOR, SHAME));
        if (p.isXpLocked()) { p.sendMessage("Your experience is locked, so Dororan's jewellery stays unengraved."); return steps(END); }
        int from = jewel(q.questFlags(p));
        if (from != piece * 2 && from != piece * 2 + 1) return steps(END);
        int flags = (q.questFlags(p) & ~JEWEL_MASK) | ((piece * 2 + 2) << JEWEL_SHIFT);
        if (!q.legalRow(COMPLETE, flags)) return steps(END);
        int delivered = q.flags(p) & Native950QuestRewards.DELIVERED;
        boolean done = Native950QuestExchange.exchange(p, new Item[0], new Item[0], () -> q.word(p),
                () -> guard.getAsBoolean() && jewel(q.questFlags(p)) == from && !p.isXpLocked() && p.getSkills().getLevel(Skills.CRAFTING) >= PIECE_LEVEL[piece],
                () -> { q.set(p, COMPLETE, flags | delivered); p.getSkills().addNative950RewardXp(Skills.CRAFTING, PIECE_XP[piece]); });
        return done ? steps(item(PIECE_ITEM[piece], PIECE_BOX[piece]), say(DORORAN_MANOR, PIECE_REPLY[piece])) : steps(END);
    }
    /** The declined state of a piece (the transcript's "After declining" greeting); a declined piece stays declined. */
    private void setJewel(Player p, BooleanSupplier guard, int from, int to) {
        if (!q.at(p, COMPLETE) || jewel(q.questFlags(p)) != from) return;
        int flags = (q.questFlags(p) & ~JEWEL_MASK) | (to << JEWEL_SHIFT), delivered = q.flags(p) & Native950QuestRewards.DELIVERED;
        if (!q.legalRow(COMPLETE, flags | delivered)) return;
        Native950QuestExchange.exchange(p, new Item[0], new Item[0], () -> q.word(p), () -> guard.getAsBoolean() && jewel(q.questFlags(p)) == from,
                () -> q.set(p, COMPLETE, flags | delivered));
    }
    private List<Step> somethingElse(Player p, BooleanSupplier guard) {
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        Step sub = act(() -> steps(menu("Select an Option", labels("I want to talk about something else.", "Goodbye."),
                steps(act(() -> somethingElse(p, guard))), steps(say(DORORAN_MANOR, "Goodbye!")))));
        labels.add("How are things?");
        branches.add(steps(say(DORORAN_MANOR, "Every morning I wake to sunshine and birdsong! Life is marvellous!"), sub));
        labels.add("This is a very large house.");
        branches.add(steps(say(DORORAN_MANOR, "I know! I don't know where Gunthor would have got such a thing. Maybe Gudrun has some idea."), sub));
        labels.add("I'd like to see the poem you wrote for Gunthor.");
        branches.add(steps(act(() -> giveCopy(p, guard) ? steps(item(POEM_COPY, "Dororan gives you a copy of the poem."), say(DORORAN_MANOR, "There you go!"))
                : steps(box("You don't have room for the poem.")))));
        if (Native950QuestRewards.delivered(p, q) && !owns(p, SWANKY_BOOTS)) {
            labels.add("I seem to have mislaid my swanky boots.");
            branches.add(steps(me("I seem to have mislaid my swanky boots."), act(() -> boots(p, guard))));
        }
        labels.add("Goodbye.");
        branches.add(steps(say(DORORAN_MANOR, "Goodbye!")));
        return steps(say(DORORAN_MANOR, "What can I do for you?"), menuOf("Choose an option:", labels, branches));
    }
    private boolean giveCopy(Player p, BooleanSupplier guard) {
        return q.at(p, COMPLETE) && room(p) && Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(POEM_COPY, 1)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, COMPLETE), () -> { });
    }
    /** Swanky boots: 11 free pairs after the quest's own (wiki: "the initial pair ... plus 11 subsequent reclaims"), then a ruby ring each. */
    private List<Step> boots(Player p, BooleanSupplier guard) {
        if (!q.at(p, COMPLETE) || owns(p, SWANKY_BOOTS)) return steps(END);
        int flags = q.questFlags(p), delivered = q.flags(p) & Native950QuestRewards.DELIVERED;
        if (bootsGiven(flags) < MAX_FREE_BOOTS) {
            int next = flags + 1;
            return steps(say(DORORAN_MANOR, "Not to worry! There are some left. Here you go."), act(() -> {
                boolean done = room(p) && q.legalRow(COMPLETE, next | delivered) && Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SWANKY_BOOTS, 1)},
                        () -> q.word(p), () -> guard.getAsBoolean() && q.questFlags(p) == flags && !owns(p, SWANKY_BOOTS), () -> q.set(p, COMPLETE, next | delivered));
                return done ? steps(item(SWANKY_BOOTS, "Dororan gives you some more boots."), say(DORORAN_MANOR, "Be more careful with these ones! I don't have an infinite supply."))
                        : steps(box("You don't have room for the boots."));
            }));
        }
        boolean ring = carries(p, RUBY_RING);
        return steps(say(DORORAN_MANOR, "You've exhausted my supply of boots!"),
                say(DORORAN_MANOR, "I could rustle up another pair for you, but I'd have to trade for them."),
                say(DORORAN_MANOR, "I have been thinking of giving Gudrun a ruby ring. If you bring me one, I'll trade it for some more boots."),
                menu("Choose an option:", labels(ring ? "Here's a ruby ring." : "I don't have one with me.", "No thanks."),
                        ring ? steps(act(() -> Native950QuestExchange.exchange(p, new Item[]{new Item(RUBY_RING, 1)}, new Item[]{new Item(SWANKY_BOOTS, 1)}, () -> q.word(p),
                                () -> guard.getAsBoolean() && !owns(p, SWANKY_BOOTS), () -> { }) ? steps(item(SWANKY_BOOTS, "You trade Dororan a ruby ring for the boots.")) : steps(END)))
                                : steps(END),
                        steps(END)));
    }

    void manorGudrun(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.valid(p) && q.stage(p) == COMPLETE;
        start(p, () -> {
            if (Native950QuestRewards.owed(p, q)) return owedLines(p, n, GUDRUN_MANOR);
            return steps(say(GUDRUN_MANOR, "Hello!"),
                    menu("Select an Option", labels("I want to ask you something.", "Just passing through."),
                            steps(say(GUDRUN_MANOR, "Of course, what is it?"), act(() -> ask(p))), steps(say(GUDRUN_MANOR, "Goodbye."))));
        }, guard);
    }
    private List<Step> ask(Player p) {
        Step again = act(() -> steps(say(GUDRUN_MANOR, "Of course, what is it?"), act(() -> ask(p))));
        Step bye = say(GUDRUN_MANOR, "Oh, goodbye!");
        List<String> labels = new ArrayList<>();
        List<List<Step>> branches = new ArrayList<>();
        labels.add("How are things with Dororan?");
        branches.add(steps(say(GUDRUN_MANOR, "I really like him. He's funny, vulnerable and nothing like my people."),
                menu("Select an Option", labels("You're going to stay together then?", "I want to ask about something else.", "Goodbye."),
                        steps(say(GUDRUN_MANOR, "Of course!")), steps(again), steps(bye))));
        labels.add("Where did this house come from?");
        branches.add(steps(act(() -> house(p, again, bye))));
        int j = jewel(q.questFlags(p));
        if (j >= BRACELET_DONE) {
            labels.add("Did you like your present?");
            branches.add(steps(say(GUDRUN_MANOR, j >= AMULET_DONE
                    ? "I love my new onyx amulet! Aren't these things really expensive? \"The most beautiful girl in the room.\" Dororan is so sweet! Now, whichever room I'm in, I know I'm the most beautiful!"
                    : j >= NECKLACE_DONE ? "I love this dragonstone necklace he got for me! Isn't it wonderful? I might have it enchanted, so I can easily visit Al Kharid."
                    : "Look at this ruby bracelet he got for me! 'With beauty blessed.' When I recited that line to papa, it took my breath away.")));
        }
        labels.add("Goodbye.");
        branches.add(steps(bye));
        return steps(menuOf("Select an Option", labels, branches));
    }
    private List<Step> house(Player p, Step again, Step bye) {
        return steps(say(GUDRUN_MANOR, "I don't know. Papa said the previous owners left it to him. I don't know why they would do that."),
                menu("Select an Option", labels("Do you have a theory?", "I want to ask about something else.", "Goodbye."),
                        steps(say(GUDRUN_MANOR, "Gunnar always said 'A warrior does not barter; he simply takes!'. I think papa bought the house, but doesn't want anyone to know."),
                                act(() -> house(p, again, bye))),
                        steps(again), steps(bye)));
    }

    // ================================================================= Kjell the bard (2874), from stage 60
    static final String[] SONGS = {"...love you like the stars above...", "...fall for pretty strangers...", "...but I'd do anything for you...", "...there's a place for us...",
            "...you exploded into my heart...", "...I dreamed your dream for you...", "...fall for chains of gold...", "...when you gonna realise..."};
    void kjell(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.valid(p);
        int song = Math.floorMod(roll.applyAsInt(SONGS.length), SONGS.length);
        List<Step> out = steps(say(KJELL_BARD, "Get out of here!"));
        start(p, () -> steps(say(KJELL_BARD, SONGS[song]), say(KJELL_BARD, "Blast!"),
                menu("Select an option", labels("Having trouble there?", "I'll leave you in peace."),
                        steps(say(KJELL_BARD, "I don't need the advice of an outerlander."),
                                menu("Select an option", labels("This music isn't very restful.", "Maybe you should take some lessons.", "I'll leave you in peace."), out, out, out)),
                        steps(END))), guard);
    }

    // ================================================================= items
    /** Transcript "Engraving the ring": the item box after the engraving (stage 20 is already committed). */
    void engraved(Player p) {
        start(p, () -> steps(item(ENGRAVED_RING, "You engrave 'Gudrun the Fair, Gudrun the Fiery' onto the ring.")), () -> Native950QuestReach.ready(p));
    }
    /**
     * "Read" on the poem (19772, or Dororan's later copy 19773): Transcript:Gunnar's Ground (item), stanza by stanza in message
     * boxes. APPROXIMATED: retail opens a scroll interface; no scroll/book interface is verified on this revision.
     */
    void readPoem(Player p, int slot, int id) {
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        start(p, () -> steps(box("<col=000080>Gunnar's Ground</col>"),
                box("Our people dwelt on mountains steeped in lore,<br>A mighty tribe as harsh as any beast<br>Who then, in face of madness swept to war,<br>The warlord Gunnar leading to the east."),
                box("This legacy of honour still lives on<br>In Gunnar's bloodline, fierce to this day.<br>We sing the tales of battles long since won<br>And from his righteous purpose never stray."),
                box("But long is gone the author of that threat<br>And even rolling boulders come to rest,<br>For Gunnar's ground is rich and fruitful yet<br>And Gunnar's blood with beauty blessed."),
                box("Now let these freemen from this conflict cease<br>And let this be the time of Gunthor's peace.")),
                () -> Native950QuestReach.ready(p) && p.getInventory().getItem(slot) == held);
    }
}
