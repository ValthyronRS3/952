package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.World;
import com.rs.game.player.Player;
import com.rs.game.item.Item;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Arrays;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import org.junit.Test;
import static org.junit.Assert.*;

public final class Native950AdminOperationsTest {
    @Test public void targetNamesUseTheNativeAccountCanonicalRules() {
        assertEquals("test user", Native950AdminOperations.canonicalName("  Test__User  "));
        assertEquals("test-user", Native950AdminOperations.canonicalName("Test-User"));
        for (String value : new String[]{null, "", "_", "--", "a\nb", "<img=1>", "abcdefghijklmn", "bob;kick"})
            assertNull(value, Native950AdminOperations.canonicalName(value));
    }

    @Test public void announcementsCannotInjectClientMarkupOrAnotherChatLine() {
        assertEquals("Server test at 17:30!", Native950AdminOperations.announcement(" Server test at 17:30! "));
        StringBuilder maximum = new StringBuilder();
        for (int i = 0; i < 120; i++) maximum.append('x');
        assertEquals(maximum.toString(), Native950AdminOperations.announcement(maximum.toString()));
        assertNull(Native950AdminOperations.announcement(maximum.append('x').toString()));
        for (String value : new String[]{null, "", "   ", "<col=ff0000>test", "a>b", "a\nb", "a\rb", "a\0b", "a\tb", "a\u007fb", "a\u202eb"})
            assertNull(value, Native950AdminOperations.announcement(value));
    }

    @Test public void exactLookupRejectsOfflineAndAmbiguousDisplayNames() {
        EmbeddedChannel firstChannel = new EmbeddedChannel();
        EmbeddedChannel secondChannel = new EmbeddedChannel();
        try {
            Player first = Player.createNative950("alice", new WorldTile(3217, 3258, 0), firstChannel);
            Player second = Player.createNative950("bob", new WorldTile(3217, 3258, 0), secondChannel);
            first.setActive(true);
            second.setActive(true);
            assertSame(first, Native950AdminOperations.findTarget(Arrays.asList(first, second), "alice"));
            assertNull(Native950AdminOperations.findTarget(Arrays.asList(first, second), "ali"));
            second.setDisplayName("Alice");
            assertNull(Native950AdminOperations.findTarget(Arrays.asList(first, second), "alice"));
            second.setActive(false);
            assertSame(first, Native950AdminOperations.findTarget(Arrays.asList(first, second), "alice"));
            firstChannel.close();
            assertNull(Native950AdminOperations.findTarget(Arrays.asList(first, second), "alice"));
        } finally {
            firstChannel.finishAndReleaseAll();
            secondChannel.finishAndReleaseAll();
        }
    }

    @Test public void missingOrUnprivilegedCallerCannotReachAnyWorldOperation() {
        for (String operation : new String[]{"status", "roster", "broadcast", "inspect", "inventory",
                "equipment", "goto", "bring", "heal", "kick"})
            assertEquals("Local development access is required.",
                    Native950AdminOperations.execute(null, null, operation, "alice"));
    }

    @Test public void kickClosesOnlyTheChosenNativeConnectionAndRefusesSelfKick() {
        String previous = System.getProperty(Native950DevelopmentCommands.PROPERTY);
        EmbeddedChannel actorChannel = localChannel();
        EmbeddedChannel targetChannel = new EmbeddedChannel();
        Player actor = Player.createNative950("operator", new WorldTile(3217, 3258, 0), actorChannel);
        Player target = Player.createNative950("target", new WorldTile(3217, 3258, 0), targetChannel);
        try {
            System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
            actor.setActive(true);
            target.setActive(true);
            World.addNative950Player(actor, 2001);
            World.addNative950Player(target, 2002);
            assertTrue(Native950AdminOperations.execute(actor, actorChannel, "kick", "operator").contains("normal logout"));
            assertTrue(actorChannel.isActive());
            assertTrue(targetChannel.isActive());
            assertTrue(Native950AdminOperations.execute(actor, actorChannel, "kick", "target").startsWith("Disconnected "));
            assertTrue(actorChannel.isActive());
            assertFalse(targetChannel.isActive());
            assertNotNull(targetChannel.readOutbound());
        } finally {
            World.removeNative950Player(actor);
            World.removeNative950Player(target);
            if (previous == null) System.clearProperty(Native950DevelopmentCommands.PROPERTY);
            else System.setProperty(Native950DevelopmentCommands.PROPERTY, previous);
            actorChannel.finishAndReleaseAll();
            targetChannel.finishAndReleaseAll();
        }
    }

    @Test public void inspectionsReturnDisplayableDetailsInsteadOfChatOnlyReceipts() {
        String previous = System.getProperty(Native950DevelopmentCommands.PROPERTY);
        EmbeddedChannel actorChannel = localChannel();
        Player actor = Player.createNative950("operator", new WorldTile(3217, 3258, 0), actorChannel);
        try {
            System.setProperty(Native950DevelopmentCommands.PROPERTY, "true");
            actor.setActive(true);
            World.addNative950Player(actor, 2001);
            actor.getInventory().items.set(0, new Item(995, 123));
            actor.getEquipment().getItems().set(3, new Item(1277, 1));
            String status = Native950AdminOperations.execute(actor, actorChannel, "status", "");
            assertTrue(status.contains("Server: "));
            assertTrue(status.contains("\nJVM uptime "));
            assertTrue(status.contains("MiB"));
            String roster = Native950AdminOperations.execute(actor, actorChannel, "roster", "");
            assertTrue(roster.contains("Online native players: "));
            assertTrue(roster.contains("\n#2001 "));
            assertTrue(roster.contains("operator"));
            String inspect = Native950AdminOperations.execute(actor, actorChannel, "inspect", "operator");
            assertTrue(inspect.contains("3217,3258,0"));
            assertTrue(inspect.contains("\nLife points "));
            assertTrue(inspect.contains("\nBackpack 1/"));
            String inventory = Native950AdminOperations.execute(actor, actorChannel, "inventory", "operator");
            assertTrue(inventory.contains("backpack"));
            assertTrue(inventory.contains("\nSlot 0: 995 x 123."));
            String equipment = Native950AdminOperations.execute(actor, actorChannel, "equipment", "operator");
            assertTrue(equipment.contains("equipment"));
            assertTrue(equipment.contains("\nSlot 3: 1277 x 1."));
            actor.getInventory().items.set(0, null);
            assertTrue(Native950AdminOperations.execute(actor, actorChannel, "inventory", "operator").endsWith("\nEmpty."));
            for (String result : new String[]{status, roster, inspect, inventory, equipment}) {
                assertFalse(result.contains("sent to chat"));
                assertTrue(result.length() < 8192);
            }
            actorChannel.flush();
            assertNull("Read-only reports belong in their return value", actorChannel.readOutbound());
        } finally {
            World.removeNative950Player(actor);
            if (previous == null) System.clearProperty(Native950DevelopmentCommands.PROPERTY);
            else System.setProperty(Native950DevelopmentCommands.PROPERTY, previous);
            actorChannel.finishAndReleaseAll();
        }
    }

    private static EmbeddedChannel localChannel() {
        return new EmbeddedChannel() {
            @Override protected SocketAddress remoteAddress0() {
                return new InetSocketAddress("127.0.0.1", 43000);
            }
        };
    }
}
