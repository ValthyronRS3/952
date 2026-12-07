package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Zemouregal & Vorkath (bosses10, module 151, key {@code zemouregal-vorkath}); wiki "Zemouregal & Vorkath" rev 37182386.
 *
 * <p>Access: the commemorative statue in Fort Forinthry's Town Hall (multiloc 128574 @3310,3563; its child 128575 is shown
 * through varbit 58376 = 1, published per viewer: Battle of Forinthry is treated as complete, DECISIONS #2). Statue options:
 * Inspect (choose Story / Normal / Hard mode and start a private instance), Join instance, Rejoin last instance, Claim loot.
 * "Players must claim a loot chest before they can attempt to start or join a battle." The instance is a copy of the Fort
 * Forinthry vale (regions 4641/4642/4897/4898, planes 0-3); players arrive in the fort and the Fort Forinthry Gate (128389)
 * begins the encounter ({@link Native950BZemouregalVorkathFight}). Up to 10 players.
 *
 * <p>Tag 40 slot map: 14 = pet ownership (framework), 15 = kill records (framework); no module slots are used.
 */
final class Native950BZemouregalVorkath implements Native950BossModule {
    static final String KEY = "zemouregal-vorkath";
    static final int VORKATH = 30690, ZEMOUREGAL = 30692, SOFIA = 30648;
    static final int STATUE = 128574, STATUE_CHILD = 128575, STATUE_BIT = 58376, GATE = 128389, GATE_STARTED = 128390, BALLISTA = 128403;
    static final int[] PLACE_OBJECTS = {128510, 128511, 128512};
    /** BOSSAUTH citadel: the instance window structs (normal / hard mode). */
    static final int STRUCT_NORMAL = 47892, STRUCT_HARD = 47893;
    /** BOSSAUTH citadel: Transcript:Commemorative statue (Zemouregal & Vorkath), "With loot to claim": Inspect, join or rejoin. */
    static final String CLAIM_FIRST = "Claim your loot before continuing.";
    /** BOSSAUTH citadel: Transcript:Commemorative statue (Zemouregal & Vorkath), "Join instance": the prompt and the answer for a name without an instance. */
    static final String JOIN_PROMPT = "Enter the name of a player in a battle you wish to join.", JOIN_NONE = "That player is offline, or has privacy mode enabled.";
    static { Native950BossInstanceUi.joinTexts(KEY, JOIN_PROMPT, JOIN_NONE); }
    static final WorldTile STATUE_TILE = new WorldTile(3310, 3563, 0);
    /** Beside the statue in the Town Hall (floor-checked). */
    static final WorldTile TOWN_HALL = new WorldTile(3309, 3564, 0);
    /** Arrival inside the fort, south of the gate (source coordinates of the copy). */
    static final WorldTile ARRIVAL = new WorldTile(1238, 2165, 0);
    static final WorldTile GATE_TILE = new WorldTile(1237, 2168, 0);
    static final Native950BossAreas.Area ARENA = Native950BossAreas.rect(1152, 2112, 1279, 2239, 0);

    final Map<Native950BossInstances.Session, Native950BZemouregalVorkathFight> fights = new IdentityHashMap<Native950BossInstances.Session, Native950BZemouregalVorkathFight>();
    final Map<Native950BossInstances.Session, Native950BZemouregalVorkathFight.Mode> modes = new IdentityHashMap<Native950BossInstances.Session, Native950BZemouregalVorkathFight.Mode>();
    Native950BZemouregalVorkathFight.Mode pendingMode;
    final Native950BossInstanceSpec spec;

    static {
        // Vorkath's dragonfire: "higher tier dragonfire (thus unaffected by prayers)", "Antifire will reduce the damage by ~50%";
        // the dragonfire-shield family is not listed among the protections (Strategies rev 37180371, Dragon Breath).
        List<String[]> cells = new ArrayList<String[]>();
        for (int potion = 0; potion < 3; potion++) for (boolean shield : new boolean[]{false, true}) for (boolean prayer : new boolean[]{false, true})
            cells.add(new String[]{String.valueOf(potion), String.valueOf(shield), String.valueOf(prayer), "fraction", potion == 0 ? "1" : "0.5", "",
                    "https://runescape.wiki/w/Zemouregal_%26_Vorkath/Strategies?oldid=37180371"});
        Native950Dragonfire.registerTier("VORKATH", new Native950Dragonfire.Table(cells));
    }

    Native950BZemouregalVorkath() {
        Native950BossLairState.register(KEY, STATUE, STATUE_BIT, v -> v == 1 ? STATUE_CHILD : -1, false, 0);
        List<Native950Instances.Copy> copies = new ArrayList<Native950Instances.Copy>();
        for (int plane = 0; plane < 4; plane++) copies.add(Native950Instances.Copy.extended(144, 264, 16, 16, plane, 0, 0, plane, 0));
        spec = Native950BossInstanceSpec.builder(KEY)
                .template(Native950Instances.Template.timed(KEY, new WorldTile(ARRIVAL.getX() - 1152, ARRIVAL.getY() - 2112, 0), copies.toArray(new Native950Instances.Copy[0])))
                .arrival(ARRIVAL).exit(TOWN_HALL).grave(TOWN_HALL).maxPlayers(10).timerMaxPlayers(1).hardMode(true, false).practice(true).spawnSpeeds(false)
                // BOSSAUTH citadel: the instance window's structs (cache: 47892 "Zemouregal & Vorkath", 3345 = 47893 "(HM)", 3387 = 10,
                // 8574 = "Story mode" labels the practice row, no 3042 = no spawn speed); practice(true) only lets that Story box be
                // ticked - the window's starter turns it into story mode and never starts a practice battle.
                .instanceStruct(STRUCT_NORMAL, STRUCT_HARD)
                .entryRefusal(p -> Native950BZemouregalVorkathRewards.unclaimed(p) ? CLAIM_FIRST : null)
                .onBuilt(this::build).build();
        Native950BZemouregalVorkathVisuals.registerDevCommand();   // ;;nxt boss zvvis (live check of the visuals)
    }

    /** Vorkath out of the arena for the Ice Barrage is not drawn for anyone until he returns (take-off / return are animated). */
    public boolean visible(Player viewer, NPC n) {
        if (n == null || n.getId() != VORKATH) return true;
        for (Native950BZemouregalVorkathFight f : fights.values()) if (f.vorkathHidden(n)) return false;
        return true;
    }

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{SOFIA}; }
    public int[] objectIds() { return new int[]{STATUE, GATE, GATE_STARTED, 128510, 128511, 128512}; }
    public int[] itemIds() { return new int[]{Native950BZemouregalVorkathRewards.CASKET_STORY, Native950BZemouregalVorkathRewards.CASKET_NORMAL, Native950BZemouregalVorkathRewards.CASKET_HARD}; }

    // ------------------------------------------------------------------ instance contents
    void build(Native950BossInstances.Session s) {
        Native950BZemouregalVorkathFight.Mode mode = modes.get(s);
        if (mode == null) { mode = pendingMode == null ? Native950BZemouregalVorkathFight.Mode.NORMAL : pendingMode; modes.put(s, mode); }
        Native950BossBattle b = s.open(ARENA, Native950BossRandom.live());
        Native950BZemouregalVorkathFight fight = new Native950BZemouregalVorkathFight(this, b, mode);
        fights.put(s, fight);
        b.setState(fight);
        b.setScript(fight);
        b.setManualCredit(true);
        b.setLootPolicy(Native950BossLoot.Policy.custom((battle, killed, kit) -> Native950BZemouregalVorkathRewards.allocate(fight, kit)));
        fight.placeSofia(Native950BZemouregalVorkathFight.SOFIA_POST);
    }

    Native950BZemouregalVorkathFight fight(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || !KEY.equals(s.key())) return null;
        Native950BZemouregalVorkathFight f = fights.get(s);
        return f == null || f.battle.closed() ? null : f;
    }

    static Native950BZemouregalVorkathFight of(Player p) {
        Native950BossModule m = Native950BossRegistry.module(KEY);
        return m instanceof Native950BZemouregalVorkath ? ((Native950BZemouregalVorkath) m).fight(p) : null;
    }

    // ------------------------------------------------------------------ statue
    static boolean at(WorldTile t, WorldTile expected) { return t != null && t.getX() == expected.getX() && t.getY() == expected.getY() && t.getPlane() == expected.getPlane(); }

    public boolean matches(WorldObject o, int clickedId, Player p) { return o != null && o.getId() == STATUE && at(o, STATUE_TILE) && Native950BossLairState.matches(o, clickedId, p); }

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        if (o.getId() == STATUE) return at(o, STATUE_TILE) && option >= 1 && option <= 4;
        Native950BZemouregalVorkathFight fight = fight(p);
        if (fight == null) return false;
        if (o.getId() == GATE || o.getId() == GATE_STARTED) return (option == 1 || option == 2) && at(fight.source(o), GATE_TILE);
        for (int id : PLACE_OBJECTS) if (o.getId() == id) return option == 1 && placeAt(fight, o) != null;
        return false;
    }

    /** The statue is reached from its north-west side only (cache route check: 3309,3564 / 3310,3565). */
    public WorldTile approach(Player p, WorldObject o, int option) {
        return o != null && o.getId() == STATUE && acceptsObject(p, o, option) ? TOWN_HALL : null;
    }

    static Native950BZemouregalVorkathFight.Place placeAt(Native950BZemouregalVorkathFight fight, WorldObject o) {
        WorldTile src = fight.source(o);
        for (Native950BZemouregalVorkathFight.Place place : fight.places)
            if (place != null && !fight.disrupted[place.index] && Native950BZemouregalVorkathFight.PLACES[place.index][0] == o.getId()
                    && src != null && src.getX() == Native950BZemouregalVorkathFight.PLACES[place.index][1] && src.getY() == Native950BZemouregalVorkathFight.PLACES[place.index][2]) return place;
        return null;
    }

    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (o.getId() == STATUE) {
            switch (option) {
                case 1: chooseMode(p); return;
                case 2:
                    if (Native950BZemouregalVorkathRewards.unclaimed(p)) { p.sendMessage(CLAIM_FIRST); return; }
                    Native950BossInstanceUi.joinPrompt(p, KEY); return;
                case 3:
                    // BOSSAUTH citadel: Transcript:Commemorative statue - "Claim your loot before continuing." / "You do not have a battle to rejoin."
                    if (Native950BZemouregalVorkathRewards.unclaimed(p)) { p.sendMessage(CLAIM_FIRST); return; }
                    if (!Native950BossInstances.rejoin(p, KEY)) p.sendMessage("You do not have a battle to rejoin."); return;
                default: Native950BZemouregalVorkathRewards.claim(p, true); return;
            }
        }
        Native950BZemouregalVorkathFight fight = fight(p);
        if (fight == null) return;
        if (o.getId() == GATE || o.getId() == GATE_STARTED) {
            if (option == 2) { leave(p); return; }
            if (o.getId() == GATE && fight.stage == Native950BZemouregalVorkathFight.Stage.STAGING) fight.begin(p);
            else p.setNextWorldTile(fight.tile(Native950BZemouregalVorkathFight.OUTSIDE_GATE));   // 128390 "Leave Fort"
            return;
        }
        fight.disrupt(p, placeAt(fight, o));
    }

    /**
     * BOSSAUTH citadel: "Inspect" opens the retail instance window 1591 (wiki instance notes: "Can choose between 3 different
     * modes when starting instance. Story, Normal and Hard mode."): struct 47892 with its "Story mode" row (the window's
     * practice box, label 8574) and the Hard mode box (struct 47893); neither ticked = Normal. Up to 10 players, no spawn speed.
     */
    void chooseMode(Player p) {
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance before starting a battle."); return; }
        if (Native950BZemouregalVorkathRewards.unclaimed(p)) { p.sendMessage(CLAIM_FIRST); return; }
        if (!Native950BossInstanceWindow.open(p, spec, null, null, () -> !Native950BZemouregalVorkathRewards.unclaimed(p), settings -> startFromWindow(p, settings)))
            p.sendMessage("The instance interface could not be opened.");
    }

    /** The window's Start: Hard box -> hard mode, Story box (its practice box) -> story mode, neither -> normal. */
    void startFromWindow(Player p, Native950BossInstances.Settings settings) {
        Native950BZemouregalVorkathFight.Mode mode = settings.hardMode ? Native950BZemouregalVorkathFight.Mode.HARD
                : settings.practice ? Native950BZemouregalVorkathFight.Mode.STORY : Native950BZemouregalVorkathFight.Mode.NORMAL;
        if (Native950BZemouregalVorkathRewards.unclaimed(p)) { p.sendMessage(CLAIM_FIRST); return; }
        startBattle(p, mode, settings);
    }

    Native950BossInstances.Session startBattle(Player p, Native950BZemouregalVorkathFight.Mode mode) {
        return startBattle(p, mode, new Native950BossInstances.Settings());
    }

    Native950BossInstances.Session startBattle(Player p, Native950BZemouregalVorkathFight.Mode mode, Native950BossInstances.Settings settings) {
        if (p == null || mode == null || settings == null || Native950Instances.of(p) != null) return null;
        settings.hardMode = mode == Native950BZemouregalVorkathFight.Mode.HARD;
        settings.practice = false;                       // story mode keeps its own rules (story chest, no kill count), never practice
        pendingMode = mode;
        try {
            Native950BossInstances.Session s = Native950BossInstances.create(p, spec, settings);
            if (s != null) modes.put(s, mode);                           // BOSSAUTH citadel: no invented arrival message
            return s;
        } finally { pendingMode = null; }
    }

    void leave(Player p) {
        Native950BossInstances.leave(p);
        if (Native950BZemouregalVorkathRewards.unclaimed(p)) {
            // BOSSAUTH citadel: Transcript "Lead me away", with unclaimed loot: the #EB2F2F game message, "(Repeated in a pop-up:)"
            // {{popup|...}} (no warning border, default colour) - the compact centre popup CS2 1211 (gathering-popups-950 pins).
            String text = "You have unclaimed loot to be collected from the commemorative statue.";
            p.sendMessage("<col=eb2f2f>" + text + "</col>");
            Native950GatheringPopups.centre(p, text);
        }
    }

    // ------------------------------------------------------------------ Guard captain Sofia (arena)
    public boolean handlesNpc(Player p, NPC n, int option) {
        Native950BZemouregalVorkathFight fight = n == null ? null : fight(p);
        return fight != null && n == fight.sofia && (option == 1 || option == 3 || option == 4);
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        final Native950BZemouregalVorkathFight fight = fight(p);
        if (option == 3) { Native950BZemouregalVorkathRewards.claim(p, false); return; }
        if (option == 4) { leave(p); return; }
        final boolean battle = fight.stage == Native950BZemouregalVorkathFight.Stage.BOSS;
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() {
                if (battle) sendOptionsDialogue("Guard captain Sof\u00eda", "Fire the ballista!", "Lead me away", "Wait a moment");
                else if (fight.stage == Native950BZemouregalVorkathFight.Stage.DONE) { stage = 0; sendNPCDialogue(SOFIA, 9827, "You did it! Shame Vorkath managed to escape."); }
                else sendOptionsDialogue("Guard captain Sof\u00eda", "Spoils of war", "Lead me away", "Wait a moment");
            }
            public void run(int face, int component) {
                if (stage == 0) { stage = 1; sendOptionsDialogue("Select an option", "Spoils of war", "Lead me away", "Wait a moment"); return; }
                end();
                if (component == OPTION_1) { if (battle) fight.fireBallista(p); else Native950BZemouregalVorkathRewards.claim(p, false); }
                else if (component == OPTION_2) Native950BZemouregalVorkath.this.leave(p);
            }
            public void finish() { }
        });
    }

    // ------------------------------------------------------------------ caskets
    public boolean handlesItem(Player p, int id, String option) { return Native950BZemouregalVorkathRewards.modeOfCasket(id) != null && "Open".equalsIgnoreCase(option); }
    public void useInventory(Player p, int slot, int id, String option) { if (handlesItem(p, id, option)) Native950BZemouregalVorkathRewards.open(p, slot, id); }

    // ------------------------------------------------------------------ lifecycle
    public void onLogin(Player p) { if (p != null && p.isNative950()) Native950BossLairState.set(p, STATUE_BIT, 1); }
    public void worldTick() {
        fights.entrySet().removeIf(e -> e.getKey().instance().released() || e.getValue().battle.closed() && e.getKey().battle() != e.getValue().battle);
        modes.keySet().removeIf(s -> s.instance().released());
    }
    public void worldCleared() { fights.clear(); }
    public WorldTile portalDestination() { return TOWN_HALL; }
    /**
     * BOSSAUTH citadel: "Battle of Forinthry" (track 1584) from the boss phase on - wiki: unlocked "when first encountering
     * Zemouregal and Vorkath after disrupting the three places of power"; the fort/siege keep the copied region's own music.
     */
    public int musicTrack(Player p) {
        Native950BZemouregalVorkathFight f = fight(p);
        return f != null && (f.stage == Native950BZemouregalVorkathFight.Stage.BOSS || f.stage == Native950BZemouregalVorkathFight.Stage.DONE)
                ? Native950BZemouregalVorkathFight.A.constant("musicTrack") : -1;
    }
    public WorldTile devTile() { return TOWN_HALL; }
    public String describe(Player p) { Native950BZemouregalVorkathFight f = fight(p); return f == null ? "no battle" : f.describe() + " empowerment=" + f.empowerment(p) + " you.eligible=" + f.eligible(p); }

    public void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/bosses/" + KEY + "/pins.properties");
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        Native950BossLairState.verify();
        Native950BZemouregalVorkathRewards.rows();
        if (!Native950BossAreas.floorFree(TOWN_HALL, 1)) throw new IllegalStateException("Town Hall exit tile is blocked");
        for (WorldTile t : new WorldTile[]{ARRIVAL, Native950BZemouregalVorkathFight.OUTSIDE_GATE, Native950BZemouregalVorkathFight.SOFIA_POST})
            if (!Native950BossAreas.floorFree(t, 1)) throw new IllegalStateException("Zemouregal & Vorkath tile blocked " + t);
        if (!Native950BossAreas.floorFree(Native950BZemouregalVorkathFight.VORKATH_HOME, 5) || !Native950BossAreas.floorFree(Native950BZemouregalVorkathFight.ZEMOUREGAL_HOME, 2))
            throw new IllegalStateException("Zemouregal & Vorkath homes blocked");
    }
}
