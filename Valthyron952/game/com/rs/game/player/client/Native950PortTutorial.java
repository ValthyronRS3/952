package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.Arrays;

/**
 * The player-owned port tutorial (BIG8 pass 2; RS3 wiki "Player-owned port#Tutorial" and "Transcript:Player-owned
 * port", fetched 28 Sep 2026). Pass 1 started every port in the tutorial's end state; a new port now plays it:
 * John Strum's offer, Duncan and the first voyage ("The Basics", 415), the bar upgrade with Surula, the featured
 * adventurer and "A Helping Hand" (417), the office upgrade, then "Tutorial complete!" and the Captain's Log.
 *
 * <p>The stage is varbit 17495 (0..63, 63 = done); the client's HUD script 7325 reveals the port buttons as it rises
 * (Voyages from 11, Shipyard 13, Upgrade Buildings 31, Crew Roster 38, Port Management and the Archipelago Map 63),
 * so the stages below are chosen to open each screen exactly when the transcript first asks for it:
 * <pre>
 *   0 offer (John)       5 accepted: talk to Duncan      11 briefed: send "The Basics" from the Voyages list
 *  12 sailing: back to Duncan    13 told Duncan: tell John     14 John: the ship is back - collect the results
 *  20 collected: John sends you to Surula      31 Surula: upgrade the bar (Build Mode)   32 bar built: Surula again
 *  33 go to John in the office  34 John and Duncan: speak to the adventurer   35 send "A Helping Hand"
 *  36 sailing: tell John        37 John: the ship is back - collect   38 collected: upgrade the office   39 built: John
 *  63 complete (Captain's Log, the daily voyages and crew begin)
 * </pre>
 * The tutorial voyages cannot fail and return when the story moves on ("This one will complete when you progress in
 * the tutorial"). The opening cutscene (mercenaries chasing the adventurer into the port) is not rendered; its lines
 * are spoken in the chatbox. "Restart tutorial" (the Partner, added 8 January 2024) replays the offer and the lessons
 * without resetting the port. Players without a level 90 port skill cannot start it (the transcript's refusal).
 */
public final class Native950PortTutorial {
    private Native950PortTutorial() { }

    public static final int DONE = 63;
    public static final int BASICS = 415, TERROR = 416, HELPING = 417;
    static final int PARTNER = Native950PortArea.PARTNER, NAVIGATOR = Native950PortArea.NAVIGATOR, BARMAID = Native950PortArea.BARMAID,
            MARKETEER = Native950PortArea.MARKETEER, TRADER = Native950PortArea.TRADER, UMI = Native950PortArea.UMI;

    public static boolean done(Native950PortState s) { return s.tutorial >= DONE; }
    /** The first adventurer the player's skills attract (the tutorial's featured adventurer). */
    static int featured(Player p) {
        for (int a = 1; a <= 12; a++) if (p.getSkills().getLevelForXp(Native950PortData.ADVENTURER_SKILL[a]) >= 90) return a;
        return 0;
    }
    static void stage(Player p, Native950PortState s, int stage) { s.tutorial = stage; Native950Port.save(p); Native950PortUi.refreshVars(p); }
    static Native950PortArea.Native950PortDialogue d(Player p) { return new Native950PortArea.Native950PortDialogue(p); }
    static void box(Player p, String text) { p.sendMessage("<col=ffff00>" + text + "</col>"); }

    // ------------------------------------------------------------------ entering

    /** First entry / every entry while the tutorial is unfinished. */
    static void entered(Player p, Native950PortState s) {
        if (done(s)) return;
        if (!Native950Port.meetsRequirement(p)) {
            p.sendMessage("Welcome to Player-Owned Ports. You currently don't have the level to open your own port. You must have level 90 or higher in at least ONE of these skills: Agility, Construction, Cooking, Divination, Dungeoneering, Fishing, Herblore, Hunter, Prayer, Runecrafting, Slayer or Thieving.");
            p.sendMessage("However, by helping Meg - a fledgling adventurer - with her expeditions each week, you can earn experience in those skills.");
            return;
        }
        if (s.tutorial == 0) p.sendMessage("John Strum, the old portmaster, wants a word with you.");
    }

    // ------------------------------------------------------------------ talking

    /** Claims staff conversations while the tutorial runs; true when handled. */
    static boolean talk(Player p, NPC npc, int option) {
        Native950PortState s = Native950Port.port(p);
        int id = npc.getId();
        String op = npc.getNative950MenuOption(option);
        if (id == PARTNER && "Restart tutorial".equalsIgnoreCase(op)) { replay(p); return true; }
        if (done(s)) return false;
        if (!Native950Port.meetsRequirement(p)) {
            if (id == PARTNER) { p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Hello there. I'm looking for a partner; someone to help me run this place.", "Erm. And I'm sorry to say you just don't have the skills I'm looking for."));
                p.sendMessage("You require at least level 90 in either Agility, Construction, Cooking, Divination, Dungeoneering, Fishing, Herblore, Hunter, Prayer, Runecrafting, Slayer or Thieving to start a port."); return true; }
            return busy(p, id);
        }
        int t = s.tutorial;
        switch (id) {
            case PARTNER: partner(p, s); return true;
            case NAVIGATOR:
                if ("Reclaim log".equalsIgnoreCase(op)) { p.sendMessage("You can claim a logbook once the tutorial is complete."); return true; }
                if (t == 5) { duncanBriefing(p, s); return true; }
                if (t == 12) { p.getDialogueManager().startDialogue(d(p).say(NAVIGATOR, "Ahem! Excellent. Well, that's the first ship sent.", "The ship will return in its own time. You should let John Strum know."));
                    box(p, "You can check on your ships' progress by clicking on the ship icon in the side panel. Find the Partner when you are ready to continue.");
                    stage(p, s, 13); return true; }
                if (t == 11) { p.getDialogueManager().startDialogue(d(p).say(NAVIGATOR, "Here are the details - ahem - portmaster. Open the voyages and send our ship.")); return true; }
                if (t == 13) { p.getDialogueManager().startDialogue(d(p).say(NAVIGATOR, "The ship will return in its own time. You should let John Strum know.")); return true; }
                return busy(p, id);
            case BARMAID:
                if (t == 20) { p.getDialogueManager().startDialogue(d(p).say(BARMAID, "Lovely to meet you, my salty little oyster. I'm Surula. She certainly needs a bit of love and attention. Well, how can I help?",
                        "Why, that's wonderful news! We should get on it at once!")); box(p, "Use the flashing Build Mode button to commence upgrading your bar."); stage(p, s, 31); return true; }
                if (t == 31) { p.getDialogueManager().startDialogue(d(p).say(BARMAID, "You're still wanting to upgrade the bar, right, my little limpet? Well, there's no time like the present.")); box(p, "Use the flashing Build Mode button to commence upgrading your bar."); return true; }
                if (t == 32) { p.getDialogueManager().startDialogue(d(p).say(BARMAID, "Wonderful, wonderful. The place looks far better.", "Go and tell John the good news. I think he's in the office, I heard him arguing with Duncan.")); stage(p, s, 33); return true; }
                if ("Gossip".equalsIgnoreCase(op)) { p.sendMessage("You can not do this during the tutorial."); return true; }
                return busy(p, id);
            default: return busy(p, id);
        }
    }
    /** The transcript's "less busy" lines of the staff during the tutorial. */
    static boolean busy(Player p, int id) {
        switch (id) {
            case NAVIGATOR: p.getDialogueManager().startDialogue(d(p).say(NAVIGATOR, "Ahem. We should talk when you're less busy.")); return true;
            case BARMAID: p.getDialogueManager().startDialogue(d(p).say(BARMAID, "Hello, love. We'll talk when you're less busy.")); return true;
            case MARKETEER: p.getDialogueManager().startDialogue(d(p).say(MARKETEER, "When you have less to do, we should talk business.")); return true;
            case TRADER: p.sendMessage("The Trader has no goods for sale at the moment. Check back once you have completed the Port tutorial."); return true;
            case UMI: p.getDialogueManager().startDialogue(d(p).say(UMI, "So you're the new Portmaster? I can tell you're busy, but maybe we should catch up later?")); return true;
            default: return false;
        }
    }

    static void partner(Player p, Native950PortState s) {
        int t = s.tutorial;
        if (t == 0) { offer(p, s); return; }
        if (t == 5) { p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Go and speak to Duncan, the navigator, in the office.")); return; }
        if (t == 13) {
            p.getDialogueManager().startDialogue(d(p).say(PARTNER, "You've sent off a ship? Already? Well, I am mightily impressed.", "Hang on - do my ears deceive me? It sounds like your ship has returned."));
            returnShip(p, s, BASICS);
            box(p, "You can check whether your ship has been successful or not by clicking on the flashing icon in the Ships sidebar on the right.");
            stage(p, s, 14); return;
        }
        if (t == 14) { p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Could you collect the resources from the ship, portmaster?")); return; }
        if (t == 15) {
            p.getDialogueManager().startDialogue(d(p).say(PARTNER, "That's quite the haul! I reckon we've got enough bamboo there to fix up the old bar.",
                    "Ah - you see, Duncan has his priorities all wrong. A port's only as good as its bar, right?", "Don't worry, I'll deal with Duncan. You go and talk to Surula - the barmaid - about fixing up the place."));
            stage(p, s, 20); return;
        }
        if (t == 20) { p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Go and speak to Surula - the barmaid - in the bar.")); return; }
        if (t == 33) {
            int a = featured(p);
            s.visitors[0] = a; s.visitors[1] = 0;
            p.getDialogueManager().startDialogue(d(p).say(NAVIGATOR, "We finally get some resources and you waste it on your watering hole! That should have gone on the office.")
                    .menu("Select an Option", Arrays.asList("Lighten up, Duncan. A nicer bar will attract better crew.", "He's right, John. We should have improved the office."),
                            Arrays.<Runnable>asList(() -> adventurerLesson(p), () -> adventurerLesson(p))));
            stage(p, s, 34); return;
        }
        if (t == 34 || t == 35) { p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Go and speak with that adventurer. They'll be in the bar.")); return; }
        if (t == 36) {
            p.getDialogueManager().startDialogue(d(p).say(PARTNER, "I reckon they'll show up most days. You two have much in common; similar skills for one thing. They won't be able to stay away.")
                    .say(NAVIGATOR, "Your ship has returned, portmaster."));
            box(p, "You can unlock more adventurers by having level 90+ in the following skills: Agility, Construction, Cooking, Divination, Dungeoneering, Fishing, Herblore, Hunter, Prayer, Runecrafting, Slayer or Thieving.");
            returnShip(p, s, HELPING);
            stage(p, s, 37); return;
        }
        if (t == 37) { p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Could you collect the resources from the ship, portmaster?")); return; }
        if (t == 38) { p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Why, that's a lot of bamboo and chimes. Enough to do up the office, I reckon.", "We should start work on upgrading the office, portmaster.")); box(p, "Upgrade the office by clicking on the Build Mode button."); return; }
        if (t == 39) { finish(p, s); return; }
        p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Keep at it, partner."));
    }
    static void offer(Player p, Native950PortState s) {
        p.getDialogueManager().startDialogue(d(p)
                .say(PARTNER, "Hello there. Welcome to my port, such that it is.", "I know it's not much to look at anymore but there was a time when this was a bustling hive of commerce.",
                        "We haven't seen any trade since the sea monsters started attacking.")
                .say(PARTNER, "Well you can certainly handle yourself, can't you? Name's Strum. John Strum.", "It's possible again to travel across the seas. That means the whole market's opened up.",
                        "I'm too old for all that. But you - well, you could do it. Would you help an old man out?")
                .menu("Partners?", Arrays.asList("Let's do this.", "Not now."), Arrays.<Runnable>asList(() -> accept(p), () ->
                        p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Well, I'm sad to hear it. Let me know if you change your mind.")))));
    }
    static void accept(Player p) {
        Native950PortState s = Native950Port.port(p);
        if (s.tutorial != 0) return;
        p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Excellent, excellent. Let's get down to business.",
                "Our port is falling apart. If we're going to raise the funds to restore it, we need to send ships eastwards, as quickly as possible.",
                "Go and talk to our navigator, Duncan, in the office. He's a little peculiar, but capable."));
        stage(p, s, 5);
    }
    static void duncanBriefing(Player p, Native950PortState s) {
        p.getDialogueManager().startDialogue(d(p).say(NAVIGATOR, "Ahem. I see. Well it's about time someone took this place in hand.",
                "We're in bad shape. We only have one ship that's seaworthy, and barely any crew. John kept on one captain - thank Guthix.",
                "There's an island, not far from here, called Tuai Leit. There's meant to be a ready supply of bamboo there.")
                .say(NAVIGATOR, "I propose we send out a ship with what crew we have, and collect as much bamboo as we can. Here are the details - ahem - portmaster."));
        s.standard[0] = BASICS; s.standard[1] = TERROR; s.standard[2] = 0; s.voyageRerolls = 0;
        box(p, "You can access the voyage interface at any time by clicking the voyage button in the menu at the top of your screen. Click the Voyage button now.");
        stage(p, s, 11);
    }
    static void adventurerLesson(Player p) {
        p.getDialogueManager().startDialogue(d(p).say(PARTNER, "Anyway, on to business. I was thinking about that adventurer who turned up at the port.",
                "We could use someone with their skills. Might open up new opportunities. Have a word. They're probably still in the bar."));
        box(p, "Adventurers will turn up to your port each day. Adventurers give access to Special Voyages with better rewards.");
    }
    /** The featured adventurer in the bar (stage 34): agrees to sail; "A Helping Hand" is offered. */
    static boolean adventurer(Player p, NPC npc) {
        Native950PortState s = Native950Port.port(p);
        if (done(s) || Native950PortVisitors.adventurerOf(npc.getId()) != s.visitors[0]) return false;
        if (s.tutorial < 34) { p.getDialogueManager().startDialogue(d(p).say(npc.getId(), "You look like someone with too many concerns - you should deal with those first!")); return true; }
        if (s.tutorial == 34) {
            p.getDialogueManager().startDialogue(d(p).say(npc.getId(), "If you ever need help, do not hesitate to ask.").say(npc.getId(), "A special voyage? I would be glad to."));
            s.standard[0] = HELPING;
            box(p, "Open the voyage tab to start a voyage.");
            stage(p, s, 35); return true;
        }
        p.getDialogueManager().startDialogue(d(p).say(npc.getId(), "We should talk later, Portmaster."));
        return true;
    }

    // ------------------------------------------------------------------ voyage / building hooks

    /** A tutorial voyage sails: it cannot fail and does not come back until the story moves on. */
    static void sailed(Player p, Native950PortState s, Native950PortState.Ship sh, int voyage) {
        if (voyage != BASICS && voyage != HELPING) return;
        sh.chance = new int[]{100, 100, 100};
        sh.returns = Long.MAX_VALUE / 4;
        box(p, voyage == BASICS ? "A voyage generally lasts a certain number of real world hours or minutes. This one will complete when you progress in the tutorial."
                : "The Partner will want to know that the adventurer voyage is under way.");
        if (voyage == BASICS && s.tutorial == 11) { box(p, "Return to the Navigator and let him know the ship is under way."); stage(p, s, 12); }
        if (voyage == HELPING && s.tutorial == 35) stage(p, s, 36);
    }
    static void returnShip(Player p, Native950PortState s, int voyage) {
        for (Native950PortState.Ship sh : s.ships) if (sh.voyage == voyage) { sh.returns = Native950Port.now(); sh.returned = true; }
        Native950Port.save(p);
    }
    /** A tutorial voyage's results were collected. */
    static void collected(Player p, Native950PortState s, int voyage) {
        if (voyage == BASICS && s.tutorial == 14) { box(p, "Voyage successful! You've gained a quantity of bamboo and of Wushanko currency ('chimes'). You should go and tell The Partner the good news."); stage(p, s, 15); }
        if (voyage == HELPING && s.tutorial == 37) { box(p, "Voyage successful! You now have enough bamboo and chimes to upgrade the office. Click on the flashing Build icon when you're ready to continue."); stage(p, s, 38); }
    }
    /** Only the lesson's building can be built during the tutorial. */
    static String buildRefusal(Native950PortState s, int building) {
        if (done(s)) return null;
        if (s.tutorial == 31 && building == Native950PortState.B_BAR) return null;
        if (s.tutorial == 38 && building == Native950PortState.B_OFFICE) return null;
        return "You don't need building mode at this stage in the tutorial.";
    }
    static void built(Player p, Native950PortState s, int building) {
        if (s.tutorial == 31 && building == Native950PortState.B_BAR) stage(p, s, 32);
        if (s.tutorial == 38 && building == Native950PortState.B_OFFICE) {
            p.getDialogueManager().startDialogue(d(p).say(NAVIGATOR, "Excellent, portmaster. With the upgraded office, we can now run two ships at once.")
                    .say(PARTNER, "Looks like we'll be needing new crew; maybe even another captain."));
            stage(p, s, 39);
        }
    }
    static void finish(Player p, Native950PortState s) {
        box(p, "Tutorial complete! From this point the Navigator will find 15 voyage prospects and 15 recruitable crew for you daily.");
        p.getDialogueManager().startDialogue(d(p).say(PARTNER, "You take the helm from here, partner. Good luck! Any questions, we'll be happy to help.").say(NAVIGATOR, "I'm at your disposal."));
        int a = featured(p);
        if (a > 0 && (s.metAdventurers & 1 << a) == 0) { s.metAdventurers |= 1 << a; s.story[a] = Math.max(1, s.story[a]); }
        s.standard[0] = s.standard[1] = s.standard[2] = 0;
        s.lastResetDay = -2; // the next access runs a full daily reset: 15 voyages and 15 crew rerolls fill the slots
        stage(p, s, DONE);
        Native950Port.reset(p);
        if (p.getInventory().hasFreeSlots()) { p.getInventory().addItem(new Item(Native950PortLog.LOG_ITEM, 1)); p.sendMessage("You receive a Captain's Log."); }
        else p.sendMessage("Duncan has a Captain's Log for you; talk to him when you have a free backpack slot.");
        Native950PortUi.refresh(p);
    }
    /** "Restart tutorial": the offer and the lessons again, without resetting the port. */
    static void replay(Player p) {
        p.getDialogueManager().startDialogue(d(p)
                .say(PARTNER, "Our port's only as good as its ships. Send them east from the voyage list; every voyage takes us further into the Wushanko Isles.")
                .say(NAVIGATOR, "Crew and captains are hired in the crew roster and put aboard in the shipyard, where the ship parts are fitted too.")
                .say(BARMAID, "And spend those resources on the port itself, love - build mode. A better bar brings better captains."));
    }

    /** Test seam: the tutorial's end state (the free ship and crew, refitted bar and office) as pass 1 started ports. */
    static void completeForTests(Native950PortState s) {
        s.buildings[Native950PortState.B_BAR] = Math.max(1, s.buildings[Native950PortState.B_BAR]);
        s.buildings[Native950PortState.B_OFFICE] = Math.max(1, s.buildings[Native950PortState.B_OFFICE]);
        s.tutorial = DONE;
    }
}
