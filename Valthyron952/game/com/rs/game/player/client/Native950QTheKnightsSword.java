package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * The Knight's Sword (catalogue key 8, definition 261): RS3 wiki
 * <a href="https://runescape.wiki/w/The_Knight%27s_Sword">The Knight's Sword</a>, its Quick guide,
 * <a href="https://runescape.wiki/w/Transcript:The_Knight%27s_Sword">Transcript:The Knight's Sword</a>,
 * Transcript:Thurgo, Transcript:Squire Asrol, Transcript:Sir Vyvin, "Blurite rock" and "Smithing XP lamp (The Knight's
 * Sword)", all read 23 Sep 2026.
 *
 * <p><b>Stages are the cache's own range.</b> The definition's only state variable is varp 2547 {started 1, completed
 * 7}; no multi-NPC or multiloc reads it (dossier morph table: none), so the values in between are chosen monotonic,
 * one per quick-guide step that changes what an NPC says: 1 accepted from Squire Asrol, 2 Reldo told the player about
 * the Imcando (skipped when The Giant Dwarf is complete: the quick guide), 3 Thurgo ate the redberry pie, 4 Thurgo asked
 * for a picture, 5 the squire named the portrait in Sir Vyvin's cupboard, 6 Thurgo has the portrait and wants a blurite
 * ore and two iron bars, 7 the squire has the sword (complete). Whether the player holds the portrait, the materials or
 * the finished sword is read from what they own, exactly as the transcript's branches are worded ("with the portrait
 * in the inventory", "if you have all of the required materials with you").
 *
 * <p><b>Flags</b> (legal rows only): stage 6 may carry {@link #SWORD_GIVEN} (the sword left the backpack, the completion
 * did not run yet: the squire completes on the next Chat); stage 7 may carry {@link #LAMP_USED} (the reward lamp was
 * rubbed, so Squire Asrol never replaces it - wiki: the lamp "can be reobtained from Squire Asrol" when lost).
 *
 * <p><b>Sir Vyvin's cupboard.</b> Retail: Sir Vyvin wanders his room and turns; he catches a player searching his
 * cupboard unless he is away from it, behind his door, looking at a wall, or being distracted by a friend (quick
 * guide). In this port he is a stationary city NPC (Falador table, wander 0), so APPROXIMATED: his attention is a fixed
 * cycle this module drives - he watches the room for {@link #VYVIN_WATCH} ticks, then looks at the west wall for
 * {@link #VYVIN_AWAY} ticks (turned with the verified NPC face-coordinate mask) - and a friend talking to him (another
 * player standing next to him in a conversation with him, {@link #distracting}) also holds his attention. He never
 * catches anyone when he is not in his room.
 *
 * <p><b>Thurgo stands still while he talks</b> ({@link #hold}): he wanders, and the router closes a conversation whose
 * NPC stops touching the player.
 */
final class Native950QTheKnightsSword extends Native950QuestBase {
    static final int KEY = 8, DEFINITION = 261, VARP = 2547;
    static final int STARTED = 1, RELDO_TOLD = 2, PIE_EATEN = 3, PICTURE_ASKED = 4, PORTRAIT_NAMED = 5, MATERIALS = 6, COMPLETE = 7;
    static final int SWORD_GIVEN = 1, LAMP_USED = 2;
    static final int THURGO = 604, SIR_VYVIN = 605, SQUIRE_ASROL = 606, RELDO = 2661;
    static final int PORTRAIT = 666, BLURITE_SWORD = 667, BLURITE_ORE = 668, IRON_BAR = 2351, REDBERRY_PIE = 2325, LAMP = 41355;
    static final int CUPBOARD = 2271, OPEN_CUPBOARD = 2272, TRAPDOOR = 9472, DUNGEON_LADDER = 32015;
    /** Blurite rocks (wiki "Blurite rock": 112896 at 3059,9564; 112897 at 3052,9564; 112898 at 3050,9565 and 3066,9581), mined by Native950Mining. */
    static final int[] BLURITE_ROCKS = {112896, 112897, 112898};
    static final int GIANT_DWARF = 54;
    static final double LAMP_XP = 12725;
    static final WorldTile SQUIRE_TILE = new WorldTile(2975, 3343, 0), RELDO_TILE = new WorldTile(3209, 3495, 0), THURGO_TILE = new WorldTile(3001, 3144, 0),
            VYVIN_TILE = new WorldTile(2983, 3335, 2), CUPBOARD_TILE = new WorldTile(2984, 3336, 2), VYVIN_WALL = new WorldTile(2981, 3335, 2),
            TRAPDOOR_TILE = new WorldTile(3008, 3150, 0), DUNGEON_ARRIVAL = new WorldTile(3009, 9550, 0);
    /** APPROXIMATED attention cycle (see the class comment): ticks watching the room, then ticks looking at the wall. */
    static final int VYVIN_WATCH = 10, VYVIN_AWAY = 5, VYVIN_CYCLE = VYVIN_WATCH + VYVIN_AWAY;
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.of(new Item(LAMP));

    private long vyvinTicks;
    private NPC vyvinSeen;

    Native950QTheKnightsSword() { super(KEY, DEFINITION, "The Knight's Sword"); }

    // ---- state -----------------------------------------------------------------------------------------------------
    @Override protected boolean legal(int stage, int flags) {
        switch (stage) {
            case 0: case STARTED: case RELDO_TOLD: case PIE_EATEN: case PICTURE_ASKED: case PORTRAIT_NAMED: return flags == 0;
            case MATERIALS: return flags == 0 || flags == SWORD_GIVEN;
            case COMPLETE: return flags == 0 || flags == LAMP_USED;
            default: return false;
        }
    }

    /** Thurgo takes the pie after Reldo's hint, or straight away once The Giant Dwarf is complete (quick guide). */
    boolean pieWanted(Player p) {
        return at(p, RELDO_TOLD) || at(p, STARTED) && Native950QuestRegistry.status(p, GIANT_DWARF) == 2;
    }
    boolean holdsPie(Player p) { return Native950QuestExchange.ordinaryHeld(p, REDBERRY_PIE, 1); }
    boolean holdsPortrait(Player p) { return Native950QuestExchange.ordinaryHeld(p, PORTRAIT, 1); }
    boolean holdsSword(Player p) { return Native950QuestExchange.ordinaryHeld(p, BLURITE_SWORD, 1); }
    static int count(Player p, int id) {
        int n = 0;
        for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == id && Native950QuestExchange.ordinary(i)) n += i.getAmount();
        return n;
    }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by talking to Squire Asrol in the", "courtyard of the White Knights' Castle in Falador.",
                    "Requirement: level 10 Mining.");
            case STARTED: return Arrays.asList("Squire Asrol has lost Sir Vyvin's heirloom sword.", "It was made by the Imcando dwarves. Reldo, the palace",
                    "librarian in Varrock, may know where they are.");
            case RELDO_TOLD: return Arrays.asList("Reldo says a few Imcando live near the cliffs of the", "Asgarnian southern peninsula. They REALLY like",
                    "redberry pie.");
            case PIE_EATEN: return Arrays.asList("Thurgo, an Imcando dwarf south of Port Sarim, enjoyed my", "redberry pie. I should ask him about the sword.");
            case PICTURE_ASKED: return Arrays.asList("Thurgo needs a picture of the sword before he can make it.", "I should ask Squire Asrol about one.");
            case PORTRAIT_NAMED: return Arrays.asList("A portrait of Sir Vyvin's father shows the sword. It is in", "the cupboard in Sir Vyvin's room at the top of the castle.",
                    "He must not catch me taking it. Then I take it to Thurgo.");
            case MATERIALS:
                if ((flags & SWORD_GIVEN) != 0) return Arrays.asList("I have given the sword to Squire Asrol.", "I should talk to him again.");
                return Arrays.asList("Thurgo needs a blurite ore and two iron bars for the sword.", "Blurite is mined in the Asgarnian Ice Dungeon, under the",
                        "hill east of Thurgo's hut. Then I take the sword to the squire.");
            default: return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", "Thurgo's copy of Sir Vyvin's sword fooled everyone.",
                    Native950QuestRewards.owed(p, this) ? "Squire Asrol is holding my Smithing XP lamp." : "Reward: 1 Quest Point, a 12,725 Smithing XP lamp.");
        }
    }
    @Override protected String owedLine(Player p) { return "Squire Asrol is holding your Smithing XP lamp: make room, then talk to him."; }

    // ---- ids ---------------------------------------------------------------------------------------------------------
    @Override public int[] npcIds() { return new int[]{SQUIRE_ASROL, RELDO, THURGO}; }
    @Override public int[] objectIds() { return new int[]{CUPBOARD, OPEN_CUPBOARD}; }
    @Override public int[] itemIds() { return new int[]{LAMP}; }

    static boolean squire(NPC n) { return Native950QuestReach.npcIn(n, SQUIRE_ASROL, 0, 2965, 3335, 2985, 3350); }
    static boolean reldo(NPC n) { return Native950QuestReach.npcIn(n, RELDO, 0, 3200, 3485, 3220, 3505); }
    static boolean thurgo(NPC n) { return Native950QuestReach.npcIn(n, THURGO, 0, 2990, 3130, 3015, 3160); }
    static boolean vyvin(NPC n) { return Native950QuestReach.npcIn(n, SIR_VYVIN, 2, 2975, 3325, 2995, 3345); }

    /**
     * Conversation reach: the guide's {@link Native950QuestReach#nearNpc} (touching, or across a counter), the same rule
     * the router enforces every tick on the NPC a conversation was opened with ({@code Native950Interactions
     * .dialogueNpcAvailable}). Thurgo wanders (spawns.json wander 5), so {@link #hold} keeps him standing while he talks;
     * a looser guard here would not help, because the router closes the conversation as soon as he steps away.
     */
    boolean talking(Player p, NPC n) {
        return (squire(n) || reldo(n) || thurgo(n)) && Native950QuestReach.nearNpc(p, n);
    }

    // ---- NPCs ----------------------------------------------------------------------------------------------------------
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (option != 1 || n == null || !"Talk to".equals(n.getNative950MenuOption(option))) return false;
        if (squire(n) || thurgo(n)) return true;
        if (reldo(n)) { int s = stage(p); return valid(p) && s >= STARTED && s <= MATERIALS; }
        return false;
    }
    /** Squire Asrol's "Chat." is the wiki's own entry (members' worlds also offer "About the Task System..."). */
    @Override public String topic(Player p, NPC n) {
        if (squire(n)) return "Chat.";
        if (reldo(n)) return "What do you know about the Imcando dwarves?";
        return null; // Thurgo: this script is his whole conversation (Transcript:Thurgo, "What would you like to ask about?")
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !talking(p, n)) return;
        verifyCacheBindings();
        Native950FaceLock.lock(p, n);
        BooleanSupplier guard = () -> talking(p, n);
        Native950QuestScript script = new Native950QuestScript(() -> squire(n) ? Native950QTheKnightsSwordDialogue.squire(this, p, n)
                : reldo(n) ? Native950QTheKnightsSwordDialogue.reldo(this, p, n) : Native950QTheKnightsSwordDialogue.thurgo(this, p, n), guard);
        p.getDialogueManager().startDialogue(script);
        if (p.getDialogueManager().getDialogue() == script) hold(p, n, script);
    }

    // ---- a wandering NPC stands still while it talks ---------------------------------------------------------------
    /** One open conversation holding its NPC still. */
    private static final class Hold {
        final NPC npc; final Dialogue script;
        Hold(NPC npc, Dialogue script) { this.npc = npc; this.script = script; }
    }
    /** Player -> the conversation that holds its NPC. */
    private final Map<Player, Hold> holds = new IdentityHashMap<>();
    /** Held NPC -> the wander radius it had before the first hold (restored when the last conversation with it ends). */
    private final Map<NPC, Integer> stilled = new IdentityHashMap<>();

    /**
     * Stops a wandering NPC (Thurgo) for as long as this conversation stays open. The live world walks every native NPC
     * each tick ({@code Native950World}, {@code NPC.processNative950Movement}), and the router closes a conversation the
     * moment its NPC no longer touches the player, so a wandering Thurgo cut his quest talks off mid-page. The pause is
     * the engine's own pattern for this ({@code Native950Divination.pauseHarvestWander}: wander 0 and no walk steps,
     * the previous radius restored afterwards). A stationary NPC is left alone.
     */
    void hold(Player p, NPC n, Dialogue script) {
        if (n == null || n.hasFinished() || !n.isNative950() || n.getNative950Wander() <= 0 && !stilled.containsKey(n)) return;
        holds.put(p, new Hold(n, script));
        if (!stilled.containsKey(n)) stilled.put(n, n.getNative950Wander());
        n.setNative950Wander(0);
        n.resetWalkSteps();
    }
    /** True while an open conversation holds {@code n} still. */
    boolean held(NPC n) {
        for (Hold h : holds.values()) if (h.npc == n) return true;
        return false;
    }
    /** Drops ended conversations; an NPC no conversation holds any more gets its wander radius back. */
    private void releaseHolds() {
        for (Iterator<Map.Entry<Player, Hold>> it = holds.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Player, Hold> e = it.next(); Player p = e.getKey(); Hold h = e.getValue();
            if (p.hasFinished() || !p.isActive() || p.getDialogueManager().getDialogue() != h.script || h.npc.hasFinished()) it.remove();
            else h.npc.resetWalkSteps();
        }
        for (Iterator<Map.Entry<NPC, Integer>> it = stilled.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<NPC, Integer> e = it.next(); NPC n = e.getKey(); int radius = e.getValue();
            if (!n.hasFinished() && held(n)) continue;
            it.remove();
            if (!n.hasFinished() && n.getNative950Wander() == 0) n.setNative950Wander(radius); // never override a later owner's decision
        }
    }

    // ---- transactions (every item move through Native950QuestExchange; the next row is legal before the exchange) ----
    /** Reldo's hint: stage 1 -> 2. */
    void reldoTold(Player p, NPC n) { if (talking(p, n) && at(p, STARTED)) set(p, RELDO_TOLD, 0); }

    /** Thurgo eats the pie: one redberry pie, stage 1 (Giant Dwarf done) or 2 -> 3. */
    boolean givePie(Player p, NPC n) {
        if (!talking(p, n) || !pieWanted(p)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(REDBERRY_PIE)}, new Item[0], () -> word(p),
                () -> talking(p, n) && pieWanted(p), () -> set(p, PIE_EATEN, 0));
    }
    /** Thurgo asks for a picture: stage 3 -> 4. */
    void pictureAsked(Player p, NPC n) { if (talking(p, n) && at(p, PIE_EATEN)) set(p, PICTURE_ASKED, 0); }
    /** The squire names the portrait: stage 4 -> 5. */
    void portraitNamed(Player p, NPC n) { if (talking(p, n) && at(p, PICTURE_ASKED)) set(p, PORTRAIT_NAMED, 0); }
    /** Thurgo takes the portrait: stage 5 -> 6. */
    boolean givePortrait(Player p, NPC n) {
        if (!talking(p, n) || !at(p, PORTRAIT_NAMED)) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(PORTRAIT)}, new Item[0], () -> word(p),
                () -> talking(p, n) && at(p, PORTRAIT_NAMED), () -> set(p, MATERIALS, 0));
    }
    /** Thurgo makes the sword: one blurite ore and two iron bars for one blurite sword, at stage 6 (the stage stays). */
    boolean makeSword(Player p, NPC n) {
        if (!talking(p, n) || !at(p, MATERIALS) || questFlags(p) != 0) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(BLURITE_ORE), new Item(IRON_BAR, 2)}, new Item[]{new Item(BLURITE_SWORD)}, () -> word(p),
                () -> talking(p, n) && at(p, MATERIALS) && questFlags(p) == 0, () -> { });
    }
    /** The sword goes to the squire: stage 6 -> 6 + SWORD_GIVEN in the same exchange (the dialogue narrates it only when it happened). */
    boolean handOverSword(Player p, NPC n) {
        if (!talking(p, n) || !at(p, MATERIALS) || questFlags(p) != 0) return false;
        return Native950QuestExchange.exchange(p, new Item[]{new Item(BLURITE_SWORD)}, new Item[0], () -> word(p),
                () -> talking(p, n) && at(p, MATERIALS) && questFlags(p) == 0, () -> set(p, MATERIALS, SWORD_GIVEN));
    }
    /**
     * The give-or-pend completion once the sword was handed over (6 + SWORD_GIVEN): the lamp is delivered in the
     * completion's own exchange, or owed and claimed from the squire later. An interrupted handover resumes here.
     */
    boolean completeHandover(Player p, NPC n) {
        if (!talking(p, n) || !at(p, MATERIALS) || questFlags(p) != SWORD_GIVEN) return false;
        Native950QuestRewards.complete(p, this, MATERIALS, 0, REWARD, () -> talking(p, n)); // commits 7 with flags 0 (+ DELIVERED)
        return Native950QuestRewards.delivered(p, this) || Native950QuestRewards.owed(p, this);
    }
    /** The owed lamp, once. */
    boolean claimLamp(Player p, NPC n) { return Native950QuestRewards.claim(p, this, REWARD, () -> talking(p, n)); }
    /** A lost, unrubbed lamp is replaced only when it is owned nowhere (backpack, worn, bank). */
    boolean lampReplaceable(Player p) {
        return at(p, COMPLETE) && Native950QuestRewards.delivered(p, this) && (questFlags(p) & LAMP_USED) == 0 && !Native950QuestExchange.owns(p, LAMP);
    }
    boolean replaceLamp(Player p, NPC n) {
        if (!talking(p, n) || !lampReplaceable(p)) return false;
        return Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(LAMP)}, () -> word(p), () -> talking(p, n) && lampReplaceable(p), () -> { });
    }

    // ---- the reward lamp: Rub is answered by the shared lamp owner, then remembered so the squire never replaces it ----
    @Override public boolean handlesItem(Player p, int id, String option) { return id == LAMP && "Rub".equalsIgnoreCase(option); }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (id != LAMP || !"Rub".equalsIgnoreCase(option)) return;
        Native950QuestLamps.verifyCacheBindings();
        if (!Native950QuestLamps.rub(p, slot, id, Native950QuestLamps.skill(id))) return;
        if (at(p, COMPLETE) && Native950QuestRewards.delivered(p, this) && (questFlags(p) & LAMP_USED) == 0) set(p, COMPLETE, flags(p) | LAMP_USED);
    }

    // ---- Sir Vyvin's cupboard ------------------------------------------------------------------------------------------
    static boolean cupboard(WorldObject o) {
        return o != null && (o.getId() == CUPBOARD || o.getId() == OPEN_CUPBOARD) && CUPBOARD_TILE.matches(o) && o.getType() == 10 && o.getRotation() == 1;
    }
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        return cupboard(o) && (option == 1 || option == 2 && o.getId() == OPEN_CUPBOARD);
    }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) || !Native950QuestReach.beside(p, o)) return;
        verifyCacheBindings();
        if (o.getId() == CUPBOARD) { World.spawnObject(new WorldObject(OPEN_CUPBOARD, o.getType(), o.getRotation(), o.getX(), o.getY(), o.getPlane())); return; }
        if (option == 2) { World.removeObject(o); return; } // Shut: the map's own closed cupboard returns
        search(p, o);
    }
    private void search(Player p, WorldObject o) {
        if (vyvinWatching(p)) {
            p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(say(SIR_VYVIN, "HEY! Just WHAT do you THINK you are DOING??? STAY OUT of MY cupboard!"),
                    box("Maybe you need to get Sir Vyvin further away from his cupboard...")), () -> Native950QuestReach.ready(p)));
            return;
        }
        if (at(p, PORTRAIT_NAMED) && !Native950QuestExchange.owns(p, PORTRAIT)) {
            if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(PORTRAIT)}, () -> word(p),
                    () -> Native950QuestReach.beside(p, o) && at(p, PORTRAIT_NAMED) && !Native950QuestExchange.owns(p, PORTRAIT) && !vyvinWatching(p), () -> { }))
                p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(item(PORTRAIT, "You find a small portrait in here which you take.")), () -> Native950QuestReach.ready(p)));
            else p.sendMessage("You don't have enough inventory space.");
            return;
        }
        p.sendMessage("There is just loads of junk in here.");
    }

    /** True while Sir Vyvin, in his room, would see this player at his cupboard (see the class comment). */
    boolean vyvinWatching(Player p) {
        NPC v = sirVyvin();
        if (v == null || !Native950QuestReach.inside(v, 2, 2981, 3334, 2985, 3336) || vyvinLookingAway()) return false;
        for (Player other : World.getPlayers()) if (other != null && other != p && distracting(other, v)) return false; // a friend is talking to him
        return true;
    }
    /**
     * Another player holds Sir Vyvin's attention only while in a conversation WITH him (his own transcript - "Can I just
     * distract you for a minute?" is one of its topics - is a {@code Native950TranscriptD} whose first parameter is the
     * NPC) and standing beside him; any other open box (a caught player's own "HEY!" line, an item box) does not count.
     */
    static boolean distracting(Player other, NPC v) {
        if (other.hasFinished() || !other.isActive() || other.getPlane() != v.getPlane() || !other.withinDistance(v, 1)) return false;
        Dialogue d = other.getDialogueManager().hasDialogue() ? other.getDialogueManager().getDialogue() : null;
        return d != null && d.parameters != null && d.parameters.length > 0 && d.parameters[0] == v;
    }
    boolean vyvinLookingAway() { return vyvinTicks % VYVIN_CYCLE >= VYVIN_WATCH; }
    /** 0..{@link #VYVIN_CYCLE}-1: below {@link #VYVIN_WATCH} he watches the room, from it he looks at the wall. */
    int vyvinPhase() { return (int) (vyvinTicks % VYVIN_CYCLE); }
    /** World ticks this module has seen (the attention clock). */
    long vyvinClock() { return vyvinTicks; }

    /** The live Sir Vyvin of the Falador table (stationary at the wiki pin 2983,3335,2), found without loading a region. */
    NPC sirVyvin() {
        NPC v = vyvinSeen;
        if (v != null && World.containsNPC(v) && !v.hasFinished() && vyvin(v)) return v;
        vyvinSeen = null;
        Region region = World.getRegions().get(VYVIN_TILE.getRegionId());
        List<Integer> indexes = region == null ? null : region.getNPCsIndexes();
        if (indexes == null) return null;
        for (Integer index : indexes) {
            NPC n = index == null ? null : World.getNPCs().get(index);
            if (n != null && !n.hasFinished() && vyvin(n)) return vyvinSeen = n;
        }
        return null;
    }

    @Override public void onLogin(Player p) {
        if (!valid(p)) return;
        int s = stage(p);
        if (s > 0 && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, KEY); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.npc(RELDO_TILE, "Ask Reldo in Varrock Palace about the Imcando dwarves.", RELDO);
            case RELDO_TOLD:
                return Native950QuestGuide.Target.npc(THURGO_TILE, "Bring Thurgo a redberry pie south of Port Sarim.", THURGO);
            case PIE_EATEN:
                return Native950QuestGuide.Target.npc(THURGO_TILE, "Ask Thurgo about Sir Vyvin's lost sword.", THURGO);
            case PICTURE_ASKED:
                return Native950QuestGuide.Target.npc(SQUIRE_TILE, "Ask Squire Asrol where to find a picture of the sword.", SQUIRE_ASROL);
            case PORTRAIT_NAMED:
                if (!holdsPortrait(p))
                    return Native950QuestGuide.Target.object(CUPBOARD_TILE, CUPBOARD,
                            "Search Sir Vyvin's cupboard for the portrait while he is not watching.");
                return Native950QuestGuide.Target.npc(THURGO_TILE, "Take the portrait to Thurgo.", THURGO);
            case MATERIALS:
                if ((f & SWORD_GIVEN) != 0 || holdsSword(p))
                    return Native950QuestGuide.Target.npc(SQUIRE_TILE, "Give the blurite sword to Squire Asrol.", SQUIRE_ASROL);
                if (count(p, BLURITE_ORE) >= 1 && count(p, IRON_BAR) >= 2)
                    return Native950QuestGuide.Target.npc(THURGO_TILE, "Ask Thurgo to smith the blurite sword.", THURGO);
                return Native950QuestGuide.Target.object(TRAPDOOR_TILE, TRAPDOOR,
                        "Mine blurite ore in the dungeon under Thurgo's hut (need 2 iron bars too).");
            default:
                return null;
        }
    }

    /** Ended conversations release their NPC; Sir Vyvin's attention cycle turns him toward the west wall, then back toward his cupboard, on the transitions only. */
    @Override public void worldTick() {
        releaseHolds();
        vyvinTicks++;
        int phase = (int) (vyvinTicks % VYVIN_CYCLE);
        if (phase != 0 && phase != VYVIN_WATCH) return;
        NPC v = sirVyvin();
        if (v != null && !v.isDead()) v.setNextFaceWorldTile(phase == VYVIN_WATCH ? VYVIN_WALL : CUPBOARD_TILE);
    }

    // ---- tooling -------------------------------------------------------------------------------------------------------
    @Override public WorldTile devTile() { return new WorldTile(2977, 3342, 0); }

    // ---- cache ---------------------------------------------------------------------------------------------------------
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (q.points != 1 || q.members || q.miniquest() || variable() != VARP || varbit() || started() != STARTED || completed() != COMPLETE
                || q.skills.size() != 1 || q.skills.get(0)[0] != Skills.MINING || q.skills.get(0)[1] != 10 || !q.prerequisites.isEmpty() || q.pointRequirement != 0
                || !"12,725 Smithing XP lamp".equals(q.text(7818)) || !"Ability to smith blurite items".equals(q.text(7823)))
            throw new IllegalStateException("The Knight's Sword definition changed");
        int[] npcs = {THURGO, SIR_VYVIN, SQUIRE_ASROL, RELDO}; String[] names = {"Thurgo", "Sir Vyvin", "Squire Asrol", "Reldo"};
        for (int i = 0; i < npcs.length; i++) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(npcs[i]);
            if (!names[i].equals(d.name) || d.menuOptions == null || !"Talk to".equals(d.menuOptions[0]) || d.transformTo != null)
                throw new IllegalStateException("The Knight's Sword NPC changed " + npcs[i]);
        }
        int[] items = {PORTRAIT, BLURITE_SWORD, BLURITE_ORE, IRON_BAR, REDBERRY_PIE, LAMP};
        String[] itemNames = {"Portrait", "Blurite sword", "Blurite ore", "Iron bar", "Redberry pie", "Smithing XP lamp"};
        for (int i = 0; i < items.length; i++)
            if (!itemNames[i].equals(Native950CacheItems.definition(items[i]).getName()) || Native950CacheItems.definition(items[i]).noted)
                throw new IllegalStateException("The Knight's Sword item changed " + items[i]);
        if (Native950QuestLamps.skill(LAMP) != Skills.SMITHING || Native950QuestLamps.xp(LAMP) != LAMP_XP || Native950QuestLamps.minimumLevel(LAMP) != 1
                || !Native950QuestLamps.isRewardLamp(LAMP)) throw new IllegalStateException("Smithing XP lamp 41355 changed");
        options(CUPBOARD, "Cupboard", "Open"); options(OPEN_CUPBOARD, "Cupboard", "Search", "Shut");
        for (int rock : BLURITE_ROCKS) options(rock, "Blurite rock", "Mine");
        options(TRAPDOOR, "Trapdoor", "Climb-down"); options(DUNGEON_LADDER, "Ladder", "Climb-up");
        Native950MiningData.Rock row = Native950MiningData.rock("blurite rock");
        if (row == null || row.outputItem != BLURITE_ORE || row.level != 10) throw new IllegalStateException("The blurite rock is not a Mining table row");
    }
    private static void options(int id, String name, String... first) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (!name.equals(d.name) || d.options == null || d.transforms != null) throw new IllegalStateException("The Knight's Sword object changed " + id);
        for (int i = 0; i < first.length; i++) if (!first[i].equals(d.options[i])) throw new IllegalStateException("The Knight's Sword object option changed " + id);
    }
}
