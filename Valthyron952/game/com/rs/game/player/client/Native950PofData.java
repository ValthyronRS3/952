package com.rs.game.player.client;

import com.rs.game.item.Item;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Player-owned farm (Manor Farm) rule tables, transcribed from the RS3 wiki and bound to 950 cache ids.
 *
 * <ul>
 * <li>Species rows: [[Player-owned farm]] Animals table (Farming level, pen size), Template:Growth stages (Manor Farm)
 *     (minutes per stage), Template:Gathered produce (Manor Farm) (XP per stage, produce), Template:Bean selling price
 *     (Manor Farm) (adolescent base value; egg 10%, child 20%, adult 85%, elder 70%, Baby Shakes 10%),
 *     Template:Manor Farm breeding success table (breeding rate and success chance), Template:Manor Farm feeding table
 *     (foods) and Template:Manure produced table (muck).</li>
 * <li>Breed rows: the unchecked and checked item ids of every breed ([[Player-owned farm]] Animals table, names checked
 *     against dumps/items.txt; the checked items carry cache params 7469 species, 7451 pen size, 7477 level, 7476 gender
 *     that {@link #verify} cross-checks), and the display codes the pen slot multi-NPCs 25760-25789 (varbits
 *     41709-41738) and the egg locs 112146-112179 map to each form.</li>
 * <li>Traits: Template:Player-owned farm traits (78 rows, resources/native950/pof/pof-traits-950.tsv).</li>
 * <li>Foods: Calculator:Farming/Player-owned farm food costs full list (resources/native950/pof/pof-foods-950.tsv).</li>
 * </ul>
 */
public final class Native950PofData {
    private Native950PofData() { }

    public static final int EGG = 0, CHILD = 1, ADOLESCENT = 2, ADULT = 3, ELDER = 4;
    /** Names per gender: the client's name enums (species dbrow col 42) hold 32 (male zygomite 30 is Trevor). */
    public static final int NAMES = 32, TREVOR_NAME = 30;
    public static final String[] STAGE_NAMES = {"egg", "child", "adolescent", "adult", "elder"};
    /** Selling value of each stage as a percentage of the adolescent base (Template:Bean selling price (Manor Farm)). */
    public static final int[] STAGE_BEAN_PERCENT = {10, 20, 100, 85, 70};
    public static final int SMALL = 1, MEDIUM = 2, LARGE = 3;

    public enum Food {
        SEEDS("Seedy mush", 43941), VEG("Veggie mush", 43929), FRUIT("Fruity mush", 43933), FLOWERS("Flowery mush", 43931),
        MUSHROOMS("Mushy mush", 43935), MEAT("Meaty mush", 43937), FISH("Fishy mush", 43939), INSECTS("Buggy mush", 48919),
        VARIETY("Variety mush", 43943);
        public final String mush; public final int mushItem;
        Food(String mush, int mushItem) { this.mush = mush; this.mushItem = mushItem; }
        /** The stackable form the cache names through param 2655 on every mush item. */
        public int stackedMush() { return mushItem + 1; }
    }

    /** Manure scenery kinds ([[Manure (scenery)]]): Farming level, XP per Muck out action, bucket product. */
    public enum Muck {
        NONE(0, 0, -1), MAMMAL(17, 20, -1), BIRD(28, 20, -1), MANURE(35, 50, 43963), GREEN(35, 120, 43964), DRAGON(92, 500, 43965);
        public final int level; public final double xp; public final int bucketProduct;
        Muck(int level, double xp, int bucketProduct) { this.level = level; this.xp = xp; this.bucketProduct = bucketProduct; }
    }

    public static final class Species {
        public final int id; public final String name, plural; public final int level, size;
        /** {@link #MANOR} or {@link #ROOT} (the Anachronia Dinosaur Farm). */
        public int farm;
        /** Seconds egg->child (0 = no egg), child->adolescent, adolescent->adult, adult->elder. The wiki's growth table rounds
         *  to whole minutes (chickens 25/38/76/113, spiders 151/227/454/680, yaks 806/1412/1814) but states the exact totals
         *  (250, 1512, 4032 minutes) and every species keeps the 1 : 1.5 : 3 : 4.5 or 1 : 1.75 : 2.25 stage ratio, so the
         *  exact stage lengths are stored. */
        public final int[] seconds;
        /** Farming XP gained on reaching child, adolescent, adult, elder. */
        public final double[] xp;
        public final int beans, breedMinutes, breedChance, twinsPercent, mucksEvery;
        public final Set<Food> foods;
        Species(int id, String name, String plural, int level, int size, int[] seconds, double[] xp, int beans, int breedMinutes,
                int breedChance, int twinsPercent, int mucksEvery, Food... foods) {
            this.id = id; this.name = name; this.plural = plural; this.level = level; this.size = size; this.seconds = seconds; this.xp = xp;
            this.beans = beans; this.breedMinutes = breedMinutes; this.breedChance = breedChance; this.twinsPercent = twinsPercent;
            this.mucksEvery = mucksEvery; this.foods = foods.length == 0 ? EnumSet.noneOf(Food.class) : EnumSet.of(foods[0], foods);
        }
        public boolean hasEgg() { return seconds[0] > 0; }
        public int firstStage() { return hasEgg() ? EGG : CHILD; }
        /** Minutes the animal spends in {@code stage} before growing (0 for elder). */
        public long stageMillis(int stage) { return stage >= ELDER ? 0 : seconds[stage] * 1000L; }
        public boolean eats(Food food) { return food != null && (food == Food.VARIETY ? id == CHINCHOMPA : foods.contains(food)); }
    }

    // Species ids are the cache's own (checked-animal param 7469; also the buyer varbit value 1-9).
    public static final int CHICKEN = 1, RABBIT = 2, CHINCHOMPA = 3, SHEEP = 4, SPIDER = 5, ZYGOMITE = 6, COW = 7, YAK = 8, DRAGON = 9;
    private static final Food[] ALL_FOODS = {Food.SEEDS, Food.VEG, Food.FRUIT, Food.FLOWERS, Food.MUSHROOMS, Food.MEAT, Food.FISH, Food.INSECTS};
    // Anachronia Dinosaur Farm species, again the cache's param 7469 ids (buyer varbits 45486-45488 use the same values).
    public static final int FROG = 11, JADINKO = 12, VARANUSAUR = 13, BRUTISH = 14, ARCANE = 15, SCIMITOPS = 16, BAGRADA = 17, SPICATI = 18,
            ASCIATOPS = 19, CORBICULA = 20, OCULI = 21, MALLETOPS = 22, PAVOSAURUS = 23, SALAMANDER = 24;
    public static final Species[] SPECIES = new Species[25];
    static {
        SPECIES[CHICKEN] = new Species(CHICKEN, "chicken", "chickens", 28, SMALL, new int[]{1500, 2250, 4500, 6750}, new double[]{125, 187.5, 375, 562.5},
                40, 50, 45, 10, 10, Food.SEEDS, Food.VEG, Food.FRUIT);
        SPECIES[RABBIT] = new Species(RABBIT, "rabbit", "rabbits", 17, SMALL, new int[]{0, 720, 1260, 1620}, new double[]{0, 50, 87.5, 112.5},
                25, 5, 40, 30, 5, Food.SEEDS, Food.VEG, Food.FRUIT, Food.FLOWERS);
        SPECIES[CHINCHOMPA] = new Species(CHINCHOMPA, "chinchompa", "chinchompas", 54, SMALL, new int[]{0, 30240, 52920, 68040}, new double[]{0, 3000, 5250, 6750},
                250, 150, 60, 10, 10, ALL_FOODS);
        SPECIES[SHEEP] = new Species(SHEEP, "sheep", "sheep", 35, MEDIUM, new int[]{0, 1440, 2520, 3240}, new double[]{0, 125, 218.75, 281.25},
                80, 100, 45, 0, 10, Food.VEG, Food.FRUIT, Food.FLOWERS);
        SPECIES[SPIDER] = new Species(SPIDER, "spider", "spiders", 64, MEDIUM, new int[]{9072, 13608, 27216, 40824}, new double[]{1000, 1500, 3000, 4500},
                250, 180, 50, 0, 0, Food.SEEDS, Food.MEAT);
        SPECIES[ZYGOMITE] = new Species(ZYGOMITE, "zygomite", "zygomites", 81, MEDIUM, new int[]{0, 60480, 105840, 136080}, new double[]{0, 8000, 14000, 18000},
                850, 500, 70, 3, 0, Food.MUSHROOMS);
        SPECIES[COW] = new Species(COW, "cow", "cows", 49, LARGE, new int[]{0, 4320, 7560, 9720}, new double[]{0, 500, 875, 1125},
                170, 300, 70, 0, 10, Food.VEG, Food.FRUIT, Food.FLOWERS);
        SPECIES[YAK] = new Species(YAK, "yak", "yaks", 71, LARGE, new int[]{0, 48384, 84672, 108864}, new double[]{0, 6500, 11375, 14625},
                750, 400, 60, 0, 10, Food.VEG, Food.FRUIT, Food.FLOWERS);
        SPECIES[DRAGON] = new Species(DRAGON, "dragon", "dragons", 92, LARGE, new int[]{60480, 90720, 181440, 272160}, new double[]{10000, 15000, 30000, 45000},
                2000, 1000, 80, 1, 10, Food.MEAT, Food.FISH);
    }


    /** Anachronia rows: Template:Growth stages / Gathered produce / Bean selling price / feeding table / breeding success
     *  table (Anachronia Dinosaur Farm). Fractional-minute stage lengths (e.g. 1,050.6) are stored exactly in seconds. */
    private static void root(int id, String name, String plural, int level, int size, int[] seconds, double[] xp, int beans, int breedMinutes, int chance, Food... foods) {
        Species s = new Species(id, name, plural, level, size, seconds, xp, beans, breedMinutes, chance, 0, 0, foods);
        s.farm = ROOT; SPECIES[id] = s;
    }
    static {
        root(FROG, "frog", "frogs", 42, SMALL, new int[]{4320, 6480, 12960, 19440}, new double[]{500, 750, 1500, 2250}, 108, 200, 60, Food.INSECTS);
        root(SALAMANDER, "salamander", "salamanders", 102, SMALL, new int[]{28800, 43200, 86400, 129600}, new double[]{3000, 4500, 9000, 13500}, 360, 600, 60,
                Food.SEEDS, Food.FLOWERS, Food.INSECTS);
        root(JADINKO, "jadinko", "jadinkos", 76, MEDIUM, new int[]{24480, 36720, 73440, 110160}, new double[]{3000, 4500, 9000, 13500}, 648, 700, 70, Food.SEEDS);
        root(VARANUSAUR, "varanusaur", "varanusaurs", 97, MEDIUM, new int[]{39600, 59400, 118800, 178200}, new double[]{5500, 8250, 16500, 24750}, 1260, 800, 70, Food.MEAT);
        root(ARCANE, "arcane apoterrasaur", "arcane apoterrasaurs", 98, LARGE, new int[]{63036, 94554, 189108, 283662}, new double[]{10500, 15750, 31500, 47250}, 1935, 1100, 80, Food.MEAT);
        root(BRUTISH, "brutish dinosaur", "brutish dinosaurs", 100, LARGE, new int[]{64800, 97200, 194400, 291600}, new double[]{11000, 16500, 33000, 49500}, 2070, 1100, 80, Food.MEAT);
        root(SCIMITOPS, "scimitops", "scimitops", 104, LARGE, new int[]{68400, 102600, 205200, 307800}, new double[]{12500, 18000, 35500, 54000}, 2115, 1100, 80, Food.MEAT);
        root(BAGRADA, "bagrada rex", "bagrada rexes", 106, LARGE, new int[]{70236, 105354, 210708, 316062}, new double[]{12500, 18750, 37500, 56250}, 2214, 1200, 80, Food.MEAT);
        root(SPICATI, "spicati apoterrasaur", "spicati apoterrasaurs", 108, LARGE, new int[]{72000, 108000, 216000, 324000}, new double[]{13000, 19500, 39000, 58500}, 2295, 1200, 80, Food.MEAT);
        root(ASCIATOPS, "asciatops", "asciatops", 110, LARGE, new int[]{77436, 116154, 232308, 348462}, new double[]{14000, 21000, 42000, 63000}, 2520, 1200, 80, Food.MEAT);
        root(CORBICULA, "corbicula rex", "corbicula rexes", 112, LARGE, new int[]{78336, 117504, 235008, 352512}, new double[]{15000, 22500, 45000, 67500}, 2736, 1200, 80, Food.MEAT);
        root(OCULI, "oculi apoterrasaur", "oculi apoterrasaurs", 115, LARGE, new int[]{86400, 129600, 259200, 388800}, new double[]{16100, 24150, 48300, 74250}, 3015, 1300, 80, Food.MEAT);
        root(MALLETOPS, "malletops", "malletops", 117, LARGE, new int[]{90000, 135000, 270000, 405000}, new double[]{17500, 26250, 52500, 78750}, 3276, 1300, 80, Food.MEAT);
        root(PAVOSAURUS, "pavosaurus rex", "pavosaurus rexes", 118, LARGE, new int[]{95436, 143154, 286308, 429462}, new double[]{19000, 28500, 57000, 85500}, 3600, 1400, 80, Food.MEAT);
    }

    public static Species species(int id) { return id >= 1 && id < SPECIES.length ? SPECIES[id] : null; }

    /** One breed: an unchecked->checked item pair and the display codes its pen slot shows. */
    public static final class Breed {
        public final int index, species; public final String name; public final int[] unchecked; public final int checked;
        /** -1 random at checking; 0 male; 1 female (hens, ewes, cows are female items, roosters/rams/bulls male). */
        public final int gender;
        /** True when the breed itself is the shiny form (Araxyte spider, royal dragon). */
        public final boolean shinyBreed;
        public final int eggCode, childCode, adultCode, shinyCode;
        final Item[] produce;
        Breed(int index, int species, String name, int[] unchecked, int checked, int gender, boolean shinyBreed,
              int eggCode, int childCode, int adultCode, int shinyCode, Item... produce) {
            this.index = index; this.species = species; this.name = name; this.unchecked = unchecked; this.checked = checked; this.gender = gender;
            this.shinyBreed = shinyBreed; this.eggCode = eggCode; this.childCode = childCode; this.adultCode = adultCode; this.shinyCode = shinyCode;
            this.produce = produce;
        }
        public Species def() { return SPECIES[species]; }
        public Item[] produce() { Item[] out = new Item[produce.length]; for (int i = 0; i < produce.length; i++) out[i] = new Item(produce[i].getId(), produce[i].getAmount()); return out; }
        /** Display code for the pen slot varbit (0 = nothing shown). */
        public int code(int stage, boolean shiny) {
            if (stage == EGG) return eggCode;
            if (stage == CHILD) return childCode;
            return shiny && shinyCode > 0 ? shinyCode : adultCode;
        }
    }

    private static Item i(int id, int amount) { return new Item(id, amount); }
    static final int FEATHER = 314, EGG_ITEM = 1944, SWAMP_TAR = 1939, RESIDUE = 43973, RABBIT_TEETH = 43985, RABBIT_FOOT = 10134,
            WOOL = 1737, BLACK_WOOL = 15415, SUMMERDOWN_WOOL = 43975, SPRINGSHEARED_WOOL = 43977, WINTERWOLD_WOOL = 43979, FALLFACED_WOOL = 43981,
            SPIDER_SILK = 25547, SPIDER_FANGS = 43987, SPIDER_VENOM = 43997, ZYGOMITE_FRUIT = 43983, MORT_MYRE = 2970, MYCELIAL_WEBBING = 43995,
            MORCHELLA_SPORE = 21620, COWHIDE = 1739, BULL_HORNS = 43993, MILK = 1927, CHOCOLATEY_MILK = 1977, STRAWBERRY_MILK = 44034,
            VANILLA_MILK = 44036, YAK_HIDE = 10818, HAIR = 10814, YAK_MILK = 43989, YAK_TUFT = 43991, SEALED_CLUE_HARD = 42008,
            ROYAL_HIDE = 24372, DRACONIC_VISAGE = 11286, COINS = 995;

    public static final List<Breed> BREEDS;
    static {
        List<Breed> b = new ArrayList<>();
        // Rabbits: child "Bunny" (21); shiny = Jackalope (25). Common brown rabbits give no produce.
        b.add(new Breed(0, RABBIT, "Common brown rabbit", new int[]{43589}, 43595, -1, false, 0, 21, 24, 25));
        b.add(new Breed(1, RABBIT, "Common brown rabbit (tutorial)", new int[]{43958, 43959}, 43960, -1, false, 0, 21, 24, 25));
        b.add(new Breed(2, RABBIT, "Piscatorian cottontail rabbit", new int[]{43591}, 43596, -1, false, 0, 21, 22, 25, i(RABBIT_TEETH, 2)));
        b.add(new Breed(3, RABBIT, "Rellekkan cream rabbit", new int[]{43593}, 43597, -1, false, 0, 21, 23, 25, i(RABBIT_TEETH, 2)));
        // Chickens: egg locs 1/8/9/10, chick 2, lizard chicken (shiny) 11.
        b.add(new Breed(4, CHICKEN, "Common white hen", new int[]{43574}, 43582, 1, false, 1, 2, 3, 11, i(FEATHER, 10), i(EGG_ITEM, 1)));
        b.add(new Breed(5, CHICKEN, "Varrockian red hen", new int[]{43576}, 43583, 1, false, 8, 2, 4, 11, i(FEATHER, 10), i(EGG_ITEM, 1)));
        b.add(new Breed(6, CHICKEN, "Bandosian bantam hen", new int[]{43578}, 43584, 1, false, 9, 2, 5, 11, i(FEATHER, 10), i(EGG_ITEM, 1)));
        b.add(new Breed(7, CHICKEN, "Oomlie hen", new int[]{43580}, 43585, 1, false, 10, 2, 6, 11, i(FEATHER, 10), i(EGG_ITEM, 1)));
        b.add(new Breed(8, CHICKEN, "Rooster", new int[]{43586}, 43588, 0, false, 1, 2, 7, 11, i(FEATHER, 10)));
        // Chinchompas: baby 41, golden (shiny) 49.
        b.add(new Breed(9, CHINCHOMPA, "Grey chinchompa", new int[]{43598}, 43612, -1, false, 0, 41, 42, 49, i(10033, 10), i(RESIDUE, 2)));
        b.add(new Breed(10, CHINCHOMPA, "Carnivorous chinchompa", new int[]{43600}, 43613, -1, false, 0, 41, 48, 49, i(10034, 10), i(RESIDUE, 2)));
        b.add(new Breed(11, CHINCHOMPA, "Cobalt chinchompa", new int[]{43602}, 43614, -1, false, 0, 41, 43, 49, i(31595, 10), i(RESIDUE, 2)));
        b.add(new Breed(12, CHINCHOMPA, "Viridian chinchompa", new int[]{43604}, 43615, -1, false, 0, 41, 44, 49, i(31596, 10), i(RESIDUE, 2)));
        b.add(new Breed(13, CHINCHOMPA, "Azure chinchompa", new int[]{43606}, 43616, -1, false, 0, 41, 45, 49, i(31597, 10), i(RESIDUE, 2)));
        b.add(new Breed(14, CHINCHOMPA, "Crimson chinchompa", new int[]{43608}, 43617, -1, false, 0, 41, 46, 49, i(31598, 10), i(RESIDUE, 2)));
        b.add(new Breed(15, CHINCHOMPA, "Crystal chinchompa", new int[]{43610}, 43618, -1, false, 0, 41, 47, 49, i(40995, 10), i(RESIDUE, 2)));
        b.add(new Breed(16, CHINCHOMPA, "Volatile chinchompa", new int[]{60671}, 60673, -1, false, 0, 41, 226, 49, i(60791, 10), i(RESIDUE, 2)));
        // Sheep: lamb 86 (black lamb 87), golden ewe 100 / golden ram 101.
        b.add(new Breed(17, SHEEP, "White ewe", new int[]{43619}, 43631, 1, false, 0, 86, 88, 100, i(WOOL, 3)));
        b.add(new Breed(18, SHEEP, "Black ewe", new int[]{43621}, 43632, 1, false, 0, 87, 89, 100, i(BLACK_WOOL, 3)));
        b.add(new Breed(19, SHEEP, "Summerdown ewe", new int[]{43629}, 43636, 1, false, 0, 86, 90, 100, i(SUMMERDOWN_WOOL, 3)));
        b.add(new Breed(20, SHEEP, "Springsheared ewe", new int[]{43627}, 43635, 1, false, 0, 86, 91, 100, i(SPRINGSHEARED_WOOL, 3)));
        b.add(new Breed(21, SHEEP, "Winterwold ewe", new int[]{43623}, 43633, 1, false, 0, 86, 92, 100, i(WINTERWOLD_WOOL, 3)));
        b.add(new Breed(22, SHEEP, "Fallfaced ewe", new int[]{43625}, 43634, 1, false, 0, 86, 93, 100, i(FALLFACED_WOOL, 3)));
        b.add(new Breed(23, SHEEP, "White ram", new int[]{43637}, 43649, 0, false, 0, 86, 94, 101, i(WOOL, 3)));
        b.add(new Breed(24, SHEEP, "Black ram", new int[]{43639}, 43650, 0, false, 0, 87, 95, 101, i(BLACK_WOOL, 3)));
        b.add(new Breed(25, SHEEP, "Summerdown ram", new int[]{43647}, 43654, 0, false, 0, 86, 96, 101, i(SUMMERDOWN_WOOL, 3)));
        b.add(new Breed(26, SHEEP, "Springsheared ram", new int[]{43645}, 43653, 0, false, 0, 86, 97, 101, i(SPRINGSHEARED_WOOL, 3)));
        b.add(new Breed(27, SHEEP, "Winterwold ram", new int[]{43641}, 43651, 0, false, 0, 86, 98, 101, i(WINTERWOLD_WOOL, 3)));
        b.add(new Breed(28, SHEEP, "Fallfaced ram", new int[]{43643}, 43652, 0, false, 0, 86, 99, 101, i(FALLFACED_WOOL, 3)));
        // Spiders: spiderling 108; egg locs 106 (spirit), 107 (Araxyte), 115-119; Araxyte is the shiny breed.
        b.add(new Breed(29, SPIDER, "Spirit spider", new int[]{43657}, 43659, -1, false, 106, 108, 109, 0, i(SPIDER_SILK, 3), i(SPIDER_FANGS, 2)));
        b.add(new Breed(30, SPIDER, "Night spider", new int[]{43660}, 43662, -1, false, 115, 108, 110, 0, i(SPIDER_SILK, 3), i(SPIDER_FANGS, 2)));
        b.add(new Breed(31, SPIDER, "Ice spider", new int[]{43663}, 43665, -1, false, 116, 108, 111, 0, i(SPIDER_SILK, 3), i(SPIDER_FANGS, 2), i(SPIDER_VENOM, 2)));
        b.add(new Breed(32, SPIDER, "Fever spider", new int[]{43666}, 43668, -1, false, 117, 108, 112, 0, i(SPIDER_SILK, 3), i(SPIDER_FANGS, 2), i(SPIDER_VENOM, 2)));
        b.add(new Breed(33, SPIDER, "Corpse spider", new int[]{43669}, 43671, -1, false, 118, 108, 113, 0, i(SPIDER_SILK, 3), i(SPIDER_FANGS, 2), i(SPIDER_VENOM, 2)));
        b.add(new Breed(34, SPIDER, "Giant spider", new int[]{43672}, 43674, -1, false, 119, 108, 114, 0, i(SPIDER_SILK, 3), i(SPIDER_FANGS, 2), i(SPIDER_VENOM, 2)));
        b.add(new Breed(35, SPIDER, "Araxyte spider", new int[]{43675}, 43677, -1, true, 107, 108, 120, 0, i(SPIDER_SILK, 3), i(SPIDER_FANGS, 2), i(SPIDER_VENOM, 2)));
        // Zygomites: sporeling 121, magical (shiny) 126.
        b.add(new Breed(36, ZYGOMITE, "Gloomshroom zygomite", new int[]{43678}, 43680, -1, false, 0, 121, 122, 126, i(ZYGOMITE_FRUIT, 2), i(MORT_MYRE, 2)));
        b.add(new Breed(37, ZYGOMITE, "Zanarian zygomite", new int[]{43681}, 43683, -1, false, 0, 121, 123, 126, i(ZYGOMITE_FRUIT, 2), i(MYCELIAL_WEBBING, 2), i(MORCHELLA_SPORE, 3)));
        b.add(new Breed(38, ZYGOMITE, "Arcspore zygomite", new int[]{43684}, 43686, -1, false, 0, 121, 124, 126, i(ZYGOMITE_FRUIT, 2), i(MORT_MYRE, 2), i(MYCELIAL_WEBBING, 3)));
        b.add(new Breed(39, ZYGOMITE, "Daemoncap zygomite", new int[]{43687}, 43689, -1, false, 0, 121, 125, 126, i(ZYGOMITE_FRUIT, 2), i(MORT_MYRE, 2), i(MYCELIAL_WEBBING, 3)));
        // Cows: calf 171, harlequin (shiny) 177.
        b.add(new Breed(40, COW, "Kandarin cow", new int[]{43690}, 43692, 1, false, 0, 171, 172, 177, i(COWHIDE, 1), i(MILK, 1)));
        b.add(new Breed(41, COW, "Strawberry cow", new int[]{43693}, 43695, 1, false, 0, 171, 174, 177, i(COWHIDE, 1), i(STRAWBERRY_MILK, 1)));
        b.add(new Breed(42, COW, "Chocolate cow", new int[]{43696}, 43698, 1, false, 0, 171, 173, 177, i(COWHIDE, 1), i(CHOCOLATEY_MILK, 1)));
        b.add(new Breed(43, COW, "Vanilla cow", new int[]{43699}, 43701, 1, false, 0, 171, 175, 177, i(COWHIDE, 1), i(VANILLA_MILK, 1)));
        b.add(new Breed(44, COW, "Bull", new int[]{43702}, 43704, 0, false, 0, 171, 176, 177, i(COWHIDE, 1), i(BULL_HORNS, 2)));
        // Yaks: calf 191, sacred (shiny) 194. Female Fremennik yaks add 2 yak milk.
        b.add(new Breed(45, YAK, "Fremennik yak", new int[]{43705}, 43707, -1, false, 0, 191, 192, 194, i(YAK_HIDE, 1), i(HAIR, 2)));
        b.add(new Breed(46, YAK, "Spirit yak", new int[]{43708}, 43710, -1, false, 0, 191, 193, 194, i(YAK_HIDE, 1), i(HAIR, 2), i(YAK_TUFT, 2)));
        // Dragons: egg locs 211-215, babies 216-220, adults 221-225; royal is the shiny breed.
        b.add(new Breed(47, DRAGON, "Green dragon", new int[]{43711, 43712}, 43714, -1, false, 211, 216, 221, 0, i(1753, 2)));
        b.add(new Breed(48, DRAGON, "Blue dragon", new int[]{43715, 43716}, 43718, -1, false, 212, 217, 222, 0, i(1751, 2)));
        b.add(new Breed(49, DRAGON, "Red dragon", new int[]{43719, 43720}, 43722, -1, false, 213, 218, 223, 0, i(1749, 2)));
        b.add(new Breed(50, DRAGON, "Black dragon", new int[]{43723, 43724}, 43726, -1, false, 214, 219, 224, 0, i(1747, 2)));
        b.add(new Breed(51, DRAGON, "Royal dragon", new int[]{43727, 43728}, 43730, -1, true, 215, 220, 225, 0, i(ROYAL_HIDE, 2)));
        // ---- Anachronia Dinosaur Farm: every animal hatches from an egg; shiny forms are the lucidum/special display codes.
        int k = 52;
        int[][] frogs = {{48776, 48784, 102}, {48778, 48785, 103}, {48780, 48786, 104}, {48782, 48787, 105}};
        String[] frogNames = {"Common green frog", "Phantasmal poison frog", "Sky-blue poison frog", "Golden poison frog"};
        for (int i = 0; i < 4; i++) b.add(new Breed(k++, FROG, frogNames[i], new int[]{frogs[i][0]}, frogs[i][1], -1, false, 100, 101, frogs[i][2], 106, i(48921, 15)));
        String[] salNames = {"Green salamander", "Orange salamander", "Red salamander", "Black salamander"};
        int[][] sals = {{48884, 48892, 109}, {48886, 48893, 110}, {48888, 48894, 111}, {48890, 48895, 112}};
        for (int i = 0; i < 4; i++) b.add(new Breed(k++, SALAMANDER, salNames[i], new int[]{sals[i][0]}, sals[i][1], -1, false, 107, 108, sals[i][2], 113, i(SWAMP_TAR, 85)));
        // Jadinkos give 15 of their own vine (cannibal: plant teeth).
        String[] jadNames = {"Common jadinko", "Igneous jadinko", "Cannibal jadinko", "Aquatic jadinko", "Amphibious jadinko", "Carrion jadinko",
                "Draconic jadinko", "Shadow jadinko", "Diseased jadinko", "Camouflaged jadinko"};
        int[] jadUnchecked = {48453, 48455, 48457, 48459, 48461, 48463, 48465, 48467, 48469, 48471};
        int[] jadVines = {19971, 19980, 19975, 19976, 19972, 19974, 19973, 19977, 19979, 19978};
        for (int i = 0; i < 10; i++) b.add(new Breed(k++, JADINKO, jadNames[i], new int[]{jadUnchecked[i]}, 48789 + i, -1, false, 1, 2, 3 + i, 13, i(jadVines[i], 15)));
        b.add(new Breed(k++, VARANUSAUR, "Feral dinosaur", new int[]{48475}, 48800, -1, false, 14, 15, 16, 19, i(48922, 60)));
        b.add(new Breed(k++, VARANUSAUR, "Venomous dinosaur", new int[]{48479}, 48801, -1, false, 14, 15, 17, 19, i(48921, 60)));
        b.add(new Breed(k++, VARANUSAUR, "Ripper dinosaur", new int[]{48483}, 48802, -1, false, 14, 15, 18, 19, i(48922, 60)));
        // Large dinosaurs: {species, egg code, standard + two exclusive breeds {unchecked, checked, code}, produce item, amount}.
        Object[][] large = {
                {BRUTISH, 20, "Brutish dinosaur", new int[]{48487, 48808, 22}, "Beach dinosaur", new int[]{48804, 48809, 23}, "Forest dinosaur", new int[]{48806, 48810, 24}, 48923, 40, 27},
                {ARCANE, 28, "Arcane apoterrasaur", new int[]{48489, 48816, 30}, "Arcane apoterrasaur natura", new int[]{48812, 48817, 31}, "Arcane apoterrasaur iratum", new int[]{48814, 48818, 32}, 48925, 40, 35},
                {SCIMITOPS, 36, "Scimitops", new int[]{48491, 48824, 38}, "Scimitops palus", new int[]{48820, 48825, 39}, "Scimitops blavum", new int[]{48822, 48826, 40}, 48923, 50, 43},
                {BAGRADA, 44, "Bagrada rex", new int[]{48493, 48832, 46}, "Bagrada nemus", new int[]{48828, 48833, 47}, "Bagrada purpura", new int[]{48830, 48834, 48}, 48926, 50, 51},
                {SPICATI, 52, "Spicati apoterrasaur", new int[]{48495, 48840, 54}, "Spicati apoterrasaur tilia", new int[]{48836, 48841, 55}, "Spicati apoterrasaur purpura", new int[]{48838, 48842, 57}, 48925, 50, 59},
                {ASCIATOPS, 60, "Asciatops", new int[]{48497, 48848, 62}, "Asciatops acta", new int[]{48844, 48849, 63}, "Asciatops aurum", new int[]{48846, 48850, 64}, 48923, 65, 67},
                {CORBICULA, 68, "Corbicula rex", new int[]{48499, 48856, 70}, "Corbicula gelum", new int[]{48852, 48857, 71}, "Corbicula malum", new int[]{48854, 48858, 72}, 48926, 65, 75},
                {OCULI, 76, "Oculi apoterrasaur", new int[]{48501, 48864, 78}, "Oculi apoterrasaur oceanum", new int[]{48860, 48865, 79}, "Oculi apoterrasaur glacies", new int[]{48862, 48866, 80}, 48925, 65, 83},
                {MALLETOPS, 84, "Malletops", new int[]{48503, 48872, 86}, "Malletops palus", new int[]{48868, 48873, 87}, "Malletops purpura", new int[]{48870, 48874, 88}, 48923, 85, 91},
                {PAVOSAURUS, 92, "Pavosaurus rex", new int[]{48505, 48880, 94}, "Pavosaurus nemus", new int[]{48876, 48881, 95}, "Pavosaurus desertum", new int[]{48878, 48882, 96}, 48926, 85, 99}};
        for (Object[] row : large) {
            int species = (Integer) row[0], egg = (Integer) row[1], produce = (Integer) row[8], amount = (Integer) row[9], shiny = (Integer) row[10];
            for (int v = 0; v < 3; v++) {
                int[] ids = (int[]) row[3 + 2 * v];
                b.add(new Breed(k++, species, (String) row[2 + 2 * v], new int[]{ids[0]}, ids[1], -1, false, egg, egg + 1, ids[2], shiny, i(produce, amount)));
            }
        }
        BREEDS = Collections.unmodifiableList(b);
        for (int n = 0; n < BREEDS.size(); n++) if (BREEDS.get(n).index != n) throw new IllegalStateException("Breed table order");
    }

    /** Chicken egg (unchecked) from the Farmers' Market: 50/50 hen or rooster when checked. */
    public static final int CHICKEN_EGG_UNCHECKED = 44032;
    public static final int BREED_WHITE_HEN = 4, BREED_ROOSTER = 8, BREED_COMMON_RABBIT = 0, BREED_TUTORIAL_RABBIT = 1;

    private static final Map<Integer, Breed> BY_CHECKED = new HashMap<>(), BY_UNCHECKED = new HashMap<>();
    static {
        for (Breed br : BREEDS) {
            BY_CHECKED.put(br.checked, br);
            for (int u : br.unchecked) BY_UNCHECKED.put(u, br);
        }
        BY_UNCHECKED.put(CHICKEN_EGG_UNCHECKED, BREEDS.get(BREED_WHITE_HEN));
    }
    public static Breed breed(int index) { return index >= 0 && index < BREEDS.size() ? BREEDS.get(index) : null; }
    public static Breed byChecked(int itemId) { return BY_CHECKED.get(itemId); }
    public static Breed byUnchecked(int itemId) { return BY_UNCHECKED.get(itemId); }
    public static boolean isUnchecked(int itemId) { return BY_UNCHECKED.containsKey(itemId); }
    public static boolean isChecked(int itemId) { return BY_CHECKED.containsKey(itemId); }
    /** Noted unchecked animals (the cache pairs each with a certificate) count for selling and Baby Shakes. */
    public static Breed byNotedUnchecked(int itemId) {
        try {
            com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(itemId);
            if (d != null && d.isNoted()) return BY_UNCHECKED.get(d.getCertId());
        } catch (RuntimeException none) { }
        return null;
    }

    /** Breeds of a species, optionally only one gender, excluding the tutorial and shiny-breed rows. */
    public static List<Breed> breeds(int species, int gender) {
        List<Breed> out = new ArrayList<>();
        for (Breed br : BREEDS)
            if (br.species == species && br.index != BREED_TUTORIAL_RABBIT && !br.shinyBreed && (gender < 0 || br.gender < 0 || br.gender == gender)) out.add(br);
        return out;
    }

    // ------------------------------------------------------------------ traits

    public static final class Trait {
        public final int id; public final String name, species, description, effect; public final boolean[] slots = new boolean[3];
        Trait(int id, String name, String species, String slots, String description, String effect) {
            this.id = id; this.name = name; this.species = species; this.description = description; this.effect = effect;
            for (int s = 0; s < 3; s++) this.slots[s] = slots.charAt(s) == '1';
        }
        public boolean allows(int speciesId, int slot) {
            if (slot < 0 || slot > 2 || !slots[slot]) return false;
            String s = species.toLowerCase();
            if (s.equals("all") || s.startsWith("all root")) return true;
            Species sp = species(speciesId);
            return sp != null && (s.startsWith(sp.name) || s.startsWith(sp.plural));
        }
    }
    public static final List<Trait> TRAITS = loadTraits();
    private static final Map<String, Integer> TRAIT_IDS = new HashMap<>();
    static { for (Trait t : TRAITS) TRAIT_IDS.put(t.name, t.id); }
    public static Trait trait(int id) { return id >= 1 && id <= TRAITS.size() ? TRAITS.get(id - 1) : null; }
    public static int traitId(String name) { Integer id = TRAIT_IDS.get(name); if (id == null) throw new IllegalStateException("Unknown trait " + name); return id; }

    private static List<Trait> loadTraits() {
        List<Trait> out = new ArrayList<>();
        for (String[] row : rows("/native950/pof/pof-traits-950.tsv", 5))
            out.add(new Trait(out.size() + 1, row[0], row[1], row[2], row[3], row[4]));
        if (out.size() != 78) throw new IllegalStateException("Expected the wiki's 78 farm traits, got " + out.size());
        return Collections.unmodifiableList(out);
    }

    // Named traits the rules use (resolved by name so the saved ids stay the wiki row order).
    public static final int STUDLY = traitId("Studly"), VIRILE = traitId("Virile"), STRESSED = traitId("Stressed"),
            SPARKLING = traitId("Sparkling"), GLISTENING = traitId("Glistening"), RADIANT = traitId("Radiant"),
            LUCKY = traitId("Lucky"), UNLUCKY = traitId("Unlucky for Some"), FORTUNATE = traitId("Fortunate"), SURLY = traitId("Surly"),
            NICE_BUT_DIM = traitId("Nice but Dim"), LIMITED = traitId("Limited Efficiency"), GIVER = traitId("Giver"), TAKER = traitId("Taker"),
            EXALTED = traitId("Exalted"), PRODUCER = traitId("Producer"), STINGY = traitId("Stingy"), GOLDEN_GIFT = traitId("Golden Gift"),
            CHARMED = traitId("Charmed"), IMMUNE = traitId("Immune"), ROBUST = traitId("Robust"), JOYFUL = traitId("Joyful"), JOVIAL = traitId("Jovial"),
            SULLEN = traitId("Sullen"), SICKLY = traitId("Sickly"), OLD_AT_HEART = traitId("Old at Heart"), YOUNG_AT_HEART = traitId("Young at Heart"),
            REGULAR = traitId("Regular"), CONSTIPATED = traitId("Constipated"), GENETIC_MUTATION = traitId("Genetic Mutation"),
            GENETIC_INSTABILITY = traitId("Genetic Instability"), GENETIC_INFERIORITY = traitId("Genetic Inferiority"),
            GOOD_BREEDING = traitId("Good Breeding"), STRONG_GENES = traitId("Strong Genes"), RAVENSWORN = traitId("Ravensworn"),
            FROST_BREATH = traitId("Frost Breath"), POISONOUS_BREATH = traitId("Poisonous Breath"), SHOCK_BREATH = traitId("Shock Breath"),
            CHOCOLATEY = traitId("Chocolatey Goodness"), STRAWBERRY = traitId("Strawberry Scented"), VANILLA = traitId("Touch of Vanilla"),
            FREAK = traitId("Freak of Nature"), NUCLEAR = traitId("Nuclear"), UNSTABLE = traitId("Unstable");

    /** Pairs the wiki names in "Conflicts with" clauses, both directions. */
    private static final String[][] CONFLICTS = {
            {"Big Boned", "Fussy Eater"}, {"Butterface", "Curvy"}, {"Butterface", "Lithe"}, {"Curvy", "Lithe"}, {"Charmed", "Sullen"},
            {"Charmed", "Sickly"}, {"Constipated", "Regular"}, {"Evil", "Good"}, {"Fortunate", "Surly"}, {"Lucky", "Surly"},
            {"Giver", "Taker"}, {"Good Breeding", "Strong Genes"}, {"Handsome", "Plain"}, {"Handsome", "Nightmare"}, {"Handsome", "Smelly"},
            {"Hyperactive", "Slowpoke"}, {"Immune", "Sickly"}, {"Robust", "Sickly"}, {"Jovial", "Sullen"}, {"Joyful", "Sullen"},
            {"Nice but Dim", "Limited Efficiency"}, {"Nice but Dim", "Unlucky for Some"}, {"Unlucky for Some", "Limited Efficiency"},
            {"Old at Heart", "Young at Heart"}, {"Producer", "Stingy"}, {"Stressed", "Studly"}, {"Stressed", "Virile"}};
    public static boolean conflicts(int a, int b) {
        if (a == b) return true;
        Trait x = trait(a), y = trait(b);
        if (x == null || y == null) return false;
        for (String[] pair : CONFLICTS)
            if (pair[0].equals(x.name) && pair[1].equals(y.name) || pair[1].equals(x.name) && pair[0].equals(y.name)) return true;
        return false;
    }

    // ------------------------------------------------------------------ foods

    private static final Map<Integer, Food> FOODS = loadFoods();
    private static Map<Integer, Food> loadFoods() {
        Map<Integer, Food> out = new LinkedHashMap<>();
        for (String[] row : rows("/native950/pof/pof-foods-950.tsv", 3)) out.put(Integer.parseInt(row[1]), Food.valueOf(row[0]));
        for (Food f : Food.values()) { out.put(f.mushItem, f); out.put(f.stackedMush(), f); }
        return Collections.unmodifiableMap(out);
    }
    /** The food category of an item, unnoting a certificate first (troughs take noted food). */
    public static Food food(int itemId) {
        Food f = FOODS.get(itemId);
        if (f != null) return f;
        try {
            com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(itemId);
            if (d != null && d.isNoted()) return FOODS.get(d.getCertId());
        } catch (RuntimeException none) { }
        return null;
    }
    public static int foodItemCount() { return FOODS.size(); }

    static List<String[]> rows(String resource, int columns) {
        List<String[]> out = new ArrayList<>();
        try (InputStream in = Native950PofData.class.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing " + resource);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] cells = line.split("\t", -1);
                if (cells.length < columns) throw new IllegalStateException("Bad row in " + resource + ": " + line);
                out.add(cells);
            }
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
        return out;
    }

    // ------------------------------------------------------------------ farm layouts (950 map locs, probed)
    // Pens 0-6 are Manor Farm (0/1 small, 2/3 medium, 4/5 large, 6 breeding); pens 7-11 are the Anachronia Dinosaur
    // Farm ([[Anachronia Dinosaur Farm#Pens]]: 7 small, 8 medium, 9/10 large, 11 breeding).

    public static final int MANOR = 0, ROOT = 1, ROOT_FIRST = 7, PENS = 12, BREEDING_PEN = 6, ROOT_BREEDING_PEN = 11;
    public static int farmOf(int pen) { return pen >= ROOT_FIRST ? ROOT : MANOR; }
    public static boolean breedingPen(int pen) { return pen == BREEDING_PEN || pen == ROOT_BREEDING_PEN; }
    public static final int[] PEN_SIZE = {SMALL, SMALL, MEDIUM, MEDIUM, LARGE, LARGE, 0, SMALL, MEDIUM, LARGE, LARGE, 0};
    public static final int[] PEN_CAPACITY = {6, 6, 4, 4, 3, 3, 4, 6, 4, 3, 3, 4};
    /** The cache's own pen names (pen dbtable 39 col 8; gates 112299.. = pens 1.. = inventories 851..). */
    public static final String[] PEN_NAMES = {"south pen", "south-west pen", "east pen", "north pen", "north-west pen", "south-east pen",
            "breeding pen", "northeast small Anachronia pen", "north medium Anachronia pen", "northwest large Anachronia pen",
            "west large Anachronia pen", "Anachronia breeding pen"};
    /** Gate multi-locs: Manor 112299-112304 (varbits 41824-41829, 0 broken / 1 built; breeding paddock 112305 always built),
     *  Anachronia 114631-114635 (varbits 45412-45416 on the same 0/1 rule, its breeding pen too). */
    public static final int[] GATE_LOCS = {112299, 112300, 112301, 112302, 112303, 112304, 112305, 114634, 114633, 114631, 114632, 114635};
    public static final int[] GATE_VARBITS = {41824, 41825, 41826, 41827, 41828, 41829, -1, 45415, 45414, 45412, 45413, 45416};
    /** Trough multi-locs; 10-bit food amount varbits (0 empty loc, 1-99 part-filled, 100+ full). */
    public static final int[] TROUGH_LOCS = {112312, 112313, 112314, 112315, 112316, 112317, 112318, 114639, 114638, 114636, 114637, 114640};
    public static final int[] TROUGH_VARBITS = {41788, 41790, 41792, 41794, 41796, 41798, 41800, 45408, 45406, 45402, 45404, 45410};
    /** Pen animal slots: first slot of each pen, the slot multi-NPCs and the varbit each one reads. */
    public static final int[] SLOT_FIRST = {0, 6, 12, 16, 20, 23, 26, 30, 36, 40, 43, 46};
    public static final int SLOTS = 50;
    public static final int[] SLOT_VARBITS = new int[SLOTS], SLOT_NPCS = new int[SLOTS];
    static {
        for (int k = 0; k < 30; k++) { SLOT_VARBITS[k] = 41709 + k; SLOT_NPCS[k] = 25760 + k; }
        int[] rootVarbits = {45377, 45378, 45379, 45380, 45381, 45382, 45383, 45384, 45385, 45386, 45371, 45372, 45373, 45374, 45375, 45376, 45387, 45388, 45389, 45390};
        int[] rootNpcs = {14921, 16001, 16680, 18616, 19088, 19297, 19299, 19300, 26664, 26665, 26666, 26667, 26668, 26669, 26670, 26671, 26672, 26673, 26674, 26675};
        for (int k = 0; k < 20; k++) { SLOT_VARBITS[30 + k] = rootVarbits[k]; SLOT_NPCS[30 + k] = rootNpcs[k]; }
    }
    /** Slot tiles = the egg locs (Manor 112146-112179, Anachronia 114587-114606) the map places for each slot varbit. */
    public static final int[][] SLOT_TILES = {
            {2647, 3341}, {2644, 3336}, {2644, 3338}, {2650, 3338}, {2647, 3335}, {2649, 3342},
            {2638, 3340}, {2636, 3342}, {2640, 3340}, {2639, 3343}, {2641, 3337}, {2639, 3345},
            {2672, 3356}, {2676, 3357}, {2676, 3361}, {2676, 3354},
            {2651, 3368}, {2649, 3374}, {2653, 3372}, {2651, 3378},
            {2634, 3365}, {2633, 3376}, {2639, 3369},
            {2662, 3342}, {2675, 3339}, {2674, 3343},
            {2675, 3368}, {2675, 3372}, {2680, 3368}, {2680, 3372},
            {5219, 2398}, {5223, 2396}, {5219, 2395}, {5223, 2392}, {5222, 2395}, {5221, 2396},
            {5190, 2408}, {5192, 2411}, {5196, 2409}, {5194, 2406},
            {5152, 2399}, {5157, 2401}, {5153, 2394},
            {5150, 2358}, {5153, 2362}, {5159, 2359},
            {5159, 2329}, {5155, 2324}, {5159, 2321}, {5165, 2327}};
    /** Manure spot multi-locs 112322-112351 (varbits 41582-41611): first spot of each pen and spots per pen (none at Anachronia). */
    public static final int MANURE_LOC = 112322, MANURE_VARBIT = 41582, MANURE_SPOTS = 30;
    public static final int[] MANURE_FIRST = {0, 6, 12, 16, 20, 23, 26, 30, 30, 30, 30, 30}, MANURE_COUNT = {6, 6, 4, 4, 3, 3, 4, 0, 0, 0, 0, 0};
    /** Farm totem hotspots per non-breeding pen: Manor 112359-112364 (41619-41624), Anachronia 114647-114650 (45355-45358). */
    public static final int[] TOTEM_LOCS = {112359, 112360, 112361, 112362, 112363, 112364, -1, 114647, 114648, 114649, 114650, -1};
    public static final int[] TOTEM_VARBITS = {41619, 41620, 41621, 41622, 41623, 41624, -1, 45355, 45356, 45357, 45358, -1};
    public static final int FARM_TOTEM = 43999;
    public static final int BREEDING_LOG_LOC = 112298, BREEDING_LOG = 43962, SEASONALISER_LOC = 112285, SEASONALISER_VARBIT = 41699;
    public static final int BANK_CHEST_LOC = 112367, BANK_CHEST_VARBIT = 41690;
    /** Buyer multi-NPCs (Manor small/medium/large, then Anachronia) and their varbits: value = species id or 0. */
    public static final int[] BUYER_NPCS = {25848, 25852, 25856, 26727, 26728, 26729}, BUYER_VARBITS = {45513, 45514, 45515, 45486, 45487, 45488};
    /** Manor buyers stand where the wiki pins them (2643-2644,3352); the Anachronia buyers have no pins and stand by Prehistoric Potterington. */
    public static final int[][] BUYER_TILES = {{2643, 3352}, {2644, 3352}, {2645, 3352}, {5199, 2371}, {5200, 2371}, {5201, 2371}};
    public static final int[] BUYER_QUOTA = {12, 8, 6}, BUYER_RESET_DAYS = {1, 2, 3};
    public static final int GRANNY = 25839, SAM = 25840, PICKLE = 25841, BABY_SHAKES = 8947, JACK_MULTI = 25842, JACK_VARBIT = 41819,
            PREZLEEK_MULTI = 25846, PREZLEEK_VARBIT = 41815, JACK_ITEM = 43957, PREHISTORIC_POTTERINGTON = 26725, STAN = 26726;
    /** Farm NPCs the module places (Prehistoric Potterington and Stan the sheepdog are already placed by the modern-area table). */
    // NPCSPAWNS3 anachronia: {STAN, 5202, 2374} removed - modern-area-npcs-950.tsv already stands Stan 26726 on his wiki pin
    // 5199,2373, so the farm showed two Stans; his "View breeding log" option is still handled by id.
    public static final int[][] STATIC_NPCS = {{GRANNY, 2646, 3357}, {SAM, 2647, 3356}, {PICKLE, 2653, 3357}, {BABY_SHAKES, 2649, 3353},
            {JACK_MULTI, 2666, 3360}, {PREZLEEK_MULTI, 2642, 3352}};
    public static final int BEANS = 43968, BEANS_MAX = 1_000_000;
    public static final int REGION = (41 << 8) | 52;

    public static int penOfGate(int loc) { for (int p = 0; p < PENS; p++) if (GATE_LOCS[p] == loc) return p; return -1; }
    public static int penOfTrough(int loc) { for (int p = 0; p < PENS; p++) if (TROUGH_LOCS[p] == loc) return p; return -1; }
    public static int slotOfNpc(int npcId) { for (int k = 0; k < SLOTS; k++) if (SLOT_NPCS[k] == npcId) return k; return -1; }
    public static int penOfSlot(int slot) { for (int p = PENS - 1; p >= 0; p--) if (slot >= SLOT_FIRST[p]) return p; return -1; }
    public static int spotOfLoc(int loc) { int s = loc - MANURE_LOC; return s >= 0 && s < MANURE_SPOTS ? s : -1; }
    public static int penOfSpot(int spot) { for (int p = BREEDING_PEN; p >= 0; p--) if (spot >= MANURE_FIRST[p]) return p; return -1; }
    public static int penOfTotem(int loc) { for (int p = 0; p < PENS; p++) if (TOTEM_LOCS[p] == loc && loc > 0) return p; return -1; }
    public static boolean fits(int pen, Species s) { return s != null && farmOf(pen) == s.farm && (breedingPen(pen) || PEN_SIZE[pen] == s.size); }
    /** The farm a buyer index belongs to: 0-2 Manor, 3-5 Anachronia. */
    public static int buyerFarm(int z) { return z < 3 ? MANOR : ROOT; }

    /** Manure spot varbit value for a muck kind in a pen (the loc tables differ per pen size). */
    public static int muckValue(int pen, Muck m) {
        if (m == Muck.NONE) return 0;
        if (breedingPen(pen)) return m.ordinal();
        if (PEN_SIZE[pen] == SMALL) return m == Muck.MAMMAL ? 1 : m == Muck.BIRD ? 2 : m == Muck.MANURE ? 3 : 0;
        if (PEN_SIZE[pen] == MEDIUM) return m == Muck.MANURE ? 1 : m == Muck.GREEN ? 2 : 0;
        return m == Muck.MANURE ? 1 : m == Muck.GREEN ? 2 : m == Muck.DRAGON ? 3 : 0;
    }

    // ------------------------------------------------------------------ pen construction ([[Player-owned farm#Pens]])

    public static final int[] BUILD_CONSTRUCTION = {0, 20, 40, 60};
    public static final double[] BUILD_XP = {0, 600, 1350, 2800};
    public static final int[] BUILD_PLANKS = {0, 10, 15, 20}, BUILD_NAILS = {0, 75, 150, 225};
    /** "or better": planks by tree tier (oak 8778, willow 54860, teak 8780, maple 54862, acadia 54864, mahogany 8782, yew 54866,
     *  magic 54868, elder 54870 - the housing-rework planks rank by their tree's level); nails steel < black < mithril < adamant < rune. */
    public static final int[][] PLANK_TIERS = {{}, {8778, 54860, 8780, 54862, 54864, 8782, 54866, 54868, 54870},
            {8780, 54862, 54864, 8782, 54866, 54868, 54870}, {8782, 54866, 54868, 54870}};
    public static final int[][] NAIL_TIERS = {{}, {1539, 4821, 4822, 4823, 4824}, {4822, 4823, 4824}, {4824}};
    /** Pen kits (Farmers' Market) replace planks and nails; 43961 is the tutorial small kit. */
    public static final int[][] PEN_KITS = {{}, {43961, 44152}, {44153}, {44154}};
    /** Farming levels for the first and second deed of each size (deed prices in {@link Native950PofMarket}). */
    public static final int[][] DEED_LEVEL = {{}, {17, 28}, {35, 64}, {49, 71}};
}
