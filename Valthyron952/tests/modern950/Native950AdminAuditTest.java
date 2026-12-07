package com.rs.game.player.client;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class Native950AdminAuditTest {
    @Test public void historyIsBoundedNewestFirstImmutableAndLogged() throws Exception {
        PrintStream previous = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(output, true, "UTF-8"));
            for (int i = 0; i < Native950AdminAudit.MAX_ENTRIES + 5; i++)
                Native950AdminAudit.record(null, "audit-test", "row=" + i, "success");
            List<String> recent = Native950AdminAudit.recent();
            assertEquals(Native950AdminAudit.MAX_ENTRIES, recent.size());
            assertTrue(recent.get(0).contains("detail=row=104"));
            assertTrue(recent.get(99).contains("detail=row=5"));
            try { recent.add("forged"); fail("audit snapshot must be immutable"); }
            catch (UnsupportedOperationException expected) { }
            Native950AdminAudit.record(null, "later", "row=105", "success");
            assertTrue(recent.get(0).contains("detail=row=104"));
            assertTrue(output.toString("UTF-8").contains("[Valthyron952 Admin]"));
            assertTrue(output.toString("UTF-8").contains("detail=row=105"));
        } finally { System.setOut(previous); }
    }

    @Test public void untrustedFieldsCannotInjectMarkupLinesOrLabelledSecrets() {
        Native950AdminAudit.record(null, "<col=ff0000>test\r\nforged", "password=hunter2 token=abc123", "ok\n| actor=forged");
        String line = Native950AdminAudit.recent().get(0);
        assertFalse(line.contains("hunter2"));
        assertFalse(line.contains("abc123"));
        assertTrue(line.contains("[sensitive input redacted]"));
        assertFalse(line.contains("\n"));
        assertFalse(line.contains("\r"));
        assertFalse(line.contains("<"));
        assertFalse(line.contains(">"));
        assertFalse(line.contains("| actor=forged"));
        assertEquals(4, line.length() - line.replace("|", "").length());
    }

    @Test public void nullAndLongFieldsRemainBounded() {
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 10000; i++) longText.append('x');
        Native950AdminAudit.record(null, longText.toString(), longText.toString(), longText.toString());
        assertTrue(Native950AdminAudit.recent().get(0).length() < 420);
        Native950AdminAudit.record(null, null, null, null);
        assertTrue(Native950AdminAudit.recent().get(0).contains("action=- | detail=- | outcome=-"));
    }
}
