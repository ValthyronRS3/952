package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.protocol.modern950.Native950Actions;
import java.util.*;

/**
 * BOSSES10 kezalam (module 147): Kezalam, the Wanderer and the Sanctum of Rebirth shared access (wiki "Sanctum of Rebirth"
 * rev 37184986, "Kezalam, the Wanderer" rev 37170886). Owns the outside entrance 130744, the outside treasure 130663, both
 * gondolas (130747 at the sanctum pier, 130745/130746 at the City of Um docks) and, inside its instance (a copy of region
 * 21783), the Ledge 130673, the Escape archway 130670 and the inside treasure 130664. The Sanctum is ONE run (wiki: "Progress
 * in the dungeon is saved upon defeating each of the first two bosses"): Vermyx is not built, so a run starts on the platform
 * above Kezalam's arena; after the Kezalam kill the run continues to {@link Native950BNakatra} (module 148) from the inside
 * treasure or, later, from the entrance; Nakatra's kill completes the run, resets it and is the only hard-mode unlock.
 * Tag-40 slot map: see {@link Native950BKezalamSanctum}.
 */
final class Native950BKezalam implements Native950BossModule {
    static final String KEY = "kezalam";
    static final int KEZALAM = 31100, OBELISK_N = 31101, OBELISK_S = 31102, SCARAB = 31097, SHARD_FIRST = 31090;
    static final int ENTRANCE = 130744, CHEST_OUT = 130663, CHEST_IN = 130664, GONDOLA_PIER = 130747, GONDOLA_UM = 130745, GONDOLA_UM_CHILD = 130746,
            LEDGE = 130673, ARCHWAY = 130670;
    /** Um gondola multiloc 130745: varbit 55818 values 45..65 show "Gondola" 130746 (cache transforms; 65 = the last such value). */
    static final int GONDOLA_VARBIT = 55818, GONDOLA_VALUE = 65;
    static final WorldTile ENTRANCE_TILE = new WorldTile(1007, 9632, 0), CHEST_OUT_TILE = new WorldTile(1009, 9637, 0),
            GONDOLA_PIER_TILE = new WorldTile(1007, 9603, 0), GONDOLA_UM_TILE = new WorldTile(1078, 1821, 1);
    /** Outside the dungeon (plaza in front of the entrance), the sanctum pier and the City of Um docks. */
    static final WorldTile EXIT = new WorldTile(1009, 9631, 0), PIER = new WorldTile(1011, 9606, 0), UM_DOCK = new WorldTile(1078, 1822, 1), PIER_END = new WorldTile(1011, 9605, 0);
    // Region 21783 plane 1 (source coordinates): the platform above the arena and the arena itself.
    static final WorldTile ARRIVAL = new WorldTile(5450, 1504, 1), LEDGE_TILE = new WorldTile(5454, 1504, 1), LANDING = new WorldTile(5459, 1504, 1),
            ARCHWAY_TILE = new WorldTile(5448, 1501, 1), HOME = new WorldTile(5469, 1502, 1), CENTRE = new WorldTile(5471, 1504, 1),
            OBELISK_NORTH = new WorldTile(5471, 1518, 1), OBELISK_SOUTH = new WorldTile(5471, 1490, 1);
    static final int FLOOR_X1 = 5458, FLOOR_Y1 = 1488, FLOOR_X2 = 5484, FLOOR_Y2 = 1520;
    /** The arena floor only: players on the platform above are not in the fight (no aggression, no leash). */
    static final Native950BossAreas.Area ARENA = Native950BossAreas.rect(FLOOR_X1, FLOOR_Y1, FLOOR_X2, FLOOR_Y2, 1);
    static final Native950Instances.Template TEMPLATE = Native950Instances.Template.timed(KEY, new WorldTile(ARRIVAL.getX() - 5440, ARRIVAL.getY() - 1472, 1),
            new Native950Instances.Copy(680, 184, 8, 8, 0, 0, 0, 0, 0), new Native950Instances.Copy(680, 184, 8, 8, 1, 0, 0, 1, 0));
    private static final Native950BossEntrances.Entrance[] PINNED = {
        new Native950BossEntrances.Entrance(ENTRANCE, ENTRANCE_TILE, new String[]{"Enter"}, new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.CUSTOM}),
        new Native950BossEntrances.Entrance(CHEST_OUT, CHEST_OUT_TILE, new String[]{"Search"}, new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.CUSTOM}),
        new Native950BossEntrances.Entrance(GONDOLA_PIER, GONDOLA_PIER_TILE, new String[]{"Board"}, new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.CUSTOM}),
        new Native950BossEntrances.Entrance(LEDGE, LEDGE_TILE, new String[]{"Jump down"}, new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.CUSTOM})};

    final Map<Native950BossBattle, Native950BKezalamEncounter> encounters = new IdentityHashMap<Native950BossBattle, Native950BKezalamEncounter>();
    /** Players stepping out of Kezalam's instance on their way to Nakatra's platform (leaving an instance completes on the
     *  next sweep, so the Nakatra instance opens from {@link #worldTick} once they are out). */
    final Map<Player, Continuation> continuing = new IdentityHashMap<Player, Continuation>();
    static final class Continuation {
        final Set<Player> party; final long since, deadline;
        Continuation(Set<Player> party, long since, long deadline) { this.party = party; this.since = since; this.deadline = deadline; }
    }
    final Native950BossInstanceSpec spec;

    Native950BKezalam() {
        Native950BKezalamVisuals.registerPreview();   // BOSSES10-VIS: ;;nxt boss kezalamfx <role>
        Native950BossLairState.register(KEY, GONDOLA_UM, GONDOLA_VARBIT, v -> v <= 40 ? 126197 : v <= 44 ? -1 : v <= 65 ? GONDOLA_UM_CHILD : -1, false, 0);
        spec = Native950BossInstanceSpec.builder(KEY).persistentGroup().template(TEMPLATE).arrival(ARRIVAL).exit(EXIT).grave(EXIT)
                .maxPlayers(Native950BKezalamEncounter.A.constant("maxPlayers")).timerMaxPlayers(Native950BKezalamEncounter.A.constant("maxPlayers"))
                .hardMode(true, false).entryRefusal(Native950BKezalam::entryRefusal).onBuilt(this::built).onEntered(this::entered).build();
    }

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{KEZALAM, OBELISK_N, OBELISK_S, SCARAB, 31090, 31091, 31092, 31093, 31094, 31095}; }
    public int[] objectIds() { return new int[]{ENTRANCE, CHEST_OUT, CHEST_IN, GONDOLA_PIER, GONDOLA_UM, GONDOLA_UM_CHILD, LEDGE, ARCHWAY}; }

    // ------------------------------------------------------------------ instance contents
    void built(Native950BossInstances.Session s) {
        Native950BossBattle b = s.open(ARENA, Native950BossRandom.live());
        Native950BKezalamEncounter e = new Native950BKezalamEncounter(this, b, s.settings().hardMode);
        encounters.put(b, e);
        b.setState(e);
        b.setScript(e);
        b.setLootPolicy(Native950BKezalamLoot.policy(e));
        // The obelisks, scarabs and shards have no drop tables on the wiki (infoboxes list no drops).
        for (int id : new int[]{OBELISK_N, OBELISK_S, SCARAB, 31090, 31091, 31092, 31093, 31094, 31095}) b.setAddRewards(id, Native950BossBattle.AddRewards.NONE);
        e.spawn();
    }
    void entered(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || !KEY.equals(s.key())) return;
        int mode = s.settings().hardMode ? Native950BKezalamSanctum.MODE_HARD : Native950BKezalamSanctum.MODE_NORMAL;
        Native950BKezalamSanctum.setRun(p, mode, Native950BKezalamSanctum.STAGE_KEZALAM);
    }
    static String entryRefusal(Player p) {
        // "Completion of the quests Necromancy! and Soul Searching is required" - satisfied until Soul Searching (352) is native.
        if (Native950QuestRegistry.implemented(352) && Native950QuestRegistry.status(p, 352) != 2)
            return "You must complete Soul Searching before you can enter the Sanctum of Rebirth.";
        return null;
    }
    Native950BKezalamEncounter encounter(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        return s == null || !KEY.equals(s.key()) || s.battle() == null ? null : encounters.get(s.battle());
    }
    /** Kezalam died: the inside treasure appears where she stood; the run advances to Nakatra for everyone present. */
    void defeated(Native950BKezalamEncounter e) {
        e.battle.placeObject(CHEST_IN, 10, 0, CENTRE, 0);
        Set<Player> members = new LinkedHashSet<Player>(e.battle.roster().members());
        members.addAll(e.battle.participants().keySet());
        e.party.addAll(members);
        for (Player p : members) {
            if (p == null || p.hasFinished()) continue;
            Native950BKezalamSanctum.clear(p);
            Native950BKezalamSanctum.setRun(p, e.hard ? Native950BKezalamSanctum.MODE_HARD : Native950BKezalamSanctum.MODE_NORMAL, Native950BKezalamSanctum.STAGE_NAKATRA);
            Native950BKezalamSanctum.setSnapshot(p, Native950BKezalamSanctum.nakatraKills(p, false));
            if (e.battle.participants().containsKey(p)) Native950BKezalamSanctum.setFlag(p, Native950BKezalamSanctum.FLAG_OUTSIDE_PENDING, true);
            // No hard-mode unlock here: "hard mode requires a clear in normal mode" - the clear is Nakatra's kill.
        }
    }

    // ------------------------------------------------------------------ objects
    private WorldTile sourceOf(Player p, WorldObject o) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || !KEY.equals(s.key())) return null;
        return Native950BossAreas.sourceOf(s.instance(), o);
    }
    static boolean at(WorldTile t, WorldTile expected) { return t != null && expected != null && t.getX() == expected.getX() && t.getY() == expected.getY() && t.getPlane() == expected.getPlane(); }
    public boolean matches(WorldObject o, int clickedId, Player p) {
        return o != null && o.getId() == GONDOLA_UM && clickedId == GONDOLA_UM_CHILD && at(o, GONDOLA_UM_TILE) && Native950BossLairState.matches(o, clickedId, p);
    }
    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        switch (o.getId()) {
            case ENTRANCE: return option == 1 && at(o, ENTRANCE_TILE);
            case CHEST_OUT: return option == 1 && at(o, CHEST_OUT_TILE);
            case GONDOLA_PIER: return option == 1 && at(o, GONDOLA_PIER_TILE);
            case GONDOLA_UM: case GONDOLA_UM_CHILD: return option == 1 && at(o, GONDOLA_UM_TILE) && Native950BossLairState.value(p, GONDOLA_VARBIT) >= GONDOLA_VALUE;
            case LEDGE: return option == 1 && at(sourceOf(p, o), LEDGE_TILE);
            case ARCHWAY: return option == 2 && at(sourceOf(p, o), ARCHWAY_TILE);
            case CHEST_IN: { Native950BKezalamEncounter e = encounter(p); return option == 1 && e != null && e.defeated && at(sourceOf(p, o), CENTRE); }
            default: return false;
        }
    }
    /** The sanctum-side boat lies beyond the pier's end rail: board from the pier end; the Um boat from the dock beside it. */
    public WorldTile approach(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return null;
        if (o.getId() == ENTRANCE) return new WorldTile(ENTRANCE_TILE.getX() + 1, ENTRANCE_TILE.getY(), 0);   // the doorway in the west wall
        if (o.getId() == CHEST_OUT) return new WorldTile(CHEST_OUT_TILE.getX(), CHEST_OUT_TILE.getY() - 1, 0);
        if (o.getId() == GONDOLA_PIER) return new WorldTile(PIER_END);
        if (o.getId() == GONDOLA_UM || o.getId() == GONDOLA_UM_CHILD) return new WorldTile(UM_DOCK);
        return null;
    }
    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        switch (o.getId()) {
            case ENTRANCE: enterMenu(p); return;
            case CHEST_OUT: chest(p, false); return;
            case CHEST_IN: chest(p, true); return;
            case GONDOLA_PIER: p.setNextWorldTile(new WorldTile(UM_DOCK)); return;
            case GONDOLA_UM: case GONDOLA_UM_CHILD: p.setNextWorldTile(new WorldTile(PIER)); return;
            case LEDGE: jumpDown(p); return;
            case ARCHWAY: Native950BossInstances.leave(p); return;
            default:
        }
    }
    void jumpDown(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || !KEY.equals(s.key())) return;
        WorldTile landing = s.instance().tileOf(LANDING);
        if (landing == null) return;
        p.resetWalkSteps();
        p.setNextWorldTile(landing);
        // Divine Protection: "3 stacks are given when entering a boss during Sanctum of Rebirth in normal mode".
        if (!s.settings().hardMode) Native950BKezalamSanctum.grant(p, Native950BKezalamEncounter.A.constant("divineStacks"));
    }

    // ------------------------------------------------------------------ the hub dialogue
    static void menu(Player p, String title, List<String> labels, List<Runnable> actions) {
        final String[] l = labels.toArray(new String[0]); final Runnable[] a = actions.toArray(new Runnable[0]);
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue(title, l); }
            public void run(int face, int component) {
                if (face != 1188) return;
                end();
                int row = component < 8 || (component - 8) % 5 != 0 ? -1 : (component - 8) / 5;
                if (row >= 0 && row < a.length && a[row] != null) a[row].run();
            }
            public void finish() { }
        });
    }
    void enterMenu(Player p) {
        Native950BKezalamSanctum.refresh(p);
        if (Native950BKezalamSanctum.outsidePending(p)) {
            // "they must interact with the chest outside the dungeon before they may resume their progress or start a new run"
            p.sendMessage("You must search the Sanctum of Rebirth Treasure before entering the Sanctum again.");
            return;
        }
        String refusal = entryRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        List<String> labels = new ArrayList<String>(); List<Runnable> actions = new ArrayList<Runnable>();
        // "Returning to the dungeon continues from the platform above Kezalam's arena or from the platform before Nakatra's arena."
        int stage = Native950BKezalamSanctum.stage(p);
        boolean savedHard = Native950BKezalamSanctum.mode(p) == Native950BKezalamSanctum.MODE_HARD;
        if (stage == Native950BKezalamSanctum.STAGE_NAKATRA && Native950BKezalamSanctum.nakatra() != null) {
            labels.add("Continue to Nakatra's arena."); actions.add(() -> toNakatra(p));
        } else if (stage == Native950BKezalamSanctum.STAGE_KEZALAM) {
            labels.add(Native950BossInstances.owned(p.getUsername(), KEY) != null ? "Rejoin your current run." : "Continue your run from Kezalam's arena.");
            actions.add(() -> { if (!Native950BossInstances.rejoin(p, KEY)) create(p, savedHard); });
        }
        labels.add("Start a normal mode run."); actions.add(() -> create(p, false));
        labels.add("Start a hard mode run."); actions.add(() -> create(p, true));
        if (labels.size() < 5) { labels.add("Join another player's run."); actions.add(() -> Native950BossInstanceUi.joinPrompt(p, KEY)); }
        if (labels.size() < 5) { labels.add("Stay outside."); actions.add(null); }
        menu(p, "The Sanctum of Rebirth", labels, actions);
    }
    /**
     * The saved run moves on to the platform before Nakatra's arena. From the inside treasure the group that killed Kezalam
     * together continues together: the first to go opens Nakatra's instance and the others join it ("A group of up to four
     * players can attempt the dungeon"); from the entrance (a later return) the player opens their own.
     */
    void toNakatra(Player p) {
        Native950BossInstances.Session from = Native950BossInstances.of(p);
        Native950BKezalamEncounter e = encounter(p);
        Set<Player> party = new LinkedHashSet<Player>();
        long since = Long.MAX_VALUE;
        if (e != null && e.defeated) { party.addAll(e.party); since = from.createdTick(); }
        Native950BKezalamSanctum.clear(p);
        if (from != null && Native950BossInstances.leave(p)) { continuing.put(p, new Continuation(party, since, Native950BossClock.now() + 5)); return; }
        continueNow(p, party, since);
    }
    static void continueNow(Player p, Set<Player> party, long since) {
        for (Player m : party) if (m != p && Native950BNakatra.joinParty(p, m, since)) return;
        Native950BNakatra.continueRun(p);
    }
    void tickContinuations() {
        long now = Native950BossClock.now();
        for (Map.Entry<Player, Continuation> e : new ArrayList<Map.Entry<Player, Continuation>>(continuing.entrySet())) {
            Player p = e.getKey();
            if (p == null || p.hasFinished()) { continuing.remove(p); continue; }
            if (Native950Instances.of(p) != null) {
                if (now > e.getValue().deadline) { continuing.remove(p); p.sendMessage("You could not continue to Nakatra's arena."); }
                continue;
            }
            continuing.remove(p);
            continueNow(p, e.getValue().party, e.getValue().since);
        }
    }
    void create(Player p, boolean hard) {
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance first."); return; }
        // "hard mode requires a clear in normal mode in order to enter"
        if (hard && !Native950BKezalamSanctum.hardModeUnlocked(p)) { p.sendMessage("You must complete the Sanctum of Rebirth in normal mode before you can enter hard mode."); return; }
        Native950BossInstances.Settings settings = new Native950BossInstances.Settings();
        settings.hardMode = hard;
        Native950BossInstances.create(p, spec, settings);
    }
    /** Both Sanctum of Rebirth Treasure chests share the player's reward custody (tag 41, key kezalam). */
    void chest(Player p, boolean inside) {
        Native950BKezalamSanctum.setFlag(p, Native950BKezalamSanctum.FLAG_OUTSIDE_PENDING, false);
        // Inside: this encounter's loot. Outside: everything the Sanctum's bosses left unclaimed (Kezalam's and Nakatra's).
        List<Item> loot = inside ? Native950BossRewardContainers.contents(p, KEY) : Native950BKezalamSanctum.treasure(p);
        List<String> labels = new ArrayList<String>(); List<Runnable> actions = new ArrayList<Runnable>();
        if (!loot.isEmpty()) {
            StringBuilder b = new StringBuilder();
            for (Item i : loot) b.append(b.length() == 0 ? "" : ", ").append(i.getAmount()).append(" x ").append(i.getName());
            p.sendMessage("Sanctum of Rebirth Treasure: " + b + ".");
            labels.add("Take the loot."); actions.add(() -> claim(p, inside, Native950BossLoot.Destination.BACKPACK));
            labels.add("Bank the loot."); actions.add(() -> claim(p, inside, Native950BossLoot.Destination.BANK));
        } else p.sendMessage("The Sanctum of Rebirth Treasure is empty.");
        if (inside && Native950BKezalamSanctum.nakatra() != null && Native950BKezalamSanctum.stage(p) == Native950BKezalamSanctum.STAGE_NAKATRA) {
            labels.add("Continue to Nakatra's arena."); actions.add(() -> toNakatra(p));
        }
        if (inside) { labels.add("Leave the Sanctum."); actions.add(() -> Native950BossInstances.leave(p)); }
        if (labels.isEmpty()) return;
        labels.add("Close."); actions.add(null);
        menu(p, "Sanctum of Rebirth Treasure", labels, actions);
    }
    static void claim(Player p, boolean inside, Native950BossLoot.Destination destination) {
        if (inside) Native950BossRewardContainers.claimAvailable(p, KEY, destination);
        else Native950BKezalamSanctum.claimAll(p, destination);
    }
    public boolean text(Player p, Native950Actions.StringDialogueAction a) { return Native950BossInstanceUi.text(p, a); }

    // ------------------------------------------------------------------ player lifecycle and death policy
    public void onLogin(Player p) {
        Native950BKezalamSanctum.refresh(p);
        // The Um gondola's multiloc shows "Board" once Soul Searching sets varbit 55818 (teleports ungated until the quest is native).
        try { Native950BossLairState.set(p, GONDOLA_VARBIT, GONDOLA_VALUE); } catch (RuntimeException unavailable) { }
    }
    public void onLogout(Player p) { Native950BKezalamSanctum.clear(p); continuing.remove(p); }
    public void onPlayerDeath(Player p) { Native950BKezalamSanctum.clear(p); }
    public WorldTile graveTile(Player p) { return encounter(p) == null ? null : new WorldTile(EXIT); }   // hard mode: normal death rules, outside
    public void worldTick() { encounters.keySet().removeIf(Native950BossBattle::closed); if (!continuing.isEmpty()) tickContinuations(); }
    public void worldCleared() { encounters.clear(); continuing.clear(); }
    public WorldTile portalDestination() { return new WorldTile(EXIT); }
    public WorldTile devTile() { return new WorldTile(EXIT); }
    public String describe(Player p) {
        Native950BKezalamEncounter e = encounter(p);
        return "run=" + Native950BKezalamSanctum.run(p) + " hm=" + Native950BKezalamSanctum.hardModeUnlocked(p)
                + (e == null ? "" : " phase=" + e.phase + " special=" + e.lastSpecial + " lp=" + (e.fight == null ? 0 : e.fight.lifePoints()) + " divine=" + Native950BKezalamSanctum.stacks(p));
    }
    public void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/bosses/" + KEY + "/pins.properties");
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        Native950BKezalamVisuals.verify();
        Native950BossAttacks.load(KEY);
        Native950BossEntrances.verify(PINNED);
        if (Native950BKezalamLoot.ROWS.isEmpty()) throw new IllegalStateException("Kezalam loot table empty");
        if (!Native950BossAreas.floorFree(HOME, 5)) throw new IllegalStateException("Kezalam home footprint blocked");
    }
}
