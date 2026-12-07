package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.dialogue.Dialogue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * BOSSES10 (module 145): Hermod, the Spirit of War in Rasial's Citadel (wiki "Hermod, the Spirit of War" rev 37182384,
 * "/Strategies" rev 37163991, "Chamber doorway" rev 37117582, "Kharen" rev 37158973, "Instance" rev 37158127).
 *
 * <p>Access: Kharen's gondola (Um Kharen 30170 "Travel") to the citadel; the citadel Kharen offers the return trip. The
 * Chamber doorway 127142 ("Enter", "Join instance", "Rejoin last instance") starts a free timed instance of the whole citadel
 * square (region 3355, planes 0-3) for up to five players; the instance side of the doorway is the "Exit" doorway 127143 with
 * the transcript's confirmation. The doorway is shared with Rasial, the First Necromancer: "Enter" offers the choice when a
 * Rasial module is registered and Alpha vs Omega is satisfied (wiki "Instance"), forwarding that choice to its
 * {@code useObject}; "Rejoin last instance" returns to whichever of the two the player entered last; "Join instance" is
 * Hermod's only (Rasial is solo). See status/um-chamber-doorway.md and status/int-um-report.md.
 *
 * <p>Every kill is its own battle in the instance: Hermod's death schedules the next spawn after the instance spawn speed
 * (Standard 72 s / Fast 50 s / Fastest 27 s); an expired instance never respawns him. Tag 40 slot map: none used (kill count
 * and records live in the Beasts records, struct 48463; the pet bit is the framework's slot 14).
 */
final class Native950BHermod implements Native950BossModule {
    static final String KEY = "hermod";
    static final int HERMOD = 30163, PHANTOM = 30164, KHAREN = 30170, DOORWAY = 127142, DOORWAY_EXIT = 127143;
    /** Native950QuestCatalog key of "The Spirit of War" (not native yet: the shared gate table treats it as satisfied). */
    static final int THE_SPIRIT_OF_WAR = 335;
    /**
     * Native950QuestCatalog key of "Alpha vs Omega". Wiki "Instance" (rev 37158127): Hermod - "Attempt to enter the chamber
     * doorway at Rasial's Citadel after The Spirit of War"; Rasial - the same doorway "after Alpha vs Omega". The doorway
     * therefore only offers Rasial once that quest is satisfied (the shared gate table treats it as satisfied until native).
     */
    static final int ALPHA_VS_OMEGA = 338;
    static final WorldTile DOORWAY_TILE = new WorldTile(861, 1745, 1);
    /** Just inside the doorway (source coordinates), the template entry. */
    static final WorldTile ARRIVAL = new WorldTile(864, 1747, 1);
    /** South of the doorway: the exit tile and the grave ("Near the doorway", wiki "Instance"). */
    static final WorldTile OUTSIDE = new WorldTile(864, 1743, 1);
    /** Hermod's south-west footprint tile in the centre of the chamber (APX-hermod-5: the wiki gives no spawn tile). */
    static final WorldTile HOME = new WorldTile(863, 1762, 1);
    /** Citadel gondola landing (gondola 126200 @ 859,1728,1) and the citadel Kharen. */
    static final WorldTile GONDOLA = new WorldTile(864, 1733, 1), KHAREN_CITADEL = new WorldTile(861, 1732, 1);
    /** Um Kharen (modern-area row 1080,1810,1) and the tile beside her where the return trip lands. */
    static final WorldTile KHAREN_UM = new WorldTile(1080, 1810, 1), UM_RETURN = new WorldTile(1081, 1810, 1);
    static final int CITADEL_REGION = 3355;
    /** The chamber and the organ alcove (source coordinates), including the doorway row for the exit object. */
    static final Native950BossAreas.Area ARENA = Native950BossAreas.rect(852, 1745, 877, 1784, 1);

    private static final Native950BossEntrances.Entrance[] ENTRANCES = {
        new Native950BossEntrances.Entrance(DOORWAY, DOORWAY_TILE,
            new String[]{"Enter", "Join instance", "Rejoin last instance"},
            new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.CUSTOM, Native950BossEntrances.Kind.JOIN_PRIVATE,
                Native950BossEntrances.Kind.REJOIN_PRIVATE})};

    final Native950BossInstanceSpec spec;
    /** Current encounter and pending respawn tick per live session. */
    private final Map<Native950BossInstances.Session, Native950BHermodEncounter> encounters = new IdentityHashMap<>();
    private final Map<Native950BossInstances.Session, Long> respawnAt = new IdentityHashMap<>();
    private final Map<Native950BossInstances.Session, Native950BossObjects.Handle> exits = new IdentityHashMap<>();
    private NPC citadelKharen;
    /** Player -> key of the encounter last entered through the shared doorway ("Rejoin last instance"). */
    private final Map<String, String> lastEntered = new HashMap<>();

    Native950BHermod() {
        Native950Instances.Copy[] copies = new Native950Instances.Copy[4];
        for (int plane = 0; plane < 4; plane++) copies[plane] = new Native950Instances.Copy(104, 216, 8, 8, plane, 0, 0, plane, 0);
        spec = Native950BossInstanceSpec.builder(KEY)
            .template(Native950Instances.Template.timed(KEY, new WorldTile(ARRIVAL.getX() - 832, ARRIVAL.getY() - 1728, 1), copies))
            .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).maxPlayers(5).timerMaxPlayers(1).spawnSpeeds(true).practice(true)
            .instanceStruct(47799, -1).entryRefusal(Native950BHermod::entryRefusal).onBuilt(this::start)
            .onEntered(p -> remember(p, KEY)).build();
        registerPreview();
    }

    // ------------------------------------------------------------------ live preview of Hermod's spotanims (v-hermod)

    private static final java.util.concurrent.atomic.AtomicBoolean PREVIEW = new java.util.concurrent.atomic.AtomicBoolean();

    /** {@code ;;nxt boss hermodfx <spot> [tile]} (local connections only, the ;;nxt gate); registered once per JVM. */
    private static void registerPreview() {
        if (!PREVIEW.compareAndSet(false, true)) return;
        try { Native950BossDevCommand.register("hermodfx", Native950BHermod::previewEffect); }
        catch (IllegalStateException alreadyRegistered) { /* another module instance of this JVM registered it */ }
    }

    /**
     * Plays one of Hermod's presentation.tsv spotanims through the allow-listed facade, on the Hermod of the caller's
     * instance or (with "tile") on the caller's own tile, so the user can judge the inferred roles in the real client.
     */
    static String previewEffect(Player p, String[] args) {
        if (args == null || args.length < 1 || args.length > 2)
            return "Usage: ;;nxt boss hermodfx <spotanim> [tile] - Hermod's spotanims: 7833 7834 7835 7836 7837 8122 8123";
        int spot;
        try { spot = Integer.parseInt(args[0].trim()); } catch (NumberFormatException e) { return "The spotanim must be a number."; }
        boolean tile = args.length == 2;
        if (tile && !"tile".equalsIgnoreCase(args[1].trim())) return "The only option after the spotanim is \"tile\".";
        if (!Native950BossPresentation.allows(KEY, "SPOT", spot)) return "Spotanim " + spot + " is not in Hermod's presentation.tsv.";
        Native950BossInstances.Session s = session(p);
        Native950BossBattle b = s == null ? null : s.battle();
        if (b == null || b.closed()) return "Enter a Hermod instance first.";
        if (tile) return "Spotanim " + spot + " sent on your tile to " + Native950BossPresentation.tileGraphic(new WorldTile(p), spot) + " viewer(s).";
        for (NPC n : b.npcs()) if (n.getId() == HERMOD && !n.isDead() && !n.hasFinished()) {
            Native950BossPresentation.graphic(n, spot, b);
            return "Queued spotanim " + spot + " on Hermod.";
        }
        return "No live Hermod in your instance.";
    }

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{HERMOD, PHANTOM, KHAREN}; }
    public int[] objectIds() { return new int[]{DOORWAY, DOORWAY_EXIT}; }

    static String entryRefusal(Player p) {
        return Native950BossQuestGates.refusal(p, THE_SPIRIT_OF_WAR, "fight Hermod, the Spirit of War");
    }

    // ------------------------------------------------------------------ instance contents

    /** onBuilt and every respawn: a fresh battle, the exit doorway and a Hermod scaled to the players present. */
    void start(Native950BossInstances.Session s) {
        respawnAt.remove(s);
        Native950BossBattle b = s.open(ARENA, Native950BossRandom.live());
        b.setLootPolicy(Native950BHermodLoot.POLICY);
        // "the armoured phantoms he spawns do count towards undead slayer assignments"; the wiki lists no phantom drops.
        b.setAddRewards(PHANTOM, Native950BossBattle.AddRewards.TASKS_ONLY);
        exits.put(s, Native950BossObjects.place(b, DOORWAY_EXIT, 10, 0, DOORWAY_TILE, 0));
        Native950BHermodEncounter encounter = new Native950BHermodEncounter(this, s);
        encounters.put(s, encounter);
        b.spawn(HERMOD, HOME, Native950BHermodEncounter.scaledProfile(s.members().size()), encounter);
    }

    /** Called by the encounter when Hermod dies: the next Hermod spawns after the instance's spawn speed. */
    void died(Native950BossInstances.Session s) {
        if (s == null || s.instance().released() || s.expired()) return;
        respawnAt.put(s, Native950BossClock.now() + Native950BHermodEncounter.respawnTicks(s.settings().spawnSpeed));
    }

    Native950BHermodEncounter encounter(Player p) {
        Native950BossInstances.Session s = session(p);
        return s == null ? null : encounters.get(s);
    }

    static Native950BossInstances.Session session(Player p) {
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        return s != null && KEY.equals(s.key()) ? s : null;
    }

    public void worldTick() {
        long now = Native950BossClock.now();
        for (Iterator<Map.Entry<Native950BossInstances.Session, Long>> it = respawnAt.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Native950BossInstances.Session, Long> e = it.next();
            Native950BossInstances.Session s = e.getKey();
            if (s.instance().released() || s.expired()) { it.remove(); continue; }
            if (now < e.getValue()) continue;
            it.remove();
            start(s);
        }
        encounters.keySet().removeIf(s -> s.instance().released());
        exits.keySet().removeIf(s -> s.instance().released());
    }

    public void worldCleared() {
        encounters.clear();
        respawnAt.clear();
        exits.clear();
        lastEntered.clear();
        citadelKharen = null;
    }

    // ------------------------------------------------------------------ objects

    public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (p == null || o == null) return false;
        if (o.getId() == DOORWAY) return Native950BossEntrances.accepts(this, ENTRANCES, p, o, option);
        return o.getId() == DOORWAY_EXIT && option == 1 && isExit(p, o);
    }

    private boolean isExit(Player p, WorldObject o) {
        Native950BossInstances.Session s = session(p);
        Native950BossObjects.Handle exit = s == null ? null : exits.get(s);
        return exit != null && exit.live() && same(exit.object(), o);
    }

    public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        if (o.getId() == DOORWAY_EXIT) { confirmExit(p); return; }
        if (option == 1) { enter(p, o); return; }
        if (option == 3) { rejoin(p, o); return; }
        // "Join instance" is Hermod's alone: "Hermod can be fought with up to 5 players, but Rasial is a solo-only boss."
        Native950BossEntrances.use(this, ENTRANCES, p, o, option, spec, (pl, kind) -> entryRefusal(pl), null);
    }

    /**
     * "Enter" (wiki "Instance": Hermod after The Spirit of War, Rasial after Alpha vs Omega, one doorway): nobody passes
     * before The Spirit of War; once Alpha vs Omega is satisfied and a Rasial module is registered the doorway asks which
     * encounter to start and forwards the Rasial choice to that module's {@code useObject(p, doorway, 1)}; otherwise it
     * leads straight into Hermod's instance.
     */
    private void enter(Player p, WorldObject doorway) {
        String refusal = entryRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        final Native950BossModule rasial = rasial();
        if (rasial == null || !Native950BossQuestGates.satisfied(p, ALPHA_VS_OMEGA)) { startInstance(p); return; }
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() { sendOptionsDialogue("Which encounter?", "Hermod, the Spirit of War", "Rasial, the First Necromancer", "Cancel"); }
            public void run(int interfaceId, int componentId) {
                end();
                if (componentId == OPTION_1) startInstance(p);
                else if (componentId == OPTION_2) forward(p, rasial, doorway, 1);
            }
            public void finish() { }
        });
    }

    /**
     * "Rejoin last instance": the encounter this player last entered through the doorway first (Hermod's own sessions via
     * the framework, Rasial's by forwarding option 3), then the other one; one message when neither is live.
     */
    private void rejoin(Player p, WorldObject doorway) {
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance first."); return; }
        Native950BossModule rasial = rasial();
        boolean rasialLast = rasial != null && rasial.key().equals(lastEntered.get(name(p)));
        if (!rasialLast && Native950BossInstances.rejoin(p, KEY)) return;
        boolean forwarded = false;
        if (rasial != null && Native950BossInstances.owned(p.getUsername(), rasial.key()) != null) {
            forward(p, rasial, doorway, 3);                          // Rasial answers a failed rejoin itself
            if (Native950BossInstances.of(p) != null) return;
            forwarded = true;
        }
        if (rasialLast && Native950BossInstances.rejoin(p, KEY)) return;
        if (!forwarded) p.sendMessage("You do not have an instance to rejoin.");
    }

    /** Hands a doorway option to the Rasial module and remembers the encounter if the player ended up inside it. */
    private void forward(Player p, Native950BossModule rasial, WorldObject doorway, int option) {
        rasial.useObject(p, doorway, option);
        Native950BossInstances.Session s = Native950BossInstances.of(p);
        if (s != null && rasial.key().equals(s.key())) remember(p, rasial.key());
    }

    private void remember(Player p, String key) { if (p != null) lastEntered.put(name(p), key); }

    /**
     * BOSSAUTH citadel: Rasial's spec reports its entries here (create from its 1591 window, join, rejoin), because the
     * window starts Rasial's instance after the doorway forward has returned.
     */
    void rememberEntered(Player p, String key) { remember(p, key); }

    private static String name(Player p) { return p.getUsername() == null ? "" : p.getUsername().toLowerCase(); }

    void startInstance(Player p) {
        String refusal = entryRefusal(p);
        if (refusal != null) { p.sendMessage(refusal); return; }
        if (Native950Instances.of(p) != null) { p.sendMessage("Leave your current instance first."); return; }
        Native950BossInstanceUi.open(p, spec);
    }

    /** Any registered boss module whose key names Rasial (the rasial agent owns its key). */
    private static Native950BossModule rasial() {
        for (Native950BossModule m : Native950BossRegistry.modules())
            if (m != null && m.key() != null && m.key().contains("rasial")) return m;
        return null;
    }

    /** Transcript: "Warning: You are about to leave the encounter. Any unclaimed rewards will be lost." / "EXIT THE ENCOUNTER?" */
    private void confirmExit(Player p) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() {
                stage = 0;
                sendDialogue("<col=FF0000>Warning:</col> You are about to leave the encounter.", "Any unclaimed rewards will be lost.");
            }
            public void run(int interfaceId, int componentId) {
                if (stage == 0) { stage = 1; sendOptionsDialogue("EXIT THE ENCOUNTER?", "Yes, exit.", "No, stay."); return; }
                end();
                if (componentId == OPTION_1) leave(p);
            }
            public void finish() { }
        });
    }

    void leave(Player p) {
        if (session(p) != null) Native950BossInstances.leave(p);
    }

    // ------------------------------------------------------------------ Kharen's gondola

    public boolean handlesNpc(Player p, NPC n, int option) {
        if (p == null || n == null || n.getId() != KHAREN) return false;
        if (n == citadelKharen) return option == 1 || option == 3;
        return option == 3 && same(n, KHAREN_UM);
    }

    public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option)) return;
        if (n != citadelKharen) {
            String refusal = Native950BossQuestGates.refusal(p, THE_SPIRIT_OF_WAR, "travel to Rasial's Citadel");
            if (refusal != null) { p.sendMessage(refusal); return; }
            p.setNextWorldTile(new WorldTile(GONDOLA));
            return;
        }
        if (option == 3) { p.setNextWorldTile(new WorldTile(UM_RETURN)); return; }
        // Transcript:Kharen, "At Rasial's citadel".
        p.getDialogueManager().startDialogue(new Dialogue() {
            public void start() {
                stage = 0;
                sendNPCDialogue(KHAREN, 9827, "Would you like to return to the City of Um?");
            }
            public void run(int interfaceId, int componentId) {
                if (stage == 0) { stage = 1; sendOptionsDialogue("Return to the City of Um?", "Yes.", "No."); return; }
                end();
                if (componentId == OPTION_1) p.setNextWorldTile(new WorldTile(UM_RETURN));
            }
            public void finish() { }
        });
    }

    public int populateRegion(int region) {
        if (region != CITADEL_REGION || citadelKharen != null && !citadelKharen.hasFinished()) return 0;
        NPC n = NPC.createNative950Diagnostic(KHAREN, new WorldTile(KHAREN_CITADEL));
        Native950World.getInstance().addAuthoredNpc(n, null, 0);
        citadelKharen = n;
        return 1;
    }

    public boolean isAuthoredRow(int npcId, int x, int y, int plane) {
        return npcId == KHAREN && x == KHAREN_CITADEL.getX() && y == KHAREN_CITADEL.getY() && plane == KHAREN_CITADEL.getPlane();
    }

    // ------------------------------------------------------------------ deaths, portals, verification

    /** BOSSAUTH citadel: "The Spirit of War" (track 1572, wiki: unlocked "when fighting Hermod") inside Hermod's instance. */
    public int musicTrack(Player p) { return session(p) == null ? -1 : Native950BHermodEncounter.A_MUSIC; }

    public WorldTile graveTile(Player p) { return session(p) == null ? null : new WorldTile(OUTSIDE); }
    public WorldTile portalDestination() { return new WorldTile(GONDOLA); }
    public WorldTile devTile() { return new WorldTile(OUTSIDE); }

    public String describe(Player p) {
        Native950BHermodEncounter e = encounter(p);
        return e == null ? "no Hermod instance" : e.describe();
    }

    public void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/bosses/" + KEY + "/pins.properties");
        Native950BossProfiles.verify(KEY);
        Native950BossPresentation.verify(KEY);
        Native950BossDropTables.verify(KEY);
        Native950BossEntrances.verify(ENTRANCES);
        if (!Native950BossAreas.floorFree(HOME, 3)) throw new IllegalStateException("Hermod home footprint blocked");
        for (WorldTile t : new WorldTile[]{ARRIVAL, OUTSIDE, GONDOLA, KHAREN_CITADEL, UM_RETURN})
            if (!Native950BossAreas.floorFree(t, 1)) throw new IllegalStateException("Hermod access tile blocked " + t);
        for (WorldTile t : Native950BHermodEncounter.phantomSources())
            if (!Native950BossAreas.floorFree(t, 1)) throw new IllegalStateException("Armoured phantom spawn tile blocked " + t);
        Native950BHermodEncounter.verifyData();
    }

    static boolean same(WorldTile a, WorldTile b) {
        return a != null && b != null && a.getX() == b.getX() && a.getY() == b.getY() && a.getPlane() == b.getPlane();
    }

    static List<NPC> phantoms(Native950BossBattle b) {
        List<NPC> out = new ArrayList<>();
        if (b == null || b.closed()) return out;
        for (NPC n : b.npcs()) if (n.getId() == PHANTOM && !n.isDead() && !n.hasFinished()) out.add(n);
        return out;
    }
}
