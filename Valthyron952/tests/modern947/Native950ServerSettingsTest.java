package com.rs.game.player.client;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class Native950ServerSettingsTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private Path config(String text) throws Exception {
        Path file = folder.newFile().toPath();
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
        return file;
    }
    @Test public void operatorCanEnableAndDisableSinglePlayerLiquidity() throws Exception {
        assertTrue(Native950ServerSettings.read(config("# Single player\ngrandExchange.autoFill=true\n")).autoFill());
        assertFalse(Native950ServerSettings.read(config("grandExchange.autoFill=false\n")).autoFill());
    }
    @Test public void unconfiguredServersNeverCreateSyntheticTrades() throws Exception {
        assertFalse(Native950ServerSettings.configured(null).autoFill());
        assertFalse(Native950ServerSettings.read(config("# omitted\n")).autoFill());
    }
    @Test public void typosDoNotSilentlyChangeTheEconomy() throws Exception {
        for (String text : new String[]{"grandExchange.autoFill=flase", "grandExchange.autofill=true", "hiscores.enable=true"}) {
            try { Native950ServerSettings.read(config(text)); fail("Invalid settings accepted"); }
            catch (IllegalArgumentException expected) { }
        }
    }
    @Test public void hiscoresStayOffUnlessTheOperatorTurnsThemOn() throws Exception {
        Native950ServerSettings.Database off = Native950ServerSettings.read(config("grandExchange.autoFill=true\n")).hiscores();
        assertFalse(off.enabled);
        assertEquals("127.0.0.1", off.host);
        assertEquals(3306, off.port);
        assertEquals("highscores", off.name);
        assertEquals("root", off.user);
        assertEquals("", off.password);
        Native950ServerSettings.Database on = Native950ServerSettings.read(config(
                "hiscores.enabled=true\nhiscores.password=\n")).hiscores();
        assertTrue(on.enabled);
        assertEquals(65, Native950Hiscores.placeholderCount());
        try { Native950ServerSettings.read(config("hiscores.enabled=yes\n")); fail("Invalid hiscores switch accepted"); }
        catch (IllegalArgumentException expected) { }
        try { Native950ServerSettings.read(config("hiscores.enabled=true\nhiscores.database=high scores\n")); fail("Invalid database name accepted"); }
        catch (IllegalArgumentException expected) { }
    }
    @Test public void discordWebhookIsOptionalAndChecked() throws Exception {
        assertEquals("", Native950ServerSettings.read(config("grandExchange.autoFill=true\n")).discordWebhookValue());
        assertEquals("", Native950ServerSettings.read(config("discord.webhook=\n")).discordWebhookValue());
        String address = "https://discord.com/api/webhooks/123456789012345678/abcdefghijklmnopqrstuvwxyz_ABCD";
        assertEquals(address, Native950ServerSettings.read(config("discord.webhook=" + address + "\n")).discordWebhookValue());
        try { Native950ServerSettings.read(config("discord.webhook=https://example.com/hook\n")); fail("Invalid webhook accepted"); }
        catch (IllegalArgumentException expected) { }
    }
    @Test public void configuredMissingFileRefusesStartup() {
        try { Native950ServerSettings.configured(folder.getRoot().toPath().resolve("missing.properties").toString()); fail("Missing settings accepted"); }
        catch (IllegalStateException expected) { }
    }
}
