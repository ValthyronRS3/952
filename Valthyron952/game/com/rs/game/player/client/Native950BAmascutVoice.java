package com.rs.game.player.client;

import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * BOSSAUTH zamorak: Amascut's (and Tumeken's) voice-over. Transcript:Amascut, the Devourer (rev 37180346) lists the in-game voice
 * file of every overhead line (the first {{Audio button}}; the rest are "cache-only"); each file's wiki page names its cache id
 * ({{Voice license|Amascut, the Devourer|id=N}} / {{Voice license|Tumeken|id=N}}), present in cache index 14 and pinned as a SOUND
 * row in presentation.tsv. Lines the transcript gives no audio for ("Mwahahaha", "Ugh...", "The fragments aren't ready.",
 * "Free me... You may have my blessing.") stay text only.
 */
final class Native950BAmascutVoice {
    private Native950BAmascutVoice() { }

    static final int A_NEW_DAWN = 58520, SHIELD_US = 58523, FOLLOW_MY_LIGHT = 58516;

    /** Amascut's lines (transcript text -> voice id). */
    static final Map<String, Integer> AMASCUT;
    static {
        Map<String, Integer> m = new LinkedHashMap<String, Integer>();
        m.put("Destruction. Annihilation. My vision for this world.", 58296);
        m.put("How close it came to becoming a reality.", 58297);
        m.put("Picture the heroes who would have risen against me.", 58298);
        m.put("The challenges would they have overcome.", 58299);
        m.put("And the rewards would they have reaped.", 58300);
        m.put("Who among you is worthy of facing a goddess?", 58301);
        m.put("Show me...", 58302);
        m.put("Grovel", 58165);
        m.put("Weak", 58161);
        m.put("Pathetic", 58157);
        m.put("Tear them apart", 58192);
        m.put("Bend the knee", 58190);
        m.put("All strength withers", 58303);
        m.put("I will not suffer this", 58421);
        m.put("Your soul is WEAK", 58197);
        m.put("You dare turn your back on me?", 58356);
        m.put("Unworthy!", 58163);
        m.put("Your souls are mine!", 58173);
        m.put("ENOUGH!", 58232);
        m.put("Bring forth Crondis and Apmeken", 58348);
        m.put("Scabaras...Het...Bear witness!", 58350);
        m.put("EURGH", 58240);
        m.put("DESTRUCTION!", 58180);
        m.put("NO!", 58321);
        m.put("Tumeken's heart, delivered to me by these mortals", 58399);
        m.put("Your light will be snuffed out, once and for all", 58380);
        m.put("GET OUT OF MY WAY!", 58198);
        m.put("I AM.", 58182);
        m.put("THE GOD.", 58183);
        m.put("OF.", 58184);
        m.put("DESTRUCTION.", 58181);
        m.put("I WILL NOT BE DENIED.", 58202);
        m.put("I WILL NOT BE SUBJUGATED BY A MORTAL!", 58379);
        m.put("FALL TO THE SHADOW", 58205);
        m.put("Your companions will betray you... they always do.", 58153);
        m.put("You will take their place, and watch as the vision becomes reality", 58359);
        m.put("YOU ARE NOTHING", 58174);
        m.put("I am sorry, Apmeken.", 58210);
        m.put("Crondis... It should have never come to this.", 58207);
        m.put("Forgive me, Het.", 58215);
        m.put("Scabaras...", 58217);
        m.put("I...", 58337);
        m.put("Impossible.", 58237);
        m.put("This cannot be the end...", 58334);
        AMASCUT = Collections.unmodifiableMap(m);
    }
    /** Tumeken's fixed line (the others carry the player's name and pass their id). */
    static final Map<String, Integer> TUMEKEN = Collections.singletonMap("Unite the last echoes of my power, and I will aid you", 58513);

    /** Amascut says {@code line} overhead; everyone in the instance hears its voice file. */
    static void amascut(Native950BAmascutEncounter e, String line) {
        if (e == null || e.fight == null || line == null) return;
        e.fight.say(line);
        play(e, AMASCUT.get(line));
    }

    /** Another battle NPC (Tumeken, an echo) says {@code line}; {@code voice} < 0 = text only (or the fixed-line table). */
    static void npc(Native950BAmascutEncounter e, NPC speaker, String line, int voice) {
        if (e == null || speaker == null || line == null) return;
        Native950BossPresentation.say(speaker, line, e.battle);
        Integer fixed = TUMEKEN.get(line);
        play(e, voice >= 0 ? Integer.valueOf(voice) : fixed);
    }

    static void play(Native950BAmascutEncounter e, Integer id) {
        if (id == null) return;
        for (Player p : e.players()) Native950BossPresentation.voice(p, id);
    }
}
