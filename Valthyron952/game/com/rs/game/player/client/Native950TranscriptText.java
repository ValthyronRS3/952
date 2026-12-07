package com.rs.game.player.client;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Personalises the gender alternatives actually present in the supplied RS3 transcripts. */
public final class Native950TranscriptText {
    private static final Pattern PAIR = Pattern.compile("\\[([^\\[\\]/]+)/([^\\[\\]/]+)\\]");
    private static final Pattern PLAYER = Pattern.compile("\\bPlayer\\b");
    // Explicit pairs, in male/female order. Other slash alternatives encode quest or cape state,
    // and must not be selected from appearance. Source order may be reversed (Hairdresser, Scribe,
    // Captain of the Guard and Cap'n Hand all have female/male pairs in the supplied catalogue).
    private static final Set<String> GENDER_PAIRS = new HashSet<String>(Arrays.asList(
            "sir/madam", "lad/lass", "sirrah/milady", "guy/lady", "pal/love", "man/woman",
            "laddie/lassie", "man/lady", "his/her", "sir/ma'am", "sir/miss", "hero/heroine",
            "my friend/my lady", "my son/m'hearty", "sir/lady", "brother/sister", "he/she",
            "guv/miss", "good sir/m'laddy", "fine fellow/good lady", "mister/miss"));

    private Native950TranscriptText() { }

    public static String personalise(String text, boolean male, String displayName) {
        Matcher pair = PAIR.matcher(text);
        StringBuffer out = new StringBuffer();
        while (pair.find()) {
            String first = pair.group(1), second = pair.group(2);
            boolean forward = GENDER_PAIRS.contains((first + "/" + second).toLowerCase(Locale.ROOT));
            boolean reversed = GENDER_PAIRS.contains((second + "/" + first).toLowerCase(Locale.ROOT));
            String replacement = forward ? (male ? first : second)
                    : reversed ? (male ? second : first) : pair.group();
            pair.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        pair.appendTail(out);
        return PLAYER.matcher(out).replaceAll(Matcher.quoteReplacement(displayName));
    }
}
