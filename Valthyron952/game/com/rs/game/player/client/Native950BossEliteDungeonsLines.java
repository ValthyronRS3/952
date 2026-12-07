package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * BOSSAUTH elite: the elite dungeon bosses' transcript lines, read from {@code bosses/<key>/lines.tsv} (every row cites its
 * wiki transcript page and revid). Columns: speaker, name, nameColour, textColour, event, set, delay, channel, text, page,
 * revid.
 * <ul>
 * <li>channel {@code chat}: a chatbox line {@code <col=nameColour>name:</col> <col=textColour>text</col>} to the audience
 * (the transcripts' format, e.g. "Seiryu the Azure Serpent:" in #33CCFF and the text in #99FF99);</li>
 * <li>{@code say}: overhead text on the speaking NPC (the transcripts' {@code {{RSChat}}} lines);</li>
 * <li>{@code both}: overhead and chatbox (ED2 transcripts: "appears both as overhead chat messages as well as entries in
 * the chat box");</li>
 * <li>{@code game}: a plain game message (no speaker), coloured with textColour unless it is "-".</li>
 * </ul>
 * An event with several sets is one of the transcripts' "one is spoken randomly" groups: one set is picked with the
 * battle's random. The lines of a set are spoken in file order, each {@code delay} ticks after the previous one (the
 * spacing is not published: APPROXIMATED, see the report), and a delayed line is dropped when {@code live} turns false.
 * "[Player]" is replaced by the addressed player's display name.
 */
final class Native950BossEliteDungeonsLines {
    static final class Line {
        final String speaker, name, nameColour, textColour, event, channel, text;
        final int set, delay;
        Line(Map<String, String> r) {
            speaker = Native950BossDataTable.required(r, "speaker");
            name = Native950BossDataTable.required(r, "name");
            nameColour = Native950BossDataTable.required(r, "nameColour");
            textColour = Native950BossDataTable.required(r, "textColour");
            event = Native950BossDataTable.required(r, "event");
            set = Native950BossDataTable.integer(r, "set");
            delay = Native950BossDataTable.integer(r, "delay");
            channel = Native950BossDataTable.required(r, "channel");
            text = Native950BossDataTable.required(r, "text");
            String page = Native950BossDataTable.required(r, "page");
            if (!Native950BossDataTable.required(r, "revid").matches("[0-9]+") || page.equals("-"))
                throw new IllegalArgumentException("Uncited elite dungeon line " + r);
            if (!channel.matches("chat|say|both|game") || set < 0 || delay < 0)
                throw new IllegalArgumentException("Invalid elite dungeon line " + r);
            if (!nameColour.matches("[0-9a-f]{6}|-") || !textColour.matches("[0-9a-f]{6}|-"))
                throw new IllegalArgumentException("Invalid elite dungeon line colour " + r);
        }
        String chat(String spoken) {
            return "<col=" + nameColour + ">" + name + ":</col> <col=" + textColour + ">" + spoken + "</col>";
        }
        String game(String spoken) { return "-".equals(textColour) ? spoken : "<col=" + textColour + ">" + spoken + "</col>"; }
    }

    private static final Map<String, List<Line>> TABLES = new HashMap<String, List<Line>>();
    private Native950BossEliteDungeonsLines() { }

    static synchronized List<Line> table(String key) {
        List<Line> rows = TABLES.get(key);
        if (rows != null) return rows;
        rows = new ArrayList<Line>();
        for (Map<String, String> r : Native950BossDataTable.load(key, "lines.tsv")) rows.add(new Line(r));
        rows = Collections.unmodifiableList(rows);
        TABLES.put(key, rows);
        return rows;
    }

    /** The sets of one event, each in spoken order; empty when the transcript has no such event. */
    static List<List<Line>> sets(String key, String speaker, String event) {
        TreeMap<Integer, List<Line>> bySet = new TreeMap<Integer, List<Line>>();
        for (Line l : table(key))
            if (l.speaker.equals(speaker) && l.event.equals(event))
                bySet.computeIfAbsent(l.set, k -> new ArrayList<Line>()).add(l);
        return new ArrayList<List<Line>>(bySet.values());
    }

    /** One random set of the event (see the class comment); returns the chosen set index or -1. */
    static int speak(String key, String speaker, String event, Native950BossFight f, Supplier<? extends Collection<Player>> audience,
                     BooleanSupplier live, Player addressed) {
        List<List<Line>> sets = sets(key, speaker, event);
        if (sets.isEmpty()) return -1;
        int chosen = sets.size() == 1 ? 0 : f.random().between(0, sets.size() - 1);
        speakSet(sets.get(chosen), f, audience, live, addressed);
        return chosen;
    }

    /** A fixed set (e.g. the n-th line of an ordered event); returns the set index or -1. */
    static int speak(String key, String speaker, String event, int set, Native950BossFight f,
                     Supplier<? extends Collection<Player>> audience, BooleanSupplier live, Player addressed) {
        List<List<Line>> sets = sets(key, speaker, event);
        if (set < 0 || set >= sets.size()) return -1;
        speakSet(sets.get(set), f, audience, live, addressed);
        return set;
    }

    /** The total ticks a set takes from its first to its last line. */
    static int duration(List<Line> set) { int t = 0; for (int i = 1; i < set.size(); i++) t += set.get(i).delay; return t; }

    private static void speakSet(List<Line> set, Native950BossFight f, Supplier<? extends Collection<Player>> audience,
                                 BooleanSupplier live, Player addressed) {
        int at = 0;
        for (int i = 0; i < set.size(); i++) {
            final Line l = set.get(i);
            at += l.delay;
            if (at == 0) deliver(l, f, audience, addressed);
            else f.battle().after(at, "line " + l.speaker + ":" + l.event, b -> { if (live == null || live.getAsBoolean()) deliver(l, f, audience, addressed); });
        }
    }

    static void deliver(Line l, Native950BossFight f, Supplier<? extends Collection<Player>> audience, Player addressed) {
        String spoken = l.text.replace("[Player]", addressed == null ? "" : addressed.getDisplayName());
        if (("say".equals(l.channel) || "both".equals(l.channel)) && f != null && f.npc() != null && !f.npc().hasFinished())
            f.say(spoken);
        if ("chat".equals(l.channel) || "both".equals(l.channel) || "game".equals(l.channel)) {
            String message = "game".equals(l.channel) ? l.game(spoken) : l.chat(spoken);
            if (audience != null) for (Player p : new ArrayList<Player>(audience.get())) if (p != null && !p.hasFinished()) p.sendMessage(message);
        }
    }

    /**
     * Ability reactions ("Using Rapid Fire" etc. in the transcripts): the incoming player hit's ability name selects an
     * event from {@code pairs} ("Name|Other name", "event", ...); spoken at most once per {@code cooldown} ticks per event.
     */
    static void react(String key, String speaker, Native950BossFight f, Supplier<? extends Collection<Player>> audience,
                      Map<String, Long> reacted, Native950BossFight.Incoming hit, int cooldown, String... pairs) {
        if (hit == null || hit.ability() == null || hit.source() == null || f == null) return;
        String event = null;
        for (int i = 0; i + 1 < pairs.length && event == null; i += 2)
            for (String name : pairs[i].split("\\|")) if (name.equals(hit.ability())) { event = pairs[i + 1]; break; }
        if (event == null) return;
        Long last = reacted.get(event);
        if (last != null && f.now() - last < cooldown) return;
        reacted.put(event, f.now());
        speak(key, speaker, event, f, audience, null, hit.source());
    }

    /** Plain lookup of a single-line event's text (tests and talk-to replies). */
    static Line first(String key, String speaker, String event) {
        List<List<Line>> sets = sets(key, speaker, event);
        return sets.isEmpty() || sets.get(0).isEmpty() ? null : sets.get(0).get(0);
    }
}
