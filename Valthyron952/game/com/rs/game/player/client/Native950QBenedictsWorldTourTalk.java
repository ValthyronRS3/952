package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QBenedictsWorldTour.*;
import static com.rs.game.player.client.Native950QBenedictsWorldTourSites.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** Benedict Encumberyak - Transcript:Benedict's World Tour (miniquest). */
final class Native950QBenedictsWorldTourTalk {
    private final Native950QBenedictsWorldTour q;

    Native950QBenedictsWorldTourTalk(Native950QBenedictsWorldTour q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }

    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    void benedict(Player p, NPC n) {
        start(p, () -> script(p, n.getId()), near(p, n));
    }

    private List<Step> script(Player p, int id) {
        int s = q.stage(p);
        if (s >= COMPLETE) return post(id);
        if (s == STARTED) return mid(p, id);
        return offer(p, id);
    }

    private List<Step> offer(Player p, int id) {
        return steps(
                say(id, "Greetings Madam/Sir Player. My name is Benedict Encumberyak, and I am in search of a helpful adventurer. I have served my master since I was a mere pup. However, since I have grown old and wearisome, I have found myself in a bit of a pickle."),
                say(id, "I appear to have mislaid several of my master's possessions. I need to reclaim these before my master decides that I am a bother! What say you, Madam/Sir Player - will you help an old pack yak with this little favour?"),
                menu("Select an Option", labels(
                        "Yes, I'd be happy to help.",
                        "What's in this for me?",
                        "Who is your master?",
                        "No, I don't have time for this!"),
                        steps(me("Yes, I'd be happy to help."), act(() -> acceptHelp(p, id))),
                        steps(me("What's in this for me?"), act(() -> rewardPitch(p, id))),
                        steps(me("Who is your master?"),
                                say(id, "Well, Madam/Sir Player, I have served my master since I was a young pup, and we pack yaks live for a long time. That's all I can say..."),
                                act(() -> offer(p, id))),
                        steps(me("No, I don't have time for this!"),
                                say(id, "That is a shame, Madam/Sir Player. Please return to me if you do wish to help."), END)));
    }

    private List<Step> rewardPitch(Player p, int id) {
        return steps(
                say(id, "Well, Madam/Sir Player, my master has a tendency to find all manner of junk that he likes to keep around. He likes to make me carry around this junk, so I'd need to offload them onto you so I have space to take his missing possessions back."),
                say(id, "I hope you don't mind Madam/Sir Player, they're just these dusty old lamps. I'm sure they won't be missed!"),
                me("Useless dusty lamps, you say? I'd be happy to take those off of your hands!"),
                act(() -> offer(p, id)));
    }

    private List<Step> acceptHelp(Player p, int id) {
        return steps(accept(p, KEY, "Benedict's World Tour (miniquest)",
                steps(perform(() -> {
                            q.publishShows(p);
                            q.giveScrapbook(p);
                            q.refreshGuide(p);
                        }),
                        box("Benedict Encumberyak hands you his scrapbook."),
                        say(id, "Fabulous! I made a scrapbook of my sketches from my travels, I wonder if I dropped the items nearby. Please be thorough when searching the area!"),
                        END),
                steps(me("On second thought..."),
                        say(id, "That is a shame, Madam/Sir Player. Please return to me if you do wish to help."), END)));
    }

    private List<Step> mid(Player p, int id) {
        List<Step> out = new ArrayList<Step>();
        out.add(say(id, "Take a flick through my scrapbook to see where I went on my travels. I wonder if I dropped the items nearby."));
        List<String> labels = new ArrayList<String>();
        List<List<Step>> branches = new ArrayList<List<Step>>();
        if (!Native950QuestExchange.owns(p, SCRAPBOOK)) {
            labels.add("I've lost my scrapbook.");
            branches.add(steps(me("I've lost my scrapbook."),
                    perform(() -> q.giveScrapbook(p)),
                    box("Benedict Encumberyak hands you his scrapbook."),
                    say(id, "Do try to keep hold of it this time, Madam/Sir Player."), END));
        }
        labels.add("What's in this for me?");
        branches.add(steps(me("What's in this for me?"), act(() -> rewardPitchThenMid(p, id))));
        labels.add("Who is your master?");
        branches.add(steps(me("Who is your master?"),
                say(id, "Well, Madam/Sir Player, I have served my master since I was a young pup, and we pack yaks live for a long time. That's all I can say..."), END));
        labels.add("Good bye.");
        branches.add(steps(me("Good bye."), say(id, "See you soon, Madam/Sir Player."), END));
        @SuppressWarnings("unchecked") List<Step>[] array = branches.toArray(new List[0]);
        out.add(menu("Select an Option", labels.toArray(new String[0]), array));
        return out;
    }

    private List<Step> rewardPitchThenMid(Player p, int id) {
        return steps(
                say(id, "Well, Madam/Sir Player, my master has a tendency to find all manner of junk that he likes to keep around. He likes to make me carry around this junk, so I'd need to offload them onto you so I have space to take his missing possessions back."),
                say(id, "I hope you don't mind Madam/Sir Player, they're just these dusty old lamps. I'm sure they won't be missed!"),
                me("Useless dusty lamps, you say? I'd be happy to take those off of your hands!"),
                END);
    }

    private List<Step> post(int id) {
        return steps(
                say(id, "You've done it! Thank you Madam/Sir Player for finding my master's most valuable possessions! Let's keep this little mishap between us, hmm?"),
                END);
    }

    void found(Player p, int site) {
        start(p, () -> foundScript(p, site), () -> q.at(p, STARTED) || q.stage(p) >= COMPLETE);
    }

    private List<Step> foundScript(Player p, int site) {
        if (collected(q.questFlags(p), site)) {
            return steps(me("I've already found this one."), END);
        }
        int before = count(q.questFlags(p));
        int after = before + 1;
        int lamps = (after == 4 || after == 8 || after == 12 || after == 9 || after == 16) ? 1 : 0;
        if (lamps > 0 && p.getInventory().getFreeSlots() < lamps) {
            return steps(box("You need a free backpack space for Benedict's reward lamp before you can take this."), END);
        }
        List<Step> out = new ArrayList<Step>();
        out.add(say(BENEDICT, "Madam/Sir Player, you've found one of the missing possessions! Can you please look closer to see if there's any more nearby?"));
        out.add(box("You take a closer look around the area."));
        out.add(perform(() -> {
            if (!q.collect(p, site)) p.sendMessage("You can't take that right now.");
        }));
        if (after == 4)
            out.addAll(steps(say(BENEDICT, "Congratulations Madam/Sir Player, you've already found 4 of my master's possessions! I have a useless old lamp you can have in return - my master has plenty of these."),
                    box("Benedict Encumberyak hands you an old lamp.")));
        else if (after == 8)
            out.addAll(steps(say(BENEDICT, "Oh my, Madam/Sir Player, you've now found 8 of my master's possessions! I have another useless old lamp you can have in return - my master has too many of these."),
                    box("Benedict Encumberyak hands you an old lamp.")));
        else if (after == 9)
            out.addAll(steps(say(BENEDICT, "Oh Madam/Sir Player, you've found the first 9 items on the list! Please, take this lamp in exchange for your hard work."),
                    box("Benedict Encumberyak hands you an old lamp.")));
        else if (after == 12)
            out.addAll(steps(say(BENEDICT, "Madam/Sir Player, we're almost there, you've now found 12 of my master's possessions! I have more useless old lamps you can have in return - my master will never run of these."),
                    box("Benedict Encumberyak hands you an old lamp.")));
        else if (after == 16)
            out.addAll(steps(say(BENEDICT, "Oh Madam/Sir Player, you've done it! Please take more of these useless lamps!"),
                    box("Benedict Encumberyak hands you some old lamps."),
                    say(BENEDICT, "You've done it! Thank you Madam/Sir Player for finding my master's most valuable possessions! Let's keep this little mishap between us, hmm?"),
                    perform(() -> q.announceComplete(p))));
        else
            out.add(say(BENEDICT, "Thank you Madam/Sir Player, onto the next location!"));
        out.add(END);
        return out;
    }

    void readScrapbook(Player p) {
        start(p, () -> scrapbookScript(p), () -> backpack(p, SCRAPBOOK));
    }

    private List<Step> scrapbookScript(Player p) {
        int flags = q.stage(p) == 0 ? 0 : q.questFlags(p);
        StringBuilder sb = new StringBuilder("Benedict's scrapbook:");
        for (int i = 0; i < COUNT; i++) {
            sb.append(' ').append(NAMES[i]).append(collected(flags, i) ? " (found)." : " - " + PLACES[i] + ".");
        }
        return steps(box(sb.toString()), END);
    }

    void destroyScrapbook(Player p, int slot) {
        Item item = p.getInventory().getItem(slot);
        if (item == null || item.getId() != SCRAPBOOK) return;
        start(p, () -> steps(
                box("Destroy the scrapbook? You can reclaim it from Benedict while the tour is in progress."),
                menu("Select an Option", labels("Yes.", "No."),
                        steps(me("Yes."),
                                perform(() -> {
                                    if (Native950QuestExchange.ordinaryHeld(p, SCRAPBOOK, 1))
                                        Native950QuestExchange.exchange(p, new Item[]{new Item(SCRAPBOOK, 1)}, new Item[0],
                                                () -> q.word(p),
                                                () -> Native950QuestExchange.ordinaryHeld(p, SCRAPBOOK, 1),
                                                () -> { });
                                }), END),
                        steps(me("No."), END)),
                END), () -> true);
    }
}
