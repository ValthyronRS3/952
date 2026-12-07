package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.ArrayList;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * SKILLS15 cooking: the gnome cooking tutorials of Aluft Gianne snr. (850) and Blurberry (848) at the Grand Tree, line for
 * line from Transcript:Aluft Gianne snr. and Transcript:Blurberry (RS3 wiki, fetched 4 Oct 2026). Gnome cooking: "available to
 * members who have completed Aluft Gianne snr. and Blurberry's tutorials". The tutorials themselves hand out the ingredients
 * of dishes the player must cook, so a started tutorial unlocks its side of gnome cooking (APPROX: the wiki's "completed" read
 * operationally - the tutorial dishes could not be made otherwise): Aluft's for the moulds/dishes, Blurberry's for the
 * cocktails. Both NPCs are placed by the world-4-6 wiki population (2449,3501,1 and 2480,3490,1).
 *
 * <p>State: feature tag {@value #TAG}: version, Aluft stage (0 not asked, 1 book given, 2 toad crunchies asked, 3 chocchip
 * crunchies asked, 4 toad batta asked, 5 cheese+tom batta asked, 6 done), Blurberry stage (0, 1 guide given, 2 Fruit Blast
 * asked, 3 Pineapple Punch asked, 4 Wizard Blizzard asked, 5 SGG asked, 6 done), flags (bit 0: the 100-dough voucher given).
 */
final class Native950CookingGnomeTraining {
    private Native950CookingGnomeTraining() { }

    static final int TAG = 336;
    static final int ALUFT = 850, BLURBERRY = 848;
    static final int COOK_BOOK = 2167, COCKTAIL_GUIDE = 2023, NOTED_DOUGH = 2172;
    static final int TOAD_LEGS = 2152, GNOME_SPICE = 2169, EQUA = 2128, DOUGH = 2171, CRUNCHY_TRAY = 2165, CHOC_BAR = 1973,
            CHOC_DUST = 1975, CHEESE = 1985, BATTA_TIN = 2164, TOMATO = 1982, LEMON = 2102, ORANGE = 2108, PINEAPPLE = 2114,
            LIME = 2120, VODKA = 2015, GIN = 2019, GLASS = 2026, KNIFE = 946, SHAKER = 2025;
    static final int TOAD_CRUNCHIES = 2217, CHOCCHIP_CRUNCHIES = 2209, TOAD_BATTA = 2255, CHEESE_TOM_BATTA = 2259;
    static final int FRUIT_BLAST = 2084, PINEAPPLE_PUNCH = 2048, WIZARD_BLIZZARD = 2054, SHORT_GREEN_GUY = 2080;
    static final int DONE = 6;

    // ------------------------------------------------------------------ state

    static int[] state(Player p) {
        byte[] d = Native950FeatureState.stored(p).get(TAG);
        if (d == null || d.length != 4 || d[0] != 1 || d[1] < 0 || d[1] > DONE || d[2] < 0 || d[2] > DONE) return new int[]{0, 0, 0};
        return new int[]{d[1], d[2], d[3] & 1};
    }

    static void save(Player p, int aluft, int blurberry, int flags) {
        Native950FeatureState.put(p, TAG, aluft == 0 && blurberry == 0 && flags == 0 ? null
                : new byte[]{1, (byte) aluft, (byte) blurberry, (byte) (flags & 1)});
    }

    static int aluft(Player p) { return state(p)[0]; }
    static int blurberry(Player p) { return state(p)[1]; }
    static void setAluft(Player p, int stage) { int[] s = state(p); save(p, stage, s[1], s[2]); }
    static void setBlurberry(Player p, int stage) { int[] s = state(p); save(p, s[0], stage, s[2]); }

    /** Moulds and dishes: Aluft's training must have begun. */
    static String foodRefusal(Player p) {
        return p == null || aluft(p) >= 1 ? null : "You need some gnome cooking training from Aluft Gianne snr. at the Grand Tree first."; // APPROX (wiki silent): refusal wording
    }

    /** Cocktails: Blurberry's training must have begun. */
    static String cocktailRefusal(Player p) {
        return p == null || blurberry(p) >= 1 ? null : "You need some cocktail training from Blurberry at the Grand Tree first."; // APPROX (wiki silent): refusal wording
    }

    // ------------------------------------------------------------------ routing

    static boolean handlesNpc(NPC n, int option) {
        if (n == null || (n.getId() != ALUFT && n.getId() != BLURBERRY)) return false;
        String op;
        try { op = n.getNative950MenuOption(option); } catch (RuntimeException unavailable) { return false; }
        return op != null && op.trim().equalsIgnoreCase("Talk to");
    }

    static void talk(Player p, NPC n) {
        if (n.getId() == ALUFT) p.getDialogueManager().startDialogue(new Native950QuestScript(() -> aluftScript(p, n), () -> Native950QuestReach.nearNpc(p, n)));
        else p.getDialogueManager().startDialogue(new Native950QuestScript(() -> blurberryScript(p, n), () -> Native950QuestReach.nearNpc(p, n)));
    }

    private static boolean give(Player p, int... ids) {
        List<Item> items = new ArrayList<Item>();
        for (int i = 0; i < ids.length; i += 2) items.add(new Item(ids[i], ids[i + 1]));
        Item[] out = items.toArray(new Item[0]);
        return Native950Skilling.canGiveItems(p, out) && Native950Skilling.giveItems(p, out);
    }

    private static boolean swap(Player p, int taken, int... ids) {
        List<Item> items = new ArrayList<Item>();
        for (int i = 0; i < ids.length; i += 2) items.add(new Item(ids[i], ids[i + 1]));
        return Native950Skilling.exchange(p, new Item[]{new Item(taken, 1)}, items.toArray(new Item[0]));
    }

    // ------------------------------------------------------------------ Aluft Gianne snr.

    private static List<Step> aluftScript(Player p, NPC n) {
        final int z = n.getId();
        String name = p.getDisplayName();
        switch (aluft(p)) {
            case 0:
                return steps(me("Hello."),
                        say(z, "Well hello there. Are you hungry? If so you've come to the right place. Eat green, eat gnome cuisine. My waiter will be glad to take your order."),
                        me("Thanks."),
                        say(z, "On the other hand, if you're looking for some gnome cooking training, this is also the place to be. My son Lufty is looking for staff at the moment."),
                        menu("Select an option", labels("No thanks, I'm no cook.", "Ok, I'll give it a go."),
                                steps(me("No thanks, I'm no cook."), say(z, "In that case, please eat and enjoy."), END),
                                steps(me("Ok, I'll give it a go."),
                                        say(z, "Well, that's great. I'm Aluft Gianne, owner of this restaurant, and you are...?"),
                                        me("Most people call me " + name + "."),
                                        say(z, "Really? Sorry, how rude of me. It just takes a little while to get used to the funny names you humans have."),
                                        say(z, "Of course if you're going to work for me I'll have to see what you're like first. Here, take a look at our menu."),
                                        act(() -> give(p, COOK_BOOK, 1) ? steps(perform(() -> setAluft(p, 1)), item(COOK_BOOK, "Aluft hands you a cook book."),
                                                say(z, "When you've had a look at the book, come back here and I'll let you prepare a few dishes."), me("Okay then."), END)
                                                : steps(box("You need a free backpack space."), END)))));
            case 1:
                return steps(me("Hi, Mr Gianne."), say(z, "Hello, " + name + ". So what did you think of the book?"),
                        me("I'm not too sure about toad's legs."),
                        say(z, "They're a gnome delicacy, very tasty. Chicken tastes like toad's legs you know. You'll love them. If I give you what you need, can you make me some Toad Crunchies?"),
                        me("I'll give it a go."),
                        act(() -> give(p, TOAD_LEGS, 2, GNOME_SPICE, 1, EQUA, 1, DOUGH, 1, CRUNCHY_TRAY, 1)
                                ? steps(perform(() -> setAluft(p, 2)),
                                        box("Aluft gives you two pairs of toad's legs, some gnome spice, some equa leaves, some dough and a crunchy tray."),
                                        me("Thanks."),
                                        say(z, "The dough is made according to a secret family recipe. If you need any more, I suggest you speak to Hudo the grocer. He's very reliable."),
                                        say(z, "Let me know how you get on."), END)
                                : steps(box("You need more free backpack space."), END)));
            case 2:
                if (!p.getInventory().containsItem(TOAD_CRUNCHIES, 1))
                    return steps(me("Hi, Mr Gianne."), say(z, "So how did you get on with the toad crunchies?"), me("Erm, I've not quite finished it yet."),
                            say(z, "Ok, let me know when you have."), END);
                return steps(me("Hi, Mr Gianne."), say(z, "Call me Aluft. So how did you get on with the toad crunchies?"), me("No problem, it was easy."),
                        act(() -> swap(p, TOAD_CRUNCHIES, CHOC_BAR, 2, CHOC_DUST, 1, DOUGH, 1)
                                ? steps(perform(() -> setAluft(p, 3)), box("You give Aluft the toad crunchies. He takes a bite..."),
                                        say(z, "Not bad, not bad at all."),
                                        say(z, "Ok, now for something you might prefer. Try making some chocolate chip crunchies for me. They're my favourite. Here's everything you need. You can re-use the spice from the last recipe - one tin goes a long way."),
                                        box("Aluft gives you two bars of chocolate, some chocolate dust, and some dough."), me("Okay, Aluft, I'll be back soon."), END)
                                : steps(box("You need more free backpack space."), END)));
            case 3:
                if (!p.getInventory().containsItem(CHOCCHIP_CRUNCHIES, 1))
                    return steps(me("Hello, Aluft."), say(z, "Hello there, how did you get on?"), me("I haven't made it yet."),
                            say(z, "It's one trayful of chocolate chip crunchies that I need. Just follow the instructions carefully."), END);
                return steps(me("Hello, Aluft."), say(z, "Hello there, how did you get on?"), me("Here you go."),
                        act(() -> swap(p, CHOCCHIP_CRUNCHIES, CHEESE, 1, DOUGH, 1, EQUA, 1, TOAD_LEGS, 1, BATTA_TIN, 1)
                                ? steps(perform(() -> setAluft(p, 4)), box("You give Aluft the chocolate crunchies. He takes a bite..."),
                                        say(z, "Yes, yes, yes, that's superb. I'm really impressed."),
                                        say(z, "Ok then, can you make me a toad batta? Here's what you need."),
                                        box("Aluft gives you some cheese, some dough, some equa leaves, a pair of toad's legs and some more gnome spice."),
                                        say(z, "Let me know when the batta is ready."), END)
                                : steps(box("You need more free backpack space."), END)));
            case 4:
                if (!p.getInventory().containsItem(TOAD_BATTA, 1))
                    return steps(me("Hi, Mr Gianne."), say(z, "Aluft."), me("Sorry, Aluft."), say(z, "So where's my toad batta?"), me("I've not finished yet."),
                            say(z, "Okay, be as quick as you can."), END);
                return steps(me("Hi, Mr Gianne."), say(z, "Aluft."), me("Sorry, Aluft."), say(z, "So where's my toad batta?"), me("Here you go, that was no problem."),
                        act(() -> swap(p, TOAD_BATTA, TOMATO, 1, CHEESE, 1, DOUGH, 1, EQUA, 1)
                                ? steps(perform(() -> setAluft(p, 5)), box("You give Aluft the toad batta. He takes a bite..."),
                                        say(z, "Ooh, that's some good toad. Very nice."),
                                        say(z, "Let's see if you can make a cheese and tomato batta next."), END)
                                : steps(box("You need more free backpack space."), END)));
            case 5:
                if (!p.getInventory().containsItem(CHEESE_TOM_BATTA, 1))
                    return steps(me("Hello again, Aluft."), say(z, "Hello " + name + " have you made my cheese and tomato batta?"), me("I've not finished yet."),
                            say(z, "Okay, be as quick as you can."), END);
                return steps(me("Hello again, Aluft."), say(z, "Hello " + name + " have you made my cheese and tomato batta?"), me("Here, see what you think."),
                        act(() -> Native950Skilling.exchange(p, new Item[]{new Item(CHEESE_TOM_BATTA, 1)}, new Item[0])
                                ? join(steps(perform(() -> setAluft(p, DONE)), box("You give Aluft the batta. He sniffs it then takes a bite..."),
                                        say(z, "Hmm, that's actually really good."),
                                        say(z, "How about this? Hmmm. I think you may well be ready for real cooking. Well I'm happy to give you my recommendation to Jnr, if that's what you want."),
                                        me("Great, thanks.")), finished(p, z, name))
                                : steps(END)));
            default:
                return finished(p, z, name);
        }
    }

    /** "After finishing gnome cooking training with Aluft" plus the one-time dough voucher. */
    private static List<Step> finished(Player p, int z, String name) {
        List<Step> out = blurberry(p) >= DONE
                ? steps(say(z, "Blurberry tells me that you have finished training with him, so I think you're ready to do some work for my son Aluft Gianne Jnr. He is in charge of our new family venture: Gnome Food Delivery. There's good tips to be made if you make and deliver gnome foods - though you may have to travel all over Gielinor to fulfil some of the other orders..."),
                        me("Sounds interesting..."), say(z, "Go and have a chat with my son Lufty Jnr. and he'll fill you in with details."))
                : steps(say(z, "Well, your training with me is over " + name + ". Are you interested in some work?"), me("I may be..."),
                        say(z, "I think you're almost ready to do some work for my son Aluft Gianne Jnr. He is in charge of our new family venture: Gnome Food Delivery. There's good tips to be made if you make and deliver gnome foods - though you may have to travel all over Gielinor to fulfil some of the other orders..."),
                        say(z, "However, some of the orders Aluft aloft gets are for gnome cocktails, so if you want to work for Lufty, you'll need to undergo some basic cocktail making training. Go and have a chat with him. He's not that scary..."),
                        me("Thanks for your help!"));
        if ((state(p)[2] & 1) == 0) {
            out.add(say(z, "Oh, one last thing. My special dough, can be occasionally tricky to get hold of. I wouldn't want to stop you from cooking gnome delicacies for want of dough!"));
            out.add(act(() -> give(p, NOTED_DOUGH, 100)
                    ? steps(perform(() -> { int[] s = state(p); save(p, s[0], s[1], 1); }), item(DOUGH, "Aluft Gianne gives you a voucher for 100 balls of Gianne dough."),
                            say(z, "That should last you for a small while eh? That's all the free dough I'm going to give you so don't waste it!"), me("Thanks!"), END)
                    : steps(box("You need a free backpack space."), END)));
        }
        out.add(END);
        return out;
    }

    // ------------------------------------------------------------------ Blurberry

    private static List<Step> lostShaker(Player p, int z) {
        return steps(menu("Select an option", labels("I'm afraid I lost the cocktail shaker you gave to me.", "I've not finished yet."),
                steps(me("I'm afraid I lost the cocktail shaker you gave to me."),
                        act(() -> give(p, SHAKER, 1) ? steps(say(z, "I can see how that would make it hard to mix cocktails. I'll give you another one, but please try not lose any more."), END)
                                : steps(box("You need a free backpack space."), END))),
                steps(me("I've not finished yet."), say(z, "Ok, well let me know when you're done."), END)));
    }

    private static List<Step> blurberryScript(Player p, NPC n) {
        final int z = n.getId();
        String name = p.getDisplayName();
        boolean shaker = p.getInventory().containsItem(SHAKER, 1);
        switch (blurberry(p)) {
            case 0:
                return steps(me("Hello."),
                        say(z, "Well hello there traveller. If you're looking for a cocktail the barman will happily make you one."),
                        say(z, "Or if you're looking for some training in cocktail making, then I'm your gnome! Aluft Gianne jnr. is looking for gnome cooks and bartenders to help in his new venture, so it's a useful skill to have."),
                        menu("Select an option", labels("No thanks, I prefer to stay this side of the bar.", "Ok then I'll give it a go."),
                                steps(me("No thanks, I prefer to stay this side of the bar."), END),
                                steps(me("Ok then I'll give it a go."),
                                        say(z, "Excellent. It's not an easy job, I'll have to try you out first. I'm sure you'll be great though."),
                                        act(() -> give(p, COCKTAIL_GUIDE, 1) ? steps(perform(() -> setBlurberry(p, 1)),
                                                say(z, "Here, take this cocktail guide. The book tells you how to make all the cocktails we serve. I'll tell you what I need and you can make them."),
                                                me("Sounds easy enough."), say(z, "Take a look at the book then come and talk to me."), END)
                                                : steps(box("You need a free backpack space."), END)))));
            case 1:
                return steps(me("Hello Blurberry."), say(z, "Hi, are you ready to make your first cocktail?"), me("Absolutely."),
                        act(() -> give(p, LEMON, 2, ORANGE, 1, PINEAPPLE, 1, GLASS, 1, KNIFE, 1, SHAKER, 1)
                                ? steps(perform(() -> setBlurberry(p, 2)),
                                        say(z, "Ok then, to start with make a Fruit Blast. Here, you'll need these ingredients, but I'm afraid I can't give you any more if you mess up."),
                                        box("Blurberry gives you two lemons, one orange, one pineapple, a cocktail shaker, a glass and a knife."), END)
                                : steps(say(z, "Oh, you don't have enough space to take the items. Come back when you do."), END)));
            case 2:
                if (!shaker) return join(steps(say(z, "So where's my Fruit Blast?")), lostShaker(p, z));
                if (!p.getInventory().containsItem(FRUIT_BLAST, 1)) return steps(say(z, "So where's my Fruit Blast?"), say(z, "I don't know what you have there but it's no Fruit Blast!"), END);
                return steps(say(z, "So where's my Fruit Blast?"), me("Here you go."),
                        act(() -> swap(p, FRUIT_BLAST, GLASS, 1, PINEAPPLE, 3, LEMON, 1, LIME, 1, ORANGE, 2)
                                ? steps(perform(() -> setBlurberry(p, 3)), box("You give Blurberry the Fruit Blast. He takes a sip..."),
                                        say(z, "Hmmm... not bad, not bad at all."),
                                        say(z, "Now can you make me a Pineapple Punch? I can give you what you need, but again I won't be able to give you any more if you make a mistake."),
                                        box("Blurberry gives you three pineapples, a pair of oranges, a lemon and a lime."), say(z, "Let me know when it's done."), END)
                                : steps(say(z, "We can continue your training when you have enough space to hold the ingredients for a Pineapple Punch!"), END)));
            case 3:
                if (!shaker) return join(steps(me("Hello Blurberry."), say(z, "How are you faring with the Pineapple Punch?")), lostShaker(p, z));
                if (!p.getInventory().containsItem(PINEAPPLE_PUNCH, 1))
                    return steps(me("Hello Blurberry."), say(z, "How are you faring with the Pineapple Punch?"), say(z, "I don't know what you have there but it's no Pineapple Punch!"), END);
                return steps(me("Hello Blurberry."), say(z, "How are you faring with the Pineapple Punch?"), me("Here you go."),
                        act(() -> swap(p, PINEAPPLE_PUNCH, GLASS, 1, VODKA, 2, GIN, 1, ORANGE, 1, PINEAPPLE, 1, LEMON, 1, LIME, 2)
                                ? steps(perform(() -> setBlurberry(p, 4)), box("You give Blurberry the Pineapple Punch. He takes a sip..."),
                                        say(z, "Not bad, not bad at all.... I can certainly sell drinks of that quality."),
                                        say(z, "Okay then let's try something with some real booze in it! Make me a Wizard Blizzard."),
                                        box("Blurberry gives you some vodka, gin, a lemon, a pineapple, a pair of limes and an orange."), END)
                                : steps(say(z, "We can continue your training when you have enough space to hold the ingredients for a Wizard Blizzard!"), END)));
            case 4:
                if (!shaker) return join(steps(me("Hello Blurberry."), say(z, "Hello, how did it go with the Wizard Blizzard.")), lostShaker(p, z));
                if (!p.getInventory().containsItem(WIZARD_BLIZZARD, 1))
                    return steps(me("Hello Blurberry."), say(z, "Hello, how did it go with the Wizard Blizzard."), me("I haven't managed to make it yet."),
                            say(z, "Ok, it's one Wizard Blizzard I need. done."), END);
                return steps(me("Hello Blurberry."), say(z, "Hello, how did it go with the Wizard Blizzard."), me("Here, try some."),
                        act(() -> swap(p, WIZARD_BLIZZARD, GLASS, 1, VODKA, 1, LIME, 4, EQUA, 1)
                                ? steps(perform(() -> setBlurberry(p, 5)), box("You give Blurberry the Wizard Blizzard. He takes a sip..."),
                                        say(z, "Well that is both Wizardy and Blizzardy. You're quite a bartender. Okay, let's test you once more. Make me a SGG, then we'll see if you have what it takes."),
                                        me("A what?"), say(z, "A Short Green Guy. I've got the ingredients here..."), me("Ok, I'll try my best."),
                                        say(z, "I'm sure you'll make a great barman."), END)
                                : steps(box("You need more free backpack space."), END)));
            case 5:
                if (!shaker) return join(steps(me("Hi Blurberry."), say(z, "So, have you got my Short Green Guy?")), lostShaker(p, z));
                if (!p.getInventory().containsItem(SHORT_GREEN_GUY, 1))
                    return steps(me("Hi Blurberry."), say(z, "So, have you got my Short Green Guy?"), say(z, "I don't know what you have there but it's no SGG!"), END);
                return steps(me("Hi Blurberry."), say(z, "So, have you got my Short Green Guy?"), me("Here you go."),
                        act(() -> Native950Skilling.exchange(p, new Item[]{new Item(SHORT_GREEN_GUY, 1)}, new Item[0])
                                ? join(steps(perform(() -> setBlurberry(p, DONE)), box("You give Blurberry the SGG. He takes a sip..."),
                                        say(z, "Ooh, that's a frisky little number. Very tart, how it should be. Excellent. Well I'm happy to recommend you to the Giannes. You truly are a gnomish bartender now..")),
                                        blurberryDone(p, z, name))
                                : steps(END)));
            default:
                return blurberryDone(p, z, name);
        }
    }

    private static List<Step> blurberryDone(Player p, int z, String name) {
        if (aluft(p) >= DONE)
            return steps(say(z, "Aluft Gianne Snr. tells me that you have finished training with him, so I think you're ready to do some work for Aluft Gianne Jnr. He is in charge of the new Gnome Food Delivery service. I've heard there are good tips to be made if you make and deliver gnome foods - though you may have to travel all over Gielinor to fulfill some of the other orders..."),
                    me("Sounds interesting...."), say(z, "Go and have a chat with my young Lufty Jnr. and he'll fill you in with details."), END);
        return steps(say(z, "Well your training is over " + name + ". Are you interested in some work?"), me("I may be..."),
                say(z, "I think you're almost ready to do some work for Aluft Gianne Jnr. He is in charge of a new family venture: Gnome Food Delivery. There are good tips to be made if you make and deliver gnome foods - though you may have to travel all over Gielinor to fulfill some of the other orders..."),
                say(z, "However, you'll need some basic gnome cooking training if you want to work for Lufty. Go and have a chat with his Dad, Aluft Gianne Snr. He'll tell you what you need to do."),
                me("Thanks for your help!"), END);
    }
}
