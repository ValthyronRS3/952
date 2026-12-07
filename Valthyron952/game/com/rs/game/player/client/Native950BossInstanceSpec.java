package com.rs.game.player.client;

import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.util.function.Function;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * BOSSES foundation (C0 skeleton; instances fills): the immutable description of one boss's RS3 instance, built by the
 * boss module (FOUNDATION 2.10). Instances are free (DECISIONS #9), last {@code lifetimeMinutes} (default 60, wiki
 * "Instance") from creation, survive the owner leaving and the world tear-down (contents rebuilt by {@code onBuilt}),
 * and are rejoinable and joinable by name.
 *
 * <p>The builder requires a {@code Template.timed}, an arrival (source coordinates), an exit and a contents builder;
 * {@code maxPlayers >= 1}; {@code 0 <= timerMaxPlayers <= maxPlayers}; {@code lifetimeMinutes >= 1}.
 */
final class Native950BossInstanceSpec {
    private final String key;
    private final Native950Instances.Template template;
    private final WorldTile arrival, exit, grave;
    private final int maxPlayers, timerMaxPlayers, lifetimeMinutes;
    private final boolean hardModeAllowed, hardModeSoloOnly, practiceAllowed, spawnSpeeds, singleAttempt, localSolo, persistentGroup;
    private final int instanceStruct, instanceStructHard;
    private final Consumer<Native950BossInstances.Session> onBuilt;
    private final Function<Player,String> entryRefusal;
    private final Consumer<Player> onEntered;
    private final String music; // BOSSAUTH fronts: the arena's own track (null = the source region's)

    private Native950BossInstanceSpec(Builder b) {
        key = b.key; template = b.template; arrival = b.arrival; exit = b.exit; grave = b.grave;
        maxPlayers = b.maxPlayers; timerMaxPlayers = b.timerMaxPlayers; lifetimeMinutes = b.lifetimeMinutes;
        hardModeAllowed = b.hardModeAllowed; hardModeSoloOnly = b.hardModeSoloOnly; practiceAllowed = b.practiceAllowed;
        spawnSpeeds = b.spawnSpeeds; singleAttempt = b.singleAttempt; localSolo=b.localSolo;persistentGroup=b.persistentGroup; instanceStruct = b.instanceStruct; instanceStructHard = b.instanceStructHard;
        onBuilt = b.onBuilt; entryRefusal=b.entryRefusal; onEntered=b.onEntered;
        music = b.music; // BOSSAUTH fronts
    }

    static Builder builder(String key) { return new Builder(key); }

    static final class Builder {
        private final String key;
        private Native950Instances.Template template;
        private WorldTile arrival, exit, grave;
        private int maxPlayers = 1, timerMaxPlayers = 1, lifetimeMinutes = 60;
        private boolean hardModeAllowed, hardModeSoloOnly, practiceAllowed, spawnSpeeds, singleAttempt, localSolo, persistentGroup;
        private int instanceStruct = -1, instanceStructHard = -1;
        private Consumer<Native950BossInstances.Session> onBuilt;
        private Function<Player,String> entryRefusal=p->null;
        private Consumer<Player> onEntered=p->{};
        private String music; // BOSSAUTH fronts

        private Builder(String key) { this.key = key; }
        /** Local solo minigames have no expiry, joins, spawn-speed or practice controls. */
        Builder localSolo(){localSolo=true;maxPlayers=1;timerMaxPlayers=1;hardModeAllowed=false;practiceAllowed=false;spawnSpeeds=false;return this;}
        /** A rejoinable group dungeon ends when the run closes, with no hourly deadline. */
        Builder persistentGroup(){persistentGroup=true;return this;}
        /** Timed for boss rooms, local for solo wave minigames. */
        Builder template(Native950Instances.Template timedTemplate) { this.template = timedTemplate; return this; }
        /** Where entrants land (source coords). */
        Builder arrival(WorldTile source) { this.arrival = source == null ? null : new WorldTile(source); return this; }
        /** Where Exit/leave/expiry puts members (the entrance side). */
        Builder exit(WorldTile real) { this.exit = real == null ? null : new WorldTile(real); return this; }
        /** Wiki "Instance" table "Grave location". */
        Builder grave(WorldTile real) { this.grave = real == null ? null : new WorldTile(real); return this; }
        Builder maxPlayers(int n) { this.maxPlayers = n; return this; }
        Builder timerMaxPlayers(int n) { this.timerMaxPlayers = n; return this; }
        /** Default 60 (wiki "Instance"). */
        Builder lifetimeMinutes(int minutes) { this.lifetimeMinutes = minutes; return this; }
        Builder hardMode(boolean allowed, boolean soloOnly) { this.hardModeAllowed = allowed; this.hardModeSoloOnly = soloOnly; return this; }
        Builder practice(boolean allowed) { this.practiceAllowed = allowed; return this; }
        /** Standard/Fast/Fastest. */
        Builder spawnSpeeds(boolean supported) { this.spawnSpeeds = supported; return this; }
        /** AoD: "Each instance persists for one attempt". */
        Builder singleAttempt(boolean on) { this.singleAttempt = on; return this; }
        /** 1591 varp 5144 value (ENCOUNTERS.md 9.1). */
        Builder instanceStruct(int normal, int hard) { this.instanceStruct = normal; this.instanceStructHard = hard; return this; }
        /** BOSSAUTH fronts: the wiki "List of boss music" track the arena plays (by its music-catalogue name), for an arena whose
         *  source region also holds open-world map (Native950Session.bossMusic); null keeps the source region's music. */
        Builder music(String trackName) { this.music = trackName; return this; }
        /** Also re-run after a world tear-down. */
        Builder onBuilt(Consumer<Native950BossInstances.Session> spawnContents) { this.onBuilt = spawnContents; return this; }

        /** Rechecked for create, join and rejoin before admitting or replacing a session. */
        Builder entryRefusal(Function<Player,String> rule) { if(rule==null)throw new IllegalArgumentException("entry rule required");this.entryRefusal=rule;return this; }
        /** Runs once after actual admission and contents build; never on failed or duplicate admission. */
        Builder onEntered(Consumer<Player> action) { if(action==null)throw new IllegalArgumentException("entry action required");this.onEntered=action;return this; }

        Native950BossInstanceSpec build() {
            List<String> errors = new ArrayList<String>();
            if (key == null || key.isEmpty()) errors.add("a key");
            if (template == null) errors.add("a template");
            else if (localSolo?template.isTimed():!template.isTimed()) errors.add(localSolo?"a local template":"a timed template");
            if(localSolo&&persistentGroup)errors.add("persistent group and local solo are exclusive");
            if(localSolo&&(maxPlayers!=1||hardModeAllowed||practiceAllowed||spawnSpeeds))errors.add("local solo minigame settings");
            if (arrival == null) errors.add("an arrival tile");
            if (exit == null) errors.add("an exit tile");
            if (onBuilt == null) errors.add("an onBuilt contents builder");
            if (maxPlayers < 1) errors.add("maxPlayers >= 1 (" + maxPlayers + ")");
            if (timerMaxPlayers < 0 || timerMaxPlayers > maxPlayers) errors.add("0 <= timerMaxPlayers <= maxPlayers (" + timerMaxPlayers + ")");
            if (lifetimeMinutes < 1) errors.add("lifetimeMinutes >= 1 (" + lifetimeMinutes + ")");
            if (hardModeSoloOnly && !hardModeAllowed) errors.add("solo-only hard mode needs hard mode allowed");
            if (template != null && arrival != null && !mapsToEntry(template, arrival))
                errors.add("an arrival tile that maps to the timed template entry");
            if (!errors.isEmpty()) throw new IllegalArgumentException("Invalid boss instance spec " + key + ": needs " + errors);
            return new Native950BossInstanceSpec(this);
        }

        private static boolean mapsToEntry(Native950Instances.Template t, WorldTile source) {
            if (!t.hasLocalEntry()) return false;
            WorldTile entry = t.entry();
            for (Native950Instances.Copy c : t.copies()) {
                if (!c.contains(source)) continue;
                int chunkOffsetX = (source.getX() >> 3) - c.sourceChunkX;
                int chunkOffsetY = (source.getY() >> 3) - c.sourceChunkY;
                int[] rotated = com.rs.game.DynamicRegion.translate(source.getX() & 7, source.getY() & 7, c.rotation);
                int mappedX = ((c.destinationChunkX + chunkOffsetX) << 3) + rotated[0];
                int mappedY = ((c.destinationChunkY + chunkOffsetY) << 3) + rotated[1];
                return c.destinationPlane == entry.getPlane() && mappedX == entry.getX() && mappedY == entry.getY();
            }
            return false;
        }
    }

    boolean localSolo(){return localSolo;}
    boolean persistentGroup(){return persistentGroup;}
    String entryRefusal(Player p) { return entryRefusal.apply(p); }
    void entered(Player p) { onEntered.accept(p); }
    String key() { return key; }
    Native950Instances.Template template() { return template; }
    WorldTile arrival() { return new WorldTile(arrival); }
    WorldTile exit() { return new WorldTile(exit); }
    WorldTile grave() { return grave == null ? null : new WorldTile(grave); }
    int maxPlayers() { return maxPlayers; }
    int timerMaxPlayers() { return timerMaxPlayers; }
    int lifetimeMinutes() { return lifetimeMinutes; }
    /** The lifetime in boss-clock ticks (100 ticks per minute). */
    long lifetimeTicks() { return lifetimeMinutes * 100L; }
    boolean hardModeAllowed() { return hardModeAllowed; }
    boolean hardModeSoloOnly() { return hardModeSoloOnly; }
    boolean practiceAllowed() { return practiceAllowed; }
    boolean spawnSpeeds() { return spawnSpeeds; }
    boolean singleAttempt() { return singleAttempt; }
    int instanceStruct() { return instanceStruct; }
    String music() { return music; } // BOSSAUTH fronts
    int instanceStructHard() { return instanceStructHard; }
    Consumer<Native950BossInstances.Session> onBuilt() { return onBuilt; }
}
