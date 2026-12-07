package com.rs.game.player.client;

import com.rs.game.player.Player;
import java.time.LocalDate;

/** UTC rotations from current RS Wiki Module:Rotations/js revision 37168688 (2026-09-02). */
final class Native950BossRotations {
    static final long DAY = 86400000L;
    private static final Rotation ARAXXOR = new Rotation("2025-08-21", 4, 3);
    private static final Rotation VORAGO = new Rotation("2025-07-23", 7, 6);
    private static final Rotation ROTS = new Rotation("2025-08-20", 1, 20);
    static int index(String key, long utcMillis) {
        Rotation r = rotation(key);
        return (int)Math.floorMod(Math.floorDiv(Math.floorDiv(utcMillis, DAY) - r.epochDay, r.days), r.count);
    }
    static int current(String key) { return index(key, Native950BossClock.utcMillis()); }
    static long nextChangeMillis(String key) { return nextChangeMillis(key, Native950BossClock.utcMillis()); }
    static long nextChangeMillis(String key, long utcMillis) {
        Rotation r = rotation(key);
        long periods = Math.floorDiv(Math.floorDiv(utcMillis, DAY) - r.epochDay, r.days);
        return Math.multiplyExact(r.epochDay + (periods + 1) * r.days, DAY);
    }
    /** No verified native Combat Mastery entitlement/Beasts selection exists yet. */
    static Integer chosen(Player p, String key) { rotation(key); return null; }
    static int forPlayer(Player p, String key) { Integer choice=chosen(p,key); return choice==null?current(key):choice; }
    static int count(String key) { return rotation(key).count; }
    /** Path numbers 1=minions, 2=acid, 3=darkness. */
    static boolean araxxorPathOpen(int rotation, int path) {
        if(rotation<0||rotation>=3||path<1||path>3)throw new IllegalArgumentException("Invalid Araxxor rotation/path");
        return path != new int[]{3,1,2}[rotation];
    }
    private static Rotation rotation(String key) {
        if("araxxor".equals(key))return ARAXXOR;
        if("vorago".equals(key))return VORAGO;
        if("rise-of-the-six".equals(key))return ROTS;
        throw new IllegalArgumentException("No date rotation for boss: "+key);
    }
    private static final class Rotation {
        final long epochDay; final int days,count;
        Rotation(String epoch,int days,int count){this.epochDay=LocalDate.parse(epoch).toEpochDay();this.days=days;this.count=count;}
    }
    private Native950BossRotations() { }
}
