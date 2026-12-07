package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QWhatsMineIsYours.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Conversations and narrated scenes for What's Mine is Yours (Transcript:What's Mine is Yours, read 29 Oct 2026).
 * Elijah / Sir Amik / opening ceremony run inside {@link Native950QuestScene} (NARRATE INSTEAD of camera packets).
 * Family conflict: ten random option sets, calm/anger meter, fail after 10 picks or a full anger bar.
 */
final class Native950QWhatsMineIsYoursDialogue {
    private static final Object SCENE = new Object();
    /** FAMILY flags: calm 0-2, anger 3-5, picks 6-9, FAILED bit 10, RECONCILED bit 11. */
    static final int CALM_MASK = 7, ANGER_SHIFT = 3, ANGER_MASK = 7, PICK_SHIFT = 6, PICK_MASK = 15;
    static final int FAILED = 1 << 10, RECONCILED = 1 << 11;
    static final int CALM_WIN = 5, ANGER_FAIL = 5, PICK_FAIL = 10, PICK_WARN = 7;
    static final int SIR_AMIK = 6513;

    private final Native950QWhatsMineIsYours q;
    Native950QWhatsMineIsYoursDialogue(Native950QWhatsMineIsYours q) { this.q = q; }

    // ================================================================= scene
    private static void start(Player p, Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private Step beginScene(Player p) {
        return perform(() -> {
            Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
            Object owner = p.getDialogueManager().getDialogue();
            if (owner != null) p.getTemporaryAttributtes().put(SCENE, owner);
        });
    }
    private Step endSceneStep(Player p) { return perform(() -> endScene(p)); }
    private List<Step> held(Player p, Step... pages) {
        List<Step> out = new ArrayList<>(pages.length * 2);
        for (Step page : pages) { out.add(perform(() -> renewScene(p))); out.add(page); }
        return out;
    }
    private static void renewScene(Player p) {
        Object owner = p.getTemporaryAttributtes() == null ? null : p.getTemporaryAttributtes().get(SCENE);
        if (owner != null && owner == p.getDialogueManager().getDialogue())
            Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
    }
    void endScene(Player p) {
        if (p != null && p.getTemporaryAttributtes() != null && p.getTemporaryAttributtes().remove(SCENE) != null)
            Native950QuestScene.end(p);
    }
    void sceneTick(Player p) {
        Object owner = p == null || p.getTemporaryAttributtes() == null ? null : p.getTemporaryAttributtes().get(SCENE);
        if (owner != null && p.getDialogueManager().getDialogue() != owner) endScene(p);
    }

    @SuppressWarnings("unchecked")
    private static Step menuOf(String title, List<String> labels, List<List<Step>> branches) {
        return menu(title, labels.toArray(new String[0]), branches.toArray(new List[0]));
    }

    // ================================================================= family meter
    static int calm(int f) { return f & CALM_MASK; }
    static int anger(int f) { return (f >>> ANGER_SHIFT) & ANGER_MASK; }
    static int picks(int f) { return (f >>> PICK_SHIFT) & PICK_MASK; }
    static boolean failed(int f) { return (f & FAILED) != 0; }
    static boolean reconciled(int f) { return (f & RECONCILED) != 0; }
    static int pack(int calm, int anger, int picks, int extra) {
        return (calm & CALM_MASK) | ((anger & ANGER_MASK) << ANGER_SHIFT) | ((picks & PICK_MASK) << PICK_SHIFT) | extra;
    }
    static boolean legalFamily(int flags) {
        if (flags < 0 || (flags & ~((1 << 12) - 1)) != 0) return false;
        if (reconciled(flags)) return calm(flags) >= CALM_WIN && !failed(flags);
        if (failed(flags)) return true;
        return calm(flags) <= 7 && anger(flags) <= 7 && picks(flags) <= PICK_FAIL;
    }

    // ================================================================= Rimmington Elijah scene
    void rimmingtonCutscene(Player p) {
        BooleanSupplier guard = () -> Native950QuestReach.ready(p) && q.at(p, STARTED);
        start(p, () -> {
            List<Step> pages = new ArrayList<>();
            pages.add(beginScene(p));
            pages.addAll(held(p,
                    box("The screen fades. A concealed dwarf and Dark Wizard Elijah stand among the rocks."),
                    me("What's going on there?"),
                    box("Concealed dwarf: Are you sure this will be enough to stop them getting the ore from here?"),
                    box("Dark Wizard Elijah: Anyone who triggers the spell will be lucky to make it away alive."),
                    box("Concealed dwarf: What? I never wanted you to kill anyone!"),
                    box("Dark Wizard Elijah: You said you wanted them dealing with. It's too late now, anyway. Let me get on with it."),
                    box("Elijah casts a spell on a copper rock."),
                    box("Concealed dwarf: Huh? Did you hear something?"),
                    box("Dark Wizard Elijah: I think you're imagining things; there's no one there."),
                    box("Concealed dwarf: No, someone is. Get us out of here quick!"),
                    box("Dark Wizard Elijah: As you wish."),
                    box("They teleport away. The screen fades back.")));
            pages.add(endSceneStep(p));
            pages.add(END);
            return pages;
        }, guard);
    }

    // ================================================================= Doric
    void doric(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        start(p, () -> doricScript(p, n, guard), guard);
    }

    private List<Step> doricScript(Player p, NPC n, BooleanSupplier guard) {
        int id = n.getId();
        if (!q.valid(p)) return steps(say(id, "I'm a bit muddled right now. Come back later."), END);
        int s = q.stage(p);
        if (s == 0) return offer(p, id);
        if (s == STARTED) {
            if ((q.questFlags(p) & MINE_ALL) == MINE_ALL) return oresBack(p, id);
            return steps(say(id, "Hello traveller, what brings you to my humble smithy?"),
                    menu("Select an Option", labels("What did you need me to do again?", "I wanted to use your anvils.", "Do you have any advice for aspiring adventurers?"),
                            steps(say(id, "I need two high-quality copper ores and two high-quality tin ores. Use the mining sites map to find them."),
                                    act(() -> replaceStarter(p, id))),
                            steps(say(id, "I got bigger problems than letting random adventurers use my anvil right now - if you help me, perhaps I could allow you to work with it then."), END),
                            advice(id)));
        }
        if (s == SMITH) {
            if (Native950QuestExchange.ordinaryHeld(p, HQ_DAGGER, 1) && Native950QuestExchange.ordinaryHeld(p, HQ_SWORD, 1))
                return steps(say(id, "Have you made those items yet?"), me("Yes, here they are."),
                        say(id, "Not bad, but we'll need to do a bit more to impress the White Knights."),
                        say(id, "Head to the Artisans' Workshop in Falador and talk to Aksel. He'll be able to finish the weapons for you."),
                        say(id, "Then, head west from there to Falador Castle and present them to Sir Amik's squire Cerlyn."),
                        menu("Select an Option", labels("What is the Artisans' Workshop?", "Where is Sir Amik's squire?", "I'll leave right away."),
                                steps(say(id, "The Artisans' Workshop is where many of the finest dwarven smiths reside. You can find the workshop south of here in Falador; it's in the south-east corner of the city."),
                                        perform(() -> q.progress(p, FINISH, 0)), END),
                                steps(say(id, "You'll find squire Cerlyn on the ground floor of Falador Castle."),
                                        perform(() -> q.progress(p, FINISH, 0)), END),
                                steps(say(id, "Be careful on your journey. If you see that dwarf or wizard again, make sure you take care of yourself."),
                                        perform(() -> q.progress(p, FINISH, 0)), END)));
            return steps(say(id, "Have you made those items yet?"), me("Not yet."),
                    menu("Select an Option", labels("What was I meant to do again?", "I'll make them right away."),
                            steps(say(id, "Withdraw the ore from the bag, smelt two high-quality bronze bars at my furnace, then smith a dagger and a sword on my anvil."),
                                    act(() -> replaceStarter(p, id))),
                            steps(say(id, "Good. Hurry back."), END)));
        }
        if (s == FINISH || s == CERLYN) {
            return steps(say(id, "Hello traveller, what brings you to my humble smithy?"),
                    menu("Select an Option", labels("What did you need me to do again?", "I wanted to use your anvils."),
                            steps(say(id, "Head to Aksel at the Artisans' Workshop, then present the finished weapons to Cerlyn."),
                                    act(() -> replaceWeapons(p, id))),
                            steps(say(id, "I got bigger problems than letting random adventurers use my anvil right now."), END)));
        }
        if (s == FAMILY) return family(p, n, guard);
        if (s == PARTNER) return partner(p, n, guard);
        if (s >= COMPLETE) {
            if (Native950QuestRewards.owed(p, q))
                return steps(say(id, "I've got your reward ready."),
                        act(() -> {
                            Native950QuestRewards.claim(p, q, REWARD, guard);
                            Native950GofannonAmulet.stampFreshReward(p);
                            return steps(END);
                        }));
            return steps(say(id, "Thanks again for everything, partner. Doric & Son is thriving."), END);
        }
        return steps(END);
    }

    private List<Step> offer(Player p, int id) {
        return steps(
                box("What's Mine is Yours is fully voice-acted and features atmospheric music and effects. We suggest that you turn your sound on in order to get the most out of it."),
                say(id, "It's over, it's over..."),
                me("Are you okay? What's over?"),
                say(id, "My business, my life...everything! It's all in ruins."),
                me("Calm down and tell me what's happened."),
                say(id, "Nurmof should have sent his pickaxe order through this week but I've heard nothing. He's been my most loyal customer for years, and he's not the only one to stop. I'm ruined!"),
                menu("Select an Option", labels("Don't worry, I'll help you.", "I'm too busy to help right now.", "I wanted to use your anvil."),
                        steps(me("Don't worry, I'll help you."),
                                act(() -> {
                                    if (p.getSkills().getLevelForXp(com.rs.game.player.Skills.SMITHING) < SMITH_LEVEL)
                                        return steps(say(id, "Perhaps you should get some more experience first. I'd love the help but I need someone who will be able to assist me if we're going to do this."),
                                                box("This quest requires level 5 Smithing."), END);
                                    return steps(accept(p, KEY, "What's Mine is Yours",
                                            steps(say(id, "You'll help me? Thank you!"),
                                                    say(id, "I've been working here as a smith for decades, but over the last few months the number of people ordering from me has fallen."),
                                                    say(id, "When I get new customers, they soon stop ordering from me as well."),
                                                    me("That does sound worrying."),
                                                    say(id, "To make matters worse, I've received word that my son, Boric, finished his studies in the dwarven city of Keldagrim, but he hasn't made it home."),
                                                    say(id, "He should have been back weeks ago. I'm getting too old for this."),
                                                    me("That doesn't seem like a good reason to quit. How many customers do you have left?"),
                                                    say(id, "One. Sir Amik in Falador, the leader of the White Knights."),
                                                    me("How about we make some of your best items and present them to Sir Amik to increase your profile?"),
                                                    say(id, "We could try."),
                                                    me("Excellent. What can I do?"),
                                                    say(id, "Well if you don't mind. I've let things run down lately and I'm out of materials so we're going to need some ore before we begin - two copper ore and two tin ore."),
                                                    say(id, "I should tell you, I use only high-quality ore. You need to know where to look for it, but it produces fine results."),
                                                    act(() -> q.giveStarter(p, id)),
                                                    say(id, "Once you've visited all the mines, you can teleport to the Falador lodestone to get back here quickly."),
                                                    me("Seems straightforward enough to me."),
                                                    say(id, "Thanks for your help. Any other questions before you leave?"),
                                                    menu("Select an Option", labels("Do you have any idea who could be stealing your orders?", "Can't you go yourself?", "I'm leaving now."),
                                                            steps(say(id, "I've got a few people in mind. Don't be fooled, this business is more cutthroat than you'd think."),
                                                                    say(id, "There are dwarves in the mine nearby who would love to take my business from me ? that's where I'm betting my money."), END),
                                                            steps(say(id, "I'm too worried about Boric to think about mining. What if he turned up and needed my help?"), END),
                                                            steps(say(id, "Good. Hurry back."), END))),
                                            steps(say(id, "Don't worry adventurer, you go about your business. I don't expect anyone to put themselves out for me."),
                                                    say(id, "Goodbye adventurer."), END)));
                                })),
                        steps(say(id, "Don't worry adventurer, you go about your business. I don't expect anyone to put themselves out for me."),
                                say(id, "Goodbye adventurer."), END),
                        steps(say(id, "I got bigger problems than letting random adventurers use my anvil right now - if you help me, perhaps I could allow you to work with it then."),
                                menu("Select an Option", labels("I'll help you.", "I'm too busy right now."),
                                        steps(me("I'll help you."), act(() -> {
                                            if (p.getSkills().getLevelForXp(com.rs.game.player.Skills.SMITHING) < SMITH_LEVEL)
                                                return steps(say(id, "Perhaps you should get some more experience first."),
                                                        box("This quest requires level 5 Smithing."), END);
                                            return steps(accept(p, KEY, "What's Mine is Yours",
                                                    steps(say(id, "You'll help me? Thank you!"),
                                                            say(id, "I need two high-quality copper ores and two high-quality tin ores."),
                                                            act(() -> q.giveStarter(p, id)),
                                                            say(id, "Good. Hurry back."), END),
                                                    steps(say(id, "Don't worry adventurer, you go about your business."), END)));
                                        })),
                                        steps(say(id, "Don't worry adventurer, you go about your business."), END)))));
    }

    private List<Step> advice(int id) {
        return steps(me("Do you have any advice for aspiring adventurers?"),
                say(id, "Aye, I know about adventuring, young'un."),
                say(id, "I fought the Kinshra alongside Kara-Meir, and I accompanied her to the dark lands of Morytania!"),
                me("Young'un?"),
                say(id, "You humans are all young to me."),
                me("I suppose that's true. Tell me more about Kara-Meir and Falador."),
                say(id, "Kara broke the back of the Kinshra's siege and challenged their leader. But the cost was high."),
                me("What about Morytania?"),
                say(id, "That's a dark story. How could any of us have guessed the truth about Gar'rth?"),
                me("Tell me more!"),
                say(id, "No, not all adventures end well. Reldo, the Varrock librarian, might be willing to tell you more."), END);
    }

    private List<Step> oresBack(Player p, int id) {
        return steps(me("Doric, the ores were alive!"),
                say(id, "Are you sure? Ore I've come across has always been pretty stoic."),
                me("I saw a wizard casting some kind of spell on the rocks. I also found this diary."),
                say(id, "Let me see that."),
                box("Doric quickly reads through the diary."),
                say(id, "They were trying to target me? Why would someone go to so much effort to try to stop me getting some ore?"),
                me("I don't know. Luckily, I managed to get all the ore you wanted."),
                say(id, "Thank you. Glad you're alright."),
                me("I'm fine. I also found this amulet. Do you know anything about it?"),
                say(id, "Well I don't know anything about that one specifically, but I recognise the design - it's a Gofannon amulet."),
                say(id, "It's said that it allows you to focus more when training."),
                say(id, "It looks a bit damaged at the moment, but let me look at it. I might be able to fix it up once we've finished sorting all this business out."),
                me("Thanks. So, what's next?"),
                say(id, "For now, we should just focus on getting these weapons made."),
                say(id, "If you can smith a bronze sword and a bronze dagger, we can use those as samples to get a new order."),
                say(id, "You'll have to use the ore you just collected to make these weapons as they need to be high-quality."),
                say(id, "Withdraw the ore from the bag and smelt it in the furnace over there, then use my anvil to smith the item."),
                say(id, "It has to be this anvil, mind, as it has been designed especially for working this high-quality ore."),
                me("I'll get on with that now, Doric."),
                perform(() -> q.progress(p, SMITH, 0)), END);
    }

    private List<Step> replaceStarter(Player p, int id) {
        if (Native950QuestExchange.ordinaryHeld(p, ORE_BAG, 1) && Native950QuestExchange.ordinaryHeld(p, MAP, 1))
            return steps(END);
        if (p.getInventory().getFreeSlots() < 2)
            return steps(say(id, "I have a map and an ore bag to help you, but you don't have space at the moment."), END);
        return q.giveStarter(p, id);
    }

    private List<Step> replaceWeapons(Player p, int id) {
        if (Native950QuestExchange.ordinaryHeld(p, HQ_DAGGER, 1) && Native950QuestExchange.ordinaryHeld(p, HQ_SWORD, 1))
            return steps(END);
        if (p.getInventory().getFreeSlots() < 2)
            return steps(say(id, "I'll give you the weapons again, but you're going to need some room to hold them."), END);
        boolean ok = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(HQ_DAGGER, 1), new Item(HQ_SWORD, 1)},
                () -> q.word(p), () -> (q.at(p, FINISH) || q.at(p, CERLYN)) && p.getInventory().getFreeSlots() >= 2, () -> {});
        if (!ok) return steps(say(id, "You don't have room right now."), END);
        return steps(say(id, "I thought as much when this was handed to me."), item(HQ_DAGGER, "You receive the high-quality weapons."), END);
    }

    // ================================================================= family conflict
    private List<Step> family(Player p, NPC n, BooleanSupplier guard) {
        int id = n.getId();
        int f = q.questFlags(p);
        if (reconciled(f)) return partnerOffer(p, id, guard);
        if (failed(f)) {
            return steps(me("Doric, I'm going to help you resolve your issues with Boric."),
                    perform(() -> q.progress(p, FAMILY, 0)),
                    act(() -> familyIntro(p, n, guard)));
        }
        if (picks(f) == 0 && calm(f) == 0 && anger(f) == 0)
            return familyIntro(p, n, guard);
        return familyRound(p, n, guard);
    }

    private List<Step> familyIntro(Player p, NPC n, BooleanSupplier guard) {
        int id = n.getId();
        List<Step> pages = new ArrayList<>();
        pages.add(beginScene(p));
        pages.addAll(held(p,
                box("The screen fades in. You, Boric and Doric stand in Doric's hut."),
                say(id, "Boric! My son, you've returned."),
                box("Boric: Ugh... wasnae my idea."),
                me("Do you want me to tell him or will you?"),
                box("Boric: Fine, I'll do it. It was me who was ruining your business and stealing your customers."),
                say(id, "You? But why?"),
                box("Boric: The fact that you don't know is proof enough of why you deserved it. You chose to send me away instead of letting me stay here with you."),
                box("Boric: It's pretty clear I was a disappointment that you didn't want to deal with any more."),
                say(id, "Son, how could you even think like that? I would never have done that to you."),
                box("Boric: Aye, but you did, didn't you? You're a complete let-down."),
                me("Whoa! Slow it down, let's talk this out quietly and calmly. Maybe then we can resolve whatever issues you both have."),
                box("Doric and Boric are a family at war. Guide the conversation to encourage them to resolve the family conflict. Choose carefully, as you could make the situation worse.")));
        pages.add(endSceneStep(p));
        pages.add(act(() -> familyRound(p, n, guard)));
        return pages;
    }

    private List<Step> familyRound(Player p, NPC n, BooleanSupplier guard) {
        ConflictSet set = ConflictSet.pick(p);
        List<String> labels = new ArrayList<>(3);
        List<List<Step>> branches = new ArrayList<>(3);
        for (ConflictOpt opt : set.options) {
            labels.add(opt.label);
            branches.add(steps(act(() -> applyChoice(p, n, guard, opt))));
        }
        return steps(menuOf("Select an Option", labels, branches));
    }

    private List<Step> applyChoice(Player p, NPC n, BooleanSupplier guard, ConflictOpt opt) {
        int f = q.questFlags(p);
        int c = calm(f), a = anger(f), pk = picks(f) + 1;
        if (opt.delta > 0) c = Math.min(7, c + opt.delta);
        else if (opt.delta < 0) a = Math.min(7, a + (-opt.delta));
        final int calmNow = c, angerNow = a, picksNow = pk;
        List<Step> lines = new ArrayList<>();
        for (String line : opt.lines) {
            if (line.startsWith("Doric: ")) lines.add(say(n.getId(), line.substring(7)));
            else if (line.startsWith("Boric: ")) lines.add(box(line));
            else if (line.startsWith("Player: ")) lines.add(me(line.substring(8)));
            else lines.add(box(line));
        }
        if (calmNow >= CALM_WIN) {
            final int next = pack(calmNow, angerNow, picksNow, RECONCILED);
            lines.add(perform(() -> q.progress(p, FAMILY, next)));
            lines.add(beginScene(p));
            lines.addAll(held(p,
                    box("Boric: Oh pa, I've been a fool. Please ? forgive me."),
                    say(n.getId(), "No more than I. Bah ? c'mere you daft, soppy lad."),
                    box("The screen fades as they embrace.")));
            lines.add(endSceneStep(p));
            lines.add(act(() -> partnerOffer(p, n.getId(), guard)));
            return lines;
        }
        if (angerNow >= ANGER_FAIL) {
            lines.add(box("Boric: Once again, you've proved yourself a stubborn old fool who refuses to listen. Why do I bother with you? You're not a father!"));
            lines.add(say(n.getId(), "Ingrate! To the Abyss with you, then!"));
            lines.add(me("Looks like I've just made things a lot worse. Perhaps I should try again when they've cooled down."));
            lines.add(perform(() -> q.progress(p, FAMILY, pack(0, 0, 0, FAILED))));
            lines.add(END);
            return lines;
        }
        if (picksNow >= PICK_FAIL) {
            lines.add(box("Boric: Well, I guess that's it then. I'm not sure we'll ever get along."));
            lines.add(say(n.getId(), "Son, please, give me another chance."));
            lines.add(box("You didn't resolve the family conflict in time. Once they've calmed down, you should try talking to them again."));
            lines.add(perform(() -> q.progress(p, FAMILY, pack(0, 0, 0, FAILED))));
            lines.add(END);
            return lines;
        }
        lines.add(perform(() -> q.progress(p, FAMILY, pack(calmNow, angerNow, picksNow, 0))));
        if (picksNow == PICK_WARN)
            lines.add(me("I better try to resolve this quickly. They look like they're starting to lose patience with each other."));
        lines.add(act(() -> familyRound(p, n, guard)));
        return lines;
    }

    private List<Step> partnerOffer(Player p, int id, BooleanSupplier guard) {
        return steps(say(id, "I can't thank you enough for what you've done for me."),
                me("It was nothing."),
                box("Boric: It was not! Gods know what I would have done if you hadn't made us talk it out."),
                say(id, "That's why we've decided we're going to relaunch the business...as 'Doric & Son'."),
                me("That's brilliant!"),
                say(id, "In fact, we'd like you to come on board as a business partner. What do you say?"),
                menu("Select an Option", labels("I'd love to.", "Not right now."),
                        steps(me("I'd love to."),
                                say(id, "Excellent, welcome aboard!"),
                                me("So what should a business partner start by doing? Sit back and enjoy the profits while you do all the work?"),
                                say(id, "Umm...actually..."),
                                box("Boric: Don't worry, father, I've got this. Actually, what we'd like our brand new business partner to do is two very simple tasks."),
                                box("Boric: The first thing we need is more space, and when dwarves need space, they dig."),
                                box("Boric: There are some steps over there. Unfortunately, some rocks are blocking the way. We'd like our new business partner to clear it out."),
                                me("Okay. I guess I could do that."),
                                box("Boric: While you're at it, we also need two suits of ornamental armour for the mannequin bases and a new sign making for the shop front."),
                                box("Boric: Do you want those bars now?"),
                                menu("Do you want the bars now?", labels("Yes.", "No."),
                                        steps(act(() -> q.giveBars(p, id))),
                                        steps(perform(() -> q.progress(p, PARTNER, 0)),
                                                say(id, "Come back when you're ready for the bars."), END))),
                        steps(say(id, "Take your time."), END)));
    }

    private List<Step> partner(Player p, NPC n, BooleanSupplier guard) {
        int id = n.getId();
        int f = q.questFlags(p);
        boolean pieces = (f & ORN_ALL) == ORN_ALL;
        boolean rocks = (f & ROCKS_CLEAR) != 0;
        if (pieces && rocks) {
            List<Step> pages = new ArrayList<>();
            pages.add(me("I've cleared the rocks and made the shop pieces."));
            pages.add(say(id, "Perfect! With those ornaments and a clear path into the cave, Doric & Son is ready to open."));
            pages.add(act(() -> {
                Item[] take = new Item[]{new Item(ORN_PLATEBODY, 1), new Item(ORN_CHAINBODY, 1), new Item(SHOP_SIGN, 1)};
                boolean ok = Native950QuestExchange.exchange(p, take, new Item[0], () -> q.word(p),
                        () -> q.at(p, PARTNER) && (q.questFlags(p) & ORN_ALL) == ORN_ALL && (q.questFlags(p) & ROCKS_CLEAR) != 0
                                && Native950QuestExchange.ordinaryHeld(p, ORN_PLATEBODY, 1)
                                && Native950QuestExchange.ordinaryHeld(p, ORN_CHAINBODY, 1)
                                && Native950QuestExchange.ordinaryHeld(p, SHOP_SIGN, 1),
                        () -> {});
                if (!ok) return steps(say(id, "Bring me the ornamental platebody, chainbody and shop sign."), END);
                List<Step> open = new ArrayList<>();
                open.add(beginScene(p));
                open.addAll(held(p,
                        box("A humble gathering for Doric & Son."),
                        box("Doric opens the shop to a small crowd of dwarves and humans."),
                        box("Doric: Welcome, one and all, to Doric & Son!")));
                open.add(endSceneStep(p));
                open.add(act(() -> {
                    Native950QuestRewards.complete(p, q, PARTNER, 0, REWARD, guard);
                    Native950GofannonAmulet.stampFreshReward(p);
                    Native950QuestGuide.clear(p);
                    return steps(box("Congratulations! Quest complete."), END);
                }));
                return open;
            }));
            return pages;
        }
        if (!Native950QuestExchange.ordinaryHeld(p, HQ_BAR, 1) && (f & ORN_ALL) != ORN_ALL) {
            int free = p.getInventory().getFreeSlots();
            int give = Math.min(8, free);
            if (give > 0)
                Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(HQ_BAR, give)},
                        () -> q.word(p), () -> q.at(p, PARTNER) && p.getInventory().getFreeSlots() >= give, () -> {});
        }
        return steps(say(id, pieces ? "The shop pieces look great. Clear the rocks downstairs when you can."
                : rocks ? "The cave is open. Finish smithing the ornamental armour and the shop sign."
                : "Smith the ornamental platebody, chainbody and shop sign, and clear the rocks downstairs."), END);
    }

    // ================================================================= Aksel
    void aksel(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        start(p, () -> akselScript(p, n, guard), guard);
    }
    private List<Step> akselScript(Player p, NPC n, BooleanSupplier guard) {
        int id = n.getId();
        if (q.stage(p) == FINISH) {
            if (!Native950QuestExchange.ordinaryHeld(p, HQ_DAGGER, 1) || !Native950QuestExchange.ordinaryHeld(p, HQ_SWORD, 1))
                return steps(say(id, "Welcome. What brings you to the home of the artisans?"),
                        menu("Select an Option", labels("Doric sent me here with these weapons.", "What's an artisan?", "Tell me more about yourself.", "I've got to go."),
                                steps(me("Doric sent me here with these weapons."), say(id, "What weapons? I don't see anything."), END),
                                artisanLore(id), aboutSelf(id), steps(me("I've got to go."), say(id, "Ah, take care."), END)));
            return steps(say(id, "Welcome! Welcome, lad. I'm Aksel, proud artisan and long-suffering inventor. Glad to make your acquaintance."),
                    menu("Select an Option", labels("Doric sent me here with these weapons.", "What's an artisan?", "Tell me more about yourself.", "I've got to go."),
                            steps(me("Doric sent me here with these weapons."),
                                    say(id, "And look how beautifully made they are - almost as good as if we had made them here ourselves. So what did Doric want us to do with them?"),
                                    me("He told me to bring them to you so you could 'finish' them."),
                                    say(id, "I would be more than happy to help Doric out. The art of finishing requires a delicate hand and more dedication than that of simply creating a blade."),
                                    box("The screen fades. Many hours later, one of Aksel's master smiths finishes your high-quality weapons."),
                                    act(() -> {
                                        boolean ok = Native950QuestExchange.exchange(p,
                                                new Item[]{new Item(HQ_DAGGER, 1), new Item(HQ_SWORD, 1)},
                                                new Item[]{new Item(FIN_DAGGER, 1), new Item(FIN_SWORD, 1)},
                                                () -> q.word(p),
                                                () -> q.at(p, FINISH) && Native950QuestExchange.ordinaryHeld(p, HQ_DAGGER, 1)
                                                        && Native950QuestExchange.ordinaryHeld(p, HQ_SWORD, 1),
                                                () -> q.progress(p, CERLYN, 0));
                                        if (!ok) return steps(say(id, "You'll need space for the finished blades."), END);
                                        return steps(say(id, "With Doric's talents and our finish, these blades are fit for a king."),
                                                me("Sir Amik, actually."),
                                                say(id, "Close enough. You'll want to head to the castle north-west of here and talk to Sir Amik's squire, Cerlyn."),
                                                say(id, "Do you have any more questions before you leave?"),
                                                menu("Select an Option", labels("What's an artisan?", "Tell me more about yourself.", "I've got to go."),
                                                        artisanLore(id), aboutSelf(id), steps(me("I've got to go."), say(id, "Ah, take care."), END)));
                                    })),
                            artisanLore(id), aboutSelf(id), steps(me("I've got to go."), say(id, "Ah, take care."), END)));
        }
        if (q.stage(p) == CERLYN && (!Native950QuestExchange.ordinaryHeld(p, FIN_DAGGER, 1) || !Native950QuestExchange.ordinaryHeld(p, FIN_SWORD, 1))) {
            if (p.getInventory().getFreeSlots() < 2)
                return steps(say(id, "Luckily someone handed them back to me. You don't have room for them now, but I'll keep hold of them until you do."), END);
            return steps(me("I lost those weapons you gave me."),
                    act(() -> {
                        boolean ok = Native950QuestExchange.exchange(p, new Item[0],
                                new Item[]{new Item(FIN_DAGGER, 1), new Item(FIN_SWORD, 1)},
                                () -> q.word(p), () -> q.at(p, CERLYN) && p.getInventory().getFreeSlots() >= 2, () -> {});
                        if (!ok) return steps(say(id, "You don't have room for them now."), END);
                        return steps(say(id, "Luckily somebody handed them back to me. You should take them to Sir Amik before you lose them again."), END);
                    }));
        }
        return steps(say(id, "Welcome. What brings you to the home of the artisans?"),
                menu("Select an Option", labels("What's an artisan?", "Tell me more about yourself.", "I've got to go."),
                        artisanLore(id), aboutSelf(id), steps(me("I've got to go."), say(id, "Ah, take care."), END)));
    }
    private List<Step> artisanLore(int id) {
        return steps(me("What's an artisan?"),
                say(id, "Artisans are a collective of skilled smiths who work towards upholding quality as their principle ethos."),
                say(id, "Smithing can be seen as a coarse, unloving undertaking...bashing out platebodies as quickly as you can. It's not like that here."),
                say(id, "Recently, we've opened our doors to humans. Some of our stauncher members aren't happy about this, but if you work hard I'm sure you'll earn our respect."), END);
    }
    private List<Step> aboutSelf(int id) {
        return steps(me("Tell me more about yourself."),
                say(id, "I built the furnace that rather dominates this room. Took me four and a half years; carved the rock myself. If you need any pointers on how to use it, talk to Egil."),
                say(id, "I don't do much actual smithing any more. I mainly potter around the workshop, helping where I can."), END);
    }

    // ================================================================= Cerlyn + Amik scene
    void cerlyn(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        start(p, () -> cerlynScript(p, n, guard), guard);
    }
    private List<Step> cerlynScript(Player p, NPC n, BooleanSupplier guard) {
        int id = n.getId();
        if (!Native950QuestExchange.ordinaryHeld(p, FIN_DAGGER, 1) || !Native950QuestExchange.ordinaryHeld(p, FIN_SWORD, 1))
            return steps(say(id, "Can I help you?"), me("I have these weapons to present to Sir Amik from Doric."),
                    say(id, "Do you have them with you?"), me("No I forgot them."),
                    say(id, "Perhaps you'll have better luck presenting them if you have them with you."), END);
        return steps(say(id, "Can I help you?"), me("Are you Cerlyn?"),
                say(id, "Yes, that would be me. Paul Cerlyn is my full name, but everyone tends to just call me Cerlyn."),
                me("I have these weapons to present to Sir Amik from Doric."),
                say(id, "I'm sorry, I think you've had your time wasted. One of Doric's workers is already here and meeting with Sir Amik as we speak."),
                me("What? But Doric doesn't have any workers, it must be an imposter. Can you describe them to me?"),
                say(id, "He was a dwarf; good moustache; looked like he knew how to handle an anvil. There really isn't much more to say. I didn't see his face that well, he had a cloak on."),
                say(id, "If you're sure this isn't one of Doric's workers we'd better interrupt this meeting before Sir Amik agrees to anything."),
                say(id, "I'll take those weapons from you. Now let's find Sir Amik."),
                act(() -> {
                    boolean ok = Native950QuestExchange.exchange(p,
                            new Item[]{new Item(FIN_DAGGER, 1), new Item(FIN_SWORD, 1)}, new Item[0],
                            () -> q.word(p),
                            () -> q.at(p, CERLYN) && Native950QuestExchange.ordinaryHeld(p, FIN_DAGGER, 1)
                                    && Native950QuestExchange.ordinaryHeld(p, FIN_SWORD, 1),
                            () -> {});
                    if (!ok) return steps(END);
                    return amikScene(p, guard);
                }));
    }

    private List<Step> amikScene(Player p, BooleanSupplier guard) {
        List<Step> pages = new ArrayList<>();
        pages.add(beginScene(p));
        pages.addAll(held(p,
                box("The screen fades. Sir Amik is speaking with a concealed dwarf."),
                say(SIR_AMIK, "The quality of these blades is excellent."),
                box("Concealed dwarf: Thank you, sir. Doric will be pleased to hear that."),
                say(SIR_AMIK, "Yes, Doric is a superb smith I must say."),
                box("Concealed dwarf: So we have a deal? You agree to do your business with us?"),
                say(SIR_AMIK, "Of course. I'd be happy to use these weapons in the midst of battle."),
                box("You step forward."),
                me("Stop right there! Sir Amik, this is an imposter. It is I who was sent here by Doric."),
                say(SIR_AMIK, "What? Who are you?"),
                me("I was hired by Doric to get these weapons to you. This dwarf has obviously been going round stealing Doric's orders!"),
                box("Concealed dwarf: The old man deserves it. Yes, I've been taking his orders but these weapons were still made by me. They're better than Doric could ever manage."),
                say(SIR_AMIK, "I will not have the White Knights deal with fraudsters. Now tell me; who are you?"),
                box("Concealed dwarf: The name's Boric. I've just returned from Keldagrim and was thinking of setting up shop here."),
                me("Wait, you're Doric's son?"),
                box("Concealed dwarf: Oh, you've heard of me? I'm surprised he remembers to talk about me."),
                me("He's been worried about you since he heard you left Keldagrim and never made it back home!"),
                say(SIR_AMIK, "Whoever you are, I do no appreciate being taken for a fool. Adventurer, as it seems you're working with Doric how would you like to deal with this?"),
                me("I think it's about time Boric faces his father and explains his actions."),
                say(SIR_AMIK, "I agree; I bid you good day."),
                me("Boric, you're coming with me."),
                box("The screen fades. You take Boric back to Doric's hut.")));
        pages.add(endSceneStep(p));
        pages.add(perform(() -> q.progress(p, FAMILY, 0)));
        pages.add(END);
        return pages;
    }

    // ================================================================= Boric
    void boric(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        start(p, () -> {
            int id = n.getId();
            int f = q.questFlags(p);
            if (q.stage(p) == FAMILY && failed(f))
                return steps(say(id, "You can bring me here, but I'm still not going to talk to him. Forget it. He's not worth the effort."), END);
            if (q.stage(p) == FAMILY && reconciled(f))
                return steps(say(id, "Thank you for helping me patch things up with my pa. More exciting than that, though, I have ideas for how to reinvent this business!"),
                        me("That's great. So you're sticking around?"),
                        say(id, "Aye. Talk to my father about it and he'll tell you more."), END);
            if (q.stage(p) == FAMILY)
                return steps(say(id, "Talk to my father if you want to sort this out. I'm done arguing in circles."), END);
            if (q.stage(p) >= PARTNER)
                return steps(say(id, "Thanks again. Father and I are going to make Doric & Son something special."), END);
            return steps(say(id, "Hmm."), END);
        }, guard);
    }

    // ================================================================= conflict data
    private static final class ConflictOpt {
        final String label; final int delta; final String[] lines;
        ConflictOpt(String label, int delta, String... lines) { this.label = label; this.delta = delta; this.lines = lines; }
    }
    private static final class ConflictSet {
        final ConflictOpt[] options;
        ConflictSet(ConflictOpt... options) { this.options = options; }
        static final ConflictSet[] ALL = {
                new ConflictSet(
                        new ConflictOpt("Boric, tell Doric what you thought when Doric sent you away.", 1,
                                "Boric: All I ever wanted was to make you proud. I wanted to study under you and ? when you sent me away ? I was ashamed.",
                                "Doric: You had no need to be. When I sent you to Keldagrim, I knew they would teach you more than I could by myself. You've done more than enough to make me proud 100 times over.",
                                "Boric: Thank you father, thank you.", "You calm the family conflict slightly."),
                        new ConflictOpt("Boric, tell Doric about how you sabotaged Doric's business.", -1,
                                "Boric: Stealing your precious pickaxe order with Nurmof was pretty funny. It took me so long to convince him, but he finally came around to seeing you as the old fool that you are.",
                                "Doric: How could you?", "It looks like they're getting angrier with each other."),
                        new ConflictOpt("Boric, tell Doric who stole the cookie from the cookie jar.", 0,
                                "Boric: Doric stole the cookie from the cookie jar!", "Doric: Who, me?", "Boric: Yes, you!",
                                "Doric: Not me, couldn't be!", "It doesn't look like that's made it any better or worse.")),
                new ConflictSet(
                        new ConflictOpt("Doric, tell Boric what you thought when Boric was born.", 1,
                                "Doric: When I first held you as a baby, I saw the foundation upon which a strong future could be built. Believe that, if nothing else.",
                                "Boric: I ? I do believe you, father.", "You calm the family conflict slightly."),
                        new ConflictOpt("Doric, tell Boric what you had for dinner last night.", 0,
                                "Doric: A lovely, tasty mackerel.", "Boric: Are we not meant to be resolving our issues, not talking about fish?",
                                "It doesn't look like that's made it any better or worse."),
                        new ConflictOpt("Doric, tell Boric how much work he was when he was a month old.", -1,
                                "Doric: I can work an anvil dawn to dusk, but nothing prepared me for the rigours of raising an infant. I didn't sleep for days!",
                                "Boric: So I was too much trouble back then, as well?", "Doric: I didn't mean that, don't take it that way.",
                                "Boric: Weak. No wonder you sent me away.", "It looks like they're getting angrier with each other.")),
                new ConflictSet(
                        new ConflictOpt("Boric, tell Doric why you wanted to stay here.", 1,
                                "Boric: I wanted to stay here with you and learn to be a smith here, not by a stranger in Keldagrim. You're the person who I spent my life looking up to.",
                                "Doric: I'm so sorry, lad. I wanted you to get the best out of life and I never thought to ask what you wanted.",
                                "You calm the family conflict slightly."),
                        new ConflictOpt("Boric, tell Doric how you felt let down when growing up.", -1,
                                "Boric: I felt ashamed. All I ever wanted was to apprentice under you and make you proud, but you seemed more determined to send me off to Keldagrim.",
                                "Doric: Lad, all I wanted was for you to succeed.", "Boric: You should have asked what I wanted.",
                                "It looks like they're getting angrier with each other."),
                        new ConflictOpt("Boric, tell Doric how he failed as a father.", -1,
                                "Boric: If your plan was to teach me to fight and fend for myself, even in exile and dishonour, then you've done that.",
                                "Boric: You're no father to me!", "It looks like they're getting angrier with each other.")),
                new ConflictSet(
                        new ConflictOpt("Doric, tell Boric what your favourite colour is.", 0,
                                "Doric: My favourite color is blue. It has a certain quality I feel I can relate to.",
                                "Boric: I have no idea what this has to do with anything.",
                                "It doesn't look like that's made it any better or worse."),
                        new ConflictOpt("Doric, tell Boric what you want Boric's future to be.", 1,
                                "Doric: I always imagined you heading to Keldagrim, learning the trade there and then setting up your own business and being successful. More successful than me, anyway.",
                                "Boric: What if I wanted to work alongside you, as a family? There's honour in that! If you'd just asked...",
                                "Doric: You're right. I should have. I'm sorry, lad.", "You calm the family conflict slightly."),
                        new ConflictOpt("Doric, tell Boric how you enjoyed life while he was away.", -1,
                                "Doric: Life has been hectic but good. I've lived these last few years with no regrets.",
                                "Boric: Not even about denying me my place here?", "It looks like they're getting angrier with each other.")),
                new ConflictSet(
                        new ConflictOpt("Boric, tell Doric what you thought of Keldagrim.", 1,
                                "Boric: It was good; I liked the big city. I've got ideas for how to become an even greater smith than you.",
                                "Doric: That's my boy. I always wanted you to dream big.",
                                "Boric: In a way, I suppose you've helped me do that.", "You calm the family conflict slightly."),
                        new ConflictOpt("Boric, tell Doric where you've been staying.", 0,
                                "Boric: Wherever I could find shelter, really. I spent a lot of time sleeping in mines to make sure I could keep up with the orders I was stealing from you.",
                                "Doric: You expect me to feel sorry for you? If you'd come home, you wouldn't have had to sleep rough.",
                                "It doesn't look like that's made it any better or worse."),
                        new ConflictOpt("Boric, tell Doric when you started resenting Doric.", -1,
                                "Boric: Always the same - you've got no idea! I've felt like this for years. Even before you kicked me out, you always spoke of sending me away. So much for family.",
                                "Doric: You've got it all wrong.", "Boric: I don't think so.",
                                "It looks like they're getting angrier with each other.")),
                new ConflictSet(
                        new ConflictOpt("Doric, tell Boric what his favourite toy was when he was young.", 0,
                                "Doric: Your favourite toy was a little bear you used to call Terrence. You took him everywhere with you.",
                                "Boric: As much as I love reminiscing about the past I'm not sure how this is helping.",
                                "It doesn't look like that's made it any better or worse."),
                        new ConflictOpt("Doric, tell Boric how you felt bringing Boric up alone.", 1,
                                "Doric: Ever since your mother left us, I've had to bring you up alone. I might not have always been the greatest father but I've always had your best interests at heart. I miss her. And I miss you too.",
                                "Boric: I miss her too pa. I...suppose you didn't do a terrible job of me.",
                                "You calm the family conflict slightly."),
                        new ConflictOpt("Doric, tell Boric how hard it was bringing Boric up alone.", -1,
                                "Doric: Raising a child alone is no small feat. It took all I had at times.",
                                "Boric: All you had? Don't you see what the problem is here?", "Doric: I didn't mean it like that Boric.",
                                "It looks like they're getting angrier with each other.")),
                new ConflictSet(
                        new ConflictOpt("Boric, tell Doric why you sabotaged Doric's business.", -1,
                                "Boric: I wanted to teach you a lesson, make you remember that you have a son who still exists. When you sent me away it was pretty clear what your feelings were, you just wanted me gone from your life!",
                                "Boric: You had plenty of opportunities to change and you never did.",
                                "Doric: If only you could understand how stupid what you're saying actually is.",
                                "It looks like they're getting angrier with each other."),
                        new ConflictOpt("Boric, tell Doric about your graduation.", 1,
                                "Boric: At graduation, I was one of the few in the class to finish with Honours. They said I had done great and could be a master smith in years to come.",
                                "Doric: I'm so proud of you, son. I knew you'd accomplish great things in life.",
                                "Boric: It's...it's good to hear you say that.", "You calm the family conflict slightly."),
                        new ConflictOpt("Boric, tell Doric what you think about kittens.", 1,
                                "Boric: They're just so cute! I love them!", "Doric: If you come home, maybe we could get one.",
                                "Boric: Really?", "Doric: Sure, anything for my son.", "You calm the family conflict slightly.")),
                new ConflictSet(
                        new ConflictOpt("Doric, tell Boric about your past.", 0,
                                "Doric: My years in Keldagrim were good, but were filled with fighting; coming here I thought I'd be able to get some peace at last - but even then I only just dodged death when my house was burned down.",
                                "Boric: I know you've had it tough, father, but you can't blame the past for decisions you made.",
                                "It doesn't look like that's made it any better or worse."),
                        new ConflictOpt("Doric, tell Boric what you think about Boric's current attitude.", -1,
                                "Doric: Boric, the way you've behaved is utterly reprehensible. I can't even believe you're my son anymore!",
                                "Boric: Hah! Any excuse - you always wanted me gone!",
                                "It looks like they're getting angrier with each other."),
                        new ConflictOpt("Doric, tell Boric what you hoped sending him away would teach him.", 1,
                                "Doric: I always hoped sending you to Keldagrim would give you new opportunities and ideas beyond those I could offer you.",
                                "Doric: Trust me ? it was done with good intentions.",
                                "Boric: Well, I guess you just wanted the best for me.", "You calm the family conflict slightly.")),
                new ConflictSet(
                        new ConflictOpt("Doric, tell Boric why you sent him to Keldagrim.", 1,
                                "Doric: Boric, I sent you away because I wanted a better life for you. A life beyond what I could offer you here.",
                                "Doric: Whatever you might think of me, I am your father and I will always be looking out for you.",
                                "Boric: You should have talked to me about it, father. I understand why you did it but I wanted to stay with you.",
                                "You calm the family conflict slightly."),
                        new ConflictOpt("Doric, tell Boric how much fun you've had without Boric.", -1,
                                "Doric: These last years have had their fair share of good moments. Getting drunk at the Dwarven Mine springs immediately to mind.",
                                "Boric: Aren't you meant to say you missed me?", "It looks like they're getting angrier with each other."),
                        new ConflictOpt("Doric, tell Boric about any new items you've made.", 0,
                                "Doric: Oh Boric, you should see some of the new things I've created. Whole new designs that people have never even dreamed of!",
                                "Boric: Are you avoiding the subject on purpose?",
                                "It doesn't look like that's made it any better or worse.")),
                new ConflictSet(
                        new ConflictOpt("Boric, tell Doric why you sleep with a teddy.", 0,
                                "Boric: What? How do you know about that?",
                                "Player: Elementary! You see, I noticed on your fingers not just the dirt that comes from working as a smith but also the fibres that could only have come from a teddy bear.",
                                "Player: The fact they are visible means you must regularly sleep with it - and grip it quite tightly at that.",
                                "Doric: You still sleep with Terrance?", "Boric: No...maybe...I don't wannae talk about it!",
                                "It doesn't look like that's made it any better or worse."),
                        new ConflictOpt("Boric, tell Doric what you thought of your education.", 1,
                                "Boric: What do you want me to say? It was good, okay? I learned some new techniques and I made some friends.",
                                "Doric: All I ever wanted for you, son, was the best. You'd never have got that if you stayed here.",
                                "Boric: Aye ? I suppose I did alright out of it.", "You calm the family conflict slightly."),
                        new ConflictOpt("Boric, tell Doric about the dark wizard.", -1,
                                "Boric: I paid him to disrupt your business, but all he wanted to do was to hurt people.",
                                "Doric: What were you thinking? If someone had been hurt, their blood would have been on your hands.",
                                "It looks like they're getting angrier with each other.")),
        };
        private static final Object USED = new Object();
        @SuppressWarnings("unchecked")
        static ConflictSet pick(Player p) {
            List<Integer> pool = (List<Integer>) p.getTemporaryAttributtes().get(USED);
            if (pool == null || pool.isEmpty()) {
                pool = new ArrayList<>();
                for (int i = 0; i < ALL.length; i++) pool.add(i);
                Collections.shuffle(pool, ThreadLocalRandom.current());
                p.getTemporaryAttributtes().put(USED, pool);
            }
            return ALL[pool.remove(0)];
        }
    }
}
