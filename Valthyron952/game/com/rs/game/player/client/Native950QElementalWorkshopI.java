package com.rs.game.player.client;

import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.rs.game.player.client.Native950QuestScript.*;

/**
 * Elemental Workshop I (catalogue key 37, definition 275): RS3 wiki
 * <a href="https://runescape.wiki/w/Elemental_Workshop_I">Elemental Workshop I</a>, its Quick guide,
 * <a href="https://runescape.wiki/w/Transcript:Elemental_Workshop_I">Transcript:Elemental Workshop I</a>,
 * Transcript:Slashed book, Transcript:Storage (Elemental Workshop I), and the pages of the Elemental Workshop, its crates,
 * workbench, battered book/key, slashed book, elemental ore/bar/shield, elemental rock and earth elemental, read 3 Oct 2026.
 *
 * <p><b>The quest variable is a bit field.</b> The definition declares varp 2675 {started 1, completed 524288}, and the
 * cache splits that varp into twelve varbits (13254-13265). The client's own quest-status script 2193 (pinned) answers
 * Elemental Workshop I from two of them: bit 1 (varbit 13254) set = started, bit 20 (varbit 13265) set = complete. The
 * definition's values are thresholds those bits satisfy (2 &gt;= 1, 1048576 &gt;= 524288; bits 1-18 together stay below
 * 524288), so while the quest runs the saved stage IS the varp value: bit 1 from the start, plus the machinery bits.
 * Bit 0 and bit 19 are never written. At completion the saved stage is exactly bit 20 (1048576, which is also
 * {@code Native950QuestProgress.MAX_STAGE}: a saved stage cannot carry bit 20 together with lower bits), the machinery
 * bits move into the flags at their own bit positions, and the published value is bit 20 + bit 1 + those bits
 * ({@link #varpValue}), so the workshop keeps running after the quest. The machinery bits the cache's multilocs read
 * (quest-morphs.json, verified in {@link #verifyMore}):
 * <pre>
 *   bit 3  varbit 13256  west water control (loc 3404 at 2713,9908): 0 = 18509, 1 = 18510 (turned)
 *   bit 4  varbit 13257  east water control (loc 3403 at 2726,9908): 0 = 18509, 1 = 18510 (turned)
 *   bit 5  varbit 13258  water wheel 3405 (18512 still / 18511 turning), machinery 3411, 18513, 18514
 *   bit 7  varbit 13260  furnace 3410 (18525 cold / 18526 lit) and its fire 18524 -&gt; 11669
 *   bit 9  varbit 13261  bellows 3407 (18516 broken, "Fix" / 18515 fixed)
 * </pre>
 * Varbits 13255, 13259, 13262-13264 drive no loc, NPC or client test this module could verify, so their meaning is not
 * guessed: what the server needs beyond the bits above lives in the quest flags (never published): the first descent's
 * remark ({@link #F_DESCENDED}), the bellows pumping air ({@link #F_PUMPING}) and the one-time leather crate
 * ({@link #F_LEATHER}). The machinery stays as the player left it after completion (Elemental Workshop II starts there).
 *
 * <p>Helpers: {@link Native950QElementalWorkshopIRooms} (the workshop's machinery, storage, furnace, workbench and rocks).
 */
final class Native950QElementalWorkshopI extends Native950QuestBase {
    static final int KEY = 37, DEFINITION = 275, QUEST_VARP = 2675;
    // ---- stage bits (varp 2675) ----
    static final int B_STARTED = 1 << 1, B_CONTROL_WEST = 1 << 3, B_CONTROL_EAST = 1 << 4, B_WHEEL = 1 << 5, B_FURNACE = 1 << 7,
            B_BELLOWS = 1 << 9, B_COMPLETE = 1 << 20;
    static final int MACHINE = B_CONTROL_WEST | B_CONTROL_EAST | B_WHEEL | B_FURNACE | B_BELLOWS;
    static final int VB_STARTED = 13254, VB_CONTROL_WEST = 13256, VB_CONTROL_EAST = 13257, VB_WHEEL = 13258, VB_FURNACE = 13260,
            VB_BELLOWS = 13261, VB_COMPLETE = 13265;
    /** The client's quest-status script (getvar 2675: testbit 20 -&gt; 2, testbit 1 -&gt; 1, else 0). */
    static final int STATUS_SCRIPT = 2193;
    // ---- flags (server-only) ----
    static final int F_DESCENDED = 1, F_PUMPING = 1 << 1, F_LEATHER = 1 << 2;
    static final int FLAG_BITS = F_DESCENDED | F_PUMPING | F_LEATHER;

    // ---- items (dumps/items.txt, pinned) ----
    static final int BATTERED_BOOK = 2886, BATTERED_KEY = 2887, STONE_BOWL = 2888, LAVA_BOWL = 2889, SHIELD = 2890, ORE = 2892, BAR = 2893,
            SLASHED_BOOK = 9715, ROCK = 1480, COAL = 453, LEATHER = 1741, THREAD = 1734, NEEDLE = 1733, KNIFE = 946, HAMMER = 2347;
    // ---- NPCs ----
    static final int EARTH_ELEMENTAL = 4910, ELEMENTAL_ROCK = 4911;
    // ---- locs (cache map, EwObjectsProbe) ----
    static final int BOOKCASE = 26113, WALL_EAST = 26114, WALL_WEST = 26115, STAIRS_DOWN = 3415, STAIRS_UP = 3416;
    static final WorldTile BOOKCASE_TILE = new WorldTile(2716, 3481, 0);
    /** The odd-looking wall's two leaves (type 0, rotation 1: the north edge of their tiles). South = the anvil house, north = the stairs. */
    static final WorldTile WALL_WEST_TILE = new WorldTile(2709, 3495, 0), WALL_EAST_TILE = new WorldTile(2710, 3495, 0);

    static final String NAME = "Elemental Workshop I";
    /** Rewards (cache params 7818 + 7823, wiki Rewards): 5,000 Crafting and 5,000 Smithing XP; the shield is the smithing step's own product. */
    static final Native950QuestRewards.Reward REWARD = Native950QuestRewards.Reward.none().xp(Skills.CRAFTING, 5000).xp(Skills.SMITHING, 5000);

    Native950QElementalWorkshopI() { super(KEY, DEFINITION, NAME); }

    /** The registered instance; null when the module failed to load. */
    static Native950QElementalWorkshopI module() {
        Object m = Native950QuestRegistry.implementation(KEY);
        return m instanceof Native950QElementalWorkshopI ? (Native950QElementalWorkshopI) m : null;
    }

    // ================================================================= state
    /**
     * In progress: bit 1 + any machinery in the stage, flags within {@link #FLAG_BITS}. Complete: the stage is exactly bit
     * 20, the flags may also carry the machinery bits. Either way the bellows pump only with the wheel turning and the
     * bellows fixed.
     */
    @Override protected boolean legal(int stage, int flags) {
        if (stage == 0) return flags == 0;
        int machine;
        if (stage == B_COMPLETE) { if ((flags & ~(FLAG_BITS | MACHINE)) != 0) return false; machine = flags & MACHINE; }
        else { if ((stage & ~(B_STARTED | MACHINE)) != 0 || (stage & B_STARTED) == 0 || (flags & ~FLAG_BITS) != 0) return false; machine = stage & MACHINE; }
        return (flags & F_PUMPING) == 0 || (machine & B_WHEEL) != 0 && (machine & B_BELLOWS) != 0;
    }
    /** The varp 2675 value of a legal row: the stage while the quest runs; bit 20 + bit 1 + the machinery (kept in the flags) once complete. */
    static int varpValue(int stage, int flags) { return stage == B_COMPLETE ? B_COMPLETE | B_STARTED | (flags & MACHINE) : stage; }
    @Override int publishedStage(Player p) {
        int s = stage(p), f = flags(p);
        return legalRow(s, f) ? varpValue(s, f & ~Native950QuestRewards.DELIVERED) : super.publishedStage(p);
    }
    /** Started (bit 1) and not complete, on a legal row. */
    boolean inProgress(Player p) { return valid(p) && stage(p) != B_COMPLETE && (stage(p) & B_STARTED) != 0; }
    /** Started, in progress or complete, on a legal row (the workshop's machinery answers from here on). */
    boolean begun(Player p) { return valid(p) && stage(p) != 0; }
    boolean complete(Player p) { return valid(p) && stage(p) == B_COMPLETE; }
    /** The varp bits this player's row stands for (the client's view). */
    int bits(Player p) { return varpValue(stage(p), questFlags(p)); }
    boolean has(Player p, int bit) { return (bits(p) & bit) != 0; }
    boolean flag(Player p, int f) { return (questFlags(p) & f) != 0; }
    /**
     * Sets/clears machinery bits and sets flags on the current (legal, begun) row: in the stage while the quest runs, in
     * the flags once it is complete. The caller re-checks {@link #begun} first.
     */
    void change(Player p, int setBits, int clearBits, int setFlags) {
        int stage = stage(p), flags = flags(p) | setFlags;
        if (stage == B_COMPLETE) flags = (flags | (setBits & MACHINE)) & ~(clearBits & MACHINE);
        else stage = (stage | setBits) & ~clearBits;
        set(p, stage, flags);
    }

    @Override public boolean start(Player p) {
        if (!Native950QuestReach.ready(p) || stage(p) != 0 || !valid(p) || !Native950QuestRequirements.met(p, Native950QuestRequirements.definition(KEY))) return false;
        verifyCacheBindings();
        set(p, B_STARTED, 0);   // bit 1: the client's own "started" test (script 2193); the definition's threshold 1 is met
        return true;
    }
    /** All machinery running, rewards delivered (tooling and the pipeline acceptance). */
    @Override public int[] completedState() { return new int[]{B_COMPLETE, MACHINE | F_DESCENDED | F_PUMPING | Native950QuestRewards.DELIVERED}; }

    // ================================================================= journal
    /** Quick guide steps (wiki "Elemental Workshop I/Quick guide"), struck through once done; short lines (the journal does not wrap). */
    @Override protected List<String> journal(Player p, int stage, int flags) {
        Native950QuestCatalog.Quest q = definition();
        if (stage == 0) return Arrays.asList(q.text(7814), q.text(7816));
        if (stage == B_COMPLETE) return Native950QuestRewards.owed(p, this) ? Arrays.asList("<col=ffcc66>QUEST COMPLETE!</col>", owedLine(p))
                : Collections.singletonList("<col=ffcc66>QUEST COMPLETE!</col>");
        boolean keyed = (flags & F_DESCENDED) != 0 || Native950QuestExchange.owns(p, BATTERED_KEY) || Native950QuestExchange.owns(p, SLASHED_BOOK);
        boolean ore = Native950QuestExchange.owns(p, ORE), bar = Native950QuestExchange.owns(p, BAR);
        List<String> lines = new ArrayList<>();
        lines.add(line(keyed, "Cut open the book to get a battered key."));
        lines.add(line((flags & F_DESCENDED) != 0, "Open the odd-looking wall and go down the stairs."));
        lines.add(line((stage & B_WHEEL) != 0, "Turn both water controls green, then pull the lever."));
        lines.add(line((flags & F_PUMPING) != 0, "Fix the bellows with thread and leather; pull the lever."));
        lines.add(line((stage & B_FURNACE) != 0, "Fill a stone bowl at the lava trough and empty it into the furnace."));
        lines.add(line(ore || bar, "Mine an elemental rock and kill the earth elemental."));
        lines.add(line(bar, "Use the elemental ore and four coal on the furnace."));
        lines.add("With the book, smith an elemental shield on a workbench.");
        return lines;
    }
    private static String line(boolean done, String text) { return done ? "<str>" + text + "</str>" : text; }
    @Override protected String owedLine(Player p) { return "Your quest experience will be added once your experience is unlocked."; }

    // ================================================================= ids
    @Override public int[] npcIds() { return new int[]{EARTH_ELEMENTAL, ELEMENTAL_ROCK}; }
    @Override public int[] objectIds() { return Native950QElementalWorkshopIRooms.objectIds(); }
    @Override public int[] itemIds() { return new int[]{BATTERED_BOOK, SLASHED_BOOK, KNIFE, SHIELD}; }
    @Override public WorldTile devTile() { return new WorldTile(2715, 3481, 0); }

    // ================================================================= the book
    @Override public boolean handlesItem(Player p, int id, String option) {
        return id == BATTERED_BOOK && ("Read".equalsIgnoreCase(option) || "Cut-open".equalsIgnoreCase(option)) || id == SLASHED_BOOK && "Read".equalsIgnoreCase(option);
    }
    @Override public void useInventory(Player p, int slot, int id, String option) {
        if (!handlesItem(p, id, option) || !Native950QuestReach.ready(p)) return;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != id) return;
        verifyCacheBindings();
        if ("Read".equalsIgnoreCase(option)) read(p);
        else cut(p, slot);
    }
    /** A knife on the battered book cuts it open too (wiki "Battered book": "When a knife ... is used on it"). */
    @Override public boolean handlesPair(Player p, int a, int b) { return a == KNIFE && b == BATTERED_BOOK || a == BATTERED_BOOK && b == KNIFE; }
    @Override public boolean combine(Player p, int slotA, int idA, int slotB, int idB) {
        if (!handlesPair(p, idA, idB) || !Native950QuestReach.ready(p)) return false;
        verifyCacheBindings();
        cut(p, idA == BATTERED_BOOK ? slotA : slotB);
        return true;
    }

    /** Transcript:Slashed book, the book's two paragraphs (APPROXIMATED: the "Book of the Elemental Shield" interface is narrated in boxes). */
    static final String[] BOOK_PAGES = {
            "Within the pages of this book you will find the secret to working the very elements themselves. Early in the fifth age, a new ore was discovered.",
            "This ore has a unique property of absorbing, transforming or focusing elemental energy. A workshop was erected close by to work this new material.",
            "The workshop was set up for artisans and inventors to be able to come and create devices made from the unique ore, found only in the village of the Seers.",
            "After some time of successful industry the true power of this ore became apparent, as greater and more powerful weapons were created.",
            "Realising the threat this posed, the magi of the time closed down the workshop and bound it under lock and key, also trying to destroy all knowledge of manufacturing processes.",
            "Yet this book remains and you may still find a way to enter the workshop within this leather bound volume."};
    static final String BOOK_PARTS = "The book has two parts: an introduction and an instruction section.",
            BOOK_FLIP = "You flip the book open to the introduction and start reading.";

    /**
     * "Reading the book": before the start, the quest offer (APPROXIMATED: retail opens the Quest Overview; the shared
     * Accept Quest / Not Right Now menu stands in for it); Accept runs the requirement gate, then the two chat lines and the book.
     */
    void read(Player p) {
        if (!valid(p)) { p.sendMessage("Nothing interesting happens."); return; }
        List<Step> book = bookPages(p);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> stage(p) == 0
                ? steps(accept(p, KEY, NAME, book, steps(END)))
                : book, () -> Native950QuestReach.ready(p)));
    }
    private List<Step> bookPages(Player p) {
        List<Step> out = steps(perform(() -> { p.sendMessage(BOOK_PARTS); p.sendMessage(BOOK_FLIP); }));
        for (String page : BOOK_PAGES) out.add(box(page));
        return out;
    }

    static final String CUT_REFUSED = "You don't want to damage the book.", CUT_1 = "You make a small cut in the spine of the book.",
            CUT_2 = "Inside you find a small, old, battered key.", CUT_DROP = "You drop the key on the floor as you have no space in your backpack.";
    /** "Cutting it open": the battered book becomes the slashed book and yields the key (dropped when the backpack is full). */
    void cut(Player p, int slot) {
        if (!begun(p)) { p.sendMessage(CUT_REFUSED); return; }
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != BATTERED_BOOK) return;
        java.util.function.BooleanSupplier guard = () -> begun(p);
        if (Native950QuestExchange.exchangeSlot(p, slot, BATTERED_BOOK, new Item[]{new Item(SLASHED_BOOK), new Item(BATTERED_KEY)}, () -> word(p), guard,
                () -> { p.sendMessage(CUT_1); p.sendMessage(CUT_2); })) return;
        WorldTile at = new WorldTile(p);
        if (Native950QuestExchange.exchangeSlot(p, slot, BATTERED_BOOK, new Item[]{new Item(SLASHED_BOOK)}, () -> word(p), guard,
                () -> { p.sendMessage(CUT_1); p.sendMessage(CUT_2); Native950QuestGroundItems.spawnPrivate(p, BATTERED_KEY, 1, at); p.sendMessage(CUT_DROP); })) return;
        p.sendMessage("Nothing interesting happens.");
    }

    // ================================================================= the bookcase and the odd-looking wall
    static boolean bookcase(WorldObject o) { return o != null && o.getId() == BOOKCASE && BOOKCASE_TILE.matches(o); }
    static boolean wall(WorldObject o) {
        return o != null && (o.getId() == WALL_WEST && WALL_WEST_TILE.matches(o) || o.getId() == WALL_EAST && WALL_EAST_TILE.matches(o));
    }
    static WorldTile south(WorldObject wall) { return new WorldTile(wall.getX(), wall.getY(), 0); }
    static WorldTile north(WorldObject wall) { return new WorldTile(wall.getX(), wall.getY() + 1, 0); }

    static final String BOOK_FOUND = "You find a book titled 'The Elemental Shield'.",
            BOOK_NO_SPACE = "You find a book titled 'The Elemental Shield'. It can stay here, as you don't have space in your backpack.",
            BOOK_CARRIED = "There is a book here titled 'The Elemental Shield'. It can stay here, as you have a copy in your backpack.",
            BOOK_BANKED = "There is a book here titled 'The Elemental Shield'. It can stay here, as you have a copy in the bank.",
            KEY_FOUND = "You find a battered key.";
    /**
     * "Searching a bookcase in Seers' Village": the battered book (the slashed book once the quest is complete, wiki
     * "Battered book"); with the slashed book carried and no key owned anywhere, the key again (wiki "Battered key":
     * "Search the shelf a second time after obtaining the slashed book"; APPROXIMATED wording {@link #KEY_FOUND}).
     */
    void searchBookcase(Player p, WorldObject o) {
        if (!valid(p)) { p.sendMessage("Nothing interesting happens."); return; }
        boolean carried = p.getInventory().containsItem(BATTERED_BOOK, 1) || p.getInventory().containsItem(SLASHED_BOOK, 1);
        java.util.function.BooleanSupplier guard = () -> Native950QuestReach.beside(p, o) && valid(p);
        if (carried) {
            if (begun(p) && p.getInventory().containsItem(SLASHED_BOOK, 1) && !Native950QuestExchange.owns(p, BATTERED_KEY)) {
                if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(BATTERED_KEY)}, () -> word(p), guard, () -> { })) { itemBox(p, BATTERED_KEY, KEY_FOUND); return; }
            }
            itemBox(p, BATTERED_BOOK, BOOK_CARRIED);
            return;
        }
        if (bankHolds(p, BATTERED_BOOK) || bankHolds(p, SLASHED_BOOK)) { itemBox(p, BATTERED_BOOK, BOOK_BANKED); return; }
        int book = complete(p) ? SLASHED_BOOK : BATTERED_BOOK;
        if (p.getInventory().getFreeSlots() < 1) { itemBox(p, BATTERED_BOOK, BOOK_NO_SPACE); return; }
        if (Native950QuestExchange.exchange(p, new Item[0], new Item[]{new Item(book)}, () -> word(p), guard, () -> { })) itemBox(p, BATTERED_BOOK, BOOK_FOUND);
        else itemBox(p, BATTERED_BOOK, BOOK_NO_SPACE);
    }
    static boolean bankHolds(Player p, int id) {
        if (p.getBank() == null || p.getBank().bankTabs == null) return false;
        for (Item[] tab : p.getBank().bankTabs) if (tab != null) for (Item i : tab) if (i != null && i.getId() == id && i.getAmount() > 0) return true;
        return false;
    }
    static void itemBox(Player p, int item, String text) {
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(Native950QuestScript.item(item, text)), () -> Native950QuestReach.ready(p)));
    }

    static final String WALL_LOCKED = "You see a small hole in the wall but no way to open it.", WALL_OPEN = "You use the battered key to open the doors.";
    /**
     * "Opening the odd-looking wall": from the anvil house the battered key opens it and the player walks through (only
     * that player: the shared wall never swings). From the staircase side it lets the player out without the key, so a
     * player who lost the key below is never shut in (the transcript only covers the way in).
     */
    void openWall(Player p, WorldObject o) {
        WorldTile s = south(o), n = north(o);
        if (p.matches(n)) { Native950QuestDoors.pass(p, o, s, n, null, null); return; }
        if (!p.matches(s)) return;
        if (!p.getInventory().containsItem(BATTERED_KEY, 1)) { p.sendMessage(WALL_LOCKED); return; }
        if (Native950QuestDoors.pass(p, o, s, n, pl -> pl.getInventory().containsItem(BATTERED_KEY, 1), WALL_LOCKED)) p.sendMessage(WALL_OPEN);
    }

    // ================================================================= object hooks (dispatch)
    @Override public boolean acceptsObject(Player p, WorldObject o, int option) {
        if (option != 1) return false;
        return bookcase(o) || wall(o) || Native950QElementalWorkshopIRooms.claimsOption(o);
    }
    @Override public WorldTile approach(Player p, WorldObject o, int option) {
        if (wall(o)) return Native950QuestDoors.approach(p, south(o), north(o));
        return null;
    }
    @Override public boolean matches(WorldObject o, int clickedId, Player p) { return Native950QElementalWorkshopIRooms.matches(o, clickedId, p); }
    @Override public void useObject(Player p, WorldObject o, int option) {
        if (!acceptsObject(p, o, option)) return;
        verifyCacheBindings();
        if (wall(o)) { openWall(p, o); return; }
        if (!Native950QuestReach.beside(p, o)) return;
        if (bookcase(o)) { searchBookcase(p, o); return; }
        Native950QElementalWorkshopIRooms.option(this, p, o);
    }
    @Override public boolean acceptsItemOnObject(Player p, WorldObject o, int itemId) { return Native950QElementalWorkshopIRooms.claimsItem(o); }
    @Override public void useItemOnObject(Player p, WorldObject o, int slot, int itemId) {
        if (!acceptsItemOnObject(p, o, itemId) || !Native950QuestReach.beside(p, o)) return;
        Item held = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (held == null || held.getId() != itemId) return;
        verifyCacheBindings();
        Native950QElementalWorkshopIRooms.itemOn(this, p, o, itemId);
    }

    // ================================================================= the elemental rocks and their earth elementals
    @Override public boolean handlesNpc(Player p, NPC n, int option) {
        return option == 1 && Native950QElementalWorkshopIRooms.rock(n) && "Mine".equals(n.getNative950MenuOption(1));
    }
    @Override public void interactNpc(Player p, NPC n, int option) {
        if (!handlesNpc(p, n, option) || !Native950QuestReach.nearNpc(p, n)) return;
        verifyCacheBindings();
        Native950QElementalWorkshopIRooms.mine(this, p, n);
    }
    @Override public boolean visible(Player viewer, NPC n) {
        if (n != null && n.getId() == ELEMENTAL_ROCK && Native950QElementalWorkshopIRooms.risen(this, viewer, n)) return false;
        return super.visible(viewer, n);
    }
    @Override public void onNpcDeath(Player killer, NPC n) { Native950QElementalWorkshopIRooms.died(this, killer, n); }
    @Override public void onLogout(Player p) { Native950QElementalWorkshopIRooms.forget(p); }
    @Override public void onPlayerDeath(Player p) { Native950QElementalWorkshopIRooms.retire(this, p); }

    // ================================================================= the elemental shield
    static final String SHIELD_LOCKED = "You need to have completed Elemental Workshop I to wield this.";
    /** Elemental shield: cache param 743 = 37 (this quest), wiki "To equip the shield, players must have completed the quest". APPROXIMATED wording. */
    @Override public String equipRefusal(Player p, int itemId) { return itemId == SHIELD && !complete(p) ? SHIELD_LOCKED : null; }

    /**
     * The quest's last step ("Making an elemental shield"): the bar becomes the shield and the quest completes in the
     * same exchange, its 5,000 Crafting and 5,000 Smithing XP granted there; while XP is locked the quest still completes
     * and the XP waits ({@link #playerTick} hands it over once XP is unlocked). Bit 20 is written, never the definition's
     * completed value (bit 19) - see the class comment; {@link Native950QuestRewards#complete} would write that value,
     * so this follows its give-or-pend recipe by hand (Imp Catcher's {@code finish}).
     */
    boolean completeWithShield(Player p, java.util.function.BooleanSupplier guard, double smithingXp) {
        if (!inProgress(p) || !guard.getAsBoolean()) return false;
        int from = stage(p), flags = questFlags(p), kept = flags | (from & MACHINE);   // the machinery moves into the flags
        if (!legalRow(B_COMPLETE, kept) || !legalRow(B_COMPLETE, kept | Native950QuestRewards.DELIVERED)) return false;   // a commit never throws
        boolean xpNow = !p.isXpLocked();
        boolean done = Native950QuestExchange.exchange(p, new Item[]{new Item(BAR)}, new Item[]{new Item(SHIELD)}, () -> word(p),
                () -> guard.getAsBoolean() && at(p, from) && questFlags(p) == flags,
                () -> {
                    set(p, B_COMPLETE, kept | (xpNow ? Native950QuestRewards.DELIVERED : 0));
                    p.sendMessage(Native950QElementalWorkshopIRooms.SHIELD_MADE);
                    p.getSkills().addXp(Skills.SMITHING, smithingXp);
                    if (xpNow) grant(p);
                });
        if (!done) return false;
        if (!xpNow) p.sendMessage("Your experience is locked, so your quest reward waits until it is unlocked.");
        p.getDialogueManager().finishDialogue();
        Native950QuestRegistry.complete(p, KEY);
        return true;
    }
    static void grant(Player p) { p.getSkills().addNative950RewardXp(Skills.CRAFTING, 5000); p.getSkills().addNative950RewardXp(Skills.SMITHING, 5000); }

    // ================================================================= per-player tick: the first descent, owed XP
    static final String DESCENT_LINE = "Now to explore this area thoroughly, to find what forgotten secrets it contains.";
    @Override public void playerTick(Player p) {
        if (p == null) return;
        int s = stage(p);
        if (s == 0) return;
        if (s == B_COMPLETE) {
            if ((flags(p) & Native950QuestRewards.DELIVERED) == 0 && !p.isXpLocked() && Native950QuestReach.ready(p) && valid(p)
                    && Native950QuestRewards.claim(p, this, REWARD, () -> true))
                p.sendMessage("Your Elemental Workshop I quest experience has been added.");
            return;
        }
        if (!Native950QElementalWorkshopIRooms.inWorkshop(p) || (flags(p) & F_DESCENDED) != 0 || !valid(p) || p.isLocked()
                || !Native950QuestReach.ready(p) || p.getDialogueManager().getDialogue() != null) return;
        change(p, 0, 0, F_DESCENDED);
        p.getDialogueManager().startDialogue(new Native950QuestScript(() -> steps(me(DESCENT_LINE)), () -> Native950QuestReach.ready(p)));
    }

    // ================================================================= cache
    @Override protected void verifyMore(Native950QuestCatalog.Quest q) {
        if (q.points != 1 || !q.members || !q.prerequisites.isEmpty() || q.pointRequirement != 0 || variable() != QUEST_VARP || varbit()
                || started() != 1 || completed() != 524288 || !"5,000 Crafting XP<br>5,000 Smithing XP".equals(q.text(7818))
                || !"Access to the Elemental Workshop<br>Elemental shield and the ability to make them".equals(q.text(7823))
                || !"Search the shelves in a house in Seers' Village for an old book.".equals(q.text(7814))
                || !"You will need to defeat a level 44 earth elemental.".equals(q.text(7816)))
            throw new IllegalStateException("Elemental Workshop I definition/reward text changed");
        int[][] skills = {{Skills.SMITHING, 20}, {Skills.MINING, 20}, {Skills.CRAFTING, 20}};
        if (q.skills.size() != 3) throw new IllegalStateException("Elemental Workshop I skill requirements changed: " + q.skills.size());
        for (int[] want : skills) {
            boolean found = false;
            for (int[] have : q.skills) if (have[0] == want[0] && have[1] == want[1]) found = true;
            if (!found) throw new IllegalStateException("Elemental Workshop I lost its " + Skills.SKILL_NAME[want[0]] + " " + want[1] + " requirement");
        }
        // the varbits on varp 2675 this module reads or writes
        int[][] bits = {{VB_STARTED, 1}, {VB_CONTROL_WEST, 3}, {VB_CONTROL_EAST, 4}, {VB_WHEEL, 5}, {VB_FURNACE, 7}, {VB_BELLOWS, 9}, {VB_COMPLETE, 20}};
        for (int[] b : bits) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(b[0]);
            if (d.baseVar != QUEST_VARP || d.startBit != b[1] || d.endBit != b[1]) throw new IllegalStateException("Elemental Workshop I varbit changed " + b[0]);
        }
        verifyStatusScript();
        String[] npcNames = {"Earth elemental", "Elemental rock"};
        int[] npcs = {EARTH_ELEMENTAL, ELEMENTAL_ROCK};
        for (int i = 0; i < npcs.length; i++) if (!npcNames[i].equals(NPCDefinitions.getNPCDefinitions(npcs[i]).name)) throw new IllegalStateException("Elemental Workshop I NPC changed " + npcs[i]);
        NPCDefinitions elemental = NPCDefinitions.getNPCDefinitions(EARTH_ELEMENTAL), rock = NPCDefinitions.getNPCDefinitions(ELEMENTAL_ROCK);
        if (elemental.combatLevel != 44 || !"Attack".equals(elemental.menuOptions[1]) || !"Mine".equals(rock.menuOptions[0]))
            throw new IllegalStateException("Earth elemental / elemental rock definition changed");
        int[] items = {BATTERED_BOOK, BATTERED_KEY, STONE_BOWL, LAVA_BOWL, SHIELD, ORE, BAR, SLASHED_BOOK, ROCK, COAL, LEATHER, THREAD, NEEDLE, KNIFE, HAMMER};
        String[] itemNames = {"Battered book", "Battered key", "A stone bowl", "A stone bowl", "Elemental shield", "Elemental ore", "Elemental bar", "Slashed book",
                "Rock", "Coal", "Leather", "Thread", "Needle", "Knife", "Hammer"};
        for (int i = 0; i < items.length; i++) if (!itemNames[i].equals(Native950CacheItems.definition(items[i]).getName()) || Native950CacheItems.definition(items[i]).noted)
            throw new IllegalStateException("Elemental Workshop I item changed " + items[i]);
        String[] book = Native950CacheItems.definition(BATTERED_BOOK).inventoryOptions;
        if (!"Read".equals(book[0]) || !"Cut-open".equals(book[2]) || !"Read".equals(Native950CacheItems.definition(SLASHED_BOOK).inventoryOptions[0]))
            throw new IllegalStateException("Elemental Workshop I book options changed");
        // the cache's own production rows for the bar and the shield: 7.5 and 20 Smithing XP (param 2697 x10), level 20, inputs
        if (Native950CacheItems.definition(BAR).getCSOpcode(2697) != 75 || Native950CacheItems.definition(BAR).getCSOpcode(2655) != ORE
                || Native950CacheItems.definition(BAR).getCSOpcode(2656) != COAL || Native950CacheItems.definition(BAR).getCSOpcode(2666) != 4
                || Native950CacheItems.definition(BAR).getCSOpcode(2645) != 20 || Native950CacheItems.definition(SHIELD).getCSOpcode(2697) != 200
                || Native950CacheItems.definition(SHIELD).getCSOpcode(2655) != BAR || Native950CacheItems.definition(SHIELD).getCSOpcode(2645) != 20
                || Native950CacheItems.definition(SHIELD).getCSOpcode(743) != KEY)
            throw new IllegalStateException("Elemental bar / shield production parameters changed");
        String[][] locs = {{"" + BOOKCASE, "Bookcase", "Search"}, {"" + WALL_EAST, "Odd-looking wall", "Open"}, {"" + WALL_WEST, "Odd-looking wall", "Open"},
                {"" + STAIRS_DOWN, "Staircase", "Climb-down"}, {"" + STAIRS_UP, "Staircase", "Climb-up"}};
        for (String[] l : locs) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(Integer.parseInt(l[0]));
            if (!l[1].equals(d.name) || d.options == null || !l[2].equals(d.options[0])) throw new IllegalStateException("Elemental Workshop I loc changed " + l[0]);
        }
        Native950QElementalWorkshopIRooms.verify();
    }
    /**
     * Script 2193's Elemental Workshop I branch (decoded 3 Oct 2026 with tools/death2/cs2_decode_950.py): raw 950 bytes
     * {@code 05d7 000a7300} (getvar 2675), {@code 0334 00 00000014} (push 20), {@code 0412 00} (testbit) -&gt; status 2; the
     * same with push 1 -&gt; status 1 when set, else 0. The script is also SHA-pinned in the quest's pin file.
     */
    static void verifyStatusScript() {
        byte[] s = com.rs.cache.Cache.STORE.getIndexes()[12].getFile(STATUS_SCRIPT, 0);
        if (s == null || !contains(s, testBit(20)) || !contains(s, testBit(1)))
            throw new IllegalStateException("Quest status script 2193 no longer tests varp 2675 bits 20 and 1");
    }
    private static byte[] testBit(int bit) {
        return new byte[]{0x05, (byte) 0xd7, 0x00, 0x0a, 0x73, 0x00, 0x03, 0x34, 0x00, 0x00, 0x00, 0x00, (byte) bit, 0x04, 0x12, 0x00};
    }
    private static boolean contains(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) { for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer; return true; }
        return false;
    }
}
