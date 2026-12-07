package com.rs.game.player.client;

import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.client.Native950QuestScript.Step;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QOnePiercingNote.*;
import static com.rs.game.player.client.Native950QuestScript.*;

/** One Piercing Note - abbey dialogues (wiki Quick guide option paths). */
final class Native950QOnePiercingNoteTalk {
    private final Native950QOnePiercingNote q;

    Native950QOnePiercingNoteTalk(Native950QOnePiercingNote q) { this.q = q; }

    private static void start(Player p, java.util.function.Supplier<List<Step>> script, BooleanSupplier guard) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, guard));
    }
    private static BooleanSupplier near(Player p, NPC n) { return () -> Native950QuestReach.nearNpc(p, n); }

    // ================================================================= Catherina
    void catherina(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == 0) start(p, () -> catherinaStart(p), guard);
        else if (s >= STARTED && s < QUESTIONED) start(p, () -> catherinaClues(p), guard);
        else if (s == REPORTED2) start(p, () -> catherinaEscort(p), guard);
        else if (s >= COMPLETE) start(p, () -> steps(say(CATHERINA, "The abbey is quieter now... thank you."), END), guard);
        else start(p, () -> steps(say(CATHERINA, "Saradomin watch over Sister Anna."), END), guard);
    }

    private List<Step> catherinaStart(Player p) {
        return steps(say(CATHERINA, "Oh! An adventurer - Abbess Benita asked me to wait for someone like you."),
                say(CATHERINA, "Please go to her office, north of the fountain. She wouldn't say why."),
                menu("Select an Option", labels("I'll see her.", "Not right now."),
                        steps(me("I'll see her."),
                                accept(p, KEY, "One Piercing Note",
                                        steps(say(CATHERINA, "Thank you! Her office is the second room north."), END),
                                        steps(me("On second thought..."), say(CATHERINA, "I'll keep waiting."), END))),
                        steps(me("Not right now."), say(CATHERINA, "I'll keep waiting."), END)),
                END);
    }

    private List<Step> catherinaClues(Player p) {
        return steps(say(CATHERINA, "Questions? Of course."),
                me("Where were you between Vespers and Compline yesterday?"),
                say(CATHERINA, "In the chapel, rehearsing. I'd like that you believe me."),
                me("What did you think of Sister Anna?"),
                say(CATHERINA, "Strict, but kind. There was another applicant she mentored."),
                perform(() -> {
                    q.addFlag(p, Q_CATHERINA);
                    p.sendMessage("<col=ff0000>You gather clues from Sister Catherina.</col>");
                }), END);
    }

    private List<Step> catherinaEscort(Player p) {
        return steps(say(CATHERINA, "The music outside is wonderful! Dance with us?"),
                menu("Select an Option", labels("I'd love to.", "I'd rather not.", "Abbess Benita wants you inside."),
                        steps(me("I'd love to."), say(CATHERINA, "One song, then!"), act(() -> escortAsk(p))),
                        steps(me("I'd rather not."), say(CATHERINA, "Suit yourself."), act(() -> escortAsk(p))),
                        steps(me("Abbess Benita wants you inside."), act(() -> escortAsk(p)))),
                END);
    }
    private List<Step> escortAsk(Player p) {
        return steps(menu("Select an Option", labels("Please come back inside.", "Stay and enjoy the music."),
                steps(me("Please come back inside."),
                        perform(() -> {
                            if (!q.at(p, REPORTED2)) return;
                            p.sendMessage("As you pass the gate, the portcullis slams shut - trapping Catherina outside!");
                            p.sendMessage("The Ripper drops from the walls. Valerio is too late...");
                            q.advance(p, REPORTED2, CATHERINA_DEAD);
                        }),
                        say(CATHERINA, "..."), END),
                steps(me("Stay and enjoy the music."), say(CATHERINA, "Just a little longer!"), END)));
    }

    // ================================================================= Benita
    void benita(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s == STARTED || s == SCENE1) start(p, () -> benitaBrief(p), guard);
        else if (s == QUESTIONED) start(p, () -> benitaReport1(p), guard);
        else if (s == REPORTED1 || s == SCENE2) start(p, () -> benitaElena(p), guard);
        else if (s == CATHERINA_DEAD) start(p, () -> benitaTrap(p), guard);
        else if (s == TOWER) start(p, () -> benitaFinale(p), guard);
        else if (s >= COMPLETE) start(p, () -> benitaPost(p), guard);
        else start(p, () -> steps(say(BENITA, "Saradomin guide your steps."), END), guard);
    }

    private List<Step> benitaBrief(Player p) {
        return steps(say(BENITA, "Thank Saradomin you came. Sister Anna is dead - murdered. I have told no one else."),
                say(BENITA, "Take this notebook and the key to her cell. Inspect the cell, the applicants' dorm, and her body in the infirmary. Question everyone - carefully."),
                perform(() -> {
                    if (!Native950QuestExchange.owns(p, NOTEBOOK) && p.getInventory().hasFreeSlots())
                        p.getInventory().addItem(new Item(NOTEBOOK, 1));
                    if (!Native950QuestExchange.owns(p, KEY_ANNA) && p.getInventory().hasFreeSlots())
                        p.getInventory().addItem(new Item(KEY_ANNA, 1));
                }),
                say(BENITA, "Return when your investigation is complete."), END);
    }

    private List<Step> benitaReport1(Player p) {
        return steps(say(BENITA, "Have you finished investigating?"),
                me("I've finished investigating for now."),
                say(BENITA, "Who do you suspect?"),
                menu("Select an Option", labels("Valerio", "Sister Elena", "Sister Cecilia", "I don't know."),
                        steps(perform(() -> accuse1(p)), END),
                        steps(perform(() -> accuse1(p)), END),
                        steps(perform(() -> accuse1(p)), END),
                        steps(perform(() -> accuse1(p)), END)),
                END);
    }
    private void accuse1(Player p) {
        if (!q.at(p, QUESTIONED)) return;
        p.sendMessage("A scream echoes from the cellar!");
        q.advance(p, QUESTIONED, REPORTED1);
        p.sendMessage("Sister Elena has been murdered. Investigate the cellar.");
    }

    private List<Step> benitaElena(Player p) {
        if (q.at(p, REPORTED1) && (q.questFlags(p) & SCENE2_ALL) != SCENE2_ALL) {
            return steps(say(BENITA, "The cellar... Elena. Take this key to her cell. Find every clue."),
                    perform(() -> {
                        if (!Native950QuestExchange.owns(p, KEY_ELENA) && p.getInventory().hasFreeSlots())
                            p.getInventory().addItem(new Item(KEY_ELENA, 1));
                    }), END);
        }
        return steps(say(BENITA, "You've found the clues. Who killed Sister Elena?"),
                menu("Select an Option", labels("The Ripper", "Valerio", "I don't know."),
                        steps(perform(() -> accuse2(p)), END),
                        steps(perform(() -> accuse2(p)), END),
                        steps(perform(() -> accuse2(p)), END)),
                END);
    }
    private void accuse2(Player p) {
        if (!q.at(p, SCENE2) && !(q.at(p, REPORTED1) && (q.questFlags(p) & SCENE2_ALL) == SCENE2_ALL)) return;
        if (q.at(p, REPORTED1)) q.set(p, SCENE2, q.questFlags(p));
        if (q.at(p, SCENE2)) {
            q.advance(p, SCENE2, REPORTED2);
            p.sendMessage("Benita: Bring Sister Catherina back inside - now.");
        }
    }

    private List<Step> benitaTrap(Player p) {
        return steps(say(BENITA, "Catherina... another sister lost. Who is doing this?"),
                menu("Select an Option", labels("I don't know who did it.", "We should lay a trap.", "(More...)"),
                        steps(me("I don't know who did it."), act(() -> benitaTrap2(p))),
                        steps(me("We should lay a trap."), act(() -> benitaTrap2(p))),
                        steps(me("(More...)"), act(() -> benitaTrap2(p)))),
                END);
    }
    private List<Step> benitaTrap2(Player p) {
        return steps(say(BENITA, "A trap? How?"),
                menu("Select an Option", labels("A new victim.", "They were all associated with Valerio."),
                        steps(me("A new victim."),
                                say(BENITA, "Bait... yes. The killer targets those linked to the troubadour."),
                                me("They were all associated with Valerio."),
                                say(BENITA, "Use a cabbage and robes in the cellar. Hide in the cabinet."),
                                perform(() -> {
                                    /* stay at CATHERINA_DEAD until trap HIDING advances */
                                }), END),
                        steps(me("They were all associated with Valerio."),
                                say(BENITA, "Use a cabbage and robes in the cellar. Hide in the cabinet."), END)),
                END);
    }

    private List<Step> benitaFinale(Player p) {
        if ((q.questFlags(p) & CLOCK_FINALE) == 0 || (q.questFlags(p) & DEBORA_LEFT) == 0) {
            return steps(say(BENITA, "The tower - hurry!"), END);
        }
        return steps(say(BENITA, "It's over. Who was the killer?"),
                menu("Select an Option", labels("Sister Anna, possessed.", "A ripper demon."),
                        steps(perform(() -> finish(p)), END),
                        steps(perform(() -> finish(p)), END)),
                END);
    }
    private void finish(Player p) {
        if (!q.at(p, TOWER)) return;
        p.sendMessage("You unlock the Troubadour Dance emote and the Devotion, Sacrifice, and Transfigure abilities.");
        Native950QuestRewards.complete(p, q, TOWER, q.questFlags(p), REWARD, () -> q.at(p, TOWER));
    }

    private List<Step> benitaPost(Player p) {
        if (Native950QuestRewards.owed(p, q)) {
            return steps(say(BENITA, "Your reward still waits."),
                    perform(() -> Native950QuestRewards.claim(p, q, REWARD, () -> true)), END);
        }
        return steps(say(BENITA, "The abbey will remember your help."), END);
    }

    // ================================================================= Suspects
    void elena(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (q.stage(p) >= REPORTED1) {
            start(p, () -> steps(say(ELENA, "..."), END), guard);
            return;
        }
        start(p, () -> steps(
                me("Where were you between Vespers and Compline yesterday?"),
                say(ELENA, "In the kitchen. I can't tell you more."),
                me("What did you think of Sister Anna?"),
                say(ELENA, "She judged me for dancing. Hypocrite."),
                perform(() -> {
                    q.addFlag(p, Q_ELENA);
                    p.sendMessage("<col=ff0000>You gather clues from Sister Elena.</col>");
                }), END), guard);
    }

    void cecilia(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s >= REPORTED1 && s < SCENE2) {
            start(p, () -> steps(
                    say(CECILIA, "I saw it - a ripper demon in the cellar!"),
                    perform(() -> {
                        q.addFlag(p, CECILIA2);
                        p.sendMessage("<col=ff0000>You gather a clue from Sister Cecilia.</col>");
                    }), END), guard);
            return;
        }
        if (s >= COMPLETE) {
            start(p, () -> steps(
                    say(CECILIA, "Should I leave the order?"),
                    menu("Select an Option", labels("Stay.", "Leave if you must."),
                            steps(perform(() -> { q.addFlag(p, CECILIA_STAY); p.sendMessage("Cecilia will stay."); }), END),
                            steps(perform(() -> p.sendMessage("Cecilia will think on leaving.")), END)),
                    END), guard);
            return;
        }
        start(p, () -> steps(
                me("What are you rehearsing?"),
                say(CECILIA, "A hymn for Sister Anna..."),
                me("Where were you between Vespers and Compline yesterday?"),
                say(CECILIA, "Here, with the choir."),
                perform(() -> {
                    q.addFlag(p, Q_CECILIA);
                    p.sendMessage("<col=ff0000>You gather clues from Sister Cecilia.</col>");
                }), END), guard);
    }

    void debora(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int id = n.getId();
        if (id == FEET && (q.questFlags(p) & CLOCK_DEBORA) == 0) {
            start(p, () -> steps(
                    say(FEET, "Catherina? Is that you? The clock's wrong - set it to twelve!"),
                    me("I'll fix the clock."), END), guard);
            return;
        }
        if (q.at(p, TOWER)) {
            start(p, () -> steps(
                    say(DEBORA, "She's mad! Talk about the bell - make it ring!"),
                    menu("Select an Option", labels("The bell will silence her.", "Stay calm."),
                            steps(perform(() -> {
                                if ((q.questFlags(p) & CLOCK_FINALE) == 0) {
                                    p.sendMessage("Set the clock to 12 first.");
                                    return;
                                }
                                q.addFlag(p, DEBORA_LEFT);
                                p.sendMessage("Debora tears away the claws and flees downstairs.");
                            }), END),
                            steps(say(DEBORA, "Hurry with the clock!"), END)),
                    END), guard);
            return;
        }
        if ((q.questFlags(p) & CLOCK_DEBORA) == 0) {
            start(p, () -> steps(say(DEBORA, "Set the clock to twelve if you want to talk."), END), guard);
            return;
        }
        start(p, () -> steps(
                me("Where were you between Vespers and Compline yesterday?"),
                say(DEBORA, "Under the clock, as usual. Tell me about the troubadour outside sometime."),
                me("What did you think of Sister Anna?"),
                say(DEBORA, "Devout. Too devout, perhaps."),
                perform(() -> {
                    q.addFlag(p, Q_DEBORA);
                    p.sendMessage("<col=ff0000>You gather clues from Sister Debora.</col>");
                }), END), guard);
    }

    void valerio(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        int s = q.stage(p);
        if (s >= REPORTED1 && Native950QuestExchange.owns(p, LETTERS_ITEM) && (q.questFlags(p) & LETTERS) != 0
                && (q.questFlags(p) & VALERIO2) == 0) {
            start(p, () -> steps(
                    me("Were you having an affair with Sister Elena?"),
                    say(VALERIO_OUT, "I... yes. Wait - Sister Elena is dead?"),
                    me("Sister Elena is dead."),
                    say(VALERIO_OUT, "No..."),
                    perform(() -> {
                        q.addFlag(p, VALERIO2);
                        p.sendMessage("<col=ff0000>You gather a clue from Valerio.</col>");
                    }), END), guard);
            return;
        }
        start(p, () -> steps(
                me("What were you singing about?"),
                say(VALERIO_OUT, "Sister Anna, among other things."),
                me("Where were you between Vespers and Compline yesterday?"),
                say(VALERIO_OUT, "Here, with my troupe. I can't tell you more - privacy of the road."),
                perform(() -> {
                    q.addFlag(p, Q_VALERIO);
                    p.sendMessage("<col=ff0000>You gather clues from Valerio.</col>");
                }), END), guard);
    }

    void knockKiller(Player p, NPC n) {
        p.sendMessage("You try to knock out The Killer - they break free and flee toward the clock tower!");
        Native950QuestKills.retire(p, q, 0);
        if (q.at(p, TRAP_SET)) {
            q.advance(p, TRAP_SET, TOWER);
            p.setNextWorldTile(TOWER_TOP);
        }
    }

    void anna(Player p, NPC n) {
        BooleanSupplier guard = near(p, n);
        if (!q.at(p, TOWER)) {
            start(p, () -> steps(say(ANNA, "..."), END), guard);
            return;
        }
        if ((q.questFlags(p) & DEBORA_LEFT) == 0) {
            start(p, () -> steps(say(ANNA, "Stay back! Debora dies if you move!"), END), guard);
            return;
        }
        start(p, () -> steps(
                say(ANNA, "I am the Spirit of Saint Elspeth! Secular music must die!"),
                menu("Select an Option", labels("You're Sister Anna.", "Jump.", "It's over."),
                        steps(perform(() -> annaFalls(p)), END),
                        steps(perform(() -> annaFalls(p)), END),
                        steps(perform(() -> annaFalls(p)), END)),
                END), guard);
    }
    private void annaFalls(Player p) {
        p.sendMessage("Sister Anna falls from the tower...");
        p.sendMessage("You are taken to Abbess Benita's office.");
        p.setNextWorldTile(BENITA_TILE);
        // stay on TOWER until Benita finale completes the quest
        p.sendMessage("Speak to Abbess Benita.");
    }
}
