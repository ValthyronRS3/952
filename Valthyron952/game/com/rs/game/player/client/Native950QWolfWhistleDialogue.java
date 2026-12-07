package com.rs.game.player.client;

import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QWolfWhistle.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Wolf Whistle's conversations, played from <a href="https://runescape.wiki/w/Transcript:Wolf_Whistle">Transcript:Wolf_Whistle</a>
 * (read 23 Sep 2026) page by page. Transcript "Qact" stage directions (the fades into the well, the trolls round the
 * cauldron, the wolpertinger appearing and vanishing, Pikkupstix's spell) are narrated as message boxes in the second
 * person, and the trolls' overhead chat ("Troll 1/Troll 2") is grouped into boxes: no troll, wolpertinger or cave NPC
 * is staged, so nothing is drawn that the scene does not have (QUEST-PRESENTATION: NARRATE INSTEAD). The two troll
 * scenes and the finale run inside {@link Native950QuestScene}; the scene ends with the conversation on every path,
 * and every page of a scene renews its hold ({@link #held}), so a long scene never outlives the scene bound while the
 * player is still reading it.
 */
final class Native950QWolfWhistleDialogue {
    /** Temporary attribute: the conversation that owns this player's scene. */
    private static final Object SCENE = new Object();
    private final Native950QWolfWhistle q;

    Native950QWolfWhistleDialogue(Native950QWolfWhistle q) { this.q = q; }

    // ================================================================= plumbing
    private static void start(Player p, Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static boolean male(Player p) { return p.getAppearence() == null || p.getAppearence().isMale(); }
    private static boolean room(Player p) { return p.getInventory().getFreeSlots() > 0; }
    private static boolean owns(Player p, int id) { return Native950QuestExchange.owns(p, id); }
    @SuppressWarnings("unchecked")
    private static Step menuOf(String title, List<String> labels, List<List<Step>> branches) {
        return menu(title, labels.toArray(new String[0]), branches.toArray(new List[0]));
    }

    /** One quest item handed over by the exchange at exactly {@code stage}; {@code flag} (may be 0) committed with it. */
    private boolean give(Player p, BooleanSupplier guard, int item, int stage, int flag) {
        if (!q.at(p, stage)) return false;
        int next = q.questFlags(p) | flag;
        if (!q.legalRow(stage, next)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item, 1)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, stage) && !owns(p, item),
                () -> { if (flag != 0) q.set(p, stage, next); });
    }

    // ---- the scene ----
    private Step beginScene(Player p) {
        return perform(() -> {
            Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
            Object owner = p.getDialogueManager().getDialogue();
            if (owner != null) p.getTemporaryAttributtes().put(SCENE, owner);
        });
    }
    private Step endSceneStep(Player p) { return perform(() -> endScene(p)); }
    /**
     * Scene pages: before each page the hold is renewed ({@link Native950QuestScene#begin} extends a running scene), so
     * every page gets the full {@link Native950QuestScene#MAX_TICKS} bound instead of the whole scene sharing one. A
     * player who leaves one page up longer than the bound is released as before; nothing is lost (stages commit in acts).
     */
    private List<Step> held(Player p, Step... pages) {
        List<Step> out = new ArrayList<>(pages.length * 2);
        for (Step page : pages) { out.add(perform(() -> renewScene(p))); out.add(page); }
        return out;
    }
    private static void renewScene(Player p) {
        Object owner = p.getTemporaryAttributtes() == null ? null : p.getTemporaryAttributtes().get(SCENE);
        if (owner != null && owner == p.getDialogueManager().getDialogue()) Native950QuestScene.begin(p, Native950QuestScene.MAX_TICKS);
    }
    void endScene(Player p) {
        if (p != null && p.getTemporaryAttributtes() != null && p.getTemporaryAttributtes().remove(SCENE) != null) Native950QuestScene.end(p);
    }
    /** Ends this quest's scene once its conversation is gone (closed, replaced, cancelled by the guard). */
    void sceneTick(Player p) {
        Object owner = p == null || p.getTemporaryAttributtes() == null ? null : p.getTemporaryAttributtes().get(SCENE);
        if (owner != null && p.getDialogueManager().getDialogue() != owner) endScene(p);
    }

    /** A one-page message box (Pop-up / Tbox lines of searches). */
    void message(Player p, String text, BooleanSupplier guard) { start(p, () -> steps(box(text)), guard); }

    // ================================================================= Pikkupstix
    void pikkupstix(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        start(p, () -> pikkupstixScript(p, guard), guard);
    }
    private List<Step> pikkupstixScript(Player p, BooleanSupplier guard) {
        if (!q.valid(p)) return steps(END);
        switch (q.stage(p)) {
            case 0: return offer(p);
            case STARTED: return steps(say(PIKKUPSTIX, "Hello there. How's the search going?"), me("Well, I need to know where to go again."),
                    say(PIKKUPSTIX, "Oh, just go over to the old, dry well in west Taverley, opposite the watermill. That's where I sent Bowloftrix and Scaletrix."),
                    me("Thanks, I'll be right back!"), say(PIKKUPSTIX, "Is there anything else I can help you with?"));
            case MET_SCALECTRIX: return plan(p, guard);
            case GATHERING: return gathering(p, guard);
            case ENCHANTED: return steps(me("I need to ask you something about the quest."), say(PIKKUPSTIX, "What is it you need?"),
                    menu("Select an Option", labels("Discuss the quest", "You really seem to have had some problems with your assistants."),
                            steps(act(() -> discuss(p, guard))), assistants()));
            case POUCH_MADE: return steps(say(PIKKUPSTIX, "Have you done it? Do you have the pouch?"),
                    menu("Select an Option", labels("I made the giant wolpertinger pouch!", "You really seem to have had some problems with your assistants."),
                            steps(act(() -> showPouch(p, guard))), assistants()));
            case POUCH_APPROVED: return steps(say(PIKKUPSTIX, "What are you waiting for? You have to get that pouch to Scalectrix as soon as possible!"),
                    menu("Select an Option", labels("Ask where Scalectrix is", "You really seem to have had some problems with your assistants."),
                            steps(act(() -> whereIsScalectrix(p, guard))), assistants()));
            case COMPLETE: return postQuest(p, guard);
            default: return steps(END);
        }
    }

    private List<Step> offer(Player p) {
        return steps(me("Hello there, I'm " + p.getDisplayName() + ", the adventurer. Do you have a quest for me?"),
                say(PIKKUPSTIX, "Well I do have something you could look into, although I don't know if I would call it a quest, as such."),
                say(PIKKUPSTIX, "But if you do have some free time, could you look into the whereabouts of my two assistants, Scalectrix and Bowloftrix?"),
                me("Why, have they gone missing?"),
                say(PIKKUPSTIX, "Well, they are only slightly late compared to poor Feletrix..."),
                say(PIKKUPSTIX, "Actually they are quite late, to be honest. I sent them out this morning to gather supplies, and they have not returned. It is a little worrying."),
                say(PIKKUPSTIX, "They were over by the old dry well in west Taverley, opposite the watermill. Could you take a look for me?"),
                accept(p, QUEST_KEY, NAME,
                        steps(me("All right, I am sure they will be fine."), me("They are probably just taking their time, or maybe stopped for a chat."),
                                say(PIKKUPSTIX, "Oh, I do hope so! Thank you my " + (male(p) ? "lad" : "lass") + "!")),
                        steps(me("Well, I think I have more important things to do than go and round up a couple of wandering druids."),
                                say(PIKKUPSTIX, "Well, you are a busy " + (male(p) ? "man" : "woman") + ". I just hope this is not a repeat of the time my previous apprentices were late."),
                                me("Last time? What happened to them?"),
                                say(PIKKUPSTIX, "Nobody is exactly sure, all that was found were their boots, covered in saliva and bees."),
                                me("Bees? But...why bees?"),
                                say(PIKKUPSTIX, "I don't know either. This is a totally unsuitable habitat for them."))));
    }

    /** Stage 10: the plan; stage 15 is committed once Pikkupstix has named every material. */
    private List<Step> plan(Player p, BooleanSupplier guard) {
        return steps(me("Bowloftrix has been kidnapped by trolls!"),
                say(PIKKUPSTIX, "Oh no, this is terrible! Is Scalectrix all right?"),
                me("Yes, she is keeping an eye on the trolls by the well. She says there are too many trolls to attack directly."),
                me("She tried scaring them away, but a spirit wolf didn't work. Do you have anything more powerful that could work?"),
                say(PIKKUPSTIX, "I...might well do. But it's risky."),
                say(PIKKUPSTIX, "Although with you assisting me we might well do it. I sense deep wells of energy within you that you could tap."),
                say(PIKKUPSTIX, "You might even survive!"),
                me("Well thanks, I..."),
                me("...I might what now?"),
                say(PIKKUPSTIX, "We are going to attempt a momentous feat of summoning! We are going to try and summon...a giant wolpertinger!"),
                me("How will that help?"),
                say(PIKKUPSTIX, "A giant wolpertinger is a legendary spirit creature that can generate an aura of fear so potent that even a horde of trolls will flee in terror at its approach."),
                say(PIKKUPSTIX, "Usually such a summoning would take a circle of experienced druids, but we have to clear out that horde before they attack."),
                say(PIKKUPSTIX, "We will begin immediately. I need you to bring me a few things."),
                say(PIKKUPSTIX, "I will need you to bring me my ancient wolf bone amulet, some white hare meat, and an embroidered pouch. I will also need to give you a blessed spirit shard, and a grey charm."),
                act(() -> { if (!q.at(p, MET_SCALECTRIX)) return steps(END); q.set(p, GATHERING, 0); return null; }),
                say(PIKKUPSTIX, "The amulet should be with my assistant, Stikklebrix. He took it to White Wolf Mountain, which is the large range to the west of Taverley."),
                say(PIKKUPSTIX, "The hare meat is available from the pet shop, which is on the bottom floor of the building to the south of here."),
                say(PIKKUPSTIX, "The pouch is lost somewhere upstairs. I managed to lose it in a rather violent kafuffle."),
                say(PIKKUPSTIX, "And, of course, I have the last two items here when you are ready for them."),
                act(() -> wolpertinger(p, guard)));
    }

    /** The transcript's "wolpertinger" menu (stage 15). The rare-items row is offered while he still holds them. */
    private List<Step> wolpertinger(Player p, BooleanSupplier guard) {
        if (!q.at(p, GATHERING)) return steps(END);
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        labels.add("Ask about the wolf bone amulet.");
        branches.add(steps(say(PIKKUPSTIX, "I gave it to my assistant, Stikklebrix, when I sent him over to White Wolf Mountain to bring me some wolf fur. For luck, you know."),
                say(PIKKUPSTIX, "Although now I come to think of it, I haven't seen him in a while...what day is it again? Huh...that means he's been gone about a week. I do hope he's all right."),
                say(PIKKUPSTIX, "Anyway, I'm sure you'll find him in good health. White Wolf Mountain is to the west of here. You will need to cross the river at the bridge to the south-west."),
                say(PIKKUPSTIX, "I'd suggest taking some food. There are vicious wolves there. If you see one, then just run past it if you can."),
                act(() -> wolpertinger2(p, guard))));
        labels.add("Ask about the white hare meat.");
        branches.add(steps(say(PIKKUPSTIX, "The pet shop owner in town has some. They import it for some of the more pampered pets, although to be honest more of it ends up on the plates of pet owners than in doggy-bowls."),
                say(PIKKUPSTIX, "The pet shop is on the bottom floor of the building to the south of my house."),
                say(PIKKUPSTIX, "I would go and get it myself, but after the bird seed incident we are not on speaking terms."),
                act(() -> wolpertinger2(p, guard))));
        labels.add("Ask about the embroidered pouch.");
        branches.add(steps(say(PIKKUPSTIX, "It's in my room upstairs, somewhere. We lost it when Beezeltrix summoned that smoke devil."),
                me("What happened to her?"),
                say(PIKKUPSTIX, "Oh, it was terrible! Really, truly terrible...I've never seen such...carnage and devastation!"),
                say(PIKKUPSTIX, "We have managed to clean up all the glass and soot, but I couldn't find it. Obviously a fresh pair of eyes will do the trick."),
                say(PIKKUPSTIX, "Oh, and if you find a foot up there, do let me know. There's a good " + (male(p) ? "chap" : "lass") + "."),
                me("A foot? As in a 'foot' foot or a foot of something?"),
                say(PIKKUPSTIX, "Never mind! I remember where we found it now."),
                act(() -> wolpertinger2(p, guard))));
        if (!owns(p, RARE_ITEMS)) {
            labels.add("Ask for the rare summoning items.");
            branches.add(steps(say(PIKKUPSTIX, "Of course. Remember, these are EXTREMELY rare and precious, so I plead that you take good care of them."),
                    act(() -> rareItems(p, guard))));
        }
        labels.add("I think I had better go.");
        branches.add(steps(say(PIKKUPSTIX, "Well, best of luck in your hunt.")));
        return steps(menuOf("Select an Option", labels, branches));
    }
    private List<Step> wolpertinger2(Player p, BooleanSupplier guard) {
        return steps(menu("Select an Option", labels("I need to ask about the items that you need.", "I think I had better go."),
                steps(me("I need to ask about the items I need to make the Giant Wolpertinger pouch."), act(() -> wolpertinger(p, guard))),
                steps(say(PIKKUPSTIX, "Well, best of luck in your hunt."))));
    }
    /** "Ask for the rare summoning items." after "Of course...": first time, lost, or no room. */
    private List<Step> rareItems(Player p, BooleanSupplier guard) {
        if (!q.at(p, GATHERING) || owns(p, RARE_ITEMS)) return steps(END);
        if ((q.questFlags(p) & RARE_GIVEN) != 0) {
            return steps(say(PIKKUPSTIX, "Yes..."), me("Theoretically, HOW rare and HOW unique were they?"),
                    say(PIKKUPSTIX, "Rare and unique enough for them to enchant them to return to me if they were lost."),
                    say(PIKKUPSTIX, "So, imagine my surprise when I turn around and find them lying on my table."),
                    me("Ahaha...funny story..."),
                    act(() -> {
                        if (!room(p)) return join(steps(say(PIKKUPSTIX, "If the situation were not so dire I'd be tempted to keep them. Instead, I want you to go and empty your backpack to make room for them.")), wolpertinger2(p, guard));
                        if (!give(p, guard, RARE_ITEMS, GATHERING, RARE_GIVEN)) return steps(END);
                        return join(steps(item(RARE_ITEMS, "Pikkupstix carefully hands you the rare summoning items."), say(PIKKUPSTIX, "Save it. Take them back, and try not to drop them this time.")), wolpertinger2(p, guard));
                    }));
        }
        if (!room(p)) return join(noRoomForRare(), wolpertinger2(p, guard));
        if (!give(p, guard, RARE_ITEMS, GATHERING, RARE_GIVEN)) return steps(END);
        return join(rareHandedOver(), wolpertinger2(p, guard));
    }
    private static List<Step> noRoomForRare() {
        return steps(me("Actually, I'll have to come back for it. I don't have any space in my backpack for it."),
                say(PIKKUPSTIX, "That's fine. The longer I have hold of them the longer I know you're not taking them off and fighting monsters, falling down pits and the like with them."),
                say(PIKKUPSTIX, "Not that I don't trust you, your reputation precedes you...but these are antiques!"));
    }
    private static List<Step> rareHandedOver() {
        return steps(item(RARE_ITEMS, "Pikkupstix carefully hands you the grey charm and blessed spirit shard."),
                me("Well, you know, I'm pretty skilled at holding things. I should be able to keep this safe."),
                say(PIKKUPSTIX, "I hope you're right. These are very valuable relics."));
    }

    /** Stage 15: "How does the hunt?" - the return with every material enchants them (stage 20). */
    private List<Step> gathering(Player p, BooleanSupplier guard) {
        boolean returning = returning(p); // three carried, the rare items carried or still with him (the topic's "...")
        if (returning && carries(p, RARE_ITEMS)) return join(steps(say(PIKKUPSTIX, "How does the hunt?"), me("I have the items all here!")), moreThanTrue(p));
        if (returning) {
            return steps(say(PIKKUPSTIX, "How does the hunt?"),
                    me("I have all the items you asked me to get. Can I have the rare summoning items now?"),
                    say(PIKKUPSTIX, "Of course. Remember, these are EXTREMELY rare and precious, so I plead that you take good care of them."),
                    act(() -> {
                        if (!q.at(p, GATHERING)) return steps(END);
                        if (!room(p)) return join(noRoomForRare(), wolpertinger2(p, guard));
                        if (!give(p, guard, RARE_ITEMS, GATHERING, RARE_GIVEN)) return steps(END);
                        return join(rareHandedOver(), moreThanTrue(p));
                    }));
        }
        return steps(say(PIKKUPSTIX, "How does the hunt?"), me("I need to ask about the items I need to make the Giant Wolpertinger pouch."),
                act(() -> wolpertinger(p, guard)));
    }
    private List<Step> moreThanTrue(Player p) {
        return steps(say(PIKKUPSTIX, "I see what I have heard about you is more than true! You've got everything right here!"),
                say(PIKKUPSTIX, "Now, before you go running off, let me do something..."),
                act(() -> { if (!q.at(p, GATHERING) || !carriesAll(p)) return steps(END); q.set(p, ENCHANTED, 0); return null; }),
                box("Pikkupstix casts a spell on you."),
                me("What was that about?"),
                say(PIKKUPSTIX, "I have some spirit helpers that sometimes do tasks for me. In this case I just asked them to make sure that these items will all return to me if they get lost or damaged."),
                say(PIKKUPSTIX, "Now, all you have to do is go and infuse them at the obelisk there. You won't have to worry about picking which pouch to make, as you know exactly what to make from these items."),
                me("Then what?"),
                say(PIKKUPSTIX, "Well, you should come over here and let me inspect your work. You never know what could go wrong with such a monumental summoning effort like this one!"));
    }

    /** Stage 20 "Discuss the quest": every enchanted item that is lost (owned nowhere) comes back from Pikkupstix. */
    private List<Step> discuss(Player p, BooleanSupplier guard) {
        if (!q.at(p, ENCHANTED)) return steps(END);
        List<Step> out = steps();
        String noSpace = "You don't have space for it in your backpack. Go and back some of your items and come back.";
        if (!owns(p, AMULET)) out.addAll(steps(me("I lost the amulet."),
                say(PIKKUPSTIX, "I know. The spirits brought it back to me, covered in Guthix knows what kind of muck and slime."),
                reclaim(p, guard, AMULET, ENCHANTED, steps(say(PIKKUPSTIX, noSpace)), steps(say(PIKKUPSTIX, "I don't know what you were thinking, but try and keep a hold of this one!")))));
        if (!owns(p, HARE_MEAT)) out.addAll(steps(me("I put the meat down for a second and it vanished. I think wolves took it."),
                say(PIKKUPSTIX, "Well it's a good job that I enchanted it."),
                reclaim(p, guard, HARE_MEAT, ENCHANTED, steps(say(PIKKUPSTIX, noSpace)), steps(say(PIKKUPSTIX, "Keep better track of it this time.")))));
        if (!owns(p, EMBROIDERED_POUCH)) out.addAll(steps(me("Oh hey...you remember that pouch I found?"),
                reclaim(p, guard, EMBROIDERED_POUCH, ENCHANTED,
                        steps(say(PIKKUPSTIX, "Yes, I know about it. I have it right here."), me("Can I have it back?"),
                                say(PIKKUPSTIX, "What are you going to do, wear it like a hat? You need to empty some space in your backpack to be able to hold it first!")),
                        steps(say(PIKKUPSTIX, "You mean the one my spirit helpers returned to me because you un-found it?"), me("Yeah, that one...")))));
        if (!owns(p, RARE_ITEMS)) out.addAll(steps(me("That enchantment that you cast on all those valuable items you gave me. How effective was it?"),
                say(PIKKUPSTIX, "Very effective."),
                reclaim(p, guard, RARE_ITEMS, ENCHANTED,
                        steps(me("Well, I'd best go and bank some items so you can give me the items back, right?"), say(PIKKUPSTIX, "That would help, yes.")),
                        steps(me("Uh, well I'd best be going now that I got these back...")))));
        out.addAll(steps(me("What do I need to do again?"),
                say(PIKKUPSTIX, "Well, you need to take those items over there and infuse them at the obelisk to make into a giant wolpertinger pouch."),
                say(PIKKUPSTIX, "I think that about covers it. Do you need any more help?"),
                me("Nope, I think I can handle that.")));
        return out;
    }
    /** A lost enchanted item returned by Pikkupstix: {@code noRoom} lines, or the item and {@code given} lines. */
    private Step reclaim(Player p, BooleanSupplier guard, int item, int stage, List<Step> noRoom, List<Step> given) {
        return act(() -> {
            if (!q.at(p, stage) || owns(p, item)) return null;
            if (!room(p)) return noRoom;
            return give(p, guard, item, stage, 0) ? given : steps(END);
        });
    }

    /** Stage 25 "I made the giant wolpertinger pouch!". */
    private List<Step> showPouch(Player p, BooleanSupplier guard) {
        if (!q.at(p, POUCH_MADE)) return steps(END);
        if (carries(p, WOLPERTINGER_POUCH)) {
            return steps(say(PIKKUPSTIX, "Phenomenal! I knew I sensed great things in your future my assistant. Come, let me see it!"),
                    me("Here it is."),
                    say(PIKKUPSTIX, "I had never thought we'd have needed one of these in my lifetime. Well done."),
                    act(() -> { if (!q.at(p, POUCH_MADE) || !carries(p, WOLPERTINGER_POUCH)) return steps(END); q.set(p, POUCH_APPROVED, 0); return null; }),
                    say(PIKKUPSTIX, "I think you are ready. Take this to Scalectrix. With her help, you should be able to summon this spirit beast and rout the trolls."),
                    me("So can't I do this on my own?"),
                    say(PIKKUPSTIX, "No, no. The energy needed to summon this beast is too much for just one person. Even with the pair of you it will only last a few moments."),
                    say(PIKKUPSTIX, "But Scalectrix is strong too. Between you both you should be able to accomplish this."));
        }
        if (owns(p, WOLPERTINGER_POUCH)) return steps(END); // banked, not lost: there is nothing to inspect here
        return steps(me("Well, between here and the obelisk I may have sort of managed to lose it..."),
                say(PIKKUPSTIX, "WHAT? One of the most potent summoning pouches of this era and you LOST it?"),
                say(PIKKUPSTIX, "Do you have any idea what this thing could do in the wrong hands? Any idea at all?"),
                say(PIKKUPSTIX, "You are lucky that I planned for this contingency. The enchantment I put on the items may well work now they have been combined into a pouch."),
                returnPouch(p, guard, POUCH_MADE));
    }
    private Step returnPouch(Player p, BooleanSupplier guard, int stage) {
        return reclaim(p, guard, WOLPERTINGER_POUCH, stage, steps(say(PIKKUPSTIX, "You need to clear some space in your backpack before you can take it back.")),
                steps(say(PIKKUPSTIX, "Now, don't lose this one!")));
    }
    /** Stage 30 "Ask where Scalectrix is". */
    private List<Step> whereIsScalectrix(Player p, BooleanSupplier guard) {
        if (!q.at(p, POUCH_APPROVED)) return steps(END);
        if (!owns(p, WOLPERTINGER_POUCH)) {
            return steps(me("Mumblemumble..."), say(PIKKUPSTIX, "What is it? I can't hear you."), me("Mumblemumble..."),
                    say(PIKKUPSTIX, "What was that? You LOST the giant wolpertinger pouch?"), me("Mumble?"),
                    say(PIKKUPSTIX, "And you want me to get it back for you?"), me("Mumble..."),
                    returnPouch(p, guard, POUCH_APPROVED));
        }
        return steps(say(PIKKUPSTIX, "What? You've forgotten that she is over at the old well already?"),
                say(PIKKUPSTIX, "Maybe crafting this pouch took more out of you than I expected...I wonder if this is a symptom of melty-brain syndrome... yes, that could be it."),
                me("Melty-brain syndrome? What...why didn't you tell me I could get that?"),
                say(PIKKUPSTIX, "Well, technically creating a pouch would not cause it. Nobody knows what causes it."),
                say(PIKKUPSTIX, "You could be walking along, minding your own business, and then the next thing you know your brains are squirting out of your ears and nostrils."),
                say(PIKKUPSTIX, "Like what happened to poor old Soltrix..."),
                me("Uh...the old well, right?"),
                say(PIKKUPSTIX, "Hmm? Oh yes, Scalectrix. That's where she is. Is there anything else?"),
                me("Uh, no. Not right now. If you need me I'll be delivering this pouch, and then trying not to shake my head around too much."),
                say(PIKKUPSTIX, "Good idea. If you do have BMS then keeping your head steady until your brain congeals is the best plan."),
                say(PIKKUPSTIX, "Anyway, is there anything else I can help you with?"));
    }
    private static List<Step> assistants() {
        return steps(say(PIKKUPSTIX, "You are right, it has been pretty hard since the war started."),
                me("Well what's happened? Have the trolls been killing them, or has it all been down to accidents?"),
                say(PIKKUPSTIX, "It is a mixture of both, really. To be honest, I have always found that my assistants have had a lot of eagerness and a lot less common sense for self-preservation."),
                say(PIKKUPSTIX, "Now, let me see...You already know about Stikklebrix...who else was there?"),
                say(PIKKUPSTIX, "There was poor Lunatrix, who went mad. He tried to commune with some elder spirits, and they were not happy."),
                say(PIKKUPSTIX, "Last I saw of him, he went running out of the door with his pants on his head..."),
                say(PIKKUPSTIX, "Then there was Ashtrix. He managed to cut his own hand off, the poor fool."),
                say(PIKKUPSTIX, "It would have been all right, except he then managed to wedge a hacksaw in the stump, and in his delirium wouldn't let anyone help him."),
                say(PIKKUPSTIX, "Then there was Spartrix, who was captured by the Black Knights and taken as a slave."),
                say(PIKKUPSTIX, "I hear that he tried to lead a slave rebellion. Which, while noble in itself, is not really the sort of thing a 5-foot, sickly, bookish druid should do."),
                say(PIKKUPSTIX, "Especially when unarmed and facing evil knights in full plate mail."),
                say(PIKKUPSTIX, "Let's see...there was Beezeltrix and the smoke devil; we literally lost Felitrix; those trolls took the twins when they were healing soldiers on the front line..."),
                say(PIKKUPSTIX, "And the less said about Hastrix, the better!"),
                me("Wow...you really haven't had much luck with assistants."),
                say(PIKKUPSTIX, "It has been one heck of a busy week, I can tell you."),
                say(PIKKUPSTIX, "Now, is there anything else you need?"));
    }

    /** Stage 35: the post-quest lines, an owed lamp, then the promised gold charms (once). */
    private List<Step> postQuest(Player p, BooleanSupplier guard) {
        List<Step> out = steps(say(PIKKUPSTIX, "Well done! I heard the news! You've saved my assistants from a fate worse than death!"),
                me("Yes, that giant wolpertinger really made the difference."),
                me("Say, do you have the parts needed to summon it again? I'm sure it would come in handy."),
                say(PIKKUPSTIX, "No, I am afraid not. The pieces you used were rare...unique in some cases."),
                say(PIKKUPSTIX, "But in the end they were all used up for a good cause. And it did take a hero like you to bring it about."),
                me("Darn. Oh well, at least Bowloftrix is safe..."),
                me("...for now."),
                say(PIKKUPSTIX, "What was that?"),
                me("Nothing."),
                say(PIKKUPSTIX, "Anyway, once they are rested, I'll be sending those two off to gather some of those highly poisonous weeds that I need for my research."),
                say(PIKKUPSTIX, "They grow in a pretty dangerous place in the wilderness. Tell me, would you like to be my assistant as well?"),
                me("I have to go! Look at the time! My oven is on and I need to feed the cat!"),
                say(PIKKUPSTIX, "Strange...that's what most people say when I ask them that."));
        out.add(act(() -> { if (Native950QuestRewards.owed(p, q)) Native950QuestRewards.claim(p, q, REWARD, guard); return null; }));
        out.add(act(() -> charms(p, guard)));
        return out;
    }
    private List<Step> charms(Player p, BooleanSupplier guard) {
        if (!q.at(p, COMPLETE) || (q.questFlags(p) & CHARMS_GIVEN) != 0) return null;
        int next = q.flags(p) | CHARMS_GIVEN; // keeps the framework's DELIVERED bit
        boolean given = Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(GOLD_CHARM, GOLD_CHARMS)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, COMPLETE) && (q.questFlags(p) & CHARMS_GIVEN) == 0, () -> q.set(p, COMPLETE, next));
        if (!given) { p.sendMessage("You need 1 free backpack space to collect your reward."); return null; }
        return steps(say(PIKKUPSTIX, "Here are the gold charms I promised you. I'm sure they will help you to start your Summoning training."), me("Thanks!"));
    }

    // ================================================================= Scalectrix and the well
    void scalectrix(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        start(p, () -> scalectrixScript(p, guard), guard);
    }
    void itemOnScalectrix(Player p, NPC n) {
        start(p, () -> steps(say(SCALECTRIX, "Uh..could you not wave that thing at me, please? It is a little distracting.")), () -> Native950QuestReach.nearNpc(p, n));
    }
    private List<Step> scalectrixScript(Player p, BooleanSupplier guard) {
        if (!q.valid(p)) return steps(END);
        switch (q.stage(p)) {
            case STARTED: return found(p, false);
            case MET_SCALECTRIX: return steps(say(SCALECTRIX, "So what's the plan?"), me("The...plan?"), say(SCALECTRIX, "The plan! The plan to save Bowloftrix!"),
                    me("Oh! That plan! Sorry, I still need to speak to Pikkupstix to find out what he has in mind."),
                    say(SCALECTRIX, "Well could you PLEASE hurry up?"), me("Hey, you can't rush heroism. I'll be right back."));
            case GATHERING: case ENCHANTED: case POUCH_MADE: return steps(say(SCALECTRIX, "So what's the plan?"),
                    me("Pikkupstix wants me to summon a giant wolpertinger to scare off the trolls. Do you think that'll work?"),
                    say(SCALECTRIX, "A giant wolpertinger? That'd scare the heads off the King Black Dragon, never mind these trolls!"),
                    say(SCALECTRIX, "But you'll have to get some pretty unique items to make it work..."),
                    me("Yes, that is what I am looking for right now."),
                    say(SCALECTRIX, "Oh? Then I won't take up any more of your time. Guthix speed your progress, hero!"));
            case POUCH_APPROVED: return finale(p, guard);
            case TROLLS_ROUTED: return rescued(p, guard);
            default: return steps(END);
        }
    }

    /** Stage 5: Scalectrix found (from the well she stops the player first). Either answer commits stage 10. */
    private List<Step> found(Player p, boolean fromWell) {
        List<Step> out = steps();
        if (fromWell) out.add(say(SCALECTRIX, "Wait! Stop! Don't go near there!"));
        out.addAll(steps(me("Hey, are you Scalectrix; the assistant to Pikkupstix?"),
                say(SCALECTRIX, "Yes! How did you know that?"),
                me("He sent me to find you, apparently you were supposed to be back a while ago."),
                say(SCALECTRIX, "Well, I would have come back, but Bowloftrix has been captured by trolls! I've been waiting here for someone to come and help me!"),
                me("Trolls! Where are they?"),
                say(SCALECTRIX, "They're in this well. But don't go in there! There are way too many to handle!"),
                say(SCALECTRIX, "We need something to keep them at bay or to break them up; something that will scare them. I tried using a spirit wolf, but they just laughed."),
                say(SCALECTRIX, "The leaders seem immune to the howl of the spirit wolf...but without something to thin their numbers we'll never get Bowloftrix back!"),
                say(SCALECTRIX, "Please, " + (male(p) ? "sir" : "madam") + ", can you let Pikkupstix know what has happened? I'm sure with your help he can come up with something to drive away these trolls."),
                menu("Select an Option", labels("Look, I'll just go and take a look myself.", "All right, wait here. I'll be right back."),
                        steps(act(() -> met(p)), me("Look, I'll just go and take a look myself. I am trained for this sort of thing, after all."),
                                say(SCALECTRIX, "Be careful!"), act(() -> trolls(p, true))),
                        steps(act(() -> met(p)), me("All right. Wait here, I'll be right back.")))));
        return out;
    }
    private List<Step> met(Player p) {
        if (!q.at(p, STARTED)) return steps(END);
        q.set(p, MET_SCALECTRIX, 0);
        return null;
    }
    /** The narrated troll scene in the well: first time from Scalectrix, again from the well at stages 10-30. */
    private List<Step> trolls(Player p, boolean first) {
        List<Step> out = steps(beginScene(p));
        out.addAll(held(p, box("You descend into the dry well to confront the trolls."),
                me(first ? "All right you trolls, let the druid go!" : "Ok, let's try this again!"),
                box("Roughly a dozen trolls surround Bowloftrix, who is tied up in a cauldron."),
                me(first ? "Wow...there certainly are a lot of you..." : "You know, I remember there being fewer of you last time around."),
                say(WOLF_MEAT, "Hur hur hur, more food come to us!"),
                me("I warn you, you'd better let him go!"),
                say(WOLF_BONES, "Or what? Wolf Bones tink you're not gonna last long!"),
                say(WOLF_MEAT, "Specially not if we cut 'em into little bitty bites!")));
        if (spiritWolf(p)) out.addAll(held(p, me("That does it...feel the might of my spirit wolf!"), say(WOLF_MEAT, "Lookit! There's a little puppy!"),
                say(WOLF_BONES, "Stoopid Hooman! We's been eatin' wolves fer breakfast since we wus tiny! We's not scared of dem!"),
                me("Uh...that's a bit unexpected.")));
        out.addAll(held(p, me("Bowoloftrix! Don't worry, I'm going to go and get help!"), say(BOWLOFTRIX, "Please hurry!"),
                box("You run back to the rope and climb out of the well.")));
        out.add(endSceneStep(p));
        return out;
    }

    /** Stage 30: the pouch shown to Scalectrix; no follower may be out; the summoning scene. */
    private List<Step> finale(Player p, BooleanSupplier guard) {
        if (!carries(p, WOLPERTINGER_POUCH)) {
            return steps(say(SCALECTRIX, "You're back! What's the news?"),
                    me("I have made a giant wolpertinger pouch, and I'm all ready to save Bowloftrix."),
                    say(SCALECTRIX, "That's wonderful news! Can I see the pouch?"),
                    me("Of course, here it..."), me("..."), me("...uh, give me a minute..."), say(SCALECTRIX, "Oh...of course."));
        }
        return steps(say(SCALECTRIX, "You're back! What's the news?"),
                me("I have a giant wolpertinger pouch. Here, take a look."),
                say(SCALECTRIX, "A giant wolpertinger pouch...I never thought I'd see one. With just the two of us it'll be a stretch, and we'll only be able to summon it for a few seconds, but that might be all the time we need."),
                me("Come on. Let's get Bowloftrix before he becomes a bowl of Bowloftrix."),
                act(() -> follower(p)
                        ? steps(say(SCALECTRIX, "Wait, wait, we can't do this while you have a follower."), me("Why not?"),
                                say(SCALECTRIX, "Well you can only have one follower, and if you want to summon the wolpertinger with my help then you'll need to put that one away."),
                                me("Fair enough. Give me a moment."), END)
                        : summon(p, guard)));
    }
    private List<Step> summon(Player p, BooleanSupplier guard) {
        if (!q.at(p, POUCH_APPROVED) || !carries(p, WOLPERTINGER_POUCH)) return steps(END);
        List<Step> out = steps(beginScene(p));
        out.addAll(held(p, box("You and Scalectrix descend into the dry well to face the trolls."),
                me("Alright, trolls. Time for round two!"),
                say(SCALECTRIX, "This is it, get ready!"),
                say(WOLF_MEAT, "It's da girly dat had da woof! We gots more druid meat 'fore da big fight, lads!"),
                me("You want to eat something? Chew on this, you filthy animals!"),
                say(SCALECTRIX, "Yes! Feel the true power of the Druids!"),
                act(() -> spendPouch(p, guard) ? null : steps(endSceneStep(p), END)),
                box("The giant wolpertinger is summoned."),
                say(WOLF_BONES, "Har har har! A big bunny! Dat's not scary at all!"),
                box("The trolls cry out: \"It too huge!\" \"Gotta run!\" \"Me no like!\""),
                say(WOLF_MEAT, "It scaring me! Why it scaring me?"),
                box("The trolls cry out: \"I dun't like it!\" \"I didn't want to come ere anyway!\""),
                say(WOLF_BONES, "Lef it! It going to eat us all!"),
                say(WOLF_MEAT, "It messing with Wolf Meat's brains! It in my head! Make it stop!"),
                say(WOLF_BONES, "Wolf Bones need his mummy!"),
                me("Quick! Let's get Bowloftrix, before they regroup."),
                box("The trolls cry out: \"I dun't wanna!\" \"I gettin' out of'ere!\" \"Run! Run fer it!\""),
                say(SCALECTRIX, "Yes, the wolpertinger won't last long."),
                box("The wolpertinger disappears."),
                say(SCALECTRIX, "In fact, there it goes..."),
                me("Well let's get Bowloftrix and get out."),
                say(SCALECTRIX, "Oh dear...I hope he's all right."),
                box("You and Scalectrix run forward to retrieve Bowloftrix amidst the still-cowering trolls, and climb back out of the well with him.")));
        out.add(act(() -> rescued(p, guard)));
        return out;
    }
    /** The wolpertinger is summoned: the pouch is spent (stage 32) and the summoning drains the player's Summoning points (wiki trivia). */
    private boolean spendPouch(Player p, BooleanSupplier guard) {
        if (!q.at(p, POUCH_APPROVED) || !q.legalRow(TROLLS_ROUTED, 0)) return false;
        boolean spent = Native950QuestExchange.exchange(p, new Item[]{new Item(WOLPERTINGER_POUCH, 1)}, new Item[0], () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, POUCH_APPROVED) && !follower(p), () -> q.set(p, TROLLS_ROUTED, 0));
        if (spent) p.getSkills().drainSummoning(p.getSkills().getLevel(Skills.SUMMONING));
        return spent;
    }
    /** Stage 32: Bowloftrix thanks them (from the scene, or resumed by talking to Scalectrix or using the well), then completion. */
    private List<Step> rescued(Player p, BooleanSupplier guard) {
        if (!q.at(p, TROLLS_ROUTED)) return steps(END);
        boolean male = male(p);
        List<Step> out = steps(beginScene(p));
        out.addAll(held(p, say(BOWLOFTRIX, "Thank you both! I was a gonner until you showed up!"),
                say(SCALECTRIX, "Well " + (male ? "he" : "she") + " is the one you should really be thanking. Without " + (male ? "him" : "her") + " we'd never have been able to call the wolpertinger."),
                say(BOWLOFTRIX, "Yes, thank you very much, hero!"),
                me("No problem, I'm just glad we got you out of there before you were badly injured."),
                say(SCALECTRIX, "Especially as that means you'll be able to come back and help with Pikkupstix's next project."),
                say(BOWLOFTRIX, "Uh...well...yes... Oh! Ow! Ow! I think the trolls cracked one of my ribs! I should get that seen to...right away!"),
                say(SCALECTRIX, "Oh, you poor man! Go see the healers before you faint!"),
                box("Bowloftrix runs away."),
                me("He seemed to run quite quickly for a man with a cracked rib."),
                say(SCALECTRIX, "Maybe he was in such pain he wanted to get there quickly. Anyway, he's alive and well, all thanks to you!")));
        out.add(act(() -> { endScene(p); Native950QuestRewards.complete(p, q, TROLLS_ROUTED, 0, REWARD, guard); return steps(END); }));
        return out;
    }

    /** The well's Enter, per stage (wiki "Well (Taverley)" and the transcript's well sections). */
    void well(Player p) {
        int s = q.stage(p);
        if (!q.valid(p) || s == 0) { p.sendMessage("I'm sure there is nothing down there. It's just an old, dry well that is making funny echoes."); return; }
        if (s == COMPLETE) { q.enterCave(p); return; }
        BooleanSupplier guard = () -> Native950QuestReach.ready(p) && p.withinDistance(WELL_TILE, 3);
        if (s == STARTED) start(p, () -> q.at(p, STARTED) ? found(p, true) : steps(END), guard);
        else if (s == TROLLS_ROUTED) start(p, () -> rescued(p, guard), guard);
        else start(p, () -> q.valid(p) && q.stage(p) >= MET_SCALECTRIX && q.stage(p) <= POUCH_APPROVED ? trolls(p, false) : steps(END), guard);
    }

    // ================================================================= the pet shop owner
    void petShopOwner(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        start(p, () -> steps(menu("Select an Option", labels("Ask about white hare meat.", "Ask about something else."),
                steps(act(() -> hareMeat(p, guard))), steps(END))), guard);
    }
    private List<Step> hareMeat(Player p, BooleanSupplier guard) {
        if (!q.at(p, GATHERING) || owns(p, HARE_MEAT)) return steps(END);
        List<Step> out = steps(me("Hello there, do you sell white hare meat?"));
        if ((q.questFlags(p) & MEAT_GIVEN) == 0) {
            out.addAll(steps(say(PET_SHOP_OWNER, "Yes I do! I stock it as a treat for the animals, but some people round here snap it up for themselves! Waste not, want not!"),
                    say(PET_SHOP_OWNER, "I get it imported from a very reputable trapper in Morytania called Rufus."),
                    say(PET_SHOP_OWNER, "He always knows how to get the best meat for the animals and ships it pre-skinned, boned and cut. White hare, basilisk, chinchompa, veal..."),
                    me("That's all very interesting, but do you happen to have some white hare meat I could have? It is an emergency."),
                    act(() -> {
                        if (!room(p)) return steps(say(PET_SHOP_OWNER, "Well you can have the meat, but currently you don't have any way to carry it. Go empty your pack and come back. I'll keep it safe until then."),
                                say(PET_SHOP_OWNER, "Is there anything else I can help you with?"));
                        if (!give(p, guard, HARE_MEAT, GATHERING, MEAT_GIVEN)) return steps(END);
                        return steps(item(HARE_MEAT, "The pet shop owner gives you a portion of white hare meat."),
                                say(PET_SHOP_OWNER, "Well if it is an emergency I suppose I can let you have some. I hope things work out for you!"),
                                say(PET_SHOP_OWNER, "Is there anything else I can help you with?"));
                    })));
            return out;
        }
        // The transcript attributes "I may have accidentally lost it." to the owner; it is the player's answer to his question.
        out.addAll(steps(say(PET_SHOP_OWNER, "Well I do, but what about the portion I gave you earlier?"), me("I may have accidentally lost it."),
                act(() -> {
                    if (!room(p)) return steps(say(PET_SHOP_OWNER, "Well maybe it fell out of your backpack? It is looking very full. Why not empty it and I'll give you some of my leftovers."));
                    if (!give(p, guard, HARE_MEAT, GATHERING, MEAT_GIVEN)) return steps(END);
                    return steps(item(HARE_MEAT, "The pet shop owner gives you a portion of white hare meat."),
                            say(PET_SHOP_OWNER, "I do hope this emergency is cleared up soon. I only have a few bits left!"));
                })));
        return out;
    }

    // ================================================================= searches and the obelisk
    void searchBody(Player p, WorldObject o) {
        BooleanSupplier guard = () -> Native950QuestReach.beside(p, o) && q.bodyShown(p);
        start(p, () -> {
            if (owns(p, AMULET) || !q.at(p, GATHERING)) return steps(box("You rifle the pockets of the dead druid and find nothing."));
            if (!room(p)) return steps(box("You have found the amulet, but you don't have room to take it."));
            return give(p, guard, AMULET, GATHERING, AMULET_TAKEN) ? steps(item(AMULET, "You take the amulet from the sad remains of Stikklebrix.")) : steps(END);
        }, guard);
    }
    void searchDrawers(Player p, WorldObject o) {
        BooleanSupplier guard = () -> Native950QuestReach.beside(p, o);
        start(p, () -> {
            if (owns(p, EMBROIDERED_POUCH)) return steps(box("You rifle through the drawers and find nothing."));
            if (!q.valid(p) || q.stage(p) < GATHERING) return steps(box("Despite searching, you cannot find anything."));
            if (!q.at(p, GATHERING)) return steps(box("You rifle through the drawers and find nothing."));
            if (!room(p)) return steps(box("You have found the pouch, but you don't have room to take it."));
            return give(p, guard, EMBROIDERED_POUCH, GATHERING, POUCH_FOUND)
                    ? steps(item(EMBROIDERED_POUCH, "You have found the embroidered pouch under some socks in this drawer.")) : steps(END);
        }, guard);
    }
    /**
     * Stage 20 at Pikkupstix's obelisk: the four enchanted materials become the giant wolpertinger pouch (stage 25). The
     * player plays the ordinary infusion's sequence 725 ({@link Native950Summoning#ANIMATION}) once the exchange commits.
     */
    void infuse(Player p, WorldObject o) {
        BooleanSupplier guard = () -> Native950QuestReach.beside(p, o);
        if (!q.at(p, ENCHANTED) || !carriesAll(p) || !q.legalRow(POUCH_MADE, 0)) return;
        Item[] consumed = new Item[MATERIALS.length];
        for (int i = 0; i < MATERIALS.length; i++) consumed[i] = new Item(MATERIALS[i], 1);
        boolean made = Native950QuestExchange.exchange(p, consumed, new Item[]{new Item(WOLPERTINGER_POUCH, 1)}, () -> q.word(p),
                () -> guard.getAsBoolean() && q.at(p, ENCHANTED), () -> q.set(p, POUCH_MADE, 0));
        if (!made) return;
        p.setNextFaceWorldTile(o);
        p.setNextAnimation(new Animation(INFUSE_ANIMATION));
        start(p, () -> steps(item(WOLPERTINGER_POUCH, "You craft the giant wolpertinger pouch. It thrums with barely contained power."),
                me("I should check with Pikkupstix that this is how it is supposed to look.")), guard);
    }
}
