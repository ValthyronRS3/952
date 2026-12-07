package modern947;

import com.rs.game.player.client.Native950TranscriptText;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public final class Native950TranscriptTextTest {
    @Test public void genderPairsWorkInEitherWikiOrder() {
        String text = "[sir/madam], [ma'am/sir], [madam/sir], [lassie/laddie], [lass/lad], [He/She]";
        assertEquals("sir, sir, sir, laddie, lad, He", Native950TranscriptText.personalise(text, true, "Alex"));
        assertEquals("madam, ma'am, madam, lassie, lass, She", Native950TranscriptText.personalise(text, false, "Alex"));
    }

    @Test public void appearanceCannotChooseQuestOrCapeState() {
        String text = "[new/old] [old/new] [older/newer] [old/newer] [traveler/World Guardian] [More...]";
        assertEquals(text, Native950TranscriptText.personalise(text, true, "Alex"));
        assertEquals(text, Native950TranscriptText.personalise(text, false, "Alex"));
    }

    @Test public void displayNamesAreLiteralAndSubstitutionDoesNotRecurse() {
        assertEquals("Welcome, madam A$1\\Player. Playerhouse.",
                Native950TranscriptText.personalise("Welcome, [madam/sir] Player. Playerhouse.", false, "A$1\\Player"));
    }
}
