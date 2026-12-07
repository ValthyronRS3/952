package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.client.Native950PofDialogue.Page;

import java.util.ArrayList;
import java.util.List;

/**
 * [[Player-owned farm tutorial]]: Granny (Farming 17, Construction 20) sends the player for Jack the yak, Jack is sold to
 * Prezleek for 500 beans, the player buys the tutorial pen deed/kit and two rabbits at the Farmers' Market, builds the small
 * pen and puts the rabbits in it; one bunny falls ill with flu and is cured (examine, then the flu treatment); Granny hands
 * over five fruity mush (1 June 2020 update) for the trough; once the rabbits are adults they are brought to Granny and put
 * in the breeding pen, and the farm opens (buyers appear). Pass 2 scripts the cure, feed and breeding steps pass 1 only
 * described; Myfi's arrival is dialogue.
 */
public final class Native950PofTutorial {
    private Native950PofTutorial() { }

    public static final int NONE = 0, FETCH_JACK = 1, HAVE_JACK = 2, SELL_JACK = 3, SOLD_JACK = 4, BUILD_PEN = 5, CURE = 6, FEED = 7, GROW = 8,
            BREED = 9, DONE = 10;
    static final int FRUITY_MUSH = 43933;

    static boolean jackVisible(Native950PofState s) { return s.tutorial == FETCH_JACK; }
    static boolean prezleekVisible(Native950PofState s) { return s.tutorial == SELL_JACK; }

    /** Granny's Talk to while the tutorial runs; null once it is done. */
    static List<Page> granny(Player p, Native950PofState s) {
        int g = Native950PofData.GRANNY;
        List<Page> out = new ArrayList<>();
        switch (s.tutorial) {
            case NONE:
                if (p.getSkills().getLevelForXp(Skills.FARMING) < 17 || p.getSkills().getLevel(Skills.CONSTRUCTION) < 20) {
                    out.add(Native950PofDialogue.npcPage(g, "Hello dear. Come back when you have level 17 Farming and level 20 Construction, and I'll show you how to run a farm."));
                    return out;
                }
                out.add(Native950PofDialogue.npcPage(g, "Oh hello dear! This old farm has seen better days. I could use a farm hand - somebody to raise livestock with me."));
                out.add(Native950PofDialogue.playerPage("I'd be happy to help."));
                out.add(Native950PofDialogue.npcPage(g, "Wonderful. First things first: Jack the yak has wandered off again, over by the money tree patch east of the house. Could you pick him up and bring him to me?"));
                s.tutorial = FETCH_JACK; return out;
            case FETCH_JACK:
                out.add(Native950PofDialogue.npcPage(g, "Jack is over by the money tree patch, east of the house. Pick him up and bring him to me.")); return out;
            case HAVE_JACK:
                if (!p.getInventory().containsItem(Native950PofData.JACK_ITEM, 1)) { s.tutorial = FETCH_JACK; out.add(Native950PofDialogue.npcPage(g, "You seem to have lost Jack! He'll be back by the money tree patch.")); return out; }
                out.add(Native950PofDialogue.npcPage(g, "Jack! Oh, I'll miss the old boy. Prezleek has wanted him for years - take him over by the well and sell him. We'll need the beans."));
                s.tutorial = SELL_JACK; return out;
            case SELL_JACK:
                out.add(Native950PofDialogue.npcPage(g, "Prezleek is waiting by the well for Jack.")); return out;
            case SOLD_JACK:
                out.add(Native950PofDialogue.npcPage(g, "Beans! That's the currency of the farming world, dear. Keep them safe in your currency pouch."));
                out.add(Native950PofDialogue.npcPage(g, "Now, visit my Farmers' Market: buy the small pen deed with its materials, and a doe and a buck rabbit. Check the rabbits, build the small pen and put them in it."));
                s.tutorial = BUILD_PEN; return out;
            case BUILD_PEN: {
                int pen = rabbitPen(s);
                if (pen < 0) {
                    out.add(Native950PofDialogue.npcPage(g, "Buy the small pen deed and two rabbits from my Farmers' Market, check the rabbits, build the small pen and put them in it."));
                    return out;
                }
                // "Once the bunnies are in the pen, one of them will get diseased and will need curing."
                s.pens[pen].animals.get(0).disease = Native950PofDisease.DISEASES.indexOf("Flu") + 1;
                out.add(Native950PofDialogue.npcPage(g, "Lovely! Oh... but one of the bunnies looks poorly. Animals sometimes fall ill, and they won't give you as much experience until they're better."));
                out.add(Native950PofDialogue.npcPage(g, "Check the poorly bunny and examine it: look at its head, its eyes, its legs and feet and its stomach. Then administer the treatment for what it has."));
                s.tutorial = CURE; return out;
            }
            case CURE: {
                int pen = rabbitPen(s);
                if (pen >= 0) for (Native950PofState.Animal a : s.pens[pen].animals) if (a.disease > 0) {
                    out.add(Native950PofDialogue.npcPage(g, "That bunny is still poorly, dear. Check it, examine its head, eyes, legs and feet and stomach, then pick the right treatment.")); return out;
                }
                if (!Native950Skilling.giveItems(p, new Item[]{new Item(FRUITY_MUSH + 1, 5)})) {
                    out.add(Native950PofDialogue.npcPage(g, "I've some food for those bunnies - make a little room in your backpack.")); return out;
                }
                out.add(Native950PofDialogue.npcPage(g, "Well done! Here's some fruity mush for the rabbits - put it in their trough. Animals eat one piece of food an hour, and hungry animals get unhappy and ill."));
                s.tutorial = FEED; return out;
            }
            case FEED: {
                int pen = rabbitPen(s);
                if (pen < 0 || s.pens[pen].food == 0) {
                    out.add(Native950PofDialogue.npcPage(g, "Fill the rabbits' trough with the fruity mush, dear, then come back to me.")); return out;
                }
                out.add(Native950PofDialogue.npcPage(g, "Perfect. Now we wait for the bunnies to grow up. Check them each time they grow for experience and produce - or skip it, if you like."));
                out.add(Native950PofDialogue.npcPage(g, "Once they're adults, take them out of the pen and bring them to me."));
                s.tutorial = GROW; return out;
            }
            case GROW: {
                int carried = 0, grown = 0;
                for (int slot = 0; slot < 28; slot++) {
                    Native950PofState.Animal a = Native950PofItems.animal(p.getInventory().getItem(slot));
                    if (a != null && a.breed == Native950PofData.BREED_TUTORIAL_RABBIT) { carried++; if (a.mature()) grown++; }
                }
                if (grown >= 2) {
                    out.add(Native950PofDialogue.npcPage(g, "My, haven't they grown! Adults can have babies. Put them both in the breeding pen at the north-east of the farm and let nature take its course."));
                    s.tutorial = BREED; return out;
                }
                out.add(Native950PofDialogue.npcPage(g, carried > 0 ? "Those bunnies need to be adults before they can breed, dear." : "Once the bunnies are adults, take them out of their pen and bring them to me."));
                return out;
            }
            case BREED: {
                int rabbits = 0;
                for (Native950PofState.Animal a : s.pens[Native950PofData.BREEDING_PEN].animals) if (a.speciesDef().id == Native950PofData.RABBIT) rabbits++;
                if (rabbits < 2) { out.add(Native950PofDialogue.npcPage(g, "Put both adult rabbits in the breeding pen, dear.")); return out; }
                out.add(Native950PofDialogue.npcPage(g, "That's the way. Babies will come along in time; if the pen fills up, move them to a pen of their own or sell them."));
                out.add(Native950PofDialogue.npcPage(g, "There are all sorts of animals to raise - chickens, chinchompas, sheep, spiders, zygomites, cows, yaks and even dragons. Buyers come by the farm for them, and you can advertise for the animals you want to sell."));
                out.add(Native950PofDialogue.npcPage(g, "Oh, and here's Myfi, come to see how you're getting on. That's everything, dear - the farm is yours to run!"));
                s.tutorial = DONE; return out;
            }
            default: return null;
        }
    }

    /** The Manor small pen holding the tutorial rabbits, or -1. */
    static int rabbitPen(Native950PofState s) {
        for (int pen = 0; pen < 2; pen++) if (s.built(pen) && s.species(pen) == Native950PofData.RABBIT) return pen;
        return -1;
    }

    static void pickUpJack(Player p, Native950PofState s) {
        if (s.tutorial != FETCH_JACK) return;
        if (!Native950Skilling.giveItems(p, new Item[]{new Item(Native950PofData.JACK_ITEM, 1)})) { p.sendMessage("You need a free backpack space to pick up Jack."); return; }
        s.tutorial = HAVE_JACK;
        p.sendMessage("You pick up Jack the yak.");
    }

    static List<Page> prezleek(Player p, Native950PofState s) {
        List<Page> out = new ArrayList<>();
        int npc = 25847;
        if (s.tutorial != SELL_JACK || !p.getInventory().containsItem(Native950PofData.JACK_ITEM, 1)) {
            out.add(Native950PofDialogue.npcPage(npc, "Jack! Bring me Jack the yak and I'll pay you handsomely.")); return out;
        }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(Native950PofData.JACK_ITEM, 1)}, new Item[]{new Item(Native950PofData.BEANS, 500)})) {
            out.add(Native950PofDialogue.npcPage(npc, "You'll need room for the beans.")); return out;
        }
        s.tutorial = SOLD_JACK;
        out.add(Native950PofDialogue.npcPage(npc, "At last, Jack is mine! Here are 500 beans, as promised."));
        return out;
    }
}
