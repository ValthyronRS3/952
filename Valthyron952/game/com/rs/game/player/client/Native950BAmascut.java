package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;
import java.util.*;

/**
 * BOSSES10 (module 143): Amascut, the Devourer (wiki "Amascut, the Devourer" revid 37182388; Strategies 37168867;
 * Strategies (Enrage Mode) 37188138). Golden Palace doors in Menaphos open a private instance of the warped palace arena
 * (map squares 8989/8990), the four bau prisons (x 2368-2431) and the throne room (9248). Normal mode is the five-phase
 * fight; enrage mode (100/500/750/1000/2000/4000 %) adds phases 6 and 7.
 *
 * <p>Tag-40 slot map (budget 64 bytes): slot 0 = the chosen mode (int 0 = normal mode, else the enrage percent);
 * slot 14 = pet bits (framework); slot 15 = kill counts / personal bests (framework).
 */
final class Native950BAmascut implements Native950BossModule {
    static final String KEY = "amascut";
    static final int AMASCUT = 18879, DEFEATED = 17206;
    static final int DOOR = 133757, DOOR_OPEN = 133758, DOOR_BIT = 58246, DOOR_VALUE = 138;
    static final int OUT_CHEST = 133751, OUT_CHEST_OPEN = 133752, CHEST_BIT = 58375, ARENA_CHEST = 133750;
    static final int GATEWAY_ENTER = 133707, GATEWAY_EXIT = 133708;
    /** Echo of Apmeken, Crondis, Het, Scabaras; the fragment follower; Tumeken (reform); P6 NPCs. */
    static final int ECHO_APMEKEN = 19274, ECHO_CRONDIS = 19275, ECHO_HET = 19276, ECHO_SCABARAS = 19277, FRAGMENT = 19278;
    static final int TUMEKEN_REFORM = 32056, TUMEKEN = 32059, LIGHT = 22686, PATH = 22688, TEAR = 23175, EXPLOSIVE_SCARAB = 22683;
    /** The enrage options the wiki lists ("The available enrage options are 100%, 500%, 750%, 1,000%, 2,000%, and 4,000%."). */
    static final int[] ENRAGES = {100, 500, 750, 1000, 2000, 4000};
    static final WorldTile DOOR_TILE = new WorldTile(3153, 2726, 0), CHEST_TILE = new WorldTile(3162, 2727, 0);
    /** "Grave: Outside the palace" (Infobox instance); the free street tile east of the doors. */
    static final WorldTile OUTSIDE = new WorldTile(3158, 2729, 0);
    /** South-west of the arena: more than ten squares from Amascut (she wakes on the first player within ten), inside NPC view (15). */
    static final WorldTile ARRIVAL = new WorldTile(2257, 1924, 0);
    static final Native950BossAreas.Area MAIN = Native950BossAreas.rect(2240, 1904, 2303, 1959, 0);
    static final Native950BossAreas.Area PRISONS = Native950BossAreas.rect(2368, 1856, 2431, 2103, 0);
    static final Native950BossAreas.Area THRONE = Native950BossAreas.rect(2304, 2048, 2367, 2111, 0);
    static final Native950BossAreas.Area ARENA = Native950BossAreas.union(MAIN, PRISONS, THRONE);

    final Map<Native950BossBattle, Native950BAmascutEncounter> fights = new IdentityHashMap<>();
    /** Mode of each live session (0 = normal); survives world tear-down so a rebuild keeps the chosen enrage. */
    final Map<Native950BossInstances.Session, Integer> modes = new IdentityHashMap<>();
    final Native950BossInstanceSpec spec;

    Native950BAmascut() {
        Native950BossLairState.register(KEY, DOOR, DOOR_BIT, v -> v == DOOR_VALUE ? DOOR_OPEN : 107628, false, 0);
        Native950BossLairState.register(KEY, OUT_CHEST, CHEST_BIT, v -> v == 1 ? OUT_CHEST_OPEN : -1, false, 0);
        Native950BAmascutVisuals.registerPreview();                                           // BOSSES10-VIS: ;;nxt boss amascutfx <role>
        spec = Native950BossInstanceSpec.builder(KEY)
            .template(Native950Instances.Template.timed(KEY, new WorldTile(ARRIVAL.getX() - 2240, ARRIVAL.getY() - 1904, 0),
                Native950Instances.Copy.extended(280, 238, 8, 7, 0, 0, 0, 0, 0),      // arena x2240-2303 y1904-1959
                Native950Instances.Copy.extended(296, 232, 8, 31, 0, 8, 0, 0, 0),     // prisons x2368-2431 y1856-2103
                Native950Instances.Copy.extended(288, 256, 8, 8, 0, 16, 0, 0, 0)))    // throne room x2304-2367 y2048-2111
            .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE)
            .maxPlayers(5).timerMaxPlayers(5).spawnSpeeds(false).hardMode(true, false).practice(false)
            .instanceStruct(51838, -1)                                               // cache struct 51838: p3343=18879, p4829=52079 (Beasts), p3387=5 max players
            .entryRefusal(this::entryRefusal)
            .onBuilt(this::build)
            .onEntered(this::ensureBattle)
            .build();
    }

    // ------------------------------------------------------------------ identity
    public String key() { return KEY; }
    public int[] npcIds() {
        return new int[]{AMASCUT, DEFEATED, 17207, ECHO_APMEKEN, ECHO_CRONDIS, ECHO_HET, ECHO_SCABARAS, FRAGMENT, TUMEKEN_REFORM, TUMEKEN,
            LIGHT, PATH, TEAR, EXPLOSIVE_SCARAB};
    }
    public int[] objectIds() {
        int[] ids = new int[]{DOOR, DOOR_OPEN, OUT_CHEST, OUT_CHEST_OPEN, ARENA_CHEST, GATEWAY_ENTER, GATEWAY_EXIT,
            133709, 133710, 133711, 133712, 133713, 133714, 133715, 133716, 133717, 133718, 133719, 133720, 133721, 133722, 133723,
            133724, 133725, 133726, 133727, 133728, 133753, 133754, 133755, 133756};
        return ids;
    }

    // ------------------------------------------------------------------ sessions
    String entryRefusal(Player p) { return null; }

    void build(Native950BossInstances.Session s) {
        Integer mode = modes.get(s);
        if (mode == null) {
            Player owner = null;
            for (Player m : s.members()) if (m.getUsername().equalsIgnoreCase(s.owner())) owner = m;
            mode = owner == null ? 0 : chosenMode(owner);
            modes.put(s, mode);
        }
        Native950BossBattle b = s.open(ARENA, Native950BossRandom.live());
        start(b, mode);
    }

    /** A wiped team closes the battle (the fight resets); the next member to enter or rejoin rebuilds it. */
    void ensureBattle(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || !KEY.equals(s.key()) || s.expired()) return;
        if (s.battle() == null || s.battle().closed()) build(s);
    }

    Native950BAmascutEncounter start(Native950BossBattle b, int enrage) {
        Native950BAmascutEncounter e = new Native950BAmascutEncounter(this, b, enrage);
        fights.put(b, e);
        b.setState(e);
        b.setScript(e);
        b.setManualCredit(true);
        b.setRecordTime(true);
        // Adds keep no boss rewards of their own: every akh, chain, obelisk and shadow is part of the one encounter.
        for (int id : new int[]{19279, 22679, 22680, 22681, 22682, 22683, 22684, 22685, 22687, 22689, 22690, 22691, 32057, 32059})
            b.setAddRewards(id, Native950BossBattle.AddRewards.NONE);
        b.setLootPolicy(Native950BossLoot.Policy.custom((bb, n, kit) -> Native950BAmascutRewards.allocate(e, kit)));
        e.initialise();
        return e;
    }

    static int chosenMode(Player p) { int v = Native950BossState.getInt(p, KEY, 0, 0); return v == 0 || Arrays.binarySearch(ENRAGES, v) >= 0 ? v : 0; }
    static void saveMode(Player p, int mode) {
        if (!Native950BossState.setInt(p, KEY, 0, 0, mode)) throw new IllegalStateException("Amascut mode could not be saved");
    }

    Native950BAmascutEncounter encounter(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s == null || !KEY.equals(s.key()) || s.battle() == null) return null;
        return fights.get(s.battle());
    }

    static Native950BAmascutEncounter of(Player p) {
        Native950BossModule m = Native950BossRegistry.module(KEY);
        return m instanceof Native950BAmascut ? ((Native950BAmascut) m).encounter(p) : null;
    }

    static boolean at(WorldTile t, int x, int y) { return t != null && t.getX() == x && t.getY() == y && t.getPlane() == 0; }

    // ------------------------------------------------------------------ objects
    public boolean matches(WorldObject o, int clickedId, Player p) { return Native950BossLairState.matches(o, clickedId, p); }

    public boolean acceptsObject(Player p, WorldObject o, int op) {
        if (p == null || o == null || op < 1 || op > 5) return false;
        int id = o.getId();
        if (id == DOOR || id == DOOR_OPEN) return at(o, DOOR_TILE.getX(), DOOR_TILE.getY()) && op >= 2 && op <= 4;
        if (id == OUT_CHEST || id == OUT_CHEST_OPEN) return at(o, CHEST_TILE.getX(), CHEST_TILE.getY()) && op == 1;
        Native950BAmascutEncounter e = encounter(p);
        return e != null && e.ownsObject(p, o, op);
    }

    public WorldTile approach(Player p, WorldObject o, int op) { return null; }

    public void useObject(Player p, WorldObject o, int op) {
        if (!acceptsObject(p, o, op)) return;
        int id = o.getId();
        if (id == DOOR || id == DOOR_OPEN) {
            if (op == 2) privateMenu(p);
            else if (op == 3) Native950BossInstanceUi.joinPrompt(p, KEY, JOIN_QUESTION);
            else if (!Native950BossInstances.rejoin(p, KEY)) noBattle(p);
            return;
        }
        if (id == OUT_CHEST || id == OUT_CHEST_OPEN) { Native950BAmascutRewards.search(p); return; }
        Native950BAmascutEncounter e = encounter(p);
        if (e != null) e.useObject(p, o, op);
    }

    /**
     * BOSSAUTH zamorak: Transcript:Golden Palace (scenery), "Private encounter" (after the release of enrage mode): "Select an
     * Option": "Start new encounter." / "Join existing encounter."; "Choose difficulty.": "Normal mode." / "Enrage mode."; enrage
     * mode shows "an interface titled "SELECT AN OPTION"" (interface 720) with "Choose enrage mode." and the rows "1. 100% enrage"
     * ... "6. 4,000% enrage" and "7. Last used enrage ([number]%)", then "Your selected enrage is: [number]%." (#FFFF00), and
     * every start opens "the instance system interface for Amascut, the Devourer" (1591, struct 51838). Master offered its own
     * chat menus and created the instance with no window.
     */
    static final String JOIN_QUESTION = "Enter the name of a player in a battle you wish to join.", ENRAGE_PROMPT = "Choose enrage mode.";

    void privateMenu(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Select an Option", "Start new encounter.", "Join existing encounter."); }
            public void run(int i, int c) {
                end();
                if (c == OPTION_1) difficulty(p);
                else if (c == OPTION_2) Native950BossInstanceUi.joinPrompt(p, KEY, JOIN_QUESTION);
            }
            public void finish() { }
        });
    }

    void difficulty(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Choose difficulty.", "Normal mode.", "Enrage mode."); }
            public void run(int i, int c) {
                end();
                if (c == OPTION_1) window(p, 0);
                else if (c == OPTION_2) enrageSelector(p);
            }
            public void finish() { }
        });
    }

    void enrageSelector(Player p) {
        int last = chosenMode(p) > 0 ? chosenMode(p) : ENRAGES[0];
        List<Native950OptionSelector.Row> rows = new ArrayList<>();
        for (int e : ENRAGES) rows.add(Native950OptionSelector.Row.of(String.format(Locale.ROOT, "%,d%% enrage", e), () -> selected(p, e)));
        rows.add(Native950OptionSelector.Row.of(String.format(Locale.ROOT, "Last used enrage (%,d%%)", last), () -> selected(p, last)));
        if (!Native950OptionSelector.open(p, ENRAGE_PROMPT, rows, Native950OptionSelector.stationary(p))) enrageMenu(p, ENRAGES);
    }

    void selected(Player p, int enrage) {
        p.sendMessage(String.format(Locale.ROOT, "<col=ffff00>Your selected enrage is: %,d%%.</col>", enrage));
        window(p, enrage);
    }

    /** The instance system interface (1591, struct 51838); without a live client, the defaults (the old route). */
    void window(Player p, int mode) {
        if (Native950BossInstanceWindow.open(p, spec, null, settings -> create(p, mode, settings))) return;
        create(p, mode);
    }

    /** "Rejoin last private encounter" without one: the transcript's box "You do not have a battle to rejoin." */
    void noBattle(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendDialogue("You do not have a battle to rejoin."); }
            public void run(int i, int c) { end(); }
            public void finish() { }
        });
    }

    void enrageMenu(Player p, int[] options) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() {
                String[] labels = new String[options.length + 1];
                for (int i = 0; i < options.length; i++) labels[i] = String.format("%,d%% enrage", options[i]);
                labels[options.length] = "Cancel";
                sendOptionsDialogue("Choose an enrage", labels);
            }
            public void run(int i, int c) {
                end();
                int[] codes = {OPTION_1, OPTION_2, OPTION_3};
                for (int n = 0; n < options.length; n++) if (c == codes[n]) create(p, options[n]);
            }
            public void finish() { }
        });
    }

    void create(Player p, int mode) { create(p, mode, new Native950BossInstances.Settings()); }

    void create(Player p, int mode, Native950BossInstances.Settings settings) {
        if (mode != 0 && Arrays.binarySearch(ENRAGES, mode) < 0) return;
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance before starting a private boss encounter."); return; }
        saveMode(p, mode);
        settings.hardMode = mode > 0;
        Native950BossInstances.Session s;
        try { s = Native950BossInstances.create(p, spec, settings); }
        catch (IllegalArgumentException | IllegalStateException refused) { p.sendMessage(refused.getMessage()); return; }
        if (s != null) modes.put(s, mode);
    }

    // ------------------------------------------------------------------ NPCs
    public boolean handlesNpc(Player p, NPC n, int op) {
        Native950BAmascutEncounter e = encounter(p);
        return e != null && e.ownsNpc(p, n, op);
    }
    public void interactNpc(Player p, NPC n, int op) {
        if (!handlesNpc(p, n, op)) return;
        encounter(p).interactNpc(p, n, op);
    }
    /** Using a ball of wool, toy mouse or mouse toy on the defeated Amascut (Transcript "Talking to Amascut once she is defeated"). */
    public boolean acceptsItemOnNpc(Player p, NPC n, int itemId) {
        Native950BAmascutEncounter e = encounter(p);
        return e != null && n == e.kneeling && (itemId == 1759 || itemId == 7767 || itemId == 6541);
    }
    public void useItemOnNpc(Player p, NPC n, int slot, int itemId) {
        if (!acceptsItemOnNpc(p, n, itemId)) return;
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendNPCDialogue(DEFEATED, 9827, "You dare to mock me with that flimsy plaything? I am no pitiful housecat, even in this state. I... am STILL the goddess of destruction!"); }
            public void run(int i, int c) { end(); }
            public void finish() { }
        });
    }
    public int[] itemIds() { return new int[]{1759, 7767, 6541}; }

    public String attackRefusal(Player p, NPC n) {
        Native950BAmascutEncounter e = encounter(p);
        return e == null ? null : e.moduleAttackRefusal(p, n);
    }

    // ------------------------------------------------------------------ lifecycle
    public void onLogin(Player p) {
        Native950BossLairState.set(p, DOOR_BIT, DOOR_VALUE);    // Eclipse of the Heart is treated as complete (DECISIONS #2)
        Native950BAmascutRewards.refreshChest(p);
    }
    public void afterMovement(Player p, int x, int y, int z) {
        Native950BAmascutEncounter e = encounter(p);
        if (e != null) { e.moved(p); return; }
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s != null && KEY.equals(s.key()) && (s.battle() == null || s.battle().closed()) && s.instance().containsTile(p)) ensureBattle(p);
    }
    public void onPlayerDeath(Player p) { Native950BAmascutEncounter e = encounter(p); if (e != null) e.died(p); }
    public void onLogout(Player p) { Native950BAmascutEncounter e = encounter(p); if (e != null) e.forget(p); }
    public void worldTick() {
        fights.keySet().removeIf(Native950BossBattle::closed);
        modes.keySet().removeIf(s -> s.expired());
    }
    public void worldCleared() { fights.clear(); }

    // ------------------------------------------------------------------ death policy
    public WorldTile graveTile(Player p) { return encounter(p) == null ? null : new WorldTile(OUTSIDE); }
    /**
     * BOSSAUTH zamorak: Transcript:Divine Protection (rev 36795597) - normal mode resurrects "on the spot": "The player is healed
     * to full health, loses the Divine Protection buff, gains the Recently Resurrected buff, and gains the Resurrection Sickness
     * debuff." Called from the lethal policy point (Native950MeleeCombat.playerDied, after sign of life); {@code fullInstantKill}
     * deaths cannot be prevented (wiki Hitsplat) and keep the safe-death fallback below (master behaviour).
     */
    static boolean revive(Player p, boolean fullInstantKill) {
        if (p == null || !p.isNative950() || !p.isDead()) return false;
        Native950BAmascutEncounter e = of(p);
        return e != null && e.status.revive(p, fullInstantKill);
    }

    /** Normal mode: "players are allowed one safe death per instance ... after which a Divine Protection stack is consumed". */
    public String safeDeath(Player p) {
        Native950BAmascutEncounter e = encounter(p);
        return e != null && e.divineProtection(p) ? "Divine Protection resurrects you." : null;
    }
    public WorldTile respawnTile(Player p) {
        Native950BAmascutEncounter e = encounter(p);
        return e != null && e.divineProtection(p) ? e.tile(ARRIVAL) : null;
    }

    /** BOSSAUTH zamorak: Transcript "Players defeating Amascut, the Devourer": "You have killed [number] Amascut, the Devourer in normal mode." / "... in enrage mode." (master: the generic "Your ... kill count is"). */
    public String killCountMessage(Player p, int count, boolean hardMode) { return "You have killed " + count + " Amascut, the Devourer in " + (hardMode ? "enrage" : "normal") + " mode."; }
    public WorldTile portalDestination() { return new WorldTile(OUTSIDE); }
    public WorldTile devTile() { return new WorldTile(OUTSIDE); }
    public String describe(Player p) {
        Native950BAmascutEncounter e = encounter(p);
        return e == null ? "mode " + chosenMode(p) : e.describe();
    }

    public void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/bosses/" + KEY + "/pins.properties");
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        Native950BAmascutVisuals.verify();                                                    // BOSSES10-VIS: every wired role is allow-listed
        Native950BAmascutRewards.verify();
        if (!Native950BossAreas.floorFree(Native950BAmascutEncounter.HOME, 3)) throw new IllegalStateException("Amascut home footprint blocked");
        if (!Native950BossAreas.floorFree(ARRIVAL, 1) || !Native950BossAreas.floorFree(OUTSIDE, 1)) throw new IllegalStateException("Amascut arrival/outside tile blocked");
    }
}
