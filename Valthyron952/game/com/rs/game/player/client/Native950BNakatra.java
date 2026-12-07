package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Nakatra, Devourer Eternal - the third and final boss of the Sanctum of Rebirth (module 148, key {@code nakatra}).
 * Dossier: temp/bosses10/status/nakatra-dossier.md. This module owns only Nakatra's section of the Sanctum: the
 * platform before her arena (where "Returning to the dungeon continues from"), the arena, the Shadowsands and the
 * north platform with the treasure chest and the portal out. The Sanctum hub (gondola, entrance, outside chest, saved run)
 * belongs to the kezalam module ({@link Native950BKezalam}, {@link Native950BKezalamSanctum}): Nakatra is reached only by
 * continuing a run whose saved stage is "Nakatra next" ({@link #continueRun}, called from Kezalam's inside treasure or the
 * entrance), never directly; her kill completes the dungeon, resets the run and unlocks hard mode.
 *
 * <p>Tag-40 slots: none of its own (14 = pet ownership and 15 = kill counts / records, framework slots). The hard-mode
 * unlock is the normal kill count ("hard mode requires a clear in normal mode").
 */
final class Native950BNakatra implements Native950BossModule {
    static final String KEY = "nakatra";
    static final int NAKATRA = 31103, NAKATRA_HARD = 31111, NEFTHYS = 31104, NEFTHYS_HARD = 31112, HEALER = 31096, VOLATILE = 31097,
        AVATAR = 31105, FELINE = 31106, GORILLA = 31107, SOUL_STORM = 31108, SOUL_FRAGMENT = 31109, MEKHAT = 31136;
    static final int GAP = 130678, STREAM = 130675, CHEST_INSIDE = 130664, PORTAL = 130677;
    static final int DEATH_AND_DEVOURERS = 57123;
    /** Source tiles (cache map, plane 1 of region 22549 / plane 0 of region 22551). */
    static final WorldTile ARRIVAL = new WorldTile(5663, 1326, 1), GAP_TILE = new WorldTile(5663, 1351, 1), STREAM_TILE = new WorldTile(5663, 1322, 1),
        ARENA_LANDING = new WorldTile(5663, 1357, 1), CHEST_TILE = new WorldTile(5662, 1387, 1), PORTAL_TILE = new WorldTile(5663, 1397, 1),
        MEKHAT_TILE = new WorldTile(5664, 1390, 1), NORTH_EDGE = new WorldTile(5663, 1382, 1);
    /** Beside the Sanctum of Rebirth entrance (130744 at 1007,9632,0): exit, rescue and grave. */
    static final WorldTile OUTSIDE = new WorldTile(1010, 9630, 0);
    static final Native950BossAreas.Area MAIN = Native950BossAreas.rect(5650, 1356, 5676, 1382, 1);
    static final Native950BossAreas.Area NORTH = Native950BossAreas.rect(5649, 1383, 5677, 1401, 1);
    static final Native950BossAreas.Area SANDS = Native950BossAreas.rect(5653, 1488, 5685, 1511, 0);
    static final Native950BossAreas.Area PLATFORM = Native950BossAreas.rect(5649, 1320, 5677, 1354, 1);
    static final Native950BossAreas.Area ARENA = Native950BossAreas.union(MAIN, NORTH, SANDS);

    final Map<Native950BossBattle, Native950BNakatraFight> fights = new IdentityHashMap<Native950BossBattle, Native950BNakatraFight>();
    /** Per-player Shadowsands NPCs (soul storms, feline akhs, soul fragments) and their owner. */
    final Map<NPC, Player> owners = new IdentityHashMap<NPC, Player>();
    final Native950BossInstanceSpec spec;

    Native950BNakatra() {
        Native950BNakatraVisuals.init();   // ;;nxt boss nakatra-step (live visual check)
        // Per-player Barrage hieroglyphs: the cache multilocs 130697..130705 transform on varbits 55758..55766 (dossier 2).
        for (int i = 0; i < Native950BNakatraGeometry.FLOOR_GLYPH_LOCS.length; i++)
            Native950BossLairState.register(KEY, Native950BNakatraGeometry.FLOOR_GLYPH_LOCS[i], Native950BNakatraGeometry.FLOOR_GLYPH_VARBITS[i], Native950BNakatra::floorChild, false, 0);
        for (int i = 0; i < Native950BNakatraGeometry.DISPLAY_GLYPH_LOCS.length; i++)
            Native950BossLairState.register(KEY, Native950BNakatraGeometry.DISPLAY_GLYPH_LOCS[i], Native950BNakatraGeometry.DISPLAY_GLYPH_VARBITS[i], Native950BNakatra::displayChild, false, 0);
        // BOSSAUTH sanctum: the Shadowsands (source plane 0 of region 22551) is copied onto the instance's plane 1, the plane
        // of Nakatra's arena. Players dragged into the sands are still in the fight (the wiki: the encounter continues while
        // they escape); on another plane the framework saw no live member once everyone was dragged and reset Nakatra's
        // damage ledger, participants and kill clock (Native950BossCombat.resetIfEmpty), losing KC/loot eligibility and the
        // completion time. Source coordinates are unchanged (tileOf/sourceOf map the plane through the copy).
        spec = Native950BossInstanceSpec.builder(KEY)
            .template(Native950Instances.Template.timed(KEY, new WorldTile(31, 14, 1),
                Native950Instances.Copy.extended(704, 164, 8, 12, 1, 0, 0, 1, 0),
                Native950Instances.Copy.extended(706, 186, 6, 4, 0, 0, 12, 1, 0)))
            .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE)
            .maxPlayers(4).timerMaxPlayers(4).spawnSpeeds(false).practice(false).hardMode(true, false)
            .entryRefusal(this::entryRefusal)
            .onBuilt(this::built).build();
    }

    static Integer floorChild(int value) { return value < Native950BNakatraGeometry.FLOOR_CHILDREN.length ? Native950BNakatraGeometry.FLOOR_CHILDREN[value] : -1; }
    static Integer displayChild(int value) { return value < Native950BNakatraGeometry.DISPLAY_CHILDREN.length ? Native950BNakatraGeometry.DISPLAY_CHILDREN[value] : -1; }

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{NAKATRA, NAKATRA_HARD, NEFTHYS, NEFTHYS_HARD, HEALER, VOLATILE, AVATAR, FELINE, GORILLA, SOUL_STORM, SOUL_FRAGMENT, MEKHAT}; }
    public int[] objectIds() { return new int[]{GAP, STREAM, CHEST_INSIDE, PORTAL}; }

    // ------------------------------------------------------------------ instance
    String entryRefusal(Player p) { return null; } // Necromancy! and Soul Searching: satisfied until native (DECISIONS #2; no 950 quest key)

    void built(Native950BossInstances.Session s) {
        Native950BossBattle battle = s.open(ARENA, Native950BossRandom.live());
        battle.setLootPolicy(Native950BNakatraRewards.policy());
        Native950BNakatraFight fight = new Native950BNakatraFight(this, battle);
        fights.put(battle, fight);
        fight.build();
    }

    /** A new instance on the platform before Nakatra's arena (the run's continuation). Hard mode needs a normal clear. */
    static boolean start(Player p, boolean hard) {
        Native950BNakatra m = self();
        if (m == null || p == null) return false;
        if (hard && !hardUnlocked(p)) { p.sendMessage("You must defeat Nakatra, Devourer Eternal in normal mode before attempting hard mode."); return false; }
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance first."); return false; }
        Native950BossInstances.Settings settings = new Native950BossInstances.Settings();
        settings.hardMode = hard;
        return Native950BossInstances.create(p, m.spec, settings) != null;
    }

    static boolean hardUnlocked(Player p) { return Native950BossKillCount.kills(p, KEY) > 0; }

    static Native950BNakatra self() { Native950BossModule m = Native950BossRegistry.module(KEY); return m instanceof Native950BNakatra ? (Native950BNakatra) m : null; }

    static Native950BNakatraFight fightOf(Player p) {
        Native950BNakatra m = self();
        if (m == null || p == null) return null;
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || !KEY.equals(s.key()) || s.battle() == null) return null;
        Native950BNakatraFight f = m.fights.get(s.battle());
        return f != null && f.states.containsKey(p) ? f : null;
    }

    static Native950BNakatraFight sessionFight(Player p) {
        Native950BNakatra m = self();
        Native950BossInstances.Session s = p == null ? null : Native950BossInstances.of(p);
        return m == null || s == null || !KEY.equals(s.key()) || s.battle() == null ? null : m.fights.get(s.battle());
    }

    WorldTile source(Player p, WorldTile t) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        return s != null && KEY.equals(s.key()) ? Native950BossAreas.sourceOf(s.instance(), t) : null;
    }

    static boolean at(WorldTile t, WorldTile expected) {
        return t != null && expected != null && t.getX() == expected.getX() && t.getY() == expected.getY() && t.getPlane() == expected.getPlane();
    }

    // ------------------------------------------------------------------ objects
    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        switch (o.getId()) {
            case GAP: return option == 1 && at(source(p, o), GAP_TILE);
            case STREAM: return option == 2 && at(source(p, o), STREAM_TILE);
            case CHEST_INSIDE: { Native950BNakatraFight f = sessionFight(p); return option == 1 && f != null && f.chest != null && f.chest.live() && same(f.chest.object(), o); }
            case PORTAL: { Native950BNakatraFight f = sessionFight(p); return option == 2 && f != null && f.portal != null && f.portal.live() && same(f.portal.object(), o); }
            default: return false;
        }
    }

    static boolean same(WorldObject a, WorldObject b) { return a != null && b != null && a.getId() == b.getId() && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane(); }

    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        switch (o.getId()) {
            case GAP: cross(p); return;
            case STREAM: case PORTAL: Native950BossInstances.leave(p); return;
            case CHEST_INSIDE: claim(p); return;
            default:
        }
    }

    /**
     * The run continues on the platform before Nakatra's arena, in the mode the run was started in ("Players can choose
     * between normal and hard mode prior to starting a run"). Only a saved stage "Nakatra next" gets here.
     */
    static boolean continueRun(Player p) {
        if (p == null) return false;
        if (Native950BKezalamSanctum.stage(p) != Native950BKezalamSanctum.STAGE_NAKATRA) { p.sendMessage("You have not reached Nakatra's arena in your current run."); return false; }
        return start(p, Native950BKezalamSanctum.mode(p) == Native950BKezalamSanctum.MODE_HARD);
    }

    /**
     * A member of the same Kezalam kill already opened Nakatra's instance for this run (created after that run's Kezalam
     * instance {@code since}, same mode, fight not over): join it so the group continues together.
     */
    static boolean joinParty(Player p, Player member, long since) {
        Native950BNakatra m = self();
        if (m == null || p == null || member == null || Native950BKezalamSanctum.stage(p) != Native950BKezalamSanctum.STAGE_NAKATRA) return false;
        Native950BossInstances.Session s = Native950BossInstances.owned(member.getUsername(), KEY);
        if (s == null || s.expired() || s.createdTick() < since || s.battle() == null) return false;
        if (s.settings().hardMode != (Native950BKezalamSanctum.mode(p) == Native950BKezalamSanctum.MODE_HARD)) return false;
        Native950BNakatraFight f = m.fights.get(s.battle());
        return f != null && !f.complete && Native950BossInstances.join(p, KEY, member.getUsername());
    }

    /** The gap into the arena: crossing starts (or joins) the attempt. */
    void cross(Player p) {
        Native950BNakatraFight f = sessionFight(p);
        if (f == null) return;
        if (f.complete) { p.sendMessage("Nakatra has already been defeated."); return; }
        p.setNextWorldTile(f.tile(ARENA_LANDING));
        f.admit(p);
    }

    void claim(Player p) {
        // Inspecting the treasure here means the chest outside need not be searched before the next run.
        Native950BKezalamSanctum.setFlag(p, Native950BKezalamSanctum.FLAG_OUTSIDE_PENDING, false);
        if (Native950BossRewardContainers.contents(p, KEY).isEmpty()) { p.sendMessage("The chest is empty."); return; }
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Sanctum of Rebirth Treasure", "Take the loot.", "Bank the loot.", "Leave it."); }
            public void run(int face, int component) {
                end();
                if (component == OPTION_1) Native950BossRewardContainers.claimAvailable(p, KEY, Native950BossLoot.Destination.BACKPACK);
                else if (component == OPTION_2) Native950BossRewardContainers.claimAvailable(p, KEY, Native950BossLoot.Destination.BANK);
            }
            public void finish() { }
        });
    }

    // ------------------------------------------------------------------ Shadowsands NPCs
    public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || option != 1) return false;
        return (n.getId() == SOUL_STORM || n.getId() == SOUL_FRAGMENT) && owners.get(n) == p;
    }
    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        Native950BNakatraFight f = fightOf(p);
        if (f == null) return;
        if (n.getId() == SOUL_STORM) f.release(p, n); else f.recover(p, n);
    }
    /** "a soul storm for each player"; a player's own fragments and akhs. */
    public boolean visible(Player viewer, NPC n) {
        if (n == null) return true;
        int id = n.getId();
        if (id != SOUL_STORM && id != SOUL_FRAGMENT) return true;
        Player owner = owners.get(n);
        return owner == null || owner == viewer;
    }

    // ------------------------------------------------------------------ completion
    /** Kill messages (transcript "Finishing the encounter"); called from the fight before the framework pays KC. */
    void completed(Player p, boolean hard, long ticks) {
        int before = hard ? Native950BossKillCount.hardModeKills(p, KEY) : Native950BossKillCount.kills(p, KEY);
        if (!hard && Native950BossKillCount.kills(p, KEY) == 0) p.sendMessage("<col=00FF00>You have unlocked access to the hard mode encounter.</col>");
        long best = Native950BossKillCount.bestTicks(p, KEY, hard);
        String time = clock(ticks);
        if (best < 0) p.sendMessage("<col=F8D918>Completion Time: " + time + " - New Personal Record!</col>");
        else if (ticks < best) p.sendMessage("<col=F8D918>Completion Time: " + time + " - New Personal Record! An improvement of " + clock(best - ticks) + "!</col>");
        else p.sendMessage("<col=2DBA14>Completion Time:</col> " + time);
        p.sendMessage(hard ? "Congratulations. You have completed the Boss Dungeon: The Sanctum of Rebirth (hard mode)." : "Congratulations. You have completed the Boss Dungeon: The Sanctum of Rebirth.");
        p.sendMessage("You have killed " + (before + 1) + " Nakatra, Devourer Eternal in " + (hard ? "hard" : "normal") + " mode.");
        // "Once Nakatra has been defeated, the progress resets."
        Native950BKezalamSanctum.runCompleted(p);
    }

    static String clock(long ticks) {
        long centis = ticks * 60;
        long minutes = centis / 6000, seconds = (centis / 100) % 60, hundredths = centis % 100;
        return String.format("%02d:%02d.%02d", minutes, seconds, hundredths);
    }

    // ------------------------------------------------------------------ movement, death, lifecycle
    /** The north platform opens only after the kill ("Access to the platform in the north opens"). */
    public void afterMovement(Player p, int fromX, int fromY, int fromPlane) {
        Native950BNakatraFight f = sessionFight(p);
        if (f == null || f.complete) return;
        WorldTile s = source(p, p);
        if (s != null && NORTH.contains(s)) {
            p.resetWalkSteps();
            if (f.fight != null && f.states.containsKey(p)) f.fight.relocate(p, f.tile(NORTH_EDGE), Native950BossFight.Relocate.TELEPORT);
            else p.setNextWorldTile(f.tile(NORTH_EDGE));
        }
    }

    public String safeDeath(Player p) { return Native950BNakatraDeath.safeDeath(p); }
    public WorldTile respawnTile(Player p) { return sessionFight(p) != null ? new WorldTile(OUTSIDE) : null; }
    public WorldTile graveTile(Player p) { return sessionFight(p) != null ? new WorldTile(OUTSIDE) : null; }
    public void onPlayerDeath(Player p) { Native950BNakatraFight f = fightOf(p); if (f != null) f.forget(p); }
    public void onLogout(Player p) { Native950BNakatraFight f = fightOf(p); if (f != null) f.forget(p); }
    public void worldTick() {
        fights.keySet().removeIf(Native950BossBattle::closed);
        owners.keySet().removeIf(n -> n.hasFinished() || Native950BossBattle.of(n) == null);
    }
    public void worldCleared() { fights.clear(); owners.clear(); }
    public WorldTile portalDestination() { return new WorldTile(OUTSIDE); }
    public WorldTile devTile() { return new WorldTile(OUTSIDE); }
    public String describe(Player p) { Native950BNakatraFight f = sessionFight(p); return f == null ? "no Nakatra instance" : f.toString(); }

    public void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/bosses/" + KEY + "/pins.properties");
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        Native950BossLairState.verify();
        if (Native950BNakatraRewards.TABLE.isEmpty()) throw new IllegalStateException("Nakatra loot missing");
        if (!Native950BossAreas.floorFree(new WorldTile(5662, 1368, 1), 3)) throw new IllegalStateException("Nakatra home blocked");
        if (!Native950BossAreas.floorFree(ARRIVAL, 1) || !Native950BossAreas.floorFree(ARENA_LANDING, 1) || !Native950BossAreas.floorFree(OUTSIDE, 1))
            throw new IllegalStateException("Nakatra access tiles blocked");
    }
}
