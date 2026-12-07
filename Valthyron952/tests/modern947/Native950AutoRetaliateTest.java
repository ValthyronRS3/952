package com.rs.game.player.client;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Round 5, stream {@code retaliate}: the pure parts of the auto-retaliate binding - the varp
 * polarity, the control table, the pin file's coverage of it and the saved byte's round trip.
 * The wire, the router and the combat behaviour are proved by
 * {@code Native950AutoRetaliateAcceptance}, which needs the cache.
 */
public class Native950AutoRetaliateTest {

    /**
     * Client script 8131 initialises its labels to "Auto-retaliate disabled" and replaces them when
     * {@code varp462 != 1}. On therefore publishes 0 and off publishes 1 - the same polarity the
     * legacy writer {@code CombatDefinitions.refreshAutoRelatie} uses. Inverting this would leave a
     * button that draws the opposite of what the server holds, which is the failure this stream
     * exists to remove.
     */
    @Test public void varpPolarityMatchesTheClientRedraw() {
        assertEquals(0, Native950AutoRetaliate.ON);
        assertEquals(1, Native950AutoRetaliate.OFF);
        assertEquals(462, Native950AutoRetaliate.VARP);
        assertEquals(Native950AutoRetaliate.ON, Native950AutoRetaliate.varpValue(true));
        assertEquals(Native950AutoRetaliate.OFF, Native950AutoRetaliate.varpValue(false));
    }

    /** Every routed control has a label, a real option number and no duplicate. */
    @Test public void controlTableIsWellFormed() {
        assertEquals(Native950AutoRetaliate.CONTROLS.length, Native950AutoRetaliate.LABELS.length);
        Set<String> seen = new HashSet<String>();
        boolean sawHudButton = false;
        for (int row = 0; row < Native950AutoRetaliate.CONTROLS.length; row++) {
            int[] control = Native950AutoRetaliate.CONTROLS[row];
            assertEquals(3, control.length);
            assertTrue("option is 1..10", control[2] >= 1 && control[2] <= 10);
            assertNotNull(Native950AutoRetaliate.LABELS[row]);
            assertFalse("duplicate control " + control[0] + ":" + control[1] + " option " + control[2],
                    !seen.add(control[0] + ":" + control[1] + ":" + control[2]));
            if (control[0] == Native950AutoRetaliate.FACE && control[1] == Native950AutoRetaliate.TOGGLE && control[2] == 1)
                sawHudButton = true;
        }
        assertTrue("the HUD button 1430:59 option 1 - the one the live capture proves arrives - is routed", sawHudButton);
    }

    /** The pin file covers every routed component, both HUD sprites and all six client scripts. */
    @Test public void pinFileCoversEveryRoutedControl() throws Exception {
        Properties pins = new Properties();
        try (InputStream in = Native950AutoRetaliate.class.getResourceAsStream("/native950/retaliate-950.properties")) {
            assertNotNull("resources/native950/retaliate-950.properties is on the classpath", in);
            pins.load(in);
        }
        assertEquals("950", pins.getProperty("revision"));
        assertEquals(Native950AutoRetaliate.PIN_COUNT + 1, pins.size());
        for (int[] control : Native950AutoRetaliate.CONTROLS)
            assertNotNull("pin for " + control[0] + ":" + control[1],
                    pins.getProperty("iface." + control[0] + "." + control[1]));
        assertNotNull(pins.getProperty("iface." + Native950AutoRetaliate.FACE + "." + Native950AutoRetaliate.SPRITE));
        assertNotNull(pins.getProperty("iface." + Native950AutoRetaliate.FACE + "." + Native950AutoRetaliate.HOVER));
        assertNotNull(pins.getProperty("iface." + Native950AutoRetaliate.FACE + "." + Native950AutoRetaliate.CONTAINER));
        for (int script : new int[] {8129, 8130, 8131, 9876, 9877, 13896})
            assertNotNull("pin for script " + script, pins.getProperty("script." + script));
    }

    /**
     * The saved byte is unchanged by this stream: bit 3 still carries auto-retaliate, and a
     * version-1..4 save (which stores no byte at all and decodes as {@link Native950CombatSettings#DEFAULT})
     * still means "on".
     */
    @Test public void savedByteLayoutIsUnchanged() {
        assertEquals(8, Native950CombatSettings.AUTO_RETALIATE);
        assertTrue("versions 1-4 decode as auto-retaliate on",
                (Native950CombatSettings.DEFAULT & Native950CombatSettings.AUTO_RETALIATE) != 0);
        // validate() restores an empty experience selection but never forces the retaliate bit:
        // "off" has to survive a decode, or the setting could never be saved as off at all.
        assertEquals(Native950CombatSettings.DEFAULT & ~Native950CombatSettings.AUTO_RETALIATE,
                Native950CombatSettings.validate(0));
        // Clearing the bit must not disturb either experience selection.
        int off = Native950CombatSettings.validate(Native950CombatSettings.DEFAULT & ~Native950CombatSettings.AUTO_RETALIATE);
        assertEquals(0, off & Native950CombatSettings.AUTO_RETALIATE);
        assertEquals(Native950CombatSettings.DEFAULT & ~Native950CombatSettings.AUTO_RETALIATE, off);
    }
}
