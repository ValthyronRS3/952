package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Actions;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static com.rs.game.player.client.Native950QPriestInPeril.*;

/**
 * Priest in Peril start to finish through {@link Native950QuestAcceptanceKit}, in the order of the RS3 wiki Quick guide:
 * King Roald, the knock at the temple door, the guardian dog (the cache's own multi-NPC 15255 table per viewer), the
 * king's rage, the temple door opening, a monk's golden key, the monuments (key swap, a golden tool, Study and Take-from),
 * the well, the cell (conversation through the bars, the iron key), Drezel's blessing, the coffin, the mausoleum speech,
 * 50 essence in five hand-ins with the final one refused on a full backpack, completion, the lamp, post-quest lines,
 * the Wolfbane reclaim and malformed rows. Every step is an encrypted client input through the real router.
 */
public final class Native950QPriestInPerilAcceptance {
    static final String REWARD_LINES = "1 Quest Point<br>1,406 Prayer XP lamp<br>The blessed wolfbane dagger<br>5 kudos from Historian Minas at the Varrock Museum";
    static final WorldTile TEMPLE = new WorldTile(3405, 3485, 0), CRYPT = GUARDIAN_TILE;
    /** The ground floor's two "Climb up" staircases (generic navigation; 102043 is the north one, pinned in quest-84-950.properties). */
    static final int STAIRS_GROUND = 102044, STAIRS_GROUND_NORTH = 102043;

    /** Talk to King Roald: when the shared chooser is up, pick this quest's entry; then {@code choices}. */
    static void roald(Native950QuestAcceptanceKit k, NPC roald, String topic, Object... choices) {
        k.open(roald);
        if (k.f.dialogue() == 1188 && k.menu().contains(topic)) k.choose(topic);
        k.dialogue(choices);
    }
    /** Continues the chatbox item box (1189, answered at component 20) after checking its text. */
    static void itemBox(Native950QuestAcceptanceKit k, String text) {
        k.expectFace(1189).expectText(1189, 3, text).respond(1189, 20, -1).tick(1);
    }
    /**
     * Clicks option 1 of a door from the tile the player stands on (the kit's object() always stands on the first
     * in-reach tile, which for these doors is the outside one): a real encrypted object click, decoded and routed.
     */
    static void clickHere(Native950QuestAcceptanceKit k, WorldObject o) throws Exception { clickHere(k, o, 1); }
    /** Option {@code option} of {@code o} clicked from where the player stands: the router walks there itself (its own route). */
    static void clickHere(Native950QuestAcceptanceKit k, WorldObject o, int option) throws Exception {
        unlocked(k);
        k.f.objectClick(o, option, o.getId());
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.ObjectAction && ((Native950Actions.ObjectAction) a).objectId() == o.getId() && ((Native950Actions.ObjectAction) a).option() == option
                && ((Native950Actions.ObjectAction) a).x() == o.getX() && ((Native950Actions.ObjectAction) a).y() == o.getY(), "object option " + option + " on " + o.getId() + " decoded");
        k.tick(8);
        unlocked(k);
    }
    /** A staircase clicked from where the player stands, far from it: ticks until the router's walk and the climb have changed the plane (at most 40 ticks). */
    static void climbHere(Native950QuestAcceptanceKit k, WorldObject o) throws Exception {
        int plane = k.p().getPlane();
        clickHere(k, o, 1);
        for (int i = 0; i < 32 && k.p().getPlane() == plane; i++) k.tick(1);
        unlocked(k);
    }
    /** A gate clicked from where the player stands, far from it: ticks until the router's walk has reached it and swung it open (at most 40 ticks). */
    static void openHere(Native950QuestAcceptanceKit k, WorldObject gate) throws Exception {
        clickHere(k, gate, 1);
        for (int i = 0; i < 32 && closed(gate); i++) k.tick(1);
        k.check(!closed(gate), "Open on gate " + gate.getId() + " from afar walked to it and opened it (player at " + k.p() + ")");
        unlocked(k);
    }
    static boolean closed(WorldObject o) {
        WorldTile t = new WorldTile(o.getX(), o.getY(), o.getPlane());
        for (int slot = 0; slot <= 3; slot++) { WorldObject w = World.getObjectWithSlot(t, slot); if (w != null && w.getId() == o.getId() && w.getRotation() == o.getRotation()) return true; }
        return false;
    }
    /**
     * A door, stair or ladder move locks the player for its ticks in WALL-CLOCK time (Player.lock: ticks x 600 ms), and the
     * kit's ticks do not wait for it: the next world click would be refused "You cannot move to that interaction right now".
     */
    static void unlocked(Native950QuestAcceptanceKit k) throws Exception {
        for (int i = 0; i < 60 && k.p().isLocked(); i++) Thread.sleep(50);
        k.check(!k.p().isLocked(), "the player is no longer locked by the last move");
    }
    /** An object option that moves the player (door, stairs, ladder, mausoleum): waits out the move's lock on both sides. */
    static Native950QuestAcceptanceKit through(Native950QuestAcceptanceKit k, WorldObject o, String option) throws Exception {
        unlocked(k); k.object(o, option).tick(2); unlocked(k); return k;
    }
    static void standsOn(Native950QuestAcceptanceKit k, WorldTile t, String what) {
        k.check(k.p().getX() == t.getX() && k.p().getY() == t.getY() && k.p().getPlane() == t.getPlane(), what + ": expected " + t + ", at " + k.p());
    }
    /** Talk-to clicked from where the player stands (the kit's talk() stands beside the NPC first): the router walks there itself. */
    static void talkHere(Native950QuestAcceptanceKit k, NPC n) throws Exception {
        unlocked(k);
        k.f.npcClick(n, 1);
        Native950Actions.Action a = k.decoded();
        k.check(a instanceof Native950Actions.NpcAction && ((Native950Actions.NpcAction) a).option() == 1 && ((Native950Actions.NpcAction) a).index() == n.getIndex(), "Talk-to on " + n.getId() + " decoded");
        k.tick(8);
        k.check(k.conversing(), "Talk-to on " + n.getId() + " from " + k.p() + " opens a conversation");
    }
    /** A live temple monk (either lower floor) this acceptance has not killed yet (monks wander, so they are found, not addressed by tile). */
    static NPC freshMonk(Native950QuestAcceptanceKit k, Set<NPC> used) {
        for (NPC n : World.getNPCs())
            if (n != null && !n.hasFinished() && !n.isDead() && templeMonk(n) && !used.contains(n)) { used.add(n); return n; }
        throw new AssertionError("no live temple monk left");
    }
    /** An encrypted Attack until the monk dies; returns what appeared on the ground for this player. Bones are the wiki's 100% drop. */
    static List<String> killMonk(Native950QuestAcceptanceKit k, NPC monk) {
        k.mark().kill(monk).tick(1);
        List<String> gains = k.groundGainsSinceMark();
        k.check(dropped(gains, BONES) && gains.stream().allMatch(g -> dropped(g, BONES) || dropped(g, GOLDEN_KEY) || dropped(g, ZAMORAK_ROBE_TOP) || dropped(g, ZAMORAK_ROBE_BOTTOM)),
                "a monk drops Bones (always), a Zamorak robe piece (1/22 each) and nothing else but the quest key, got " + gains);
        return gains;
    }
    static boolean dropped(List<String> gains, int id) { return gains.stream().anyMatch(g -> dropped(g, id)); }
    private static boolean dropped(String gain, int id) { return gain.matches("\\d+ x " + id + " \\(.*"); }

    public static void main(String[] args) {
        Native950QuestAcceptanceKit.main(args, "Priest in Peril", KEY, new WorldTile(3221, 3472, 0), k -> {
            Native950QPriestInPeril quest = (Native950QPriestInPeril) Native950QuestRegistry.implementation(KEY);
            k.check(quest != null, "Priest in Peril is registered as its module class");

            // ---- A/B: pins ran in main(); 14 authored rows placed once; the standing king and dog are used, never duplicated
            k.populate(r -> Native950QuestSpawns.ensure(quest, r), 14, TEMPLE, CRYPT);
            k.liveWorld(ROALD_TILE, TEMPLE, CRYPT);
            k.expectPlacedOnce(KING_ROALD, ROALD_TILE).expectPlacedOnce(CERBERUS, CRYPT).expectPlacedOnce(CERBERUS_GUARD, CRYPT).expectPlacedOnce(LYCURGUS, CRYPT)
                    .expectPlacedOnce(DREZEL, DREZEL_CELL_TILE).expectPlacedOnce(DREZEL, DREZEL_MAUSOLEUM_TILE);
            for (int[] r : MONK_ROWS) k.check(k.npcs(r[0], new WorldTile(r[1], r[2], r[3]), 0).size() == 1, "monk " + r[0] + " placed once at " + r[1] + "," + r[2] + "," + r[3]);
            NPC roald = k.npc(KING_ROALD, ROALD_TILE), cellDrezel = k.npc(DREZEL, DREZEL_CELL_TILE), cryptDrezel = k.npc(DREZEL, DREZEL_MAUSOLEUM_TILE);
            NPC cerberus = k.npc(CERBERUS, CRYPT), guard = k.npc(CERBERUS_GUARD, CRYPT), lycurgus = k.npc(LYCURGUS, CRYPT);
            NPC monk = k.npc(MONK, 3407, 3482, 0), monk2 = k.npc(OTHER_MONK, 3412, 3486, 0);
            WorldObject door = k.object(LARGE_DOOR_SOUTH, 3404, 3485, 0), cellDoor = k.object(CELL_DOOR, 3412, 3484, 2), coffin = k.object(COFFIN, 3410, 3485, 2);
            WorldObject well = k.object(WELL, 3422, 9889, 0), mausoleum = k.object(MAUSOLEUM, 3405, 3505, 0), ladder = k.object(LADDER, 3405, 9907, 0), gate = k.object(GATE, 3405, 9895, 0);
            WorldObject keyMonument = k.object(MONUMENTS[0].object, MONUMENTS[0].x, MONUMENTS[0].y, 0), needleMonument = k.object(MONUMENTS[1].object, MONUMENTS[1].x, MONUMENTS[1].y, 0);
            WorldObject stairs0 = k.object(STAIRS_GROUND, 3414, 3480, 0), stairs1 = k.object(STAIRS_UP, 3406, 3482, 1), stairs2 = k.object(STAIRS_DOWN, 3407, 3483, 2),
                    stairs1Down = k.object(STAIRS_FIRST_SOUTH, 3414, 3480, 1), stairs0North = k.object(STAIRS_GROUND_NORTH, 3414, 3490, 0), stairs1North = k.object(STAIRS_FIRST_NORTH, 3414, 3490, 1);
            WorldObject drezelGate = k.object(DREZEL_GATE, 3432, 9897, 0);
            k.giveSkills(Skills.ATTACK, 99, Skills.STRENGTH, 99, Skills.DEFENCE, 99, Skills.HITPOINTS, 99, Skills.PRAYER, 10);
            int qp = k.questPoints();

            // ---- C: nothing before the start; the guardian is the cache's value-0/1 form for this player ----------------------
            k.at(3405, 9905, 0).expectVisible(guard, true).expectVisible(cerberus, false).expectVisible(lycurgus, false);
            k.at(3439, 9894, 0).expectVisible(cryptDrezel, false);
            k.at(3412, 3486, 2).expectVisible(cellDrezel, true);
            k.mark().object(door, "Enter").expectTranscript("This door is securely locked from inside.").dialogue().expectStage(0).expectNoReward();
            k.object(cellDoor, "Interact").expectTranscript("This door is securely locked shut.").dialogue().expectStage(0);

            // ---- D: Not Right Now, the shared requirement gate, a walked-away answer, then Accept -----------------------------------
            roald(k, roald, "Greet the king.");
            k.expectTranscript("me: Greetings, your majesty.", "npc: Well hello there. What do you want?", "me: I am looking for a quest!",
                    "npc: A quest you say?", "npc: Are you aware of the temple east of here?", "me: No, I don't think I know it...", "npc: Be a sport and go make sure")
                    .expectMenu("Accept Quest", "Not Right Now");
            k.choose("Not Right Now").dialogue().expectTranscript("me: No, that sounds boring.", "npc: Yes, I dare say it does.").expectStage(0).expectNoReward();
            Native950QuestCatalog.Quest def = Native950QuestCatalog.get(KEY); def.skills.add(new int[]{Skills.COOKING, 99});
            try { roald(k, roald, "Greet the king.", "Accept Quest"); k.expectRequirementRefusal(); } finally { def.skills.clear(); }
            roald(k, roald, "Greet the king."); k.walkAway().rawChoose(1).expectRejected().expectStage(0);
            k.expectFails("stage 1 before Accept", () -> k.expectStage(STARTED));
            roald(k, roald, "Greet the king."); k.choose("Accept Quest").expectStage(STARTED).expectStatus(1);
            k.replay().expectRejected().expectStage(STARTED);
            k.dialogue().expectTranscript("me: Sure. I don't have anything better to do right now.", "npc: Many thanks adventurer! I would have sent one of my squires");
            k.relog();
            roald(k, roald, "Talk about Priest in Peril.", "Who's Drezel?");
            k.expectTranscript("npc: You have news of Drezel for me?", "me: Who's Drezel?", "npc: Drezel is the priest who lives in the Temple", "me: Ooooooooh, THAT Drezel.");

            // ---- Quick guide: knock at the temple door (2 Knock / 1 Roald sent me / 1 Yes) ------------------------------------------
            k.object(door, "Enter").expectMenu("Open the door.", "Knock at the door.");
            k.walkAway().rawChoose(2).expectRejected().expectStage(STARTED);
            k.object(door, "Enter").choose("Open the door.").dialogue().expectLine("This door is securely locked from inside.").expectMenu("Open the door.", "Knock at the door.");
            k.choose("Knock at the door.").dialogue().expectTranscript("You knock at the door...<br>You hear a voice from inside.", "npc: Who are you, and what do you want?")
                    .expectMenu("Roald sent me to check on Drezel.", "Hello. I just moved in next door...", "I hear this place is of historic interest...", "The council sent me to check your pipes.", "Farewell.");
            k.choose("Hello. I just moved in next door...").dialogue().expectTranscript("npc: What's 'coffee'?", "npc: Who ARE you?").expectMenu("Roald sent me to check on Drezel.", "Hello. I just moved in next door...",
                    "I hear this place is of historic interest...", "The council sent me to check your pipes.", "Farewell.");
            k.choose("Roald sent me to check on Drezel.").dialogue().expectTranscript("npc: Hello, my name is Drevil.", "npc: (Drezel!)", "npc: Will you do me a favour, bold adventurer?").expectMenu("Yes.", "No.");
            k.choose("No.").dialogue().expectTranscript("me: No, something about all this is very suspicious.", "as sure as my name is Dibzil.").expectStage(STARTED);
            k.expectFails("the dog is attackable before the favour", () -> k.at(3405, 9905, 0).expectVisible(cerberus, true));
            // a stale "Yes.": the row moves on while the favour menu is open (another session, the dev command); the answer re-checks its stage and changes nothing
            int knockFlags = k.flags();
            k.object(door, "Enter").dialogue("Knock at the door.", "Roald sent me to check on Drezel.").expectMenu("Yes.", "No.");
            k.stage(DOG_KILLED, knockFlags).choose("Yes.").dialogue().expectStage(DOG_KILLED, knockFlags).expectNoLine("Thanks, buddy!");
            k.stage(STARTED, knockFlags);
            k.object(door, "Enter").dialogue("Knock at the door.", "Roald sent me to check on Drezel.", "Yes.");
            k.expectTranscript("me: Sure.<br>I'm a helpful person!", "npc: You see that mausoleum to the north?", "me: As you wish.<br>One dead dog coming up.").expectStage(KILL_DOG);
            k.replay().expectRejected().expectStage(KILL_DOG);
            k.at(3405, 9905, 0).expectVisible(guard, false).expectVisible(cerberus, true);
            Native950QuestTestFixture stranger = k.viewer("pipstranger", 3405, 9904, 0);   // a second player who never started: still the value-0 guardian
            k.expectNpcVisible(stranger, cerberus, false).expectNpcVisible(stranger, guard, true);
            k.relog();
            k.object(door, "Enter").dialogue("Knock at the door.").expectTranscript("me: What am I supposed to be doing again?", "good old Delzig", "npc: *cough*<br>For good old Drezel.");
            roald(k, roald, "Talk about Priest in Peril.");
            k.expectTranscript("me: Well... I went to the temple like you asked me to...", "npc: I expect you to offer him your full assistance in whatever he needs.").expectStage(KILL_DOG);

            // ---- go north and enter the mausoleum; kill Cerberus ---------------------------------------------------------------
            through(k, mausoleum, "Enter"); standsOn(k, new WorldTile(3405, 9906, 0), "the mausoleum leads underground");
            k.expectFails("stage 3 before the kill", () -> k.expectStage(DOG_KILLED));
            k.kill(cerberus).expectStage(DOG_KILLED);
            k.at(3405, 9905, 0).expectVisible(guard, false).expectVisible(lycurgus, false);
            through(k, ladder, "Climb-up"); standsOn(k, new WorldTile(3405, 3504, 0), "the ladder leads back up");
            k.relog();
            k.object(door, "Enter").dialogue("Knock at the door.").expectTranscript("npc: You again?<br>What do you want now?", "me: I killed that dog for you.", "'Buddy'!").expectStage(DOG_KILLED);

            // ---- teleport to Varrock and talk to King Roald ------------------------------------------------------------------------
            roald(k, roald, "Talk about Priest in Peril.");
            k.expectTranscript("me: Yeah, I spoke to the guys at the temple", "npc: YOU DID WHAT???", "npc: You get back there and do whatever is necessary", "me: Y-yes your Highness.").expectStage(RETURN);
            k.relog();
            roald(k, roald, "Talk about Priest in Peril.");
            k.expectTranscript("npc: AND MORE IMPORTANTLY, WHY HAVEN'T YOU ENSURED THE BORDER TO MORYTANIA IS SECURE YET?", "npc: NO NEED TO SHOUT???", "NOW GO!");

            // ---- Making things right: the door opens now; kill a monk for the golden key --------------------------------------------
            through(k, door, "Enter"); standsOn(k, DOOR_SOUTH_IN, "the temple door lets the player in");
            clickHere(k, door); standsOn(k, DOOR_SOUTH_OUT, "and out again");
            through(k, door, "Enter"); standsOn(k, DOOR_SOUTH_IN, "and in again");
            k.expectFails("a golden key before a monk dies", () -> k.expectItem(GOLDEN_KEY, 1));
            Set<NPC> killed = Collections.newSetFromMap(new IdentityHashMap<>()); killed.add(monk); killed.add(monk2);
            List<String> loot = killMonk(k, monk);
            k.check(dropped(loot, GOLDEN_KEY), "the monk dropped a golden key: " + loot).pickup(GOLDEN_KEY).expectItem(GOLDEN_KEY, 1);
            loot = killMonk(k, monk2);
            k.check(!dropped(loot, GOLDEN_KEY), "no second golden key while one is in the backpack: " + loot);
            through(k, stairs0, "Climb up").check(k.p().getPlane() == 1, "the staircase leads to the first floor, at " + k.p());
            k.walkTo(3408, 3483); clickHere(k, stairs1, 1); standsOn(k, TOP_FLOOR_ARRIVAL, "the first-floor staircase leads to the top floor (the router walks to its one free tile)");

            // ---- Drezel through the bars (golden key in hand): walked from the staircase to the cell door, clicked from there ------------------
            k.walkTo(CELL_OUT.getX(), CELL_OUT.getY()); clickHere(k, cellDoor); k.dialogue("You're right, we don't.", "No.");
            k.expectTranscript("The key is of similar size to the lock, but does not fit.", "me: Hello.", "npc: Oh! You do not appear to be one of those Zamorakians",
                    "me: My name's " + k.p().getDisplayName() + ".", "me: You're right, we don't.", "me: Ha! NO! You can rot in there", "npc: Oooooh... I knew it was too good to be true").expectStage(RETURN, 0);
            k.object(cellDoor, "Interact").dialogue("Tell me anyway.", "Yes.");
            k.expectTranscript("me: Tell me anyway.", "npc: and of the seven warrior priests who died here long ago", "npc: the army of evil that lurks to the east",
                    "npc: So what do you say adventurer?", "me: Yes, of course.", "npc: there is a vampyre in that coffin over there.", "me: Okay, well first thing's first; let's get you out of here.").expectStage(RETURN, CELL_TALKED);
            k.object(cellDoor, "Interact").dialogue().expectTranscript("npc: How goes it adventurer?", "me: I have this key I took from one of those Zamorakian monks!", "npc: Excellent work adventurer! Quickly, try it on the door");
            k.use(GOLDEN_KEY, cellDoor).expectMessage("The key is a similar size to the lock, but does not fit.").expectStage(RETURN, CELL_TALKED).expectItem(GOLDEN_KEY, 1);
            k.object(coffin, "Interact").dialogue().expectTranscript("me: It sounds like there's something alive inside it.");
            // and all the way out again: the top-floor staircase, the ground-floor staircase, the temple door from inside
            k.walkTo(3409, 3483); clickHere(k, stairs2, 1); standsOn(k, FIRST_FLOOR_ARRIVAL, "the top-floor staircase leads down");
            clickHere(k, stairs1Down, 1); standsOn(k, new WorldTile(3414, 3482, 0), "the first-floor staircase leads down (the router walks to its stand tile)");
            // the north pair once: the ground floor's 102043 (generic) up, the first floor's 102046 (claimed) down
            climbHere(k, stairs0North); standsOn(k, new WorldTile(3414, 3489, 1), "the north staircase leads up (generic navigation, the router walks to it)");
            climbHere(k, stairs1North); standsOn(k, new WorldTile(3414, 3489, 0), "the first floor's north staircase leads down");
            k.walkTo(DOOR_SOUTH_IN.getX(), DOOR_SOUTH_IN.getY()); clickHere(k, door); standsOn(k, DOOR_SOUTH_OUT, "out of the temple");
            roald(k, roald, "Talk about Priest in Peril.");
            k.expectTranscript("me: I do indeed, sire. He has been imprisoned by some Zamorakian monks.", "npc: Ah, I see. In that case keep up the good work.");

            // ---- the mausoleum: through the gate, study the monuments, swap the golden key for the iron key ----------------------------
            through(k, mausoleum, "Enter").object(gate, "Open").walkTo(3405, 9891).walkTo(3415, 9884).walkTo(3416, 9889);
            k.object(keyMonument, "Study"); itemBox(k, MONUMENTS[0].inscription); k.expectNoDialogue();
            int hp = k.p().getHitpoints();
            k.object(keyMonument, "Take-from").expectChat("You try and take the iron key from the monumnet...", "A holy power prevents you from stealing from the monumnet!").tick(2)
                    .check(k.p().getHitpoints() == hp - hp / 10, "the holy power took 10% of the life points: " + hp + " -> " + k.p().getHitpoints()).expectItem(IRON_KEY, 0);
            k.p().setHitpoints(k.p().getMaxHitpoints());
            k.vetoDeletes(() -> k.use(GOLDEN_KEY, keyMonument));
            k.expectItem(GOLDEN_KEY, 1).expectItem(IRON_KEY, 0).expectStage(RETURN, CELL_TALKED);
            k.use(GOLDEN_KEY, keyMonument).expectMessage("You swap the Golden key for the Iron key.").expectItem(GOLDEN_KEY, 0).expectItem(IRON_KEY, 1).expectStage(RETURN, CELL_TALKED | KEY_SWAPPED);
            // the wiki's Golden key trivia: a monk killed after the swap drops another golden key (the iron key carried does not stop it) ...
            loot = killMonk(k, freshMonk(k, killed));
            k.check(dropped(loot, GOLDEN_KEY), "a monk killed after the swap drops another golden key: " + loot).pickup(GOLDEN_KEY).expectItem(IRON_KEY, 1);
            k.use(GOLDEN_KEY, keyMonument).expectMessage("You have already swapped the golden key for the iron key.").expectItem(IRON_KEY, 1).expectItem(GOLDEN_KEY, 1);
            // ... and a golden key left in the bank does not stop it either (the drop note: "when the player doesn't have one in their inventory")
            k.take(GOLDEN_KEY).bank(GOLDEN_KEY, 1);
            loot = killMonk(k, freshMonk(k, killed));
            k.check(dropped(loot, GOLDEN_KEY), "a banked golden key does not stop the drop: " + loot).pickup(GOLDEN_KEY).take(GOLDEN_KEY).expectStage(RETURN, CELL_TALKED | KEY_SWAPPED);
            k.use(IRON_KEY, keyMonument).dialogue().expectTranscript("me: I think this key is more useful to me right now than the Golden Key is.").expectItem(IRON_KEY, 1);
            k.object(keyMonument, "Take-from").expectMessage("You try and take the golden key from the monumnet...");
            k.p().setHitpoints(k.p().getMaxHitpoints());
            int needleBit = MONUMENTS[1].bit;
            k.give(NEEDLE, 1).use(NEEDLE, needleMonument).expectMessage("You swap your needle for the golden needle.").expectItem(NEEDLE, 0).expectItem(GOLDEN_NEEDLE, 1)
                    .expectStage(RETURN, CELL_TALKED | KEY_SWAPPED | needleBit);
            k.give(NEEDLE, 1).use(NEEDLE, needleMonument).expectMessage("You have already taken the golden needle.").expectItem(NEEDLE, 1).take(NEEDLE);
            k.use(GOLDEN_NEEDLE, needleMonument).dialogue().expectTranscript("me: You know... I think I'd rather keep the valuable solid gold needle.").expectItem(GOLDEN_NEEDLE, 1);
            k.object(needleMonument, "Study"); itemBox(k, MONUMENTS[1].inscription);

            // ---- fill a bucket from the well ------------------------------------------------------------------------------------------
            k.object(well, "Search").dialogue().expectTranscript("You look down the well and see the filthy polluted water of the River Salve moving slowly along.");
            k.give(RUNE_ESSENCE, 1).use(RUNE_ESSENCE, well).dialogue().expectTranscript("me: I should talk to Drezel first.").expectItem(RUNE_ESSENCE, 1).take(RUNE_ESSENCE);
            k.give(BUCKET, 1).use(BUCKET, well).expectMessage("You fill the bucket from the well.").expectItem(BUCKET, 0).expectItem(MURKY_WATER, 1).expectStage(RETURN, CELL_TALKED | KEY_SWAPPED | needleBit);
            // only this quest's items are claimed on the shared scenery (the well also serves three later quests with their own items)
            k.check(quest.acceptsItemOnObject(k.p(), well, BUCKET) && quest.acceptsItemOnObject(k.p(), well, PURE_ESSENCE) && quest.acceptsItemOnObject(k.p(), coffin, BLESSED_WATER)
                    && quest.acceptsItemOnObject(k.p(), cellDoor, IRON_KEY) && quest.acceptsItemOnObject(k.p(), keyMonument, GOLDEN_KEY) && quest.acceptsItemOnObject(k.p(), needleMonument, NEEDLE),
                    "the quest's own items are claimed on its scenery");
            k.check(!quest.acceptsItemOnObject(k.p(), well, BONES) && !quest.acceptsItemOnObject(k.p(), well, BUCKET_OF_WATER) && !quest.acceptsItemOnObject(k.p(), coffin, BONES)
                    && !quest.acceptsItemOnObject(k.p(), cellDoor, BUCKET) && !quest.acceptsItemOnObject(k.p(), keyMonument, NEEDLE) && !quest.acceptsItemOnObject(k.p(), needleMonument, GOLDEN_KEY),
                    "any other item falls through to the next owner");
            k.give(BONES, 1).use(BONES, well).expectNoLine("I should talk to Drezel first.").expectNoDialogue().expectItem(BONES, 1).expectStage(RETURN, CELL_TALKED | KEY_SWAPPED | needleBit).take(BONES);
            k.relog();

            // ---- Saradomin's blessing: the top floor, the iron key on the cell door, Drezel --------------------------------------------
            k.take(IRON_KEY).object(cellDoor, "Interact").dialogue();
            k.expectTranscript("This door is securely locked shut.", "me: I have some water from the Salve. It seems to have been desecrated though.", "npc: Almost certainly adventurer, but not from inside here.");
            k.give(IRON_KEY, 1);
            // "Talking to Drezel with the iron key" (a limitation, see the report): the router serves an NPC only when touching it or across
            // a counter, never through the cell's bars, so a Talk-to from the cell door opens nothing and changes nothing
            int barsFlags = k.flags();
            k.walkTo(CELL_OUT.getX(), CELL_OUT.getY()); unlocked(k); k.f.npcClick(cellDrezel, 1); k.tick(4);
            k.check(!k.conversing(), "Talk-to on the cell Drezel from the cell door opens nothing, chat " + k.chatSinceStep()).expectStage(RETURN, barsFlags).expectItem(IRON_KEY, 1);
            k.expectFails("the cell opens before the iron key is used", () -> k.expectStage(CELL_OPEN));
            // "Interact" with the iron key carried unlocks the door (the October 2022 behaviour) ...
            int rescueFlags = k.flags();
            k.object(cellDoor, "Interact").expectMessage("You unlock the cell door.").expectStage(CELL_OPEN, rescueFlags).dialogue().expectTranscript("npc: Oh! Thank you! You have found the key!").tick(2);
            unlocked(k);
            standsOn(k, CELL_IN, "the unlocked door lets the player into the cell");
            // ... and so does the quick guide's "Use the iron key on the cell door" (the row is put back to stage 4 to replay the step)
            clickHere(k, cellDoor); standsOn(k, CELL_OUT, "out of the cell");
            k.stage(RETURN, rescueFlags);
            k.take(IRON_KEY).object(cellDoor, "Interact").expectTranscript("This door is securely locked shut.").dialogue().expectStage(RETURN, rescueFlags);   // no key carried: locked
            k.give(IRON_KEY, 1);
            k.use(IRON_KEY, cellDoor).expectMessage("You unlock the cell door.").expectStage(CELL_OPEN, rescueFlags).dialogue().expectTranscript("npc: Oh! Thank you! You have found the key!").tick(2);
            unlocked(k);
            standsOn(k, CELL_IN, "the iron key used on the door lets the player into the cell");
            k.use(IRON_KEY, cellDoor).expectMessage("Nothing interesting happens.").expectStage(CELL_OPEN, rescueFlags);
            k.relog();
            clickHere(k, cellDoor); standsOn(k, CELL_IN, "the unlocked cell door lets the player in (the router walks to its outside tile first)");
            clickHere(k, cellDoor); standsOn(k, CELL_OUT, "and out");
            through(k, cellDoor, "Interact"); standsOn(k, CELL_IN, "and in");
            k.take(MURKY_WATER).talk(cellDrezel).expectTranscript("me: The key fitted the lock! You're free to leave now!", "me: Do you have any ideas about dealing with the vampyre?",
                    "npc: Maybe you should try and get hold of some from somewhere?");
            k.give(MURKY_WATER, 1).talk(cellDrezel).expectTranscript("me: I have some water from the Salve.", "npc: Yes, good thinking adventurer! Give it to me, I will bless it!")
                    .expectMessage("The priest blesses the water for you.").expectItem(MURKY_WATER, 0).expectItem(BLESSED_WATER, 1).expectStage(CELL_OPEN);
            k.talk(cellDrezel).expectTranscript("me: I have some blessed water from the Salve in this bucket.", "npc: Yes! Great idea!");
            roald(k, roald, "Talk about Priest in Peril.");
            k.expectTranscript("npc: Have you freed Drezel yet?", "me: Well, I found the key to his cell and unlocked it, but there's a vampyre in there stopping him leaving.");
            // the golden key drops only at the one stage it is used: none once the cell is open (Bones still)
            loot = killMonk(k, freshMonk(k, killed));
            k.check(!dropped(loot, GOLDEN_KEY), "no golden key once the cell is open: " + loot).expectStage(CELL_OPEN);

            // ---- the coffin: ordinary and murky water refused, blessed water seals it -----------------------------------------------------
            k.give(BUCKET_OF_WATER, 1).use(BUCKET_OF_WATER, coffin).dialogue().expectTranscript("me: I don't think pouring normal water on the coffin is going to help...").take(BUCKET_OF_WATER);
            k.take(BLESSED_WATER).give(MURKY_WATER, 1).object(coffin, "Interact").dialogue().expectTranscript("me: This water doesn't look particularly holy to me...")
                    .take(MURKY_WATER).give(BLESSED_WATER, 1).expectStage(CELL_OPEN);
            k.vetoDeletes(() -> k.use(BLESSED_WATER, coffin));
            k.expectStage(CELL_OPEN).expectItem(BLESSED_WATER, 1);
            k.use(BLESSED_WATER, coffin).expectMessage("You pour the blessed water over the coffin...").expectItem(BLESSED_WATER, 0).expectItem(BUCKET, 1).expectStage(COFFIN_SEALED);
            k.relog();
            through(k, cellDoor, "Interact");
            k.talk(cellDrezel).expectTranscript("me: I poured the blessed water over the vampyre's coffin.", "I will meet you down by the monument.", "npc: Look for me down there");
            k.expectStage(COFFIN_SEALED, CELL_TALKED | KEY_SWAPPED | needleBit | DREZEL_TOLD);
            k.talk(cellDrezel).expectTranscript("npc: I will meet you downstairs by the monuments.", "me: Okay.");
            roald(k, roald, "Talk about Priest in Peril.");
            k.expectTranscript("me: Yes sire. I used the blessed water from the Salve to trap him in his coffin.", "me: (sigh) Yes sire.");

            // ---- return to the mausoleum and speak with Drezel -------------------------------------------------------------------------
            // on foot from the monument room (reached on foot above) through gate 3445, the only way to Drezel; Talk-to from where the player stands
            k.at(3421, 9893, 0); openHere(k, drezelGate);
            k.walkTo(3439, 9895).expectVisible(cryptDrezel, true);
            k.expectFails("the essence stage before Drezel's assessment", () -> k.expectStage(ESSENCE));
            talkHere(k, cryptDrezel); k.dialogue().expectTranscript("npc: Ah, " + k.p().getDisplayName() + ". I see you finally made it down here.", "npc: Should an attack come",
                    "npc: Mages have an ore called 'rune essence'", "around fifty should be sufficient for the task.").expectStage(ESSENCE);
            k.at(3412, 3486, 2).expectVisible(cellDrezel, false);
            k.relog();

            // ---- 50 rune essence (or 25 pure): three hand-ins, the last refused on a full backpack ---------------------------------------
            k.talk(cryptDrezel).expectTranscript("me: What am I supposed to do again?", "npc: Find me fifty Rune Essences and bring them here to me.");
            // "Use rune essence on well" sits under "Cleansing the river": the line still plays while Drezel waits for the essence
            k.give(RUNE_ESSENCE, 1).use(RUNE_ESSENCE, well).dialogue().expectTranscript("me: I should talk to Drezel first.").expectItem(RUNE_ESSENCE, 1).expectStage(ESSENCE).take(RUNE_ESSENCE);
            k.give(RUNE_ESSENCE, 20);
            k.vetoDeletes(() -> k.talk(cryptDrezel));
            k.expectStage(ESSENCE).expectItem(RUNE_ESSENCE, 20);
            k.talk(cryptDrezel).expectTranscript("me: I brought you some Rune Essence.", "npc: Quickly, give it to me!").expectMessage("You give the priest your blank runes.")
                    .expectItem(RUNE_ESSENCE, 0).expectStage(ESSENCE + 20);
            k.talk(cryptDrezel).expectTranscript("me: How many more essences do I need to bring you?", "npc: I need 30 more.");
            k.give(PURE_ESSENCE, 9).talk(cryptDrezel).expectItem(PURE_ESSENCE, 0).expectStage(ESSENCE + 38);
            k.give(RUNE_ESSENCE, 1).talk(cryptDrezel).expectStage(ESSENCE + 39);
            k.talk(cryptDrezel).expectTranscript("npc: I need 11 more.");
            k.give(PURE_ESSENCE, 5).talk(cryptDrezel).expectStage(ESSENCE + 49);
            k.relog();
            k.clearBackpack().give(RUNE_ESSENCE, 28).mark();
            k.talk(cryptDrezel).expectTranscript("me: I brought you some more essences.", "npc: Quickly, give them to me!")
                    .expectMessage("You need to clear a space in your backpack to accept your reward.").expectNoLine("Excellent! That should do it!");
            k.expectStage(ESSENCE + 49).expectItem(RUNE_ESSENCE, 28).expectNoReward();
            k.relog();
            k.clearBackpack().give(RUNE_ESSENCE, 27).mark();
            k.vetoAdds(() -> k.talk(cryptDrezel));
            k.expectStage(ESSENCE + 49).expectItem(RUNE_ESSENCE, 27).expectNoReward();
            k.expectFails("complete before the last essence", () -> k.expectStatus(2));
            // walked away on Drezel's last closing line: the Continue that would hand over the essence is refused; nothing taken or given
            k.mark().open(cryptDrezel); k.cont().cont().cont().cont();
            k.expectLine("npc: it has the power to prevent werewolves").check(k.conversing(), "Drezel's last closing line is up");
            k.walkAway().expectNoDialogue();
            k.replay().expectRejected();
            k.expectStage(ESSENCE + 49).expectItem(RUNE_ESSENCE, 27).expectNoReward().expectStatus(1).expectNoChat("You give the priest your blank runes.");
            k.mark().talk(cryptDrezel).expectTranscript("me: I brought you some more essences.", "npc: Excellent! That should do it!", "npc: Please take this dagger;",
                    "npc: it has the power to prevent werewolves").expectMessage("You give the priest your blank runes.");
            k.expectCompleted(qp, REWARD_LINES);
            k.expectStage(COMPLETE, CELL_TALKED | KEY_SWAPPED | needleBit | DREZEL_TOLD | Native950QuestRewards.DELIVERED)
                    .expectItem(RUNE_ESSENCE, 26).expectItem(LAMP, 1).expectItem(WOLFBANE, 1);
            k.item(LAMP, "Rub").expectItem(LAMP, 0).expectXp(Skills.PRAYER, LAMP_XP);
            k.relog().expectVar(1297, qp + 1).check(k.questPoints() == qp + 1, "one quest point");

            // ---- I/J: post-quest ---------------------------------------------------------------------------------------------------------
            k.at(3405, 9905, 0).expectVisible(guard, false).expectVisible(lycurgus, true);
            k.mark().talk(cryptDrezel).expectTranscript("me: So can I pass through that barrier now?", "The dagger I have given you is named 'Wolfbane'",
                    "me: Okay, I will keep it equipped whenever I fight werewolves.").expectNoReward();
            k.expectStage(COMPLETE, CELL_TALKED | KEY_SWAPPED | needleBit | DREZEL_TOLD | POST_TALKED | Native950QuestRewards.DELIVERED);
            k.talk(cryptDrezel, "Well, I'm going to look around a bit more.").expectTranscript("npc: Greetings again adventurer.", "npc: Well, that sounds like a good idea.");
            k.take(WOLFBANE).mark().talk(cryptDrezel); itemBox(k, "Drezel hands you another Wolfbane."); k.expectOwned(WOLFBANE, 1).expectItem(WOLFBANE, 1).expectNoDialogue();
            k.take(WOLFBANE).bank(WOLFBANE, 1).talk(cryptDrezel, "Well, I'm going to look around a bit more.").expectOwned(WOLFBANE, 1).expectItem(WOLFBANE, 0);
            k.mark().object(keyMonument, "Study").expectMessage("A monument dedicated to the fallen.").object(keyMonument, "Take-from").expectMessage("It would be wrong to dishonour this monument.").expectNoReward();
            k.check(!quest.handlesNpc(k.p(), roald, 1), "the king is not claimed after the quest");
            // the king's ordinary transcript (npc-transcripts-950.tsv, guarded on this quest's status 2) answers now: the post-quest report
            k.mark().npc(roald, "Talk to").dialogue("Talk about Priest in Peril.").expectLine("I am happy to report that the situation at the Temple of Paterdomus has been sorted.")
                    .expectNoLine("YOU DID WHAT???").expectNoReward().expectStage(COMPLETE, CELL_TALKED | KEY_SWAPPED | MONUMENTS[1].bit | DREZEL_TOLD | POST_TALKED | Native950QuestRewards.DELIVERED).expectStatus(2);
            if (k.conversing()) k.walkAway();
            // after the quest a monk drops its Bones and never a golden key; essence on the well is no longer this quest's
            loot = killMonk(k, freshMonk(k, killed));
            k.check(!dropped(loot, GOLDEN_KEY), "no golden key after the quest: " + loot);
            k.check(!quest.acceptsItemOnObject(k.p(), well, RUNE_ESSENCE) && !quest.acceptsItemOnObject(k.p(), well, BUCKET), "the well's quest lines end with the quest");
            k.give(RUNE_ESSENCE, 1).use(RUNE_ESSENCE, well).expectNoLine("I should talk to Drezel first.").expectItem(RUNE_ESSENCE, 27).take(RUNE_ESSENCE);
            if (k.conversing()) k.walkAway();

            // ---- K: malformed saved rows (stages 7-9 and 61+ are never written; flags outside their stage) -------------------------------------
            k.expectMalformedRows(new int[]{7, 0}, new int[]{61, 0}, new int[]{STARTED, CELL_TALKED}, new int[]{RETURN, POST_TALKED}, new int[]{COMPLETE, 1 << 12}, new int[]{0, GOLD_MASK});
            // a malformed row claims nothing: the king plays only his ordinary lines, the mausoleum Drezel is not drawn and his Talk-to is refused
            int doneFlags = k.flags();
            k.stage(7, 0);
            k.check(!quest.handlesNpc(k.p(), roald, 1) && !quest.handlesNpc(k.p(), cryptDrezel, 1) && !quest.handlesNpc(k.p(), cellDrezel, 1), "a malformed row claims neither King Roald nor Drezel");
            k.mark().npc(roald, "Talk to").dialogue(); if (k.conversing()) k.walkAway();
            k.expectNoLine("A quest you say?").check(k.stage() == 7 && k.flags() == 0, "the malformed row 7/0 is unchanged, got " + k.stage() + "/" + k.flags()).expectNoReward();
            k.at(3439, 9895, 0).expectVisible(cryptDrezel, false);
            long refusedBefore = k.rejections(); k.f.npcClick(cryptDrezel, 1); k.tick(3);
            k.check(k.rejections() > refusedBefore && !k.conversing(), "Talk-to on the undrawn Drezel under a malformed row is refused").check(k.stage() == 7 && k.flags() == 0, "the malformed row 7/0 is unchanged, got " + k.stage() + "/" + k.flags()).expectNoReward();
            k.stage(COMPLETE, doneFlags);
            k.summary("pre-quest guardian form and locked doors, Not Right Now, the requirement gate, Accept, the knock (next door, Drevil, No/Dibzil, Yes), guardian multi-NPC 15255 "
                    + "per viewer (15256 -> 7711 -> gone -> Lycurgus), Cerberus killed through combat, the rage, the temple door per player, monks' Bones every kill and a golden key only at stage 4 "
                    + "when none is in the backpack (after the swap, with one banked; none while carried, at stage 5 or after the quest), real stairs (both pairs) and a walk to the cell door, the cell "
                    + "conversation, key and needle swaps, Study/Take-from, the well (essence line before and during the essence stage, other items fall through), the iron key (Interact and used on "
                    + "the door), the blessing, the coffin with a veto, gate 3445 and a walk to Drezel for the assessment, 50 essence in 5 hand-ins (veto, full backpack refused, add veto, walked away "
                    + "on the last closing line), " + qp + " -> " + (qp + 1) + " QP, lamp 1,406.2 Prayer XP, post-quest lines, Wolfbane reclaimed once, 6 malformed rows, nothing claimed on a malformed row");
        });
    }
}
