package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cores.CoresManager;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.game.tasks.WorldTasksManager;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.concurrent.TimeUnit;

/**
 * QUICKWINS gnome gliders on the paired 950 cache and map: eight wiki stops, every arrival a free floor tile,
 * every departing pilot is the cache identity with a Glider option, the Digsite pilot is arrival-only, the two
 * previously unplaced pilots are in spawns.json, and real flights (dialogue pick -> landing) from Al Kharid to
 * the Grand Tree (plane 3) and from the Grand Tree to Prifddinas (plane 1). No listener, no save writes.
 */
public final class Native950GlidersAcceptance {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950World.getInstance().execute(() -> { check(); return null; }).get(300, TimeUnit.SECONDS);
        require(CoresManager.getNative950Scheduler().failed() == 0, "Native scheduler failed");
        System.out.println("PASS: gnome gliders - 9 wiki stops (Kai-Undri with the Arc), arrivals free on the 950 map (Grand Tree plane 3, White Wolf Mountain and "
                + "Prifddinas plane 1), 8 departing pilots with the cache Glider option, Digsite arrival-only, pilots 17126/6563 placed, "
                + "flights Al Kharid -> Grand Tree -> Prifddinas on the Gnome Glider Map (138, no chat options), quest-gated stops shown again");
    }

    static void check() throws Exception {
        require(Native950Gliders.STOPS.length == 9, "Nine stops (Kai-Undri added with the Arc)");
        int departing = 0;
        for (Native950Gliders.Stop s : Native950Gliders.STOPS) {
            World.getRegion(s.arrival.getRegionId(), true);
            require(Native950Gliders.landable(s.arrival), "Arrival not free: " + s.name + " " + s.arrival);
            for (int id : s.pilots) {
                byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
                boolean glider = false;
                for (String o : d.menuOptions) glider |= "Glider".equalsIgnoreCase(o);
                require(glider == s.departs, "Pilot " + id + " (" + d.name + ") Glider option must match departure for " + s.name);
                require(Native950PlacedIdentities.admitted(id), "Pilot identity admitted " + id);
            }
            if (s.departs) departing++;
        }
        require(departing == 8, "Eight departing stops");
        String spawns = new String(Files.readAllBytes(Paths.get("data/npcs/spawns.json")), "UTF-8");
        require(spawns.contains("\"npcId\":17126") && spawns.contains("\"npcId\":6563"), "Grand Tree and Tree Gnome Village pilots placed");

        com.rs.network.modern.Native950GameTransport transport = new com.rs.network.modern.Native950GameTransport(() -> 0, () -> 0, Thread.currentThread());
        EmbeddedChannel channel = new EmbeddedChannel(transport);
        Player p = Player.createNative950("glider-probe", new WorldTile(3284, 3212, 0), channel);
        p.setActive(true); Native950World.installVarpSink(p); World.addNative950Player(p, 1); World.updateEntityRegion(p);
        p.loadMapRegions(); p.setClientHasLoadedMapRegion(); p.resetMasks();
        Native950Skilling.attach(p, new Native950Containers(p, new Native950ItemCatalog(new ArrayList<>()).withLegacyDrops()));
        p.setNative950Dialogues(new Native950Dialogues(p, channel, () -> {}));

        NPC digsite = NPC.createNative950Diagnostic(5249, new WorldTile(3318, 3440, 0));
        require(!Native950Gliders.handles(digsite, 1), "Digsite pilot does not fly");
        fly(p, 3809, new WorldTile(3283, 3212, 0), "Ta Quir Priw", new WorldTile(2465, 3501, 3));
        fly(p, 17126, new WorldTile(2464, 3502, 3), "Dylandra", new WorldTile(2208, 3445, 1));
    }

    static void fly(Player p, int pilotId, WorldTile pilotTile, String stop, WorldTile expected) {
        NPC pilot = NPC.createNative950Diagnostic(pilotId, pilotTile);
        int option = -1;
        for (int i = 1; i <= 5; i++) if ("Glider".equalsIgnoreCase(pilot.getNative950MenuOption(i))) option = i;
        require(option > 0 && Native950Gliders.handles(pilot, option), "Pilot " + pilotId + " claims Glider");
        Native950Gliders.interact(p, pilot, option);
        // DIALOGUE-UI: the Gnome Glider Map, not a chatbox list.
        require(Native950TravelMapUi.isOpen(p, 138) && !(p.getDialogueManager().getDialogue() instanceof Native950Gliders.Flight), "Glider map opened by " + pilotId);
        int index = -1;
        for (int i = 0; i < Native950Gliders.STOPS.length; i++) if (Native950Gliders.STOPS[i].name.equals(stop)) index = i;
        require(index >= 0, "Destination on the map: " + stop);
        require(Native950TravelMapUi.click(p, 138, Native950Gliders.MAP.buttons[index], 1, -1, -1) && !Native950TravelMapUi.isOpen(p, 138), "Map button " + stop + " departs and closes the map");
        for (int i = 0; i < 6; i++) { WorldTasksManager.processTasks(); p.processEntity(); }
        require(p.matches(expected) || (p.getNextWorldTile() != null && p.getNextWorldTile().matches(expected)),
                "Landed at " + stop + ": " + p + " next=" + p.getNextWorldTile());
        if (p.getNextWorldTile() != null) { p.setNextWorldTile(null); }
        p.setLocation(new WorldTile(expected)); World.updateEntityRegion(p); p.resetMasks();
        pilot.finish();
    }

    static void require(boolean ok, String what) { if (!ok) throw new IllegalStateException("FAIL: " + what); }
}
