package com.opennxt.model.worldlist;

import com.opennxt.OpenNXT;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 952 replacement for the Kotlin object of the same name (loaded first from patches952\classes).
 *
 * The compiled 950 object lists the live addresses 87.237.52.10 and 31.214.141.202 whatever the start
 * script asks for, so Play Now in the lobby sent a local client to a world that is not this server and the
 * client dropped back to the login page. This one takes the addresses from -Dopennxt.world1.host /
 * -Dopennxt.world2.host (the live addresses stay the defaults) and lists only world 1 when
 * -Dopennxt.singleWorld=true, which is how the 952 server is started.
 */
public final class Worlds950 {
    public static final Worlds950 INSTANCE = new Worlds950();
    public static final String STANDARD_HOST = "87.237.52.10";
    public static final String LEAGUES_HOST = "31.214.141.202";

    private Worlds950() { }

    private static String host(String property, String fallback) {
        String value = System.getProperty(property);
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    private static String world1() { return host("opennxt.world1.host", STANDARD_HOST); }

    private static String world2() { return host("opennxt.world2.host", LEAGUES_HOST); }

    public final WorldList create() {
        int flag = WorldFlag.Companion.createFlag();
        WorldListLocation local = new WorldListLocation(161, "Local");
        List<WorldListEntry> entries = new ArrayList<WorldListEntry>();
        entries.add(new WorldListEntry(1, local, flag, null, "All content", world1(), 0));
        if (!"true".equalsIgnoreCase(System.getProperty("opennxt.singleWorld")))
            entries.add(new WorldListEntry(2, local, flag, null, "Leagues II: Equilibrium", world2(), 0));
        return new WorldList(entries.toArray(new WorldListEntry[0]));
    }

    /** This process publishes its own population and reads the other world's last published count. */
    public final void refresh(WorldList list) {
        String localHost = OpenNXT.config.getGameHostname();
        int localCount;
        try {
            localCount = com.rs.game.World.getPlayers().size();
        } catch (Throwable ignored) {
            localCount = 0;
        }
        int localId = world2().equals(localHost) ? 2 : 1;
        writeCount(localId, localCount);
        for (WorldListEntry entry : list.getEntries())
            entry.setPlayercount(entry.getId() == localId ? localCount : readCount(entry.getId()));
    }

    private Path countFile(int id) {
        String configured = System.getProperty("opennxt.worldPopulationDir");
        Path directory = configured != null && !configured.trim().isEmpty() ? Paths.get(configured.trim()) : Paths.get("..", "logs");
        return directory.resolve("world-" + id + ".count");
    }

    private void writeCount(int id, int count) {
        try {
            Path path = countFile(id);
            Files.createDirectories(path.getParent());
            Files.write(path, Integer.toString(count).getBytes());
        } catch (Throwable ignored) { }
    }

    private int readCount(int id) {
        try {
            return Integer.parseInt(Files.readAllLines(countFile(id)).get(0).trim());
        } catch (Throwable ignored) {
            return 0;
        }
    }
}
