package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;

import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Shield of Arrav (catalogue key 15, definition 63): RS3 wiki
 * <a href="https://runescape.wiki/w/Shield_of_Arrav">Shield of Arrav</a>, its Quick guide and
 * <a href="https://runescape.wiki/w/Transcript:Shield_of_Arrav">Transcript:Shield of Arrav</a> (the 13 February 2017
 * rework: one player joins both gangs and may switch allegiance with Straven or Katrine), plus the pages of the book,
 * the intel report, the shield halves, the phoenix crossbow, Jonny the beard and the Weaponsmaster, all read 23 Sep 2026.
 *
 * <p><b>Stages.</b> The definition declares varp 2738 {started 1, completed 7} and nothing else: no multi-NPC or
 * multiloc reads it (quest-morphs.json: no morphs), and the only client scripts that read it (4035, 5200, 8232) test
 * {@code >= 7} and {@code > 0 && < 7}. The intermediate values are therefore this port's choice, monotonic in the
 * Quick guide's order: 1 accepted from Reldo, 2 read the book, 3 Reldo sent me to Baraek, 4 Baraek paid (the Phoenix
 * hideout is known), 5 Straven's task (Jonny the beard's intel report), 6 joined the Phoenix Gang (the rest of the
 * quest, including the whole Black Arm branch, is in the flags), 7 King Roald rewarded me.
 *
 * <p><b>Flags</b> (stages 6 and 7): {@link #HALF_PAID} Charlie holds 5 of his 10 coins; {@link #CHARLIE} Charlie told me
 * where the Black Arm Gang is; {@link #KATRINE_TASK} Katrine asked for two phoenix crossbows; {@link #BLACK_ARM} I was
 * initiated into the Black Arm Gang; {@link #CURRENT_BLACK_ARM} my current allegiance is the Black Arm Gang (else the
 * Phoenix Gang). Each implies the one before it; the gang bits survive completion (Heroes' Quest reads allegiance).
 */
final class Native950QShieldOfArrav extends Native950QuestBase {
    static final int KEY = 15, DEFINITION = 63;
    static final int STARTED = 1, READ_BOOK = 2, TOLD_BARAEK = 3, BARAEK_PAID = 4, STRAVEN_TASK = 5, PHOENIX = 6, COMPLETE = 7;
    static final int HALF_PAID = 1, CHARLIE = 2, KATRINE_TASK = 4, BLACK_ARM = 8, CURRENT_BLACK_ARM = 16, ALL_FLAGS = 31;
    // NPCs (dumps/npcs.txt names; the live world's placements, understand/npc-spawn-index.tsv)
    static final int RELDO = 2661, BARAEK = 547, STRAVEN = 644, JONNY = 645, CHARLIE_NPC = 641, KATRINE = 642, WEAPONSMASTER = 643, KING_ROALD = 648;
    // Items (dumps/items.txt; wiki infobox ids)
    static final int BOOK = 757, INTEL_REPORT = 761, RIGHT_HALF = 763, LEFT_HALF = 765, CROSSBOW = 767, RESTORED_SHIELD = 11164, COINS = 995;
    static final int REWARD_COINS = 1200, BARAEK_PRICE = 10, CHARLIE_PRICE = 10, CHARLIE_HALF = 5;
    // Map objects (950 map survey tools/quests100/ArravObjectSurvey.java)
    static final int BOOKCASE = 2402, CHEST = 2403, CUPBOARD = 2400, PHOENIX_DOOR = 2397, BLACK_ARM_DOOR = 2399, STASH_LADDER = 106460;
    static final WorldTile BOOKCASE_TILE = new WorldTile(3212, 3493, 0), CHEST_TILE = new WorldTile(3235, 9761, 0), CUPBOARD_TILE = new WorldTile(3189, 3385, 1),
            PHOENIX_DOOR_TILE = new WorldTile(3247, 9779, 0), BLACK_ARM_DOOR_TILE = new WorldTile(3185, 3388, 0), STASH_LADDER_TILE = new WorldTile(3252, 3384, 0);
    /** The Phoenix door (rotation 1: the north edge of its tile) and the Black Arm door (rotation 3: the south edge). */
    static final WorldTile PHOENIX_OUT = new WorldTile(3247, 9780, 0), PHOENIX_IN = new WorldTile(3247, 9779, 0),
            BLACK_ARM_OUT = new WorldTile(3185, 3387, 0), BLACK_ARM_IN = new WorldTile(3185, 3388, 0);
    /**
     * Wiki "Phoenix crossbow" item spawns (the weapon stash, floor 2): data/items/worldSpawns.json already places both
     * (Native950WorldSpawns), so the module places none; the stash ladder is the gate (Phoenix members only).
     */
    static final WorldTile[] CROSSBOW_TILES = {new WorldTile(3243, 3383, 1), new WorldTile(3245, 3385, 1)};
    static final WorldTile RELDO_TILE = new WorldTile(3209, 3495, 0), BARAEK_TILE = new WorldTile(3217, 3435, 0), STRAVEN_TILE = new WorldTile(3246, 9780, 0),
            JONNY_TILE = new WorldTile(3223, 3395, 0), CHARLIE_TILE = new WorldTile(3208, 3391, 0), KATRINE_TILE = new WorldTile(3186, 3385, 0),
            WEAPONSMASTER_TILE = new WorldTile(3246, 3384, 1), KING_ROALD_TILE = new WorldTile(3222, 3476, 0);

    Native950QShieldOfArrav() { super(KEY, DEFINITION, "Shield of Arrav"); }

    // ================================================================================================ state
    @Override protected boolean legal(int stage, int flags) {
        if (stage >= 0 && stage <= STRAVEN_TASK) return flags == 0;
        if (stage == PHOENIX) return consistent(flags);
        if (stage == COMPLETE) return consistent(flags) && (flags & HALF_PAID) == 0;
        return false;
    }
    /** Each gang flag implies the one before it; Charlie's half payment only before he has told me everything. */
    static boolean consistent(int f) {
        if ((f & ~ALL_FLAGS) != 0) return false;
        if ((f & HALF_PAID) != 0 && (f & CHARLIE) != 0) return false;
        if ((f & KATRINE_TASK) != 0 && (f & CHARLIE) == 0) return false;
        if ((f & BLACK_ARM) != 0 && (f & KATRINE_TASK) == 0) return false;
        return (f & CURRENT_BLACK_ARM) == 0 || (f & BLACK_ARM) != 0;
    }
    boolean has(Player p, int flag) { return (questFlags(p) & flag) != 0; }
    /** A Phoenix Gang member whose current allegiance is the Phoenix Gang. */
    boolean phoenixCurrent(Player p) { return valid(p) && stage(p) >= PHOENIX && !has(p, CURRENT_BLACK_ARM); }
    /** A Black Arm Gang member whose current allegiance is the Black Arm Gang. */
    boolean blackArmCurrent(Player p) { return valid(p) && stage(p) >= PHOENIX && has(p, CURRENT_BLACK_ARM); }
    /** Stage 6 or 7 with the Black Arm initiation done: the allegiance may be switched. */
    boolean bothGangs(Player p) { return valid(p) && stage(p) >= PHOENIX && has(p, BLACK_ARM); }
    /** Switches the current allegiance (Straven's / Katrine's "Join Gang" Yes), keeping every other bit. */
    boolean switchTo(Player p, boolean blackArm) {
        if (!bothGangs(p) || blackArmCurrent(p) == blackArm) return false;
        int f = flags(p) ^ CURRENT_BLACK_ARM;
        if (!legalRow(stage(p), f)) return false;
        set(p, stage(p), f);
        return true;
    }

    @Override public int[] completedState() { return new int[]{COMPLETE, CHARLIE | KATRINE_TASK | BLACK_ARM | CURRENT_BLACK_ARM | Native950QuestRewards.DELIVERED}; }

    @Override protected List<String> journal(Player p, int stage, int flags) {
        switch (stage) {
            case 0: return Arrays.asList("I can start this quest by talking to Reldo", "in the Varrock palace library.");
            case STARTED: return Arrays.asList("Reldo says a book called 'The Shield of Arrav' holds a quest.", "It is somewhere in the palace library.");
            case READ_BOOK: return Arrays.asList("The Phoenix Gang stole the Shield of Arrav from the museum;", "King Roald's 1,200 coin bounty still stands. I should tell Reldo.");
            case TOLD_BARAEK: return Arrays.asList("Reldo thinks Baraek, the fur trader in the market place,", "has connections with the Phoenix Gang.");
            case BARAEK_PAID: return Arrays.asList("Baraek says the Phoenix Gang hideout is down an alley south", "of the road east of Varrock's south gate: the VTAM Corporation.");
            case STRAVEN_TASK: return Arrays.asList("To join the Phoenix Gang I must kill Jonny the beard", "in the Blue Moon Inn and bring Straven his intelligence report.");
            case PHOENIX: {
                String gang = (flags & CURRENT_BLACK_ARM) != 0 ? "My current allegiance is the Black Arm Gang." : "My current allegiance is the Phoenix Gang.";
                if (Native950QuestExchange.owns(p, RESTORED_SHIELD)) return Arrays.asList(gang, "I have restored the Shield of Arrav: King Roald wants it.");
                if ((flags & BLACK_ARM) != 0) return Arrays.asList(gang, "Both halves of the shield are in the gang hideouts.", "Joined together, King Roald will want the shield.");
                if ((flags & KATRINE_TASK) != 0) return Arrays.asList(gang, "Katrine wants two phoenix crossbows from the Phoenix", "Gang's weapon stash east of the Phoenix hideout.");
                if ((flags & CHARLIE) != 0) return Arrays.asList(gang, "Charlie says the Black Arm Gang is down the alley west of him.", "I should talk to a lady called Katrine.");
                return Arrays.asList(gang, "Half of the shield is in the hideout's chest; the Black Arm Gang", "has the other half. Charlie the tramp may know where they are.");
            }
            default: return Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", Native950QuestRewards.owed(p, this)
                    ? "King Roald is holding my 1,200 coins until I make room." : "King Roald paid me 1,200 coins for the Shield of Arrav.");
        }
    }

    /** Params 7818-7823 are empty for this definition (pinned in verifyMore); the coin reward is params 6852 x 6864. */
    @Override public String rewards(Player p) {
        String owed = super.rewards(p);
        return "1,200 coins" + (owed.isEmpty() ? "" : "<br>" + owed);
    }
    @Override protected String owedLine(Player p) { return "King Roald is holding your 1,200 coins: make room, then talk to him."; }

    // ================================================================================================ cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (q.points != 1 || q.members || q.difficulty != Native950QuestR6Pins.NOVICE || q.miniquest() || !q.skills.isEmpty() || !q.prerequisites.isEmpty()
                || q.pointRequirement != 0 || variable() != 2738 || varbit() || started() != STARTED || completed() != COMPLETE)
            throw new IllegalStateException("Shield of Arrav definition changed");
        for (int param = 7818; param <= 7823; param++) if (!q.text(param).isEmpty()) throw new IllegalStateException("Shield of Arrav reward text changed: " + param);
        if (q.number(6852, -1) != COINS || q.number(6864, -1) != REWARD_COINS || q.number(887, -1) != COINS || q.number(949, -1) != 20
                || !"Talk to Reldo in the Varrock palace library.".equals(q.text(7814)) || !"You will need to defeat a level 1 enemy.".equals(q.text(7816)))
            throw new IllegalStateException("Shield of Arrav reward/requirement params changed");
        int[] npcs = {RELDO, BARAEK, STRAVEN, JONNY, CHARLIE_NPC, KATRINE, WEAPONSMASTER, KING_ROALD};
        String[] names = {"Reldo", "Baraek", "Straven", "Jonny the beard", "Charlie the Tramp", "Katrine", "Weaponsmaster", "King Roald"};
        for (int i = 0; i < npcs.length; i++) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(npcs[i]);
            if (!names[i].equals(d.name) || d.menuOptions == null || !"Talk to".equals(d.menuOptions[0]) || d.transformTo != null)
                throw new IllegalStateException("Shield of Arrav NPC changed " + npcs[i]);
        }
        NPCDefinitions jonny = NPCDefinitions.getNPCDefinitions(JONNY);
        if (!"Attack".equals(jonny.menuOptions[1]) || jonny.combatLevel != 1 || jonny.size != 1)
            throw new IllegalStateException("Jonny the beard changed");
        // the wiki Infobox Monster figures jonnyProfile() carries, against the cache's own combat params
        int[][] params = {{14, 4}, {29, 110}, {2865, 110}, {26, 1}, {641, 48}};
        for (int[] kv : params) {
            Object v = jonny.clientScriptData == null ? null : jonny.clientScriptData.get(kv[0]);
            if (!(v instanceof Integer) || (Integer) v != kv[1]) throw new IllegalStateException("Jonny the beard combat param " + kv[0] + " changed: " + v);
        }
        int[] items = {BOOK, INTEL_REPORT, RIGHT_HALF, LEFT_HALF, CROSSBOW, RESTORED_SHIELD, COINS};
        String[] itemNames = {"The Shield of Arrav book", "Intel report", "Broken shield", "Broken shield", "Phoenix crossbow", "Restored shield", "Coins"};
        for (int i = 0; i < items.length; i++) if (!itemNames[i].equals(Native950CacheItems.definition(items[i]).getName()) || Native950CacheItems.definition(items[i]).noted)
            throw new IllegalStateException("Shield of Arrav item changed " + items[i]);
        if (!"Read".equals(Native950CacheItems.definition(BOOK).inventoryOptions[0]) || !"Read".equals(Native950CacheItems.definition(INTEL_REPORT).inventoryOptions[0]))
            throw new IllegalStateException("Shield of Arrav readable items changed");
        int[] objects = {BOOKCASE, CHEST, CUPBOARD, PHOENIX_DOOR, BLACK_ARM_DOOR, STASH_LADDER};
        String[] objectNames = {"Bookcase", "Chest", "Cupboard", "Door", "Door", "Ladder"};
        String[] objectOps = {"Search", "Open", "Open", "Open", "Open", "Climb up"};
        int[] opIndex = {1, 0, 0, 0, 0, 0};
        for (int i = 0; i < objects.length; i++) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(objects[i]);
            if (!objectNames[i].equals(d.name) || d.options == null || !objectOps[i].equals(d.options[opIndex[i]]) || d.transforms != null)
                throw new IllegalStateException("Shield of Arrav object changed " + objects[i]);
        }
    }

    // ================================================================================================ ids
    @Override public int[] npcIds() { return new int[]{RELDO, BARAEK, STRAVEN, JONNY, CHARLIE_NPC, KATRINE, WEAPONSMASTER, KING_ROALD}; }
    @Override public int[] objectIds() { return new int[]{BOOKCASE, CHEST, CUPBOARD, PHOENIX_DOOR, BLACK_ARM_DOOR, STASH_LADDER}; }
    @Override public int[] itemIds() { return new int[]{BOOK, INTEL_REPORT, RIGHT_HALF, LEFT_HALF}; }
    @Override public WorldTile devTile() { return new WorldTile(3210, 3494, 0); }

    // ================================================================================================ NPCs
    static boolean reldo(NPC n) { return Native950QuestReach.npcIn(n, RELDO, 0, 3205, 3488, 3217, 3500); }
    static boolean baraek(NPC n) { return Native950QuestReach.npcIn(n, BARAEK, 0, 3205, 3425, 3230, 3445); }
    static boolean straven(NPC n) { return Native950QuestReach.npcIn(n, STRAVEN, 0, 3240, 9775, 3252, 9786); }
    static boolean jonny(NPC n) { return Native950QuestReach.npcIn(n, JONNY, 0, 3210, 3385, 3240, 3410); }
    static boolean charlie(NPC n) { return Native950QuestReach.npcIn(n, CHARLIE_NPC, 0, 3200, 3385, 3215, 3398); }
    static boolean katrine(NPC n) { return Native950QuestReach.npcIn(n, KATRINE, 0, 3181, 3380, 3192, 3390); }
    static boolean weaponsmaster(NPC n) { return Native950QuestReach.npcIn(n, WEAPONSMASTER, 1, 3242, 3380, 3254, 3388); }
    static boolean roald(NPC n) { return Native950QuestReach.npcIn(n, KING_ROALD, 0, 3215, 3470, 3230, 3485); }

    /** True when {@code p} carries at least one ordinary {@code id} in the backpack. */
    static boolean carries(Player p, int id) { return Native950QuestExchange.ordinaryHeld(p, id, 1); }
    /** Units of {@code id} in the backpack (the transcript's "in backpack" conditions). */
    static int carried(Player p, int id) { int n = 0; for (Item i : p.getInventory().items.getItems()) if (i != null && i.getId() == id) n += i.getAmount(); return n; }
    /** Units of {@code id} in the backpack, worn and in the bank. */
    static int ownedCount(Player p, int id) {
        long n = carried(p, id);
        for (Item i : p.getEquipment().getItems().getItems()) if (i != null && i.getId() == id) n += i.getAmount();
        if (p.getBank() != null && p.getBank().bankTabs != null)
            for (Item[] tab : p.getBank().bankTabs) if (tab != null) for (Item i : tab) if (i != null && i.getId() == id) n += i.getAmount();
        return (int) Math.min(Integer.MAX_VALUE, n);
    }

    /** Claims only the Talk-to option, and only at the stages this quest has lines for. */
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        if (option != 1 || n == null || !"Talk to".equals(n.getNative950MenuOption(1))) return false;
        if (jonny(n)) return true; // Transcript: "Jonny the beard is not interested in talking." (the Varrock Jonny, every stage)
        if (weaponsmaster(n)) return !phoenixCurrent(p);
        if (!valid(p)) return false;
        int s = stage(p);
        if (reldo(n)) return s <= PHOENIX;
        if (baraek(n)) return s >= TOLD_BARAEK && s <= PHOENIX;
        if (straven(n)) return s >= BARAEK_PAID;
        if (charlie(n)) return true; // Transcript:Charlie the Tramp's Standard dialogue before and after the quest, the quest menu between
        if (katrine(n)) return s == PHOENIX && has(p, CHARLIE) || s >= PHOENIX && has(p, BLACK_ARM);
        if (roald(n)) return s == PHOENIX && (carries(p, RESTORED_SHIELD) || carries(p, RIGHT_HALF) || carries(p, LEFT_HALF)) || Native950QuestRewards.owed(p, this);
        return false;
    }

    /** Shared NPCs get a chooser entry in the transcript's own wording; the gang NPCs' whole conversation is this quest's while claimed. */
    @Override public String topic(Player p, NPC n) {
        int s = valid(p) ? stage(p) : -1;
        if (reldo(n)) return s == 0 ? "I'm in search of a quest." : s == STARTED ? "Where is that book...'The Shield of Arrav'?" : "Do you know where I can find the Phoenix Gang?";
        if (baraek(n)) return s == TOLD_BARAEK ? "Can you tell me where I can find the Phoenix Gang?" : "Remind me where I can find the Phoenix Gang.";
        if (roald(n)) return "Talk about the Shield of Arrav.";
        return null;
    }

    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        if (jonny(n)) { p.sendMessage("Jonny the beard is not interested in talking."); return; }
        Native950FaceLock.lock(p, n);
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QShieldOfArravScripts.npc(this, p, n), guard));
    }

    // ================================================================================================ objects
    static boolean placed(WorldObject o, int id, WorldTile tile) { return o != null && o.getId() == id && o.getX() == tile.getX() && o.getY() == tile.getY() && o.getPlane() == tile.getPlane(); }
    static boolean bookcase(WorldObject o) { return placed(o, BOOKCASE, BOOKCASE_TILE); }
    static boolean chest(WorldObject o) { return placed(o, CHEST, CHEST_TILE); }
    static boolean cupboard(WorldObject o) { return placed(o, CUPBOARD, CUPBOARD_TILE); }
    static boolean phoenixDoor(WorldObject o) { return placed(o, PHOENIX_DOOR, PHOENIX_DOOR_TILE); }
    static boolean blackArmDoor(WorldObject o) { return placed(o, BLACK_ARM_DOOR, BLACK_ARM_DOOR_TILE); }
    static boolean stashLadder(WorldObject o) { return placed(o, STASH_LADDER, STASH_LADDER_TILE); }

    /** The quest's own scenery is always claimed (wrong stage answered in-game); the stash ladder only while it refuses this player. */
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (bookcase(o)) return option == 2;
        if (chest(o) || cupboard(o) || phoenixDoor(o) || blackArmDoor(o)) return option == 1;
        return stashLadder(o) && option == 1 && !phoenixCurrent(p);
    }
    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        if (phoenixDoor(o)) return Native950QuestDoors.approach(p, PHOENIX_OUT, PHOENIX_IN);
        if (blackArmDoor(o)) return Native950QuestDoors.approach(p, BLACK_ARM_OUT, BLACK_ARM_IN);
        return null;
    }

    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option) && !(stashLadder(o) && option == 1)) return;
        verifyCacheBindings();
        if (phoenixDoor(o)) { door(p, o, PHOENIX_OUT, PHOENIX_IN, phoenixCurrent(p), "The door automatically opens for you.", "This door is securely locked."); return; }
        if (blackArmDoor(o)) { door(p, o, BLACK_ARM_OUT, BLACK_ARM_IN, blackArmCurrent(p), "You hear heavy bolts being drawn back as the door is unlocked.", "The door seems to be locked from the inside."); return; }
        if (!Native950QuestReach.beside(p, o)) return;
        if (stashLadder(o)) {
            if (phoenixCurrent(p)) { String refusal = Native950ObjectNavigation.use(p, o, option); if (refusal != null) p.sendMessage(refusal); return; }
            talk(p, o, () -> Native950QuestScript.steps(Native950QuestScript.say(WEAPONSMASTER, "Only members of the Phoenix Gang are allowed up here. Find your own weapon stash.")));
            return;
        }
        if (bookcase(o)) { talk(p, o, () -> Native950QShieldOfArravScripts.bookcase(this, p, o)); return; }
        if (chest(o)) { talk(p, o, () -> Native950QShieldOfArravScripts.chest(this, p, o)); return; }
        if (cupboard(o)) talk(p, o, () -> Native950QShieldOfArravScripts.cupboard(this, p, o));
    }
    private static void talk(Player p, WorldObject o, java.util.function.Supplier<List<Native950QuestScript.Step>> script) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(script, () -> Native950QuestReach.beside(p, o)));
    }
    /**
     * A gang door: members pass (from the side they stand on to the other; nothing changes in the shared world), anyone
     * inside may always leave, everyone else gets the transcript's red line and its warning pop-up (shown as a box).
     */
    private void door(Player p, WorldObject o, WorldTile out, WorldTile in, boolean member, String opens, String locked) {
        boolean inside = p.matches(in);
        if (Native950QuestDoors.pass(p, o, out, in, pl -> member || inside, null)) { if (member) p.sendMessage(opens); return; }
        if (member || inside || !p.matches(out)) return;
        p.sendMessage("<col=eb2f2f>" + locked + "</col>");
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QuestScript.steps(Native950QuestScript.box(locked)), () -> Native950QuestReach.ready(p)));
    }

    // ================================================================================================ items
    @Override public boolean handlesItem(Player p, int id, String option) { return (id == BOOK || id == INTEL_REPORT) && "Read".equalsIgnoreCase(option); }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option) || !Native950QuestReach.ready(p)) return;
        Item held = p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        verifyCacheBindings();
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> id == BOOK ? Native950QShieldOfArravScripts.book(this, p) : Native950QShieldOfArravScripts.report(),
                () -> Native950QuestReach.ready(p) && carries(p, id)));
    }
    @Override public boolean handlesPair(Player p, int a, int b) { return a == RIGHT_HALF && b == LEFT_HALF || a == LEFT_HALF && b == RIGHT_HALF; }
    /** Wiki: the halves fuse only during the quest; anywhere else "Nothing interesting happens." */
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB) || !Native950QuestReach.ready(p)) return false;
        Item a = p.getInventory().getItem(slotA), b = p.getInventory().getItem(slotB);
        if (a == null || b == null || a.getId() != idA || b.getId() != idB) return false;
        verifyCacheBindings();
        if (!at(p, PHOENIX)) { p.sendMessage("Nothing interesting happens."); return false; }
        if (!Native950QuestExchange.exchange(p, new Item[]{new Item(RIGHT_HALF), new Item(LEFT_HALF)}, new Item[]{new Item(RESTORED_SHIELD)}, () -> word(p),
                () -> at(p, PHOENIX) && p.getInventory().getItem(slotA) == a && p.getInventory().getItem(slotB) == b, () -> { })) return false;
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> Native950QuestScript.steps(
                Native950QuestScript.item(RESTORED_SHIELD, "You fuse together the two halves of the Shield of Arrav.")), () -> Native950QuestReach.ready(p)));
        return true;
    }

    // ================================================================================================ Jonny's report and combat
    /** Wiki "Jonny the beard" drops: the intel report "Only dropped during the Shield of Arrav quest" (until I have joined), private to the killer. */
    @Override public void onNpcDeath(Player killer, NPC n) {
        if (!jonny(n) || !Native950QuestKills.creditOnce(this, killer, n, JONNY)) return;
        if (!valid(killer) || stage(killer) < STARTED || stage(killer) > STRAVEN_TASK || Native950QuestExchange.owns(killer, INTEL_REPORT)) return;
        WorldTile tile = new WorldTile(n.getCoordFaceX(n.getSize()), n.getCoordFaceY(n.getSize()), n.getPlane());
        if (Native950QuestGroundItems.lying(killer, INTEL_REPORT, tile) == null) Native950QuestGroundItems.spawnPrivate(killer, INTEL_REPORT, 1, tile);
    }

    /**
     * Jonny the beard's combat. The live world places him (the Varrock city table) but its combat registration refuses him:
     * data/npcs/npcstats.json gives him attack level 0 ("invalid authored combat stats"), so Attack would answer "Combat is
     * not available for that creature yet" and the quest could not be finished. This is the RS3 wiki Infobox Monster row
     * ("Jonny the beard", version Normal: level 1, 100 life points, max melee 4, attack 1, defence 1, speed 4, accuracy 110,
     * armour 110, not aggressive) in the exact shape of a stream-npccombat native row, resolved by the ordinary combat
     * catalogue against the cache (params 14/29/2865/26/641 re-checked in verifyMore). The proper fix is one row for 645 in
     * resources/native950/npccombat-rows-950.tsv (+ its pin); this module then does nothing, because it only registers a
     * Jonny the combat owner does not already support.
     */
    static Native950NpcCombatProfile jonnyProfile() {
        Native950NativeCombatRows.Row row = new Native950NativeCombatRows.Row(JONNY, "Jonny the beard", 1, Native950CombatStyles.MELEE, Native950CombatStyles.MELEE,
                100, 4, 641, 1, 0, 0, 1, 29, 110, 110, 4, 1, false, "Jonny the beard#Normal", "Shield of Arrav module: the data row has attack 0");
        byte[] raw = com.rs.cache.Cache.STORE.getIndexes()[18].getFile(JONNY >>> 7, JONNY & 127);
        Native950NpcCombatCatalog.Resolution r = Native950NpcCombatCatalog.resolve(JONNY, raw, true, row.combat(null), row.stats(), Native950NpcCombatAnimations::durationCycles,
                (definition, sequence) -> Native950NpcCombatAnimations.compatibleWithRender(definition.renderEmote, sequence), row);
        if (r.profile == null) throw new IllegalStateException("Jonny the beard's combat row was refused: " + r.reason);
        return r.profile;
    }
    /** After the city table placed him (questModules run after cityPopulations): give the standing Jonny his combat row. */
    @Override public int populateRegion(int region) {
        if (region != JONNY_TILE.getRegionId()) return 0;
        Native950MeleeCombat combat = Native950World.getInstance().nativeCombat();
        Native950NpcCombatProfile profile = null;
        for (NPC n : com.rs.game.World.getNPCs()) {
            if (!jonny(n) || n.hasFinished() || combat.supports(n)) continue;
            verifyCacheBindings();
            if (profile == null) profile = jonnyProfile();
            combat.register(n, profile);
        }
        return 0;
    }

    // ================================================================================================ coins and completion
    /** Ordinary coins in the backpack (0 when a carried coin stack is not ordinary: it is never taken). */
    static int backpackCoins(Player p) { int n = carried(p, COINS); return n > 0 && Native950QuestExchange.ordinaryHeld(p, COINS, n) ? n : 0; }
    /** The transcript's "has at least N coins": the backpack's coins and the money pouch together. */
    static boolean canPay(Player p, int amount) { return (long) backpackCoins(p) + Native950MoneyPouch.total(p) >= amount; }
    /**
     * Pays {@code amount} from the backpack first and the rest from the money pouch, in one exchange: the backpack coins
     * leave, the pouch is lowered and {@code commit} runs in the same step, or nothing happens (the pouch must be
     * unchanged at the commit).
     */
    boolean pay(Player p, int amount, BooleanSupplier guard, Runnable commit) {
        int bag = Math.min(amount, backpackCoins(p)), fromPouch = amount - bag; long pouch = Native950MoneyPouch.total(p);
        if (amount <= 0 || fromPouch > pouch) return false;
        Item[] taken = bag > 0 ? new Item[]{new Item(COINS, bag)} : new Item[0];
        return Native950QuestExchange.exchange(p, taken, new Item[0], () -> word(p), () -> guard.getAsBoolean() && Native950MoneyPouch.total(p) == pouch,
                () -> { if (fromPouch > 0) p.setMoneyPouchValue(pouch - fromPouch); commit.run(); });
    }

    static Native950QuestRewards.Reward reward() { return Native950QuestRewards.Reward.of(new Item(COINS, REWARD_COINS)); }

    /**
     * King Roald takes the restored shield and pays 1,200 coins in one exchange (the completed stage with DELIVERED).
     * When the coins cannot be added (a controller veto; the shield's own slot makes room otherwise) the shield is still
     * taken with the completed stage and the coins are owed, claimed from him later. Never both lost, never twice.
     */
    // ================================================================================================ guide
    @Override public void onLogin(Player p) {
        int s = stage(p);
        if (s >= STARTED && s < COMPLETE) refreshGuide(p);
    }
    @Override public void onLogout(Player p) { Native950QuestGuide.clearIfOwned(p, KEY); }

    @Override protected Native950QuestGuide.Target guideTarget(Player p) {
        int s = stage(p), f = questFlags(p);
        switch (s) {
            case STARTED:
                return Native950QuestGuide.Target.object(BOOKCASE_TILE, BOOKCASE, "Search the library for The Shield of Arrav.");
            case READ_BOOK:
                return Native950QuestGuide.Target.npc(RELDO_TILE, "Tell Reldo what the book said.", RELDO);
            case TOLD_BARAEK:
                return Native950QuestGuide.Target.npc(BARAEK_TILE, "Ask Baraek about the Phoenix Gang.", BARAEK);
            case BARAEK_PAID:
                return Native950QuestGuide.Target.object(PHOENIX_OUT, PHOENIX_DOOR, "Enter the Phoenix Gang hideout and talk to Straven.");
            case STRAVEN_TASK:
                if (carries(p, INTEL_REPORT))
                    return Native950QuestGuide.Target.npc(STRAVEN_TILE, "Give Straven Jonny the beard's intel report.", STRAVEN);
                return Native950QuestGuide.Target.npc(JONNY_TILE, "Kill Jonny the beard for his intel report.", JONNY);
            case PHOENIX:
                if (carries(p, RESTORED_SHIELD))
                    return Native950QuestGuide.Target.npc(KING_ROALD_TILE, "Give King Roald the restored shield.", KING_ROALD);
                if ((f & BLACK_ARM) != 0) {
                    if (carries(p, RIGHT_HALF) && carries(p, LEFT_HALF))
                        return Native950QuestGuide.Target.tile(new WorldTile(p.getX(), p.getY(), p.getPlane()),
                                "Fuse the two shield halves in your inventory.");
                    if (!carries(p, LEFT_HALF))
                        return Native950QuestGuide.Target.object(CUPBOARD_TILE, CUPBOARD, "Search the Black Arm cupboard for a shield half.");
                    return Native950QuestGuide.Target.object(CHEST_TILE, CHEST, "Search the Phoenix chest for the other shield half.");
                }
                if ((f & KATRINE_TASK) != 0) {
                    if (ownedCount(p, CROSSBOW) >= 2)
                        return Native950QuestGuide.Target.npc(KATRINE_TILE, "Bring Katrine two phoenix crossbows.", KATRINE);
                    return Native950QuestGuide.Target.object(STASH_LADDER_TILE, STASH_LADDER,
                            "Climb to the Phoenix weapon stash for crossbows.");
                }
                if ((f & CHARLIE) != 0)
                    return Native950QuestGuide.Target.npc(KATRINE_TILE, "Talk to Katrine in the Black Arm hideout.", KATRINE);
                if (!carries(p, RIGHT_HALF))
                    return Native950QuestGuide.Target.object(CHEST_TILE, CHEST, "Search the Phoenix hideout chest for a shield half.");
                return Native950QuestGuide.Target.npc(CHARLIE_TILE, "Pay Charlie for Black Arm Gang directions.", CHARLIE_NPC);
            default:
                return null;
        }
    }

    boolean finish(Player p, NPC n) {
        BooleanSupplier guard = () -> Native950QuestReach.nearNpc(p, n) && at(p, PHOENIX) && carries(p, RESTORED_SHIELD);
        if (!guard.getAsBoolean()) return false;
        int flags = questFlags(p) & ~HALF_PAID;
        if (!legalRow(COMPLETE, flags) || !legalRow(COMPLETE, flags | Native950QuestRewards.DELIVERED)) return false;
        boolean delivered = Native950QuestExchange.exchange(p, new Item[]{new Item(RESTORED_SHIELD)}, reward().copyItems(), () -> word(p), guard,
                () -> set(p, COMPLETE, flags | Native950QuestRewards.DELIVERED));
        if (!delivered) {
            if (!Native950QuestExchange.exchange(p, new Item[]{new Item(RESTORED_SHIELD)}, new Item[0], () -> word(p), guard, () -> set(p, COMPLETE, flags))) return false;
            p.sendMessage("You do not have enough room for your reward; it will wait until you make room.");
        }
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
        return true;
    }
    boolean claim(Player p, NPC n) { return Native950QuestRewards.claim(p, this, reward(), () -> Native950QuestReach.nearNpc(p, n)); }
}
