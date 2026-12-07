package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.nio.ByteBuffer;

/**
 * Runespan points and the one-time Runespan unlocks, persisted per player in feature tag {@link #TAG} (RS3 wiki
 * "Runespan points": "The maximum number of points that can be saved is 214,748,364").
 *
 * Layout (version 1, 9 bytes): version byte, int points, int flags. Flags: {@link #PORTAL_REDIRECT} (Wizard Rinsit's
 * one-time "Portal redirection" purchase), {@link #PORTAL_HIGH} (the mid-level portal currently directed to the upper
 * level), {@link #FOCUSED_SIPHONING} (the permanent +7.5% siphoning upgrade) and {@link #HUNGRY_HOOD} (the hood was bought
 * once, so Wizard Rinsit gives a lost one back for free).
 *
 * This is the public points API for other modules: {@link #points}, {@link #add}, {@link #spend}, {@link #has}.
 */
public final class Native950RunespanPoints {
    public static final int TAG = 47, VERSION = 1, BYTES = 9;
    public static final int CAP = 214_748_364;
    public static final int PORTAL_REDIRECT = 1, PORTAL_HIGH = 2, FOCUSED_SIPHONING = 4, HUNGRY_HOOD = 8, KNOWN_FLAGS = 255;
    // Bits 4..7 hold purchased esteem: 0 none, 1 rank 10, ... 10 rank 1. Old version-1 saves keep rank 0.
    private static final int ESTEEM_SHIFT=4;
    // Cumulative prices; upgrading pays only the difference (https://runescape.wiki/w/Esteem).
    private static final int[] ESTEEM_COST={0,15,60,190,560,1560,4360,11860,31860,86860,211860};

    private Native950RunespanPoints() { }

    /** {points, flags}; an absent, foreign-version or corrupt field reads as zero points and no unlocks. */
    static int[] read(Player p) {
        byte[] raw = p == null ? null : Native950FeatureState.stored(p).get(TAG);
        if (raw == null || raw.length != BYTES || raw[0] != VERSION) return new int[]{0, 0};
        ByteBuffer b = ByteBuffer.wrap(raw); b.get();
        int points = b.getInt(), flags = b.getInt();
        if (points < 0 || points > CAP || !validFlags(flags)) return new int[]{0, 0};
        return new int[]{points, flags};
    }

    private static void write(Player p, int points, int flags) {
        if (points < 0 || points > CAP || !validFlags(flags)) throw new IllegalArgumentException("Runespan state out of range");
        Native950FeatureState.put(p, TAG, ByteBuffer.allocate(BYTES).put((byte) VERSION).putInt(points).putInt(flags).array());
    }

    private static boolean validFlags(int flags){return (flags&~KNOWN_FLAGS)==0&&(flags>>>ESTEEM_SHIFT)<=10;}
    static int esteem(Player p){return read(p)[1]>>>ESTEEM_SHIFT;}
    static int esteemCost(Player p,int tier){return tier<1||tier>10||tier<=esteem(p)?0:ESTEEM_COST[tier]-ESTEEM_COST[esteem(p)];}
    /** Points and purchased rank commit in one feature-state write; no partial charge or journal drift. */
    static boolean buyEsteem(Player p,int tier){
        if(p==null||tier<1||tier>10)return false;
        int[] s=read(p);int previous=s[1]>>>ESTEEM_SHIFT;
        if(tier<=previous)return false;int cost=ESTEEM_COST[tier]-ESTEEM_COST[previous];
        if(s[0]<cost)return false;
        write(p,s[0]-cost,(s[1]&15)|(tier<<ESTEEM_SHIFT));
        Native950AchievementSources.value(p,2826,0,tier);return true;
    }

    /** The player's banked Runespan points. */
    public static int points(Player p) { return read(p)[0]; }

    /** Adds points (clamped at the wiki cap); returns the new total. */
    public static int add(Player p, int amount) {
        if (p == null || amount < 0) throw new IllegalArgumentException("Negative Runespan points");
        int[] s = read(p); int total = (int) Math.min(CAP, (long) s[0] + amount);
        write(p, total, s[1]); return total;
    }

    /** Spends points if the player has them all; nothing changes otherwise. */
    public static boolean spend(Player p, int amount) {
        if (p == null || amount < 0) return false;
        int[] s = read(p); if (s[0] < amount) return false;
        write(p, s[0] - amount, s[1]); return true;
    }

    public static boolean has(Player p, int flag) { return (read(p)[1] & flag) != 0; }

    static void set(Player p, int flag, boolean on) {
        int[] s = read(p); write(p, s[0], on ? s[1] | flag : s[1] & ~flag);
    }

    /** Test/admin seam: overwrite the stored total. */
    static void setPoints(Player p, int points) { int[] s = read(p); write(p, points, s[1]); }
}
