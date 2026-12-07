package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.utils.Utils;

import java.util.List;

import static com.rs.game.player.client.Native950QDragonSlayer.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Dragon Slayer conversations, line for line from <a href="https://runescape.wiki/w/Transcript:Dragon_Slayer">Transcript:Dragon Slayer</a>
 * plus Transcript:Guildmaster, Transcript:Oziach and Transcript:Duke Horacio for the lines around the quest (read 23 Sep 2026).
 * Every action re-checks its own exact stage; every item movement goes through {@link Native950QuestExchange}.
 */
final class Native950QDragonSlayerTalk {
    private Native950QDragonSlayerTalk() { }

    static List<Step> script(Native950QDragonSlayer q, Player p, NPC n) {
        if (!q.valid(p)) return steps(say(n.getId(), "Your saved quest progress is not supported. It has been kept unchanged."));
        if (guildmaster(n)) return guildmasterTalk(q, p, n);
        if (oziach(n)) return oziachTalk(q, p, n);
        if (duke(n)) return dukeTalk(q, p, n);
        if (oracle(n)) return oracleTalk(q, p, n);
        if (wormbrain(n)) return wormbrainTalk(q, p, n);
        if (general(n)) return generalTalk(q, p, n);
        if (klarense(n)) return klarenseTalk(q, p, n);
        if (draynorNed(n)) return draynorNedTalk(q, p, n);
        if (shipNed(n)) return shipNedTalk(q, p, n);
        if (shipJenkins(n)) return jenkinsTalk(q, p, n);
        if (crandorNed(n)) return crandorNedTalk(q, p, n);
        return steps(END);
    }

    // ---------------------------------------------------------------------------------------------- the Guildmaster
    static List<Step> guildmasterTalk(Native950QDragonSlayer q, Player p, NPC n) {
        final int g = n.getId();
        int s = q.stage(p);
        List<Step> place = steps(me("What is this place?"),
                say(g, "This is the Champions' Guild. Only adventurers who have proved themselves worthy by gaining influence from quests are allowed in here."));
        if (s == 0) return steps(say(g, "Greetings!"), menu("Select an Option", labels("What is this place?", "Can I have a quest?"), place, steps(
                me("Can I have a quest?"), say(g, "Aha!"),
                say(g, "Yes! A mighty and perilous quest fit only for the most powerful champions! And, at the end of it, you will earn the right to wear the legendary rune platebody!"),
                // APPROXIMATED: retail opens the Quest Overview for Accept Quest / Not Right Now (1500:410 stays disarmed, as for every quest here).
                accept(p, KEY, "Dragon Slayer",
                        steps(me("So, what is this quest?"),
                                say(g, "You'll have to speak to Oziach, the maker of rune armour. He sets the quests that champions must complete in order to wear it."),
                                say(g, "Oziach lives in a hut, by the cliffs to the west of Edgeville. He can be a little...odd...sometimes, though.")),
                        steps(me("On second thoughts, a mighty and perilous quest fit only for the most powerful champions isn't something I want to commit to at the moment. Maybe later."),
                                say(g, "Very well. Return when are ready."))))));
        if (s == STARTED) return steps(say(g, "Greetings!"), menu("Select an Option", labels("What is this place?", "Can I have a quest?"), place, steps(
                me("Can I have a quest?"), say(g, "You're already on a quest for me, if I recall correctly. Have you talked to Oziach yet?"), me("No, not yet."),
                say(g, "Well, he's the only one who can grant you the right to wear rune platemail. He lives in a hut, by the cliffs west of Edgeville."),
                me("Okay, I'll go and talk to him."))));
        if (s == OZIACH_TASK) return steps(say(g, "Greetings!"), menu("Select an Option", labels("What is this place?", "I talked to Oziach..."), place, join(steps(
                me("I talked to Oziach and he gave me a quest."), say(g, "Oh? What did he tell you to do?"), me("Defeat the dragon of Crandor."),
                say(g, "The dragon of Crandor?"), me("Um, yes..."), say(g, "Goodness, he hasn't given you an easy job, has he?")),
                join(aboutElvarg(g), join(steps(act(() -> { if (q.at(p, OZIACH_TASK)) q.set(p, BRIEFED, 0); return q.at(p, BRIEFED) ? null : steps(END); })), crandor(q, p, n))))));
        if (s == SLAIN) return steps(say(g, "Greetings!"), menu("Select an Option", labels("What is this place?", "I killed the dragon!"), place, steps(
                me("I killed the dragon!"), say(g, "Really? That's amazing!"),
                say(g, "You are a true hero. There's no way that Oziach can refuse to sell you rune platemail now. You should tell him at once!"))));
        if (s == COMPLETE) return steps(say(g, "Greetings!"), menu("Select an Option", labels("What is this place?", "Can I have another key to Melzar's Maze?"), place, steps(
                me("Can I have another key to Melzar's Maze?"), act(() -> {
                    if (Native950QuestExchange.owns(p, MAZE_KEY)) return steps(say(g, "I think you've already got a key. Maybe you should check your bank."));
                    // Transcript:Guildmaster has no full-backpack line after the quest: the refusal is a chat line (not from the transcript)
                    return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(MAZE_KEY)}, () -> q.word(p), () -> Native950QuestReach.nearNpc(p, n) && !Native950QuestExchange.owns(p, MAZE_KEY), () -> { })
                            ? steps(say(g, "Of course! Here you go.")) : steps(perform(() -> p.sendMessage("You don't have enough inventory space for the key.")));
                }))));
        // stages 3-8: "About my quest to kill the dragon..." returns to the briefing's second half
        return steps(say(g, "Greetings!"), menu("Select an Option", labels("What is this place?", "About my quest to kill the dragon..."), place,
                join(steps(me("About my quest to kill the dragon...")), crandor(q, p, n))));
    }
    private static List<Step> aboutElvarg(int g) {
        return steps(me("What's so special about this dragon?"),
                say(g, "Thirty years ago, Crandor was a thriving community with a great tradition of mages and adventurers. Many Crandorians even earned the right to be part of the Champions' Guild!"),
                say(g, "One of their adventurers went too far, however. He descended into the volcano in the centre of Crandor and woke the dragon Elvarg."),
                say(g, "He must have fought valiantly against the dragon because they say that, to this day, she has a scar down her side,"),
                say(g, "but the dragon still won the fight. She emerged and laid waste to the whole of Crandor with her fire breath!"),
                say(g, "Some refugees managed to escape in fishing boats. They landed on the coast, north of Rimmington, and set up camp but the dragon followed them and burned the camp to the ground."),
                say(g, "Out of all of the people of Crandor there were only three survivors: a trio of wizards who used magic to escape. Their names were Thalzar, Lozar and Melzar."));
    }
    /** From "If you're serious about taking on Elvarg..." to the five-topic menu; each answer records what the player was told. */
    private static List<Step> crandor(Native950QDragonSlayer q, Player p, NPC n) {
        final int g = n.getId();
        List<Step> going = steps(me("Okay, I'll get going!"));
        List<Step> route = steps(me("How can I find the route to Crandor?"),
                say(g, "Only one map exists that shows the route through the reefs of Crandor. The map was split into three pieces by Melzar, Thalzar and Lozar, the wizards who escaped form the dragon. Each of them took one piece."));
        List<Step> melzar = steps(me("Where is Melzar's map piece?"), tell(q, p, TOLD_MELZAR),
                say(g, "Melzar built a castle on the site of the Crandorian refugee camp, north of Rimmington. He's locked himself in there and no one's seen him for years."),
                say(g, "The inside of his castle is like a maze, and is populated by undead monsters. Maybe, if you could get all the way through the maze, you could find his piece of the map."),
                act(() -> {
                    if (Native950QuestExchange.ordinaryHeld(p, MAZE_KEY, 1) || !q.between(p, BRIEFED, ON_CRANDOR)) return null;
                    List<Step> key = steps(say(g, "Adventurers sometimes go in there to prove themselves, so I can give you this key to Melzar's Maze."));
                    key.add(act(() -> Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(MAZE_KEY)}, () -> q.word(p),
                            () -> Native950QuestReach.nearNpc(p, n) && !Native950QuestExchange.ordinaryHeld(p, MAZE_KEY, 1), () -> { })
                            ? steps(item(MAZE_KEY, "The Guildmaster hands you a key."))
                            : steps(say(g, "Ask me about Melzar's map piece again when you have enough free inventory space for the key."))));
                    return key;
                }));
        List<Step> thalzar = steps(me("Where is Thalzar's map piece?"), tell(q, p, TOLD_THALZAR),
                say(g, "Thalzar was the most paranoid of the three wizards. He hid his map piece and took the secret of its location to his grave."),
                say(g, "I don't think you'd be able to find out where it is by ordinary means. You'll need to talk to the Oracle on Ice Mountain."));
        List<Step> lozar = steps(me("Where is Lozar's map piece?"), tell(q, p, TOLD_LOZAR),
                say(g, "A few weeks ago, I'd have told you to speak to Lozar herself, in her house across the river from Lumbridge."),
                say(g, "Unfortunately, goblin raiders killed her and stole everything. One of the goblins from the Goblin Village probably has the map piece now."));
        List<Step> ship = steps(me("Where can I find the right ship?"), tell(q, p, TOLD_SHIP),
                say(g, "Even if you find the right route, only a ship made to the old crandorian design would be able to navigate through the reefs to the island."),
                say(g, "If there's still one in existence, it's probably in Port Sarim."),
                say(g, "Then, of course, you'll need to find a captain willing to sail to Crandor, and I'm not sure where you'd find one of them!"));
        List<Step> shield = steps(me("How can I protect myself from the dragon's breath?"), tell(q, p, TOLD_SHIELD),
                say(g, "That part shouldn't be too difficult, actually. I believe the Duke of Lumbridge has a special shield in his armoury that is enchanted against dragon's breath."));
        List<Step> special = aboutElvarg(g);
        List<Step> top = steps(say(g, "If you're serious about taking on Elvarg, first you'll need to get to Crandor. The island is surrounded by dangerous reefs, so you'll need a ship capable of getting through them and a map to show you the way."),
                say(g, "When you reach Crandor, you'll also need some kind of protection against the dragon's breath."));
        // the menus after each answer, as the transcript lays them out (they lead back to each other)
        route.add(menu("Select an Option", labels("Where is Melzar's map piece?", "Where is Thalzar's map piece?", "Where is Lozar's map piece?"), melzar, thalzar, lozar));
        melzar.add(menu("Select an Option", labels("Where is Thalzar's map piece?", "Where is Lozar's map piece?", "Where can I find the right ship?", "How can I protect myself from the dragon's breath?", "Okay, I'll get going!"), thalzar, lozar, ship, shield, going));
        thalzar.add(menu("Select an Option", labels("Where is Melzar's map piece?", "Where is Lozar's map piece?", "Where can I find the right ship?", "How can I protect myself from the dragon's breath?", "Okay, I'll get going!"), melzar, lozar, ship, shield, going));
        lozar.add(menu("Select an Option", labels("Where is Melzar's map piece?", "Where is Thalzar's map piece?", "Where can I find the right ship?", "How can I protect myself from the dragon's breath?", "Okay, I'll get going!"), melzar, thalzar, ship, shield, going));
        ship.add(menu("Select an Option", labels("How can I find the route to Crandor?", "How can I protect myself from the dragon's breath?", "Okay, I'll get going!"), route, shield, going));
        shield.add(menu("Select an Option", labels("How can I find the route to Crandor?", "Where can I find the right ship?", "Okay, I'll get going!"), route, ship, going));
        special.addAll(top);
        List<Step> topics = steps(menu("Select an Option", labels("How can I find the route to Crandor?", "Where can I find the right ship?", "How can I protect myself from the dragon's breath?", "What so special about this dragon?", "Okay, I'll get going!"),
                route, ship, shield, special, going));
        special.addAll(topics);
        return join(top, topics);
    }
    /** Records a briefing topic (stages 3-8 only; a no-op elsewhere). */
    private static Step tell(Native950QDragonSlayer q, Player p, int bit) { return perform(() -> { if (q.between(p, BRIEFED, ON_CRANDOR)) q.flag(p, bit); }); }

    // ---------------------------------------------------------------------------------------------- Oziach
    static List<Step> oziachTalk(Native950QDragonSlayer q, Player p, NPC n) {
        final int o = n.getId();
        int s = q.stage(p);
        List<Step> notFriend = steps(me("I'm not your friend."), say(o, "I'm surprised if you're anyone's friend with those kind of manners."));
        List<Step> niceDay = steps(me("Yes, it's a very nice day."), say(o, "Aye, may the gods walk by yer side. Now leave me alone."));
        if (s == 0) return steps(me("Good day to you."), say(o, "Aye, 'tis a fair day my friend."),
                menu("Select an Option", labels("I'm not your friend.", "Yes, it's a very nice day."), notFriend, niceDay));
        if (s == STARTED) {
            List<Step> giveQuest = steps(menu("Select an Option", labels("I thought you were going to give me a quest.", "That's a pity. I'm not a hero."),
                    steps(me("I thought you were going to give me a quest."), say(o, "*Sigh*"), say(o, "All right, I'll give ye a quest. I'll let ye wear my rune platemail if ye..."),
                            say(o, "Slay the dragon of Crandor!"),
                            menu("Select an Option", labels("A dragon, that sounds like fun.", "I may be a champion, but I don't think I'm up to dragon-killing yet."),
                                    steps(act(() -> { if (q.at(p, STARTED)) q.set(p, OZIACH_TASK, 0); return q.at(p, OZIACH_TASK) ? null : steps(END); }),
                                            me("A dragon, that sounds like fun!"),
                                            say(o, "Hah, yes, you are a typical reckless adventurer, aren't you? Now go kill the dragon and get out of my face."),
                                            me("But how can I defeat the dragon?"),
                                            say(o, "Go talk to the Guildmaster in the Champions' Guild. He'll help ye out if yer so keen on doing a quest. I'm not going to be handholding any adventurers.")),
                                    steps(me("I may be a champion, but I don't think I'm up to dragon-killing yet."), say(o, "Yes, I can understand that. Yer a coward.")))),
                    steps(me("That's a pity. I'm not a hero."), say(o, "Aye, I ken tell!"))));
            List<Step> guildmasterTold = join(steps(me("The Guildmaster of the Champions' Guild told me."),
                    say(o, "Yes, I suppose he would, wouldn't he? He's always sending you fancy-pants 'heroes' up to bother me. Telling me I'll give them a quest or sommat like that."),
                    say(o, "Well, I'm not going to let just anyone wear my rune platemail. It's only for heroes. So leave me alone.")), giveQuest);
            List<Step> detective = steps(me("I am a master detective."));
            if (Native950QuestRegistry.status(p, 78) == 2) { detective.add(me("I solved the Sinclair murder mystery by myself!")); detective.add(say(o, "Never 'eard of yer.")); }
            detective.add(say(o, "Well, however you found out about it, I'm not going to let just anyone wear my rune platemail. It's only for heroes. So leave me alone."));
            detective.addAll(giveQuest);
            List<Step> platebody = steps(me("Can you sell me a rune platebody?"), say(o, "So, how does thee know I 'ave some?"),
                    menu("Select an Option", labels("The Guildmaster of the Champions' Guild told me.", "I am a master detective."), guildmasterTold, detective));
            return steps(me("Good day to you."), say(o, "Aye, 'tis a fair day my friend."),
                    menu("Select an Option", labels("Can you sell me a rune platebody?", "I'm not your friend.", "Yes, it's a very nice day."), platebody, notFriend, niceDay));
        }
        if (s < SLAIN) return steps(me("Good day to you."), say(o, "Have ye slayed that dragon yet?"), me("Um... no."), say(o, "Be off with ye then."));
        if (s == SLAIN) {
            List<Step> done = steps(me("Good day to you."), say(o, "Have ye slayed that dragon yet?"), me("Yes, I have!"));
            if (Native950QuestExchange.ordinaryHeld(p, ELVARG_HEAD, 1))
                done.addAll(steps(me("I have its head here."), say(o, "You actually did it?"), say(o, "I underestimated ye, adventurer. I apologise."),
                        say(o, "Yer a true hero, and I'd be happy to sell ye rune platebodies.")));
            done.add(act(() -> {
                if (!q.at(p, SLAIN)) return steps(END);
                if (p.getInventory().getFreeSlots() < 3) { p.sendMessage("<col=ae0000>You need to clear three spaces in your backpack to accept your reward.</col>"); return steps(END); }
                Native950QuestRewards.complete(p, q, SLAIN, q.questFlags(p), Native950QDragonSlayer.reward(), () -> Native950QuestReach.nearNpc(p, n));
                if (q.at(p, COMPLETE)) {
                    q.discardHeads(p); // the head "disappears after the Dragon Slayer quest", from the bank too (wiki, 7 March 2022)
                    // "Congratulations! Quest complete!" is followed by Oziach's menu: offered once the completion scroll closes
                    p.getTemporaryAttributtes().put(Native950QDragonSlayer.THANKS, new Native950QDragonSlayer.Thanks(n, Native950QuestNpcs.tick()));
                }
                return steps(END);
            }));
            return done;
        }
        // complete
        if (Native950QuestRewards.owed(p, q))
            return steps(me("Good day to you."), act(() -> Native950QuestRewards.claim(p, q, Native950QDragonSlayer.reward(), () -> Native950QuestReach.nearNpc(p, n))
                    ? steps(say(o, "Yer a true hero, and I'd be happy to sell ye rune platebodies.")) : steps(END)));
        List<Step> buy = buyArmour(p, n);
        List<Step> key = steps(me("Can I have another key to Melzar's Maze?"),
                say(o, "It's the Guildmaster in the Champion's Guild who hands those keys out now. Go talk to him. No need to bother me if you don't need armour."));
        return steps(me("Good day to you."), say(o, "Aye, 'tis a fair day, mighty dragon-slaying friend."),
                menu("Select an Option", labels("Can I buy a rune platebody now, please?", "I'm not your friend.", "Yes, it's a very nice day.", "Can I have another key to Melzar's Maze?"), buy, notFriend, niceDay, key));
    }

    /** "Can I buy a rune platebody now please?" -> Oziach's Armour. */
    private static List<Step> buyArmour(Player p, NPC n) {
        return steps(me("Can I buy a rune platebody now please?"), act(() -> {
            p.getDialogueManager().finishDialogue();
            Native950Shops.interact(p, n, 3);
            return steps(END);
        }));
    }
    /** The menu after "Congratulations! Quest complete!" (Transcript:Dragon Slayer, "Talking to Oziach after slaying Elvarg"). */
    static List<Step> thanks(Native950QDragonSlayer q, Player p, NPC n) {
        return steps(menu("Select an option", labels("Can I buy a rune platebody now, please?", "Thank you."),
                buyArmour(p, n), steps(me("Thank you."), say(n.getId(), "Yer welcome."))));
    }

    // ---------------------------------------------------------------------------------------------- Duke Horacio
    static List<Step> dukeTalk(Native950QDragonSlayer q, Player p, NPC n) {
        final int d = n.getId();
        boolean owns = Native950QuestExchange.owns(p, SHIELD);
        Native950AchievementLumbridgeSocial.Receipt social = Native950AchievementLumbridgeSocial.speech(p, n, p.getDialogueManager().getDialogue());
        String reply = owns ? "What, another one? You adventurers do like to stockpile, don't you... any particular dragon in mind?" : "A knight going on a dragon quest, hmm? What dragon do you intend to slay?";
        List<Step> out = steps(me("I seek a shield that will protect me from dragonbreath."),
                say(d, reply, () -> { if (social != null) social.spoken(reply); }));
        if (q.stage(p) == COMPLETE) {
            out.add(say(d, "Of course. Now you've slain Elvarg, you've earned the right to it!"));
            out.add(act(() -> giveShield(q, p, n) ? steps(item(SHIELD, "The Duke hands you the shield."))
                    : steps(say(d, "You don't appear to have enough free space to take the shield, at the moment."))));
            return out;
        }
        String his = p.getAppearence().isMale() ? "his" : "her";
        List<Step> yes = steps(say(d, "Well, you're a braver adventurer than I!"), me("Why is everyone so scared of this dragon?"),
                say(d, "Back in my father's day, Crandor was an important city-state. Politically, it was as important as Falador or Varrock and its ships traded with every port."),
                say(d, "But, one day, when I was little, all contact was lost. The trading ships and the diplomatic envoys just stopped coming."),
                say(d, "I remember my father being very scared. He posted lookouts on the roof to warn if the dragon was approaching. All the city rulers worried that Elvarg would devastate the whole continent."),
                menu("Select an Option", labels("I'd better leave that dragon alone.", "So, are you going to give me the shield or not?"),
                        steps(me("I'd better leave that dragon alone."), say(d, "That's a relief. I would hate to see such a promising adventurer cut down in " + his + " prime.")),
                        steps(me("So, are you going to give me the shield or not?"), say(d, "If you really think you're up to it then perhaps you are the one who can kill this dragon."),
                                act(() -> giveShield(q, p, n)
                                        ? steps(item(SHIELD, "The Duke hands you a heavy orange shield."), say(d, "Take care out there. If you kill it..."),
                                                say(d, "If you kill it, for Saradomin's sake make sure it's really dead!"))
                                        : steps(say(d, "Talk to me again when you have free inventory space."))))));
        out.add(menu("Select an Option", labels("Elvarg, the dragon of Crandor island!", "Oh, no dragon in particular"),
                steps(me("Elvarg, the dragon of Crandor island!"), say(d, "Elvarg? Are you sure?"),
                        menu("Well, are you sure?", labels("Yes", "No"), yes, steps(me("No"), say(d, "Very wise. There are some monsters that are best left alone.")))),
                steps(me("Oh, no dragon in particular"), say(d, "I don't have an infinite supply of these shields, you know. I'll only give one for a truly worthy cause."))));
        return out;
    }
    private static boolean giveShield(Native950QDragonSlayer q, Player p, NPC n) {
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(SHIELD)}, () -> q.word(p),
                () -> Native950QuestReach.nearNpc(p, n) && (q.between(p, BRIEFED, SLAIN) && q.has(p, TOLD_SHIELD) || q.at(p, COMPLETE)), () -> { });
    }

    // ---------------------------------------------------------------------------------------------- the Oracle, Wormbrain, the generals
    static List<Step> oracleTalk(Native950QDragonSlayer q, Player p, NPC n) {
        return steps(me("I seek a piece of the map to the island of Crandor."), perform(() -> { if (q.hunting(p)) q.flag(p, ORACLE); }),
                say(n.getId(), "The map's behind a door below,<br>but entering is rather tough.<br>This is what you need to know:<br>You must use the following stuff.<br><br>"
                        + "First, a drink used by a mage.<br>Next, some worm string, changed to sheet.<br>Then, a small crustacean cage.<br>Last, a bowl that's not seen heat."));
    }
    static List<Step> wormbrainTalk(Native950QDragonSlayer q, Player p, NPC n) {
        final int w = n.getId();
        List<Step> forget = steps(me("I'm not going to do anything for you. Forget it."), say(w, "Be dat way then."));
        List<Step> pay = steps(me("I suppose I could pay you for the map piece. Say, 500 coins?"), say(w, "Me not stoopid, it worth at least 10,000 coins!"),
                menu("Select an Option", labels("You must be joking! Forget it.", "Alright then, 10,000 it is."),
                        steps(me("You must be joking! Forget it."), say(w, "Fine, you not get map piece.")),
                        steps(me("Alright then, 10,000 it is."), act(() -> buyPart(q, p, n)
                                ? steps(box("You buy the map piece from Wormbrain."), say(w, "Fank you very much! Now me can bribe da guards, hehehe."))
                                : steps(END)))));
        List<Step> kill = steps(say(w, "Ha! Me in here and you out dere. You not get map piece."),
                menu("Select an Option", labels("I'm not going to do anything for you. Forget it.", "I suppose I could pay you for the map piece..."), forget, pay));
        List<Step> where = steps(me("Where did you get the map piece from?"), say(w, "We rob house of stupid wizard. She very old, not put up much fight at all. Hahaha!"), me("Uh... Hahaha."),
                say(w, "Her house full of pictures of a city on island and old pictures of people. Me not recognise island."),
                say(w, "Me find map piece. Me not know what it is, but it in locked box so me figure it important."),
                say(w, "But, by the time me get box open, other goblins gone. Then me not run fast enough and guards catch me."),
                say(w, "But now you want map piece so must be special! What you do for me to get it?"));
        List<Step> offers = steps(menu("Select an Option", labels("I'm not going to do anything for you. Forget it.", "I'll let you live. I could just kill you.",
                "I suppose I could pay you for the map piece...", "Where did you get the map piece from?"), forget, kill, pay, where));
        where.addAll(offers);
        List<Step> map = join(steps(me("I believe you've got piece of a map that I need."), say(w, "So? Why should I be giving it to you? What you do for Wormbrain?")), offers);
        return steps(say(w, "Whut you want?"), menu("Select an Option", labels("I believe you've got a piece of map that I need.", "What are you in for?", "Sorry, thought this was a zoo."),
                map,
                steps(me("What are you in for?"), say(w, "Me not sure. Me pick some stuff up and take it away."), me("Well, did the stuff belong to you?"), say(w, "Umm...no."),
                        me("Well, that would be why then."), say(w, "Oh, right.")),
                steps(me("Sorry, thought this was a zoo."))));
    }
    /**
     * 10,000 coins for the map piece: the money pouch first, the rest from the backpack's coins (Native950TravelPayment: the
     * controller's pouch gate, pouch and backpack in one transaction), with the map piece added in the same backpack commit.
     */
    static boolean buyPart(Native950QDragonSlayer q, Player p, NPC n) {
        long word = q.word(p);
        java.util.function.BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.hunting(p) && !q.holdsPart(p, MAP_LOZAR) && q.word(p) == word;
        if (!guard.getAsBoolean()) return false;
        boolean done = Native950TravelPayment.pay(p, WORMBRAIN_PRICE, guard, tx -> tx.add(MAP_LOZAR, 1));
        if (!done) p.sendMessage("You need 10,000 coins and a free backpack space to buy the map piece.");
        return done;
    }
    static List<Step> generalTalk(Native950QDragonSlayer q, Player p, NPC n) {
        return steps(me("I've heard that one of your number has got hold of part of a map."), say(BENTNOZE, "Aha, that'd be Wormbrain."), me("Where would he be?"),
                say(BENTNOZE, "Wormbrain he steals too much. He got caught. Now he lives in Port Sarim town jail."));
    }

    // ---------------------------------------------------------------------------------------------- the Lady Lumbridge
    static List<Step> klarenseTalk(Native950QDragonSlayer q, Player p, NPC n) {
        final int k = n.getId();
        int s = q.stage(p);
        // the transcript's post-quest Klarense sits under "After opening the secret passage:"; without it the ship is still the player's
        if (s == COMPLETE && q.has(p, SECRET_DOOR)) return steps(me("Hey, that's my ship!"),
                say(k, "No, it's not. It may, to the untrained eye, at first appear to be the Lady Lumbridge, but it is definitely not. It's my new ship. It just happens to look slightly similar, is all."),
                me("It has Lady Lumbridge painted out and 'Klarense's Cruiser' painted over it!"), say(k, "Nope, you're mistaken. It's my new boat."));
        List<Step> crandor = steps(say(k, "Crandor? You're joking, right?"));
        List<Step> seaworthy = steps(me("Do you know when she will be seaworthy?"), say(k, "No, not really. Port Sarim's shipbuilders aren't very efficient so it could be quite a while."));
        List<Step> damaged = steps(me("Why is she damaged?"),
                say(k, "Oh, there was not particular accident. It's just years of wear and tear. The Lady Lumbridge is an old crandorian fishing ship - the last one of her kind, as far as I know. That kind of ship was always mightily manoeuvrable, but not too tough. She happened to be somewhere else when Crandor was destroyed, and she's had several owners since then. Not all of them have looked after her too well, but once she's patched up, she'll be good as new!"));
        if (s == BRIEFED) {
            List<Step> takeMe = join(steps(me("Would you take me to Crandor when she's ready?")), crandor);
            List<Step> buy = steps(me("I'd like to buy her."),
                    say(k, "Of course! I'm sure the work needed to do on it wouldn't be too expensive. How does 2,000 gold sound? I'll even throw in my cabin boy, Jenkins, for free! He'll swab the decks and splice the mainsails for you!"),
                    menu("Select an Option", labels("Yep, sounds good.", "I'm not paying that much for a broken boat!"),
                            steps(me("Yep, sounds good."), act(() -> buyShip(q, p, n) ? steps(say(k, "Okey dokey, she's all yours!")) : steps(END))),
                            steps(me("I'm not paying that much for a broken boat!"), say(k, "That's fair enough, I suppose."))));
            List<Step> main = steps(menu("Select an Option", labels("Do you know when she will be seaworthy?", "Would you take me to Crandor when she's ready?", "Why is she damaged?", "I'd like to buy her.", "Ah well, never mind."),
                    seaworthy, takeMe, damaged, buy, steps(me("Ah well, never mind."))));
            crandor.add(menu("Select an Option", labels("Yes. Ha ha ha!", "No. I want to go to Crandor."),
                    join(steps(me("Yes. Ha ha ha!"), say(k, "Crandor's not something we sailors joke about. You can't sail from here to Catherby, or Entrana, or Ardougne without going past that accursed island. You can't get to close to it because of the reefs, but you can always see it. Sometimes you can see a dark shape in the sky, circling the island. That's when you have to sail on as quick as you can and pray it's not hungry. Every year, more ships are lost to that dragon.")), main),
                    join(steps(me("No. I want to go to Crandor."), say(k, "Then you must be crazy. That island is surrounded by reefs that would rip this ship to shreds. Even if you found a map, you'd need an experienced captain to stand a chance of getting through and, even if I could get to it, there's no way I'm going any closer to that dragon than I have to. They say it can destroy whole ships with one bite.")), main)));
            seaworthy.addAll(main); damaged.addAll(main);
            return join(steps(say(k, "So, are you interested in buying a ship? Now, I'll be straight with you: She's not quite seaworthy right now, but give her a bit of work and she'll be the nippiest ship this side of Port Khazard.")), main);
        }
        // the player owns her (stages 4-10); from the wreck on she is back at the dock, washed up, until repaired again
        boolean broken = q.deck(p) == 0;
        List<Step> opening = s >= ON_CRANDOR && broken
                ? steps(say(k, "Wow! You sure are lucky! Seems the Lady Lumbridge just washed right up into the dock by herself!"), say(k, "She's pretty badly damaged, though..."))
                : steps(say(k, broken ? "Hello, captain! Here to inspect your new ship? Just a little work and she'll be seaworthy again." : "Hello, captain! Here to take your new ship for a spin?"));
        List<Step> fix = broken ? steps(me("So, what needs fixing on the ship?"), say(k, "Well, the big gaping hole in the hold is the problem. You'll need a few wooden planks hammered in with steel nails to fix it."))
                : steps(me("So, what needs fixing on the ship?"), say(k, "I dunno, it looks fine to me."), me("But you said it needed fix-"), say(k, "Yes, but that was before you fixed it!"));
        List<Step> sail = join(steps(me("Would you sail this ship to Crandor for me?")), crandor);
        List<Step> lifeguard = steps(me("What are you going to do now you don't have a ship?"), say(k, "Oh, I'll be fine. I've got work as Port Sarim's first lifeguard!"));
        List<Step> main = steps(menu("Select an Option", labels("So, what needs fixing on the ship?", "Would you sail this ship to Crandor for me?", "What are you going to do now you don't have a ship?", "Can I board the ship now?"),
                fix, sail, lifeguard, steps(me("Can I board the ship now?"), say(k, "Sure thing, she's all yours."))));
        crandor.add(menu("Select an Option", labels("Yes. Ha ha ha!", "No. I want to go to Crandor."),
                join(steps(me("Yes. Ha ha ha!"), say(k, "Crandor's not something we sailors joke about. You can't sail from here to Catherby, or Entrana, or Ardougne without going past that accursed island. You can't get to close to it because of the reefs, but you can always see it. Sometimes you can see a dark shape in the sky, circling the island. That's when you have to sail on as quick as you can and pray it's not hungry. Every year, more ships are lost to that dragon.")), main),
                join(steps(me("No. I want to go to Crandor."), say(k, "Then you must be crazy. That island is surrounded by reefs that would rip this ship to shreds. Even if you found a map, you'd need an experienced captain to stand a chance of getting through and, even if I could get to it, there's no way I'm going any closer to that dragon than I have to. They say it can destroy whole ships with one bite.")), main)));
        fix.addAll(main); lifeguard.addAll(main);
        return join(opening, main);
    }
    /**
     * 2,000 coins for the Lady Lumbridge, pouch first then the backpack (Native950TravelPayment, one transaction); stage 3 -> 4
     * is written right after that commit (a legal row computed before, so it cannot fail in between).
     */
    static boolean buyShip(Native950QDragonSlayer q, Player p, NPC n) {
        long word = q.word(p);
        java.util.function.BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && q.at(p, BRIEFED) && q.has(p, TOLD_SHIP) && q.word(p) == word;
        if (!guard.getAsBoolean()) return false;
        int flags = q.questFlags(p);
        boolean done = Native950TravelPayment.pay(p, SHIP_PRICE, guard);
        if (done) q.set(p, SHIP_BOUGHT, flags);
        else p.sendMessage("You need 2,000 coins to buy the ship.");
        return done;
    }
    static List<Step> jenkinsTalk(Native950QDragonSlayer q, Player p, NPC n) {
        final int j = n.getId();
        if (q.stage(p) == NED_ABOARD) {
            switch (Utils.random(5)) { // "One of the following will play at random"
                case 0: return steps(say(SHIP_NED, "Arr, Jim lad!"), say(j, "It's Jenkins, cap'n!"), say(SHIP_NED, "Arr, Jenkins lad!"));
                case 1: return steps(say(SHIP_NED, "Swab the deck!"), say(j, "Aye aye, cap'n!"));
                case 2: return steps(say(SHIP_NED, "Splice the mainsail!"), say(j, "Aye aye, cap'n!"));
                case 3: return steps(say(SHIP_NED, "Weigh the anchor!"), say(j, "It's too heavy, cap'n!"));
                default: return steps(say(SHIP_NED, "Shiver me timbers!"), say(j, "Aye aye, cap'n!"));
            }
        }
        return steps(say(j, "Ahoy! What d'ye think of yer ship then?"),
                menu("Select an Option", labels("I'm ready to go back to shore.", "I'd like to inspect her some more.", "Can you sail this ship to Crandor?"),
                        steps(me("I'm ready to go back on shore."), act(() -> {
                            if (!Native950QuestReach.nearNpc(p, n)) return steps(END);
                            p.getDialogueManager().finishDialogue();
                            p.useStairs(-1, new com.rs.game.WorldTile(SHIP_DOCK), 0, 1);
                            p.sendMessage("You disembark from the ship.");
                            return steps(END);
                        })),
                        steps(me("I'd like to inspect her some more."), say(j, "Aye.")),
                        steps(me("Can you sail this ship to Crandor?"), say(j, "Not me, sir! I'm just an 'umble cabin boy. You'll need a proper cap'n."), me("Where can I find a captain?"),
                                say(j, "The cap'ns round 'ere seem to be a mite scared of Crandor. I ask 'em why and they just say it was afore my time, but there is one cap'n I reckon might 'elp. I 'eard there's a retured 'un who lives in Draynor Village who's so desperate to sail again 'e'd take any job. I can't remember 'is name, but 'e lives in Draynor Village an' makes rope."))));
    }

    // ---------------------------------------------------------------------------------------------- Ned
    static List<Step> draynorNedTalk(Native950QDragonSlayer q, Player p, NPC n) {
        final int nd = n.getId();
        int s = q.stage(p);
        if (s == COMPLETE) { // Transcript:Ned, "After Dragon Slayer"; rope sale is also on "Talk about something else."
            List<Step> again = q.has(p, SECRET_DOOR)
                    ? steps(me("Can you take me back to Crandor again?"), say(nd, "Can you find some other way? I think that voyage is cursed!"),
                            me("Now that you mention it, I found a secret door that led into a cave inside Karamja volcano."), say(nd, "That's a relief. You can go and use that instead."))
                    : steps(me("Can you take me back to Crandor again?"), say(nd, "Aye, that I could. I'll meet you at the Port Sarim docks again. I'll try to steer a bit better this time!"));
            List<Step> noThanks = steps(me("No thanks Ned, I don't need any."), say(nd, "Well, old Neddy is always here if you do. Tell your friends. I can always be using the business."));
            return steps(me("How did you get back from Crandor?"), say(nd, "I got towed back by a friendly passing whale."),
                    say(nd, "Anyway, would you like me to make some rope while you're here?"),
                    menu("Select an Option", labels("Can you take me back to Crandor again?", "Yes, I would like some rope.", "No thanks Ned, I don't need any."), again,
                            nedRopeOffer(p, n), noThanks));
        }
        if (s == NED_ABOARD) return steps(me("Will you take me to Crandor now, then?"),
                say(nd, "I said I would and old Ned is a man of his word! I'll meet you on board the Lady Lumbridge in Port Sarim."));
        List<Step> map = steps(act(() -> {
            if (Native950QuestExchange.ordinaryHeld(p, CRANDOR_MAP, 1))
                return steps(me("Here you go."), act(() -> giveMap(q, p, n)
                        ? steps(item(CRANDOR_MAP, "You hand the map to Ned."), say(nd, "Excellent! I'll meet you at the ship, then.")) : steps(END)));
            if (q.at(p, SHIP_REPAIRED)) { q.set(p, NED_WAITING, q.questFlags(p) | NED_ASKED); }
            if (Native950QuestExchange.owns(p, CRANDOR_MAP)) return steps(me("The map's in the bank. I'll have to go and get it."), say(nd, "You do that then."));
            return steps(me("Uh...yeah...about that. I don't actually have a map on me."),
                    say(nd, "You'd better go find it, then. I'm not going to go sailing off without a map to show me where to head!"));
        }));
        if (s == NED_WAITING) return join(steps(me("Will you take me to Crandor now, then?"), say(nd, "I said I would and old Ned is a man of his word!"),
                say(nd, "Just show me the map and we can get ready to go!")), map);
        List<Step> whereIsShip = steps(say(nd, "So, where's your ship?"), act(() -> {
            if (!q.between(p, BRIEFED, SHIP_REPAIRED)) return steps(END);
            int st = q.stage(p);
            if (st == BRIEFED) { q.flag(p, NED_ASKED); return steps(me("Well, I don't actually have a ship yet."), say(nd, "Ah, well. Let me know when you do. The place to look would be Port Sarim.")); }
            List<Step> ship = steps(me("It's the Lady Lumbridge, in Port Sarim."), say(nd, "That old pile of junk? Last I head, she wasn't seaworthy."));
            if (st == SHIP_BOUGHT) { q.flag(p, NED_ASKED); ship.add(me("Yes, good point. I'd better go and fix her up.")); return ship; }
            ship.addAll(steps(me("I fixed her up!"), say(nd, "You did? Excellent!"), say(nd, "Just show me the map and we can get ready to go!")));
            return join(ship, map);
        }));
        List<Step> sailor = join(steps(say(nd, "Well, I was a sailor. I've not been able to get work at sea these days though. They say I'm too old. Sorry, where was it you said you wanted to go?"),
                me("To the island of Crandor."), say(nd, "Crandor?"), say(nd, "But..."),
                say(nd, "It would be a chance to sail a ship once more. I'd sail anywhere if it was a chance to sail again. Then again, no captain in his right mind would sail to that island..."),
                say(nd, "Ah, you only live once! I'll do it!")), whereIsShip);
        return join(steps(me(q.has(p, NED_ASKED) ? "Will you take me to Crandor now, then?" : "You're a sailor? Could you take me to the island of Crandor?")), sailor);
    }
    /** Transcript:Ned yesrope branch - coin sale or four balls of wool. */
    private static List<Step> nedRopeOffer(Player p, NPC n) {
        final int nd = n.getId();
        List<Step> sold = steps(say(nd, "There you go."), say(nd, "Finest rope in Gielinor."),
                perform(() -> p.sendMessage("You hand Ned 15 coins. Ned gives you a coil of rope.")));
        List<Step> poor = steps(perform(() -> p.sendMessage("You can not afford that.")),
                perform(() -> p.sendMessage("You don't have enough coins to buy any rope!")));
        List<Step> buy = steps(me("Okay, please sell me some rope."), act(() -> {
            if (!Native950NedRope.near(p, n)) return steps(END);
            if (p.getInventory().getAmountOf(Native950NedRope.COINS) + Math.max(0, p.getMoneyPouchValue()) < Native950NedRope.COIN_PRICE)
                return poor;
            String refusal = Native950TranscriptActions.buy(p, n, Native950NedRope.COIN_PRICE, Native950NedRope.ROPE, 1);
            return refusal == null ? sold : steps(perform(() -> p.sendMessage(refusal)));
        }));
        List<Step> wool = steps(me("I have some balls of wool."), me("Could you make me some rope?"), say(nd, "Sure I can."), act(() -> {
            if (!Native950NedRope.near(p, n)) return steps(END);
            if (!p.getInventory().containsItem(Native950NedRope.WOOL, Native950NedRope.WOOL_COST))
                return steps(perform(() -> p.sendMessage("Ned needs four balls of wool to make a rope.")));
            if (!Native950NedRope.makeRope(p, false))
                return steps(perform(() -> p.sendMessage("You don't have enough inventory space.")));
            return steps(perform(() -> p.sendMessage("You hand over 4 balls of wool. Ned gives you a coil of rope.")));
        }));
        List<Step> fetch = steps(me("I will go and get some wool."), say(nd, "Aye, you do that. Remember, it takes 4 balls of wool to make strong rope."));
        List<Step> decline = steps(me("That's a little more than I want to pay."),
                say(nd, "Well, if you ever need rope that's the price. Sorry. An old sailor needs money for a little drop o' rum."));
        List<Step> none = steps(me("No thanks Ned, I don't need any."),
                say(nd, "Well, old Neddy is always here if you do. Tell your friends. I can always be using the business."));
        boolean hasWool = p.getInventory().containsItem(Native950NedRope.WOOL, Native950NedRope.WOOL_COST);
        return join(steps(me("Yes, I would like some rope."),
                        say(nd, "Well, I can sell you some rope for 15 coins. Or I can be making you some if you gets me 4 balls of wool. I strands them together I does, makes them strong."),
                        me("You make rope from wool?"), say(nd, "Of course you can!"),
                        me("I thought you needed hemp or jute."), say(nd, "Do you want some rope or not?")),
                hasWool
                        ? steps(menu("Select an Option", labels("Okay, please sell me some rope.", "I have some balls of wool. Could you make me some rope?", "That's a little more than I want to pay.", "No thanks Ned, I don't need any."), buy, wool, decline, none))
                        : steps(menu("Select an Option", labels("Okay, please sell me some rope.", "That's a little more than I want to pay.", "I will go and get some wool.", "No thanks Ned, I don't need any."), buy, decline, fetch, none)));
    }

    /** The finished map for Ned: stage 5 or 6 -> 7 in one exchange (the map is kept by Ned). */
    static boolean giveMap(Native950QDragonSlayer q, Player p, NPC n) {
        int s = q.stage(p);
        if (s != SHIP_REPAIRED && s != NED_WAITING) return false;
        int flags = q.questFlags(p) | NED_ASKED;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(CRANDOR_MAP)}, new Item[0], () -> q.word(p), () -> Native950QuestReach.nearNpc(p, n) && q.at(p, s),
                () -> q.set(p, NED_ABOARD, flags));
    }
    static List<Step> shipNedTalk(Native950QDragonSlayer q, Player p, NPC n) {
        final int nd = n.getId();
        int s = q.stage(p);
        if (q.has(p, SECRET_DOOR)) return steps(say(nd, "Ah, if you're wanting to go to Crandor again, can you find some other way? I think that voyage is cursed!"),
                me("Now you mention it, I found a secret door that led into a cave inside Karamja volcano."), say(nd, "That's a relief. You can go and use that instead."));
        if (s == NED_ABOARD || s >= ON_CRANDOR && q.has(p, REPAIRED_AGAIN)) return steps(
                say(nd, "Ah, it's good to be on board a ship again! No matter how long I live on land, a ship will always seem better. Are you ready to depart?"),
                menu("Select an Option", labels("Yes, let's go!", "No, I'm not quite ready yet."),
                        steps(me("Yes, let's go!"), act(() -> {
                            if (!q.at(p, s) || !Native950QuestReach.nearNpc(p, n)) return steps(END);
                            p.getDialogueManager().finishDialogue();
                            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> q.voyage(p, s), () -> q.valid(p) && p.isActive()));
                            return steps(END);
                        })),
                        steps(me("No, I'm not quite ready yet."), say(nd, "Well, you go do whatever you need to do. I'll wait here for you until you're ready."))));
        return steps(say(nd, "This ship's in a sorry state. You'd better fix up the hole in the hull before we can go anywhere."));
    }
    static List<Step> crandorNedTalk(Native950QDragonSlayer q, Player p, NPC n) {
        final int nd = n.getId();
        List<Step> out = steps(say(nd, "Now I see why all of the other captains said I'd be mad to go near Crandor. It looks like we're stranded."));
        if (q.has(p, SECRET_DOOR)) out.addAll(steps(me("Don't worry about that. I found a secret passage in the dragon's lair that leads off the island!"),
                say(nd, "Oh, that's good. I'll be able to get back to Draynor somehow. If I can sneak past all the skeletons and demons on this island!")));
        return out;
    }
}
