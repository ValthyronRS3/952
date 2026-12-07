package com.rs.game.player.client;

import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

/**
 * BOSSAUTH solak: "Talk to" the freed Solak (or Merethiel) after the battle, as Transcript:Solak, Guardian of the Grove
 * (revid 36800224) "After the battle" gives it: WHAT WOULD YOU LIKE TO SAY? - Claim loot. / Solak? / Why do you have a
 * hole in your chest?. The transcript gives no chathead emotes; every line uses the neutral talk emote other native
 * dialogues use (9827).
 */
final class Native950BSolakDialogue {
    static final int SOLAK = 25511, MERETHIEL = 25510, EMOTE = 9827;
    static final String TITLE = "WHAT WOULD YOU LIKE TO SAY?", CLAIM = "Claim loot.", SOLAK_Q = "Solak?", HOLE = "Why do you have a hole in your chest?";

    /** One line: 'P' player, 'S' Solak, 'M' Merethiel. */
    static final String[][] SOLAK_TALK = {
        {"P", "Solak? Is that you? Are you free from Erethdor's influence?"},
        {"S", "Yes... I am finally myself again, albeit frailer than I used to be."},
        {"M", "Oh Solak, what a relief!"},
        {"M", "It fills me with joy to see you freed from my brother's corruption and hold. It is unforgivable what he did to you and the grove."},
        {"M", "Please, let me pledge my fealty to you and help you restore the grove while you heal."},
        {"S", "Ah, Merethiel, what happened here was not your wrongdoing, the crimes of your blood are not your own."},
        {"M", "I beg of you, let me help. My magic will help you and the grove heal once again."}};
    static final String[][] AGREE = {
        {"P", "I agree. You should let her help. Think about the grove!"},
        {"S", "The grove needs to be restored. I agree that together, we could achieve more in a shorter time."}};
    static final String[][] DISAGREE = {
        {"P", "You're a strong independent tree, you don't need her!"},
        {"M", "How dare you speak to the ancient Guardian of the Grove like that?"},
        {"M", "He might not 'need' me - but together we can help restore the grove faster."}};
    static final String[][] CLOSE = {
        {"M", "It would fill me with pride to help you, ancient one. I'm not driven by guilt for my brother's misdeeds, but I need a purpose. I am here already, so let me help, if you will?"},
        {"S", "So be it, young elf. I thank you for freeing me."},
        {"M", "And you and your valiant friends, human."}};
    static final String[][] HOLE_TALK = {
        {"P", "Why do you have a hole in your chest?"},
        {"S", "When Erethdor came for the heart, he took me by surprise. He had quickly conjured a dark magic, a powerful blight that quickly burnt through my bark revealing the grove's greatest treasure."},
        {"S", "The grove contains a great many treasures, but it's greatest is the heart of the tree. A long long time ago, walkers much larger than I would roam the lands. Huge hulking beings. They were very few, so the stories say..."},
        {"S", "When these creatures got old they'd lay down across valleys to die. Upon their death their bodies would become one with the land. They sprouted forests so vast even I would have trouble traversing. It was one of these very far away groves I went to hide the heart in."},
        {"S", "Rarely one of these groves will spawn trees like this one, its roots dig so deep they almost pierce the elder halls themselves, being this close to the planets core they soaked the anima for thousands of years."},
        {"S", "Eventually this tree will be so fed it will in a sense come to life, develop thoughts and can be communed with. With complete power over the land around them they shaped and carved it, the magic of this land led to an all manner of creatures being attracted whilst also spawning its own from the magical bark."},
        {"S", "Like the wisps you find floating around and the fairies... Though I believe they're simply fond of the mushrooms the land produces. Quaint little things."}};

    private Native950BSolakDialogue() { }

    static void talk(final Player p, final Runnable claim) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            String[][] lines; int index; int after; // after: 0 back to the menu, 1 the agree/disagree choice, 2 end
            public void start() { menu(); }
            void menu() { stage = 0; sendOptionsDialogue(TITLE, CLAIM, SOLAK_Q, HOLE); }
            void play(String[][] script, int then) { lines = script; index = 0; after = then; stage = 1; next(); }
            void next() {
                if (index >= lines.length) {
                    if (after == 1) { stage = 2; sendOptionsDialogue("SELECT AN OPTION", "Can I fight Solak?", "What happened?"); return; }
                    if (after == 3) { play(CLOSE, 0); return; }
                    menu(); return;
                }
                String[] l = lines[index++];
                if ("P".equals(l[0])) sendPlayerDialogue(EMOTE, l[1]);
                else sendNPCDialogue("S".equals(l[0]) ? SOLAK : MERETHIEL, EMOTE, l[1]);
            }
            public void run(int interfaceId, int componentId) {
                if (stage == 0) {
                    if (componentId == OPTION_1) { end(); claim.run(); }
                    else if (componentId == OPTION_2) play(SOLAK_TALK, 1);
                    else if (componentId == OPTION_3) play(HOLE_TALK, 0);
                    else end();
                    return;
                }
                if (stage == 2) {
                    if (componentId == OPTION_1) play(AGREE, 3);
                    else if (componentId == OPTION_2) play(DISAGREE, 3);
                    else end();
                    return;
                }
                next();
            }
            public void finish() { }
        });
    }
}
