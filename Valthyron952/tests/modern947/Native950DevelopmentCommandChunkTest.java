package com.rs.game.player.client;

import com.rs.network.protocol.modern950.Native950Packets;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * A development-command reply longer than one MESSAGE_GAME frame (255 bytes of payload) threw
 * "MESSAGE_GAME payload too long" and the command failed (";;nxt quest" listing 22 quests, 24 Sep live test).
 * Replies are now split into chat lines that each fit a frame.
 */
public final class Native950DevelopmentCommandChunkTest {
    private static String questList(int quests) {
        StringBuilder out = new StringBuilder("Registered quests:");
        for (int i = 0; i < quests; i++) out.append(' ').append(100 + i).append("=A Fairly Long Quest Name Number ").append(i).append(';');
        return out.toString();
    }

    @Test public void shortReplyIsOneUnchangedLine() {
        List<String> lines = Native950DevelopmentCommands.chatLines("Tile 3217, 3258, 0.");
        assertEquals(1, lines.size());
        assertEquals("Tile 3217, 3258, 0.", lines.get(0));
    }

    @Test public void longQuestListSplitsAtEntryBoundariesAndEveryLineFitsAFrame() {
        String list = questList(110);
        try { Native950Packets.gameMessage(0, list); fail("the unsplit list must not fit one frame (the live failure)"); }
        catch (IllegalArgumentException expected) { assertTrue(expected.getMessage().contains("payload too long")); }
        List<String> lines = Native950DevelopmentCommands.chatLines(list);
        assertTrue(lines.size() > 1);
        StringBuilder joined = new StringBuilder();
        for (String line : lines) {
            assertTrue("line too long: " + line.length(), line.length() <= Native950DevelopmentCommands.MAX_REPLY_CHARS);
            assertNotNull(Native950Packets.gameMessage(0, line)); // builds without "payload too long"
            assertTrue("split inside an entry: " + line, line.endsWith(";"));
            if (joined.length() > 0) joined.append(' ');
            joined.append(line);
        }
        assertEquals(list, joined.toString());
    }

    @Test public void unbrokenTextIsHardSplitWithoutLoss() {
        StringBuilder word = new StringBuilder();
        for (int i = 0; i < 700; i++) word.append((char) ('a' + i % 26));
        List<String> lines = Native950DevelopmentCommands.chatLines(word.toString());
        StringBuilder joined = new StringBuilder();
        for (String line : lines) { assertTrue(line.length() <= Native950DevelopmentCommands.MAX_REPLY_CHARS); joined.append(line); }
        assertEquals(word.toString(), joined.toString());
    }
}
