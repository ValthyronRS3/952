package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * BOSSES10 rasial (module 150): Rasial, the First Necromancer (wiki "Rasial, the First Necromancer" revid 37182383,
 * "/Strategies" revid 37145543). Solo instance behind the Chamber doorway of Rasial's Citadel (127142 @ 861,1745,1),
 * a doorway shared with Hermod (split agreed in temp/bosses10/status/um-chamber-doorway.md: a registered Hermod module
 * owns the doorway options and forwards the Rasial choice to {@link #useObject}).
 *
 * <p>Tag-40 slot map: none used (kill count and records go through beasts struct 48464 / log 7577).
 */
final class Native950BRasial implements Native950BossModule {
    static final String KEY = "rasial";
    static final int RASIAL = 30165, SKELETON = 30166, ZOMBIE = 30167, GHOST = 30168, OBELISK = 30169, KHAREN = 30170;
    static final int DOORWAY = 127142, DOORWAY_EXIT = 127143, ALPHA_VS_OMEGA = 338;
    /** Cache placement of the doorway (7x1, rotation 0, region 3355). */
    static final WorldTile DOOR = new WorldTile(861, 1745, 1);
    /**
     * Kharen's ferry in Um (modern-area-npcs-950.tsv) and the citadel landing next to the gondola 126200 (859,1728,1): the
     * same deck tile Hermod's module uses when it owns Kharen (int-um), so the trip lands in one place either way.
     */
    static final WorldTile KHAREN_UM = new WorldTile(1080, 1810, 1), LANDING = new WorldTile(864, 1733, 1);
    /**
     * South of the doorway, in the antechamber (outside the instance): exit and grave "Near the doorway" (wiki "Instance"),
     * the same tile as Hermod's so both encounters of the shared doorway leave the player in one place (int-um).
     */
    static final WorldTile OUTSIDE = new WorldTile(864, 1743, 1);
    /** Just inside the doorway, the centre of the chamber ("Rasial spawns in the centre of the arena") and the stage. */
    static final WorldTile ARRIVAL = new WorldTile(864, 1747, 1), HOME = new WorldTile(864, 1760, 1), PERCH = new WorldTile(864, 1778, 1);
    /** Soul obelisks "to the sides of the arena". */
    static final WorldTile OBELISK_WEST = new WorldTile(855, 1760, 1), OBELISK_EAST = new WorldTile(873, 1760, 1);
    /** The chamber floor (cache clip map) and the whole battle area (doorway row + stage). */
    static final Native950BossAreas.Area FLOOR = Native950BossAreas.rect(853, 1746, 875, 1773, 1);
    static final Native950BossAreas.Area ARENA = Native950BossAreas.rect(852, 1745, 876, 1785, 1);

    final Map<Native950BossBattle, Native950BRasialEncounter> fights = new IdentityHashMap<Native950BossBattle, Native950BRasialEncounter>();
    /** BOSSAUTH citadel: the tick each instance's next Rasial spawns (the instance spawn speed after a kill). */
    private final Map<Native950BossInstances.Session, Long> respawnAt = new IdentityHashMap<Native950BossInstances.Session, Long>();

    /**
     * BOSSAUTH citadel: the cache's instance struct 47800 ("Rasial", 3387 max players 1) carries 3042 = 1 (the window's spawn
     * speed row is adjustable) and no 7433 (its practice row is shown), and the wiki "Instance" row for Rasial says "Solo mode
     * only" without the "Spawn speed selection not available" note the other fixed-speed bosses carry - so the encounter is
     * started from the 1591 instance window with spawn speed and practice mode, and Rasial respawns after the chosen speed.
     */
    private final Native950BossInstanceSpec spec = Native950BossInstanceSpec.builder(KEY)
        // the whole map square 3355 (chunks 104..111 x 216..223), every plane, rotation 0; local entry = ARRIVAL
        .template(Native950Instances.Template.timed(KEY, new WorldTile(32, 19, 1),
            new Native950Instances.Copy(104, 216, 8, 8, 0, 0, 0, 0, 0), new Native950Instances.Copy(104, 216, 8, 8, 1, 0, 0, 1, 0),
            new Native950Instances.Copy(104, 216, 8, 8, 2, 0, 0, 2, 0), new Native950Instances.Copy(104, 216, 8, 8, 3, 0, 0, 3, 0)))
        .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(1).timerMaxPlayers(1).spawnSpeeds(true).practice(true)
        .instanceStruct(47800, -1).entryRefusal(Native950BRasial::entryRefusal).onBuilt(this::build)
        .onEntered(Native950BRasial::entered).build();

    /** Hermod's "Rejoin last instance" returns to the encounter entered last; the window starts Rasial after the forward. */
    private static void entered(Player p) {
        Native950BossModule h = hermod();
        if (h instanceof Native950BHermod) ((Native950BHermod) h).rememberEntered(p, KEY);
    }

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{RASIAL, SKELETON, ZOMBIE, GHOST, OBELISK, KHAREN}; }
    public int[] objectIds() { return new int[]{DOORWAY, DOORWAY_EXIT}; }

    static String entryRefusal(Player p) {
        return Native950BossQuestGates.refusal(p, ALPHA_VS_OMEGA, "challenge Rasial, the First Necromancer");
    }

    void build(Native950BossInstances.Session s) {
        Native950BossBattle b = s.open(ARENA, Native950BossRandom.live());
        Native950BRasialEncounter e = new Native950BRasialEncounter(this, b);
        fights.put(b, e);
        b.setState(e);
        b.setScript(e);
        b.placeObject(DOORWAY_EXIT, 10, 0, DOOR, 0);
        b.spawn(RASIAL, HOME, e);
    }

    Native950BossInstances.Session session(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        return s != null && KEY.equals(s.key()) ? s : null;
    }

    Native950BRasialEncounter encounter(Player p) {
        Native950BossInstances.Session s = session(p);
        return s == null || s.battle() == null ? null : fights.get(s.battle());
    }

    static Native950BRasialEncounter of(Player p) {
        Native950BossModule m = Native950BossRegistry.module(KEY);
        return m instanceof Native950BRasial ? ((Native950BRasial) m).encounter(p) : null;
    }

    // ------------------------------------------------------------------ the shared Chamber doorway

    /**
     * The Chamber doorway serves Hermod and Rasial (status/um-chamber-doorway.md). While a Hermod module is registered it
     * owns every doorway option: Enter offers "Hermod, the Spirit of War" / "Rasial, the First Necromancer" once Alpha vs
     * Omega is satisfied and forwards the Rasial choice here as option 1; Rejoin last instance forwards option 3 when this
     * player's last doorway encounter was Rasial (or Hermod has none). Join instance stays Hermod's (Rasial is solo-only).
     * Without a Hermod module, this module claims Enter/Join/Rejoin itself and Enter goes straight to Rasial.
     */
    static Native950BossModule hermod() {
        for (Native950BossModule m : Native950BossRegistry.modules()) if (m != null && m.key() != null && m.key().startsWith("hermod")) return m;
        return null;
    }

    private static boolean at(WorldTile t, WorldTile at) {
        return t != null && t.getX() == at.getX() && t.getY() == at.getY() && t.getPlane() == at.getPlane();
    }

    private boolean insideDoor(Player p, WorldObject o) {
        Native950BossInstances.Session s = session(p);
        return s != null && at(o, s.instance().tileOf(DOOR));
    }

    private static boolean outsideDoor(WorldObject o, int option) {
        return o.getId() == DOORWAY && at(o, DOOR) && option >= 1 && option <= 3;
    }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        if (o.getId() == DOORWAY_EXIT || o.getId() == DOORWAY && insideDoor(p, o)) return option == 1 && insideDoor(p, o);
        return outsideDoor(o, option) && hermod() == null;
    }

    public void useObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return;
        if ((o.getId() == DOORWAY_EXIT || o.getId() == DOORWAY) && insideDoor(p, o)) { if (option == 1) leave(p); return; }
        if (!outsideDoor(o, option)) return;                        // a Hermod forward or our own claim
        if (option == 1) enter(p);
        else if (option == 2) p.sendMessage("Rasial, the First Necromancer is a solo-only encounter.");
        else if (!Native950BossInstances.rejoin(p, KEY)) p.sendMessage("You do not have an instance to rejoin.");
    }

    /** BOSSAUTH citadel: the retail instance window 1591 for struct 47800 (spawn speed, practice; solo). */
    void enter(Player p) {
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance before starting another encounter."); return; }
        String refusal = entryRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        Native950BossInstanceUi.open(p, spec, () -> entryRefusal(p));
    }

    // ------------------------------------------------------------------ respawn (BOSSAUTH citadel)

    /** Instance spawn speed (Settings.spawnSpeed 0/1/2) -> ticks (wiki "Instance": 72 s / 50 s / 27 s). */
    static int respawnTicks(int spawnSpeed) {
        Native950BossAttacks a = Native950BRasialEncounter.A;
        return a.constant(spawnSpeed == 2 ? "respawnFastest" : spawnSpeed == 1 ? "respawnFast" : "respawnStandard");
    }

    /** Called by the encounter when Rasial dies: the next Rasial appears after the instance's spawn speed. */
    void died(Native950BossInstances.Session s) {
        if (s == null || s.instance().released() || s.expired()) return;
        respawnAt.put(s, Native950BossClock.now() + respawnTicks(s.settings().spawnSpeed));
    }

    /** The tick the next Rasial spawns in this session, or -1 (tests, describe). */
    long respawnTick(Native950BossInstances.Session s) { Long t = s == null ? null : respawnAt.get(s); return t == null ? -1 : t; }

    void leave(Player p) {
        Native950BossInstances.leave(p);
    }

    // ------------------------------------------------------------------ Kharen (only while no Hermod module owns her)

    public boolean handlesNpc(Player p, NPC n, int option) {
        return n != null && n.getId() == KHAREN && option == 3 && at(n, KHAREN_UM) && hermod() == null;
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        p.setNextWorldTile(new WorldTile(LANDING));
        p.sendMessage("Kharen ferries you up to Rasial's Citadel.");
    }

    // ------------------------------------------------------------------ lifecycle, death policy, tools

    public WorldTile graveTile(Player p) { return session(p) == null ? null : new WorldTile(OUTSIDE); }
    /** BOSSAUTH citadel: "The First Necromancer" (track 1571, wiki: unlocked when "Rasial ... attacks you") inside his instance. */
    public int musicTrack(Player p) { return session(p) == null ? -1 : Native950BRasialEncounter.A.constant("musicTrack"); }
    public void worldTick() {
        long now = Native950BossClock.now();
        for (java.util.Iterator<Map.Entry<Native950BossInstances.Session, Long>> it = respawnAt.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Native950BossInstances.Session, Long> e = it.next();
            Native950BossInstances.Session s = e.getKey();
            if (s.instance().released() || s.expired()) { it.remove(); continue; }
            if (now < e.getValue()) continue;
            it.remove();
            build(s);                                                   // a fresh battle: phase 1, full life points
        }
        fights.keySet().removeIf(Native950BossBattle::closed);
    }
    public void worldCleared() { fights.clear(); respawnAt.clear(); }
    public WorldTile portalDestination() { return new WorldTile(OUTSIDE); }
    public WorldTile devTile() { return new WorldTile(OUTSIDE); }
    public String describe(Player p) { Native950BRasialEncounter e = encounter(p); return e == null ? "no Rasial encounter" : e.describe(); }

    // ------------------------------------------------------------------ live-check preview of the visuals (v-rasial)

    static {
        try { Native950BossDevCommand.register("rasialfx", Native950BRasial::preview); }
        catch (IllegalStateException alreadyRegistered) { /* one registration per class loader */ }
    }

    /** {@code ;;nxt boss rasialfx <set>}: replays one attack's graphics/projectile on the player's live Rasial, no damage. */
    static String preview(Player p, String[] args) {
        Native950BRasialEncounter e = of(p);
        if (e == null) return "Enter Rasial's instance first (;;nxt boss rasial tp, then the Chamber doorway).";
        return e.preview(p, args == null || args.length == 0 ? "" : args[0]);
    }

    public void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/bosses/" + KEY + "/pins.properties");
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        for (WorldTile t : new WorldTile[]{HOME, PERCH, ARRIVAL, OBELISK_WEST, OBELISK_EAST, OUTSIDE, LANDING})
            if (!Native950BossAreas.floorFree(t, 1)) throw new IllegalStateException("Rasial's Citadel tile blocked " + t);
    }
}
