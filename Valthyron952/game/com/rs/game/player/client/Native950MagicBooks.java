package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.Animation;
import com.rs.game.WorldObject;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.game.player.dialogue.Dialogue;
import com.rs.network.packet.PacketRepository;
import com.rs.utils.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SKILLS11 magic: the three player spellbooks - standard, Ancient Magicks and Lunar - and switching between them.
 *
 * <p>RuneScape Wiki, <i>Spellbook</i>, <i>Ancient Magicks</i> (Switching spellbooks), <i>Lunar spells</i>,
 * <i>Altar (Jaldraocht Pyramid)</i>, <i>Astral altar</i>, <i>Zaros altar (furniture)</i>, <i>Spellbook Swap</i>:</p>
 * <ul>
 *   <li>Ancient Magicks: pray at the altar (object 6552, 3232,9311) in the Jaldraocht Pyramid to switch to or from the
 *       Ancient spellbook; it "drains all prayer points to zero (players can still switch spellbooks even with 0 prayer
 *       points)". Unlocked by Desert Treasure.</li>
 *   <li>Lunar: pray at the Astral altar (object 17010, 2157,3863; also 134406) "to change to the Lunar spellbook from any
 *       other spellbook or back to the standard spellbook", without draining prayer. Unlocked by Lunar Diplomacy.</li>
 *   <li>Zaros altar (player-owned house furniture): swaps prayer books and the Ancient/standard spellbooks; "If the player is
 *       on the Lunar spellbook, they can switch to either Ancient Magicks or the standard spellbook".</li>
 *   <li>Spellbook Swap (Lunar 14873/6845/6846, Ancient 32261/6847/6848; level 96, 3 astral 2 cosmic 1 law, 130 XP): switch
 *       "for up to two minutes or until the player casts a spell from the newly-switched spellbook"; changing worlds resets it
 *       (so it is not saved). Lunar needs Dream Mentor, Ancient The Light Within.</li>
 * </ul>
 *
 * <p>Cache: enum 6740 lists every spell of every book; struct param 2871 is the book (0 standard, 1 ancient, 2 lunar, 3 all,
 * 4 Daemonheim). The client's spell-list filler (script 8426, and 2660) compares 2871 with <b>varbit 0</b> - the same varbit
 * the 910 engine's {@code CombatDefinitions.refreshSpellBook} set - so the book is published there and the mounted magic
 * surfaces are re-filled. The rows of books 1 and 2 are {@code resources/native950/magic-books-950.tsv}
 * ({@code tools/MagicSkills11Probe.java}), re-read against the live structs by {@link #verify()}.</p>
 *
 * <p>Saved: FeatureState tag {@value #TAG} = {version 1, book}. Quest gates follow the standing rule through
 * {@link Native950HousingPortals#questRefusal}: they are enforced only once the quest exists natively.</p>
 */
public final class Native950MagicBooks {
    public static final int STANDARD = 0, ANCIENT = 1, LUNAR = 2, ALL = 3;
    /** FeatureState tag reserved for magic in the skills11 pass (110-114). */
    public static final int TAG = 110;
    static final int VERSION = 1;
    /** The client's spellbook varbit (script 8426 / 2660 compare struct param 2871 with it). */
    public static final int BOOK_VARBIT = 0;
    /** Altar (Jaldraocht Pyramid) "Pray-at"; Astral altar "Pray" (wiki Infobox Scenery ids, names checked in the cache). */
    public static final int ANCIENT_ALTAR = 6552;
    public static final int[] ASTRAL_ALTARS = {17010, 134406};
    /** Spellbook Swap rows: the generic spell and its two direct variants on each book. */
    public static final int SWAP_LUNAR = 14873, SWAP_LUNAR_STANDARD = 6845, SWAP_LUNAR_ANCIENT = 6846;
    public static final int SWAP_ANCIENT = 32261, SWAP_ANCIENT_STANDARD = 6847, SWAP_ANCIENT_LUNAR = 6848;
    /** Spellbook Swap: 130 Magic XP (every infobox of the page), two minutes (100 ticks). */
    public static final double SWAP_XP = 130.0D;
    public static final long SWAP_MILLIS = 120_000L;
    /** Praying animation (the 910 altar prayer and the Zaros altar). */
    static final int PRAY_ANIMATION = 645;
    private static final String SWAP_KEY = "native950.magic.bookSwap";

    private static final List<Native950Magic.Spell> SPELLS;
    private static final Map<Integer, Native950Magic.Spell> BY_STRUCT;
    private static final Map<Integer, Integer> TIME_RUNES, SLOTS;
    private static Object verified;

    static {
        List<Native950Magic.Spell> spells = new ArrayList<Native950Magic.Spell>();
        Map<Integer, Native950Magic.Spell> byStruct = new LinkedHashMap<Integer, Native950Magic.Spell>();
        Map<Integer, Integer> time = new LinkedHashMap<Integer, Integer>(), slots = new LinkedHashMap<Integer, Integer>();
        int runeCount = Native950Magic.RUNE_IDS.length;
        for (String[] row : Native950Magic.table("/native950/magic-books-950.tsv", 13 + runeCount + 16)) {
            int[] runes = new int[runeCount];
            for (int i = 0; i < runes.length; i++) runes[i] = Integer.parseInt(row[13 + i]);
            int next = 13 + runeCount;
            Native950Magic.Spell spell = new Native950Magic.Spell(Integer.parseInt(row[0]), row[1], Integer.parseInt(row[2]),
                    Integer.parseInt(row[3]), Integer.parseInt(row[4]), Integer.parseInt(row[5]),
                    Integer.parseInt(row[6]), Integer.parseInt(row[7]), Integer.parseInt(row[8]),
                    Integer.parseInt(row[9]), Integer.parseInt(row[10]), Integer.parseInt(row[11]),
                    Integer.parseInt(row[12]), runes, Integer.parseInt(row[next]), Integer.parseInt(row[next + 1]),
                    Integer.parseInt(row[next + 2]), "1".equals(row[next + 3]), "1".equals(row[next + 4]),
                    "1".equals(row[next + 5]), Integer.parseInt(row[next + 6]), Integer.parseInt(row[next + 7]),
                    Integer.parseInt(row[next + 8]), "1".equals(row[next + 9]), "1".equals(row[next + 10]),
                    Integer.parseInt(row[next + 11]), "1".equals(row[next + 12]), Integer.parseInt(row[next + 13]));
            spells.add(spell);
            byStruct.put(spell.struct, spell);
            time.put(spell.struct, Integer.parseInt(row[next + 14]));
            slots.put(spell.struct, Integer.parseInt(row[next + 15]));
        }
        SPELLS = Collections.unmodifiableList(spells);
        BY_STRUCT = Collections.unmodifiableMap(byStruct);
        TIME_RUNES = Collections.unmodifiableMap(time);
        SLOTS = Collections.unmodifiableMap(slots);
    }

    private Native950MagicBooks() { }

    // ------------------------------------------------------------------ table

    public static List<Native950Magic.Spell> spells() { return SPELLS; }
    public static Native950Magic.Spell spell(int struct) { return BY_STRUCT.get(struct); }
    /** Time runes (struct param 9235): Western Kharazi Jungle / Mountain Camp Teleport 1, Paradox 7. */
    public static int timeRunes(Native950Magic.Spell spell) {
        Integer count = spell == null ? null : TIME_RUNES.get(spell.struct);
        if (count == null && spell != null) count = STANDARD_TIME.get(spell.struct);
        return count == null ? 0 : count.intValue();
    }
    /**
     * Standard-book rows whose struct carries 9235 (magic-spells-950.tsv predates it): Temporal Anomaly 6, Crumble Undead 1,
     * North-western / Eastern Anachronia and Northern Lost Grove Teleport 1, Advance Time 20 (wiki rune lists agree).
     */
    static final Map<Integer, Integer> STANDARD_TIME;
    static {
        Map<Integer, Integer> t = new LinkedHashMap<Integer, Integer>();
        t.put(51271, 6); t.put(51273, 1); t.put(51276, 1); t.put(51277, 1); t.put(51278, 1); t.put(51280, 20);
        STANDARD_TIME = Collections.unmodifiableMap(t);
    }
    /** The enum 6740 slot (the row the ability book sends) of a book spell, -1 when unknown. */
    public static int slot(int struct) { Integer s = SLOTS.get(struct); return s == null ? -1 : s.intValue(); }
    public static final int TIME_RUNE = 58450;

    /** Ancient combat spells castable by the Magic basic attack (Rush/Burst/Blitz/Barrage and the later rows). */
    public static List<Native950Magic.Spell> ancientCombat() {
        List<Native950Magic.Spell> out = new ArrayList<Native950Magic.Spell>();
        for (Native950Magic.Spell s : SPELLS) if (s.book == ANCIENT && s.elemental()) out.add(s);
        Collections.sort(out, (a, b) -> a.level != b.level ? Integer.compare(a.level, b.level) : Integer.compare(a.struct, b.struct));
        return out;
    }
    /** Teleports of one book with a decoded arrival tile, in level order. */
    public static List<Native950Magic.Spell> teleports(int book) {
        List<Native950Magic.Spell> out = new ArrayList<Native950Magic.Spell>();
        for (Native950Magic.Spell s : SPELLS) if (s.book == book && s.teleport()) out.add(s);
        Collections.sort(out, (a, b) -> a.level != b.level ? Integer.compare(a.level, b.level) : Integer.compare(a.struct, b.struct));
        return out;
    }

    /** Re-reads every book row against its live struct and checks the altar identities; throws on drift. */
    public static synchronized void verify() {
        if (Cache.STORE == null || !Cache.isFlatReadOnly()) throw new IllegalStateException("950 spellbooks require the paired read-only cache");
        if (verified == Cache.STORE && verified != null) return;
        RS3ClientScriptMap book = RS3ClientScriptMap.getMap(6740);
        int[] parameters = {2898, 2900, 2899, 2901, 2902, 2903, 2904, 2905, 2906, 2907, 2908, 2909, 2910, 2911, 2912};
        for (Native950Magic.Spell spell : SPELLS) {
            RS3GeneralRequirementMap struct = RS3GeneralRequirementMap.getMap(spell.struct);
            if (struct == null || struct.getValues() == null || !spell.name.equals(String.valueOf(struct.getValues().get(2794L))))
                throw new IllegalStateException("Changed 950 book spell " + spell.struct);
            if (book == null || book.getIntValue(slot(spell.struct)) != spell.struct)
                throw new IllegalStateException("Moved 950 book spell row " + spell.struct);
            check(spell, struct, 2871, spell.book); check(spell, struct, 2807, spell.level); check(spell, struct, 2880, spell.type);
            check(spell, struct, 2873, spell.element); check(spell, struct, 2877, spell.damage10); check(spell, struct, 2879, spell.scaleCap);
            check(spell, struct, 2891, spell.xp10); check(spell, struct, 9235, timeRunes(spell));
            int[] runes = spell.runes();
            for (int i = 0; i < parameters.length; i++) check(spell, struct, parameters[i], runes[i]);
            if (spell.elemental() && spell.damage10 != (int) Math.round(Native950Magic.DAMAGE_PER_LEVEL * 10 * spell.level))
                throw new IllegalStateException("950 ancient spell damage is no longer 9.6 per level: " + spell.struct);
            if (spell.teleport()) {
                int packed = value(struct, 2941);
                if ((packed >>> 28) != spell.plane || ((packed >> 14) & 16383) != spell.x || (packed & 16383) != spell.y)
                    throw new IllegalStateException("Moved 950 book teleport arrival " + spell.struct);
            }
        }
        for (Map.Entry<Integer, Integer> e : STANDARD_TIME.entrySet()) {
            RS3GeneralRequirementMap struct = RS3GeneralRequirementMap.getMap(e.getKey());
            if (struct == null || struct.getValues() == null || value(struct, 9235) != e.getValue())
                throw new IllegalStateException("Changed 950 time-rune cost on " + e.getKey());
        }
        for (int id : new int[] {SWAP_LUNAR_STANDARD, SWAP_LUNAR_ANCIENT, SWAP_ANCIENT_STANDARD, SWAP_ANCIENT_LUNAR, SWAP_LUNAR, SWAP_ANCIENT})
            if (spell(id) == null || !spell(id).name.startsWith("Spellbook Swap")) throw new IllegalStateException("Missing Spellbook Swap row " + id);
        if (!"Altar".equals(ObjectDefinitions.getObjectDefinitions(ANCIENT_ALTAR).name))
            throw new IllegalStateException("Jaldraocht altar identity changed");
        for (int id : ASTRAL_ALTARS)
            if (!"Astral altar".equals(ObjectDefinitions.getObjectDefinitions(id).name)) throw new IllegalStateException("Astral altar identity changed: " + id);
        if (Cache.STORE.getIndexes()[20].getFile(PRAY_ANIMATION >>> 7, PRAY_ANIMATION & 127) == null)
            throw new IllegalStateException("Missing altar prayer sequence");
        verified = Cache.STORE;
    }
    private static void check(Native950Magic.Spell spell, RS3GeneralRequirementMap struct, int parameter, int expected) {
        if (value(struct, parameter) != expected) throw new IllegalStateException("Changed 950 book spell parameter " + parameter + " on " + spell.struct);
    }
    private static int value(RS3GeneralRequirementMap struct, int parameter) {
        Object raw = struct.getValues().get((long) parameter);
        return raw instanceof Integer ? ((Integer) raw).intValue() : 0;
    }

    // ------------------------------------------------------------------ state

    /** The player's own (saved) spellbook. */
    public static int book(Player p) {
        if (p == null) return STANDARD;
        byte[] data = Native950FeatureState.stored(p).get(TAG);
        return validSaved(data) ? data[1] : STANDARD;
    }
    /** FeatureState decode guard: {version 1, book 0..2}. */
    public static boolean validSaved(byte[] data) {
        return data != null && data.length == 2 && data[0] == VERSION && data[1] >= STANDARD && data[1] <= LUNAR;
    }
    static byte[] encode(int book) { return book == STANDARD ? null : new byte[] {VERSION, (byte) book}; }

    /** The book the player is casting from right now: a live Spellbook Swap wins over the saved book. */
    public static int active(Player p) {
        long[] swap = swap(p);
        return swap != null ? (int) swap[0] : book(p);
    }
    private static long[] swap(Player p) {
        if (p == null) return null;
        Object v = p.getTemporaryAttributtes().get(SWAP_KEY);
        if (!(v instanceof long[])) return null;
        long[] swap = (long[]) v;
        if (Utils.currentTimeMillis() >= swap[1]) { p.getTemporaryAttributtes().remove(SWAP_KEY); publish(p); return null; }
        return swap;
    }
    public static boolean swapped(Player p) { return swap(p) != null; }

    /** Saves and publishes a new own book. Clears any Spellbook Swap and the autocast (it belongs to the old book). */
    public static void setBook(Player p, int book) {
        if (p == null || book < STANDARD || book > LUNAR) return;
        p.getTemporaryAttributtes().remove(SWAP_KEY);
        Native950FeatureState.put(p, TAG, encode(book));
        clearForeignAutocast(p, book);
        publish(p);
    }
    private static void clearForeignAutocast(Player p, int book) {
        Native950Magic.Spell chosen = Native950Magic.spell(Native950Magic.autocast(p));
        if (chosen != null && chosen.book != book && chosen.book != ALL) Native950Magic.setAutocast(p, -1);
    }

    /** Client: varbit 0 is the book the list filler shows; re-run the list filler on the mounted magic surfaces. */
    public static void publish(Player p) {
        if (p == null || p.getRealChannel() == null || !p.isNative950()) return;
        int book = active(p);
        // Varbit 0 lives in varp 4, which the 950 varp binding table does not declare (a sendConfig is dropped), so the
        // server keeps its copy and the client gets the VARBIT_SMALL frame directly, as Native950DgSpells does for varc 1725.
        try { p.getVarsManager().setVarBit(BOOK_VARBIT, book); }
        catch (RuntimeException unbound) { /* unbound varp table - still send VARBIT_SMALL below */ }
        p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.varbitSmall(BOOK_VARBIT, book));
        for (int[] r : Native950PowersUi.SURFACES) {
            if ((r[0] == 5 || r[0] == 33 || r[0] == 34 || r[0] == 35 || r[0] == 36) && Native950PowersUi.mounted(p, r[1])) {
                p.getRealChannel().write(com.rs.network.protocol.modern950.Native950Packets.runClientScript(8422, r[5], r[6], r[7], r[8]));
                // 8422 rebuilds the dynamic children; re-arm click/drag/target masks that initialize() set earlier.
                Native950PowersUi.rearmMagic(p, r[1], r[2]);
            }
        }
    }
    /** Native950Session login hook: publish the saved book. */
    public static void onLogin(Player p) { publish(p); }

    /** True when a spell of this book may be cast now (book 3 rows belong to every book). */
    public static boolean canCast(Player p, Native950Magic.Spell spell) {
        return spell != null && (spell.book == ALL || spell.book == active(p));
    }
    public static String bookName(int book) {
        return book == ANCIENT ? "Ancient Magicks" : book == LUNAR ? "Lunar" : book == STANDARD ? "standard" : "Daemonheim";
    }
    public static String wrongBook(Native950Magic.Spell spell) {
        return "You need to be using the " + bookName(spell.book) + " spellbook to cast " + spell.name + ".";
    }

    /** Wiki unlock of each book, enforced once the quest is native (standing rule). */
    public static String unlockRefusal(Player p, int book) {
        if (book == ANCIENT) return Native950HousingPortals.questRefusal(p, "Desert Treasure");
        if (book == LUNAR) return Native950HousingPortals.questRefusal(p, "Lunar Diplomacy");
        return null;
    }

    /** A cast of a spell from the swapped-in book ends the swap and returns the player to their own book. */
    public static void spellCast(Player p, Native950Magic.Spell spell) {
        long[] swap = swap(p);
        if (swap == null || spell == null || spell.book != (int) swap[0]) return;
        p.getTemporaryAttributtes().remove(SWAP_KEY);
        publish(p);
    }

    // ------------------------------------------------------------------ the ability book click

    /**
     * Native950PowersUi hook, called for every Magic-surface spell row before the standard handling. Returns true when this
     * class owned the click: an Ancient or Lunar row, or a standard row clicked while another book is active (refused).
     */
    public static boolean click(Player p, int face, int grid, int row, int structure, int option) {
        Native950Magic.Spell spell = spell(structure);
        Native950Magic.Spell standard = spell == null ? Native950Magic.spell(structure) : null;
        if (spell == null) {
            if (standard != null && active(p) == STANDARD && Native950MagicSpecials.special(standard)) {
                if (option == 1 && !p.isDead() && !p.isLocked() && p.getControlerManager().processButtonClick(face, grid, row, -1, PacketRepository.ACTION_BUTTON1_PACKET))
                    Native950MagicSpecials.select(p, standard);
                return true;
            }
            if (standard == null || standard.book != STANDARD || active(p) == STANDARD) return false;
            if (option == 1) p.sendMessage(wrongBook(standard));
            return true;
        }
        if (option != 1 && option != 2) return true;
        verify();
        if (!canCast(p, spell)) { if (option == 1) p.sendMessage(wrongBook(spell)); return true; }
        if (p.getSkills().getLevel(Skills.MAGIC) < spell.level) {
            p.sendMessage("You need a Magic level of " + spell.level + " to cast " + spell.name + "."); return true;
        }
        if (p.isDead() || p.isLocked() || p.closeInterfaceLocked || p.getNextWorldTile() != null) return true;
        if (!p.getControlerManager().processButtonClick(face, grid, row, -1, PacketRepository.ACTION_BUTTON1_PACKET)) return true;
        cast(p, spell, option);
        return true;
    }

    /** Casts one Ancient or Lunar spell the player has already been checked for (book, level). */
    public static boolean cast(Player p, Native950Magic.Spell spell, int option) {
        String unlock = unlockRefusal(p, spell.book);
        if (unlock != null) { p.sendMessage(unlock); return false; }
        if (isSwap(spell.struct)) return spellbookSwap(p, spell, option);
        if (spell.elemental()) {
            String gate = Native950AncientMagicks.unlockRefusal(p, spell);
            if (gate != null) { p.sendMessage(gate); return false; }
            Native950SpellTargets.activate(p, spell, option);
            return true;
        }
        if (spell.teleport()) {
            String gate = Native950LunarSpells.teleportRefusal(p, spell);
            if (gate != null) { p.sendMessage(gate); return false; }
            return Native950MagicTeleports.start(p, spell); // the departure ends a Spellbook Swap (Journey)
        }
        boolean done = spell.struct==Native950AnimateDead.SPELL
                ? Native950AnimateDead.cast(p,spell,option) : Native950LunarSpells.cast(p, spell);
        if (done) spellCast(p, spell);
        return done;
    }

    // ------------------------------------------------------------------ Spellbook Swap

    static boolean isSwap(int struct) {
        return struct == SWAP_LUNAR || struct == SWAP_LUNAR_STANDARD || struct == SWAP_LUNAR_ANCIENT
                || struct == SWAP_ANCIENT || struct == SWAP_ANCIENT_STANDARD || struct == SWAP_ANCIENT_LUNAR;
    }
    /** The book a direct Spellbook Swap row switches to; -1 for the two generic rows (they ask). */
    static int swapTarget(int struct) {
        switch (struct) {
            case SWAP_LUNAR_STANDARD: case SWAP_ANCIENT_STANDARD: return STANDARD;
            case SWAP_LUNAR_ANCIENT: return ANCIENT;
            case SWAP_ANCIENT_LUNAR: return LUNAR;
            default: return -1;
        }
    }
    /** Unlock of the Swap spell itself: Dream Mentor on the Lunar book, The Light Within on the Ancient book (wiki). */
    static String swapUnlock(Player p, Native950Magic.Spell spell) {
        return Native950HousingPortals.questRefusal(p, spell.book == LUNAR ? "Dream Mentor" : "The Light Within");
    }

    static boolean spellbookSwap(final Player p, final Native950Magic.Spell spell, int option) {
        String gate = swapUnlock(p, spell);
        if (gate != null) { p.sendMessage(gate); return false; }
        if (swapped(p)) { p.sendMessage("You have already swapped your spellbook."); return false; }
        int target = swapTarget(spell.struct);
        if (target >= 0) return swapTo(p, spell, target);
        final int[] choices = spell.book == LUNAR ? new int[] {STANDARD, ANCIENT} : new int[] {STANDARD, LUNAR};
        p.getDialogueManager().startDialogue(new BookChoice("Swap to which spellbook?", choices) {
            @Override void chosen(int book) { swapTo(player, spell, book); }
        });
        return true;
    }

    /** Pays the runes, grants 130 XP and swaps for two minutes. */
    public static boolean swapTo(Player p, Native950Magic.Spell spell, int target) {
        if (target == spell.book || target < STANDARD || target > LUNAR) return false;
        if (p.getSkills().getLevel(Skills.MAGIC) < spell.level) { p.sendMessage("You need a Magic level of " + spell.level + " to cast " + spell.name + "."); return false; }
        String unlock = unlockRefusal(p, target);
        if (unlock != null) { p.sendMessage(unlock); return false; }
        Item[] runes = Native950Magic.cost(p, spell);
        if (runes == null) { p.sendMessage("You do not have the runes to cast " + spell.name + ": " + Native950Magic.billOf(spell) + "."); return false; }
        if (runes.length > 0 && !Native950Skilling.exchange(p, runes, new Item[0])) return false;
        Native950Ingenuity.consume(p);
        p.getTemporaryAttributtes().put(SWAP_KEY, new long[] {target, Utils.currentTimeMillis() + SWAP_MILLIS});
        p.getSkills().addXp(Skills.MAGIC, SWAP_XP);
        p.setNextAnimation(new Animation(PRAY_ANIMATION));
        publish(p);
        p.sendMessage("You swap to the " + bookName(target) + " spellbook for one spell.");
        if (spell != null && spell.book == LUNAR) Native950LeaguesGlobal.spellbookSwap(p);
        return true;
    }

    // ------------------------------------------------------------------ altars

    static boolean isAstralAltar(int id) { for (int a : ASTRAL_ALTARS) if (a == id) return true; return false; }

    /** Native950Interactions claim: the prayer option of the two spellbook altars. */
    public static boolean acceptsObject(Player p, WorldObject object, int option) {
        if (object == null) return false;
        String label = option(object, option);
        if (label == null) return false;
        if (object.getId() == ANCIENT_ALTAR) return label.toLowerCase().startsWith("pray");
        return isAstralAltar(object.getId()) && "Pray".equalsIgnoreCase(label);
    }
    private static String option(WorldObject object, int option) {
        String[] options = object.getDefinitions() == null ? null : object.getDefinitions().options;
        return options == null || option < 1 || option > options.length ? null : options[option - 1];
    }

    public static void useObject(Player p, WorldObject object, int option) {
        if (!acceptsObject(p, object, option)) return;
        verify();
        if (object.getId() == ANCIENT_ALTAR) { ancientAltar(p); return; }
        astralAltar(p);
    }

    /** Altar (Jaldraocht Pyramid): standard <-> Ancient; drains every prayer point. */
    public static void ancientAltar(Player p) {
        int own = book(p), target = own == ANCIENT ? STANDARD : ANCIENT;
        // Transcript:Desert Treasure, "Praying at the altar".
        if (unlockRefusal(p, ANCIENT) != null) { p.sendMessage("You must complete the Desert Treasure quest to do that."); return; }
        p.setNextAnimation(new Animation(PRAY_ANIMATION));
        // Wiki (Ancient Magicks, Switching spellbooks): the altar drains all prayer points to zero.
        p.getPrayer().drainPrayer();
        setBook(p, target);
        p.sendMessage(target == ANCIENT ? "You feel a strange wisdom fill your mind..." : "You feel a strange drain upon your memory...");
    }

    /** Astral altar: Lunar from any book, or back to the standard book; prayer is not drained. */
    public static void astralAltar(Player p) {
        // Transcript:Lunar Diplomacy, "Attempting to use the Astral altar" - Pray.
        if (unlockRefusal(p, LUNAR) != null) { p.sendMessage("You must complete the Lunar Diplomacy quest to do that."); return; }
        int target = book(p) == LUNAR ? STANDARD : LUNAR;
        p.setNextAnimation(new Animation(PRAY_ANIMATION));
        setBook(p, target);
        if (target == LUNAR) Native950LeaguesGlobal.lunarBook(p);
        // APPROX (wiki silent): the success message is not transcribed; the 910 engine's line is kept.
        p.sendMessage(target == LUNAR ? "Lunar spells activated!" : "Modern spells activated!");
    }

    /**
     * Zaros altar (furniture) "Switch" (Native950HousingServices hook): the prayer book or the spellbook. The spellbook half
     * toggles Ancient Magicks and the standard book; from the Lunar book the player picks either.
     */
    public static void zarosAltar(Player p, final Runnable prayerSwitch) {
        p.getDialogueManager().startDialogue(new Dialogue() {
            int stage;
            @Override public void start() { sendOptionsDialogue("Zaros altar", "Switch prayers", "Switch spellbook", "Cancel"); }
            @Override public void run(int face, int component) {
                int choice = optionIndex(face, component);
                if (choice < 0) return;
                if (stage == 0) {
                    if (choice == 0) { end(); prayerSwitch.run(); return; }
                    if (choice != 1) { end(); return; }
                    int own = book(player);
                    if (own == LUNAR) { stage = 1; sendOptionsDialogue("Switch to which spellbook?", "Ancient Magicks", "Standard spells", "Cancel"); return; }
                    end(); zarosSwitch(player, own == ANCIENT ? STANDARD : ANCIENT); return;
                }
                end();
                if (choice == 0) zarosSwitch(player, ANCIENT); else if (choice == 1) zarosSwitch(player, STANDARD);
            }
            @Override public void finish() { }
        });
    }
    static void zarosSwitch(Player p, int target) {
        if (target == ANCIENT) { String gate = unlockRefusal(p, ANCIENT); if (gate != null) { p.sendMessage(gate); return; } }
        p.setNextAnimation(new Animation(PRAY_ANIMATION));
        setBook(p, target);
        p.sendMessage(target == ANCIENT ? "Your spellbook is now the Ancient Magicks." : "Your spellbook is now the standard spellbook.");
    }

    /** Option rows of the native 1188 chat menu (Native950MagicCarpets: components 8, 13, 18, ...). */
    static int optionIndex(int face, int component) {
        if (face != 1188 || component < 8 || component > 28 || (component - 8) % 5 != 0) return -1;
        return (component - 8) / 5;
    }

    /** A two-book choice menu. */
    abstract static class BookChoice extends Dialogue {
        final String title; final int[] books;
        BookChoice(String title, int[] books) { this.title = title; this.books = books.clone(); }
        abstract void chosen(int book);
        @Override public void start() {
            String[] labels = new String[books.length + 1];
            for (int i = 0; i < books.length; i++) labels[i] = bookName(books[i]).substring(0, 1).toUpperCase() + bookName(books[i]).substring(1);
            labels[books.length] = "Cancel";
            sendOptionsDialogue(title, labels);
        }
        @Override public void run(int face, int component) {
            int choice = optionIndex(face, component);
            if (choice < 0) return;
            end();
            if (choice < books.length) chosen(books[choice]);
        }
        @Override public void finish() { }
    }

    /** Dev/acceptance: sets the book directly (;;nxt spellbook). */
    public static String devSet(Player p, String argument) {
        int book = "ancient".equalsIgnoreCase(argument) ? ANCIENT : "lunar".equalsIgnoreCase(argument) ? LUNAR
                : "standard".equalsIgnoreCase(argument) || "modern".equalsIgnoreCase(argument) ? STANDARD : -1;
        if (book < 0) return "Usage: ;;nxt spellbook standard|ancient|lunar";
        setBook(p, book);
        return "Spellbook set to " + bookName(book) + ".";
    }
}
