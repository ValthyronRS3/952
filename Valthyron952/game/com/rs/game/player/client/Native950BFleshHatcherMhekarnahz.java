package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * BOSSES10 (module 144): Flesh-hatcher Mhekarnahz, the solo-together stalker boss of the Wilderness resource dungeon
 * (wiki "Flesh-hatcher Mhekarnahz" revid 37152422, "/Strategies" 37088392; dossier temp/bosses10/status/mhekarnahz-dossier.md).
 *
 * <p><b>Access.</b> The mysterious entrance 134744 in the eastern level-30 Wilderness (3354,3757) needs level 40
 * Dungeoneering; Enter/Public encounter walk into the shared dungeon (regions 10335/10336, not part of the Wilderness and
 * independent of the Daemonheim floors in {@code Native950Dungeoneering}), Private encounter starts a free instance of the two
 * whole regions (instance struct 922). The raised arrival platform is safe; the one-way ledge 134746 starts the fight.
 *
 * <p><b>Solo-together.</b> "each player is assigned an individual instance of the boss with its own life points": every
 * player who jumps down gets their own {@link Native950BFleshHatcherMhekarnahzEncounter} battle with their own boss,
 * minions and corpse, visible only to them ({@link #visible}); other players' damage is refused.
 *
 * <p><b>Lair battle.</b> One persistent battle per dungeon copy (the public map, or each instance session's current battle)
 * owns the reward-platform "Leave" portal 134748, which the static map does not place.
 *
 * <p><b>Saved state (tag 40, budget 64).</b> No module slots; the framework uses slot 15 for KC/personal best and tag 26
 * (Beasts struct 52661) for the kill count, tag 41 for the corpse loot container.
 */
final class Native950BFleshHatcherMhekarnahz implements Native950BossModule {
    static final String KEY = "flesh-hatcher-mhekarnahz";
    static final int BOSS = 30823, CORPSE = 32508, SEEKER = 32509, SAC = 32510;
    static final int ENTRANCE = 134744, EXIT = 134745, LEDGE = 134746, LEAVE_PORTAL = 134748;

    /** Cache placement of the Wilderness entrance (rot 3, footprint 3354-3356 x 3757-3758). */
    static final WorldTile ENTRANCE_TILE = new WorldTile(3354, 3757, 0);
    /** APPROXIMATED (APX-mhek-tiles): the free tile south of the entrance footprint. */
    static final WorldTile OUTSIDE = new WorldTile(3355, 3756, 0);
    static final WorldTile EXIT_TILE = new WorldTile(2591, 6150, 0);
    /** APPROXIMATED (APX-mhek-tiles): first free corridor tile north of the exit loc (cache clip map). */
    static final WorldTile ARRIVAL = new WorldTile(2592, 6153, 0);
    static final WorldTile LEDGE_TILE = new WorldTile(2592, 6164, 0);
    /** APPROXIMATED (APX-mhek-tiles): the first arena tile below the ledge gap at 2592,6165. */
    static final WorldTile LANDING = new WorldTile(2592, 6166, 0);
    /** APPROXIMATED (APX-mhek-tiles): the reward portal returns to the arrival platform next to the ledge. */
    static final WorldTile LEDGE_TOP = new WorldTile(2592, 6162, 0);
    /** South-west tile of the 5x5 boss marker loc 134739 at the arena centre (cache). */
    static final WorldTile HOME = new WorldTile(2590, 6175, 0);
    /** APPROXIMATED (APX-mhek-tiles): reward platform (walls x 2584-2597, y 6104-6117). */
    static final WorldTile PLATFORM = new WorldTile(2594, 6107, 0);
    static final WorldTile CORPSE_TILE = new WorldTile(2589, 6110, 0);
    /** Wiki object-map pin of the reward portal (the pins of 134747/134748 are swapped on the wiki; the cache places 134747 behind the boss). */
    static final WorldTile PORTAL_TILE = new WorldTile(2587, 6106, 0);

    /** Arena interior (cache clip map: walls x 2580/2605, y 6165/6189). */
    static final int ARENA_X1 = 2581, ARENA_Y1 = 6166, ARENA_X2 = 2604, ARENA_Y2 = 6188;
    static final Native950BossAreas.Area ARENA = Native950BossAreas.rect(ARENA_X1, ARENA_Y1, ARENA_X2, ARENA_Y2, 0);
    static final Native950BossAreas.Area PLATFORM_AREA = Native950BossAreas.rect(2586, 6105, 2596, 6116, 0);
    static final Native950BossAreas.Area FIGHT = Native950BossAreas.union(ARENA, PLATFORM_AREA);
    static final Native950BossAreas.Area DUNGEON = Native950BossAreas.rect(2560, 6080, 2623, 6207, 0);

    static final String REQUIREMENT = "You must have level 40 Dungeoneering.";

    private static final Native950BossEntrances.Entrance[] ENTRANCES = {
        new Native950BossEntrances.Entrance(ENTRANCE, ENTRANCE_TILE,
            new String[]{"Enter", "Public encounter", "Private encounter", "Join private encounter", "Rejoin last private encounter"},
            new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.ENTER_PUBLIC, Native950BossEntrances.Kind.ENTER_PUBLIC,
                Native950BossEntrances.Kind.START_PRIVATE, Native950BossEntrances.Kind.JOIN_PRIVATE, Native950BossEntrances.Kind.REJOIN_PRIVATE}) };

    final Map<Player, Native950BFleshHatcherMhekarnahzEncounter> fights = new IdentityHashMap<Player, Native950BFleshHatcherMhekarnahzEncounter>();
    /** Per-viewer NPCs (boss copy, minions, corpse) -> the only player who sees them. */
    final Map<NPC, Player> owners = new IdentityHashMap<NPC, Player>();
    Native950BossBattle publicLair;
    final Native950BossInstanceSpec spec;

    Native950BFleshHatcherMhekarnahz() {
        spec = Native950BossInstanceSpec.builder(KEY)
            .template(Native950Instances.Template.timed(KEY, new WorldTile(ARRIVAL.getX() - 2560, ARRIVAL.getY() - 6080, 0),
                Native950Instances.Copy.extended(320, 760, 8, 16, 0, 0, 0, 0, 0),
                Native950Instances.Copy.extended(320, 760, 8, 16, 1, 0, 0, 1, 0),
                Native950Instances.Copy.extended(320, 760, 8, 16, 2, 0, 0, 2, 0)))
            .arrival(ARRIVAL).exit(OUTSIDE).maxPlayers(10).timerMaxPlayers(10).instanceStruct(922, -1)
            .entryRefusal(Native950BFleshHatcherMhekarnahz::requirement)
            .onBuilt(this::buildInstance).build();
        // VISUALS pass live checks: ;;nxt boss mhek <attack> fires that attack of the player's own fight now.
        Native950BossDevCommand.unregister(DEV_COMMAND);
        Native950BossDevCommand.register(DEV_COMMAND, this::devAttack);
    }

    static final String DEV_COMMAND = "mhek";

    /** {@code ;;nxt boss mhek auto|square|inner|middle|outer|series|minions}: the attack with its visuals, from the next tick. */
    String devAttack(Player p, String[] args) {
        Native950BFleshHatcherMhekarnahzEncounter e = p == null ? null : fight(p);
        String what = args == null || args.length == 0 ? "" : args[0].trim().toLowerCase(java.util.Locale.ROOT);
        String usage = "Usage: ;;nxt boss mhek auto|square|inner|middle|outer|series|minions (jump down the ledge first).";
        if (e == null || e.complete || e.fight == null) return usage;
        if (e.minionPhase) return "Mhekarnahz: kill the minions first (the boss is immune).";
        e.series.clear();
        switch (what) {
            case "auto": e.auto(); break;
            case "square": e.square(); break;
            case "inner": e.zone(Native950BFleshHatcherMhekarnahzEncounter.INNER); break;
            case "middle": e.zone(Native950BFleshHatcherMhekarnahzEncounter.MIDDLE); break;
            case "outer": e.zone(Native950BFleshHatcherMhekarnahzEncounter.OUTER); break;
            case "series": e.rotation.autos = e.attacks().constant("autosPerSpecial"); e.rotation.special = 1; e.fight.setNextAttack(0); break;
            case "minions": e.minions(); break;
            default: return usage;
        }
        e.lastAction = what;
        return "Mhekarnahz: " + what + " (visuals: status/v-mhekarnahz-report.md).";
    }

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{BOSS, CORPSE, SEEKER, SAC}; }
    public int[] objectIds() { return new int[]{ENTRANCE, EXIT, LEDGE, LEAVE_PORTAL}; }

    public void verifyCacheBindings() {
        Native950QuestPinFile.verify(Native950BossDataTable.path(KEY, "pins.properties"));
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        Native950BossDropTables.verify(KEY);
        Native950BossEntrances.verify(ENTRANCES);
        Native950BossAttacks.load(KEY);
        for (Object[] loc : new Object[][]{{EXIT, EXIT_TILE}, {LEDGE, LEDGE_TILE}}) {
            WorldTile at = (WorldTile) loc[1];
            World.getRegion(at.getRegionId(), true);
            WorldObject live = null;
            for (int slot = 0; slot < 4 && live == null; slot++) {
                WorldObject candidate = World.getObjectWithSlot(at, slot);
                if (candidate != null && candidate.getId() == (Integer) loc[0]) live = candidate;
            }
            if (live == null)
                throw new IllegalStateException("Flesh-hatcher Mhekarnahz dungeon loc " + loc[0] + " is not placed at " + at);
        }
    }

    // ------------------------------------------------------------------ requirements and routes

    static String requirement(Player p) {
        return p.getSkills().getLevelForXp(Skills.DUNGEONEERING) < 40 ? REQUIREMENT : null;
    }

    /** This module's instance session of p, or null (public dungeon). */
    static Native950BossInstances.Session session(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        return s != null && KEY.equals(s.key()) ? s : null;
    }

    static WorldTile source(Player p, WorldTile t) {
        Native950BossInstances.Session s = session(p);
        return s == null ? new WorldTile(t) : Native950BossAreas.sourceOf(s.instance(), t);
    }

    private static boolean at(WorldTile t, WorldTile expected) {
        return t != null && t.getX() == expected.getX() && t.getY() == expected.getY() && t.getPlane() == expected.getPlane();
    }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        switch (o.getId()) {
            case ENTRANCE: return Native950BossEntrances.accepts(this, ENTRANCES, p, o, option);
            case EXIT: return option == 1 && at(source(p, o), EXIT_TILE);
            case LEDGE: return option == 1 && at(source(p, o), LEDGE_TILE);
            case LEAVE_PORTAL: return option == 1 && at(source(p, o), PORTAL_TILE);
            default: return false;
        }
    }

    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        switch (o.getId()) {
            case ENTRANCE:
                Native950BossEntrances.use(this, ENTRANCES, p, o, option, spec,
                    (pl, kind) -> requirement(pl), (pl, via) -> enterPublic(pl));
                return;
            case EXIT: exit(p); return;
            case LEDGE: jump(p); return;
            case LEAVE_PORTAL: Native950BFleshHatcherMhekarnahzRewards.leavePortal(this, p); return;
            default:
        }
    }

    void enterPublic(Player p) {
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance first."); return; }
        ensurePublicLair();
        p.setNextWorldTile(new WorldTile(ARRIVAL));
    }

    void exit(Player p) {
        close(p);
        if (Native950BossInstances.leave(p)) return;
        p.setNextWorldTile(new WorldTile(OUTSIDE));
    }

    Native950BossBattle ensurePublicLair() {
        if (publicLair == null || publicLair.closed()) {
            publicLair = Native950BossBattle.open(this, bossKey(), null, DUNGEON, Native950BossRandom.live());
            publicLair.placeObject(LEAVE_PORTAL, 10, 0, PORTAL_TILE, 0);
        }
        return publicLair;
    }

    void buildInstance(Native950BossInstances.Session s) {
        Native950BossBattle lair = s.open(DUNGEON, Native950BossRandom.live());
        lair.placeObject(LEAVE_PORTAL, 10, 0, PORTAL_TILE, 0);
    }

    /** The one-way ledge: unclaimed loot opens the reward choice first (wiki "Ledge"), otherwise the player's own fight starts. */
    void jump(Player p) {
        Native950BFleshHatcherMhekarnahzEncounter current = fights.get(p);
        if (current != null && !current.battle.closed()) return;
        if (!Native950BossRewardContainers.contents(p, KEY).isEmpty()) { Native950BFleshHatcherMhekarnahzRewards.menu(p); return; }
        String refusal = requirement(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        Native950BossInstances.Session s = session(p);
        if (s == null) ensurePublicLair();
        else if (s.expired()) { p.sendMessage("This arena has now expired and no further bosses will spawn."); return; }
        Native950BossBattle b = Native950BossBattle.open(this, bossKey(), s, FIGHT, Native950BossRandom.live());
        Native950BFleshHatcherMhekarnahzEncounter e = new Native950BFleshHatcherMhekarnahzEncounter(this, b, p);
        fights.put(p, e);
        try {
            e.start();
        } catch (RuntimeException | Error failure) {
            fights.remove(p);
            b.close();
            throw failure;
        }
    }

    /** Ends p's fight (if any); loot already in the corpse container stays claimable from the ledge. */
    void close(Player p) {
        Native950BFleshHatcherMhekarnahzEncounter e = fights.get(p);
        if (e != null) e.close();
    }

    Native950BFleshHatcherMhekarnahzEncounter fight(Player p) {
        Native950BFleshHatcherMhekarnahzEncounter e = fights.get(p);
        return e == null || e.battle.closed() ? null : e;
    }

    // ------------------------------------------------------------------ per-viewer NPCs

    public boolean visible(Player viewer, NPC n) {
        Player owner = owners.get(n);
        return owner == null || owner == viewer;
    }

    public String attackRefusal(Player p, NPC n) {
        Player owner = owners.get(n);
        return owner != null && owner != p ? "That is another adventurer's encounter." : null;
    }

    public boolean handlesNpc(Player p, NPC n, int option) {
        return n != null && n.getId() == CORPSE && option == 1 && owners.get(n) == p;
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        Native950BFleshHatcherMhekarnahzRewards.menu(p);
    }

    // ------------------------------------------------------------------ lifecycle

    public void onLogout(Player p) { close(p); }

    public void onPlayerDeath(Player p) {
        Native950BFleshHatcherMhekarnahzEncounter e = fight(p);
        if (e != null) e.playerLost();
    }

    /** A player who logged out inside the public arena or reward platform wakes on the arrival platform (their fight ended). */
    public void onLogin(Player p) {
        if (Native950Instances.of(p) != null || !DUNGEON.contains(p)) return;
        ensurePublicLair();
        if (FIGHT.contains(p) && fight(p) == null) p.setNextWorldTile(new WorldTile(ARRIVAL));
    }

    public void worldTick() {
        for (Native950BFleshHatcherMhekarnahzEncounter e : new ArrayList<Native950BFleshHatcherMhekarnahzEncounter>(fights.values())) {
            if (e.battle.closed()) { e.forget(); continue; }
            e.sweep();
        }
    }

    public void worldCleared() {
        fights.clear();
        owners.clear();
        publicLair = null;
    }

    public WorldTile portalDestination() { return new WorldTile(OUTSIDE); }
    public WorldTile devTile() { return new WorldTile(OUTSIDE); }

    public String describe(Player p) {
        Native950BFleshHatcherMhekarnahzEncounter e = fight(p);
        return "fights=" + fights.size() + " owned=" + owners.size() + (e == null ? " (no fight)" : " " + e.describe())
            + " loot=" + Native950BossRewardContainers.contents(p, KEY).size();
    }
}
