package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.tasks.WorldTask;
import com.rs.game.tasks.WorldTasksManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import static com.rs.game.player.client.Native950QLetThemEatPie.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Let Them Eat Pie's conversations, line for line from the RS3 wiki's Transcript:Let Them Eat Pie (read 23 Sep 2026): Nails
 * Newton at every stage (the start offer, the "Asking Nails Newton" menu, lost-item replacements, completion, post-quest), Rolo the
 * Stout (the four refusals and the serving scene), Kepple (both forms) and Foppish Pierre. The historical troll-corpse lines are
 * left out (the wiki marks them historical); the current bait line is used. Every action re-checks its exact stage.
 */
final class Native950QLetThemEatPieDialogue {
    private Native950QLetThemEatPieDialogue() { }
    private static final String OPTION = "Select an Option";

    private static Step nails(String text) { return say(NAILS, text); }
    private static Step rolo(String text) { return say(ROLO, text); }
    private static Step pierre(String text) { return say(PIERRE, text); }
    private static boolean owns(Player p, int id) { return Native950QuestExchange.owns(p, id); }
    private static boolean holds(Player p, int id) { return p.getInventory().containsItem(id, 1); }
    private static boolean lowCooking(Player p) { return p.getSkills().getLevelForXp(Skills.COOKING) < 10; }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    /** A quest item Nails hands over (a replacement, a product): the exchange re-checks the exact row and his reach. */
    private static boolean give(Native950QLetThemEatPie q, Player p, NPC n, int item, int stage, int flags, Runnable commit) {
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(item, 1)}, () -> q.word(p),
                () -> near(p, n).getAsBoolean() && q.at(p, stage) && q.questFlags(p) == flags && !owns(p, item), commit);
    }

    // ================================================================================================ Nails Newton
    static List<Step> nails(Native950QLetThemEatPie q, Player p, NPC n) {
        if (!q.valid(p)) return steps(nails("Your saved progress in this quest is not supported; talk to me again once it has been sorted out."));
        switch (q.stage(p)) {
            case 0: return offer(q, p, n);
            case STARTED: return flour(q, p, n);
            case SHELL: return crayfish(q, p, n);
            case POTATO: return assembled(q, p) ? bake(q, p, n) : potato(q, p, n); // the pie made before the potato talk (Quick guide order)
            case BAKE: return bake(q, p, n);
            case SPICES: return spices(q, p, n);
            case STOLEN: return spiced(q, p, n);
            case SERVED: case EATING: return steps(nails("Well, if you've got the spiced pie, you need to go and take it to Rolo."), me("What then?"), nails("Stand well back!"));
            case SEAL: return q.questFlags(p) == CARTED ? sick(q, p, n) : seal(q, p, n);
            case LETTER: return letter(q, p, n);
            case TOLD: return finish(q, p, n);
            default: return after(q, p, n);
        }
    }

    private static List<Step> offer(Native950QLetThemEatPie q, Player p, NPC n) {
        List<Step> accepted = steps(me("You know what, that sounds like a good plan. What do you want me to do first?"),
                nails("Well, Rolo isn't called 'the stout' because he likes to drink the stuff. He's a real pig."),
                nails("Every day he orders some fancy pie from the cook here, usually something that'll cost a lot to make."),
                nails("So, what we'll do is make a pie that'll put him out of commission for some time."),
                me("You mean poison him?"),
                nails("Not POISON poison. Just something that'll put him in the infirmary for a while."),
                me("Well I suppose that's not so bad...but why? Can't I get the seal off him now?"),
                nails("Nah, he has it in a chest up there by his table in case he needs to stamp any documents."),
                nails("If he's rushed off to hork his guts out I don't think his first priority will be taking it with him."),
                me("I suppose not."),
                nails("Exactly. So what I need you to do first is take care of the most complex item in the recipe: the pie crust."),
                nails("What we're going to do is mix in a load of fishing bait into the flour."),
                me("Urk..."));
        accepted.addAll(briefing(p));
        accepted.add(me("Ok, it sounds a little messy, but I'll do it."));
        accepted.add(act(() -> ask(q, p, n)));
        return steps(me("Hello!"),
                nails("Hey, you looking for work?"),
                me("What sort of work?"),
                nails("Just a little job I need doing. See, there's a merchant upstairs I need something lifting from."),
                nails("I'd do it myself, but I'm more into the 'legitimate' document business these days."),
                me("You want me to rob him? That doesn't sound very heroic!"),
                nails("Keep your voice down!"),
                nails("Look, he's not a very nice bloke, right?"),
                nails("He's Rolo the Stout, and he's currently buying up all the food in the area on the cheap and selling it to the refugees at a huge mark-up."),
                me("Well, that isn't very nice...but two wrongs don't make a right."),
                nails("Just listen will ya? All I need is his seal. I've a forged letter right here that says he's releasing all the food to the refugees for free."),
                nails("If I can get his personal seal, then I can get his associates to open the stockpiles to the people of the town."),
                nails("You in, or not?"),
                accept(p, QUEST_KEY, "Let Them Eat Pie", accepted, steps(me("Sorry, but no."),
                        nails("Well that was pretty blunt. I'll be waiting here if you change your mind."),
                        nails("I tell you what, why not go upstairs and speak to Rolo if you think I'm a little harsh, eh?"))));
    }

    /** The watermill briefing (current version: the bait box replaces the historical troll corpse line), plus the pot lines without a pot. */
    private static List<Step> briefing(Player p) {
        List<Step> out = steps(nails("Do you know about the watermill to the south? What ya need to do is take some wheat and fishing bait there."),
                nails("You can get wheat from a field to the south of here, just over the bridge."),
                item(BAIT, "You can find some fishing bait on the way to the wheat field."),
                nails("Upstairs there is a hopper. Put the wheat in the hopper, then put the fishing bait on top."),
                nails("Once you have done that, use the lever nearby to put it all in the mill, then it'll all get mashed up."),
                nails("Then go back downstairs and use a pot to gather up the flour and bring it to me."));
        if (!holds(p, POT)) {
            out.add(nails("If you don't have a pot on ya, why not go see Mess Sergeant Ramsey in the tavern there? He's probably got one you can have for free in that shop of his."));
            out.add(nails("Or you can just make them, for free, if you can get some clay."));
        }
        return out;
    }

    /** "Asking Nails Newton": the menu every stage returns to ({{Tact|previous}}), with the stage's own "again" answer. */
    private static List<Step> ask(Native950QLetThemEatPie q, Player p, NPC n) {
        if (!q.valid(p)) return null;
        int stage = q.stage(p);
        Supplier<List<Step>> again;
        switch (stage) {
            case STARTED: again = () -> briefing(p); break;
            case SHELL: again = Native950QLetThemEatPieDialogue::nasty; break;
            case POTATO: case BAKE: again = () -> (q.questFlags(p) & COOKED) != 0 ? bringIt() : (q.questFlags(p) & ASSEMBLED) != 0 ? prettySimple()
                    : q.at(p, BAKE) ? bleaching(q, p)
                    : join(steps(nails("To give the pie a little more body, we'll add a potato. I want you to go and get a raw potato and shove it down a kebbit hole.")),
                    join(holds(p, RAW_POTATO) ? steps() : steps(nails("If you don't have a potato then Head Farmer Jones might well have one you can use.")),
                            steps(nails("Kebbit burrows are full of hair and droppings and all other kinds of nasty waste. So if you just shove it in there and pull it out it'll be ok."),
                                    nails("Well, I say 'ok'..."), me("I don't think I'll ever feel clean again..."))));
                break;
            case SPICES: again = () -> steps(nails("I need you to go and grab something to cover up that pie's stench."),
                    nails("There's a guy called Foppish Pierre that hangs out near the watermill to the south of here. He's carrying some pretty fancy spices on his person."),
                    nails("Just go and nick them off him, dump them on the pie, and take it off to Rolo to eat."), nails("Any more questions?")); break;
            case STOLEN: again = () -> (q.questFlags(p) & SPICED) != 0
                    ? steps(nails("Well, if you've got the spiced pie, you need to go and take it to Rolo."), me("What then?"), nails("Stand well back!"))
                    : steps(me("I stole the spices. What should I do now?"), nails("Well, dump a good serving of them onto the pie to mask the flavour and ungodly stench."),
                            nails("Then go and serve it to Rolo."), me("Thanks! I'll get right on that."), nails("Any more questions?")); break;
            case SEAL: again = () -> steps(nails("Go upstairs and get Rolo's seal for me."), me("Do I have to go up there? The stench is horrible!"),
                    nails("I know. The owner has called for an old priest and a young priest. When the pair get here they hope that an exorcism will get rid of it."),
                    me("Maybe if I hold my breath...")); break;
            case LETTER: again = () -> steps(nails("I need you to take that letter I gave you to Foppish Pierre down to the watermill."), me("That seems pretty straightforward!"),
                    nails("Well now we have the seal and the forged letter, it is all plain sailing!")); break;
            default: return null;
        }
        boolean cooking = stage <= BAKE && lowCooking(p), whyPierre = stage == SPICES || stage == STOLEN;
        Supplier<List<Step>> loop = () -> ask(q, p, n);
        List<String> labels = new ArrayList<>(); List<List<Step>> branches = new ArrayList<>();
        labels.add("So tell me a little about yourself."); branches.add(join(aboutNails(false), steps(act(loop))));
        labels.add("What do you need me to do again?"); branches.add(steps(act(again), act(loop)));
        if (cooking) {
            labels.add("What happens if I'm not skilled enough to cook pies?");
            branches.add(steps(nails("You know what? That's not a problem."), nails("I mean think about it. We WANT the pie to be undercooked and a health-hazard."),
                    nails("So just bung it in the oven until the top goes a little bit crispy and you're fine."), me("You know what, that does make a lot of sense."), act(loop)));
        }
        if (whyPierre) {
            labels.add("Why is Pierre carrying spices on himself?");
            branches.add(steps(nails("You don't know how valuable this stuff is?"), me("It's just stuff you dump on your food, how valuable can it be?"),
                    nails("Spices are big business, my friend! Depending on the spice, it can be worth fifty, even sixty times its weight in gold!"),
                    nails("Workers that handle the stuff can't even wear roll-ups on their trousers in case they sneak some out in them. A cuff-full can be worth more than a year's wages."),
                    nails("You know why he carries it around? So he can take it out and wave it about like others would wear magical jewels."), act(loop)));
        }
        labels.add("I'd best get on with it then."); branches.add(steps(nails("Ok, see you about.")));
        return steps(menu(OPTION, labels.toArray(new String[0]), toArray(branches)));
    }
    @SuppressWarnings("unchecked") private static List<Step>[] toArray(List<List<Step>> branches) { return branches.toArray(new List[0]); }

    private static List<Step> aboutNails(boolean after) {
        List<Step> out = steps(nails("Well what do you wanna know?"),
                me(after ? "I just want to know a little more about the man I did this work for, that's all." : "I just want to know a little more about the man I'm working for, that's all."),
                nails("Huh... Well, I suppose that's fair enough."),
                nails("My name's 'Nails' Newton. I'm a Burthorpe man, born and bred. I've been working various scams and schemes since I was little."),
                nails("These days, I provide accurate copies of official documents to people. In case they can't get the real version for some silly reason. A good steady hand is invaluable, you see."),
                me(after ? "So, basically, you're a criminal?" : "So, basically, you're a criminal..."),
                nails("You could say that...but look at it this way. I never beat up anyone that wasn't asking for it, stole anything from someone that couldn't afford it, or scammed anyone that wasn't trying to scam me."),
                nails("I mean, I did some work back in the day, making sure people got some money that was owed them from people who wouldn't give it any other way."),
                nails("That's what gets me about these merchants. They're gouging us for every coin we've got because they can profit off our misery."),
                nails("I may be a little shady, but at least I have standards."));
        if (after) out.add(nails("That's why it warms my heart to think that we've taken a maggot like Rolo out of the equation for the time being!"));
        else out.addAll(steps(me("Can they really be all that bad?"), nails("Look, go and talk to them and you'll find out."),
                nails("Rolo is just a tip of a flabby iceberg. Just have a word with his friend Kepple, or any of the merchants wandering around."),
                nails("Then you'll see what we're up against.")));
        return out;
    }

    /** "Just use either the flax field, wheat field or the animal pen": the crayfish briefing (the "nasty" anchor). */
    private static List<Step> nasty() {
        return steps(nails("Well, we need to fill this pie with something pretty nasty."),
                nails("What we need first is a raw crayfish. I want you to go and get one and bury it in a field."),
                nails("Just shove it right into the dirt and then let it... ripen for a bit."), me("Gah..."),
                nails("Just use either the flax field, wheat field or the animal pen for the job."),
                nails("The flax field is closest. It's in the north west of here, near the Master Farmer's shop and the well."),
                nails("And don't forget: when you are done you should come and see me to show me your work."), me("Urgh..."));
    }

    // ---- stage 5: the flour -------------------------------------------------------------------------------------------------
    private static List<Step> flour(Native950QLetThemEatPie q, Player p, NPC n) {
        if (!holds(p, MAGGOTY_FLOUR))
            return join(join(steps(nails("What's up?"), me("I was wondering what you needed me to do.")), briefing(p)),
                    steps(me("That's fine. I just need to check something with you."), act(() -> ask(q, p, n))));
        return steps(nails("What's up?"), me("I have the flour you wanted here."), nails("That's perfect."),
                me("I can see why you asked me to do this first, that was a lot of work!"),
                nails("Don't worry, I'll take care of making this into a pie shell for you in a moment. We also need to fill the pie with something pretty nasty."),
                nails("What we need first is a raw crayfish. I want you to go and get one and bury it in a field."),
                nails("Just shove it right into the dirt and then let it... ripen for a bit."), me("Gah..."),
                nails("Just use either the flax field, wheat field or the animal pen for the job."),
                nails("The flax field is closest. It's in the north west of here, near the Master Farmer's shop and the well."),
                nails("And don't forget; when you are done you should come and see me to show me your work."),
                nails("But first, let me take care of that flour for ya!"),
                act(() -> Native950QuestExchange.exchange(p, new Item[]{new Item(MAGGOTY_FLOUR, 1)}, new Item[]{new Item(PIE_SHELL, 1)}, () -> q.word(p),
                        () -> near(p, n).getAsBoolean() && q.at(p, STARTED), () -> q.set(p, SHELL, 0)) ? null : steps(END)),
                item(PIE_SHELL, "Using a bowl of water and a pie dish, Nails crafts a rather disgusting pie shell for you."),
                me("Urgh...This is not going to be pretty..."),
                act(() -> ask(q, p, n)));
    }

    /** "I lost the X...": handed back when there is room, or the transcript's no-room line. */
    private static List<Step> replace(Native950QLetThemEatPie q, Player p, NPC n, int item, String what) {
        int stage = q.stage(p), flags = q.questFlags(p);
        List<Step> out = steps(me("I lost the " + what + "..."));
        if (p.getInventory().getFreeSlots() == 0) {
            out.add(nails("Well you seem to have no space to take the " + what + " back, even if I did have it. You'd best go to the bank and deposit some items."));
            return out;
        }
        out.add(nails("Oh, that's no problem. One of the other thieves in the tavern found the " + what + " and gave it to me."));
        out.add(act(() -> give(q, p, n, item, stage, flags, () -> { }) ? steps(item(item, "Nails roots around in his pack and hands you the lost item.")) : steps(END)));
        return out;
    }

    // ---- stage 6: the crayfish ----------------------------------------------------------------------------------------------
    private static List<Step> crayfish(Native950QLetThemEatPie q, Player p, NPC n) {
        if (holds(p, MANKY_CRAYFISH))
            return steps(nails("How are the fish biting?"), me("Well they aren't biting too well. Look at this little feller!"),
                    item(MANKY_CRAYFISH, "You wave the manky crayfish at Nails, who recoils."),
                    act(() -> { if (!q.at(p, SHELL) || !holds(p, MANKY_CRAYFISH)) return steps(END); q.set(p, POTATO, 0); return null; }),
                    nails("Oh, Saradomin... That thing stinks! Just looking at it makes me want to vomit!"), nails("Perfect! Only one thing left!"),
                    nails("To give the pie a little more body, we'll add a potato."), nails("I want you to go and get a raw potato and shove it down a kebbit hole."),
                    act(() -> noPotato(p)),
                    nails("Kebbit burrows are full of hair and droppings and all other kinds of nasty waste. So if you just shove it in there and pull it out it'll be ok."),
                    nails("Well, I say 'ok'..."), me("Oh...that's foul... I'll get right to it, once I stop tasting bile."),
                    act(() -> ask(q, p, n)));
        List<Step> out = steps(nails("How are the fish biting?"));
        if (!owns(p, PIE_SHELL)) out.addAll(replace(q, p, n, PIE_SHELL, "maggoty pie crust"));
        out.addAll(nasty());
        out.add(act(() -> ask(q, p, n)));
        return out;
    }

    /**
     * "Without a raw potato in backpack": Head Farmer Jones; "... and with potatoes growing in the nearby patch": the player's own crop
     * too (Nails' "Go and check on them instead" answers the Jones line, so both are said). Null (nothing to add) with a raw potato.
     */
    private static List<Step> noPotato(Player p) {
        if (holds(p, RAW_POTATO)) return null;
        List<Step> out = steps(nails("If you don't have a potato then Head Farmer Jones might well have one you can use."));
        if (Native950QLetThemEatPie.potatoesGrowing(p))
            out.addAll(steps(me("I have a crop of potatoes growing at the moment. They might be ready by now."), nails("Even better. Go and check on them instead.")));
        return out;
    }

    // ---- stages 9-10: the potato and the pie ---------------------------------------------------------------------------------
    private static boolean assembled(Native950QLetThemEatPie q, Player p) { return (q.questFlags(p) & ASSEMBLED) != 0; }
    /** Lost pie parts, in the transcript's order: crust, crayfish, then (after the baking talk) the potato. */
    private static List<Step> lostParts(Native950QLetThemEatPie q, Player p, NPC n, boolean potatoToo) {
        List<Step> out = steps();
        if (assembled(q, p)) return out;
        if (!owns(p, PIE_SHELL)) return replace(q, p, n, PIE_SHELL, "maggoty pie crust");
        if (!owns(p, MANKY_CRAYFISH)) return replace(q, p, n, MANKY_CRAYFISH, "manky crayfish");
        if (potatoToo && !owns(p, STINKING_POTATO)) return replace(q, p, n, STINKING_POTATO, "stinking potato");
        return out;
    }
    /** "With all three pie ingredients in backpack" (an assembled pie is {@link #bake}'s, never this anchor's). */
    private static boolean everything(Native950QLetThemEatPie q, Player p) {
        return holds(p, PIE_SHELL) && holds(p, MANKY_CRAYFISH) && holds(p, STINKING_POTATO);
    }
    /** The "bleaching" anchor: with or without all three ingredients in the backpack. */
    private static List<Step> bleaching(Native950QLetThemEatPie q, Player p) {
        return everything(q, p)
                ? steps(nails("Now you have everything, you should stick the crayfish and potato inside the shell and take it to the range to cook."),
                        me("How did you know I had everything?"), nails("Because my nose hairs are bleaching. It's subtle clues like that which give it away."))
                : steps(nails("Ok, since you don't have everything here, what you need to do is go and get it all together."),
                        nails("Then, fill the pie crust with the crayfish and potato, and cook the pie on a range."),
                        me("How did you know I don't have everything on me?"), nails("Because my nose hairs aren't bleaching. It's subtle clues like that which give it away."));
    }
    private static List<Step> prettySimple() {
        return steps(nails("Well this is pretty simple. All you really need to do is use the uncooked pie on a range to cook it."), me("Is that it?"),
                nails("Yea. Then bring it to me so I can have a look, ok?"), me("That sounds like a plan. One thing before I go."));
    }
    /** The cooked pie is owned but not in the backpack: prettysimple's own reminder line (the transcript has no line of its own for this). */
    private static List<Step> bringIt() { return steps(nails("Yea. Then bring it to me so I can have a look, ok?")); }

    /** Stage 9 with the pie not yet assembled ({@link #nails} sends an assembled or cooked pie to {@link #bake}). */
    private static List<Step> potato(Native950QLetThemEatPie q, Player p, NPC n) {
        if (!owns(p, STINKING_POTATO)) {
            List<Step> out = steps(nails("How is that pie coming along?"), nails("To give the pie a little more body, we'll add a potato."),
                    nails("I want you to go and get a raw potato and shove it down a kebbit hole."));
            List<Step> none = noPotato(p);
            if (none != null) out.addAll(none);
            out.addAll(steps(nails("Kebbit burrows are full of hair and droppings and all other kinds of nasty waste. So if you just shove it in there and pull it out it'll be ok."),
                    nails("Well, I say 'ok'..."), me("I don't think I'll ever feel clean again..."), act(() -> ask(q, p, n))));
            return out;
        }
        // "After retrieving the stinking potato": Nails hears about it and explains the baking (stage 10).
        List<Step> out = steps(nails("How is that pie coming along?"));
        out.addAll(lostParts(q, p, n, false));
        out.addAll(steps(me("I shoved the potato down a kebbit hole. Here it is."), nails("I don't want to see it! I'm retching just thinking about it!"),
                act(() -> { if (!q.at(p, POTATO) || q.questFlags(p) != 0) return steps(END); q.set(p, BAKE, 0); return bleaching(q, p); }),
                act(() -> ask(q, p, n))));
        return out;
    }

    /**
     * Stage 10, and stage 9 once the pie is made (the Quick guide's order: hole, make, cook, then Nails): "after cooking the
     * terrible pie" goes straight to "Hey Nails, check this pie out!" (9 or 10 -> 11); "after assembling the terrible pie
     * (uncooked)" is the prettysimple talk (9 -> 10).
     */
    private static List<Step> bake(Native950QLetThemEatPie q, Player p, NPC n) {
        int flags = q.questFlags(p), from = q.stage(p);
        if ((flags & COOKED) != 0) {
            List<Step> out = steps(nails("How is that pie coming along?"));
            if (!owns(p, TERRIBLE_PIE)) out.addAll(replace(q, p, n, TERRIBLE_PIE, "terrible pie"));
            else if (!holds(p, TERRIBLE_PIE)) { out.addAll(bringIt()); out.add(act(() -> ask(q, p, n))); return out; } // banked: a reminder, then the menu
            out.addAll(steps(act(() -> holds(p, TERRIBLE_PIE) ? null : steps(END)),
                    me("Hey Nails, check this pie out!"), nails("Guh...that thing stinks!"), me("Tell me about it. My backpack is never going to be clean again."),
                    nails("He'll never eat that unless we do something to mask the smell."), nails("I have an idea though."), me("What is it?"),
                    act(() -> { if (!q.at(p, from) || q.questFlags(p) != (ASSEMBLED | COOKED) || !holds(p, TERRIBLE_PIE)) return steps(END); q.set(p, SPICES, 0); return null; }),
                    nails("One of Rolo's fellow merchants, Foppish Pierre has been hanging around the mill."),
                    nails("He carries a supply of spices on him all the time. If you can pickpocket those then we'll be in business."),
                    nails("So, just go and grab those spices from Pierre and add them to the pie. Then you can take it up to Rolo and see if he swallows it.")));
            return out;
        }
        if ((flags & ASSEMBLED) != 0) {
            List<Step> out = steps(nails("How is that pie coming along?"));
            if (!owns(p, UNCOOKED_PIE)) out.addAll(replace(q, p, n, UNCOOKED_PIE, "terrible pie"));
            out.add(act(() -> { if (!q.at(p, from) || q.questFlags(p) != ASSEMBLED) return steps(END); if (from == POTATO) q.set(p, BAKE, ASSEMBLED); return null; }));
            out.addAll(prettySimple());
            out.add(act(() -> ask(q, p, n)));
            return out;
        }
        List<Step> out = steps(nails("How is that pie coming along?"));
        out.addAll(lostParts(q, p, n, true));
        out.add(act(() -> bleaching(q, p)));
        out.add(act(() -> ask(q, p, n)));
        return out;
    }

    // ---- stages 11-13: the spices -------------------------------------------------------------------------------------------
    /** "Talking to Nails Newton having lost the terrible pie": one of his dozen practice pies. */
    private static List<Step> dozen(Native950QLetThemEatPie q, Player p, NPC n) {
        int stage = q.stage(p), flags = q.questFlags(p);
        List<Step> out = steps(me("I'm sorry. I lost the pie."), nails("That's terrible. We'll have to use one of the dozen or so I perfected that recipe on."),
                me("Wait, you have a dozen of those pies hidden back here?"),
                nails("Well, I had to work out the perfect recipe, didn't I? How did you think I knew what to use in the one you made?"),
                me("But...why did you send me out to make one?"), nails("Oh, uh...it has nothing to do with the advances in forensic investigation."));
        if (p.getInventory().getFreeSlots() == 0) {
            out.add(nails("Anyway, you need to go make some space in your backpack. I'll just clean my fingerprints off the pie, and have it ready when you come back."));
            return out;
        }
        out.add(act(() -> give(q, p, n, TERRIBLE_PIE, stage, flags, () -> { }) ? steps(item(TERRIBLE_PIE, "Nails hands you a pie while wearing some thick gloves."),
                nails("Here, this one hasn't got my dabs all over it. Good luck!")) : steps(END)));
        return out;
    }
    private static List<Step> spices(Native950QLetThemEatPie q, Player p, NPC n) {
        if (!owns(p, TERRIBLE_PIE)) return dozen(q, p, n);
        return steps(nails("That was quick. How did it go?"), me("I haven't gone yet. I just need to ask what do you need me to do again."),
                nails("I need you to go and grab something to cover up that pie's stench."),
                nails("There's a guy called Foppish Pierre that hangs out near the watermill to the south of here. He's carrying some pretty fancy spices on his person."),
                nails("Just go and nick them off him, dump them on the pie, and take it off to Rolo to eat."), nails("Any questions?"), act(() -> ask(q, p, n)));
    }
    private static List<Step> spiced(Native950QLetThemEatPie q, Player p, NPC n) {
        if ((q.questFlags(p) & SPICED) != 0) {
            if (!owns(p, SPICED_PIE)) {
                List<Step> out = steps(me("You wouldn't happen to have seen that spiced pie, would you?"), nails("You mean this one?"));
                if (p.getInventory().getFreeSlots() == 0) {
                    out.addAll(steps(nails("Yes, I have it with me. But you need some space to take it back."), me("How did you get hold of it?"), nails("I'm not sure. It's kind of hazy.")));
                    return out;
                }
                out.add(act(() -> give(q, p, n, SPICED_PIE, STOLEN, SPICED, () -> { }) ? steps(item(SPICED_PIE, "Nails hands you the same spiced pie you lost earlier."),
                        me("How...where did you find this?"), nails("I...don't...know?")) : steps(END)));
                return out;
            }
            return steps(nails("How are things going?"), me("Quite well. I just need to ask some questions."),
                    nails("Is this about what to do next? Because all you need to do is go up and give the pie to Rolo."), me("No, it is about something else."),
                    nails("Go for it. What's up?"), act(() -> ask(q, p, n)));
        }
        if (!owns(p, TERRIBLE_PIE)) return dozen(q, p, n);
        if (!holds(p, QUEST_SPICES)) return spices(q, p, n); // lost spices: back to Pierre's pocket
        return steps(me("I stole the spices. What should I do now?"), nails("Well, dump a good serving of them onto the pie to mask the flavour and ungodly stench."),
                nails("Then go and serve it to Rolo."), me("Thanks! I'll get right on that."), act(() -> ask(q, p, n)));
    }

    // ---- stages 25-35 ----------------------------------------------------------------------------------------------------------
    /** "After giving Rolo the Stout the mouth-watering pie" (stage 25, CARTED): the report that opens the seal step. */
    private static List<Step> sick(Native950QLetThemEatPie q, Player p, NPC n) {
        return steps(nails("Well, Rolo certainly won't be causing any more trouble for a while."),
                me("Yes. He's certainly not going to be on anything but infirmary food for a while either."),
                me("I can only hope they manage to get the stains out of the ceiling..."),
                nails("Don't! Don't even talk about that. I'm still queasy from seeing what he did to the stairs as they called him out."),
                nails("They had to sluice them down with buckets and mops...terrible. But at least the stains are all gone now."),
                me("So what do I need to do now?"),
                act(() -> { if (!q.at(p, SEAL) || q.questFlags(p) != CARTED) return steps(END); q.set(p, SEAL, 0); return null; }),
                nails("Well, with Rolo out the way you can go and steal the seal from his chest."),
                nails("We'd best move fast, in case he decides to send for it when he comes round. Is there anything else you need to know?"),
                act(() -> ask(q, p, n)));
    }
    private static List<Step> seal(Native950QLetThemEatPie q, Player p, NPC n) {
        if (!holds(p, SEAL_ITEM)) return join(steps(nails("Go upstairs and get Rolo's seal for me."), me("Do I have to go up there? The stench is horrible!"),
                nails("I know. The owner has called for an old priest and a young priest. When the pair get here they hope that an exorcism will get rid of it."),
                me("Maybe if I hold my breath...")), steps(act(() -> ask(q, p, n))));
        return steps(me("I have the seal for you!"), nails("Great, let's get this letter stamped, and..."),
                act(() -> Native950QuestExchange.exchange(p, new Item[]{new Item(SEAL_ITEM, 1)}, new Item[]{new Item(FORGED_LETTER, 1)}, () -> q.word(p),
                        () -> near(p, n).getAsBoolean() && q.at(p, SEAL), () -> q.set(p, LETTER, 0)) ? null : steps(END)),
                item(FORGED_LETTER, "Nails hands you a letter with a seal, with an emblem that you instantly recognise."),
                nails("Done! Now just take it to Pierre and we're home free!"), nails("Don't forget to come back and see me when you are done, ok?"), me("Right, will do!"));
    }
    private static List<Step> letter(Native950QLetThemEatPie q, Player p, NPC n) {
        if (owns(p, FORGED_LETTER))
            return steps(nails("Well, what's the matter?"), nails("I need you to take that letter I gave you to Foppish Pierre down to the watermill."),
                    me("That seems pretty straightforward!"), nails("Well now we have the seal and the forged letter, it is all plain sailing!"), act(() -> ask(q, p, n)));
        List<Step> out = steps(me("Could I get another copy of that letter, please?"), nails("What happened to the old one?"), me("I can't remember. Everything is a blur."),
                nails("You're lucky I did make some spares, just in case. I guess you can have one."));
        if (p.getInventory().getFreeSlots() == 0) {
            out.addAll(steps(me("Actually, can you hold onto it for me for now? I need to make some space in my backpack before I can take it."),
                    nails("Fine. I would have thought making space for it was the first thing you'd do before you came for it."), me("I work in mysterious ways.")));
            return out;
        }
        out.add(act(() -> give(q, p, n, FORGED_LETTER, LETTER, 0, () -> { }) ? steps(item(FORGED_LETTER, "Nails hands you another copy of the letter."), me("Thanks, Nails!"),
                nails("Just keep a better hold of this one, as these are not quick to make!")) : steps(END)));
        return out;
    }

    // ---- completion and post-quest --------------------------------------------------------------------------------------------
    private static List<Step> finish(Native950QLetThemEatPie q, Player p, NPC n) {
        return steps(me("He bought it! He should be opening the stores any minute now."),
                nails("Well, looks like we're done. I'll let the refugees know. We'll have a good old fashioned feast."),
                nails("And it's all thanks to you! We'll raise a glass or two to you tonight!"),
                me("No problem, and with Rolo out of the picture things should start to pick up as well."),
                nails("There is that. Hopefully the food situation will improve, unless someone else muscles in on the racket."),
                me("Well, if they do, we can always serve up another slice of piping hot justice!"),
                nails("Good point! But for now, let's celebrate!"),
                act(() -> {
                    if (!q.at(p, TOLD) || !near(p, n).getAsBoolean()) return steps(END);
                    if (p.getInventory().getFreeSlots() >= 6) {
                        Native950QuestRewards.complete(p, q, TOLD, 0, fullReward(), near(p, n));
                        return steps(END);
                    }
                    // No room: the XP now, the spices and the five pies wait with Nails (flags = pies owed; spices: the not-owned rule).
                    return steps(nails("I have some pies for you by the way, but you need to clear your inventory before I can give them to ya."),
                            act(() -> { Native950QuestRewards.complete(p, q, TOLD, PIES, xpReward(), near(p, n)); return steps(END); }));
                }));
    }

    private static List<Step> after(Native950QLetThemEatPie q, Player p, NPC n) {
        if (Native950QuestRewards.owed(p, q)) {
            Native950QuestRewards.Reward owed = (q.questFlags(p) & PIES_MASK) == 0 ? fullReward() : xpReward();
            return steps(act(() -> Native950QuestRewards.claim(p, q, owed, near(p, n)) ? steps(nails("There you go. Let's celebrate!")) : steps(END)));
        }
        List<Step> out = steps();
        if (!owns(p, REWARD_SPICES)) {
            out.add(nails("I have that spice-pouch you took from Pierre."));
            if (p.getInventory().getFreeSlots() == 0) out.addAll(steps(nails("You should make some room for it and take it off me; it'll be of use to ya."), me("Fair enough. How're things here?")));
            else out.addAll(steps(nails("Here, you should have it. It'll come in handy for making ya food more palatable."),
                    act(() -> Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(REWARD_SPICES, 1)}, () -> q.word(p),
                            () -> near(p, n).getAsBoolean() && q.at(p, COMPLETE) && !owns(p, REWARD_SPICES), () -> { }) ? null : steps(END)),
                    me("Thanks, Nails. How're things here?")));
        } else out.addAll(steps(me("Hello Nails, how are things going?"), nails("Hello. They are going quite well now the food stores have been opened.")));
        out.add(nails("I'm seeing a lot of well-fed people, instead of one disgustingly well-fed person."));
        out.add(act(() -> {
            int owed = q.questFlags(p) & PIES_MASK;
            if (owed == 0) return null;
            int free = p.getInventory().getFreeSlots();
            if (free == 0) return steps(nails("I have some pies for you by the way, but you need to clear your inventory before I can give them to ya."));
            int give = Math.min(free, owed), left = owed - give, flags = q.flags(p);
            Item[] pies = new Item[give]; for (int i = 0; i < give; i++) pies[i] = new Item(MEAT_PIE, 1);
            if (!Native950QuestExchange.exchange(p, new Item[0], pies, () -> q.word(p), () -> near(p, n).getAsBoolean() && q.at(p, COMPLETE) && q.flags(p) == flags,
                    () -> q.set(p, COMPLETE, left | (flags & Native950QuestRewards.DELIVERED)))) return steps(END);
            return steps(nails("On which note, here, have these pies as a reward."));
        }));
        out.addAll(steps(nails("And they even managed to get the smell out of the upper floor, which is a bonus."), me("Tell me about it. I think it was starting to bleach my hair."),
                nails("Is there anything else you wanna know?"), act(() -> postMenu())));
        return out;
    }
    private static List<Step> postMenu() {
        Supplier<List<Step>> loop = Native950QLetThemEatPieDialogue::postMenu;
        return steps(menu(OPTION, labels("So tell me a little about yourself.", "Do you know what happened to Rolo?", "I'd best get on with it then."),
                join(aboutNails(true), steps(act(loop))),
                steps(nails("They were going to take him to the infirmary, then they realised that it was a bit too serious."),
                        nails("I mean, obviously, given his condition they couldn't heal him normally: by feeding him large amounts of food."),
                        me("So, did they cure him with magic?"),
                        nails("Again, no. All the damage that Rolo had done to himself guzzling food meant it was too serious for that."),
                        me("You don't mean...he's dead?"), nails("No, no, he's still alive. But they had to take him to a specialist clinic."),
                        nails("Apparently they have confined him to an iron bowel."), me("A what? Iron bowel? What...how? I don't even..."),
                        me("You know what? Time to change the subject I think."), act(loop)),
                steps(nails("Ok, see you about."))));
    }

    // ================================================================================================ Rolo the Stout
    static List<Step> rolo(Native950QLetThemEatPie q, Player p, NPC n) {
        String lad = p.getAppearence().isMale() ? "lad" : "lass";
        if (q.at(p, SERVED)) return served(q, p, n);
        if (q.at(p, EATING)) return eating(q, p, n); // an interrupted scene resumes where Rolo starts eating
        if (q.at(p, STOLEN) && (q.questFlags(p) & SPICED) != 0 && holds(p, SPICED_PIE))
            return join(steps(me("Pie for Rolo the Stout!"), rolo("That's me!"), me("Here is your pie, sir. I hope you...enjoy it."),
                    act(() -> Native950QuestExchange.exchange(p, new Item[]{new Item(SPICED_PIE, 1)}, new Item[0], () -> q.word(p),
                            () -> near(p, n).getAsBoolean() && q.at(p, STOLEN) && q.questFlags(p) == SPICED, () -> q.set(p, SERVED, 0)) ? null : steps(END))),
                    served(q, p, n));
        if (holds(p, TERRIBLE_PIE))
            return steps(me("Hello!"), rolo("Do you have my pie?"), me("Here, I have your pie for you."), rolo("Is this some sort of a joke? This...entity is not the pie I ordered!"),
                    rolo("It is some sort of horrible behemoth of inedibility, and I refuse to bear its presence any more!"),
                    rolo("Get it away from me, you ragamuffin, before I give you a thrashing!"), me("This may not work. I should check with Nails to see what he thinks."));
        if (holds(p, UNCOOKED_PIE))
            return steps(me("Hello!"), rolo("Do you have my pie?"), me("I have this pie here. Do you want it?"),
                    rolo("Urgh! Look at this thing. It stinks, the crust is wriggling and the fish just winked at me."),
                    rolo("This is an abomination against food! Get it away before I have you flogged, you rapscallion!"), me("This may not work. I should check with Nails to see what he thinks."));
        if (holds(p, PIE_SHELL))
            return steps(me("Hello!"), rolo("Do you have my pie?"), me("Uh, I have this pie shell."), rolo("No, no, no! I ordered a pie, the best and most expensive pie the cook could make!"),
                    rolo("This is an empty pie shell that has lumps in it! It's not even cooked! Get it out of my sight, you rogue!"),
                    me("This may not work. I should check with Nails to see what he thinks."));
        return steps(me("Hello!"), rolo("Do you have my pie?"), me("No, I don't have your pie."),
                rolo("This is intolerable! I already have plenty to drink, so why would they send a serving " + lad + " up to see me without my food!"),
                me("I don't work here, and even if I did, I'm not a serving " + lad + "."),
                rolo("Such impertinence! Inform the head of this establishment that I want you to be dismissed immediately!"), me("But...I don't work here."),
                rolo("What's that? You won't do it? Egad, do you not know who you are dealing with, whelp? I'll tan your hide!"),
                me("Hilarious as it would be to see you try, I still don't work here."), rolo("By the gods, you're a fiery one! Never have I been so insulted by a lowly servant..."),
                me("Repeat after me..."), rolo("What?"), me("I...don't...work...here."), rolo("I...Don't..."),
                rolo("Dash it all, you scoundrel! Why didn't you tell me you didn't work here?"), me("I did...several times."),
                rolo("Fetch the head of this establishment! I will have your job for embarrassing me!"), me("It's like watching a highly obese dog chasing its pudgy tail."));
    }
    private static final String[] NAMES = {"", "squishy crust belly filler", "crayfish a la manque", "pomme de kebbit pie"};
    private static List<Step> named(Native950QLetThemEatPie q, Player p, int name, String said) {
        return steps(me(said), rolo("A " + NAMES[name] + "? I can't say I've ever heard of a " + NAMES[name] + " before."),
                act(() -> { if (!q.at(p, SERVED) || q.questFlags(p) != 0) return steps(END); q.set(p, EATING, name); return null; }));
    }
    /** The serving scene after the pie is on the table (stage 15): the name menu (15 -> 20), then {@link #eating}. */
    private static List<Step> served(Native950QLetThemEatPie q, Player p, NPC n) {
        return join(steps(rolo("What is this? This is not the scrumptious redberry and distressed quail pie I demanded."),
                me("That's right. The chef made you the pie, and decided it wasn't delicious enough for someone with tastes as refined as yours."),
                rolo("Well that's not my problem. Maybe he didn't torment the quails for as long as I specified..."),
                rolo("But whatever this is, it does smell delicious..."), me("Well it contains a lot of VERY expensive spices."),
                rolo("Oh really? Then I suppose I might try a portion."), rolo("What's it called?"),
                menu(OPTION, labels("Squishy Crust Belly Filler", "Crayfish a la Manque", "Pomme de Kebbit Pie"),
                        named(q, p, 1, "Uh,...we call it a squishy crust belly filler."), named(q, p, 2, "Uh...we call it a crayfish a la manque."),
                        named(q, p, 3, "Uh,...we call it a pomme de kebbit pie.")),
                me("Well it is an entirely new recipe, that was invented especially for you."), rolo("To make up for not being able to make the pie I ordered?"),
                me("Yeah, sure. Why not?"), rolo("Well that's quite nice of you. Tell the chef I will only sue him slightly for not making what I ordered."),
                rolo("And that if this pie tastes nice, then I might even pay him for it!"), me("Of course. And before I go....might I just say, thanks."),
                rolo("Thanks? What for?"), me("You've just put my mind to rest about something I was feeling a tad guilty about. Never mind."),
                rolo("Yes, yes, that's all very well and good. Now be on your way, you jabbering vassal. I have a pie to eat.")), steps(act(() -> eating(q, p, n))));
    }
    /** Rolo tastes it (stage 20, named); then "Screen fades out and in, showing the player downstairs" ({@link #downstairs}). */
    private static List<Step> eating(Native950QLetThemEatPie q, Player p, NPC n) {
        int name = q.questFlags(p) & NAME_MASK;
        if (!q.at(p, EATING) || name == 0) return steps(END);
        return steps(rolo("A " + NAMES[name] + " eh? Let's see what it tastes like..."), perform(() -> downstairs(q, p)));
    }
    /** At most this many ticks for the fade downstairs (the move, then the downstairs conversation opens). */
    private static final int FADE_TICKS = 6;
    /**
     * The fade (no camera or fade packet is verified on this revision): Rolo's conversation ends, a narrated scene holds the player
     * while they are moved to the Pick and Lute's ground floor, and the rest of the scene opens there once they have arrived.
     */
    private static void downstairs(Native950QLetThemEatPie q, Player p) {
        if (!q.at(p, EATING) || (q.questFlags(p) & NAME_MASK) == 0 || p.getNextWorldTile() != null) return;
        p.getDialogueManager().finishDialogue();
        Native950QuestScene.begin(p, FADE_TICKS);
        p.setNextWorldTile(new WorldTile(PUB_DOWNSTAIRS));
        WorldTasksManager.schedule(new WorldTask() {
            private int waited;
            @Override public void run() {
                if (!q.at(p, EATING) || !p.isActive() || p.hasFinished() || ++waited > FADE_TICKS) { Native950QuestScene.end(p); stop(); return; }
                if (p.getNextWorldTile() != null || !p.matches(PUB_DOWNSTAIRS)) return; // not arrived yet
                Native950QuestScene.end(p);
                stop();
                if (p.getDialogueManager().getDialogue() == null)
                    p.getDialogueManager().startDialogue(new Native950QuestScript(() -> vomit(q, p), () -> q.at(p, EATING) && pubGround(p)));
            }
        }, 0, 0);
    }
    /** Downstairs (the vomiting sound effects are not verified on this revision: the lines carry it); then the fade to Nails (25, CARTED). */
    private static List<Step> vomit(Native950QLetThemEatPie q, Player p) {
        if (!q.at(p, EATING) || (q.questFlags(p) & NAME_MASK) == 0) return steps(END);
        List<Step> sick = steps(me("Hahahahahaha! Sounds like..."), rolo("Hurgleblurgleurgleurgle!"), me("Uh. Sounds like the pie..."), rolo("Bluuuuuuuuugh!"),
                me("..."), rolo("Gasp...."), me("Ok then. Sounds like the pie has..."), rolo("Oh gods! There's more! Urgleflubbbleubbleubbleubble..."),
                me("I SAID...Sounds like the pie has done the trick."), me("I should check back with Nails and let him know, while they cart Rolo away and clean up."),
                perform(() -> {
                    // "Screen fades out and then fades in. The player is standing before Nails Newton."
                    if (!q.at(p, EATING) || (q.questFlags(p) & NAME_MASK) == 0) return;
                    q.set(p, SEAL, CARTED);
                    p.getDialogueManager().finishDialogue();
                    if (p.getNextWorldTile() != null) return;
                    Native950QuestScene.begin(p, 2);
                    p.setNextWorldTile(new WorldTile(BEFORE_NAILS));
                }));
        return steps(me("Five...four...three...two..."), rolo("Blooooogh!"),
                item(SPICED_PIE, "WARNING: The sound effects only get worse from here."),
                menu(OPTION, labels("I have nerves of steel, I want to hear every detail!", "I think I've had enough, thanks."), sick, new ArrayList<>(sick)));
    }

    // ================================================================================================ Kepple
    static List<Step> kepple(Native950QLetThemEatPie q, Player p, NPC n) {
        if (n.getId() == KEPPLE_AFTER)
            return steps(say(KEPPLE_AFTER, "I saw it. I saw all of it..."), me("Saw what?"), say(KEPPLE_AFTER, "You don't know! You'll never know what I saw!"),
                    say(KEPPLE_AFTER, "The colours...all the colours...and sometimes NONE of the colours..."),
                    say(KEPPLE_AFTER, "The darkness came to me then...with the stench, it protected my mind."),
                    say(KEPPLE_AFTER, "But the darkness is still there. The smell...The smell of it will never, ever fade..."),
                    me("Well...isn't this a bit over the top from seeing Rolo get a little ill?"), say(KEPPLE_AFTER, "A little ill? A little ill?"),
                    say(KEPPLE_AFTER, "The gods themselves wept tears of blood at the things he brought to light. Things that never should have been!"),
                    me("I...see. Well, I'll leave you to your mind babbling now. Have fun!"), say(KEPPLE_AFTER, "No! Don't leave me! It will come back for me!"),
                    me("Bye! Going away now! Have fun!"));
        String insult = new String[]{"peasant", "peon", "serf"}[ThreadLocalRandom.current().nextInt(3)];
        return join(steps(me("Hello there."), say(KEPPLE, "Hello? Hello? What kind of low-class greeting is this?"),
                say(KEPPLE, "No matter. Clearly we move in very different social circles. Salutations, " + insult + "."), me("What did you just call me?"),
                say(KEPPLE, "I called you a " + insult + ". Why, what of it?")), keppleMenu());
    }
    private static List<Step> keppleMenu() {
        Supplier<List<Step>> loop = Native950QLetThemEatPieDialogue::keppleMenu;
        return steps(menu(OPTION, labels("Who are you to go around insulting people like that?", "What are you doing here?", "That's a very fancy outfit.", "I think I'm done here."),
                steps(say(KEPPLE, "I'm Winston Kepple, purveyor of pretty much everything!"),
                        say(KEPPLE, "I came here with my friends and colleagues from Falador to take advantage of this captive market that we have right here. And let me tell you, business has never been better."),
                        me("What do you mean?"), say(KEPPLE, "I mean that with the trolls attacking I've been able to peddle all kinds of goods to these rubes with an astonishing mark-up!"),
                        say(KEPPLE, "Food, clothing, cake tins, fishing supplies... You name it, I make am making a profit on it."),
                        me("But a lot of these people have no homes or money! What about the war effort?"),
                        say(KEPPLE, "Pfft. What about it? If the trolls wipe this place out the White Knights and some scruffy tramps with swords calling themselves heroes will take care of it."),
                        say(KEPPLE, "And then the survivors will need even more supplies to reclaim the land!"), me("You're all heart, aren't you?"),
                        say(KEPPLE, "Oh pipe down. I didn't expect a commoner like you to understand the ways of high finance."), act(loop)),
                steps(say(KEPPLE, "Turning a healthy profit!"), say(KEPPLE, "The folk here are too poor to set up elsewhere, or too thick-headed to give up."),
                        say(KEPPLE, "My friends and I can sell them a one-coin shirt for fifteen, and they can't exactly shop around!"),
                        say(KEPPLE, "So long as this war keeps going, we're going to be raking it in!"), me("But that's profiting on their misery!"),
                        say(KEPPLE, "Well, you might say that, but there's a lot of history between here and my home."), me("Wait, what?"),
                        say(KEPPLE, "You see, Falador and Burthorpe have always had this rivalry going, due to them not liking the White Knights or something equally childish."),
                        say(KEPPLE, "So, we're loving this. You may well think were scum here, but back home in Falador - well, they are not quite so eager to judge us."),
                        me("I get the feeling they don't know all the facts. I'm sure the White Knights would not be happy with you starving refugees to turn a profit."),
                        say(KEPPLE, "Well what they don't know won't hurt them, will it?"),
                        say(KEPPLE, "I'll bet you're one of those 'hero' types, aren't you? A bleeding heart and a burning desire to help everyone."),
                        say(KEPPLE, "It's numbskulls like you, giving your gear away or dropping it for people to find, that are ruining my business!"), act(loop)),
                steps(say(KEPPLE, "I'm glad you like it. It is, theoretically, very expensive."), me("Theoretically?"),
                        say(KEPPLE, "Well, I had it made from the finest materials, purchased from businesses that I was a partner in, so I got a good discount."),
                        say(KEPPLE, "Then I had the finest seamstresses in Falador put out of work, and paid them a pittance to make it for me before I would let them seek employment elsewhere."),
                        say(KEPPLE, "So in the end I have a very wonderful set of clothes with little or no cost to myself."), me("..."),
                        say(KEPPLE, "Yes, it is quite jaw-droppingly good, isn't it?"), act(loop)),
                steps(say(KEPPLE, "Very well, it was...nice talking to you."))));
    }

    // ================================================================================================ Foppish Pierre
    static List<Step> pierre(Native950QLetThemEatPie q, Player p, NPC n) {
        int stage = q.valid(p) ? q.stage(p) : STARTED;
        if (stage >= TOLD)
            return steps(pierre("Ruined! I'm ruined!"), me("What's the matter?"), pierre("Don't interrupt my woe!"), pierre("Ahem... Ruined! Oh woe is me!"),
                    pierre("First I lose my spices, and then that blubbery whale Rolo goes and gives away all the food I could've used to buy some more!"),
                    pierre("I'm going to starve in the gutter: my clothes taken by footpads and my body heaped into a parper's grave!"),
                    me("Oh come on, I'm sure things aren't that bad."), pierre("Hmm, now you mention it."),
                    pierre("I know, I'll just stop paying my workers so much, and drop the quality of the goods I sell."),
                    pierre("If I keep firing people and charging through the roof for my wares I'll soon be back to normal!"), me("Uh..."),
                    pierre("Thank you, uneducated and filthy stranger. You may have saved my life!"), me("You're...welcome."));
        if (stage == LETTER) {
            if (!holds(p, FORGED_LETTER))
                return steps(pierre("Yes? What do you want?"), me("I have a message for you. Well, I HAD a message for you."),
                        pierre("Look, if you don't have a message for me, then I don't have any time for you."));
            return steps(me("Urgent message for you, sir."), pierre("For me? Really? Maybe someone found my spices..."),
                    me("It is from Rolo the Stout. I think he said it was something about opening the food stores."),
                    pierre("Don't joke around with me, you...you...messenger! Give me that note!"),
                    act(() -> Native950QuestExchange.exchange(p, new Item[]{new Item(FORGED_LETTER, 1)}, new Item[0], () -> q.word(p),
                            () -> near(p, n).getAsBoolean() && q.at(p, LETTER), () -> q.set(p, TOLD, 0)) ? null : steps(END)),
                    pierre("What madness is this? He wants me to open the food store? For free? Is he demented?"),
                    me("No, but he is your boss. So I guess that means you have to do it."),
                    pierre("I...I have to contact some people...leave me...leave me to my despair..."), me("Well that worked. I should go and tell Nails."));
        }
        if (stage >= STOLEN)
            return steps(pierre("You there! Oik! I need your assistance!"), me("If you are trying to get me to help you, you might be a little more courteous."),
                    pierre("Oh all right. How is it the gutter-trash address each other?"),
                    pierre("Ayup. 'Appen as like I done lost myself a pretty penny. 'As thou seen t' salt-shaker?"), me("Is that how you think poor people talk?"),
                    pierre("When they are not just grunting and waving their arms, yes."), pierre("Look, have you seen a little salt shaker full of spices around here?"),
                    me("I can't say I have."), pierre("I'm ruined! Ruined!"));
        return steps(me("Hello!"), pierre("Oh, are you addressing...me?"), me("Well, yes?"), pierre("Oh dear...This will never do."), me("What are you talking about?"),
                pierre("I was right. This will never do. I mean...look at yourself."),
                pierre("How, by any stretch of the imagination, am I supposed to...converse...with one such as yourself?"),
                me("Well, you could flap your mouth about while making words into a sentence."),
                pierre("Oh...you are so lower class. I've become used to dealing with better people than you since I became fabulously wealthy."),
                pierre("Thank goodness I have my pomander of expensive spices, your...odour was beginning to make me feel light-headed."), me("Hey!"),
                pierre("I'm sorry, I can't hear it when poor people are upset. Toodle-pip."));
    }
}
