package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;

import java.util.*;
import java.util.function.IntUnaryOperator;

/**
 * SKILLS11 summoning: the non-combat special moves whose wiki effect maps onto mechanics this port owns.
 * Every cost and every "using" experience value is the scroll page's own sentence ("Casting the special move gives
 * X experience and costs Y special move points", runescape.wiki/w/&lt;scroll&gt;), cross-checked against item param 396
 * and the obelisk record's param 2697 by {@code Native950SummoningSkills11Test}; the two places where cache and wiki
 * disagree are {@link Native950FamiliarSpecials#WIKI_COST}.
 *
 * <p>Moves that need a target item are also reachable by using the scroll on a backpack item
 * ({@link Native950FamiliarSpecials#useOnItem}); used on the familiar they pick the first eligible item.
 */
final class Native950FamiliarSpecialMoves {
    private Native950FamiliarSpecialMoves() { }

    /** Random seam (0..n-1); acceptance programs pin it. */
    static IntUnaryOperator rolls = com.rs.utils.Utils::random;
    /** Items spawned on the floor keep the ordinary five-minute lifetime (Egg Spawn uses the same). */
    static final int GROUND_SECONDS = 300;

    // ---- ids, every one checked by name in dumps/items.txt (cache 2721) ---------------------------------------
    static final int CHEESE = 1985;
    static final int PAPAYA = 5972, LEMON = 2102, LIME = 2120, BANANA = 1963, PINEAPPLE = 2114, ORANGE = 2108;
    static final int RAW_SHRIMPS = 317, RAW_BASS = 363, RAW_COD = 341, RAW_MACKEREL = 353;
    static final int GRIMY_GUAM = 199, GRIMY_MARRENTILL = 201, GRIMY_TARROMIN = 203, GRIMY_HARRALANDER = 205,
            GRIMY_RANARR = 207, GRIMY_AVANTOE = 211;
    static final int ELDER_ENERGY = 31312;
    /** Pale (1) .. incandescent (95) energy, 29313..29324, with their Divination levels ([[Divine energy]]). */
    static final int[] ENERGY = {29313, 29314, 29315, 29316, 29317, 29318, 29319, 29320, 29321, 29322, 29323, 29324};
    static final int[] ENERGY_LEVEL = {1, 10, 20, 30, 40, 50, 60, 70, 80, 85, 90, 95};

    /** [[Spirit Cobra scroll (Ophidian Incubation)]]: egg -> cockatrice variant. */
    static final int[][] INCUBATION = {
        {1944, 12109},   // Egg -> Cockatrice egg
        {5077, 12113},   // Bird's egg (blue) -> Saratrice egg
        {5076, 12115},   // Bird's egg (red) -> Zamatrice egg
        {5078, 12111},   // Bird's egg (green) -> Guthatrice egg
        {11964, 12119},  // Raven egg -> Coraxatrice egg
        {12483, 12117},  // Penguin egg -> Pengatrice egg
        {11965, 12121},  // Vulture egg -> Vulatrice egg
    };

    /**
     * [[Holy scarab scroll (Bone Conjure)]] drop table (wiki Bucket 'dropsline', page "Holy scarab scroll (Bone
     * Conjure)", rarities x/33,611). The monkey skull is a separate 1/3,000 roll.
     */
    static final int[][] BONE_CONJURE = {
        {526, 16691}, {3125, 1597}, {4812, 1614}, {530, 1578}, {2859, 1586}, {532, 1544}, {534, 1081}, {536, 1066},
        {35010, 850}, {6812, 815}, {51858, 779}, {35008, 777}, {6729, 775}, {30209, 763}, {18830, 759}, {48075, 754},
        {11338, 293}, {11337, 248}, {10976, 19}, {10977, 14},
    };
    static final int BONE_CONJURE_DENOMINATOR = 33611, MONKEY_SKULL = 4034, MONKEY_SKULL_ONE_IN = 3000;

    // ---- timers (per player, ticks) ------------------------------------------------------------------------------
    private static final Object KEY = new Object();
    static final class Timers { int ferocity, herbcall; }
    static Timers timers(Player p) {
        Object found = p.getTemporaryAttributtes().get(KEY);
        if (found instanceof Timers) return (Timers) found;
        Timers made = new Timers(); p.getTemporaryAttributtes().put(KEY, made); return made;
    }
    /** One world tick; called from the familiar lifecycle. The Herbcall wait persists between pouches (wiki Macaw). */
    static void tick(Player p) {
        Object found = p.getTemporaryAttributtes().get(KEY);
        if (!(found instanceof Timers)) return;
        Timers t = (Timers) found;
        if (t.ferocity > 0) t.ferocity--;
        if (t.herbcall > 0) t.herbcall--;
    }
    /** "Insane Ferocity lasts for about 7 minutes before it can be recast." APPROX (wiki "about"): 700 ticks. */
    static final int FEROCITY_TICKS = 700;
    /** "must wait about 1 minute between uses" ([[Forager]], macaw). APPROX (wiki "about"): 100 ticks. */
    static final int HERBCALL_TICKS = 100;

    static void register(Map<Integer, Native950FamiliarSpecials.Move> m) {
        m.put(12426, new Raise(Skills.THIEVING, 2, "Your magpie lends you its thieving fingers."));   // Magpie - Thieving Fingers (+2 visible)
        m.put(12431, new Unburden());                                                                // Bull Ant - Unburden
        m.put(12433, new InsaneFerocity());                                                          // Honey Badger - Insane Ferocity
        m.put(12430, new CheeseFeast());                                                             // Albino Rat - Cheese Feast
        m.put(12423, new Fruitfall());                                                               // Fruit Bat - Fruitfall
        m.put(12424, new FishRain());                                                                // Ibis - Fish Rain
        m.put(12422, new Herbcall());                                                                // Macaw - Herbcall
        m.put(52827, new BoneConjure());                                                             // Holy scarab - Bone Conjure
        m.put(12444, new BloodDrain());                                                              // Bloated Leech - Blood Drain
        m.put(12824, new TitansConstitution());                                                      // Fire/Moss/Ice titan - Titan's Constitution
        m.put(12443, new CallToArms());                                                              // Void familiars - Call to Arms
        m.put(31332, new SiphonSelf());                                                              // Nightmare muspah - Siphon Self
        m.put(36063, new MammothFeast());                                                            // Pack Mammoth - Mammoth Feast
        m.put(12438, new SwallowWhole());                                                            // Bunyip - Swallow Whole (targeted)
        m.put(12436, new OphidianIncubation());                                                      // Spirit Cobra - Ophidian Incubation (targeted)
        m.put(12435, new WinterStorage());                                                           // Pack Yak - Winter Storage (targeted)
    }

    // ---- shared helpers ---------------------------------------------------------------------------------------------
    static int base(Player p, int skill) { return p.getSkills().getLevelForXp(skill); }
    static int level(Player p, int skill) { return p.getSkills().getLevel(skill); }
    /** Raises a level to base+amount unless it is already at least that (the way potion boosts combine). */
    static void raise(Player p, int skill, int amount) {
        int target = base(p, skill) + amount;
        if (level(p, skill) < target) p.getSkills().set(skill, target);
    }
    static boolean floorFree(WorldTile t) { return World.isFloorFree(t.getPlane(), t.getX(), t.getY()); }
    /** The eight tiles around an entity's south-west tile, clockwise from north-west. */
    static List<WorldTile> around(int x, int y, int plane, int size) {
        List<WorldTile> tiles = new ArrayList<WorldTile>();
        for (int dx = -1; dx <= size; dx++) for (int dy = -1; dy <= size; dy++) {
            if (dx >= 0 && dx < size && dy >= 0 && dy < size) continue;
            tiles.add(new WorldTile(x + dx, y + dy, plane));
        }
        return tiles;
    }
    static void drop(Player p, int id, WorldTile at) { World.addGroundItem(new Item(id, 1), at, p, true, GROUND_SECONDS); }
    static String name(int id) { return Native950Production.name(id); }
    /** Backpack first; if it is full the item falls to the floor ("If the backpack is full, the item is automatically dropped"). */
    static void giveOrDrop(Player p, int id, int amount) {
        if (!Native950Skilling.giveItems(p, new Item[] {new Item(id, amount)}))
            World.addGroundItem(new Item(id, amount), new WorldTile(p), p, true, GROUND_SECONDS);
    }
    /**
     * The skilling success function ([[Skilling success chance]]): interpolate(level) = low + floor((high-low)*(level-1)/98),
     * success when a roll 0..2,550,000 is below 10,000 x interpolate.
     */
    static boolean statRandom(int low, int high, int level) {
        int lvl = Math.max(1, Math.min(99, level));
        int interp = low + (high - low) * (lvl - 1) / 98;
        return rolls.applyAsInt(2550001) < 10000 * interp;
    }

    /** A visible temporary boost that never stacks on an existing boost. */
    static final class Raise implements Native950FamiliarSpecials.Move {
        final int skill, amount; final String text;
        Raise(int skill, int amount, String text) { this.skill = skill; this.amount = amount; this.text = text; }
        public String refusal(Player p) { return level(p, skill) > base(p, skill) ? "You are already boosted." : null; }
        public String apply(Player p) { raise(p, skill, amount); return text; }
    }

    /** [[Bull Ant scroll (Unburden)]]: "restores run energy by half the Agility level". APPROX (rounding unstated): floor. */
    static final class Unburden implements Native950FamiliarSpecials.Move {
        public String refusal(Player p) { return p.getRunEnergy() >= 100 ? "Your run energy is already full." : null; }
        public String apply(Player p) {
            p.setRunEnergy(Math.min(100, p.getRunEnergy() + base(p, Skills.AGILITY) / 2));
            return "Your bull ant lightens your load.";
        }
    }

    /**
     * [[Honey Badger scroll (Insane Ferocity)]]: "grants a 25% Attack and Strength level temporarily boost, but reduces the
     * Defence level by 50%"; recast refused for about 7 minutes with "Your honey badger is already enraged!".
     */
    static final class InsaneFerocity implements Native950FamiliarSpecials.Move {
        public String refusal(Player p) { return timers(p).ferocity > 0 ? "Your honey badger is already enraged!" : null; }
        public String apply(Player p) {
            raise(p, Skills.ATTACK, base(p, Skills.ATTACK) * 25 / 100);
            raise(p, Skills.STRENGTH, base(p, Skills.STRENGTH) * 25 / 100);
            int defence = base(p, Skills.DEFENCE) - base(p, Skills.DEFENCE) * 50 / 100;
            if (level(p, Skills.DEFENCE) > defence) p.getSkills().set(Skills.DEFENCE, defence);
            timers(p).ferocity = FEROCITY_TICKS;
            return "Your honey badger flies into an insane ferocity.";
        }
    }

    /** [[Albino Rat scroll (Cheese Feast)]]: "generates 4 pieces of cheese in the albino rat's inventory". */
    static final class CheeseFeast implements Native950FamiliarSpecials.Move {
        static final int PIECES = 4;
        public String refusal(Player p) {
            return Native950FamiliarStorage.used(p) >= Native950FamiliarStorage.capacity(p) ? "Your albino rat has no room for more cheese." : null;
        }
        public String apply(Player p) {
            int made = Native950FamiliarStorage.forage(p, CHEESE, PIECES);
            return "Your albino rat produces " + made + " piece" + (made == 1 ? "" : "s") + " of cheese.";
        }
    }

    /**
     * [[Fruit Bat scroll (Fruitfall)]]: "Each cast will drop 0-8 fruit to the ground around the player with the average
     * being two fruits ... Papaya fruit are produced whenever the ability is successful. The ability can also drop
     * lemons, limes, bananas, pineapples, and oranges." APPROX (per-tile chance unpublished): 25% per free tile around
     * the player (8 x 25% = the wiki's average of two); the first fruit is always a papaya, the rest are uniform.
     */
    static final class Fruitfall implements Native950FamiliarSpecials.Move {
        static final int PER_TILE_PERCENT = 25;
        static final int[] OTHERS = {LEMON, LIME, BANANA, PINEAPPLE, ORANGE};
        public String refusal(Player p) { return null; }
        public String apply(Player p) {
            int count = 0;
            for (WorldTile tile : around(p.getX(), p.getY(), p.getPlane(), 1)) {
                if (!floorFree(tile) || rolls.applyAsInt(100) >= PER_TILE_PERCENT) continue;
                drop(p, count == 0 ? PAPAYA : OTHERS[rolls.applyAsInt(OTHERS.length)], tile);
                count++;
            }
            return count == 0 ? "Your fruit bat returns empty-handed." : "Your fruit bat drops " + count + " fruit around you.";
        }
    }

    /**
     * [[Ibis scroll (Fish Rain)]], the wiki's own procedure: for each of the 8 tiles around the ibis that can be walked to,
     * roll random(100) &lt; 19 (0..100 inclusive); the first fish is always a bass; later fish check, in order,
     * stat_random(15,195) mackerel, stat_random(30,30) mackerel, (Fishing 23+) stat_random(12,165) cod, else shrimp.
     */
    static final class FishRain implements Native950FamiliarSpecials.Move {
        public String refusal(Player p) { return Native950HousingScene.inside(p) ? "Your ibis cannot fish in a house." : null;}
        public String apply(Player p) {
            NPC ibis = Native950Familiars.activeNpc(p);
            int x = ibis == null ? p.getX() : ibis.getX(), y = ibis == null ? p.getY() : ibis.getY(), size = ibis == null ? 1 : ibis.getSize();
            int count = 0, fishing = level(p, Skills.FISHING);
            for (WorldTile tile : around(x, y, p.getPlane(), size)) {
                if (!floorFree(tile) || rolls.applyAsInt(101) >= 19) continue;
                int fish;
                if (count == 0) fish = RAW_BASS;
                else if (statRandom(15, 195, fishing) || statRandom(30, 30, fishing)) fish = RAW_MACKEREL;
                else if (fishing >= 23 && statRandom(12, 165, fishing)) fish = RAW_COD;
                else fish = RAW_SHRIMPS;
                drop(p, fish, tile);
                count++;
            }
            return count == 0 ? "Your ibis finds no fish this time." : "Your ibis rains " + count + " fish around it.";
        }
    }

    /**
     * [[Macaw scroll (Herbcall)]]: "produces a random herb" (primarily low level: guam, harralander, tarromin; the Macaw
     * forager list adds marrentill, avantoe and ranarr). APPROX (weights unpublished): guam 30, marrentill 25, tarromin 20,
     * harralander 15, avantoe 5, ranarr 5 of 100. About one minute between casts, kept between pouches.
     */
    static final class Herbcall implements Native950FamiliarSpecials.Move {
        static final int[][] HERBS = {{GRIMY_GUAM, 30}, {GRIMY_MARRENTILL, 25}, {GRIMY_TARROMIN, 20}, {GRIMY_HARRALANDER, 15}, {GRIMY_AVANTOE, 5}, {GRIMY_RANARR, 5}};
        public String refusal(Player p) { return timers(p).herbcall > 0 ? "Your macaw is still recovering from its last search." : null; }
        public String apply(Player p) {
            int roll = rolls.applyAsInt(100), herb = GRIMY_GUAM;
            for (int[] row : HERBS) { if (roll < row[1]) { herb = row[0]; break; } roll -= row[1]; }
            NPC macaw = Native950Familiars.activeNpc(p);
            WorldTile at = macaw == null ? new WorldTile(p) : new WorldTile(macaw);
            drop(p, herb, at);
            timers(p).herbcall = HERBCALL_TICKS;
            return "Your macaw calls down a " + name(herb).toLowerCase(Locale.ROOT) + ".";
        }
    }

    /** [[Holy scarab scroll (Bone Conjure)]]: "conjures up a random bone-related item in the backpack. If the backpack is full, the item is automatically dropped." */
    static final class BoneConjure implements Native950FamiliarSpecials.Move {
        public String refusal(Player p) { return null; }
        public String apply(Player p) {
            int item = roll();
            giveOrDrop(p, item, 1);
            return "Your holy scarab conjures " + name(item).toLowerCase(Locale.ROOT) + ".";
        }
        static int roll() {
            if (rolls.applyAsInt(MONKEY_SKULL_ONE_IN) == 0) return MONKEY_SKULL;
            // Rarities are x/33,611; the listed numerators sum to 33,603, the other 8/33,611 fall to plain bones.
            int r = rolls.applyAsInt(BONE_CONJURE_DENOMINATOR);
            for (int[] row : BONE_CONJURE) { if (r < row[1]) return row[0]; r -= row[1]; }
            return BONE_CONJURE[0][0];
        }
    }

    /**
     * [[Bloated Leech scroll (Blood Drain)]]: "restores reduced stats by 5% and cures poison, but damages the player for
     * 100 life points". APPROX (rounding unstated): each drained stat other than Constitution, Prayer and Summoning rises
     * by ceil(5% of its base level), never above the base; the 100 life points never kill.
     */
    static final class BloodDrain implements Native950FamiliarSpecials.Move {
        static final int DAMAGE_LP = 100;
        public String refusal(Player p) { return null; }
        public String apply(Player p) {
            for (int skill = 0; skill < Skills.SKILL_NAME.length; skill++) {
                if (skill == Skills.HITPOINTS || skill == Skills.PRAYER || skill == Skills.SUMMONING) continue;
                int base = base(p, skill), now = level(p, skill);
                if (now < base) p.getSkills().set(skill, Math.min(base, now + (base * 5 + 99) / 100));
            }
            if (p.getPoison() != null) p.getPoison().reset();
            p.setHitpoints(Math.max(1, p.getHitpoints() - DAMAGE_LP / 10));
            p.refreshHitPoints();
            return "Your bloated leech drains some of your blood, restoring your stats and curing poison.";
        }
    }

    /**
     * [[Elemental Titan scroll (Titan's Constitution)]]: "grants a 4 + 10% Defence level temporarily boost and heals 6% of
     * the player's life points. It can also temporarily overheal a player by as much life points."
     */
    static final class TitansConstitution implements Native950FamiliarSpecials.Move {
        public String refusal(Player p) { return null; }
        public String apply(Player p) {
            raise(p, Skills.DEFENCE, 4 + base(p, Skills.DEFENCE) * 10 / 100);
            int six = p.getMaxHitpoints() * 6 / 100;
            p.heal(six, six);
            return "Your titan bolsters your constitution.";
        }
    }

    /**
     * [[Void scroll (Call to Arms)]]: "teleports players to the Void Knight Outpost" (Summoning familiars: "Pest Control
     * landers"). APPROX (arrival tile unpublished): the outpost jetty tile the minigame teleports use, (2652, 2655, 0).
     */
    static final class CallToArms implements Native950FamiliarSpecials.Move {
        static final WorldTile OUTPOST = new WorldTile(2652, 2655, 0);
        public String refusal(Player p) { return Native950MagicTeleports.refusal(p); }
        public String apply(Player p) {
            return Native950DndTeleport.start(p, OUTPOST) ? "Your void familiar calls you to arms." : "Your teleport fizzles out.";
        }
    }

    /**
     * [[Muspah scroll (Siphon Self)]]: "creates divine energy which can be withdrawn from the familiar ... Elder energy
     * will always be given (1-10); the highest level of divine energy available to the player's Divination level will
     * always be given (5-25); the next two highest levels may be given (1-10)." APPROX ("Common", rate unpublished):
     * each of the next two is given half the time. The portent/sign rolls belong to Divination and are not built.
     */
    static final class SiphonSelf implements Native950FamiliarSpecials.Move {
        public String refusal(Player p) {
            return Native950FamiliarStorage.used(p) >= Native950FamiliarStorage.capacity(p) && !Native950FamiliarStorage.carries(p, ELDER_ENERGY)
                    ? "Your nightmare muspah has no room for more energy." : null;
        }
        public String apply(Player p) {
            int div = base(p, Skills.DIVINATION), top = -1;
            for (int i = 0; i < ENERGY.length; i++) if (div >= ENERGY_LEVEL[i]) top = i;
            int made = Native950FamiliarStorage.forage(p, ELDER_ENERGY, 1 + rolls.applyAsInt(10));
            if (top >= 0) made += Native950FamiliarStorage.forage(p, ENERGY[top], 5 + rolls.applyAsInt(21));
            for (int i = top - 1; i >= 0 && i >= top - 2; i--)
                if (rolls.applyAsInt(2) == 0) made += Native950FamiliarStorage.forage(p, ENERGY[i], 1 + rolls.applyAsInt(10));
            return "Your nightmare muspah siphons divine energy into itself.";
        }
    }

    /**
     * [[Pack Mammoth scroll (Mammoth Feast)]]: "consumes a piece of food from the pack mammoth's inventory and heals the
     * player with it ... 'The Pack mammoth eats the food and sends you the health it gains as a result.'"
     */
    static final class MammothFeast implements Native950FamiliarSpecials.Move {
        public String refusal(Player p) {
            if (food(p) < 0) return "Your pack mammoth is not carrying any food.";
            return p.getHitpoints() >= p.getMaxHitpoints() ? "You are already at full life points." : null;
        }
        public String apply(Player p) {
            int id = food(p);
            Native950CookingFood.Row row = Native950CookingFood.row(id);
            if (row == null || !Native950FamiliarStorage.takeOne(p, id)) return "Your pack mammoth is not carrying any food.";
            p.heal(Native950CookingFood.heal(row, p), Native950CookingFood.extra(row, p));
            return "The Pack mammoth eats the food and sends you the health it gains as a result.";
        }
        static int food(Player p) {
            for (Item item : Native950FamiliarStorage.contents(p)) if (Native950CookingFood.row(item.getId()) != null) return item.getId();
            return -1;
        }
    }

    /** A move that works on one backpack item: used on an item it targets that slot, used on the familiar it picks the first eligible one. */
    abstract static class Targeted implements Native950FamiliarSpecials.Move {
        abstract boolean eligible(Player p, Item item);
        abstract String none();
        abstract String apply(Player p, int slot, Item item);
        int first(Player p) {
            for (int slot = 0; slot < 28; slot++) { Item item = p.getInventory().getItem(slot); if (item != null && eligible(p, item)) return slot; }
            return -1;
        }
        public String refusal(Player p) { return first(p) < 0 ? none() : null; }
        public String refusal(Player p, int slot) {
            Item item = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
            return item == null || !eligible(p, item) ? none() : null;
        }
        public String apply(Player p) { int slot = first(p); return slot < 0 ? none() : apply(p, slot, p.getInventory().getItem(slot)); }
    }

    /**
     * [[Bunyip scroll (Swallow Whole)]]: "allows players to eat a raw fish without having to cook it, gaining the correct
     * number of life points corresponding to the fish eaten, if they have the Cooking level to cook the fish ... Players do
     * not get Cooking experience for using the scroll. The Cooking level cannot be assisted."
     */
    static final class SwallowWhole extends Targeted {
        boolean eligible(Player p, Item item) {
            if (!Native950Familiars.ordinary(item)) return false;
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(item.getId());
            if (d == null || d.name == null || !d.name.startsWith("Raw ") || d.isNoted()) return false;
            for (Native950CookingTable.Row row : Native950CookingTable.forRaw(item.getId()))
                if (Native950CookingFood.row(row.product) != null && base(p, Skills.COOKING) >= row.level) return true;
            return false;
        }
        String none() { return "You need a raw fish you could cook to use Swallow Whole."; }
        String apply(Player p, int slot, Item item) {
            Native950CookingFood.Row food = null;
            for (Native950CookingTable.Row row : Native950CookingTable.forRaw(item.getId()))
                if (Native950CookingFood.row(row.product) != null && base(p, Skills.COOKING) >= row.level) { food = Native950CookingFood.row(row.product); break; }
            if (food == null || !Native950Skilling.exchangeSlot(p, slot, item.getId(), 1, new Item[0])) return none();
            p.heal(Native950CookingFood.heal(food, p), Native950CookingFood.extra(food, p));
            return "Your bunyip helps you swallow the " + name(item.getId()).toLowerCase(Locale.ROOT) + " whole.";
        }
    }

    /** [[Spirit Cobra scroll (Ophidian Incubation)]]: "transforms a single egg from the player's backpack into a corresponding variety of cockatrice egg". */
    static final class OphidianIncubation extends Targeted {
        static int variant(int egg) { for (int[] row : INCUBATION) if (row[0] == egg) return row[1]; return -1; }
        boolean eligible(Player p, Item item) { return Native950Familiars.ordinary(item) && variant(item.getId()) > 0; }
        String none() { return "You need an egg for your spirit cobra to incubate."; }
        String apply(Player p, int slot, Item item) {
            int made = variant(item.getId());
            if (!Native950Skilling.exchangeSlot(p, slot, item.getId(), 1, new Item[] {new Item(made, 1)})) return "Your spirit cobra cannot incubate that egg right now.";
            return "Your spirit cobra incubates the egg into a " + name(made).toLowerCase(Locale.ROOT) + ".";
        }
    }

    /**
     * [[Pack Yak scroll (Winter Storage)]]: "when used on an item in the player's backpack, instantly banks it ... When
     * using the scroll on noted or stackable items only one item will be banked per scroll ... cannot be used to bank the
     * Pack Yak scrolls (Winter Storage)."
     */
    static final class WinterStorage extends Targeted {
        static final int SCROLL = 12435;
        boolean eligible(Player p, Item item) {
            if (item == null || item.getId() == SCROLL || item.getAmount() < 1 || !Native950Familiars.ordinary(item) || p.getBank() == null) return false;
            ItemDefinitions d = Native950CacheItems.definition(item.getId());
            return d != null && Native950Banking.bankable(d);
        }
        String none() { return "Use the scroll on the backpack item you want your pack yak to bank."; }
        public String refusal(Player p) { return none(); } // Winter Storage always needs an explicit item
        public String refusal(Player p, int slot) {
            String base = super.refusal(p, slot);
            if (base != null) return base;
            Item item = p.getInventory().getItem(slot);
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(item.getId());
            int banked = d.isNoted() && d.getCertId() != -1 ? d.getCertId() : item.getId();
            return p.getBank().getItem(banked) == null && !p.getBank().hasBankSpace() ? "Your bank has no room for that." : null;
        }
        String apply(Player p, int slot, Item item) {
            int id = item.getId();
            if (!Native950Skilling.exchangeSlot(p, slot, id, 1, new Item[0])) return "Your pack yak cannot bank that right now.";
            p.getBank().addItem(new Item(id, 1), true);
            return "Your pack yak sends the " + name(id).toLowerCase(Locale.ROOT) + " to your bank.";
        }
    }
}
