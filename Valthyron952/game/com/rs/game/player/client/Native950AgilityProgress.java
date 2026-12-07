package com.rs.game.player.client;

import com.rs.game.player.Player;

/**
 * Per-course successful-lap counters. Retail keeps them so the gnome trainers and Gunnjorn can hand
 * out agile legs/top after 250 advanced laps (Gnome Stronghold Agility Course, Agile legs, Agile top);
 * the pre-port {@code Player.lapsRan} was a single transient total that was lost on logout.
 * The counters are bounded and saved in the version-5 block of {@link Native950SkillProgress}.
 */
public final class Native950AgilityProgress {
    private Native950AgilityProgress() { }

    /** Slot 0 is the basic Gnome Stronghold course; slots 1..8 are the Native950AgilityCourses ids. */
    public static final int GNOME_BASIC = 0;
    /**
     * SKILLS11 agility: slots 10..12 are the Ape Atoll, Werewolf and Agility Pyramid course ids (slot 9, the shortcut
     * "course", stays 0); 13/14 count PERFECT (no failed obstacle) advanced Gnome / advanced Barbarian laps for the agile
     * legs/top; 15 is the brawling gloves (Agility) uses. Old 9-slot saves decode with the new slots at 0.
     */
    public static final int PERFECT_GNOME_ADVANCED = 13, PERFECT_BARBARIAN_ADVANCED = 14, BRAWLING_USES = 15;
    /**
     * SKILLS11P2 agility: slot 16 is spare (flags); 17 is the Dorgesh-Kaan course (Native950AgilityCourses.DORGESH_KAAN);
     * 18..23 are spare. The saved block stays within its 64-byte
     * (32-slot) bound and a save that uses none of them is unchanged.
     */
    public static final int P2_FLAGS = 16;
    public static final int SLOTS = 24;
    public static final int MAX_LAPS = 10000;
    private static final Object STATE_KEY = new Object();

    private static int[] state(Player player) {
        if (player == null) throw new IllegalArgumentException("Player required");
        Object prior = player.getTemporaryAttributtes().get(STATE_KEY);
        if (prior instanceof int[] && ((int[]) prior).length == SLOTS) return (int[]) prior;
        int[] created = new int[SLOTS];
        Object raced = player.getTemporaryAttributtes().putIfAbsent(STATE_KEY, created);
        return raced instanceof int[] && ((int[]) raced).length == SLOTS ? (int[]) raced : created;
    }

    static void recordLap(Player player, int course) {
        if (course < 0 || course >= SLOTS) return;
        Native950DndPit.onLap(player, course); // BIG8 dnd: The Pit's talent scout
        int[] laps = state(player);
        if (laps[course] < MAX_LAPS) laps[course]++;
        Native950AchievementAgility.lap(player,course);
        Native950AgilitySkills15.lapCompleted(player, course); // SKILLS15 agility: Dojo Mojo lap roll
        Native950LeaguesGlobal.lapped(player);
    }

    /** SKILLS11 agility: direct write for the counter-like slots (brawling glove uses). */
    static void set(Player player, int slot, int value) {
        if (slot < 0 || slot >= SLOTS) return;
        state(player)[slot] = Math.max(0, Math.min(MAX_LAPS, value));
    }

    public static int laps(Player player, int course) {
        return course < 0 || course >= SLOTS ? 0 : state(player)[course];
    }

    /**
     * SKILLS11 agility: slots written to the save block - the historical 9 unless a later slot holds a value, so a save
     * that uses none of the new counters stays byte-identical to the pre-pass layout.
     */
    public static int encodedSlots(int[] laps) {
        int n = LEGACY_SLOTS;
        for (int i = LEGACY_SLOTS; i < laps.length; i++) if (laps[i] != 0) n = i + 1;
        return Math.min(n, laps.length);
    }
    public static final int LEGACY_SLOTS = 9;

    /** Save snapshot; always exactly {@link #SLOTS} bounded values. */
    public static int[] snapshot(Player player) { return validate(state(player)); }

    public static void restore(Player player, int[] laps) {
        int[] target = state(player), source = validate(laps);
        System.arraycopy(source, 0, target, 0, SLOTS);
    }

    /** Bounded validation for the saved block: wrong length, negative or over-range values are rejected. */
    public static int[] validate(int[] laps) {
        if (laps == null) return new int[SLOTS];
        if (laps.length != SLOTS) throw new IllegalArgumentException("Invalid Agility lap counters.");
        int[] copy = laps.clone();
        for (int value : copy) if (value < 0 || value > MAX_LAPS) throw new IllegalArgumentException("Invalid Agility lap count.");
        return copy;
    }
}
