package com.rs.game.player.client;

import com.rs.game.player.Player;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * BOSSAUTH citadel: a boss's spoken line, as the RS3 transcripts give it, for Rasial, Hermod and Zemouregal.
 *
 * <p>The transcripts say the fight lines "appear in chat box as transcribed here and also as usual overhead messages"
 * (Transcript:Rasial, the First Necromancer rev 37138006; Hermod rev 36235842 "also shown as regular overhead message";
 * Zemouregal & Vorkath rev 36762013 "also shown as regular overhead message") and render them as
 * {@code {{Colour|#<speaker>|Name}}: {{Colour|#99FF99|line}}} - Rasial #2EE295, Hermod #893143 (text #9f9 = #99FF99),
 * Zemouregal #FFFF00. No client script or NPC param carries those colours (CS2 constant scan, NPC params 30165/30163/30692),
 * so the server sends them in the chat line. Every voiced line is a {@code SOUND} row of the boss's presentation.tsv whose
 * note starts with {@code line=<the exact transcript text>;} and whose evidence is the wiki File page ("Voice license|...|id=")
 * or the wiki Bucket {@code sound_id}; it plays on the speech channel (VORBIS_SPEECH_SOUND) for the battle's members.
 */
final class Native950BRasialLines {
    static final String TEXT_COLOUR = "99ff99";
    static final String RASIAL = "2ee295", HERMOD = "893143", ZEMOUREGAL = "ffff00";
    private static final String LINE = "line=";
    private static final Map<String, Map<String, Integer>> VOICES = new HashMap<String, Map<String, Integer>>();

    private Native950BRasialLines() { }

    /** The chatbox form of a line: the speaker in its transcript colour, then the line in #99FF99. */
    static String chat(String speaker, String nameColour, String text) {
        return "<col=" + nameColour + ">" + speaker + "</col>: <col=" + TEXT_COLOUR + ">" + text + "</col>";
    }

    /** The voice id the boss's presentation.tsv gives this exact line, or -1 (an unvoiced line). */
    static synchronized int voice(String bossKey, String text) {
        Map<String, Integer> lines = VOICES.get(bossKey);
        if (lines == null) {
            lines = new HashMap<String, Integer>();
            for (Map<String, String> row : Native950BossDataTable.load(bossKey, "presentation.tsv")) {
                String note = row.get("note");
                if (!"SOUND".equals(row.get("kind")) || note == null || !note.startsWith(LINE)) continue;
                int end = note.indexOf(';');
                String line = (end < 0 ? note.substring(LINE.length()) : note.substring(LINE.length(), end)).trim();
                if (lines.put(line, Native950BossDataTable.integer(row, "id")) != null)
                    throw new IllegalStateException("Two voice rows for one line of " + bossKey + ": " + line);
            }
            VOICES.put(bossKey, Collections.unmodifiableMap(lines));
        }
        Integer id = lines.get(text);
        return id == null ? -1 : id;
    }

    /** Overhead text on the speaking NPC, the chat line for every member of its battle, and the voice if it has one. */
    static void shout(Native950BossFight f, String speaker, String nameColour, String text) {
        if (f == null || text == null) return;
        f.say(text);
        speak(f.battle(), speaker, nameColour, text);
    }

    /** The chat line and voice without an overhead (a speaker who is not on the field, e.g. Zemouregal during the siege). */
    static void speak(Native950BossBattle b, String speaker, String nameColour, String text) {
        if (b == null || b.closed() || text == null) return;
        String line = chat(speaker, nameColour, text);
        for (Player p : listeners(b)) p.sendMessage(line);
        int id = voice(b.owner().key(), text);
        if (id >= 0) Native950BossPresentation.voice(b, id);
    }

    /** Who hears a line: the battle's roster and damage participants still in the game. */
    static Set<Player> listeners(Native950BossBattle b) {
        Set<Player> out = new LinkedHashSet<Player>(b.roster().members());
        out.addAll(b.participants().keySet());
        out.removeIf(p -> p == null || p.hasFinished());
        return out;
    }
}
