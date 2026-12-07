package com.rs.game.player.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Farming requests ([[Farming requests]]): three requests at the Manor Farm - easy (daily), medium (every three days),
 * hard (weekly) - the same for every player. The rotation is the wiki's own ({@code Module:Rotations/Farming Requests} with
 * {@code Module:Rotations/RsRandom} and the {@code /data} tables, fetched 28 Sep 2026): Jagex's seeded Java LCG on the
 * RuneDate (days since 27 February 2002; the medium date is rounded down to a multiple of 3, the hard one to a multiple of
 * 7); the requester, item 1, the animal (2nd draw), the breeds (draws 3..) and item 2 (draw 3 + breed count) each come from
 * a fresh generator on that date. Checked against the wiki's rendered {@code Farming requests/Future} table
 * (notes/pof/farming-requests-future-wiki.tsv, 366 rows) by Native950PofRetailAcceptance.
 */
public final class Native950PofRequests {
    private Native950PofRequests() { }

    public static final int EASY = 0, MEDIUM = 1, HARD = 2;
    public static final String[] DIFFICULTY = {"easy", "medium", "hard"};
    /** Reputation per completed request ([[Farming requests]]: 2,750 / 5,500 / 13,750). */
    public static final int[] REPUTATION = {2750, 5500, 13750};
    static final long EPOCH_2002_02_27 = 1014768000000L; // 2002-02-27T00:00Z

    // ------------------------------------------------------------------ the wiki's generator

    /** RuneDate of an epoch-milli instant (UTC days since 27 February 2002). */
    public static int runeDate(long millis) { return (int) Math.floorDiv(millis - EPOCH_2002_02_27, 86_400_000L); }
    /** The date a request of this difficulty was issued on. */
    public static int issued(int difficulty, int runeDate) {
        int period = difficulty == EASY ? 1 : difficulty == MEDIUM ? 3 : 7;
        return runeDate - Math.floorMod(runeDate, period);
    }
    /** Days in each request's cycle. */
    public static int period(int difficulty) { return difficulty == EASY ? 1 : difficulty == MEDIUM ? 3 : 7; }

    /** {@code rsrandom.nextInt(seed, n, repeats)}: the repeats-th step of java.util.Random on seed d*2^32+d, as the module takes it. */
    static int get(int runeDate, int n, int repeats) {
        long seed = ((long) runeDate << 32) + runeDate;
        seed = (seed ^ 0x5DEECE66DL) & ((1L << 48) - 1);
        for (int i = 0; i < repeats; i++) seed = (seed * 0x5DEECE66DL + 0xBL) & ((1L << 48) - 1);
        int r = (int) (seed >>> 17);
        if ((n & -n) == n) return (int) ((n * (long) r) >> 31);
        return r % n;
    }

    // ------------------------------------------------------------------ the /data tables (order matters: it is the draw order)

    /** name, reward item, quantity, requester chathead NPC. */
    static final Object[][] EASY_NPCS = {
            {"Amaethwr", 12539, 20, 2860}, {"Farmer Fromund", 48713, 1, 3917}, {"Tool leprechaun", 48713, 1, 3021}, {"My Arm", 48714, 1, 4947},
            {"Professor Imblewyn", 564, 50, 4586}, {"Mordaut Jr.", 1747, 3, 26392}, {"Goob", 48714, 1, 5156}, {"Kenton Decarte", 40150, 15000, 24363},
            {"TzHaar-Hur-Zuh", 6529, 15000, 2619}, {"Rind the gardener", 44806, 10, 2170}, {"Apprentice Clara", 556, 250, 14906}, {"Ulifed", 2568, 5, 2193}};
    static final Object[][] MEDIUM_NPCS = {
            {"Ifaba", 1963, 1, 1436}, {"Zahra", 40306, 1, 24795}, {"Void Knight", 12165, 15, 3782}, {"Grubb", 32721, 1, 7075}, {"Rhazien", 6128, 1, 2337},
            {"Goth leprechaun", 6034, 15, 8000}, {"Pauline Polaris", 20704, 1, 13619}, {"Gorajo hoardstalker", 32750, 1, 20289},
            {"Abyssal Knight Quartermaster", 40150, 50000, 24361}, {"TzHaar-Mej-Jal", 12168, 15, 2617}, {"Reinald", 44814, 10, 2194},
            {"Betty", 554, 250, 583}, {"Karl", 2363, 20, 2195}};
    static final Object[][] HARD_NPCS = {
            {"Mami Rimba", 41630, 25, 15234}, {"Strange Old Man", 30004, 1, 2024}, {"Sorebones", 8988, 2, 5627}, {"Sir Amik Varze", 6617, 15, 608},
            {"Lanthus", 4067, 2, 1526}, {"Zaida", 42009, 1, 25163}, {"Sensei Hakase", 37758, 3, 23447}, {"Harpoon", 42240, 5, 25270},
            {"Bentamir", 44815, 25, 2192}, {"Aubury", 561, 100, 5913}, {"Aksel", 44844, 10, 5469}};
    static final Object[][][] NPCS = {EASY_NPCS, MEDIUM_NPCS, HARD_NPCS};

    /** name, item, quantity. */
    static final Object[][] EASY_ITEMS = {
            {"Potato seed", 5318, 30}, {"Onion seed", 5319, 30}, {"Cabbage seed", 5324, 30}, {"Tomato seed", 5322, 30}, {"Sweetcorn seed", 5320, 30},
            {"Strawberry seed", 5323, 30}, {"Marigold seed", 5096, 15}, {"Rosemary seed", 5097, 15}, {"Nasturtium seed", 5098, 15}, {"Woad seed", 5099, 15},
            {"Limpwurt seed", 5100, 15}, {"Guam seed", 5291, 10}, {"Marrentill seed", 5292, 10}, {"Tarromin seed", 5293, 10}, {"Harralander seed", 5294, 10},
            {"Barley seed", 5305, 25}, {"Hammerstone seed", 5307, 25}, {"Asgarnian seed", 5308, 25}, {"Wendlewick seed", 60670, 25}, {"Jute seed", 5306, 25},
            {"Yanillian seed", 5309, 25}, {"Krandorian seed", 5310, 25}, {"Wildblood seed", 5311, 25}, {"Redberry seed", 5101, 5}, {"Cadavaberry seed", 5102, 5},
            {"Acorn", 5312, 3}, {"Willow seed", 5313, 3}, {"Apple tree seed", 5283, 3}};
    static final Object[][] MEDIUM_ITEMS_1 = {
            {"Sweetcorn seed", 5320, 30}, {"Strawberry seed", 5323, 30}, {"Watermelon seed", 5321, 30}, {"Limpwurt seed", 5100, 15}, {"White lily seed", 14589, 15},
            {"Ranarr seed", 5295, 10}, {"Spirit weed seed", 12176, 10}, {"Toadflax seed", 5296, 10}, {"Irit seed", 5297, 10}, {"Wergali seed", 14870, 10},
            {"Avantoe seed", 5298, 10}, {"Kwuarm seed", 5299, 10}, {"Snapdragon seed", 5300, 10}, {"Cadantine seed", 5301, 10}, {"Lantadyme seed", 5302, 10},
            {"Wildblood seed", 5311, 25}, {"Reed seed", 28263, 25}, {"Dwellberry seed", 5103, 5}, {"Jangerberry seed", 5104, 5}, {"Whiteberry seed", 5105, 5},
            {"Poison ivy seed", 5106, 5}, {"Willow seed", 5313, 3}, {"Maple seed", 5314, 3}, {"Yew seed", 5315, 3}, {"Magic seed", 5316, 3},
            {"Apple tree seed", 5283, 3}, {"Banana tree seed", 5284, 3}, {"Orange tree seed", 5285, 3}, {"Curry tree seed", 5286, 3}, {"Pineapple seed", 5287, 3},
            {"Papaya tree seed", 5288, 3}, {"Palm tree seed", 5289, 3}, {"Cactus seed", 5280, 8}, {"Prickly pear seed", 28259, 8},
            {"Bittercap mushroom spore", 5282, 8}, {"Morchella mushroom spore", 21620, 8}, {"Evil turnip seed", 12148, 8}, {"Cave nightshade seed", 5281, 8},
            {"Calquat tree seed", 5290, 3}};
    static final Object[][] MEDIUM_ITEMS_2 = {
            {"Raw potato", 1942, 15}, {"Onion", 1957, 15}, {"Cabbage", 1965, 15}, {"Tomato", 1982, 15}, {"Sweetcorn", 5986, 15}, {"Strawberry", 5504, 15},
            {"Marigolds", 6010, 1}, {"Rosemary", 6014, 1}, {"Nasturtiums", 6012, 1}, {"Woad leaf", 1793, 1}, {"Limpwurt root", 225, 1}, {"Redberries", 1951, 4},
            {"Cadava berries", 753, 4}, {"Dwellberries", 2126, 4}, {"Jangerberries", 247, 4}};
    static final Object[][] HARD_ITEMS_1 = {
            {"Watermelon seed", 5321, 30}, {"Snape grass seed", 28262, 30}, {"Sunchoke seed", 28261, 30}, {"Fly trap seed", 28260, 30}, {"White lily seed", 14589, 15},
            {"Butterfly flower seed", 28265, 15}, {"Irit seed", 5297, 10}, {"Avantoe seed", 5298, 10}, {"Kwuarm seed", 5299, 10}, {"Snapdragon seed", 5300, 10},
            {"Cadantine seed", 5301, 10}, {"Lantadyme seed", 5302, 10}, {"Dwarf weed seed", 5303, 10}, {"Torstol seed", 5304, 10}, {"Fellstalk seed", 21621, 10},
            {"Reed seed", 28263, 25}, {"Godly grapevine seed", 28264, 25}, {"Poison ivy seed", 5106, 5}, {"Barberry seed", 28266, 5}, {"Yew seed", 5315, 3},
            {"Magic seed", 5316, 3}, {"Papaya tree seed", 5288, 3}, {"Palm tree seed", 5289, 3}, {"Cactus seed", 5280, 8}, {"Prickly pear seed", 28259, 8},
            {"Potato cactus seed", 28258, 8}, {"Morchella mushroom spore", 21620, 8}, {"Cave nightshade seed", 5281, 8}, {"Calquat tree seed", 5290, 3},
            {"Spirit weed seed", 12176, 10}};
    static final Object[][] HARD_ITEMS_2 = {
            {"Strawberry", 5504, 15}, {"Watermelon", 5982, 15}, {"Snape grass", 231, 15}, {"Cadava berries", 753, 4}, {"Dwellberries", 2126, 4},
            {"Jangerberries", 247, 4}, {"White berries", 239, 4}, {"Poison ivy berries", 6018, 4}, {"Maple roots", 6047, 1}, {"Yew roots", 6049, 1},
            {"Magic roots", 6051, 1}, {"Curry leaf", 5970, 6}, {"Papaya fruit", 5972, 6}, {"Coconut", 5974, 6}, {"Cactus spine", 6016, 1},
            {"Potato cactus", 3138, 1}, {"Bittercap mushroom", 6004, 1}, {"Morchella mushroom", 21622, 1}, {"Calquat fruit", 5980, 6}};

    /** Species per difficulty (animals_map) and the breeds the module draws from (animals[...].breed, in its order). */
    static final int[][] ANIMALS = {
            {Native950PofData.CHICKEN, Native950PofData.RABBIT, Native950PofData.CHINCHOMPA},
            {Native950PofData.CHINCHOMPA, Native950PofData.SHEEP, Native950PofData.SPIDER, Native950PofData.ZYGOMITE, Native950PofData.COW},
            {Native950PofData.CHINCHOMPA, Native950PofData.SPIDER, Native950PofData.ZYGOMITE, Native950PofData.YAK, Native950PofData.DRAGON}};
    static String[] breedNames(int species) {
        switch (species) {
            case Native950PofData.CHINCHOMPA: return new String[]{"Grey chinchompa", "Carnivorous chinchompa", "Cobalt chinchompa", "Viridian chinchompa",
                    "Azure chinchompa", "Crimson chinchompa", "Crystal chinchompa", "Volatile chinchompa"};
            case Native950PofData.SHEEP: return new String[]{"White sheep", "Black sheep", "Summerdown sheep", "Springsheared sheep", "Winterwold sheep", "Fallfaced sheep"};
            case Native950PofData.SPIDER: return new String[]{"Spirit spider", "Night spider", "Ice spider", "Fever spider", "Corpse spider", "Giant spider"};
            case Native950PofData.ZYGOMITE: return new String[]{"Gloomshroom zygomite", "Zanarian zygomite", "Arcspore zygomite", "Daemoncap zygomite"};
            case Native950PofData.COW: return new String[]{"Kandarin cow", "Bull", "Chocolate cow", "Strawberry cow", "Vanilla cow"};
            case Native950PofData.YAK: return new String[]{"Fremennik yak", "Spirit yak"};
            case Native950PofData.DRAGON: return new String[]{"Green dragon", "Blue dragon", "Red dragon", "Black dragon"};
            default: return new String[0];
        }
    }
    /** Breeds accepted per request (mediumQuantity / hardQuantity of the module). */
    static int breedCount(int difficulty, int species) {
        if (difficulty == EASY) return 0;
        switch (species) {
            case Native950PofData.CHINCHOMPA: return difficulty == MEDIUM ? 4 : 2;
            case Native950PofData.SHEEP: return 4;
            case Native950PofData.SPIDER: return difficulty == MEDIUM ? 3 : 2;
            case Native950PofData.ZYGOMITE: return difficulty == MEDIUM ? 3 : 2;
            case Native950PofData.COW: return 3;
            case Native950PofData.YAK: return 2;
            case Native950PofData.DRAGON: return 3;
            default: return 0;
        }
    }

    // ------------------------------------------------------------------ one request

    /** A request as issued on one date. */
    public static final class Request {
        public final int difficulty, date;
        public final String npc; public final int rewardItem, rewardAmount, head;
        /** The reward as the requests table names it (the random rewards have a generic name). */
        public String rewardName() {
            switch (npc) {
                case "Void Knight": return "Shifter charm";
                case "Rhazien": return "Fremennik armour piece";
                case "Mami Rimba": return "Diamond bakriminel bolts (e)";
                case "Strange Old Man": return "Barrows item";
                case "Sir Amik Varze": return "White platebody";
                case "Ifaba": return "Banana";
                default: return com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(rewardItem).getName();
            }
        }
        public final String item1Name; public final int item1, item1Amount;
        public final String item2Name; public final int item2, item2Amount;
        public final int species; public final List<String> breeds;
        Request(int difficulty, int date, Object[] npc, Object[] item1, Object[] item2, int species, List<String> breeds) {
            this.difficulty = difficulty; this.date = date;
            this.npc = (String) npc[0]; this.rewardItem = (Integer) npc[1]; this.rewardAmount = (Integer) npc[2]; this.head = (Integer) npc[3];
            this.item1Name = (String) item1[0]; this.item1 = (Integer) item1[1]; this.item1Amount = (Integer) item1[2];
            this.item2Name = item2 == null ? null : (String) item2[0]; this.item2 = item2 == null ? -1 : (Integer) item2[1];
            this.item2Amount = item2 == null ? 0 : (Integer) item2[2];
            this.species = species; this.breeds = Collections.unmodifiableList(breeds);
        }
        /** "A Fever spider, A Corpse spider" (the wiki's own phrasing), or the species for an easy request. */
        public String animalText() {
            if (breeds.isEmpty()) return "Any " + Native950PofData.species(species).name.toLowerCase();
            StringBuilder b = new StringBuilder();
            for (String n : breeds) { if (b.length() > 0) b.append(", "); b.append("AEIOUaeiou".indexOf(n.charAt(0)) >= 0 ? "An " : "A ").append(n); }
            return b.toString();
        }
        public boolean accepts(Native950PofData.Breed b) {
            if (b == null || b.def().id != species) return false;
            if (breeds.isEmpty()) return true;
            String name = b.name.replace(" (player-owned farm)", "");
            for (String n : breeds) if (matches(n, name, species)) return true;
            return false;
        }
    }
    /** "White sheep" accepts White ewes and rams; spiders/dragons/chinchompas by their breed names. */
    static boolean matches(String wanted, String breed, int species) {
        if (wanted.equalsIgnoreCase(breed)) return true;
        if (species == Native950PofData.SHEEP) {
            String stem = wanted.replace(" sheep", "").toLowerCase();
            String b = breed.toLowerCase();
            return b.equals(stem + " ewe") || b.equals(stem + " ram");
        }
        return false;
    }

    public static Request request(int difficulty, int runeDate) {
        int d = issued(difficulty, runeDate);
        Object[][] npcs = NPCS[difficulty];
        Object[] npc = npcs[get(d, npcs.length, 1)];
        int species = ANIMALS[difficulty][get(d, ANIMALS[difficulty].length, 2)];
        if (difficulty == EASY) return new Request(EASY, d, npc, EASY_ITEMS[get(d, EASY_ITEMS.length, 1)], null, species, new ArrayList<String>());
        Object[][] first = difficulty == MEDIUM ? MEDIUM_ITEMS_1 : HARD_ITEMS_1, second = difficulty == MEDIUM ? MEDIUM_ITEMS_2 : HARD_ITEMS_2;
        int rolls = breedCount(difficulty, species);
        List<String> working = new ArrayList<>(Arrays.asList(breedNames(species))), breeds = new ArrayList<>();
        for (int i = 1; i <= rolls; i++) { int index = get(d, working.size(), 2 + i); breeds.add(working.remove(index)); }
        Object[] item2 = second[get(d, second.length, 3 + rolls)];
        return new Request(difficulty, d, npc, first[get(d, first.length, 1)], item2, species, breeds);
    }

    /** Milliseconds until a request of this difficulty is replaced. */
    public static long remaining(int difficulty, long now) {
        int today = runeDate(now);
        long next = EPOCH_2002_02_27 + (long) (issued(difficulty, today) + period(difficulty)) * 86_400_000L;
        return Math.max(0, next - now);
    }
    public static String remainingText(int difficulty, long now) {
        long m = remaining(difficulty, now) / 60_000L;
        long days = m / 1440, hours = m / 60 % 24, minutes = m % 60;
        return (days > 0 ? days + (days == 1 ? "day : " : "days : ") : "") + hours + "hrs : " + minutes + "mins";
    }
}
