package com.rs.game.player.client;

/**
 * Bounded per-player Dungeoneering progression: which floors are unlocked, the floor-buff cycle that
 * replaced prestige, the per-theme first-completion token bonuses and the claimed resource dungeons.
 *
 * <p>RuneScape Wiki, <i>Dungeoneering Remastered</i> ("Prestige replaced with floor buffs"):
 * completing a floor inside a theme ticks off one floor of that theme and awards, cycling in order,
 * Death Penalty Reduction +1%, Extra Resource Chance +2%, Skilling XP Boost +1%, Damage Reduction
 * +1%, Large Floor XP Boost +25%. When no unticked floor remains in the theme no buff is awarded.
 * When "current progress" reaches the number of floors available to the player, the buffs and the
 * counter reset to zero.
 *
 * <p>Pure state: no engine, cache or packet dependency, every field range-checked, and the whole
 * object round-trips through {@link #snapshot()} / {@link #restore(int[])}.
 */
public final class Native950DungeoneeringProgress {
    /** Buff slots, in the order the wiki lists them. */
    public static final int BUFF_DEATH_PENALTY = 0, BUFF_EXTRA_RESOURCE = 1, BUFF_SKILLING_XP = 2,
            BUFF_DAMAGE_REDUCTION = 3, BUFF_LARGE_FLOOR_XP = 4;
    public static final int BUFF_COUNT = 5;
    public static final String[] BUFF_NAMES = {
        "Death Penalty Reduction +1%", "Extra Resource Chance +2%", "Skilling XP Boost +1%",
        "Damage Reduction +1%", "Large Floor XP Boost +25%"
    };
    public static final int SNAPSHOT_LENGTH = 10;
    private static final long FLOOR_MASK = (1L << Native950DungeoneeringRewards.MAX_FLOOR) - 1;

    private int highestUnlocked = 1;
    private long floorTicks;
    private int buffsAwarded;
    private boolean highComplexityUnlocked;
    private int themeBonusClaimed;
    private int resourceDungeonsClaimed;
    private int lastFloor = 1, lastComplexity = Native950DungeoneeringRewards.COMPLEXITY_HIGH, lastSize;

    public int highestUnlocked() { return highestUnlocked; }
    public long floorTicks() { return floorTicks; }
    public int buffsAwarded() { return buffsAwarded; }
    public boolean highComplexityUnlocked() { return highComplexityUnlocked; }
    public int themeBonusClaimed() { return themeBonusClaimed; }
    public int resourceDungeonsClaimed() { return resourceDungeonsClaimed; }
    public int lastFloor() { return lastFloor; }
    public int lastComplexity() { return lastComplexity; }
    public int lastSize() { return lastSize; }
    /** Number of floors ticked off since the last reset; the "current progress" of the party interface. */
    public int currentProgress() { return Long.bitCount(floorTicks); }
    public boolean ticked(int floor) {
        return floor >= 1 && floor <= Native950DungeoneeringRewards.MAX_FLOOR && (floorTicks & 1L << floor - 1) != 0;
    }
    /** How many times buff {@code slot} has been awarded since the last reset. */
    public int buffStacks(int slot) {
        if (slot < 0 || slot >= BUFF_COUNT) return 0;
        return (buffsAwarded + BUFF_COUNT - 1 - slot) / BUFF_COUNT;
    }
    /** Large Floor XP Boost stacks, capped at the published +300%. */
    public int largeFloorXpStacks() {
        return Math.min(Native950DungeoneeringRewards.MAX_FLOOR_XP_STACKS, buffStacks(BUFF_LARGE_FLOOR_XP));
    }

    /** Highest floor the player may select: unlocked in order, and never above the level gate. */
    public int selectableFloors(int dungeoneeringLevel) {
        return Math.max(1, Math.min(highestUnlocked,
                Native950DungeoneeringRewards.highestFloorForLevel(dungeoneeringLevel)));
    }
    public boolean canSelect(int floor, int dungeoneeringLevel) {
        return Native950DungeoneeringRewards.validFloor(floor) && floor <= selectableFloors(dungeoneeringLevel);
    }
    public void rememberSelection(int floor, int complexity, int size) {
        if (Native950DungeoneeringRewards.validFloor(floor)) lastFloor = floor;
        if (Native950DungeoneeringRewards.validComplexity(complexity)) lastComplexity = complexity;
        if (Native950DungeoneeringRewards.validSize(size)) lastSize = size;
    }

    /** Result of ticking off a completed floor. */
    public static final class Completion {
        /** The floor that was ticked off, or 0 when the theme had none left. */
        public final int tickedFloor;
        /** The buff slot awarded, or -1 when none was. */
        public final int buffAwarded;
        /** True when this completion reset the floor buffs and the progress counter. */
        public final boolean reset;
        /** Theme first-completion token bonus earned by this floor, or 0. */
        public final int themeTokens;
        Completion(int tickedFloor, int buffAwarded, boolean reset, int themeTokens) {
            this.tickedFloor = tickedFloor; this.buffAwarded = buffAwarded;
            this.reset = reset; this.themeTokens = themeTokens;
        }
    }

    /**
     * Records a completed floor: unlocks the next floor, ticks off one floor of the completed
     * floor's theme, awards the next buff in the cycle, pays a theme first-completion token bonus
     * the first time every floor of a theme has been ticked, and resets when the current progress
     * reaches the number of floors available to the player.
     */
    public Completion complete(int floor, int dungeoneeringLevel) {
        if (!Native950DungeoneeringRewards.validFloor(floor))
            throw new IllegalArgumentException("Unknown Dungeoneering floor " + floor);
        highComplexityUnlocked = true;
        if (floor == highestUnlocked && highestUnlocked < Native950DungeoneeringRewards.MAX_FLOOR) highestUnlocked++;
        int themeIndex = Native950DungeoneeringData.floor(floor).themeIndex;
        int tick = ticked(floor) ? lowestUntickedInTheme(themeIndex) : floor;
        int buff = -1;
        int themeTokens = 0;
        if (tick > 0) {
            floorTicks |= 1L << tick - 1;
            buff = buffsAwarded % BUFF_COUNT;
            if (buffsAwarded < Native950DungeoneeringRewards.MAX_FLOOR) buffsAwarded++;
            themeTokens = claimThemeBonus(themeIndex);
        }
        boolean reset = currentProgress() >= selectableFloors(dungeoneeringLevel);
        if (reset) { floorTicks = 0; buffsAwarded = 0; }
        return new Completion(tick, buff, reset, themeTokens);
    }

    private int lowestUntickedInTheme(int themeIndex) {
        for (Native950DungeoneeringData.Floor f : Native950DungeoneeringData.floors())
            if (f.themeIndex == themeIndex && !ticked(f.floor)) return f.floor;
        return 0;
    }
    /**
     * One-time token bonus for having completed every floor of a theme at least once. Floors unlock
     * strictly in order, so a theme is finished exactly when the floor above its last one is
     * unlocked; the last theme ends at floor 60, which can never unlock a further floor and so is
     * treated as finished once floor 60 itself has been completed.
     */
    private int claimThemeBonus(int themeIndex) {
        if (themeIndex < 0 || themeIndex >= Native950DungeoneeringData.themeCount()
                || (themeBonusClaimed & 1 << themeIndex) != 0) return 0;
        int lastFloorOfTheme = 0, tokens = 0;
        for (Native950DungeoneeringData.Floor f : Native950DungeoneeringData.floors())
            if (f.themeIndex == themeIndex) { lastFloorOfTheme = f.floor; tokens = f.themeTokens; }
        boolean finished = lastFloorOfTheme == Native950DungeoneeringRewards.MAX_FLOOR
                ? highestUnlocked == Native950DungeoneeringRewards.MAX_FLOOR && ticked(lastFloorOfTheme)
                : highestUnlocked > lastFloorOfTheme;
        if (!finished || tokens <= 0) return 0;
        themeBonusClaimed |= 1 << themeIndex;
        return tokens;
    }

    public boolean resourceDungeonClaimed(int index) {
        return index >= 0 && index < 32 && (resourceDungeonsClaimed & 1 << index) != 0;
    }
    /** Claims a resource dungeon's one-time experience; false when it was already claimed. */
    public boolean claimResourceDungeon(int index) {
        if (index < 0 || index >= 32 || resourceDungeonClaimed(index)) return false;
        resourceDungeonsClaimed |= 1 << index;
        return true;
    }

    /** Ten ints, in the layout {@link #restore(int[])} expects. */
    public int[] snapshot() {
        return new int[]{
            highestUnlocked, (int) (floorTicks & 0x3fffffffL), (int) (floorTicks >>> 30 & 0x3fffffffL),
            buffsAwarded, highComplexityUnlocked ? 1 : 0, themeBonusClaimed, resourceDungeonsClaimed,
            lastFloor, lastComplexity, lastSize
        };
    }
    /** Rejects any out-of-range field rather than clamping it; an empty array leaves a fresh state. */
    public void restore(int[] values) {
        if (values == null || values.length == 0) return;
        if (values.length != SNAPSHOT_LENGTH) throw new IllegalArgumentException("Invalid Dungeoneering progress length");
        int unlocked = values[0], low = values[1], high = values[2], buffs = values[3], complexityUnlocked = values[4];
        int themes = values[5], dungeons = values[6], floor = values[7], complexity = values[8], size = values[9];
        long ticks = (low & 0x3fffffffL) | (high & 0x3fffffffL) << 30;
        if (unlocked < 1 || unlocked > Native950DungeoneeringRewards.MAX_FLOOR
                || low < 0 || low > 0x3fffffff || high < 0 || high > 0x3fffffff || (ticks & ~FLOOR_MASK) != 0
                || buffs < 0 || buffs > Native950DungeoneeringRewards.MAX_FLOOR
                || complexityUnlocked < 0 || complexityUnlocked > 1
                || themes < 0 || themes >= 1 << Native950DungeoneeringData.themeCount()
                || dungeons < 0 || dungeons >= 1 << Native950DungeoneeringData.resourceDungeons().size()
                || !Native950DungeoneeringRewards.validFloor(floor)
                || !Native950DungeoneeringRewards.validComplexity(complexity)
                || !Native950DungeoneeringRewards.validSize(size))
            throw new IllegalArgumentException("Invalid saved Dungeoneering progress");
        highestUnlocked = unlocked; floorTicks = ticks; buffsAwarded = buffs;
        highComplexityUnlocked = complexityUnlocked == 1; themeBonusClaimed = themes;
        resourceDungeonsClaimed = dungeons; lastFloor = floor; lastComplexity = complexity; lastSize = size;
    }
    /** Validation used by the save layer before a snapshot is written or handed back. */
    public static int[] validateSnapshot(int[] values) {
        if (values == null || values.length == 0) return new int[0];
        Native950DungeoneeringProgress probe = new Native950DungeoneeringProgress();
        probe.restore(values);
        return probe.snapshot();
    }
}
