package com.rs.game.player.client;

/**
 * Pure floor reward arithmetic, shared with the original950 completion screen933.
 * Current Wiki Winterface describes successive complexity/death penalties. The main
 * Dungeoneering page still gives conflicting summed algebra. Paired scripts3267/3276
 * resolve this for our client: integer basis-point sum, complexity scale, death scale,
 * then base XP. The two scripts also apply the earned death-reduction stacks.
 * Server-supplied mob percentages use truncated basis points; no unbalanced-party
 * modifier is invented. Floor/level XP and token rates retain their Wiki sources.
 */
public final class Native950DungeoneeringRewards {
    private Native950DungeoneeringRewards() { }

    public static final int MIN_FLOOR = 1, MAX_FLOOR = 60, MAX_LEVEL = 120;
    public static final int SMALL = 0, MEDIUM = 1, LARGE = 2;
    public static final int COMPLEXITY_LOW = 0, COMPLEXITY_HIGH = 1;
    public static final int MAX_COUNTED_DEATHS = 4;
    /** +25% per stack, capped at the published +300%. */
    public static final int MAX_FLOOR_XP_STACKS = 12;
    public static final double FLOOR_XP_STACK = 0.25;
    /** Dungeon size: +0% / +250% / +500%. */
    private static final double[] SIZE_BONUS = {0.00, 2.50, 5.00};
    /** Difficulty for a solo floor: +75% / +150% / +300%. */
    private static final double[] SOLO_DIFFICULTY = {0.75, 1.50, 3.00};
    /** Bonus rooms: 0..+60% / 0..+110% / 0..+360%. */
    private static final double[] MAX_BONUS_ROOMS = {0.60, 1.10, 3.60};
    /** Mobs killed: -10% up to +10% / +20% / +30%, maximum reached at 80% of the spawned mobs. */
    private static final double[] MAX_MOBS = {0.10, 0.20, 0.30};
    private static final double MIN_MOBS = -0.10, MOBS_MAX_FRACTION = 0.80;
    private static final double LOW_COMPLEXITY_PENALTY = -0.75, LOW_COMPLEXITY_FACTOR = 0.25, DEATH_STEP = 0.06;
    private static final double TOKEN_SHARE = 0.20;

    public static boolean validFloor(int floor) { return floor >= MIN_FLOOR && floor <= MAX_FLOOR; }
    public static boolean validSize(int size) { return size >= SMALL && size <= LARGE; }
    public static boolean validComplexity(int complexity) { return complexity == COMPLEXITY_LOW || complexity == COMPLEXITY_HIGH; }

    /** Dungeoneering level requirement of a floor: level = 2*floor - 1 (Dungeoneering floors). */
    public static int levelForFloor(int floor) {
        if (!validFloor(floor)) throw new IllegalArgumentException("Unknown Dungeoneering floor " + floor);
        return floor * 2 - 1;
    }
    /** Highest floor the level alone permits; the unlock-in-order rule is applied separately. */
    public static int highestFloorForLevel(int level) {
        int clamped = clampLevel(level);
        return Math.max(MIN_FLOOR, Math.min(MAX_FLOOR, (clamped + 1) / 2));
    }
    static int clampLevel(int level) { return level < 1 ? 1 : level > MAX_LEVEL ? MAX_LEVEL : level; }

    /** The level's contribution to base XP: ceil(60 * e^(0.05 * level)). */
    public static int levelXp(int level) {
        return (int) Math.ceil(60.0 * Math.exp(0.05 * clampLevel(level)));
    }
    /** The floor's contribution to base XP: floor * 100. */
    public static int floorXp(int floor) {
        if (!validFloor(floor)) throw new IllegalArgumentException("Unknown Dungeoneering floor " + floor);
        return floor * 100;
    }
    public static int baseXp(int floor, int level) { return floorXp(floor) + levelXp(level); }

    /** Sum of the additively-combined modifiers, as a fraction (0.75 == +75%). */
    public static double bonusPercent(int size, int bonusRoomsOpened, int bonusRoomsTotal,
                                      int mobsKilled, int mobsSpawned, int floorXpStacks) {
        if (!validSize(size)) throw new IllegalArgumentException("Unknown dungeon size " + size);
        return (sizeBasisPoints(size)+difficultyBasisPoints(size,1,1)+bonusRoomsBasisPoints(size,bonusRoomsOpened,bonusRoomsTotal)
                +mobsBasisPoints(size,mobsKilled,mobsSpawned)+floorBoostBasisPoints(floorXpStacks))/10000.0;
    }
    public static int sizeBasisPoints(int size){if(!validSize(size))throw new IllegalArgumentException("Unknown dungeon size "+size);return new int[]{0,25000,50000}[size];}
    public static int roomFraction(int opened,int total){return opened<=0||total<=0?0:(int)Math.min(10000L,(long)opened*10000/total);}
    public static int bonusRoomsBasisPoints(int size,int opened,int total){if(!validSize(size))throw new IllegalArgumentException("Unknown dungeon size "+size);return roomFraction(opened,total)*new int[]{6000,11000,36000}[size]/10000;}
    public static int mobsBasisPoints(int size,int killed,int spawned){if(!validSize(size))throw new IllegalArgumentException("Unknown dungeon size "+size);if(spawned<=0)return 0;
        long all=(long)spawned*4,done=Math.max(0,Math.min(all,(long)killed*5));return -1000+(int)(done*new int[]{2000,3000,4000}[size]/all);}
    public static int difficultyBasisPoints(int size,int players,int difficulty){return (int)Math.round(difficultyBonus(size,players,difficulty)*10000);}
    public static int floorBoostBasisPoints(int stacks){return Math.min(12,Math.max(0,stacks))*2500;}
    public static int deathBasisPoints(int deaths,int reductionStacks){return Math.min(10000,10000-Math.min(4,Math.max(0,deaths))*600+Math.min(12,Math.max(0,reductionStacks))*100);}
    public static int complexityBasisPoints(int complexity){if(!validComplexity(complexity))throw new IllegalArgumentException("Unknown complexity "+complexity);return complexity==COMPLEXITY_LOW?2500:10000;}

    /** Complexity is multiplicative: Low is -75%, High is unmodified. */
    public static double complexityFactor(int complexity) {
        if (!validComplexity(complexity)) throw new IllegalArgumentException("Unknown complexity " + complexity);
        return complexity == COMPLEXITY_LOW ? LOW_COMPLEXITY_FACTOR : 1.0;
    }
    /** Deaths are multiplicative: -6% each, at most four counted (-24%). */
    public static double deathFactor(int deaths) {
        int counted = deaths < 0 ? 0 : Math.min(deaths, MAX_COUNTED_DEATHS);
        return 1.0 - DEATH_STEP * counted;
    }
    /** Effective fraction lost after both independent factors. */
    public static double penaltyPercent(int complexity,int deaths){return penaltyFactor(complexity,deaths)-1.0;}
    public static double penaltyFactor(int complexity,int deaths){return complexityFactor(complexity)*deathFactor(deaths);}

    public static int finalXp(int floor, int level, int size, int complexity, int deaths,
                              int bonusRoomsOpened, int bonusRoomsTotal,
                              int mobsKilled, int mobsSpawned, int floorXpStacks) {
        return finalXp(floor,level,size,complexity,deaths,bonusRoomsOpened,bonusRoomsTotal,mobsKilled,mobsSpawned,floorXpStacks,1,1,0);
    }

    /**
     * Dungeoneering/Winterface "Modifier for number of players and difficulty": solo +75/+150/+300%; otherwise by
     * players present minus the size the floor was built for: 0 = +20%, then -25/-50/-100% per step (Small/Medium/Large).
     */
    public static double difficultyBonus(int size, int players, int difficulty) {
        if (!validSize(size)) throw new IllegalArgumentException("Unknown dungeon size " + size);
        if (players <= 1 && difficulty <= 1) return SOLO_DIFFICULTY[size];
        int gap = Math.max(0, Math.min(4, players - Math.max(1, difficulty)));
        if (gap == 0) return 0.20;
        return -gap * STEP_DIFFICULTY[size];
    }
    private static final double[] STEP_DIFFICULTY = {0.25, 0.50, 1.00};

    /** Party form: the solo difficulty term replaced by {@link #difficultyBonus}. */
    public static int finalXp(int floor, int level, int size, int complexity, int deaths,
                              int bonusRoomsOpened, int bonusRoomsTotal, int mobsKilled, int mobsSpawned,
                              int floorXpStacks, int players, int difficulty) {
        return finalXp(floor,level,size,complexity,deaths,bonusRoomsOpened,bonusRoomsTotal,mobsKilled,mobsSpawned,floorXpStacks,players,difficulty,0);
    }
    /** Same ordered integer scales as933/3276; one source for earned and displayed rewards. */
    public static int finalXp(int floor,int level,int size,int complexity,int deaths,int bonusRoomsOpened,int bonusRoomsTotal,
                              int mobsKilled,int mobsSpawned,int floorXpStacks,int players,int difficulty,int deathReductionStacks){
        long modifier=10000L+sizeBasisPoints(size)+bonusRoomsBasisPoints(size,bonusRoomsOpened,bonusRoomsTotal)
                +difficultyBasisPoints(size,players,difficulty)+mobsBasisPoints(size,mobsKilled,mobsSpawned)+floorBoostBasisPoints(floorXpStacks);
        modifier=modifier*complexityBasisPoints(complexity)/10000;
        modifier=modifier*deathBasisPoints(deaths,deathReductionStacks)/10000;
        return (int)Math.max(0,Math.min(Integer.MAX_VALUE,(long)baseXp(floor,level)*modifier/10000));
    }

    /** The WINterface lines (Dungeoneering/Winterface "Experience gained"), for the chat summary of a generated floor. */
    public static String breakdown(int floor, int level, int size, int complexity, int deaths, int bonusRoomsOpened, int bonusRoomsTotal,
                                   int mobsKilled, int mobsSpawned, int floorXpStacks, int players, int difficulty) {
        double rooms = bonusRoomsTotal > 0 ? MAX_BONUS_ROOMS[size] * Math.min(1.0, (double) bonusRoomsOpened / bonusRoomsTotal) : 0.0;
        double mobs = 0.0;
        if (mobsSpawned > 0) mobs = MIN_MOBS + (MAX_MOBS[size] - MIN_MOBS) * Math.max(0.0, Math.min(1.0, mobsKilled / (mobsSpawned * MOBS_MAX_FRACTION)));
        int stacks = floorXpStacks < 0 ? 0 : Math.min(floorXpStacks, MAX_FLOOR_XP_STACKS);
        return "Base " + baseXp(floor, level) + " XP. Dungeon size " + pct(SIZE_BONUS[size]) + ", bonus rooms " + pct(rooms)
                + " (" + bonusRoomsOpened + "/" + bonusRoomsTotal + "), difficulty " + pct(difficultyBonus(size, players, difficulty))
                + ", mobs killed " + pct(mobs) + " (" + mobsKilled + "/" + mobsSpawned + "), floor XP boost " + pct(stacks * FLOOR_XP_STACK)
                + "; complexity " + pct(complexity == COMPLEXITY_LOW ? LOW_COMPLEXITY_PENALTY : 0.0)
                + ", deaths " + pct(-DEATH_STEP * Math.min(Math.max(0, deaths), MAX_COUNTED_DEATHS)) + ".";
    }
    private static String pct(double v) { long n = Math.round(v * 100); return (n >= 0 ? "+" : "") + n + "%"; }
    /** Tokens are 20% of the experience received, rounded down (Dungeoneering token). */
    public static int tokens(int finalXp) {
        return finalXp <= 0 ? 0 : (int) Math.floor(finalXp * TOKEN_SHARE);
    }
}
